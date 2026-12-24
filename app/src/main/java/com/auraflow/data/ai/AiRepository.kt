package com.auraflow.data.ai

import com.auraflow.BuildConfig
import com.auraflow.data.local.CreatedItemType
import com.auraflow.data.local.DateKeys
import com.auraflow.data.repository.AuraSnapshot
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.Locale
import java.util.concurrent.TimeUnit

data class ParsedAction(
    val type: CreatedItemType,
    val title: String,
    val amount: Double? = null,
    val category: String? = null,
    val dueAt: Long? = null,
    val priority: Int? = null,
    val content: String? = null,
    val tags: List<String> = emptyList(),
    val emoji: String? = null
)

data class QuickAddParse(val actions: List<ParsedAction>, val explanation: String)
data class ChatReply(val text: String, val actions: List<ParsedAction> = emptyList())

sealed interface AiOutcome<out T> {
    data class Live<T>(val data: T) : AiOutcome<T>
    data class Demo<T>(val data: T, val reason: String) : AiOutcome<T>
    data class Error(val message: String) : AiOutcome<Nothing>
}

// --- Gemini REST models (Google AI / Generative Language API) ---

private data class GeminiRequest(
    val contents: List<GeminiContent>,
    @SerializedName("generationConfig") val generationConfig: GeminiGenerationConfig? = null
)

private data class GeminiContent(val role: String = "user", val parts: List<GeminiPart>)
private data class GeminiPart(val text: String)
private data class GeminiGenerationConfig(
    val temperature: Float = 0.35f,
    @SerializedName("responseMimeType") val responseMimeType: String? = null
)
private data class GeminiResponse(val candidates: List<GeminiCandidate>? = null)
private data class GeminiCandidate(val content: GeminiContent? = null)

private fun GeminiResponse.firstText(): String? =
    candidates?.firstOrNull()?.content?.parts?.joinToString("\n") { it.text.orEmpty() }?.trim()

