package app.fmx.ui

import android.Manifest
import android.app.LocaleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.LocaleList
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fmx.R
import app.fmx.sourceOf
import app.fmx.ui.choose.ChooseScreen
import app.fmx.ui.done.DoneScreen
import app.fmx.ui.home.HomeScreen
import app.fmx.ui.link.LinkScreen
import app.fmx.ui.options.OptionsScreen
import app.fmx.ui.settings.SettingsScreen
import app.fmx.ui.working.WorkingScreen

@Composable
fun FmxRoot(
    model: FmxViewModel,
    onAppearance: (String) -> Unit,
) {
    val context = LocalContext.current
    val screen by model.screen.collectAsStateWithLifecycle()
    val files by model.files.collectAsStateWithLifecycle()
    val tool by model.tool.collectAsStateWithLifecycle()
    val options by model.options.collectAsStateWithLifecycle()
    val finished by model.finished.collectAsStateWithLifecycle()
    val message by model.message.collectAsStateWithLifecycle()
    val dark = isSystemInDarkTheme()
    val link by model.link.collectAsStateWithLifecycle()

    // Asked at the first job, not on cold start: that is when it is for something.
    val askNotifications =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val startJob = {
        val wanted =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        if (wanted) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        model.start()
    }

    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
        model.clearMessage()
    }

    // Back goes one screen back and never leaves from an inner screen.
    BackHandler(enabled = screen != Screen.Home) { model.back() }

    val home: @Composable () -> Unit = {
        HomeScreen(
            onPicked = { uris ->
                uris.forEach { uri ->
                    runCatching {
                        context.contentResolver.takePersistableUriPermission(
                            Uri.parse(uri),
                            Intent.FLAG_GRANT_READ_URI_PERMISSION,
                        )
                    }
                }
                model.picked(uris.map { sourceOf(context.contentResolver, it) })
            },
            onPickCancelled = { model.pickCancelled() },
            onTool = { picked -> model.requestTool(picked) },
            onSettings = { model.openSettings() },
            onLink = { info -> model.openLink(info) },
            onNoLink = { model.showMessage(R.string.no_link_in_clipboard) },
        )
    }

    when (screen) {
        Screen.Home -> {
            home()
        }

        Screen.Choose -> {
            if (files.isEmpty()) {
                LaunchedEffect(Unit) { model.back() }
                home()
            } else {
                ChooseScreen(files = files, onTool = { model.chooseTool(it) }, onBack = { model.back() })
            }
        }

        Screen.Options -> {
            val current = tool
            if (current == null) {
                LaunchedEffect(Unit) { model.back() }
                home()
            } else {
                OptionsScreen(
                    tool = current,
                    options = options,
                    onOptions = { model.setOptions(it) },
                    onStart = startJob,
                    onBack = { model.back() },
                    onPickSubtitle = { model.pickSubtitle(it) },
                    onPickCover = { model.pickCover(it) },
                )
            }
        }

        Screen.Working -> {
            WorkingScreen(
                queue = model.queue,
                onBack = { model.back() },
                onRetry = { id ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    model.retry(id)
                },
                dark = dark,
            )
        }

        Screen.Settings -> {
            SettingsScreen(
                onBack = { model.back() },
                onAppearance = onAppearance,
                onLanguage = { language ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val locales = if (language == "system") LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(language)
                        context.getSystemService(LocaleManager::class.java).applicationLocales = locales
                    } else {
                        (context as? ComponentActivity)?.recreate()
                    }
                },
            )
        }

        Screen.Link -> {
            val info = link
            if (info == null) home() else LinkScreen(link = info, onBack = { model.back() })
        }

        Screen.Done -> {
            val job = finished
            if (job == null) {
                // The queue may still be publishing the restored job; Home shows
                // meanwhile, never a blank screen, and Done replaces it on arrival.
                home()
            } else {
                DoneScreen(job = job, onMore = { model.back() })
            }
        }
    }
}
