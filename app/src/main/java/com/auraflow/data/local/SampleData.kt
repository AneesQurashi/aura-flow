package com.auraflow.data.local

/** Realistic first-launch data so every surface feels alive immediately. */
object SampleData {

    suspend fun seed(db: AuraFlowDatabase) {
        // The seed gate is owned by AuraRepository via DataStore.
        val now = System.currentTimeMillis()

        val tasks = listOf(
            TaskEntity(
                title = "Send Q4 proposal to Northwind",
                notes = "Include the revised timeline and the two pricing tiers we discussed.",
                priority = 2,
                dueAt = DateKeys.dateMillis(0, 15, 0),
                createdAt = now - 86_400_000L * 2,
                subtasks = listOf(
                    Subtask(1, "Double-check pricing sheet", true),
                    Subtask(2, "Attach revised timeline", false),
                    Subtask(3, "Write cover email", false)
                )
            ),
            TaskEntity(
                title = "Review sprint backlog with design",
                notes = "Focus on the onboarding flow and glass card contrast.",
                priority = 2,
                dueAt = DateKeys.dateMillis(0, 11, 30),
                createdAt = now - 86_400_000L
            ),
            TaskEntity(
                title = "Pay electricity bill",
                priority = 1,
                dueAt = DateKeys.dateMillis(0, 18, 0),
                createdAt = now - 86_400_000L * 3
            ),
            TaskEntity(
                title = "Pick up groceries for the week",
                notes = "Oat milk, coffee beans, avocados, salmon, berries.",
                priority = 0,
                dueAt = DateKeys.dateMillis(0, 17, 30),
                createdAt = now - 86_400_000L
            ),
            TaskEntity(
                title = "Book dentist appointment",
                priority = 1,
                dueAt = DateKeys.dateMillis(2, 10, 0),
                createdAt = now - 86_400_000L * 4
            ),
            TaskEntity(
                title = "Draft weekend hiking checklist",
                priority = 0,
                dueAt = DateKeys.dateMillis(3, 9, 0),
                createdAt = now - 86_400_000L * 2
            ),
            TaskEntity(
                title = "Morning inbox triage",
                priority = 1,
                dueAt = DateKeys.dateMillis(0, 9, 0),
                isCompleted = true,
                completedAt = now - 3_600_000L * 4,
                createdAt = now - 86_400_000L
            ),
            TaskEntity(
                title = "Export monthly expense report",
                priority = 1,
                dueAt = DateKeys.dateMillis(-1, 16, 0),
                isCompleted = true,
                completedAt = now - 86_400_000L,
                createdAt = now - 86_400_000L * 3
            )
        )

        val habits = listOf(
            HabitEntity(title = "Morning workout", emoji = "🏋️", colorKey = "cyan", createdAt = now - 86_400_000L * 30),
            HabitEntity(title = "Read 20 pages", emoji = "📚", colorKey = "violet", createdAt = now - 86_400_000L * 30),
            HabitEntity(title = "Drink 2L water", emoji = "💧", colorKey = "emerald", createdAt = now - 86_400_000L * 30),
            HabitEntity(title = "Meditate", emoji = "🧘", colorKey = "amber", createdAt = now - 86_400_000L * 30),
            HabitEntity(title = "Evening journal", emoji = "✍️", colorKey = "coral", createdAt = now - 86_400_000L * 30)
        )

        // Insert habits one by one so we get their generated IDs for completion logs.
        val habitIds = habits.map { db.habitDao().insertHabit(it) }
        val completions = mutableListOf<HabitCompletionEntity>()
        val streakDays = listOf(9, 6, 12, 3, 4)
        habitIds.forEachIndexed { index, habitId ->
            val count = streakDays[index % streakDays.size]
            (0 until count).forEach { day ->
                completions += HabitCompletionEntity(habitId, DateKeys.daysAgo(day))
            }
            // A few older check-ins to make the 7-day tracker look organic.
            if (index % 2 == 0) {
                completions += HabitCompletionEntity(habitId, DateKeys.daysAgo(9))
                completions += HabitCompletionEntity(habitId, DateKeys.daysAgo(10))
            }
        }

        val expenses = listOf(
            ExpenseEntity("Weekly groceries", 850.0, "Food", "Trader Joe's + farmer's market", DateKeys.dateMillis(0, 13, 20)),
            ExpenseEntity("Metro pass", 120.0, "Transport", "Monthly top-up", DateKeys.dateMillis(0, 9, 15)),
            ExpenseEntity("Electricity bill", 2_450.0, "Bills", "August statement", DateKeys.dateMillis(-1, 14, 0)),
            ExpenseEntity("Coffee & pastry", 18.5, "Food", "Blue Bottle", DateKeys.dateMillis(-1, 8, 40)),
            ExpenseEntity("Running shoes", 340.0, "Shopping", "Seasonal sale", DateKeys.dateMillis(-2, 17, 10)),
            ExpenseEntity("Internet", 1_800.0, "Bills", "Fiber plan", DateKeys.dateMillis(-3, 10, 0)),
            ExpenseEntity("Uber to airport", 92.0, "Transport", "", DateKeys.dateMillis(-4, 6, 30)),
            ExpenseEntity("Dinner with friends", 165.0, "Food", "Ramen bar", DateKeys.dateMillis(-5, 20, 15)),
            ExpenseEntity("Desk lamp", 210.0, "Shopping", "Warm light for late sessions", DateKeys.dateMillis(-6, 16, 0)),
            ExpenseEntity("Pharmacy", 74.0, "Other", "Vitamins", DateKeys.dateMillis(-8, 12, 0))
        )

        val notes = listOf(
            NoteEntity(
                title = "Product vision — AuraFlow",
                content = "AuraFlow should feel like a calm glass workspace, not a crowded dashboard. " +
                    "Every interaction must be reachable in two taps: capture with the floating plus button, " +
                    "review the Today briefing, and trust that everything is stored locally first.\n\n" +
                    "Principles:\n" +
                    "1. Offline-first: Room is the single source of truth; the network is an enhancement, never a requirement.\n" +
                    "2. Ambient color: deep midnight canvas with luminous blurred orbs so frosted glass has something to refract.\n" +
                    "3. Gentle intelligence: Gemini should turn messy natural language into structured items, " +
                    "and always confirm what it created so the user stays in control.\n" +
                    "4. Zero friction: a single sentence can create a task, an expense, a habit, or a note at once.",
                tags = listOf("vision", "design"),
                isPinned = true,
                createdAt = now - 86_400_000L * 6,
                updatedAt = now - 86_400_000L
            ),
            NoteEntity(
                title = "Weekly reflection",
                content = "Best win: shipped the new onboarding flow without breaking offline mode.\n" +
                    "Friction: context switching between calendar and expense tracker.\n" +
                    "Next week: batch deep work into two 90-minute blocks and keep mornings screen-light.",
                tags = listOf("reflection", "personal"),
                isPinned = true,
                createdAt = now - 86_400_000L * 3,
                updatedAt = now - 86_400_000L * 2
            ),
            NoteEntity(
                title = "Ideas for the weekend",
                content = "Try the coastal trail at sunrise, bake sourdough, organize the photo archive, " +
                    "and finally read the two books sitting on the nightstand.",
                tags = listOf("ideas"),
                createdAt = now - 86_400_000L * 2,
                updatedAt = now - 86_400_000L * 2
            ),
            NoteEntity(
                title = "Meeting notes — Design sync",
                content = "Agreed on 22dp corner radii, luminous 1dp top-left to bottom-right gradient borders, " +
                    "and emerald / coral / cyan semantic accents. Ship a frosted bottom sheet for quick capture.",
                tags = listOf("work", "design"),
                createdAt = now - 86_400_000L * 4,
                updatedAt = now - 86_400_000L * 4
            ),
            NoteEntity(
                title = "Reading list",
                content = "The Creative Act — Rick Rubin\nDeep Work — Cal Newport\n" +
                    "Designing Data-Intensive Applications — Martin Kleppmann",
                tags = listOf("reading"),
                createdAt = now - 86_400_000L * 7,
                updatedAt = now - 86_400_000L * 5
            )
        )

        db.taskDao().insertAll(tasks)
        db.habitDao().insertAllCompletions(completions)
        db.expenseDao().insertAll(expenses)
        db.noteDao().insertAll(notes)
    }
}