private interface GeminiApi {
    @POST("v1beta/models/gemini-2.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

/**
 * All Gemini capabilities live here. If BuildConfig.GEMINI_API_KEY is missing or the
 * network is unavailable, a deterministic local engine provides useful demo results
 * so the entire app stays functional offline.
 */
class AiRepository {

    private val gson = Gson()
    private val apiKey: String get() = BuildConfig.GEMINI_API_KEY.trim()

    private val api: GeminiApi by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(GeminiApi::class.java)
    }

    private fun hasValidKey(): Boolean =
        apiKey.isNotBlank() && !apiKey.equals("YOUR_GEMINI_API_KEY", ignoreCase = true)

    private suspend fun generate(prompt: String, jsonMode: Boolean = false): String? {
        if (!hasValidKey()) return null
        return withContext(Dispatchers.IO) {
            runCatching {
                api.generateContent(
                    apiKey = apiKey,
                    request = GeminiRequest(
                        contents = listOf(GeminiContent(parts = listOf(GeminiPart(prompt)))),
                        generationConfig = GeminiGenerationConfig(
                            temperature = if (jsonMode) 0.15f else 0.45f,
                            responseMimeType = if (jsonMode) "application/json" else null
                        )
                    )
                ).firstText()
            }.getOrNull()
        }
    }

    private fun <T> resultFrom(text: String?, parse: (String) -> T?, demo: () -> T): AiOutcome<T> {
        if (text != null) {
            val parsed = runCatching { parse(text) }.getOrNull()
            if (parsed != null) return AiOutcome.Live(parsed)
        }
        return AiOutcome.Demo(
            data = demo(),
            reason = if (!hasValidKey()) "Demo AI (add a Gemini API key in local.properties for live answers)"
            else "Gemini unavailable — using offline suggestions"
        )
    }

    // --- 1. Smart Natural-Language Quick-Add ---

    suspend fun parseQuickAdd(input: String): AiOutcome<QuickAddParse> {
        val prompt = """
            You are AuraFlow's structured capture assistant. Parse the user's sentence into zero or more
            concrete items for a personal productivity app. Today's date key is ${DateKeys.today()}.
            Return ONLY valid JSON with this exact shape:
            {"actions":[{"type":"TASK|HABIT|EXPENSE|NOTE","title":"short clean title",
            "amount":0.0,"category":"Food|Transport|Bills|Shopping|Other",
            "dueAtEpochMillis":0,"priority":0,"content":"long text for notes only",
            "tags":["tag"],"emoji":"✨"}],"explanation":"one short sentence"}
            Rules:
            - "spent/paid/bought <amount> on <thing>" => EXPENSE with numeric amount and category.
            - "remind me to ...", "todo ...", "need to ..." => TASK with priority 2 if urgent else 1.
            - "every day/daily/habit ..." => HABIT with a fitting emoji.
            - "note/idea/remember that ..." => NOTE with full content.
            - Resolve relative dates like today, tomorrow, next week, "at 4pm" into dueAtEpochMillis.
            - Omit fields that do not apply. Keep titles concise and imperative.
            User input: ${input.replace("\"", "\\\"")}
        """.trimIndent()

        return resultFrom(
            text = generate(prompt, jsonMode = true),
            parse = { json -> parseQuickAddJson(json) },
            demo = { LocalBrain.parseQuickAdd(input) }
        )
    }

    private fun parseQuickAddJson(json: String): QuickAddParse? {
        val root = JsonParser.parseString(json.extractJsonObject()).asJsonObject
        val actions = root.getAsJsonArray("actions") ?: return null
        val parsed = mutableListOf<ParsedAction>()
        for (element in actions) {
            val obj = element.asJsonObject
            val type = runCatching { CreatedItemType.valueOf(obj.get("type").asString.uppercase()) }
                .getOrDefault(CreatedItemType.TASK)
            val title = obj.string("title")?.ifBlank { null } ?: continue
            parsed += ParsedAction(
                type = type,
                title = title,
                amount = obj.double("amount"),
                category = obj.string("category"),
                dueAt = obj.long("dueAtEpochMillis")?.takeIf { it > 0 },
                priority = obj.int("priority")?.coerceIn(0, 2),
                content = obj.string("content"),
                tags = obj.stringArray("tags"),
                emoji = obj.string("emoji")
            )
        }
        if (parsed.isEmpty()) return null
        return QuickAddParse(
            actions = parsed,
            explanation = root.string("explanation")
                ?: "Parsed ${parsed.size} item${if (parsed.size == 1) "" else "s"} from your text."
        )
    }

    // --- 2. AI Daily Briefing ---

    suspend fun dailyBriefing(snapshot: AuraSnapshot): AiOutcome<List<String>> {
        val prompt = """
            You are AuraFlow's calm, concise daily briefing assistant. Using the user's local data below,
            write exactly 3 short bullets (each under 22 words, no markdown headers, no numbering):
            1) today's priority focus, 2) habit streaks / momentum, 3) spending awareness.
            Be specific with names and numbers. Return ONLY a JSON array of 3 strings.
            DATA:
            ${snapshot.toAiContext()}
        """.trimIndent()
        return resultFrom(
            text = generate(prompt, jsonMode = true),
            parse = { json -> parseStringArray(json)?.take(3)?.takeIf { it.size == 3 } },
            demo = { LocalBrain.dailyBriefing(snapshot) }
        )
    }

    // --- 3. Smart Task Breakdown ---

    suspend fun breakDownTask(title: String, notes: String): AiOutcome<List<String>> {
        val prompt = """
            Break this task into 3 to 5 concrete, actionable subtasks. Each should start with a verb,
            be under 12 words, and be independently checkable. Return ONLY a JSON array of strings.
            Task: $title
            Notes: ${notes.ifBlank { "none" }}
        """.trimIndent()
        return resultFrom(
            text = generate(prompt, jsonMode = true),
            parse = { json -> parseStringArray(json)?.take(5)?.takeIf { it.size >= 3 } },
            demo = { LocalBrain.breakDownTask(title) }
        )
    }

    // --- 4. Note Summarizer & Weekly Insights ---

    suspend fun summarizeNote(title: String, content: String): AiOutcome<List<String>> {
        val prompt = """
            Summarize this note into 3 to 5 crisp bullet points. Return ONLY a JSON array of strings,
            each under 20 words, preserving key decisions, ideas, and action items.
            Title: $title
            Content: ${content.take(4000)}
        """.trimIndent()
        return resultFrom(
            text = generate(prompt, jsonMode = true),
            parse = { json -> parseStringArray(json)?.takeIf { it.isNotEmpty() } },
            demo = { LocalBrain.summarizeNote(content) }
        )
    }

    suspend fun weeklyInsights(snapshot: AuraSnapshot): AiOutcome<List<String>> {
        val prompt = """
            Give 3 brief, encouraging coaching bullets about this week's spending and habit consistency,
            referencing real categories and streaks from the data. Return ONLY a JSON array of 3 strings,
            each under 22 words.
            DATA:
            ${snapshot.toAiContext()}
        """.trimIndent()
        return resultFrom(
            text = generate(prompt, jsonMode = true),
            parse = { json -> parseStringArray(json)?.take(3)?.takeIf { it.size == 3 } },
            demo = { LocalBrain.weeklyInsights(snapshot) }
        )
    }

    // --- AI Hub chat ---

    suspend fun chat(message: String, snapshot: AuraSnapshot): AiOutcome<ChatReply> {
        val prompt = """
            You are AuraFlow, a warm, concise offline-first productivity assistant.
            Use the user's real local data below to answer in at most 4 short sentences.
            If the user asks to create an item ("add", "remind me", "spent ... on", "create a habit/note"),
            ALSO return structured actions.
            Return ONLY valid JSON:
            {"text":"your helpful reply","actions":[{"type":"TASK|HABIT|EXPENSE|NOTE","title":"...",
            "amount":0.0,"category":"Food|Transport|Bills|Shopping|Other","dueAtEpochMillis":0,
            "content":"...","tags":[],"emoji":"✨"}]}
            Use an empty actions array when no creation is requested. Today: ${DateKeys.today()}.
            DATA:
            ${snapshot.toAiContext()}
            USER: ${message.replace("\"", "\\\"")}
        """.trimIndent()

        return resultFrom(
            text = generate(prompt, jsonMode = true),
            parse = { json -> parseChatJson(json) },
            demo = { LocalBrain.chat(message, snapshot) }
        )
    }

    private fun parseChatJson(json: String): ChatReply? {
        val root = JsonParser.parseString(json.extractJsonObject()).asJsonObject
        val text = root.string("text") ?: return null
        val actions = mutableListOf<ParsedAction>()
        root.getAsJsonArray("actions")?.forEach { el ->
            val obj = el.asJsonObject
            val type = runCatching { CreatedItemType.valueOf(obj.get("type").asString.uppercase()) }
                .getOrDefault(CreatedItemType.TASK)
            val title = obj.string("title") ?: return@forEach
            actions += ParsedAction(
                type = type,
                title = title,
                amount = obj.double("amount"),
                category = obj.string("category"),
                dueAt = obj.long("dueAtEpochMillis")?.takeIf { it > 0 },
                content = obj.string("content"),
                tags = obj.stringArray("tags"),
                emoji = obj.string("emoji")
            )
        }
        return ChatReply(text, actions)
    }

    // --- JSON helpers ---

    private fun String.extractJsonObject(): String {
        val start = indexOf('{')
        val end = lastIndexOf('}')
        return if (start >= 0 && end > start) substring(start, end + 1) else this
    }

    private fun parseStringArray(json: String): List<String>? {
        val start = json.indexOf('[')
        val end = json.lastIndexOf(']')
        if (start < 0 || end <= start) return null
        val array = JsonParser.parseString(json.substring(start, end + 1)).asJsonArray
        return array.mapNotNull { runCatching { it.asString }.getOrNull() }.filter { it.isNotBlank() }
    }

    private fun JsonObject.string(key: String): String? =
        get(key)?.takeUnless { it.isJsonNull }?.runCatching { asString }?.getOrNull()

    private fun JsonObject.double(key: String): Double? =
        get(key)?.takeUnless { it.isJsonNull }?.runCatching { asDouble }?.getOrNull()

    private fun JsonObject.long(key: String): Long? =
        get(key)?.takeUnless { it.isJsonNull }?.runCatching { asLong }?.getOrNull()

    private fun JsonObject.int(key: String): Int? =
        get(key)?.takeUnless { it.isJsonNull }?.runCatching { asInt }?.getOrNull()

    private fun JsonObject.stringArray(key: String): List<String> =
        getAsJsonArray(key)?.mapNotNull { runCatching { it.asString }.getOrNull() } ?: emptyList()
}

/** Deterministic offline intelligence used when no Gemini key is configured. */
private object LocalBrain {

