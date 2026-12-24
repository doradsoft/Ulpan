package com.doradsoft.ulpan.boards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.addition.numberReading
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.puzzles.Command
import com.doradsoft.ulpan.puzzles.back
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.weather.rememberPictures
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.sin

private val fillNumbers = Reading("כל מס|פר פ|עם א|חת!", "kˈol mis|pˈaʁ pˈa|ʔam ʔa|χˈat")
private val fillAnimals = Reading("כל ח|יה פ|עם א|חת!", "kˈol χa|jˈa pˈa|ʔam ʔa|χˈat")
private val notYet = Reading("עוד לא!", "ʔˈod lˈo")
private val sudokuDone = Reading("ה|סו|דו|קו מ|לא!", "ha|su|dˈo|ku ma|lˈe")
private val erase = Reading("מו|ח|קים", "mo|χa|kˈim")
private val pencil = Reading("עי|פ|רון", "ʔi|pa|ʁˈon")
private val animals = listOf(
    "face_bear" to Reading("דוב", "dˈov"), "face_lion" to Reading("אר|יה", "ʔaʁ|jˈe"),
    "face_rabbit" to Reading("אר|נב", "ʔaʁ|nˈav"), "frog" to Reading("צפר|ד|ע", "tsfaʁ|dˈe|a"),
)

/** A sudoku that is filled in any order. Two equal numbers in one line are marked at once, and a pencil writes small numbers as notes. */
internal class SudokuRound(val grid: SudokuGrid, val full: List<Int>, val clues: List<Int>, private val pictured: Boolean) : Challenge {
    private val notes = grid.size > 4
    override val question = if (pictured) fillAnimals else fillNumbers
    override val source = if (pictured) "בכל שורה, בכל טור ובכל ריבוע עבה" else if (notes) "בכל שורה, טור ומלבן עבה. העיפרון רושם אפשרויות קטנות" else "בכל שורה, בכל טור ובכל ריבוע עבה"
    override val autoReadings get() = emptyList<Reading>()
    override val readings = (1..grid.size).map(::name) + listOf(erase, back, notYet) + if (notes) listOf(pencil) else emptyList()
    override val completionReading get() = sudokuDone
    override val missReading get() = notYet
    override val varietyKey get() = "$clues"
    override val hint = TimedHint(9000)
    override val minimumHeight = 600.dp

    /** Counts changes of the board, except one that filled it wrongly. */
    override var progressValue by mutableIntStateOf(0)
        private set

    private class Sheet(val values: List<Int>, val small: Map<Int, Set<Int>>)

    private var sheets by mutableStateOf(listOf(Sheet(clues, emptyMap())))
    internal val values get() = sheets.last().values
    internal val small get() = sheets.last().small
    internal var chosen by mutableIntStateOf(clues.indexOf(0))
        private set
    internal var writing by mutableStateOf(false)

    /** Cells that are wrong on a full board. */
    internal var wrong by mutableStateOf(emptySet<Int>())
        private set

    internal fun name(number: Int): Reading = if (pictured) animals[number - 1].second else numberReading(number)

    internal fun choose(cell: Int) {
        chosen = cell
        hint.dismiss()
    }

    /** Cells that have the same number as another one in their line or box. */
    internal val clashing: Set<Int> get() = grid.cells.filter { cell -> values[cell] != 0 && grid.near(cell).any { values[it] == values[cell] } }.toSet()

    /** Writes a number in the chosen cell, or cleans it with 0. The same number again cleans it too. */
    internal fun write(number: Int): Boolean? {
        val cell = chosen
        if (cell !in grid.cells || clues[cell] != 0) return null
        hint.dismiss()
        wrong = emptySet()
        if (writing && number != 0) {
            if (values[cell] == 0) {
                val now = small[cell].orEmpty()
                sheets = sheets + Sheet(values, small + (cell to if (number in now) now - number else now + number))
            }
            return null
        }
        val next = values.toMutableList().also { it[cell] = if (it[cell] == number) 0 else number }
        // The number leaves the notes around it.
        val left = (small - cell).mapValues { (other, all) -> if (grid.near(cell).contains(other)) all - number else all }
        sheets = sheets + Sheet(next, left)
        val result = if (0 in next) null else next == full
        if (result == false) wrong = grid.cells.filter { next[it] != full[it] }.toSet() else progressValue++
        return result
    }

    internal val made get() = sheets.size - 1
    internal fun undo() {
        wrong = emptySet()
        if (made > 0) sheets = sheets.dropLast(1)
    }

    /** What can be found now: a cell to be corrected, or one in which only one number can stand, or the only place for a number in a line. */
    internal fun next(): Int {
        grid.cells.firstOrNull { values[it] != 0 && values[it] != full[it] }?.let { return it }
        val empty = grid.cells.filter { values[it] == 0 }
        return empty.firstOrNull { grid.open(values, it).countOneBits() == 1 }
            ?: empty.firstOrNull { cell -> grid.groups.any { group -> cell in group && group.none { it != cell && values[it] == 0 && grid.open(values, it) shr full[cell] and 1 == 1 } } }
            ?: empty.first()
    }

