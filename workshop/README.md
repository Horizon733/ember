# Ember workshop: build an on-device AI agent (90 min)

You start with a working journaling app (recording, Whisper transcription, tasks, UI). You will
write the **agent**: the part that reads Gemma's reply, gives it tools, loops, and checks its claims.

## Setup (before the workshop)
Follow WORKSHOP.md sections 1–2 to install the app and put the Gemma model on your phone.
The model is 2.6 GB, so download it at home, not on the venue Wi-Fi.

```
git switch workshop
git checkout step-1-start
```

## Plan
| Time | Step | You write | Check |
|------|------|-----------|-------|
| 0:00 | Intro, demo of the finished app | — | — |
| 0:10 | [1. Read the reply](step-1-read-reply.md) | `JournalAgent.parseJson` | test `*Step1*` |
| 0:25 | [2. Give it a tool](step-2-add-tool.md) | `add_reminder` in `AgentTools` | in the app |
| 0:40 | [3. The agent loop](step-3-agent-loop.md) | the loop in `JournalAgent.runLoop` | in the app |
| 1:05 | [4. Stop hallucinations](step-4-check-claims.md) | `JournalAgent.checkClaims` | test `*Step4*` |
| 1:20 | Wrap-up, Q&A | — | — |

Android Studio: **View → Tool Windows → TODO** lists every `TODO (n.m)` in order.

## Three ways to do each step
1. **Type it** from the hints in the TODO comments.
2. **Use AI.** Paste the prompt from the step's page into any assistant (Gemini, Copilot,
   Claude, ChatGPT, …). Then compare with the solution: `git diff step-N-done`.
3. **Skip ahead.** Stuck? `git stash` then `git checkout step-N-done`.

Tags: `step-N-start` is where step N begins, `step-N-done` is its solution (= start of the next step).
