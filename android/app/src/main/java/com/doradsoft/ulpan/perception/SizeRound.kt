package com.doradsoft.ulpan.perception

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.*
import kotlin.random.Random

private val taller = Reading("אי|זו ח|יה גבו|הה יו|תר?", "ˈej|zo χa|jˈa ɡvo|hˈa jo|tˈeʁ")
private val shorter = Reading("אי|זו ח|יה נ|מו|כה יו|תר?", "ˈej|zo χa|jˈa ne|mu|χˈa jo|tˈeʁ")
private val tallestQuestion = Reading("אי|זו ח|יה ה|כי גבו|הה?", "ˈej|zo χa|jˈa ha|χˈi ɡvo|hˈa")
private val shortestQuestion = Reading("אי|זו ח|יה ה|כי נ|מו|כה?", "ˈej|zo χa|jˈa ha|χˈi ne|mu|χˈa")

internal fun sizeRounds(level: Difficulty, random: Random, today: HebrewDay? = null): List<SizeRound> {
    val animals = Animal.entries.filter { it.shoulderCm != null }.sortedBy { it.shoulderCm }
    val scale = level <= Difficulty.LITTLE
    fun separated(a: Animal, b: Animal): Boolean {
        val ratio = b.shoulderCm!!.toFloat() / a.shoulderCm!!
        // Very large ratios make the smaller animal too small to recognize on a phone.
        return ratio >= (if (level == Difficulty.BABY) 2f else 1.55f) && (!scale || ratio <= 5.3f)
    }
    val sets = buildList {
        for (a in animals) for (b in animals) if (separated(a, b)) {
            if (level == Difficulty.TEEN) {
                for (c in animals) if (separated(b, c)) add(listOf(a, b, c))
            } else add(listOf(a, b))
        }
    }
    val shuffled = sets.shuffled(random)
    val chosen = mutableListOf<List<Animal>>()
    val counts = mutableMapOf<Animal, Int>()
    repeat(5) {
        val next = shuffled.filterNot { it in chosen }
            .minWith(compareBy<List<Animal>> { set -> set.sumOf { counts[it] ?: 0 } }
                .thenByDescending { set -> if (today == null) 0 else set.count { it.matches(today) } })
        chosen += next
        next.forEach { counts[it] = (counts[it] ?: 0) + 1 }
    }
    val ordered = chosen.preferMatching(today, random) { set, day -> set.any { it.matches(day) } }
    val directions = if (level == Difficulty.BABY) List(5) { true }
        else listOf(true, true, false, false, random.nextBoolean()).shuffled(random)
    return ordered.mapIndexed { i, set ->
        SizeRound(set.shuffled(random), scale, directions[i])
    }
}

internal class SizeRound(val animals: List<Animal>, val scaled: Boolean, val tallest: Boolean) : Challenge {
    override val question = when {
        animals.size == 2 -> if (tallest) taller else shorter
        tallest -> tallestQuestion
        else -> shortestQuestion
    }
    override val source = if (scaled) "השוו את גובה החיות עד לכתף"
        else "חשבו על גובה הכתף של חיה בוגרת במציאות"
    override val readings = animals.map { it.nameReading }
    private val largest = animals.maxOf { it.shoulderCm!! }
    val winner = if (tallest) animals.maxBy { it.shoulderCm!! } else animals.minBy { it.shoulderCm!! }
    fun pictureScale(animal: Animal) = if (scaled) animal.shoulderCm!!.toFloat() / largest else 1f
    override fun onNumber(index: Int): Boolean? = animals.getOrNull(index)?.let { it == winner }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        var wrong by remember { mutableStateOf<Animal?>(null) }
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val height = minOf(maxHeight - 8.dp, maxWidth / animals.size * 1.2f + 100.dp)
            Row(Modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((index, animal) in animals.withIndex()) {
                    val correct = solved && animal == winner
                    val incorrect = !solved && animal == wrong
                    Pressable(Modifier.weight(1f).fillMaxHeight(),
                        if (correct) Color(0xFFD9F4E2) else if (incorrect) Color(0xFFFFEADF) else Color.White,
                        if (correct) Teal else if (incorrect) Color(0xFFD36C42) else Color(0xFFE1C793),
                        enabled = !solved || reader.soundOn, tag = "size-${animal.name}",
                        onPreview = { reader.read(animal.nameReading) },
                        onClick = {
                            if (solved) reader.read(animal.nameReading) else {
                                wrong = animal.takeUnless { it == winner }
                                answer(animal == winner)
                            }
                        }) {
                        Column(Modifier.fillMaxSize().padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            BoardText(if (correct) "✓" else "${index + 1}", Modifier.height(30.dp), Teal)
                            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                                Image(painterResource(animal.image), null,
                                    Modifier.fillMaxSize(pictureScale(animal)).testTag("size-image-$index"),
                                    alignment = Alignment.BottomCenter)
                            }
                            BoardText(animal.nameReading.text, Modifier.height(34.dp))
                            if (solved) BoardText("כ־${animal.shoulderCm} ס״מ", Modifier.height(30.dp), Teal)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BoardText(label: String, modifier: Modifier = Modifier, color: Color = Ink) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        BasicText(label, maxLines = 1, autoSize = TextAutoSize.StepBased(10.sp, 22.sp, .5.sp),
            style = TextStyle(color = color, fontFamily = Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
    }
}
