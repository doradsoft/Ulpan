package com.doradsoft.ulpan.science

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.compass.CardStyle
import com.doradsoft.ulpan.jigsaw.PuzzleLayout
import com.doradsoft.ulpan.jigsaw.ShadowRound
import com.doradsoft.ulpan.jigsaw.puzzleArea
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

/** A local rectangle retains the original IUPAC coordinates and physical left-to-right order. */
internal class TableGrid(width: Float, height: Float, val block: TableBlock, dp: Float) {
    private val head = minOf(30f * dp, height / 6, width / 6)
    private val side = minOf(44f * dp, width / 6)
    private val w = (width - side) / block.columns
    private val h = (height - head) / block.rows
    fun group(col: Int) = Rect(side + col * w, 0f, side + (col + 1) * w, head)
    fun period(row: Int) = Rect(0f, head + row * h, side, head + (row + 1) * h)
    fun cell(i: Int): Rect {
        val x = side + i % block.columns * w
        val y = head + i / block.columns * h
        return Rect(x, y, x + w, y + h)
    }
}

private val LocalElementReader = staticCompositionLocalOf<BoardReader<Reading>> { error("Missing board reader") }

internal class ElementRound(
    private val block: TableBlock, private val level: Difficulty, random: Random,
) : ShadowRound(if (level == Difficulty.BIG) 3 else 5, random, "elements") {
    val missing = block.elements.indices.shuffled(random).take(count)
    override val varietyKey = missing.map { block.elements[it].symbol }.sorted().joinToString(",")
    override val minimumHeight = 610.dp
    override val boardWidth = 880.dp
    override val question = Reading("מ|ק|מו את ה|י|סו|דות ב|טב|לה",
        "ma|ke|mˈu et ha|je|so|dˈot ba|tav|lˈa")
    override val source = "טורים הם קבוצות ושורות הן מחזורים · בכרטיס מופיע המספר האטומי\nהדגימות ב־\u206620°C\u2069 ובלחץ של אטמוספרה אחת"
    override val instruction = "גררו יסוד או בחרו בו"
    override val selectedInstruction = "בחרו את המשבצת המתאימה"
    override fun pieceReading(id: Int) = block.elements[missing[id]].name
    @Composable override fun pieceDescription(id: Int): String {
        val tile = block.elements[missing[id]]
        return sampleArt(tile.symbol).label(tile.name.text, tile.symbol) + ". מספר אטומי ${tile.number}"
    }
    override fun placeLabel(id: Int) = block.elements[missing[id]].number.toString().takeIf { level == Difficulty.BIG }
    override fun hintLabel(id: Int) = pieceReading(id)
    override fun placeName(id: Int) =
        "קבוצה ${block.column(missing[id])}, מחזור ${block.row(missing[id])}"

    override fun layout(width: Float, height: Float, dp: Float): PuzzleLayout {
        val side = width > height * 1.12f
        val w = if (side) width * .62f else width
        val h = if (side) height else height * .62f
        val board = Rect(0f, 0f, w, h)
        val grid = TableGrid(w, h, block, dp)
        val columns = if (!side) 3 else if (count == 3) 1 else 2
        val rows = (count + columns - 1) / columns
        val dx = if (side) w + 6 * dp else 0f
        val dy = if (side) 0f else h + 6 * dp
        val cw = (width - dx) / columns
        val ch = (height - dy) / rows
        val pockets = List(count) { i ->
            val x = dx + i % columns * cw
            val y = dy + i / columns * ch
            Rect(x, y, x + cw, y + ch)
        }
        return PuzzleLayout(board, pockets, missing.map(grid::cell))
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        CompositionLocalProvider(LocalElementReader provides reader) {
            super.Play(solved, reader, answer)
        }
    }

    @Composable
    override fun Background(modifier: Modifier) {
        BoxWithConstraints(modifier.background(Color(0xFFF0EBDB), RoundedCornerShape(15.dp)),
            contentAlignment = AbsoluteAlignment.TopLeft) {
            val grid = TableGrid(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(),
                block, androidx.compose.ui.platform.LocalDensity.current.density)
            for (col in 0 until block.columns) {
                TableText("טור ${block.group + col}", puzzleArea(grid.group(col)), Teal, 16)
            }
            for (row in 0 until block.rows) {
                TableText("${block.period + row}", puzzleArea(grid.period(row)), Teal, 17)
            }
            for ((index, tile) in block.elements.withIndex()) if (index !in missing) {
                ElementCard(tile, CardStyle.GIVEN, puzzleArea(grid.cell(index)))
            }
        }
    }

    @Composable
    override fun Piece(id: Int, selected: Boolean, modifier: Modifier) {
        ElementCard(block.elements[missing[id]], if (selected) CardStyle.SELECTED else CardStyle.LOOSE, modifier)
    }

    @Composable
    override fun Shadow(id: Int, filled: Boolean, wrong: Boolean, hint: Boolean, modifier: Modifier) {
        val style = when {
            filled -> CardStyle.PLACED
            wrong -> CardStyle.ERROR
            hint -> CardStyle.HINT
            else -> CardStyle.EMPTY
        }
        ElementCard(block.elements[missing[id]], style, modifier, level == Difficulty.BIG)
    }
}

