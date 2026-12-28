# FMX for Android Implementation Plan

> **For agentic workers:** do one task at a time and follow `AGENTS.md`. With superpowers: use superpowers:executing-plans. Steps use checkbox (`- [ ]`) syntax.

**Goal:** an Android app that converts video, sound and pictures and downloads from links, with the same FFmpeg commands as the PC app.

**Architecture:** pure Kotlin recipes turn (tool, files, options) into FFmpeg arguments and are checked against the PC's own answer key. A queue in a foreground service runs them as separate programs. Compose screens only show state and send events.

**Tech Stack:** Kotlin 2.5.0, Compose BOM 2026.12.00, Android plugin 9.5.3, Gradle 9.9.4, Java 21, `io.github.junkfood02.youtubedl-android` 0.18.1 (`library` and `ffmpeg`), kotlinx-serialization 1.13.0.

**Spec:** `docs/design.md`

## Global Constraints

- Android 10 and newer: `minSdk = 29`, `compileSdk` 37.2, `targetSdk = 37`.
- Namespace `app.fmx`. `applicationId` is `io.github.sudo_py_dev.fmx` **for now**; the owner decides before Task 25.
- Release for `arm64-v8a` only. Debug also has `x86_64`, for the emulator.
- License GPL-3.0, because the package with FFmpeg and Python is GPL-3.0.
- Flavors `github` and `fdroid`. Only `github` has the update check.
- No JitPack. No other library than those named in this plan.
- Originals are never changed or deleted. Nothing half-done is visible in the gallery.
- 7 languages: en, es, fr, de, ru, iw, ar. English first; the others in Task 24.
- User texts that the PC already has are taken from `../fmx-pc/locales/*.json`.

## Review Focus

| What will bite | What a person expects | Test in |
|---|---|---|
| A shared file from a cloud app that has no size, or a wrong name | It is copied; the end of the name comes from its type | Task 8 |
| Names in Hebrew, with quotes, a `-` at the start or `%` | It works, and the result has the same name | Tasks 5, 8, 22 |
| FFmpeg says success but the file is empty or missing | The job failed, with a message | Task 9 |
| The person presses Stop in the same moment the job ends | Either done or stopped, never both, no file left behind | Task 9 |
| A phone in German or Arabic writes `1,5` or other digits into a command | The command is the same in every language | Task 4 |

## Files

```
app/src/main/kotlin/app/fmx/
  tools/     Tool.kt Formats.kt Options.kt MediaInfo.kt Catalog.kt
  recipes/   Plan.kt Recipes.kt Codecs.kt Filters.kt Checks.kt Clips.kt Devices.kt Joins.kt Effects.kt Tags.kt Numbers.kt
  run/       Programs.kt ProcessRunner.kt Probe.kt FfmpegRunner.kt Memory.kt
  files/     Inbox.kt ResultStore.kt FreeNames.kt
  queue/     Job.kt JobStore.kt Queue.kt JobRunner.kt
  work/      QueueService.kt Notifications.kt
  pictures/  PictureConverter.kt Collage.kt
  download/  DownloadOptions.kt DownloadArgs.kt DownloadProgress.kt LinkInfo.kt Downloader.kt
  ui/        theme/ kit/ home/ choose/ options/ working/ done/ settings/ editors/
app/src/test/kotlin/…        tests without a phone
app/src/androidTest/kotlin/… tests on an emulator, in CI
```

Rust files are named like `plan/codecs.rs`; they are in `../fmx-pc/src/`.

---

# Stage 0. Prove it

### Task 1: An empty app that builds

**Files:** Create the Gradle project, `app/src/main/AndroidManifest.xml`, `MainActivity.kt`, `LICENSE` (GPL-3.0), `README.md`, `.gitignore`, `.editorconfig`, `.github/workflows/check.yml`, test `app/src/test/kotlin/app/fmx/MainActivityTest.kt`

**Interfaces:** Produces the Gradle tasks `ktlintCheck`, `testGithubDebugUnitTest`, `lintGithubDebug`, `assembleGithubDebug`, `connectedGithubDebugAndroidTest`.

- [ ] **Step 1:** Gradle project with the versions above, plus activity-compose 1.13.1, lifecycle 2.11.1, core-ktx 1.20.0, datastore 1.3.0, exifinterface 1.4.2, coroutines 1.11.0, junit 4.13.2, robolectric 4.18.1, test runner 1.7.0, androidx junit 1.3.0, ktlint plugin (`org.jlleitschuh.gradle.ktlint`) 15.0.1. `repositoriesMode = FAIL_ON_PROJECT_REPOS`. Gradle wrapper with `distributionSha256Sum`.
- [ ] **Step 2:** In `app/build.gradle.kts`: `packaging { jniLibs { useLegacyPackaging = true } }`. **Without it Android does not unpack FFmpeg and nothing runs.** Flavor dimension `store` with `github` and `fdroid`. `abiFilters`: debug `arm64-v8a`, `x86_64`; release `arm64-v8a`. `dependenciesInfo { includeInApk = false; includeInBundle = false }`.
- [ ] **Step 3:** Test `the app opens and shows its name`: Robolectric and Compose, the text `FMX` is on the screen. See it fail, then make `MainActivity` show it.
- [ ] **Step 4:** `check.yml`: on push and pull request, `permissions: contents: read`. Job `check` runs `./check.sh`. Job `emulator` on `ubuntu-latest` turns on KVM, then runs `connectedGithubDebugAndroidTest` with `reactivecircus/android-emulator-runner`, API 34, `x86_64`.
- [ ] **Step 5:** `./check.sh` prints `ALL GOOD`. Commit `feat: an empty app that builds`.

