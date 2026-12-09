package app.voidjournal.ui

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.voidjournal.JournalViewModel
import app.voidjournal.Screen
import app.voidjournal.data.ActionItem
import app.voidjournal.data.Analysis
import app.voidjournal.data.Analyzer
import app.voidjournal.data.Mode
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private fun TextFieldValue.insert(s: String): TextFieldValue {
    val t = text.replaceRange(selection.min, selection.max, s)
    return TextFieldValue(t, TextRange(selection.min + s.length))
}

private fun TextFieldValue.prefixLine(p: String): TextFieldValue {
    val c = selection.min
    val start = if (c == 0) 0 else text.lastIndexOf('\n', c - 1) + 1
    if (text.startsWith(p, start)) return this
    val t = text.substring(0, start) + p + text.substring(start)
    return TextFieldValue(t, TextRange(c + p.length))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(vm: JournalViewModel, id: Long) {
    val entry = vm.entries.firstOrNull { it.id == id }
    if (entry == null) {
        LaunchedEffect(Unit) { vm.screen = Screen.Home }
        return
    }
    val view = LocalView.current
    val activity = LocalContext.current as Activity

    var title by rememberSaveable(id) { mutableStateOf(entry.title) }
    var body by remember(id) {
        // New entries put the cursor right after the first template heading.
        val firstGap = entry.body.indexOf("\n\n").takeIf { it >= 0 && entry.title.isEmpty() }?.plus(1)
        mutableStateOf(TextFieldValue(entry.body, TextRange(firstGap ?: entry.body.length)))
    }
    var focus by rememberSaveable { mutableStateOf(false) }
    var analyze by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val latestTitle by rememberUpdatedState(title)
    val latestBody by rememberUpdatedState(body.text)

    // Autosave: debounced while typing, and once more when leaving.
    LaunchedEffect(title, body.text) { delay(400); vm.update(id, title, body.text) }
    DisposableEffect(id) { onDispose { vm.update(id, latestTitle, latestBody); vm.deleteIfEmpty(id) } }

    // Focus mode: hide status + nav bars (swipe to peek) and keep the screen awake.
    DisposableEffect(focus) {
        val c = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        if (focus) {
            c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            c.hide(WindowInsetsCompat.Type.systemBars())
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            c.show(WindowInsetsCompat.Type.systemBars())
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    BackHandler(enabled = analyze || focus) { if (analyze) analyze = false else focus = false }

    val analysis = remember(title, body.text) { Analyzer.analyze(title, body.text) }
    val scroll = rememberScrollState()

    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Column(Modifier.fillMaxSize()) {
            // Top bar
            AnimatedVisibility(!focus) {
                Row(
                    Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { Haptics.tick(view); vm.screen = Screen.Home }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = VoidColors.White)
                    }
                    Spacer(Modifier.weight(1f))
                    MonoButton("Focus") { Haptics.confirm(view); focus = true }
                    MonoButton("Analyze") { Haptics.confirm(view); analyze = true }
                    IconButton(onClick = { Haptics.tick(view); vm.togglePin(id) }) {
                        Icon(Icons.Filled.Star, "Pin", tint = if (entry.pinned) VoidColors.Red else VoidColors.Faint)
                    }
                    IconButton(onClick = {
                        if (confirmDelete) {
                            Haptics.reject(view); vm.delete(id); vm.screen = Screen.Home
                        } else { Haptics.heavy(view); confirmDelete = true }
                    }) {
                        Icon(Icons.Filled.Delete, "Delete", tint = if (confirmDelete) VoidColors.Red else VoidColors.Faint)
                    }
                }
            }
            if (confirmDelete && !focus) {
                LaunchedEffect(Unit) { delay(2500); confirmDelete = false }
                Label("Tap delete again to remove", color = VoidColors.Red, modifier = Modifier.padding(horizontal = 24.dp))
            }

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
                    .padding(horizontal = 24.dp)
            ) {
                Spacer(Modifier.height(if (focus) 40.dp else 8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.noRippleClick {
                    Haptics.tick(view)
                    vm.setMode(id, Mode.entries[(entry.mode.ordinal + 1) % Mode.entries.size])
                }.padding(vertical = 8.dp)) {
                    RedDot(6.dp); Spacer(Modifier.width(10.dp)); Label(entry.mode.label, color = VoidColors.Red)
                    if (!focus) Label("   tap to change", color = VoidColors.Faint)
                }
                Spacer(Modifier.height(12.dp))
                BasicTextField(
                    value = title,
                    onValueChange = { title = it.replace("\n", "") },
                    textStyle = VoidType.title,
                    cursorBrush = SolidColor(VoidColors.Red),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (title.isEmpty()) Text("Untitled", style = VoidType.title.copy(color = VoidColors.Faint))
                        inner()
                    },
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Label(stamp(entry.created))
                    Label("  ·  ${analysis.words} words  ·  ${analysis.readingMinutes} min")
                    if (analysis.openActions > 0) Label("  ·  ${analysis.openActions} open", color = VoidColors.Red)
                }
                Spacer(Modifier.height(24.dp))
                BasicTextField(
                    value = body,
                    onValueChange = { body = it },
                    textStyle = VoidType.body,
                    cursorBrush = SolidColor(VoidColors.Red),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 480.dp),
                    decorationBox = { inner ->
                        if (body.text.isEmpty()) Text(entry.mode.hint, style = VoidType.body.copy(color = VoidColors.Faint))
                        inner()
                    },
                )
                Spacer(Modifier.height(120.dp))
            }

            // Thinking toolbar, sits on top of the keyboard.
            if (WindowInsets.isImeVisible) {
                Hairline()
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ToolKey("[ ] Task") { body = body.prefixLine("- [ ] ") }
                    ToolKey("• Idea") { body = body.prefixLine("* ") }
                    ToolKey("? Ask") { body = body.insert("?") }
                    ToolKey("→") { body = body.insert(" → ") }
                    ToolKey("Time") { body = body.insert(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")) + " — ") }
                    ToolKey("Divider") { body = body.insert("\n———\n") }
                }
            }
        }

        // Exit-focus dot, top right.
        if (focus) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(16.dp).size(36.dp).clip(RoundedCornerShape(50))
                    .noRippleClick { Haptics.tick(view); focus = false },
                contentAlignment = Alignment.Center,
            ) { RedDot(10.dp) }
        }

        AnimatedVisibility(
            analyze,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut() + slideOutVertically { it / 3 },
        ) {
            Box(Modifier.fillMaxSize().background(VoidColors.Black.copy(alpha = 0.6f)).noRippleClick { analyze = false }) {
                AnalysisPanel(
                    analysis,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    onToggle = { item ->
                        Haptics.confirm(view)
                        val t = Analyzer.toggle(body.text, item.line)
                        body = TextFieldValue(t, TextRange(body.selection.min.coerceAtMost(t.length)))
                    },
                    onClose = { analyze = false },
                )
            }
        }
    }
}

