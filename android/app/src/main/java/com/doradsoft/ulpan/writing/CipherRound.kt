package com.doradsoft.ulpan.writing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal enum class CipherSymbol(val color: Color) {
    STAR(Color(0xFFE09F24)),
    CIRCLE(Color(0xFF2B7A78)),
    TRIANGLE(Color(0xFFD95D39)),
    DIAMOND(Color(0xFF7F5AF0)),
    HEART(Color(0xFFD6456B)),
    SQUARE(Color(0xFF3A7CA5)),
    HEXAGON(Color(0xFF3E8E41)),
    MOON(Color(0xFF4A5D9E)),
    SUN(Color(0xFFE67E22)),
    DROP(Color(0xFF1E90B5)),
    CROSS(Color(0xFFB55D96)),
    CROWN(Color(0xFFC48A18)),
    HOUSE(Color(0xFF8C5A3C)),
    FLOWER(Color(0xFFCC4B7A)),
    BOLT(Color(0xFFD4A017)),
    WAVE(Color(0xFF218C8D)),
}

internal data class CipherPuzzle(
    val sentence: String,
    val mapping: Map<Char, CipherSymbol>,
    val legend: List<Pair<Char, CipherSymbol>>,
) {
    /** Indices into [sentence] that are Hebrew letters (skipping spaces). */
    val letterIndices: List<Int> = sentence.indices.filter { sentence[it] != ' ' }
    val words: List<List<Int>> = buildList {
        var current = mutableListOf<Int>()
        for (i in sentence.indices) {
            if (sentence[i] == ' ') {
                if (current.isNotEmpty()) {
                    add(current)
                    current = mutableListOf()
                }
            } else {
                current.add(i)
            }
        }
        if (current.isNotEmpty()) add(current)
    }
}

private val littlePhrases = listOf(
    "שבת שלום",
    "אור טוב",
    "חג שמח",
    "שלום רב",
    "יום טוב",
    "לב טוב",
    "אבא אמא",
    "שיר חדש",
)

private val bigPhrases = listOf(
    "אור גדול בשמים",
    "תורה היא עץ חיים",
    "ואהבת לרעך כמוך",
    "שלום על ישראל",
    "מודה אני לפניך",
    "כבד את אביך",
    "דרך ארץ קדמה",
    "עולם חסד יבנה",
)

private val teenPhrases = listOf(
    "איזהו חכם הלומד מכל אדם",
    "אם אין אני לי מי לי",
    "סוף מעשה במחשבה תחילה",
    "כל ישראל ערבים זה בזה",
    "טוב שם משמן טוב",
    "הווי מקבל את כל האדם",
    "לא המדרש עיקר אלא המעשה",
    "מעט מן האור דוחה חושך",
)

internal fun cipherRounds(level: Difficulty, random: Random): List<CipherRound> {
    val pool = when (level) {
        Difficulty.LITTLE -> littlePhrases
        Difficulty.BIG -> bigPhrases
        Difficulty.TEEN -> teenPhrases
        Difficulty.BABY -> littlePhrases
    }
    return pool.shuffled(random).take(5).map { sentence ->
        val unique = sentence.filter { it != ' ' }.toList().distinct()
        val symbols = CipherSymbol.entries.shuffled(random).take(unique.size)
        val mapping = unique.zip(symbols).toMap()
        val legend = unique.map { it to mapping.getValue(it) }.shuffled(random)
        CipherRound(CipherPuzzle(sentence, mapping, legend))
    }
}

internal class CipherRound(val puzzle: CipherPuzzle) : Challenge {
    override val question = Reading("ג|לו את ה|מש|פט ב|כתב ה|סת|רים", "ɡa|lˈu ʔˈet ha|miʃ|pˈat biχ|tˈav ha|sta|ʁˈim")
    override val source = "מלאו את האותיות מעל הסמלים מימין לשמאל בעזרת המקרא"
    override val varietyKey get() = puzzle.sentence
    override val hint = TimedHint(4200)
    override val minimumHeight = 520.dp

    private var filled by mutableStateOf(setOf<Int>())
    private var cursor by mutableIntStateOf(puzzle.letterIndices.first())
    private var wrongKey by mutableStateOf<Char?>(null)
    private var attempt by mutableIntStateOf(0)

    override val progressValue: Int get() = filled.size

    internal fun activeSlot(): Int = cursor
    internal fun isFilled(index: Int): Boolean = index in filled

    /** Returns true when the entire sentence is decoded, false on a wrong letter, null on partial progress. */
    internal fun pickLetter(letter: Char): Boolean? {
        if (filled.size == puzzle.letterIndices.size) return null
        val target = puzzle.sentence[cursor]
        hint.dismiss()
        if (letter != target) {
            wrongKey = letter
            attempt++
            return false
        }
        val nextFilled = filled + cursor
        filled = nextFilled
        wrongKey = null
        if (nextFilled.size == puzzle.letterIndices.size) return true
        cursor = puzzle.letterIndices.firstOrNull { it > cursor && it !in nextFilled }
            ?: puzzle.letterIndices.first { it !in nextFilled }
        return null
    }

