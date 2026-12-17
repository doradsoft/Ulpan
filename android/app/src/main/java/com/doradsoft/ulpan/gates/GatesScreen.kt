package com.doradsoft.ulpan.gates

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.matching.LineMatchingGame
import com.doradsoft.ulpan.matching.MatchState

object JerusalemGatesGame : LineMatchingGame<Gate>(Gate.entries, boardSize = 4) {
    override fun firstTag(item: Gate) = "photo-${item.name}"

    @Composable
    override fun First(item: Gate, slot: Int, matched: Boolean) {
        val photo = when (item) {
            Gate.JAFFA -> R.drawable.gate_jaffa
            Gate.DAMASCUS -> R.drawable.gate_damascus
            Gate.ZION -> R.drawable.gate_zion
            Gate.MERCY -> R.drawable.gate_mercy
            Gate.DUNG -> R.drawable.gate_dung
            Gate.LIONS -> R.drawable.gate_lions
            Gate.NEW -> R.drawable.gate_new
            Gate.FLOWERS -> R.drawable.gate_flowers
        }
        Image(
            painterResource(photo), if (matched) item.label else "תמונת שער מספר ${slot + 1}",
            Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop,
        )
    }

    @Composable
    override fun Second(item: Gate) {
        Text(item.label, Modifier.padding(top = 13.dp, start = 9.dp, end = 9.dp, bottom = 4.dp),
            textAlign = TextAlign.Center, color = Ink, fontWeight = FontWeight.Bold,
            fontFamily = Body, fontSize = 21.sp, lineHeight = 24.sp)
    }
}

@Composable
fun GatesScreen(onHome: () -> Unit) {
    val game = JerusalemGatesGame
    var state by rememberSaveable { mutableStateOf(MatchState()) }
    val scroll = rememberScrollState()
    val solved = game.solved(state)
    val final = state.page == game.pages - 1
    val advance = { state = game.advance(state) }
    LaunchedEffect(state.page) { scroll.scrollTo(0) }

    BoxWithConstraints(
        Modifier.fillMaxSize().gameKeys(
            key = state.page,
            onNumber = {
                state = if (it < game.boardSize) game.pickFirst(state, it)
                        else game.pickSecond(state, it - game.boardSize)
            },
            onEnter = if (solved) advance else null,
        ),
        contentAlignment = Alignment.Center,
    ) {
        val compact = maxHeight < 600.dp
        val gap = if (compact) 6.dp else 14.dp
        val height = (maxHeight - 154.dp - gap * 5).coerceIn(320.dp, 720.dp)
        val width = (height * 1.4f).coerceIn(480.dp, 1040.dp)
        Column(
            Modifier.widthIn(max = width).fillMaxWidth().verticalScroll(scroll)
                .padding(horizontal = 14.dp, vertical = gap),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            GameHeader(Game.GATES, game.matchedCount(state), game.total, onHome)
            val message = when {
                solved && final -> "יישר כוח! זיהיתם את כל שמונת השערים"
                solved -> "יפה מאוד! התאמתם את כל ארבעת השערים"
                state.mismatch -> "עדיין לא מתאים. נסו שוב"
                state.first != null -> "מה שם השער שבחרתם?"
                state.second != null -> "בחרו את התמונה המתאימה"
                else -> "חברו בקו כל שער לשמו"
            }
            Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = if (state.mismatch) Color(0xFF9B341A) else Teal, fontFamily = Body,
                fontSize = if (this@BoxWithConstraints.maxWidth >= 650.dp) 25.sp else 21.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            game.Board(state, Modifier.fillMaxWidth().height(height)) { state = it }
            Box(Modifier.widthIn(max = 440.dp).heightIn(min = 54.dp), contentAlignment = Alignment.Center) {
                if (solved) {
                    ActionButton(if (final) "משחק נוסף" else "לשערים הבאים", advance)
                } else {
                    Text(
                        "עֹמְדוֹת הָיוּ רַגְלֵינוּ בִּשְׁעָרַיִךְ יְרוּשָׁלָ͏ִם\nתהלים קכ״ב, ב׳",
                        color = Color(0xFF795124), fontFamily = Heading, fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