### Task 2: Run FFmpeg (HARD)

**Files:** Create `run/Programs.kt`, `run/ProcessRunner.kt`; tests `test/…/run/ProcessRunnerTest.kt`, `androidTest/…/run/FfmpegDeviceTest.kt`

**Interfaces:** Produces
```kotlin
class Programs(context: Context) {
    suspend fun prepare()                 // unpacks; safe to call many times
    val ffmpeg: File; val ffprobe: File; val python: File; val quickJs: File; val ytDlp: File
    val environment: Map<String, String>
}
data class RunResult(val exitCode: Int, val errorTail: String)
class ProcessRunner(private val workDir: File, private val io: CoroutineDispatcher) {
    suspend fun run(command: List<String>, environment: Map<String, String>, onLine: (String) -> Unit): RunResult
}
```

- [ ] **Step 1: tests of `ProcessRunner`** with `/bin/sh`, no phone:
  - `lines arrive while it runs`: `echo a; sleep 0.2; echo b` gives `a`, `b` in order
  - `the exit code and the last lines of the error come back`: `echo bad >&2; exit 3` gives `3` and `bad`
  - `a lot of error text does not block it`: 1 MB to stderr ends; `errorTail` has at most the last 6 lines
  - `cancelling stops the program and its children`: `sleep 60 & wait` is cancelled; within 2 s no process with that parent lives, and `CancellationException` comes out
  - `arguments are data`: the argument `$(touch x)` creates no file
- [ ] **Step 2:** Implement. Start with `ProcessBuilder(listOf("/system/bin/sh" or "/bin/sh" when that is missing, "-c", "echo \$\$ > \"\$0\"; exec \"\$@\"", pidFile) + command)`: after `exec` the number in `pidFile` is the program's own. Stdin is closed at once. Read stdout and stderr in two threads. On cancel: read `/proc/*/stat`, find all children of the pid (also children of children), send SIGKILL to all with `android.system.Os.kill` passed in as a function, then wait for the end.
- [ ] **Step 3:** `Programs`. Dependencies `library` and `ffmpeg`. `prepare()` calls `YoutubeDL.init(context)` and `FFmpeg.init(context)`, once, on `io`. Paths: `nativeLibraryDir/` `libffmpeg.so`, `libffprobe.so`, `libpython.so`, `libqjs.so`; yt-dlp is `noBackupFilesDir/youtubedl-android/yt-dlp/yt-dlp`. With `P = noBackupFilesDir/youtubedl-android/packages`, the environment is: `LD_LIBRARY_PATH=P/python/usr/lib:P/ffmpeg/usr/lib`, `PYTHONHOME` and `HOME` `=P/python/usr`, `SSL_CERT_FILE=P/python/usr/etc/tls/cert.pem`, `TMPDIR=cacheDir`, `PATH=<the old PATH>:nativeLibraryDir`.
- [ ] **Step 4:** our own yt-dlp. Put `https://github.com/yt-dlp/yt-dlp/releases/download/2026.12.12/yt-dlp` at `app/src/main/res/raw/ytdlp` (no ending). SHA-256 must be `64dc23fcd1838b1c085d20b4e60c63add7d8847f93348f58f28dc91ddf9a07cf`. It replaces the package's old one because the name is the same. **The package copies it only when no copy is there, so after an app update the old one would stay:** in `prepare()`, before `init`, delete the folder `…/youtubedl-android/yt-dlp` when the saved `versionCode` is not the current one, then save it.
- [ ] **Step 5: device tests:** `ffmpeg makes a video` (`-f lavfi -i testsrc=d=2 -c:v libx264 out.mp4`, file over 1 KB), `ffprobe reads it`, `yt-dlp says 2026.12.12` (command `[python, ytDlp, --version]`), `an old yt-dlp is replaced after an update` (write another file there and another saved version, then `prepare()`), `every encoder is there` (`-encoders` has libx264, libx265, libvpx-vp9, libaom-av1, libmp3lame, libopus, libvorbis, libtheora, libwebp_anim, libopencore_amrnb, h264_mediacodec).
- [ ] **Step 6:** check, commit `feat: run ffmpeg and yt-dlp`.

### Task 3: A test screen for the phone

**Files:** Create `app/src/debug/kotlin/app/fmx/lab/LabActivity.kt`, `LabService.kt`, a manifest in `app/src/debug/`

- [ ] **Step 1:** `LabActivity` has its own launcher icon "FMX Lab", only in debug. Five buttons, each writes its result and the time it took as text on the screen, with **Copy**:
  1. **Convert** a made-up 10 s 1080p video with libx264
  2. **Hardware**: the same with `-c:v h264_mediacodec -b:v 8M`
  3. **Stop**: start a long one, stop after 3 s, say if a process is left
  4. **One hour**: a foreground service (`mediaProcessing` on Android 15 and newer, else `dataSync`) converts a made-up video again and again for 60 minutes and writes the time of each to a file. The button shows the file
  5. **Download** a link that is typed in, with `--js-runtimes quickjs:<quickJs> --no-cache-dir --ffmpeg-location <ffmpeg>`, to a private folder
- [ ] **Step 2:** check, commit `feat: a test screen for the phone`.

> ## GATE A (the owner, about 70 minutes, mostly waiting)
> Install `app-github-debug.apk`. Press 1, 2, 3 and 5 with a YouTube link: each must say it worked. Press 4, turn the screen off, unplug the phone, come back after an hour: there must be no gap of more than twice the usual time.
> **2 fails:** leave hardware encoding out (Task 6, Step 3). **1, 3 or 4 fails:** stop, and take the output to a strong AI. The design depends on it.

---

# Stage 1. The core

### Task 4: Tools, options and the answer key

