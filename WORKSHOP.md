# Agentic AI on Mobile using Edge Models — Workshop Guide

**Ember** is an Android journaling app that hears you, turns your speech into data, creates
tasks and reminders from it, and answers questions about your journal, **fully offline**.

- Speech to text: **Whisper** (whisper.cpp, `base.en`, English only)
- Reasoning and agent: **Gemma 4 E2B** via **LiteRT-LM** (Apache 2.0)
- No API keys, no cloud. Everything stays on the phone.

---

## 1. The big picture

```
 🎙 Voice ──► Whisper ──► transcript ──► Gemma agent ──► tasks / reminders (Room + WorkManager)
                                              ▲
 💬 "Ask your journal" ───────────────────────┘ answers using tools over your local data
```

Everything follows standard Android architecture:
**Compose UI → ViewModel (StateFlow) → Repository → Room**, with **Hilt** for DI and **WorkManager** for background work.

## 2. Files to walk through (in this order)

| # | File | What it teaches |
|---|------|-----------------|
| 1 | `ai/ModelManager.kt` | Where the model lives. Download state exposed as a `Flow`. |
| 2 | `ai/ModelDownloadWorker.kt` | One-time 2.6 GB download with resume, Wi-Fi only. |
| 3 | `ai/GemmaEngine.kt` | **The only LiteRT-LM code.** Load, one conversation, close. Memory rules. |
| 4 | `ai/AgentTools.kt` | A tool = name + description + Kotlin function. |
| 5 | `ai/JournalAgent.kt` | **The agent loop** (~40 lines). |
| 6 | `ai/EntryAgentWorker.kt` | Runs the agent on every new entry, in the background. |
| 7 | `reminders/ReminderWorker.kt` | A reminder is a delayed notification. |
| 8 | `ui/screens/ask/*` | Chat UI that shows each tool call as it happens. |
| 9 | `ui/screens/tasks/*` | Room `Flow` lets the list update live when the agent adds a task. |

## 3. The agent loop (the slide to show)

```kotlin
// 1. Gather context FIRST: we call the read-only tools ourselves.
//    A 2B model is bad at deciding *when* to look things up, so we don't make it decide.
val context = list_tasks() + recent_entries(7) + search_journal(question)

// 2. Then loop: Gemma answers, or asks for an action tool (add_task, add_reminder…)
repeat(MAX_STEPS) {
    val reply = conversation.ask(message)          // Gemma thinks
    val json  = parseJson(reply)

    if (json has "answer") { emit(Answer); return } // done

    val result = tools[json.tool].run(json.args)    // we act
    message = "Tool result: $result"                // Gemma observes
}
```

**Why not the built-in tool calling?** LiteRT-LM supports `@Tool` annotations, but a 2B model
sometimes garbles tool names and arguments. Writing a plain JSON loop ourselves gives three things:
1. You can see and debug every step (the UI prints them).
2. Bad output is easy to recover from. Unknown tools or bad dates return an error string, and the model retries.
3. It works the same with any model.

**Lessons from testing on a real phone (good slide material):**
- *Before the fix*, Gemma replied "I don't have access to your journal" and never called a tool.
  Small models are poor at deciding to use tools, so **retrieve first, then reason**.
- **One worked example** (`examples()` in `JournalAgent`) teaches the JSON format better than any rule.
- **Nudge once**: if a reply isn't JSON, ask "Reply with only the JSON object."

**Making small models (Qwen3 0.6B / 1.7B) safe: guardrails in code, not prompts**

| Problem we saw on a real phone | Fix (file) |
|---|---|
| Context overflow: "1257 tokens + 46 ≥ 1280" | Prompt budget per model, `EdgeModel.contextChars` (`JournalAgent.ask`) |
| Called `add_task` on "How was my week?" | Action tools only offered when the user asks for an action (`ACTION_INTENT`) |
| Copied "Call Sam" from the worked example | Example only shown for action requests |
| "Done! I've updated it" when nothing happened | `checkClaims`: action claims must match a successful tool result |
| Called `add_reminder` 4× in a row | Stop after the first action; an identical repeat call ends the loop |
| "8pm" saved as 08:00 or 17:00 | **Let the model understand, let code calculate**: `WhenParser` reads the time from the user's own words (unit-tested) |
| Paris trap: "What did I do in Paris?" | Rule "say you couldn't find it", plus greedy decoding for small models. All 3 models now answer correctly. |

