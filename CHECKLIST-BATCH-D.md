# FMX remaining fixes checklist (local only, base 4cf7dc4 + A-C)

## Batch D polish
- [x] Accent white-on-accent 4.95:1 AA (#2A70C7); tool hues darkened >=3:1 white glyph
- [x] Chips/buttons 48dp, press flex 0.98 on Times.PRESS, clipped rounded shapes
- [x] Spacing tokens only (card/row/tile padding), max content 640dp tablet, adaptive grid
- [x] RTL chevron mirrors, Hebrew strings 127/127 keys (app_name untranslatable)
- [x] Empty states: Working, Choose pictures, Options none; indeterminate progress sweep
- [x] Dark splash (values-night), light splash panel colour
- [x] Hardcoded error/notification text to resources, localized EN/HE
- [x] Double-tap start guard, TalkBack labels (icon actions, conversion sentence)
- [x] Replica qa/replica-batch-d.png inspected light/dark/Hebrew RTL/320dp/200%

## Settings + languages
- [x] Settings screen: appearance System/Light/Dark applied at once
- [x] Language System/English/Hebrew, LocaleManager API33+ and fallback recreate
- [x] Results folder: Movies/Music/Pictures or Download/FMX, honoured in ResultStore
- [x] Notifications row shows state, opens Android notification settings
- [x] About row with version and license
- [x] Gear on Home, real drawn icon, pressable

## Integration
- [x] Share-in text/URL parsed (YouTube named), Link screen clear state, copy/open browser
- [x] Paste link reads clipboard only on press, no-link message
- [x] No INTERNET / yt-dlp re-added; LINK-DECISION.md channel note
- [x] Shortcuts: Pick files, Settings; monochrome/themed icon already present
- [x] Predictive back callback already enabled; drag-and-drop media onto Home

## Code quality / release prep
- [x] Unused datastore/exif deps removed
- [x] Touched >200-line files split (Controls, HomeScreen); MainActivity/ViewModel still >200, named
- [x] README, CHANGELOG, SECURITY, .github/dependabot.yml, signing docs in README
- [x] R8 minify + shrink resources on, proguard-rules.pro
- [x] check.sh fast: all OK (answer key, no !!/TODO, no file >300 lines)
- [x] ktlint standalone jar format pass; XML parse ok; EN/HE strings 128/127, format args match
- [ ] Gradle compile/tests/lint/build BLOCKED in sandbox: daemon dispatch loopback TCP refused (9.5 and 9.9.4, --no-daemon and --foreground); compile not proven
- [ ] Device render/back/progress/cancel/share-in/settings not verified
- Note: no APK built in this pass, per instruction; wrap on request
