package app.fmx.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.fmx.ui.theme.Corners
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Sizes
import app.fmx.ui.theme.Type

/**
 * A screen: its title, a way back, one action on the right, the buttons at the
 * bottom, and the content in between.
 */
@Composable
fun Page(
    title: Int,
    onBack: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    buttons: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPalette.current
    Column(modifier = Modifier.fillMaxSize().background(p.panel), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier =
                Modifier
                    .widthIn(max = Sizes.maxContent)
                    .fillMaxWidth()
                    .padding(horizontal = Sizes.edge, vertical = Sizes.tight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Sizes.tight),
        ) {
            if (onBack != null) {
                IconAction(label = app.fmx.R.string.back, onClick = onBack) { ChevronBack() }
            } else {
                Box(modifier = Modifier.padding(start = Sizes.tight))
            }
            Text(
                text = stringResource(title),
                color = p.text,
                fontSize = Type.heading,
                modifier = Modifier.weight(1f),
            )
            action?.invoke()
        }
        Column(
            modifier =
                Modifier
                    .widthIn(max = Sizes.maxContent)
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Sizes.edge),
            verticalArrangement = Arrangement.spacedBy(Sizes.gap),
            content = content,
        )
        if (buttons != null) {
            Column(
                modifier =
                    Modifier
                        .widthIn(
                            max = Sizes.maxContent,
                        ).fillMaxWidth()
                        .padding(horizontal = Sizes.edge, vertical = Sizes.gap),
                content = {
                    buttons()
                },
            )
        }
    }
}

/** A card: the surface colour, one pixel of border, and the card corner. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPalette.current
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(p.surface, RoundedCornerShape(Corners.card))
                .border(Sizes.border, p.border, RoundedCornerShape(Corners.card))
                .padding(Sizes.cardPadding),
        verticalArrangement = Arrangement.spacedBy(Sizes.tight),
        content = content,
    )
}
