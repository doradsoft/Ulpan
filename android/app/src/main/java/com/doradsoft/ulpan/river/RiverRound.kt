package com.doradsoft.ulpan.river

import androidx.compose.animation.core.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.weather.rememberPictures
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.sin
import kotlinx.coroutines.delay

internal val everyoneOver = Reading("כו|לם ע|ברו!", "ku|lˈam ʔav|ʁˈu")
private val sailAway = Reading("שוט!", "ʃˈut")
private val toIsland = Reading("לאי!", "laʔˈi")
private val toBank = Reading("לג|דה!", "laɡa|dˈa")
private val walk = Reading("ק|די|מה!", "ka|dˈi|ma")
private val back = Reading("צ|עד א|חו|רה", "tsˈa|ʔad ʔa|χˈo|ʁa")
private val restart = Reading("מ|הת|ח|לה", "me|hat|χa|lˈa")
private val whoRows = Reading("מי מ|שיט?", "mˈi me|ʃˈit")

internal val Rule.question get() = when (this) {
    Rule.EATEN -> Reading("מע|בי|רים את כו|לם ואף א|חד לא נ|א|כל!", "maʔa|vi|ʁˈim ʔˈet ku|lˈam veʔˈaf ʔe|χˈad lˈo ne|ʔe|χˈal")
    Rule.WEIGHT -> Reading("מע|בי|רים את כו|לם וה|סי|רה לא שו|ק|עת!", "maʔa|vi|ʁˈim ʔˈet ku|lˈam veha|si|ʁˈa lˈo ʃo|kˈa|ʔat")
    Rule.WOLVES -> Reading("מע|בי|רים את כו|לם בלי רוב לז|א|בים!", "maʔa|vi|ʁˈim ʔˈet ku|lˈam blˈi ʁˈov laze|ʔe|vˈim")
    Rule.LANTERN -> Reading("מע|בי|רים את כו|לם לפ|ני שי|ג|מר הז|מן!", "maʔa|vi|ʁˈim ʔˈet ku|lˈam lif|nˈej ʃeji|ɡa|mˈeʁ haz|mˈan")
}

internal val Rule.miss get() = when (this) {
    Rule.EATEN -> Reading("אי אפ|שר להש|איר או|תם ל|בד!", "ʔˈi ʔef|ʃˈaʁ lehaʃ|ʔˈiʁ ʔo|tˈam le|vˈad")
    Rule.WEIGHT -> Reading("כ|בד מ|די!", "ka|vˈed mi|dˈaj")
    Rule.WOLVES -> Reading("יש כאן רוב לז|א|בים!", "jˈeʃ kˈan ʁˈov laze|ʔe|vˈim")
    Rule.LANTERN -> Reading("נג|מר הז|מן!", "niɡ|mˈaʁ haz|mˈan")
}

/** The board is laid out from the left, and its texts are read from the right. */
private fun rtl(text: String) = "\u2067$text\u2069"

/** Everyone has to cross. A crossing that goes wrong is shown, and then it is as if it was not made. */
internal class RiverRound(val crossing: Crossing) : Challenge {
    private class Step(val at: IntArray, val boat: Int, val used: Int)

    private val who = crossing.who
    private val rule = crossing.rule
    override val question = rule.question
    override val source = when (rule) {
        Rule.EATEN -> "רק האיכר משיט. מי שנשאר לבד עם הטרף שלו, אוכל אותו"
        Rule.WEIGHT -> "הסירה נושאת עד ${crossing.limit} ק״ג, ומישהו צריך להשיט אותה"
        Rule.WOLVES -> "בכל מקום שיש בו רועים, אסור שיהיו יותר זאבים מרועים"
        Rule.LANTERN -> "חוצים עד שניים יחד, עם הפנס, בקצב של האיטי"
    }
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = who.map { it.kind.reading }.distinct() + listOf(sailAway, toIsland, toBank, walk, back, restart, whoRows)
    override val completionReading get() = everyoneOver
    override val missReading get() = rule.miss
    override val varietyKey get() = "$rule${crossing.seats}${crossing.island}$who"
    override val hint = TimedHint(12000)
    override val minimumHeight = 600.dp

    /** Counts the crossings that were made, also when some were taken back. */
    override var progressValue by mutableIntStateOf(0)
        private set
    private var steps by mutableStateOf(listOf(Step(IntArray(who.size), NEAR, 0)))
    private val now get() = steps.last()
    internal val at get() = now.at
    internal val boat get() = now.boat
    internal val used get() = now.used