**Files:** Create `tools/Formats.kt`, `tools/Tool.kt`, `tools/Options.kt`, `tools/MediaInfo.kt`, `recipes/Plan.kt`, `recipes/Numbers.kt`, `recipes/Recipes.kt`; tests `test/…/recipes/AnswerKey.kt`, `AnswerKeyTest.kt`, `NumbersTest.kt`

**Interfaces:** Produces
```kotlin
enum class VideoFormat { Mp4, Mp4Hevc, Mkv, Webm, Mov, Avi, Flv, Wmv, Mpg, Vob, Ts, Ogv, ThreeGp, Swf, Gif, Webp; val ext: String }
enum class AudioFormat { Mp3, Aac, M4a, M4r, Flac, Wav, Ogg, Opus, Wma, Aiff, Ac3, Mp2, Wv, Mka, Mmf, Amr, Alac, Caf, Au; val ext: String }
enum class ImageFormat { Png, Jpeg, Webp, Bmp, Tiff, Gif, Avif; val ext: String }
enum class Device { Iphone, Ipad, AndroidPhone, AndroidTablet, Psp, PsVita, Xbox, SmartTv, Youtube, Whatsapp }
sealed interface Tool {
    data class ToVideo(val format: VideoFormat) : Tool
    data class ToAudio(val format: AudioFormat) : Tool
    data class ToImage(val format: ImageFormat) : Tool
    data class ToDevice(val device: Device) : Tool
    enum class Simple : Tool { JoinVideo, VideoMix, Mux, Crop, Rotate, Compress, RemoveAudio, Stabilize, Denoise, Sharpen, Delogo,
        AddSubtitles, ExtractSubtitles, Slideshow, ExtractFrames, ThumbnailSheet, JoinAudio, AudioMix, Volume, EditTags, WaveformVideo,
        AudioDenoise, TrimSilence, Karaoke, Normalize, Trim, Split, Speed, Reverse, Fade, Repair,
        JoinImages, RemoveImageMetadata, MediaInfo, Download }
}
data class MediaInfo(val duration: Double?, val hasVideo: Boolean, val hasAudio: Boolean, val width: Int?, val height: Int?,
    val fps: Double?, val hasSubtitles: Boolean, val sampleRate: Int?, val streams: List<StreamInfo> = emptyList(), val tags: Map<String, String> = emptyMap())
data class StreamInfo(val index: Int, val kind: String, val codec: String?, val language: String?, val isCover: Boolean)
data class Input(val path: String, val info: MediaInfo)
data class Plan(val args: List<String>, val expectedSecs: Double?, val memoryLimit: Long? = null)
enum class PlanError { WrongInputCount, NoVideoStream, NoAudioStream, BadTimestamp, EmptyTrimWindow, UnknownDuration, TargetTooSmall, InvalidRect,
    NoCropArea, NoTracks, NoSubtitleFile, NoSubtitleStream, UnsupportedTool, InvalidValue, NoFrameTimes, NoRotation }
class PlanException(val error: PlanError) : Exception(error.name)
fun buildPlan(tool: Tool, inputs: List<Input>, output: String, options: Options, fontsDir: String? = null): Plan
fun fixed(value: Double, digits: Int): String
```

- [ ] **Step 1:** `Options` and its parts are `@Serializable` data classes with exactly the names and defaults of `options.rs` (`Options`, `VideoSettings`, `AudioSettings`, `Edit`, `Rect`, `Orientation`, `MediaToolOptions`), read with `JsonNamingStrategy.SnakeCase` and `ignoreUnknownKeys = true`. Leave out what is only for the PC: `record`, `sound_record`, `screenshot`, `pdf_*`, `dvd_title`, `disc_*`, `cd_*`, `iso_label`, `cso_level`, `download`, `image_presets`, `edit.match_subtitles`. `HwAccel` has the PC's four values and `MediaCodec`.
- [ ] **Step 2: tests**
  - `defaults are the same as on the PC`: `defaults` of the key, decoded, equals `Options()`
  - `numbers look the same in every language`: with `Locale.setDefault(Locale("ar"))` and then `GERMANY`, `fixed(1.5, 3) == "1.500"`; also `fixed(0.125, 2) == "0.12"`, `fixed(2.0, 6) == "2.000000"`
  - `AnswerKeyTest`: for each case of `recipes`, merge its `options` into `defaults` (also inside objects), decode, call `buildPlan`, compare `args` one by one, `expectedSecs` (difference under 0.000001) and `memoryLimit`, or the name of the `error`. It prints `ANSWER KEY: <right> of 252 right`. It fails when a case is wrong whose tool is **not** in `val open: Set<String>`, or when a tool in `open` is already all right. At first `open` holds every tool (`ToVideo`, `ToAudio`, `ToDevice` and each `Simple` name)
- [ ] **Step 3:** `fixed` is `BigDecimal(value).setScale(digits, RoundingMode.HALF_EVEN).toPlainString()`. `buildPlan` throws `UnsupportedTool` for all.
- [ ] **Step 4:** the test prints `ANSWER KEY: 0 of 252 right`. Check, commit `feat: tools, options and the answer key`.

**Later recipe tasks:** remove the finished tools from `open`. They never come back in.

### Task 5: Convert video and sound

**Files:** Create `recipes/Codecs.kt`, `Filters.kt`, `Checks.kt`, `Devices.kt`; change `Recipes.kt`

Port, function by function and with the same names in camelCase: all of `plan/codecs.rs` except `uses_vaapi` and `hardware_encoder`; all of `plan/filters.rs`; `plan/checks.rs`; `to_device` of `plan/devices.rs`; `trim_window` of `plan/clips.rs`; and from `plan.rs`: `base`, `input`, `input_url`, `escape_filter_value`, `same_format`, `copy_container_ext`, `conversion_inputs`, and the arms `ToVideo`, `ToAudio`, `ToDevice` of `build`.

