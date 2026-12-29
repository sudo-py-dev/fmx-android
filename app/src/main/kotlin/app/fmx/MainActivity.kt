package app.fmx

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import app.fmx.ui.FmxViewModel
import app.fmx.ui.Incoming
import app.fmx.ui.Screen
import app.fmx.ui.incomingOf
import app.fmx.ui.settings.SettingsStore
import app.fmx.ui.theme.FmxTheme
import app.fmx.ui.theme.LocalPalette
import app.fmx.work.Notifications
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val model: FmxViewModel by viewModels()

    // Back from an inner screen goes one screen back, never out of the app.
    // Registered on the activity itself, so it holds even if composition is
    // mid-change; predictive back runs through the same dispatcher.
    private val backCallback =
        object : OnBackPressedCallback(false) {
            override fun handleOnBackPressed() = model.back()
        }

    override fun attachBaseContext(base: Context) {
        val language = SettingsStore.language(base)
        if (language == "system" || Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            super.attachBaseContext(base)
            return
        }
        val locale = Locale.forLanguageTag(language)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        super.attachBaseContext(base.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM),
        )
        onBackPressedDispatcher.addCallback(this, backCallback)
        lifecycleScope.launch { model.screen.collect { backCallback.isEnabled = it != Screen.Home } }
        // A fresh share is taken once; a recreated activity already has its state.
        if (savedInstanceState == null) handle(intent)
        setContent {
            var appearance by remember { mutableStateOf(SettingsStore.appearance(this)) }
            val systemDark = isSystemInDarkTheme()
            val dark =
                when (appearance) {
                    "dark" -> true
                    "light" -> false
                    else -> systemDark
                }
            FmxTheme(dark = dark) {
                Surface(modifier = Modifier.fillMaxSize(), color = LocalPalette.current.panel) {
                    Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                        app.fmx.ui.FmxRoot(model, onAppearance = {
                            appearance =
                                it
                        })
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        when (intent?.getStringExtra(EXTRA_SHORTCUT)) {
            "settings" -> {
                model.openSettings()
                return
            }

            "pick" -> {
                model.back()
                return
            }
        }
        val route = intent?.getStringExtra(Notifications.EXTRA_ROUTE)
        if (route != null) {
            model.openRoute(route)
            return
        }
        when (val incoming = incomingOf(intent)) {
            is Incoming.Files -> {
                if (incoming.persistable) incoming.uris.forEach { takeGrant(Uri.parse(it)) }
                model.shared(incoming.uris)
            }

            is Incoming.Link -> {
                model.openLink(incoming.info)
            }

            Incoming.Nothing -> {
                Unit
            }
        }
    }

    private fun takeGrant(uri: Uri) {
        runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }

    companion object {
        const val EXTRA_SHORTCUT = "app.fmx.SHORTCUT"
        val LIGHT_SCRIM = Color.argb(0xE6, 0xFA, 0xFA, 0xFB)
        val DARK_SCRIM = Color.argb(0x80, 0x22, 0x22, 0x26)
    }
}
