package app.fmx.ui.kit

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import app.fmx.R
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Sizes
import app.fmx.ui.theme.Times
import app.fmx.ui.theme.Type
import app.fmx.ui.theme.motion
import kotlin.math.roundToInt

/**
 * How a conversion is going: what it is and what it becomes, the bar, the
 * percent and the size. `progress` alone drives it; `null` means "working".
 */
@Composable
fun ConversionView(
    from: String,
    to: String,
    progress: Float?,
    sizeBefore: Long?,
    sizeNow: Long?,
    isStill: Boolean,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    val target = (progress ?: 0f).coerceIn(0f, 1f)
    val shown by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = if (isStill) 0 else motion(Times.VALUE)),
        label = "progress",
    )
    val fraction = if (isStill) target else shown
    val sweep by rememberInfiniteTransition(label = "working").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = motion(Times.VALUE) * 3, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep",
    )
    val percent = ConversionText.percent(progress)
    val sentence = ConversionText.sentence(from, to, progress)
    Column(
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = sentence },
        verticalArrangement = Arrangement.spacedBy(Sizes.tight),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Sizes.tight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = from,
                color = p.text,
                fontSize = Type.body,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(text = to, color = p.textWeak, fontSize = Type.small, maxLines = 1)
        }
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(Sizes.progress)
                    .clip(RoundedCornerShape(Sizes.progress / 2))
                    .background(p.sunken),
        ) {
            if (progress == null) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth(0.35f)
                            .height(Sizes.progress)
                            .background(p.accent)
                            .graphicsLayer { translationX = sweep * size.width * 2f },
                )
            } else {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth(fraction)
                            .height(Sizes.progress)
                            .background(p.accent),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = percent ?: stringResource(R.string.working),
                color = p.text,
                fontSize = Type.heading,
            )
            val sizes = ConversionText.sizes(sizeBefore, sizeNow)
            if (sizes != null) Text(text = sizes, color = p.textWeak, fontSize = Type.small)
        }
    }
}

/** The words the view shows, apart from the drawing, so they can be tested alone. */
object ConversionText {
    fun percent(progress: Float?): String? = progress?.let { "${(it.coerceIn(0f, 1f) * 100).roundToInt()}%" }

    /** `740 MB to 95 MB`, or nothing when neither size is known. */
    fun sizes(
        before: Long?,
        now: Long?,
    ): String? {
        val a = before?.let { bytes(it) }
        val b = now?.let { bytes(it) }
        return when {
            a != null && b != null -> "$a to $b"
            a != null -> a
            b != null -> b
            else -> null
        }
    }

    /** One sentence for TalkBack. */
    fun sentence(
        from: String,
        to: String,
        progress: Float?,
    ): String = percent(progress)?.let { "$from to $to, $it" } ?: "$from to $to, working"

    /** A size as a person reads it: `740 MB`, `8.4 MB`, `1.2 GB`. */
    fun bytes(count: Long): String {
        val mb = count / (1024.0 * 1024.0)
        return when {
            mb >= 1024 -> oneDecimal(mb / 1024.0) + " GB"
            mb >= 10 -> "${mb.roundToInt()} MB"
            else -> oneDecimal(mb) + " MB"
        }
    }

    private fun oneDecimal(value: Double): String {
        val tenths = (value * 10).roundToInt()
        return "${tenths / 10}.${tenths % 10}"
    }
}
