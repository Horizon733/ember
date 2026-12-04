# Rules for AI coding assistants (Ember workshop)

Ember is an offline Android journaling app: Kotlin, Jetpack Compose, Hilt, Room, WorkManager,
Gemma via LiteRT-LM. This repo is used to teach a live workshop, so code is read on a projector.

When asked to fill in a `TODO (n.m)`:
- Change only the body under that TODO. Do not change signatures, other functions or other files.
- No new libraries, classes or files. Plain Kotlin; use what is already imported.
- Readable over clever: short lines, clear names, no extra abstraction.
- Keep the existing comments. Replace `TODO (n.m)` with `DONE (n.m)` when finished.
- Finish by running the test the step names, e.g. `./gradlew :app:testDemoDebugUnitTest --tests "*Step1*"`.
