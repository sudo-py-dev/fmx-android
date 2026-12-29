package app.fmx.ui.settings

import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.fmx.R
import app.fmx.ui.kit.DownloadIcon
import app.fmx.ui.kit.FolderOpenIcon
import app.fmx.ui.kit.MoonIcon
import app.fmx.ui.kit.Page
import app.fmx.ui.kit.PhoneIcon
import app.fmx.ui.kit.SunIcon
import app.fmx.ui.theme.Hue
import app.fmx.ui.theme.Sizes

/**
 * Settings, grouped like a polished first-party app: quiet section headers,
 * one card per group, icon tile, title and subtitle, segmented choices,
 * hairlines between rows. Every row does what it says, at once.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onAppearance: (String) -> Unit,
    onLanguage: (String) -> Unit,
) {
    val context = LocalContext.current
    var appearance by remember { mutableStateOf(SettingsStore.appearance(context)) }
    var language by remember { mutableStateOf(SettingsStore.language(context)) }
    var output by remember { mutableStateOf(SettingsStore.output(context)) }
    val notificationsOn =
        remember {
            context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
        }
    val version =
        remember {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
        }
    Page(title = R.string.settings, onBack = onBack) {
        SectionHeader(R.string.settings_general)
        GroupCard {
            ChoiceRow(
                tile = Hue.indigo,
                title = R.string.appearance,
                subtitle = R.string.appearance_sub,
                labels = listOf(R.string.appearance_system, R.string.appearance_light, R.string.appearance_dark),
                selected = listOf("system", "light", "dark").indexOf(appearance).coerceAtLeast(0),
                icon = { AppearanceIcon() },
                icons = listOf({ PhoneIcon() }, { SunIcon() }, { MoonIcon() }),
            ) { index ->
                appearance = listOf("system", "light", "dark")[index]
                SettingsStore.write(context, SettingsStore.APPEARANCE, appearance)
                onAppearance(appearance)
            }
            Hairline()
            DropdownRow(
                tile = Hue.teal,
                title = R.string.language,
                subtitle = R.string.language_sub,
                labels = listOf(R.string.language_system, R.string.language_english, R.string.language_hebrew),
                selected = listOf("system", "en", "iw").indexOf(language).coerceAtLeast(0),
                icon = { LanguageIcon() },
                itemIcon = { LanguageIcon() },
            ) { index ->
                language = listOf("system", "en", "iw")[index]
                SettingsStore.write(context, SettingsStore.LANGUAGE, language)
                onLanguage(language)
            }
        }
        SectionHeader(R.string.settings_files)
        GroupCard {
            ChoiceRow(
                tile = Hue.orange,
                title = R.string.output,
                subtitle = R.string.output_sub,
                labels = listOf(R.string.output_media_short, R.string.output_downloads),
                selected = listOf("media", "downloads").indexOf(output).coerceAtLeast(0),
                icon = { FolderIcon() },
                icons = listOf({ FolderOpenIcon() }, { DownloadIcon() }),
            ) { index ->
                output = listOf("media", "downloads")[index]
                SettingsStore.write(context, SettingsStore.OUTPUT, output)
            }
            Hairline()
            LinkRow(
                tile = Hue.rose,
                title = R.string.notifications,
                subtitle = R.string.notifications_sub,
                value = if (notificationsOn) R.string.notifications_on else R.string.notifications_off,
                icon = { BellIcon() },
            ) {
                val intent =
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                runCatching { context.startActivity(intent) }
            }
        }
        SectionHeader(R.string.about)
        GroupCard {
            LinkRow(
                tile = Hue.slate,
                titleText = stringResource(R.string.about_version, version),
                subtitle = R.string.about_sub,
                value = null,
                icon = { InfoIcon() },
            ) {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/sudo-py-dev/fmx-android"))
                runCatching { context.startActivity(intent) }
            }
        }
        Spacer(modifier = Modifier.height(Sizes.gap))
    }
}

