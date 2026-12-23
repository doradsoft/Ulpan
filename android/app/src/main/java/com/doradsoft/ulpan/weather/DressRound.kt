package com.doradsoft.ulpan.weather

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import kotlin.math.abs
import kotlin.math.sin

private val dressQuestion = Reading("מה לוב|שים?", "mˈa lov|ʃˈim")
private val outside = Reading("אפ|שר ל|צאת!", "ʔef|ʃˈaʁ la|tsˈet")

/** The boy stands at the door, and the player dresses him for the weather outside. Then he goes out. */
internal class DressRound(val sky: Sky, val tray: List<Wear>) : Challenge {
    override val question = dressQuestion
    override val source = "הסתכלו החוצה והלבישו את הילד"
    override val autoReadings get() = listOf(sky.reading)
    override val readings get() = tray.map { it.reading } + sky.complaint
    override val completionReading get() = outside
    override val missReading get() = sky.complaint
    override val varietyKey get() = "$sky:${tray.sorted()}"
    override val hint = TimedHint(4200)
    override val minimumHeight = 540.dp
    override val progressValue get() = worn.size

    val needs = tray.filter { it in sky.fits }
    internal var worn by mutableStateOf(emptyList<Wear>())
        private set
    private var missed by mutableStateOf<Wear?>(null)
    private var attempt by mutableIntStateOf(0)

    /** Returns false when the boy does not want it in this weather, and true when he is ready to go out. */
    internal fun wear(item: Wear): Boolean? {
        if (item in worn) return null
        hint.dismiss()
        if (item !in sky.fits) {
            missed = item
            attempt++
            return false
        }
        missed = null
        worn = worn + item
        return if (worn.size == needs.size) true else null
    }

