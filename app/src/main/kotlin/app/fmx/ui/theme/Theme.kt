package app.fmx.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/** The palette of the screen being drawn. */
val LocalPalette = staticCompositionLocalOf { LightPalette }

/** True when the phone asks for less motion: every time in `Times` becomes zero. */
val LocalReduceMotion = staticCompositionLocalOf { false }

/** A time in milliseconds, zero when the phone asks for less motion. */
@Composable
fun motion(millis: Int): Int = if (LocalReduceMotion.current) 0 else millis

private fun scheme(p: Palette) =
    (if (p == DarkPalette) darkColorScheme() else lightColorScheme()).copy(
        primary = p.accent,
        onPrimary = p.onAccent,
        primaryContainer = p.accent,
        onPrimaryContainer = p.onAccent,
        background = p.panel,
        onBackground = p.text,
        surface = p.surface,
        onSurface = p.text,
        surfaceVariant = p.control,
        onSurfaceVariant = p.textWeak,
        outline = p.border,
        error = p.danger,
        onError = p.onAccent,
    )

private val type =
    Typography(
        headlineMedium =
            TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = Type.heading),
        titleLarge =
            TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = Type.heading),
        bodyLarge =
            TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = Type.body),
        bodyMedium =
            TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = Type.body),
        bodySmall =
            TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = Type.small),
        labelLarge =
            TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = Type.body),
    )

/** The look of the app: the desktop FMX's palette in light and dark, and its type sizes. */
@Composable
fun FmxTheme(
    dark: Boolean = isSystemInDarkTheme(),
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = if (dark) DarkPalette else LightPalette
    CompositionLocalProvider(LocalPalette provides palette, LocalReduceMotion provides reduceMotion) {
        MaterialTheme(colorScheme = scheme(palette), typography = type, content = content)
    }
}