@Composable
private fun ToolKey(text: String, onClick: () -> Unit) {
    val view = LocalView.current
    MonoButton(text, color = VoidColors.White) { Haptics.tick(view); onClick() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnalysisPanel(a: Analysis, modifier: Modifier, onToggle: (ActionItem) -> Unit, onClose: () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .fillMaxHeight(0.82f)
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(VoidColors.Black)
            .border(1.dp, VoidColors.Line, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .noRippleClick { }
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DotText("CLARITY.", dot = 3.dp, gap = 1.5.dp)
            Spacer(Modifier.weight(1f))
            MonoButton("Close", color = VoidColors.Dim, onClick = onClose)
        }
        Spacer(Modifier.height(8.dp))
        Label("Analysed on-device. Nothing leaves your phone.")
        Spacer(Modifier.height(28.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Metric(a.words.toString(), "Words")
            Metric(a.questions.size.toString(), "Questions", a.questions.isNotEmpty())
            Metric("${a.openActions}", "Open tasks", a.openActions > 0)
            Metric(a.ideas.size.toString(), "Ideas")
        }

        if (a.words == 0) {
            Spacer(Modifier.height(32.dp))
            Text("Write something first. Use “- [ ]” for tasks, “* ” for ideas and end questions with “?”.", color = VoidColors.Dim, fontSize = 15.sp, lineHeight = 22.sp)
        }

        if (a.themes.isNotEmpty()) {
            Section("Recurring themes")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                a.themes.forEachIndexed { i, (w, n) ->
                    Box(
                        Modifier.clip(RoundedCornerShape(50))
                            .border(1.dp, if (i == 0) VoidColors.Red else VoidColors.Faint, RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) { Text("$w  $n", color = if (i == 0) VoidColors.Red else VoidColors.White, fontSize = 14.sp) }
                }
            }
        }

        if (a.questions.isNotEmpty()) {
            Section("Open questions")
            a.questions.forEach { q ->
                Row(Modifier.padding(vertical = 6.dp)) {
                    Text("?", color = VoidColors.Red, fontSize = 16.sp, modifier = Modifier.width(22.dp))
                    Text(q, color = VoidColors.White, fontSize = 16.sp, lineHeight = 23.sp)
                }
            }
        }

        if (a.actions.isNotEmpty()) {
            Section("Next actions  ${a.doneActions}/${a.actions.size}")
            a.actions.forEach { item ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).noRippleClick { onToggle(item) }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(18.dp).clip(RoundedCornerShape(4.dp))
                            .then(if (item.done) Modifier.background(VoidColors.Red) else Modifier.border(1.dp, VoidColors.Dim, RoundedCornerShape(4.dp))),
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(item.text, color = if (item.done) VoidColors.Faint else VoidColors.White, fontSize = 16.sp, lineHeight = 22.sp)
                }
            }
        }

        if (a.ideas.isNotEmpty()) {
            Section("Ideas captured")
            a.ideas.forEach { i ->
                Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
                    RedDot(5.dp, Modifier.padding(top = 9.dp))
                    Spacer(Modifier.width(14.dp))
                    Text(i, color = VoidColors.White, fontSize = 16.sp, lineHeight = 23.sp)
                }
            }
        }
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(32.dp))
    Label(title)
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun Metric(value: String, label: String, accent: Boolean = false) {
    Column {
        DotText(value, dot = 4.dp, gap = 1.5.dp, color = if (accent) VoidColors.Red else VoidColors.White, accentChars = emptySet())
        Spacer(Modifier.height(8.dp))
        Label(label)
    }
}
