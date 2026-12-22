package com.doradsoft.ulpan.colors

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.matching.*
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.ReadAlongText
import com.doradsoft.ulpan.speech.readAlong
import kotlin.random.Random

internal enum class Paint(
    val ink: Color,
    val drawable: Int,
    val label: Reading,
    val subject: Reading,
    val dates: Set<Occasion> = emptySet(),
    val parashot: Set<Parasha> = emptySet(),
) {
    RED(Color(0xFFE52233), R.drawable.color_red, Reading("א|דום", "ʔa|dˈom"), Reading("רי|מון", "ʁi|mˈon"),
        dates = setOf(Occasion.HIGH_HOLIDAYS, Occasion.SHAVUOT),
        parashot = setOf(Parasha.SHLACH, Parasha.EIKEV, Parasha.KI_TAVO)),
    BLUE(Color(0xFF115DCE), R.drawable.color_blue, Reading("כ|חול", "ka|χˈol"), Reading("כד", "kˈad"),
        dates = setOf(Occasion.HANUKKAH), parashot = setOf(Parasha.CHAYEI_SARA)),
    YELLOW(Color(0xFFFFD200), R.drawable.color_yellow, Reading("צ|הוב", "tsa|hˈov"), Reading("לי|מון", "li|mˈon")),
    GREEN(Color(0xFF65AB16), R.drawable.color_green, Reading("י|רוק", "ja|ʁˈok"), Reading("ת|פו|ח", "ta|pˈu|aχ"),
        dates = setOf(Occasion.HIGH_HOLIDAYS)),
    PURPLE(Color(0xFF8229A6), R.drawable.color_purple, Reading("ס|גול", "sa|ɡˈol"), Reading("ע|נ|בים", "ʔa|na|vˈim"),
        dates = setOf(Occasion.SHAVUOT, Occasion.SUKKOT),
        parashot = setOf(Parasha.NOACH, Parasha.SHLACH, Parasha.EIKEV, Parasha.KI_TAVO)),
    ORANGE(Color(0xFFFF7900), R.drawable.color_orange, Reading("כ|תום", "ka|tˈom"), Reading("ת|פוז", "ta|pˈuz")),
    WHITE(Color.White, R.drawable.color_white, Reading("ל|בן", "la|vˈan"), Reading("נו|צה", "no|tsˈa")),
    PINK(Color(0xFFFA66AE), R.drawable.color_pink, Reading("ו|רוד", "va|ʁˈod"), Reading("ו|רד", "vˈe|ʁed"));

    fun matches(today: HebrewDay) = dates.any { today in it } || parashot.any { it in today.parashot }
}

internal data class ColorPair(val paint: Paint, val picture: Boolean) {
    val clue = if (picture) paint.subject else paint.label
}

internal fun colorBoards(level: Difficulty, random: Random, today: HebrewDay? = null): List<List<ColorPair>> {
    val colors = Paint.entries.take(when (level) {
        Difficulty.BABY -> 4
        Difficulty.LITTLE -> 6
        Difficulty.BIG -> 8
        Difficulty.TEEN -> error("Colors is for the first three levels")
    })
    val count = colors.size / 2
    return colors.preferMatching(today, random, Paint::matches).chunked(count).flatMap { group ->
        // Revisit the same colors with a different cue. Beginning readers can listen to the name.
        val objectsFirst = level <= Difficulty.LITTLE
        listOf(objectsFirst, !objectsFirst).map { pictures ->
            group.map { ColorPair(it, pictures) }
        }
    }
}

private fun colorPrompts(pictures: Boolean) = MatchingPrompts(
    instruction = if (pictures) Reading("ח|ב|רו כל ח|פץ ל|צ|בע ש|לו", "χa|be|ʁˈu kol χˈe|fets la|tsˈe|va ʃe|lˈo")
        else Reading("ח|ב|רו כל שם ל|צ|בע ה|מת|אים", "χa|be|ʁˈu kol ʃˈem la|tsˈe|va ha|mat|ʔˈim"),
    chooseSecond = Reading("מצ|או את ה|צ|בע", "mits|ʔˈu et ha|tsˈe|va"),
    chooseFirst = if (pictures) Reading("ב|ח|רו את ה|ח|פץ", "ba|χa|ʁˈu et ha|χˈe|fets")
        else Reading("ב|ח|רו את שם ה|צ|בע", "ba|χa|ʁˈu et ʃˈem ha|tsˈe|va"),
    solved = "כל הכבוד! התאמתם את כל הצבעים בלוח",
    complete = "יישר כוח! סיימתם את כל לוחות הצבעים",
    next = "ללוח הבא",
    sources = listOf(if (pictures) "הסתכלו על הצבע העיקרי בכל איור" else "אפשר לגעת במילה ולשמוע אותה"),
)

