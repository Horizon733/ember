package com.example.ember.ai

import com.example.ember.data.model.JournalEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/** What the agent is doing, step by step — the UI shows these so the audience can see it think. */
sealed interface AgentEvent {
    data class UsingTool(val tool: String, val args: String) : AgentEvent
    data class ToolResult(val tool: String, val result: String) : AgentEvent
    data class Answer(val text: String) : AgentEvent
}

/**
 * The agent loop. That's the whole "agentic" part:
 *
 *   1. Gather context: we run the read-only tools ourselves FIRST and put the results in the prompt,
 *      trimmed to fit the model's context window. (Small models are bad at deciding *when* to look
 *      things up — so we don't make them decide.)
 *   2. The model replies with ONE JSON object:
 *        {"tool": "...", "args": {...}}   → we run that tool, send back the result, repeat
 *        {"answer": "..."}                → done
 *   3. Stop after [MAX_STEPS] so a confused model can't loop forever.
 *   4. Check the answer: a model may only claim an action that a tool really did ([checkClaims]).
 */
@Singleton
class JournalAgent @Inject constructor(
    private val engine: GemmaEngine,
    private val tools: AgentTools,
    private val modelManager: ModelManager
) {
    val isReady: Boolean get() = engine.isModelAvailable

    private val model: EdgeModel get() = modelManager.selected.value

    /** "Ask your journal" — answer a question, grounded in the user's own entries and tasks. */
    fun ask(question: String): Flow<AgentEvent> = flow {
        // Step 1: look things up before asking the model.
        val day = WhenParser.parseDay(question)
        val context = if (day != null) {
            // Question about one day ("14th dec", "tomorrow")? Code works out the date and gives the model
            // ONLY that day's agenda. Any date works, and tiny models aren't distracted by everything else.
            callTool("day_agenda", JSONObject().put("date", day.toString())).fit(model.contextChars)
        } else {
            val budget = model.contextChars / 4   // general question: four sections, equal share each
            buildString {
                appendLine("Open tasks:\n" + callTool("list_tasks", JSONObject()).fit(budget))
                appendLine("Calendar, next 7 days:\n" + callTool("calendar_events", JSONObject().put("days", 7)).fit(budget))
                appendLine("Journal entries, last 7 days:\n" + callTool("recent_entries", JSONObject().put("days", 7)).fit(budget))
                appendLine("Entries matching the question:\n" + callTool("search_journal", JSONObject().put("query", question)).fit(budget))
            }
        }
        // Step 2: let the model answer — and only offer action tools if the user actually asked for an action.
        runLoop(
            goal = "What you know from my journal:\n$context\nMy question: $question",
            allowActions = ACTION_INTENT.containsMatchIn(question),
            userText = question,
            stopAfterFirstAction = true   // one request = one action; don't let the model repeat it
        )
    }

    /** After a new entry is saved: pull out tasks & reminders, then give a one-line reflection. */
    fun processEntry(entry: JournalEntry): Flow<AgentEvent> = flow {
        runLoop(
            goal = """
                |I just wrote this journal entry:
                |"${entry.transcript.fit(model.contextChars)}"
                |
                |If it mentions something I need to do, save it with add_task.
                |If it mentions something at a specific time, use add_reminder.
                |Only save what I actually said. If nothing is actionable, save nothing.
                |When finished, answer with one short, kind sentence about the entry.
            """.trimMargin(),
            entryId = entry.id,
            allowActions = true
        )
    }

    private suspend fun FlowCollector<AgentEvent>.runLoop(
        goal: String,
        allowActions: Boolean,
        entryId: String? = null,
        userText: String? = null,
        stopAfterFirstAction: Boolean = false
    ) {
        val actionResults = mutableListOf<String>()   // what add_task / add_reminder really returned
        val callsMade = mutableSetOf<String>()        // "tool + args" already run, to catch repeats
        // The worked example is about adding a reminder — only show it when adding is on the table,
        // otherwise small models copy it ("Call Sam") into unrelated answers.
        val examples = if (allowActions) examples() else emptyList()
        try {
            engine.withConversation(systemPrompt(allowActions), examples) { conversation ->
                // Set and cleared *inside* the conversation: the engine runs one at a time, so no
                // other run can see (or wipe) these values.
                tools.currentEntryId = entryId
                tools.userText = userText
                try {
                    var message = goal
                    repeat(MAX_STEPS) {
                        // TODO (3.1) Ask: reply = conversation.ask(message), json = parseJson(reply).
                        //            json is null? Nudge once with "Reply with only the JSON object."
                        //            and parse again.
                        // TODO (3.2) Done: json is null, has a non-blank "answer", or has no "tool"?
                        //            emit(AgentEvent.Answer(checkClaims(answer or reply, actionResults)))
                        //            and return@withConversation.
                        // TODO (3.3) Tool: name = "tool", args = "args" (or an empty JSONObject).
                        //            - name not in visibleTools(allowActions)? Tell the model the tool isn't
                        //              available and return@repeat.
                        //            - same "$name $args" already in callsMade? It's looping: emit the joined
                        //              actionResults (or NO_CHANGE) and return@withConversation.
                        //            - result = callTool(name, args). For "add_" tools add it to actionResults,
                        //              and if stopAfterFirstAction emit it as the answer and return.
                        //            - next message = "Tool result for $name:\n$result"   (≈ 30 lines in total)
                        //            Using AI? Paste the prompt in workshop/step-3-agent-loop.md
                    }
                    // Out of steps: report what really happened instead of a guess.
                    emit(AgentEvent.Answer(actionResults.lastOrNull() ?: "I couldn't finish that — try asking more simply."))
                } finally {
                    tools.currentEntryId = null
                    tools.userText = null
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // e.g. the prompt didn't fit a small model's context window.
            emit(AgentEvent.Answer(actionResults.lastOrNull() ?: "That was too much for ${model.label}. Try a shorter question or a bigger model."))
        }
    }

    /**
     * Which tools the model is offered:
     *  - action tools (add_*) only when the user asked for an action,
     *  - small models get no lookup tools (lookups were already done for them).
     */
    private fun visibleTools(allowActions: Boolean): List<AgentTool> = tools.all.filter { tool ->
        val isAction = tool.name.startsWith("add_")
        if (isAction) allowActions else !model.compact
    }

    private fun systemPrompt(allowActions: Boolean): String = buildString {
        val now = LocalDateTime.now()
        appendLine("You are Ember, a private journaling assistant running offline on the user's phone.")
        // Spelled out in the tools' own format so small models get reminder dates right.
        appendLine("Now: ${now.format(NOW_FORMAT)} (${now.dayOfWeek}). Tomorrow: ${now.toLocalDate().plusDays(1)}.")
        appendLine()
        val offered = visibleTools(allowActions)
        if (offered.isNotEmpty()) {
            appendLine("Tools:")
            offered.forEach { appendLine("- ${it.description}") }
            appendLine()
            appendLine("Reply with exactly ONE JSON object and nothing else:")
            appendLine("""{"tool": "<name>", "args": {...}}  to use a tool, or""")
            appendLine("""{"answer": "<reply to the user>"}  when you are done.""")
        } else {
            appendLine("""Reply with exactly ONE JSON object and nothing else: {"answer": "<reply to the user>"}""")
        }
        appendLine()
        // Grounding rules — the prompt half of the anti-hallucination story (checkClaims is the code half).
        appendLine("Rules:")
        appendLine("- Use ONLY facts from the message and tool results. Never invent entries, dates or events.")
        appendLine("- If the answer is not there, say: \"I couldn't find that in your journal.\"")
        appendLine("- You can only ADD tasks and reminders. You cannot update or delete anything.")
        appendLine("- Only say something was saved if a tool result says so.")
        append("- Summarise in your own words, 1-3 short sentences, speaking to the user as \"you\".")
    }

    /** One worked example (user → model turns). Small models copy examples far better than they follow rules. */
    private fun examples(): List<Pair<String, String>> {
        val tomorrow = LocalDate.now().plusDays(1)
        return listOf(
            "Remind me to call Sam tomorrow at 9am" to
                """{"tool": "add_reminder", "args": {"title": "Call Sam", "time": "tomorrow 9am"}}""",
            "Tool result for add_reminder:\nReminder set: Call Sam at $tomorrow 09:00" to
                """{"answer": "Done — I'll remind you to call Sam tomorrow at 9."}"""
        )
    }

    /** Cut text to [max] characters so the prompt fits the model's context window. */
    private fun String.fit(max: Int): String = if (length <= max) this else take(max) + "…"

    /** Runs one tool and reports it to the UI. */
    private suspend fun FlowCollector<AgentEvent>.callTool(name: String, args: JSONObject): String {
        // Show what will really be used. If code corrected the model (e.g. a time), say so openly.
        val used = tools.resolvedArgs(args)
        val fixes = listOf("time", "due").filter { args.has(it) && args.optString(it) != used.optString(it) }
            .joinToString { "model said \"${args.optString(it)}\"" }
        emit(AgentEvent.UsingTool(name, used.toString() + if (fixes.isNotEmpty()) "  ($fixes)" else ""))
        val result = tools.all.firstOrNull { it.name == name }?.run?.invoke(args)
            ?: "Error: unknown tool '$name'."
        emit(AgentEvent.ToolResult(name, result))
        return result
    }

    companion object {
        /** Small models sometimes wrap JSON in ```json fences or add chatter — grab the {...} part. */
        internal fun parseJson(text: String): JSONObject? {
            // TODO (1.1) Find the first '{' and the last '}' in text.
            //            No pair, or '}' before '{'? Return null.
            //            Otherwise parse what's between (inclusive) with JSONObject;
            //            if that throws, return null.  (≈ 4 lines)
            //            Using AI? Paste the prompt in workshop/step-1-read-reply.md
            return null
        }

        /**
         * Anti-hallucination guard. Models love to say "Done, I've set it!" even when nothing happened.
         * If the answer claims an action but no tool actually succeeded, we show the real tool result instead.
         */
        internal fun checkClaims(answer: String, actionResults: List<String>): String {
            // TODO (4.1) succeeded = the actionResults that start with "Saved task" or "Reminder set".
            // TODO (4.2) Answer claims an update/delete (UPDATE_CLAIM)? We have no such tools:
            //            return the succeeded results joined by "\n" (or all results if none
            //            succeeded), and NO_CHANGE if that is blank.
            // TODO (4.3) Answer claims an action (ACTION_CLAIM) but nothing succeeded?
            //            Return the last action result, or NO_CHANGE if there is none.
            //            Otherwise return the answer unchanged.  (≈ 8 lines in total)
            //            Using AI? Paste the prompt in workshop/step-4-check-claims.md
            return answer
        }

        private const val MAX_STEPS = 4
        private const val NO_CHANGE = "I didn't change anything — I can only add tasks and reminders."
        private val NOW_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        /** Words that mean "do something", not "tell me something". Only then are add_* tools offered. */
        private val ACTION_INTENT = Regex(
            "(?i)\\b(remind|reminder|add|task|todo|to-do|need to|have to|don't forget|schedule|note down|save)\\b"
        )
        // Only first-person claims count ("I've set…", "Done —"); "you set goals" in a summary is fine.
        private val ACTION_CLAIM = Regex(
            "(?i)(^\\s*done\\b|\\b(i've|i have|i'll|i will|i)\\s+(set|add|added|save|saved|schedule|scheduled|create|created|remind))"
        )
        private val UPDATE_CLAIM = Regex(
            "(?i)\\b(i've|i have|i'll|i will|i)\\s+(update|updated|change|changed|move|moved|delete|deleted|remove|removed|reschedule|rescheduled)"
        )
    }
}
