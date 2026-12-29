package com.doradsoft.ulpan.prayer

import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

private val osehQuestion = Reading("איך נפ|ר|דים ב|סוף הת|פי|לה?", "ʔˈeχ nif|ʁa|dˈim be|sˈof hat|fi|lˈa")

/** The sides are always those of the boy who prays, never of the screen. */
internal enum class Side(val label: String, val reading: Reading) {
    LEFT("רגל שמאל", Reading("שמאל", "smˈol")), RIGHT("רגל ימין", Reading("י|מין", "ja|mˈin"));
    val other get() = if (this == LEFT) RIGHT else LEFT
}

/** The whole line, split between the bows as in שולחן ערוך and משנה ברורה קכ״ג. */
internal enum class Bow(val side: Side?, val label: String, val reading: Reading) {
    LEFT(Side.LEFT, "קידה לצד שמאל", Reading("עו|שה ש|לום במ|רו|מיו", "ʔo|sˈe ʃa|lˈom bim|ʁo|mˈav")),
    RIGHT(Side.RIGHT, "קידה לצד ימין", Reading("הוא י|ע|שה ש|לום ע|לי|נו", "hˈu ja|ʔa|sˈe ʃa|lˈom ʔa|lˈej|nu")),
    MIDDLE(null, "קידה לפנים", Reading("ו|על כל יש|ר|אל ו|אמ|רו א|מן", "ve|ʔˈal kol jis|ʁa|ʔˈel ve|ʔim|ʁˈu ʔa|mˈen"));
    companion object { fun to(side: Side?) = entries.first { it.side == side } }
}

internal enum class OsehPhase(val title: String) {
    BACK("שלוש פסיעות לאחור"), BOW("שלוש קידות"), WAIT("מחכים רגע במקום"), RETURN("שלוש פסיעות לפנים"), DONE("עושה שלום")
}

/** Where the boy is. The feet are measured in regular steps back. Keep in sync with osehShalom.ts and SwiftUI. */
internal data class OsehWalk(
    val phase: OsehPhase = OsehPhase.BACK, val count: Int = 0, val left: Float = 0f, val right: Float = 0f,
    val last: Side? = null, val mistakes: Int = 0,
) {
    fun foot(side: Side) = if (side == Side.LEFT) left else right

    /** Where a foot goes now, or null when it is not its turn. The שולחן ערוך starts with the left foot at once. */
    fun target(side: Side): Float? = when (phase) {
        OsehPhase.BACK -> steps[count].let { (next, to) -> if (next == side) to else if (count == 0) steps[1].second else null }
        OsehPhase.RETURN -> if (last == side) null else if (count == 0) 1f else 0f
        else -> null
    }

    /** What the guide lights. */
    val nextFoot get() = when (phase) {
        OsehPhase.BACK -> steps[count].first
        OsehPhase.RETURN -> last?.other ?: Side.RIGHT
        else -> null
    }
    val nextBow get() = if (phase == OsehPhase.BOW) Bow.entries[count] else null

    private fun again() = OsehWalk(mistakes = mistakes + 1)

    fun step(side: Side): OsehWalk {
        if (phase == OsehPhase.WAIT || phase == OsehPhase.DONE) return this
        val to = target(side) ?: return again()
        val done = count + if (phase == OsehPhase.BACK && count == 0 && side == Side.LEFT) 2 else 1
        val moved = copy(count = done, left = if (side == Side.LEFT) to else left, right = if (side == Side.RIGHT) to else right, last = side)
        return when {
            phase == OsehPhase.BACK && done == steps.size -> moved.copy(phase = OsehPhase.BOW, count = 0, last = null)
            phase == OsehPhase.RETURN && done == 3 -> moved.copy(phase = OsehPhase.DONE)
            else -> moved
        }
    }

    fun bow(to: Bow): OsehWalk = when {
        phase != OsehPhase.BOW -> this
        to != nextBow -> again()
        count + 1 == Bow.entries.size -> copy(phase = OsehPhase.WAIT, count = 0)
        else -> copy(count = count + 1)
    }

    fun waited() = if (phase == OsehPhase.WAIT) copy(phase = OsehPhase.RETURN) else this

    companion object {
        /** A tiny step of the right foot, and then left, right and left until the feet are side by side. */
        val steps = listOf(Side.RIGHT to 0.25f, Side.LEFT to 1f, Side.RIGHT to 2f, Side.LEFT to 2f)
        /** Long enough to hear and read the words of the last bow. */
        const val WAIT_MILLIS = 2800L
    }
}

internal enum class Guide { GLOW, PRINTS, NONE }

