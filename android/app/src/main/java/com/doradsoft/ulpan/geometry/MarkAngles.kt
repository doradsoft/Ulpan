package com.doradsoft.ulpan.geometry

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random
import kotlinx.coroutines.delay

@Composable
internal fun MarkAnglesScreen(onHome: () -> Unit, difficulty: Difficulty) {
    key(difficulty) { ChallengeRounds(Game.MARK_ANGLES, onHome, difficulty, ::markAngleRounds) }
}

internal fun markAngleRounds(level: Difficulty, random: Random) =
    Relation.entries.shuffled(random).map { relation ->
        MarkAngleRound(
            Crossings.deal(level, random, relation),
            relation,
            badges = (1..8).shuffled(random),
        )
    }

internal class MarkAngleRound(
    val lines: Crossings,
    val relation: Relation,
    val badges: List<Int> = (1..8).toList(),
) : Challenge {
    val target = relation.partner(lines.reference)
    override val question = relation.question
    override val source = relation.clue.text
    override val hint = TimedHint(2200)
    override val minimumHeight = 475.dp
    override val varietyKey get() = "${relation.name}:${lines.reference}:${lines.turn}:${lines.slant}"
    private var miss by mutableStateOf<Int?>(null)

    fun pickSector(sector: Int): Boolean? {
        if (sector !in lines.sectors.indices || sector == lines.reference) return null
        hint.dismiss()
        miss = sector.takeUnless { it == target }
        return sector == target
    }

    override fun onNumber(index: Int): Boolean? {
        val number = index + 1
        val sector = badges.indexOf(number)
        if (sector !in lines.sectors.indices) return null
        return pickSector(sector)
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        LaunchedEffect(miss) {
            if (miss != null) {
                delay(850)
                miss = null
            }
        }
        fun listen(index: Int) {
            if (index != lines.reference) reader.preview(badges[index].toString())
        }
        fun pick(index: Int) {
            if (!solved) pickSector(index)?.let(answer)
        }
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val side = minOf(maxWidth, maxHeight, 550.dp)
            val unit = side / GRID
            val shape = RoundedCornerShape(24.dp)
            Box(Modifier.size(side).background(Color.White, shape).border(1.dp, Color(0xFFE0CEAB), shape)
                .testTag("angle-board").pointerInput(lines, solved, reader) {
                    fun sector(tap: Offset) =
                        lines.hit((tap - Offset(size.width / 2f, size.height / 2f)) * (GRID / size.width))
                    if (!solved) detectTapGestures(
                        onLongPress = { tap -> sector(tap)?.let(::listen) },
                        onTap = { tap -> sector(tap)?.let(::pick) },
                    )
                }, contentAlignment = AbsoluteAlignment.TopLeft) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCrossings(lines, target.takeIf { solved || hint.visible }, interactive = true, correct = solved)
                }
                lines.sectors.forEachIndexed { index, sector ->
                    val reference = index == lines.reference
                    val right = solved && index == target
                    val wrong = !solved && miss == index
                    val lit = hint.visible && index == target
                    val fill = when {
                        reference -> Color(0xFFAB4410)
                        right -> Teal
                        wrong -> Color(0xFFAB351D)
                        lit -> Color(0xFFFFF2BE)
                        else -> Color.White
                    }
                    val position = sector.badge
                    val diameter = unit * 32f
                    val label = when {
                        right -> "✓"
                        wrong -> "×"
                        else -> badges[index].toString()
                    }
                    Box(Modifier.absoluteOffset(
                        x = side / 2 + unit * position.x - diameter / 2,
                        y = side / 2 + unit * position.y - diameter / 2,
                    ).size(diameter).background(fill, CircleShape)
                        .border(1.5.dp, if (reference || right || wrong) Color.White else Teal, CircleShape)
                        .testTag("angle-sector-$index").semantics(mergeDescendants = true) {
                            contentDescription = if (reference) "הזווית הכתומה" else "זווית ${badges[index]}"
                            if (lit) stateDescription = "רמז"
                            if (right) stateDescription = "נכון"
                            if (wrong) stateDescription = "נסו שוב"
                            if (!reference && !solved) {
                                role = Role.Button
                                onClick(label = "סימון זווית") { pick(index); true }
                                onLongClick(label = "הקראת האפשרות") { listen(index); true }
                            }
                        }, contentAlignment = Alignment.Center) {
                        BasicText(label, maxLines = 1, autoSize = TextAutoSize.StepBased(11.sp, 26.sp),
                            style = TextStyle(color = if (reference || right || wrong) Color.White else Ink,
                                fontFamily = Body, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center))
                    }
                }
            }
        }
    }
}
