package app.fmx.ui.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import app.fmx.ui.theme.Sizes

/** The back chevron, drawn rather than shipped: two strokes. */
@Composable
fun ChevronBack() {
    val colour = LocalContentColor.current
    val mirror = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    Canvas(modifier = Modifier.size(Sizes.icon).graphicsLayer { scaleX = mirror }) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.09f
        drawLine(
            color = colour,
            start = Offset(w * 0.62f, h * 0.12f),
            end = Offset(w * 0.30f, h * 0.5f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = colour,
            start = Offset(w * 0.30f, h * 0.5f),
            end = Offset(w * 0.62f, h * 0.88f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * The settings gear: one filled silhouette, eight trapezoid teeth around a
 * ring with a real hole (even-odd), like the Material gear. Not rays.
 */
@Composable
fun GearIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val c = center
        val r = size.minDimension / 2f
        val outer = r * 0.96f
        val valley = r * 0.74f
        val path = androidx.compose.ui.graphics.Path()
        path.fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
        fun point(
            degrees: Double,
            radius: Float,
        ): Offset {
            val a = Math.toRadians(degrees - 90.0)
            return Offset(
                c.x + (radius * kotlin.math.cos(a)).toFloat(),
                c.y + (radius * kotlin.math.sin(a)).toFloat(),
            )
        }
        for (i in 0 until 8) {
            val base = i * 45.0
            // Valley, up the tooth flank, across the flat tip, back down.
            val corners =
                listOf(
                    base - 17.0 to valley,
                    base - 10.0 to outer,
                    base + 10.0 to outer,
                    base + 17.0 to valley,
                )
            corners.forEachIndexed { index, (degrees, radius) ->
                val pt = point(degrees, radius)
                if (i == 0 && index == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            }
        }
        path.close()
        path.addOval(
            androidx.compose.ui.geometry.Rect(
                center = c,
                radius = r * 0.34f,
            ),
        )
        drawPath(path, color = colour)
    }
}

/** The burger: three rounded lines. */
@Composable
fun BurgerIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        listOf(0.24f, 0.5f, 0.76f).forEach { y ->
            drawLine(
                color = colour,
                start = Offset(w * 0.14f, h * y),
                end = Offset(w * 0.86f, h * y),
                strokeWidth = w * 0.09f,
                cap = StrokeCap.Round,
            )
        }
    }
}

/** A play triangle in a rounded frame: video. */
@Composable
fun VideoIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = colour,
            topLeft = Offset(w * 0.08f, h * 0.18f),
            size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.64f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.14f, w * 0.14f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.09f),
        )
        val path = androidx.compose.ui.graphics.Path()
        path.moveTo(w * 0.42f, h * 0.36f)
        path.lineTo(w * 0.66f, h * 0.5f)
        path.lineTo(w * 0.42f, h * 0.64f)
        path.close()
        drawPath(path, color = colour)
    }
}

/** Three sound bars: music and audio. */
@Composable
fun AudioIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        listOf(0.26f to 0.34f, 0.5f to 0.72f, 0.74f to 0.5f).forEach { (x, tall) ->
            drawLine(
                color = colour,
                start = Offset(w * x, h * (0.5f - tall / 2f)),
                end = Offset(w * x, h * (0.5f + tall / 2f)),
                strokeWidth = w * 0.11f,
                cap = StrokeCap.Round,
            )
        }
    }
}

/** A mountain and sun in a frame: pictures. */
@Composable
fun ImageIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = colour,
            topLeft = Offset(w * 0.08f, h * 0.14f),
            size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.72f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.14f, w * 0.14f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.09f),
        )
        drawCircle(color = colour, radius = w * 0.09f, center = Offset(w * 0.68f, h * 0.36f))
        val path = androidx.compose.ui.graphics.Path()
        path.moveTo(w * 0.16f, h * 0.78f)
        path.lineTo(w * 0.42f, h * 0.48f)
        path.lineTo(w * 0.58f, h * 0.66f)
        path.lineTo(w * 0.7f, h * 0.54f)
        path.lineTo(w * 0.84f, h * 0.78f)
        path.close()
        drawPath(path, color = colour)
    }
}

/** Two chain links: a pasted or shared link. */
@Composable
fun LinkIcon() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
        val w = size.width
        val h = size.height
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.1f)
        drawRoundRect(
            color = colour,
            topLeft = Offset(w * 0.08f, h * 0.34f),
            size = androidx.compose.ui.geometry.Size(w * 0.52f, h * 0.32f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.16f, w * 0.16f),
            style = stroke,
        )
        drawRoundRect(
            color = colour,
            topLeft = Offset(w * 0.4f, h * 0.34f),
            size = androidx.compose.ui.geometry.Size(w * 0.52f, h * 0.32f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.16f, w * 0.16f),
            style = stroke,
        )
    }
}
