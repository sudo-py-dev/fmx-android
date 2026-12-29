# Link download decision (not in 0.0.2)

Shared and pasted links, including YouTube links, are received, parsed
and shown with a clear state. This build does not download: it has no
INTERNET permission and ships no yt-dlp.

Before download is added, the owner decides the channel, because it
changes what may ship:

- Google Play: downloading from YouTube likely breaks Play policy on
  facilitating Terms of Service violations. A Play build probably must
  exclude YouTube download.
- F-Droid: prebuilt yt-dlp/Python/QuickJS blobs do not pass
  build-from-source as-is.
- GitHub release: fewest store limits; still needs privacy text, error
  states (no network, site changed, login/age check), and the
  INTERNET permission added back only in that flavor.

Until that decision: no INTERNET, no yt-dlp, honest link screen.
