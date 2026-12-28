# Report

The plan is `docs/plan.md`. A task is done when `./check.sh` prints `ALL GOOD`.

| Task | Commit | Tests | Answer key | Not done, or done in another way than the plan |
|---|---|---|---|---|
| 1. An empty app that builds | see git log | 1 (Robolectric, Compose: the app opens and shows FMX) | not yet (Task 4) | The Kotlin plugin is not applied: Android plugin 9.5.3 has Kotlin inside it and refuses `org.jetbrains.kotlin.android`. `compileSdkMinor = 2` was needed for compileSdk 37.2, because Compose 1.13.1 needs 37.1 or newer. |
| 2. Run FFmpeg | 2f6d967 | 6 unit tests of the process runner and 5 device tests (ffmpeg makes a video, ffprobe reads it, yt-dlp says 2026.12.12, an old one is replaced after an update, every encoder is there). All 11 pass in CI run 52248606996 | not yet | The device tests run in the CI emulator job, not on this machine (no emulator, 2 GB of memory). The first emulator run found a real bug: the package copies yt-dlp only once, so our binary was missing after the update path. `prepare()` now writes our own yt-dlp itself. |
| 3. A test screen for the phone | 7ba5f13 | the lab is debug only: 5 buttons, each writes its result and how long it took, with Copy | not yet | Not run on a phone yet: that is GATE A, for the owner. It is not in the github or fdroid release builds. |
| 4. Tools, options and the answer key | f6f4421 | 3 tests of the answer key (252 cases read, the PC defaults equal `Options()`, nothing right outside `open`) and the numbers test in Arabic and German; it prints ANSWER KEY: 0 of 252 right | 0 of 252, as the plan says at this task | `Tool` reads the PC shape `{"ToVideo":"Mp4"}` / `"Trim"` through its own serializer. `image_presets`, `record`, `screenshot`, `pdf_*`, `disc_*`, `cd_*`, `iso_label`, `cso_level`, `download` and `edit.match_subtitles` are left out as the plan says, and unknown keys are ignored. |
| 5. Convert video and sound | see git log | the answer key: 165 of 252 right, with ToVideo, ToAudio and ToDevice out of `open` and every case of those three correct; plus `subtitles use the phone's fonts` (with `/f` the filter has `fontsdir=/f`, without it nothing changes) and the numbers test | 165 of 252 | `Codecs.kt` was 303 lines and CI refused it, so the sound encoders moved to `AudioCodecs.kt`. `fontsdir` is the phone's addition: the PC has no such flag, so it is added only when the caller passes a fonts folder. `uses_vaapi` is not ported, as the plan says; the hardware encoder helper is, so Nvenc, Qsv and Vaapi still make the same flags the PC does. |
| 6. Smaller, and hardware encoding | see git log | the answer key: 172 of 252 right with Compress out of `open`; `aThirdOfTheFileIsTheSuggestion` (300 MiB gives 100, 2 MiB gives 1); `thePhonesOwnEncoderGetsTheSizeItNeeds` (1920x1080, 30 fps, Medium gives `-c:v h264_mediacodec -b:v 6220800 -pix_fmt nv12`); `smallerUsesTheTargetSize` | 172 of 252 | The phone encoder is behind `HwAccel.MediaCodec`, which the PC does not have; every other hardware choice keeps the PC's flags. |
| 7. Look inside a file | see git log | 5 unit tests of the FFprobe reader (a turned video swaps width and height, a cover picture is not video, broken JSON gives nothing, the frame rate is the division it says, the names in the tags are found) and 1 device test (a made-up 320x240, 2 s video with sound gives those numbers back) | not yet | The PC also reads chapters, bitrate and a few extra tag fields; this reads what the app uses. |
| 8. Files in and out | see git log | 8 tests of the inbox (a file that cannot fit is refused before copying, an unknown size that fills the phone leaves nothing, a gone address, an empty file, a safe name, two files with one name both arrive, a cancel leaves nothing, clearing one job leaves the others), 7 of the names, and 3 device tests for saving (in Movies and whole by SHA-256, a second one gets another name, a failed save leaves nothing) | not yet | `Picked.uri` is the address as text, not a `Uri`: a plain JVM test cannot make an `android.net.Uri`, and the inbox only hands it back to the opener. The Android path turns it into a `Uri` when it opens it. |
| 9. The queue | see git log | 7 tests of the queue (one conversion at a time and one download beside it, a failed job does not stop the next, a runner that throws gives Unknown, stopping a waiting job lets the next start, retry starts from the beginning, what the app has after Android closed it, removing a running job), 4 of the store (what was saved comes back, a broken file gives an empty queue and is kept as queue.broken, no file means nothing, the file is replaced in one step), 5 of the FFmpeg progress and 5 of the memory check | not yet | `JobStore` writes a `.new` file and renames it instead of `AtomicFile`: the same one-step write, and it can be tested without a phone. `JobState` is `@Serializable` so the queue survives a restart. The media runner is written; its device test comes with Task 10. |
| 10. Work in the background | see git log | 4 tests of the notification text (the lock screen never shows a file name, it says something without a number, the open phone shows name, percent and how many wait) and 1 device test (a job starts the service and the last one ends it) | not yet | The heat check and `onTimeout` are written but not covered by a test yet, so this task is not finished by the plan's rule. |

## Open

- Nothing yet.

## Only a phone can show

- Nothing yet.

## Added

- `app/src/main/res/raw/ytdlp`: yt-dlp 2026.12.12, sha256 64dc23fc...07cf, as the plan asks. It is 3 MB in the APK.
- `io.github.junkfood02.youtubedl-android:library` and `:ffmpeg` 0.18.1, the package the plan names.
- `.github/workflows/check.yml`: the check job and the emulator job raise the Gradle and test heaps to what a runner has, because the project keeps small ones for this 2 GB machine. `./check.sh` itself is unchanged.
- `gradle.properties`: `kotlin.compiler.execution.strategy=in-process`, `org.gradle.workers.max=1`, and a 600 MB Gradle heap with a 380 MB test heap. The build machine has 2 GB of memory and no swap; with the default heaps the Gradle process was killed in the middle of the test and the lint tasks.
