# Step 1: Read the model's reply (15 min)

Gemma answers with one JSON object, `{"tool": ...}` or `{"answer": ...}`. Small models often wrap it
in ```json fences or chat around it. Write the function that finds the JSON anyway.

**File:** `app/src/main/java/com/example/ember/ai/JournalAgent.kt`, `parseJson`, TODO (1.1)
**Done when:** `./gradlew :app:testDemoDebugUnitTest --tests "*Step1*"` passes.
**Stuck?** `git checkout step-1-done`

## AI prompt
```
Context: attach (or paste) app/src/main/java/com/example/ember/ai/JournalAgent.kt and AGENTS.md.

Task: implement only the body of `parseJson(text: String): JSONObject?` in the companion object of
JournalAgent, at TODO (1.1). The model's reply may contain chatter or ```json fences around one
JSON object. Find the first '{' and the last '}'. If either is missing, or '}' comes before '{',
return null. Otherwise parse the substring from '{' to '}' inclusive with org.json.JSONObject,
and return null if parsing throws (use runCatching).

Rules: do not change the signature or any other code. No new imports or libraries.
About 4 lines. Replace "TODO (1.1)" with "DONE (1.1)".

Done when: ./gradlew :app:testDemoDebugUnitTest --tests "*Step1*" passes.
```
