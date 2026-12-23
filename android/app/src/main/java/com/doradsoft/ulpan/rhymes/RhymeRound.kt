package com.doradsoft.ulpan.rhymes

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.science.illustration
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** One picture bead. [picture] is an illustration shared with the other games. */
internal class RhymeWord(val id: String, val reading: Reading, val picture: String = "object_$id")

/** Words that rhyme from the stressed vowel on. [ending] is how all of them end in writing. */
internal class RhymeFamily(val ending: String, vararg val words: RhymeWord)

private val shortPairs = listOf(
    RhymeFamily("ר", RhymeWord("candle", Reading("נר", "nˈeʁ")), RhymeWord("bouquet", Reading("זר", "zˈeʁ"))),
    RhymeFamily("וף", RhymeWord("monkey", Reading("קוף", "kˈof"), "organism_monkey"), RhymeWord("drum", Reading("תוף", "tˈof"))),
    RhymeFamily("ד", RhymeWord("hand", Reading("יד", "jˈad")), RhymeWord("jug", Reading("כד", "kˈad"))),
    RhymeFamily("ף", RhymeWord("nose", Reading("אף", "ʔˈaf")), RhymeWord("spoon", Reading("כף", "kˈaf"))),
    RhymeFamily("ן", RhymeWord("tooth", Reading("שן", "ʃˈen")), RhymeWord("nest", Reading("קן", "kˈen"))),
)
private val firstPairs = listOf(
    RhymeFamily("ית", RhymeWord("house", Reading("ב|ית", "bˈa|jit")), RhymeWord("olive", Reading("ז|ית", "zˈa|jit"))),
)
private val catPair = RhymeFamily("תול", RhymeWord("cat", Reading("ח|תול", "χa|tˈul")), RhymeWord("diaper", Reading("חי|תול", "χi|tˈul")))
private val sailPair = RhymeFamily("ירה", RhymeWord("boat", Reading("סי|רה", "si|ʁˈa")), RhymeWord("castle", Reading("טי|רה", "ti|ʁˈa")))
private val longPairs = listOf(
    catPair,
    RhymeFamily("לון", RhymeWord("balloon", Reading("ב|לון", "ba|lˈon")), RhymeWord("window", Reading("ח|לון", "χa|lˈon"))),
    RhymeFamily("גל", RhymeWord("leg", Reading("ר|גל", "ʁˈe|ɡel")), RhymeWord("flag", Reading("ד|גל", "dˈe|ɡel"))),
    RhymeFamily("רח", RhymeWord("flower", Reading("פ|רח", "pˈe|ʁaχ")), RhymeWord("ice", Reading("ק|רח", "kˈe|ʁaχ"))),
    RhymeFamily("יטה", RhymeWord("bed", Reading("מי|טה", "mi|tˈa")), RhymeWord("wheat", Reading("חי|טה", "χi|tˈa"), "organism_wheat")),
    RhymeFamily("ין", RhymeWord("eye", Reading("ע|ין", "ʔˈa|jin")), RhymeWord("wine", Reading("י|ין", "jˈa|jin"))),
    RhymeFamily("יל", RhymeWord("elephant", Reading("פיל", "pˈil")), RhymeWord("coat", Reading("מ|עיל", "me|ʔˈil"))),
)
private val threes = listOf(
    RhymeFamily("ייה", RhymeWord("umbrella", Reading("מט|רי|יה", "mit|ʁi|jˈa")), RhymeWord("mushroom", Reading("פט|רי|יה", "pit|ʁi|jˈa")),
        RhymeWord("cookie", Reading("עו|גי|יה", "ʔu|ɡi|jˈa")), RhymeWord("candy", Reading("סו|כ|רי|יה", "su|kaʁ|i|jˈa"))),
    RhymeFamily("יים", RhymeWord("glasses", Reading("מש|ק|פ|יים", "miʃ|ka|fˈa|jim")), RhymeWord("bicycle", Reading("או|פ|נ|יים", "ʔo|fa|nˈa|jim")),
        RhymeWord("pants", Reading("מכ|נ|ס|יים", "miχ|na|sˈa|jim")), RhymeWord("socks", Reading("גר|ב|יים", "ɡaʁ|bˈa|jim")),
        RhymeWord("scissors", Reading("מס|פ|ר|יים", "mis|pa|ʁˈa|jim"))),
    RhymeFamily("ון", RhymeWord("balloon", Reading("ב|לון", "ba|lˈon")), RhymeWord("window", Reading("ח|לון", "χa|lˈon")),
        RhymeWord("lemon", Reading("לי|מון", "li|mˈon")), RhymeWord("bell", Reading("פ|ע|מון", "pa|ʔa|mˈon")),
        RhymeWord("clock", Reading("ש|עון", "ʃa|ʔˈon")), RhymeWord("pencil", Reading("עי|פ|רון", "ʔi|pa|ʁˈon"))),
    RhymeFamily("ית", RhymeWord("car", Reading("מ|כו|נית", "me|χo|nˈit")), RhymeWord("taxi", Reading("מו|נית", "mo|nˈit")),
        RhymeWord("rocket", Reading("ח|ל|לית", "χa|la|lˈit"))),
    RhymeFamily("ין", RhymeWord("crocodile", Reading("ת|נין", "ta|nˈin")), RhymeWord("dolphin", Reading("דול|פין", "dol|fˈin"), "organism_dolphin"),
        RhymeWord("penguin", Reading("פינג|ווין", "pinɡ|vˈin"), "organism_penguin")),
)

