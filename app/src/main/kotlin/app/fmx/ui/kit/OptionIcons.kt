package app.fmx.ui.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import app.fmx.ui.theme.Sizes

/** Icons for the option cards and the Utilities topic, same stroke as the rest. */

@Composable
fun WrenchIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        // An open jaw at the top, a handle running down to the start corner.
        val jaw = Path()
        jaw.moveTo(w * 0.72f, h * 0.12f)
        jaw.lineTo(w * 0.6f, h * 0.3f)
        jaw.lineTo(w * 0.42f, h * 0.42f)
        jaw.lineTo(w * 0.2f, h * 0.64f)
        drawPath(jaw, color = colour, style = strokeOf(w))
        drawLine(colour, Offset(w * 0.88f, h * 0.3f), Offset(w * 0.72f, h * 0.12f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.88f, h * 0.3f), Offset(w * 0.58f, h * 0.58f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.42f, h * 0.58f), Offset(w * 0.18f, h * 0.82f), strokeWidth = w * 0.13f, cap = StrokeCap.Round)
    }
}

@Composable
fun SlidersIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        listOf(0.28f to 0.62f, 0.52f to 0.34f, 0.76f to 0.7f).forEach { (y, knob) ->
            drawLine(colour, Offset(w * 0.14f, h * y), Offset(w * 0.86f, h * y), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
            drawCircle(color = colour, radius = w * 0.09f, center = Offset(w * knob, h * y))
        }
    }
}

@Composable
fun ClockIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        drawCircle(color = colour, radius = w * 0.38f, center = center, style = strokeOf(w))
        drawLine(colour, center, Offset(w * 0.5f, h * 0.3f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, center, Offset(w * 0.66f, h * 0.58f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    }
}

@Composable
fun CropIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        // The crop frame: two corner brackets facing each other.
        drawLine(colour, Offset(w * 0.3f, h * 0.12f), Offset(w * 0.3f, h * 0.7f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.3f, h * 0.7f), Offset(w * 0.88f, h * 0.7f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.7f, h * 0.88f), Offset(w * 0.7f, h * 0.3f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.7f, h * 0.3f), Offset(w * 0.12f, h * 0.3f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    }
}

@Composable
fun TagIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        val tag = Path()
        tag.moveTo(w * 0.14f, h * 0.14f)
        tag.lineTo(w * 0.52f, h * 0.14f)
        tag.lineTo(w * 0.88f, h * 0.5f)
        tag.lineTo(w * 0.5f, h * 0.88f)
        tag.lineTo(w * 0.14f, h * 0.52f)
        tag.close()
        drawPath(tag, color = colour, style = strokeOf(w))
        drawCircle(color = colour, radius = w * 0.06f, center = Offset(w * 0.3f, h * 0.3f))
    }
}
