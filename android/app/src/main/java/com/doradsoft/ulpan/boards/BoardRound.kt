package com.doradsoft.ulpan.boards

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.puzzles.Command
import com.doradsoft.ulpan.puzzles.back
import com.doradsoft.ulpan.puzzles.restart
import com.doradsoft.ulpan.puzzles.rtl
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.weather.rememberPictures
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val playChess = Reading("מ|ש|ח|קים שח|מט נ|גד ה|מח|שב!", "me|sa|χa|kˈim ʃaχ|mˈat nˈe|ɡed ha|maχ|ʃˈev")
private val playCheckers = Reading("מ|ש|ח|קים דמ|קה נ|גד ה|מח|שב!", "me|sa|χa|kˈim dˈam|ka nˈe|ɡed ha|maχ|ʃˈev")
private val gatherStars = Reading("אוס|פים את כל ה|כו|כ|בים!", "ʔos|fˈim ʔˈet kˈol ha|ko|χa|vˈim")
private val racePawns = Reading("מ|בי|אים רג|לי ל|שו|רה ה|א|ח|רו|נה!", "me|vi|ʔˈim ʁaɡ|lˈi la|ʃu|ʁˈa ha|ʔa|χa|ʁo|nˈa")
private val mateInOne = Reading("מט ב|מ|ה|לך א|חד!", "mˈat be|ma|ha|lˈaχ ʔe|χˈad")
private val mateInTwo = Reading("מט ב|שני מ|ה|ל|כים!", "mˈat bi|ʃnˈej ma|ha|la|χˈim")
private val eatAll = Reading("אוכ|לים את כו|לם ב|תור א|חד!", "ʔoχ|lˈim ʔˈet ku|lˈam be|tˈoʁ ʔe|χˈad")
private val allStars = Reading("כל ה|כו|כ|בים ש|ל|כם!", "kˈol ha|ko|χa|vˈim ʃe|la|χˈem")
private val youWon = Reading("ני|צח|תם!", "ni|tsaχ|tˈem")
private val nobodyWon = Reading("תי|קו!", "tˈej|ku")
private val mate = Reading("מט!", "mˈat")
private val ateAll = Reading("א|כל|תם את כו|לם!", "ʔa|χal|tˈem ʔˈet ku|lˈam")
private val computerWon = Reading("ה|מח|שב ני|צ|ח", "ha|maχ|ʃˈev ni|tsˈe|aχ")
private val notYet = Reading("עוד לא!", "ʔˈod lˈo")
private val checked = Reading("שח!", "ʃˈaχ")
private val checkersMan = Reading("ה|רג|לי: צ|עד א|חד ב|א|לכ|סון ק|די|מה", "ha|ʁaɡ|lˈi tsˈa|ʔad ʔe|χˈad ba|ʔa|laχ|sˈon ka|dˈi|ma")
private val checkersQueen = Reading("ה|מל|כה: ב|א|לכ|סון, כ|מה ש|רו|צים", "ha|mal|kˈa ba|ʔa|laχ|sˈon kˈa|ma ʃe|ʁo|tsˈim")

/** STARS are gathered by one piece. A FEAST is a turn that takes everyone. MATE has to come in [Aim] turns. */
internal enum class Aim(val turns: Int = 0) { STARS, FEAST, MATE_IN_ONE(1), MATE_IN_TWO(2), RACE, GAME }

/** How far the computer sees, and how often it plays without looking, out of a hundred. */
internal class Rival(val depth: Int, val careless: Int)

/** After every move: the board, how it came, and what is still to be done. */
private class Moment(val position: Position, val last: Move?, val stars: Set<Int>, val turns: Int)

