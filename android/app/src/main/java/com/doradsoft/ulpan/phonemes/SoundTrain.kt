package com.doradsoft.ulpan.phonemes

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.pictures.PictureWord
import com.doradsoft.ulpan.pictures.pictureWords
import com.doradsoft.ulpan.science.illustration
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.SilentAnswer
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.writing.letterName
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** What a wagon asks of the picture that travels in it. */
internal enum class TrainRule(val question: Reading, val source: String) {
    /** The engine carries a sample, and every wagon takes a word with the same first or last sound. */
    SAME_START(Reading("ה|ע|לו ל|ר|כ|בת תמו|נות ש|מת|חי|לות ב|או|תו צליל", "ha|ʔa|lˈu la|ʁa|kˈe|vet tmu|nˈot ʃe|mat|χi|lˈot be|ʔo|tˈo tslˈil"),
        "הקשיבו לתחילת המילה"),
    SAME_END(Reading("ה|ע|לו ל|ר|כ|בת תמו|נות ש|נג|מ|רות ב|או|תו צליל", "ha|ʔa|lˈu la|ʁa|kˈe|vet tmu|nˈot ʃe|niɡ|ma|ʁˈot be|ʔo|tˈo tslˈil"),
        "הקשיבו לסוף המילה"),
    /** Every wagon has its own letter. */
    FIRST_LETTER(Reading("ה|ע|לו כל תמו|נה ל|ק|רון של ה|צליל ה|רא|שון", "ha|ʔa|lˈu kˈol tmu|nˈa la|ka|ʁˈon ʃˈel ha|tslˈil ha|ʁi|ʃˈon"),
        "באיזה צליל המילה מתחילה?"),
    LAST_LETTER(Reading("ה|ע|לו כל תמו|נה ל|ק|רון של ה|צליל ה|אח|רון", "ha|ʔa|lˈu kˈol tmu|nˈa la|ka|ʁˈon ʃˈel ha|tslˈil ha|ʔaχ|ʁˈon"),
        "באיזה צליל המילה נגמרת?"),
    /** Every wagon has a letter with its vowel. */
    SYLLABLE(Reading("ה|ע|לו כל תמו|נה ל|ק|רון של ה|צליל ה|רא|שון", "ha|ʔa|lˈu kˈol tmu|nˈa la|ka|ʁˈon ʃˈel ha|tslˈil ha|ʁi|ʃˈon"),
        "שימו לב לאות וגם לניקוד"),
    /** Every word starts with the sound that ended the one before it. */
    CHAIN(Reading("כל מי|לה מת|חי|לה ב|צליל ש|סי|ים את ה|קו|ד|מת", "kˈol mi|lˈa mat|χi|lˈa ba|tslˈil ʃe|si|jˈem ʔˈet ha|ko|dˈe|met"),
        "חברו את הקרונות לפי הסדר");

    val sampled get() = this == SAME_START || this == SAME_END
    /** The wagons fill from the engine back, so one tap is enough. */
    val inOrder get() = sampled || this == CHAIN
    val marksStart get() = this != SAME_END && this != LAST_LETTER
    val marksEnd get() = this == SAME_END || this == LAST_LETTER || this == CHAIN
}

private val PictureWord.sounds get() = reading.ipa.replace("ˈ", "")
/** The consonant that opens the word, as it sounds. */
internal val PictureWord.opening get() = if (sounds.startsWith("ts")) "ts" else sounds.take(1)
/** The consonant that closes the word, or null after a vowel. */
internal val PictureWord.closing get() = if (sounds.endsWith("ts")) "ts" else sounds.takeLast(1).takeIf { it !in "aeiou" }

/** Words of up to two syllables. א and ע sound the same in speech, so no word of theirs opens a round. */
private val shortWords = pictureWords.values.filter { it.reading.syllables.size <= 2 }
private val starts = shortWords.filter { it.opening != "ʔ" }.groupBy { it.opening }
private val ends = shortWords.filter { it.closing != null }.groupBy { it.closing.orEmpty() }

