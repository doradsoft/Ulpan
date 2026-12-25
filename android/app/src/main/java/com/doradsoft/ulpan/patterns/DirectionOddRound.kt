package com.doradsoft.ulpan.patterns

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.science.illustration
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal enum class Scene(val colors: List<Color>) {
    SKY(listOf(Color(0xFF6CB9E8), Color(0xFFD3EEFA))),
    MEADOW(listOf(Color(0xFFBFE6F5), Color(0xFFA9D68B))),
    SEA(listOf(Color(0xFF5CC0D0), Color(0xFF1B7391))),
}

/** The animals are the ones children already sort in the classification games. Their pictures face left. */
internal enum class Flyer(val label: String, val picture: String, val scene: Scene) {
    DOVE("יונה", "organism_dove", Scene.SKY),
    BEE("דבורה", "organism_bee", Scene.MEADOW),
    DOLPHIN("דולפין", "organism_dolphin", Scene.SEA),
    SHARK("כריש", "organism_shark", Scene.SEA),
    WHALE("לווייתן", "organism_whale", Scene.SEA),
}

/** The flock faces [heading]. The stray is turned from it by [turn]. Degrees run clockwise from facing right. */
internal data class FlockWave(val heading: Int, val stray: Int, val turn: Int)

/**
 * [columns] lists the animals in each line of the formation. With [steering] the player turns the stray back
 * instead of having it turn by itself.
 */
internal class FlockPlan(
    val columns: List<Int>, val waves: Int, val step: Int, val turns: List<Int>, val steering: Boolean,
) {
    val size = columns.sum()
}

internal const val STEER_STEP = 15

/** The whole lap has to fit in the pause before the next round, [AdvanceDelayMillis]. */
private const val LAP_DELAY = 150
private const val LAP_MILLIS = 1500

/** The four missions of a game, in order. LITTLE starts by spotting the stray and ends by steering it back. */
internal fun flockPlans(level: Difficulty): List<FlockPlan> {
    if (level == Difficulty.BABY) {
        return List(4) { FlockPlan(listOf(2, 1), waves = 1, step = 180, turns = listOf(180), steering = false) }
    }
    val spot = FlockPlan(listOf(3, 2), waves = 2, step = 45, turns = listOf(-90, 90, 180), steering = false)
    val steer = FlockPlan(listOf(3, 2, 3), waves = 2, step = 45, turns = listOf(-45, 45), steering = true)
    return listOf(spot, spot, steer, steer)
}

internal fun directionOddRounds(level: Difficulty, random: Random): List<DirectionOddRound> {
    return Flyer.entries.shuffled(random).zip(flockPlans(level)).map { (flyer, plan) ->
        var previous: FlockWave? = null
        DirectionOddRound(flyer, plan, List(plan.waves) {
            var wave: FlockWave
            do {
                wave = FlockWave(random.nextInt(360 / plan.step) * plan.step, random.nextInt(plan.size), plan.turns.random(random))
                // A vertical flock has no upright side to share, so a slight stray could be the only one on its back.
            } while (wave.stray == previous?.stray || wave.heading == previous?.heading ||
                plan.steering && wave.heading % 180 == 90)
            wave.also { previous = it }
        })
    }
}

internal class DirectionOddRound(val flyer: Flyer, val plan: FlockPlan, val waves: List<FlockWave>) : Challenge {
    override val question = Reading("מי פו|נה ל|כי|וון שו|נה?", "mˈi po|nˈe le|χi|vˈun ʃo|nˈe")
    override val source = "מישהו טעה בדרך! מצאו אותו והחזירו אותו לכיוון"
    override val varietyKey get() = "$flyer:$waves"
    override val hint = TimedHint(4200)
    override val minimumHeight = 470.dp

    private var waveIndex by mutableIntStateOf(0)
    private var offset by mutableIntStateOf(waves.first().turn)
    private var done by mutableStateOf(false)
    private var miss by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    /** The stray has been found and is waiting for the player to turn it. */
    internal var steering by mutableStateOf(false)
        private set

