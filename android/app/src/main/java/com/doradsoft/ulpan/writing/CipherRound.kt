package com.doradsoft.ulpan.writing

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.patterns.SteerButton
import com.doradsoft.ulpan.science.illustration
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal const val CIPHER_ALPHABET = "אבגדהוזחטיכלמנסעפצקרשת"

/** The secret alphabet: one animal of the classification games for each letter. */
internal val cipherAnimals = listOf(
    "lion" to "אריה", "duck" to "ברווז", "bee" to "דבורה", "snail" to "חילזון", "whale" to "לוויתן", "ant" to "נמלה",
    "horse" to "סוס", "spider" to "עכביש", "butterfly" to "פרפר", "turtle" to "צב", "monkey" to "קוף", "octopus" to "תמנון",
    "dove" to "יונה", "shark" to "כריש", "crab" to "סרטן", "owl" to "ינשוף", "frog" to "צפרדע", "rooster" to "תרנגול",
    "penguin" to "פינגווין", "parrot" to "תוכי", "scorpion" to "עקרב", "bat" to "עטלף",
)

internal data class CipherSaying(val text: String, val source: String) {
    val words: List<String> = text.split(' ')

    /** The index in [CIPHER_ALPHABET] of every letter, word by word. A final form shares its letter's animal. */
    val letters: List<Int> = words.joinToString("").map { CIPHER_ALPHABET.indexOf(cipherBase(it)) }

    private val ends = words.runningFold(0) { sum, word -> sum + word.length }.drop(1).toSet()

    /** The slot numbers of each word. */
    val slots: List<IntRange> = words.runningFold(0) { sum, word -> sum + word.length }.zipWithNext { a, b -> a until b }

    /** How a letter looks in a slot. Hebrew spelling turns it into its final form at the end of a word. */
    fun shown(letter: Int, slot: Int): Char {
        val char = CIPHER_ALPHABET[letter]
        val final = "כמנפצ".indexOf(char)
        return if (slot + 1 in ends && final >= 0) "ךםןףץ"[final] else char
    }

    /** The word that opens the second half, or null when a half would be too short to recognize. */
    val middle: Int? = (1 until words.size).filter { cut ->
        min(words.take(cut).sumOf { it.length }, words.drop(cut).sumOf { it.length }) >= 5
    }.minByOrNull { cut -> abs(2 * words.take(cut).sumOf { it.length } - letters.size) }
}

private fun cipherBase(char: Char): Char {
    val final = "ךםןףץ".indexOf(char)
    return if (final >= 0) "כמנפצ"[final] else char
}

/** Every message is a saying from Pirkei Avot. Check the wording and the mishna before adding one. */
internal val wheelSayings = listOf(
    CipherSaying("עשה לך רב וקנה לך חבר", "אבות א׳, ו׳"),
    CipherSaying("אם אין אני לי מי לי", "אבות א׳, י״ד"),
    CipherSaying("איזהו עשיר השמח בחלקו", "אבות ד׳, א׳"),
    CipherSaying("אמור מעט ועשה הרבה", "אבות א׳, ט״ו"),
    CipherSaying("עשה תורתך קבע", "אבות א׳, ט״ו"),
    CipherSaying("יהי ביתך פתוח לרווחה", "אבות א׳, ה׳"),
    CipherSaying("מרבה תורה מרבה חיים", "אבות ב׳, ז׳"),
    CipherSaying("הרחק משכן רע", "אבות א׳, ז׳"),
    CipherSaying("היום קצר והמלאכה מרובה", "אבות ב׳, ט״ו"),
    CipherSaying("מצוה גוררת מצוה", "אבות ד׳, ב׳"),
    CipherSaying("אל תסתכל בקנקן", "אבות ד׳, כ׳"),
    CipherSaying("לא עליך המלאכה לגמור", "אבות ב׳, ט״ז"),
)

