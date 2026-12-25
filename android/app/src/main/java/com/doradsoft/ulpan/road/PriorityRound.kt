package com.doradsoft.ulpan.road

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.science.illustration
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal enum class Mover(val reading: Reading, val picture: String) {
    RED(Reading("מ|כו|נית א|דו|מה", "me|χo|nˈit ʔa|du|mˈa"), "top_red"),
    BLUE(Reading("מ|כו|נית כחו|לה", "me|χo|nˈit kχu|lˈa"), "top_blue"),
    YELLOW(Reading("מ|כו|נית צהו|בה", "me|χo|nˈit tshu|bˈa"), "top_yellow"),
    AMBULANCE(Reading("אמ|בו|לנס", "ʔˈam|bu|lans"), "top_ambulance"),
    WALKER(Reading("הו|לך ר|גל", "ho|lˈeχ ʁˈe|ɡel"), "boy_back_0"),
}

private val stopRule = Reading("מ|ח|כים מול תמ|רור ע|צור", "me|χa|kˈim mˈul tam|ʁˈuʁ ʔa|tsˈoʁ")
private val yieldRule = Reading("נות|נים זכות ק|די|מה", "not|nˈim zχˈut ka|dˈi|ma")
private val rightRule = Reading("מי ש|בא מ|י|מין קו|דם", "mˈi ʃe|bˈa mi|ja|mˈin ko|dˈem")
private val leftRule = Reading("פו|נים שמא|לה? נות|נים ל|ר|כב ש|מ|מול", "po|nˈim smˈo|la not|nˈim la|ʁˈe|χev ʃe|mi|mˈul")
private val sirenRule = Reading("אמ|בו|לנס עם סי|ר|נה עו|בר רא|שון", "ʔˈam|bu|lans ʔˈim si|ʁˈe|na ʔo|vˈeʁ ʁi|ʃˈon")
private val walkerRule = Reading("הול|כי ר|גל ב|מ|ע|בר ח|צי|יה קוד|מים", "hol|χˈej ʁˈe|ɡel be|ma|ʔa|vˈaʁ χa|tsi|jˈa kod|mˈim")
private val circleRule = Reading("מי ש|ב|תוך ה|מ|ע|גל קו|דם", "mˈi ʃe|be|tˈoχ ha|ma|ʔa|ɡˈal ko|dˈem")
private val firstQuestion = Reading("מי עו|בר רא|שון?", "mˈi ʔo|vˈeʁ ʁi|ʃˈon")

/** The way through the junction. [WALK] crosses the arm, and [INSIDE] is already in the roundabout. */
internal enum class Way { STRAIGHT, LEFT, RIGHT, WALK, INSIDE }

/** Somebody at an [arm]: 0 comes from below, 1 from the right, 2 from above and 3 from the left. */
internal class Road(val mover: Mover, val arm: Int, val way: Way = Way.STRAIGHT) {
    val turns get() = way == Way.LEFT || way == Way.RIGHT
}

internal class Before(val first: Mover, val second: Mover, val rule: Reading)

/** By the Israeli traffic regulations. Keep in sync with SwiftUI. */
internal class Junction(val roads: List<Road>, val order: List<Before>, val signs: Map<Int, String> = emptyMap(), val circle: Boolean = false) {
    companion object {
        private val RED = Mover.RED
        private val BLUE = Mover.BLUE
        private val YELLOW = Mover.YELLOW
        val all = listOf(
            Junction(listOf(Road(RED, 3), Road(BLUE, 1), Road(YELLOW, 0)), listOf(Before(RED, YELLOW, stopRule), Before(BLUE, YELLOW, stopRule)), mapOf(0 to "sign_stop")),
            // Three cars without any sign: nobody is to the right of the first one.
            Junction(listOf(Road(BLUE, 1), Road(RED, 0), Road(YELLOW, 3)), listOf(Before(BLUE, RED, rightRule), Before(RED, YELLOW, rightRule))),
            Junction(listOf(Road(BLUE, 2), Road(RED, 0, Way.LEFT), Road(YELLOW, 1)),
                listOf(Before(BLUE, RED, leftRule), Before(BLUE, YELLOW, stopRule), Before(RED, YELLOW, stopRule)), mapOf(1 to "sign_stop")),
            Junction(listOf(Road(Mover.AMBULANCE, 3), Road(BLUE, 1), Road(RED, 0)),
                listOf(Before(Mover.AMBULANCE, BLUE, sirenRule), Before(Mover.AMBULANCE, RED, sirenRule), Before(BLUE, RED, rightRule))),
            Junction(listOf(Road(Mover.WALKER, 0, Way.WALK), Road(RED, 0), Road(BLUE, 1)),
                listOf(Before(Mover.WALKER, RED, walkerRule), Before(RED, BLUE, yieldRule)), mapOf(1 to "sign_yield")),
            Junction(listOf(Road(BLUE, 3, Way.INSIDE), Road(Mover.WALKER, 0, Way.WALK), Road(RED, 0, Way.RIGHT)),
                listOf(Before(BLUE, RED, circleRule), Before(Mover.WALKER, RED, walkerRule)), mapOf(0 to "sign_yield"), circle = true),
        )
    }
}

