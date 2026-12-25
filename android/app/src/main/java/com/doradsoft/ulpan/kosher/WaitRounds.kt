package com.doradsoft.ulpan.kosher

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.clock.ClockTime
import com.doradsoft.ulpan.prayer.Hand
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private val waitQuestion = Reading("מ|תי מו|תר ח|לב?", "ma|tˈaj mu|tˈaʁ χa|lˈav")
private val ateAt = Reading("א|כ|לנו עוף ב|ש|עה", "ʔa|χˈal|nu ʔˈof ba|ʃa|ʔˈa")
private val notYet = Reading("עוד לא", "ʔˈod lˈo")
private val sooner = Reading("אפ|שר כבר קו|דם", "ʔef|ʃˈaʁ kvˈaʁ kˈo|dem")
private val open = Reading("עכ|שיו מו|תר!", "ʔaχ|ʃˈav mu|tˈaʁ")
private val rinseQuestion = Reading("מה עו|שים לפ|ני ב|שר?", "mˈa ʔo|sˈim lif|nˈej ba|sˈaʁ")
private val rinseFirst = Reading("קו|דם קי|נו|ח ו|ה|ד|חה", "kˈo|dem ki|nˈu|aχ ve|ha|da|χˈa")

/** After meat at [start] minutes of the day, the player turns the clock forward until milk is allowed by the [custom], and the refrigerator opens. */
internal class WaitRound(val custom: Custom, val start: Int, private val step: Int) : Challenge {
    private fun clock(minutes: Int) = ClockTime(minutes % 720)
    private val story = ateAt + clock(start).reading()
    override val question = waitQuestion
    override val source = "סובבו את המחוג קדימה מהארוחה הבשרית"
    override val autoReadings get() = listOf(story, custom.reading)
    override val readings get() = listOf(story, custom.reading)
    override val completionReading get() = open
    override val missReading get() = if (waited < custom.hours * 60) notYet else sooner
    override val varietyKey get() = "$custom$start"
    override val hint = TimedHint(8000)
    override val minimumHeight = 640.dp
    override val progressValue get() = attempts

    /** Minutes since the meal. */
    internal var waited by mutableIntStateOf(0)
        private set
    private var attempts by mutableIntStateOf(0)

    internal fun turn(to: Int) {
        hint.dismiss()
        waited = ((to.toFloat() / step).roundToInt() * step).coerceIn(0, 11 * 60)
    }

    /** The refrigerator is tried. */
    internal fun check(): Boolean = waited == custom.hours * 60

    override fun onNumber(index: Int): Boolean? {
        turn((index + 1) * 60)
        return if (check()) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(listOf("chicken", "milk_carton", "cheese", "yogurt"))
        val shown = if (solved) custom.hours * 60 else waited
        val door by animateFloatAsState(if (solved) 1f else 0f, tween(900), label = "fridge")
        var spin by remember { mutableFloatStateOf(0f) }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(8.dp)) {
                Row(Modifier.weight(1f).fillMaxHeight().background(Color.White, RoundedCornerShape(16.dp)).border(2.dp, Color(0xFFDFD5BF), RoundedCornerShape(16.dp)).answerClick(onPreview = { reader.preview(story) }) { reader.preview(story) }
                    .padding(8.dp).testTag("story"), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    Image(pictures.getValue("chicken"), null, Modifier.size(46.dp))
                    Line(story.text, 17.sp, Modifier.weight(1f), lines = 3)
                }
                Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFFE36B), RoundedCornerShape(16.dp)).answerClick(onPreview = { reader.preview(custom.reading) }) { reader.preview(custom.reading) }
                    .padding(8.dp).testTag("custom"), Alignment.Center) { Line(custom.reading.text, 17.sp, lines = 3) }
            }
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val wide = maxWidth > 620.dp
                val dial = if (wide) minOf(maxHeight, maxWidth * 0.5f) else minOf(maxWidth, maxHeight * 0.62f)
                val both = Modifier.fillMaxSize()
                @Composable
                fun face() = Dial(start, shown, solved, if (hint.visible && !solved) custom.hours * 60 else null, Modifier.size(dial).testTag("dial").semantics { contentDescription = clock(start + shown).reading().text }
                    .teaches("dial", !solved) { size -> around(Offset(size.width / 2, size.height / 2), size.width * 0.36f, -90f, 30f) }
                    .pointerInput(solved) {
                        if (!solved) detectDragGestures(onDragStart = { spin = waited.toFloat() }, onDragEnd = {
                            if (waited > 0) if (check()) answer(true) else answer(false)
                        }) { change, _ ->
                            change.consume()
                            fun angle(at: Offset) = atan2(at.y - size.height / 2f, at.x - size.width / 2f)
                            var by = Math.toDegrees((angle(change.position) - angle(change.previousPosition)).toDouble()).toFloat()
                            if (by > 180) by -= 360
                            if (by < -180) by += 360
                            spin = (spin + by * 2).coerceIn(0f, 660f)
                            turn(spin.roundToInt())
                        }
                    })
                @Composable
                fun fridge(modifier: Modifier) = Fridge(door, pictures, modifier)
                if (wide) Row(both, Arrangement.spacedBy(30.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                    face()
                    Column(Modifier.width(300.dp).fillMaxHeight(), Arrangement.spacedBy(10.dp)) {
                        fridge(Modifier.fillMaxWidth().weight(1f))
                        if (!solved) Buttons(reader, answer)
                    }
                } else Column(both, Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
                    face()
                    Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                        fridge(Modifier.weight(1f).fillMaxHeight())
                        if (!solved) Buttons(reader, answer, Modifier.weight(1f))
                    }
                }
            }
        }
    }

    /** Small steps, and a try of the door. */
    @Composable
    private fun Buttons(reader: BoardReader<Reading>, answer: (Boolean) -> Unit, modifier: Modifier = Modifier) = Row(modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        for (by in listOf(step, -step)) Pressable(Modifier.weight(1f).height(62.dp), if (hint.visible && by > 0 == waited < custom.hours * 60) Color(0xFFE79D13) else Color(0xFF2F78C8), Color(0x55000000),
            tag = if (by > 0) "later" else "earlier", onClick = {
                turn(waited + by)
                if (check()) answer(true) else reader.preview(clock(start + waited).reading())
            }, onPreview = { reader.preview(clock(start + (waited + by).coerceAtLeast(0)).reading()) }) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { Line(if (by > 0) "+" else "−", 32.sp, color = Color.White, lines = 1) }
        }
    }
}

