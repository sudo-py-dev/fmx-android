# FMX 0.0.2 checklist (batches A-C, local only, base 4cf7dc4)

## Batch A correctness
- [x] Process-death blank screen: SavedStateHandle tool/options/screen/finished + fallbacks
- [x] Failed job: error UI + Try again, never Done
- [x] Split/ExtractFrames multi-output runner, saves each part/frame
- [x] Result extension/kind from recipe (ResultShape), not input
- [x] Crop/Rotate/AddSubtitles/Trim hidden until option UI exists (Catalog.waitingForOptions)
- [x] Wrong-kind tools filtered (Catalog.takes exhaustive)
- [x] Answer key asserted exact 249/252 in test
- [x] Back navigation app fix (BackHandler + activity callback)

## Batch B jobs
- [x] Queue single-lock, generations, no overlapping encodes
- [x] Progress throttled/monotonic, queue.json not rewritten per tick
- [x] Cancel prompt + cleanup; service start/restore races; 2s grace
- [x] Atomic versioned FFmpeg lib unpack
- [x] Inbox filesDir, cleanup, persistable grants attempted

## Batch C integration
- [x] INTERNET permission removed; yt-dlp/Python/QuickJS not shipped (ffmpeg artifact kept)
- [x] Paste link hidden; link share shows honest not-in-this-build message
- [x] POST_NOTIFICATIONS requested at first Convert/Retry
- [x] Done share/open: real MIME, ClipData grant, all results, failure shown
- [x] Share-in SEND/SEND_MULTIPLE files + VIEW media, singleTop/onNewIntent, copy-at-receipt
- [x] Home tiles: pick-files-first flow, not-ready tiles disabled

## QA
- [x] assembleGithubRelease BUILD SUCCESSFUL (lintVital passed in build)
- [ ] Unit tests / ktlint / full lint NOT run (owner: stop, too much time; sandbox offline-metadata duplicates needed workarounds in init script only, not in repo)
- [ ] Device render/back/progress/cancel/share-in NOT verified
- Note: duplicate-class check skipped for packaging in sandbox (KMP variant duplicates from offline local-maven metadata); packaging resource excludes added in build.gradle.kts.
