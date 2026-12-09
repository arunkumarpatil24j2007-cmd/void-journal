package app.voidjournal.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.voidjournal.JournalViewModel
import app.voidjournal.Screen
import java.time.LocalDate

@Composable
fun SettingsScreen(vm: JournalViewModel, onToggleLock: () -> Unit) {
    val ctx = LocalContext.current
    val view = LocalView.current

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            ctx.contentResolver.openOutputStream(uri)?.use { it.write(vm.exportJson().toByteArray()) }
        }.onSuccess { Toast.makeText(ctx, "Exported ${vm.entries.size} entries", Toast.LENGTH_SHORT).show() }
         .onFailure { Toast.makeText(ctx, "Export failed", Toast.LENGTH_SHORT).show() }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val text = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } ?: ""
            vm.importJson(text)
        }.onSuccess { Toast.makeText(ctx, "Imported $it entries", Toast.LENGTH_SHORT).show() }
         .onFailure { Toast.makeText(ctx, "That file isn't a Void backup", Toast.LENGTH_SHORT).show() }
    }

    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState())
    ) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { Haptics.tick(view); vm.screen = Screen.Home }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = VoidColors.White)
            }
        }
        Column(Modifier.padding(horizontal = 24.dp)) {
            DotText("SYSTEM.", dot = 4.dp, gap = 2.dp)
            Spacer(Modifier.height(40.dp))

            Label("Privacy")
            Spacer(Modifier.height(8.dp))
            Setting("Fingerprint lock", "Ultrasonic fingerprint or screen lock to open. Hides the app preview in Recents.") {
                VoidSwitch(vm.lockEnabled) { Haptics.confirm(view); onToggleLock() }
            }
            Hairline()
            Setting("Haptics", "Subtle ticks as you navigate.") {
                VoidSwitch(vm.hapticsEnabled) { vm.setHaptics(!vm.hapticsEnabled); Haptics.enabled = vm.hapticsEnabled; Haptics.confirm(view) }
            }
            Hairline()

            Spacer(Modifier.height(36.dp))
            Label("Your data")
            Spacer(Modifier.height(8.dp))
            Setting("Export backup", "Save every entry as a JSON file to My Files, Drive or OneDrive.") {
                MonoButton("Export", color = VoidColors.Red) { exporter.launch("void-journal-${LocalDate.now()}.json") }
            }
            Hairline()
            Setting("Import backup", "Restore from a Void JSON file. Newer copies win, nothing is duplicated.") {
                MonoButton("Import") { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
            }
            Hairline()

            Spacer(Modifier.height(36.dp))
            Label("Writing syntax")
            Spacer(Modifier.height(16.dp))
            Syntax("- [ ]", "A task. Analyze lets you tick it off.")
            Syntax("*", "An idea or bullet.")
            Syntax("?", "End a sentence with it to track open questions.")
            Syntax("todo:", "Also counts as a task.")

            Spacer(Modifier.height(48.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lock, null, tint = VoidColors.Faint, modifier = Modifier.padding(end = 10.dp))
                Label("Offline. No account. No tracking.", color = VoidColors.Faint)
            }
            Spacer(Modifier.height(8.dp))
            Label("Void 1.0 · tuned for Galaxy S25", color = VoidColors.Faint)
            Spacer(Modifier.height(48.dp))
        }
    }
}

@Composable
private fun Setting(title: String, sub: String, trailing: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(title, color = VoidColors.White, fontSize = 18.sp)
            Spacer(Modifier.height(4.dp))
            Text(sub, color = VoidColors.Dim, fontSize = 13.sp, lineHeight = 18.sp)
        }
        trailing()
    }
}

@Composable
private fun Syntax(token: String, meaning: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.Start) {
        Box(Modifier.padding(end = 16.dp).fillMaxWidth(0.22f)) { Label(token, color = VoidColors.Red) }
        Text(meaning, color = VoidColors.White, fontSize = 14.sp, lineHeight = 20.sp)
    }
}
