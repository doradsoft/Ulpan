package com.doradsoft.ulpan.language

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.delay

private val rim = Color(0xFF9BBCBD)
private val mint = Color(0xFFD7F0E7)
private val blush = Color(0xFFFFE1D9)

@Composable
internal fun StoryPictures(
    board: StoryBoard, play: AdventurePlay, pack: AdventurePack, reader: BoardReader<Reading>,
    height: Dp, choose: (String) -> Unit,
) {
    val ordering = play.step > 0
    val scenes = board.story.scenes
    fun speak(id: String) = reader.preview(pack.pronunciations.getValue(scenes.getValue(id).text))
    CompositionLocalProvider(LocalLayoutDirection provides if (pack.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val cols = if (!ordering && maxWidth < 500.dp && height >= 610.dp) 2 else 3
            val available = height - when {
                ordering -> 425.dp
                cols == 2 -> 400.dp
                else -> 338.dp
            }
            val size = minOf((maxWidth - 10.dp * (cols - 1)) / cols,
                (available / if (ordering || cols == 2) 2 else 1).coerceIn(84.dp, 260.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (ordering) Row(Modifier.testTag("story-timeline"), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(scenes.size) { index ->
                        val id = play.picks.getOrNull(index)
                        val shape = RoundedCornerShape(16.dp)
                        val fill = when {
                            play.solved -> mint
                            play.wrong -> blush
                            else -> Color(0xFFE8F2F8)
                        }
                        Box(Modifier.size(size).background(fill, shape).border(2.dp, rim, shape),
                            contentAlignment = Alignment.Center) {
                            if (id == null) Text((index + 1).toString(), fontSize = 24.sp, color = Teal,
                                fontWeight = FontWeight.Bold, fontFamily = Body)
                            else Illustration(scenes.getValue(id), Modifier.fillMaxSize().padding(5.dp)
                                .testTag("story-placed-$index").clickable(role = Role.Button) { speak(id) },
                                "תמונה ${index + 1}")
                        }
                    }
                }
                if (!ordering || !play.solved) play.available(board).chunked(cols).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { id ->
                            val selected = id in play.picks
                            val used = ordering && selected
                            val fill = when {
                                !ordering && selected && play.wrong -> blush
                                !ordering && selected && play.solved -> mint
                                used -> Color(0xFFECE6D7)
                                else -> Color.White
                            }
                            val slot = play.available(board).indexOf(id)
                            Pressable(Modifier.size(size), fill, if (selected) Teal else rim, tag = "story-card-$id",
                                onClick = { if (used || play.solved) speak(id) else choose(id) },
                                onPreview = { speak(id) }) {
                                Illustration(scenes.getValue(id), Modifier.fillMaxSize().padding(6.dp)
                                    .alpha(if (used) .35f else 1f), "תמונה ${slot + 1}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun Market(
    board: ShopBoard, play: AdventurePlay, pack: AdventurePack, reader: BoardReader<Reading>,
    height: Dp, choose: (String) -> Unit,
) {
    val voice = pack.pronunciations
    val counts = play.picks.groupingBy { it }.eachCount()
    var clarification by remember(play.picks, play.wrong, play.solved) { mutableStateOf(emptyList<String>()) }
    LaunchedEffect(clarification) {
        if (clarification.isNotEmpty()) {
            delay(6000)
            clarification = emptyList()
        }
    }
    fun ask(question: String, responses: List<String>) {
        clarification = responses
        reader.readPrompt(voice.getValue(question), responses.map(voice::getValue))
    }
    if (!play.solved) {
        Row(Modifier.widthIn(max = 460.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Control("Which item?", "shop-which", true) {
                ask("Which item?", board.requests.map { it.which })
            }
            Control("How many?", "shop-how-many", true) {
                ask("How many?", board.requests.map { it.howMany })
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val sideBySide = maxWidth >= 530.dp && height < 560.dp
        if (sideBySide) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1.15f)) { Products(board, play, pack, reader, height, choose, counts) }
                Box(Modifier.weight(1f)) { Basket(pack, play, reader, height, counts, clarification) }
            }
        } else Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Products(board, play, pack, reader, height, choose, counts)
            Basket(pack, play, reader, height, counts, clarification)
        }
    }
}

@Composable
private fun Products(
    board: ShopBoard, play: AdventurePlay, pack: AdventurePack, reader: BoardReader<Reading>,
    height: Dp, choose: (String) -> Unit, counts: Map<String, Int>,
) {
    val voice = pack.pronunciations
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val size = minOf((maxWidth - 8.dp * (board.choices.size - 1)) / board.choices.size,
            (height * .2f).coerceIn(66.dp, 176.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (id in board.choices) {
                val entry = pack.words.getValue(id)
                val reading = voice.getValue(entry.text)
                val count = counts[id] ?: 0
                Pressable(Modifier.size(size), if (count > 0) mint else Color.White, rim,
                    tag = "shop-item-$id", onClick = {
                        if (play.solved || play.picks.size >= 9) reader.preview(reading) else choose(id)
                    }, onPreview = { reader.preview(reading) }) {
                    Illustration(entry, Modifier.fillMaxSize().padding(6.dp))
                }
            }
        }
    }
}

@Composable
private fun Basket(
    pack: AdventurePack, play: AdventurePlay, reader: BoardReader<Reading>, height: Dp,
    counts: Map<String, Int>, clarification: List<String>,
) {
    val voice = pack.pronunciations
    Column(Modifier.widthIn(max = 565.dp).fillMaxWidth()
        .background(if (play.wrong) blush else if (play.solved) mint else Color(0xFFFFE9C6), RoundedCornerShape(18.dp))
        .padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val reply = clarification.isNotEmpty()
        Text(if (reply) clarification.joinToString(" ") else "הסל שלי", Modifier.testTag("shop-caption"), color = Ink,
            textAlign = TextAlign.Center, fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFamily = Body,
            style = androidx.compose.ui.text.TextStyle(textDirection = if (reply) TextDirection.Ltr else TextDirection.Rtl))
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val size = minOf(maxWidth / 4 - 8.dp, (height * .11f).coerceIn(48.dp, 88.dp))
            Row(Modifier.fillMaxWidth().height(size + 9.dp).testTag("shop-basket").drawBehind {
                // Rounded slats beneath the goods leave the pictures and quantity badges unobstructed.
                val bottom = this.size.height
                for (i in 0..1) {
                    val dx = (10 + 8 * i).dp.toPx()
                    val y = bottom - (7 - 5 * i).dp.toPx()
                    drawLine(if (i == 0) Color(0xFFCB853F) else Color(0xFF995A2F),
                        Offset(dx, y), Offset(this.size.width - dx, y), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                }
            }, horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally)) {
                for ((id, count) in counts) {
                    val entry = pack.words.getValue(id)
                    Box(Modifier.size(size).testTag("shop-count-$id").clickable(role = Role.Button) {
                        reader.preview(voice.getValue(entry.text))
                    }) {
                        Illustration(entry, Modifier.fillMaxSize().padding(2.dp))
                        Text(count.toString(), Modifier.align(Alignment.TopEnd)
                            .background(Teal, CircleShape).padding(horizontal = 7.dp, vertical = 1.dp),
                            fontFamily = Body, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