    override fun onNumber(index: Int): Boolean? = tray.getOrNull(index)?.let(::wear)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(childLayers + tray.flatMap { listOf(it.layer, it.item) })
        val clock by rememberSceneClock()
        val places = remember { mutableStateMapOf<Unit, Rect>() }
        var over by remember { mutableStateOf(false) }
        // From the door at 0 to the middle of the street at 1.
        val walk = remember { Animatable(0f) }
        LaunchedEffect(solved) { if (solved) walk.animateTo(1f, tween(1500)) }
        val shake = rememberShake(attempt)
        fun give(item: Wear) {
            val before = worn.size
            val result = wear(item)
            if (result == null && worn.size > before) reader.preview(item.reading)
            result?.let(answer)
        }
        val hinted = if (hint.visible) needs.firstOrNull { it !in worn } else null
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).onGloballyPositioned { places[Unit] = it.boundsInRoot() }
                .testTag("doorstep").semantics { stateDescription = worn.joinToString { it.reading.text } }) {
                Canvas(Modifier.fillMaxSize()) {
                    weather(clock)
                    door(over)
                }
                val tall = minOf(maxHeight * 0.9f - 62.dp, maxWidth * 0.68f)
                val wide = tall * 300 / 420
                val hop = abs(sin(walk.value * 12)) * (1 - walk.value) * 14
                val face = if (attempt > 0 && shake.value > 0.02f) sky.face else if (solved || worn.isNotEmpty()) "child_happy" else "child_calm"
                Child(pictures, face, if (solved) needs else worn, Modifier.align(AbsoluteAlignment.TopLeft)
                    .absoluteOffset(maxWidth * (DOOR + (0.62f - DOOR) * walk.value) - wide / 2 + (sin(shake.value * 22) * 6 * shake.value).dp, maxHeight * 0.95f - tall - hop.dp)
                    .size(wide, tall).testTag("child"))
                Canvas(Modifier.fillMaxSize()) {
                    clipRect(left = wall()) {
                        if (sky == Sky.RAIN) rainfall(clock)
                        if (sky == Sky.SNOW) snowfall(clock)
                    }
                }
                Text((if (missed != null && !solved) sky.complaint else sky.reading).text, Modifier.align(AbsoluteAlignment.TopLeft).padding(10.dp)
                    .background(Color.White, RoundedCornerShape(18.dp))
                    .border(3.dp, if (missed != null && !solved) Color(0xFFD33A44) else Color(0xFFB8D4E3), RoundedCornerShape(18.dp))
                    .answerClick(onPreview = { reader.preview(sky.reading) }) { reader.preview(sky.reading) }.padding(horizontal = 14.dp, vertical = 4.dp).testTag("sky"),
                    color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp)
            }
            if (!solved) Row(Modifier.fillMaxWidth().zIndex(1f).background(Color(0xFFE8D8BC), RoundedCornerShape(20.dp)).padding(8.dp),
                Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                for (item in tray) {
                    val size = Modifier.weight(1f, fill = false).widthIn(max = 116.dp).aspectRatio(1f)
                    if (item in worn) Spacer(size) else DragCard("wear-$item", item.reading, item == hinted, if (item == missed) shake.value else 0f, places, reader,
                        { over = it != null }, { give(item) }, { give(item) }, size) {
                        Image(pictures.getValue(item.item), null, Modifier.fillMaxSize(0.84f))
                    }
                }
            }
        }
    }

    private fun DrawScope.weather(clock: Float) {
        when (sky) {
            Sky.SUN -> outdoors(1f, 0f, 0f, clock)
            Sky.RAIN -> {
                outdoors(0.3f, 1f, 0f, clock)
                for (x in listOf(0.55f, 0.86f)) {
                    drawOval(Color(0xFF8FBBD9), Offset(size.width * x - size.width * 0.1f, size.height * 0.88f), Size(size.width * 0.2f, size.height * 0.05f))
                    val ring = (clock * 0.9f + x) % 1f
                    drawOval(Color.White.copy(alpha = 1 - ring), Offset(size.width * (x - 0.05f * ring), size.height * (0.905f - 0.012f * ring)),
                        Size(size.width * 0.1f * ring, size.height * 0.024f * ring), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
                }
            }
            Sky.SNOW -> outdoors(0f, 0.8f, 1f, clock)
            Sky.WIND -> {
                outdoors(0.35f, 0.45f, 0f, clock)
                gusts(clock)
            }
        }
    }

    private fun DrawScope.doorHeight() = minOf(size.height * 0.95f - 62.dp.toPx(), size.width * 0.75f)

    /** Where the wall of the home ends and the street begins. */
    private fun DrawScope.wall() = size.width * DOOR + doorHeight() * DOOR_SHAPE * 0.66f

    /** The open door of the home, where the boy stands. */
    private fun DrawScope.door(lit: Boolean) {
        val w = size.width
        val h = size.height
        val tall = doorHeight()
        val wide = tall * DOOR_SHAPE
        val left = w * DOOR - wide / 2
        val top = h * 0.95f - tall
        drawRect(Color(0xFFF1DDBB), Offset(0f, 0f), Size(wall(), h * 0.95f))
        drawRect(Color(0xFFD9C39C), Offset(0f, h * 0.95f), Size(wall(), h * 0.05f))
        drawRoundRect(Color(0xFF8A5A33), Offset(left - wide * 0.06f, top - wide * 0.06f), Size(wide * 1.12f, tall + wide * 0.06f), CornerRadius(wide * 0.05f))
        drawRect(if (lit) Color(0xFFFFF3CF) else Color(0xFFFFE3A6), Offset(left, top), Size(wide, tall))
        // The mezuzah on the doorpost.
        drawRoundRect(Color(0xFFE7C15A), Offset(left + wide * 1.012f, top + tall * 0.3f), Size(wide * 0.036f, tall * 0.1f), CornerRadius(wide * 0.02f))
    }

    private companion object {
        const val DOOR = 0.29f
        const val DOOR_SHAPE = 0.68f
    }
}
