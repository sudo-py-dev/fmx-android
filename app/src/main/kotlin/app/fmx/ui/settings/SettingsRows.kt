package app.fmx.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import app.fmx.R
import app.fmx.ui.kit.pressScale
import app.fmx.ui.theme.Corners
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Sizes
import app.fmx.ui.theme.Type

@Composable
internal fun SectionHeader(title: Int) {
    val p = LocalPalette.current
    Text(
        text = stringResource(title),
        color = p.textWeak,
        fontSize = Type.small,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = Sizes.tight, top = Sizes.tight),
    )
}

@Composable
internal fun GroupCard(content: @Composable () -> Unit) {
    val p = LocalPalette.current
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Corners.card))
                .background(p.surface)
                .border(Sizes.border, p.border, RoundedCornerShape(Corners.card)),
    ) { content() }
}

@Composable
internal fun Hairline() {
    val p = LocalPalette.current
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = Sizes.tile + Sizes.cardPadding + Sizes.gap)
                .height(Sizes.border)
                .background(p.border),
    )
}

@Composable
internal fun RowHead(
    tile: Color,
    title: String,
    subtitle: Int,
    icon: @Composable () -> Unit,
) {
    val p = LocalPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Sizes.gap),
    ) {
        Box(
            modifier =
                Modifier
                    .size(Sizes.tile)
                    .clip(RoundedCornerShape(Corners.tile))
                    .background(tile),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides Color.White) { icon() }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Sizes.tight / 2)) {
            Text(text = title, color = p.text, fontSize = Type.body, fontWeight = FontWeight.Medium)
            Text(
                text = stringResource(subtitle),
                color = p.textWeak,
                fontSize = Type.small,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun ChoiceRow(
    tile: Color,
    title: Int,
    subtitle: Int,
    labels: List<Int>,
    selected: Int,
    icon: @Composable () -> Unit,
    icons: List<@Composable () -> Unit> = emptyList(),
    onPick: (Int) -> Unit,
) {
    Column(
        modifier = Modifier.padding(Sizes.cardPadding),
        verticalArrangement = Arrangement.spacedBy(Sizes.gap),
    ) {
        RowHead(tile = tile, title = stringResource(title), subtitle = subtitle, icon = icon)
        Segmented(labels = labels, selected = selected, icons = icons, onPick = onPick)
    }
}

/** One sunken track, the chosen segment lifted on the surface colour. */
@Composable
internal fun Segmented(
    labels: List<Int>,
    selected: Int,
    icons: List<@Composable () -> Unit> = emptyList(),
    onPick: (Int) -> Unit,
) {
    val p = LocalPalette.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Corners.tile))
                .background(p.sunken)
                .padding(Sizes.tight / 2),
        horizontalArrangement = Arrangement.spacedBy(Sizes.tight / 2),
    ) {
        labels.forEachIndexed { index, label ->
            val isOn = index == selected
            val source = remember { MutableInteractionSource() }
            val scale = pressScale(source)
            Row(
                modifier =
                    Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }.heightIn(min = Sizes.buttonSmall)
                        .clip(RoundedCornerShape(Corners.control + Sizes.tight / 2))
                        .background(if (isOn) p.surface else Color.Transparent)
                        .then(
                            if (isOn) {
                                Modifier.border(
                                    Sizes.border,
                                    p.border,
                                    RoundedCornerShape(Corners.control + Sizes.tight / 2),
                                )
                            } else {
                                Modifier
                            },
                        ).clickable(
                            interactionSource = source,
                            indication = null,
                            role = Role.RadioButton,
                        ) { onPick(index) }
                        .padding(horizontal = Sizes.tight, vertical = Sizes.tight),
                horizontalArrangement = Arrangement.spacedBy(Sizes.tight / 2, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                icons.getOrNull(index)?.let { segmentIcon ->
                    CompositionLocalProvider(LocalContentColor provides if (isOn) p.text else p.textWeak) { segmentIcon() }
                }
                Text(
                    text = stringResource(label),
                    color = if (isOn) p.text else p.textWeak,
                    fontSize = Type.small,
                    fontWeight = if (isOn) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun LinkRow(
    tile: Color,
    title: Int? = null,
    titleText: String? = null,
    subtitle: Int,
    value: Int?,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    val p = LocalPalette.current
    val source = remember { MutableInteractionSource() }
    val scale = pressScale(source)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
                .padding(Sizes.cardPadding)
                .heightIn(min = Sizes.button),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Sizes.gap),
    ) {
        Box(modifier = Modifier.weight(1f)) {
            RowHead(
                tile = tile,
                title = titleText ?: stringResource(title ?: R.string.about),
                subtitle = subtitle,
                icon = icon,
            )
        }
        if (value != null) {
            Text(
                text = stringResource(value),
                color = p.textWeak,
                fontSize = Type.small,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        CompositionLocalProvider(LocalContentColor provides p.textWeak) { ChevronForward() }
    }
}
