package app.voidjournal.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import app.voidjournal.JournalViewModel
import app.voidjournal.Screen
import app.voidjournal.data.Analyzer
import app.voidjournal.data.Entry
import app.voidjournal.data.Mode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFmt = DateTimeFormatter.ofPattern("EEE dd MMM yyyy", Locale.ENGLISH)
private val shortFmt = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH)
private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

fun stamp(ms: Long): String {
    val zone = ZoneId.systemDefault()
    val t = Instant.ofEpochMilli(ms).atZone(zone)
    val today = LocalDate.now(zone)
    return when (t.toLocalDate()) {
        today -> t.format(timeFmt)
        today.minusDays(1) -> "YDAY"
        else -> t.format(shortFmt).uppercase()
    }
}

fun displayTitle(e: Entry): String =
    e.title.ifBlank {
        e.body.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() && it != it.uppercase() || it.length > 18 }
            ?: "Untitled"
    }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(vm: JournalViewModel) {
    val view = LocalView.current
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    var picker by rememberSaveable { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<Entry?>(null) }

    val stats = remember(vm.entries) { Analyzer.stats(vm.entries) }
    val list = remember(vm.entries, query, filter) {
        vm.entries
            .filter { filter == null || it.mode.name == filter }
            .filter { query.isBlank() || it.title.contains(query, true) || it.body.contains(query, true) }
            .sortedWith(compareByDescending<Entry> { it.pinned }.thenByDescending { it.updated })
    }

    BackHandler(enabled = picker || searching) {
        if (picker) picker = false else { searching = false; query = "" }
    }

    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 120.dp),
        ) {
            item {
                Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                    DotText("VOID.", dot = 4.dp, gap = 2.dp)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { Haptics.tick(view); searching = !searching; if (!searching) query = "" }) {
                        Icon(Icons.Filled.Search, "Search", tint = if (searching) VoidColors.Red else VoidColors.White)
                    }
                    IconButton(onClick = { Haptics.tick(view); vm.screen = Screen.Settings }) {
                        Icon(Icons.Filled.Settings, "Settings", tint = VoidColors.White)
                    }
                }
                Label(LocalDate.now().format(dayFmt))
                Spacer(Modifier.height(36.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat(stats.entries.toString(), "ENTRIES")
                    Stat(compact(stats.words), "WORDS")
                    Stat(stats.streak.toString(), "DAY STREAK", accent = stats.streak > 0)
                }
                Spacer(Modifier.height(32.dp))

                AnimatedVisibility(searching) {
                    Column {
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = VoidType.body.copy(fontSize = 20.sp),
                            cursorBrush = SolidColor(VoidColors.Red),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            decorationBox = { inner ->
                                if (query.isEmpty()) Text("Search your mind…", style = VoidType.body.copy(fontSize = 20.sp, color = VoidColors.Faint))
                                inner()
                            },
                        )
                        Hairline()
                        Spacer(Modifier.height(20.dp))
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { Pill("ALL", filter == null) { Haptics.tick(view); filter = null } }
                    items(Mode.entries.toList()) { m ->
                        Pill(m.label, filter == m.name) { Haptics.tick(view); filter = if (filter == m.name) null else m.name }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            if (list.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(top = 72.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        DotText(if (vm.entries.isEmpty()) "EMPTY" else "NONE", color = VoidColors.Faint, accentChars = emptySet())
                        Spacer(Modifier.height(16.dp))
                        Label(if (vm.entries.isEmpty()) "Tap + to clear your head" else "Nothing matches")
                    }
                }
            }

            items(list, key = { it.id }) { e ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .combinedClickable(
                            onClick = { Haptics.tick(view); vm.screen = Screen.Editor(e.id) },
                            onLongClick = { Haptics.heavy(view); menuFor = e },
                        )
                ) {
                    Hairline()
                    Column(Modifier.padding(vertical = 18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (e.pinned) { RedDot(6.dp); Spacer(Modifier.width(8.dp)) }
                            Label(e.mode.label)
                            Spacer(Modifier.weight(1f))
                            Label(stamp(e.updated))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            displayTitle(e), color = VoidColors.White, fontSize = 20.sp, lineHeight = 26.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        val preview = e.body.lines().map { it.trim() }
                            .filter { it.isNotEmpty() && it != displayTitle(e) && it != it.uppercase() }
                            .joinToString("  ")
                        if (preview.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(preview, color = VoidColors.Dim, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        RedFab(Modifier.align(Alignment.BottomEnd).padding(24.dp)) { Haptics.confirm(view); picker = true }

        AnimatedVisibility(picker, enter = fadeIn(), exit = fadeOut()) {
            ModePicker(onPick = { m -> Haptics.confirm(view); picker = false; vm.openNew(m) }, onDismiss = { picker = false })
        }
    }

    menuFor?.let { e ->
        EntryMenu(
            entry = e,
            onPin = { vm.togglePin(e.id); Haptics.confirm(view); menuFor = null },
            onDelete = { vm.delete(e.id); Haptics.reject(view); menuFor = null },
            onDismiss = { menuFor = null },
        )
    }
}

private fun compact(n: Int) = when {
    n >= 1_000_000 -> "${n / 1_000_000}.${(n % 1_000_000) / 100_000}M"
    n >= 10_000 -> "${n / 1000}K"
    else -> n.toString()
}

@Composable
private fun Stat(value: String, label: String, accent: Boolean = false) {
    Column {
        DotText(value, dot = 5.dp, gap = 2.dp, color = if (accent) VoidColors.Red else VoidColors.White)
        Spacer(Modifier.height(10.dp))
        Label(label)
    }
}

@Composable
private fun ModePicker(onPick: (Mode) -> Unit, onDismiss: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(VoidColors.Black.copy(alpha = 0.97f)).noRippleClick(onDismiss),
        contentAlignment = Alignment.BottomStart,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 40.dp)) {
            Label("What are you thinking about?")
            Spacer(Modifier.height(24.dp))
            Mode.entries.forEachIndexed { i, m ->
                Hairline()
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).noRippleClick { onPick(m) }.padding(vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Label("0${i + 1}", color = VoidColors.Red, modifier = Modifier.width(40.dp))
                    Column {
                        Text(m.label.lowercase().replaceFirstChar { it.uppercase() }, color = VoidColors.White, fontSize = 24.sp)
                        Text(m.hint, color = VoidColors.Dim, fontSize = 13.sp)
                    }
                }
            }
            Hairline()
            Spacer(Modifier.height(80.dp))
        }
    }
}

@Composable
private fun EntryMenu(entry: Entry, onPin: () -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    var arm by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(VoidColors.Black)
                .padding(1.dp)
                .clip(RoundedCornerShape(23.dp))
                .background(VoidColors.White.copy(alpha = 0.06f))
                .padding(24.dp)
        ) {
            Label(entry.mode.label)
            Spacer(Modifier.height(8.dp))
            Text(displayTitle(entry), color = VoidColors.White, fontSize = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(20.dp))
            Hairline()
            MonoButton(if (entry.pinned) "Unpin" else "Pin to top", Modifier.fillMaxWidth(), onClick = onPin)
            Hairline()
            MonoButton(
                if (arm) "Tap again to delete" else "Delete",
                Modifier.fillMaxWidth(), color = VoidColors.Red,
            ) { if (arm) onDelete() else arm = true }
            Hairline()
            MonoButton("Cancel", Modifier.fillMaxWidth(), color = VoidColors.Dim, onClick = onDismiss)
        }
    }
}
