package com.doradsoft.ulpan.melachot

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.hanukkiah.flame
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberPictures
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.abs
import kotlin.math.sin

private val eveQuestion = Reading("מה עו|שים לפ|ני ש|בת?", "mˈa ʔo|sˈim lif|nˈej ʃa|bˈat")
private val goodShabbat = Reading("ש|בת ש|לום!", "ʃa|bˈat ʃa|lˈom")
private val waits = Reading("זה מת|אים ל|ש|בת", "zˈe mat|ʔˈim le|ʃa|bˈat")

/** Friday at home. Every work that is finished lowers the sun, and when none is left the candles are lit and the rest waits for Shabbat. */
internal class EveRound(val deeds: List<Deed>) : Challenge {
    override val question = eveQuestion
    override val source = "מה שאסור לעשות בשבת מסיימים קודם"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = deeds.map { it.reading } + waits
    override val completionReading get() = goodShabbat
    override val missReading get() = waits
    override val varietyKey get() = deeds.joinToString()
    override val hint = TimedHint(6000)
    override val minimumHeight = 540.dp
    override val progressValue get() = done.size

    internal var done by mutableStateOf(emptySet<Deed>())
        private set
    private var missed by mutableStateOf<Deed?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun finish(deed: Deed): Boolean? {
        if (deed in done) return null
        hint.dismiss()
        if (!deed.early) {
            missed = deed
            attempt++
            return false
        }
        done = done + deed
        return if (done.size == deeds.count { it.early }) true else null
    }