/** A game on a board, against the computer or alone. Whatever is legal can be played, and every move can be taken back. */
internal class BoardRound(val aim: Aim, start: Position, stars: Set<Int> = emptySet(), private val rival: Rival = Rival(2, 0), private val random: Random = Random(1)) : Challenge {
    private val chess = start is Chess
    override val question = when (aim) {
        Aim.STARS -> gatherStars
        Aim.FEAST -> eatAll
        Aim.MATE_IN_ONE -> mateInOne
        Aim.MATE_IN_TWO -> mateInTwo
        Aim.RACE -> racePawns
        Aim.GAME -> if (chess) playChess else playCheckers
    }
    override val source = when (aim) {
        Aim.STARS -> "לוחצים על הכלי, ורואים לאן הוא יכול ללכת"
        Aim.FEAST -> "מדלגים מעל כלי אל משבצת פנויה, וממשיכים באותו כלי"
        Aim.MATE_IN_ONE -> "המלך מותקף, ואין לו לאן לברוח"
        Aim.MATE_IN_TWO -> "מהלך, תשובה של המחשב, ומט"
        Aim.RACE -> "הרגלי הולך ישר, ואוכל באלכסון"
        Aim.GAME -> if (chess) "לחיצה ארוכה על כלי מספרת איך הוא זז" else "כשאפשר לאכול חייבים לאכול, והמלכה רצה לאורך כל האלכסון"
    }
    override val autoReadings get() = emptyList<Reading>()
    override val readings = if (chess) Man.entries.map { it.reading } + checked + notYet else listOf(checkersMan, checkersQueen, notYet)
    override val completionReading get() = when {
        now.verdict == 0 -> nobodyWon
        aim == Aim.STARS -> allStars
        aim == Aim.FEAST -> ateAll
        aim == Aim.MATE_IN_ONE || aim == Aim.MATE_IN_TWO -> mate
        else -> youWon
    }
    override val missReading get() = if (against) computerWon else notYet
    override val varietyKey = "$aim${start.cells.joinToString("")}$stars"
    override val hint = TimedHint(9000)
    override val minimumHeight = 560.dp

    /** Counts moves, except one that lost. */
    override var progressValue by mutableIntStateOf(0)
        private set
    private var moments by mutableStateOf(listOf(Moment(start, null, stars, 0)))
    internal val now get() = moments.last().position
    internal val stars get() = moments.last().stars
    private val last get() = moments.last().last
    private val against get() = aim == Aim.RACE || aim == Aim.GAME
    internal val made get() = moments.size - 1

    /** The computer won, or the turns are over. The moves can still be taken back. */
    internal val lost get() = now.verdict == -1 || !against && aim != Aim.STARS && !won && (if (aim == Aim.FEAST) !now.player else moments.last().turns >= aim.turns || now.verdict == 0)
    private val won get() = when (aim) {
        Aim.STARS -> stars.isEmpty()
        Aim.FEAST -> now.cells.none { it < 0 }
        else -> now.verdict == 1
    }

    /** The same board came for the third time. */
    private val again get() = aim == Aim.GAME && moments.count { it.position.player == now.player && it.position.cells.contentEquals(now.cells) } >= 3

    /** Makes a move of either side: true when the round is over, and false when it is lost. */
    internal fun make(move: Move): Boolean? {
        hint.dismiss()
        val before = moments.last()
        val mine = before.position.player
        var after = before.position.after(move)
        // Whoever gathers stars is alone, and is always next.
        if (aim == Aim.STARS) after = Chess(after.cells)
        moments = moments + Moment(after, move, before.stars - move.to, before.turns + if (mine && !after.player) 1 else 0)
        val result = if (won || (after.verdict == 0 || again) && against) true else if (lost) false else null
        if (result != false) progressValue++
        return result
    }

    /** Takes back everything since the last turn of the player began. */
    internal fun undo(all: Boolean) {
        hint.dismiss()
        moments = if (all) moments.take(1) else moments.dropLast(1).dropLastWhile { !it.position.player }.ifEmpty { moments.take(1) }
    }

    /** The move that the computer makes now. */
    internal fun reply(late: () -> Boolean = { false }): Move? = if (random.nextInt(100) < rival.careless) now.moves.randomOrNull(random) else think(now, if (against) rival.depth else 3, random, late)

