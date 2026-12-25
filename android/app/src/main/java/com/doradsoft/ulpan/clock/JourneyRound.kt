package com.doradsoft.ulpan.clock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.science.illustration
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** A journey through time has a start, a length and an end, and the player finds the missing one. Keep in sync with SwiftUI. */
internal enum class Missing(val source: String) {
    END("גררו את התמונה על קו הזמן אל שעת הסיום"),
    START("גררו את התמונה אחורה על קו הזמן אל שעת ההתחלה"),
    LENGTH("כוונו את הטיימר לזמן שעובר משעת ההתחלה עד שעת הסיום"),
}

/** One end of a story: what happens, a big picture behind and a small one in front. */
internal class Scene(val name: Reading, val back: String, val front: String)

/** Every story asks about itself, and never only about "the end". */
internal enum class Story(val start: Scene, val lengths: List<Reading>, val end: Scene, val picture: String, val asks: Map<Missing, Reading>) {
    TRAIN(Scene(Reading("ה|ר|כ|בת יו|צאת", "ha|ʁa|kˈe|vet jo|tsˈet"), "house", "train"), listOf(Reading("נו|ס|עת", "no|sˈa|ʔat")),
        Scene(Reading("ה|ר|כ|בת מ|גי|עה", "ha|ʁa|kˈe|vet ma|ɡi|ʔˈa"), "city", "train"), "train",
        mapOf(Missing.END to Reading("מ|תי ה|ר|כ|בת ת|גי|ע?", "ma|tˈaj ha|ʁa|kˈe|vet ta|ɡˈi|ʔa"),
            Missing.LENGTH to Reading("כ|מה זמן ה|ר|כ|בת נו|ס|עת?", "kˈa|ma zmˈan ha|ʁa|kˈe|vet no|sˈa|ʔat"))),
    BREAD(Scene(Reading("ה|ל|חם נכ|נס ל|ת|נור", "ha|lˈe|χem niχ|nˈas la|ta|nˈuʁ"), "flame", "dough"), listOf(Reading("נ|א|פה", "ne|ʔe|fˈe")),
        Scene(Reading("ה|ל|חם מו|כן", "ha|lˈe|χem mu|χˈan"), "sparkles", "bread"), "bread",
        mapOf(Missing.END to Reading("מ|תי ה|ל|חם יה|יה מו|כן?", "ma|tˈaj ha|lˈe|χem jih|jˈe mu|χˈan"),
            Missing.LENGTH to Reading("כ|מה זמן ה|ל|חם נ|א|פה?", "kˈa|ma zmˈan ha|lˈe|χem ne|ʔe|fˈe"))),
    RIDE(Scene(Reading("יו|צאים לר|כוב", "jo|tsʔˈim liʁ|kˈov"), "sun", "bicycle"), listOf(Reading("רוכ|בים", "ʁoχ|vˈim")),
        Scene(Reading("חוז|רים ה|בי|תה", "χoz|ʁˈim ha|bˈaj|ta"), "house", "bicycle"), "bicycle",
        mapOf(Missing.END to Reading("מ|תי חוז|רים ה|בי|תה?", "ma|tˈaj χoz|ʁˈim ha|bˈaj|ta"), Missing.LENGTH to Reading("כ|מה זמן רוכ|בים?", "kˈa|ma zmˈan ʁoχ|vˈim"))),
    MATCH(Scene(Reading("ה|מש|חק מת|חיל", "ha|mis|χˈak mat|χˈil"), "kids", "ball"), listOf(Reading("מ|ש|ח|קים", "me|sa|χa|kˈim")),
        Scene(Reading("ה|מש|חק נג|מר", "ha|mis|χˈak niɡ|mˈaʁ"), "kid_boy_lift", "ball"), "ball",
        mapOf(Missing.END to Reading("מ|תי ה|מש|חק נג|מר?", "ma|tˈaj ha|mis|χˈak niɡ|mˈaʁ"), Missing.LENGTH to Reading("כ|מה זמן מ|ש|ח|קים?", "kˈa|ma zmˈan me|sa|χa|kˈim"))),
    BOOK(Scene(Reading("מת|חי|לים לק|רוא", "mat|χi|lˈim lik|ʁˈo"), "kid_boy_sit", "book"), listOf(Reading("קו|ראים", "ko|ʁʔˈim")),
        Scene(Reading("מ|סיי|מים לק|רוא", "me|saj|mˈim lik|ʁˈo"), "kid_boy_wave", "book"), "book",
        mapOf(Missing.END to Reading("מ|תי מ|סיי|מים לק|רוא?", "ma|tˈaj me|saj|mˈim lik|ʁˈo"), Missing.LENGTH to Reading("כ|מה זמן קו|ראים?", "kˈa|ma zmˈan ko|ʁʔˈim"))),
    CANDLES(Scene(Reading("מת|חי|לים ל|הת|כו|נן", "mat|χi|lˈim le|hit|ko|nˈen"), "candles", "broom"), listOf(Reading("מת|כו|נ|נים", "mit|ko|ne|nˈim")),
        Scene(Reading("מד|לי|קים נ|רות", "mad|li|kˈim ne|ʁˈot"), "candles_lit", "challah"), "candle",
        mapOf(Missing.START to Reading("מ|תי מת|חי|לים ל|הת|כו|נן?", "ma|tˈaj mat|χi|lˈim le|hit|ko|nˈen"))),
    WAIT(Scene(Reading("מ|גי|עים ל|ת|ח|נה", "ma|ɡi|ʔˈim la|ta|χa|nˈa"), "kid_friend", "suitcase"), listOf(Reading("מ|ח|כים", "me|χa|kˈim")),
        Scene(Reading("ה|ר|כ|בת יו|צאת", "ha|ʁa|kˈe|vet jo|tsˈet"), "train", "suitcase"), "train",
        mapOf(Missing.LENGTH to Reading("כ|מה זמן מ|ח|כים ל|ר|כ|בת?", "kˈa|ma zmˈan me|χa|kˈim la|ʁa|kˈe|vet"))),
    ERRAND(Scene(Reading("יו|צאים מ|ה|ב|ית", "jo|tsʔˈim me|ha|bˈa|jit"), "house", "car"), listOf(Reading("נוס|עים", "nos|ʔˈim"), Reading("קו|נים", "ko|nˈim")),
        Scene(Reading("מ|סיי|מים לק|נות", "me|saj|mˈim lik|nˈot"), "car", "basket"), "car",
        mapOf(Missing.END to Reading("מ|תי מ|סיי|מים לק|נות?", "ma|tˈaj me|saj|mˈim lik|nˈot"))),
}

