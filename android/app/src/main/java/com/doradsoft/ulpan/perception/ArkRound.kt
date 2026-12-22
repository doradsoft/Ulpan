package com.doradsoft.ulpan.perception

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.HebrewDay
import com.doradsoft.ulpan.Teal
import com.doradsoft.ulpan.preferMatching
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

internal enum class ArkGroup(val label: String, val copies: Int) {
    CLEAN("טהורות · שביעיות", 7),
    UNCLEAN("טמאות · זוגות", 2),
}

internal fun arkRounds(level: Difficulty, random: Random, today: HebrewDay? = null): List<ArkRound> {
    val totalPerBoard = 2 * (level.ordinal + 1)
    val cleanPool = Animal.entries.filter { it.clean }
    val uncleanPool = Animal.entries.filterNot { it.clean }
    val cleanQueue = cleanPool.preferMatching(today, random, Animal::matches).toMutableList()
    val uncleanQueue = uncleanPool.preferMatching(today, random, Animal::matches).toMutableList()
    var prev = emptySet<Animal>()
    val seenBoards = mutableSetOf<Set<Animal>>()
    fun draw(count: Int, queue: MutableList<Animal>, pool: List<Animal>): List<Animal> {
        val picked = mutableListOf<Animal>()
        fun take(candidates: List<Animal>) {
            for (item in candidates) {
                if (picked.size == count) break
                if (item !in picked) picked += item
            }
        }
        take(queue.filter { it !in prev })
        queue.removeAll(picked)
        if (picked.size < count) {
            take(pool.filter { it !in prev && it !in picked }.shuffled(random))
            take(queue.filter { it !in picked })
            take(pool.filter { it !in picked }.shuffled(random))
            queue.removeAll(picked)
            queue.addAll(pool.filter { it !in picked && it !in queue }.shuffled(random))
        }
        return picked
    }
    return List(5) {
        val cleanCount = if (level <= Difficulty.LITTLE) {
            totalPerBoard / 2
        } else {
            // Mix balanced and asymmetric splits on BIG/TEEN so empty-slot counting cannot reveal the last animal.
            val half = totalPerBoard / 2
            listOf(half, half, half - 1, half + 1).random(random).coerceIn(1, totalPerBoard - 1)
        }
        val clean = draw(cleanCount, cleanQueue, cleanPool).toMutableList()
        val unclean = draw(totalPerBoard - cleanCount, uncleanQueue, uncleanPool).toMutableList()
        if ((clean + unclean).toSet() in seenBoards) {
            val swap = cleanPool.firstOrNull { it !in clean }
            if (swap != null) clean[0] = swap
        }
        val animals = clean + unclean
        prev = animals.toSet()
        seenBoards += prev
        ArkRound(animals, random)
    }
}

private val arkPrompt = Reading("מיי|נו את ה|ח|יות ל|ת|בת נח", "maj|nˈu ʔˈet ha|χa|jˈot le|te|vˈat nˈoaχ")

internal class ArkRound(animals: List<Animal>, random: Random) :
    DropRound<Animal, ArkGroup>(animals, random, { if (it.clean) ArkGroup.CLEAN else ArkGroup.UNCLEAN }) {
    override val minimumHeight = if (total > 4) 560.dp else 460.dp
    override val question = arkPrompt
    override val readings = animals.map { it.nameReading }
    override val source = "שִׁבְעָה שִׁבְעָה ... שְׁנַיִם אִישׁ וְאִשְׁתּוֹ\nבראשית ז׳, ב׳ · האיורים ממחישים שביעיות וזוגות"
    override val instruction = "גררו כל חיה לקבוצה המתאימה"
    override fun pieceName(item: Animal) = item.nameReading.text
    override fun targetName(target: ArkGroup) = target.label
    override fun reading(item: Animal) = item.nameReading

    @Composable
    override fun Piece(item: Animal) {
        Column(Modifier.fillMaxSize().padding(3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(item.image), null, Modifier.weight(1f).fillMaxWidth())
            BoardText(item.nameReading.text, Modifier.height(23.dp))
        }
    }

    @Composable
    override fun Target(target: ArkGroup, contents: List<Animal>, newest: Animal?) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            BoardText(target.label, Modifier.height(36.dp)
                .background(if (target == ArkGroup.CLEAN) Teal else Color(0xFF405788)), Color.White)
            val slots = maxOf(contents.size, total / 2)
            repeat(slots) { row ->
                val animal = contents.getOrNull(row)
                ArkRow(animal, target.copies, animal == newest, Modifier.fillMaxWidth().weight(1f))
            }
            WoodenHull()
        }
    }
}

@Composable
private fun ArkRow(animal: Animal?, copies: Int, arriving: Boolean, modifier: Modifier) {
    val spread = remember(animal) { Animatable(if (animal != null && arriving) 0f else 1f) }
    LaunchedEffect(animal) { if (spread.value == 0f) spread.animateTo(1f, tween(540)) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val group = if (animal == null) Modifier else Modifier.testTag("ark-group-${animal.name}")
        .semantics { contentDescription = "${animal.nameReading.text} · קבוצה של $copies" }
    BoxWithConstraints(modifier.then(group).padding(horizontal = 4.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center) {
        val width = minOf(maxWidth / copies, maxHeight * 1.4f)
        Row(horizontalArrangement = Arrangement.Center) {
            repeat(copies) { i ->
                val slot = Modifier.width(width).fillMaxHeight()
                if (animal == null) {
                    Canvas(slot) {
                        drawCircle(Color(0x4286AC9D), size.minDimension * .19f)
                    }
                } else {
                    Image(painterResource(animal.image), null, slot.testTag("ark-${animal.name}-$i")
                        .graphicsLayer {
                            val distance = (i - (copies - 1) / 2f) * size.width
                            translationX = (1f - spread.value) * (if (rtl) distance else -distance)
                            scaleX = .8f + .2f * spread.value
                            scaleY = scaleX
                        })
                }
            }
        }
    }
}

@Composable
private fun WoodenHull() {
    Canvas(Modifier.fillMaxWidth().height(23.dp)) {
        val w = size.width
        val h = size.height
        drawRect(Color(0xFF85C7D6), topLeft = Offset(0f, h * .55f))
        drawPath(Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            quadraticTo(w * .93f, h * .9f, w * .8f, h * .9f)
            lineTo(w * .2f, h * .9f)
            quadraticTo(w * .07f, h * .9f, 0f, 0f)
            close()
        }, Color(0xFF9A5526))
        drawLine(Color(0xFFEAAA54), Offset(0f, h * .11f), Offset(w, h * .11f), h * .22f)
        repeat(7) {
            drawCircle(Color(0xFFF6C588), h * .09f, Offset((.21f + .096f * it) * w, h * .52f))
        }
    }
}
