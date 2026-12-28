package app.fmx.ui.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.fmx.ui.theme.Corners
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Sizes
import app.fmx.ui.theme.Type

/** The one filled button on a screen: the main action. */
@Composable
fun MainButton(
    text: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val p = LocalPalette.current
    val label = stringResource(text)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(Sizes.button)
                .clip(RoundedCornerShape(Corners.control))
                .background(if (enabled) p.accent else p.control)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = Sizes.gap),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, color = if (enabled) p.onAccent else p.textWeak, fontSize = Type.body)
    }
}

/** A quieter button: the same shape, on the control colour. */
@Composable
fun SideButton(
    text: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val p = LocalPalette.current
    val label = stringResource(text)
    Box(
        modifier =
            modifier
                .defaultMinSize(minHeight = Sizes.button)
                .clip(RoundedCornerShape(Corners.control))
                .background(p.control)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = Sizes.gap, vertical = Sizes.tight),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, color = if (enabled) p.text else p.textWeak, fontSize = Type.body)
    }
}

/** A glyph that does something, with a spoken name and a finger-sized target. */
@Composable
fun IconAction(
    label: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    icon: @Composable () -> Unit,
) {
    val p = LocalPalette.current
    val name = stringResource(label)
    Box(
        modifier =
            modifier
                .size(Sizes.button)
                .clip(RoundedCornerShape(Corners.control))
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides (tint ?: p.text)) { icon() }
    }
}

/** The back chevron, drawn rather than shipped: two strokes. */
@Composable
fun ChevronBack() {
    val colour = LocalContentColor.current
    Canvas(modifier = Modifier.size(Sizes.icon)) {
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

/** A row of choices, one of them on. */
@Composable
fun Chips(
    labels: List<Int>,
    selected: Int,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(Sizes.tight)) {
        labels.forEachIndexed { index, label ->
            Chip(label = label, isOn = index == selected, onClick = { onPick(index) })
        }
    }
}

@Composable
private fun Chip(
    label: Int,
    isOn: Boolean,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    val text = stringResource(label)
    Box(
        modifier =
            Modifier
                .defaultMinSize(minHeight = Sizes.buttonSmall)
                .clip(RoundedCornerShape(Corners.control))
                .background(if (isOn) p.accent else p.control)
                .clickable(role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = Sizes.gap, vertical = Sizes.tight),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = if (isOn) p.onAccent else p.text, fontSize = Type.small)
    }
}
