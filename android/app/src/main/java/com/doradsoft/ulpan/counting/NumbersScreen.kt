package com.doradsoft.ulpan.counting

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.matching.*
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.ReadAlongText
import com.doradsoft.ulpan.speech.readAlong
import kotlin.random.Random

internal val countingPrompts = MatchingPrompts(
    instruction = Reading("ח|ב|רו כל א|יור ל|מס|פר ה|מת|אים",
        "χa|be|ʁˈu kol ʔi|jˈuʁ la|mis|pˈaʁ ha|mat|ʔˈim"),
    chooseSecond = Reading("כ|מה יש?", "kˈa|ma jˈeʃ"),
    chooseFirst = Reading("ב|ח|רו את ה|א|יור ה|מת|אים", "ba|χa|ʁˈu et ha|ʔi|jˈuʁ ha|mat|ʔˈim"),
    solved = "יפה מאוד! מצאתם את כל המספרים בלוח",
    complete = "יישר כוח! סיימתם את כל הלוחות",
    next = "ללוח הבא",
    sources = listOf("ספרו לפי הכיתוב שמתחת לכל איור"),
)

@Composable
internal fun NumbersScreen(onHome: () -> Unit, difficulty: Difficulty, today: HebrewDay? = null) {
    DealtMatchingScreen(Game.NUMBERS, onHome, deal = { NumbersGame(difficulty, it, today) },
        pagePrompts = { game, page -> game.prompts[page] },
        firstReading = { it.clue }, reading = { it.spokenNumber },
        changed = { old, new -> old.opening != new.opening && old.selection != new.selection })
}

internal class NumbersGame private constructor(
    boards: List<List<CountItem>>, private val showDots: Boolean,
) : LineMatchingGame<CountItem>(boards) {
    constructor(level: Difficulty, random: Random, today: HebrewDay? = null) :
        this(countingBoards(level, random, today), level == Difficulty.BABY)
    override val secondCardHeight = if (showDots) .89f else super.secondCardHeight
    val opening = boards.first().toSet()
    val selection = boards.flatten().toSet()
    val prompts = boards.map { page ->
        with(countingPrompts) {
            val tip = page.map { it.source }.distinct().joinToString(" · ")
            MatchingPrompts(instruction, chooseSecond, chooseFirst, solved, complete, next, listOf(tip))
        }
    }
    override fun firstLabelled(item: CountItem) = true
    override fun firstTag(item: CountItem) = "count-${item.name}"
    override fun secondTag(item: CountItem) = "number-${item.amount}"

    @Composable
    override fun First(item: CountItem, slot: Int, matched: Boolean, highlight: IntRange?) {
        Column(Modifier.fillMaxSize().padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            CountingPicture(item, Modifier.weight(1f).fillMaxWidth().padding(start = 12.dp))
            ReadAlongText(readAlong(item.clue.text, highlight), Modifier.fillMaxWidth().fillMaxHeight(.32f), maxLines = 2,
                autoSize = TextAutoSize.StepBased(9.sp, 21.sp, .5.sp),
                style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink, textAlign = TextAlign.Center))
        }
    }

    @Composable
    override fun Second(item: CountItem, highlight: IntRange?) {
        if (showDots) {
            CountableNumber(item.amount, Teal, Modifier.padding(start = 24.dp, end = 7.dp, top = 4.dp, bottom = 4.dp)
                .semantics { contentDescription = item.spokenNumber.text }, speaking = highlight != null)
            return
        }
        BasicText(item.amount.toString(), Modifier.padding(horizontal = 12.dp)
            .semantics { contentDescription = item.spokenNumber.text }, maxLines = 1,
            autoSize = TextAutoSize.StepBased(18.sp, if (highlight != null) 64.sp else 52.sp),
            style = TextStyle(color = Teal, fontFamily = Body, fontWeight = FontWeight.ExtraBold))
    }
}