/** The rhyme families of a level, and how many beads of each one make a string. */
internal fun rhymeFamilies(level: Difficulty) = when (level) {
    Difficulty.BABY -> shortPairs + firstPairs + catPair + sailPair
    Difficulty.LITTLE -> longPairs + shortPairs
    else -> threes
}

private val pairQuestion = Reading("מת|חו חוט בין שתי מי|לים ש|מת|חר|זות", "mit|χˈu χˈut bˈen ʃtˈej mi|lˈim ʃe|mit|χaʁ|zˈot")
private val threeQuestion = Reading("הש|חי|לו י|חד ש|לוש מי|לים ש|מת|חר|זות", "haʃ|χˈi|lu jˈa|χad ʃa|lˈoʃ mi|lˈim ʃe|mit|χaʁ|zˈot")

/** Rhymes and beads are the same word in Hebrew, so every rhyme found is threaded on a string of beads. */
internal fun rhymeRounds(level: Difficulty, random: Random): List<Challenge> {
    val families = rhymeFamilies(level).shuffled(random)
    if (level == Difficulty.BIG) {
        // Every family rests in at least one round and every round differs from the last.
        return List(4) { round -> RhymeRound(families.indices.map { families[(it + round) % families.size] }.take(3)
            .map { RhymeFamily(it.ending, *it.words.toList().shuffled(random).take(3).toTypedArray()) }, random) }
    }
    return families.chunked(if (level == Difficulty.BABY) 2 else 4).filter { it.size > 1 }.take(if (level == Difficulty.BABY) 4 else 3)
        .map { RhymeRound(it, random) }
}

private val threads = listOf(Color(0xFF16806E), Color(0xFFD9542B), Color(0xFF5A63C4), Color(0xFFB8397F))
private val loose = Color(0xFFE79D13)

internal class RhymeRound(val families: List<RhymeFamily>, random: Random) : Challenge {
    /** How many beads make a string. */
    val length = families.first().words.size
    val pairs = length == 2
    /** Pairs stand on two sides, the first half on the right. Longer strings lie around a ring. */
    val beads: List<RhymeWord>
    private val home = families.flatMapIndexed { index, family -> family.words.map { it to index } }.toMap()

    init {
        val laid = families.map { it.words.toList().shuffled(random) }
        beads = if (pairs) {
            val right = laid.map { it[0] }.shuffled(random)
            var left: List<RhymeWord>
            // Straight lines all the way would give the rhymes away.
            do left = laid.map { it[1] }.shuffled(random)
            while (families.size > 2 && right.indices.all { home[right[it]] == home[left[it]] })
            right + left
        } else laid.flatten().shuffled(random)
    }