internal val codeSayings = listOf(
    CipherSaying("איזהו חכם הלומד מכל אדם", "אבות ד׳, א׳"),
    CipherSaying("איזהו גבור הכובש את יצרו", "אבות ד׳, א׳"),
    CipherSaying("איזהו מכובד המכבד את הבריות", "אבות ד׳, א׳"),
    CipherSaying("על שלשה דברים העולם עומד", "אבות א׳, ב׳"),
    CipherSaying("ולא המדרש הוא העיקר אלא המעשה", "אבות א׳, י״ז"),
    CipherSaying("והוי מקבל את כל האדם בסבר פנים יפות", "אבות א׳, ט״ו"),
    CipherSaying("והוי דן את כל האדם לכף זכות", "אבות א׳, ו׳"),
    CipherSaying("ובמקום שאין אנשים השתדל להיות איש", "אבות ב׳, ה׳"),
    CipherSaying("אם אין תורה אין דרך ארץ", "אבות ג׳, י״ז"),
    CipherSaying("יהי כבוד חברך חביב עליך כשלך", "אבות ב׳, י׳"),
    CipherSaying("אל תהי בז לכל אדם", "אבות ד׳, ג׳"),
)

/** BIG turns a cipher wheel until gibberish becomes Hebrew. TEEN breaks a scrambled code by deduction. */
internal fun cipherRounds(level: Difficulty, random: Random): List<Challenge> {
    if (level == Difficulty.TEEN) {
        return codeSayings.shuffled(random).zip(listOf(4, 3, 3, 2)).map { (saying, given) ->
            val animals = cipherAnimals.indices.shuffled(random)
            CodeRound(saying, animals, saying.letters.distinct().shuffled(random).take(given).toSet())
        }
    }
    val sayings = wheelSayings.shuffled(random)
    // The key changes halfway through the last two letters.
    val split = sayings.filter { it.middle != null }.take(2)
    return (sayings - split.toSet()).take(2).map { WheelRound(it, listOf(random.nextInt(1, 22))) } +
        split.map { saying ->
            val first = random.nextInt(1, 22)
            WheelRound(saying, listOf(first, (first + random.nextInt(3, 20)) % 22))
        }
}

private val question = Reading("מה כ|תוב ב|מכ|תב ה|סו|די?", "mˈa ka|tˈuv ba|miχ|tˈav ha|so|dˈi")
private val Parchment = Color(0xFFFBEFD0)
private val ParchmentEdge = Color(0xFFD9B777)
private val Wax = Color(0xFFB8342B)
private val Gold = Color(0xFFFFC94A)

/**
 * Letter n is written with the animal n + key. Turning the inner ring by the same key puts every letter
 * back under its animal. The two halves of a message may use different [keys].
 */
internal class WheelRound(val saying: CipherSaying, val keys: List<Int>) : Challenge {
    override val question = com.doradsoft.ulpan.writing.question
    override val source = "סובבו את הגלגל עד שהחיות מדברות עברית, ואז לחצו על החותם"
    override val varietyKey get() = "${saying.text}:$keys"
    override val hint = TimedHint(4200)
    override val minimumHeight = 560.dp

    /** The slots that share each key. */
    internal val parts: List<IntRange> = if (keys.size == 1) listOf(saying.letters.indices) else {
        val cut = saying.slots[checkNotNull(saying.middle)].first
        listOf(0 until cut, cut until saying.letters.size)
    }
    internal var opened by mutableIntStateOf(0)
        private set
    internal var turn by mutableIntStateOf(0)
        private set
    private var attempt by mutableIntStateOf(0)

    override val progressValue get() = opened

    internal fun animal(slot: Int): Int = (saying.letters[slot] + keys[parts.indexOfFirst { slot in it }]) % 22

    /** What the wheel reads now, or null for a part that is still sealed. */
    internal fun letter(slot: Int): Int? = when (val part = parts.indexOfFirst { slot in it }) {
        in 0 until opened -> saying.letters[slot]
        opened -> (animal(slot) - turn).mod(22)
        else -> null.also { check(part > opened) }
    }

    internal fun rotate(steps: Int) {
        if (opened < parts.size) turn = (turn + steps).mod(22)
    }

    /** Returns false for a message that is still gibberish and true once the last part is open. */
    internal fun open(): Boolean? {
        if (opened == parts.size) return null
        if (turn != keys[opened]) {
            attempt++
            return false
        }
        hint.dismiss()
        opened++
        return if (opened == parts.size) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberAnimals()
        val done = solved || opened == parts.size
        Column(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            Letter(saying, pictures, done, maxCell = 54.dp, animal = ::animal,
                letter = { if (done) saying.letters[it] else letter(it) },
                style = { slot ->
                    val part = parts.indexOfFirst { slot in it }
                    when {
                        done || part < opened -> SlotStyle.OPEN
                        part > opened -> SlotStyle.SEALED
                        hint.visible && slot == parts[opened].first -> SlotStyle.MARKED
                        else -> SlotStyle.PLAIN
                    }
                })
            Wheel(pictures, done, answer, Modifier.weight(1f).fillMaxWidth())
        }
    }

