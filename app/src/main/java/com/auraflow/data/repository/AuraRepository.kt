package com.auraflow.data.repository

import com.auraflow.data.local.AuraFlowDatabase
import com.auraflow.data.local.CreatedItemRef
import com.auraflow.data.local.CreatedItemType
import com.auraflow.data.local.DateKeys
import com.auraflow.data.local.ExpenseEntity
import com.auraflow.data.local.HabitCompletionEntity
import com.auraflow.data.local.HabitEntity
import com.auraflow.data.local.NoteEntity
import com.auraflow.data.local.SampleData
import com.auraflow.data.local.Subtask
import com.auraflow.data.local.TaskEntity
import com.auraflow.data.local.calculateStreak
import com.auraflow.data.preferences.AppSettings
import com.auraflow.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

data class HabitWithStats(
    val habit: HabitEntity,
    val streak: Int,
    val completedToday: Boolean,
    val last7Days: List<Boolean>, // oldest -> today
    val completionRate: Float
)

data class AuraSnapshot(
    val tasks: List<TaskEntity>,
    val habits: List<HabitEntity>,
    val completions: List<HabitCompletionEntity>,
    val expenses: List<ExpenseEntity>,
    val notes: List<NoteEntity>
) {
    val habitStats: List<HabitWithStats> get() = buildHabitStats(habits, completions)

    val todayTasks: List<TaskEntity>
        get() {
            val today = DateKeys.today()
            return tasks.filter { !it.isCompleted && it.dueAt != null && DateKeys.key(it.dueAt!!) <= today }
        }

    val todaySpend: Double
        get() {
            val today = DateKeys.today()
            return expenses.filter { DateKeys.key(it.createdAt) == today }.sumOf { it.amount }
        }

    val monthSpend: Double
        get() {
            val cal = Calendar.getInstance()
            val month = cal.get(Calendar.MONTH)
            val year = cal.get(Calendar.YEAR)
            return expenses.filter {
                val c = Calendar.getInstance().apply { timeInMillis = it.createdAt }
                c.get(Calendar.MONTH) == month && c.get(Calendar.YEAR) == year
            }.sumOf { it.amount }
        }

    val dailyCompletionPercent: Int
        get() {
            val scheduled = tasks.filter { it.dueAt != null && DateKeys.key(it.dueAt!!) <= DateKeys.today() }
            val doneTasks = scheduled.count { it.isCompleted }
            val habitDone = habitStats.count { it.completedToday }
            val total = scheduled.size + habitStats.size
            if (total == 0) return 0
            return ((doneTasks + habitDone) * 100f / total).toInt().coerceIn(0, 100)
        }

    fun spendingByCategory(): Map<String, Double> {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH)
        val year = cal.get(Calendar.YEAR)
        return expenses.filter {
            val c = Calendar.getInstance().apply { timeInMillis = it.createdAt }
            c.get(Calendar.MONTH) == month && c.get(Calendar.YEAR) == year
        }.groupBy { it.category }.mapValues { (_, list) -> list.sumOf { it.amount } }
    }

    /** Compact, privacy-safe context string fed to Gemini prompts. */
    fun toAiContext(): String = buildString {
        appendLine("TODAY: ${DateKeys.today()}")
        appendLine("TASKS (${tasks.size} total, ${tasks.count { it.isCompleted }} completed):")
        tasks.take(25).forEach { t ->
            appendLine("- [${if (t.isCompleted) "done" else "open"}] ${t.title}; priority=${priorityName(t.priority)}; due=${t.dueAt?.let { DateKeys.key(it) } ?: "none"}; subtasks=${t.subtasks.size}")
        }
        appendLine("HABITS:")
        habitStats.forEach { h ->
            appendLine("- ${h.habit.title}; streak=${h.streak} days; today=${h.completedToday}; 7-day=${h.last7Days.count { it }}/7")
        }
        appendLine("EXPENSES: today=$todaySpend, this month=$monthSpend")
        spendingByCategory().forEach { (cat, amount) -> appendLine("- $cat: $amount") }
        expenses.take(12).forEach { e ->
            appendLine("- ${DateKeys.key(e.createdAt)} ${e.title}: ${e.amount} (${e.category})")
        }
        appendLine("NOTES (${notes.size}):")
        notes.take(10).forEach { n ->
            appendLine("- ${n.title} [${n.tags.joinToString(",")}]: ${n.content.take(260).replace('\n', ' ')}")
        }
    }

    companion object {
        fun priorityName(priority: Int) = when (priority) {
            2 -> "High"
            0 -> "Low"
            else -> "Medium"
        }

        fun buildHabitStats(habits: List<HabitEntity>, completions: List<HabitCompletionEntity>): List<HabitWithStats> {
            val byHabit = completions.groupBy { it.habitId }.mapValues { (_, list) -> list.map { it.dateKey }.toSet() }
            return habits.map { habit ->
                val keys = byHabit[habit.id].orEmpty()
                val last7 = (6 downTo 0).map { DateKeys.daysAgo(it) }
                val rate = if (last7.isEmpty()) 0f else last7.count { keys.contains(it) } / 7f
                HabitWithStats(
                    habit = habit,
                    streak = calculateStreak(keys),
                    completedToday = keys.contains(DateKeys.today()),
                    last7Days = last7.map { keys.contains(it) },
                    completionRate = rate
                )
            }
        }
    }
}

