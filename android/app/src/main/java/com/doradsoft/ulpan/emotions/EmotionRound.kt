package com.doradsoft.ulpan.emotions

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.science.illustration
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal enum class Brows(val lift: Float, val tilt: Float) { FLAT(0f, 0f), RAISED(1f, 0.1f), ANGRY(-0.7f, -1f), WORRIED(0.3f, 1f) }
internal enum class Eyes(val open: Float, val bend: Float) { OPEN(1f, 0f), WIDE(1.45f, 0f), SMILING(1f, 1f), HEAVY(0.42f, 0f) }
internal enum class Mouth(val curve: Float, val gape: Float) { SMILE(1f, 0.25f), LINE(0f, 0f), GENTLE(0.7f, 0f), FROWN(-0.9f, 0f), ROUND(0f, 1f) }

internal data class Face(val brows: Brows, val eyes: Eyes, val mouth: Mouth) {
    val pose get() = Pose(brows.lift, brows.tilt, eyes.open, eyes.bend, mouth.curve, mouth.gape)
}

/** The first choice of every part draws the emotion, and the others show it as well. */
internal enum class Emotion(
    val label: Reading, val request: Reading, val brows: List<Brows>, val eyes: List<Eyes>, val mouth: List<Mouth>, val story: Reading, val picture: String,
    /** How red the cheeks are. */
    val blush: Float = 0f,
) {
    HAPPY(Reading("ש|מ|ח", "sa|mˈe|aχ"), Reading("ה|ראו פ|נים שמ|חות", "ha|ʁʔˈu pa|nˈim sme|χˈot"),
        listOf(Brows.RAISED, Brows.FLAT), listOf(Eyes.SMILING, Eyes.OPEN, Eyes.WIDE), listOf(Mouth.SMILE, Mouth.GENTLE),
        Reading("קי|בל|תי ב|לון", "ki|bˈal|ti ba|lˈon"), "balloon"),
    SAD(Reading("ע|צוב", "ʔa|tsˈuv"), Reading("ה|ראו פ|נים ע|צו|בות", "ha|ʁʔˈu pa|nˈim ʔa|tsu|vˈot"),
        listOf(Brows.WORRIED), listOf(Eyes.OPEN, Eyes.HEAVY), listOf(Mouth.FROWN),
        Reading("ה|גלי|דה ש|לי נפ|לה", "ha|ɡli|dˈa ʃe|lˈi naf|lˈa"), "icecream"),
    ANGRY(Reading("כו|עס", "ko|ʔˈes"), Reading("ה|ראו פ|נים כו|ע|סות", "ha|ʁʔˈu pa|nˈim ko|ʔa|sˈot"),
        listOf(Brows.ANGRY), listOf(Eyes.OPEN, Eyes.WIDE, Eyes.HEAVY), listOf(Mouth.FROWN, Mouth.LINE),
        Reading("ה|ר|סו לי את ה|מג|דל", "ha|ʁe|sˈu lˈi ʔˈet ha|miɡ|dˈal"), "castle"),
    SURPRISED(Reading("מופ|תע", "muf|tˈa"), Reading("ה|ראו פ|נים מופ|ת|עות", "ha|ʁʔˈu pa|nˈim muf|ta|ʔˈot"),
        listOf(Brows.RAISED), listOf(Eyes.WIDE, Eyes.OPEN), listOf(Mouth.ROUND),
        Reading("מת|נה בש|בי|לי!", "mata|nˈa biʃ|vi|lˈi"), "gift"),
    AFRAID(Reading("מ|פ|חד", "me|fa|χˈed"), Reading("ה|ראו פ|נים מ|פו|ח|דות", "ha|ʁʔˈu pa|nˈim me|fu|χa|dˈot"),
        listOf(Brows.WORRIED), listOf(Eyes.WIDE), listOf(Mouth.ROUND, Mouth.FROWN),
        Reading("ש|מע|תי ר|עם ח|זק", "ʃa|mˈa|ti ʁˈa|am χa|zˈak"), "storm"),
    TIRED(Reading("ע|ייף", "ʔa|jˈef"), Reading("ה|ראו פ|נים ע|יי|פות", "ha|ʁʔˈu pa|nˈim ʔa|je|fˈot"),
        listOf(Brows.FLAT, Brows.WORRIED), listOf(Eyes.HEAVY), listOf(Mouth.ROUND, Mouth.LINE),
        Reading("א|ני רו|צה לי|שון", "ʔa|nˈi ʁo|tsˈe li|ʃˈon"), "bed"),
    WORRIED(Reading("מוד|אג", "mud|ʔˈaɡ"), Reading("ה|ראו פ|נים מוד|א|גות", "ha|ʁʔˈu pa|nˈim mud|ʔa|ɡˈot"),
        listOf(Brows.WORRIED), listOf(Eyes.OPEN, Eyes.WIDE), listOf(Mouth.LINE, Mouth.FROWN),
        Reading("מ|חר יש לי מב|חן", "ma|χˈaʁ jˈeʃ lˈi miv|χˈan"), "pencil"),
    DISAPPOINTED(Reading("מ|אוכ|זב", "me|ʔuχ|zˈav"), Reading("ה|ראו פ|נים מ|אוכ|ז|בות", "ha|ʁʔˈu pa|nˈim me|ʔuχ|za|vˈot"),
        listOf(Brows.WORRIED), listOf(Eyes.HEAVY), listOf(Mouth.FROWN, Mouth.LINE),
        Reading("ה|טי|ול בו|טל בג|לל ה|ג|שם", "ha|ti|jˈul bu|tˈal biɡ|lˈal ha|ɡˈe|ʃem"), "umbrella"),
    PROUD(Reading("ג|אה", "ɡe|ʔˈe"), Reading("ה|ראו פ|נים ג|אות", "ha|ʁʔˈu pa|nˈim ɡe|ʔˈot"),
        listOf(Brows.RAISED), listOf(Eyes.OPEN, Eyes.SMILING), listOf(Mouth.GENTLE, Mouth.SMILE),
        Reading("ר|כב|תי ל|בד על או|פ|ניים", "ʁa|χˈav|ti le|vˈad ʔˈal ʔo|fa|nˈajim"), "bicycle"),
    FRUSTRATED(Reading("מ|תוס|כל", "me|tus|kˈal"), Reading("ה|ראו פ|נים מ|תוס|כ|לות", "ha|ʁʔˈu pa|nˈim me|tus|ka|lˈot"),
        listOf(Brows.ANGRY), listOf(Eyes.HEAVY), listOf(Mouth.LINE, Mouth.FROWN),
        Reading("ה|ד|גם שוב הת|פ|רק", "ha|dˈe|ɡem ʃˈuv hit|pa|ʁˈek"), "rocket"),
    CALM(Reading("ר|גו|ע", "ʁa|ɡˈu|a"), Reading("ה|ראו פ|נים ר|גו|עות", "ha|ʁʔˈu pa|nˈim ʁe|ɡu|ʔˈot"),
        listOf(Brows.FLAT), listOf(Eyes.SMILING, Eyes.HEAVY, Eyes.OPEN), listOf(Mouth.GENTLE),
        Reading("א|ני יו|שב מול ה|ים", "ʔa|nˈi jo|ʃˈev mˈul ha|jˈam"), "beach"),
    BORED(Reading("מ|שו|ע|מם", "me|ʃu|ʔa|mˈam"), Reading("ה|ראו פ|נים מ|שו|ע|מ|מות", "ha|ʁʔˈu pa|nˈim me|ʃu|ʔa|ma|mˈot"),
        listOf(Brows.FLAT, Brows.WORRIED), listOf(Eyes.HEAVY), listOf(Mouth.LINE, Mouth.FROWN),
        Reading("מ|ח|כים ו|מ|ח|כים ב|תור", "me|χa|kˈim u|me|χa|kˈim ba|tˈoʁ"), "clock"),
    EXCITED(Reading("מת|ר|גש", "mit|ʁa|ɡˈeʃ"), Reading("ה|ראו פ|נים מת|רג|שות", "ha|ʁʔˈu pa|nˈim mit|ʁaɡ|ʃˈot"),
        listOf(Brows.RAISED), listOf(Eyes.WIDE), listOf(Mouth.SMILE, Mouth.GENTLE, Mouth.ROUND),
        Reading("מ|חר יו|צאים ל|טי|ול", "ma|χˈaʁ jo|tsʔˈim le|ti|jˈul"), "suitcase"),
    SHY(Reading("מת|ב|ייש", "mit|ba|jˈeʃ"), Reading("ה|ראו פ|נים מת|ביי|שות", "ha|ʁʔˈu pa|nˈim mit|baj|ʃˈot"),
        listOf(Brows.WORRIED), listOf(Eyes.HEAVY), listOf(Mouth.GENTLE, Mouth.LINE),
        Reading("א|ני צ|ריך ל|ד|בר מול כו|לם", "ʔa|nˈi tsa|ʁˈiχ le|da|bˈeʁ mˈul ku|lˈam"), "megaphone", blush = 1f),
    EMBARRASSED(Reading("נ|בוך", "na|vˈoχ"), Reading("ה|ראו פ|נים נ|בו|כות", "ha|ʁʔˈu pa|nˈim ne|vo|χˈot"),
        listOf(Brows.RAISED, Brows.WORRIED), listOf(Eyes.WIDE, Eyes.OPEN), listOf(Mouth.LINE),
        Reading("יש לי חור ב|ג|רב", "jˈeʃ lˈi χˈoʁ ba|ɡˈe|ʁev"), "sock", blush = 1f),
    GRATEFUL(Reading("א|סיר תו|דה", "ʔa|sˈiʁ to|dˈa"), Reading("ה|ראו פ|נים של תו|דה", "ha|ʁʔˈu pa|nˈim ʃˈel to|dˈa"),
        listOf(Brows.FLAT, Brows.RAISED, Brows.WORRIED), listOf(Eyes.SMILING, Eyes.OPEN), listOf(Mouth.SMILE, Mouth.GENTLE),
        Reading("עז|רו לי לס|חוב את ה|סל", "ʔaz|ʁˈu lˈi lis|χˈov ʔˈet ha|sˈal"), "basket"),
    JEALOUS(Reading("מ|ק|נא", "me|ka|nˈe"), Reading("ה|ראו פ|נים מ|קנ|אות", "ha|ʁʔˈu pa|nˈim me|kan|ʔˈot"),
        listOf(Brows.ANGRY, Brows.WORRIED), listOf(Eyes.OPEN, Eyes.HEAVY), listOf(Mouth.LINE, Mouth.FROWN),
        Reading("ל|ח|בר ש|לי יש ע|פי|פון", "la|χa|vˈeʁ ʃe|lˈi jˈeʃ ʔa|fi|fˈon"), "kite");

    val face get() = Face(brows[0], eyes[0], mouth[0])
    fun fits(face: Face) = face.brows in brows && face.eyes in eyes && face.mouth in mouth
}

