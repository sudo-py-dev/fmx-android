# Changelog

## 0.0.3

- Fix: five libraries FFmpeg needs (libc++_shared, libcrypto, libexpat,
  libandroid-support, libandroid-posix-semaphore) ship in the app again,
  so converting works after the Python package was removed.
- Burger menu: side drawer with Video, Audio, Image, Paste link and
  Settings, as the desktop's topics.

## 0.0.2

- Correctness: process-death restore, failed jobs show the error with
  Try again, Split and ExtractFrames save every part, result kind from
  the tool, tools without option UI hidden, wrong-kind tools filtered.
- Jobs: queue races fixed, progress throttled and monotonic, cancel
  cleans up, atomic FFmpeg library unpack, inbox in private storage.
- Integration: share files in, open media with FMX, notification
  permission asked at first Convert, Done share/open fixed, Paste link
  and shared links shown with a clear state (no downloading in this
  build), app shortcuts, drag and drop.
- Settings: appearance, language (English/Hebrew), results folder,
  notifications, about.
- Polish: AA contrast accent, 48dp chips, press flex, RTL chevron,
  tablet width, dark splash, localized errors and notifications.
- No INTERNET permission; yt-dlp not shipped in this build.
- R8 minify and resource shrink on for release.

## 0.0.1

- First build: pick files, choose a tool, convert with FFmpeg.
