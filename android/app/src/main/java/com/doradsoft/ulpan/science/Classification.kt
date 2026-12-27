package com.doradsoft.ulpan.science

import android.content.res.AssetManager
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.perception.DropRound
import com.doradsoft.ulpan.speech.Reading
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import kotlin.random.Random

internal data class GroupLabel(val spoken: Reading, val symbol: String)
internal data class Specimen(
    val spoken: Reading, val group: GroupLabel, val image: ImageBitmap? = null, val symbol: String? = null,
)

internal class Classification(
    private val game: Game, private val question: Reading, private val source: String, val groups: List<List<Specimen>>,
) {
    fun deal(level: Difficulty, random: Random): List<ClassificationRound> {
        // Reshuffle each group independently on wraparound and vary per-group quotas on TEEN
        // so players cannot deduce the final card by counting bucket sizes.
        val shuffledGroups = groups.shuffled(random)
        val queues = shuffledGroups.map { it.shuffled(random).toMutableList() }
        var prev = emptySet<Specimen>()
        fun draw(count: Int, groupIndex: Int): List<Specimen> {
            val pool = shuffledGroups[groupIndex]
            val need = minOf(count, pool.size)
            val queue = queues[groupIndex]
            val picked = mutableListOf<Specimen>()
            fun take(candidates: List<Specimen>) {
                for (item in candidates) {
                    if (picked.size == need) break
                    if (item !in picked) picked += item
                }
            }
            take(queue.filter { it !in prev })
            queue.removeAll(picked)
            if (picked.size < need) {
                take(pool.filter { it !in prev && it !in picked }.shuffled(random))
                take(queue.filter { it !in picked })
                take(pool.filter { it !in picked }.shuffled(random))
                queue.removeAll(picked)
                queue.addAll(pool.filter { it !in picked && it !in queue }.shuffled(random))
            }
            return picked
        }
        val extraOrder = (0 until shuffledGroups.size).shuffled(random)
        return List(3) { page ->
            val counts = when {
                level == Difficulty.LITTLE -> List(shuffledGroups.size) { 1 }
                level == Difficulty.BIG -> List(shuffledGroups.size) { index ->
                    if (index == extraOrder[page % extraOrder.size]) 2 else 1
                }
                shuffledGroups.size == 3 -> {
                    val split = if (random.nextBoolean()) listOf(3, 2, 1) else listOf(2, 2, 2)
                    split.shuffled(random)
                }
                else -> {
                    val split = if (random.nextBoolean()) listOf(3, 1) else listOf(2, 2)
                    split.shuffled(random)
                }
            }
            val cards = shuffledGroups.indices.flatMap { index -> draw(counts[index], index) }
            prev = cards.toSet()
            ClassificationRound(game, question, source, cards, random)
        }
    }
}

private fun <T> JSONArray.rows(read: (JSONObject) -> T) = List(length()) { read(getJSONObject(it)) }

internal fun AssetManager.illustration(stem: String): ImageBitmap? = try {
    open("${stem.substringBefore('_')}s/$stem.webp").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
} catch (_: IOException) {
    null
}

internal fun classification(
    assets: AssetManager, game: Game, illustration: (String) -> ImageBitmap? = assets::illustration,
): Classification {
    val matter = game == Game.MAGNETS || game == Game.STATES
    val book = if (matter) "materials.json" else "life.json"
    val text = assets.open(book).bufferedReader().use { it.readText() }
    val lesson = JSONObject(text).getJSONObject(game.name)
    val words = (if (matter) materialReadings else lifeReadings).associateBy { it.text }
    fun JSONObject.name() = words.getValue(getString("name"))
    val source = if (game == Game.MAGNETS) "מתכות טהורות ב־\u206620°C\u2069 ובלחץ של אטמוספרה אחת מול מגנט רגיל"
        else lesson.getString("source")
    return Classification(game, words.getValue(lesson.getString("question")), source,
        lesson.getJSONArray("groups").rows { row ->
            val label = GroupLabel(row.name(), row.getString("symbol"))
            row.getJSONArray("items").rows { item ->
                if (matter || game == Game.HORMONES) {
                    Specimen(item.name(), label, symbol = item.getString("symbol"))
                } else {
                    illustration(item.optString("image"))?.let { Specimen(item.name(), label, image = it) }
                }
            }.filterNotNull()
        }.filter { it.size >= 2 })
}

