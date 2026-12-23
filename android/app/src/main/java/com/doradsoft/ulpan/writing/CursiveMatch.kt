package com.doradsoft.ulpan.writing

import android.graphics.Paint
import android.graphics.Typeface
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
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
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

/** A printed letter paired with the same letter drawn by the bundled handwriting font. */
internal data class CursiveLetter(val letter: Char) {
    val reading: Reading get() = letterName(letter)
}

internal val cursiveLetters = "אבגדהוזחטיכלמנסעפצקרשתךםןףץ".map(::CursiveLetter)

internal fun cursivePool(level: Difficulty): List<CursiveLetter> {
    val letters = when (level) {
        Difficulty.BABY -> "אבגהלמסש"
        Difficulty.LITTLE -> "אבגהוחלמסעפש"
        // The two shortest strokes, ו and י, wait for the full alphabet.
        Difficulty.BIG -> "אבגדהזחטכלמנסעפצקרשת"
        Difficulty.TEEN -> return cursiveLetters
    }
    return cursiveLetters.filter { it.letter in letters }
}

/**
 * Card geometry in font units (1000 per em, y pointing down from the baseline). Every letter shares one
 * scale and baseline, so height and descent tell י, ו and ן apart, and ר from ך. Keep in sync with SwiftUI.
 */
internal object CursiveFrame {
    const val EM = 1000f
    const val TOP = -1050f
    const val BOTTOM = 390f
    const val WIDTH = 900f
    const val LETTER_TOP = -600f
}

/** The font's own outline for a letter, with its origin on the baseline. */
internal fun cursiveOutline(letter: Char, font: Typeface): Path {
    val outline = android.graphics.Path()
    val paint = Paint().apply {
        typeface = font
        textSize = CursiveFrame.EM
    }
    paint.getTextPath(letter.toString(), 0, 1, 0f, 0f, outline)
    return outline.asComposePath()
}

private fun DrawScope.drawCursive(outline: Path, color: Color) {
    val unit = minOf(size.width / CursiveFrame.WIDTH, size.height / (CursiveFrame.BOTTOM - CursiveFrame.TOP))
    withTransform({
        translate(center.x, center.y - (CursiveFrame.TOP + CursiveFrame.BOTTOM) / 2 * unit)
        scale(unit, unit, Offset.Zero)
    }) {
        // Notebook lines at the top of a regular letter and at the baseline
        for (y in listOf(CursiveFrame.LETTER_TOP, 0f)) {
            drawLine(Color(0xFFD6E4E1), Offset(-CursiveFrame.WIDTH / 2, y), Offset(CursiveFrame.WIDTH / 2, y), 16f)
        }
        // Handwriting overhangs its advance width. Center the ink instead.
        translate(left = -outline.getBounds().center.x) { drawPath(outline, color) }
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
        val resources = LocalContext.current.resources
        val outline = remember(item, resources) { cursiveOutline(item.letter, resources.getFont(R.font.gveretlevin)) }
        Canvas(
            Modifier.fillMaxSize().padding(4.dp)
                .semantics { contentDescription = "כתב יד ${item.reading.text}" },
        ) {
            drawCursive(outline, if (highlight != null) Color(0xFFAD5107) else Teal)
        }
    }
}

@Composable
internal fun CursiveMatchScreen(onHome: () -> Unit, difficulty: Difficulty) {
    val game = remember(difficulty) { CursiveMatchGame(difficulty) }
    MatchingScreen(game, Game.CURSIVE_MATCH, onHome, cursivePrompts) { it.reading }
}
