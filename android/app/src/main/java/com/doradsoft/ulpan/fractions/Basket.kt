package com.doradsoft.ulpan.fractions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

private val vocabulary by lazy {
    listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN).flatMap(::fractionsFor).associateBy { it.key }
}

internal fun basketRounds(difficulty: Difficulty, random: Random): List<FractionChallenge> {
    fun deal(total: Int, vararg choices: String) =
        BasketChallenge(total, vocabulary.getValue(choices.random(random)))

    return when (difficulty) {
        Difficulty.BABY -> error("Basket starts at LITTLE")
        Difficulty.LITTLE -> listOf(
            deal(3, "1-3"), deal(4, "1-2"), deal(4, "1-4", "3-4"),
            deal(6, "1-2"), deal(8, "1-4", "1-2"),
        )
        Difficulty.BIG -> listOf(
            deal(6, "1-3"), deal(6, "2-3"), deal(8, "1-4", "3-4"),
            deal(10, "2-5", "4-5"), deal(12, "1-3", "1-4"),
        )
        Difficulty.TEEN -> listOf(
            deal(10, "3-5", "4-5"), deal(12, "2-3", "3-4"), deal(12, "5-6"),
            deal(15, "2-5", "3-5"), deal(16, "3-8", "7-8"),
        )
    }.shuffled(random)
}

internal class BasketChallenge(val total: Int, val part: Fraction) : FractionChallenge {
    init {
        require(part.numerator in 1 until part.denominator && total in 1..16 && total % part.denominator == 0)
    }

    override val question = Reading(
        "ב|ח|רו ${part.spelling} מ|ה|רי|מו|נים",
        "ba|χa|ʁˈu ${part.pronunciation} me|ha|ʁi|mo|nˈim",
    )
    override val source = "אֶרֶץ חִטָּה וּשְׂעֹרָה וְגֶפֶן וּתְאֵנָה וְרִמּוֹן\nדברים ח׳, ח׳ (פרשת עקב)"

    fun correct(count: Int) = count * part.denominator == total * part.numerator

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        // One bit per fruit keeps the exact selection through activity recreation.
        var selection by rememberSaveable(total, part.key) { mutableIntStateOf(0) }
        val count = selection.countOneBits()
        val fruits = @Composable { modifier: Modifier ->
            BasketGrid(total, selection, !solved, modifier) { index ->
                if (!solved) selection = selection xor (1 shl index)
            }
        }
        val check = @Composable { modifier: Modifier ->
            val enabled = !solved && count > 0
            Pressable(modifier, if (enabled) Teal else Color(0xFFDFEAE3),
                if (enabled) Ink else Color(0xFFADC8BB), enabled, "basket-check",
                onClick = { if (enabled) answer(correct(count)) }) {
                Text(if (solved) "מוכן!" else "בדיקה", Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    color = if (enabled) Color.White else Ink, textAlign = TextAlign.Center,
                    fontFamily = Body, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val gap = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
            if (maxWidth >= 420.dp && maxWidth > maxHeight * 1.25f) {
                val panel = (maxWidth * .30f).coerceIn(164.dp, 240.dp)
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    fruits(Modifier.weight(1f).fillMaxHeight())
                    Column(Modifier.width(panel), verticalArrangement = gap) {
                        GiftTarget(count, Modifier.fillMaxWidth())
                        check(Modifier.fillMaxWidth())
                    }
                }
            } else {
                Column(Modifier.fillMaxSize(), verticalArrangement = gap) {
                    fruits(Modifier.fillMaxWidth().weight(1f))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GiftTarget(count, Modifier.weight(1f))
                        check(Modifier.width(94.dp))
                    }
                }
            }
        }
    }

    @Composable
    private fun GiftTarget(count: Int, modifier: Modifier) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FractionDigits(part, Modifier.size(48.dp, 66.dp).background(Color(0xFFFFE6AB), RoundedCornerShape(16.dp))
                .padding(5.dp).testTag("basket-target-${part.key}"))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                val style = TextStyle(color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold)
                val size = TextAutoSize.StepBased(11.sp, 20.sp, 0.5.sp)
                BasicText("למשלוח מנות", style = style, maxLines = 1, autoSize = size)
                BasicText("בחרתם $count מתוך $total",
                    Modifier.testTag("basket-count").semantics { liveRegion = LiveRegionMode.Polite },
                    style = style.copy(color = Teal), maxLines = 1, autoSize = size)
            }
        }
    }
}

@Composable
private fun BasketGrid(total: Int, selection: Int, enabled: Boolean, modifier: Modifier, toggle: (Int) -> Unit) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val rim = 10.dp
        fun rows(columns: Int) = (total + columns - 1) / columns
        fun diameter(columns: Int) = minOf(
            (maxWidth - rim * 2) / columns, (maxHeight - rim * 2) / rows(columns), 140.dp,
        ).coerceAtLeast(1.dp)
        // Prefer complete groups when they fit, while keeping the fruit large in landscape.
        val columns = (1..total).maxBy { diameter(it).value * if (total % it == 0) 1.1f else 1f }
        val cell = diameter(columns)
        Column(Modifier.drawBehind { drawBasket() }.padding(rim), horizontalAlignment = Alignment.CenterHorizontally) {
            repeat(rows(columns)) { row ->
                Row {
                    val first = row * columns
                    for (index in first until minOf(total, first + columns)) {
                        val chosen = (selection and (1 shl index)) != 0
                        BasketFruit(index, chosen, Modifier.size(cell).clip(CircleShape)
                            .testTag("basket-fruit-$index")
                            .semantics { contentDescription = "רימון ${index + 1} מתוך $total" }
                            .toggleable(chosen, enabled = enabled, role = Role.Checkbox) { toggle(index) })
                    }
                }
            }
        }
    }
}
