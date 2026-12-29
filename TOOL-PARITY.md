# Tool parity: desktop FMX vs FMX for Android

Desktop reference: `fmx-pc` at `ea90faa` (`src/catalog.rs` is the inventory).
Android: this tree, recipes in `app/src/main/kotlin/app/fmx/recipes/`,
catalog in `app/src/main/kotlin/app/fmx/tools/Catalog.kt`.

How to read "Works / tested how":

- **Answer key**: the recipe produces byte-identical FFmpeg arguments to the
  desktop for the cases in `answer-key.json` (252 of 252, `AnswerKeyTest`).
- **Recipe-tested**: `ParityTest` builds a plan for every ready tool from
  suitable fake files and options and checks the result ending.
- **Host-ffmpeg-tested**: the parent ran the default recipes on generated
  samples with host FFmpeg 9.1: 75 of 76 ran (Crop and Delogo need an input
  of at least 640x360; AMR needs `libopencore_amrnb`, absent on the host but
  present in the bundled Android FFmpeg, verified by strings). Image
  outputs by extension all ran on the host, including JXL; ICO fails above
  256x256, so the Android ICO recipe scales to fit 256x256.
- Nothing here is device-tested. A recipe that builds and runs on the host
  can still fail on the phone if the bundled FFmpeg lacks an encoder; the
  known case is JPEG XL (`libjxl` absent from the bundled `libavcodec.so`,
  verified by strings), which is therefore not offered.

Count: the desktop offers **122 actions** (61 format/device conversions and
61 tools). Android offers **92** of them today: 16 video formats, 19 of 20
audio formats, 14 of 15 image formats, 10 devices, and 33 simple tools.
The 30 missing are APE, JPEG XL, all 16 document actions, all 4 capture
actions, all 7 disc/ROM actions, and MediaInfo as a tool (the probe data
exists; it is a screen, not a recipe).

## First: Cut/Trim, Speed, Crop, Rotate, Add subtitles

These five were verified first, recipe by recipe against the desktop plan
code (`src/plan/clips.rs`, `src/plan.rs`) and the answer key.

| Desktop | Android | Works / tested how | Gap reason |
|---|---|---|---|
| Trim (Cut) | Ready, `Tool.Simple.Trim` | Answer key 3/3 (default, fast, exact); ParityTest fast vs exact; host-ffmpeg-tested | Option UI: start/end fields, Fast cut switch, exact reveals Quality+Size; Convert blocked on empty/bad window |
| Speed | Ready, `Tool.Simple.Speed` | Answer key 7/7 (0.25, 0.5, 2, 4, no sound, song); ParityTest video, audio-only, clamp; host-ffmpeg-tested | Option UI: 0.25-4 slider in 0.05 steps + Quality |
| Crop | Ready, `Tool.Simple.Crop` | Answer key 1/1; ParityTest with a crop rectangle; host run needs a 640x360 or larger input | Option UI: x/y/w/h fields + aspect chips + Quality |
| Rotate | Ready, `Tool.Simple.Rotate` | Answer key 9/9 (turns 0-3, mirror on/off, no-rotation error); ParityTest | Option UI: 0.25-4 slider in 0.05 steps + Quality |
| Add subtitles | Ready, `Tool.Simple.AddSubtitles` | Answer key 1/1; ParityTest with a subtitle path; host-ffmpeg-tested | Option UI: subtitle file picker copies via inbox; Convert blocked until picked |

Behavior, desktop vs Android (identical, because the arguments are):

- **Trim fast** (`streamCopy`, the default): `-ss`/`-to` before `-i`
  (input seeking), tracks copied, `-avoid_negative_ts make_zero`. Fast,
  but the cut lands on a keyframe. **Trim exact** (`streamCopy=false`):
  same seeking, video re-encoded in its own format, frame-accurate.
  Audio-only exact trim re-encodes nothing extra: the seeked audio is
  written as-is, exactly as the desktop does. An empty or backwards
  window is rejected before anything runs (`EmptyTrimWindow`,
  `BadTimestamp`).
- **Speed**: factor clamped to the desktop's 0.25 to 4. Sound gets an
  `atempo` chain (stages of at most 2, so 4 is `atempo=2,atempo=2`,
  0.25 is `atempo=0.5,atempo=0.5`); picture gets `setpts=PTS/<factor>`
  and a re-encode in its own format with the volume gain forced to 0 so
  `atempo` stays the only audio filter. Audio-only input: `atempo` only,
  no `setpts`, container kept. Video without sound: `setpts` only.
  Expected duration is duration / factor in both.
