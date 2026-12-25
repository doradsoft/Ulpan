package com.doradsoft.ulpan.kitchen

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.maleCount
import com.doradsoft.ulpan.speech.plus
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan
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
private val backWord = Reading("הח|ז|רת כף", "haχ|za|ʁˈat kˈaf")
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

/** The frame that all tools share: the recipe beside the counter, and the spoons under it. */
@Composable
private fun Kitchen(
    recipe: List<Reading>, reader: BoardReader<Reading>, solved: Boolean, scene: @Composable (Modifier) -> Unit, controls: (@Composable RowScope.() -> Unit)? = null,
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
        if (!solved && controls != null) Row(Modifier.fillMaxWidth().height(92.dp).zIndex(1f), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), content = controls)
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

/** A spoon that is dragged to the bowl, or tapped. */
@Composable
private fun RowScope.Scoop(tag: String, name: String, reading: Reading, lit: Boolean, bowl: Map<Unit, Rect>, reader: BoardReader<Reading>, full: Color, big: Float, give: () -> Unit) =
    DragCard(tag, reading, lit, 0f, bowl, reader, {}, { give() }, give, Modifier.weight(1f, fill = false).widthIn(max = 150.dp).fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.weight(1f).aspectRatio(1.3f)) { scoop(big, full) }
            Line(name, 17.sp, lines = 1)
        }
    }

/**
 * The jug itself is tipped to pour, and the cup itself is tilted to pour out, both as far as the finger turns them. The liquid settles on the
 * nearest of the [marks] when it is let go.
 * The round ends by itself on the [target] mark. [ml] is the size of the whole cup, or 0 for a cup of quarters.
 */