/** The first letter with its vowel, for words whose first syllable is easy to hear. */
internal val syllableSigns = mapOf(
    "balloon" to "בַּ", "egg" to "בֵּ", "fish" to "דָּ", "door" to "דֶּ", "dolphin" to "דוֹ", "elephant" to "פִּי", "flower" to "פֶּ",
    "hammer" to "פַּ", "cat" to "חָ", "wheat" to "חִ", "beach" to "חוֹ", "horse" to "סוּ", "book" to "סֵ", "boat" to "סִי",
    "drum" to "תּוֹ", "strawberry" to "תּוּ", "apple" to "תַּ", "jug" to "כַּ", "crown" to "כֶּ", "snake" to "נָ", "candle" to "נֵ",
    "camel" to "גָּ", "carrot" to "גֶּ", "key" to "מַ", "bed" to "מִ", "bouquet" to "זֵ", "olive" to "זַ",
)

/** Four trains for each level: a sample for BABY, letters for LITTLE, vowels and word chains for BIG. */
internal fun trainRounds(level: Difficulty, random: Random): List<Challenge> = when (level) {
    Difficulty.BABY -> {
        val sounds = starts.filterValues { it.size >= 3 }.keys.shuffled(random).take(3)
        val last = ends.filterValues { it.size >= 3 }.keys.random(random)
        sounds.map { sampled(TrainRule.SAME_START, it, random) } + sampled(TrainRule.SAME_END, last, random)
    }
    Difficulty.LITTLE -> lettered(TrainRule.FIRST_LETTER, starts, random) + lettered(TrainRule.LAST_LETTER, ends, random)
    else -> {
        val letters = syllableSigns.keys.groupBy { syllableSigns.getValue(it).first() }.values.map { it.shuffled(random).take(2) }.shuffled(random)
        letters.take(4).chunked(2).map { pair ->
            val order = pair.flatten().shuffled(random).map(pictureWords::getValue)
            TrainRound(TrainRule.SYLLABLE, null, order, order.shuffled(random), order.map { syllableSigns.getValue(it.id) })
        } + List(2) { chain(random) }
    }
}

private fun sampled(rule: TrainRule, sound: String, random: Random): TrainRound {
    fun PictureWord.sound() = if (rule == TrainRule.SAME_START) opening else closing
    val group = (if (rule == TrainRule.SAME_START) starts else ends).getValue(sound).shuffled(random).take(3)
    val others = shortWords.filter { it.sound() != null && it.sound() != sound }.shuffled(random).take(2)
    return TrainRound(rule, group[0], group.drop(1), (group.drop(1) + others).shuffled(random), listOf("", ""))
}

private fun lettered(rule: TrainRule, groups: Map<String, List<PictureWord>>, random: Random): List<TrainRound> =
    groups.values.shuffled(random).take(8).map { it.random(random) }.chunked(4).map { order ->
        TrainRound(rule, null, order, order.shuffled(random),
            order.map { (if (rule == TrainRule.FIRST_LETTER) it.reading.text.first() else it.reading.text.last()).toString() })
    }

/** Deals a chain in which every wagon has exactly one picture that fits. */
private fun chain(random: Random): TrainRound {
    while (true) {
        val line = mutableListOf(pictureWords.values.filter { it.closing != null }.random(random))
        while (line.size < 5) {
            line += pictureWords.values.filter { it.opening == line.last().closing && it !in line && (it.closing != null || line.size == 4) }
                .randomOrNull(random) ?: break
        }
        if (line.size < 5) continue
        val order = line.drop(1)
        val needs = line.dropLast(1).map { it.closing }
        if (needs.distinct().size < needs.size) continue
        val extra = pictureWords.values.filter { it.opening !in needs && it !in line }.random(random)
        return TrainRound(TrainRule.CHAIN, line[0], order, (order + extra).shuffled(random), List(4) { "" })
    }
}