/** An analog clock. Every hour since the meal is one more slice. */
@Composable
private fun Dial(start: Int, waited: Int, solved: Boolean, goal: Int?, modifier: Modifier) = BoxWithConstraints(modifier, Alignment.Center) {
    val r = maxWidth / 2
    Canvas(Modifier.fillMaxSize()) {
        val radius = size.width / 2
        drawCircle(Color(0xFF126558), radius)
        drawCircle(Color(0xFFFFFDF6), radius * 0.93f)
        val from = start / 2f - 90
        val ring = radius * 0.6f
        fun slice(minutes: Float, sweep: Float, color: Color) = drawArc(color, from + minutes / 2, sweep, true, Offset(center.x - ring, center.y - ring), Size(ring * 2, ring * 2))
        for (part in 0 until (waited + 59) / 60) slice(part * 60f, minOf(60, waited - part * 60) / 2f, if (solved) Color(if (part % 2 == 0) 0xFF8FD6A0 else 0xFFA9E2B6) else Color(if (part % 2 == 0) 0xFFFFD98A else 0xFFFFE8B8))
        for (i in 0 until 60) {
            val a = i * PI.toFloat() / 30
            val inner = if (i % 5 == 0) 0.85f else 0.89f
            drawLine(Color(0xFF133F39), center + Offset(sin(a), -cos(a)) * (radius * inner), center + Offset(sin(a), -cos(a)) * (radius * 0.92f), (if (i % 5 == 0) 3 else 1).dp.toPx())
        }
        fun hand(minutes: Float, turn: Float, length: Float, wide: Float, color: Color) {
            val a = minutes / turn * 2 * PI.toFloat()
            drawLine(color, center, center + Offset(sin(a), -cos(a)) * (radius * length), radius * wide, StrokeCap.Round)
        }
        if (goal != null) hand((start + goal).toFloat(), 720f, 0.56f, 0.07f, Color(0x88E79D13))
        hand(start.toFloat(), 720f, 0.5f, 0.03f, Color(0xFFD8443C))
        hand((start + waited).toFloat(), 60f, 0.8f, 0.025f, Color(0xFF7C8794))
        hand((start + waited).toFloat(), 720f, 0.52f, 0.07f, Color(0xFF133F39))
        drawCircle(Color(0xFFE79D13), radius * 0.06f)
    }
    for (n in 1..12) {
        val a = n * PI.toFloat() / 6
        Line("$n", if (r > 130.dp) 22.sp else 17.sp, Modifier.absoluteOffset(x = r * 0.73f * sin(a), y = -r * 0.73f * cos(a)), lines = 1)
    }
}