internal class CupRound(
    override val question: Reading, val liquid: Liquid, val marks: Int, val target: Int, val start: Int = 0, val ml: Int = 0,
    val line: Boolean = false, val recipe: List<Reading> = emptyList(),
) : Challenge {
    override val source = "מטים את הקנקן כדי למזוג, ואת הכוס כדי לשפוך"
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
        // What is held: 1 for the jug, -1 for the cup.
        var held by remember { mutableIntStateOf(0) }
        // How far the jug is tipped, from 0 to 1, and how the cup leans, in degrees to the right.
        var tip by remember { mutableFloatStateOf(0f) }
        var lean by remember { mutableFloatStateOf(0f) }
        var wave by remember { mutableFloatStateOf(0f) }
        val latest by rememberUpdatedState(answer)
        fun letGo() {
            val way = held
            held = 0
            tip = 0f
            lean = 0f
            val poured = (level * marks).roundToInt()
            val result = settle(pouring = way > 0)
            if (result != null) latest(result) else amount(poured)?.let(reader::preview)
        }
        LaunchedEffect(held, solved) {
            wave = 0f
            if (solved) held = 0
            if (held == 0) return@LaunchedEffect
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val passed = (now - last) / 1e9f
                last = now
                val change = if (held > 0) stream(tip) * passed / POUR_SECONDS else -minOf((level - left(lean)).coerceAtLeast(0f), passed / EMPTY_SECONDS)
                if (change == 0f) continue
                wave += passed
                if (pour(change)) {
                    letGo()
                    break
                }
            }
        }
        // A screen reader pours one mark at a time.
        fun mark(way: Int) {
            held = way
            pour(way / marks.toFloat())
            letGo()
        }
        val shown = if (solved) target / marks.toFloat() else level
        Kitchen(recipe, reader, solved, { modifier ->
            Cup(shown, tip, lean, wave, modifier.semantics {
                customActions = listOf(CustomAccessibilityAction("מזגו") { mark(1); true }, CustomAccessibilityAction("שפכו") { mark(-1); true })
            }.pointerInput(solved) {
                if (!solved) awaitEachGesture {
                    val down = awaitFirstDown()
                    val area = Size(size.width.toFloat(), size.height.toFloat())
                    val lip = lip(area)
                    val side = side(area)
                    val start = down.position
                    val way = if (Rect(lip - Offset(side * 0.2f, side * 0.3f), Size(side * 1.3f, side * 1.3f)).contains(start)) 1 else if (cupArea(area).inflate(20.dp.toPx()).contains(start)) -1 else return@awaitEachGesture
                    down.consume()
                    hint.dismiss()
                    held = way
                    do {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        change.consume()
                        val by = change.position - start
                        // The jug turns with the finger around its lip, and also tips to a plain drag towards the cup.
                        if (way > 0) tip = maxOf(turn(start - lip, change.position - lip) / JUG_TURN, -by.x / (side * 0.7f)).coerceIn(0f, 1f)
                        else lean = (by.x / (cupArea(area).height * 0.6f) * MOST_LEAN).coerceIn(-MOST_LEAN, MOST_LEAN)
                    } while (change.pressed && held != 0)
                    if (held != 0) letGo()
                }
            }.teaches(if (start > target) "empty" else "pour", !solved) { area ->
                if (start > target) cupArea(area).center.let { listOf(it, it + Offset(-area.width * 0.3f, 0f)) }
                else {
                    val lip = lip(area)
                    val from = Offset(side(area) * 0.42f, side(area) * 0.4f)
                    (0..8).map { lip + from.turned(-it * 8f) }
                }
            })
        })
    }

    /** The liquid that stays in a cup that leans so many degrees, from 0 to 1. */
    private fun left(lean: Float) = if (abs(lean) >= MOST_LEAN - 4) 0f else ((1 - tan(abs(lean) * PI.toFloat() / 180) * CUP_WIDE / 2) / FULL).coerceIn(0f, 1f)

    /** How much runs out of a tipped jug, from 0 to 1. */
    private fun stream(tip: Float) = ((tip - 0.3f) / 0.7f).coerceIn(0f, 1f)

    private fun cupArea(size: Size): Rect {
        val tall = minOf(size.height * 0.68f, size.width * 0.74f)
        return Rect(Offset(size.width * 0.5f - tall * CUP_WIDE / 2, size.height * 0.94f - tall), Size(tall * CUP_WIDE, tall))
    }

    private fun side(size: Size) = minOf(size.height * 0.3f, size.width * 0.4f)
    private fun lip(size: Size) = cupArea(size).let { Offset(it.left + it.width * 0.72f, it.top - side(size) * 0.12f) }

    @Composable
    private fun Cup(shown: Float, tip: Float, lean: Float, wave: Float, modifier: Modifier) {
        val tipped by animateFloatAsState(tip, tween(if (tip == 0f) 300 else 60), label = "tip")
        val leans by animateFloatAsState(lean, tween(if (lean == 0f) 300 else 60), label = "lean")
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
            val height = minOf(maxHeight * 0.68f, maxWidth * 0.74f)
            val style = TextStyle(color = Color(0xFF23505E), fontFamily = Body, fontWeight = FontWeight.Bold,
                fontSize = (height.value * (if (ml == 1000) 0.05f else 0.062f)).coerceIn(12f, 30f).sp)
            Canvas(Modifier.fillMaxSize()) {
                kitchen(size.height * 0.8f)
                val area = cupArea(size)
                val side = side(size)
                val lifted = abs(leans) / MOST_LEAN * area.height * 0.12f
                val rim = area.center + Offset(if (leans > 0) area.width / 2 else -area.width / 2, -area.height / 2).turned(leans) - Offset(0f, lifted)
                val runs = lean != 0f && shown > left(lean)
                if (abs(leans) > 1f) {
                    val basin = Offset((rim.x + (if (leans > 0) 1 else -1) * area.width * 0.06f).coerceIn(area.width * 0.32f, size.width - area.width * 0.32f), size.height * 0.9f)
                    if (runs) drawLine(liquid.color, rim, Offset(rim.x, basin.y), side * 0.1f, StrokeCap.Round)
                    basin(basin, area.width * 0.6f)
                } else drawOval(Color(0x33402A10), Offset(area.left, area.bottom - area.height * 0.02f), Size(area.width, area.height * 0.05f))
                translate(top = -lifted) {
                    rotate(leans, area.center) {
                        cup(area, shown, liquid.color, if (line || labels.isNotEmpty()) marks else 1, labels, if (line) target else null, hint.visible, wave, text, style, leans)
                    }
                }
                // The jug makes room for a cup that is emptied.
                if (abs(leans) < 1f) jug(lip(size), side, liquid.color, tipped, if (tip > 0) stream(tip) else 0f, area.bottom - area.height * FULL * shown)
            }
        }
    }

    private companion object {
        const val POUR_SECONDS = 3f
        const val EMPTY_SECONDS = 2.5f
        const val MOST_LEAN = 78f
        const val CUP_WIDE = 0.78f
    }
}

