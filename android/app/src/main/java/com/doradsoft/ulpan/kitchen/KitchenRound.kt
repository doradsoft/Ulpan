package com.doradsoft.ulpan.kitchen

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.maleCount
import com.doradsoft.ulpan.speech.plus
import kotlin.math.roundToInt
import kotlin.random.Random

internal enum class Liquid(val label: Reading, val color: Color) {
    WATER(Reading("מ|ים:", "mˈa|jim"), Color(0xFF6CC3EA)),
    MILK(Reading("ח|לב:", "χa|lˈav"), Color(0xFFFFFDF7)),
    OIL(Reading("ש|מן:", "ʃˈe|men"), Color(0xFFF0C53C)),
    JUICE(Reading("מיץ:", "mˈits"), Color(0xFFF29A3F)),
}

internal enum class Powder(val label: Reading, val color: Color) {
    FLOUR(Reading("ק|מח:", "kˈe|maχ"), Color(0xFFF6EBD3)),
    SUGAR(Reading("סו|כר:", "su|kˈaʁ"), Color(0xFFFFFFFF)),
    RICE(Reading("או|רז:", "ʔˈo|ʁez"), Color(0xFFF7F3E8)),
}

private val fillToTop = Reading("מל|או את הכוס עד הסוף", "mal|ʔˈu ʔˈet hakˈos ʔˈad hasˈof")
private val pourToLine = Reading("מז|גו עד הקו", "miz|ɡˈu ʔˈad hakˈav")
private val emptyCup = Reading("רוק|נו את הכוס", "ʁok|nˈu ʔˈet hakˈos")
private val pourRecipe = Reading("מז|גו ל|פי ה|מת|כון", "miz|ɡˈu le|fˈi ha|mat|kˈon")
private val weighRecipe = Reading("שק|לו ל|פי ה|מת|כון", "ʃik|lˈu le|fˈi ha|mat|kˈon")
private val tooMuch = Reading("יו|תר מ|די", "jo|tˈeʁ mi|dˈaj")
private val bowlToo = Reading("גם ה|ק|ע|רה שו|ק|לת", "ɡˈam ha|ka|ʔa|ʁˈa ʃo|kˈe|let")
private val takeOut = Reading("הו|צי|או ח|מי|שים גרם", "ho|tsˈi|ʔu χa|mi|ʃˈim ɡʁˈam")
private val resetWord = Reading("אי|פוס", "ʔi|pˈus")
private val already = Reading("כבר ב|ק|ע|רה:", "kvˈaʁ ba|ka|ʔa|ʁˈa")
private val forTwo = Reading("לש|תי ח|לות:", "liʃ|tˈej χa|lˈot")
private val makeFour = Reading("מ|כי|נים אר|בע ח|לות", "me|χi|nˈim ʔaʁ|bˈa χa|lˈot")
private val makeOne = Reading("מ|כי|נים ח|לה א|חת", "me|χi|nˈim χa|lˈa ʔa|χˈat")
private val quarters = listOf(Reading("כוס רי|קה", "kˈos ʁej|kˈa"), Reading("ר|בע כוס", "ʁˈe|vaʔ kˈos"), Reading("ח|צי כוס", "χa|tsˈi kˈos"),
    Reading("שלו|שת רב|עי כוס", "ʃlˈo|ʃet ʁiv|ʔˈej kˈos"), Reading("כוס א|חת", "kˈos ʔa|χˈat"))
private val liters = mapOf(250 to Reading("ר|בע לי|טר", "ʁˈe|vaʔ lˈi|teʁ"), 500 to Reading("ח|צי לי|טר", "χa|tsˈi lˈi|teʁ"),
    750 to Reading("שלו|שת רב|עי לי|טר", "ʃlˈo|ʃet ʁiv|ʔˈej lˈi|teʁ"), 1000 to Reading("לי|טר א|חד", "lˈi|teʁ ʔe|χˈad"))
private val kilos = mapOf(250 to Reading("ר|בע קי|לו", "ʁˈe|vaʔ kˈi|lo"), 500 to Reading("ח|צי קי|לו", "χa|tsˈi kˈi|lo"),
    750 to Reading("שלו|שת רב|עי קי|לו", "ʃlˈo|ʃet ʁiv|ʔˈej kˈi|lo"))

