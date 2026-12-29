# FMX release rules. FFmpeg runs as a program; nothing is reflected by name.
# Saved queue/options are read by our own serializers, whose names R8 keeps
# through the kotlinx-serialization plugin rules.
-keepattributes Signature, InnerClasses, EnclosingMethod
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**

# The ffmpeg package's init names this; we never call it (no yt-dlp ships).
-dontwarn com.yausername.youtubedl_android.YoutubeDLException