/** [order] holds one right picture for every wagon, counted from the engine back. */
internal class TrainRound(
    val rule: TrainRule, val engine: PictureWord?, val order: List<PictureWord>, val tray: List<PictureWord>, val signs: List<String>,
) : Challenge {
    override val question = rule.question
    override val source = rule.source
    override val autoReadings = listOfNotNull(engine?.reading)
    private val signReadings = when (rule) {
        TrainRule.FIRST_LETTER, TrainRule.LAST_LETTER -> signs.map { letterName(finals[it[0]] ?: it[0]) }
        // The sign is the first syllable of its picture.
        TrainRule.SYLLABLE -> signs.zip(order) { sign, word -> Reading(sign, word.reading.ipa.substring(word.reading.sounds.first())) }
        else -> emptyList()
    }
    override val readings get() = tray.map { it.reading } + signReadings
    override val completionReading get() = last?.reading
    override val missReading get() = missed?.reading
    override val varietyKey get() = "$rule:${engine?.id}:${tray.joinToString(",") { it.id }}"
    override val hint = TimedHint(4200)
    override val minimumHeight = 540.dp
    override val progressValue get() = loaded.size

    internal var loaded by mutableStateOf(emptyMap<Int, PictureWord>())
        private set
    /** The picture that waits for the player to choose its wagon. */
    internal var picked by mutableStateOf<PictureWord?>(null)
        private set
    private var last by mutableStateOf<PictureWord?>(null)
    private var missed by mutableStateOf<PictureWord?>(null)
    private var attempt by mutableIntStateOf(0)

    internal val nextWagon get() = order.indices.firstOrNull { it !in loaded }

    internal fun fits(word: PictureWord, wagon: Int): Boolean = when (rule) {
        TrainRule.SAME_START -> word.opening == engine?.opening
        TrainRule.SAME_END -> word.closing == engine?.closing
        TrainRule.FIRST_LETTER -> word.opening == order[wagon].opening
        TrainRule.LAST_LETTER -> word.closing == order[wagon].closing
        TrainRule.SYLLABLE -> syllableSigns[word.id] == signs[wagon]
        TrainRule.CHAIN -> word.opening == (if (wagon == 0) engine else loaded[wagon - 1])?.closing
    }

    internal fun pick(word: PictureWord) {
        if (word in tray && word !in loaded.values) picked = word
    }

    /** Returns false for a picture that does not belong there, and true when the train is full. */
    internal fun load(word: PictureWord, target: Int): Boolean? {
        val wagon = if (rule.inOrder) nextWagon ?: return null else target
        if (wagon !in order.indices || wagon in loaded || word !in tray || word in loaded.values) return null
        hint.dismiss()
        picked = null
        if (!fits(word, wagon)) {
            missed = word
            attempt++
            return false
        }
        missed = null
        last = word
        loaded = loaded + (wagon to word)
        return if (loaded.size == order.size) true else null
    }

    override fun onNumber(index: Int): Boolean? = tray.getOrNull(index)?.let { word ->
        if (rule.inOrder) load(word, 0) else { pick(word); null }
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val assets = LocalContext.current.assets
        val pictures = remember { (tray + listOfNotNull(engine)).associateWith { checkNotNull(assets.illustration(it.picture)) } }
        val cargo = if (solved && loaded.size < order.size) order.indices.associateWith { order[it] } else loaded
        // A full train pulls out: the land rolls by, the wheels turn and the chimney smokes.
        val roll = remember { Animatable(0f) }
        LaunchedEffect(solved) {
            if (solved) roll.animateTo(40f, tween(60_000, easing = CubicBezierEasing(0.03f, 0f, 0.9f, 1f)))
        }
        val wagons = remember { mutableStateMapOf<Int, Rect>() }
        fun give(word: PictureWord, wagon: Int) {
            val before = loaded.size
            val result = load(word, wagon)
            if (result == null && loaded.size > before) reader.preview(word.reading)
            result?.let(answer)
        }
        val hinted = if (hint.visible) {
            val word = picked ?: tray.firstOrNull { word -> word !in loaded.values && order.indices.any { it !in loaded && fits(word, it) && (it == nextWagon || !rule.inOrder) } }
            word?.let { it to order.indices.firstOrNull { wagon -> wagon !in loaded && fits(it, wagon) } }
        } else null
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).testTag("train")) {
                val unit = minOf(maxWidth / (order.size + 1.15f), maxHeight * 0.46f, 168.dp)
                val ground = maxHeight * 0.72f
                // Hebrew runs from right to left, and so does the train: the engine is the start of the word.
                val start = (maxWidth + unit * (order.size + 1)) / 2
                Canvas(Modifier.fillMaxSize()) {
                    landscape(roll.value, ground.toPx())
                    for (wagon in order.indices) wagon(start.toPx() - unit.toPx() * (wagon + 2), ground.toPx(), unit.toPx(), wagon, roll.value,
                        lit = hinted?.second == wagon || picked != null && wagon !in loaded)
                    engine(start.toPx() - unit.toPx(), ground.toPx(), unit.toPx(), roll.value, solved)
                }
                if (engine != null) Cargo(engine, pictures.getValue(engine), start - unit * 0.72f, ground - unit * 1.02f, unit * 0.42f, solved, reader)
                for (wagon in order.indices) {
                    val left = start - unit * (wagon + 2)
                    Box(
                        Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(left, ground - unit * 1.1f).size(unit, unit * 1.2f)
                            .onGloballyPositioned { wagons[wagon] = it.boundsInRoot() }
                            .answerClick(enabled = !solved && !rule.inOrder,
                                onPreview = signReadings.getOrNull(wagon)?.let { { reader.preview(it) } } ?: SilentAnswer) {
                                val word = picked
                                if (word != null && wagon !in loaded) give(word, wagon) else signReadings.getOrNull(wagon)?.let(reader::preview)
                            }.testTag("wagon-$wagon").semantics { contentDescription = signs[wagon].ifEmpty { "קרון ${wagon + 1}" } },
                    ) {
                        if (signs[wagon].isNotEmpty()) Text(signs[wagon], Modifier.align(Alignment.BottomCenter).padding(bottom = unit * 0.27f)
                            .background(Paper, RoundedCornerShape(8.dp)).padding(horizontal = unit * 0.1f), color = Ink, fontFamily = Body,
                            fontWeight = FontWeight.Bold, fontSize = (unit.value * 0.25f).sp, lineHeight = (unit.value * 0.32f).sp)
                    }
                    cargo[wagon]?.let { Cargo(it, pictures.getValue(it), left + unit * 0.5f, ground - unit * 0.84f, unit * 0.62f, solved, reader) }
                }
            }
            if (!solved) Platform(pictures, hinted?.first, wagons, reader, ::give)
        }
    }

    /** A picture on the train, centered at ([x], [y]). A tap or a hold reads it, and its name appears once the train leaves. */
    @Composable
    private fun BoxScope.Cargo(word: PictureWord, picture: ImageBitmap, x: Dp, y: Dp, side: Dp, solved: Boolean, reader: BoardReader<Reading>) {
        val drop = remember(word) { Animatable(if (solved) 1f else 0f) }
        LaunchedEffect(word) { drop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 300f)) }
        Image(picture, null, Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(x - side / 2, y - side / 2).size(side).graphicsLayer {
            translationY = (drop.value - 1) * size.height * 0.5f
        }.answerClick(onPreview = { reader.preview(word.reading) }) { reader.preview(word.reading) }.testTag("loaded-${word.id}")
            .semantics { contentDescription = word.reading.text })
        if (solved) {
            val text = word.reading.text
            Box(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(x - 70.dp, y - side * 0.5f - 34.dp).width(140.dp), Alignment.Center) {
                Text(buildAnnotatedString {
                    val head = if (rule.marksStart) 1 else 0
                    val tail = if (rule.marksEnd) 1 else 0
                    withStyle(SpanStyle(color = Color(0xFFC8431F))) { append(text.take(head)) }
                    append(text.substring(head, text.length - tail))
                    withStyle(SpanStyle(color = Color(0xFF2F62C4))) { append(text.takeLast(tail)) }
                }, Modifier.background(Paper.copy(alpha = 0.92f), RoundedCornerShape(9.dp)).padding(horizontal = 6.dp), color = Ink,
                    fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = if (side < 60.dp) 15.sp else 20.sp, maxLines = 1)
            }
        }
    }

    /** The pictures wait on the platform. They are dragged onto the train, or tapped. */
    @Composable
    private fun Platform(
        pictures: Map<PictureWord, ImageBitmap>, hinted: PictureWord?, wagons: Map<Int, Rect>, reader: BoardReader<Reading>,
        give: (PictureWord, Int) -> Unit,
    ) {
        val shake = remember { Animatable(0f) }
        val pairs = LocalPairs.current
        LaunchedEffect(attempt) {
            if (attempt > 0) {
                shake.snapTo(1f)
                shake.animateTo(0f, tween(500))
            }
        }
        Row(
            Modifier.fillMaxWidth().zIndex(1f).background(Color(0xFFE8D8BC), RoundedCornerShape(20.dp))
                .border(2.dp, Color(0xFFC9AE80), RoundedCornerShape(20.dp)).padding(10.dp),
            Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            for (word in tray) {
                var drag by remember { mutableStateOf(Offset.Zero) }
                var held by remember { mutableStateOf(false) }
                var bounds by remember { mutableStateOf(Rect.Zero) }
                val gone = word in loaded.values
                fun under() = wagons.entries.minByOrNull { (_, area) -> kotlin.math.abs(area.center.x - bounds.center.x - drag.x) }?.key
                var over by remember { mutableStateOf<Int?>(null) }
                JoinsPlaces(wagons, over, word)
                val lit = word == hinted || word == picked
                Box(
                    Modifier.weight(1f, fill = false).widthIn(max = 124.dp).aspectRatio(1f).zIndex(if (held) 1f else 0f)
                        .onGloballyPositioned { bounds = it.boundsInRoot() }
                        .testTag("cargo-${word.id}").teaches("card", true, 0.5f to 0.5f, 0.5f to -1.2f).pointerInput(word) {
                            detectDragGestures(onDragStart = {
                                held = true
                                pairs?.begin()
                                reader.lift(word.reading)
                            }, onDragCancel = { held = false; drag = Offset.Zero; over = null }, onDragEnd = {
                                val thrown = drag.y < -size.height * 0.4f
                                held = false
                                val wagon = under()
                                drag = Offset.Zero
                                over = null
                                if (thrown && word !in loaded.values && wagon != null) pairs?.drop(wagon, wagons[wagon], word) { give(word, it) } ?: reader.drop { give(word, wagon) }
                            }) { change, move ->
                                change.consume()
                                drag += move
                                over = if (drag.y < -size.height * 0.4f) under() else null
                            }
                        }.graphicsLayer {
                            translationX = if (missed == word) sin(shake.value * 22f) * 10.dp.toPx() * shake.value else 0f
                            alpha = if (gone) 0f else 1f
                        }.background(Color.White, RoundedCornerShape(18.dp))
                        .border(if (lit) 5.dp else 2.dp, if (lit) Color(0xFFE79D13) else Color(0xFFDFD5BF), RoundedCornerShape(18.dp))
                        .answerClick(enabled = !gone, onPreview = { reader.preview(word.reading) }, card = word) {
                            fun tap() {
                                if (rule.inOrder) return give(word, 0)
                                pick(word)
                                reader.preview(word.reading)
                            }
                            pairs?.tap(wagons, { reader.preview(word.reading) }, { give(word, it) }, ::tap) ?: tap()
                        }.semantics { contentDescription = word.reading.text },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(pictures.getValue(word), null, Modifier.fillMaxSize(0.76f).offset { IntOffset(drag.x.roundToInt(), drag.y.roundToInt()) })
                }
            }
        }
    }
}