    override val question = if (pairs) pairQuestion else threeQuestion
    override val source = "הקשיבו לסוף המילה"
    override val readings get() = beads.map { it.reading }
    override val completionReading get() = found.lastOrNull()?.let { families[it].words.last().reading }
    override val varietyKey get() = beads.joinToString(",") { it.id }
    override val hint = TimedHint(4200)
    override val minimumHeight = if (families.size > 3) 620.dp else 540.dp
    override val progressValue get() = found.size

    /** Finished families in the order they were threaded. */
    internal var found by mutableStateOf(emptyList<Int>())
        private set
    /** Beads on the loose thread. */
    internal var strung by mutableStateOf(emptyList<Int>())
        private set
    private var missed by mutableStateOf(emptyList<Int>())
    private var attempt by mutableIntStateOf(0)

    internal fun family(bead: Int) = home.getValue(beads[bead])
    private fun side(bead: Int) = bead < beads.size / 2

    /** Returns false when the thread snaps, and true when the last string is complete. */
    internal fun thread(bead: Int): Boolean? {
        if (bead !in beads.indices || family(bead) in found || bead in strung) return null
        hint.dismiss()
        // Another bead of the same side replaces the first one.
        if (pairs && strung.size == 1 && side(strung[0]) == side(bead)) strung = emptyList()
        val next = strung + bead
        if (family(next[0]) != family(bead)) {
            missed = next
            attempt++
            strung = emptyList()
            return false
        }
        if (next.size < length) {
            strung = next
            return null
        }
        strung = emptyList()
        found = found + family(bead)
        return if (found.size == families.size) true else null
    }

    internal fun drop() {
        strung = emptyList()
    }