internal enum class Part(val reading: Reading) {
    BROWS(Reading("ה|ג|בות", "ha|ɡa|bˈot")), EYES(Reading("ה|עי|נ|יים", "ha|ʔej|nˈa|jim")), MOUTH(Reading("ה|פה", "ha|pˈe"))
}

private val wholeFace = Reading("ה|פ|נים", "ha|pa|nˈim")

private val simple = listOf(Emotion.HAPPY, Emotion.SAD, Emotion.ANGRY, Emotion.SURPRISED)

/** A friend in trouble and the thing that helps. */
internal enum class Trouble(val emotion: Emotion, val story: Reading, val help: String, val alsoHelps: String = "") {
    FALLEN(Emotion.SAD, Reading("ה|גלי|דה ש|לי נפ|לה", "ha|ɡli|dˈa ʃe|lˈi naf|lˈa"), "icecream"),
    HURT(Emotion.SAD, Reading("נ|פל|תי ו|נפ|צע|תי", "na|fˈal|ti ve|nif|tsˈa|ti"), "bandage"),
    LONELY(Emotion.SAD, Reading("אין לי עם מי ל|ש|חק", "ʔˈejn lˈi ʔˈim mˈi le|sa|χˈek"), "ball"),
    DARK(Emotion.AFRAID, Reading("ח|שוך כאן", "χa|ʃˈuχ kˈan"), "flashlight"),
    RAIN(Emotion.DISAPPOINTED, Reading("א|ני נר|טב ב|ג|שם", "ʔa|nˈi niʁ|tˈav ba|ɡˈe|ʃem"), "umbrella"),
    LOST(Emotion.WORRIED, Reading("אי|בד|תי את ה|מפ|ת|ח ש|לי", "ʔi|bˈad|ti ʔˈet ha|maf|tˈe|aχ ʃe|lˈi"), "key", alsoHelps = "flashlight"),
    BORED(Emotion.BORED, Reading("מ|ש|ע|מם לי", "me|ʃa|ʔa|mˈem lˈi"), "book"),
}