private val finals = mapOf('ך' to 'כ', 'ם' to 'מ', 'ן' to 'נ', 'ף' to 'פ', 'ץ' to 'צ')
private val paints = listOf(Color(0xFF2E9E8A), Color(0xFFE9A23B), Color(0xFF5B79D6), Color(0xFFC75C9A))

/** The land passes to the left while the train drives to the right. [roll] counts screen widths. */
private fun DrawScope.landscape(roll: Float, ground: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFFBFE6F7), Color(0xFFF3FAEE)), 0f, ground))
    drawCircle(Color(0xFFFFE27A), minOf(size.width, size.height) * 0.08f, Offset(size.width * 0.12f, size.height * 0.14f))
    for (i in 0..2) {
        // Clouds leave on the left and come back on the right.
        val place = ((0.35f + i * 0.42f - roll * 0.12f) % 1.3f + 1.3f) % 1.3f - 0.15f
        val puff = minOf(size.width, size.height) * 0.05f
        for ((dx, r) in listOf(-1.1f to 0.75f, 0f to 1.1f, 1.1f to 0.8f)) drawCircle(Color.White.copy(alpha = 0.8f), puff * r,
            Offset(size.width * place + puff * dx, size.height * (0.12f + 0.1f * (i % 2))))
    }
    for ((speed, height, color) in listOf(Triple(0.25f, 0.3f, Color(0xFFBFDDAF)), Triple(0.6f, 0.17f, Color(0xFF94C981)))) {
        val step = size.width / 2
        val shift = roll * speed * size.width % step
        for (i in 0..3) drawOval(color, Offset(i * step - shift - step * 0.25f, ground - size.height * height), Size(step * 1.5f, size.height * height * 2.4f))
    }
    drawRect(Color(0xFF7DB968), Offset(0f, ground), Size(size.width, size.height - ground))
    val rail = 5.dp.toPx()
    val step = 30.dp.toPx()
    val shift = roll * size.width % step
    var x = -shift
    while (x < size.width) {
        drawRect(Color(0xFF8A6442), Offset(x, ground + rail), Size(step * 0.4f, rail * 2))
        x += step
    }
    drawRect(Color(0xFF6E7681), Offset(0f, ground), Size(size.width, rail))
}