@Composable
internal fun ClassificationScreen(game: Game, home: () -> Unit, level: Difficulty) {
    val assets = LocalContext.current.assets
    val book = remember(assets, game) { classification(assets, game) }
    ChallengeRounds(game, home, level, book::deal)
}

internal class ClassificationRound(
    private val game: Game, override val question: Reading, override val source: String, cards: List<Specimen>, random: Random,
) : DropRound<Specimen, GroupLabel>(cards, random, Specimen::group) {
    override val minimumHeight = if (total > 4) 570.dp else 460.dp
    override val readings = cards.map { it.spoken } + targets.map { it.spoken }
    override val varietyKey = cards.map { it.spoken.text }.sorted().joinToString(",")
    override val replayPlaced = game == Game.STATES || game == Game.MAGNETS
    override val instruction = "גררו כל כרטיס לקבוצה שלו"
    override val hint = TimedHint(4200)
    override fun pieceName(item: Specimen) = item.spoken.text
    override fun targetName(target: GroupLabel) = target.spoken.text
    override fun reading(item: Specimen) = item.spoken
    override fun targetReading(target: GroupLabel) = target.spoken

    @Composable
    override fun Placed(item: Specimen) {
        if (replayPlaced) SampleCard(item, placed = true)
        else super.Placed(item)
    }

    @Composable
    override fun Piece(item: Specimen) {
        if (replayPlaced) {
            SampleCard(item, placed = false)
            return
        }
        Column(Modifier.fillMaxSize().padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (item.image != null) {
                Image(item.image, contentDescription = null,
                    modifier = Modifier.weight(1f).fillMaxWidth().testTag("specimen-" + pieceName(item)))
                Label(pieceName(item), Modifier.fillMaxHeight(.3f), Ink, 23)
            } else {
                Label(requireNotNull(item.symbol), Modifier.weight(1.2f), Teal, 50)
                Label(pieceName(item), Modifier.weight(1f), Ink, 23)
            }
        }
    }

    @Composable
    override fun Target(target: GroupLabel, contents: List<Specimen>, newest: Specimen?) {
        Column(Modifier.fillMaxSize().padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Label(targetName(target), Modifier.weight(1f).background(Teal, RoundedCornerShape(12.dp))
                .padding(3.dp), Color.White, 22)
            Column(Modifier.weight(2f), verticalArrangement = Arrangement.Center) {
                if (contents.isEmpty()) Label(target.symbol, Modifier.weight(1f), Teal, 44)
                for (card in contents) {
                    Label("✓ " + pieceName(card), Modifier.weight(1f), if (card == newest) Teal else Ink, 20)
                }
            }
        }
    }
}

@Composable
private fun SampleCard(item: Specimen, placed: Boolean) {
    val symbol = requireNotNull(item.symbol)
    val notation = if (placed) "✓ $symbol" else symbol
    BoxWithConstraints(Modifier.fillMaxSize().padding(4.dp)) {
        if (maxWidth > maxHeight * 1.2f) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                SampleImage(symbol, Modifier.fillMaxHeight().weight(.9f))
                Column(Modifier.fillMaxHeight().weight(1.1f)) {
                    Label(notation, Modifier.weight(1f), Teal, 34)
                    Label(item.spoken.text, Modifier.weight(1f), Ink, 23)
                }
            }
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Label(notation, Modifier.weight(.26f), Teal, 34)
                SampleImage(symbol, Modifier.fillMaxWidth().weight(.50f))
                Label(item.spoken.text, Modifier.weight(.24f), Ink, 23)
            }
        }
    }
}

@Composable
private fun Label(text: String, modifier: Modifier, color: Color, max: Int) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        BasicText(text, maxLines = if (max > 30) 1 else wordLines(text.removePrefix("✓ ")),
            autoSize = TextAutoSize.StepBased(9.sp, max.sp, .5.sp),
            style = TextStyle(color = color, fontFamily = Body, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center))
    }
}
