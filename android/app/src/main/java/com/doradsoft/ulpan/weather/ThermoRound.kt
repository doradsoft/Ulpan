package com.doradsoft.ulpan.weather

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Where the thermometer hangs. Its liquid changes everything around it. */
internal enum class Place(val from: Int, val to: Int) { STREET(-15, 40), POT(0, 100), BED(35, 42) }

private val setQuestion = Reading("כ|וו|נו את ה|מד|חום", "ka|ve|nˈu ʔˈet ha|mad|χˈom")
private val freezeQuestion = Reading("הק|פי|או את ה|שלו|לית", "hak|pˈi|ʔu ʔˈet ha|ʃlu|lˈit")
private val mildQuestion = Reading("ע|שו יום נ|עים", "ʔa|sˈu jˈom na|ʔˈim")
private val hotQuestion = Reading("ע|שו יום חם", "ʔa|sˈu jˈom χˈam")
private val boilQuestion = Reading("הר|תי|חו את ה|מ|ים", "haʁ|tˈi|χu ʔˈet ha|mˈa|jim")
private val bodyQuestion = Reading("הו|רי|דו את ה|חום ל|חום גוף ר|גיל", "ho|ʁˈi|du ʔˈet ha|χˈom le|χˈom ɡˈuf ʁa|ɡˈil")
private val noonQuestion = Reading("כ|מה מ|ע|לות ב|צ|ה|ר|יים?", "kˈa|ma ma|ʔa|lˈot ba|tso|ho|ʁˈa|jim")
private val nightQuestion = Reading("כ|מה מ|ע|לות ב|לי|לה?", "kˈa|ma ma|ʔa|lˈot ba|lˈaj|la")
private val morning = Reading("ב|בו|קר:", "ba|bˈo|keʁ")
private val nightBefore = Reading("ב|לי|לה:", "ba|lˈaj|la")
private val noon = Reading("ב|צ|ה|ר|יים:", "ba|tso|ho|ʁˈa|jim")
private val warmed = Reading("עד ה|צ|ה|ר|יים הת|ח|מם", "ʔˈad ha|tso|ho|ʁˈa|jim hit|χa|mˈem")
private val cooled = Reading("עד ה|לי|לה הת|ק|רר", "ʔˈad ha|lˈaj|la hit|ka|ʁˈeʁ")
private val grandfather = Reading("א|צל ס|בא ב|א|מ|רי|קה:", "ʔˈe|tsel sˈa|ba be|ʔa|mˈe|ʁi|ka")
private val fahrenheitWord = Reading("פ|רנ|הייט", "fa|ʁen|hˈajt")
private val celsius = Reading("צל|זי|וס", "tsˈel|zi|jus")
private val frozen = Reading("ה|מ|ים ק|פאו", "ha|mˈa|jim ka|fʔˈu")
private val boils = Reading("ה|מ|ים רות|חים", "ha|mˈa|jim ʁot|χˈim")
private val feelsCold = Reading("קר", "kˈaʁ")
private val feelsMild = Reading("נ|עים", "na|ʔˈim")
private val feelsHot = Reading("חם", "χˈam")
private val warmer = Reading("חם יו|תר", "χˈam jo|tˈeʁ")
private val colder = Reading("קר יו|תר", "kˈaʁ jo|tˈeʁ")

internal fun fahrenheit(celsius: Int) = celsius * 9 / 5 + 32