    override fun onNumber(index: Int): Boolean? = if (index in 0 until grid.size) write(index + 1) else null

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val clock = rememberSceneClock()
        val pictures = rememberPictures(if (pictured) animals.map { it.first } else emptyList())
        val n = grid.size
        val help = if (hint.visible && !solved) next() else null
        val focus = help ?: chosen
        val number = values.getOrElse(focus) { 0 }
        val near = grid.near(focus).toSet()
        val clash = clashing
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), Alignment.Center) {
                    val wide = minOf(maxWidth, maxHeight, 600.dp)
                    val cell = (wide - 8.dp) / n
                    Box(Modifier.size(wide).clip(RoundedCornerShape(14.dp)).background(Color(0xFF2C5D73)).padding(4.dp).testTag("sudoku")) {
                        for (i in grid.cells) {
                            val value = values[i]
                            val wave = if (solved) 1 + 0.07f * sin(clock.floatValue * 5 - (i % n + i / n) * 0.6f) else 1f
                            val color = when {
                                solved -> Color(0xFFFFF0B8)
                                i == help -> Color(0xFFFFC23C)
                                i in wrong || i in clash -> Color(0xFFFFC9BD)
                                i == chosen -> Color(0xFFFFE27A)
                                number != 0 && value == number -> Color(0xFFBDE7DA)
                                i in near -> Color(0xFFE6F2F7)
                                else -> Color.White
                            }
                            Box(
                                Modifier.offset(cell * (i % n), cell * (i / n)).size(cell).padding(1.dp).background(color, RoundedCornerShape(5.dp))
                                    .answerClick(onPreview = { if (value != 0) reader.preview(name(value)) }) {
                                        if (!solved) choose(i)
                                        if (value != 0) reader.preview(name(value))
                                    }.testTag("cell-$i"),
                                Alignment.Center,
                            ) {
                                val scale = Modifier.graphicsLayer {
                                    scaleX = wave
                                    scaleY = wave
                                }
                                if (value != 0) {
                                    if (pictured) Image(pictures.getValue(animals[value - 1].first), name(value).text, scale.fillMaxSize(0.8f).alpha(if (clues[i] != 0) 1f else 0.92f))
                                    else Line("$value", (cell.value * 0.5f).sp, scale, if (clues[i] != 0) Color(0xFF17332C) else Color(0xFF2477C9), 1)
                                } else small[i]?.let { notes ->
                                    Column(Modifier.fillMaxSize().padding(1.dp), Arrangement.SpaceEvenly, Alignment.CenterHorizontally) {
                                        for (row in (1..n).chunked(3)) Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
                                            for (one in row) Line(if (one in notes) "$one" else " ", (cell.value * 0.25f).sp, color = Color(0xFF5D7480), lines = 1)
                                        }
                                    }
                                }
                            }
                        }
                        // Thick lines around the boxes.
                        Canvas(Modifier.size(cell * n)) {
                            val step = size.width / n
                            for (x in grid.wide until n step grid.wide) drawLine(Color(0xFF2C5D73), Offset(x * step, 0f), Offset(x * step, size.height), 4.dp.toPx())
                            for (y in grid.high until n step grid.high) drawLine(Color(0xFF2C5D73), Offset(0f, y * step), Offset(size.width, y * step), 4.dp.toPx())
                        }
                    }
                }
                if (!solved) {
                    for (row in (1..n).chunked(if (n == 9) 5 else n)) Row(Modifier.widthIn(max = 600.dp).fillMaxWidth().height(if (n == 9) 52.dp else 62.dp), Arrangement.spacedBy(6.dp)) {
                        for (one in row) {
                            val left = n - values.count { it == one }
                            val lit = help != null && full[help] == one
                            Box(
                                Modifier.weight(1f).fillMaxHeight().alpha(if (left > 0) 1f else 0.35f).background(if (lit) Color(0xFFFFC23C) else if (writing) Color(0xFFE9E9EE) else Color(0xFFDCEBFB), RoundedCornerShape(14.dp))
                                    .answerClick(onPreview = { reader.preview(name(one)) }) {
                                        val result = write(one)
                                        if (result != null) answer(result) else reader.preview(name(one))
                                    }.testTag("key-$one"),
                                Alignment.Center,
                            ) {
                                if (pictured) Image(pictures.getValue(animals[one - 1].first), name(one).text, Modifier.fillMaxHeight().padding(6.dp)) else Line("$one", if (writing) 18.sp else 26.sp, lines = 1)
                                // How many are still missing.
                                Line("$left", 12.sp, Modifier.align(Alignment.TopEnd).padding(horizontal = 6.dp, vertical = 2.dp), Color(0xFF5D7480), 1)
                            }
                        }
                        // The last row of nine numbers has a place for the pencil.
                        if (row.size < 5 && n == 9) Tool(pencil, writing, Modifier.weight(1f), reader) { writing = !writing }
                    }
                    Row(Modifier.widthIn(max = 600.dp).fillMaxWidth().height(48.dp), Arrangement.spacedBy(8.dp)) {
                        if (notes && n != 9) Tool(pencil, writing, Modifier.weight(1f), reader) { writing = !writing }
                        Command(erase, Color(0xFFFFD9CF), chosen in grid.cells && clues[chosen] == 0 && values[chosen] != 0, Modifier.weight(1f).testTag("erase"), reader) { write(0) }
                        Command(back, Color(0xFFE6E0F5), made > 0, Modifier.weight(1f).testTag("undo"), reader) { undo() }
                    }
                }
            }
        }
    }

    @Composable
    private fun Tool(name: Reading, on: Boolean, modifier: Modifier, reader: BoardReader<Reading>, act: () -> Unit) =
        Command(name, if (on) Color(0xFFFFD86B) else Color(0xFFE6E0F5), true, modifier.testTag("pencil"), reader, act = act)
}