internal fun osehRounds(level: Difficulty, @Suppress("UNUSED_PARAMETER") random: Random): List<Challenge> =
    if (level < Difficulty.BIG) Guide.entries.map { OsehRound(false, it, names = true) }
    else listOf(OsehRound(false, Guide.PRINTS), OsehRound(false, Guide.NONE), OsehRound(true, Guide.NONE))

/** The end of the עמידה. [front] shows the boy from the front, so his left is at the right of the screen. */
internal class OsehRound(val front: Boolean, val guide: Guide, private val names: Boolean = false) : Challenge {
    var walk by mutableStateOf(OsehWalk())
        private set
    var said by mutableStateOf<Bow?>(null)
        private set
    override val question = osehQuestion
    override val source = "שולחן ערוך, אורח חיים קכ״ג"
    override val readings = Bow.entries.map { it.reading } + if (names) Side.entries.map { it.reading } else emptyList()
    override val varietyKey = "$front $guide"
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    /** Every right movement clears the message of an earlier mistake. */
    override var progressValue by mutableIntStateOf(0)
        private set

    /** The side of the boy at the left or at the right of the screen. */
    fun at(screen: Side) = if (front) screen.other else screen

    private fun move(next: OsehWalk, name: Reading?, reader: BoardReader<Reading>?): Boolean? {
        if (next === walk) return null
        val missed = next.mistakes > walk.mistakes
        walk = next
        hint.dismiss()
        if (missed) {
            said = null
            return false
        }
        progressValue++
        if (next.phase == OsehPhase.DONE) return true
        name?.let { reader?.preview(it) }
        return null
    }

    fun step(side: Side, reader: BoardReader<Reading>? = null) =
        move(walk.step(side), side.reading.takeIf { names && walk.phase == OsehPhase.BACK }, reader)

    fun bow(to: Bow, reader: BoardReader<Reading>? = null): Boolean? {
        if (walk.phase == OsehPhase.BOW) said = to
        return move(walk.bow(to), to.reading, reader)
    }

    fun waited() {
        said = null
        walk = walk.waited()
    }

    /** The keys follow the screen: left, right and forward. */
    override fun onNumber(index: Int, reader: BoardReader<Reading>): Boolean? {
        val side = Side.entries.getOrNull(index)?.let(::at)
        return if (walk.phase == OsehPhase.BOW) { if (index > 2) null else bow(Bow.to(side), reader) } else side?.let { step(it, reader) }
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        LaunchedEffect(walk.phase) {
            if (walk.phase == OsehPhase.WAIT) {
                delay(OsehWalk.WAIT_MILLIS)
                waited()
            }
        }
        OsehBoard(this, solved, { step(it, reader)?.let(answer) }) { bow(it, reader)?.let(answer) }
    }
}

private const val LEAN = 17f
private const val STEP = 110f
private val gold = Color(0xFFFFC23C)

/** The places on a stage of 900 by 1000, as in tools/oseh-art.mjs. */
private class OsehStage(val round: OsehRound) {
    val down = if (round.front) -1 else 1
    fun floor(back: Float) = (if (round.front) 870f else 650f) + down * back * STEP
    fun x(side: Side) = if (round.at(Side.LEFT) == side) 398f else 502f
    val forward get() = if (round.walk.phase == OsehPhase.RETURN) -1 else 1
}

