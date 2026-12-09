package app.voidjournal.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A 5x7 dot-matrix typeface drawn dot by dot, for headings and numbers. */
object DotFont {
    private val glyphs: Map<Char, List<String>> = mapOf(
        'A' to ".###. #...# #...# ##### #...# #...# #...#",
        'B' to "####. #...# #...# ####. #...# #...# ####.",
        'C' to ".###. #...# #.... #.... #.... #...# .###.",
        'D' to "####. #...# #...# #...# #...# #...# ####.",
        'E' to "##### #.... #.... ####. #.... #.... #####",
        'F' to "##### #.... #.... ####. #.... #.... #....",
        'G' to ".###. #...# #.... #.### #...# #...# .####",
        'H' to "#...# #...# #...# ##### #...# #...# #...#",
        'I' to ".###. ..#.. ..#.. ..#.. ..#.. ..#.. .###.",
        'J' to "..### ...#. ...#. ...#. ...#. #..#. .##..",
        'K' to "#...# #..#. #.#.. ##... #.#.. #..#. #...#",
        'L' to "#.... #.... #.... #.... #.... #.... #####",
        'M' to "#...# ##.## #.#.# #.#.# #...# #...# #...#",
        'N' to "#...# #...# ##..# #.#.# #..## #...# #...#",
        'O' to ".###. #...# #...# #...# #...# #...# .###.",
        'P' to "####. #...# #...# ####. #.... #.... #....",
        'Q' to ".###. #...# #...# #...# #.#.# #..#. .##.#",
        'R' to "####. #...# #...# ####. #.#.. #..#. #...#",
        'S' to ".#### #.... #.... .###. ....# ....# ####.",
        'T' to "##### ..#.. ..#.. ..#.. ..#.. ..#.. ..#..",
        'U' to "#...# #...# #...# #...# #...# #...# .###.",
        'V' to "#...# #...# #...# #...# #...# .#.#. ..#..",
        'W' to "#...# #...# #...# #.#.# #.#.# #.#.# .#.#.",
        'X' to "#...# #...# .#.#. ..#.. .#.#. #...# #...#",
        'Y' to "#...# #...# .#.#. ..#.. ..#.. ..#.. ..#..",
        'Z' to "##### ....# ...#. ..#.. .#... #.... #####",
        '0' to ".###. #...# #..## #.#.# ##..# #...# .###.",
        '1' to "..#.. .##.. ..#.. ..#.. ..#.. ..#.. .###.",
        '2' to ".###. #...# ....# ...#. ..#.. .#... #####",
        '3' to "####. ....# ....# .###. ....# ....# ####.",
        '4' to "...#. ..##. .#.#. #..#. ##### ...#. ...#.",
        '5' to "##### #.... ####. ....# ....# #...# .###.",
        '6' to ".###. #.... #.... ####. #...# #...# .###.",
        '7' to "##### ....# ...#. ..#.. .#... .#... .#...",
        '8' to ".###. #...# #...# .###. #...# #...# .###.",
        '9' to ".###. #...# #...# .#### ....# ....# .###.",
        '.' to "..... ..... ..... ..... ..... ..... ..#..",
        ':' to "..... ..#.. ..... ..... ..... ..#.. .....",
        '-' to "..... ..... ..... ##### ..... ..... .....",
        '/' to "....# ....# ...#. ..#.. .#... #.... #....",
        '?' to ".###. #...# ....# ...#. ..#.. ..... ..#..",
        '!' to "..#.. ..#.. ..#.. ..#.. ..#.. ..... ..#..",
        '+' to "..... ..#.. ..#.. ##### ..#.. ..#.. .....",
        ' ' to "..... ..... ..... ..... ..... ..... .....",
    ).mapValues { it.value.split(' ') }

    fun glyph(c: Char): List<String> = glyphs[c.uppercaseChar()] ?: glyphs.getValue(' ')
}

/**
 * Renders [text] in dot-matrix. Characters listed in [accentChars] are drawn in [accent]
 * (e.g. the red full stop in "VOID.").
 */
@Composable
fun DotText(
    text: String,
    modifier: Modifier = Modifier,
    dot: Dp = 3.dp,
    gap: Dp = 1.6.dp,
    color: Color = VoidColors.White,
    accent: Color = VoidColors.Red,
    accentChars: Set<Char> = setOf('.'),
) {
    val chars = remember(text) { text.uppercase().toList() }
    val cols = (chars.size * 6 - 1).coerceAtLeast(0)
    val step = dot + gap
    Canvas(modifier.size(width = (step * cols - gap).coerceAtLeast(0.dp), height = step * 7 - gap)) {
        val s = step.toPx()
        val r = dot.toPx() / 2f
        chars.forEachIndexed { gi, ch ->
            val rows = DotFont.glyph(ch)
            val col = if (ch in accentChars) accent else color
            for (y in 0 until 7) for (x in 0 until 5) {
                if (rows[y][x] == '#') drawCircle(col, r, Offset((gi * 6 + x) * s + r, y * s + r))
            }
        }
    }
}
