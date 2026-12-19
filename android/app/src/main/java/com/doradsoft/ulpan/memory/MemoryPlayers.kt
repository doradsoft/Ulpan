package com.doradsoft.ulpan.memory

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.multiplayer.Turns

private val colors = listOf(Teal, Color(0xFF38589E), Color(0xFFA14117), Color(0xFF883C77))

@Composable
private fun Label(text: String, modifier: Modifier, color: Color) {
    BasicText(text, modifier, maxLines = 1, autoSize = TextAutoSize.StepBased(10.sp, 18.sp),
        style = TextStyle(color = color, fontWeight = FontWeight.Bold,
            fontFamily = Body, textAlign = TextAlign.Center))
}

@Composable
internal fun Scoreboard(turns: Turns, solved: Boolean) {
    Row(Modifier.widthIn(max = (turns.players.size * 145).dp).fillMaxWidth().height(52.dp).padding(bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        turns.players.forEachIndexed { index, player ->
            val active = if (solved) player in turns.leaders else player.id == turns.turn.playerId
            val color = colors[index]
            val shape = RoundedCornerShape(14.dp)
            Row(Modifier.weight(1f).fillMaxHeight()
                .background(if (active) color else Color.White, shape)
                .border(1.dp, color, shape)
                .testTag("memory-player-${player.id}").semantics(mergeDescendants = true) {
                    selected = active
                    stateDescription = if (player.score == 1) "נקודה אחת" else "${player.score} נקודות"
                }.padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Label("שחקן ${player.id}", Modifier.weight(1f), if (active) Color.White else color)
                Box(Modifier.size(25.dp).background(if (active) Paper else color, CircleShape),
                    contentAlignment = Alignment.Center) {
                    Label(player.score.toString(), Modifier.padding(2.dp), if (active) color else Color.White)
                }
            }
        }
    }
}

@Composable
internal fun MemoryProgress(
    match: MemoryMatch, pairs: Int, solved: Boolean, last: Boolean, select: ((Int) -> Unit)?,
) {
    val turns = match.turns
    val count = turns.players.size
    val status = when {
        count == 1 -> "מהלכים  ${match.cards.moves}"
        !solved -> "תור שחקן ${turns.turn.playerId}"
        turns.leaders.size > 1 -> if (last) "תיקו!" else "שוויון בנקודות"
        last -> "שחקן ${turns.leaders.single().id} ניצח!"
        else -> "שחקן ${turns.leaders.single().id} מוביל"
    }
    Row(Modifier.widthIn(max = 500.dp).fillMaxWidth().height(56.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (select != null) PlayerButton(count, Modifier.weight(1.15f), select)
        Row(Modifier.weight(2f).testTag("memory-progress")
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Label("זוגות  ${match.cards.matched.size / 2} מתוך $pairs", Modifier.weight(1f), Teal)
            Label(status, Modifier.weight(1f), Ink)
        }
    }
}

private fun playerLabel(count: Int) = if (count == 1) "שחקן יחיד" else "$count שחקנים"

@Composable
private fun PlayerButton(count: Int, modifier: Modifier, select: (Int) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false }, containerColor = Paper,
            title = { Text("כמה שחקנים?", fontFamily = Heading, color = Ink, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("משחקים בתורות על אותו מסך. כל זוג מזכה בנקודה ובתור נוסף. הנקודות מצטברות לאורך שלושת הלוחות.",
                        color = Ink, fontFamily = Body, fontSize = 17.sp)
                    Row(Modifier.fillMaxWidth().selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (number in 1..4) {
                            val active = number == count
                            Box(Modifier.weight(1f).height(54.dp).testTag("memory-players-$number")
                                .clip(CircleShape).background(if (active) Teal else Color.White)
                                .border(1.dp, Teal, CircleShape)
                                .selectable(active, role = Role.RadioButton) { open = false; select(number) }
                                .semantics { contentDescription = playerLabel(number) },
                                contentAlignment = Alignment.Center) {
                                Text("$number", fontFamily = Body, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else Teal)
                            }
                        }
                    }
                    Text("שינוי מספר השחקנים יתחיל משחק חדש", color = Teal, fontFamily = Body, fontSize = 16.sp)
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text("סגירה", fontFamily = Body, color = Teal) } },
        )
    }
    Row(modifier.height(48.dp).testTag("memory-players").clip(CircleShape)
        .background(Color(0xFFFFE9B5)).clickable(role = Role.Button, onClickLabel = "בחירת מספר שחקנים") {
            open = true
        }.padding(horizontal = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(24.dp)) {
            val u = size.width / 24f
            for ((x, color) in listOf(17f to Color(0xFF966017), 7f to Teal)) {
                drawCircle(color, 4f * u, Offset(x * u, 7f * u))
                drawArc(color, 180f, 180f, true, Offset((x - 7f) * u, 13f * u), Size(14f * u, 16f * u))
            }
        }
        Label(playerLabel(count), Modifier.weight(1f), Ink)
    }
}