/** The player moves the liquid of a thermometer, and the world around it follows: water freezes or boils, and the boy changes his clothes. */
internal class ThermoRound(
    override val question: Reading, val place: Place, val target: IntRange, val start: Int, private val done: Reading,
    val card: List<Reading> = emptyList(), val zones: Boolean = false, val both: Boolean = false, private val marked: Boolean = false,
) : Challenge {
    override val source = when {
        both -> "אותו חום בשתי שיטות: פרנהייט משמאל וצלזיוס מימין"
        place == Place.BED -> "חום גוף רגיל הוא בערך 37 מעלות"
        place == Place.POT -> "חממו את הסיר עד שהמים מבעבעים"
        marked -> "החץ מראה איפה התחלנו"
        else -> "גררו את הנוזל במדחום למעלה או למטה"
    }
    override val autoReadings get() = card
    override val readings get() = listOf(warmer, colder)
    override val completionReading get() = done
    override val varietyKey get() = "${question.text}:$target:$start"
    override val hint = TimedHint(5000)
    override val minimumHeight = 560.dp
    override val progressValue get() = moves

    internal var value by mutableIntStateOf(start)
        private set
    private var moves by mutableIntStateOf(0)
    private var adjusted = false
    internal var guidance by mutableStateOf<NumericGuidance?>(null)
        private set

    internal fun move(to: Int) {
        hint.dismiss()
        value = to.coerceIn(place.from, place.to)
        if (value != start) adjusted = true
        guidance = null
    }

    /** The liquid was let go. The round ends by itself on the right degree, and anywhere else the player only hears where it stands. */
    internal fun settle(): Boolean? {
        moves++
        if (adjusted && !zones && target.first == target.last) guidance = numericGuidance(value, target.first)
        return if (value in target) true else null
    }

    private fun feeling() = if (!zones) degrees(value) else if (value < MILD) feelsCold else if (value < HOT) feelsMild else feelsHot

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val latest by rememberUpdatedState(answer)
        val feedback = if (solved) null else guidance
        val goal = if (solved && value !in target) target.first else value
        val shown by animateFloatAsState(goal.toFloat(), spring(stiffness = 500f), label = "liquid")
        fun letGo() {
            val result = settle()
            if (result != null) latest(result) else reader.preview(feeling())
        }
        // The scale stands on the right of the scene in every direction of text.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                if (card.isNotEmpty()) Column(Modifier.background(Color(0xFFFFF7DC), RoundedCornerShape(18.dp)).border(2.dp, Color(0xFFE7B84E), RoundedCornerShape(18.dp))
                    .padding(horizontal = 18.dp, vertical = 6.dp).testTag("card"), horizontalAlignment = Alignment.CenterHorizontally) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        for (line in card) Text(line.text, Modifier.answerClick(onPreview = { reader.preview(line) }) { reader.preview(line) }, color = Ink, fontFamily = Body,
                            fontWeight = FontWeight.Bold, fontSize = 23.sp, lineHeight = 30.sp, textAlign = TextAlign.Center)
                    }
                }
                Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(8.dp)) {
                    BoxWithConstraints(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(24.dp)).testTag("scene")) {
                        val clock by rememberSceneClock()
                        when (place) {
                            Place.STREET -> Street(shown, clock)
                            Place.POT -> Stove(shown, clock)
                            Place.BED -> Bed(shown)
                        }
                    }
                    val text = rememberTextMeasurer()
                    val lit = hint.visible && !solved
                    Canvas(Modifier.width(if (both) 150.dp else 112.dp).fillMaxHeight().testTag("thermometer").semantics {
                        contentDescription = "מדחום"
                        val current = degrees(value).text
                        stateDescription = feedback?.describe(current) ?: current
                    }.teaches("thermometer", !solved, 0.5f to 0.65f, 0.5f to 0.35f, 0.5f to 0.65f).pointerInput(solved) {
                        if (!solved) awaitEachGesture {
                            fun follow(at: Offset) = move(degreeAt(at.y, size.height.toFloat()))
                            val down = awaitFirstDown()
                            down.consume()
                            follow(down.position)
                            do {
                                val event = awaitPointerEvent()
                                event.changes.forEach {
                                    follow(it.position)
                                    it.consume()
                                }
                            } while (event.changes.any { it.pressed })
                            letGo()
                        }
                    }) { thermometer(shown, lit, text) }
                }
                // Reserve space from the start so the drag scale and buttons stay put.
                if (!zones && target.first == target.last && !solved) {
                    Box(Modifier.fillMaxWidth().height(30.dp), contentAlignment = Alignment.Center) {
                        if (feedback != null) Text(feedback.text, color = Ink, fontFamily = Body,
                            fontWeight = FontWeight.Bold, fontSize = 19.sp, maxLines = 1)
                    }
                }
                if (!solved) Row(Modifier.fillMaxWidth().height(58.dp), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                    val step = if (zones || place == Place.POT) 5 else 1
                    for ((words, by, color) in listOf(Triple(colder, -step, Color(0xFF2F78C8)), Triple(warmer, step, Color(0xFFD0492F)))) {
                        val next = hint.visible && (if (by < 0) value > target.last else value < target.first)
                        Pressable(Modifier.weight(1f, fill = false).widthIn(max = 190.dp).fillMaxHeight(), if (next) Color(0xFFE79D13) else color, Color(0x55000000),
                            tag = if (by < 0) "colder" else "warmer", onClick = { move(value + by); letGo() }, onPreview = { reader.preview(words) }) {
                            Box(Modifier.fillMaxSize(), Alignment.Center) {
                                Text(words.text, color = Color.White, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun degreeAt(y: Float, height: Float) = (place.to - (y - height * TOP) / (height * (BOTTOM - TOP)) * (place.to - place.from)).roundToInt()

    private fun DrawScope.thermometer(shown: Float, lit: Boolean, text: TextMeasurer) {
        val w = size.width
        val h = size.height
        val middle = if (both) w * 0.5f else w * 0.36f
        val tube = 24.dp.toPx()
        val bulb = 23.dp.toPx()
        fun y(degree: Float) = h * (TOP + (BOTTOM - TOP) * (place.to - degree) / (place.to - place.from))
        drawRoundRect(Color.White, size = size, cornerRadius = CornerRadius(24.dp.toPx()))
        if (zones) for ((from, to, color) in listOf(Triple(place.from, MILD, Color(0xFF7FB6EA)), Triple(MILD, HOT, Color(0xFF8CCB74)), Triple(HOT, place.to, Color(0xFFF0806C))))
            drawRoundRect(color, Offset(middle + tube * 0.95f, y(to.toFloat()) + 1.dp.toPx()), Size(w - middle - tube * 0.95f - 10.dp.toPx(), y(from.toFloat()) - y(to.toFloat()) - 2.dp.toPx()), CornerRadius(8.dp.toPx()))
        drawLine(Color(0xFFB9C6D3), Offset(middle, h * TOP - tube * 0.2f), Offset(middle, h * BULB), tube + 6.dp.toPx(), StrokeCap.Round)
        drawCircle(Color(0xFFB9C6D3), bulb + 3.dp.toPx(), Offset(middle, h * BULB))
        drawLine(Color(0xFFF2F7FB), Offset(middle, h * TOP - tube * 0.2f), Offset(middle, h * BULB), tube, StrokeCap.Round)
        val color = if (place == Place.STREET) androidx.compose.ui.graphics.lerp(Color(0xFF2F78C8), Color(0xFFD9342B), ((shown + 2) / 26).coerceIn(0f, 1f)) else Color(0xFFD9342B)
        drawCircle(color, bulb, Offset(middle, h * BULB))
        drawLine(color, Offset(middle, y(shown)), Offset(middle, h * BULB), tube * 0.6f)
        drawCircle(Color.White.copy(alpha = 0.55f), bulb * 0.2f, Offset(middle - bulb * 0.4f, h * BULB - bulb * 0.35f))
        if (!zones) {
            val (small, large) = when (place) { Place.STREET -> 1 to 10; Place.POT -> 5 to 10; Place.BED -> 1 to 1 }
            val style = TextStyle(color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            for (degree in place.from..place.to) if (degree % small == 0) {
                val long = degree % large == 0
                val x = middle + tube * 0.8f
                drawLine(Color(0xFF4A5666), Offset(x, y(degree.toFloat())), Offset(x + (if (long) 12 else if (degree % 5 == 0) 9 else 5).dp.toPx(), y(degree.toFloat())), (if (long) 2.5f else 1.2f).dp.toPx())
                if (long) {
                    val label = text.measure("\u200E$degree°", style)
                    drawText(label, topLeft = Offset(x + 14.dp.toPx(), y(degree.toFloat()) - label.size.height / 2f))
                    if (both) {
                        val other = text.measure("${fahrenheit(degree)}°", style.copy(color = Color(0xFF8A4B9E)))
                        val left = middle - tube * 0.8f
                        drawLine(Color(0xFF8A4B9E), Offset(left, y(degree.toFloat())), Offset(left - 12.dp.toPx(), y(degree.toFloat())), 2.5f.dp.toPx())
                        drawText(other, topLeft = Offset(left - 14.dp.toPx() - other.size.width, y(degree.toFloat()) - other.size.height / 2f))
                    }
                }
            }
            if (both) for ((name, x, ink) in listOf(Triple("F", w * 0.14f, Color(0xFF8A4B9E)), Triple("C", w * 0.86f, Ink))) {
                val label = text.measure("°$name", style.copy(color = ink, fontSize = 18.sp))
                drawText(label, topLeft = Offset(x - label.size.width / 2f, h * BULB - label.size.height / 2f))
            }
        }
        if (marked) arrow(Color(0xFF2E8B45), Offset(middle - tube * 0.75f, y(start.toFloat())), -1)
        // Two arrows say that the liquid can be dragged.
        val grip = if (lit) Color(0xFFE79D13) else Color(0xFF6B7783)
        drawRoundRect(grip, Offset(middle - tube * 0.75f, y(shown) - 4.dp.toPx()), Size(tube * 1.5f, 8.dp.toPx()), CornerRadius(4.dp.toPx()))
        if (lit) drawRoundRect(grip, size = size, cornerRadius = CornerRadius(24.dp.toPx()), style = Stroke(4.dp.toPx()))
    }

    private fun DrawScope.arrow(color: Color, at: Offset, way: Int) {
        val r = 9.dp.toPx()
        drawPath(Path().apply {
            moveTo(at.x, at.y)
            lineTo(at.x + way * r * 1.6f, at.y - r)
            lineTo(at.x + way * r * 1.6f, at.y + r)
            close()
        }, color)
    }

    @Composable
    private fun BoxWithConstraintsScope.Street(temperature: Float, clock: Float) {
        val pictures = rememberPictures(childLayers + Wear.entries.map { it.layer } + listOf("tree_green", "tree_bare", "tree_snow", "snowman", "flower"))
        val snow = ((3 - temperature) / 4).coerceIn(0f, 1f)
        val w = maxWidth
        val h = maxHeight
        Canvas(Modifier.fillMaxSize()) {
            outdoors(((temperature + 10) / 48).coerceIn(0f, 1f), snow * 0.8f, snow, clock)
            puddle(temperature, clock)
        }
        @Composable
        fun picture(name: String, x: Dp, bottom: Dp, side: Dp, modifier: Modifier = Modifier) = Image(pictures.getValue(name), null,
            Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(x - side / 2, bottom - side).size(side).then(modifier), contentScale = ContentScale.Fit)
        val tree = minOf(h * 0.42f, w * 0.5f)
        for ((name, strength) in listOf("tree_snow" to snow, "tree_bare" to if (temperature < 12) 1 - snow else 0f, "tree_green" to if (temperature < 12) 0f else 1f)) {
            val visible by animateFloatAsState(strength, label = name)
            if (visible > 0.01f) picture(name, w * 0.17f, h * 0.74f, tree, Modifier.graphicsLayer { alpha = visible })
        }
        // The snowman melts from the thaw on.
        val left = (1 - (temperature - 1) / 7).coerceIn(0f, 1f)
        if (left > 0.05f) picture("snowman", w * 0.8f, h * 0.82f, minOf(h * 0.26f, w * 0.34f), Modifier.graphicsLayer {
            scaleY = left
            scaleX = 0.7f + 0.3f * left
            transformOrigin = TransformOrigin(0.5f, 1f)
        })
        if (temperature > 14) for (x in listOf(0.72f, 0.9f)) picture("flower", w * x, h * 0.8f, h * 0.09f, Modifier.graphicsLayer {
            rotationZ = if (temperature > 34) 60f else sin(clock + x * 9) * 5
            transformOrigin = TransformOrigin(0.5f, 1f)
        })
        val degree = temperature.roundToInt()
        val worn = when {
            degree <= 5 -> listOf(Wear.COAT, Wear.SCARF, Wear.WOOL_HAT, Wear.GLOVES, Wear.BOOTS)
            degree < MILD -> listOf(Wear.COAT)
            degree <= 19 -> listOf(Wear.SWEATER)
            degree < HOT -> emptyList()
            else -> listOf(Wear.SUNHAT, Wear.BOTTLE, Wear.SANDALS)
        }
        val tall = minOf(h * 0.5f, w * 0.72f)
        Child(pictures, if (degree < -8) "child_cold" else if (degree > 35) "child_hot" else "child_happy", worn,
            Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(w * 0.47f - tall * 300 / 840, h * 0.93f - tall).size(tall * 300 / 420, tall))
        Canvas(Modifier.fillMaxSize()) { if (temperature < 1) snowfall(clock, ((1 - temperature) / 8).coerceIn(0.25f, 1f)) }
    }

    /** Water above zero, and ice from zero down. */
    private fun DrawScope.puddle(temperature: Float, clock: Float) {
        val at = Offset(size.width * 0.62f, size.height * 0.86f)
        val area = Size(size.width * 0.36f, size.height * 0.1f)
        if (temperature > 0.5f) {
            // It dries in the heat.
            val part = (1 - (temperature - 24) / 22).coerceIn(0.35f, 1f)
            val corner = at + Offset(area.width * (1 - part) / 2, area.height * (1 - part) / 2)
            drawOval(Color(0xFF6FA9D2), corner, Size(area.width * part, area.height * part))
            val ring = clock * 0.4f % 1f
            drawOval(Color.White.copy(alpha = (1 - ring) * 0.7f), at + Offset(area.width * (0.5f - 0.3f * ring * part), area.height * (0.5f - 0.3f * ring * part)),
                Size(area.width * 0.6f * ring * part, area.height * 0.6f * ring * part), style = Stroke(2.dp.toPx()))
        } else {
            drawOval(Color(0xFFD9F0FB), at, area)
            drawOval(Color(0xFF9CCBE6), at, area, style = Stroke(3.dp.toPx()))
            for ((x, y, long) in listOf(Triple(0.25f, 0.35f, 0.2f), Triple(0.5f, 0.6f, 0.26f), Triple(0.62f, 0.25f, 0.14f)))
                drawLine(Color.White, at + Offset(area.width * x, area.height * y), at + Offset(area.width * (x + long), area.height * (y - 0.16f)), 3.dp.toPx(), StrokeCap.Round)
        }
    }

    @Composable
    private fun BoxWithConstraintsScope.Stove(temperature: Float, clock: Float) {
        val pictures = rememberPictures(listOf("pot"))
        val side = minOf(maxWidth * 0.86f, maxHeight * 0.6f)
        val high = side * 260 / 320
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Color(0xFFFBEFD9))
            drawRect(Color(0xFF59636F), Offset(0f, size.height * 0.84f), Size(size.width, size.height * 0.16f))
            val fire = 0.35f + 0.65f * temperature / 100
            for (i in -3..3) {
                val x = size.width / 2 + i * side.toPx() * 0.11f
                val tall = side.toPx() * 0.17f * fire * (0.85f + 0.15f * sin(clock * 11 + i * 2))
                drawOval(Color(0xFFFF9D2E), Offset(x - side.toPx() * 0.04f, size.height * 0.84f - tall), Size(side.toPx() * 0.08f, tall))
                drawOval(Color(0xFF4FA3F0), Offset(x - side.toPx() * 0.025f, size.height * 0.84f - tall * 0.5f), Size(side.toPx() * 0.05f, tall * 0.5f))
            }
        }
        Image(pictures.getValue("pot"), null, Modifier.align(Alignment.TopCenter).absoluteOffset(y = maxHeight * 0.76f - high).size(side, high))
        Canvas(Modifier.fillMaxSize()) {
            // The water shows through a round window in the pot.
            val r = side.toPx() * 0.24f
            val middle = Offset(size.width / 2, size.height * 0.76f - high.toPx() * 0.36f)
            drawCircle(Color(0xFF59636F), r * 1.1f, middle)
            drawCircle(Color(0xFF7CC4E8), r, middle)
            val heat = ((temperature - 40) / 60).coerceIn(0f, 1f)
            for (i in 0 until (18 * heat).toInt()) {
                val rise = (clock * (0.5f + heat) * (0.7f + 0.05f * (i % 7)) + i * 0.37f) % 1f
                val x = sin(i * 2.4f) * 0.7f * r
                val y = r * (0.72f - 1.4f * rise)
                if (x * x + y * y < r * r * 0.86f) drawCircle(Color.White.copy(alpha = 0.85f), r * (0.05f + 0.06f * heat * (1 + i % 3) / 2), middle + Offset(x, y))
            }
            val steam = ((temperature - 60) / 40).coerceIn(0f, 1f)
            if (steam > 0) for (i in 0..5) {
                val rise = (clock * 0.45f + i / 6f) % 1f
                drawCircle(Color.White.copy(alpha = steam * (1 - rise) * 0.8f), side.toPx() * (0.05f + 0.07f * rise),
                    Offset(size.width / 2 + side.toPx() * (0.09f * (i % 5 - 2) + 0.03f * sin(clock * 2 + i)), size.height * 0.76f - high.toPx() * (0.66f + 0.6f * rise)))
            }
        }
    }

    /** The boy is ill in bed, and feels better when his temperature goes back to normal. */
    @Composable
    private fun BoxWithConstraintsScope.Bed(temperature: Float) {
        val pictures = rememberPictures(childLayers + "blanket")
        val tall = minOf(maxHeight * 0.95f, maxWidth * 1.15f)
        val degree = temperature.roundToInt()
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFFDCE8F6), Color(0xFFF4EFE6))))
            drawRoundRect(Color(0xFF9C6B3F), Offset(size.width * 0.06f, size.height * 0.18f), Size(size.width * 0.88f, size.height), CornerRadius(26.dp.toPx()))
            drawRoundRect(Color.White, Offset(size.width * 0.16f, size.height * 0.26f), Size(size.width * 0.68f, size.height * 0.4f), CornerRadius(34.dp.toPx()))
        }
        Child(pictures, if (degree >= 38) "child_hot" else if (degree < 36) "child_cold" else "child_happy", emptyList(),
            Modifier.align(Alignment.TopCenter).absoluteOffset(y = maxHeight * 0.52f - tall * 0.3f).size(tall * 300 / 420, tall))
        Image(pictures.getValue("blanket"), null, Modifier.align(Alignment.BottomCenter).fillMaxWidth(0.96f).height(maxHeight * 0.4f), contentScale = ContentScale.FillBounds)
    }

    companion object {
        /** From here on the weather is pleasant, and from [HOT] on it is hot. */
        private const val MILD = 15
        private const val HOT = 28
        private const val TOP = 0.06f
        private const val BOTTOM = 0.82f
        private const val BULB = 0.9f

        fun zones(random: Random) = listOf(
            ThermoRound(freezeQuestion, Place.STREET, -15..0, 20, frozen, zones = true),
            ThermoRound(mildQuestion, Place.STREET, MILD until HOT, if (random.nextBoolean()) 2 else 36, feelsMild, zones = true),
            ThermoRound(hotQuestion, Place.STREET, HOT..40, 6, feelsHot, zones = true),
        ).shuffled(random).take(2)

        fun set(degree: Int) = ThermoRound(setQuestion, Place.STREET, degree..degree, if (degree > 15) 2 else 28, degrees(degree), card = listOf(degrees(degree)))

        /** From the morning to noon it warms, and from noon to the night it cools. */
        fun change(from: Int, by: Int): ThermoRound {
            val warms = by > 0
            val lines = listOf((if (!warms) noon else if (from < 0) nightBefore else morning) + degrees(from), (if (warms) warmed else cooled) + byDegrees(abs(by)))
            return ThermoRound(if (warms) noonQuestion else nightQuestion, Place.STREET, from + by..from + by, from, degrees(from + by), card = lines, marked = true)
        }

        fun abroad(degree: Int) = ThermoRound(setQuestion, Place.STREET, degree..degree, if (degree > 15) 4 else 26, degrees(degree) + celsius,
            card = listOf(grandfather, degrees(fahrenheit(degree)) + fahrenheitWord), both = true)

        fun boil() = ThermoRound(boilQuestion, Place.POT, 100..100, 20, boils)
        fun body() = ThermoRound(bodyQuestion, Place.BED, 37..37, 40, degrees(37))
    }
}
