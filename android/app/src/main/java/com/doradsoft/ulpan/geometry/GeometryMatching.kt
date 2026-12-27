package com.doradsoft.ulpan.geometry

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.matching.LineMatchingGame
import com.doradsoft.ulpan.matching.DealtMatchingScreen
import com.doradsoft.ulpan.speech.ReadAlongText
import com.doradsoft.ulpan.speech.readAlong
import kotlin.random.Random

@Composable
internal fun TrianglesScreen(onHome: () -> Unit, difficulty: Difficulty) =
    GeometryMatching(Game.TRIANGLES, onHome, difficulty, ::triangleLessons)

@Composable
internal fun AnglesScreen(onHome: () -> Unit, difficulty: Difficulty) =
    GeometryMatching(Game.ANGLES, onHome, difficulty, ::angleLessons)

@Composable
private fun GeometryMatching(
    title: Game, onHome: () -> Unit, difficulty: Difficulty,
    deal: (Difficulty, Random) -> List<Lesson>,
) {
    key(title, difficulty) {
        DealtMatchingScreen(title, onHome, deal = { GeometryGame(deal(difficulty, it)) },
            pagePrompts = { game, page -> game.lessons[page].prompts },
            firstReading = { it.clue }, reading = { it.label },
            changed = { old, new -> old.opening != new.opening })
    }
}

internal class GeometryGame(val lessons: List<Lesson>) :
    LineMatchingGame<GeometryCard>(lessons.map { it.cards }) {
    val opening = lessons.first().cards.map {
        when (val diagram = it.diagram) {
            is RayAngle -> diagram.degrees
            is Triangle -> diagram.vertices
            is PairDiagram -> diagram.relation
        }
    }
    override val secondCardHeight = .83f
    override fun firstTag(item: GeometryCard) = "diagram-${item.id}"
    override fun secondTag(item: GeometryCard) = "label-${item.id}"

    @Composable
    override fun First(item: GeometryCard, slot: Int, matched: Boolean, highlight: IntRange?) {
        Column(Modifier.fillMaxSize().padding(3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.weight(1f).fillMaxWidth().padding(start = 19.dp, end = 6.dp)
                .semantics { contentDescription = item.clue.text }) { drawDiagram(item.diagram) }
            Box(Modifier.height(21.dp), contentAlignment = Alignment.Center) {
                if (highlight != null) ReadAlongText(readAlong(item.clue.text, highlight),
                    maxLines = 1, autoSize = TextAutoSize.StepBased(8.sp, 17.sp, .5.sp),
                    style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Teal))
            }
        }
    }

    @Composable
    override fun Second(item: GeometryCard, highlight: IntRange?) {
        val degrees = item.label.text.endsWith('°')
        Column(Modifier.fillMaxSize().padding(start = 6.dp, end = 6.dp, top = 16.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            ReadAlongText(readAlong(item.label.text, highlight), Modifier.weight(1f, fill = false),
                maxLines = if (degrees) 1 else wordLines(item.label.text), autoSize = TextAutoSize.StepBased(10.sp, if (degrees) 38.sp else 24.sp),
                style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink, textAlign = TextAlign.Center,
                    textDirection = if (degrees) TextDirection.Ltr else TextDirection.Rtl))
            item.subtitle?.let {
                BasicText(it, maxLines = 1, autoSize = TextAutoSize.StepBased(9.sp, 16.sp),
                    style = TextStyle(fontFamily = Body, color = Teal, textAlign = TextAlign.Center))
            }
        }
    }
}