/** This vector after a turn, in degrees clockwise. */
private fun Offset.turned(degrees: Float): Offset {
    val angle = degrees * PI.toFloat() / 180
    return Offset(x * cos(angle) - y * sin(angle), x * sin(angle) + y * cos(angle))
}

/** How far a finger turned against the clock from [from] to [to], in degrees. */
private fun turn(from: Offset, to: Offset): Float {
    val by = (atan2(from.y, from.x) - atan2(to.y, to.x)) * 180 / PI.toFloat()
    return (by + 540).mod(360f) - 180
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
        val places = remember { mutableStateMapOf<Unit, Rect>() }
        Kitchen(recipe, reader, solved, { modifier ->
            BoxWithConstraints(modifier.onGloballyPositioned { places[Unit] = it.boundsInRoot() }.clip(RoundedCornerShape(24.dp)).testTag("scale").semantics {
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
                Scoop("scoop-$weight", grams(weight).text, grams(weight), hint.visible && rest >= weight && SCOOPS.none { it > weight && it <= rest } && (bowl == 0 || tare > 0),
                    places, reader, powder.color, if (weight == 50) 0.62f else 0.95f) { add(weight)?.let(answer) }
            }
            Scoop("scoop-out", "הוציאו 50", takeOut, hint.visible && rest < 0, places, reader, Color(0xFFF1EFEA), 0.62f) { add(-50)?.let(answer) }
            if (bowl > 0) Control("tare", "איפוס", hint.visible && tare == 0, Modifier.answerClick(onPreview = { reader.preview(resetWord) }, onClick = ::reset)) {
                Box(Modifier.size(42.dp).background(Color(0xFF39434E), RoundedCornerShape(10.dp)), Alignment.Center) {
                    Text("0", color = Color(0xFF9CF2C4), fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                }
            }
        }
    }

    internal companion object { val SCOOPS = listOf(50, 100) }
}

/** The recipe asks for spoons. The player counts them into the bowl, and it mixes by itself once he stops at the right number. */
internal class SpoonRound(val powder: Powder, val target: Int) : Challenge {
    private val recipe = listOf(powder.label + spoons[target])
    override val question = spoonRecipe
    override val source = "סופרים כפות ועוצרים, והבצק מתערבב"
    override val autoReadings get() = recipe
    override val readings get() = spoons + backWord + tooMuch
    override val completionReading get() = spoons[target]
    override val missReading get() = tooMuch
    override val varietyKey get() = "$powder:$target"
    override val hint = TimedHint(5000)
    override val minimumHeight = 520.dp

    /** How many spoons are in the bowl. */
    internal var count by mutableIntStateOf(0)
        private set

    internal val ready get() = count == target

    /** Only a spoon too many is a miss. */
    internal fun add(spoon: Int): Boolean? {
        hint.dismiss()
        count = (count + spoon).coerceIn(0, spoons.lastIndex)
        return if (spoon > 0 && count > target) false else null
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
        OnRest(count, !solved && ready) { answer(true) }
        val shown = if (solved) target else count
        val places = remember { mutableStateMapOf<Unit, Rect>() }
        Kitchen(recipe, reader, solved, { modifier ->
            Canvas(modifier.onGloballyPositioned { places[Unit] = it.boundsInRoot() }.clip(RoundedCornerShape(24.dp)).testTag("bowl").semantics {
                contentDescription = powder.label.text.dropLast(1)
                stateDescription = spoons[shown].text
            }) {
                kitchen(size.height * 0.8f)
                spoonBowl(shown, drop.value, turn.value, powder.color)
            }
        }) {
            fun move(spoon: Int) {
                add(spoon)?.let(answer) ?: reader.preview(spoons[count])
            }
            Scoop("spoon", "כף", spoons[1], hint.visible && count < target, places, reader, powder.color, 0.8f) { move(1) }
            Scoop("spoon-back", "החזרת כף", backWord, hint.visible && count > target, places, reader, Color.White, 0.8f) { move(-1) }
        }
    }
}