    private val amountRegex = Regex(
        "(?:(?:[$€£₹]|\\b(?:usd|pkr|eur|gbp)\\b)\\s*(\\d[\\d,]*(?:\\.\\d{1,2})?))|(?<![\\w.])(\\d[\\d,]*(?:\\.\\d{1,2})?)(?![\\w.])",
        RegexOption.IGNORE_CASE
    )
    private val timeRegex = Regex("\\bat\\s*(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?\\b", RegexOption.IGNORE_CASE)

    fun parseQuickAdd(input: String): QuickAddParse {
        val segments = input.split(
            Regex(
                "(?:\\s+\\band\\s+(?=(?:spent|spend|paid|bought|purchased|remind|remember|add|create|note|todo|habit|buy|call|email|send|pay|book|finish)\\b))|[;\\n]",
                RegexOption.IGNORE_CASE
            )
        ).map { it.trim() }.filter { it.isNotBlank() }

        val actions = segments.mapNotNull { parseSegment(it) }
        val explanation = if (actions.isEmpty())
            "Couldn't detect a structured item — try starting with \"Remind me to…\" or \"Spent 500 on…\"."
        else "Captured ${actions.size} item${if (actions.size == 1) "" else "s"} with the offline assistant."
        return QuickAddParse(actions, explanation)
    }

