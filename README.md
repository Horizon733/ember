# Ember

An Android voice journal that runs **entirely on your phone**. You talk, Whisper turns it into text, and an
on-device language model (Gemma or Qwen via LiteRT-LM) finds tasks and reminders in what you said and answers
questions about your journal. No account, no cloud, no API keys.

> Built as workshop material for *Agentic AI on Mobile using Edge Models*. See **[WORKSHOP.md](WORKSHOP.md)** for the guided tour.

## Features

- Voice entries that keep recording with the screen locked; typed entries; audio import
- On-device transcription (English) with [whisper.cpp](https://github.com/ggml-org/whisper.cpp)
- An on-device agent that adds tasks and reminders, and an **Ask** screen to chat with your journal
- Weekly summary, gratitude prompts, intentions, read-only calendar sync
- App lock (fingerprint or PIN), dark theme, export/import (.zip), "delete all my data"

## Build it

Requirements: Android Studio (recent stable, JDK 21 bundled), an **arm64** phone or emulator running Android 8.0+.
The NDK (26.1) and CMake are installed by Gradle on the first build.

```bash
git clone --recurse-submodules <this repo>     # whisper.cpp is a submodule
cd journaling-app
bash scripts/download-whisper-model.sh          # 57 MB speech model, checksum-verified
```

On Windows (PowerShell): `powershell -ExecutionPolicy Bypass -File scripts\download-whisper-model.ps1`.
If you cloned without `--recurse-submodules`, run `git submodule update --init`.

Then open the project in Android Studio and pick a **build variant**:

| Variant | App | Use it for |
|---|---|---|
| `demoDebug` | "Ember Demo" (`in.dishant.ember.demo`), 5 sample entries, CPU/GPU/RAM overlay | Workshops and demos |
| `productionRelease` | "Ember" (`in.dishant.ember`), empty journal | The Play Store |

The AI model for Ask and the agent (350 MB – 2.6 GB) is downloaded inside the app, or pushed with `adb`. See
[WORKSHOP.md §5–6](WORKSHOP.md#5-device-tiers-which-model-runs-where).

## Test

```bash
./gradlew :app:testDemoDebugUnitTest                 # JVM unit tests
./gradlew :app:connectedDemoDebugAndroidTest         # on a device: database migration test
bash scripts/check-16kb.sh <path-to.apk>             # Play's 16 KB page-size rule
```

`connectedDemoDebugAndroidTest` uninstalls the demo app when it finishes, so don't run it on a phone whose demo
journal you want to keep. CI (`.github/workflows/ci.yml`) runs the unit tests, both builds and the 16 KB check
on every push and pull request.

## Release

1. Create an upload keystore and a `keystore.properties` file in the project root (gitignored).
   The format is in [docs/play-store-checklist.md](docs/play-store-checklist.md).
2. `./gradlew :app:bundleProductionRelease`
3. Follow the [Play Store checklist](docs/play-store-checklist.md). The privacy policy is in
   [docs/privacy-policy.md](docs/privacy-policy.md).

## Project layout

```
app/src/main/java/com/example/ember/
  ai/              LiteRT-LM engine, the agent loop, model download
  audio/           recording, playback, compression; transcription/ = Whisper pipeline
  data/            Room database, repositories, backup, calendar sync
  notifications/   reminder & nudge notifications
  security/        app lock
  ui/              Compose screens, navigation, theme
app/src/demo/      sample entries (demo flavor only)
app/src/main/cpp/  JNI bridge + whisper.cpp (submodule)
scripts/           model download, 16 KB check
docs/              privacy policy, Play Store checklist
```

## License

Ember's own code is under the [MIT License](LICENSE). Bundled and downloaded components keep their own licenses:
whisper.cpp and the Whisper model (MIT), LiteRT-LM (Apache 2.0), Gemma (Gemma Terms of Use), Qwen3 (Apache 2.0).
The in-app **Open-source licenses** screen lists them all.