    /** A good move for the player. */
    internal fun advice(late: () -> Boolean = { false }): Move? = when (aim) {
        Aim.STARS -> toStar()
        Aim.FEAST -> Checkers.feasting(now as Checkers)
        Aim.MATE_IN_ONE, Aim.MATE_IN_TWO -> mating(now, aim.turns - moments.last().turns)
        else -> think(now, 3, Random(1), late)
    }

    /** The first step of the shortest way to a star. */
    private fun toStar(): Move? {
        val seen = hashSetOf(now.cells.indexOfFirst { it != 0 })
        var edge = now.moves.map { it to Chess(now.after(it).cells) }
        while (edge.isNotEmpty()) {
            edge.firstOrNull { (_, board) -> board.cells.indexOfFirst { it != 0 } in stars }?.let { return it.first }
            edge = edge.filter { (_, board) -> seen.add(board.cells.indexOfFirst { it != 0 }) }.flatMap { (first, board) -> board.moves.map { first to Chess(board.after(it).cells) } }
        }
        return null
    }

    internal fun name(square: Int): Reading? = now.cells[square].let { piece ->
        if (piece == 0) null else if (chess) Man.entries[abs(piece) - 1].reading else if (abs(piece) == 2) checkersQueen else checkersMan
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val clock = rememberSceneClock()
        val pictures = rememberPictures(if (chess) listOf("white", "black").flatMap { color -> Man.entries.map { "chess_${color}_${it.picture}" } } else emptyList())
        var chosen by remember { mutableStateOf<Int?>(null) }
        var finger by remember { mutableStateOf<Offset?>(null) }
        var crowning by remember { mutableStateOf(emptyList<Move>()) }
        var advised by remember { mutableStateOf<Move?>(null) }
        val slide = remember { Animatable(0f) }
        val say by rememberUpdatedState(answer)
        val side = now.side
        val mine = !solved && !lost && now.player
        val from = chosen?.takeIf { mine && now.cells[it] > 0 }
        val steps = now.moves.filter { it.from == from }

        fun act(move: Move) {
            chosen = null
            crowning = emptyList()
            val result = make(move)
            if (result == null && now.player) chosen = if (aim == Aim.STARS || aim == Aim.FEAST) move.to else null
            result?.let { say(it) }
        }

        /** Goes to a square with the chosen piece, or chooses the piece that stands there. */
        fun touch(square: Int) {
            if (!mine || crowning.isNotEmpty()) return
            // Read again, because the piece may have been chosen since the last frame.
            val piece = chosen
            val here = now.moves.filter { it.from == piece && it.to == square }
            if (here.size == 1) act(here[0]) else if (here.isNotEmpty()) crowning = here else {
                chosen = square.takeIf { now.cells[it] > 0 && it != piece }
                hint.dismiss()
            }
        }
        // The gestures outlive a move, so they ask for the newest one.
        val go by rememberUpdatedState { square: Int -> touch(square) }
        LaunchedEffect(moments.size) {
            if (last != null) {
                slide.snapTo(1f)
                slide.animateTo(0f, tween(280))
            }
        }
        LaunchedEffect(moments, solved) {
            if (solved || lost || now.player) return@LaunchedEffect
            delay(500)
            val until = System.nanoTime() + 1_300_000_000L
            val move = withContext(Dispatchers.Default) { reply { System.nanoTime() > until } } ?: return@LaunchedEffect
            val result = make(move)
            if (result != null) say(result) else if ((now as? Chess)?.check != null) reader.preview(checked)
        }
        // A puzzle that failed begins again. A game that was lost waits for the player, who can go back.
        LaunchedEffect(lost) {
            if (lost && !against) {
                delay(1700)
                undo(true)
            }
        }
        LaunchedEffect(hint.visible, moments) {
            advised = null
            if (hint.visible && mine) {
                val until = System.nanoTime() + 1_300_000_000L
                advised = withContext(Dispatchers.Default) { advice { System.nanoTime() > until } }
            }
        }
        LaunchedEffect(Unit) { if (aim == Aim.STARS) chosen = now.cells.indexOfFirst { it > 0 } }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                Row(Modifier.height(38.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    val check = (now as? Chess)?.check != null
                    val text = when {
                        solved -> ""
                        aim == Aim.STARS -> "עוד ${stars.size}"
                        lost && against -> "אפשר לחזור צעד אחורה"
                        !now.player && !lost -> "המחשב חושב"
                        check -> "שח! מצילים את המלך"
                        !chess && now.moves.any { it.taken >= 0 } -> "חייבים לאכול"
                        else -> "התור שלכם"
                    }
                    if (text.isNotEmpty()) Line(rtl(text), 18.sp, Modifier.background(if (check) Color(0xFFFFD0C4) else Color(0xFFE3F1FB), RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 5.dp).testTag("turn"), lines = 1)
                    // What the player took.
                    if (aim == Aim.GAME) Row(horizontalArrangement = Arrangement.spacedBy((-9).dp)) {
                        val first = moments.first().position.cells
                        for (kind in 1..if (chess) 5 else 1) repeat(first.count { it == -kind } - now.cells.count { it == -kind || !chess && it < 0 && it != -kind }) {
                            if (chess) Image(pictures.getValue("chess_black_${Man.entries[kind - 1].picture}"), null, Modifier.size(24.dp)) else Canvas(Modifier.size(24.dp)) { disc(center, size.width, -1) }
                        }
                    }
                }
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), Alignment.Center) {
                    val wide = minOf(maxWidth, maxHeight, 620.dp)
                    Box(Modifier.size(wide).clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(Color(0xFF8A5A36), Color(0xFF5E3A20)))).padding(wide * 0.025f)) {
                        Canvas(
                            Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp)).pointerInput(mine) {
                                fun square(at: Offset) = (at.y / size.height * side).toInt().coerceIn(0, side - 1) * side + (at.x / size.width * side).toInt().coerceIn(0, side - 1)
                                detectTapGestures(onLongPress = { at -> name(square(at))?.let(reader::preview) }) { go(square(it)) }
                            }.pointerInput(mine, 1) {
                                fun square(at: Offset) = (at.y / size.height * side).toInt().coerceIn(0, side - 1) * side + (at.x / size.width * side).toInt().coerceIn(0, side - 1)
                                if (mine) detectDragGestures(
                                    onDragStart = { start ->
                                        if (now.cells[square(start)] > 0) {
                                            chosen = square(start)
                                            finger = start
                                        }
                                    },
                                    onDragEnd = {
                                        finger?.let { at -> if (square(at) != chosen) go(square(at)) }
                                        finger = null
                                    },
                                    onDragCancel = { finger = null },
                                ) { change, drag ->
                                    change.consume()
                                    finger = finger?.plus(drag)
                                }
                            }.semantics { contentDescription = question.text }.testTag("board"),
                        ) {
                            val cell = size.width / side
                            val time = clock.floatValue
                            fun middle(square: Int) = Offset((square % side + 0.5f) * cell, (square / side + 0.5f) * cell)
                            fun tint(square: Int, color: Color) = drawRect(color, middle(square) - Offset(cell / 2, cell / 2), Size(cell, cell))
                            for (square in 0 until side * side) tint(square, if ((square % side + square / side) % 2 == 0) Color(0xFFF1DDB9) else Color(0xFFB78560))
                            last?.let { move ->
                                tint(move.from, Color(0x66F7D34C))
                                tint(move.to, Color(0x88F7D34C))
                            }
                            (now as? Chess)?.check?.let { drawCircle(Brush.radialGradient(listOf(Color(0xFFE5332A), Color(0x00E5332A)), middle(it), cell * 0.62f), cell * 0.62f, middle(it)) }
                            from?.let { tint(it, Color(0x9957B8A5)) }
                            for (star in stars) star(middle(star), cell * (0.3f + 0.03f * sin(time * 3 + star)))
                            for (move in steps.distinctBy { it.to }) if (move.taken >= 0) drawCircle(Color(0xB02E8B7B), cell * 0.44f, middle(move.to), style = Stroke(cell * 0.08f)) else drawCircle(Color(0xB02E8B7B), cell * 0.15f, middle(move.to))
                            // Whoever can take must take, so those pieces are marked.
                            if (!chess && mine && from == null) for (square in now.moves.filter { it.taken >= 0 }.map { it.from }.distinct()) drawCircle(Color(0xFF57B8A5), cell * 0.47f, middle(square), style = Stroke(cell * 0.06f))
                            advised?.let { move -> for (square in listOf(move.from, move.to)) drawRect(Color(0xFFFFC23C).copy(alpha = 0.75f + 0.25f * sin(time * 6)), middle(square) - Offset(cell * 0.46f, cell * 0.46f), Size(cell * 0.92f, cell * 0.92f), style = Stroke(cell * 0.08f)) }
                            fun piece(kind: Int, at: Offset, large: Float) = if (chess) {
                                val wideness = cell * 0.96f * large
                                drawOval(Color(0x44000000), at + Offset(-wideness * 0.3f, wideness * 0.34f), Size(wideness * 0.6f, wideness * 0.14f))
                                drawImage(pictures.getValue("chess_${if (kind > 0) "white" else "black"}_${Man.entries[abs(kind) - 1].picture}"), dstOffset = IntOffset((at.x - wideness / 2).roundToInt(), (at.y - wideness / 2).roundToInt()), dstSize = IntSize(wideness.roundToInt(), wideness.roundToInt()))
                            } else disc(at, cell * 0.8f * large, kind)
                            val held = finger?.let { from }
                            for ((square, kind) in now.cells.withIndex()) if (kind != 0 && square != held) {
                                val move = last?.takeIf { it.to == square }
                                val hop = if (move != null && (now !is Chess || abs(kind) == Man.KNIGHT.number)) sin(slide.value * PI.toFloat()) * 0.18f else 0f
                                val dance = if (solved && kind > 0) abs(sin(time * 4 + square % side * 0.7f)) * cell * 0.1f else 0f
                                piece(kind, (if (move == null) middle(square) else middle(square) + (middle(move.from) - middle(square)) * slide.value) - Offset(0f, dance), 1 + hop)
                            }
                            if (held != null) finger?.let { piece(now.cells[held], it - Offset(0f, cell * 0.25f), 1.25f) }
                        }
                        if (crowning.isNotEmpty()) Row(Modifier.align(Alignment.Center).background(Color(0xF2FFFFFF), RoundedCornerShape(20.dp)).padding(8.dp), Arrangement.spacedBy(6.dp)) {
                            for (move in crowning) {
                                val man = Man.entries[move.becomes - 1]
                                Image(pictures.getValue("chess_white_${man.picture}"), man.reading.text, Modifier.size(wide * 0.17f).background(Color(0xFFE3F1FB), RoundedCornerShape(14.dp)).answerClick(onPreview = { reader.preview(man.reading) }) { act(move) }.testTag("crown-${man.picture}"))
                            }
                        }
                    }
                }
                if (!solved) Row(Modifier.fillMaxWidth().widthIn(max = 620.dp).height(50.dp), Arrangement.spacedBy(8.dp)) {
                    val ready = made > 0 && (now.player || lost)
                    Command(back, Color(if (lost && against) 0xFFFFE08A else 0xFFE6E0F5), ready, Modifier.weight(1f).testTag("undo"), reader) { if (ready) undo(false) }
                    Command(restart, Color(0xFFE6E0F5), ready, Modifier.weight(1f).testTag("restart"), reader) { if (ready) undo(true) }
                }
            }
        }
    }

    private fun DrawScope.star(at: Offset, r: Float) {
        val path = Path().apply {
            for (i in 0..9) (at + Offset(sin(i * PI.toFloat() / 5), -cos(i * PI.toFloat() / 5)) * if (i % 2 == 0) r else r * 0.48f).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) }
            close()
        }
        drawPath(path, Color(0xFFFFC928))
        drawPath(path, Color(0xFFB97A12), style = Stroke(r * 0.12f))
    }

    /** A wooden man, or a queen with a crown. */
    private fun DrawScope.disc(at: Offset, wide: Float, kind: Int) {
        val r = wide / 2
        val color = if (kind > 0) Color(0xFFFFF4DC) else Color(0xFF7A2E3A)
        val edge = lerp(color, Color.Black, 0.35f)
        val high = if (abs(kind) == 2) r * 0.3f else r * 0.16f
        drawCircle(Color(0x44000000), r, at + Offset(0f, r * 0.22f))
        drawCircle(edge, r, at + Offset(0f, high * 0.5f))
        drawCircle(color, r, at - Offset(0f, high * 0.5f))
        for (ring in listOf(0.82f, 0.58f)) drawCircle(edge.copy(alpha = 0.45f), r * ring, at - Offset(0f, high * 0.5f), style = Stroke(r * 0.06f))
        if (abs(kind) == 2) drawPath(Path().apply {
            val y = at.y - high * 0.5f
            for ((i, point) in listOf(-0.46f to 0.34f, -0.52f to -0.24f, -0.22f to 0.04f, 0f to -0.4f, 0.22f to 0.04f, 0.52f to -0.24f, 0.46f to 0.34f).withIndex()) if (i == 0) moveTo(at.x + point.first * r, y + point.second * r) else lineTo(at.x + point.first * r, y + point.second * r)
            close()
        }, Color(0xFFF2B632))
    }
}