    override val progressValue get() = waveIndex
    internal val wave get() = waves[waveIndex]

    /** Every maneuver adds a full spin, so watching the turn doesn't give the next stray away. */
    internal fun angle(index: Int) = waveIndex * 360 + wave.heading + if (index == wave.stray) offset else 0

    /** Returns false for an animal that already faces the right way and true once the flock can take off. */
    internal fun pick(index: Int): Boolean? {
        if (done || steering || index !in 0 until plan.size) return null
        hint.dismiss()
        if (index != wave.stray) {
            miss = index
            attempt++
            return false
        }
        miss = null
        if (plan.steering) {
            steering = true
            return null
        }
        offset = 0
        return rejoin()
    }

    internal fun steer(steps: Int): Boolean? {
        if (!steering) return null
        offset += steps * STEER_STEP
        return rejoin()
    }

    /** Follow a finger without rejoining until it lets go. */
    private fun aim(degrees: Float) {
        val now = wave.heading + offset
        val delta = ((degrees - now) % 360 + 540) % 360 - 180
        offset += (delta / STEER_STEP).roundToInt() * STEER_STEP
    }

    private fun rejoin(): Boolean? {
        if (offset % 360 != 0) return null
        steering = false
        if (waveIndex == waves.lastIndex) {
            done = true
            return true
        }
        waveIndex++
        offset = wave.turn
        return null
    }

    override fun onNumber(index: Int): Boolean? = pick(index)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val assets = LocalContext.current.assets
        val picture = remember(flyer) { checkNotNull(assets.illustration(flyer.picture)) }
        val drift by rememberInfiniteTransition(label = "drift").animateFloat(0f, 2 * PI.toFloat(),
            infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "drift")
        // The rescued flock leaves the scene and comes back around from the other side.
        val lap = remember { Animatable(0f) }
        LaunchedEffect(done) { if (done) lap.animateTo(1f, tween(LAP_MILLIS, LAP_DELAY, easing = LinearEasing)) }
        val shake = remember { Animatable(0f) }
        LaunchedEffect(attempt) {
            if (attempt > 0) {
                shake.snapTo(1f)
                shake.animateTo(0f, tween(600))
            }
        }
        BoxWithConstraints(
            Modifier.fillMaxSize().padding(vertical = 4.dp).clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(flyer.scene.colors)).testTag("flock-scene"),
            contentAlignment = AbsoluteAlignment.TopLeft,
        ) {
            Canvas(Modifier.fillMaxSize()) { drawScene(flyer.scene, drift) }
            val bar = if (plan.steering) 64.dp else 0.dp
            val rowHeight = (maxHeight - bar) / plan.columns.size
            val cell = minOf(maxWidth / plan.columns.max(), rowHeight, 170.dp)
            // Reading order: the first animal is at the top right.
            val centers = plan.columns.flatMapIndexed { r, count ->
                val gap = minOf(maxWidth / plan.columns.max(), cell * 1.5f)
                List(count) { c -> maxWidth / 2 + gap * ((count - 1) / 2f - c) to rowHeight * (r + 0.5f) }
            }
            val flock by animateFloatAsState((if (solved && !done) wave.heading else waveIndex * 360 + wave.heading).toFloat(),
                tween(750), label = "flock")
            for (i in 0 until plan.size) {
                val turned by animateFloatAsState(if (solved && !done) wave.heading.toFloat() else angle(i).toFloat(),
                    tween(if (steering) 140 else 750), label = "heading")
                val (x, y) = centers[i]
                Canvas(
                    Modifier.absoluteOffset(x - cell / 2, y - cell / 2).size(cell).testTag("flock-$i")
                        .answerClick(!solved && !steering, remember { MutableInteractionSource() }, onPreview = { reader.preview(flyer.label) }) {
                            pick(i)?.let(answer)
                        }
                        .semantics { contentDescription = "${flyer.label} ${i + 1}" },
                ) {
                    val radians = turned / 180f * PI.toFloat()
                    val way = Offset(cos(radians), sin(radians))
                    val span = this@BoxWithConstraints.constraints.let { maxOf(it.maxWidth, it.maxHeight) } * 1.25f
                    val t = lap.value
                    val flown = if (t < 0.5f) FastOutLinearInEasing.transform(t * 2) else LinearOutSlowInEasing.transform(t * 2 - 1) - 1
                    val bob = sin(drift + i * 1.9f) * 3.dp.toPx()
                    withTransform({ translate(center.x + way.x * flown * span, center.y + way.y * flown * span + bob) }) {
                        val moving = t > 0f && t < 1f
                        if (moving || hint.visible && !solved && !steering) drawTrail(turned, size.width, moving)
                        val wiggle = if (miss == i) sin(shake.value * 22f) * 14f * shake.value else 0f
                        drawFlyer(picture, turned + wiggle, rollHeading(turned, flock), size.width * 0.8f)
                        if (steering && i == wave.stray) drawDial(turned, size.width * 0.48f,
                            wave.heading.toFloat().takeIf { hint.visible })
                    }
                }
            }
            if (steering) {
                val (x, y) = centers[wave.stray]
                Box(Modifier.fillMaxSize().testTag("flock-dial").teaches("steer") { size -> around(Offset(size.width * (x / maxWidth), size.height * (y / maxHeight)), minOf(size.width, size.height) * 0.16f, -60f, 40f) }.pointerInput(waveIndex) {
                    detectDragGestures(onDragEnd = { rejoin()?.let(answer) }) { change, _ ->
                        change.consume()
                        aim(atan2(change.position.y - y.toPx(), change.position.x - x.toPx()) * 180f / PI.toFloat())
                    }
                })
                Row(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SteerButton(true, "סיבוב עם כיוון השעון", "steer-right") { steer(1)?.let(answer) }
                    Text("סובבו עד שיפנה כמו כולם",
                        Modifier.background(Paper, RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                        color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
                    SteerButton(false, "סיבוב נגד כיוון השעון", "steer-left") { steer(-1)?.let(answer) }
                }
            }
        }
    }
}