private val hourWord = Reading("ש|עה", "ʃa|ʔˈa")
private val lengthWords = mapOf(
    15 to Reading("ר|בע ש|עה", "ʁˈe|va ʃa|ʔˈa"), 30 to Reading("ח|צי ש|עה", "χa|tsˈi ʃa|ʔˈa"),
    45 to Reading("שלו|שת רב|עי ש|עה", "ʃlˈo|ʃet ʁiv|ʔˈej ʃa|ʔˈa"), 60 to hourWord,
    75 to Reading("ש|עה ו|ר|בע", "ʃa|ʔˈa va|ʁˈe|va"), 90 to Reading("ש|עה ו|ח|צי", "ʃa|ʔˈa va|χˈe|tsi"),
    120 to Reading("ש|ע|תיים", "ʃe|ʔa|tˈajim"), 150 to Reading("ש|ע|תיים ו|ח|צי", "ʃe|ʔa|tˈajim va|χˈe|tsi"), 180 to Reading("ש|לוש ש|עות", "ʃa|lˈoʃ ʃa|ʔˈot"),
)

private val signs = mapOf(Story.WAIT to Reading("ר|כ|בת ל|חי|פה", "ʁa|kˈe|vet le|χˈej|fa"), Story.TRAIN to Reading("ר|כ|בת ל|אש|דוד", "ʁa|kˈe|vet le|ʔaʃ|dˈod"))

/** A length of time in words. */
internal fun lengthOfTime(minutes: Int): Reading = lengthWords[minutes] ?: run {
    val (spelling, sound) = clockNumber(minutes % 60)
    when (minutes / 60) {
        0 -> Reading("$spelling ד|קות", "$sound da|kˈot")
        1 -> Reading("ש|עה ו|$spelling ד|קות", "ʃa|ʔˈa ve|$sound da|kˈot")
        else -> Reading("ש|ע|תיים ו|$spelling ד|קות", "ʃe|ʔa|tˈajim ve|$sound da|kˈot")
    }
}

/** The colors of the time that passes. A story with two lengths uses both. */
internal val timeColors = listOf(Color(0xFFF2B33D), Color(0xFF63B7A4))