## 4. Memory: how a 2B model fits on a phone

`GemmaEngine` follows four rules:
1. **Lazy load.** Nothing is in RAM until the first question.
2. **One at a time.** A `Mutex` means two KV caches are never in memory together.
3. **Idle unload.** The model is freed 60 s after last use.
4. **onTrimMemory.** `EmberApplication` frees Gemma and Whisper when Android is low on memory.

Also:
- `maxNumTokens = 4096` puts a cap on the KV cache.
- Each task gets a **fresh conversation**, so context never grows without limit.
- Whisper is released **before** Gemma loads (`TranscriptionWorker`), so two models are never loaded together.
- `cacheDir` makes the second and later loads faster.

## 5. Device tiers: which model runs where

`ai/EdgeModel.kt` lists the models; `DeviceTier` reads the phone's RAM and **locks out models that won't fit**.

| Phone RAM | Best allowed model | File (from huggingface.co/litert-community) | Size |
|---|---|---|---|
| any | Qwen3 0.6B | `qwen3_0.6b_nothink_q4_block32_ekv1280.litertlm` (Qwen3-0.6B-int4) | 347 MB |
| 6 GB+ | Qwen3 1.7B | `Qwen3-1.7B_dynamic_wi4b32_afp32.litertlm` (Qwen3-1.7B) | 977 MB |
| 12 GB+ | Gemma 4 E2B | `gemma-4-E2B-it.litertlm` (gemma-4-E2B-it-litert-lm) | 2.6 GB |

- The app picks the biggest allowed model by default. On Ask, tap the model name to switch down (never up)
  or to toggle **CPU ⇄ GPU**.
- All three repos are ungated, so every model can be downloaded in the app.
- **Qwen3 "thinks out loud"** by default. The 0.6B file is a "nothink" build; for 1.7B, `GemmaEngine` adds `/no_think`
  and strips any `<think>…</think>` block before parsing the JSON.
- Always put the **filename after the repo name**. Without it, `hf` downloads every variant (gigabytes).
- If you get `CAS service error … Request failed after 5 retries`, set `HF_HUB_DISABLE_XET=1` first to download over plain HTTPS.
- **Bundle in the APK (optional):** put the two Qwen files in `app/src/main/assets/models/`
  (gitignored). They ship stored uncompressed and are copied out once on first use.
  The APK grows by about 1.3 GB, which is fine for sideloading. The Play Store needs Play Asset Delivery for this.
- **Live CPU / GPU / RAM pill:** turn it on under You → On-device AI. GPU % only shows on phones that expose it
  (usually Qualcomm Adreno); other phones show "n/a".

```bash
HF_HUB_DISABLE_XET=1 hf download litert-community/Qwen3-0.6B-int4 qwen3_0.6b_nothink_q4_block32_ekv1280.litertlm --local-dir models
HF_HUB_DISABLE_XET=1 hf download litert-community/Qwen3-1.7B Qwen3-1.7B_dynamic_wi4b32_afp32.litertlm --local-dir models
HF_HUB_DISABLE_XET=1 hf download litert-community/gemma-4-E2B-it-litert-lm gemma-4-E2B-it.litertlm --local-dir models
adb push models/Qwen3-1.7B_dynamic_wi4b32_afp32.litertlm /sdcard/Android/data/in.dishant.ember.demo/files/
```

## 6. Getting the model onto the phone

**Option A, in the app:** go to Ask, then tap **Download model** (Wi-Fi, 2.6 GB, one time).

