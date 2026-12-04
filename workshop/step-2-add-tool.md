# Step 2: Give the model a tool (15 min)

A tool is a name, a one-line description the model reads, and a Kotlin function. The model only
*asks* for a reminder; your code checks the time and saves it. Write the `add_reminder` tool.

**File:** `app/src/main/java/com/example/ember/ai/AgentTools.kt`, `add_reminder`, TODO (2.1)–(2.2)
**Done when:** the app builds, and after step 3 "Remind me to call mom at 8pm" in Ask creates a reminder.
**Stuck?** `git checkout step-2-done`

## AI prompt
```
Context: attach (or paste) app/src/main/java/com/example/ember/ai/AgentTools.kt and AGENTS.md.

Task: implement only the body of the "add_reminder" AgentTool lambda, at TODO (2.1) and (2.2).
- title = args.optString("title").trim()
- time = whenFrom(args.optString("time")). If null, return
  "Error: time must include a time of day, like \"tomorrow 9am\" or \"6pm\"."
  (use return@AgentTool).
- If time is before Instant.now(), return "Error: that time is in the past."
- Save with tasks.add(Task(title = title, dueAt = time, isReminder = true, sourceEntryId = currentEntryId)).
- Return "Reminder set: $title at ${time.format()}" if add() returned true,
  otherwise "Reminder already exists: $title".
The returned text is what the model reads back, so keep these strings exact.

Rules: do not change the tool's name, description or any other tool. No new imports.
About 6 lines. Replace "TODO" with "DONE" in the two comments.

Done when: ./gradlew :app:compileDemoDebugKotlin succeeds.
```
