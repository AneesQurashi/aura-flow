package com.auraflow.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.auraflow.data.ai.AiOutcome
import com.auraflow.data.ai.AiRepository
import com.auraflow.data.ai.ParsedAction
import com.auraflow.data.local.CreatedItemRef
import com.auraflow.data.local.CreatedItemType
import com.auraflow.data.local.ExpenseEntity
import com.auraflow.data.local.HabitEntity
import com.auraflow.data.local.NoteEntity
import com.auraflow.data.local.Subtask
import com.auraflow.data.local.TaskEntity
import com.auraflow.data.preferences.AppSettings
import com.auraflow.data.repository.AuraRepository
import com.auraflow.data.repository.AuraSnapshot
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Notice(val id: Long, val message: String)

data class ChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val createdRefs: List<CreatedItemRef> = emptyList(),
    val undone: Boolean = false,
    val demoReason: String? = null
)

data class SmartAddOutcome(
    val explanation: String,
    val created: List<CreatedItemRef>,
    val demoReason: String?
)

data class AuraUiState(
    val snapshot: AuraSnapshot = AuraSnapshot(emptyList(), emptyList(), emptyList(), emptyList(), emptyList()),
    val settings: AppSettings = AppSettings(),
    val isHydrated: Boolean = false,
    val isBusy: Boolean = false,
    val briefing: List<String> = emptyList(),
    val briefingDemoReason: String? = null,
    val briefingLoading: Boolean = false,
    val chat: List<ChatMessage> = emptyList(),
    val chatLoading: Boolean = false,
    val aiNotice: String? = null,
    val noteSummary: Pair<Long, List<String>>? = null,
    val snackbar: Notice? = null
)