    private fun parseSegment(raw: String): ParsedAction? {
        val lower = raw.lowercase(Locale.US)
        val amountMatch = amountRegex.find(raw)
        val amount = amountMatch?.let { (it.groupValues[1].ifBlank { it.groupValues[2] }).replace(",", "").toDoubleOrNull() }
        val dueAt = extractDueDate(raw)
        val category = guessCategory(lower)

        val isExpense = Regex("\\b(spent|spend|paid|bought|purchased|cost|expense|bill)\\b", RegexOption.IGNORE_CASE)
            .containsMatchIn(lower)
        val isHabit = Regex("\\b(habit|every day|daily|each morning|each night|every morning|every evening|workout|meditate|journal|drink water)\\b", RegexOption.IGNORE_CASE)
            .containsMatchIn(lower)
        val isNote = Regex("\\b(note|idea|remember that|jot down|draft note)\\b", RegexOption.IGNORE_CASE)
            .containsMatchIn(lower)
        val isTask = Regex("\\b(remind me to|remember to|to-?do|need to|task|call|email|send|finish|submit|meet|book|review|pay|pick up|prepare)\\b", RegexOption.IGNORE_CASE)
            .containsMatchIn(lower)

        return when {
            isExpense && amount != null -> {
                var title = raw.replace(amountMatch!!.value, "", ignoreCase = false)
                title = title.replace(Regex("(?i)\\b(spent|spend|paid|bought|purchased|on|for|cost)\\b"), "")
                    .replace(Regex("\\s+"), " ").trim(' ', ',', '.', '-', ':')
                ParsedAction(
                    type = CreatedItemType.EXPENSE,
                    title = title.ifBlank { "$category purchase" }.capitalizeFirst(),
                    amount = amount,
                    category = category
                )
            }
            isHabit -> {
                val title = raw.replace(Regex("(?i)\\b(start a habit|new habit|habit to|habit:|every day|daily|each morning|each night|every morning|every evening|add habit|create habit)\\b"), "")
                    .replace(Regex("\\s+"), " ").trim(' ', ',', '.', '-', ':')
                ParsedAction(
                    type = CreatedItemType.HABIT,
                    title = title.ifBlank { "Daily check-in" }.capitalizeFirst(),
                    emoji = guessEmoji(lower)
                )
            }
            isNote -> {
                val title = raw.replace(Regex("(?i)\\b(note:|add note|create note|jot down|idea:)\\b"), "")
                    .trim(' ', ',', '.', '-', ':')
                    .take(44).ifBlank { "Quick note" }.capitalizeFirst()
                ParsedAction(
                    type = CreatedItemType.NOTE,
                    title = title,
                    content = raw,
                    tags = listOf("captured")
                )
            }
            isTask || isExpense -> {
                val title = raw.replace(
                    Regex("(?i)\\b(remind me to|remember to|please|add task|create task|todo|to-do|need to|task:|task to|i need to)\\b"),
                    ""
                ).replace(Regex("\\s+"), " ").trim(' ', ',', '.', '-', ':')
                ParsedAction(
                    type = CreatedItemType.TASK,
                    title = title.ifBlank { raw.take(60) }.capitalizeFirst(),
                    dueAt = dueAt,
                    priority = if (lower.contains("urgent") || lower.contains("asap") || lower.contains("important")) 2 else 1
                )
            }
            else -> null
        }
    }

