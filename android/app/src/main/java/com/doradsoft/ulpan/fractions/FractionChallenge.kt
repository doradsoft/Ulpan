package com.doradsoft.ulpan.fractions

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.*
import kotlin.random.Random

/** A single puzzle owns its interactions. The session owns progress, audio and replay. */
internal interface FractionChallenge {
    val question: Reading
    val readings: List<Reading> get() = emptyList()
    val source: String

    @Composable
    fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit)
}

@Composable
internal fun FractionRounds(
    game: Game, onHome: () -> Unit, difficulty: Difficulty,
    deal: (Difficulty, Random) -> List<FractionChallenge>,
) {
    var seed by rememberSaveable { mutableIntStateOf(Random.nextInt()) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    val rounds = remember(game, difficulty, seed) { deal(difficulty, Random(seed)) }
    key(seed, index) {
        val round = rounds[index]
        val last = index == rounds.lastIndex
        var solved by rememberSaveable { mutableStateOf(false) }
        var wrong by rememberSaveable { mutableStateOf(false) }
        val reader = rememberBoardReader(round.readings.associateWith { it }, listOf(round.question, retry))
        AutoReadQuestion(reader, round.question, key = index, ready = !solved && !wrong)

        fun advance() {
            if (last) {
                seed = Random.nextInt()
                index = 0
            } else index++
        }

        BoxWithConstraints(Modifier.fillMaxSize().gameKeys(index, onNumber = {},
            onEnter = if (solved) ::advance else null), contentAlignment = Alignment.Center) {
            // Extra-short windows can scroll without shrinking the fruit or the answer controls.
            Column(Modifier.widthIn(max = 940.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .height(maxHeight.coerceAtLeast(400.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                GameHeader(game, index + 1, rounds.size, onHome)
                Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
                    if (solved) {
                        Text(if (last) "יישר כוח! סיימתם את כל הסבבים" else "כל הכבוד!",
                            Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Teal,
                            fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp)
                    } else QuestionSign(reader, round.question, Modifier.fillMaxWidth())
                }
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    round.Play(solved, reader) { correct ->
                        if (!solved) {
                            wrong = !correct
                            solved = correct
                            reader.read(null, if (correct) null else retry, celebrate = correct && last)
                        }
                    }
                }
                Box(Modifier.widthIn(max = 420.dp).fillMaxWidth().height(64.dp),
                    contentAlignment = Alignment.Center) {
                    when {
                        solved -> Pressable(Modifier.fillMaxWidth(), Teal, Ink,
                            tag = if (last) "replay-rounds" else "next-round", onClick = ::advance) {
                            Text(if (last) "משחק נוסף" else "לסבב הבא", Modifier.fillMaxWidth().padding(12.dp),
                                color = Color.White, fontFamily = Body, fontWeight = FontWeight.Bold,
                                fontSize = 21.sp, textAlign = TextAlign.Center)
                        }
                        wrong -> RetryMessage(reader.highlightFor(retry))
                        reader.failed -> Text("ההקראה אינה זמינה", color = Teal, fontFamily = Body)
                        else -> BasicText(round.source, maxLines = 2,
                            autoSize = TextAutoSize.StepBased(11.sp, 18.sp, 0.5.sp),
                            style = TextStyle(color = Color(0xFF795124), fontFamily = Heading,
                                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center))
                    }
                }
            }
        }
    }
}