/** A refrigerator with milk foods behind its door. */
@Composable
private fun Fridge(open: Float, pictures: Map<String, ImageBitmap>, modifier: Modifier) = BoxWithConstraints(modifier, Alignment.Center) {
    val height = minOf(maxHeight, maxWidth * 1.35f)
    Box(Modifier.size(height * 0.72f, height).clip(RoundedCornerShape(14.dp)).background(Color(0xFFB9CBD6)).padding(6.dp)) {
        Column(Modifier.fillMaxSize().background(Color(0xFFF4FBFF), RoundedCornerShape(9.dp)).padding(6.dp), Arrangement.SpaceEvenly, Alignment.CenterHorizontally) {
            Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp), Alignment.Bottom) { for (name in listOf("milk_carton", "yogurt")) Image(pictures.getValue(name), null, Modifier.weight(1f, fill = false).fillMaxHeight().padding(4.dp)) }
            Box(Modifier.fillMaxWidth().height(4.dp).background(Color(0xFFB9CBD6)))
            Image(pictures.getValue("cheese"), null, Modifier.weight(1f).padding(6.dp))
        }
        Canvas(Modifier.fillMaxSize().graphicsLayer {
            transformOrigin = TransformOrigin(1f, 0.5f)
            scaleX = 1f - 0.9f * open
        }) {
            drawRoundRect(Color(0xFF3B82D6), cornerRadius = CornerRadius(9.dp.toPx()))
            drawRoundRect(Color(0xFF6BA4E6), Offset(size.width * 0.08f, size.height * 0.05f), Size(size.width * 0.84f, size.height * 0.9f), CornerRadius(8.dp.toPx()), Stroke(3.dp.toPx()))
            drawRoundRect(Color(0xFFEAF3FC), Offset(size.width * 0.12f, size.height * 0.3f), Size(size.width * 0.07f, size.height * 0.26f), CornerRadius(5.dp.toPx()))
            // A lock until the time comes.
            val w = size.width * 0.2f
            val top = size.height * 0.46f
            drawArc(Color(0xFFDCE5EC), 180f, 180f, false, Offset(center.x - w * 0.32f, top - w * 0.42f), Size(w * 0.64f, w * 0.84f), style = Stroke(w * 0.14f))
            drawRoundRect(Color(0xFFFFC93C), Offset(center.x - w / 2, top), Size(w, w * 0.8f), CornerRadius(w * 0.12f))
            drawCircle(Color(0xFF7A5A12), w * 0.1f, Offset(center.x, top + w * 0.36f))
        }
    }
}

/** What the boy gets after milk. */
internal enum class Bite(val picture: String, val reading: Reading) {
    WATER("item_bottle", Reading("מ|ים לש|טוף", "mˈa|jim liʃ|tˈof")),
    BREAD("bread", Reading("ל|חם ל|ק|נ|ח", "lˈe|χem le|ka|nˈe|aχ")),
    CHICKEN("chicken", Reading("עוף", "ʔˈof")),
}

/** After milk a boy has a white moustache. Bread and water clean his mouth, and then he may eat meat. */
internal class RinseRound(random: Random) : Challenge {
    val cards = Bite.entries.shuffled(random)
    override val question = rinseQuestion
    override val source = "אחרי חלב וגבינה רכה. אחרי גבינה קשה יש מנהג להמתין"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = cards.map { it.reading }
    override val completionReading get() = open
    override val missReading get() = rinseFirst
    override val varietyKey get() = "rinse$cards"
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = given.size

    internal var given by mutableStateOf(emptyList<Bite>())
        private set
    private var attempt by mutableIntStateOf(0)

    internal fun give(bite: Bite): Boolean? {
        if (bite in given) return null
        hint.dismiss()
        if (bite == Bite.CHICKEN && given.size < 2) {
            attempt++
            return false
        }
        given = given + bite
        return if (bite == Bite.CHICKEN) true else null
    }

    override fun onNumber(index: Int): Boolean? = cards.getOrNull(index)?.let(::give)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(cards.map { it.picture } + listOf("milk_boy", "clean_boy", "milk_carton"))
        val places = remember { mutableStateMapOf<Unit, Rect>() }
        var over by remember { mutableStateOf(false) }
        val shake = rememberShake(attempt)
        val clean by animateFloatAsState(if (solved) 1f else given.count { it != Bite.CHICKEN } / 2f, tween(600), label = "moustache")
        fun offer(bite: Bite) {
            if (solved) return
            val result = give(bite)
            if (result == null) reader.preview(bite.reading)
            result?.let(answer)
        }
        val next = if (hint.visible) cards.firstOrNull { it !in given && (it != Bite.CHICKEN || given.size == 2) } else null
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFFFFF1D2), Color(0xFFF3D9A8)))).border(if (over) 5.dp else 0.dp, if (over) Color(0xFFE79D13) else Color.Transparent, RoundedCornerShape(24.dp))
                .onGloballyPositioned { places[Unit] = it.boundsInRoot() }.testTag("boy"), Alignment.Center) {
                Box(Modifier.fillMaxSize(0.82f)) {
                    Image(pictures.getValue("clean_boy"), null, Modifier.fillMaxSize())
                    Image(pictures.getValue("milk_boy"), null, Modifier.fillMaxSize().graphicsLayer { alpha = 1 - clean })
                }
                Image(pictures.getValue(if (solved) "chicken" else "milk_carton"), null, Modifier.align(Alignment.BottomEnd).padding(14.dp).size(96.dp))
            }
            if (!solved) Hand(cards.indices.toList(), { cards[it] !in given }, 112.dp, 3) { i, modifier ->
                val bite = cards[i]
                DragCard("bite-$bite", bite.reading, next == bite, if (bite == Bite.CHICKEN) shake.value else 0f, places, reader, { over = it != null }, { offer(bite) }, { offer(bite) }, modifier) {
                    Column(Modifier.fillMaxSize().padding(4.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                        Image(pictures.getValue(bite.picture), null, Modifier.weight(1f))
                        Line(bite.reading.text, 16.sp, lines = 1)
                    }
                }
            }
        }
    }
}