/** A round button with a drawn turn arrow. The secret-letter wheel uses it too. */
@Composable
internal fun SteerButton(clockwise: Boolean, label: String, tag: String, onClick: () -> Unit) {
    Box(
        Modifier.size(52.dp).clip(CircleShape).background(Paper).answerClick(onClick = onClick).testTag(tag)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(30.dp)) {
            // Drawn clockwise and mirrored for the other button: an open ring with an arrowhead at its end.
            scale(if (clockwise) 1f else -1f, 1f) {
                val stroke = 4.dp.toPx()
                val radius = size.width / 2 - stroke
                drawArc(Teal, -10f, 270f, false, center - Offset(radius, radius), Size(radius * 2, radius * 2),
                    style = Stroke(stroke, cap = StrokeCap.Round))
                val tip = center + Offset(radius * 0.62f, -radius)
                drawPath(Path().apply {
                    moveTo(tip.x, tip.y)
                    lineTo(tip.x - radius * 0.85f, tip.y - radius * 0.62f)
                    lineTo(tip.x - radius * 0.85f, tip.y + radius * 0.62f)
                    close()
                }, Teal)
            }
        }
    }
}

/** Fixed pseudo-random spots, so the scenery stays put between frames. */
private fun spot(i: Int, salt: Int) = abs(sin(i * 12.9898f + salt * 78.233f) * 43758.547f) % 1f

