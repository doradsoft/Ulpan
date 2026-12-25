package com.doradsoft.ulpan.squares

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.addition.numberReading
import com.doradsoft.ulpan.prayer.Hand
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.puzzles.back
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.sin

private val allEqual = Reading("כל שו|רה, טור ו|א|לכ|סון ש|ווים!", "kˈol ʃu|ʁˈa tˈuʁ va|ʔa|laχ|sˈon ʃa|vˈim")
internal val squareDone = Reading("רי|בו|ע ק|סם!", "ʁi|bˈu|a kˈe|sem")
internal val notYet = Reading("עוד לא ש|ווה!", "ʔˈod lˈo ʃa|vˈe")
private val magicSum = Reading("סכום ה|ק|סם", "sχˈum ha|kˈe|sem")
private val erase = Reading("מו|ח|קים", "mo|χa|kˈim")

private val GOLD = Color(0xFFF2B632)

/** Stones in a mosaic. Every line has a medal with its sum, and a line that is right shines. */
internal class SquareRound(val magic: Magic) : Challenge {
    private val size = magic.size
    private val typed = magic.tray.isEmpty()
    override val question = allEqual
    override val source = when {
        magic.told -> "סכום הקסם הוא ${magic.sum}, בכל שורה, בכל טור ובשני האלכסונים"
        typed -> "מוצאים את סכום הקסם בשורה מלאה, ומקלידים את המספרים"
        else -> "מוצאים את סכום הקסם בשורה מלאה, ומשלימים את כל השאר"
    }
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = listOf(magicSum, erase, notYet)
    override val completionReading get() = squareDone
    override val missReading get() = notYet
    override val varietyKey get() = "${magic.solution}${magic.blanks}"
    override val hint = TimedHint(12000)
    override val minimumHeight = 580.dp

    /** Counts changes of the board, except one that filled it wrongly. */
    override var progressValue by mutableIntStateOf(0)
        private set

    /** What stands on every blank: a place in the tray, or the number that was typed. */
    internal var put by mutableStateOf(emptyMap<Int, Int>())
        private set
    private var chosen by mutableStateOf<Int?>(if (typed) magic.blanks.first() else null)

    internal fun value(cell: Int): Int? = if (cell !in magic.blanks) magic.solution[cell] else put[cell]?.let { if (typed) it else magic.tray[it] }
    internal fun sum(line: List<Int>) = line.sumOf { value(it) ?: 0 }
    internal fun full(line: List<Int>) = line.all { value(it) != null }
    internal fun right(line: List<Int>) = full(line) && sum(line) == magic.sum

    private fun check(after: Map<Int, Int>): Boolean? {
        hint.dismiss()
        put = after
        val result = if (after.size < magic.blanks.size) null else magic.lines.all(::right).takeIf { it || !typed }
        if (result != false) progressValue++
        return result
    }

    /** Puts a stone of the tray on a blank. What was there goes back to the tray. */
    internal fun place(stone: Int, cell: Int): Boolean? = if (cell !in magic.blanks || put[cell] == stone) null else check(put.filterValues { it != stone } + (cell to stone))

    internal fun lift(cell: Int) {
        if (cell in put) check(put - cell)
    }

    /** Adds a digit to the chosen blank, or takes one off when it is null. */
    internal fun type(digit: Int?): Boolean? {
        val cell = chosen ?: return null
        val now = put[cell] ?: 0
        val next = if (digit == null) now / 10 else if (now * 10 + digit > 99) digit else now * 10 + digit
        return check(if (next == 0) put - cell else put + (cell to next))
    }

    internal fun choose(cell: Int) {
        if (cell in magic.blanks) chosen = cell
    }

