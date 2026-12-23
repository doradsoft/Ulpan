package com.doradsoft.ulpan.writing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.matching.LineMatchingGame
import com.doradsoft.ulpan.matching.MatchingPrompts
import com.doradsoft.ulpan.matching.MatchingScreen
import com.doradsoft.ulpan.speech.Reading

/** Authentic Israeli Hebrew cursive (כתב יד) strokes on a 0..100 square (baseline 80, cap 20). */
internal data class CursiveLetter(
    val letter: Char,
    val strokes: List<List<Offset>>,
) {
    val reading: Reading get() = letterName(letter)
}

private fun cStroke(vararg xy: Int) = xy.toList().chunked(2).map { (x, y) -> Offset(x.toFloat(), y.toFloat()) }

internal val cursiveLetters: List<CursiveLetter> = listOf(
    // א — left curved C + right vertical line
    CursiveLetter('א', listOf(
        cStroke(48,20, 34,26, 26,38, 24,50, 26,62, 34,74, 48,80),
        cStroke(68,20, 68,80),
    )),
    // ב — rounded cursive loop from top-left over right and sweeping back left
    CursiveLetter('ב', listOf(
        cStroke(30,24, 52,20, 66,26, 70,40, 68,62, 62,76, 48,80, 24,80),
    )),
    // ג — tall smooth rightward curve with bottom tick
    CursiveLetter('ג', listOf(
        cStroke(38,20, 56,30, 64,46, 62,64, 50,76, 36,80, 52,80),
    )),
    // ד — top bar sweeping down-right with small inward curl and lower tail
    CursiveLetter('ד', listOf(
        cStroke(26,24, 56,20, 66,26, 62,46, 52,58, 60,64, 66,74, 60,82),
    )),
    // ה — rounded right arch + detached left lower leg
    CursiveLetter('ה', listOf(
        cStroke(28,24, 54,20, 68,28, 72,46, 72,80),
        cStroke(30,48, 30,80),
    )),
    // ו — simple vertical stroke
    CursiveLetter('ו', listOf(
        cStroke(50,20, 50,80),
    )),
    // ז — cursive 3-flourish / curved Z
    CursiveLetter('ז', listOf(
        cStroke(30,24, 54,20, 64,28, 56,42, 38,52, 56,56, 66,68, 58,80, 36,82),
    )),
    // ח — rounded arch with full connected left leg
    CursiveLetter('ח', listOf(
        cStroke(30,80, 30,24, 48,20, 66,26, 70,42, 70,80),
    )),
    // ט — open rounded spiral cup starting top-right
    CursiveLetter('ט', listOf(
        cStroke(62,22, 42,32, 28,50, 30,68, 46,80, 66,76, 74,60, 70,44, 54,42, 46,50),
    )),
    // י — short upper curved tick
    CursiveLetter('י', listOf(
        cStroke(48,20, 52,32, 52,44),
    )),
    // כ — smooth open C curving to the right
    CursiveLetter('כ', listOf(
        cStroke(32,22, 56,24, 68,36, 72,50, 68,64, 56,76, 32,80),
    )),
    // ל — tall ascender looping into wide right belly
    CursiveLetter('ל', listOf(
        cStroke(30,6, 32,26, 44,38, 64,44, 72,58, 64,74, 48,80, 30,74, 28,60),
    )),
    // מ — cursive N-shaped double peak
    CursiveLetter('מ', listOf(
        cStroke(26,80, 26,22, 46,54, 58,34, 68,24, 74,40, 74,80),
    )),
    // נ — curved stem sweeping left at base
    CursiveLetter('נ', listOf(
        cStroke(54,20, 58,48, 56,68, 44,78, 30,80),
    )),
    // ס — smooth closed oval
    CursiveLetter('ס', listOf(
        cStroke(50,20, 68,28, 74,50, 68,72, 50,80, 32,72, 26,50, 32,28, 50,20),
    )),
    // ע — cursive script gamma/loop
    CursiveLetter('ע', listOf(
        cStroke(70,22, 62,48, 48,68, 32,78, 24,72, 32,58, 48,54),
        cStroke(30,22, 34,44, 46,60),
    )),
    // פ — iconic Israeli spiral cursive Pe
    CursiveLetter('פ', listOf(
        cStroke(48,50, 36,56, 28,46, 30,30, 48,20, 68,28, 74,48, 70,68, 54,80, 28,80),
    )),
    // צ — classic cursive 3 shape
    CursiveLetter('צ', listOf(
        cStroke(30,24, 54,20, 68,30, 62,44, 44,50, 64,56, 70,70, 56,80, 30,80),
    )),
    // ק — long descending left line + right rounded bowl
    CursiveLetter('ק', listOf(
        cStroke(30,20, 30,94),
        cStroke(46,24, 68,28, 74,44, 66,60, 48,64),
    )),
    // ר — simple smooth upper-right arc
    CursiveLetter('ר', listOf(
        cStroke(30,22, 56,22, 68,32, 70,52, 70,80),
    )),
    // ש — classic cursive oval cup with inner flourish
    CursiveLetter('ש', listOf(
        cStroke(30,22, 26,50, 30,72, 48,80, 68,72, 74,48, 66,24, 50,42, 42,58, 58,64),
    )),
    // ת — rounded right arch with left leg kicking out left
    CursiveLetter('ת', listOf(
        cStroke(32,26, 54,20, 68,28, 72,48, 72,80),
        cStroke(34,26, 34,68, 28,78, 18,80),
    )),
    // ך — curved top descending past baseline
    CursiveLetter('ך', listOf(
        cStroke(30,22, 56,22, 66,30, 66,94),
    )),
    // ם — cursive p-like loop (left stem + right loop)
    CursiveLetter('ם', listOf(
        cStroke(32,20, 32,82),
        cStroke(32,30, 56,26, 72,42, 70,64, 52,76, 32,72),
    )),
    // ן — tall descending vertical stroke
    CursiveLetter('ן', listOf(
        cStroke(50,20, 50,94),
    )),
    // ף — upper spiral loop descending below baseline
    CursiveLetter('ף', listOf(
        cStroke(62,36, 48,22, 32,28, 30,46, 46,56, 62,48, 54,68, 38,94),
    )),
    // ץ — tall cursive upward loop with descending diagonal
    CursiveLetter('ץ', listOf(
        cStroke(30,90, 42,60, 58,34, 52,20, 34,24, 34,42, 54,56, 68,78),
    )),
)