- [ ] **Step 1:** take `ToVideo`, `ToAudio`, `ToDevice` out of `open`. The test fails.
- [ ] **Step 2:** port. Go by the case names, `ToVideo(Mp4) default` first.
- [ ] **Step 3:** own test `subtitles use the phone's fonts`: with `fontsDir = "/f"` the filter is `subtitles=filename=…:fontsdir=/f`; with `null` nothing changes.
- [ ] **Step 4:** check, commit `feat: convert video and sound`. All cases of these three tools are right.

### Task 6: Smaller, and hardware encoding

**Files:** Create `recipes/Clips.kt`; change `Codecs.kt`; test `CompressTest.kt`

- [ ] **Step 1:** `Compress` out of `open`; port `target_video_bps` and `compress` of `plan/clips.rs`.
- [ ] **Step 2:** `fun suggestedTargetMb(sizeBytes: Long, info: MediaInfo): Int`: a third of the size in MiB, rounded down, at least 1. Test: 300 MiB gives 100; 2 MiB gives 1.
- [ ] **Step 3** (not when GATE A said that hardware fails): with `HwAccel.MediaCodec`, H.264 is `-c:v h264_mediacodec -b:v B -pix_fmt nv12` and H.265 is `hevc_mediacodec`, instead of the codec, `-preset` and `-crf`. `B` is `bitrate_kbps` when set, else width × height × (fps or 30) × 0.15 High, 0.10 Medium, 0.06 Low, as a whole number. Other codecs stay software. Test the full arguments for 1920×1080, 30 fps, Medium: `-b:v 6220800`.
- [ ] **Step 4:** check, commit `feat: make videos smaller`.

### Task 7: Look inside a file

**Files:** Create `run/Probe.kt`; tests `test/…/run/ProbeTest.kt`, device test `ProbeDeviceTest.kt`

**Interfaces:** Produces `fun parseProbe(json: String): MediaInfo?` and `class Probe(runner, programs) { suspend fun inspect(file: File): MediaInfo? }`

- [ ] **Step 1:** port the cases of the tests for `parse_ffprobe_json` in `probe.rs` (turned video swaps width and height, cover pictures are not video, broken JSON gives null).
- [ ] **Step 2:** port `parse_ffprobe_json`. `inspect` uses the arguments of `probe_with_ffprobe` in `ffmpeg.rs`, and gives up after 10 s.
- [ ] **Step 3:** device test: a made-up 320×240, 2 s video with sound gives those numbers. Check, commit `feat: look inside a file`.

### Task 8: Files in and out

**Files:** Create `files/Inbox.kt`, `ResultStore.kt`, `FreeNames.kt`; tests `InboxTest.kt`, `FreeNamesTest.kt`, device test `ResultStoreDeviceTest.kt`

**Interfaces:** Produces
```kotlin
data class Picked(val uri: Uri, val name: String, val size: Long?, val mime: String?)
sealed interface CopyResult { data class Copied(val file: File) : CopyResult; data class NoSpace(val missing: Long) : CopyResult; data object Gone : CopyResult; data object Empty : CopyResult }
class Inbox(resolver, folder: File, freeSpace: () -> Long, io) {
    fun describe(uri: Uri): Picked
    suspend fun copyIn(picked: Picked, jobId: String, onProgress: (Float?) -> Unit): CopyResult
    fun clear(jobId: String); fun clearAllExcept(jobIds: Set<String>)
}
enum class Kind { Video, Audio, Picture, Download }
class ResultStore(context, io) { suspend fun save(file: File, kind: Kind, folder: Uri?): Uri }
fun safeName(name: String, mime: String?): String
fun resultName(source: String, ext: String): String
```

- [ ] **Step 1: tests**
  - `safeName`: `../../x.mp4` gives `x.mp4`; `a/b:c?.mkv` gives `a_b_c_.mkv`; `שיר "1".mp3` keeps the Hebrew; no ending and `video/mp4` gives `.mp4`; empty gives `file`; at most 120 characters, and the ending stays
  - `copyIn`: a file of known size that needs more than the free space minus 100 MB gives `NoSpace` **before** copying; an unknown size that fills the phone in the middle gives `NoSpace` and leaves nothing; an address that is gone gives `Gone`; 0 bytes gives `Empty`; cancel leaves nothing
  - two files with the same name in one job both arrive
- [ ] **Step 2:** `Inbox` copies to `folder/<jobId>/<n>/<safeName>` in blocks of 256 KB.
- [ ] **Step 3:** `ResultStore`. No folder chosen: MediaStore with `RELATIVE_PATH` `Movies/FMX`, `Music/FMX`, `Pictures/FMX`, `Download/FMX`, `IS_PENDING = 1` while writing, then 0. On any error or cancel the row is deleted. MediaStore gives a free name by itself (`a (1).mp4`). A chosen folder: `DocumentsContract.createDocument`, deleted on error; when its access is gone, save to the usual place and tell it.
- [ ] **Step 4: device tests:** `a saved video is in Movies and is whole` (same SHA-256), `a second one gets another name`, `a failed save leaves nothing`.
- [ ] **Step 5:** check, commit `feat: files in and out`.

### Task 9: The queue (HARD)

**Files:** Create `queue/Job.kt`, `JobStore.kt`, `Queue.kt`, `JobRunner.kt`, `run/FfmpegRunner.kt`, `run/Memory.kt`; tests `QueueTest.kt`, `JobStoreTest.kt`, `FfmpegRunnerTest.kt`, `MemoryTest.kt`

