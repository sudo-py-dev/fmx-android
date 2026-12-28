# FMX for Android: design

**In one sentence:** share or pick a video, sound or picture, or paste a link, choose what it should become, and the phone does it.

Status: for another AI to build with the `android-app` skill, from Task 1 to 25. Checked by a strong AI at the end.

## Why

The videos, music and photos people want to convert are often on their phone. FMX for Android does that there: free, no ads, no account. Files never leave the phone.

**Goals**

- Video, audio, pictures and downloads, each as good as on the PC.
- A shared video becomes a smaller MP4 in four taps: **Share → FMX → Smaller → Convert**.
- A small, clean Kotlin project that one person can keep up.

**Not goals**

- Office, PDF, eBooks, ISO and discs. Recording the screen or sound.
- iPhone, and Google Play.
- Any change to the PC app.

**It fails, even if it works, when** a conversion dies silently in the background, an original file is changed, or a first-time user can't see what to press.

## Decided by the owner

| Question | Answer |
|---|---|
| Core | Only Kotlin, a smaller app |
| Phones | Android only |
| Where people get it | GitHub and F-Droid |
| Releases | One public release, when all is ready |
| First screen | Pick files first, then see only what fits them |
| yt-dlp updates | Only together with FMX |
| Look | Special: its own animated conversion view |
| Options | A few first, all the others under **More** |
| App id | Later, but before the first public release |
| Repository | Its own |

## Approaches

**The core**

- **Only Kotlin, smaller app (chosen).** Simplest project, PC untouched, ready soonest. The recipes exist twice from now on.
- **Shared Rust engine.** Reuses about 14,000 lines and gives documents too, but needs the PC engine split, a bridge, and a harder build.
- **Only Kotlin, everything.** Office and eBooks written again; the most work.

**What converts the media**

- **FFmpeg as a program inside the app (chosen).** Every format and filter the PC has. If it crashes, the app stays open.
- **Android's Media3 Transformer.** Small and fast, but few formats and filters. It can't do MKV to AVI, FLAC, or most of the edits below.

## What is in it

| Part | Tools |
|---|---|
| **Convert video** | MP4, MKV, WebM, MOV, AVI, HEVC, GIF, animated WebP, and the older formats under **More** |
| **Edit video** | Smaller, trim, split, crop, rotate, join, speed, reverse, fade, stabilize, less noise, sharpen, remove a logo, remove or replace sound, subtitles, save frames |
| **Convert audio** | MP3, M4A, AAC, FLAC, WAV, OGG, Opus, ALAC, ringtones, and the older formats under **More** |
| **Edit audio** | Trim, join, mix, volume, even loudness, less noise, cut silence, tags and cover |
| **Pictures** | JPG, PNG, WebP, AVIF; opens HEIC; smaller, collage, slideshow, remove photo details |
| **Ready for** | WhatsApp, YouTube, phones, TVs |
| **Download** | Video or sound from a link, playlists, subtitles, quality |
| **Look inside** | Media info, repair |

APE stays out: it needs a separate program.

## The structure

```
app/src/main/kotlin/…/
  tools/      the list of tools and which files each one fits
  recipes/    tool + files + options -> FFmpeg arguments. Pure, no Android
  run/        starts FFmpeg and yt-dlp, reads progress, stops them
  queue/      jobs, their state, saving and restoring them
  files/      reading shared files, saving results
  download/   yt-dlp arguments and progress
  ui/         the kit, and one folder for each screen
  work/       the background service and its notification
```

- **Recipes are pure functions,** as on the PC (`src/plan.rs`), so each is tested without a phone.
- **They are carried over, not invented again.** `answer-key.json` holds 252 FFmpeg and 25 yt-dlp commands, printed by the PC app 0.7.1 itself. The Kotlin code must produce the same ones. `docs/answer_key.rs` makes a new key after a PC fix.
- **Options are plain data for each tool:** what they are, their limits, and "basic" or "more". One screen draws them all. Only trim, crop, collage and tags have their own.
- **Pictures:** Android's own decoder and encoder for JPG, PNG, WebP and HEIC, and FFmpeg for the rest.
- **No database.** The queue and settings are small saved files.

### Programs inside the app

Android runs programs only from an app's native library folder, so they are packed as `lib….so` and unpacked at install.

All of them come ready in one package from Maven Central, `io.github.junkfood02.youtubedl-android` 0.18.1. It was opened and checked on 2026-12-28:

| Program | In the package |
|---|---|
| FFmpeg, ffprobe | 7.1.1, with x264, x265, VP9, AV1, LAME, Opus, Vorbis, Theora, WebP, AMR, libass and MediaCodec. No JPEG XL |
| Python | 3.12 |
| QuickJS, which YouTube needs | Yes |
| yt-dlp | 2025.11.12, too old. FMX brings its own, 2026.12.12 |

- 64-bit ARM phones. x86-64 only for the emulator in CI. 16 KB memory pages supported.
- Hardware encoding is a switch under **More**, off at first: faster, but larger files for the same quality. If the phone refuses, software is used.
- Subtitles use the phone's own fonts, so Hebrew and Arabic show.
- The package is GPL-3.0, so FMX for Android is GPL-3.0 too. The PC app stays MIT or Apache-2.0.

### Files in and out

- **In:** Android gives an open file, not a path, and a separate program can't use it reliably. So each file is copied to a private folder first, after a check of the free space.
- **Out:** written privately, and moved only when it is finished: **Movies/FMX**, **Music/FMX**, **Pictures/FMX**, **Download/FMX**, or a folder the person chose.
- **Originals are never changed or deleted.**
- Work files go after each job, and leftovers at the next start. Only the part of a stopped download stays, until it is finished or removed from the queue.