@Composable
private fun TableText(value: String, modifier: Modifier, color: Color, size: Int) {
    Box(modifier, contentAlignment = Alignment.Center) {
        BasicText(value, maxLines = 1, autoSize = TextAutoSize.StepBased(8.sp, size.sp, .5.sp),
            style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = color,
                textAlign = TextAlign.Center))
    }
}

@Composable
private fun ElementCard(element: ElementTile, style: CardStyle, modifier: Modifier, numbered: Boolean = true) {
    val shape = RoundedCornerShape(11.dp)
    Box(modifier.padding(2.dp).background(style.background, shape).border(1.dp, style.edge, shape)
        .padding(2.dp), contentAlignment = Alignment.Center) {
        val hidden = style == CardStyle.EMPTY || style == CardStyle.ERROR
        if (hidden) {
            TableText(when {
                style == CardStyle.ERROR -> "×"
                numbered -> element.number.toString()
                else -> "?"
            }, Modifier.fillMaxSize(), style.ink, 26)
        } else {
            val description = sampleArt(element.symbol).label(element.name.text, element.symbol)
            // The puzzle controls own the loose cards and all empty slots, even during a hint.
            val replay = if (style == CardStyle.GIVEN || style == CardStyle.PLACED) {
                val reader = LocalElementReader.current
                Modifier.testTag("elements-replay-${element.symbol}")
                    .clickable(role = Role.Button, onClickLabel = "הקראת היסוד") { reader.read(element.name) }
            } else Modifier
            BoxWithConstraints(replay.fillMaxSize().semantics(mergeDescendants = true) {
                contentDescription = description
            }) {
                // Portrait cells can be narrow or squat depending on the number of groups in the excerpt.
                val height = maxHeight
                val tall = height >= 74.dp && height >= maxWidth * .94f
                val wide = maxWidth >= 124.dp && maxWidth > maxHeight * 1.45f
                if (wide) {
                    Row(Modifier.fillMaxSize()) {
                        SampleImage(element.symbol, Modifier.weight(.43f).fillMaxHeight())
                        Column(Modifier.weight(.57f).fillMaxHeight()) {
                            Notation(element, style, Modifier.fillMaxWidth().weight(1.2f))
                            TableText(element.name.text, Modifier.weight(1f).fillMaxWidth(), style.ink, 19)
                        }
                    }
                } else {
                    Column(Modifier.fillMaxSize()) {
                        if (tall) {
                            Notation(element, style, Modifier.fillMaxWidth().height(minOf(32.dp, height * .26f)))
                            SampleImage(element.symbol, Modifier.fillMaxWidth().weight(1f))
                        } else {
                            Row(Modifier.fillMaxWidth().weight(1f)) {
                                SampleImage(element.symbol, Modifier.weight(1f).fillMaxHeight())
                                Column(Modifier.weight(.8f).fillMaxHeight()) {
                                    TableText(element.number.toString(), Modifier.weight(.4f).fillMaxWidth(), style.ink, 16)
                                    TableText(element.symbol, Modifier.weight(.6f).fillMaxWidth(), style.ink, 28)
                                }
                            }
                        }
                        TableText(element.name.text, Modifier.fillMaxWidth().height(minOf(25.dp, height * .28f)),
                            style.ink, 19)
                    }
                }
            }
        }
    }
}

@Composable
private fun Notation(element: ElementTile, style: CardStyle, modifier: Modifier) {
    Row(modifier) {
        TableText(element.number.toString(), Modifier.weight(.38f).fillMaxHeight(), style.ink, 16)
        TableText(element.symbol, Modifier.weight(.62f).fillMaxHeight(), style.ink, 27)
    }
}