internal fun journeyRounds(level: Difficulty, random: Random): List<Challenge> {
    val stories = listOf(Story.TRAIN, Story.BREAD, Story.RIDE, Story.MATCH, Story.BOOK).shuffled(random)
    fun one(missing: Missing, story: Story, start: Int, lengths: List<Int>, step: Int, full: Boolean = false) =
        JourneyRound(missing, story, start, lengths, step, full, lead = if (step == 5) 0 else random.nextInt(0, 2))
    fun hour(from: Int, to: Int) = random.nextInt(from, to + 1) * 60
    return when (level) {
        Difficulty.LITTLE -> {
            val lengths = listOf(30, 90, 120).shuffled(random)
            listOf(one(Missing.END, stories[0], hour(8, 11), listOf(60), 30), one(Missing.LENGTH, stories[1], hour(14, 16), listOf(lengths[0]), 30),
                one(Missing.END, stories[2], hour(8, 10) + 30, listOf(lengths[1]), 30), one(Missing.LENGTH, stories[3], hour(14, 15) + 30, listOf(lengths[2]), 30),
                one(Missing.END, stories[4], hour(15, 16), listOf(30), 30))
        }
        Difficulty.BIG -> {
            val candles = hour(16, 18) + listOf(15, 30, 45).random(random)
            val getReady = listOf(45, 75, 90).random(random)
            listOf(one(Missing.END, stories[0], hour(8, 11) + 45, listOf(30), 15), one(Missing.LENGTH, stories[1], hour(14, 16) + 15, listOf(listOf(45, 75).random(random)), 15),
                one(Missing.START, Story.CANDLES, candles - getReady, listOf(getReady), 15),
                one(Missing.LENGTH, stories[2], hour(9, 11) + 45, listOf(listOf(30, 90).random(random)), 15),
                one(Missing.END, stories[3], hour(14, 16) + 30, listOf(listOf(45, 75).random(random)), 15))
        }
        else -> {
            fun five(from: Int, to: Int) = random.nextInt(from / 5, to / 5 + 1) * 5
            listOf(one(Missing.LENGTH, Story.WAIT, hour(14, 18) + five(40, 55), listOf(five(20, 35)), 5, true),
                one(Missing.END, Story.TRAIN, 23 * 60 + five(35, 50), listOf(five(30, 50)), 5, true),
                one(Missing.START, Story.CANDLES, hour(16, 17) + five(5, 25), listOf(five(35, 55)), 5, true),
                one(Missing.END, Story.ERRAND, hour(14, 17) + five(5, 25), listOf(five(15, 25), five(30, 40)), 5, true),
                one(Missing.LENGTH, stories.last { it != Story.TRAIN }, hour(12, 16) + five(25, 50), listOf(five(65, 85)), 5, true))
        }
    }
}