**Option B, adb** (best for a live demo with no venue Wi-Fi):
```bash
# from https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm
adb push gemma-4-E2B-it.litertlm /sdcard/Android/data/in.dishant.ember.demo/files/
```

## 6. Demo script

1. Record: *"Rough day. I need to renew my passport, and remind me to call mom tomorrow at 7pm."*
2. Open **Tasks**. "Renew passport" appears, plus a reminder with a 🔔.
3. Go to **Ask**: *"What's on my plate?"* The UI shows `→ list_tasks {}` and then the answer.
4. Ask: *"How was my week?"* The UI shows `→ recent_entries {"days":7}`.
5. Turn on **airplane mode** and ask again. It still works.

## Calendar sync (always on, on-device)

`data/calendar/CalendarSyncWorker.kt` mirrors the phone calendar into Tasks, 30 days ahead (rolling).
WorkManager runs it **hourly**, **within ~5 s of any calendar change** (content-URI trigger), and on app start.
Events that are new get added, renamed ones updated, deleted or moved ones removed. Your own tasks are never touched.
A `Mutex` makes sure two triggers firing together can't create duplicates.

## 7. Things to try next

- `Backend.GPU()` in `GemmaEngine` for 2–3× faster replies on recent phones.
- Add a tool such as `mood_summary(days)`. It's one `AgentTool(...)` entry.
- Swap the keyword search for on-device embeddings (LiteRT-LM ships an `EmbeddingEngine`).

## 8. Two builds: `demo` and `production`

`app/build.gradle.kts` has two **product flavors**. They install side by side.

| | `demo` | `production` |
|---|---|---|
| App id / name | `in.dishant.ember.demo` / "Ember Demo" | `in.dishant.ember` / "Ember" |
| First launch | 5 sample entries, so the agent has something to work with | Empty journal |
| Perf pill (CPU/GPU/RAM) | Available under You | Hidden |
| `BuildConfig.DEMO` | `true` | `false` |

The only difference in code is **one file, two versions**:
`src/demo/.../demo/DemoContent.kt` seeds the samples once; `src/production/.../demo/DemoContent.kt` does nothing.
Gradle picks the right one, so no `if (demo)` checks are scattered around the app.

- Workshop: **Build Variants → `demoDebug`**.
- Play Store: `./gradlew :app:bundleProductionRelease`. It needs a `keystore.properties` file in the project root
  (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`). The file is gitignored. Without it, the build is unsigned.

## 9. Production-readiness pieces (good "what changes before shipping" slide)

| Concern | Where |
|---|---|
| Recording continues with the screen locked | `audio/RecordingService.kt`: foreground service of type *microphone* |
| Never lose a recording | `AudioRecorder` streams straight into a `.wav`; `stop()` waits until the file is closed |
| An hour of imported audio without running out of memory | `AudioDecoder` reads in chunks into a `FloatArray` (`FloatList`), no `List<Float>` |
| Worker can't bring back a deleted entry | `TranscriptionWorker` writes only the transcript (`UPDATE … WHERE isDeleted = 0`) |
| Hindi or emoji crashes the JNI | `whisper_jni.cpp` returns UTF-8 bytes; Kotlin decodes them |
| Storage | After transcription the `.wav` is compressed to AAC `.m4a` (`AudioCompressor`), about 8× smaller |
| App lock | `security/AppLock.kt` + `BiometricPrompt` (fingerprint or PIN), `FLAG_SECURE` hides screenshots |
| Your data | You → Export (zip with JSON, Markdown and audio), Import, Delete all my data, Remove AI model |
| 16 KB pages (Android 15+) | `CMakeLists.txt`: `max-page-size=16384`, static C++ runtime, OpenMP off |
| Database upgrades | `app/schemas/*.json` (exported by Room) + `androidTest/.../MigrationTest.kt` |

Tests: `./gradlew :app:testDemoDebugUnitTest` (JVM). Run `connectedDemoDebugAndroidTest` on a phone or emulator
that holds no real journal: it uninstalls the app when it finishes.