**Interfaces:** Produces
```kotlin
@Serializable data class JobSpec(val id: String, val tool: Tool, val sources: List<Source>, val options: Options, val url: String? = null, val keepLarger: Boolean = false)
@Serializable data class Source(val uri: String, val name: String, val size: Long?, val mime: String?)
sealed interface JobState {
    data object Waiting; data class Copying(val progress: Float?); data class Running(val progress: Float?, val detail: String?)
    data class Done(val results: List<Result>, val sizeBefore: Long?); data class Failed(val error: JobError); data object Stopped   // all : JobState
}
data class Result(val uri: String, val name: String, val size: Long)
@Serializable sealed interface JobError { NoSpace(missing), FileGone, EmptyFile, BadFile, Plan(PlanError), TooBigForMemory, ToolFailed(log), NoResult, SiteChanged(log), NoInternet, NotSmaller(before, after), Unknown(log) }
data class Job(val spec: JobSpec, val state: JobState)
interface JobRunner { suspend fun run(spec: JobSpec, onState: (JobState) -> Unit): JobState }
class Queue(runner: JobRunner, store: JobStore, scope: CoroutineScope) {
    val jobs: StateFlow<List<Job>>
    fun add(specs: List<JobSpec>); fun stop(id: String); fun stopAll(); fun retry(id: String, keepLarger: Boolean = false); fun remove(id: String); fun clearFinished()
}
```

- [ ] **Step 1: tests of `Queue`** with a pretend runner and `runTest`:
  - one conversion at a time, and one download beside it
  - `a failed job does not stop the next one`; a runner that throws gives `Unknown`
  - `stop a waiting job` and `stop a running one`: `Stopped`, and the next starts
  - `stop in the moment it ends gives one state only`, tried 1,000 times
  - `retry` starts from the beginning; `remove` of a running job stops it first
  - `after Android closed the app`: jobs that were `Copying` or `Running` come back as `Stopped`, waiting ones as `Waiting`, finished ones as they were
- [ ] **Step 2:** `JobStore`: one JSON file with `AtomicFile`, written on every change of state, but not of progress. A broken file gives an empty queue and is kept as `queue.broken`.
- [ ] **Step 3:** `FfmpegRunner.run(plan, onProgress): RunResult`. Progress as in `ffmpeg.rs`: `out_time_us=` or `out_time_ms=` are both microseconds, divided by `expectedSecs`; `progress=end` is 1.0. Unknown length is `null`. Test with lines, no phone.
- [ ] **Step 4:** `Memory`. The PC gives FFmpeg a memory limit; Android can't. So `fun fitsInMemory(plan: Plan, info: MediaInfo): Boolean`: without `memoryLimit` always true; with video it needs width × height × 1.5 × (fps or 30) × seconds; only sound needs 8 × 48,000 × 2 × seconds; it must be under `memoryLimit`. An unknown length is false. Test: 1080p, 30 fps, 10 s fits in 1 GiB, 12 s does not.
- [ ] **Step 5:** the real `JobRunner` for media: copy in, inspect, `buildPlan` to `work/<id>/out/`, memory, FFmpeg, then look at the result: missing or 0 bytes is `NoResult`; for `Compress`, larger than before is `NotSmaller`, and nothing is saved unless `keepLarger` is true. Save each file, then clear the work folder in **every** case.
- [ ] **Step 6:** check, commit `feat: the queue`.

### Task 10: Work in the background (HARD)

**Files:** Create `work/QueueService.kt`, `Notifications.kt`, `FmxApp.kt`; tests `QueueServiceTest.kt`, device test `BackgroundDeviceTest.kt`

- [ ] **Step 1:** `FmxApp : Application` owns the one `Queue`, `Programs` and `Inbox`. At start: `clearAllExcept` the jobs that are waiting.
- [ ] **Step 2:** `QueueService` starts when a job is added from the screen, and ends when nothing waits or runs. Type: conversions `mediaProcessing` on Android 15 and newer, else `dataSync`; downloads `dataSync`. Permissions in the manifest: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `FOREGROUND_SERVICE_MEDIA_PROCESSING`, `POST_NOTIFICATIONS`, `INTERNET`. Not exported.
- [ ] **Step 3:** `onTimeout(startId, fgsType)`: stop the running jobs, `stopForeground`, `stopSelf` within 2 seconds, and a notification "Android paused FMX. Open it to go on."
- [ ] **Step 4:** one notification, silent, updated at most once a second: name, percent, **Stop**, and "2 more waiting". At the end "3 files ready", a tap opens the result. Refused permission: the work goes on.
- [ ] **Step 5:** heat: `PowerManager.getCurrentThermalStatus()` of `SEVERE` or more: the next job waits, and goes on below it. The clock and the status are passed in.
- [ ] **Step 6: tests:** the service starts with a job and ends after the last; Stop in the notification stops that job; the timeout leaves `Stopped`; the text in the notification has no file name on the lock screen. Device: a job ends while the activity is destroyed.
- [ ] **Step 7:** check, commit `feat: work in the background`.

> **Before Task 11 the owner needs `docs/look.md`,** made with a strong AI: the chosen icon, colors for light and dark, text sizes, the conversion view in frames, and pictures of all six screens.

### Task 11: The look

**Files:** Create `ui/theme/Tokens.kt`, `Theme.kt`, `ui/kit/Page.kt`, `Controls.kt`, `ConversionView.kt`, the icon; tests `ConversionViewTest.kt`, `PicturesTest.kt`

**Interfaces:** Produces `Page(title, onBack, action, buttons, content)`, `MainButton(text, onClick, enabled)`, `SideButton`, `IconAction`, `Chips`, `AppCard`, `AppTextField`, and `ConversionView(from: String, to: String, progress: Float?, sizeBefore: Long?, sizeNow: Long?, isStill: Boolean)`