internal fun chessRounds(level: Difficulty, random: Random): List<BoardRound> {
    fun mates(boards: List<String>, aim: Aim) = boards.shuffled(random).take(2).map { text ->
        // A board and its mirror image are not the same for the player.
        BoardRound(aim, Chess.of(if (random.nextBoolean()) text.split("/").joinToString("/") { it.reversed() } else text))
    }
    return when (level) {
        Difficulty.BIG -> mates(matesInOne, Aim.MATE_IN_ONE) + BoardRound(Aim.GAME, Chess.of(CHESS_START, rights = 15), rival = Rival(1, 25), random = random)
        Difficulty.TEEN -> mates(matesInTwo, Aim.MATE_IN_TWO) + BoardRound(Aim.GAME, Chess.of(CHESS_START, rights = 15), rival = Rival(3, 0), random = random)
        else -> listOf(listOf(Man.ROOK, Man.BISHOP), listOf(Man.KNIGHT, Man.QUEEN)).map { men ->
            val man = men.random(random)
            val from = random.nextInt(64)
            val cells = IntArray(64).also { it[from] = man.number }
            val free = (0 until 64).filter { it != from && (man != Man.BISHOP || (it % 8 + it / 8 + from % 8 + from / 8) % 2 == 0) }
            BoardRound(Aim.STARS, Chess(cells), free.shuffled(random).take(4).toSet())
        } + BoardRound(Aim.RACE, Chess.of("8/pppppppp/8/8/8/8/PPPPPPPP/8", race = true), rival = Rival(1, 35), random = random)
    }
}

internal fun checkersRounds(level: Difficulty, random: Random): List<BoardRound> {
    fun feasts(vararg counts: Int) = counts.map { BoardRound(Aim.FEAST, Checkers.feast(it, random)) }
    return when (level) {
        Difficulty.BIG -> feasts(2, 3) + BoardRound(Aim.GAME, Checkers.start(8), rival = Rival(2, 15), random = random)
        Difficulty.TEEN -> feasts(4, 5) + BoardRound(Aim.GAME, Checkers.start(8), rival = Rival(8, 0), random = random)
        else -> feasts(1, 2) + BoardRound(Aim.GAME, Checkers.start(6), rival = Rival(1, 50), random = random)
    }
}
