package com.doradsoft.ulpan

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.prayer.SiddurButton
import com.doradsoft.ulpan.speech.*
import kotlin.random.Random
import kotlinx.coroutines.delay

/** A single puzzle owns its interactions. The session owns progress, audio and replay. */
internal interface Challenge {
    val question: Reading
    val readings: List<Reading> get() = emptyList()
    val completionReading: Reading? get() = null
    /** The name of a wrong pick, spoken before "try again" so that the player hears what was picked. */
    val missReading: Reading? get() = null
    val autoReadings: List<Reading> get() = emptyList()
    val source: String
    val varietyKey: String get() = "${question.text}|$source|${readings.joinToString(",") { it.text }}"
    val caption: (@Composable () -> Unit)? get() = null
    val wideHeaderAction: (@Composable (Modifier) -> Unit)? get() = null
    val hint: TimedHint? get() = null
    val acceptsText: Boolean get() = false
    val minimumHeight: Dp get() = if (acceptsText) 318.dp else 400.dp
    fun minimumHeightFor(width: Dp): Dp = minimumHeight
    val boardWidth: Dp get() = 940.dp
    val stepsPerPhase: Int? get() = null
    /** Later rounds build on this one. After it was completed once, it can be skipped until the player leaves the game. */
    val foundation: Boolean get() = false
    val progressValue: Int get() = 0
    val onEnter: (() -> Unit)? get() = null
    fun onNumber(index: Int): Boolean? = null
    fun onNumber(index: Int, reader: BoardReader<Reading>): Boolean? = onNumber(index)
    fun onLetter(index: Int, reader: BoardReader<Reading>): Boolean? = null

    @Composable
    fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit)
}

internal fun freshChallenges(
    game: Game, difficulty: Difficulty, subjects: ((Int) -> List<String>)? = null, build: (Int) -> List<Challenge>,
): Pair<Int, List<Challenge>> {
    val deal = DealHistory.dealFresh(
        key = "${game.name}:${difficulty.name}",
        attempts = 6,
        opening = { rounds -> rounds.first().varietyKey },
        signature = { rounds -> rounds.joinToString(";") { it.varietyKey } },
        nextSeed = { if (subjects == null) Random.nextInt() else DealHistory.freshSubjectSeed(game.name, subjects) },
        build = build,
    )
    // Another level of the same game goes on with the subjects that were not played.
    if (subjects != null) DealHistory.playSubjects(game.name, subjects(deal.first))
    return deal
}

@Composable
internal fun ChallengeRounds(
    game: Game, onHome: () -> Unit, difficulty: Difficulty, deal: (Difficulty, Random) -> List<Challenge>,
) = ChallengeRounds(game, onHome, difficulty, null, deal)

