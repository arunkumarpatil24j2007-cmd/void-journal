package app.voidjournal

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import app.voidjournal.data.Entry
import app.voidjournal.data.JournalRepository
import app.voidjournal.data.Mode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

sealed interface Screen {
    data object Home : Screen
    data class Editor(val id: Long) : Screen
    data object Settings : Screen
}

class JournalViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = JournalRepository(app)
    private val prefs = app.getSharedPreferences("void", Context.MODE_PRIVATE)

    // One writer thread: saves are serialized and never block the UI.
    private val writer = CoroutineScope(SupervisorJob() + Executors.newSingleThreadExecutor().asCoroutineDispatcher())

    var entries by mutableStateOf(repo.load()); private set
    var screen by mutableStateOf<Screen>(Screen.Home)

    var lockEnabled by mutableStateOf(prefs.getBoolean("lock", false)); private set
    var locked by mutableStateOf(lockEnabled)
    var hapticsEnabled by mutableStateOf(prefs.getBoolean("haptics", true)); private set

    private fun mutate(block: (List<Entry>) -> List<Entry>) {
        entries = block(entries)
        val snapshot = entries
        writer.launch { repo.save(snapshot) }
    }

    fun create(mode: Mode): Long {
        val now = System.currentTimeMillis()
        val id = maxOf(now, (entries.maxOfOrNull { it.id } ?: 0L) + 1)
        mutate { it + Entry(id, "", mode.template, mode, now, now) }
        return id
    }

    fun openNew(mode: Mode) { screen = Screen.Editor(create(mode)) }

    fun update(id: Long, title: String, body: String) {
        val e = entries.firstOrNull { it.id == id } ?: return
        if (e.title == title && e.body == body) return
        mutate { list -> list.map { if (it.id == id) it.copy(title = title, body = body, updated = System.currentTimeMillis()) else it } }
    }

    fun setMode(id: Long, mode: Mode) =
        mutate { list -> list.map { if (it.id == id) it.copy(mode = mode) else it } }

    fun togglePin(id: Long) =
        mutate { list -> list.map { if (it.id == id) it.copy(pinned = !it.pinned) else it } }

    fun delete(id: Long) = mutate { list -> list.filterNot { it.id == id } }

    fun deleteIfEmpty(id: Long) {
        if (entries.firstOrNull { it.id == id }?.isEmpty == true) delete(id)
    }

    fun exportJson(): String = JournalRepository.toJson(entries)

    /** Merges by id, keeping whichever copy was edited last. Returns how many entries changed. */
    fun importJson(text: String): Int {
        val incoming = JournalRepository.fromJson(text)
        val byId = entries.associateBy { it.id }.toMutableMap()
        var changed = 0
        incoming.forEach { e ->
            val cur = byId[e.id]
            if (cur == null || e.updated > cur.updated) { byId[e.id] = e; changed++ }
        }
        mutate { byId.values.toList() }
        return changed
    }

    fun setLock(on: Boolean) {
        lockEnabled = on
        prefs.edit().putBoolean("lock", on).apply()
    }

    fun setHaptics(on: Boolean) {
        hapticsEnabled = on
        prefs.edit().putBoolean("haptics", on).apply()
    }
}
