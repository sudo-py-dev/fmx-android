package app.fmx.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import app.fmx.ui.kit.CheckIcon
import app.fmx.ui.kit.ChevronDownIcon
import app.fmx.ui.kit.pressScale
import app.fmx.ui.theme.Corners
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Sizes
import app.fmx.ui.theme.Type

/**
 * A dropdown choice: the row shows the current value with a chevron, and the
 * menu grows from that anchor with a check on the chosen item.
 */
@Composable
internal fun DropdownRow(
    tile: Color,
    title: Int,
    subtitle: Int,
    labels: List<Int>,
    selected: Int,
    icon: @Composable () -> Unit,
    itemIcon: @Composable () -> Unit,
    onPick: (Int) -> Unit,
) {
    val p = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    val source = remember { MutableInteractionSource() }
    val scale = pressScale(source)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(Sizes.cardPadding)
                .heightIn(min = Sizes.button),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Sizes.gap),
    ) {
        Box(modifier = Modifier.weight(1f)) {
            RowHead(tile = tile, title = stringResource(title), subtitle = subtitle, icon = icon)
        }
        Box {
            Row(
                modifier =
                    Modifier
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }.heightIn(min = Sizes.buttonSmall)
                        .clip(RoundedCornerShape(Corners.control + Sizes.tight / 2))
                        .background(p.sunken)
                        .border(Sizes.border, p.border, RoundedCornerShape(Corners.control + Sizes.tight / 2))
                        .clickable(
                            interactionSource = source,
                            indication = null,
                            role = Role.Button,
                        ) { open = true }
                        .padding(horizontal = Sizes.gap, vertical = Sizes.tight),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Sizes.tight / 2),
            ) {
                Text(
                    text = stringResource(labels[selected]),
                    color = p.text,
                    fontSize = Type.small,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                CompositionLocalProvider(LocalContentColor provides p.textWeak) { ChevronDownIcon() }
            }
            DropdownMenu(
                expanded = open,
                onDismissRequest = { open = false },
                modifier =
                    Modifier
                        .background(p.surface)
                        .border(Sizes.border, p.border, RoundedCornerShape(Corners.card)),
            ) {
                labels.forEachIndexed { index, label ->
                    val isOn = index == selected
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(label),
                                color = p.text,
                                fontSize = Type.body,
                                fontWeight = if (isOn) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        },
                        onClick = {
                            open = false
                            onPick(index)
                        },
                        leadingIcon = {
                            CompositionLocalProvider(LocalContentColor provides p.textWeak) { itemIcon() }
                        },
                        trailingIcon = {
                            if (isOn) {
                                CompositionLocalProvider(LocalContentColor provides p.accent) { CheckIcon() }
                            }
                        },
                        colors = MenuDefaults.itemColors(textColor = p.text),
                    )
                }
            }
        }
    }
}

