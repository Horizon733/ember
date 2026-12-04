# Play Store release checklist (Ember)

## Before the first upload

- [ ] **Host the privacy policy.** Publish `docs/privacy-policy.md` (for example on GitHub Pages) and put its URL in
      `AppInfo.PRIVACY_POLICY_URL`, which is currently a placeholder, and in the Play Console.
- [ ] **Upload key.** Create a keystore and add `keystore.properties` to the project root (gitignored):
      ```
      storeFile=../ember-upload.jks
      storePassword=…
      keyAlias=ember
      keyPassword=…
      ```
      Turn on **Play App Signing**.
- [ ] **Build:** `./gradlew :app:bundleProductionRelease` → `app/build/outputs/bundle/productionRelease/*.aab`.
- [ ] **Bump `versionCode`** in `app/build.gradle.kts` for every upload.
- [ ] Test the release build on a real phone: record, lock the screen, stop, check the transcript; export, import, app lock.

## Play Console answers

**Data safety.** Ember collects no data, because nothing leaves the device.
- "Does your app collect or share any of the required user data types?" → **No**.
  On-device processing that never leaves the phone doesn't count as collection.
- Encryption in transit: not applicable (no user data is sent).
- Data deletion: users can delete everything in the app (You → Delete all my data).
- The model download and Google Fonts requests carry no user data. The privacy policy mentions them anyway.

**Foreground service declarations** (Policy → App content → Foreground service permissions). Each needs a short
description and a video link:
| Type | What to say | Video should show |
|---|---|---|
| `microphone` | Records the user's journal entry while the screen is off or another app is open, after the user starts recording. | Start recording → lock the screen → notification visible → unlock → stop |
| `mediaProcessing` (Android 15+) | Transcribes the user's recording on-device after it is saved. | Stop a recording → "Transcribing" notification → transcript appears |
| `dataSync` | Downloads the AI model the user asked for (and transcription on Android 14 and below). | Ask → Download model → progress notification |

**AI-generated content policy.** Ember generates text with an on-device model.
- An in-app report path exists: the **Report** chip under each answer in Ask.
- Store listing: say that answers are AI-generated and may be wrong.

**Other forms**
- Health apps declaration: Ember is a journal, not a medical app. Select that it has no health features,
  unless you market it for mental health.
- Content rating: complete the IARC questionnaire (no user-to-user interaction, no sharing).
- Target audience: 13+ (or 18+).
- App access: no login needed. If App lock is on, reviewers can turn it off in You.
- Ads: **No**.

## Technical checks (already done; re-run after changing native code)

- targetSdk 36 ✔
- 16 KB page size: every `.so` has `LOAD` alignment `0x4000` ✔
  ```
  zipalign -c -P 16 -v 4 app-production-release.apk
  llvm-readelf -lW lib/arm64-v8a/*.so | grep LOAD
  ```
- arm64-v8a only: Play will list only 64-bit ARM phones. This is expected, because Whisper and LiteRT-LM are built for arm64.
- R8 on, resources shrunk, `Log.d/v/i` stripped from release.

## Still open (P2)

- Translate the UI: strings are still hardcoded in Kotlin; move them to `strings.xml` first.
- Exact-time reminders: WorkManager can fire a few minutes late in Doze. Use `AlarmManager.setExactAndAllowWhileIdle`
  with `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` if precise timing matters.
- The bundled `whisper-base.bin` is copied out of the APK once, so it takes about 57 MB of space twice. Consider loading it
  straight from the asset file descriptor, or Play Asset Delivery.