/** Single source of truth for all offline data. */
class AuraRepository(
    private val db: AuraFlowDatabase,
    private val preferences: UserPreferencesRepository
) {
    private val seedScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val settings: Flow<AppSettings> = preferences.settings

    val snapshot: Flow<AuraSnapshot> = combine(
        db.taskDao().observeAll(),
        db.habitDao().observeHabits(),
        db.habitDao().observeCompletions(),
        db.expenseDao().observeAll(),
        db.noteDao().observeAll()
    ) { tasks, habits, completions, expenses, notes ->
        AuraSnapshot(tasks, habits, completions, expenses, notes)
    }

    init {
        seedScope.launch {
            runCatching {
                if (!preferences.settings.first().sampleDataInitialized) {
                    SampleData.seed(db)
                    preferences.setSampleDataInitialized(true)
                }
            }
        }
    }

    suspend fun restoreSampleData() {
        clearAllData()
        SampleData.seed(db)
        preferences.setSampleDataInitialized(true)
    }

    suspend fun clearAllData() {
        db.taskDao().deleteAll()
        db.habitDao().deleteAllCompletions()
        db.habitDao().deleteAllHabits()
        db.expenseDao().deleteAll()
        db.noteDao().deleteAll()
        preferences.setSampleDataInitialized(true)
    }

    // --- Tasks ---
    suspend fun addTask(task: TaskEntity): Long = db.taskDao().insert(task)
    suspend fun updateTask(task: TaskEntity) = db.taskDao().update(task)
    suspend fun deleteTask(task: TaskEntity) = db.taskDao().delete(task)
    suspend fun toggleTask(task: TaskEntity) = db.taskDao().update(
        task.copy(isCompleted = !task.isCompleted, completedAt = if (!task.isCompleted) System.currentTimeMillis() else null)
    )
    suspend fun setTaskSubtasks(task: TaskEntity, subtasks: List<Subtask>) =
        db.taskDao().update(task.copy(subtasks = subtasks))
    suspend fun toggleSubtask(task: TaskEntity, subtaskId: Long) =
        db.taskDao().update(task.copy(subtasks = task.subtasks.map {
            if (it.id == subtaskId) it.copy(isDone = !it.isDone) else it
        }))

    // --- Habits ---
    suspend fun addHabit(habit: HabitEntity): Long = db.habitDao().insertHabit(habit)
    suspend fun updateHabit(habit: HabitEntity) = db.habitDao().updateHabit(habit)
    suspend fun deleteHabit(habit: HabitEntity) = db.habitDao().deleteHabit(habit)
    suspend fun toggleHabitToday(habitId: Long) {
        val today = DateKeys.today()
        val exists = db.habitDao().observeCompletions().first()
            .any { it.habitId == habitId && it.dateKey == today }
        if (exists) db.habitDao().removeCompletion(habitId, today)
        else db.habitDao().upsertCompletion(HabitCompletionEntity(habitId, today))
    }
    suspend fun setHabitCompleted(habitId: Long, dateKey: String, completed: Boolean) {
        if (completed) db.habitDao().upsertCompletion(HabitCompletionEntity(habitId, dateKey))
        else db.habitDao().removeCompletion(habitId, dateKey)
    }

    // --- Expenses ---
    suspend fun addExpense(expense: ExpenseEntity): Long = db.expenseDao().insert(expense)
    suspend fun updateExpense(expense: ExpenseEntity) = db.expenseDao().update(expense)
    suspend fun deleteExpense(expense: ExpenseEntity) = db.expenseDao().delete(expense)

    // --- Notes ---
    suspend fun addNote(note: NoteEntity): Long = db.noteDao().insert(note)
    suspend fun updateNote(note: NoteEntity) = db.noteDao().update(note)
    suspend fun deleteNote(note: NoteEntity) = db.noteDao().delete(note)
    suspend fun toggleNotePin(note: NoteEntity) = db.noteDao().update(note.copy(isPinned = !note.isPinned))

    // --- AI-created item cleanup / one-tap undo ---
    suspend fun deleteCreatedItems(refs: List<CreatedItemRef>, current: AuraSnapshot) {
        refs.forEach { ref ->
            when (ref.type) {
                CreatedItemType.TASK -> current.tasks.firstOrNull { it.id == ref.id }?.let { deleteTask(it) }
                CreatedItemType.HABIT -> current.habits.firstOrNull { it.id == ref.id }?.let { deleteHabit(it) }
                CreatedItemType.EXPENSE -> current.expenses.firstOrNull { it.id == ref.id }?.let { deleteExpense(it) }
                CreatedItemType.NOTE -> current.notes.firstOrNull { it.id == ref.id }?.let { deleteNote(it) }
            }
        }
    }

    // --- Settings ---
    suspend fun setCurrency(value: String) = preferences.setCurrency(value)
    suspend fun setAccent(value: String) = preferences.setAccent(value)
    suspend fun setBlurIntensity(value: Float) = preferences.setBlurIntensity(value)
    suspend fun setBlurEnabled(value: Boolean) = preferences.setBlurEnabled(value)
    suspend fun setAuthMode(mode: String, email: String = "") = preferences.setAuthMode(mode, email)
}
