package com.doradsoft.ulpan.boards

import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
internal fun TangramScreen(home: () -> Unit, level: Difficulty) {
    val assets = LocalContext.current.assets
    val tangrams = remember(assets) {
        assets.open("tangram.json").bufferedReader().use { Tangrams.parse(it.readText()) }
    }
    ChallengeRounds(Game.TANGRAM, home, level, tangrams::deal)
}

internal data class TanMove(val id: Int, val origin: IntOffset)
internal fun IntOffset.point() = Offset(x.toFloat(), y.toFloat())

internal class TangramRound(
    val kit: Tangrams, val target: TangramTarget, level: Difficulty, random: Random,
) : Challenge {
    val tray = target.example.indices.shuffled(random)
    private val initial = target.example.mapIndexed { id, pose ->
        val orientation = when {
            level == Difficulty.BIG -> pose.orientation
            id == PARALLELOGRAM -> ((pose.orientation xor 4) and 4) or random.nextInt(4)
            id == 0 -> (pose.orientation + random.nextInt(1, 4)) % 4
            else -> random.nextInt(4)
        }
        TanPose(null, orientation)
    }
    private val history = mutableStateListOf(initial)
    val poses get() = history.last()
    val canUndo get() = history.size > 1
    val count get() = poses.count { it.origin != null }
    var chosen by mutableStateOf<Int?>(null)
        private set
    var miss by mutableStateOf<TanMove?>(null)
        private set
    var attempts by mutableIntStateOf(0)
        private set
    override val question = Reading("הר|כי|בו את ה|צל|לית", "haʁ|kˈi|vu ʔˈet ha|tsal|lˈit")
    override val hint = TimedHint(5500)
    override val varietyKey = "${target.name}:$tray:$initial"
    override val progressValue get() = history.size
    override fun minimumHeightFor(width: Dp) = if (width >= 630.dp) 556.dp else 686.dp
    override val source get() = when {
        hint.visible -> "זו דרך אחת להרכיב את הצללית"
        chosen == null -> "גררו חלק לצללית או בחרו חלק ואז מקום"
        chosen?.let { poses[it].origin } != null -> "בחרו מקום חדש או געו שוב בחלק במגש כדי להחזירו"
        else -> "געו בצללית במקום שבו יהיה מרכז החלק"
    }

    fun form(id: Int) = kit.form(id, poses[id].orientation)

    fun pieceAt(point: Offset): Int? = poses.indices.firstOrNull { id ->
        val origin = poses[id].origin ?: return@firstOrNull false
        form(id).contains(point - origin.point())
    }

    fun select(id: Int) {
        miss = null
        if (chosen == id && poses[id].origin != null) takeBack(id)
        else chosen = if (chosen == id) null else id
    }

    override fun onNumber(index: Int): Boolean? {
        tray.getOrNull(index)?.let(::select)
        return null
    }

    private fun change(id: Int, pose: TanPose) {
        miss = null
        if (pose == poses[id]) return
        history.add(poses.toMutableList().also { it[id] = pose })
    }

    fun takeBack(id: Int) {
        change(id, poses[id].copy(origin = null))
        chosen = id
    }

    fun turn() {
        val id = chosen ?: return
        val k = poses[id].orientation
        change(id, TanPose(null, (k and 4) or ((k + 1) % 4)))
    }

    fun flip() {
        if (chosen != PARALLELOGRAM) return
        change(PARALLELOGRAM, TanPose(null, poses[PARALLELOGRAM].orientation xor 4))
    }

    fun undo() {
        if (canUndo) history.removeAt(history.lastIndex)
        chosen = null
        miss = null
    }

    fun reset() {
        history.subList(1, history.size).clear()
        chosen = null
        miss = null
        hint.dismiss()
    }

    fun snap(id: Int, at: Offset, handle: Offset = form(id).center): TanMove {
        val origin = at - handle
        return TanMove(id, IntOffset(origin.x.roundToInt(), origin.y.roundToInt()))
    }

    fun legal(move: TanMove): Boolean {
        val candidate = form(move.id).at(move.origin)
        if (!target.outline.regions.containsAll(candidate)) return false
        for ((id, pose) in poses.withIndex()) {
            val origin = pose.origin ?: continue
            if (id != move.id && form(id).at(origin).any { it in candidate }) return false
        }
        return true
    }

    fun place(move: TanMove): Boolean? {
        if (!legal(move)) {
            chosen = move.id
            miss = move
            attempts++
            return false
        }
        change(move.id, poses[move.id].copy(origin = move.origin))
        chosen = null
        hint.dismiss()
        return true.takeIf { count == poses.size && kit.covers(target, poses) }
    }

    fun clearMiss() { miss = null }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        TangramBoard(this, solved, answer)
    }
}
