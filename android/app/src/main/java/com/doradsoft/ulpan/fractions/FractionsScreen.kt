package com.doradsoft.ulpan.fractions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.Body
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.Ink
import com.doradsoft.ulpan.matching.DealtMatchingScreen
import com.doradsoft.ulpan.matching.LineMatchingGame
import com.doradsoft.ulpan.matching.MatchingPrompts
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.ReadAlongText
import com.doradsoft.ulpan.speech.readAlong
import kotlin.random.Random

internal val fractionPrompts = MatchingPrompts(
    instruction = Reading("ח|ב|רו ב|קו כל עו|גה ל|ש|בר ה|מת|אים",
        "χa|be|ʁˈu be|kˈav kol ʔu|ɡˈa la|ʃˈe|veʁ ha|mat|ʔˈim"),
    chooseSecond = Reading("אי|זה ח|לק מ|ה|עו|גה נש|אר?", "ˈe|ze χˈe|lek me|ha|ʔu|ɡˈa niʃ|ʔˈaʁ"),
    chooseFirst = Reading("ב|ח|רו את ה|עו|גה ה|מת|אי|מה", "ba|χa|ʁˈu et ha|ʔu|ɡˈa ha|mat|ʔi|mˈa"),
    solved = "יפה מאוד! מצאתם את השבר המתאים לכל עוגה",
    complete = "יישר כוח! התאמתם את כל השברים",
    next = "לעוגות הבאות",
    sources = listOf(
        "לוּשִׁי וַעֲשִׂי עֻגוֹת\nבראשית י״ח, ו׳",
        "זֶה נוֹטֵל שְׁלֹשָׁה חֲלָקִים, וְזֶה נוֹטֵל רְבִיעַ\nמשנה בבא מציעא א׳, א׳",
    ),
)

@Composable
fun FractionsScreen(onHome: () -> Unit, difficulty: Difficulty = Difficulty.BIG) {
    DealtMatchingScreen(
        title = Game.FRACTIONS,
        onHome = onHome,
        deal = { random -> FractionsGame(difficulty, random) },
        pagePrompts = { _, _ -> fractionPrompts },
        firstReading = { it.reading },
        reading = { it.reading },
        changed = { old, next -> old.opening != next.opening || old.deckKeys != next.deckKeys },
    )
}

internal fun fractionDeckFor(difficulty: Difficulty, random: Random): List<Fraction> {
    if (difficulty == Difficulty.LITTLE) return fractionsFor(difficulty)
    val count = if (difficulty == Difficulty.BIG) 6 else 8
    val pool = when (difficulty) {
        Difficulty.BIG -> fractionsFor(Difficulty.BIG) + extraWeights.filter { it.denominator in 4..6 }
        Difficulty.TEEN -> fractionsFor(Difficulty.TEEN) + extraWeights.filter { it.denominator in 7..10 }
        else -> fractionsFor(difficulty)
    }
    // Keep strictly distinct mathematical values so every cake matches one and only one written fraction.
    return pool.shuffled(random)
        .distinctBy { it.numerator * (2520 / it.denominator) }
        .take(count)
}

internal data class CakeStyle(val startAngle: Float, val flavor: Int, val filledSlots: Set<Int>?)

internal class FractionsGame private constructor(
    deck: List<Fraction>,
    private val styles: Map<String, CakeStyle>,
) : LineMatchingGame<Fraction>(deck, boardSize = deck.size / 2) {
    val opening = deck.take(deck.size / 2).map { it.key }.toSet()
    val deckKeys = deck.map { it.key }.toSet()

    constructor(difficulty: Difficulty) : this(fractionsFor(difficulty), emptyMap())
    constructor(difficulty: Difficulty, random: Random) : this(
        deck = fractionDeckFor(difficulty, random),
        styles = buildMap {
            val all = fractionsFor(difficulty) + extraWeights
            for (fraction in all) {
                val angle = if (difficulty == Difficulty.LITTLE) {
                    listOf(-90f, 0f, 90f, 180f).random(random)
                } else {
                    -90f + random.nextInt(12) * 30f
                }
                val flavor = random.nextInt(cakeFlavors.size)
                val scattered = if (difficulty >= Difficulty.BIG &&
                    fraction.numerator in 2 until fraction.denominator - 1 &&
                    random.nextInt(3) == 0
                ) {
                    (0 until fraction.denominator).shuffled(random).take(fraction.numerator).toSet()
                } else null
                put(fraction.key, CakeStyle(angle, flavor, scattered))
            }
        },
    )

    override val secondCardHeight = 0.89f
    override fun firstTag(item: Fraction) = "cake-${item.key}"
    override fun secondTag(item: Fraction) = "fraction-${item.key}"

    @Composable
    override fun First(item: Fraction, slot: Int, matched: Boolean, highlight: IntRange?) {
        val style = styles[item.key]
        FractionCard(item, highlight) {
            val description = if (item.numerator == 1) "נשארה פרוסה אחת מתוך ${item.denominator}"
                else "נשארו ${item.numerator} פרוסות מתוך ${item.denominator}"
            Cake(
                item,
                Modifier.fillMaxSize().padding(start = 10.dp).semantics {
                    contentDescription = description
                },
                startAngle = style?.startAngle ?: -90f,
                flavor = style?.flavor ?: 0,
                filledSlots = style?.filledSlots,
            )
        }
    }

    @Composable
    override fun Second(item: Fraction, highlight: IntRange?) {
        FractionCard(item, highlight) {
            FractionDigits(item, Modifier.heightIn(max = 128.dp).fillMaxHeight(0.93f).aspectRatio(0.7f))
        }
    }
}

@Composable
internal fun FractionDigits(item: Fraction, modifier: Modifier = Modifier) {
    Column(modifier.semantics { contentDescription = item.reading.text },
        horizontalAlignment = Alignment.CenterHorizontally) {
        DigitRow(item.numerator)
        Spacer(Modifier.fillMaxWidth(0.78f).height(2.5.dp).background(Ink, CircleShape))
        DigitRow(item.denominator)
    }
}

@Composable
private fun ColumnScope.DigitRow(number: Int) {
    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        BasicText(number.toString(), maxLines = 1, autoSize = TextAutoSize.StepBased(10.sp, 48.sp, 1.sp),
            style = TextStyle(fontFamily = Body, fontWeight = FontWeight.ExtraBold, color = Ink))
    }
}

@Composable
private fun FractionCard(item: Fraction, highlight: IntRange?, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().padding(3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { content() }
        Box(Modifier.height(22.dp), contentAlignment = Alignment.Center) {
            if (highlight != null) ReadAlongText(readAlong(item.reading.text, highlight), maxLines = 1,
                autoSize = TextAutoSize.StepBased(9.sp, 18.sp, 0.5.sp),
                style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink,
                    textAlign = TextAlign.Center))
        }
    }
}
