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

/** More action icons, same stroke weight as ActionIcons. */

@Composable
fun ShareIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        drawCircle(color = colour, radius = w * 0.11f, center = Offset(w * 0.24f, h * 0.5f), style = strokeOf(w))
        drawCircle(color = colour, radius = w * 0.11f, center = Offset(w * 0.76f, h * 0.2f), style = strokeOf(w))
        drawCircle(color = colour, radius = w * 0.11f, center = Offset(w * 0.76f, h * 0.8f), style = strokeOf(w))
        drawLine(colour, Offset(w * 0.34f, h * 0.44f), Offset(w * 0.66f, h * 0.26f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.34f, h * 0.56f), Offset(w * 0.66f, h * 0.74f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    }
}

@Composable
fun OpenIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        val path = Path()
        path.moveTo(w * 0.62f, h * 0.14f)
        path.lineTo(w * 0.86f, h * 0.14f)
        path.lineTo(w * 0.86f, h * 0.38f)
        drawPath(path, color = colour, style = strokeOf(w))
        drawLine(colour, Offset(w * 0.84f, h * 0.16f), Offset(w * 0.48f, h * 0.52f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        val box = Path()
        box.moveTo(w * 0.66f, h * 0.5f)
        box.lineTo(w * 0.66f, h * 0.8f)
        box.quadraticTo(w * 0.66f, h * 0.86f, w * 0.6f, h * 0.86f)
        box.lineTo(w * 0.2f, h * 0.86f)
        box.quadraticTo(w * 0.14f, h * 0.86f, w * 0.14f, h * 0.8f)
        box.lineTo(w * 0.14f, h * 0.4f)
        box.quadraticTo(w * 0.14f, h * 0.34f, w * 0.2f, h * 0.34f)
        box.lineTo(w * 0.5f, h * 0.34f)
        drawPath(box, color = colour, style = strokeOf(w))
    }
}

@Composable
fun RetryIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        drawArc(
            color = colour,
            startAngle = -40f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(w * 0.16f, h * 0.16f),
            size = Size(w * 0.68f, h * 0.68f),
            style = strokeOf(w),
        )
        val path = Path()
        path.moveTo(w * 0.86f, h * 0.1f)
        path.lineTo(w * 0.82f, h * 0.34f)
        path.lineTo(w * 0.6f, h * 0.24f)
        path.close()
        drawPath(path, color = colour)
    }
}

@Composable
fun StopIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = colour,
            topLeft = Offset(w * 0.24f, h * 0.24f),
            size = Size(w * 0.52f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
        )
    }
}

@Composable
fun CopyIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = colour,
            topLeft = Offset(w * 0.3f, h * 0.3f),
            size = Size(w * 0.56f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
            style = strokeOf(w),
        )
        val path = Path()
        path.moveTo(w * 0.66f, h * 0.3f)
        path.lineTo(w * 0.66f, h * 0.2f)
        path.quadraticTo(w * 0.66f, h * 0.14f, w * 0.6f, h * 0.14f)
        path.lineTo(w * 0.2f, h * 0.14f)
        path.quadraticTo(w * 0.14f, h * 0.14f, w * 0.14f, h * 0.2f)
        path.lineTo(w * 0.14f, h * 0.66f)
        drawPath(path, color = colour, style = strokeOf(w))
    }
}

/** Two arrows trading places: convert. */
@Composable
fun ConvertIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        drawLine(colour, Offset(w * 0.16f, h * 0.34f), Offset(w * 0.72f, h * 0.34f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.58f, h * 0.18f), Offset(w * 0.76f, h * 0.34f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.58f, h * 0.5f), Offset(w * 0.76f, h * 0.34f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.84f, h * 0.66f), Offset(w * 0.28f, h * 0.66f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.42f, h * 0.5f), Offset(w * 0.24f, h * 0.66f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.42f, h * 0.82f), Offset(w * 0.24f, h * 0.66f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    }
}

@Composable
fun FileIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        val path = Path()
        path.moveTo(w * 0.24f, h * 0.88f)
        path.lineTo(w * 0.24f, h * 0.18f)
        path.quadraticTo(w * 0.24f, h * 0.12f, w * 0.3f, h * 0.12f)
        path.lineTo(w * 0.56f, h * 0.12f)
        path.lineTo(w * 0.76f, h * 0.32f)
        path.lineTo(w * 0.76f, h * 0.88f)
        path.close()
        drawPath(path, color = colour, style = strokeOf(w))
        drawLine(colour, Offset(w * 0.56f, h * 0.12f), Offset(w * 0.56f, h * 0.32f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.56f, h * 0.32f), Offset(w * 0.76f, h * 0.32f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    }
}

@Composable
fun QualityIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        val path = Path()
        path.moveTo(w * 0.5f, h * 0.1f)
        path.lineTo(w * 0.6f, h * 0.4f)
        path.lineTo(w * 0.9f, h * 0.5f)
        path.lineTo(w * 0.6f, h * 0.6f)
        path.lineTo(w * 0.5f, h * 0.9f)
        path.lineTo(w * 0.4f, h * 0.6f)
        path.lineTo(w * 0.1f, h * 0.5f)
        path.lineTo(w * 0.4f, h * 0.4f)
        path.close()
        drawPath(path, color = colour)
    }
}

@Composable
fun SizeIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        drawLine(colour, Offset(w * 0.2f, h * 0.8f), Offset(w * 0.8f, h * 0.2f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.52f, h * 0.16f), Offset(w * 0.84f, h * 0.16f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.84f, h * 0.16f), Offset(w * 0.84f, h * 0.48f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.48f, h * 0.84f), Offset(w * 0.16f, h * 0.84f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(colour, Offset(w * 0.16f, h * 0.84f), Offset(w * 0.16f, h * 0.52f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    }
}

@Composable
fun AlertIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        drawCircle(color = colour, radius = w * 0.38f, center = center, style = strokeOf(w))
        drawLine(colour, Offset(w * 0.5f, h * 0.3f), Offset(w * 0.5f, h * 0.56f), strokeWidth = w * 0.1f, cap = StrokeCap.Round)
        drawCircle(color = colour, radius = w * 0.055f, center = Offset(w * 0.5f, h * 0.7f))
    }
}
