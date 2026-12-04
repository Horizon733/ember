# Step 4: Stop hallucinations (15 min)

Models love saying "Done, I've set it!" when the tool actually failed. The prompt asks them not to;
this function makes sure: an answer may only claim an action that a tool really did.

**File:** `app/src/main/java/com/example/ember/ai/JournalAgent.kt`, `checkClaims`, TODO (4.1)–(4.3)
**Done when:** `./gradlew :app:testDemoDebugUnitTest --tests "*Step4*"` passes.
**Stuck?** `git checkout step-4-done`

## AI prompt
```
Context: attach (or paste) app/src/main/java/com/example/ember/ai/JournalAgent.kt and AGENTS.md.

Task: implement only the body of `checkClaims(answer: String, actionResults: List<String>): String`
in the companion object of JournalAgent, at TODO (4.1)–(4.3).
- succeeded = actionResults that start with "Saved task" or "Reminder set".
- Return a `when`:
  - UPDATE_CLAIM matches answer (we have no update/delete tools): the succeeded results joined
    with "\n" (all actionResults if none succeeded), or NO_CHANGE if that is blank.
  - ACTION_CLAIM matches answer and succeeded is empty: actionResults.lastOrNull() ?: NO_CHANGE.
  - else: answer.
Use containsMatchIn for the regexes, and keep a short comment on the update branch.

Rules: do not change the regexes, the signature or anything else. No new imports.
About 8 lines. Replace "TODO" with "DONE" in the comments.

Done when: ./gradlew :app:testDemoDebugUnitTest --tests "*Step4*" passes.
```
