package app.fmx.ui.link

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.fmx.R
import app.fmx.ui.LinkInfo
import app.fmx.ui.kit.AppCard
import app.fmx.ui.kit.CopyIcon
import app.fmx.ui.kit.LinkIcon
import app.fmx.ui.kit.OpenIcon
import app.fmx.ui.kit.Page
import app.fmx.ui.kit.SideButton
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Type

/**
 * A link someone shared: named plainly, with its state. This build does not
 * download, and says so instead of pretending to work.
 */
@Composable
fun LinkScreen(
    link: LinkInfo,
    onBack: () -> Unit,
) {
    val p = LocalPalette.current
    val context = LocalContext.current
    Page(title = R.string.link_title, onBack = onBack) {
        AppCard {
            androidx.compose.foundation.layout.Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(app.fmx.ui.theme.Sizes.tight),
            ) {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.material3.LocalContentColor provides p.accent,
                ) { LinkIcon() }
                Text(text = link.url, color = p.text, fontSize = Type.body)
            }
            Text(text = stringResource(R.string.link_from, link.host), color = p.textWeak, fontSize = Type.small)
            if (link.isYouTube) {
                Text(text = stringResource(R.string.link_youtube), color = p.textWeak, fontSize = Type.small)
            }
            Text(text = stringResource(R.string.link_not_downloaded), color = p.textWeak, fontSize = Type.small)
        }
        SideButton(
            text = R.string.copy_link,
            onClick = {
                context
                    .getSystemService(ClipboardManager::class.java)
                    ?.setPrimaryClip(ClipData.newPlainText("FMX", link.url))
            },
            modifier = Modifier.fillMaxWidth(),
            icon = { CopyIcon() },
        )
        SideButton(
            text = R.string.open_in_browser,
            onClick = {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
                }
            },
            modifier = Modifier.fillMaxWidth(),
            icon = { OpenIcon() },
        )
    }
}
