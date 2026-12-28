package app.fmx.lab

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.fmx.run.Programs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

/** A screen for the phone checks of GATE A. Debug builds only. */
class LabActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val programs = Programs(applicationContext, Dispatchers.IO)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { labScreen(programs) } } }
    }
}

@Composable
private fun labScreen(programs: Programs) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var lines by remember { mutableStateOf(listOf<String>()) }
    var link by remember { mutableStateOf("") }
    val lab = remember { Lab(programs, File(context.filesDir, "lab").apply { mkdirs() }) }

    fun add(
        name: String,
        run: suspend () -> String,
    ) {
        scope.launch {
            val started = System.currentTimeMillis()
            val text = runCatching { run() }.getOrElse { "failed: ${it.message}" }
            val seconds = (System.currentTimeMillis() - started) / 1000.0
            lines = lines + "$name: $text (${String.format(Locale.ROOT, "%.1f", seconds)} s)"
        }
    }

    Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("FMX Lab", style = MaterialTheme.typography.headlineSmall)
        Button(onClick = { add("Convert") { lab.convert() } }, modifier = Modifier.fillMaxWidth()) { Text("1. Convert a made-up video") }
        Button(onClick = { add("Hardware") { lab.hardware() } }, modifier = Modifier.fillMaxWidth()) { Text("2. Hardware encoding") }
        Button(onClick = { add("Stop") { lab.stop() } }, modifier = Modifier.fillMaxWidth()) { Text("3. Stop after 3 s") }
        Button(onClick = { context.startService(Intent(context, LabService::class.java)) }, modifier = Modifier.fillMaxWidth()) {
            Text("4. One hour with the screen off")
        }
        OutlinedTextField(value = link, onValueChange = { link = it }, label = { Text("A link") }, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = { add("Download") { lab.download(link.trim()) } },
            enabled = link.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("5. Download it") }
        Button(
            onClick = {
                val text = lines.joinToString("\n")
                val clip = context.getSystemService(ClipboardManager::class.java)
                clip.setPrimaryClip(ClipData.newPlainText("FMX Lab", text))
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Copy") }
        Text(if (lines.isEmpty()) "Nothing run yet." else lines.joinToString("\n"))
        Text("Hourly file: ${File(context.filesDir, "lab/hour.txt").path}")
    }
}
