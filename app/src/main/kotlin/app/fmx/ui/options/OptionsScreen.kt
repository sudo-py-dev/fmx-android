package app.fmx.ui.options

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.fmx.R
import app.fmx.tools.Options
import app.fmx.tools.Tool
import app.fmx.ui.home.toolName
import app.fmx.ui.kit.AppCard
import app.fmx.ui.kit.Chips
import app.fmx.ui.kit.MainButton
import app.fmx.ui.kit.Page
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Sizes
import app.fmx.ui.theme.Type

/** What a tool can be told before it runs, and the button that starts it. */
@Composable
fun OptionsScreen(
    tool: Tool,
    options: Options,
    onOptions: (Options) -> Unit,
    onStart: () -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalPalette.current
    Page(
        title = R.string.options,
        onBack = onBack,
        buttons = { MainButton(text = R.string.convert, onClick = onStart) },
    ) {
        Text(text = toolName(tool), color = p.textWeak, fontSize = Type.small)
        optionRows(tool, options).forEach { row ->
            when (row) {
                is OptionRow.Choice ->
                    AppCard {
                        Text(text = stringResource(row.label), color = p.text, fontSize = Type.body)
                        Chips(
                            labels = row.values.map { it.first },
                            selected = row.current,
                            onPick = { index -> onOptions(row.values[index].second) },
                        )
                    }
                is OptionRow.Number ->
                    AppCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = stringResource(row.label), color = p.text, fontSize = Type.body)
                            Text(text = "${row.value.toInt()} MB", color = p.textWeak, fontSize = Type.small)
                        }
                        Slider(
                            value = row.value,
                            onValueChange = { onOptions(row.set(it)) },
                            valueRange = row.range,
                            modifier = Modifier.fillMaxWidth().padding(top = Sizes.tight),
                        )
                    }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(Sizes.tight)) {}
    }
}