    @Composable
    private fun Wheel(pictures: List<ImageBitmap>, done: Boolean, answer: (Boolean) -> Unit, modifier: Modifier) {
        val measurer = rememberTextMeasurer()
        val step = 360f / 22
        // The ring follows the finger. It settles on a whole step when it is released.
        var held by remember { mutableStateOf<Float?>(null) }
        val ring = remember { Animatable(turn * step) }
        LaunchedEffect(turn, held) {
            val finger = held
            if (finger != null) ring.snapTo(finger) else {
                val gap = (turn * step - ring.value + 540).mod(360f) - 180
                ring.animateTo(ring.value + gap, tween(160))
            }
        }
        val shake = remember { Animatable(0f) }
        LaunchedEffect(attempt) {
            if (attempt > 0) {
                shake.snapTo(1f)
                shake.animateTo(0f, tween(500))
            }
        }
        BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
            val side = min(min(maxWidth.value, maxHeight.value), 520f).dp
            val measured = remember(measurer, side) {
                CIPHER_ALPHABET.map {
                    measurer.measure(it.toString(), TextStyle(Ink, (side.value * 0.058f).sp, FontWeight.Bold, fontFamily = Heading))
                }
            }
            Box(Modifier.size(side), contentAlignment = Alignment.Center) {
                Canvas(
                    Modifier.fillMaxSize().testTag("cipher-wheel").semantics { contentDescription = "גלגל הצופן" }
                        .teaches("wheel", !done) { size -> around(Offset(size.width / 2, size.height / 2), size.width * 0.44f, -70f, 0f) }
                        .pointerInput(done) {
                            if (done) return@pointerInput
                            detectDragGestures(onDragEnd = { held = null }, onDragCancel = { held = null }) { change, move ->
                                val center = Offset(size.width / 2f, size.height / 2f)
                                fun angle(at: Offset) = atan2(at.y - center.y, at.x - center.x) * 180f / PI.toFloat()
                                val delta = (angle(change.position) - angle(change.position - move) + 540).mod(360f) - 180
                                change.consume()
                                val now = (held ?: (turn * step)) + delta
                                held = now
                                rotate((now / step).roundToInt() - turn)
                            }
                        },
                ) {
                    val radius = size.minDimension / 2
                    fun at(index: Float, distance: Float): Offset {
                        val a = (index * step - 90) / 180f * PI.toFloat()
                        return center + Offset(cos(a), sin(a)) * distance
                    }
                    drawCircle(Color(0xFF9A6A3A), radius * 0.99f)
                    drawCircle(Parchment, radius * 0.96f)
                    val sway = sin(shake.value * 20f) * 6f * shake.value
                    val turned = ring.value / step + sway / step
                    drawCircle(Color(0xFF9A6A3A), radius * 0.72f)
                    drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFF3DDA8)), center, radius * 0.7f), radius * 0.7f)
                    for (i in 0 until 22) {
                        drawLine(ParchmentEdge, at(i + 0.5f, radius * 0.72f), at(i + 0.5f, radius * 0.96f), 1.dp.toPx())
                        drawLine(ParchmentEdge, at(i + 0.5f + turned, radius * 0.48f), at(i + 0.5f + turned, radius * 0.7f), 1.dp.toPx())
                    }
                    if (hint.visible && !done) {
                        // Bringing these two together solves this part.
                        val slot = parts[opened].first
                        drawCircle(Gold, radius * 0.13f, at(animal(slot).toFloat(), radius * 0.84f))
                        drawCircle(Gold, radius * 0.1f, at(saying.letters[slot] + turned, radius * 0.6f))
                    }
                    for (i in 0 until 22) {
                        drawPicture(pictures[i], at(i.toFloat(), radius * 0.84f), radius * 0.21f)
                        val text = measured[i]
                        drawText(text, topLeft = at(i + turned, radius * 0.6f) - Offset(text.size.width / 2f, text.size.height / 2f))
                    }
                }
                Box(
                    Modifier.size(side * 0.36f).clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0xFFDB5A4C), Wax)))
                        .border(4.dp, Color(0xFF8E231D), CircleShape)
                        .answerClick(enabled = !done) { open()?.let(answer) }.testTag("cipher-seal"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (done) "נפתח!" else "פתחו את\nהחותם", color = Color.White, fontFamily = Heading, fontWeight = FontWeight.Bold,
                        fontSize = (side.value * 0.05f).sp, lineHeight = (side.value * 0.06f).sp, textAlign = TextAlign.Center)
                }
                if (!done) {
                    Box(Modifier.align(AbsoluteAlignment.BottomRight)) {
                        SteerButton(false, "סיבוב נגד כיוון השעון", "cipher-turn-left") { rotate(-1) }
                    }
                    Box(Modifier.align(AbsoluteAlignment.BottomLeft)) {
                        SteerButton(true, "סיבוב עם כיוון השעון", "cipher-turn-right") { rotate(1) }
                    }
                }
            }
        }
    }
}

