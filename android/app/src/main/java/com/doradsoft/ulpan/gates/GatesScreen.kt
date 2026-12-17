package com.doradsoft.ulpan.gates

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.matching.Endpoint
import com.doradsoft.ulpan.matching.LineMatchingGame
import com.doradsoft.ulpan.matching.MatchState
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.rememberBoardReader

internal val retry = Reading("נ|סו שוב", "na|sˈu ʃˈuv", cue = "uh_oh.pcm")

internal val Gate.photo: Int
    get() = when (this) {
        Gate.JAFFA -> R.drawable.gate_jaffa
        Gate.DAMASCUS -> R.drawable.gate_damascus
        Gate.ZION -> R.drawable.gate_zion
        Gate.MERCY -> R.drawable.gate_mercy
        Gate.DUNG -> R.drawable.gate_dung
        Gate.LIONS -> R.drawable.gate_lions
        Gate.NEW -> R.drawable.gate_new
        Gate.FLOWERS -> R.drawable.gate_flowers
    }

object JerusalemGatesGame : LineMatchingGame<Gate>(Gate.entries, boardSize = 4) {
    override fun firstTag(item: Gate) = "photo-${item.name}"
    override fun secondTag(item: Gate) = "name-${item.name}"

    @Composable
    override fun First(item: Gate, slot: Int, matched: Boolean, highlight: IntRange?) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)), contentAlignment = Alignment.BottomCenter) {
            Image(
                painterResource(item.photo), if (matched) item.label else "תמונת שער מספר ${slot + 1}",
                Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
            )
            if (highlight != null) {
                GateName(item, highlight, Modifier.fillMaxWidth().background(Paper.copy(alpha = 0.96f)).padding(4.dp))
            }
        }
    }

    @Composable
    override fun Second(item: Gate, highlight: IntRange?) {
        GateName(item, highlight, Modifier.padding(top = 14.dp, start = 6.dp, end = 6.dp, bottom = 3.dp))
    }
}

internal fun readAlong(text: String, highlight: IntRange?) =
    buildAnnotatedString {
        append(text)
        if (highlight != null && !highlight.isEmpty()) {
            addStyle(
                SpanStyle(fontSize = 1.3.em, fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF7C3306), background = Color(0xFFFFE49B)),
                highlight.first, highlight.last + 1,
            )
        }
    }

@Composable
internal fun GateName(item: Gate, highlight: IntRange?, modifier: Modifier) {
    BasicText(readAlong(item.label, highlight), modifier, maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 22.sp, stepSize = 0.5.sp),
        style = TextStyle(textAlign = TextAlign.Center, color = Ink,
            fontWeight = FontWeight.SemiBold, fontFamily = Body))
}

@Composable
internal fun RetryMessage(highlight: IntRange?) {
    Text(readAlong(retry.text, highlight),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = Color(0xFF9B341A), fontFamily = Body,
        fontSize = 23.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold,
        maxLines = 1, textAlign = TextAlign.Center)
}

@Composable
fun GatesScreen(onHome: () -> Unit) {
    val game = JerusalemGatesGame
    var state by rememberSaveable { mutableStateOf(MatchState()) }
    val scroll = rememberScrollState()
    val solved = game.solved(state)
    val final = state.page == game.pages - 1
    val advance = { state = game.advance(state) }
    val cards = remember(state.seed, state.page) {
        buildMap {
            game.first(state).forEachIndexed { i, gate -> put(Endpoint(true, i), gate.reading) }
            game.second(state).forEachIndexed { i, gate -> put(Endpoint(false, i), gate.reading) }
        }
    }
    val reader = rememberBoardReader(cards, listOf(retry))
    fun submit(next: MatchState, tapped: Endpoint?) {
        if (tapped != null && tapped !in cards) return
        val prompt = if (next.mismatch && next !== state) retry else null
        reader.read(tapped, prompt)
        state = next
    }
    LaunchedEffect(state.page) { scroll.scrollTo(0) }

    BoxWithConstraints(
        Modifier.fillMaxSize().gameKeys(
            key = state.page,
            onNumber = { submit(game.pickFirst(state, it), Endpoint(true, it)) },
            onLetter = { submit(game.pickSecond(state, it), Endpoint(false, it)) },
            onEnter = if (solved) advance else null,
        ),
        contentAlignment = Alignment.Center,
    ) {
        val compact = maxHeight < 600.dp
        val gap = if (compact) 6.dp else 14.dp
        val height = (maxHeight - 166.dp - gap * 5).coerceIn(320.dp, 720.dp)
        val width = (height * 1.4f).coerceIn(480.dp, 1040.dp)
        Column(
            Modifier.widthIn(max = width).fillMaxWidth().verticalScroll(scroll)
                .padding(horizontal = 14.dp, vertical = gap),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            GameHeader(Game.GATES, state.page + 1, game.pages, onHome)
            val message = when {
                solved && final -> "יישר כוח! זיהיתם את כל שמונת השערים"
                solved -> "יפה מאוד! התאמתם את כל ארבעת השערים"
                state.mismatch -> "חברו בקו כל שער לשמו"
                state.first != null -> "מה שם השער שבחרתם?"
                state.second != null -> "בחרו את התמונה המתאימה"
                else -> "חברו בקו כל שער לשמו"
            }
            Box(Modifier.fillMaxWidth().height(42.dp), contentAlignment = Alignment.Center) {
                BasicText(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    maxLines = 1, autoSize = TextAutoSize.StepBased(12.sp, 25.sp, 0.5.sp),
                    style = TextStyle(color = Teal, fontFamily = Body,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
            }
            game.Board(state, Modifier.fillMaxWidth().height(height), replayable = true,
                highlight = { endpoint ->
                    if (endpoint == reader.active && !reader.preparing && !reader.failed)
                        reader.highlight ?: IntRange.EMPTY else null
                },
                update = ::submit,
            )
            // Keep the board anchored while the active syllable grows below it.
            Box(Modifier.widthIn(max = 440.dp).height(64.dp), contentAlignment = Alignment.Center) {
                if (solved) {
                    ActionButton(if (final) "משחק נוסף" else "לשערים הבאים", advance)
                } else if (state.mismatch) {
                    RetryMessage(reader.highlight.takeIf { reader.active == null })
                } else if (reader.preparing || reader.failed) {
                    Text(if (reader.failed) "ההקראה אינה זמינה" else "מכינים את ההקראה…",
                        color = Teal, fontFamily = Body, fontSize = 18.sp)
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
