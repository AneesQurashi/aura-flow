package com.auraflow.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TaskPriority(val displayName: String) {
    LOW("Low"), MEDIUM("Medium"), HIGH("High")
}

enum class ExpenseCategory(val displayName: String, val emoji: String) {
    FOOD("Food", "🍽️"),
    TRANSPORT("Transport", "🚕"),
    BILLS("Bills", "🧾"),
    SHOPPING("Shopping", "🛍️"),
    OTHER("Other", "✨");

    companion object {
        fun fromName(name: String): ExpenseCategory =
            entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) || it.name.equals(name, ignoreCase = true) }
                ?: OTHER
    }
}

enum class CreatedItemType {
    TASK, EXPENSE, HABIT, NOTE
}

data class CreatedItemRef(
    val type: CreatedItemType,
    val id: Long,
    val title: String = ""
)

data class Subtask(
    val id: Long,
    val title: String,
    val isDone: Boolean = false
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val priority: Int = 1,
    val dueAt: Long? = null,
    val dueTime: String? = null,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val subtasks: List<Subtask> = emptyList()
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val emoji: String = "✨",
    val colorKey: String = "cyan",
    val createdAt: Long = System.currentTimeMillis(),
    val archived: Boolean = false
)

@Entity(
    tableName = "habit_completions",
    primaryKeys = ["habitId", "dateKey"],
    indices = [Index("dateKey")],
    foreignKeys = [ForeignKey(
        entity = HabitEntity::class,
        parentColumns = ["id"],
        childColumns = ["habitId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class HabitCompletionEntity(
    val habitId: Long,
    val dateKey: String
)

@Entity(
    tableName = "expenses",
    indices = [Index("createdAt"), Index("category")]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val amount: Double,
    val category: String,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val content: String,
    val tags: List<String> = emptyList(),
    val isPinned: Boolean = false,
    val summary: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