- [ ] **Step 1:** all colors, sizes, corners and times of `docs/look.md` in `Tokens.kt`. A screen never has a raw one.
- [ ] **Step 2:** the kit. Everything that can be pressed is at least 48 dp and has a spoken name.
- [ ] **Step 3:** `ConversionView`: `progress` alone drives it. Tests: the picture at 0, 0.5 and 1 differ; the percent is there as text; `null` shows "Working" and no number; `isStill` draws no motion. TalkBack reads one sentence.
- [ ] **Step 4:** `PicturesTest` draws each part to `app/build/pictures/`: light, dark, Hebrew, 320 dp wide, text at 200%. **Open them and compare with `docs/look.md`.**
- [ ] **Step 5:** check, commit `feat: the look`.

### Task 12: Home and Choose

**Files:** Create `ui/home/HomeScreen.kt`, `ui/choose/ChooseScreen.kt`, `ChooseViewModel.kt`, `tools/Catalog.kt`; change `MainActivity.kt`, the manifest; tests for each

**Interfaces:** Produces
```kotlin
enum class FileKind { Video, Audio, Picture, Other }
data class ToolGroup(val title: Int, val tools: List<Tool>, val isMore: Boolean)
object Catalog { val ready: Set<Tool>; fun toolsFor(kinds: List<FileKind>): List<ToolGroup>; fun skipped(tool: Tool, kinds: List<FileKind>): Int }
```

- [ ] **Step 1: tests of `Catalog`:** a video first offers Smaller, MP4, MP3, GIF; a song MP3, M4A, WAV; a photo JPG, PNG, WebP; 12 photos and a video show the tools that fit all first and `skipped` says how many files a tool leaves out; Join needs 2 files; a tool that is not in `ready` is never shown.
- [ ] **Step 2:** Home: **Pick files** (system file picker, many files, `video/*`, `audio/*`, `image/*`), **Paste link** (hidden until Task 23), recent results with Share.
- [ ] **Step 3:** share into FMX: `SEND` and `SEND_MULTIPLE` for video, audio and image, and `VIEW`. More than 200 files: the first 200, and it says so. The same share is not taken twice after turning the phone.
- [ ] **Step 4:** Choose: the files with name and size, the groups, a file can be taken out.
- [ ] **Step 5:** pictures of both: empty, one file, many, and a very long name. Check, commit `feat: pick files and choose a tool`.

### Task 13: Options, Working and Done

**Files:** Create `ui/options/OptionRows.kt`, `OptionsScreen.kt`, `OptionsViewModel.kt`, `ui/working/WorkingScreen.kt`, `ui/done/DoneScreen.kt`; tests for each

**Interfaces:** Produces
```kotlin
sealed interface OptionRow { val label: Int; val isMore: Boolean
    data class Choice(…, val values: List<Pair<Int, Options>>, val current: Int) ; data class Slider(…, val range: ClosedFloatingPointRange<Float>, val value: Float, val unit: Int, val set: (Float) -> Options)
    data class Switch(…, val isOn: Boolean, val set: (Boolean) -> Options) ; data class Text(…, val value: String, val isValid: Boolean, val set: (String) -> Options) }
fun optionRows(tool: Tool, options: Options, info: MediaInfo?): List<OptionRow>
```

- [ ] **Step 1: tests of `optionRows`:** MP4 shows Quality and Size first, and Codec, Bitrate, Frames per second, Sound bitrate, Rate, Channels, Volume and Hardware under More; lossless sound has no bitrate; Smaller shows the target size with `suggestedTargetMb`; Size never offers more than the video has. Which codecs a format allows: `encoder_choices` in `catalog.rs`.
- [ ] **Step 2:** the screen: rows, **More**, **Convert** near the thumb. The last options of each tool are remembered. Turning the phone and Android closing the app lose nothing (`SavedStateHandle`).
- [ ] **Step 3:** Working: `ConversionView`, the list of jobs, **Stop**, and leaving it does not stop the work. Copying is its own step: "Getting the file".
- [ ] **Step 4:** Done: size before and after, **Share**, **Open**, **Convert more**. A failed job says what happened and what to do, with **Try again**, and the log under **Details**. Each `JobError` has its own text; a test goes over all of them.
- [ ] **Step 5:** ask for the notification permission at the first **Convert**, once.
- [ ] **Step 6:** `ready` is now Smaller, MP4, MP3 (video and sound), and all of `ToVideo`, `ToAudio`, `ToDevice`. Pictures of all, check, commit `feat: the first whole conversion`.

> ## GATE B (the owner)
> 1. Gallery: share a long video to FMX, Smaller, Convert, press Home, open another app. The notification goes on, and the result is in the gallery.
> 2. Convert again, press **Stop** in the middle: no new file in the gallery.
> 3. Turn the phone in each screen. Swipe FMX away during a conversion, then open it.
> 4. Is this the right direction? Then a review by a strong AI, and only then Stage 2.

---

# Stage 2. All media

### Task 14: Edits of one file

**Files:** `recipes/Clips.kt`, `Recipes.kt`. Out of `open`: `Trim, Split, Crop, Rotate, Speed, RemoveAudio, Delogo, AddSubtitles, ExtractSubtitles, ExtractFrames, Volume, Normalize, Repair, Mux`