internal fun cursivePool(level: Difficulty): List<CursiveLetter> {
    val byChar = cursiveLetters.associateBy { it.letter }
    val letters = when (level) {
        Difficulty.LITTLE -> listOf('א', 'ב', 'ג', 'ה', 'ו', 'ח', 'ל', 'מ', 'ס', 'ע', 'פ', 'ש')
        Difficulty.BIG -> listOf('א', 'ב', 'ג', 'ד', 'ה', 'ז', 'ט', 'כ', 'ל', 'מ', 'נ', 'ע', 'פ', 'צ', 'ק', 'ש')
        Difficulty.TEEN -> listOf('א', 'ב', 'ג', 'ד', 'ה', 'ז', 'ח', 'ט', 'כ', 'ל', 'מ', 'ע', 'פ', 'צ', 'ק', 'ר', 'ש', 'ת', 'ך', 'ם', 'ן', 'ף', 'ץ')
        Difficulty.BABY -> listOf('א', 'ב', 'ג', 'ה', 'ל', 'מ', 'ס', 'ש')
    }
    return letters.map { byChar.getValue(it) }
}

internal fun DrawScope.drawCursiveGlyph(letter: CursiveLetter, color: Color) {
    val unit = minOf(size.width, size.height) / 100f
    withTransform({
        translate(center.x - 50f * unit, center.y - 50f * unit)
        scale(unit, unit, Offset.Zero)
    }) {
        // Subtle notebook guide lines at cap (20) and baseline (80)
        val guide = Color(0xFFD6E4E1)
        drawLine(guide, Offset(12f, 20f), Offset(88f, 20f), strokeWidth = 1.6f)
        drawLine(guide, Offset(12f, 80f), Offset(88f, 80f), strokeWidth = 1.6f)
        val style = Stroke(width = 7.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        for (pts in letter.strokes) {
            if (pts.size < 2) continue
            val path = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                if (pts.size == 2) {
                    lineTo(pts[1].x, pts[1].y)
                } else {
                    for (i in 1 until pts.lastIndex) {
                        val mid = Offset((pts[i].x + pts[i + 1].x) / 2f, (pts[i].y + pts[i + 1].y) / 2f)
                        quadraticTo(pts[i].x, pts[i].y, mid.x, mid.y)
                    }
                    lineTo(pts.last().x, pts.last().y)
                }
            }
            drawPath(path, color, style = style)
        }
    }
}

private val cursivePrompts = MatchingPrompts(
    instruction = Reading("ח|ב|רו כל אות בד|פוס לכ|תב יד", "χa|be|ʁˈu kol ʔˈot bid|fˈus liχ|tˈav jˈad"),
    chooseSecond = Reading("מצ|או את ה|אות בכ|תב יד", "mits|ʔˈu ʔˈet ha|ʔˈot biχ|tˈav jˈad"),
    chooseFirst = Reading("מצ|או את ה|אות בד|פוס", "mits|ʔˈu ʔˈet ha|ʔˈot bid|fˈus"),
    solved = "כל הכבוד! חיברתם את כל האותיות בלוח",
    complete = "יישר כוח! סיימתם את כל לוחות הדפוס וכתב היד",
    next = "ללוח הבא",
    sources = listOf("האותיות מימין בדפוס ומימין לשמאל מותאמות לאותיות בכתב יד"),
)

internal class CursiveMatchGame(level: Difficulty) : LineMatchingGame<CursiveLetter>(
    cursivePool(level),
    boardSize = if (level == Difficulty.LITTLE) 3 else 4,
) {
    override val secondCardHeight = .89f
    override fun firstTag(item: CursiveLetter) = "print-${item.letter}"
    override fun secondTag(item: CursiveLetter) = "cursive-${item.letter}"

    @Composable
    override fun First(item: CursiveLetter, slot: Int, matched: Boolean, highlight: IntRange?) {
        Box(
            Modifier.fillMaxSize().padding(6.dp)
                .semantics { contentDescription = "דפוס ${item.reading.text}" },
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                item.letter.toString(),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(18.sp, 52.sp),
                style = TextStyle(
                    fontFamily = Heading,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (highlight != null) Color(0xFFAD5107) else Ink,
                    textAlign = TextAlign.Center,
                ),
            )
        }
    }

    @Composable
    override fun Second(item: CursiveLetter, highlight: IntRange?) {
        Canvas(
            Modifier.fillMaxSize().padding(6.dp)
                .semantics { contentDescription = "כתב יד ${item.reading.text}" },
        ) {
            drawCursiveGlyph(item, if (highlight != null) Color(0xFFAD5107) else Teal)
        }
    }
}

@Composable
internal fun CursiveMatchScreen(onHome: () -> Unit, difficulty: Difficulty) {
    val game = remember(difficulty) { CursiveMatchGame(difficulty) }
    MatchingScreen(game, Game.CURSIVE_MATCH, onHome, cursivePrompts) { it.reading }
}