@Composable
internal fun ColorsScreen(onHome: () -> Unit, difficulty: Difficulty, today: HebrewDay? = null) {
    DealtMatchingScreen(Game.COLORS, onHome, deal = { ColorsGame(difficulty, it, today) },
        pagePrompts = { game, page -> game.questions[page] },
        firstReading = { it.clue }, reading = { it.paint.label },
        changed = { old, new -> old.opening != new.opening })
}

internal class ColorsGame private constructor(
    boards: List<List<ColorPair>>,
    private val splashSeed: Int,
) : LineMatchingGame<ColorPair>(boards) {
    constructor(level: Difficulty, random: Random = Random.Default, today: HebrewDay? = null) :
        this(colorBoards(level, random, today), random.nextInt())
    val opening = boards.first().toSet()
    val questions = boards.map { colorPrompts(it.first().picture) }
    override val secondCardHeight = .89f
    override fun firstLabelled(item: ColorPair) = !item.picture
    override fun secondLabelled(item: ColorPair) = false
    override fun firstTag(item: ColorPair) = "color-clue-${item.paint.name}"
    override fun secondTag(item: ColorPair) = "splash-${item.paint.name}"

    @Composable
    override fun First(item: ColorPair, slot: Int, matched: Boolean, highlight: IntRange?) {
        if (item.picture) {
            Image(painterResource(item.paint.drawable), item.clue.text,
                Modifier.fillMaxSize().padding(start = 15.dp, top = 6.dp, bottom = 6.dp, end = 5.dp))
        } else {
            ReadAlongText(readAlong(item.clue.text, highlight), Modifier.padding(horizontal = 12.dp),
                maxLines = 1, autoSize = TextAutoSize.StepBased(12.sp, 34.sp),
                style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink))
        }
    }

    @Composable
    override fun Second(item: ColorPair, highlight: IntRange?) {
        val paint = item.paint
        val hash = ((splashSeed * 31) xor (paint.ordinal * 2654435761L).toInt()) and 0x7FFFFFFF
        val angle = (hash % 360).toFloat()
        val flip = if ((hash / 360) % 2 == 0) 1f else -1f
        Canvas(Modifier.fillMaxSize().padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
            .semantics { contentDescription = "כתם ${paint.label.text}" }) {
            val unit = minOf(size.width / 110f, size.height / 92f)
            withTransform({
                translate(center.x, center.y)
                rotate(angle, Offset.Zero)
                scale(unit * flip, unit, Offset.Zero)
                translate(-55f, -46f)
            }) {
                val splash = Path().apply {
                    moveTo(30f, 20f)
                    cubicTo(45f, 24f, 36f, 1f, 54f, 3f)
                    cubicTo(72f, 7f, 57f, 28f, 81f, 17f)
                    cubicTo(96f, 12f, 101f, 29f, 89f, 37f)
                    cubicTo(74f, 50f, 109f, 50f, 100f, 66f)
                    cubicTo(91f, 83f, 75f, 60f, 70f, 77f)
                    cubicTo(64f, 96f, 46f, 88f, 43f, 74f)
                    cubicTo(38f, 59f, 14f, 87f, 10f, 68f)
                    cubicTo(6f, 53f, 30f, 52f, 14f, 40f)
                    cubicTo(-3f, 26f, 10f, 14f, 30f, 20f)
                    close()
                }
                val shade = if (paint == Paint.WHITE) Color(0xFF8996AE) else lerp(paint.ink, Ink, .22f)
                drawPath(splash, Brush.linearGradient(listOf(lerp(paint.ink, Color.White, .18f), paint.ink),
                    Offset(26f, 4f), Offset(54f, 60f)))
                drawPath(splash, shade, style = Stroke(2f))
                drawCircle(shade, 5f, Offset(9f, 8f))
                drawCircle(shade, 3f, Offset(88f, 81f))
                drawCircle(Color.White.copy(alpha = .55f), 5f, Offset(34f, 33f))
            }
        }
    }
}