    override fun onNumber(index: Int): Boolean? = thread(index)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val assets = LocalContext.current.assets
        val pictures = remember { beads.map { checkNotNull(assets.illustration(it.picture)) } }
        val done = if (solved && found.size < families.size) families.indices.toList() else found
        val snap = remember { Animatable(0f) }
        LaunchedEffect(attempt) {
            if (attempt > 0) {
                snap.snapTo(1f)
                snap.animateTo(0f, tween(650))
            }
        }
        val hinted = if (hint.visible) strung.firstOrNull()?.let(::family) ?: families.indices.firstOrNull { it !in found } else null
        BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp)) {
            val layout = RhymeLayout(maxWidth.value, maxHeight.value, beads.size, pairs, done.size)
            val places = beads.indices.map { bead ->
                val order = done.indexOf(family(bead))
                val goal = if (order < 0) layout.loose(bead)
                    else layout.strung(order, beads.indices.filter { family(it) == family(bead) }.indexOf(bead), length, families.size, solved)
                val spring = spring<Float>(dampingRatio = 0.75f, stiffness = 130f)
                val x by animateFloatAsState(goal.x, spring, label = "x")
                val y by animateFloatAsState(goal.y, spring, label = "y")
                val side by animateFloatAsState(goal.side, spring, label = "side")
                BeadPlace(x, y, side)
            }
            val current by rememberUpdatedState(places)
            var finger by remember { mutableStateOf<Offset?>(null) }
            fun choose(bead: Int): Boolean? {
                val before = strung.size + found.size
                val result = thread(bead)
                if (result == null && strung.size + found.size != before || bead in strung) reader.preview(beads[bead].reading)
                result?.let(answer)
                return result
            }
            Box(Modifier.fillMaxSize().testTag("rhyme-board").pointerInput(solved) {
                if (solved) return@pointerInput
                fun bead(at: Offset) = current.indices.firstOrNull {
                    family(it) !in found && (Offset(current[it].x.dp.toPx(), current[it].y.dp.toPx()) - at).getDistance() < current[it].side.dp.toPx() * 0.5f
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val start = bead(down.position) ?: return@awaitEachGesture
                    var dragging = false
                    try {
                        while (true) {
                            val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                            if (!dragging && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                dragging = true
                                if (start !in strung) {
                                    drop()
                                    choose(start)
                                }
                            }
                            if (dragging) {
                                change.consume()
                                finger = change.position
                                val over = bead(change.position)
                                val stringsBefore = found.size
                                // The thread passes over a bead of its own side without picking it up.
                                if (over != null && over !in strung && !(pairs && side(over) == side(start))) {
                                    if (choose(over) == false || found.size > stringsBefore) break
                                }
                            }
                            if (!change.pressed) break
                        }
                    } finally {
                        finger = null
                        if (dragging) drop()
                    }
                }
            }) {
                Canvas(Modifier.fillMaxSize()) {
                    fun at(bead: Int) = Offset(places[bead].x.dp.toPx(), places[bead].y.dp.toPx())
                    if (!solved) {
                        tray(layout.cord.height.dp.toPx())
                        necklace(layout.cord)
                    }
                    for ((order, family) in done.withIndex()) {
                        string(beads.indices.filter { family(it) == family }.map(::at), threads[order % threads.size])
                    }
                    string(strung.map(::at) + listOfNotNull(finger.takeIf { strung.isNotEmpty() }), loose)
                    if (snap.value > 0f && missed.size > 1) {
                        // The thread snaps in the middle and both ends fall.
                        val from = at(missed[missed.size - 2])
                        val to = at(missed.last())
                        val fall = Offset(0f, (1 - snap.value) * 60.dp.toPx())
                        string(listOf(from, from + (to - from) * 0.42f * snap.value + fall), Color(0xFFB53121))
                        string(listOf(to, to + (from - to) * 0.42f * snap.value + fall), Color(0xFFB53121))
                    }
                }
                for (bead in beads.indices) {
                    val order = done.indexOf(family(bead))
                    val shade = when {
                        order >= 0 -> threads[order % threads.size]
                        bead in strung || family(bead) == hinted -> loose
                        else -> Color(0xFFD5B98A)
                    }
                    Bead(beads[bead], pictures[bead], places[bead], shade, lit = order < 0 && shade == loose,
                        shake = if (bead in missed) snap.value else 0f, enabled = order < 0,
                        label = if (solved || !pairs && order < 0) families[family(bead)].ending.length else null, solved = solved) { choose(bead) }
                }
            }
        }
    }
}

internal class BeadPlace(val x: Float, val y: Float, val side: Float)

/** Positions in dp. The finished necklace hangs over the board, and fills it once the round is solved. */
internal class RhymeLayout(val width: Float, val height: Float, val count: Int, val pairs: Boolean, val done: Int) {
    private val top = if (width < 600) 62f else 74f
    val cord = Size(width, top)

    fun loose(bead: Int): BeadPlace {
        val room = height - top
        if (pairs) {
            val rows = count / 2
            val side = minOf(room / rows * 0.88f, width * 0.32f, 150f)
            val reach = minOf(width * 0.32f, 290f)
            return BeadPlace(width / 2 + if (bead < rows) reach else -reach, top + room * (bead % rows + 0.5f) / rows, side)
        }
        val side = minOf(width * 0.235f, room * 0.235f, 112f)
        // The name under each bead needs a little room as well.
        val spot = ring((minOf(width, 800f) - side) / 2 * 0.95f, (room - side - 40f) / 2, bead / count.toFloat())
        return BeadPlace(width / 2 + spot.x, top + room / 2 - 10f + spot.y, side)
    }

    /** A point on an ellipse, after walking the given share of its outline from the top. */
    private fun ring(across: Float, down: Float, share: Float): Offset {
        val points = List(181) { step ->
            val angle = 2 * PI.toFloat() * step / 180 - PI.toFloat() / 2
            Offset(cos(angle) * across, sin(angle) * down)
        }
        var left = points.zipWithNext { a, b -> (b - a).getDistance() }.sum() * share
        for ((a, b) in points.zipWithNext()) {
            left -= (b - a).getDistance()
            if (left < 0) return a
        }
        return points[0]
    }

