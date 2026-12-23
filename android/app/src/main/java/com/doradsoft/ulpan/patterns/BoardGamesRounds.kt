package com.doradsoft.ulpan.patterns

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// ─────────────────────────────────────────────────────────────────────────────
// 1. CHESS ROUND (שחמט — zero crosses!)
// ─────────────────────────────────────────────────────────────────────────────

internal fun chessRounds(level: Difficulty, random: Random): List<ChessRound> =
    dealChessPuzzles(level, random).map { ChessRound(it, level) }

internal class ChessRound(val puzzle: ChessPuzzle, private val level: Difficulty) : Challenge {
    override val question = Reading("ב|צ|עו את ה|מ|ה|לך ה|מת|אים ב|שח|מט", "ba|tse|ʔˈu ʔˈet ha|ma|ha|lˈaχ ha|mat|ʔˈim be|ʃaχ|mˈat")
    override val source = puzzle.clue
    override val varietyKey get() = "${puzzle.solutionFrom}:${puzzle.solutionTo}:${puzzle.pieces.size}"
    override val hint = TimedHint(4200)
    override val minimumHeight = 490.dp

    private var selected by mutableStateOf<Square?>(
        if (level <= Difficulty.LITTLE) puzzle.solutionFrom else null,
    )
    private var wrongSq by mutableStateOf<Square?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun tapSquare(sq: Square): Boolean? {
        val current = selected
        val piece = puzzle.pieceAt(sq)
        if (current == null) {
            if (piece?.white == true) selected = sq
            return null
        }
        if (sq == current) {
            selected = null
            return null
        }
        if (piece?.white == true) {
            selected = sq
            return null
        }
        hint.dismiss()
        if (puzzle.isSolution(current, sq)) {
            wrongSq = null
            return true
        }
        wrongSq = sq
        attempt++
        return false
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        LaunchedEffect(attempt) {
            if (wrongSq != null) {
                delay(850)
                wrongSq = null
            }
        }
        val legal = remember(selected, solved) {
            if (!solved && selected != null && level <= Difficulty.BIG) puzzle.legalMovesFrom(selected!!).toSet()
            else emptySet()
        }
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                if (solved) "מהלך מצוין! ${puzzle.clue}" else if (hint.visible) puzzle.clue else "בחרו כלי לבן והזיזו אותו למשבצת המתאימה",
                color = Teal,
                fontFamily = Body,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                textAlign = TextAlign.Center,
            )
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val side = minOf(maxWidth, maxHeight, 440.dp)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(
                        Modifier.size(side).border(2.dp, Ink, RoundedCornerShape(8.dp))
                            .testTag("chess-board"),
                    ) {
                        for (r in 0..7) {
                            Row(Modifier.weight(1f).fillMaxWidth()) {
                                for (c in 0..7) {
                                    val sq = Square(c, r)
                                    val dark = (c + r) % 2 == 1
                                    val isSel = !solved && selected == sq
                                    val isHint = hint.visible && !solved && (sq == puzzle.solutionFrom || (level == Difficulty.LITTLE && sq == puzzle.solutionTo))
                                    val isWrong = wrongSq == sq
                                    val bg = when {
                                        isWrong -> Color(0xFFFFB5A7)
                                        isSel || isHint -> Color(0xFFFFE599)
                                        solved && sq == puzzle.solutionTo -> Color(0xFFA7E9C4)
                                        dark -> Color(0xFF9AC0B4)
                                        else -> Color(0xFFFFF8E8)
                                    }
                                    val shownPiece = when {
                                        solved && sq == puzzle.solutionFrom -> null
                                        solved && sq == puzzle.solutionTo -> puzzle.pieceAt(puzzle.solutionFrom)?.copy(at = sq)
                                        else -> puzzle.pieceAt(sq)
                                    }
                                    Box(
                                        Modifier.weight(1f).fillMaxHeight()
                                            .background(bg)
                                            .clickable(enabled = !solved) { tapSquare(sq)?.let(answer) }
                                            .testTag("chess-$c-$r"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Canvas(Modifier.fillMaxSize().padding(3.dp)) {
                                            if (!solved && puzzle.target == sq) {
                                                drawBoardStar(center, size.minDimension * 0.36f, Color(0xFFE9B44C))
                                            }
                                            if (sq in legal && shownPiece == null) {
                                                drawCircle(Color(0x55126558), size.minDimension * 0.18f, center)
                                            }
                                            if (shownPiece != null) {
                                                drawCrossFreeChessPiece(shownPiece)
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
    }
}

/** Draws all 6 chess pieces cleanly with ZERO crosses (King wears a 3-point pearl crown). */
private fun DrawScope.drawCrossFreeChessPiece(piece: ChessPiece) {
    val s = size.minDimension
    val cx = size.width / 2f
    val cy = size.height / 2f
    val fill = if (piece.white) Color(0xFFFFFCF4) else Color(0xFF23373B)
    val edge = if (piece.white) Color(0xFF1A3A3A) else Color(0xFFE9C46A)
    val stroke = Stroke(width = s * 0.06f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val r = s * 0.42f

    // Base pedestal shared by all pieces
    val base = Path().apply {
        moveTo(cx - r * 0.78f, cy + r * 0.85f)
        lineTo(cx + r * 0.78f, cy + r * 0.85f)
        lineTo(cx + r * 0.62f, cy + r * 0.56f)
        lineTo(cx - r * 0.62f, cy + r * 0.56f)
        close()
    }
    when (piece.kind) {
        ChessPieceKind.KING -> {
            // Royal 3-point crown topped with round pearls — strictly NO cross!
            val body = Path().apply {
                moveTo(cx - r * 0.54f, cy + r * 0.56f)
                lineTo(cx - r * 0.70f, cy - r * 0.25f)
                lineTo(cx - r * 0.28f, cy + r * 0.02f)
                lineTo(cx, cy - r * 0.48f)
                lineTo(cx + r * 0.28f, cy + r * 0.02f)
                lineTo(cx + r * 0.70f, cy - r * 0.25f)
                lineTo(cx + r * 0.54f, cy + r * 0.56f)
                close()
            }
            drawPath(body, fill); drawPath(body, edge, style = stroke)
            drawPath(base, fill); drawPath(base, edge, style = stroke)
            val jewel = Color(0xFFE9B44C)
            drawCircle(jewel, r * 0.16f, Offset(cx - r * 0.70f, cy - r * 0.34f))
            drawCircle(jewel, r * 0.20f, Offset(cx, cy - r * 0.60f))
            drawCircle(jewel, r * 0.16f, Offset(cx + r * 0.70f, cy - r * 0.34f))
        }
        ChessPieceKind.QUEEN -> {
            val body = Path().apply {
                moveTo(cx - r * 0.56f, cy + r * 0.56f)
                lineTo(cx - r * 0.76f, cy - r * 0.34f)
                lineTo(cx - r * 0.38f, cy + r * 0.04f)
                lineTo(cx - r * 0.20f, cy - r * 0.44f)
                lineTo(cx, cy + r * 0.02f)
                lineTo(cx + r * 0.20f, cy - r * 0.44f)
                lineTo(cx + r * 0.38f, cy + r * 0.04f)
                lineTo(cx + r * 0.76f, cy - r * 0.34f)
                lineTo(cx + r * 0.56f, cy + r * 0.56f)
                close()
            }
            drawPath(body, fill); drawPath(body, edge, style = stroke)
            drawPath(base, fill); drawPath(base, edge, style = stroke)
            for (px in listOf(-0.76f, -0.20f, 0.20f, 0.76f)) {
                drawCircle(edge, r * 0.10f, Offset(cx + r * px, cy - r * 0.48f))
            }
        }
        ChessPieceKind.ROOK -> {
            val body = Path().apply {
                moveTo(cx - r * 0.56f, cy + r * 0.56f)
                lineTo(cx - r * 0.56f, cy - r * 0.56f)
                lineTo(cx - r * 0.28f, cy - r * 0.56f)
                lineTo(cx - r * 0.28f, cy - r * 0.34f)
                lineTo(cx - r * 0.12f, cy - r * 0.34f)
                lineTo(cx - r * 0.12f, cy - r * 0.56f)
                lineTo(cx + r * 0.12f, cy - r * 0.56f)
                lineTo(cx + r * 0.12f, cy - r * 0.34f)
                lineTo(cx + r * 0.28f, cy - r * 0.34f)
                lineTo(cx + r * 0.28f, cy - r * 0.56f)
                lineTo(cx + r * 0.56f, cy - r * 0.56f)
                lineTo(cx + r * 0.56f, cy + r * 0.56f)
                close()
            }
            drawPath(body, fill); drawPath(body, edge, style = stroke)
            drawPath(base, fill); drawPath(base, edge, style = stroke)
        }
        ChessPieceKind.BISHOP -> {
            val body = Path().apply {
                moveTo(cx, cy - r * 0.62f)
                cubicTo(cx + r * 0.56f, cy - r * 0.20f, cx + r * 0.52f, cy + r * 0.32f, cx + r * 0.42f, cy + r * 0.56f)
                lineTo(cx - r * 0.42f, cy + r * 0.56f)
                cubicTo(cx - r * 0.52f, cy + r * 0.32f, cx - r * 0.56f, cy - r * 0.20f, cx, cy - r * 0.62f)
                close()
            }
            drawPath(body, fill); drawPath(body, edge, style = stroke)
            drawCircle(fill, r * 0.15f, Offset(cx, cy - r * 0.74f))
            drawCircle(edge, r * 0.15f, Offset(cx, cy - r * 0.74f), style = stroke)
            drawLine(edge, Offset(cx - r * 0.16f, cy - r * 0.10f), Offset(cx + r * 0.22f, cy + r * 0.18f), strokeWidth = s * 0.055f, cap = StrokeCap.Round)
            drawPath(base, fill); drawPath(base, edge, style = stroke)
        }
        ChessPieceKind.KNIGHT -> {
            val horse = Path().apply {
                moveTo(cx - r * 0.46f, cy + r * 0.56f)
                lineTo(cx - r * 0.32f, cy + r * 0.04f)
                lineTo(cx - r * 0.66f, cy - r * 0.10f)
                lineTo(cx - r * 0.24f, cy - r * 0.62f)
                lineTo(cx + r * 0.08f, cy - r * 0.72f)
                lineTo(cx + r * 0.48f, cy - r * 0.34f)
                lineTo(cx + r * 0.54f, cy + r * 0.56f)
                close()
            }
            drawPath(horse, fill); drawPath(horse, edge, style = stroke)
            drawCircle(edge, r * 0.08f, Offset(cx - r * 0.16f, cy - r * 0.34f))
            drawPath(base, fill); drawPath(base, edge, style = stroke)
        }
        ChessPieceKind.PAWN -> {
            val stem = Path().apply {
                moveTo(cx - r * 0.42f, cy + r * 0.56f)
                lineTo(cx - r * 0.18f, cy - r * 0.08f)
                lineTo(cx + r * 0.18f, cy - r * 0.08f)
                lineTo(cx + r * 0.42f, cy + r * 0.56f)
                close()
            }
            drawPath(stem, fill); drawPath(stem, edge, style = stroke)
            drawCircle(fill, r * 0.32f, Offset(cx, cy - r * 0.34f))
            drawCircle(edge, r * 0.32f, Offset(cx, cy - r * 0.34f), style = stroke)
            drawPath(base, fill); drawPath(base, edge, style = stroke)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2. CHECKERS ROUND (דמקה)
// ─────────────────────────────────────────────────────────────────────────────

internal fun checkersRounds(level: Difficulty, random: Random): List<CheckersRound> =
    dealCheckersPuzzles(level, random).map { CheckersRound(it) }

internal class CheckersRound(val puzzle: CheckersPuzzle) : Challenge {
    override val question = Reading("ב|צ|עו את ה|ה|כ|אה ב|דמ|קה", "ba|tse|ʔˈu ʔˈet ha|ha|ka|ʔˈa be|dˈam|ka")
    override val source = puzzle.clue
    override val varietyKey get() = "${puzzle.initial.first().at}:${puzzle.initial.size}"
    override val hint = TimedHint(4200)
    override val minimumHeight = 490.dp

    private var pieces by mutableStateOf(puzzle.initial)
    private var selected by mutableStateOf<Square?>(puzzle.initial.first { it.white }.at)
    private var wrongSq by mutableStateOf<Square?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun currentPieces(): List<CheckerPiece> = pieces

    internal fun tapSquare(sq: Square): Boolean? {
        val current = selected
        val clickedWhite = pieces.firstOrNull { it.at == sq && it.white }
        if (clickedWhite != null) {
            selected = sq
            return null
        }
        if (current == null) return null
        val captures = checkerCapturesFrom(pieces, current)
        val match = captures.firstOrNull { it.first == sq }
        if (match == null) {
            wrongSq = sq
            attempt++
            return false
        }
        hint.dismiss()
        val mover = pieces.first { it.at == current }
        val crowned = mover.king || sq.row == 0
        val updated = pieces
            .filterNot { it.at == current || it.at == match.second } +
            mover.copy(at = sq, king = crowned)
        pieces = updated
        selected = sq
        wrongSq = null
        return if (updated.none { !it.white }) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        LaunchedEffect(attempt) {
            if (wrongSq != null) {
                delay(850)
                wrongSq = null
            }
        }
        val targets = remember(pieces, selected, solved) {
            if (!solved && selected != null) checkerCapturesFrom(pieces, selected!!).map { it.first }.toSet()
            else emptySet()
        }
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                if (solved) "הכאה מושלמת!" else puzzle.clue,
                color = Teal,
                fontFamily = Body,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                textAlign = TextAlign.Center,
            )
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val side = minOf(maxWidth, maxHeight, 440.dp)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(
                        Modifier.size(side).border(2.dp, Color(0xFF6B3D24), RoundedCornerShape(8.dp))
                            .testTag("checkers-board"),
                    ) {
                        for (r in 0..7) {
                            Row(Modifier.weight(1f).fillMaxWidth()) {
                                for (c in 0..7) {
                                    val sq = Square(c, r)
                                    val dark = (c + r) % 2 == 1
                                    val isSel = !solved && selected == sq
                                    val isHint = hint.visible && !solved && sq in targets
                                    val bg = when {
                                        wrongSq == sq -> Color(0xFFFFB5A7)
                                        isSel || isHint -> Color(0xFFFFE599)
                                        dark -> Color(0xFF9C5E3C)
                                        else -> Color(0xFFFFF5E4)
                                    }
                                    val piece = pieces.firstOrNull { it.at == sq }
                                    Box(
                                        Modifier.weight(1f).fillMaxHeight()
                                            .background(bg)
                                            .clickable(enabled = !solved) { tapSquare(sq)?.let(answer) }
                                            .testTag("checkers-$c-$r"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Canvas(Modifier.fillMaxSize().padding(4.dp)) {
                                            if (sq in targets && !solved) {
                                                drawCircle(Color(0x99FFD166), size.minDimension * 0.24f, center)
                                            }
                                            if (piece != null) {
                                                val rad = size.minDimension * 0.40f
                                                val base = if (piece.white) Teal else Color(0xFFD95D39)
                                                val rim = if (piece.white) Ink else Color(0xFF7A281A)
                                                drawCircle(rim, rad, center)
                                                drawCircle(base, rad * 0.85f, center)
                                                if (piece.king) {
                                                    val cr = rad * 0.55f
                                                    val crown = Path().apply {
                                                        moveTo(center.x - cr, center.y + cr * 0.5f)
                                                        lineTo(center.x - cr, center.y - cr * 0.4f)
                                                        lineTo(center.x - cr * 0.4f, center.y)
                                                        lineTo(center.x, center.y - cr * 0.65f)
                                                        lineTo(center.x + cr * 0.4f, center.y)
                                                        lineTo(center.x + cr, center.y - cr * 0.4f)
                                                        lineTo(center.x + cr, center.y + cr * 0.5f)
                                                        close()
                                                    }
                                                    drawPath(crown, Color(0xFFFFD166))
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
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 3. PEG SOLITAIRE ROUND (מחשבת)
// ─────────────────────────────────────────────────────────────────────────────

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

// ─────────────────────────────────────────────────────────────────────────────
// 4. SUDOKU ROUND (סודוקו)
// ─────────────────────────────────────────────────────────────────────────────

internal fun sudokuRounds(level: Difficulty, random: Random): List<SudokuRound> =
    List(2) { SudokuRound(generateSudoku(level, random)) }

internal class SudokuRound(val puzzle: SudokuPuzzle) : Challenge {
    override val question = Reading("הש|לי|מו את ה|סו|דו|קו בלי ח|ז|רות", "haʃ|lˈi|mu ʔˈet ha|su|dˈo|ku blˈi χa|za|ʁˈot")
    override val source = "בכל שורה, טור וריבוע פנימי כל ספרה מופיעה פעם אחת בלבד"
    override val varietyKey get() = "${puzzle.size}:${puzzle.givens.joinToString(",")}"
    override val hint = TimedHint(4200)
    override val minimumHeight = 520.dp

    private var entries by mutableStateOf(puzzle.givens.toList())
    private var selected by mutableIntStateOf(puzzle.givens.indexOfFirst { it == 0 }.coerceAtLeast(0))
    private var wrongDigit by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun activeCell(): Int = selected
    internal fun currentValues(): List<Int> = entries

    internal fun pickDigit(digit: Int): Boolean? {
        if (selected !in entries.indices || entries[selected] != 0) return null
        hint.dismiss()
        if (puzzle.solution[selected] != digit) {
            wrongDigit = digit
            attempt++
            return false
        }
        val next = entries.toMutableList().also { it[selected] = digit }
        entries = next
        wrongDigit = null
        val nextBlank = next.indexOfFirst { it == 0 }
        if (nextBlank == -1) return true
        selected = nextBlank
        return null
    }

    override fun onNumber(index: Int): Boolean? {
        val digit = index + 1
        if (digit !in 1..puzzle.size) return null
        return pickDigit(digit)
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        LaunchedEffect(attempt) {
            if (wrongDigit != null) {
                delay(850)
                wrongDigit = null
            }
        }
        val n = puzzle.size
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val side = minOf(maxWidth, maxHeight, 400.dp)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(Modifier.size(side).testTag("sudoku-board")) {
                        Column(Modifier.fillMaxSize().border(2.5.dp, Ink)) {
                            for (r in 0 until n) {
                                Row(Modifier.weight(1f).fillMaxWidth()) {
                                    for (c in 0 until n) {
                                        val idx = r * n + c
                                        val given = puzzle.givens[idx] != 0
                                        val value = if (solved) puzzle.solution[idx] else entries[idx]
                                        val isSel = !solved && idx == selected
                                        val isHint = hint.visible && !solved && idx == selected
                                        val bg = when {
                                            isHint -> Color(0xFFFFE599)
                                            isSel -> Color(0xFFFFF2C6)
                                            given -> Color(0xFFEDF4F7)
                                            value != 0 -> Color(0xFFCCF1DF)
                                            else -> Color.White
                                        }
                                        Box(
                                            Modifier.weight(1f).fillMaxHeight()
                                                .background(bg)
                                                .border(0.5.dp, Color(0xFFB5C7D3))
                                                .clickable(enabled = !solved && !given && entries[idx] == 0) { selected = idx }
                                                .testTag("sudoku-$c-$r"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (value != 0) {
                                                Text(
                                                    value.toString(),
                                                    color = if (given) Ink else Teal,
                                                    fontFamily = Body,
                                                    fontWeight = if (given) FontWeight.ExtraBold else FontWeight.Bold,
                                                    fontSize = if (n <= 4) 28.sp else if (n <= 6) 22.sp else 18.sp,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        // Bold sub-box dividers overlay
                        Canvas(Modifier.fillMaxSize()) {
                            val cw = size.width / n
                            val ch = size.height / n
                            for (c in puzzle.boxCols until n step puzzle.boxCols) {
                                drawLine(Ink, Offset(c * cw, 0f), Offset(c * cw, size.height), strokeWidth = 4f)
                            }
                            for (r in puzzle.boxRows until n step puzzle.boxRows) {
                                drawLine(Ink, Offset(0f, r * ch), Offset(size.width, r * ch), strokeWidth = 4f)
                            }
                        }
                    }
                }
            }
            if (hint.visible && !solved && selected in puzzle.solution.indices) {
                Text(
                    "רמז: נסו את הספרה ${puzzle.solution[selected]} במשבצת המסומנת",
                    color = Color(0xFF9C6615),
                    fontFamily = Body,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (n >= 9) 4.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (d in 1..n) {
                        val isWrong = wrongDigit == d
                        Pressable(
                            Modifier.size(width = if (n >= 9) 38.dp else 52.dp, height = 48.dp),
                            if (isWrong) Color(0xFFFFD7CD) else Color.White,
                            if (isWrong) Color(0xFFB52F1E) else Teal,
                            enabled = !solved,
                            tag = "sudoku-key-$d",
                            onClick = { pickDigit(d)?.let(answer) },
                        ) {
                            Text(
                                d.toString(),
                                Modifier.fillMaxSize().wrapContentHeight(),
                                color = Ink,
                                fontFamily = Body,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (n >= 9) 18.sp else 22.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawBoardStar(center: Offset, radius: Float, color: Color) {
    val p = Path().apply {
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) radius else radius * 0.45f
            val a = -PI / 2 + i * PI / 5
            val x = center.x + (r * cos(a)).toFloat()
            val y = center.y + (r * sin(a)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(p, color)
}