    override fun onNumber(index: Int): Boolean? {
        val letter = puzzle.legend.getOrNull(index)?.first ?: return null
        return pickLetter(letter)
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        LaunchedEffect(attempt) {
            if (wrongKey != null) {
                delay(850)
                wrongKey = null
            }
        }
        val panel = RoundedCornerShape(20.dp)
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Decoded sentence + symbols row (RTL, words never break mid-word)
            Column(
                Modifier.fillMaxWidth().background(Color.White, panel)
                    .border(1.5.dp, Color(0xFFB5D3CF), panel).padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    for (word in puzzle.words) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (slot in word) {
                                val ch = puzzle.sentence[slot]
                                val sym = puzzle.mapping.getValue(ch)
                                val done = solved || slot in filled
                                val active = !solved && slot == cursor
                                val boxFill = when {
                                    done -> Color(0xFFCCF1DF)
                                    active -> Color(0xFFFFF2C6)
                                    else -> Color(0xFFF8F6F1)
                                }
                                val boxEdge = when {
                                    done -> Color(0xFF2B7A78)
                                    active -> Color(0xFFD8943A)
                                    else -> Color(0xFFB8C9C6)
                                }
                                Column(
                                    Modifier.width(34.dp)
                                        .clickable(enabled = !solved && !done) { cursor = slot }
                                        .testTag("cipher-slot-$slot")
                                        .semantics {
                                            contentDescription = if (done) "אות $ch" else "משבצת אות"
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Box(
                                        Modifier.size(34.dp)
                                            .background(boxFill, RoundedCornerShape(8.dp))
                                            .border(if (active) 2.5.dp else 1.2.dp, boxEdge, RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            if (done) ch.toString() else "",
                                            color = Ink,
                                            fontFamily = Body,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 20.sp,
                                        )
                                    }
                                    Canvas(Modifier.size(24.dp)) {
                                        drawCipherSymbol(sym, size.minDimension)
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    if (solved) puzzle.sentence else source,
                    color = Teal,
                    fontFamily = Body,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (solved) 22.sp else 15.sp,
                    textAlign = TextAlign.Center,
                )
            }

            // Symbol -> Letter legend (interactive keypad)
            Column(
                Modifier.fillMaxWidth().background(Color(0xFFFBF8F1), panel)
                    .border(1.dp, Color(0xFFDCD3C0), panel).padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    "מקרא הסמלים — הקישו על האות המתאימה לסמל המסומן",
                    color = Ink,
                    fontFamily = Body,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                )
                val targetChar = puzzle.sentence[cursor]
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    puzzle.legend.forEachIndexed { idx, (letter, sym) ->
                        val isHint = hint.visible && !solved && letter == targetChar
                        val isWrong = wrongKey == letter
                        val keyFill = when {
                            isWrong -> Color(0xFFFFD7CD)
                            isHint -> Color(0xFFFFF2C6)
                            else -> Color.White
                        }
                        val keyEdge = when {
                            isWrong -> Color(0xFFB52F1E)
                            isHint -> Color(0xFFD8943A)
                            else -> Teal
                        }
                        Pressable(
                            Modifier.size(width = 62.dp, height = 74.dp),
                            keyFill,
                            keyEdge,
                            enabled = !solved,
                            tag = "cipher-key-$idx",
                            onClick = { pickLetter(letter)?.let(answer) },
                        ) {
                            Column(
                                Modifier.fillMaxSize().padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                Canvas(Modifier.size(26.dp)) {
                                    drawCipherSymbol(sym, size.minDimension)
                                }
                                Text(
                                    letter.toString(),
                                    color = Ink,
                                    fontFamily = Body,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 21.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawCipherSymbol(symbol: CipherSymbol, s: Float) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = s * 0.42f
    val c = symbol.color
    val stroke = Stroke(width = s * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (symbol) {
        CipherSymbol.CIRCLE -> drawCircle(c, r, Offset(cx, cy))
        CipherSymbol.SQUARE -> drawRect(c, Offset(cx - r * 0.85f, cy - r * 0.85f), Size(r * 1.7f, r * 1.7f))
        CipherSymbol.TRIANGLE -> {
            val p = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r * 0.95f, cy + r * 0.85f)
                lineTo(cx - r * 0.95f, cy + r * 0.85f)
                close()
            }
            drawPath(p, c)
        }
        CipherSymbol.DIAMOND -> {
            val p = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r * 0.82f, cy)
                lineTo(cx, cy + r)
                lineTo(cx - r * 0.82f, cy)
                close()
            }
            drawPath(p, c)
        }
        CipherSymbol.STAR -> {
            val p = Path().apply {
                for (i in 0 until 10) {
                    val rad = if (i % 2 == 0) r else r * 0.44f
                    val a = -PI / 2 + i * PI / 5
                    val x = cx + (rad * cos(a)).toFloat()
                    val y = cy + (rad * sin(a)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(p, c)
        }
        CipherSymbol.HEART -> {
            val p = Path().apply {
                moveTo(cx, cy + r * 0.88f)
                cubicTo(cx - r * 1.2f, cy + r * 0.15f, cx - r * 0.95f, cy - r * 0.95f, cx, cy - r * 0.25f)
                cubicTo(cx + r * 0.95f, cy - r * 0.95f, cx + r * 1.2f, cy + r * 0.15f, cx, cy + r * 0.88f)
                close()
            }
            drawPath(p, c)
        }
        CipherSymbol.HEXAGON -> {
            val p = Path().apply {
                for (i in 0 until 6) {
                    val a = i * PI / 3
                    val x = cx + (r * cos(a)).toFloat()
                    val y = cy + (r * sin(a)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(p, c)
        }
        CipherSymbol.MOON -> {
            val p = Path().apply {
                moveTo(cx + r * 0.3f, cy - r * 0.9f)
                cubicTo(cx - r * 0.9f, cy - r * 0.6f, cx - r * 0.9f, cy + r * 0.6f, cx + r * 0.3f, cy + r * 0.9f)
                cubicTo(cx - r * 0.2f, cy + r * 0.4f, cx - r * 0.2f, cy - r * 0.4f, cx + r * 0.3f, cy - r * 0.9f)
                close()
            }
            drawPath(p, c)
        }
        CipherSymbol.SUN -> {
            drawCircle(c, r * 0.52f, Offset(cx, cy))
            for (i in 0 until 8) {
                val a = i * PI / 4
                drawLine(
                    c,
                    Offset(cx + (r * 0.68f * cos(a)).toFloat(), cy + (r * 0.68f * sin(a)).toFloat()),
                    Offset(cx + (r * 1.02f * cos(a)).toFloat(), cy + (r * 1.02f * sin(a)).toFloat()),
                    strokeWidth = s * 0.09f,
                    cap = StrokeCap.Round,
                )
            }
        }
        CipherSymbol.DROP -> {
            val p = Path().apply {
                moveTo(cx, cy - r)
                cubicTo(cx + r * 0.9f, cy + r * 0.1f, cx + r * 0.75f, cy + r, cx, cy + r)
                cubicTo(cx - r * 0.75f, cy + r, cx - r * 0.9f, cy + r * 0.1f, cx, cy - r)
                close()
            }
            drawPath(p, c)
        }
        CipherSymbol.CROSS -> {
            drawLine(c, Offset(cx - r * 0.78f, cy), Offset(cx + r * 0.78f, cy), strokeWidth = s * 0.24f, cap = StrokeCap.Round)
            drawLine(c, Offset(cx, cy - r * 0.78f), Offset(cx, cy + r * 0.78f), strokeWidth = s * 0.24f, cap = StrokeCap.Round)
        }
        CipherSymbol.CROWN -> {
            val p = Path().apply {
                moveTo(cx - r * 0.88f, cy + r * 0.62f)
                lineTo(cx - r * 0.88f, cy - r * 0.42f)
                lineTo(cx - r * 0.34f, cy + r * 0.08f)
                lineTo(cx, cy - r * 0.72f)
                lineTo(cx + r * 0.34f, cy + r * 0.08f)
                lineTo(cx + r * 0.88f, cy - r * 0.42f)
                lineTo(cx + r * 0.88f, cy + r * 0.62f)
                close()
            }
            drawPath(p, c)
        }
        CipherSymbol.HOUSE -> {
            val p = Path().apply {
                moveTo(cx, cy - r * 0.92f)
                lineTo(cx + r * 0.9f, cy - r * 0.05f)
                lineTo(cx + r * 0.68f, cy - r * 0.05f)
                lineTo(cx + r * 0.68f, cy + r * 0.82f)
                lineTo(cx - r * 0.68f, cy + r * 0.82f)
                lineTo(cx - r * 0.68f, cy - r * 0.05f)
                lineTo(cx - r * 0.9f, cy - r * 0.05f)
                close()
            }
            drawPath(p, c)
        }
        CipherSymbol.FLOWER -> {
            for (i in 0 until 5) {
                val a = -PI / 2 + i * 2 * PI / 5
                drawCircle(c, r * 0.36f, Offset(cx + (r * 0.48f * cos(a)).toFloat(), cy + (r * 0.48f * sin(a)).toFloat()))
            }
            drawCircle(Color(0xFFFFD166), r * 0.28f, Offset(cx, cy))
        }
        CipherSymbol.BOLT -> {
            val p = Path().apply {
                moveTo(cx + r * 0.15f, cy - r)
                lineTo(cx - r * 0.55f, cy + r * 0.08f)
                lineTo(cx - r * 0.02f, cy + r * 0.08f)
                lineTo(cx - r * 0.25f, cy + r)
                lineTo(cx + r * 0.55f, cy - r * 0.12f)
                lineTo(cx + r * 0.04f, cy - r * 0.12f)
                close()
            }
            drawPath(p, c)
        }
        CipherSymbol.WAVE -> {
            val p = Path().apply {
                moveTo(cx - r * 0.9f, cy)
                quadraticTo(cx - r * 0.45f, cy - r * 0.78f, cx, cy)
                quadraticTo(cx + r * 0.45f, cy + r * 0.78f, cx + r * 0.9f, cy)
            }
            drawPath(p, c, style = stroke)
        }
    }
}