/** A junction from above. The player sends everybody through it, one by one and in the right order. */
internal class PriorityRound(val junction: Junction, private val turn: Int) : Challenge {
    override val question = firstQuestion
    override val source = "הקישו על כל אחד לפי התור"
    override val readings get() = junction.roads.map { it.mover.reading } + junction.order.map { it.rule }
    override val completionReading get() = junction.roads.last { it.mover == gone.lastOrNull() || gone.isEmpty() }.mover.reading
    override val missReading get() = told
    override val varietyKey get() = "${Junction.all.indexOf(junction)}:$turn"
    override val hint = TimedHint(4200)
    override val minimumHeight = 460.dp
    override val progressValue get() = gone.size

    internal var gone by mutableStateOf(emptyList<Mover>())
        private set
    internal var told by mutableStateOf<Reading?>(null)
        private set

    /** Returns false when somebody else goes first, and true when the junction is empty. */
    internal fun send(mover: Mover): Boolean? {
        if (mover in gone) return null
        hint.dismiss()
        junction.order.firstOrNull { it.second == mover && it.first !in gone }?.let {
            told = it.rule
            return false
        }
        told = null
        gone = gone + mover
        return if (gone.size == junction.roads.size) true else null
    }

    override fun onNumber(index: Int): Boolean? = junction.roads.getOrNull(index)?.let { send(it.mover) }