private fun DrawScope.drawScene(scene: Scene, drift: Float) {
    val unit = size.minDimension
    when (scene) {
        Scene.SKY -> for (i in 0 until 7) {
            val at = Offset(size.width * spot(i, 4) + sin(drift + i) * unit * 0.015f, size.height * spot(i, 5))
            val puff = unit * (0.045f + 0.035f * spot(i, 6))
            for ((dx, dy, r) in listOf(Triple(-1.1f, 0.2f, 0.75f), Triple(0f, -0.2f, 1f), Triple(1.1f, 0.2f, 0.8f))) {
                drawCircle(Color.White, puff * r, at + Offset(dx * puff, dy * puff), 0.75f)
            }
        }
        Scene.SEA -> {
            for (i in 0 until 18) {
                val rise = (spot(i, 7) + 1f - drift / (2 * PI.toFloat())) % 1f
                drawCircle(Color.White, unit * (0.006f + 0.012f * spot(i, 8)), Offset(size.width * spot(i, 9), size.height * rise),
                    0.4f, Stroke(1.5.dp.toPx()))
            }
            for (i in 0 until 9) {
                val x = size.width * (i + 0.5f) / 9
                val tall = unit * (0.1f + 0.1f * spot(i, 10))
                val sway = sin(drift + i) * unit * 0.02f
                val weed = Path().apply {
                    moveTo(x, size.height)
                    quadraticTo(x - sway, size.height - tall / 2, x + sway, size.height - tall)
                }
                drawPath(weed, Color(0xFF2E8B6B), style = Stroke(unit * 0.018f, cap = StrokeCap.Round))
            }
        }
        Scene.MEADOW -> for (i in 0 until 12) {
            val at = Offset(size.width * spot(i, 11), size.height * (0.72f + 0.25f * spot(i, 12)))
            val petal = unit * 0.014f
            for (p in 0 until 5) {
                val a = p * 2 * PI.toFloat() / 5
                drawCircle(listOf(Color(0xFFF27BA5), Color.White, Color(0xFFB07CE0))[i % 3], petal, at + Offset(cos(a), sin(a)) * petal * 1.3f)
            }
            drawCircle(Color(0xFFFFD166), petal * 0.8f, at)
        }
    }
}

/** Speed lines behind an animal. They show where it is heading. */
private fun DrawScope.drawTrail(degrees: Float, cell: Float, moving: Boolean) {
    withTransform({ rotate(degrees, Offset.Zero) }) {
        for ((i, y) in listOf(-0.16f, 0f, 0.16f).withIndex()) {
            val end = if (moving) 1.1f else if (i == 1) 0.56f else 0.48f
            drawLine(Color.White, Offset(-cell * 0.36f, cell * y), Offset(-cell * end, cell * y), cell * 0.035f, StrokeCap.Round, alpha = 0.85f)
        }
    }
}

/** A steering ring with its handle at the animal's head. The hint marks where the flock is heading. */
private fun DrawScope.drawDial(degrees: Float, radius: Float, goal: Float?) {
    fun rim(angle: Float) = Offset(cos(angle / 180f * PI.toFloat()), sin(angle / 180f * PI.toFloat())) * radius
    drawCircle(Paper, radius, Offset.Zero, style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 6.dp.toPx()))))
    if (goal != null) drawCircle(Color(0xFF39C27F), 9.dp.toPx(), rim(goal))
    drawCircle(Paper, 8.dp.toPx(), rim(degrees))
    drawCircle(Color(0xFFE4572E), 5.5.dp.toPx(), rim(degrees))
}

/**
 * An animal rolls upright when it heads to the left. One that is only slightly off course rolls with its flock,
 * otherwise a stray near the vertical would stand out by its flipped belly and not by its direction.
 */
internal fun rollHeading(own: Float, flock: Float): Float {
    val gap = ((own - flock) % 360 + 540) % 360 - 180
    return if (abs(gap) < 80) flock else own
}

/** Draws an animal centered at (0, 0), rolled upright for [roll]. */
private fun DrawScope.drawFlyer(picture: ImageBitmap, degrees: Float, roll: Float, width: Float) {
    withTransform({
        rotate(degrees, Offset.Zero)
        scale(-1f, if (cos(roll / 180f * PI.toFloat()) < -0.001f) -1f else 1f, Offset.Zero)
    }) {
        val height = width * picture.height / picture.width
        drawImage(picture, dstOffset = IntOffset((-width / 2).roundToInt(), (-height / 2).roundToInt()),
            dstSize = IntSize(width.roundToInt(), height.roundToInt()), filterQuality = FilterQuality.Medium)
    }
}