internal val things = mapOf(
    "icecream" to Reading("גלי|דה", "ɡli|dˈa"),
    "bandage" to Reading("פלס|טר", "plˈas|teʁ"),
    "ball" to Reading("כ|דור", "ka|dˈuʁ"),
    "flashlight" to Reading("פ|נס", "pa|nˈas"),
    "umbrella" to Reading("מט|רי|יה", "mit|ʁi|jˈa"),
    "key" to Reading("מפ|ת|ח", "maf|tˈe|aχ"),
    "book" to Reading("ס|פר", "sˈe|feʁ"),
    "hammer" to Reading("פ|טיש", "pa|tˈiʃ"),
    "scissors" to Reading("מס|פ|ר|יים", "mis|pa|ʁˈa|jim"),
    "ladder" to Reading("סו|לם", "su|lˈam"),
    "spoon" to Reading("כף", "kˈaf"),
)

private val useless = listOf("hammer", "scissors", "ladder", "spoon", "key", "bandage", "umbrella", "flashlight")

internal fun emotionRounds(level: Difficulty, random: Random): List<Challenge> {
    val kids = children.indices.shuffled(random)
    fun face(emotion: Emotion, kid: Int, whole: Boolean = false, shows: List<Emotion> = listOf(emotion)): FaceRound {
        // The face starts at least two parts away from the request, and from every feeling that fits the posture.
        val start = if (whole) (simple - emotion).random(random).face else generateSequence {
            Face(Brows.entries.random(random), Eyes.entries.random(random), Mouth.entries.random(random))
        }.first { face -> shows.all { listOf(face.brows in it.brows, face.eyes in it.eyes, face.mouth in it.mouth).count { right -> !right } >= 2 } }
        return FaceRound(emotion, kids[kid], start, if (whole) simple.shuffled(random) else emptyList())
    }
    fun body(body: Stance, kid: Int) = face(body.shows[0], kid, shows = body.shows).let { FaceRound(it.emotion, kids[kid], it.face, emptyList(), body) }
    fun help(trouble: Trouble, kid: Int, size: Int) = HelpRound(trouble, kids[kid],
        ((useless - trouble.help - trouble.alsoHelps).shuffled(random).take(size - 1) + trouble.help).shuffled(random))
    val troubles = Trouble.entries.shuffled(random)
    return when (level) {
        Difficulty.BABY -> simple.shuffled(random).mapIndexed { i, emotion -> face(emotion, i, whole = true) }
        Difficulty.LITTLE -> {
            val asked = (simple + listOf(Emotion.AFRAID, Emotion.TIRED, Emotion.BORED, Emotion.EXCITED, Emotion.SHY, Emotion.PROUD)).shuffled(random)
            listOf(face(asked[0], 0), face(asked[1], 1), help(troubles[0], 2, 3), face(asked[2], 3), help(troubles[1], 0, 3))
        }
        else -> {
            val asked = listOf(Emotion.WORRIED, Emotion.DISAPPOINTED, Emotion.PROUD, Emotion.FRUSTRATED, Emotion.CALM,
                Emotion.EMBARRASSED, Emotion.GRATEFUL, Emotion.JEALOUS).shuffled(random)
            listOf(face(asked[0], 0), body(Stance.entries.random(random), 1), help(troubles[0], 2, 5), face(asked[1], 3), help(troubles[1], 0, 5))
        }
    }
}