private val spoonRecipe = Reading("הו|סי|פו כ|פות ל|פי ה|מת|כון", "ho|sˈi|fu ka|pˈot le|fˈi ha|mat|kˈon")
private val mixWord = Reading("ער|ב|בו", "ʔaʁ|be|vˈu")
private val backWord = Reading("הח|ז|רת כף", "haχ|za|ʁˈat kˈaf")
private val tooLittle = Reading("פ|חות מ|די", "pa|χˈot mi|dˈaj")
internal val spoons = listOf(Reading("ק|ע|רה רי|קה", "ke|ʔa|ʁˈa ʁe|kˈa"), Reading("כף א|חת", "kˈaf ʔa|χˈat"), Reading("שתי כ|פות", "ʃtˈej ka|pˈot"),
    Reading("ש|לוש כ|פות", "ʃa|lˈoʃ ka|pˈot"), Reading("אר|בע כ|פות", "ʔˈaʁ|ba ka|pˈot"), Reading("ח|מש כ|פות", "χa|mˈeʃ ka|pˈot"),
    Reading("שש כ|פות", "ʃˈeʃ ka|pˈot"), Reading("ש|בע כ|פות", "ʃˈe|va ka|pˈot"), Reading("שמו|נה כ|פות", "ʃmˈo|ne ka|pˈot"))

internal fun milliliters(n: Int) = Reading("$n\u00a0מ״ל", if (n == 0) "ʔˈefes,milalˈiteʁ" else maleCount(n, "milalˈiteʁ", "milalˈiteʁ"))
internal fun grams(n: Int) = Reading("$n\u00a0גרם", if (n == 0) "ʔˈefes,ɡʁˈam" else maleCount(n, "ɡʁˈam", "ɡʁˈam"))

internal fun kitchenRounds(level: Difficulty, random: Random): List<Challenge> {
    val liquids = Liquid.entries.shuffled(random)
    val powders = Powder.entries.shuffled(random)
    fun step(range: IntRange) = range.random(random) * 50
    return when (level) {
        Difficulty.BABY -> listOf(
            CupRound(fillToTop, liquids[0], 8, 8),
            CupRound(pourToLine, liquids[1], 8, 4, line = true),
            CupRound(emptyCup, liquids[0], 8, 0, start = 8),
            CupRound(pourToLine, liquids[2], 8, listOf(3, 5, 6).random(random), line = true),
        )
        Difficulty.LITTLE -> {
            val cups = (listOf(2) + listOf(1, 3, 4).shuffled(random).take(2)).mapIndexed { i, target ->
                CupRound(pourRecipe, liquids[i], 4, target, recipe = listOf(liquids[i].label + quarters[target]))
            }
            listOf(cups[0], SpoonRound(powders[0], (2..6).random(random)), cups[1], cups[2])
        }
        Difficulty.BIG -> {
            val pours = (2..9).shuffled(random).take(2)
            val first = step(5..12)
            val there = step(3..8)
            val second = there + step(3..8)
            listOf(CupRound(pourRecipe, liquids[0], 10, pours[0], ml = 500, recipe = listOf(liquids[0].label + milliliters(pours[0] * 50))),
                ScaleRound(powders[0], first, recipe = listOf(powders[0].label + grams(first))),
                CupRound(pourRecipe, liquids[1], 10, pours[1], ml = 500, recipe = listOf(liquids[1].label + milliliters(pours[1] * 50))),
                ScaleRound(powders[1], second, start = there, recipe = listOf(powders[1].label + grams(second), already + grams(there))))
        }
        Difficulty.TEEN -> {
            val part = listOf(250, 500, 750).random(random)
            val plain = step(5..11)
            val kilo = listOf(250, 500).random(random)
            // The recipe is for two loaves. It is doubled or halved.
            val double = random.nextBoolean()
            val base = if (double) step(5..9) else step(3..8) * 2
            val water = if (double) base * 2 else base / 2
            listOf(CupRound(pourRecipe, liquids[0], 20, part / 50, ml = 1000, recipe = listOf(liquids[0].label + liters.getValue(part))),
                ScaleRound(powders[0], plain, bowl = step(3..6), recipe = listOf(powders[0].label + grams(plain))),
                CupRound(pourRecipe, Liquid.WATER, 20, water / 50, ml = 1000,
                    recipe = listOf(forTwo + milliliters(base), if (double) makeFour else makeOne)),
                ScaleRound(powders[1], kilo, bowl = step(3..6), recipe = listOf(powders[1].label + kilos.getValue(kilo))))
        }
    }
}

