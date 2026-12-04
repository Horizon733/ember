# Step 3: The agent loop (25 min)

This is the "agentic" part: ask the model, and if it wants a tool, run it, send the result back,
and ask again, at most MAX_STEPS times. Includes two guards small models need: a tool that wasn't
offered, and the same call repeated forever.

**File:** `app/src/main/java/com/example/ember/ai/JournalAgent.kt`, inside `repeat(MAX_STEPS)` in `runLoop`, TODO (3.1)–(3.3)
**Done when:** in the app, Ask "Remind me to call mom at 8pm" shows the add_reminder step and a reminder appears in Tasks.
Recording a journal entry that says "I need to buy milk" adds a task.
**Stuck?** `git checkout step-3-done`

## AI prompt
```
Context: attach (or paste) app/src/main/java/com/example/ember/ai/JournalAgent.kt and AGENTS.md.

Task: implement only the body of `repeat(MAX_STEPS) { ... }` in `runLoop`, at TODO (3.1)–(3.3).
Variables already in scope: conversation, message (var, starts as the goal), actionResults,
callsMade, allowActions, stopAfterFirstAction. Use existing helpers: parseJson, checkClaims,
visibleTools, callTool, NO_CHANGE, AgentEvent.Answer.

3.1 var reply = conversation.ask(message); var json = parseJson(reply).
    If json is null, ask once more with "Reply with only the JSON object." and parse again.
3.2 val answer = json?.optString("answer").orEmpty(). If json is null, or answer is not blank,
    or json has no "tool": emit(AgentEvent.Answer(checkClaims(answer.ifBlank { reply }, actionResults)))
    and return@withConversation.
3.3 val name = json.optString("tool").
    - If name is not among visibleTools(allowActions) names: set message to
      That tool isn't available here. Reply with {"answer": "..."} using only the facts above.
      and return@repeat.
    - val args = json.optJSONObject("args") ?: JSONObject()
    - If callsMade.add("$name $args") returns false (a repeat): emit
      AgentEvent.Answer(actionResults.joinToString("\n").ifBlank { NO_CHANGE }) and return@withConversation.
    - val result = callTool(name, args). If name starts with "add_": add result to actionResults,
      and if stopAfterFirstAction, emit AgentEvent.Answer(result) and return@withConversation.
    - message = "Tool result for $name:\n$result"
Add a one-line comment above each part saying what it does.

Rules: change nothing outside the repeat block. No new imports or helpers. About 30 lines.
Replace "TODO" with "DONE" in the comments.

Done when: ./gradlew :app:compileDemoDebugKotlin succeeds, then try it in the app.
```