- [ ] **Step 1:** port the rest of `plan/clips.rs`, `Orientation.video_filter` of `options.rs`, and these arms of `build` in `plan.rs`.
- [ ] **Step 2:** subtitles in an old encoding: UTF-8 stays; else try UTF-16 by its mark, then windows-1255 when the phone's language is Hebrew, windows-1256 for Arabic, windows-1251 for Russian, else windows-1252; write a UTF-8 copy. Tests with bytes for Hebrew and Russian.
- [ ] **Step 3:** check, commit `feat: edit one file`.

### Task 15: Effects

**Files:** `recipes/Effects.kt`. Out of `open`: `Reverse, Fade, Stabilize, Denoise, Sharpen, AudioDenoise, TrimSilence, Karaoke, ThumbnailSheet, WaveformVideo`

- [ ] **Step 1:** port `media_tools.rs` without `EditTags`. Leave out `uses_vaapi`. Check, commit `feat: effects`.

### Task 16: Joining files (HARD)

**Files:** `recipes/Joins.kt`. Out of `open`: `JoinVideo, JoinAudio, AudioMix, VideoMix, Slideshow`

- [ ] **Step 1:** port `plan/joins.rs`. The seed for Random is a `ULong`: `seed * 6364136223846793005u + 1u`, then `(seed shr 32) % 5u`.
- [ ] **Step 2:** the list of files in Choose can be put in another order, also with TalkBack ("Move up"). Check, commit `feat: join files`.

### Task 17: Pictures

**Files:** Create `pictures/PictureConverter.kt`; tests `PictureConverterTest.kt`, device test

**Interfaces:** Produces `class PictureConverter(context, ffmpegRunner, io) { suspend fun convert(source: File, target: File, format: ImageFormat, options: Options); suspend fun removeDetails(source: File, target: File) }`

- [ ] **Step 1:** read with `ImageDecoder` (it opens HEIC and turns the picture the right way), in software. Over 50 megapixels: smaller while reading. `image_max_side`, `grayscale` and `image_rotation` work as in `convert` of `imaging.rs`.
- [ ] **Step 2:** write JPG 92, 82, 65 for High, Medium, Low, on white where it was see-through; WebP 90, 80, 65; PNG. BMP, TIFF, GIF and AVIF: a PNG first, then FFmpeg with the flags of `codec()` for that format in `catalog.rs`.
- [ ] **Step 3:** `removeDetails`: read, turn, write a new PNG as in `remove_metadata` of `imaging.rs`. Device test: a JPG with a place and a camera name has neither after it, in no `ExifInterface` tag. Moving pictures are refused with a message.
- [ ] **Step 4: device tests:** a turned photo stands right; a see-through PNG to JPG is white, not black; a 100 megapixel picture does not crash. Check, commit `feat: pictures`.

### Task 18: Collage

**Files:** Create `pictures/Collage.kt`, `ui/editors/CollageScreen.kt`; tests

- [ ] **Step 1:** port `JoinLayout.slots` and `collage_slots_for` of `options.rs`, with their tests.
- [ ] **Step 2:** `suspend fun collage(files, options, target)` draws at `collage_size`. The screen shows the same function with a small size. Change the order, layout, gap and frame; move and zoom a photo with two fingers. Check, commit `feat: collage`.

### Task 19: Tags and cover

**Files:** Create `recipes/Tags.kt`, `ui/editors/TagsScreen.kt`; tests. Out of `open`: `EditTags`

- [ ] **Step 1:** port `EditTags` of `media_tools.rs`, and `metadata_flag`, `valid_key`, `valid_fields` and `verify_saved` of `tagging.rs`. After saving, the file is read again, and a missing tag is said.
- [ ] **Step 2:** the screen: title, artist, album, cover; choose or remove the cover; other tags under More. `open` is now empty and the test prints `ANSWER KEY: 252 of 252 right`. Check, commit `feat: tags`.

### Task 20: Trim and crop by hand

**Files:** Create `ui/editors/Frames.kt`, `TrimScreen.kt`, `CropScreen.kt`; tests

**Interfaces:** Produces `class Frames(ffmpegRunner, cache: File) { suspend fun at(file: File, second: Double, maxSide: Int): Bitmap? }` with `-ss <s> -i <file> -frames:v 1`; only the newest question is answered.

- [ ] **Step 1:** Trim: 8 small pictures, two handles, the exact times as text that can be typed, and buttons of 0.1 s. "Exact" is a switch: off is fast and cuts at the nearest key picture. Tests: start never passes end; the text and the handles always agree; a song shows no pictures.
- [ ] **Step 2:** Crop, also for Remove logo: a frame with corners, Free, 1:1, 9:16, 16:9, 4:3, and the numbers. `fun toVideoRect(...)`: from the screen to the picture, even numbers, never outside. Tests with a tall, a wide and a turned video.
- [ ] **Step 3:** check, commit `feat: trim and crop by hand`.

### Task 21: All tools, really tried

**Files:** change `Catalog.kt`, `ChooseScreen.kt`; create `ui/choose/MediaInfoScreen.kt`; device test `EveryToolDeviceTest.kt`

- [ ] **Step 1:** `ready` has every tool but `Download`. Groups as in "What is in it" of `docs/design.md`; old formats are under **More**. Search in the app's language and in English ("smaller", "compress", "קטן"). A long press makes a tool a favorite; favorites stand first.
- [ ] **Step 2:** `optionRows` for every tool, with the limits of `options.rs` and `checks.rs`. A test goes over all tools: it does not crash, and each row's lowest and highest value makes a valid plan.
- [ ] **Step 3:** `EveryToolDeviceTest`: makes a small video, song and picture with FFmpeg, runs **every** tool through the real `JobRunner`, and inspects the result: it opens, has the right kind of tracks, and the length is right within 0.5 s. A list at the end names each tool and its result. **No tool may be left out without the owner's yes.**
- [ ] **Step 4:** subtitles in Hebrew burned into a black video: the picture is not only black. The fonts folder is `filesDir/fonts`, with copies of `Roboto*`, `NotoSansHebrew*` and `NotoNaskhArabic*` from `/system/fonts`. Black? STOP and say so.
- [ ] **Step 5:** check, commit `feat: all media tools`.