### Working in the background

- A foreground service runs the queue, with one notification: name, percent and **Stop**.
- Android 15 and newer allow [6 hours a day](https://developer.android.com/develop/background-work/services/fgs/timeout) in the background for conversions, and 6 for downloads; opening the app resets it. At the limit the job stops cleanly and the notification asks to open FMX.
- One conversion at a time, and one download beside it. When the phone gets very hot, the next job waits and the screen says why.

## The screens

| Screen | What is on it | Main button |
|---|---|---|
| Home | Pick files, paste a link, recent results | **Pick files** |
| Choose | The files, the tools that fit, search, favorites | A tool |
| Options | Preview, a few options, **More** | **Convert** |
| Working | The conversion view, and the queue | **Stop** |
| Done | Result, size before and after | **Share** |
| Settings | Language, theme, folder, logs, about | |

```
 Home                  Choose                Working
+------------------+  +------------------+  +------------------+
| FMX           (o)|  | < trip.mov  1.2GB|  |     trip.mov     |
|                  |  | Suggested        |  |  .------------.  |
|  [ Pick files  ] |  | [Smaller] [MP4]  |  |  | MOV -> MP4 |  |
|  [ Paste link  ] |  | [GIF]     [MP3]  |  |  |    62%     |  |
|                  |  | Edit             |  |  '------------'  |
|  Recent          |  | [Trim] [Crop]    |  | 740 MB -> 95 MB  |
|  trip.mp4  Share |  | All tools      > |  | 2 more waiting   |
|  song.mp3  Share |  | [ Search       ] |  |     [ Stop ]     |
+------------------+  +------------------+  +------------------+
```

- **Its own thing:** the conversion view. The file visibly turns into the new format and shrinks to its real new size as the work goes on. It follows the true progress. With Android's "Remove animations" on, it is a still picture with a bar.
- Icon, look, and light and dark are chosen from pictures before a screen is built.
- Phones, tablets, sideways, large text, TalkBack.
- The PC's 7 languages, with Hebrew and Arabic mirrored. Texts that already exist are taken from the PC's `locales/`.

## When this happens, the app does that

Each row becomes a test.

| When | Then |
|---|---|
| You share 12 photos and a video together | Tools that fit all come first; the others say which files they skip |
| You close the app during a conversion | It goes on, with the notification |
| The phone restarts, or Android closes FMX, during a conversion | The job shows as **Stopped**, with **Try again**. Nothing half-done is in the gallery |
| There is not enough space | FMX says how much is missing before it starts |
| A file with that name exists | The new one gets a number. Nothing is replaced |
| You delete the original while it waits | Only that job fails, with the reason |
| You press **Stop** at 90% | The unfinished file is removed. **Try again** starts from 0 |
| The internet goes away in a download | It tries again for a while, then shows **Try again** and continues from the part it has |
| A site stops working with this yt-dlp | FMX says that the site changed and that a new FMX is needed |
| "Smaller" would make a larger file | FMX says so and keeps nothing, unless you want it anyway |
| A file is broken, or not what its name says | A clear message. The other jobs go on |

## Privacy

- Internet only for downloads and, in the GitHub version, the update check. No counting, no ads. Logs stay on the phone until the person shares them.
- No access to all files: the person picks or shares them. Only the notification permission is asked for, at the first conversion.
- The GitHub version says when there is a newer one and opens its page. The F-Droid version has no such code.

## Order of work

Only the last stage is public. From stage 1 on, you get a private test app after each.

| Stage | What | Done when |
|---|---|---|
| **0. Prove it** | A throwaway app on your phone: run FFmpeg, stop it, hardware encoding, one hour with the screen off, one YouTube download | Each risk below has a yes, or its fallback is chosen |
| **1. Look and core** | Icon and look from pictures. Then Home to Done with Smaller, MP4, MP3 and JPG, in the background | A shared video is converted on your phone, also with the app closed |
| **2. All media** | All the other video, audio and picture tools, with trim, crop, collage and tags | Each tool has a passing test that runs a real conversion |
| **3. Downloads** | Links, playlists, subtitles, sharing a link to FMX | Works on your phone; stops and continues cleanly |
| **4. Release** | F-Droid build from source, signing key, developer registration, README, all languages and screens checked | F-Droid's own build works, and you approve the test app |

## What could go wrong

| Risk | How we find out | Otherwise |
|---|---|---|
| Copying a large video needs space and time | Measured in stage 1 | Show it as its own step, with progress |
| Android stops FFmpeg in the background | Stage 0, one hour, screen off | Link FFmpeg into the app |
| F-Droid may not accept the ready package | Ask F-Droid after stage 1 | GitHub first; build the programs from source for F-Droid |
| yt-dlp breaks between FMX releases (chosen) | Expected | A quick small release; only downloads are affected |
| The app is large | Measure in stages 1 and 3 | Leave out rare encoders |
| PC and phone recipes drift apart (chosen) | A new answer key shows every difference | Carry fixes over at each release |
| Google's [developer verification](https://developer.android.com/blog/posts/android-developer-verification-rolling-out-to-all-developers-on-play-console-and-android-developer-console) goes worldwide in 2027, for apps outside Google Play too | Known | You register, with the app id and key, before the release |

## Decided for you

Say so if one of these is wrong.

- Android 10 and newer: saving to the shared folders without a storage permission starts there.
- Free, no donations screen. No sync with the PC app.
- Its own version number, starting at 0.0.1 for the test apps.

## Left to the builder

Names in the code, exact layout after the look is chosen, library versions, and which old formats go under **More**.
