package com.doradsoft.ulpan.science

import android.content.res.AssetManager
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
import androidx.compose.ui.platform.LocalContext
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
import kotlin.random.Random

internal data class GroupLabel(val spoken: Reading, val symbol: String)
internal data class Specimen(val spoken: Reading, val symbol: String, val group: GroupLabel)

internal class Classification(
    private val question: Reading, private val source: String, val groups: List<List<Specimen>>,
) {
    fun deal(level: Difficulty, random: Random): List<ClassificationRound> {
        // A rotating deck per destination guarantees a positive and a negative example
        // even on short metal boards. Never take two copies of a card on the same board.
        val decks = groups.shuffled(random).map { it.shuffled(random) }
        val cursor = IntArray(decks.size)
        return List(3) { page ->
            val cards = decks.flatMapIndexed { index, deck ->
                val extra = level == Difficulty.TEEN || (level == Difficulty.BIG && page % decks.size == index)
                List(if (extra) 2 else 1) { deck[cursor[index]++ % deck.size] }
            }
            ClassificationRound(question, source, cards, random)
        }
    }
}

private fun <T> JSONArray.rows(read: (JSONObject) -> T) = List(length()) { read(getJSONObject(it)) }

internal fun classification(assets: AssetManager, game: Game): Classification {
    val matter = game == Game.MAGNETS || game == Game.STATES
    val book = if (matter) "materials.json" else "life.json"
    val text = assets.open(book).bufferedReader().use { it.readText() }
    val lesson = JSONObject(text).getJSONObject(game.name)
    val words = (if (matter) materialReadings else lifeReadings).associateBy { it.text }
    fun JSONObject.name() = words.getValue(getString("name"))
    return Classification(words.getValue(lesson.getString("question")), lesson.getString("source"),
        lesson.getJSONArray("groups").rows { row ->
            val label = GroupLabel(row.name(), row.getString("symbol"))
            row.getJSONArray("items").rows { Specimen(it.name(), it.getString("symbol"), label) }
        })
}

@Composable
internal fun ClassificationScreen(game: Game, home: () -> Unit, level: Difficulty) {
    val assets = LocalContext.current.assets
    val book = remember(assets, game) { classification(assets, game) }
    ChallengeRounds(game, home, level, book::deal)
}

internal class ClassificationRound(
    override val question: Reading, override val source: String, cards: List<Specimen>, random: Random,
) : DropRound<Specimen, GroupLabel>(cards, random, Specimen::group) {
    override val minimumHeight = if (total > 4) 570.dp else 460.dp
    override val readings = cards.map { it.spoken } + targets.map { it.spoken }
    override val instruction = "גררו כל כרטיס לקבוצה שלו"
    override val hint = TimedHint(4200)
    override fun pieceName(item: Specimen) = item.spoken.text
    override fun targetName(target: GroupLabel) = target.spoken.text
    override fun reading(item: Specimen) = item.spoken
    override fun targetReading(target: GroupLabel) = target.spoken

    @Composable
    override fun Piece(item: Specimen) {
        Column(Modifier.fillMaxSize().padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Label(item.symbol, Modifier.weight(1.2f), Teal, 50)
            Label(pieceName(item), Modifier.weight(1f), Ink, 23)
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
private fun Label(text: String, modifier: Modifier, color: Color, max: Int) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        BasicText(text, maxLines = if (max > 30) 1 else 2,
            autoSize = TextAutoSize.StepBased(9.sp, max.sp, .5.sp),
            style = TextStyle(color = color, fontFamily = Body, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center))
    }
}
