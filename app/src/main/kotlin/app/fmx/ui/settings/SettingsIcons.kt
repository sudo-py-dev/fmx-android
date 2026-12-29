package app.fmx.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import app.fmx.ui.theme.Sizes

/** Stroke icons for the settings rows, one weight with the burger and gear. */

@Composable
fun AppearanceIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val stroke = w * 0.09f
        drawCircle(color = colour, radius = w * 0.38f, center = center, style = Stroke(width = stroke))
        // The dark half, so light and dark read at a glance.
        drawArc(
            color = colour,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.12f, w * 0.12f),
            size = Size(w * 0.76f, w * 0.76f),
        )
    }
}

@Composable
fun LanguageIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val stroke = Stroke(width = w * 0.09f)
        drawCircle(color = colour, radius = w * 0.38f, center = center, style = stroke)
        drawLine(colour, Offset(w * 0.12f, w * 0.5f), Offset(w * 0.88f, w * 0.5f), strokeWidth = w * 0.09f)
        drawOval(
            color = colour,
            topLeft = Offset(w * 0.34f, w * 0.12f),
            size = Size(w * 0.32f, w * 0.76f),
            style = stroke,
        )
    }
}

@Composable
fun FolderIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        val path = Path()
        path.moveTo(w * 0.10f, h * 0.82f)
        path.lineTo(w * 0.10f, h * 0.24f)
        path.quadraticTo(w * 0.10f, h * 0.16f, w * 0.18f, h * 0.16f)
        path.lineTo(w * 0.40f, h * 0.16f)
        path.lineTo(w * 0.50f, h * 0.28f)
        path.lineTo(w * 0.82f, h * 0.28f)
        path.quadraticTo(w * 0.90f, h * 0.28f, w * 0.90f, h * 0.36f)
        path.lineTo(w * 0.90f, h * 0.82f)
        path.close()
        drawPath(path, color = colour, style = Stroke(width = w * 0.09f))
    }
}

@Composable
fun BellIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        val path = Path()
        path.moveTo(w * 0.50f, h * 0.12f)
        path.cubicTo(w * 0.34f, h * 0.12f, w * 0.26f, h * 0.26f, w * 0.26f, h * 0.44f)
        path.lineTo(w * 0.26f, h * 0.62f)
        path.lineTo(w * 0.18f, h * 0.74f)
        path.lineTo(w * 0.82f, h * 0.74f)
        path.lineTo(w * 0.74f, h * 0.62f)
        path.lineTo(w * 0.74f, h * 0.44f)
        path.cubicTo(w * 0.74f, h * 0.26f, w * 0.66f, h * 0.12f, w * 0.50f, h * 0.12f)
        path.close()
        drawPath(path, color = colour, style = Stroke(width = w * 0.09f))
        drawCircle(color = colour, radius = w * 0.07f, center = Offset(w * 0.5f, h * 0.86f))
    }
}

@Composable
fun InfoIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        drawCircle(color = colour, radius = w * 0.38f, center = center, style = Stroke(width = w * 0.09f))
        drawCircle(color = colour, radius = w * 0.055f, center = Offset(w * 0.5f, w * 0.34f))
        drawLine(
            colour,
            Offset(w * 0.5f, w * 0.46f),
            Offset(w * 0.5f, w * 0.68f),
            strokeWidth = w * 0.1f,
            cap = StrokeCap.Round,
        )
    }
}

/** Points to the end side, mirrored in RTL. */
@Composable
fun ChevronForward() {
    val colour = LocalContentColor.current
    val mirror = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    Canvas(modifier = Modifier.size(Sizes.icon).graphicsLayer { scaleX = mirror }) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.09f
        drawLine(colour, Offset(w * 0.38f, h * 0.16f), Offset(w * 0.68f, h * 0.5f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.68f, h * 0.5f), Offset(w * 0.38f, h * 0.84f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}
