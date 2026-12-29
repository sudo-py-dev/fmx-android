package app.fmx.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import app.fmx.R
import app.fmx.ui.kit.AudioIcon
import app.fmx.ui.kit.CheckIcon
import app.fmx.ui.kit.GearIcon
import app.fmx.ui.kit.ImageIcon
import app.fmx.ui.kit.LinkIcon
import app.fmx.ui.kit.PhoneIcon
import app.fmx.ui.kit.VideoIcon
import app.fmx.ui.kit.WrenchIcon
import app.fmx.ui.kit.pressScale
import app.fmx.ui.theme.Corners
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Sizes
import app.fmx.ui.theme.Type

/**
 * The burger's side sheet, as the desktop's topics: Video, Music, Images,
 * Devices and Utilities,
 * then the link and Settings. Picking a topic filters the tools on Home;
 * the sheet itself comes from the start side, so Hebrew opens it from the
 * right with no extra work.
 */
@Composable
fun TopicsDrawer(
    kind: Int,
    onKind: (Int) -> Unit,
    onLink: () -> Unit,
    onSettings: () -> Unit,
) {
    val p = LocalPalette.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(Sizes.edge),
        verticalArrangement = Arrangement.spacedBy(Sizes.tight),
    ) {
        Text(text = stringResource(R.string.app_name), color = p.text, fontSize = Type.heading)
        Text(text = stringResource(R.string.topics), color = p.textWeak, fontSize = Type.small)
        TopicRow(R.string.video, kind == 0, onClick = { onKind(0) }) { VideoIcon() }
        TopicRow(R.string.audio, kind == 1, onClick = { onKind(1) }) { AudioIcon() }
        TopicRow(R.string.image, kind == 2, onClick = { onKind(2) }) { ImageIcon() }
        TopicRow(R.string.devices, kind == 3, onClick = { onKind(3) }) { PhoneIcon() }
        TopicRow(R.string.utilities, kind == 4, onClick = { onKind(4) }) { WrenchIcon() }
        TopicRow(R.string.paste_link, false, onClick = onLink) { LinkIcon() }
        TopicRow(R.string.settings, false, onClick = onSettings) { GearIcon() }
    }
}

/** One topic: icon, name, and the chosen one filled, press clipped round. */
@Composable
private fun TopicRow(
    label: Int,
    isOn: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val p = LocalPalette.current
    val source = remember { MutableInteractionSource() }
    val scale = pressScale(source)
    val ink = if (isOn) p.onAccent else p.text
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.defaultMinSize(minHeight = Sizes.button)
                .clip(RoundedCornerShape(Corners.card))
                .background(if (isOn) p.accent else p.control)
                .clickable(
                    interactionSource = source,
                    indication = null,
                    role = Role.RadioButton,
                    onClick = onClick,
                ).padding(horizontal = Sizes.cardPadding, vertical = Sizes.tight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Sizes.gap),
    ) {
        CompositionLocalProvider(LocalContentColor provides ink) {
            Box(contentAlignment = Alignment.Center) { icon() }
        }
        Text(text = stringResource(label), color = ink, fontSize = Type.body, modifier = Modifier.weight(1f))
        if (isOn) {
            CompositionLocalProvider(LocalContentColor provides ink) { CheckIcon() }
        }
    }
}