internal class JourneyRound(
    val missing: Missing, val story: Story, val start: Int, val lengths: List<Int>, val step: Int, private val full: Boolean, lead: Int = 0,
) : Challenge {
    val total = lengths.sum()
    val end = start + total
    /** The stretch of time on the board, in whole hours. The answer is not always near its edge. */
    val from = ((start - 1) / 60 - lead) * 60
    val to = maxOf(end / 60 + 1, from / 60 + 2) * 60

    private fun clock(minutes: Int) = DayTime(minutes.mod(1440), full)
    /** What happens at an end and when, as one short sentence. The missing one is asked instead. */
    internal fun told(end: Boolean): Reading =
        if (missing == if (end) Missing.END else Missing.START) question else (if (end) story.end else story.start).name + clock(if (end) this.end else start).moment()
    /** What fills the time between the ends, with every known length. */
    internal val passing = story.lengths.mapIndexed { i, name -> if (missing == Missing.LENGTH) name else name + lengthOfTime(lengths[i]) }

    override val question = story.asks.getValue(missing)
    override val source = missing.source
    /** Trains of the older players leave from a real station, with its sign. */
    val sign = signs[story].takeIf { full }
    /** The question is followed by the two things that are known. A tap on a picture reads it again. */
    override val autoReadings = when (missing) {
        Missing.END -> listOf(told(end = false)) + passing
        Missing.START -> listOf(told(end = true)) + passing
        Missing.LENGTH -> listOf(told(end = false), told(end = true))
    }
    override val completionReading get() = when (missing) {
        Missing.END -> clock(end).reading()
        Missing.START -> clock(start).reading()
        Missing.LENGTH -> lengthOfTime(total)
    }
    override val varietyKey get() = "$missing:$story:$start:$total"
    override val hint = TimedHint(4200)
    override val minimumHeight = 600.dp

    internal val anchor = if (missing == Missing.START) end else start
    internal val goal = if (missing == Missing.START) start else end

    /** Where the picture stands on the line of time, in minutes. */
    internal var at by mutableIntStateOf(anchor)
        private set
    /** The length on the timer, in minutes. */
    internal var timer by mutableIntStateOf(0)
        private set

    /** Turns the hours or the minutes of the timer. It is done by itself at the right length. */
    internal fun turn(hours: Boolean, by: Int): Boolean? {
        hint.dismiss()
        timer = if (hours) (timer / 60 + by).mod(TIMER_HOURS) * 60 + timer % 60 else timer / 60 * 60 + (timer % 60 + by * step).mod(60)
        return true.takeIf { timer == total }
    }

    /** Which arrow is the short way: 1, -1, or 0 when this part is right. */
    internal fun way(hours: Boolean): Int {
        val span = if (hours) TIMER_HOURS else 60 / step
        val up = (if (hours) total / 60 - timer / 60 else (total % 60 - timer % 60) / step).mod(span)
        return if (up == 0) 0 else if (up <= span / 2) 1 else -1
    }

    /** The picture is held over a time, which is rounded to a mark of the line. */
    internal fun hold(minutes: Float) {
        hint.dismiss()
        at = ((minutes / step).roundToInt() * step).coerceIn(from, to)
    }

    /** The picture was let go. Leaving it where it began is not an answer. */
    internal fun drop(): Boolean? = when (at) {
        anchor -> null
        else -> at == goal
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val timed = missing == Missing.LENGTH && !solved
        val controls = @Composable { Timer { hours, by -> turn(hours, by)?.let(answer) } }
        val road = @Composable { modifier: Modifier ->
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { Road(solved, reader, answer, modifier) }
        }
        val told = @Composable { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { Strip(solved, reader) } }
        BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp)) {
            // A wide screen has too little height for the story, the road and the timer.
            if (missing == Missing.LENGTH && maxWidth > 560.dp) Row(Modifier.fillMaxSize(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(0.45f), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) {
                    told()
                    if (timed) controls()
                }
                road(Modifier.weight(0.55f).fillMaxHeight())
            } else Column(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                told()
                road(Modifier.fillMaxWidth().weight(1f))
                if (timed) controls()
            }
        }
    }

    /** A kitchen timer for the length, with arrows above and below its hours and its minutes. */
    @Composable
    private fun Timer(press: (Boolean, Int) -> Unit) {
        val move by rememberUpdatedState(press)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.width(300.dp), Arrangement.spacedBy(4.dp)) {
                for (way in listOf(1, 0, -1)) if (way == 0) {
                    Row(Modifier.fillMaxWidth().height(82.dp).background(Color(0xFF3E4756), RoundedCornerShape(18.dp)).padding(6.dp)
                        .background(Color(0xFF12161F), RoundedCornerShape(13.dp)).testTag("timer")
                        .semantics { stateDescription = "%d:%02d".format(timer / 60, timer % 60) }, verticalAlignment = Alignment.CenterVertically) {
                        for (hours in listOf(true, false)) {
                            val shown = if (hours) listOf(timer / 60) else listOf(timer % 60 / 10, timer % 60 % 10)
                            Column(Modifier.weight(1f).fillMaxHeight().pointerInput(hours) {
                                var moved = 0f
                                detectVerticalDragGestures(onDragStart = { moved = 0f }) { change, by ->
                                    change.consume()
                                    moved += by
                                    if (abs(moved) > 26.dp.toPx()) {
                                        move(hours, if (moved < 0) 1 else -1)
                                        moved = 0f
                                    }
                                }
                            }, Arrangement.Center, Alignment.CenterHorizontally) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    for (digit in shown) Canvas(Modifier.size(24.dp, 40.dp)) { segments(Segments.of(digit), if (hours) HourLight else MinuteLight) }
                                }
                                Text(if (hours) "שעות" else "דקות", color = Color.White, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 18.sp)
                            }
                        }
                    }
                } else Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                    for (hours in listOf(true, false)) TimeArrow(hours, way, hint.visible && way(hours) == way, Modifier.weight(1f).height(44.dp)) { press(hours, way) }
                }
            }
        }
    }

    /**
     * The story in two pictures, with the time that passes between them. Every picture has its [time], and the missing thing is a question mark.
     * The road runs from left to right and so does its story, and the clock with hands follows the Hebrew.
     */
    @Composable
    internal fun Strip(
        solved: Boolean, reader: BoardReader<Reading>, passed: Reading? = null, time: @Composable (Int) -> Unit = { SmallClock(clock(it), 104.dp, Modifier) },
    ) {
        val shape = RoundedCornerShape(18.dp)
        val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().clip(shape).background(Paper).border(2.dp, Color(0xFFE79D13), shape).testTag("story"), horizontalAlignment = Alignment.CenterHorizontally) {
            if (sign != null) Text(sign.text, Modifier.fillMaxWidth().background(Color(0xFF2F62B0))
                .answerClick(onPreview = { reader.preview(sign) }) { reader.preview(sign) }.testTag("sign"), color = Color.White, fontFamily = Body,
                fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, lineHeight = 25.sp, textAlign = TextAlign.Center, maxLines = 1)
            Row(Modifier.fillMaxWidth().padding(8.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                Side(false, ltr, solved, reader, Modifier.weight(1.2f), time)
                Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
                    story.lengths.forEachIndexed { i, name ->
                        val open = missing == Missing.LENGTH && !solved
                        val length = if (open) passed else lengthOfTime(lengths[i]).takeIf { missing != Missing.LENGTH || lengths.size > 1 } ?: lengthOfTime(total)
                        val color = timeColors[i]
                        if (missing != Missing.LENGTH || i == 0) Column(Modifier.fillMaxWidth().answerClick(onPreview = { reader.preview(passing[i]) }) { reader.preview(passing[i]) }.testTag("passing-$i"),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Label(name.text, Ink, 17)
                            Canvas(Modifier.fillMaxWidth().height(18.dp)) { passes(color, ltr) }
                            Label(length?.text ?: "?", if (missing == Missing.LENGTH) Color(0xFFB53A24) else Ink, if (length == null) 32 else 18)
                        }
                    }
                }
                Side(true, ltr, solved, reader, Modifier.weight(1.2f), time)
            }
        }
    }

    @Composable
    private fun Label(text: String, color: Color, size: Int) = Text(text, color = color, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = size.sp,
        lineHeight = (size + 2).sp, textAlign = TextAlign.Center, maxLines = 2)

    /** One end of the story, with a clock or a question mark under its picture. */
    @Composable
    private fun Side(end: Boolean, ltr: Boolean, solved: Boolean, reader: BoardReader<Reading>, modifier: Modifier, time: @Composable (Int) -> Unit) {
        val scene = if (end) story.end else story.start
        val open = missing == if (end) Missing.END else Missing.START
        val pictures = rememberPictures(listOf(scene.back, scene.front))
        Column(modifier.answerClick(onPreview = { reader.preview(told(end)) }) { reader.preview(told(end)) }.testTag(if (end) "end" else "start"),
            Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally) {
            Box(Modifier.size(104.dp, 62.dp)) {
                for ((name, side, place) in listOf(Triple(scene.back, 62.dp, Alignment.TopStart), Triple(scene.front, 48.dp, Alignment.BottomEnd)))
                    Image(pictures.getValue(name), null, Modifier.align(place).size(side).graphicsLayer { scaleX = if (ltr && name in movers) -1f else 1f })
            }
            Label(scene.name.text, Ink, 16)
            if (open && !solved) Box(Modifier.size(104.dp, 42.dp).background(Color(0xFFFFE9E2), RoundedCornerShape(9.dp)).border(2.dp, Color(0xFFB53A24), RoundedCornerShape(9.dp)).testTag("missing"),
                Alignment.Center) { Label("?", Color(0xFFB53A24), 30) }
            else CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { time(if (end) this@JourneyRound.end else start) }
        }
    }

    @Composable
    private fun Road(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit, modifier: Modifier) {
        val assets = LocalContext.current.assets
        val image = remember { checkNotNull(assets.illustration("object_${story.picture}")) { story.picture } }
        val shake = remember { Animatable(0f) }
        var misses by remember { mutableIntStateOf(0) }
        // A wrong time shakes the picture.
        LaunchedEffect(misses) {
            if (misses > 0) {
                shake.snapTo(1f)
                shake.animateTo(0f, tween(500))
            }
        }
        // The picture waits for the timer, and then travels the whole way.
        val now = if (solved) goal else at
        val place by animateFloatAsState(now.toFloat(), tween(if (missing == Missing.LENGTH) 1200 else 90), label = "place")
        val timed by animateFloatAsState(timer.toFloat(), tween(300), label = "timed")
        fun give(done: Boolean?) {
            if (done == false) misses++
            done?.let(answer)
        }
        BoxWithConstraints(modifier.clip(RoundedCornerShape(26.dp)).testTag("road").semantics { stateDescription = clock(now).text }) {
            val margin = 34.dp
            val road = maxWidth - margin * 2
            val y = maxHeight * 0.72f
            fun x(minutes: Float): Dp = margin + road * ((minutes - from) / (to - from))
            Canvas(Modifier.fillMaxSize().teaches("time", !solved && missing != Missing.LENGTH) { size ->
                val edge = size.width * (margin / maxWidth)
                val at = Offset(edge + (size.width - 2 * edge) * (anchor - from) / (to - from), size.height * 0.62f)
                listOf(at, at + Offset(size.width * if (goal > anchor) 0.2f else -0.2f, 0f))
            }.pointerInput(solved) {
                if (solved || missing == Missing.LENGTH) return@pointerInput
                fun time(px: Float) = from + (px - margin.toPx()) / road.toPx() * (to - from)
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    hold(time(down.position.x))
                    val ended = horizontalDrag(down.id) { change ->
                        hold(time(change.position.x))
                        change.consume()
                    }
                    if (ended) give(drop())
                }
            }) {
                view(place.mod(1440f))
                val line = y.toPx()
                drawRect(if (place.mod(1440f) in 360f..1140f) Color(0xFF7DB95B) else Color(0xFF3B5A41), Offset(0f, line), Size(size.width, size.height - line))
                drawRect(Color(0xFF5B6472), Offset(0f, line), Size(size.width, 30.dp.toPx()))
                // The time that passes is a band on the road.
                val runs = when {
                    lengths.size > 1 && solved -> lengths.map(Int::toFloat).zip(timeColors)
                    // The youngest players see how far the length on the timer goes.
                    missing == Missing.LENGTH && !solved -> listOf((if (step == 30) minOf(timed, (to - start).toFloat()) else 0f) to timeColors[0])
                    else -> listOf(place - anchor to timeColors[0])
                }
                fun band(a: Float, b: Float, color: Color) = drawRoundRect(color, Offset(x(minOf(a, b)).toPx(), line + 4.dp.toPx()),
                    Size((x(maxOf(a, b)) - x(minOf(a, b))).toPx(), 22.dp.toPx()), CornerRadius(5.dp.toPx()))
                var walked = anchor.toFloat()
                for ((length, color) in runs) {
                    band(walked, walked + length, color)
                    walked += length
                }
                if (hint.visible) drawRoundRect(Color(0xFFFFE08A), Offset(x(start.toFloat()).toPx(), line + 4.dp.toPx()),
                    Size((x(end.toFloat()) - x(start.toFloat())).toPx(), 22.dp.toPx()), CornerRadius(5.dp.toPx()), style = Stroke(4.dp.toPx()))
                for (minutes in from..to step step) {
                    val whole = minutes % 60 == 0
                    val half = minutes % 30 == 0
                    val long = (if (whole) 14 else if (half) 10 else 6).dp.toPx()
                    val spot = x(minutes.toFloat()).toPx()
                    drawLine(Color.White, Offset(spot, line + 30.dp.toPx() - long), Offset(spot, line + 30.dp.toPx()), (if (whole) 3 else 2).dp.toPx())
                }
            }
            for (hour in from / 60..to / 60) Text(clock(hour * 60).text, Modifier.absoluteOffset(x(hour * 60f) - 34.dp, y + 32.dp).width(68.dp), color = Color.White,
                fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, textAlign = TextAlign.Center)
            // The youngest players see how much time has passed so far, and a hint shows the whole length.
            val shown = if (hint.visible) total else if (step < 30 || solved) 0 else if (missing == Missing.LENGTH) timer else abs(at - anchor)
            if (shown > 0) {
                val middle = if (hint.visible) (start + end) / 2f else anchor + (if (missing == Missing.START) -shown else shown) / 2f
                Text(lengthOfTime(shown).text, Modifier.absoluteOffset((x(middle) - 60.dp).coerceIn(4.dp, maxWidth - 124.dp), y + 54.dp).width(120.dp)
                    .background(timeColors[0], RoundedCornerShape(9.dp)).testTag("so-far"), color = Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp, lineHeight = 23.sp, textAlign = TextAlign.Center, maxLines = 1)
            }
            // The clock at the known end stays, and the other one goes with the picture.
            val clockWidth = minOf(maxWidth * 0.29f, 132.dp)
            val side = minOf(maxHeight * 0.3f, 96.dp)
            fun left(center: Dp, width: Dp) = (center - width / 2).coerceIn(4.dp, maxWidth - width - 4.dp)
            if (missing == Missing.LENGTH) Post(x(end.toFloat()), y)
            val known = if (missing == Missing.LENGTH) end else anchor
            SmallClock(clock(known), clockWidth, Modifier.absoluteOffset(left(x(known.toFloat()), clockWidth), y - side - clockWidth * 0.9f))
            if (missing == Missing.LENGTH || now != anchor) SmallClock(clock(place.roundToInt()), clockWidth,
                Modifier.absoluteOffset(left(x(place), clockWidth), y - side - clockWidth * 0.42f))
            Image(image, null, alignment = Alignment.BottomCenter, modifier = Modifier.absoluteOffset(left(x(place), side), y - side).size(side).graphicsLayer {
                translationX = sin(shake.value * 22f) * 10.dp.toPx() * shake.value
                // The pictures of the trips look to the left, so they turn to where the time goes.
                scaleX = if (story.picture in movers) -1f else 1f
            }.testTag("traveller"))
        }
    }

    /** A flag at the end of a journey. */
    @Composable
    private fun Post(x: Dp, y: Dp) {
        Canvas(Modifier.absoluteOffset(x - 1.5.dp, y - 46.dp).size(26.dp, 46.dp)) {
            drawRect(Color(0xFF7A4B26), Offset.Zero, Size(3.dp.toPx(), size.height))
            drawRect(Color(0xFFE0562C), Offset(3.dp.toPx(), 0f), Size(size.width - 3.dp.toPx(), size.height * 0.4f))
        }
    }
}

