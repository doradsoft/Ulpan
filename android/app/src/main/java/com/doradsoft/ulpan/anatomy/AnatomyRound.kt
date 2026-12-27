package com.doradsoft.ulpan.anatomy

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.Body
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.Ink
import com.doradsoft.ulpan.Teal
import com.doradsoft.ulpan.wordLines
import com.doradsoft.ulpan.jigsaw.CutoutRound
import com.doradsoft.ulpan.jigsaw.PuzzleLayout
import com.doradsoft.ulpan.jigsaw.puzzleArea
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

internal fun anatomyRounds(game: Game, level: Difficulty, random: Random): List<AnatomyRound> {
    require(level in game.levels)
    val count = level.ordinal + 1
    val diagrams = AnatomyDiagram.entries.filter { it.name.substringBefore('_') == game.name }
    require(diagrams.isNotEmpty())
    return diagrams.shuffled(random).map { diagram ->
        AnatomyRound(diagram, diagram.organs.shuffled(random).take(count), random)
    }
}

internal class AnatomyRound(
    val diagram: AnatomyDiagram,
    val missing: List<Organ>,
    random: Random,
) : CutoutRound(missing.size, random, "anatomy") {
    override val question = Reading("אי|פה כל ח|לק ב|אי|ור?", "ʔˈej|fo kol χˈe|lek ba|ʔi|jˈuʁ")
    override val source = diagram.fact
    override val instruction = "גררו כל חלק לצללית שלו"
    override val selectedInstruction = "געו במקום המתאים באיור"
    override val minimumHeight = 520.dp
    override fun pieceReading(id: Int) = missing[id].name
    override fun placeName(id: Int) = missing[id].position

    override fun layout(width: Float, height: Float, dp: Float): PuzzleLayout {
        val beside = width > height
        val rack = if (beside) minOf(width * .42f, height * .94f) else minOf(height * .31f, width * .4f)
        val areaW = if (beside) width - rack else width
        val areaH = if (beside) height else height - rack
        val scale = minOf(areaW / 480f, areaH / 620f)
        val board = Rect(Offset((areaW - scale * 480) / 2, (areaH - scale * 620) / 2),
            Size(scale * 480, scale * 620))
        val columns = if (!beside) count else if (count == 4) 2 else 1
        val rows = count / columns
        val cardW = minOf(if (beside) rack / columns else width / columns, 194 * dp)
        val cardH = minOf(if (beside) height / rows else rack, 190 * dp)
        val origin = if (beside) Offset(areaW + (rack - columns * cardW) / 2, (height - rows * cardH) / 2)
            else Offset((width - columns * cardW) / 2, areaH)
        val gap = minOf(cardW * .05f, cardH * .05f, dp * 5)
        val pockets = List(count) {
            val start = origin + Offset((it % columns) * cardW, (it / columns) * cardH)
            Rect(start, Size(cardW, cardH)).deflate(gap)
        }
        return PuzzleLayout(board, pockets, missing.map { it.frame(board) })
    }

    @Composable
    override fun Background(modifier: Modifier) {
        BoxWithConstraints(modifier, contentAlignment = AbsoluteAlignment.TopLeft) {
            Image(painterResource(diagram.base), null, Modifier.fillMaxSize())
            val area = Rect(Offset.Zero, Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()))
            for (given in diagram.organs) if (given !in missing) {
                Image(painterResource(given.art), null, puzzleArea(given.frame(area)))
            }
        }
    }

    @Composable
    override fun CutoutArt(id: Int, modifier: Modifier) {
        Image(painterResource(missing[id].art), null, modifier)
    }

    @Composable
    override fun Card(id: Int, selected: Boolean, lifted: Boolean, modifier: Modifier) {
        val shape = RoundedCornerShape(16.dp)
        val background = if (selected) Color(0xFFFFE6A3) else Color.White
        Column(modifier.background(background, shape)
            .border(if (selected) 3.dp else 1.dp, if (selected) Teal else Color(0xFFB3CFCB), shape)
            .padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val artwork = Modifier.fillMaxWidth().weight(1f)
            if (lifted) Spacer(artwork) else CutoutArt(id, artwork)
            BasicText(pieceReading(id).text, Modifier.fillMaxWidth().heightIn(max = 42.dp),
                style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink, textAlign = TextAlign.Center),
                maxLines = wordLines(pieceReading(id).text), autoSize = TextAutoSize.StepBased(10.sp, 19.sp, .5.sp))
        }
    }

    @Composable
    override fun Shadow(id: Int, filled: Boolean, wrong: Boolean, hint: Boolean, modifier: Modifier) {
        val tint = when {
            filled || hint -> null
            wrong -> ColorFilter.tint(Color(0xFFC03927))
            else -> ColorFilter.tint(Color(0xFF557579))
        }
        Image(painterResource(missing[id].art), null, modifier, colorFilter = tint)
    }
}