/** Every letter has a random animal. [animals] maps a letter's index to its animal, and [given] letters start solved. */
internal class CodeRound(val saying: CipherSaying, val animals: List<Int>, val given: Set<Int>) : Challenge {
    override val question = com.doradsoft.ulpan.writing.question
    override val source = "כל חיה היא אות אחת. בחרו חיה, נחשו אות ותקנו עד שהמשפט מתגלה"
    override val varietyKey get() = "${saying.text}:$given"
    override val hint = TimedHint(4200)
    override val minimumHeight = 600.dp

    /** The distinct letters in reading order. */
    private val order = saying.letters.distinct()

    /** What the player reads for each letter of the message. Keys and values index [CIPHER_ALPHABET]. */
    internal var guesses by mutableStateOf(given.associateWith { it })
        private set
    internal var selected by mutableIntStateOf(order.first { it !in given })
        private set
    private var done by mutableStateOf(false)

    internal fun select(slot: Int) {
        val letter = saying.letters[slot]
        if (!done && letter !in given) selected = letter
    }

    /**
     * Writes a letter under every copy of the selected animal. A wrong guess stays until the player changes it.
     * Returns null until the message is full, and then whether it is right.
     */
    internal fun guess(letter: Int): Boolean? {
        if (done || letter in given) return null
        hint.dismiss()
        if (guesses[selected] == letter) {
            guesses = guesses - selected
            return null
        }
        guesses = guesses.filterValues { it != letter } + (selected to letter)
        if (guesses.size == order.size) {
            done = guesses.all { (truth, read) -> truth == read }
            return done
        }
        val from = order.indexOf(selected)
        selected = (order.drop(from) + order.take(from)).first { it !in guesses }
        return null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberAnimals()
        val over = solved || done
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth >= 600.dp
            Column(Modifier.fillMaxSize(), Arrangement.spacedBy(12.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                Letter(saying, pictures, over, maxCell = if (wide) 58.dp else 36.dp, animal = { animals[saying.letters[it]] },
                    letter = { if (over) saying.letters[it] else guesses[saying.letters[it]] },
                    style = { slot ->
                        val letter = saying.letters[slot]
                        when {
                            over || letter in given -> SlotStyle.OPEN
                            letter == selected -> SlotStyle.MARKED
                            else -> SlotStyle.PLAIN
                        }
                    }, onPreview = reader::preview, onClick = ::select)
                if (!over) Keys(if (wide) 11 else 6, reader, answer)
            }
        }
    }