    private fun extractDueDate(text: String): Long? {
        val lower = text.lowercase(Locale.US)
        val daysFromToday = when {
            "\\btoday\\b".toRegex().containsMatchIn(lower) -> 0
            "\\btomorrow\\b".toRegex().containsMatchIn(lower) -> 1
            "\\bnext week\\b".toRegex().containsMatchIn(lower) -> 7
            "\\bin (\\d+) days?\\b".toRegex().containsMatchIn(lower) ->
                "\\bin (\\d+) days?\\b".toRegex().find(lower)?.groupValues?.get(1)?.toIntOrNull() ?: 1
            else -> null
        }
        val match = timeRegex.find(text)
        var hour = 12
        var minute = 0
        if (match != null) {
            hour = match.groupValues[1].toIntOrNull() ?: 12
            minute = match.groupValues[2].toIntOrNull() ?: 0
            val meridiem = match.groupValues[3].lowercase(Locale.US)
            if (meridiem == "pm" && hour < 12) hour += 12
            if (meridiem == "am" && hour == 12) hour = 0
        }
        return if (daysFromToday != null || match != null) {
            DateKeys.dateMillis(daysFromToday ?: 0, hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        } else null
    }

    private fun guessCategory(lower: String): String = when {
        Regex("\\b(grocer|food|coffee|lunch|dinner|restaurant|snack|market|cafe|bakery|ramen|uber eats)\\b").containsMatchIn(lower) -> "Food"
        Regex("\\b(uber|taxi|fuel|gas|bus|metro|train|parking|transport|flight|ride)\\b").containsMatchIn(lower) -> "Transport"
        Regex("\\b(bill|rent|electric|internet|water|wifi|phone|subscription|utility|insurance)\\b").containsMatchIn(lower) -> "Bills"
        Regex("\\b(shop|clothes|shoes|lamp|gift|electronics|book|marketplace)\\b").containsMatchIn(lower) -> "Shopping"
        else -> "Other"
    }

    private fun guessEmoji(lower: String): String = when {
        lower.contains("workout") || lower.contains("exercise") || lower.contains("gym") -> "🏋️"
        lower.contains("read") -> "📚"
        lower.contains("water") -> "💧"
        lower.contains("meditat") || lower.contains("yoga") -> "🧘"
        lower.contains("journal") || lower.contains("writ") -> "✍️"
        lower.contains("sleep") -> "😴"
        lower.contains("walk") || lower.contains("run") -> "🏃"
        else -> "✨"
    }

    private fun String.capitalizeFirst(): String =
        if (isEmpty()) this else replaceFirstChar { it.uppercaseChar() }

    fun dailyBriefing(snapshot: AuraSnapshot): List<String> {
        val openToday = snapshot.todayTasks.sortedByDescending { it.priority }
        val focus = openToday.firstOrNull()?.title ?: "All of today's tasks are clear — protect time for deep work."
        val bestStreak = snapshot.habitStats.maxByOrNull { it.streak }
        val checked = snapshot.habitStats.count { it.completedToday }
        val category = snapshot.spendingByCategory().maxByOrNull { it.value }
        return listOf(
            "Focus first on $focus${if (openToday.size > 1) " (${openToday.size} open today)." else "."}",
            if (bestStreak != null && bestStreak.streak > 0)
                "${bestStreak.habit.title} is on a ${bestStreak.streak}-day streak; $checked/${snapshot.habitStats.size} habits checked in today."
            else "Check in on your habits today — small streaks start with one tap.",
            if (category != null)
                "Spent ${fmt(snapshot.todaySpend)} today; ${category.key} leads this month at ${fmt(category.value)}."
            else "No spending logged yet today — keep receipts flowing into AuraFlow."
        )
    }

    fun breakDownTask(title: String): List<String> = listOf(
        "Gather the context and materials needed for \"${title.take(42)}\"",
        "Block 25 focused minutes and define what 'done' looks like",
        "Complete the first concrete milestone without interruptions",
        "Review the draft against your quality criteria and fix gaps",
        "Save the result and share or file it where it belongs"
    )

    fun summarizeNote(content: String): List<String> {
        val sentences = content.split(Regex("(?<=[.!?])\\s+|\\n+"))
            .map { it.trim('-', ' ', '\t') }
            .filter { it.length > 12 }
        if (sentences.isEmpty()) return listOf(content.trim().ifBlank { "This note is empty." })
        return sentences.take(4).map { if (it.length > 110) it.take(107).trimEnd() + "…" else it }
    }

    fun weeklyInsights(snapshot: AuraSnapshot): List<String> {
        val spending = snapshot.spendingByCategory()
        val top = spending.maxByOrNull { it.value }
        val avgHabit = snapshot.habitStats.map { it.completionRate }.average().toFloat()
        val best = snapshot.habitStats.maxByOrNull { it.streak }
        return listOf(
            if (top != null) "${top.key} is your largest monthly category at ${fmt(top.value)} — set a gentle cap there."
            else "Log a few expenses to unlock personalized spending coaching.",
            if (best != null) "Keep protecting your ${best.habit.title} streak (${best.streak} days) — consistency compounds."
            else "Pick one small habit to anchor your mornings this week.",
            "You're completing ${(avgHabit * 100).toInt()}% of habit check-ins over the last 7 days; aim for +1 day each week."
        )
    }

    fun chat(message: String, snapshot: AuraSnapshot): ChatReply {
        val lower = message.lowercase(Locale.US)
        return when {
            Regex("\\b(spend|spending|money|expense|budget|cost)\\b").containsMatchIn(lower) -> {
                val lines = snapshot.spendingByCategory().entries.sortedByDescending { it.value }.take(3)
                    .joinToString(", ") { "${it.key} ${fmt(it.value)}" }
                ChatReply(
                    "This month you've spent ${fmt(snapshot.monthSpend)} and ${fmt(snapshot.todaySpend)} today. " +
                        (if (lines.isBlank()) "No categories logged yet." else "Top categories: $lines.") +
                        " Try reviewing the largest category before your next purchase."
                )
            }
            Regex("\\b(habit|streak|routine)\\b").containsMatchIn(lower) -> {
                val summary = snapshot.habitStats.sortedByDescending { it.streak }.take(3)
                    .joinToString("; ") { "${it.habit.title} (${it.streak}d)" }
                ChatReply(
                    "Today ${snapshot.habitStats.count { it.completedToday }} of ${snapshot.habitStats.size} habits are checked in. " +
                        (if (summary.isBlank()) "Add a habit to start a streak." else "Strongest streaks: $summary.")
                )
            }
            Regex("\\b(plan|prioriti|today|focus|schedule)\\b").containsMatchIn(lower) -> {
                val names = snapshot.todayTasks.sortedByDescending { it.priority }.take(3)
                    .joinToString(", ") { it.title }
                ChatReply(
                    "You have ${snapshot.todayTasks.size} open tasks due today" +
                        (if (names.isBlank()) " — your slate is clear." else ". Start with: $names.") +
                        " Batch the highest-priority item into one uninterrupted 45-minute block."
                )
            }
            Regex("\\b(summar|note|recap)\\b").containsMatchIn(lower) -> {
                val longest = snapshot.notes.maxByOrNull { it.content.length }
                if (longest == null) ChatReply("You don't have any notes to summarize yet.")
                else ChatReply(
                    "Summary of \"${longest.title}\":\n" +
                        summarizeNote(longest.content).joinToString("\n") { "• $it" }
                )
            }
            Regex("\\b(add|create|remind|spent|paid|bought|note:|todo)\\b").containsMatchIn(lower) -> {
                val parsed = parseQuickAdd(message)
                val data = when (parsed) {
                    is AiOutcome.Live -> parsed.data
                    is AiOutcome.Demo -> parsed.data
                    is AiOutcome.Error -> QuickAddParse(emptyList(), "Nothing to create.")
                }
                ChatReply(
                    if (data.actions.isEmpty()) data.explanation
                    else "${data.explanation} Review the confirmation card below to keep or undo.",
                    actions = data.actions
                )
            }
            else -> ChatReply(
                "Here's your snapshot: ${snapshot.tasks.count { !it.isCompleted }} open tasks, " +
                    "${snapshot.habitStats.maxByOrNull { it.streak }?.streak ?: 0}-day top habit streak, " +
                    "and ${fmt(snapshot.todaySpend)} spent today. Ask me to plan your day, analyze spending, " +
                    "check streaks, or turn a sentence into items."
            )
        }
    }

    private fun fmt(amount: Double): String = String.format(Locale.US, "%.2f", amount)
}
