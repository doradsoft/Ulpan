package com.doradsoft.ulpan.blessings

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.matching.DealtMatchingScreen
import com.doradsoft.ulpan.matching.LineMatchingGame
import kotlin.random.Random

@Composable
internal fun FragranceScreen(onHome: () -> Unit, difficulty: Difficulty) {
    DealtMatchingScreen(Game.FRAGRANCE, onHome,
        deal = { FragranceGame(difficulty, it) },
        pagePrompts = { _, _ -> fragrancePrompts },
        firstReading = { it.label }, reading = { it.blessing.words },
        changed = { old, next -> old.opening != next.opening })
}

internal class FragranceGame private constructor(
    private val level: Difficulty, boards: List<List<Fragrance>>,
) : LineMatchingGame<Fragrance>(boards) {
    constructor(level: Difficulty, random: Random) : this(level, fragranceBoards(level, random))
    val opening = boards.first().toSet()
    override val secondCardHeight = .89f
    override fun firstLabelled(item: Fragrance) = true
    override fun firstTag(item: Fragrance) = "fragrance-${item.name}"
    override fun secondTag(item: Fragrance) = "scent-blessing-${item.blessing.name}"

    @Composable
    override fun First(item: Fragrance, slot: Int, matched: Boolean, highlight: IntRange?) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 5.dp, vertical = 3.dp)) {
            val wide = maxWidth > maxHeight * 1.7f && maxWidth >= 155.dp
            val picture: @Composable (Modifier) -> Unit = { modifier ->
                Image(painterResource(item.image), null, modifier.padding(start = 10.dp))
            }
            val label: @Composable (Modifier) -> Unit = { modifier ->
                Column(modifier, horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {
                    BlessingWords(item.label, highlight, Modifier.weight(1f, fill = false).fillMaxWidth(), 2)
                    if (level == Difficulty.LITTLE) {
                        Text(checkNotNull(item.blessing.clue), color = Teal, fontFamily = Body,
                            fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
            if (wide) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    picture(Modifier.weight(.37f).fillMaxHeight())
                    label(Modifier.weight(.63f).fillMaxHeight())
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    picture(Modifier.weight(.57f).fillMaxWidth())
                    label(Modifier.weight(.43f).fillMaxWidth())
                }
            }
        }
    }

    @Composable
    override fun Second(item: Fragrance, highlight: IntRange?) {
        BlessingWords(item.blessing.words, highlight, Modifier.fillMaxSize().padding(start = 19.dp, end = 5.dp), 3)
    }
}