- **Crop**: rectangle checked against the real picture size
  (`InvalidRect`), width/height rounded down to even, re-encoded in the
  input's format. No rectangle is `NoCropArea`, never a silent no-op.
- **Rotate**: turns and mirror become `transpose`/`hflip`/`vflip`
  (mirror first, then turn, as the desktop orders them); no turn and no
  mirror is `NoRotation`.
- **Add subtitles**: the subtitle file is a second input, all original
  tracks are copied, the subtitle track is mapped in, and the result is
  always Matroska (`.mkv`), which stores SRT, ASS and WebVTT as they are.
  No subtitle file is `NoSubtitleFile`. This muxes a track; it does not
  burn subtitles into the picture (that is the watermark/subtitle edit on
  a conversion, not this tool).


## Video: convert (16 formats)

| Desktop | Android | Works / tested how | Gap reason |
|---|---|---|---|
| To video: MP4 | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To video: MP4 (H.265) | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To video: MKV | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To video: WebM | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To video: MOV | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To video: AVI | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To video: FLV | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To video: WMV | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To video: MPG | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To video: VOB (DVD) | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To video: TS | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To video: OGV | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To video: 3GP | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To video: SWF | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To video: GIF (animated) | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To video: WebP (animated) | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |

## Video: edit, improve, subtitles, frames

| Desktop | Android | Works / tested how | Gap reason |
|---|---|---|---|
| Join video | Ready | Answer key 2/2; recipe-tested; host-ffmpeg-tested |  |
| Video mix | Ready | Answer key 3/3; recipe-tested; host-ffmpeg-tested |  |
| Mux (video + sound) | Ready | Answer key 1/1; recipe-tested; host-ffmpeg-tested |  |
| Crop | Ready | See first section |  |
| Rotate | Ready | See first section |  |
| Compress (smaller) | Ready | Answer key 7/7; recipe-tested; host-ffmpeg-tested |  |
| Remove audio | Ready | Answer key 3/3; recipe-tested; host-ffmpeg-tested |  |
| Stabilize | Ready | Answer key 1/1; recipe-tested; host-ffmpeg-tested |  |
| Denoise (video) | Ready | Answer key 2/2; recipe-tested; host-ffmpeg-tested |  |
| Sharpen | Ready | Answer key 2/2; recipe-tested; host-ffmpeg-tested |  |
| Delogo | Ready | Answer key 2/2; recipe-tested; host run needs a 640x360 or larger input |  |
| Add subtitles | Ready | See first section |  |
| Extract subtitles | Ready | Answer key 1/1; recipe-tested; host-ffmpeg-tested |  |
| Slideshow | Ready | Answer key 5/5; recipe-tested; host-ffmpeg-tested |  |
| Extract frames | Ready | Answer key 4/4; recipe-tested; host-ffmpeg-tested |  |
| Thumbnail sheet | Ready | Answer key 4/4; recipe-tested; host-ffmpeg-tested |  |

## Audio: convert (20 formats)

