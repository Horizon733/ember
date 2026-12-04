package com.example.ember.ai

import com.example.ember.data.calendar.CalendarRepository
import com.example.ember.data.model.JournalEntry
import com.example.ember.data.model.Task
import com.example.ember.data.repository.JournalRepository
import com.example.ember.data.repository.TaskRepository
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * A tool is just: a name, a one-line description the model reads, and a Kotlin function.
 * The function gets the model's JSON arguments and returns plain text the model reads back.
 */
class AgentTool(
    val name: String,
    val description: String,
    val run: suspend (args: JSONObject) -> String
)

/** Every tool the agent can use. All of them run locally against Room — no network. */
@Singleton
class AgentTools @Inject constructor(
    private val journal: JournalRepository,
    private val tasks: TaskRepository,
    private val calendar: CalendarRepository
) {
    /** Set by the agent so tasks created while processing an entry link back to it. */
    var currentEntryId: String? = null

    /**
     * The user's own request ("Remind me to call mom at 8pm"), set for direct Ask requests.
     * If it contains a time we trust it over the model's copy — small models mangle times.
     */
    var userText: String? = null

    private fun whenFrom(modelText: String): Instant? =
        userText?.let { parseTime(it) } ?: parseTime(modelText)

    /**
     * The arguments as they will really be used: time fields resolved to the exact date-time.
     * The UI shows these (not the model's raw guess), so the steps never contradict what was saved.
     */
    fun resolvedArgs(args: JSONObject): JSONObject {
        val resolved = JSONObject(args.toString())
        for (key in listOf("time", "due")) {
            val raw = args.optString(key).takeIf { it.isNotBlank() } ?: continue
            whenFrom(raw)?.let { resolved.put(key, it.format()) }
        }
        return resolved
    }

    val all: List<AgentTool> = listOf(
        AgentTool(
            name = "day_agenda",
            description = """day_agenda(date): everything on one day — calendar events and tasks. Example args: {"date": "2026-12-14"}"""
        ) { args ->
            val date = runCatching { java.time.LocalDate.parse(args.optString("date")) }.getOrNull()
                ?: return@AgentTool "Error: date must look like 2026-12-14."
            // Calendar-synced tasks mirror events, so skip those to avoid listing the same thing twice.
            val events = calendar.eventsOn(date)
            val ownTasks = tasks.getTasksOn(date).filter { it.calendarKey == null }
            val lines = events.map { "- ${it.title} (${if (it.allDay) "all day" else it.start.format().takeLast(5)}, calendar)" } +
                ownTasks.map { "- ${it.title} (${it.dueAt?.format()?.takeLast(5)}, ${if (it.isReminder) "reminder" else "task"}${if (it.isDone) ", done" else ""})" }
            if (lines.isEmpty()) "Nothing on $date." else "On $date:\n" + lines.joinToString("\n")
        },

        AgentTool(
            name = "calendar_events",
            description = """calendar_events(days): meetings and events from the phone's calendar for the next N days. Example args: {"days": 3}"""
        ) { args ->
            if (!calendar.hasPermission) return@AgentTool "Calendar access not granted."
            val events = calendar.upcomingEvents(args.optLong("days", 7).coerceIn(1, 30))
            if (events.isEmpty()) "No upcoming events." else events.joinToString("\n") {
                "- ${it.title} (${if (it.allDay) "all day " + it.start.format().take(10) else it.start.format()})"
            }
        },

        AgentTool(
            name = "search_journal",
            description = """search_journal(query): find journal entries about a topic. Example args: {"query": "work stress"}"""
        ) { args ->
            val found = journal.searchOnce(args.optString("query"))
            if (found.isEmpty()) "No entries found." else found.joinToString("\n") { it.asLine() }
        },

        AgentTool(
            name = "recent_entries",
            description = """recent_entries(days): journal entries from the last N days. Example args: {"days": 7}"""
        ) { args ->
            val found = journal.getRecentOnce(args.optLong("days", 7).coerceIn(1, 90))
            if (found.isEmpty()) "No entries in that period." else found.joinToString("\n") { it.asLine() }
        },

        AgentTool(
            name = "list_tasks",
            description = """list_tasks(): the user's open tasks and reminders. Example args: {}"""
        ) { _ ->
            val open = tasks.getOpenTasks()
            if (open.isEmpty()) "No open tasks." else open.joinToString("\n") { "- ${it.title}${it.dueAt?.let { d -> " (due ${d.format()})" } ?: ""}" }
        },

        AgentTool(
            name = "add_task",
            description = """add_task(title, due?): save a to-do. "due" is optional; copy it as the user said it. Example args: {"title": "Call mom", "due": "friday 6pm"}"""
        ) { args ->
            val title = args.optString("title").trim()
            if (title.isEmpty()) return@AgentTool "Error: title is required."
            val due = args.optString("due").takeIf { it.isNotBlank() }?.let { whenFrom(it) ?: return@AgentTool "Error: due must include a time, like \"tomorrow 6pm\"." }
            // User said "remind me … at 7pm" but the model picked add_task? Still make it a reminder.
            val wantsReminder = due != null && userText?.contains("remind", ignoreCase = true) == true
            val saved = tasks.add(Task(title = title, dueAt = due, isReminder = wantsReminder, sourceEntryId = currentEntryId))
            when {
                !saved -> "Task already exists: $title"
                wantsReminder -> "Reminder set: $title at ${due!!.format()}"
                else -> "Saved task: $title"
            }
        },

        AgentTool(
            name = "add_reminder",
            description = """add_reminder(title, time): notify the user. Copy the time exactly as the user said it. Example args: {"title": "Take medicine", "time": "tomorrow 9am"}"""
        ) { args ->
            // TODO (2.1) title = args "title", trimmed. time = whenFrom(args "time").
            //            time is null? Return "Error: time must include a time of day, like \"tomorrow 9am\" or \"6pm\"."
            //            time is in the past? Return "Error: that time is in the past."
            // TODO (2.2) Save Task(title, dueAt = time, isReminder = true, sourceEntryId = currentEntryId)
            //            with tasks.add(). Return "Reminder set: $title at ${time.format()}",
            //            or "Reminder already exists: $title" if add() returned false.  (≈ 6 lines)
            //            Using AI? Paste the prompt in workshop/step-2-add-tool.md
            "Error: add_reminder isn't built yet."
        }
    )

    // --- small helpers ---

    private fun JournalEntry.asLine(): String =
        "[${createdAt.format()}] ${transcript.take(300).replace("\n", " ")}"

    private fun Instant.format(): String = TIME_FORMAT.format(atZone(ZoneId.systemDefault()))

    /** The model passes the user's own words ("tomorrow 9am"); code does the date maths — see [WhenParser]. */
    private fun parseTime(text: String): Instant? =
        WhenParser.parse(text)?.atZone(ZoneId.systemDefault())?.toInstant()

    companion object {
        val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    }
}