    /** Those who are in the boat before it leaves. The farmer never leaves it. */
    internal var aboard by mutableStateOf(crew())
        private set

    /** The one who eats and the one who is eaten, after a crossing that went wrong. */
    private var trouble by mutableStateOf<Pair<Int, Int>?>(null)
    private var attempt by mutableIntStateOf(0)
    private val load get() = aboard.sumOf { who[it].value }

    private fun crew() = if (rule == Rule.EATEN) listOf(0) else emptyList()

    /** Goes in or out of the boat. When it is full, the one who came first gives up the place. */
    internal fun board(i: Int): Boolean {
        if (at[i] != boat || i in crew()) return false
        hint.dismiss()
        aboard = when {
            i in aboard -> aboard - i
            aboard.size < crossing.seats -> aboard + i
            else -> aboard - aboard.first { it !in crew() } + i
        }
        return true
    }

    /** Whether someone in the boat can row it. */
    internal val rowed get() = aboard.any { who[it].kind != Kind.CARTON }

    internal fun sail(to: Int): Boolean? {
        if (to == boat || !rowed) return null
        hint.dismiss()
        trouble = null
        val after = IntArray(who.size) { if (it in aboard) to else at[it] }
        val time = used + crossing.cost(aboard)
        trouble = crossing.trouble(after, to)
        if (trouble != null || !crossing.mayCross(aboard) || rule == Rule.LANTERN && time > crossing.limit) {
            attempt++
            if (rule == Rule.LANTERN) restart()
            return false
        }
        steps = steps + Step(after, to, time)
        progressValue++
        aboard = crew()
        return if (after.all { it == FAR }) true else null
    }

    internal fun undo() {
        if (steps.size > 1) steps = steps.dropLast(1)
        aboard = crew()
    }

    internal fun restart() {
        steps = steps.take(1)
        aboard = crew()
    }