    /** The blank that should be looked at now: a wrong one, or else one whose line has everything but it. */
    internal fun next(): Int? {
        val left = magic.blanks.filter { value(it) == null }
        return magic.blanks.firstOrNull { it !in left && value(it) != magic.solution[it] } ?: magic.lines.firstNotNullOfOrNull { line -> line.filter { it in left }.singleOrNull() } ?: left.firstOrNull()
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val clock = rememberSceneClock()
        val frames = remember { mutableStateMapOf<Int, Rect>() }
        var picked by remember { mutableStateOf<Int?>(null) }
        var over by remember { mutableStateOf<Int?>(null) }
        val help = if (hint.visible && !solved) next() else null
        fun drop(stone: Int, cell: Int) {
            if (solved) return
            picked = null
            place(stone, cell)?.let(answer) ?: reader.preview(spoken(magic.tray[stone]))
        }
        fun tap(cell: Int) {
            val stone = picked
            if (!solved && cell in magic.blanks) {
                if (typed) choose(cell) else if (stone != null) return drop(stone, cell) else lift(cell)
            }
            value(cell)?.let { reader.preview(spoken(it)) }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF17476B), Color(0xFF0F2F4C))))) {
                    val side = minOf(maxWidth / (size + 1.15f), maxHeight / (size + 1.75f), 132.dp)
                    val left = (maxWidth - side * (size + 0.95f)) / 2
                    val top = (maxHeight - side * (size + 1.55f)) / 2
                    Mosaic(clock)
                    // The sum of magic is written above the board.
                    Box(Modifier.offset(0.dp, top).fillMaxWidth().height(side * 0.7f), Alignment.Center) {
                        Row(Modifier.background(GOLD, RoundedCornerShape(50)).answerClick(onPreview = { reader.preview(magicSum) }) { reader.preview(if (magic.told || solved) magicSum + spoken(magic.sum) else magicSum) }.padding(horizontal = 18.dp, vertical = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                            Line(if (magic.told || solved) "${magic.sum}" else "?", 28.sp, lines = 1)
                            Line(magicSum.text, 19.sp, lines = 1)
                        }
                    }
                    val x0 = left + side * 0.92f
                    val y0 = top + side * 0.8f
                    fun cellX(cell: Int) = x0 + side * (cell % size)
                    fun cellY(cell: Int) = y0 + side * (cell / size)
                    Canvas(Modifier.fillMaxSize()) {
                        for (line in magic.lines) if (right(line)) {
                            fun at(cell: Int) = Offset((cellX(cell) + side / 2).toPx(), (cellY(cell) + side / 2).toPx())
                            val from = at(line.first())
                            val to = at(line.last())
                            drawLine(GOLD.copy(alpha = 0.45f + 0.15f * sin(clock.floatValue * 2)), from, to, side.toPx() * 0.3f, StrokeCap.Round)
                        }
                    }
                    for ((i, line) in magic.lines.withIndex()) {
                        val row = if (i < size) i.toFloat() else if (i == size * 2) -0.82f else size.toFloat() - 0.08f
                        val column = if (i in size until size * 2) i - size.toFloat() else -0.92f
                        val medal = side * 0.74f
                        Medal(line, i >= size * 2, medal, Modifier.offset(x0 + side * column + if (column >= 0) (side - medal) / 2 else 0.dp, y0 + side * row + if (i < size) (side - medal) / 2 else 0.dp).size(medal), reader)
                    }
                    for (cell in magic.solution.indices) {
                        val blank = cell in magic.blanks
                        val number = if (solved) value(cell) ?: magic.solution[cell] else value(cell)
                        val lines = magic.lines.count { cell in it && right(it) }
                        val rise = if (solved) sin(clock.floatValue * 4 - (cell % size + cell / size) * 0.7f) * 0.05f else 0f
                        Stone(
                            number, blank, lines > 0 || solved, over == cell || help == cell || typed && !solved && chosen == cell, side,
                            Modifier.offset(cellX(cell), cellY(cell)).size(side).onGloballyPositioned { if (blank) frames[cell] = it.boundsInRoot() }.graphicsLayer {
                                scaleX = 1 + rise
                                scaleY = 1 + rise
                            }.answerClick(onPreview = { value(cell)?.let { reader.preview(spoken(it)) } }) { tap(cell) }.testTag("cell-$cell"),
                        )
                    }
                }
                if (!solved && !typed) Hand(magic.tray.indices.toList(), { it !in put.values }, 60.dp, if (magic.tray.size > 6) 4 else minOf(magic.tray.size, 5)) { i, modifier ->
                    val number = spoken(magic.tray[i])
                    DragCard("stone-$i", number, picked == i || help != null && magic.tray[i] == magic.solution[help] && help !in put, 0f, frames, reader, { over = it }, { drop(i, it) }, {
                        picked = if (picked == i) null else i
                        reader.preview(number)
                    }, modifier, words = true) { Line(written(magic.tray[i]), 28.sp, lines = 1) }
                }
                if (!solved && typed) for (row in listOf(listOf(1, 2, 3, 4, 5, 6), listOf(7, 8, 9, 0, null))) Row(Modifier.fillMaxWidth().height(54.dp), Arrangement.spacedBy(8.dp)) {
                    for (digit in row) Key(digit, Modifier.weight(if (digit == null) 2f else 1f), reader) { type(digit)?.let(answer) }
                }
            }
        }
    }

    @Composable
    private fun Key(digit: Int?, modifier: Modifier, reader: BoardReader<Reading>, act: () -> Unit) {
        val name = digit?.let(::spoken) ?: erase
        Box(modifier.fillMaxSize().background(Color(if (digit == null) 0xFFFFD9CF else 0xFFE6E0F5), RoundedCornerShape(16.dp)).answerClick(onPreview = { reader.preview(name) }, onClick = act).testTag("key-${digit ?: "erase"}"), Alignment.Center) {
            Line(digit?.toString() ?: erase.text, if (digit == null) 19.sp else 26.sp, lines = 1)
        }
    }

    /** The sum of a line up to now. It is gold when the line is right, and red when it is full and is not. */
    @Composable
    private fun Medal(line: List<Int>, slanted: Boolean, side: Dp, modifier: Modifier, reader: BoardReader<Reading>) {
        val right = right(line)
        val now = sum(line)
        Box(modifier.answerClick(onPreview = { reader.preview(spoken(now)) }) { reader.preview(spoken(now)) }, Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val r = this.size.minDimension / 2
                drawCircle(if (right) GOLD else if (full(line)) Color(0xFFE77B66) else Color(0xFF3E7196), r * 0.94f)
                drawCircle(Color.White.copy(alpha = if (right) 0.9f else 0.35f), r * 0.8f, style = Stroke(2.dp.toPx()))
                // A diagonal shows which way it goes.
                if (slanted) {
                    val down = line[0] == 0
                    drawLine(if (right) GOLD else Color(0xFF3E7196), center + Offset(r * 0.6f, if (down) r * 0.6f else -r * 0.6f), center + Offset(r * 1.05f, if (down) r * 1.05f else -r * 1.05f), r * 0.3f, StrokeCap.Round)
                }
            }
            Line(written(now), (side.value * 0.3f).sp, color = if (right) Color(0xFF17332C) else Color.White, lines = 1)
        }
    }

    @Composable
    private fun Stone(number: Int?, blank: Boolean, shines: Boolean, lit: Boolean, side: Dp, modifier: Modifier) = Box(modifier.padding(4.dp), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val round = CornerRadius(this.size.width * 0.18f)
            if (number == null) {
                drawRoundRect(Color(0x55061A2B), cornerRadius = round)
                drawRoundRect(if (lit) Color(0xFFFFC23C) else Color(0x99BFE3F5), cornerRadius = round, style = Stroke((if (lit) 5 else 3).dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 7.dp.toPx()))))
            } else {
                val color = if (shines) Color(0xFFFFE08A) else if (blank) Color(0xFF8FE0D2) else Color(0xFFF1E3C8)
                drawRoundRect(lerp(color, Color.Black, 0.3f), cornerRadius = round)
                drawRoundRect(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.45f), color)), size = Size(this.size.width, this.size.height - 6.dp.toPx()), cornerRadius = round)
                if (lit) drawRoundRect(Color(0xFFFF9F1C), cornerRadius = round, style = Stroke(5.dp.toPx()))
            }
        }
        if (number != null) Line(written(number), (side.value * 0.36f).sp, lines = 1)
    }

    /** Small tiles on the wall behind the board. */
    @Composable
    private fun Mosaic(clock: FloatState) = Canvas(Modifier.fillMaxSize()) {
        val step = 34.dp.toPx()
        val colors = listOf(Color(0xFF2F86A6), Color(0xFF3BA99C), Color(0xFFF2B632), Color(0xFF2B6C99))
        for (row in 0..(this.size.height / step).toInt()) for (column in 0..(this.size.width / step).toInt()) {
            val kind = (row * 7 + column * 13 + row * column) % 11
            if (kind < 4) drawRoundRect(colors[kind].copy(alpha = 0.16f + 0.06f * sin(clock.floatValue + row + column * 2)), Offset(column * step + 3, row * step + 3), Size(step - 6, step - 6), CornerRadius(6.dp.toPx()))
        }
    }
}

private fun spoken(number: Int): Reading = when {
    number == 0 -> Reading("א|פס", "ʔˈe|fes")
    number > 0 -> numberReading(number)
    else -> numberReading(-number).let { Reading("מי|נוס ${it.text}", "mˈi|nus ${it.ipa}") }
}

/** With a real minus, which stays on the left. */
private fun written(number: Int) = if (number < 0) "\u2066−${-number}\u2069" else "$number"
