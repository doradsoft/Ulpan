package com.doradsoft.ulpan.patterns

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

internal fun pegSolitaireRounds(level: Difficulty, random: Random): List<PegSolitaireRound> {
    val count = when (level) {
        Difficulty.BABY, Difficulty.LITTLE -> 4
        Difficulty.BIG -> 7
        Difficulty.TEEN -> 10
    }
    return List(3) {
        val (pegs, solution) = PegBoard.generate(count, random)
        PegSolitaireRound(pegs, solution)
    }
}

internal class PegSolitaireRound(
    val initialPegs: Set<Square>,
    val solution: List<PegJump>,
) : Challenge {
    override val question = Reading("קפ|צו מ|על גו|לות עד ש|תי|ש|אר א|חת", "kif|tsˈu me|ʔˈal ɡu|lˈot ʔˈad ʃe|ti|ʃa|ʔˈeʁ ʔa|χˈat")
    override val source = "בחרו גולה וקפצו מעל גולה שכנה אל גומה ריקה"
    override val varietyKey get() = "${initialPegs.size}:${initialPegs.hashCode()}"
    override val hint = TimedHint(4200)
    override val minimumHeight = 490.dp

    private var pegs by mutableStateOf(initialPegs)
    private var history by mutableStateOf(listOf<Set<Square>>())
    private var selected by mutableStateOf<Square?>(null)

    internal fun currentPegs(): Set<Square> = pegs

    internal fun tapHole(sq: Square): Boolean? {
        if (!PegBoard.isValidHole(sq.col, sq.row)) return null
        if (sq in pegs) {
            selected = if (selected == sq) null else sq
            return null
        }
        val from = selected ?: return null
        val jump = PegBoard.validJumps(pegs).firstOrNull { it.from == from && it.to == sq } ?: return false
        hint.dismiss()
        history = history + listOf(pegs)
        val next = (pegs - jump.from - jump.over) + jump.to
        pegs = next
        selected = null
        return if (next.size == 1) true else null
    }

    internal fun undo() {
        val prev = history.lastOrNull() ?: return
        pegs = prev
        history = history.dropLast(1)
        selected = null
    }

    internal fun reset() {
        pegs = initialPegs
        history = emptyList()
        selected = null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val valid = remember(pegs) { PegBoard.validJumps(pegs) }
        val hintJump = remember(pegs, hint.visible) {
            if (!hint.visible) null
            else solution.firstOrNull { it in valid } ?: valid.firstOrNull()
        }
        val stuck = !solved && pegs.size > 1 && valid.isEmpty()
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                when {
                    solved -> "נשארה גולה אחת! כל הכבוד!"
                    stuck -> "אין עוד מהלכים — לחצו ביטול צעד או התחלה מחדש"
                    else -> "נותרו ${pegs.size} גולות"
                },
                color = if (stuck) Color(0xFFB52F1E) else Teal,
                fontFamily = Body,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val side = minOf(maxWidth, maxHeight, 400.dp)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(
                        Modifier.size(side)
                            .background(Color(0xFFF7EEDB), CircleShape)
                            .border(2.dp, Color(0xFF8ABB7E), CircleShape)
                            .padding(18.dp)
                            .testTag("peg-board"),
                    ) {
                        for (r in 0..6) {
                            Row(Modifier.weight(1f).fillMaxWidth()) {
                                for (c in 0..6) {
                                    val sq = Square(c, r)
                                    if (!PegBoard.isValidHole(c, r)) {
                                        Spacer(Modifier.weight(1f).fillMaxHeight())
                                    } else {
                                        val hasPeg = sq in pegs
                                        val isSel = !solved && selected == sq
                                        val isTarget = !solved && selected != null && valid.any { it.from == selected && it.to == sq }
                                        val isHint = hintJump != null && (sq == hintJump.from || sq == hintJump.to)
                                        Box(
                                            Modifier.weight(1f).fillMaxHeight()
                                                .clickable(enabled = !solved) { tapHole(sq)?.let(answer) }
                                                .testTag("peg-$c-$r"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Canvas(Modifier.fillMaxSize().padding(3.dp)) {
                                                val rad = size.minDimension * 0.38f
                                                drawCircle(
                                                    if (isHint) Color(0xFFFFE599) else if (isTarget) Color(0xFFCCF1DF) else Color(0xFFD7C8AE),
                                                    rad,
                                                    center,
                                                )
                                                if (hasPeg) {
                                                    drawCircle(if (isSel) Color(0xFFD95D39) else Teal, rad * 0.88f, center)
                                                    drawCircle(Color.White.copy(alpha = 0.4f), rad * 0.28f, center - Offset(rad * 0.25f, rad * 0.25f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (!solved) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Pressable(
                        Modifier.width(126.dp).height(42.dp),
                        Color.White,
                        Teal,
                        enabled = history.isNotEmpty(),
                        tag = "peg-undo",
                        onClick = { undo() },
                    ) {
                        Text("ביטול צעד", Modifier.fillMaxSize().wrapContentHeight(), color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                    Pressable(
                        Modifier.width(126.dp).height(42.dp),
                        Color.White,
                        Teal,
                        enabled = history.isNotEmpty(),
                        tag = "peg-reset",
                        onClick = { reset() },
                    ) {
                        Text("מההתחלה", Modifier.fillMaxSize().wrapContentHeight(), color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}