@Composable
private fun OsehBoard(round: OsehRound, solved: Boolean, step: (Side) -> Unit, bow: (Bow) -> Unit) {
    val walk = round.walk
    val phase = walk.phase
    val stage = remember(round) { OsehStage(round) }
    val pictures = rememberPictures(listOf("hall", "rear", "front", "front_bow", "back", "back_bow", "shoe_front", "shoe_back", "print", "print_next").map { "oseh_$it" })
    var held by remember { mutableStateOf<Side?>(null) }
    var pull by remember { mutableFloatStateOf(0f) }
    var tilt by remember { mutableFloatStateOf(0f) }
    val left by animateFloatAsState(walk.left, tween(320), label = "left foot")
    val right by animateFloatAsState(walk.right, tween(320), label = "right foot")
    val leaning = if (phase == OsehPhase.BOW && walk.count > 0) (if (walk.count == 1) -LEAN else LEAN) * stage.down else 0f
    val lean by animateFloatAsState(leaning, tween(320), label = "bow")
    val shake = rememberShake(walk.mistakes)
    val glowing = !solved && (round.hint.visible || round.guide == Guide.GLOW || walk.mistakes > 1)
    val active by rememberUpdatedState(!solved)
    val stepNow by rememberUpdatedState(step)
    val bowNow by rememberUpdatedState(bow)

    Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(6.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        Box(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) { Line((if (solved) OsehPhase.DONE else phase).title, 21.sp, lines = 1) }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(Modifier.weight(1f, fill = false), Alignment.Center) {
                val wide = minOf(maxWidth, maxHeight * 0.9f, 640.dp)
                fun at(x: Float) = wide * (x / 900)
                Box(Modifier.size(wide, wide / 0.9f).graphicsLayer { translationX = sin(shake.value * 4 * PI.toFloat()) * 7.dp.toPx() * shake.value }
                    .clip(RoundedCornerShape(26.dp)).testTag("oseh-stage")
                    .teaches("step", !solved && phase == OsehPhase.BACK && walk.count == 0) { size ->
                        val u = size.width / 900
                        listOf(0f, 0.6f).map { Offset(stage.x(Side.RIGHT) * u, stage.floor(it) * u) }
                    }
                    .teaches("bow", !solved && phase == OsehPhase.BOW && walk.count == 0) { size ->
                        // Both ways and back, so that the hand does not tell the side.
                        val u = size.width / 900
                        listOf(0f, -120f, 120f, 0f).map { Offset((450 + it) * u, (stage.floor(2f) - 330) * u) }
                    }
                    .pointerInput(round) {
                        var lastFoot: Side? = null
                        var lastTime = 0L
                        fun walkOn(side: Side) {
                            val now = SystemClock.uptimeMillis()
                            // A trembling finger must not count as another step.
                            if (side == lastFoot && now - lastTime < 350) return
                            lastFoot = side
                            lastTime = now
                            stepNow(side)
                        }
                        awaitEachGesture {
                            val touch = awaitFirstDown()
                            if (!active) return@awaitEachGesture
                            val u = 900f / size.width
                            val from = touch.position * u
                            val foot = Side.entries.firstOrNull { side ->
                                abs(from.x - stage.x(side) - if (stage.x(side) < 450) -16 else 16) < 68 && abs(from.y - stage.floor(round.walk.foot(side)) + 20) < 80
                            }
                            if (foot == null && round.walk.phase != OsehPhase.BOW) return@awaitEachGesture
                            var way = Offset.Zero
                            var moved = false
                            var lifted = false
                            held = foot
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == touch.id } ?: break
                                if (change.isConsumed) break
                                way = change.position * u - from
                                if (way.getDistance() > 14) moved = true
                                if (moved) {
                                    if (change.positionChange() != Offset.Zero) change.consume()
                                    if (foot != null) {
                                        val reach = abs((round.walk.target(foot) ?: (round.walk.foot(foot) + stage.forward)) - round.walk.foot(foot))
                                        pull = (way.y * stage.down * stage.forward / STEP).coerceIn(0f, reach)
                                    } else tilt = if (abs(way.x) > abs(way.y)) (way.x / 6).coerceIn(-LEAN, LEAN) else 0f
                                }
                                if (!change.pressed) {
                                    lifted = true
                                    break
                                }
                            }
                            held = null
                            pull = 0f
                            tilt = 0f
                            if (!lifted || !active) return@awaitEachGesture
                            val screen = when {
                                !moved -> if (from.x < 324) Side.LEFT else if (from.x > 576) Side.RIGHT else null
                                abs(way.x) <= abs(way.y) -> null
                                else -> if (way.x < 0) Side.LEFT else Side.RIGHT
                            }
                            when {
                                foot != null -> if (!moved || way.y * stage.down * stage.forward > 14) walkOn(foot)
                                !moved || way.getDistance() > 40 -> bowNow(Bow.to(screen?.let(round::at)))
                            }
                        }
                    }) {
                    Canvas(Modifier.fillMaxSize()) {
                        val u = size.width / 900
                        withTransform({ scale(u, u, Offset.Zero) }) {
                            fun foot(side: Side) = (if (side == Side.LEFT) left else right) + if (held == side) pull * stage.forward else 0f
                            osehScene(pictures, round, stage, foot(Side.LEFT), foot(Side.RIGHT), if (tilt != 0f) tilt else lean, glowing, solved)
                        }
                    }
                    // What can be done, for tests and screen readers. The touches belong to the stage below.
                    if (!solved && phase == OsehPhase.BOW) for (to in Bow.entries) {
                        val place = when (to.side) { null -> 324f; round.at(Side.LEFT) -> 0f; else -> 576f }
                        Box(Modifier.offset(x = at(place)).size(at(if (to.side == null) 252f else 324f), at(560f)).testTag("oseh-bow-$to")
                            .semantics { contentDescription = to.label; role = Role.Button; onClick { bow(to); true } })
                    }
                    if (!solved) for (side in Side.entries) Box(Modifier.offset(at(stage.x(side) - 50), at(stage.floor(walk.foot(side)) - 80)).size(at(100f), at(110f)).testTag("oseh-foot-$side")
                        .semantics { contentDescription = side.label; role = Role.Button; onClick { step(side); true } })
                    round.said?.let {
                        Box(Modifier.align(Alignment.TopCenter).padding(top = 6.dp).background(Color(0xFFFFFAF1), CircleShape).padding(horizontal = 16.dp, vertical = 5.dp).testTag("oseh-words")) {
                            Line(it.reading.text, 22.sp, lines = 1)
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.picture(image: ImageBitmap, x: Float, y: Float, w: Float, h: Float, alpha: Float = 1f) =
    withTransform({
        translate(x, y)
        scale(w / image.width, h / image.height, Offset.Zero)
    }) { drawImage(image, alpha = alpha) }

/** Everything on the stage, in its own units. */
private fun DrawScope.osehScene(
    pictures: Map<String, ImageBitmap>, round: OsehRound, stage: OsehStage, left: Float, right: Float, lean: Float, glowing: Boolean, solved: Boolean,
) {
    val walk = round.walk
    val phase = walk.phase
    val view = if (round.front) "front" else "back"
    fun art(name: String) = pictures.getValue("oseh_$name")
    fun foot(side: Side) = if (side == Side.LEFT) left else right
    picture(art(if (round.front) "rear" else "hall"), 0f, 0f, 900f, 1000f)
    val prints = when {
        solved -> emptyList()
        phase == OsehPhase.BACK -> OsehWalk.steps.drop(walk.count)
        phase == OsehPhase.RETURN -> walk.nextFoot!!.let { listOf(it to walk.target(it)!!) }
        else -> emptyList()
    }
    prints.forEachIndexed { i, (side, to) ->
        val lit = glowing && i == 0
        if (lit || round.guide != Guide.NONE) withTransform({
            translate(stage.x(side), stage.floor(to))
            scale(if ((side == Side.RIGHT) != round.front) -1f else 1f, if (round.front) -1f else 1f, Offset.Zero)
        }) { picture(art(if (lit) "print_next" else "print"), -46f, -60f, 92f, 120f, if (lit) 1f else 0.75f) }
    }
    val hip = (stage.floor(left) + stage.floor(right)) / 2 - 150
    for (side in Side.entries) drawLine(Color(0xFF33466A), Offset(450 + (stage.x(side) - 450) * 0.62f, hip - 12), Offset(stage.x(side), stage.floor(foot(side)) - 20), 44f)
    for (side in Side.entries) withTransform({
        translate(stage.x(side), stage.floor(foot(side)) - 55)
        scale(if (stage.x(side) > 450) -1f else 1f, 1f, Offset.Zero)
    }) { picture(art("shoe_$view"), -49.5f, 0f, 99f, 90f) }
    walk.nextFoot?.takeIf { glowing }?.let {
        drawOval(gold, Offset(stage.x(it) - 62, stage.floor(foot(it)) - 68), Size(124f, 116f), style = Stroke(12f))
    }
    val bent = phase == OsehPhase.BACK && walk.count > 0 || phase == OsehPhase.BOW || phase == OsehPhase.WAIT
    withTransform({
        translate(450f, hip)
        rotate(lean, Offset.Zero)
        // The last bow is the deepest.
        scale(1f, if (phase == OsehPhase.WAIT) 0.86f else 1f, Offset.Zero)
    }) { picture(art(if (bent) "${view}_bow" else view), -150f, -385f, 300f, 400f) }
    if (phase == OsehPhase.BOW && !solved && (glowing || round.guide != Guide.NONE)) for (to in Bow.entries) {
        val lit = glowing && to == walk.nextBow
        val color = if (lit) gold else Color(0xFF16786B).copy(alpha = 0.6f)
        withTransform({
            if (to.side == null && round.front) {
                translate(450f, stage.floor(2f) + 70)
                scale(1f, -1f, Offset.Zero)
                translate(0f, 260f)
            } else {
                translate(450f, hip - 190)
                if (to.side == round.at(Side.LEFT)) scale(-1f, 1f, Offset.Zero)
            }
        }) {
            val shaft = Path().apply {
                if (to.side == null) { moveTo(0f, -200f); lineTo(0f, -250f) } else { moveTo(110f, -150f); quadraticTo(190f, -130f, 216f, -60f) }
            }
            val tip = Path().apply {
                val points = if (to.side == null) listOf(-32f to -250f, 0f to -290f, 32f to -250f) else listOf(250f to -62f, 226f to -10f, 186f to -56f)
                points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) }
                close()
            }
            drawPath(shaft, color, style = Stroke(16f, cap = StrokeCap.Round))
            drawPath(tip, color)
        }
    }
}
