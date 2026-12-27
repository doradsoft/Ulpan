package com.doradsoft.ulpan.numberlogic

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.addition.numberReading
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.delay

@Composable
internal fun NumberLogicScreen(game: Game, home: () -> Unit, level: Difficulty) {
    ChallengeRounds(game, home, level) { difficulty, random ->
        numberLogicDeal(game, difficulty, random).map(::NumberLogicRound)
    }
}

private class NumberLogicRound(private val puzzle: NumberLogicPuzzle) : Challenge {
    override val question = puzzle.prompt.reading
    override val source = puzzle.tip
    override val readings = puzzle.quantities?.toList()?.map(::numberReading).orEmpty()
    override val hint = TimedHint(4200)
    override val minimumHeight = 496.dp
    override val boardWidth = 720.dp
    private var miss by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    override fun onNumber(index: Int): Boolean? {
        val right = puzzle.matches(index) ?: return null
        hint.dismiss()
        miss = index.takeUnless { right }
        attempt++
        return right
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        LaunchedEffect(attempt) {
            if (miss != null) {
                delay(850)
                miss = null
            }
        }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(Modifier.weight(1f).fillMaxWidth().background(Color.White, RoundedCornerShape(18.dp))
                .padding(6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                puzzle.diagram?.let { FigureBoard(it, solved) }
                puzzle.lines.forEachIndexed { i, line ->
                    val target = i == puzzle.lines.lastIndex
                    val fill = if (!target) Color.White else if (solved) Mint else Sand
                    Box(Modifier.weight(1f).fillMaxWidth().background(fill, RoundedCornerShape(14.dp))
                        .padding(3.dp), contentAlignment = Alignment.Center) {
                        val amounts = puzzle.quantities
                        if (amounts == null) Expression(if (solved) puzzle.completed(line) else line)
                        else CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            val common = minOf(amounts.first, amounts.second)
                            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                for ((index, count) in amounts.toList().withIndex()) {
                                    if (index == 1) {
                                        Box(Modifier.width(54.dp), contentAlignment = Alignment.Center) {
                                            Expression(if (solved) puzzle.answer else "?")
                                        }
                                    }
                                    Quantity(count, if (hint.visible || solved) common else count,
                                        Modifier.weight(1f).testTag("comparison-side-$index")
                                            .clickable(enabled = reader.soundOn) { reader.read(readings[index]) })
                                }
                            }
                        }
                    }
                }
            }
            Box(Modifier.height(36.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (hint.visible || solved) {
                    if (puzzle.lines.size > 1) Expression(puzzle.clue, 22)
                    else BasicText(puzzle.clue, maxLines = 2, autoSize = TextAutoSize.StepBased(11.sp, 18.sp),
                        style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Teal,
                            textAlign = TextAlign.Center))
                }
            }
            Row(Modifier.fillMaxWidth().height(74.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                puzzle.choices.forEachIndexed { index, value ->
                    val correct = solved && value == puzzle.answer
                    val wrong = miss == index
                    val fill = if (correct) Mint else if (wrong) Color(0xFFFFD7CD) else Color.White
                    Pressable(Modifier.weight(1f).fillMaxHeight(), fill, if (wrong) Color(0xFFB52F1E) else Teal,
                        enabled = !solved, tag = "number-logic-choice-$index",
                        onPreview = { reader.preview(value) },
                        onClick = { onNumber(index)?.let(answer) }) {
                        Box(Modifier.fillMaxSize().padding(top = 12.dp, start = 4.dp, end = 4.dp),
                            contentAlignment = Alignment.Center) { Expression(value, 34) }
                        Text(if (correct) "✓" else if (wrong) "×" else (index + 1).toString(),
                            Modifier.align(Alignment.TopStart).padding(3.dp)
                                .background(Paper, CircleShape).size(19.dp),
                            fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink,
                            fontSize = 14.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

private val Mint = Color(0xFFCCF1DF)
private val Sand = Color(0xFFFFEDC1)
private val Sky = Color(0xFFD8EAFB)

@Composable
private fun Expression(value: String, limit: Int = 44) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BasicText(value, maxLines = 1, autoSize = TextAutoSize.StepBased(10.sp, limit.sp),
            style = TextStyle(fontFamily = Body, color = Ink, fontWeight = FontWeight.Bold,
                textDirection = TextDirection.Ltr, textAlign = TextAlign.Center))
    }
}

// Both sides use the same three-by-three layout. Extra dots stand out on hint.
@Composable
private fun Quantity(count: Int, shared: Int, modifier: Modifier) {
    Column(modifier.fillMaxHeight().padding(6.dp).background(Color.White, RoundedCornerShape(12.dp))
        .padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Canvas(Modifier.weight(1f, fill = false).fillMaxWidth().aspectRatio(1f)) {
            val step = size.minDimension / 3f
            repeat(count) { i ->
                val offset = Offset((i % 3 - 1) * step, (i / 3 - 1) * step)
                drawCircle(if (i < shared) Teal else Color(0xFFBE501E), step * .39f, center + offset)
            }
        }
        Expression(count.toString(), 35)
    }
}

@Composable
private fun FigureBoard(diagram: NumberDiagram, solved: Boolean) {
    fun value(row: Int, column: Int): String =
        if (!solved && row == diagram.missingRow && column == diagram.missing) "?"
        else diagram.rows[row][column].toString()
    val description = diagram.rows.indices.joinToString(". ") { r ->
        diagram.rows[r].indices.joinToString(", ") { c -> value(r, c) }
    }
    val bold = boldTypeface()
    val paint = remember(bold) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bold
            textAlign = Paint.Align.CENTER
            textSize = 21f
        }
    }
    Canvas(Modifier.fillMaxSize().semantics { contentDescription = description }) {
        val factor = minOf(size.width / 360, size.height / 200)
        fun label(r: Int, c: Int, x: Float, y: Float) {
            val target = r == diagram.missingRow && c == diagram.missing
            if (target) drawCircle(if (solved) Mint else Color(0xFFFFC44D), 15f, Offset(x, y))
            paint.color = if (target && solved) Teal.toArgb() else Ink.toArgb()
            drawContext.canvas.nativeCanvas.drawText(value(r, c), x, y - (paint.ascent() + paint.descent()) / 2, paint)
        }
        fun polygon(fill: Color, vararg xy: Float) {
            val path = Path().apply {
                moveTo(xy[0], xy[1])
                for (i in 2 until xy.size step 2) lineTo(xy[i], xy[i + 1])
                close()
            }
            drawPath(path, fill)
            drawPath(path, Teal, style = Stroke(2f, join = StrokeJoin.Round))
        }
        fun edge(x: Float, y: Float, x2: Float, y2: Float) {
            drawLine(Teal, Offset(x, y), Offset(x2, y2), 2f)
        }
        withTransform({
            translate(center.x - 180f * factor, center.y - 100f * factor)
            scale(factor, factor, Offset.Zero)
        }) {
            diagram.rows.indices.forEach { r ->
                val color = listOf(Mint, Sky, Sand)[r % 3]
                when (diagram.figure) {
                    NumberFigure.STEPS -> {
                        val x = 6f + 58f * r
                        val y = 155f - 23f * r
                        polygon(color, x,y, x+58,y, x+58,195f, x,195f)
                        label(r, 0, x+29, y+20)
                        label(r, 1, x+29, y-19)
                    }
                    NumberFigure.HOUSES -> {
                        val x = 60f + 120f * r
                        polygon(color, x-48,78f, x+48,78f, x+48,176f, x-48,176f)
                        edge(x,78f,x,176f)
                        edge(x-48,127f,x+48,127f)
                        polygon(Sand, x-56,78f, x,10f, x+56,78f)
                        for (c in 0..3) label(r, c, x-24+48*(c%2), 103f+49*(c/2))
                        label(r, 4, x, 54f)
                    }
                    NumberFigure.TRIANGLES -> {
                        val x = 60f + 120f * r
                        polygon(color, x-57,180f, x,12f, x+57,180f)
                        label(r, 0, x-23, 153f)
                        label(r, 1, x+23, 153f)
                        label(r, 2, x, 77f)
                    }
                    NumberFigure.PAIRS -> {
                        val vertical = r >= 2
                        val x = if (vertical) 208f + (r-2)*96f else 72f
                        val y = if (vertical) 84f else 37f + r*100f
                        val dx = if (vertical) 0f else 29f
                        val dy = if (vertical) 29f else 0f
                        val bounds = androidx.compose.ui.geometry.Rect(x-35-dx,y-32-dy,x+35+dx,y+32+dy)
                        drawOval(color, bounds.topLeft, bounds.size)
                        drawOval(Teal, bounds.topLeft, bounds.size, style = Stroke(2f))
                        if (vertical) edge(x-35,y,x+35,y) else edge(x,y-32,x,y+32)
                        label(r, 0, x-dx, y-dy)
                        label(r, 1, x+dx, y+dy)
                        val result = Offset(x, y+39+dy)
                        drawCircle(Color.White, 19f, result)
                        drawCircle(Teal, 19f, result, style = Stroke(2f))
                        label(r, 2, result.x, result.y)
                    }
                    NumberFigure.MACHINE -> {
                        val y = 20f + 40f * r
                        for (c in 0..1) {
                            val x = 90f + c*180f
                            polygon(if (c == 0) Sky else Mint, x-48,y, x-36,y-17, x+36,y-17,
                                x+48,y, x+36,y+17, x-36,y+17)
                            label(r, c, x, y)
                        }
                        polygon(Teal, 150f,y-3, 191f,y-3, 191f,y-10, 208f,y,
                            191f,y+10, 191f,y+3, 150f,y+3)
                    }
                }
            }
        }
    }
}
