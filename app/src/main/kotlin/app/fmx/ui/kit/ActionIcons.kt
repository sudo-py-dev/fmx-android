package app.fmx.ui.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import app.fmx.ui.theme.Sizes
import kotlin.math.cos
import kotlin.math.sin

/** Action icons, one stroke weight with the burger, gear and topic icons. */

internal fun strokeOf(w: Float) = Stroke(width = w * 0.09f, cap = StrokeCap.Round)

@Composable
fun PhoneIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = colour,
            topLeft = Offset(w * 0.28f, h * 0.08f),
            size = Size(w * 0.44f, h * 0.84f),
            cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
            style = strokeOf(w),
        )
        drawLine(colour, Offset(w * 0.44f, h * 0.82f), Offset(w * 0.56f, h * 0.82f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    }
}

@Composable
fun SunIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        drawCircle(color = colour, radius = w * 0.2f, center = center, style = strokeOf(w))
        for (i in 0 until 8) {
            val a = i * Math.PI / 4
            drawLine(
                colour,
                Offset(center.x + (w * 0.3f * cos(a)).toFloat(), center.y + (w * 0.3f * sin(a)).toFloat()),
                Offset(center.x + (w * 0.42f * cos(a)).toFloat(), center.y + (w * 0.42f * sin(a)).toFloat()),
                strokeWidth = w * 0.09f,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun MoonIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        val path = Path()
        path.moveTo(w * 0.78f, h * 0.68f)
        path.cubicTo(w * 0.62f, h * 0.8f, w * 0.36f, h * 0.78f, w * 0.24f, h * 0.58f)
        path.cubicTo(w * 0.13f, h * 0.39f, w * 0.22f, h * 0.17f, w * 0.42f, h * 0.1f)
        path.cubicTo(w * 0.3f, h * 0.26f, w * 0.31f, h * 0.47f, w * 0.46f, h * 0.6f)
        path.cubicTo(w * 0.56f, h * 0.69f, w * 0.68f, h * 0.71f, w * 0.78f, h * 0.68f)
        path.close()
        drawPath(path, color = colour, style = strokeOf(w))
    }
}

@Composable
fun FolderOpenIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        val path = Path()
        path.moveTo(w * 0.1f, h * 0.82f)
        path.lineTo(w * 0.1f, h * 0.24f)
        path.quadraticTo(w * 0.1f, h * 0.16f, w * 0.18f, h * 0.16f)
        path.lineTo(w * 0.4f, h * 0.16f)
        path.lineTo(w * 0.5f, h * 0.28f)
        path.lineTo(w * 0.82f, h * 0.28f)
        path.quadraticTo(w * 0.9f, h * 0.28f, w * 0.9f, h * 0.36f)
        path.lineTo(w * 0.9f, h * 0.82f)
        path.close()
        drawPath(path, color = colour, style = strokeOf(w))
    }
}

@Composable
fun DownloadIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        drawLine(colour, Offset(w * 0.5f, h * 0.12f), Offset(w * 0.5f, h * 0.62f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.3f, h * 0.44f), Offset(w * 0.5f, h * 0.64f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.7f, h * 0.44f), Offset(w * 0.5f, h * 0.64f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.16f, h * 0.84f), Offset(w * 0.84f, h * 0.84f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    }
}

@Composable
fun CheckIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        drawLine(colour, Offset(w * 0.16f, h * 0.54f), Offset(w * 0.4f, h * 0.76f), strokeWidth = w * 0.11f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.4f, h * 0.76f), Offset(w * 0.84f, h * 0.26f), strokeWidth = w * 0.11f, cap = StrokeCap.Round)
    }
}

@Composable
fun ChevronDownIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        drawLine(colour, Offset(w * 0.24f, h * 0.38f), Offset(w * 0.5f, h * 0.64f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.5f, h * 0.64f), Offset(w * 0.76f, h * 0.38f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    }
}

