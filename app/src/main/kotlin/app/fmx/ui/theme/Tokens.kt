package app.fmx.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Every colour, size, corner and time of `LOOK.md`, and nothing else: a screen
 * never holds a raw value. The colours are the desktop FMX's own palette, from
 * `src/theme.rs` of github.com/sudo-py-dev/fmx.
 */
data class Palette(
    val accent: Color,
    val accentHover: Color,
    val accentPressed: Color,
    val onAccent: Color,
    val panel: Color,
    val surface: Color,
    val sidebar: Color,
    val sunken: Color,
    val control: Color,
    val controlHover: Color,
    val controlPressed: Color,
    val border: Color,
    val text: Color,
    val textWeak: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
)

val LightPalette =
    Palette(
        accent = Color(0xFF3584E4),
        accentHover = Color(0xFF4992E9),
        accentPressed = Color(0xFF2A70C7),
        onAccent = Color(0xFFFFFFFF),
        panel = Color(0xFFFAFAFB),
        surface = Color(0xFFFFFFFF),
        sidebar = Color(0xFFEBEBED),
        sunken = Color(0xFFF0F0F2),
        control = Color(0xFFE6E6E8),
        controlHover = Color(0xFFDCDCDE),
        controlPressed = Color(0xFFC8C8CB),
        border = Color(0xFFDEDEE0),
        text = Color(0xFF2E2E32),
        textWeak = Color(0xFF606065),
        success = Color(0xFF1B8553),
        warning = Color(0xFF9C6E03),
        danger = Color(0xFFC01C28),
    )

val DarkPalette =
    Palette(
        accent = Color(0xFF3584E4),
        accentHover = Color(0xFF4992E9),
        accentPressed = Color(0xFF2A70C7),
        onAccent = Color(0xFFFFFFFF),
        panel = Color(0xFF222226),
        surface = Color(0xFF36363A),
        sidebar = Color(0xFF2E2E32),
        sunken = Color(0xFF1D1D20),
        control = Color(0xFF3E3E42),
        controlHover = Color(0xFF4A4A4E),
        controlPressed = Color(0xFF5E5E62),
        border = Color(0xFF444448),
        text = Color(0xFFFFFFFF),
        textWeak = Color(0xFFACACB0),
        success = Color(0xFF57E389),
        warning = Color(0xFFF8E45C),
        danger = Color(0xFFFF7B63),
    )

/** The tool colours of `art.rs`, so a tool keeps the colour it has on the desktop. */
object Hue {
    val blue = Color(0xFF3B82F6)
    val indigo = Color(0xFF6366F1)
    val violet = Color(0xFF8B5CF6)
    val pink = Color(0xFFEC4899)
    val rose = Color(0xFFF43F5E)
    val red = Color(0xFFEF4444)
    val orange = Color(0xFFF97316)
    val amber = Color(0xFFF59E0B)
    val green = Color(0xFF22C55E)
    val emerald = Color(0xFF10B981)
    val teal = Color(0xFF14B8A6)
    val cyan = Color(0xFF06B6D4)
    val sky = Color(0xFF0EA5E9)
    val slate = Color(0xFF64748B)
}

object Sizes {
    val edge = 20.dp
    val gap = 12.dp
    val tight = 8.dp
    val button = 48.dp
    val buttonSmall = 40.dp
    val tile = 40.dp
    val tileSmall = 32.dp
    val border = 1.dp
    val progress = 8.dp
    val icon = 22.dp
}

object Corners {
    val control = 6.dp
    val card = 12.dp
    val sheet = 14.dp
}

/** Sp, not dp: the desktop's own text sizes, in the phone's Roboto. */
object Type {
    val heading = 21.sp
    val body = 15.sp
    val small = 12.sp
    val mono = 13.5.sp

    /** A tool tile's glyph takes 58% of the tile, as on the app icon. */
    const val GLYPH_SHARE = 0.58f
}

/** Milliseconds, from `theme.rs`: MOTION, VALUE_MOTION, PAGE_MOTION. */
object Times {
    const val PRESS = 200
    const val VALUE = 350
    const val PAGE = 300
}