@Composable
internal fun ChallengeRounds(
    game: Game, onHome: () -> Unit, difficulty: Difficulty,
    /** What the same random deal is about, for a game that draws a part of its material, such as one district. */
    subjects: ((Difficulty, Random) -> List<String>)?,
    deal: (Difficulty, Random) -> List<Challenge>,
) {
    fun build(seed: Int) = deal(difficulty, Random(seed))
    fun nextDeal() = freshChallenges(game, difficulty, subjects?.let { { seed: Int -> it(difficulty, Random(seed)) } }, ::build)
    // Don't regenerate the chosen boards, even if a forced opening needed several attempts.
    // Only the seed is saved. Reconstruction must not consume another history entry.
    val saver = Saver<Pair<Int, List<Challenge>>, Int>(
        save = { it.first },
        restore = { seed -> seed to build(seed) },
    )
    var current by rememberSaveable(game, difficulty, stateSaver = saver) { mutableStateOf(nextDeal()) }
    var index by rememberSaveable(game, difficulty) { mutableIntStateOf(0) }
    val teacher = remember(game, difficulty) { Teacher() }
    val (seed, rounds) = current
    // A quick tap on Next may arrive while the last typed letters are still playing.
    val typingReader = if (game == Game.TYPING || game == Game.ARROW_CROSSWORD) {
        val lines = remember(rounds) { rounds.flatMap { it.readings }.associateWith { it } }
        rememberBoardReader(lines, listOf(rounds.first().question, retry) + rounds.first().autoReadings)
    } else null
    key(seed, index) {
        val round = rounds[index]
        val hint = round.hint
        val caption = round.caption
        LaunchedEffect(hint, hint?.visible) {
            if (hint != null && hint.visible) {
                delay(hint.durationMillis)
                hint.dismiss()
            }
        }
        val last = index == rounds.lastIndex
        var built by LocalGameOptions.current.built
        val steps = round.stepsPerPhase
        val phaseSize = steps ?: 1
        val phase = index / phaseSize + 1
        val phaseCount = (rounds.size - 1) / phaseSize + 1
        val step = index % phaseSize + 1
        val endOfPhase = steps != null && step == phaseSize
        var solved by rememberSaveable { mutableStateOf(false) }
        // One state for the whole round, because the boards may keep an older checkAnswer.
        var mistakes by rememberSaveable { mutableIntStateOf(0) }
        var answers by remember { mutableIntStateOf(0) }
        val progress = round.progressValue
        var lastProgress by rememberSaveable { mutableIntStateOf(progress) }
        LaunchedEffect(progress) {
            if (progress != lastProgress) mistakes = 0
            lastProgress = progress
        }
        LaunchedEffect(mistakes) {
            if (mistakes > 0) {
                delay(3500)
                mistakes = 0
            }
        }
        // A question may change inside a round. The reader keeps its prepared clips when it does.
        val opening = remember { round.question }
        // What is said after an answer is prepared with the rest, so that it does not come late.
        val outcomes = remember { listOfNotNull(round.missReading, round.completionReading) }
        val reader = typingReader ?: rememberBoardReader((round.readings + outcomes).associateWith { it },
            listOf(opening, retry) + round.autoReadings)
        var studying by rememberSaveable { mutableStateOf(false) }
        if (studying) StudyUnit(game) { studying = false }
        AutoReadQuestion(reader, round.question, key = index, ready = !solved && !studying && mistakes == 0,
            followUps = round.autoReadings)

        fun checkAnswer(correct: Boolean) {
            if (solved) return
            answers++
            if (!correct) {
                mistakes++
                Analytics.visit.mistake()
            }
            solved = correct
            if (correct && round.foundation) built = true
            val applause = Applause.forCompletion(correct, last)
            val response = if (correct) round.completionReading else round.missReading
            val followUp = if (correct) null else retry
            if (typingReader != null) {
                reader.commit(listOfNotNull(response, followUp), applause)
            } else reader.read(response, followUp, applause)
        }

        val pairs = remember(reader) { Pairs(reader) { Triple(round.progressValue, answers, solved) } }
        LaunchedEffect(progress, solved) { pairs.chosen = null }
        val boardIndex = index
        fun advance() {
            if (!solved || index != boardIndex || current.first != seed) return
            if (last) {
                current = nextDeal()
                index = 0
            } else index++
        }
        fun skip() {
            if (solved || last || index != boardIndex || current.first != seed) return
            reader.stop()
            index++
        }

        // Let the system text field own focus, digits and Enter while copying a word.
        val keys = if (game == Game.TYPING || (round.acceptsText && !solved)) Modifier else Modifier.gameKeys(index,
            onNumber = { if (!solved) round.onNumber(it, reader)?.let(::checkAnswer) },
            onLetter = if (steps == null) null else { slot ->
                if (!solved) round.onLetter(slot, reader)?.let(::checkAnswer)
            },
            physicalLetters = steps != null, onEnter = if (solved) ::advance else round.onEnter)
        BoxWithConstraints(Modifier.fillMaxSize().then(keys), contentAlignment = Alignment.Center) {
            val captionHeight = if (maxHeight < 500.dp) 58.dp else 86.dp
            val headerAction = if (maxWidth >= 600.dp) round.wideHeaderAction else null
            val hasSiddur = game == Game.PRAYER_ORDER && difficulty in Difficulty.BIG..Difficulty.TEEN
            // Extra-short windows can scroll without shrinking the fruit or the answer controls.
            Column(Modifier.widthIn(max = round.boardWidth).fillMaxWidth().verticalScroll(rememberScrollState())
                .height(maxHeight.coerceAtLeast(round.minimumHeightFor(maxWidth))).padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                GameHeader(game, phase, phaseCount, onHome,
                    onStudy = { reader.stop(); studying = true },
                    onHint = hint?.let { it::toggle }, hintVisible = hint?.visible == true, hintEnabled = !solved)
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
                        val slot = 112.dp
                        val prompt = when {
                            headerAction != null -> Modifier.padding(horizontal = slot)
                            hasSiddur -> Modifier.padding(start = 80.dp)
                            else -> Modifier
                        }
                        if (solved) {
                            Text(when {
                                last -> "יישר כוח! סיימתם את כל הסבבים"
                                endOfPhase -> "כל הכבוד! סיימתם את השלב"
                                else -> "כל הכבוד!"
                            },
                                prompt.semantics { liveRegion = LiveRegionMode.Polite }, color = Teal,
                                fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp)
                        } else QuestionSign(reader, round.question, prompt.fillMaxWidth(), round.autoReadings)
                        if (hasSiddur) SiddurButton(difficulty, Modifier.align(Alignment.CenterStart)) { reader.stop() }
                        headerAction?.invoke(Modifier.align(Alignment.CenterEnd).width(slot))
                    }
                    Box(Modifier.weight(1f, fill = caption == null).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Taught(teacher, Modifier.fillMaxSize()) { Paired(pairs) { round.Play(solved, reader, ::checkAnswer) } }
                    }
                    // A completed painting keeps its caption above the next-round button.
                    if (solved && caption != null) {
                        Box(Modifier.fillMaxWidth().height(captionHeight), contentAlignment = Alignment.Center) { caption() }
                    }
                    val footer = if (!solved && caption != null) Modifier.height(captionHeight)
                        else Modifier.widthIn(max = 420.dp).height(64.dp)
                    val skippable = round.foundation && built && !solved && !last
                    Row(footer.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            when {
                                solved -> AdvanceButton(
                                    when {
                                        last -> "משחק נוסף"
                                        endOfPhase -> "לשלב הבא"
                                        else -> "לסבב הבא"
                                    }, last || game == Game.TYPING, index, if (last) "replay-rounds" else "next-round", ::advance,
                                )
                                mistakes > 0 -> RetryMessage(reader.highlightFor(retry))
                                reader.failed -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("ההקראה אינה זמינה", color = Teal, fontFamily = Body,
                                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                                    caption?.invoke()
                                }
                                caption != null -> caption()
                                else -> BasicText(if (steps == null) round.source
                                    else "סבב $step מתוך $steps · ${round.source}", maxLines = 2,
                                    autoSize = TextAutoSize.StepBased(11.sp, 18.sp, 0.5.sp),
                                    style = TextStyle(color = Color(0xFF795124), fontFamily = Heading,
                                        fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center))
                            }
                        }
                        if (skippable) SkipButton(::skip)
                    }
                }
            }
        }
    }
}