    @Composable
    private fun Keys(columns: Int, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        Column(Modifier.widthIn(max = 720.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
            for (row in CIPHER_ALPHABET.indices.chunked(columns)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (letter in row) {
                        val locked = letter in given
                        val used = letter in guesses.values
                        val marked = hint.visible && letter == selected
                        Box(
                            Modifier.size(width = 52.dp, height = 44.dp).alpha(if (locked) 0.35f else 1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(when { marked -> Gold; used -> Color(0xFFE3EFEA); else -> Color.White })
                                .border(1.5.dp, if (used) Color(0xFFA9C7BF) else Teal, RoundedCornerShape(12.dp))
                                .answerClick(enabled = !locked, onPreview = { reader.preview(letterName(CIPHER_ALPHABET[letter])) }) {
                                    guess(letter)?.let(answer)
                                }
                                .testTag("cipher-key-${CIPHER_ALPHABET[letter]}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(CIPHER_ALPHABET[letter].toString(), color = if (used) Teal else Ink, fontFamily = Heading,
                                fontWeight = FontWeight.Bold, fontSize = 22.sp)
                        }
                    }
                }
            }
        }
    }
}

private enum class SlotStyle(val fill: Color, val edge: Color) {
    PLAIN(Color.White, ParchmentEdge),
    MARKED(Color(0xFFFFE08A), Color(0xFFD8943A)),
    OPEN(Color(0xFFCCF1DF), Color(0xFF2B7A78)),
    SEALED(Color(0xFFEFDDB2), Color(0xFFE3CB95)),
}

@Composable
private fun rememberAnimals(): List<ImageBitmap> {
    val assets = LocalContext.current.assets
    return remember { cipherAnimals.map { (picture, _) -> checkNotNull(assets.illustration("organism_$picture")) } }
}

private fun DrawScope.drawPicture(picture: ImageBitmap, at: Offset, side: Float) {
    val scale = side / maxOf(picture.width, picture.height)
    val width = picture.width * scale
    val height = picture.height * scale
    drawImage(picture, dstOffset = IntOffset((at.x - width / 2).roundToInt(), (at.y - height / 2).roundToInt()),
        dstSize = IntSize(width.roundToInt(), height.roundToInt()), filterQuality = FilterQuality.Medium)
}

/** The parchment: an animal over a box for each letter. A decoded message shows its source and lets the dove go. */
@Composable
private fun Letter(
    saying: CipherSaying, pictures: List<ImageBitmap>, done: Boolean, maxCell: Dp, animal: (Int) -> Int,
    letter: (Int) -> Int?, style: (Int) -> SlotStyle, onPreview: (String) -> Unit = {}, onClick: ((Int) -> Unit)? = null,
) {
    val shape = RoundedCornerShape(20.dp)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val longest = saying.words.maxOf { it.length }
        val cell = min(maxCell.value, (maxWidth.value - 28f) / longest - 3f).dp
        Column(
            Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Parchment, Color(0xFFF5E0B0))), shape)
                .border(2.dp, ParchmentEdge, shape).padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(cell * 0.45f, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (word in saying.slots) Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (slot in word) {
                        val look = style(slot)
                        val read = letter(slot)?.let { saying.shown(it, slot).toString() }.orEmpty()
                        val creature = animal(slot)
                        Column(
                            Modifier.width(cell)
                                .then(if (onClick != null && !done) Modifier.answerClick(onPreview = { onPreview(cipherAnimals[creature].second) }) { onClick(slot) } else Modifier)
                                .testTag("cipher-slot-$slot")
                                .semantics { contentDescription = "${cipherAnimals[creature].second} $read".trim() },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Image(pictures[creature], null, Modifier.size(cell * 0.88f).alpha(if (look == SlotStyle.SEALED) 0.45f else 1f))
                            Box(
                                Modifier.fillMaxWidth().height(cell * 0.82f).background(look.fill, RoundedCornerShape(8.dp))
                                    .border(if (look == SlotStyle.MARKED) 2.5.dp else 1.2.dp, look.edge, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(read, color = Ink, fontFamily = Heading, fontWeight = FontWeight.Bold,
                                    fontSize = (cell.value * 0.52f).sp, lineHeight = (cell.value * 0.6f).sp)
                            }
                        }
                    }
                }
            }
            if (done) Text(saying.source, Modifier.padding(top = 4.dp).testTag("cipher-source"), color = Color(0xFF795124),
                fontFamily = Heading, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
        if (done) {
            val flight = remember { Animatable(0f) }
            LaunchedEffect(Unit) { flight.animateTo(1f, tween(1500, easing = FastOutSlowInEasing)) }
            val dove = pictures[cipherAnimals.indexOfFirst { it.first == "dove" }]
            // The picture faces left, so the dove crosses from right to left.
            Image(dove, null, Modifier.align(AbsoluteAlignment.CenterRight).size(72.dp).graphicsLayer {
                translationX = -flight.value * (this@BoxWithConstraints.constraints.maxWidth + size.width)
                translationY = sin(flight.value * 9f) * 14.dp.toPx() - flight.value * 70.dp.toPx()
                alpha = if (flight.value < 1f) 1f else 0f
            })
        }
    }
}