/** The frame that both tools share: the recipe beside the counter, and the controls under it. */
@Composable
private fun Kitchen(
    recipe: List<Reading>, reader: BoardReader<Reading>, solved: Boolean, scene: @Composable (Modifier) -> Unit, controls: @Composable RowScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            if (maxWidth > 560.dp) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (recipe.isNotEmpty()) RecipeCard(recipe, reader, Modifier.width(230.dp).fillMaxHeight())
                scene(Modifier.weight(1f).fillMaxHeight())
            } else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (recipe.isNotEmpty()) RecipeCard(recipe, reader, Modifier.fillMaxWidth())
                scene(Modifier.weight(1f).fillMaxWidth())
            }
        }
        if (!solved) Row(Modifier.fillMaxWidth().height(84.dp), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), content = controls)
    }
}

@Composable
private fun RecipeCard(recipe: List<Reading>, reader: BoardReader<Reading>, modifier: Modifier) {
    Column(modifier.background(Color(0xFFFFF7DC), RoundedCornerShape(18.dp)).border(2.dp, Color(0xFFE7B84E), RoundedCornerShape(18.dp))
        .padding(horizontal = 14.dp, vertical = 8.dp).testTag("recipe"), Arrangement.spacedBy(2.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        Text("המתכון", color = Color(0xFF9A6B14), fontFamily = Heading, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
        recipe.forEachIndexed { i, line ->
            Text(line.text, Modifier.answerClick(onPreview = { reader.preview(line) }) { reader.preview(line) }.testTag("recipe-$i"), color = Ink,
                fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun RowScope.Control(tag: String, name: String, lit: Boolean, modifier: Modifier, art: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.weight(1f, fill = false).widthIn(max = 150.dp).fillMaxSize().clip(shape).background(Color.White)
        .border(if (lit) 5.dp else 2.dp, if (lit) Color(0xFFE79D13) else Color(0xFFDFD5BF), shape).then(modifier).testTag(tag).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center, content = art)
        Text(name, color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 20.sp, maxLines = 1)
    }
}

/**
 * A liquid is poured while the jug is held, and it settles on the nearest of the [marks] when it is let go.
 * The round ends by itself on the [target] mark. [ml] is the size of the whole cup, or 0 for a cup of quarters.
 */
internal class CupRound(
    override val question: Reading, val liquid: Liquid, val marks: Int, val target: Int, val start: Int = 0, val ml: Int = 0,
    val line: Boolean = false, val recipe: List<Reading> = emptyList(),
) : Challenge {
    override val source = "החזיקו את הקנקן כדי למזוג"
    override val autoReadings get() = recipe
    override val readings get() = listOf(tooMuch)
    override val completionReading get() = if (recipe.isEmpty()) null else amount(target)
    override val missReading get() = tooMuch
    override val varietyKey get() = "${question.text}:$target:$ml:${recipe.joinToString { it.text }}"
    override val hint = TimedHint(4200)
    override val minimumHeight = 520.dp

    /** From 0 to 1. */
    internal var level by mutableFloatStateOf(start / marks.toFloat())
        private set

    /** The amount up to [mark], or null for the cup of BABY, which has no numbers. */
    internal fun amount(mark: Int): Reading? = when {
        ml > 0 -> milliliters(ml / marks * mark)
        marks == 4 -> quarters[mark]
        else -> null
    }

    /** Pours, or pours out when [change] is negative. Returns true once a full or an empty cup ends the round. */
    internal fun pour(change: Float): Boolean {
        hint.dismiss()
        level = (level + change).coerceIn(0f, 1f)
        return target == marks && level == 1f || target == 0 && level == 0f
    }

    /** The jug was let go. Too much is a miss, and too little only waits for more. */
    internal fun settle(pouring: Boolean = true): Boolean? {
        val mark = (level * marks).roundToInt()
        level = mark / marks.toFloat()
        return if (mark == target) true else if (mark > target && pouring) false else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        // 1 pours in, and -1 pours out.
        var flow by remember { mutableIntStateOf(0) }
        var wave by remember { mutableFloatStateOf(0f) }
        val latest by rememberUpdatedState(answer)
        fun letGo(way: Int) {
            flow = 0
            val poured = (level * marks).roundToInt()
            val result = settle(pouring = way > 0)
            if (result != null) latest(result) else amount(poured)?.let(reader::preview)
        }
        LaunchedEffect(flow, solved) {
            if (solved) flow = 0
            if (flow == 0) {
                wave = 0f
                return@LaunchedEffect
            }
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val passed = (now - last) / 1e9f
                last = now
                wave += passed
                if (pour(flow * passed / POUR_SECONDS)) {
                    letGo(flow)
                    break
                }
            }
        }
        val shown = if (solved) target / marks.toFloat() else level
        Kitchen(recipe, reader, solved, { modifier -> Cup(shown, flow, wave, modifier) }) {
            // A short tap pours one mark, also for a screen reader.
            fun tap(way: Int) {
                pour(way / marks.toFloat())
                letGo(way)
            }
            val need = target / marks.toFloat() - level
            Control("pour", "מזגו", hint.visible && need > 0, Modifier.hold({ flow = 1 }, { letGo(1) }) { tap(1) }) {
                Canvas(Modifier.fillMaxHeight().aspectRatio(1.2f)) { jug(Offset(size.width * 0.2f, size.height * 0.1f), size.height, liquid.color, null) }
            }
            Control("pour-out", "שפכו", hint.visible && need < 0, Modifier.hold({ flow = -1 }, { letGo(-1) }) { tap(-1) }) {
                Canvas(Modifier.fillMaxHeight().aspectRatio(1f)) { sink() }
            }
        }
    }

    @Composable
    private fun Cup(shown: Float, flow: Int, wave: Float, modifier: Modifier) {
        val text = rememberTextMeasurer()
        val labels = (1..marks).mapNotNull { mark ->
            val label = when {
                ml > 0 && ml / marks * mark % 100 == 0 -> milliliters(ml / marks * mark).text
                marks == 4 -> listOf("¼ כוס", "½ כוס", "¾ כוס", "1 כוס")[mark - 1]
                else -> null
            }
            label?.let { mark to it }
        }.toMap()
        BoxWithConstraints(modifier.clip(RoundedCornerShape(24.dp)).testTag("cup").semantics {
            contentDescription = liquid.label.text.dropLast(1)
            stateDescription = amount((shown * marks).roundToInt())?.text ?: "${(shown * 100).roundToInt()}%"
        }) {
            val height = minOf(maxHeight * 0.68f, maxWidth * 0.85f)
            val style = TextStyle(color = Color(0xFF23505E), fontFamily = Body, fontWeight = FontWeight.Bold,
                fontSize = (height.value * (if (ml == 1000) 0.05f else 0.062f)).coerceIn(12f, 30f).sp)
            Canvas(Modifier.fillMaxSize()) {
                val tall = height.toPx()
                val wide = tall * 0.78f
                val bottom = size.height * 0.94f
                kitchen(size.height * 0.8f)
                val area = Rect(Offset(size.width * 0.5f - wide / 2, bottom - tall), Size(wide, tall))
                drawOval(Color(0x33402A10), Offset(area.left, bottom - tall * 0.02f), Size(wide, tall * 0.05f))
                val surface = area.bottom - area.height * FULL * shown
                val side = minOf(size.height * 0.3f, size.width * 0.34f)
                cup(area, shown, liquid.color, if (line || labels.isNotEmpty()) marks else 1, labels, if (line) target else null, hint.visible, wave, text, style)
                if (flow >= 0) jug(Offset(area.left + wide * 0.72f, area.top - side * 0.12f), side, liquid.color, if (flow > 0) surface else null)
            }
        }
    }

    private companion object { const val POUR_SECONDS = 4.5f }
}

/** Runs [start] while a finger is down and [end] when it leaves. A tap shorter than a moment runs [tap] instead. */
private fun Modifier.hold(start: () -> Unit, end: () -> Unit, tap: () -> Unit) = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown().consume()
        val quick = withTimeoutOrNull(180) { waitForUpOrCancellation() ?: Unit }
        if (quick != null) tap() else {
            start()
            do {
                val event = awaitPointerEvent()
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
            end()
        }
    }
}.semantics(mergeDescendants = true) {
    role = Role.Button
    onClick { tap(); true }
}

private fun DrawScope.sink() {
    val w = size.width
    val h = size.height
    drawArc(Color(0xFF8A96A3), 180f, 180f, false, Offset(w * 0.3f, h * 0.04f), Size(w * 0.34f, h * 0.4f), style = Stroke(w * 0.09f))
    drawLine(Color(0xFF8A96A3), Offset(w * 0.64f, h * 0.24f), Offset(w * 0.64f, h * 0.58f), w * 0.09f)
    drawRoundRect(Color(0xFFC3CCD5), Offset(w * 0.04f, h * 0.56f), Size(w * 0.92f, h * 0.36f), CornerRadius(h * 0.12f))
    drawOval(Color(0xFF6B7783), Offset(w * 0.12f, h * 0.6f), Size(w * 0.76f, h * 0.16f))
}

/**
 * Powder is added to the bowl with scoops of known weight. All weights are in grams.
 * The [bowl] of TEEN weighs something too, so the scale is set to zero first, or its weight is taken into account.
 */
internal class ScaleRound(
    val powder: Powder, val target: Int, val start: Int = 0, val bowl: Int = 0, val recipe: List<Reading>,
) : Challenge {
    override val question = weighRecipe
    override val source = if (bowl > 0) "איפוס מחזיר את המחוג לאפס, גם כשהקערה על המשקל" else "הוסיפו כפות עד שהמחוג מראה את המשקל"
    override val autoReadings get() = recipe
    override val readings get() = listOf(tooMuch, bowlToo, takeOut, resetWord) + SCOOPS.map(::grams)
    override val completionReading get() = grams(target)
    override val missReading get() = if (inside > target) tooMuch else bowlToo
    override val varietyKey get() = "$powder:$target:$start:$bowl"
    override val hint = TimedHint(5000)
    override val minimumHeight = 520.dp

    /** What is in the bowl. */
    internal var inside by mutableIntStateOf(start)
        private set
    internal var tare by mutableIntStateOf(0)
        private set
    internal val shown get() = bowl + inside - tare

    /** Adds a scoop, or takes one out when [grams] is negative. The round ends by itself on the right weight. */
    internal fun add(grams: Int): Boolean? {
        val next = inside + grams
        if (next < 0 || bowl + next > SCALE) return null
        hint.dismiss()
        inside = next
        return when {
            inside == target -> true
            grams > 0 && (inside > target || tare == 0 && bowl > 0 && shown == target) -> false
            else -> null
        }
    }

    internal fun reset() {
        hint.dismiss()
        tare = bowl + inside
    }

    override fun onNumber(index: Int): Boolean? = SCOOPS.getOrNull(index)?.let(::add)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val needle by animateFloatAsState(if (solved && inside != target) target.toFloat() else shown.toFloat(), spring(dampingRatio = 0.45f, stiffness = 90f), label = "needle")
        val heap by animateFloatAsState((if (solved) target else inside) / 850f, spring(stiffness = 300f), label = "heap")
        val text = rememberTextMeasurer()
        Kitchen(recipe, reader, solved, { modifier ->
            BoxWithConstraints(modifier.clip(RoundedCornerShape(24.dp)).testTag("scale").semantics {
                contentDescription = "משקל"
                stateDescription = grams(shown.coerceAtLeast(0)).text
            }) {
                val high = minOf(maxHeight * 0.76f, maxWidth * 0.95f)
                val style = TextStyle(color = Color(0xFF39434E), fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = (high.value * 0.04f).coerceIn(10f, 24f).sp)
                Canvas(Modifier.fillMaxSize()) {
                    kitchen(size.height * 0.8f)
                    val tall = high.toPx()
                    scale(Rect(Offset((size.width - tall) / 2, size.height * 0.95f - tall), Size(tall, tall)), needle, heap, powder.color, text, style)
                }
            }
        }) {
            val rest = target - inside
            for (weight in SCOOPS) {
                val add = { add(weight)?.let(answer); Unit }
                Control("scoop-$weight", grams(weight).text, hint.visible && rest >= weight && SCOOPS.none { it > weight && it <= rest } && (bowl == 0 || tare > 0),
                    Modifier.answerClick(onPreview = { reader.preview(grams(weight)) }, onClick = add)) {
                    Canvas(Modifier.fillMaxHeight().aspectRatio(1.3f)) { scoop(if (weight == 50) 0.62f else 0.95f, Color(0xFFE9E0CE)) }
                }
            }
            Control("scoop-out", "הוציאו 50", hint.visible && rest < 0, Modifier.answerClick(onPreview = { reader.preview(takeOut) }) { add(-50)?.let(answer) }) {
                Canvas(Modifier.fillMaxHeight().aspectRatio(1.3f)) { scoop(0.62f, Color(0xFFF1EFEA)) }
            }
            if (bowl > 0) Control("tare", "איפוס", hint.visible && tare == 0, Modifier.answerClick(onPreview = { reader.preview(resetWord) }, onClick = ::reset)) {
                Box(Modifier.size(42.dp).background(Color(0xFF39434E), RoundedCornerShape(10.dp)), Alignment.Center) {
                    Text("0", color = Color(0xFF9CF2C4), fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                }
            }
        }
    }

    internal companion object { val SCOOPS = listOf(50, 100) }
}

/** The recipe asks for spoons. The player counts them into the bowl, and mixes when there are enough. */
internal class SpoonRound(val powder: Powder, val target: Int) : Challenge {
    private val recipe = listOf(powder.label + spoons[target])
    override val question = spoonRecipe
    override val source = "כשיש מספיק כפות, מערבבים"
    override val autoReadings get() = recipe
    override val readings get() = spoons + mixWord + backWord + tooLittle + tooMuch
    override val completionReading get() = spoons[target]
    override val missReading get() = if (count > target) tooMuch else tooLittle
    override val varietyKey get() = "$powder:$target"
    override val hint = TimedHint(5000)
    override val minimumHeight = 520.dp

    /** How many spoons are in the bowl. */
    internal var count by mutableIntStateOf(0)
        private set

    internal fun add(spoon: Int) {
        hint.dismiss()
        count = (count + spoon).coerceIn(0, spoons.lastIndex)
    }

    internal fun mix(): Boolean {
        hint.dismiss()
        return count == target
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val drop = remember { Animatable(1f) }
        val turn = remember { Animatable(0f) }
        LaunchedEffect(count) {
            if (count > 0 && !solved) {
                drop.snapTo(0f)
                drop.animateTo(1f, tween(380))
            }
        }
        LaunchedEffect(solved) { if (solved) turn.animateTo(1f, tween(1800)) }
        val shown = if (solved) target else count
        Kitchen(recipe, reader, solved, { modifier ->
            Canvas(modifier.clip(RoundedCornerShape(24.dp)).testTag("bowl").semantics {
                contentDescription = powder.label.text.dropLast(1)
                stateDescription = spoons[shown].text
            }) {
                kitchen(size.height * 0.8f)
                spoonBowl(shown, drop.value, turn.value, powder.color)
            }
        }) {
            fun move(spoon: Int) {
                add(spoon)
                reader.preview(spoons[count])
            }
            Control("spoon", "כף", hint.visible && count < target, Modifier.answerClick(onPreview = { reader.preview(spoons[1]) }) { move(1) }) {
                Canvas(Modifier.fillMaxHeight().aspectRatio(1.3f)) { scoop(0.8f, Color(0xFFE9E0CE)) }
            }
            Control("spoon-back", "החזרת כף", hint.visible && count > target, Modifier.answerClick(onPreview = { reader.preview(backWord) }) { move(-1) }) {
                Canvas(Modifier.fillMaxHeight().aspectRatio(1.3f)) { scoop(0.8f, Color.White) }
            }
            Control("mix", "ערבבו", hint.visible && count == target, Modifier.answerClick(onPreview = { reader.preview(mixWord) }) { answer(mix()) }) {
                Canvas(Modifier.fillMaxHeight().aspectRatio(1f)) { whisk(center, size.height * 0.9f, 0f) }
            }
        }
    }
}