| Desktop | Android | Works / tested how | Gap reason |
|---|---|---|---|
| To audio: MP3 | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To audio: AAC | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To audio: M4A | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To audio: M4R (iPhone ringtone) | Ready | Answer key; recipe-tested; host-ffmpeg-tested; capped at 40 s like the desktop |  |
| To audio: FLAC | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To audio: WAV | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To audio: OGG | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To audio: Opus | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To audio: WMA | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To audio: AIFF | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To audio: AC3 | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To audio: MP2 | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To audio: WavPack | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To audio: MKA | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To audio: MMF | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To audio: AMR | Ready | Answer key; recipe-tested; host lacks libopencore_amrnb, bundled Android FFmpeg has it (strings) |  |
| To audio: ALAC (Apple Lossless) | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To audio: CAF | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To audio: AU | Ready | Answer key; recipe-tested; host-ffmpeg-tested |  |
| To audio: APE (Monkey's Audio) | Not offered | Not implemented | FFmpeg cannot write APE. The desktop encodes a WAV and hands it to the external Monkey's Audio program (`mac`, Windows installer). Without it a `.ape` file would be a WAV with the wrong name, so the format is not in the Android catalog at all |

## Audio: edit and cleanup

| Desktop | Android | Works / tested how | Gap reason |
|---|---|---|---|
| Join audio | Ready | Answer key 2/2; recipe-tested; host-ffmpeg-tested |  |
| Audio mix | Ready | Answer key 1/1; recipe-tested; host-ffmpeg-tested |  |
| Volume | Ready | Answer key 3/3; recipe-tested; host-ffmpeg-tested |  |
| Edit tags | Ready | Answer key 3/3 (default, cover to M4A, remove cover), ported from `media_tools.rs`; recipe-tested incl. scopes and extra tags; host-ffmpeg-tested |  |
| Waveform video | Ready | Answer key 2/2; recipe-tested; host-ffmpeg-tested |  |
| Audio denoise | Ready | Answer key 2/2; recipe-tested; host-ffmpeg-tested |  |
| Trim silence | Ready | Answer key 1/1; recipe-tested; host-ffmpeg-tested |  |
| Karaoke (vocal reduction) | Ready | Answer key 3/3; recipe-tested; host-ffmpeg-tested |  |
| Normalize | Ready | Answer key 1/1; recipe-tested; host-ffmpeg-tested |  |

## Image: convert (15 formats) and utilities (2)

The desktop writes most pictures with its native image library and only AVIF, JPEG XL, PCX and lossy WebP through FFmpeg. Android runs every format through FFmpeg in one frame (`-frames:v 1 -update 1`), honoring max side (clamped 16 to 16384, never grows), rotation, grayscale and quality (JPEG 92/82/65 mapped to `-q:v` 2/3/6, WebP `-quality` 90/80/65, AVIF the desktop's fixed `-crf 30`). Metadata never carries over (`-map_metadata -1`). Known differences: transparency is dropped, not flattened onto white, for formats without alpha; an animated input contributes its first frame; format presets and the watermark overlay are not in the Android recipe yet.

| Desktop | Android | Works / tested how | Gap reason |
|---|---|---|---|
| To image: PNG | Ready | Recipe-tested (ParityTest, every ready tool); host-ffmpeg-tested by extension |  |
| To image: JPG | Ready | Recipe-tested (ParityTest, every ready tool); host-ffmpeg-tested by extension |  |
| To image: WebP | Ready | Recipe-tested (ParityTest, every ready tool); host-ffmpeg-tested by extension |  |
| To image: BMP | Ready | Recipe-tested (ParityTest, every ready tool); host-ffmpeg-tested by extension |  |
| To image: TIFF | Ready | Recipe-tested (ParityTest, every ready tool); host-ffmpeg-tested by extension |  |
| To image: GIF | Ready | Recipe-tested (ParityTest, every ready tool); host-ffmpeg-tested by extension |  |
| To image: ICO | Ready | Recipe-tested; host-ffmpeg-tested; recipe scales to fit 256x256 (ICO limit) and writes 32-bit BMP in the ICO |  |
| To image: TGA | Ready | Recipe-tested (ParityTest, every ready tool); host-ffmpeg-tested by extension |  |
| To image: QOI | Ready | Recipe-tested (ParityTest, every ready tool); host-ffmpeg-tested by extension |  |
| To image: AVIF | Ready | Recipe-tested; host-ffmpeg-tested; desktop flags `-c:v libaom-av1 -still-picture 1 -crf 30 -cpu-used 6` |  |
| To image: PCX | Ready | Recipe-tested (ParityTest, every ready tool); host-ffmpeg-tested by extension |  |
| To image: PPM | Ready | Recipe-tested (ParityTest, every ready tool); host-ffmpeg-tested by extension |  |
| To image: PGM (grayscale) | Ready | Recipe-tested (ParityTest, every ready tool); host-ffmpeg-tested by extension |  |
| To image: PAM | Ready | Recipe-tested (ParityTest, every ready tool); host-ffmpeg-tested by extension |  |
| To image: JPEG XL | In the format list, not offered | Recipe exists (`-c:v libjxl -distance 1`, the desktop flags) and runs on host FFmpeg | The bundled Android FFmpeg has no libjxl encoder (verified: no `libjxl` in `libavcodec.so` strings), so offering it would only fail on the phone |
| Join images (collage / strip) | Ready, needs 2+ pictures | Recipe-tested: Grid2/Grid3/Featured collage (square canvas `collageSize` clamped 256 to 4096, white, gap inset on every side, crop-to-fill or fit-with-white-pad, per-photo zoom/position/turns) and Vertical/Horizontal strip (smallest width/height, no gap, desktop size caps); result is always PNG | Fine angle and rounded/circle tile corners are not rendered; Square/Circle frame shapes adjust the slot only. No collage editor UI yet (UI slice) |
| Remove image metadata | Ready | Recipe-tested; re-encodes in the same format with `-map_metadata -1 -map_chapters -1`, result keeps its ending | Desktop accepts only PNG/WebP/JPEG/BMP and writes PNG; Android keeps the format for any writable picture format. JPEG XL and HEIC are refused with an error (no encoder), animated pictures keep only the first frame, JPEG/WebP re-encode at the chosen quality |

## Document (16 actions)

| Desktop | Android | Works / tested how | Gap reason |
|---|---|---|---|
| Office to PDF | Not offered | Not implemented | Desktop delegates to LibreOffice (`soffice`). No office engine on Android and none bundled; needs a document engine decision |
| Images to PDF | Not offered | Not implemented | Desktop writes the PDF itself (`imaging.rs`). Possible on Android later with a small PDF writer; not implemented in this slice |
| PDF to Word | Not offered | Not implemented | Desktop converts with its own PDF/office code plus LibreOffice paths. No PDF engine on Android yet |
| PDF to Excel | Not offered | Not implemented | Desktop parses tables itself (`spreadsheet.rs`). No PDF engine on Android yet |
| PDF to text | Not offered | Not implemented | Desktop delegates to Poppler `pdftotext`. No Poppler on Android; needs a PDF text engine |
| PDF to HTML | Not offered | Not implemented | Desktop delegates to Poppler `pdftohtml`. No Poppler on Android; needs a PDF engine |
| PDF to images | Not offered | Not implemented | Desktop delegates to Poppler `pdftoppm`. Android has `PdfRenderer` in the platform, so this is feasible later; not implemented in this slice |
| PDF merge | Not offered | Not implemented | Desktop delegates to Poppler `pdfunite`. Feasible later with a PDF library; not implemented |
| PDF split | Not offered | Not implemented | Desktop delegates to Poppler `pdfseparate`. Feasible later with a PDF library; not implemented |
| PDF compress | Not offered | Not implemented | Desktop delegates to Ghostscript. No Ghostscript on Android; needs an engine decision |
| To ebook: EPUB | Not offered | Not implemented | Desktop writes EPUB/FB2/PDF/TXT itself and delegates MOBI/AZW3 to Calibre (`ebook-convert`). No ebook engine on Android yet |
| To ebook: MOBI | Not offered | Not implemented | Desktop writes EPUB/FB2/PDF/TXT itself and delegates MOBI/AZW3 to Calibre (`ebook-convert`). No ebook engine on Android yet |
| To ebook: AZW3 | Not offered | Not implemented | Desktop writes EPUB/FB2/PDF/TXT itself and delegates MOBI/AZW3 to Calibre (`ebook-convert`). No ebook engine on Android yet |
| To ebook: FB2 | Not offered | Not implemented | Desktop writes EPUB/FB2/PDF/TXT itself and delegates MOBI/AZW3 to Calibre (`ebook-convert`). No ebook engine on Android yet |
| To ebook: PDF (ebook) | Not offered | Not implemented | Desktop writes EPUB/FB2/PDF/TXT itself and delegates MOBI/AZW3 to Calibre (`ebook-convert`). No ebook engine on Android yet |
| To ebook: TXT (ebook) | Not offered | Not implemented | Desktop writes EPUB/FB2/PDF/TXT itself and delegates MOBI/AZW3 to Calibre (`ebook-convert`). No ebook engine on Android yet |

## Capture (4 actions)

| Desktop | Android | Works / tested how | Gap reason |
|---|---|---|---|
| Download (URL) | Not offered | Not implemented | Desktop delegates to yt-dlp. Android has a link screen from earlier work, but whether downloading ships, and with what engine and permissions, is an open product decision; the recipe slice does not decide it |
| Record (screen) | Not offered | Not implemented | Needs Android MediaProjection with its consent flow and a foreground service; future work, not a recipe |
| Record audio | Not offered | Not implemented | Needs microphone permission and an Android recorder (MediaRecorder/AudioRecord); future work, not a recipe |
| Screenshot | Not offered | Not implemented | Needs MediaProjection consent like screen recording; future work, not a recipe |

## Devices (10 profiles)

| Desktop | Android | Works / tested how | Gap reason |
|---|---|---|---|
| To device: iPhone | Ready | Answer key (12 cases across the 10 profiles); recipe-tested; host-ffmpeg-tested |  |
| To device: iPad | Ready | Answer key (12 cases across the 10 profiles); recipe-tested; host-ffmpeg-tested |  |
| To device: Android phone | Ready | Answer key (12 cases across the 10 profiles); recipe-tested; host-ffmpeg-tested |  |
| To device: Android tablet | Ready | Answer key (12 cases across the 10 profiles); recipe-tested; host-ffmpeg-tested |  |
| To device: PSP | Ready | Answer key (12 cases across the 10 profiles); recipe-tested; host-ffmpeg-tested |  |
| To device: PS Vita | Ready | Answer key (12 cases across the 10 profiles); recipe-tested; host-ffmpeg-tested |  |
| To device: Xbox | Ready | Answer key (12 cases across the 10 profiles); recipe-tested; host-ffmpeg-tested |  |
| To device: Smart TV | Ready | Answer key (12 cases across the 10 profiles); recipe-tested; host-ffmpeg-tested |  |
| To device: YouTube | Ready | Answer key (12 cases across the 10 profiles); recipe-tested; host-ffmpeg-tested |  |
| To device: WhatsApp | Ready | Answer key (12 cases across the 10 profiles); recipe-tested; host-ffmpeg-tested |  |

## ROM / discs (7 actions)

| Desktop | Android | Works / tested how | Gap reason |
|---|---|---|---|
| DVD to video | Not offered | Not implemented | Needs an optical disc or a VIDEO_TS folder and the DVD demuxer path; phones have no optical drive and Android storage access does not expose disc structures |
| Blu-ray to video | Not offered | Not implemented | Same: optical disc / BDMV structure, no drive on a phone |
| CD to audio | Not offered | Not implemented | Needs an optical drive to rip; no drive on a phone |
| Disc to ISO | Not offered | Not implemented | Reads a disc device or image byte for byte; no optical drive on a phone |
| Folder to ISO | Not offered | Not implemented | Desktop delegates to xorriso. No xorriso on Android; an ISO writer is possible later but is not a media recipe |
| ISO to CSO | Not offered | Not implemented | Desktop compresses itself (`cso.rs`). Pure file work, feasible later in Kotlin; not implemented in this slice |
| CSO to ISO | Not offered | Not implemented | Desktop decompresses itself (`cso.rs`). Pure file work, feasible later in Kotlin; not implemented in this slice |

## Utilities (7 actions)

| Desktop | Android | Works / tested how | Gap reason |
|---|---|---|---|
| Trim | Ready | See first section |  |
| Split | Ready | Answer key 3/3; recipe-tested; host-ffmpeg-tested |  |
| Speed | Ready | See first section |  |
| Reverse | Ready | Answer key 3/3; recipe-tested; host-ffmpeg-tested |  |
| Fade | Ready | Answer key 4/4; recipe-tested; host-ffmpeg-tested |  |
| Repair | Ready | Answer key 1/1; recipe-tested; host-ffmpeg-tested |  |
| Media info | Not offered as a tool | Probe data exists in the app (`MediaInfo` from FFprobe); no recipe and no answer-key cases | It is a screen, not a conversion. Offer it when the UI slice shows the probe data as a tool |

## What is not proven

- No device or emulator run in this slice. Encoders are assumed present in
  the bundled FFmpeg except where strings were checked (libjxl absent,
  libopencore_amrnb present). If another encoder is missing on the phone,
  that tool fails at run time until it is removed from `Catalog.ready`.
- Option UI landed with this parity pass: Trim start/end + Fast cut,
  Speed slider, Crop fields/aspect chips, Rotate turns/mirror, subtitle
  and cover file pickers, EditTags fields, and rows for Split, Volume,
  Fade, effects strengths, frames, slideshow, mixes, image options and
  encoders. Convert is blocked with a hint when a required option is
  missing or invalid. Drawer topics: Video, Audio, Image, Devices,
  Utilities.