class AuraViewModel(
    private val repository: AuraRepository,
    private val aiRepository: AiRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuraUiState())
    val uiState: StateFlow<AuraUiState> = _uiState.asStateFlow()

    private var noticeId = 0L
    private var messageId = 0L
    private var briefingJob: Job? = null
    private var chatJob: Job? = null

    init {
        viewModelScope.launch {
            combine(repository.snapshot, repository.settings) { snapshot, settings ->
                snapshot to settings
            }.collect { (snapshot, settings) ->
                _uiState.update { it.copy(snapshot = snapshot, settings = settings, isHydrated = true) }
            }
        }
    }

    fun notify(message: String) {
        _uiState.update { it.copy(snackbar = Notice(++noticeId, message)) }
    }

    fun consumeSnackbar() = _uiState.update { it.copy(snackbar = null) }
    fun dismissAiNotice() = _uiState.update { it.copy(aiNotice = null) }
    fun clearNoteSummary() = _uiState.update { it.copy(noteSummary = null) }

    private fun message(text: String) = ChatMessage(id = ++messageId, isUser = true, text = text)

    // --- Tasks ---
    fun addTask(title: String, notes: String = "", priority: Int = 1, dueAt: Long? = null) = safeLaunch {
        repository.addTask(TaskEntity(title = title.trim(), notes = notes.trim(), priority = priority, dueAt = dueAt))
        notify("Task added")
    }

    fun updateTask(task: TaskEntity) = safeLaunch {
        repository.updateTask(task)
        notify("Task updated")
    }

    fun toggleTask(task: TaskEntity) = safeLaunch { repository.toggleTask(task) }

    fun deleteTask(task: TaskEntity) = safeLaunch {
        repository.deleteTask(task)
        notify("Task deleted")
    }

    fun toggleSubtask(task: TaskEntity, subtaskId: Long) = safeLaunch {
        repository.toggleSubtask(task, subtaskId)
    }

    suspend fun breakDownTask(task: TaskEntity): Boolean {
        _uiState.update { it.copy(isBusy = true) }
        return try {
            when (val outcome = aiRepository.breakDownTask(task.title, task.notes)) {
                is AiOutcome.Live, is AiOutcome.Demo -> {
                    val existing = task.subtasks.map { it.title.lowercase() }.toSet()
                    val generated = outcome.data.filter { it.isNotBlank() && it.lowercase() !in existing }
                        .mapIndexed { index, title -> Subtask(System.currentTimeMillis() + index, title, false) }
                    if (generated.isNotEmpty()) {
                        repository.setTaskSubtasks(task, task.subtasks + generated)
                        val reason = (outcome as? AiOutcome.Demo)?.reason
                        notify("Added ${generated.size} subtasks${if (reason != null) " (offline demo)" else ""}")
                    } else notify("This task already has those subtasks")
                    true
                }
                is AiOutcome.Error -> {
                    notify(outcome.message)
                    false
                }
            }
        } catch (e: Exception) {
            notify("Couldn't break down task: ${e.message ?: "unknown error"}")
            false
        } finally {
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    // --- Habits ---
    fun addHabit(title: String, emoji: String = "✨", colorKey: String = "cyan") = safeLaunch {
        repository.addHabit(HabitEntity(title = title.trim(), emoji = emoji, colorKey = colorKey))
        notify("Habit created")
    }

    fun updateHabit(habit: HabitEntity) = safeLaunch { repository.updateHabit(habit) }
    fun deleteHabit(habit: HabitEntity) = safeLaunch {
        repository.deleteHabit(habit)
        notify("Habit deleted")
    }
    fun toggleHabit(habitId: Long) = safeLaunch { repository.toggleHabitToday(habitId) }
    fun setHabitDay(habitId: Long, dateKey: String, completed: Boolean) = safeLaunch {
        repository.setHabitCompleted(habitId, dateKey, completed)
    }

    // --- Expenses ---
    fun addExpense(title: String, amount: Double, category: String, note: String = "") = safeLaunch {
        repository.addExpense(
            ExpenseEntity(title = title.trim(), amount = amount, category = category, note = note.trim())
        )
        notify("Expense recorded")
    }

    fun deleteExpense(expense: ExpenseEntity) = safeLaunch {
        repository.deleteExpense(expense)
        notify("Expense deleted")
    }

    // --- Notes ---
    fun addNote(title: String, content: String, tags: List<String> = emptyList(), isPinned: Boolean = false) =
        safeLaunch {
            val now = System.currentTimeMillis()
            repository.addNote(
                NoteEntity(
                    title = title.trim().ifBlank { "Untitled note" },
                    content = content,
                    tags = tags,
                    isPinned = isPinned,
                    createdAt = now,
                    updatedAt = now
                )
            )
            notify("Note saved")
        }

    fun updateNote(note: NoteEntity) = safeLaunch {
        repository.updateNote(note.copy(updatedAt = System.currentTimeMillis()))
        notify("Note updated")
    }

    fun deleteNote(note: NoteEntity) = safeLaunch {
        repository.deleteNote(note)
        notify("Note deleted")
    }

    fun toggleNotePin(note: NoteEntity) = safeLaunch { repository.toggleNotePin(note) }

    suspend fun summarizeNote(note: NoteEntity): List<String> {
        _uiState.update { it.copy(isBusy = true) }
        return try {
            when (val outcome = aiRepository.summarizeNote(note.title, note.content)) {
                is AiOutcome.Live, is AiOutcome.Demo -> outcome.data.also { bullets ->
                    _uiState.update { it.copy(noteSummary = note.id to bullets) }
                    if (outcome is AiOutcome.Demo) notify(outcome.reason)
                }
                is AiOutcome.Error -> {
                    notify(outcome.message)
                    emptyList()
                }
            }
        } catch (e: Exception) {
            notify("Summarizer unavailable: ${e.message ?: "unknown error"}")
            emptyList()
        } finally {
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    // --- AI: Daily Briefing ---
    fun refreshBriefing() {
        briefingJob?.cancel()
        briefingJob = viewModelScope.launch {
            _uiState.update { it.copy(briefingLoading = true) }
            try {
                when (val outcome = aiRepository.dailyBriefing(_uiState.value.snapshot)) {
                    is AiOutcome.Live -> _uiState.update {
                        it.copy(briefing = outcome.data, briefingDemoReason = null, briefingLoading = false)
                    }
                    is AiOutcome.Demo -> _uiState.update {
                        it.copy(briefing = outcome.data, briefingDemoReason = outcome.reason, briefingLoading = false)
                    }
                    is AiOutcome.Error -> _uiState.update {
                        it.copy(briefingLoading = false, briefingDemoReason = outcome.message)
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(briefingLoading = false, briefingDemoReason = "Briefing unavailable: ${e.message}")
                }
            }
        }
    }

    // --- AI: Smart Quick-Add & creation commits ---
    suspend fun commitParsedActions(actions: List<ParsedAction>): List<CreatedItemRef> {
        val refs = mutableListOf<CreatedItemRef>()
        actions.forEach { action ->
            when (action.type) {
                CreatedItemType.TASK -> {
                    val id = repository.addTask(
                        TaskEntity(
                            title = action.title,
                            priority = action.priority ?: 1,
                            dueAt = action.dueAt
                        )
                    )
                    refs += CreatedItemRef(CreatedItemType.TASK, id)
                }
                CreatedItemType.HABIT -> {
                    val id = repository.addHabit(
                        HabitEntity(title = action.title, emoji = action.emoji ?: "✨", colorKey = "violet")
                    )
                    refs += CreatedItemRef(CreatedItemType.HABIT, id)
                }
                CreatedItemType.EXPENSE -> {
                    val id = repository.addExpense(
                        ExpenseEntity(
                            title = action.title,
                            amount = action.amount ?: 0.0,
                            category = normalizeCategory(action.category)
                        )
                    )
                    refs += CreatedItemRef(CreatedItemType.EXPENSE, id)
                }
                CreatedItemType.NOTE -> {
                    val id = repository.addNote(
                        NoteEntity(
                            title = action.title,
                            content = action.content ?: action.title,
                            tags = action.tags.ifEmpty { listOf("ai") }
                        )
                    )
                    refs += CreatedItemRef(CreatedItemType.NOTE, id)
                }
            }
        }
        if (refs.isNotEmpty()) notify("Created ${refs.size} item${if (refs.size == 1) "" else "s"} from your text")
        return refs
    }

    suspend fun smartQuickAdd(text: String): SmartAddOutcome? {
        if (text.isBlank()) return null
        _uiState.update { it.copy(isBusy = true) }
        return try {
            val outcome = aiRepository.parseQuickAdd(text)
            when (outcome) {
                is AiOutcome.Live, is AiOutcome.Demo -> {
                    val refs = commitParsedActions(outcome.data.actions)
                    val reason = (outcome as? AiOutcome.Demo)?.reason
                    if (reason != null) _uiState.update { it.copy(aiNotice = reason) }
                    SmartAddOutcome(outcome.data.explanation, refs, reason)
                }
                is AiOutcome.Error -> {
                    notify(outcome.message)
                    null
                }
            }
        } catch (e: Exception) {
            notify("Smart entry failed: ${e.message ?: "unknown error"}")
            null
        } finally {
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    // --- AI Hub chat ---
    fun sendChatMessage(text: String) {
        if (text.isBlank()) return
        chatJob?.cancel()
        val userMsg = message(text)
        _uiState.update {
            it.copy(
                chat = it.chat + userMsg,
                chatLoading = true,
                aiNotice = null
            )
        }
        chatJob = viewModelScope.launch {
            try {
                when (val outcome = aiRepository.chat(text, _uiState.value.snapshot)) {
                    is AiOutcome.Live, is AiOutcome.Demo -> {
                        val refs = if (outcome.data.actions.isNotEmpty()) {
                            commitParsedActions(outcome.data.actions)
                        } else emptyList()
                        val reason = (outcome as? AiOutcome.Demo)?.reason
                        val reply = ChatMessage(
                            id = ++messageId,
                            isUser = false,
                            text = outcome.data.text,
                            createdRefs = refs,
                            demoReason = reason
                        )
                        _uiState.update {
                            it.copy(chat = it.chat + reply, chatLoading = false, aiNotice = reason)
                        }
                    }
                    is AiOutcome.Error -> {
                        _uiState.update { it.copy(chatLoading = false, aiNotice = outcome.message) }
                        notify(outcome.message)
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(chatLoading = false, aiNotice = "AI unavailable: ${e.message}") }
            }
        }
    }

    fun undoChatActions(messageId: Long) = safeLaunch {
        val msg = _uiState.value.chat.firstOrNull { it.id == messageId } ?: return@safeLaunch
        if (msg.undone || msg.createdRefs.isEmpty()) return@safeLaunch
        repository.deleteCreatedItems(msg.createdRefs, _uiState.value.snapshot)
        _uiState.update { state ->
            state.copy(chat = state.chat.map { if (it.id == messageId) it.copy(undone = true) else it })
        }
        notify("Undid ${msg.createdRefs.size} item${if (msg.createdRefs.size == 1) "" else "s"}")
    }

    fun undoLastCreation() = safeLaunch {
        val msg = _uiState.value.chat.lastOrNull { it.createdRefs.isNotEmpty() && !it.undone }
        if (msg != null) {
            undoChatActions(msg.id)
        } else notify("Nothing to undo")
    }

    fun weeklyInsights() {
        sendChatMessage("Give me brief weekly spending and habit coaching based on my data.")
    }

    // --- Settings & data management ---
    fun setCurrency(currency: String) = safeLaunch { repository.setCurrency(currency) }
    fun setAccent(accent: String) = safeLaunch { repository.setAccent(accent) }
    fun setBlurIntensity(value: Float) = safeLaunch { repository.setBlurIntensity(value) }
    fun setBlurEnabled(value: Boolean) = safeLaunch { repository.setBlurEnabled(value) }
    fun clearAllData() = safeLaunch {
        repository.clearAllData()
        _uiState.update { it.copy(chat = emptyList(), briefing = emptyList(), noteSummary = null) }
        notify("All local data cleared")
    }
    fun restoreSampleData() = safeLaunch {
        repository.restoreSampleData()
        notify("Sample data restored")
    }

    private fun safeLaunch(block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }.onFailure { e ->
                notify(e.message?.let { "Something went wrong: $it" } ?: "Something went wrong. Please try again.")
            }
        }
    }

    private fun normalizeCategory(raw: String?): String = when (raw?.lowercase()?.trim()) {
        "food", "transport", "bills", "shopping", "other" ->
            raw.trim().replaceFirstChar { it.uppercaseChar() }
        else -> "Other"
    }
}

class AuraViewModelFactory(
    private val repository: AuraRepository,
    private val aiRepository: AiRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(AuraViewModel::class.java))
        return AuraViewModel(repository, aiRepository) as T
    }
}