> ## GATE C (the owner)
> Try Trim, Crop, Join, a collage, tags, and a photo from your camera. Then a review by a strong AI. Now also ask F-Droid if the ready package is accepted: open an issue at gitlab.com/fdroid/rfp.

---

# Stage 3. Downloads

### Task 22: The yt-dlp commands

**Files:** Create `download/DownloadOptions.kt`, `DownloadArgs.kt`, `DownloadProgress.kt`, `LinkInfo.kt`; tests

**Interfaces:** Produces `fun downloadArgs(url: String, outDir: String, ffmpeg: String, options: DownloadOptions): List<String>`, `class DownloadException(val key: String)`, `fun parseDownloadLine(line: String): DownloadProgress?`, `fun parseLinkInfo(json: String): LinkInfo?`

- [ ] **Step 1:** `DownloadKeyTest`: all 25 cases of `downloads`, args or `error`. Port `args`, `validate` and what they call from `download.rs`.
- [ ] **Step 2:** port `parse_progress`, `human_bytes`, `clock` and `parse_info` with their tests. The words come from `strings.xml`: `DownloadProgress` holds numbers and a step, not text.
- [ ] **Step 3:** check, commit `feat: the yt-dlp commands`.

### Task 23: Download (HARD)

**Files:** Create `download/Downloader.kt`, `ui/home/LinkScreen.kt`; change `JobRunner`, `Queue`, `HomeScreen`, the manifest; tests

- [ ] **Step 1:** `JobSpec` gets `val download: DownloadOptions? = null`; an old saved queue still opens (test). The command is `[python, ytDlp, "--js-runtimes", "quickjs:" + quickJs, "--no-cache-dir"] + downloadArgs(url, <work>/<id>, ffmpeg, options)`, with `Programs.environment`, through `ProcessRunner`. Not through `YoutubeDL.execute`: it can't stop the children.
- [ ] **Step 2:** the work folder stays when a download is stopped or fails, so that **Try again** goes on from the part. `remove` deletes it. Parts older than 7 days go at the start. Test: stop, retry, and the same folder is used.
- [ ] **Step 3:** errors: no network now is `NoInternet`; the network comes back within 2 minutes: once more by itself; "Unsupported URL" and "Unable to extract" are `SiteChanged`: "This site changed, or FMX does not know it. A newer FMX may help."; a login or an age check has its own text.
- [ ] **Step 4:** the link screen: sharing a text with an address opens it, and **Paste link** reads the clipboard only when it is pressed. It shows title, picture, length and the heights there are, then Video or Sound, height, **Download**; playlist, subtitles, part of it and the rest under More. A playlist asks first: "This one" or "All 34".
- [ ] **Step 5:** each finished file goes to its place by kind, playlists to a folder of their own. Check, commit `feat: downloads`.

> ## GATE D (the owner)
> A video, a song, a playlist of 3, subtitles. Turn the internet off in the middle and on again. Press Stop, then Try again. Then a review by a strong AI.

---

# Stage 4. Release

### Task 24: Settings and languages

**Files:** Create `ui/settings/*`, `values-*/strings.xml`, `app/src/github/…/UpdateCheck.kt`, `app/src/fdroid/…/UpdateCheck.kt`; tests

- [ ] **Step 1:** Settings: language, theme, folder for results, debug log, share the log, versions of FFmpeg and yt-dlp, licenses, privacy, source code. The log is at most 1 MB, with no full address and no file name unless the debug log is on.
- [ ] **Step 2:** `UpdateCheck`, only in `github`: once a day at most, only while the app is open, asks GitHub for the newest release, compares numbers (`0.10.0` is newer than `0.9.0`), and shows a row that opens the page. It never downloads. Test: the `fdroid` APK does not contain the text `api.github.com/repos`.
- [ ] **Step 3:** es, fr, de, ru, iw, ar. Texts the PC has: from its `locales/`. Tests: each language has every text with the same `%1$s`; plurals have the forms their language needs.
- [ ] **Step 4:** pictures of **every** screen in Hebrew, 320 dp, tablet, sideways and text at 200%. Check, commit `feat: settings and languages`.

### Task 25: Ready to release

**Files:** Create `proguard-rules.pro`, `.github/workflows/release.yml`, `fastlane/metadata/android/*`, `SECURITY.md`, `THIRD-PARTY-NOTICES.md`; change `README.md`

- [ ] **Step 1:** the owner decides the application id and the version. STOP for the answer.
- [ ] **Step 2:** the release build is made smaller with R8. Keep `com.yausername.**`. Run `EveryToolDeviceTest` against the **release** build: R8 breaks things that debug never shows. Delete the lab of Task 3.
- [ ] **Step 3:** `release.yml` runs for tags `v*`, runs all checks, signs with the key from the repository's secrets, and makes a **draft** release with the APK and its SHA-256. The owner publishes it.
- [ ] **Step 4:** `THIRD-PARTY-NOTICES.md` names FFmpeg, x264, x265, Python, yt-dlp, QuickJS and the package, with versions, licenses and links to the exact source, as the GPL asks.
- [ ] **Step 5:** check, commit `chore: ready to release`.

> ## GATE E (the owner)
> Register at the Android Developer Console with the app id and the key, because Google asks for it worldwide in 2027. Keep a copy of the key outside GitHub. Try the release APK for a week. A last review by a strong AI. Then publish the draft, and send it to F-Droid.
