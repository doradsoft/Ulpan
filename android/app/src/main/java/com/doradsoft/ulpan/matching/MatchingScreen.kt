package com.doradsoft.ulpan.matching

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

internal class MatchingPrompts(
    val instruction: Reading,
    val chooseSecond: Reading,
    val chooseFirst: Reading,
    val solved: String,
    val complete: String,
    val next: String,
    val sources: List<String>,
) {
    fun followUp(state: MatchState): Reading? = when {
        state.mismatch -> null
        state.first != null -> chooseSecond
        state.second != null -> chooseFirst
        else -> null
    }
}

// The lesson seed controls the content, while MatchState controls positions within a board.
// Keep both through recreation and draw new content only after finishing the last board.
@Composable
internal fun <T, G : LineMatchingGame<T>> DealtMatchingScreen(
    title: Game,
    onHome: () -> Unit,
    deal: (Random) -> G,
    pagePrompts: (G, Int) -> MatchingPrompts,
    firstReading: (T) -> Reading,
    reading: (T) -> Reading,
    changed: (G, G) -> Boolean,
) {
    val historyKey = "MATCH:${title.name}"
    fun openingSignature(candidate: G): String =
        candidate.first(MatchState(seed = 0, page = 0)).map { firstReading(it).text }.sorted().joinToString(",")
    var seed by rememberSaveable {
        mutableIntStateOf(DealHistory.dealFresh(historyKey, attempts = 24, signature = ::openingSignature) {
            deal(Random(it))
        }.first)
    }
    val game = remember(seed) { deal(Random(seed)) }
    MatchingScreen(game, title, onHome, pagePrompts(game, 0), firstReading,
        pagePrompts = { pagePrompts(game, it) },
        onReplay = {
            seed = generateSequence { Random.nextInt() }.first { changed(game, deal(Random(it))) }
        }, reading = reading)
}

@Composable
internal fun <T> MatchingScreen(
    game: LineMatchingGame<T>,
    title: Game,
    onHome: () -> Unit,
    prompts: MatchingPrompts,
    firstReading: ((T) -> Reading)? = null,
    pagePrompts: ((Int) -> MatchingPrompts)? = null,
    onReplay: (() -> Unit)? = null,
    reading: (T) -> Reading,
) {
    var state by rememberSaveable {
        mutableStateOf(if (onReplay != null) MatchState() else {
            val seed = DealHistory.dealFresh("MATCH_STATE:${title.name}", attempts = 16, signature = { candidate ->
                game.first(candidate).map { (firstReading ?: reading)(it).text }.joinToString(",")
            }) { MatchState(seed = it) }.first
            MatchState(seed = seed)
        })
    }
    val activePrompts = remember(game, state.page, prompts) {
        pagePrompts?.invoke(state.page) ?: prompts
    }
    val scroll = rememberScrollState()
    val solved = game.solved(state)
    val final = state.page == game.pages - 1
    val advance = {
        if (solved && final) {
            if (onReplay != null) {
                onReplay()
                state = MatchState()
            } else {
                state = game.advance(state)
            }
        } else {
            state = game.advance(state)
        }
    }
    val cards = remember(game, state.seed, state.page) {
        buildMap {
            game.first(state).forEachIndexed { i, item -> put(Endpoint(true, i), (firstReading ?: reading)(item)) }
            game.second(state).forEachIndexed { i, item -> put(Endpoint(false, i), reading(item)) }
        }
    }
    val reader = rememberBoardReader(cards,
        listOf(activePrompts.instruction, retry, activePrompts.chooseSecond, activePrompts.chooseFirst))
    var studying by rememberSaveable { mutableStateOf(false) }
    if (studying) StudyUnit(title) { studying = false }
    AutoReadQuestion(reader, activePrompts.instruction, key = state.seed to state.page,
        ready = !studying && state.matched.isEmpty() && state.first == null && state.second == null)
    fun submit(next: MatchState, tapped: Endpoint?) {
        if (tapped != null && tapped !in cards) return
        if (next !== state && next.mismatch) Analytics.visit.mistake()
        // Let the tapped card finish speaking before asking for its partner.
        val prompt = when {
            next === state -> null
            next.mismatch -> retry
            else -> activePrompts.followUp(next)
        }
        reader.read(tapped, prompt, applause = Applause.forCompletion(!game.solved(state) && game.solved(next), final))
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
        val height = (maxHeight - 172.dp - gap * 5).coerceIn(320.dp, 720.dp)
        val width = (height * 1.4f).coerceIn(480.dp, 1040.dp)
        Column(
            Modifier.widthIn(max = width).fillMaxWidth().verticalScroll(scroll)
                .padding(horizontal = 14.dp, vertical = gap),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            GameHeader(title, state.page + 1, game.pages, onHome,
                onStudy = if (title.hasStudyUnit) ({ reader.stop(); studying = true }) else null)
            Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
                val live = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                if (solved) {
                    val message = if (final) activePrompts.complete else activePrompts.solved
                    BasicText(message, live, maxLines = 1, autoSize = TextAutoSize.StepBased(12.sp, 25.sp, 0.5.sp),
                        style = TextStyle(color = Teal, fontFamily = Body,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
                } else {
                    val question = activePrompts.followUp(state) ?: activePrompts.instruction
                    QuestionSign(reader, question, live.fillMaxWidth())
                }
            }
            game.Board(state, Modifier.fillMaxWidth().height(height), replayable = true,
                highlight = { endpoint ->
                    if (endpoint == reader.active && !reader.preparing && !reader.failed)
                        reader.highlight ?: IntRange.EMPTY else null
                },
                preview = { reader.read(it) },
                update = { next, tapped -> submit(next, tapped) },
            )
            // Keep the board anchored while the active syllable grows below it.
            Box(Modifier.widthIn(max = 440.dp).height(64.dp), contentAlignment = Alignment.Center) {
                if (solved) {
                    AdvanceButton(if (final) "משחק נוסף" else activePrompts.next, final, state.page, onClick = advance)
                } else if (state.mismatch) {
                    RetryMessage(reader.highlightFor(retry))
                } else if (reader.preparing || reader.failed) {
                    Text(if (reader.failed) "ההקראה אינה זמינה" else "מכינים את ההקראה…",
                        color = Teal, fontFamily = Body, fontSize = 18.sp)
                } else {
                    BasicText(
                        activePrompts.sources[state.page % activePrompts.sources.size],
                        maxLines = 2, autoSize = TextAutoSize.StepBased(11.sp, 18.sp, 0.5.sp),
                        style = TextStyle(color = Color(0xFF795124), fontFamily = Heading,
                            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
                    )
                }
            }
        }
    }
}
