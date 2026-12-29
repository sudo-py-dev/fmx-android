# FMX for Android

Convert, shrink and edit media on your phone. Pick files, choose a tool,
convert. Results go to Movies, Music, Pictures or Download/FMX, as set in
Settings.

- Works fully offline. No account, no ads, no tracking, no INTERNET
  permission in this build.
- Share files into FMX from any app, or open media with FMX.
- English and Hebrew, light and dark.
- FFmpeg does the conversion work.

## Build

Android 10 (API 29) or newer. Kotlin and Compose.

```sh
./gradlew assembleGithubRelease
```

Flavors: `github` and `fdroid`. Release builds are minified (R8) and
resource-shrunk; see `app/proguard-rules.pro`.

## Signing

Release signing keys are never in this repository. The maintainer signs
release APKs with a saved key kept outside the repo; test builds use a
separate saved test key, so a test build may not install over a release
build. Never commit a keystore or its password.

## License

GPL-3.0. See `LICENSE`. FFmpeg is used under its own license terms.
