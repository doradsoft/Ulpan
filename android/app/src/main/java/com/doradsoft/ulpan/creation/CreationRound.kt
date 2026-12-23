package com.doradsoft.ulpan.creation

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.science.illustration
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Only what the plain text of Genesis 1 names. [picture] is an illustration of the classification games. */
internal enum class Creation(val day: Int, val reading: Reading, val picture: String? = null) {
    LIGHT(1, Reading("אור", "ʔˈoʁ")),
    SKY(2, Reading("ר|קי|ע", "ʁa|kˈi|ʔa")),
    LAND(3, Reading("י|ב|שה", "ja|ba|ʃˈa")),
    TREE(3, Reading("עץ", "ʔˈets"), "organism_palm"),
    WHEAT(3, Reading("חי|טה", "χi|tˈa"), "organism_wheat"),
    FLOWERS(3, Reading("פר|חים", "pʁa|χˈim"), "organism_tulip"),
    SUN(4, Reading("ש|מש", "ʃˈe|meʃ")),
    MOON(4, Reading("י|ר|ח", "ja|ʁˈe|aχ")),
    STARS(4, Reading("כו|כ|בים", "ko|χa|vˈim")),
    DOLPHIN(5, Reading("דול|פין", "dol|fˈin"), "organism_dolphin"),
    SHARK(5, Reading("כ|ריש", "ka|ʁˈiʃ"), "organism_shark"),
    WHALE(5, Reading("לוו|יי|תן", "liv|ja|tˈan"), "organism_whale"),
    DOVE(5, Reading("יו|נה", "jo|nˈa"), "organism_dove"),
    OWL(5, Reading("ינ|שוף", "jan|ʃˈuf"), "organism_owl"),
    PARROT(5, Reading("תו|כי", "tˈu|ki"), "organism_parrot"),
    LION(6, Reading("אר|יה", "ʔaʁ|jˈe"), "organism_lion"),
    HORSE(6, Reading("סוס", "sˈus"), "organism_horse"),
    MONKEY(6, Reading("קוף", "kˈof"), "organism_monkey"),
    ADAM(6, Reading("א|דם", "ʔa|dˈam")),
}

private val dayQuestions = listOf(
    Reading("מה הת|ח|דש ב|עו|לם ב|יום ה|רא|שון?", "mˈa hit|χa|dˈeʃ ba|ʔo|lˈam ba|jˈom ha|ʁi|ʃˈon"),
    Reading("מה הת|ח|דש ב|עו|לם ב|יום ה|ש|ני?", "mˈa hit|χa|dˈeʃ ba|ʔo|lˈam ba|jˈom ha|ʃe|nˈi"),
    Reading("מה הת|ח|דש ב|עו|לם ב|יום הש|לי|שי?", "mˈa hit|χa|dˈeʃ ba|ʔo|lˈam ba|jˈom haʃ|li|ʃˈi"),
    Reading("מה הת|ח|דש ב|עו|לם ב|יום ה|ר|בי|עי?", "mˈa hit|χa|dˈeʃ ba|ʔo|lˈam ba|jˈom ha|ʁe|vi|ʔˈi"),
    Reading("מה הת|ח|דש ב|עו|לם ב|יום ה|ח|מי|שי?", "mˈa hit|χa|dˈeʃ ba|ʔo|lˈam ba|jˈom ha|χa|mi|ʃˈi"),
    Reading("מה הת|ח|דש ב|עו|לם ב|יום ה|שי|שי?", "mˈa hit|χa|dˈeʃ ba|ʔo|lˈam ba|jˈom ha|ʃi|ʃˈi"),
    Reading("ב|יום הש|בי|עי נ|חים. אל תיג|עו בכ|לום!", "ba|jˈom haʃ|vi|ʔˈi na|χˈim. ˈal tiɡ|ʔˈu biχ|lˈum"),
)

private val verses = listOf(
    "״ויהי אור״ · בראשית א׳, ג׳", "״יהי רקיע בתוך המים״ · בראשית א׳, ו׳", "״ותוצא הארץ דשא״ · בראשית א׳, י״ב",
    "״ויעש אלקים את שני המאורות״ · בראשית א׳, ט״ז", "״ועוף יעופף על הארץ״ · בראשית א׳, כ׳",
    "״והנה טוב מאד״ · בראשית א׳, ל״א", "״וישבת ביום השביעי״ · בראשית ב׳, ב׳",
)

/** How many times the Torah says "כי טוב" on each of the six days (Genesis 1:4, 10, 12, 18, 21, 25). */
internal val goodCounts = listOf(1, 0, 2, 1, 1, 1)

/** Creations of a later day that are easy to confuse with this one. BIG always meets one that is not in the world yet. */
private val lookalikes = mapOf(
    1 to listOf(Creation.SUN), 2 to listOf(Creation.LAND), 3 to listOf(Creation.SUN),
    4 to listOf(Creation.DOVE), 5 to listOf(Creation.LION, Creation.HORSE), 6 to listOf(Creation.DOVE, Creation.OWL, Creation.PARROT, Creation.DOLPHIN),
)

