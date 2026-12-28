# LOOK

Step 2 of the `android-app` skill, for the owner to choose from. The pictures are
`/downloads/fmx-look/*.png`: `icon-1`, `icon-2`, `icon-3`, and for each look a
`look-<letter>-home` and a `look-<letter>-working` screen.

Nothing here is built yet. Task 11 starts after the owner picks one icon and one look.

## The three icons

| | Idea | What it says |
|---|---|---|
| **1** | A blue gradient squircle, two arrows turning around a white play button | the file goes round and comes out as something else. Closest to the FMX and SignalMap icons he already has |
| **2** | Near-black squircle, four white bars that thin out, a blue arrow pushing the last one out | a list of tracks becoming one file |
| **3** | Near-black squircle, a white circle and a blue rounded square overlapping, a white triangle in the middle | three kinds of file, one app |

The recommendation is **1**: it keeps the brand style of his other apps (blue gradient, one white shape), and it still reads at 48 dp.

## The three looks

| | Name | Light | Dark | Type | Own thing |
|---|---|---|---|---|---|
| **A** | **Paper** | `#F7F8FB` background, `#FFFFFF` cards, ink `#141821`, sub `#6E7684` | inverts to `#0C0E14` with `#181C26` cards | DejaVu Sans Bold headings, 24 dp body | the flattest and quietest: one filled button, one outlined, cards with no shadow |
| **B** | **Ink** | `#0C0E14` first: this look is dark-first, the light version is the exception | `#0C0E14` background, `#F5F7FC` ink, accent `#78BEFF` | bold, tight corners (6 to 10 dp) | square corners and one accent colour used only where a hand goes |
| **C** | **Glass** | gradient `#181E38` to `#0A0C18` behind everything | same, darker | light type, wide letter spacing | cards that sit on the gradient, the accent `#8CC8FF` for the moving part only |

The recommendation is **A** for daylight use with **B** as the dark theme, because the app is used in a hurry on a phone in the street; C is the prettiest but the gradient costs contrast on a sunny screen.

## The conversion view

In every look the same thing happens, in three frames:

1. the source name and its format at the top of a panel, the percent large under it
2. the bar fills to the true progress; the size line under the panel counts down from the old size to the new one
3. at the end the panel shows the new format, the real new size, and **Share** takes the place of **Stop**

With Android's "Remove animations" on it is frame 2 only, without motion.

## Settings

Rows, in this order, exactly as `screens.md` asks:

- Language (English, Español, Français, Deutsch, Русский, עברית, العربية)
- Theme (System, Light, Dark)
- Folder for results (the usual place, or a folder he picks)
- Debug log (off), Share the log
- FFmpeg version, yt-dlp version
- Licenses, Privacy, Source code
- About FMX, version

## What the owner answers

1. Which icon: 1, 2 or 3.
2. Which look: A, B or C.
3. Is the Settings list right, or is something missing.

The answers go here, and Task 11 builds only them.