private fun DrawScope.wheel(center: Offset, radius: Float, turn: Float) {
    drawCircle(Color(0xFF3B424C), radius, center)
    drawCircle(Color(0xFFD9DEE5), radius * 0.62f, center)
    for (i in 0..2) {
        val reach = Offset(cos(turn + i * PI.toFloat() / 3), sin(turn + i * PI.toFloat() / 3)) * radius * 0.62f
        drawLine(Color(0xFF3B424C), center - reach, center + reach, radius * 0.16f)
    }
    drawCircle(Color(0xFF3B424C), radius * 0.2f, center)
}

private fun DrawScope.turn(roll: Float, radius: Float) = roll * size.width / radius

private fun DrawScope.wagon(left: Float, ground: Float, unit: Float, index: Int, roll: Float, lit: Boolean) {
    val radius = unit * 0.1f
    val body = Rect(Offset(left + unit * 0.06f, ground - unit * 0.56f), Size(unit * 0.88f, unit * 0.42f))
    drawLine(Color(0xFF3B424C), Offset(left - unit * 0.06f, ground - radius * 2), Offset(left + unit * 1.06f, ground - radius * 2), unit * 0.05f)
    drawRoundRect(paints[index % paints.size], body.topLeft, body.size, CornerRadius(unit * 0.07f))
    drawRoundRect(Color.White.copy(alpha = 0.3f), body.topLeft, Size(body.width, unit * 0.07f), CornerRadius(unit * 0.04f))
    if (lit) drawRoundRect(Color(0xFFFFC94A), body.topLeft, body.size, CornerRadius(unit * 0.07f), style = Stroke(unit * 0.05f))
    for (x in listOf(0.27f, 0.73f)) wheel(Offset(left + unit * x, ground - radius), radius, turn(roll, radius))
}