/** What the boy says, beside a picture of it. */
@Composable
private fun Bubble(story: Reading, picture: String?, reader: BoardReader<Reading>, modifier: Modifier = Modifier) {
    val assets = LocalContext.current.assets
    val image = remember(picture) { picture?.let { checkNotNull(assets.illustration("object_$it")) { it } } }
    Row(modifier.background(Color.White, RoundedCornerShape(20.dp)).border(2.dp, Color(0xFFE3B7BF), RoundedCornerShape(20.dp))
        .answerClick(onPreview = { reader.preview(story) }) { reader.preview(story) }.padding(horizontal = 14.dp, vertical = 8.dp).testTag("story"),
        Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        if (image != null) Image(image, null, Modifier.size(52.dp))
        Text(story.text, color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 26.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun moving(target: Pose): Pose {
    val spec = spring<Float>(dampingRatio = 0.55f, stiffness = 260f)
    val lift by animateFloatAsState(target.lift, spec, label = "lift")
    val tilt by animateFloatAsState(target.tilt, spec, label = "tilt")
    val open by animateFloatAsState(target.open, spec, label = "open")
    val bend by animateFloatAsState(target.bend, spec, label = "bend")
    val curve by animateFloatAsState(target.curve, spec, label = "curve")
    val gape by animateFloatAsState(target.gape, spring(stiffness = 260f), label = "gape")
    return Pose(lift, tilt, open.coerceAtLeast(0.05f), bend, curve, gape.coerceAtLeast(0f))
}

/**
 * The player shapes a face with the fingers, and the round ends by itself when it shows the asked emotion.
 * With [cycle], for BABY, the whole face changes at once and says what it shows.
 * With [body], the boy is seen from behind, and only his posture tells what he feels.
 */
internal class FaceRound(val emotion: Emotion, private val kid: Int, start: Face, val cycle: List<Emotion>, val body: Stance? = null) : Challenge {
    override val question = if (body == null) emotion.request else hisFace
    override val source = if (body != null) "הגוף שלו מראה מה הוא מרגיש" else if (cycle.isEmpty()) "הקישו על הגבות, על העיניים ועל הפה" else "הקישו על הפנים כדי לשנות אותן"
    override val autoReadings = if (body == null) listOf(emotion.story) else emptyList()
    override val readings get() = cycle.map { it.label }
    override val completionReading get() = emotion.label
    override val varietyKey get() = body?.let { "body-$it" } ?: emotion.name
    override val hint = TimedHint(4200)
    override val minimumHeight = if (body == null) 520.dp else 600.dp

    internal var face by mutableStateOf(start)
        private set

    private fun <T> List<T>.next(now: T, way: Int) = this[(indexOf(now) + way + size) % size]

    /** Moves one part to its next shape, or to the one before it. Returns true once the emotion shows. */
    internal fun turn(part: Part, way: Int = 1): Boolean? {
        hint.dismiss()
        face = if (cycle.isNotEmpty()) cycle.next(cycle.first { it.face == face }, way).face else when (part) {
            Part.BROWS -> face.copy(brows = Brows.entries.next(face.brows, way))
            Part.EYES -> face.copy(eyes = Eyes.entries.next(face.eyes, way))
            Part.MOUTH -> face.copy(mouth = Mouth.entries.next(face.mouth, way))
        }
        return true.takeIf { right }
    }

    /** A posture may show more than one feeling, and each of them is right. */
    private val right get() = body?.shows?.any { it.fits(face) } ?: emotion.fits(face)

    private fun wrong(part: Part) = when (part) {
        Part.BROWS -> face.brows !in emotion.brows
        Part.EYES -> face.eyes !in emotion.eyes
        Part.MOUTH -> face.mouth !in emotion.mouth
    }

    override fun onNumber(index: Int): Boolean? = Part.entries.getOrNull(index)?.let { turn(it) }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pose = moving(if (solved && !right) emotion.face.pose else face.pose)
        fun move(part: Part, way: Int) {
            val done = turn(part, way)
            if (done != null) answer(done) else if (cycle.isNotEmpty()) reader.preview(cycle.first { it.face == face }.label)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            if (body == null) Bubble(emotion.story, emotion.picture, reader) else Standing(children[kid], body, Modifier.fillMaxWidth().weight(0.62f))
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(28.dp)).background(Color(0xFFFCE4E1)).testTag("mirror").semantics {
                stateDescription = "${face.brows.name.lowercase()} ${face.eyes.name.lowercase()} ${face.mouth.name.lowercase()}"
            }, Alignment.Center) {
                val r = minOf(maxHeight * 0.36f, maxWidth * 0.34f)
                val top = maxHeight * 0.5f
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Color(0xFFFFF6EE), r.toPx() * 1.5f, Offset(size.width / 2, top.toPx()))
                    boy(children[kid], pose, Offset(size.width / 2, top.toPx()), r.toPx(), if (body == null) emotion.blush else 0f)
                }
                if (!solved) for ((part, y, high) in listOf(Triple(Part.BROWS, -0.42f, 0.42f), Triple(Part.EYES, 0.03f, 0.44f), Triple(Part.MOUTH, 0.58f, 0.6f))) {
                    val whole = cycle.isNotEmpty()
                    if (whole && part != Part.EYES) continue
                    val width = if (whole) r * 2f else r * 2.84f
                    val height = if (whole) r * 2f else r * high
                    val lit = hint.visible && (whole || wrong(part))
                    Box(Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset((maxWidth - width) / 2, top + (if (whole) 0.dp else r * y) - height / 2).size(width, height)
                        .border(if (lit) 4.dp else 0.dp, if (lit) Color(0xFFE79D13) else Color.Transparent, RoundedCornerShape(r * 0.2f))
                        .pointerInput(part) {
                            var moved = 0f
                            detectVerticalDragGestures(onDragStart = { moved = 0f }) { change, step ->
                                change.consume()
                                moved += step
                                // Every stretch of a drag moves the part by one shape.
                                if (abs(moved) > 44.dp.toPx()) {
                                    move(part, if (moved < 0) 1 else -1)
                                    moved = 0f
                                }
                            }
                        }.answerClick(onPreview = { reader.preview(if (whole) wholeFace else part.reading) }) { move(part, 1) }.testTag("part-${part.name}")
                        .semantics { contentDescription = (if (whole) wholeFace else part.reading).text }) {
                        if (!whole) Canvas(Modifier.align(AbsoluteAlignment.CenterRight).size(r * 0.22f, r * 0.36f)) { arrows() }
                    }
                }
            }
        }
    }
}

