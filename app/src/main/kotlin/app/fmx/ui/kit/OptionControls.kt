package app.fmx.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.fmx.ui.theme.Corners
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Sizes
import app.fmx.ui.theme.Type

/**
 * An on/off switch drawn like the rest of the kit: rounded press, the thumb
 * travels from start to end, so Hebrew flips it with no extra work.
 */
@Composable
fun AppToggle(
    label: Int,
    on: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val p = LocalPalette.current
    val name = stringResource(label)
    val source = remember { MutableInteractionSource() }
    val scale = pressScale(source)
    Row(
        modifier =
            Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.fillMaxWidth()
                .defaultMinSize(minHeight = Sizes.button)
                .clip(RoundedCornerShape(Corners.control))
                .clickable(
                    interactionSource = source,
                    indication = null,
                    role = Role.Switch,
                    onClick = { onChange(!on) },
                ).semantics { contentDescription = name }
                .padding(vertical = Sizes.tight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = name, color = p.text, fontSize = Type.body, modifier = Modifier.weight(1f))
        Box(
            modifier =
                Modifier
                    .width(52.dp)
                    .height(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (on) p.accent else p.control)
                    .border(Sizes.border, if (on) p.accent else p.border, RoundedCornerShape(16.dp))
                    .padding(3.dp),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (on) p.onAccent else p.textWeak),
            )
        }
    }
}

/**
 * One line a person types into: a sunken rounded box, the hint shown while
 * it is empty, start-aligned so Hebrew and numbers both read naturally.
 */
@Composable
fun AppTextField(
    value: String,
    onValue: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    keyboard: KeyboardType = KeyboardType.Text,
    label: Int? = null,
) {
    val p = LocalPalette.current
    val name = label?.let { stringResource(it) }
    Box(
        modifier =
            modifier
                .defaultMinSize(minHeight = Sizes.button)
                .clip(RoundedCornerShape(Corners.control))
                .background(p.sunken)
                .border(Sizes.border, p.border, RoundedCornerShape(Corners.control))
                .padding(horizontal = Sizes.gap, vertical = Sizes.tight),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty() && hint != null) {
            Text(text = hint, color = p.textWeak, fontSize = Type.body)
        }
        BasicTextField(
            value = value,
            onValueChange = onValue,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            textStyle = TextStyle(color = p.text, fontSize = Type.body),
            cursorBrush = SolidColor(p.accent),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(
                        if (name != null) {
                            Modifier.semantics { contentDescription = name }
                        } else {
                            Modifier
                        },
                    ),
        )
    }
}