private const val TIMER_HOURS = 4

/** The pictures that look to the left. */
private val movers = setOf("train", "bicycle", "car")

/** An arrow of time, in the direction of the story. */
private fun DrawScope.passes(color: Color, ltr: Boolean) {
    val way = if (ltr) 1 else -1
    val y = size.height / 2
    val tip = if (ltr) size.width - 6.dp.toPx() else 6.dp.toPx()
    drawLine(color, Offset(size.width - tip, y), Offset(tip, y), 6.dp.toPx(), StrokeCap.Round)
    for (up in listOf(-1, 1)) drawLine(color, Offset(tip, y), Offset(tip - way * y, y + up * y * 0.8f), 6.dp.toPx(), StrokeCap.Round)
}

/** A small clock with the same digits as the alarm clock. */
@Composable
private fun SmallClock(time: DayTime, width: Dp, modifier: Modifier) {
    Canvas(modifier.size(width, width * 0.4f)) {
        drawRoundRect(Color(0xFF3E4756), cornerRadius = CornerRadius(size.height * 0.2f))
        val inset = size.height * 0.08f
        drawRoundRect(Color(0xFF12161F), Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset), CornerRadius(size.height * 0.15f))
        val wide = size.width * 0.155f
        for (slot in 0..3) {
            val left = size.width * (0.1f + 0.2f * slot + if (slot > 1) 0.045f else 0f)
            drawContext.canvas.save()
            drawContext.canvas.translate(left, size.height * 0.2f)
            digit(Size(wide, size.height * 0.6f), time.digits[slot]?.let(Segments::of).orEmpty(), if (slot < 2) HourLight else MinuteLight)
            drawContext.canvas.restore()
        }
        for (y in listOf(0.38f, 0.62f)) drawCircle(Color.White, size.height * 0.035f, Offset(size.width * 0.5f, size.height * y))
    }
}

private fun DrawScope.digit(area: Size, lit: Set<Char>, color: Color) {
    val whole = drawContext.size
    drawContext.size = area
    segments(lit, color)
    drawContext.size = whole
}