    override fun onNumber(index: Int): Boolean? = deeds.getOrNull(index)?.let(::finish)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(deeds.map { it.picture })
        val clock = rememberSceneClock()
        val shake = rememberShake(attempt)
        val sunset by animateFloatAsState(if (solved) 1f else done.size / (deeds.count { it.early } + 0.6f), tween(1200), label = "sunset")
        BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp)) {
            val columns = if (maxWidth > 620.dp) deeds.size else 2
            val high = maxHeight
            Column(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp)) {
                Canvas(Modifier.fillMaxWidth().height(high * if (columns == 2) 0.4f else 0.5f).clip(RoundedCornerShape(24.dp)).testTag("window")) { evening(sunset, solved, clock.floatValue) }
                Column(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(10.dp)) {
                    for (row in deeds.chunked(columns)) Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                        for (deed in row) {
                            val finished = deed in done || solved && deed.early
                            Pressable(
                                Modifier.weight(1f, columns == 2).widthIn(max = 260.dp).fillMaxHeight().graphicsLayer {
                                    if (missed == deed) translationX = sin(shake.value * 22f) * 10.dp.toPx() * shake.value
                                    if (solved && !deed.early) translationY = sin(clock.floatValue * 3 + deed.ordinal) * 4.dp.toPx()
                                },
                                if (finished) Color(0xFFDDE8D5) else if (solved) Color(0xFFFFE9A8) else if (hint.visible && deed.early) Color(0xFFFFD98A) else Color.White, Color(0x33000000), tag = "deed-$deed",
                                onPreview = { reader.preview(deed.reading) }, onClick = {
                                    if (solved) reader.preview(deed.reading) else {
                                        val result = finish(deed)
                                        if (result == null) reader.preview(deed.reading) else answer(result)
                                    }
                                },
                            ) {
                                Column(Modifier.fillMaxSize().padding(8.dp).graphicsLayer { alpha = if (finished) 0.45f else 1f }, Arrangement.Center, Alignment.CenterHorizontally) {
                                    Image(pictures.getValue(deed.picture), null, Modifier.weight(1f, false).heightIn(max = 120.dp))
                                    Line(deed.reading.text, 19.sp, lines = 1)
                                }
                                if (finished) Line("✓", 34.sp, Modifier.align(Alignment.TopEnd).padding(end = 10.dp), Color(0xFF3E8E41), 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The room with its window. [sunset] goes from the afternoon to the night, and the candles are lit at its end. */
private fun DrawScope.evening(sunset: Float, lit: Boolean, clock: Float) {
    drawRect(Brush.verticalGradient(listOf(lerp(Color(0xFFFBE6C4), Color(0xFF6B4A3A), sunset * 0.8f), lerp(Color(0xFFF3D3A2), Color(0xFF4C342B), sunset * 0.8f))))
    val wide = minOf(size.width * 0.5f, size.height * 0.95f)
    val frame = Rect(Offset(size.width * 0.06f, size.height * 0.08f), Size(wide, size.height * 0.62f))
    drawRoundRect(Color(0xFF8A5A34), frame.topLeft - Offset(8.dp.toPx(), 8.dp.toPx()), Size(frame.width + 16.dp.toPx(), frame.height + 16.dp.toPx()), CornerRadius(8.dp.toPx()))
    clipRect(frame.left, frame.top, frame.right, frame.bottom) {
        val warm = 1 - abs(sunset - 0.6f) * 1.8f
        drawRect(Brush.verticalGradient(listOf(lerp(Color(0xFF8FD3F4), Color(0xFF17224D), sunset), lerp(lerp(Color(0xFFDDF3FD), Color(0xFF2A3768), sunset), Color(0xFFFF9A52), warm.coerceIn(0f, 1f))), frame.top, frame.bottom), frame.topLeft, frame.size)
        val r = frame.height * 0.13f
        val sun = Offset(frame.left + frame.width * (0.28f + 0.3f * sunset), frame.top + frame.height * (0.2f + 0.85f * sunset))
        drawCircle(Brush.radialGradient(listOf(Color(0xAAFFD36B), Color(0x00FFD36B)), sun, r * 2.6f), r * 2.6f, sun)
        drawCircle(lerp(Color(0xFFFFD35A), Color(0xFFFF7A3C), sunset), r, sun)
        if (sunset > 0.85f) for (i in 0..8) drawCircle(Color.White, 2.dp.toPx(), Offset(frame.left + frame.width * (i * 37 % 100) / 100f, frame.top + frame.height * (6 + i * 23 % 55) / 100f), (sunset - 0.85f) * 6)
        drawOval(lerp(Color(0xFF8CC56A), Color(0xFF26402E), sunset), Offset(frame.left - frame.width * 0.2f, frame.bottom - frame.height * 0.2f), Size(frame.width * 1.4f, frame.height * 0.6f))
    }
    drawLine(Color(0xFF8A5A34), Offset(frame.center.x, frame.top), Offset(frame.center.x, frame.bottom), 6.dp.toPx())
    drawLine(Color(0xFF8A5A34), Offset(frame.left, frame.center.y), Offset(frame.right, frame.center.y), 6.dp.toPx())
    // The table with its white cloth, and two candles.
    drawRect(Color(0xFFFFFDF6), Offset(0f, size.height * 0.82f), Size(size.width, size.height * 0.18f))
    drawRect(Color(0xFFD9C48A), Offset(0f, size.height * 0.95f), Size(size.width, size.height * 0.02f))
    val unit = size.height * 0.05f
    for (i in 0..1) {
        val x = size.width * 0.74f + (i - 0.5f) * unit * 4.4f
        val table = size.height * 0.88f
        if (lit) {
            val glow = unit * (6.5f + sin(clock * 5 + i) * 0.4f)
            drawCircle(Brush.radialGradient(listOf(Color(0x88FFD36B), Color(0x00FFD36B)), Offset(x, table - unit * 9), glow), glow, Offset(x, table - unit * 9))
        }
        drawOval(Color(0xFFAEB6C1), Offset(x - unit * 1.5f, table - unit * 0.6f), Size(unit * 3, unit * 1.2f))
        drawRect(Color(0xFFC6CDD6), Offset(x - unit * 0.3f, table - unit * 3), Size(unit * 0.6f, unit * 3))
        drawRoundRect(Color(0xFFAEB6C1), Offset(x - unit * 0.9f, table - unit * 3.6f), Size(unit * 1.8f, unit * 0.9f), CornerRadius(unit * 0.3f))
        drawRoundRect(Color(0xFFFFF8E6), Offset(x - unit * 0.5f, table - unit * 7.6f), Size(unit, unit * 4.2f), CornerRadius(unit * 0.2f))
        drawLine(Color(0xFF4A3B2A), Offset(x, table - unit * 7.6f), Offset(x, table - unit * 8.2f), 2.dp.toPx())
        if (lit) flame(Offset(x, table - unit * 8), unit * 2, clock + i)
    }
}
