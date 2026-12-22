package com.doradsoft.ulpan.niqqud

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke as Outline
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.matching.LineMatchingGame
import com.doradsoft.ulpan.matching.MatchingPrompts
import com.doradsoft.ulpan.matching.MatchingScreen
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.ReadAlongText
import com.doradsoft.ulpan.speech.readAlong

internal val Point.offset get() = Offset(x, y)

internal fun DrawScope.drawCarrier(mark: Mark, paper: Boolean = false, vavCarrier: Boolean = false) {
    val muted = Color(0xFF7B9CA3)
    if (mark == Mark.SHURUK) {
        drawLine(muted, Offset(51f, 24f), Offset(60f, 24f), 7f, StrokeCap.Round)
        drawLine(muted, Offset(60f, 24f), Offset(60f, 53f), 7f, StrokeCap.Round)
    } else if (vavCarrier) {
        drawLine(muted, Offset(44f, 24f), Offset(53f, 24f), 7f, StrokeCap.Round)
        drawLine(muted, Offset(53f, 24f), Offset(53f, 53f), 7f, StrokeCap.Round)
    } else {
        val origin = Offset(32f, 21f)
        val box = Size(36f, 34f)
        val corner = CornerRadius(7f)
        drawRoundRect(Color(0xFFEDF5F9), origin, box, corner)
        if (paper) {
            drawRoundRect(muted.copy(alpha = .55f), origin, box, corner, style = Outline(1.2f))
        } else {
            drawRoundRect(muted, origin, box, corner,
                style = Outline(2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))))
        }
    }
}

internal fun DrawScope.drawInk(strokes: List<Stroke>, color: Color, width: Float) {
    for (stroke in strokes) {
        if (stroke.size == 1) drawCircle(color, width * .6f, stroke.first().offset)
        for (i in 1 until stroke.size) {
            drawLine(color, stroke[i - 1].offset, stroke[i].offset, width, StrokeCap.Round)
        }
    }
}

@Composable
internal fun MarkPicture(mark: Mark, modifier: Modifier = Modifier, active: Boolean = false, vavCarrier: Boolean = false) {
    Canvas(modifier.semantics { contentDescription = mark.label.text }) {
        val unit = minOf(size.width, size.height) / 100f
        withTransform({
            translate(center.x - 50 * unit, center.y - 50 * unit)
            scale(unit, unit, Offset.Zero)
        }) {
            drawCarrier(mark, vavCarrier = vavCarrier)
            drawInk(mark.model, if (active) Color(0xFFAD5107) else Ink, 8f)
        }
    }
}

private val prompts = MatchingPrompts(
    instruction = Reading("ח|ב|רו כל סי|מן לש|מו", "χa|be|ʁˈu kol si|mˈan liʃ|mˈo"),
    chooseSecond = Reading("ב|ח|רו את שם ה|סי|מן", "ba|χa|ʁˈu et ʃˈem ha|si|mˈan"),
    chooseFirst = Reading("מצ|או את ה|סי|מן", "mits|ʔˈu et ha|si|mˈan"),
    solved = "כל הכבוד! התאמתם את כל הסימנים בלוח",
    complete = "יישר כוח! סיימתם את כל לוחות הניקוד",
    next = "ללוח הבא",
    sources = listOf("געו בסימן כדי לשמוע את שמו"),
)

private val vavCompatible = setOf(Mark.PATAH, Mark.QAMATS, Mark.HIRIQ, Mark.SHEVA)

internal class NiqqudNames(private val level: Difficulty) : LineMatchingGame<Mark>(niqqudMarks(level), niqqudMarks(level).size / 3) {
    override val secondCardHeight = .89f
    override fun firstTag(item: Mark) = "sign-${item.name}"
    override fun secondTag(item: Mark) = "name-${item.name}"

    @Composable
    override fun First(item: Mark, slot: Int, matched: Boolean, highlight: IntRange?) {
        // On higher levels, occasionally place compatible below-letter marks on a vav carrier
        // so the vav shape alone does not give away shuruk.
        val vav = level >= Difficulty.BIG && item in vavCompatible && ((item.ordinal + slot) % 2 == 0)
        MarkPicture(item, Modifier.fillMaxSize().padding(5.dp), highlight != null, vavCarrier = vav)
    }

    @Composable
    override fun Second(item: Mark, highlight: IntRange?) {
        ReadAlongText(readAlong(item.label.text, highlight), Modifier.padding(horizontal = 9.dp),
            maxLines = 1, autoSize = TextAutoSize.StepBased(11.sp, 34.sp),
            style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink))
    }
}

@Composable
internal fun NiqqudNamesScreen(onHome: () -> Unit, difficulty: Difficulty) {
    val game = remember(difficulty) { NiqqudNames(difficulty) }
    MatchingScreen(game, Game.NIQQUD_NAMES, onHome, prompts) { it.label }
}
