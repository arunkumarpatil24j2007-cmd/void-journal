package app.voidjournal.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.ceil

data class ActionItem(val line: Int, val text: String, val done: Boolean)

data class Analysis(
    val words: Int,
    val sentences: Int,
    val readingMinutes: Int,
    val questions: List<String>,
    val actions: List<ActionItem>,
    val ideas: List<String>,
    val themes: List<Pair<String, Int>>,
) {
    val openActions get() = actions.count { !it.done }
    val doneActions get() = actions.count { it.done }
}

data class Stats(val entries: Int, val words: Int, val streak: Int)

/**
 * Fully on-device text analysis: pulls out open questions, action items, ideas and recurring
 * themes so a messy brain-dump turns into something you can act on. Nothing leaves the phone.
 */
object Analyzer {
    private val wordRe = Regex("""[\p{L}\p{N}']+""")
    private val actionRe = Regex("""^\s*(?:[-*•]\s*)?\[( |x|X)]\s*(.*)$""")
    private val todoRe = Regex("""^\s*(?:todo|to do|action)\s*[:\-]\s*(.+)$""", RegexOption.IGNORE_CASE)
    private val ideaRe = Regex("""^\s*(?:[*•]\s+|idea\s*[:\-]\s*)(.+)$""", RegexOption.IGNORE_CASE)
    private val sentenceSplit = Regex("""(?<=[.!?])\s+|\n""")

    private val stop = """
        a about above after again against all also am an and any are aren't as at be because been
        before being below between both but by can can't cannot could couldn't did didn't do does
        doesn't doing don't down during each even ever every few for from further get gets getting go
        going gonna got had hadn't has hasn't have haven't having he her here hers herself him himself
        his how i i'd i'll i'm i've if in into is isn't it it's its itself just know let like make
        maybe me more most much must my myself need no nor not now of off on once one only or other
        ought our ours ourselves out over own really same she should shouldn't so some something still
        such than that that's the their theirs them themselves then there there's these they they're
        thing things think this those through to too under until up very want was wasn't way we we're
        well were weren't what when where which while who whom why will with won't would wouldn't yet
        you you're your yours yourself yourselves goal steps deadline what why matters next step
        objective checklist risks questions ask prompt ideas idea todo
    """.trim().split(Regex("\\s+")).toSet()

    fun analyze(title: String, body: String): Analysis {
        val all = "$title\n$body"
        val words = wordRe.findAll(body).count() + wordRe.findAll(title).count()
        val lines = body.lines()

        val actions = mutableListOf<ActionItem>()
        val ideas = mutableListOf<String>()
        lines.forEachIndexed { i, l ->
            val a = actionRe.find(l)
            val t = todoRe.find(l)
            val idea = ideaRe.find(l)
            when {
                a != null -> a.groupValues[2].trim().takeIf { it.isNotEmpty() }
                    ?.let { actions += ActionItem(i, it, a.groupValues[1].isNotBlank()) }
                t != null -> actions += ActionItem(i, t.groupValues[1].trim(), false)
                idea != null -> idea.groupValues[1].trim().takeIf { it.isNotEmpty() }?.let { ideas += it }
            }
        }

        val pieces = all.split(sentenceSplit).map { it.trim() }.filter { it.isNotEmpty() }
        val questions = pieces.filter { it.endsWith("?") && it.length > 3 }
            .map { it.removePrefix("*").removePrefix("-").trim() }
            .distinct()

        val themes = wordRe.findAll(all.lowercase())
            .map { it.value.trim('\'') }
            .filter { it.length >= 4 && it !in stop && !it.all(Char::isDigit) }
            .groupingBy { it }.eachCount()
            .filter { it.value >= 2 }
            .entries.sortedByDescending { it.value }
            .take(8).map { it.key to it.value }

        return Analysis(
            words = words,
            sentences = pieces.size,
            readingMinutes = ceil(words / 220.0).toInt(),
            questions = questions,
            actions = actions,
            ideas = ideas,
            themes = themes,
        )
    }

    /** Flips "- [ ]" <-> "- [x]" (or turns a "todo:" line into a done checkbox). */
    fun toggle(body: String, line: Int): String {
        val lines = body.split("\n").toMutableList()
        if (line !in lines.indices) return body
        val l = lines[line]
        val a = actionRe.find(l)
        lines[line] = if (a != null) {
            val g = a.groups[1]!!
            l.replaceRange(g.range, if (g.value.isBlank()) "x" else " ")
        } else {
            todoRe.find(l)?.let { "- [x] " + it.groupValues[1].trim() } ?: l
        }
        return lines.joinToString("\n")
    }

    fun stats(entries: List<Entry>): Stats {
        val zone = ZoneId.systemDefault()
        fun day(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
        val days = entries.flatMap { listOf(day(it.created), day(it.updated)) }.toSet()
        var d = LocalDate.now(zone)
        if (d !in days) d = d.minusDays(1)
        var streak = 0
        while (d in days) { streak++; d = d.minusDays(1) }
        val words = entries.sumOf { wordRe.findAll(it.body).count() + wordRe.findAll(it.title).count() }
        return Stats(entries.size, words, streak)
    }
}
