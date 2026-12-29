package app.fmx.ui.kit

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.fmx.ui.theme.Corners
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Sizes
import app.fmx.ui.theme.Times
import app.fmx.ui.theme.Type
import app.fmx.ui.theme.motion

/** A calm press flex: 0.98 while held, on the press time token. */
@Composable
internal fun pressScale(source: MutableInteractionSource): Float {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = motion(Times.PRESS)),
        label = "press",
    )
    return scale
}

/** The one filled button on a screen: the main action. */
@Composable
fun MainButton(
    text: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    val p = LocalPalette.current
    val label = stringResource(text)
    val source = remember { MutableInteractionSource() }
    val scale = pressScale(source)
    Row(
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.fillMaxWidth()
                .height(Sizes.button)
                .clip(RoundedCornerShape(Corners.control))
                .background(if (enabled) p.accent else p.control)
                .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = Sizes.gap),
        horizontalArrangement = Arrangement.spacedBy(Sizes.tight, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            CompositionLocalProvider(LocalContentColor provides if (enabled) p.onAccent else p.textWeak) { icon() }
        }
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
    icon: (@Composable () -> Unit)? = null,
) {
    val p = LocalPalette.current
    val label = stringResource(text)
    val source = remember { MutableInteractionSource() }
    val scale = pressScale(source)
    Row(
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.defaultMinSize(minHeight = Sizes.button)
                .clip(RoundedCornerShape(Corners.control))
                .background(p.control)
                .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = Sizes.gap, vertical = Sizes.tight),
        horizontalArrangement = Arrangement.spacedBy(Sizes.tight, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            CompositionLocalProvider(LocalContentColor provides if (enabled) p.text else p.textWeak) { icon() }
        }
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
    val source = remember { MutableInteractionSource() }
    val scale = pressScale(source)
    Box(
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.size(Sizes.button)
                .clip(RoundedCornerShape(Corners.control))
                .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides (tint ?: p.text)) { icon() }
    }
}

/** A row of choices, one of them on. Long sets wrap instead of squeezing. */
@Composable
fun Chips(
    labels: List<Int>,
    selected: Int,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<@Composable () -> Unit> = emptyList(),
) {
    ChipsTexts(
        labels = labels.map { stringResource(it) },
        selected = selected,
        onPick = onPick,
        modifier = modifier,
        icons = icons,
    )
}

/** The same chips with words already resolved, for numbers like 90 degrees. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ChipsTexts(
    labels: List<String>,
    selected: Int,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<@Composable () -> Unit> = emptyList(),
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Sizes.tight),
        verticalArrangement = Arrangement.spacedBy(Sizes.tight),
    ) {
        labels.forEachIndexed { index, label ->
            Chip(text = label, isOn = index == selected, onClick = { onPick(index) }, icon = icons.getOrNull(index))
        }
    }
}

@Composable
private fun Chip(
    text: String,
    isOn: Boolean,
    onClick: () -> Unit,
    icon: (@Composable () -> Unit)? = null,
) {
    val p = LocalPalette.current
    val source = remember { MutableInteractionSource() }
    val scale = pressScale(source)
    Row(
        modifier =
            Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.defaultMinSize(minHeight = Sizes.button)
                .clip(RoundedCornerShape(Corners.control))
                .background(if (isOn) p.accent else p.control)
                .clickable(interactionSource = source, indication = null, role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = Sizes.gap, vertical = Sizes.tight),
        horizontalArrangement = Arrangement.spacedBy(Sizes.tight / 2, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            CompositionLocalProvider(LocalContentColor provides if (isOn) p.onAccent else p.text) { icon() }
        }
        Text(text = text, color = if (isOn) p.onAccent else p.text, fontSize = Type.small)
    }
}
