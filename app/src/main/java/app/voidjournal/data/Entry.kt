package app.voidjournal.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** The five ways of thinking the journal supports. Each one seeds a light structure. */
enum class Mode(val label: String, val hint: String, val template: String) {
    THOUGHT(
        "THOUGHT",
        "Empty your head. No structure, no judgement.",
        ""
    ),
    IDEA(
        "IDEA",
        "Capture it before it fades.",
        "WHAT\n\n\nWHY IT MATTERS\n\n\nNEXT STEP\n- [ ] "
    ),
    PLAN(
        "PLAN",
        "Turn intent into steps.",
        "GOAL\n\n\nSTEPS\n- [ ] \n- [ ] \n- [ ] \n\nDEADLINE\n"
    ),
    PREP(
        "PREP",
        "Prepare for what's coming.",
        "OBJECTIVE\n\n\nCHECKLIST\n- [ ] \n- [ ] \n\nRISKS\n* \n\nQUESTIONS TO ASK\n"
    ),
    BRAINSTORM(
        "BRAINSTORM",
        "Quantity over quality. Judge later.",
        "PROMPT\n\n\nIDEAS\n* \n* \n* \n"
    );

    companion object {
        fun from(name: String?): Mode? = entries.firstOrNull { it.name == name }
    }
}

data class Entry(
    val id: Long,
    val title: String,
    val body: String,
    val mode: Mode,
    val created: Long,
    val updated: Long,
    val pinned: Boolean = false,
) {
    val isEmpty: Boolean
        get() = title.isBlank() && (body.isBlank() || body.trim() == mode.template.trim())
}

/** Plain JSON file in app-private storage. Small, fast, fully offline, easy to export. */
class JournalRepository(context: Context) {
    private val file = File(context.filesDir, "entries.json")

    fun load(): List<Entry> =
        if (!file.exists()) emptyList()
        else runCatching { fromJson(file.readText()) }.getOrElse { emptyList() }

    fun save(entries: List<Entry>) {
        val tmp = File(file.parentFile, "entries.json.tmp")
        tmp.writeText(toJson(entries))
        tmp.renameTo(file) // atomic replace on the same filesystem
    }

    companion object {
        fun toJson(entries: List<Entry>): String {
            val arr = JSONArray()
            entries.forEach { e ->
                arr.put(JSONObject().apply {
                    put("id", e.id)
                    put("title", e.title)
                    put("body", e.body)
                    put("mode", e.mode.name)
                    put("created", e.created)
                    put("updated", e.updated)
                    put("pinned", e.pinned)
                })
            }
            return JSONObject().put("app", "void-journal").put("version", 1).put("entries", arr).toString(2)
        }

        fun fromJson(text: String): List<Entry> {
            val trimmed = text.trim()
            val arr = if (trimmed.startsWith("[")) JSONArray(trimmed)
                      else JSONObject(trimmed).getJSONArray("entries")
            return (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Entry(
                    id = o.getLong("id"),
                    title = o.optString("title"),
                    body = o.optString("body"),
                    mode = Mode.from(o.optString("mode")) ?: Mode.THOUGHT,
                    created = o.optLong("created", System.currentTimeMillis()),
                    updated = o.optLong("updated", System.currentTimeMillis()),
                    pinned = o.optBoolean("pinned", false),
                )
            }
        }
    }
}