private fun DrawScope.engine(left: Float, ground: Float, unit: Float, roll: Float, smoking: Boolean) {
    fun at(x: Float, y: Float) = Offset(left + unit * x, ground - unit * y)
    val red = Color(0xFFD8452F)
    val dark = Color(0xFF3B424C)
    // The boiler, its chimney and the cow catcher face the way the train drives.
    drawRoundRect(red, at(0.4f, 0.58f), Size(unit * 0.52f, unit * 0.4f), CornerRadius(unit * 0.12f))
    drawRect(dark, at(0.72f, 0.84f), Size(unit * 0.11f, unit * 0.28f))
    drawRoundRect(dark, at(0.68f, 0.88f), Size(unit * 0.19f, unit * 0.07f), CornerRadius(unit * 0.03f))
    drawRoundRect(Color(0xFF274E63), at(0.02f, 1.34f), Size(unit * 0.5f + unit * 0.02f, unit * 1.18f), CornerRadius(unit * 0.06f))
    drawRoundRect(Color(0xFFFFF7E2), at(0.05f, 1.27f), Size(unit * 0.46f, unit * 0.5f), CornerRadius(unit * 0.05f))
    drawRoundRect(red, at(-0.02f, 1.42f), Size(unit * 0.6f, unit * 0.1f), CornerRadius(unit * 0.05f))
    drawRect(dark, at(0.02f, 0.2f), Size(unit * 0.92f, unit * 0.06f))
    drawPath(Path().apply {
        val a = at(0.92f, 0.22f)
        val b = at(1.06f, 0.02f)
        val c = at(0.88f, 0.02f)
        moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close()
    }, Color(0xFFE9A23B))
    drawCircle(Color(0xFFFFE28A), unit * 0.055f, at(0.91f, 0.42f))
    val radius = unit * 0.13f
    for (x in listOf(0.22f, 0.7f)) wheel(at(x, 0.13f), radius, turn(roll, radius))
    if (smoking) for (i in 0..5) {
        val age = (roll * 3 + i / 6f) % 1f
        drawCircle(Color.White.copy(alpha = 0.75f * (1 - age)), unit * (0.06f + 0.14f * age), at(0.77f - age * 0.9f, 0.95f + age * 0.45f))
    }
}