    fun strung(order: Int, index: Int, length: Int, families: Int, solved: Boolean): BeadPlace {
        if (solved) {
            // Each rhyme gets its own string, with the words below the pictures.
            val side = minOf(width / length * 0.66f, height / families * 0.64f, 128f)
            val step = minOf(width / length, side * 1.7f)
            return BeadPlace(width / 2 + ((length - 1) / 2f - index) * step, height * (order + 0.5f) / families - side * 0.12f, side)
        }
        val total = families * length
        val share = (order * length + index + 0.7f) / (total + 0.4f)
        val side = minOf(width * 0.94f / total * 0.92f, top * 0.68f)
        return BeadPlace(width * (0.97f - 0.94f * share), sag(share) * top, side)
    }

    companion object {
        /** The height of the hanging cord, as a share of its strip. */
        fun sag(share: Float) = 0.3f + 0.34f * 4 * share * (1 - share)
    }
}

/** The jeweller's tray that holds the loose beads. */
private fun DrawScope.tray(top: Float) {
    val at = Offset(1.dp.toPx(), top)
    val area = Size(size.width - 2.dp.toPx(), size.height - top)
    val corner = CornerRadius(28.dp.toPx())
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFE3F1EC), Color(0xFFCFE6DE)), top, size.height), at, area, corner)
    drawRoundRect(Color(0xFF9CC7B8), at, area, corner, style = Stroke(2.dp.toPx()))
}

private fun DrawScope.necklace(strip: Size) {
    val path = Path()
    for (i in 0..30) {
        val x = size.width * (0.97f - 0.94f * i / 30f)
        val y = RhymeLayout.sag(i / 30f) * strip.height.dp.toPx()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path, Color(0xFFB08A55), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
    for (share in listOf(0f, 1f)) drawCircle(Color(0xFFD9A441), 5.dp.toPx(),
        Offset(size.width * (0.97f - 0.94f * share), RhymeLayout.sag(share) * strip.height.dp.toPx()))
}

private fun DrawScope.string(points: List<Offset>, color: Color) {
    if (points.size < 2) return
    val path = Path().apply {
        moveTo(points[0].x, points[0].y)
        for (point in points.drop(1)) lineTo(point.x, point.y)
    }
    drawPath(path, Color.White, style = Stroke(10.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, color, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

@Composable
private fun BoxScope.Bead(
    word: RhymeWord, picture: ImageBitmap, place: BeadPlace, shade: Color, lit: Boolean, shake: Float, enabled: Boolean,
    label: Int?, solved: Boolean, pick: () -> Unit,
) {
    val side = place.side.dp
    Column(
        Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(place.x.dp - 80.dp, (place.y - place.side / 2).dp).width(160.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(side).graphicsLayer {
                translationX = sin(shake * 24f) * 9.dp.toPx() * shake
            }.clip(CircleShape).background(Brush.radialGradient(listOf(Color.White, Color(0xFFFFF3DA)))).border(beadRim(side, lit), shade, CircleShape)
                .clickable(enabled = enabled, onClick = pick).testTag("rhyme-${word.id}")
                .semantics { contentDescription = word.reading.text },
            contentAlignment = Alignment.Center,
        ) {
            Image(picture, null, Modifier.size(side * 0.62f))
        }
        if (label != null) {
            val text = word.reading.text
            Text(buildAnnotatedString {
                append(text.dropLast(label))
                // The shared ending only lights up after the rhyme was found by ear.
                withStyle(if (solved) SpanStyle(color = shade) else SpanStyle()) { append(text.takeLast(label)) }
            }, Modifier.padding(top = 2.dp).background(Paper.copy(alpha = 0.85f), RoundedCornerShape(8.dp)).padding(horizontal = 6.dp),
                color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = if (solved) 20.sp else 16.sp, maxLines = 1)
        }
    }
}

private fun beadRim(side: Dp, lit: Boolean) = side * if (lit) 0.075f else 0.05f