/** Seven rounds build one world. Each round starts with everything the earlier days added. */
internal fun creationRounds(level: Difficulty, random: Random): List<Challenge> {
    val (choices, most) = when (level) {
        Difficulty.BABY -> 2 to 1
        Difficulty.LITTLE -> 4 to 2
        else -> 6 to 3
    }
    var world = emptyList<Creation>()
    val days = (1..6).map { day ->
        val own = Creation.entries.filter { it.day == day }
        // The land comes first, because the plants grow on it. The day of Adam always includes him.
        val anchor = own.filter { it == Creation.LAND || it == Creation.ADAM }
        val targets = (anchor + (own - anchor.toSet()).shuffled(random)).take(most)
        val near = lookalikes.getValue(day)
        val others = Creation.entries.filter { it.day != day && it !in world }.shuffled(random)
        val decoys = if (level == Difficulty.BIG) others.sortedByDescending { it in near }.take(1) + others.filter { it !in near }
            else others.filter { it !in near }
        CreationRound(day, world, targets, (targets + decoys.take(choices - targets.size)).shuffled(random),
            stamps = level == Difficulty.BIG).also { world = world + targets }
    }
    return days + CreationRound(7, world, emptyList(), emptyList(), stamps = false)
}

internal class CreationRound(
    val day: Int, val world: List<Creation>, val targets: List<Creation>, val tray: List<Creation>, val stamps: Boolean,
) : Challenge {
    override val question = dayQuestions[day - 1]
    override val source = if (day == 7) "שבת! העולם שלם, והנר יאיר כשתנוחו" else "גררו אל העולם את מה שהתחדש בו היום"
    override val readings get() = tray.map { it.reading }
    override val completionReading get() = placed.lastOrNull()?.reading
    override val varietyKey get() = "$day:$tray"
    override val hint = if (day == 7) null else TimedHint(4200)
    override val minimumHeight = 520.dp

    internal var placed by mutableStateOf(emptyList<Creation>())
        private set
    /** The pictures are in place and the player counts how many times "כי טוב" was said. */
    internal var stamping by mutableStateOf(false)
        private set
    internal var seals by mutableIntStateOf(0)
        private set
    private var rested by mutableStateOf(false)
    private var miss by mutableStateOf<Creation?>(null)
    private var attempt by mutableIntStateOf(0)

    override val progressValue get() = placed.size + if (stamping) 1 else 0

    /** Returns false for something of another day and true when the day is complete. */
    internal fun place(creation: Creation): Boolean? {
        if (stamping || creation in placed || creation !in tray || placed.size == targets.size) return null
        hint?.dismiss()
        if (creation !in targets) {
            miss = creation
            attempt++
            return false
        }
        miss = null
        placed = placed + creation
        if (placed.size < targets.size) return null
        if (!stamps) return true
        stamping = true
        return null
    }

    internal fun stamp() {
        if (stamping && seals < 3) seals++
    }

    internal fun finishStamps(): Boolean? {
        if (!stamping) return null
        hint?.dismiss()
        if (seals != goodCounts[day - 1]) {
            seals = 0
            return false
        }
        stamping = false
        return true
    }

    internal fun rest(): Boolean? = if (day != 7 || rested) null else true.also { rested = true }

    override fun onNumber(index: Int): Boolean? = tray.getOrNull(index)?.let(::place)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val assets = LocalContext.current.assets
        val pictures = remember {
            Creation.entries.mapNotNull { item -> item.picture?.let { item to checkNotNull(assets.illustration(it)) } }.toMap()
        }
        val drift by rememberInfiniteTransition(label = "drift").animateFloat(0f, 2 * PI.toFloat(),
            infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "drift")
        val now = if (solved) targets else placed
        val grown = Creation.entries.map { item ->
            animateFloatAsState(if (item in world || item in now) 1f else 0f, tween(900, easing = FastOutSlowInEasing), label = item.name)
        }
        val candle = remember { Animatable(if (solved) 1f else 0f) }
        Column(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).testTag("creation-world")) {
                Canvas(Modifier.fillMaxSize()) {
                    drawWorld({ grown[it.ordinal].value }, pictures, drift, candle.value.takeIf { day == 7 })
                }
                if (stamping || stamps && solved) Row(Modifier.align(Alignment.TopCenter).padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(if (solved) goodCounts[day - 1] else seals) { Seal("כי טוב", 62) }
                    if (solved && day == 6) Seal("טוב מאד", 78)
                }
                if (solved) Text(verses[day - 1], Modifier.align(Alignment.BottomCenter).padding(8.dp)
                    .background(Paper.copy(alpha = 0.92f), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 4.dp),
                    color = Ink, fontFamily = Heading, fontWeight = FontWeight.Bold, fontSize = 17.sp, textAlign = TextAlign.Center)
                if (day == 7 && !solved) Rest(candle, answer)
            }
            when {
                solved || day == 7 -> Unit
                stamping -> Stamps(answer)
                else -> Tray(pictures, drift, reader, answer)
            }
        }
    }

    /** The seventh day asks for the opposite of playing: the candle only grows while nobody touches the world. */
    @Composable
    private fun BoxScope.Rest(candle: Animatable<Float, AnimationVector1D>, answer: (Boolean) -> Unit) {
        var touches by remember { mutableIntStateOf(0) }
        LaunchedEffect(touches) {
            if (touches > 0) candle.animateTo(0f, tween(300))
            candle.animateTo(1f, tween(REST_MILLIS, easing = LinearEasing))
            rest()?.let(answer)
        }
        Box(Modifier.fillMaxSize().testTag("creation-rest").pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.changes.any { it.pressed && !it.previousPressed }) touches++
                }
            }
        })
        if (touches > 0) Text("ששש... היום נחים", Modifier.align(Alignment.TopCenter).padding(12.dp)
            .background(Paper, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 6.dp),
            color = Teal, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }

    @Composable
    private fun Tray(pictures: Map<Creation, ImageBitmap>, drift: Float, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val shake = remember { Animatable(0f) }
        LaunchedEffect(attempt) {
            if (attempt > 0) {
                shake.snapTo(1f)
                shake.animateTo(0f, tween(500))
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().zIndex(1f), contentAlignment = Alignment.Center) {
            // Six cards take two rows on a phone.
            val columns = if (tray.size > 4 && maxWidth < 600.dp) 3 else tray.size
            val card = minOf((maxWidth - 8.dp * (columns - 1)) / columns, 140.dp)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in tray.chunked(columns)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (item in row) {
                        var drag by remember { mutableStateOf(Offset.Zero) }
                        var held by remember { mutableStateOf(false) }
                        val gone = item in placed
                        val lit = hint?.visible == true && item in targets && !gone
                        fun choose() {
                            val result = place(item)
                            if (result == null && item in placed) reader.preview(item.reading)
                            result?.let(answer)
                        }
                        Column(
                            Modifier.width(card).zIndex(if (held) 1f else 0f).graphicsLayer {
                                translationX = drag.x + if (miss == item) sin(shake.value * 22f) * 10.dp.toPx() * shake.value else 0f
                                translationY = drag.y
                                alpha = if (gone) 0f else 1f
                                scaleX = if (held) 1.12f else 1f
                                scaleY = scaleX
                            }.testTag("creation-${item.name}").pointerInput(item) {
                                detectDragGestures(onDragStart = { held = true }, onDragCancel = { held = false; drag = Offset.Zero },
                                    onDragEnd = {
                                        // Anything released above its card has been thrown into the world.
                                        val thrown = drag.y < -size.height * 0.5f
                                        held = false
                                        drag = Offset.Zero
                                        if (thrown) choose()
                                    }) { change, move ->
                                    change.consume()
                                    drag += move
                                }
                            }.clip(RoundedCornerShape(18.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xFF25406B), Color(0xFF16284A))))
                                .border(if (lit) 4.dp else 1.5.dp, if (lit) Color(0xFFFFC94A) else Color(0xFF6C8CC4), RoundedCornerShape(18.dp))
                                .clickable(enabled = !gone) { choose() }
                                .semantics { contentDescription = item.reading.text }.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Canvas(Modifier.size(minOf(card * 0.62f, 78.dp))) { drawCreation(item, center, size.width, pictures, drift) }
                            Text(item.reading.text, color = Color.White, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Stamps(answer: (Boolean) -> Unit) {
        Row(
            Modifier.fillMaxWidth().background(Color(0xFFFBEFD0), RoundedCornerShape(20.dp))
                .border(2.dp, Color(0xFFD9B777), RoundedCornerShape(20.dp)).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("כמה פעמים נאמר ״כי טוב״ ביום הזה? החתימו, או סיימו בלי חותמת", Modifier.weight(1f), color = Ink,
                fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            val shown = hint?.visible == true
            Box(Modifier.clip(CircleShape).clickable { stamp() }.testTag("creation-stamp")
                .semantics { contentDescription = "חותמת כי טוב" }) {
                Seal(if (shown) "${goodCounts[day - 1]}" else "כי טוב", 72)
            }
            Pressable(Modifier.width(92.dp), Teal, Ink, tag = "creation-done",
                onClick = { finishStamps()?.let(answer) }) {
                Text("סיימתי", Modifier.fillMaxWidth().padding(vertical = 14.dp), color = Color.White, fontFamily = Body,
                    fontWeight = FontWeight.Bold, fontSize = 17.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

private const val REST_MILLIS = 5000

@Composable
private fun Seal(text: String, side: Int) {
    Box(
        Modifier.size(side.dp).background(Brush.radialGradient(listOf(Color(0xFFFFE28A), Color(0xFFE2A526))), CircleShape)
            .border(3.dp, Color(0xFFB47B12), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color(0xFF5A3A05), fontFamily = Heading, fontWeight = FontWeight.Bold,
            fontSize = (side * 0.25f).sp, lineHeight = (side * 0.28f).sp, textAlign = TextAlign.Center)
    }
}