    /** The next step, or null when the lantern will go out before everyone is over. */
    internal fun next() = if (rule == Rule.LANTERN && used + crossing.left(at, boat) > crossing.limit) null else crossing.next(at, boat)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures((who.map { it.kind.picture } + listOf("flashlight", "boat")).distinct())
        val clock = rememberSceneClock()
        val shake = rememberShake(attempt)
        // While they are on the way, they stay in the boat.
        var riding by remember { mutableStateOf(emptyList<Int>()) }
        var bite by remember { mutableStateOf<Pair<Int, Int>?>(null) }
        LaunchedEffect(progressValue) {
            if (riding.isNotEmpty()) {
                delay(1000)
                riding = emptyList()
                if (!solved && at.all { it == FAR }) answer(true)
            }
        }
        LaunchedEffect(attempt) {
            if (attempt > 0) {
                bite = trouble
                delay(1600)
                bite = null
            }
        }
        val help = if (hint.visible && !solved) next() else null
        val lost = hint.visible && !solved && help == null
        fun go(to: Int) {
            if (solved || riding.isNotEmpty()) return
            if (!rowed) return reader.preview(whoRows)
            val crew = aboard
            when (sail(to)) {
                false -> answer(false)
                else -> riding = crew
            }
        }
        fun tap(i: Int) {
            if (!solved && riding.isEmpty()) board(i)
            reader.preview(who[i].kind.reading)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp)) {
                Rules(pictures)
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp))) {
                    val wide = maxWidth
                    val tall = maxHeight
                    val scene = Scene(wide, tall)
                    val dock = if (solved) FAR else boat
                    val x by animateDpAsState(scene.boat(dock).x, tween(1000), label = "boat x")
                    val y by animateDpAsState(scene.boat(dock).y, tween(1000), label = "boat y")
                    val heavy by animateFloatAsState(if (rule == Rule.WEIGHT) load / crossing.limit.toFloat() else 0f, label = "load")
                    Water(clock, scene)
                    // The banks can also be tapped, to sail there.
                    for (place in if (crossing.island) listOf(NEAR, ISLAND, FAR) else listOf(NEAR, FAR)) {
                        val middle = scene.middle(place)
                        val size = scene.size(place)
                        Box(Modifier.offset(middle.x - size.width / 2, middle.y - size.height / 2).size(size).answerClick(onPreview = {}) { if (place != boat && aboard.size > crew().size) go(place) }.testTag("place-$place"))
                    }
                    if (rule != Rule.LANTERN) Boat(scene, x, y, heavy, clock)
                    val crew = riding.ifEmpty { if (solved) crew() else aboard }
                    for (i in who.indices) {
                        val seat = crew.indexOf(i)
                        val home = if (solved) FAR else at[i]
                        val target = if (seat < 0) scene.spot(i, home) else scene.boat(dock) + DpOffset(scene.seat * (seat - (crossing.seats - 1) / 2f), if (rule == Rule.LANTERN) 0.dp else -scene.seat * 0.42f)
                        val side = if (seat < 0) scene.side(home) else scene.seat
                        val left by animateDpAsState(target.x - side / 2, tween(if (riding.isEmpty()) 350 else 1000), label = "x")
                        val top by animateDpAsState(target.y - side / 2, tween(if (riding.isEmpty()) 350 else 1000), label = "y")
                        val wrong = bite
                        Box(
                            Modifier.offset(left, top).size(side).graphicsLayer {
                                if (wrong?.first == i) translationX = sin(clock.floatValue * 18) * size.width * 0.12f
                                if (wrong?.second == i) rotationZ = sin(clock.floatValue * 24) * 12
                                if (seat >= 0 && rule != Rule.LANTERN) translationY = (sin(clock.floatValue * 1.8f) * 2.5f + heavy * 9).dp.toPx()
                            }.background(if (help != null && i in help.first && i !in aboard) Color(0xCCFFC23C) else Color.Transparent, CircleShape)
                                .answerClick(onPreview = { reader.preview(who[i].kind.reading) }) { tap(i) }.testTag("rider-$i"),
                            Alignment.Center,
                        ) {
                            Image(pictures.getValue(who[i].kind.picture), null, Modifier.size(side * 0.88f))
                            val unit = if (rule == Rule.WEIGHT) rtl("${who[i].value} ק״ג") else if (rule == Rule.LANTERN) rtl("${who[i].value} דק׳") else null
                            if (unit != null) Line(unit, 13.sp, Modifier.align(Alignment.BottomCenter).background(Color(0xFFFFF6DC), RoundedCornerShape(8.dp)).padding(horizontal = 5.dp), lines = 1)
                            if (wrong?.first == i) Line(rtl("ביס!"), 17.sp, Modifier.align(Alignment.TopCenter).background(Color.White, RoundedCornerShape(12.dp)).padding(horizontal = 8.dp, vertical = 2.dp), lines = 1)
                        }
                    }
                    if (rule == Rule.LANTERN) Lantern(pictures.getValue("flashlight"), scene, x, y)
                }
                if (!solved) Row(Modifier.fillMaxWidth().height(60.dp), Arrangement.spacedBy(8.dp)) {
                    // Far is up, so its button shows an arrow up.
                    for (to in (if (crossing.island) listOf(NEAR, ISLAND, FAR) else listOf(NEAR, FAR)).filter { it != boat }) {
                        val name = if (rule == Rule.LANTERN) walk else if (!crossing.island) sailAway else if (to == ISLAND) toIsland else toBank
                        val ready = help?.second == to && help.first.toSet() == aboard.toSet()
                        Command(name, if (to > boat) "▲" else "▼", if (ready) Color(0xFFFFC23C) else Color(0xFF9FDCC0), rowed, Modifier.weight(1.6f).offset(if (attempt > 0) (shake.value * 8).dp else 0.dp).testTag("sail-$to"), reader) { go(to) }
                    }
                    Command(back, "", Color(0xFFE6E0F5), steps.size > 1, Modifier.weight(1f).testTag("undo"), reader) { if (riding.isEmpty()) undo() }
                    Command(restart, "", if (lost) Color(0xFFFFC23C) else Color(0xFFE6E0F5), steps.size > 1, Modifier.weight(1f).testTag("restart"), reader) { if (riding.isEmpty()) restart() }
                }
            }
        }
    }

    @Composable
    private fun Command(name: Reading, sign: String, color: Color, ready: Boolean, modifier: Modifier, reader: BoardReader<Reading>, act: () -> Unit) =
        Box(modifier.fillMaxSize().alpha(if (ready) 1f else 0.5f).background(color, RoundedCornerShape(18.dp)).answerClick(onPreview = { reader.preview(name) }, onClick = act), Alignment.Center) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (sign.isNotEmpty()) Line(sign, 18.sp, lines = 1)
                Line(rtl(name.text), if (sign.isEmpty()) 15.sp else 22.sp, lines = 2)
            }
        }

    /** What is not allowed, in pictures, and how many crossings were made. */
    @Composable
    private fun Rules(pictures: Map<String, ImageBitmap>) = Row(Modifier.fillMaxWidth().height(40.dp), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        val chip = Modifier.height(38.dp).background(Color(0xFFFFE3DC), RoundedCornerShape(12.dp)).padding(horizontal = 5.dp)
        when (rule) {
            Rule.LANTERN -> Line(rtl("הפנס ידלוק עוד ${crossing.limit - used} דקות"), 18.sp, chip.padding(top = 6.dp), lines = 1)
            else -> Row(chip, verticalAlignment = Alignment.CenterVertically) {
                Line(rtl("${steps.size - 1} מתוך ${crossing.best}"), 15.sp, lines = 1)
                Image(pictures.getValue("boat"), null, Modifier.padding(start = 3.dp).size(20.dp))
            }
        }
        val groups = when (rule) {
            Rule.EATEN -> crossing.eats.map { (eater, eaten) -> listOf(who[eater].kind, who[eaten].kind) }
            Rule.WOLVES -> listOf(listOf(Kind.SHEPHERD, Kind.WOLF, Kind.WOLF))
            else -> emptyList()
        }
        for (group in groups) Row(chip, verticalAlignment = Alignment.CenterVertically) {
            for ((i, kind) in group.withIndex()) {
                if (i == 1) Line("✕", 14.sp, color = Color(0xFFD23B3B), lines = 1)
                Image(pictures.getValue(kind.picture), null, Modifier.size(22.dp))
            }
        }
        if (rule == Rule.WEIGHT) Line(rtl("בסירה $load מתוך ${crossing.limit} ק״ג"), 18.sp, chip.padding(top = 6.dp), color = if (load > crossing.limit) Color(0xFFD23B3B) else Color(0xFF17332C), lines = 1)
    }

    /** Where everything stands: the far bank is above, and the near one below. */
    private inner class Scene(val wide: Dp, val tall: Dp) {
        private val columns = if (wide / who.size >= 62.dp) who.size else (who.size + 1) / 2
        val bank = tall * 0.25f
        val seat = minOf(62.dp, tall * 0.13f)

        fun size(place: Int) = if (place == ISLAND) DpSize(wide * 0.46f, tall * 0.24f) else DpSize(wide, bank)
        fun middle(place: Int) = when (place) {
            NEAR -> DpOffset(wide / 2, tall - bank / 2)
            FAR -> DpOffset(wide / 2, bank / 2)
            else -> DpOffset(wide * 0.26f, tall / 2)
        }

        private fun cell(place: Int) = minOf(size(place).width * (if (place == ISLAND) 0.8f else 0.98f) / columns, 104.dp)
        fun side(place: Int) = minOf(cell(place), size(place).height * 0.94f / ((who.size + columns - 1) / columns), 88.dp)

        /** Everyone has a place of their own on every bank, from the right. */
        fun spot(i: Int, place: Int): DpOffset {
            val rows = (who.size + columns - 1) / columns
            val row = i / columns
            val count = minOf(columns, who.size - row * columns)
            return middle(place) + DpOffset(cell(place) * ((count - 1) / 2f - i % columns), side(place) * (row - (rows - 1) / 2f))
        }

        fun boat(place: Int) = DpOffset(
            if (crossing.island) wide * 0.74f else wide / 2,
            when (place) {
                NEAR -> tall - bank - seat * 0.75f
                FAR -> bank + seat * if (rule == Rule.LANTERN) 0.75f else 1.05f
                else -> tall / 2
            },
        )
    }

    @Composable
    private fun Water(clock: FloatState, scene: Scene) = Canvas(Modifier.fillMaxSize()) {
        val night = rule == Rule.LANTERN
        val bank = scene.bank.toPx()
        drawRect(if (night) Color(0xFF1D3A66) else Color(0xFF58B7DF))
        // The river flows to the left.
        for (row in 0 until 7) {
            val y = bank + (size.height - bank * 2) * (row + 0.7f) / 7
            for (i in -1..6) {
                val x = (i + 1 - (clock.floatValue * 0.12f + row * 0.37f) % 1) * size.width / 6
                drawArc(Color.White.copy(alpha = if (night) 0.14f else 0.4f), 200f, 140f, false, Offset(x, y), Size(34.dp.toPx(), 12.dp.toPx()), style = Stroke(2.5.dp.toPx()))
            }
        }
        fun land(top: Float, height: Float, edge: Float) {
            drawRect(if (night) Color(0xFF6E5A45) else Color(0xFFE5C98F), Offset(0f, top + edge), Size(size.width, height))
            drawRect(if (night) Color(0xFF2F5A3F) else Color(0xFF8CC66B), Offset(0f, top), Size(size.width, height))
        }
        land(0f, bank, 8.dp.toPx())
        land(size.height - bank, bank, -8.dp.toPx())
        for (i in 0..13) {
            val x = size.width * ((i * 41 % 100) / 100f)
            val y = if (i % 2 == 0) bank * (0.12f + i % 5 * 0.17f) else size.height - bank * (0.12f + i % 5 * 0.17f)
            drawLine(if (night) Color(0xFF3E7050) else Color(0xFF6FAE52), Offset(x, y), Offset(x + 3.dp.toPx(), y - 9.dp.toPx()), 3.dp.toPx())
        }
        if (crossing.island) {
            val middle = scene.middle(ISLAND)
            val area = scene.size(ISLAND)
            val at = Offset((middle.x - area.width / 2).toPx(), (middle.y - area.height / 2).toPx())
            drawOval(Color(0xFFE5C98F), at, Size(area.width.toPx(), area.height.toPx()))
            drawOval(Color(0xFF8CC66B), at + Offset(9.dp.toPx(), 5.dp.toPx()), Size((area.width - 18.dp).toPx(), (area.height - 16.dp).toPx()))
        }
        if (night) {
            val half = scene.seat.toPx() * 1.15f
            val from = bank - 6.dp.toPx()
            val to = size.height - bank + 6.dp.toPx()
            var y = from
            while (y < to) {
                drawRoundRect(Color(0xFF9A6B3F), Offset(size.width / 2 - half, y), Size(half * 2, 15.dp.toPx()), CornerRadius(4.dp.toPx()))
                y += 19.dp.toPx()
            }
            for (side in listOf(-1, 1)) drawLine(Color(0xFF6E4727), Offset(size.width / 2 + side * half, from), Offset(size.width / 2 + side * half, to), 7.dp.toPx())
        }
    }

    /** A wooden boat with as many places as may sail. It lies deeper when it is heavy. */
    @Composable
    private fun Boat(scene: Scene, x: Dp, y: Dp, heavy: Float, clock: FloatState) {
        val width = scene.seat * crossing.seats + 44.dp
        val height = scene.seat * 0.62f
        Canvas(Modifier.offset(x - width / 2, y).size(width, height).graphicsLayer { translationY = (sin(clock.floatValue * 1.8f) * 2.5f + heavy * 9).dp.toPx() }) {
            val hull = Path().apply {
                moveTo(0f, 0f)
                quadraticTo(size.width / 2, size.height * 0.4f, size.width, 0f)
                quadraticTo(size.width * 0.93f, size.height, size.width * 0.76f, size.height)
                lineTo(size.width * 0.24f, size.height)
                quadraticTo(size.width * 0.07f, size.height, 0f, 0f)
            }
            drawPath(hull, Color(0xFFB4763F))
            drawPath(hull, Color(0xFF7A4A24), style = Stroke(4.dp.toPx()))
            for (i in 1..2) drawLine(Color(0xFF8F5A2E), Offset(size.width * (0.07f + i * 0.04f), size.height * (0.2f + i * 0.24f)), Offset(size.width * (0.93f - i * 0.04f), size.height * (0.2f + i * 0.24f)), 2.5.dp.toPx())
            // Empty places wait for passengers.
            for (i in aboard.size until crossing.seats) drawCircle(Color(0x66FFFFFF), 7.dp.toPx(), Offset(size.width / 2 + (i - (crossing.seats - 1) / 2f) * scene.seat.toPx(), size.height * 0.42f))
        }
    }

    /** The light goes with those who cross, and the rest is dark. */
    @Composable
    private fun Lantern(picture: ImageBitmap, scene: Scene, x: Dp, y: Dp) {
        val left = 1 - used / crossing.limit.toFloat()
        Canvas(Modifier.fillMaxSize()) {
            val at = Offset(x.toPx(), y.toPx())
            drawRect(Brush.radialGradient(listOf(Color(0x55FFE08A), Color(0x22FFE08A), Color(0x4D050A1E)), at, size.minDimension * (0.4f + 0.35f * left)))
        }
        Image(picture, null, Modifier.offset(x + scene.seat * 1.25f, y - 20.dp).size(40.dp))
    }
}