/** Shows that a part can be pushed up and down. */
private fun DrawScope.arrows() {
    for (up in listOf(true, false)) {
        val tip = if (up) 0f else size.height
        val base = if (up) size.height * 0.36f else size.height * 0.64f
        drawPath(Path().apply {
            moveTo(size.width / 2, tip)
            lineTo(size.width, base)
            lineTo(0f, base)
            close()
        }, Color(0xFFD6828C))
    }
}

/** A friend is in trouble, and the player hands over the one thing that helps. */
internal class HelpRound(val trouble: Trouble, private val kid: Int, val tray: List<String>) : Challenge {
    override val question = helpQuestion
    override val source = "גררו אליו את מה שיעזור"
    override val autoReadings = listOf(trouble.story)
    override val readings get() = tray.map(things::getValue)
    override val completionReading get() = things.getValue(trouble.help)
    override val missReading get() = missed?.let(things::getValue)
    override val varietyKey get() = trouble.name
    override val hint = TimedHint(4200)
    override val minimumHeight = 520.dp

    private var missed by mutableStateOf<String?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun give(thing: String): Boolean {
        hint.dismiss()
        missed = thing.takeIf { it != trouble.help }
        attempt++
        return thing == trouble.help
    }

    override fun onNumber(index: Int): Boolean? = tray.getOrNull(index)?.let(::give)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val assets = LocalContext.current.assets
        val pictures = remember { tray.associateWith { checkNotNull(assets.illustration("object_$it")) { it } } }
        val pose = moving(if (solved) Emotion.HAPPY.face.pose else trouble.emotion.face.pose)
        val shake = remember { Animatable(0f) }
        LaunchedEffect(attempt) {
            if (missed != null) {
                shake.snapTo(1f)
                shake.animateTo(0f, tween(500))
            }
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            Bubble(trouble.story, null, reader)
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(28.dp))
                .background(if (trouble == Trouble.DARK && !solved) Color(0xFF46507A) else Color(0xFFDDF0F7)).testTag("friend"), Alignment.Center) {
                val r = minOf(maxHeight * 0.31f, maxWidth * 0.3f)
                Canvas(Modifier.fillMaxSize()) { boy(children[kid], pose, Offset(size.width / 2, size.height * 0.46f), r.toPx()) }
                if (solved) Image(pictures.getValue(trouble.help), null, Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp).size(r * 0.95f))
            }
            if (!solved) Row(Modifier.fillMaxWidth().zIndex(1f).background(Color(0xFFE8D8BC), RoundedCornerShape(20.dp)).padding(10.dp),
                Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                for (thing in tray) {
                    var drag by remember { mutableStateOf(Offset.Zero) }
                    val lit = hint.visible && thing == trouble.help
                    val name = things.getValue(thing)
                    Box(Modifier.weight(1f, fill = false).widthIn(max = 112.dp).aspectRatio(1f).zIndex(if (drag == Offset.Zero) 0f else 1f).graphicsLayer {
                        translationX = if (missed == thing) sin(shake.value * 22f) * 10.dp.toPx() * shake.value else 0f
                    }.testTag("help-$thing").teaches("card", true, 0.5f to 0.5f, 0.5f to -1.2f).pointerInput(thing) {
                        detectDragGestures(onDragCancel = { drag = Offset.Zero }, onDragEnd = {
                            val thrown = drag.y < -size.height * 0.5f
                            drag = Offset.Zero
                            if (thrown) answer(give(thing))
                        }) { change, move ->
                            change.consume()
                            drag += move
                        }
                    }.background(Color.White, RoundedCornerShape(18.dp))
                        .border(if (lit) 5.dp else 2.dp, if (lit) Color(0xFFE79D13) else Color(0xFFDFD5BF), RoundedCornerShape(18.dp))
                        .answerClick(onPreview = { reader.preview(name) }) { answer(give(thing)) }.semantics { contentDescription = name.text }, Alignment.Center) {
                        Image(pictures.getValue(thing), null, Modifier.fillMaxSize(0.76f).offset { IntOffset(drag.x.roundToInt(), drag.y.roundToInt()) })
                    }
                }
            }
        }
    }
}

private val hisFace = Reading("ה|ראו את ה|פ|נים ש|לו", "ha|ʁʔˈu ʔˈet ha|pa|nˈim ʃe|lˈo")
private val helpQuestion = Reading("מה י|ע|זור לו?", "mˈa ja|ʔa|zˈoʁ lˈo")
