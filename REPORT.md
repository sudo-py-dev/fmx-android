# Report

The plan is `docs/plan.md`. A task is done when `./check.sh` prints `ALL GOOD`.

| Task | Commit | Tests | Answer key | Not done, or done in another way than the plan |
|---|---|---|---|---|
| 1. An empty app that builds | see git log | 1 (Robolectric, Compose: the app opens and shows FMX) | not yet (Task 4) | The Kotlin plugin is not applied: Android plugin 9.5.3 has Kotlin inside it and refuses `org.jetbrains.kotlin.android`. `compileSdkMinor = 2` was needed for compileSdk 37.2, because Compose 1.13.1 needs 37.1 or newer. |
| 2. Run FFmpeg | see git log | 6 unit tests of the process runner (lines, exit code, a lot of error text, stop with its children, cancellation, arguments are data); 5 device tests written, not run here | not yet | The device tests need an emulator: they run in the CI emulator job, not on this machine (no emulator, 2 GB of memory). |
| 3. A test screen for the phone | see git log | the lab is debug only: 5 buttons, each writes its result and how long it took, with Copy | not yet | Not run on a phone yet: that is GATE A, for the owner. It is not in the github or fdroid release builds. |

## Open

- Nothing yet.

## Only a phone can show

- Nothing yet.

## Added

- `app/src/main/res/raw/ytdlp`: yt-dlp 2026.12.12, sha256 64dc23fc...07cf, as the plan asks. It is 3 MB in the APK.
- `io.github.junkfood02.youtubedl-android:library` and `:ffmpeg` 0.18.1, the package the plan names.
- `.github/workflows/check.yml`: the check job and the emulator job raise the Gradle and test heaps to what a runner has, because the project keeps small ones for this 2 GB machine. `./check.sh` itself is unchanged.
- `gradle.properties`: `kotlin.compiler.execution.strategy=in-process`, `org.gradle.workers.max=1`, and a 600 MB Gradle heap with a 380 MB test heap. The build machine has 2 GB of memory and no swap; with the default heaps the Gradle process was killed in the middle of the test and the lint tasks.