    /** The place of a road user in a square of 1 by 1 at [t], and the angle of its front. */
    private fun place(road: Road, t: Float): Pair<Offset, Float> {
        val angle = -PI.toFloat() / 2 * ((road.arm + turn) % 4)
        fun spin(x: Float, y: Float) = Offset(0.5f + x * cos(angle) - y * sin(angle), 0.5f + x * sin(angle) + y * cos(angle))
        fun at(t: Float): Offset = when (road.way) {
            Way.WALK -> spin(0.23f - 0.46f * t, 0.235f)
            Way.STRAIGHT -> spin(0.08f, 0.37f - 1.1f * t)
            Way.LEFT, Way.RIGHT -> {
                // A curve from this lane to the lane that leaves the junction.
                val side = if (road.way == Way.LEFT) -1 else 1
                val end = Offset(side * 0.7f, side * 0.08f)
                val middle = Offset(0.08f, side * 0.08f)
                val u = 1 - t
                spin(0.08f * u * u + 2 * u * t * middle.x + t * t * end.x, 0.37f * u * u + 2 * u * t * middle.y + t * t * end.y)
            }
            Way.INSIDE -> {
                // Half a turn against the clock, and out of the circle.
                val round = minOf(1f, t / 0.6f)
                val a = PI.toFloat() / 2 + 0.35f - round * (PI.toFloat() - 0.7f)
                val out = maxOf(0f, t - 0.6f) / 0.4f
                val ring = Offset(0.175f * cos(a), 0.175f * sin(a))
                spin(ring.x, ring.y - out * 0.6f)
            }
        }
        val here = at(t)
        if (road.way == Way.WALK) return here to 0f
        val step = at(minOf(1f, t + 0.01f)) - at(maxOf(0f, minOf(1f, t + 0.01f) - 0.02f))
        return here to Math.toDegrees(atan2(step.x, -step.y).toDouble()).toFloat()
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val assets = LocalContext.current.assets
        val pictures = remember {
            (junction.roads.map { it.mover.picture } + junction.signs.values).distinct().associateWith { checkNotNull(assets.illustration("object_$it")) { it } }
        }
        val next = junction.roads.firstOrNull { road -> road.mover !in gone && junction.order.none { it.second == road.mover && it.first !in gone } }?.mover
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp), Alignment.Center) {
                val side = minOf(maxWidth, maxHeight)
                Box(Modifier.size(side).clip(RoundedCornerShape(24.dp)).testTag("junction")) {
                    Canvas(Modifier.fillMaxSize()) { ground() }
                    if (!solved) Canvas(Modifier.fillMaxSize()) { for (road in junction.roads) if (road.mover !in gone) turnArrow(road) }
                    val blink by rememberInfiniteTransition(label = "blink").animateFloat(0f, 2f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "blink")
                    for ((arm, sign) in junction.signs) {
                        val angle = -PI.toFloat() / 2 * ((arm + turn) % 4)
                        val x = 0.5f + 0.24f * cos(angle) - 0.34f * sin(angle)
                        val y = 0.5f + 0.24f * sin(angle) + 0.34f * cos(angle)
                        Image(pictures.getValue(sign), null, Modifier.offset(side * (x - 0.065f), side * (y - 0.065f)).size(side * 0.13f))
                    }
                    for (road in junction.roads) {
                        val left = solved || road.mover in gone
                        val way = remember { Animatable(if (solved) 1f else 0f) }
                        LaunchedEffect(left) { if (left) way.animateTo(1f, tween(1300, easing = FastOutSlowInEasing)) }
                        val (at, angle) = place(road, way.value)
                        val size = side * 0.17f
                        val lit = hint.visible && road.mover == next
                        if (way.value < 1f || road.way == Way.WALK) Box(Modifier.offset(side * at.x - size / 2, side * at.y - size / 2).size(size)
                            .answerClick(enabled = !left, onPreview = { reader.preview(road.mover.reading) }) {
                                val result = send(road.mover)
                                if (result == null) reader.preview(road.mover.reading) else answer(result)
                            }.testTag("mover-${road.mover}").semantics { contentDescription = road.mover.reading.text }, Alignment.Center) {
                            if (lit) Canvas(Modifier.fillMaxSize()) { drawCircle(Color(0xAAFFE08A)); drawCircle(Color(0xFFE79D13), style = Stroke(3.dp.toPx())) }
                            Image(pictures.getValue(road.mover.picture), null, Modifier.fillMaxSize(0.94f).graphicsLayer { rotationZ = angle })
                            if (road.turns) Canvas(Modifier.fillMaxSize(0.94f).graphicsLayer { rotationZ = angle }) { if (blink < 1f) blinkers(road.way == Way.LEFT) }
                        }
                    }
                }
                told?.takeIf { !solved }?.let { RuleSign(it) }
            }
        }
    }

    /** The orange lights at the side that the car turns to. */
    private fun DrawScope.blinkers(left: Boolean) {
        val x = size.width * if (left) 0.29f else 0.71f
        for (y in listOf(0.1f, 0.9f)) {
            drawCircle(Color(0x66FFB300), size.width * 0.15f, Offset(x, size.height * y))
            drawCircle(Color(0xFFFF9500), size.width * 0.075f, Offset(x, size.height * y))
        }
    }

    /** Where a car that turns is going to. */
    private fun DrawScope.turnArrow(road: Road) {
        if (!road.turns) return
        val from = if (road.way == Way.LEFT) 0.16f else 0.2f
        val to = if (road.way == Way.LEFT) 0.62f else 0.66f
        val points = (0..20).map { place(road, from + (to - from) * it / 20).first * size.width }
        val path = Path().apply { points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
        val color = Color(0xFFFFB300)
        drawPath(path, color, style = Stroke(size.width * 0.02f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val tip = points.last()
        rotate(place(road, to).second, tip) {
            drawPath(Path().apply {
                moveTo(tip.x, tip.y - size.width * 0.05f)
                lineTo(tip.x - size.width * 0.035f, tip.y + size.width * 0.01f)
                lineTo(tip.x + size.width * 0.035f, tip.y + size.width * 0.01f)
                close()
            }, color)
        }
    }

    private fun DrawScope.ground() {
        val s = size.width
        drawRect(Color(0xFF8DBB62))
        for ((x, y) in listOf(0.12f to 0.14f, 0.88f to 0.12f, 0.1f to 0.88f, 0.9f to 0.9f)) {
            drawCircle(Color(0xFF5E9F46), s * 0.075f, Offset(s * x, s * y))
            drawCircle(Color(0xFF6FAE4A), s * 0.045f, Offset(s * (x - 0.015f), s * (y - 0.015f)))
        }
        val asphalt = Color(0xFF6B7280)
        for (arm in 0..3) rotate(-90f * arm) {
            drawRect(Color(0xFFD5D2C8), Offset(s * 0.3f, s * 0.5f), Size(s * 0.4f, s * 0.5f))
        }
        for (arm in 0..3) rotate(-90f * arm) {
            drawRect(asphalt, Offset(s * 0.34f, s * 0.5f - 1f), Size(s * 0.32f, s * 0.5f + 1f))
            for (i in 0..3) drawRect(Color.White, Offset(s * 0.4955f, s * (0.8f + 0.055f * i)), Size(s * 0.009f, s * 0.03f))
        }
        if (junction.circle) {
            drawCircle(Color(0xFFD5D2C8), s * 0.285f)
            drawCircle(asphalt, s * 0.26f)
            drawCircle(Color.White, s * 0.108f)
            drawCircle(Color(0xFF5E9F46), s * 0.1f)
            for ((x, y, color) in listOf(Triple(-0.03f, -0.02f, Color(0xFFE5432F)), Triple(0.03f, 0.01f, Color(0xFFFFD447)), Triple(-0.01f, 0.04f, Color(0xFFF27FA5))))
                drawCircle(color, s * 0.018f, center + Offset(s * x, s * y))
        }
        for (road in junction.roads) if (road.way == Way.WALK) rotate(-90f * ((road.arm + turn) % 4)) {
            for (i in 0..6) drawRect(Color.White, Offset(s * (0.35f + 0.0435f * i), s * 0.705f), Size(s * 0.026f, s * 0.06f))
        }
    }
}

internal fun priorityRounds(count: Int, random: Random) = Junction.all.shuffled(random).take(count).map { PriorityRound(it, random.nextInt(4)) }
