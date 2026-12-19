package com.doradsoft.ulpan.counting

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.doradsoft.ulpan.addition.numberReading
import com.doradsoft.ulpan.matching.*
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.readAlong

internal enum class CountItem(val amount: Int, val clue: Reading) {
    TABLETS(2, Reading("לו|חות ה|ב|רית", "lu|χˈot ha|be|ʁˈit")),
    CORNERS(4, Reading("כנ|פות ה|ט|לית", "kan|fˈot ha|ta|lˈit")),
    SIDE_BRANCHES(6, Reading("ק|נים ב|צי|די ה|מ|נו|רה", "ka|nˈim be|tsi|dˈej ha|me|no|ʁˈa")),
    THREADS(8, Reading("קצות ה|חו|טים ב|צי|צית א|חת", "ktsˈot ha|χu|tˈim be|tsi|tsˈit ʔa|χˈat")),
    SHAMASH(1, Reading("ש|מש ב|ח|נו|כי|יה", "ʃa|mˈaʃ ba|χa|nu|ki|jˈa")),
    BOOKS(5, Reading("חומ|שי תו|רה", "χum|ʃˈej to|ʁˈa")),
    LAMPS(7, Reading("נ|רות ה|מ|נו|רה", "ne|ʁˈot ha|me|no|ʁˈa")),
    HANUKKAH(8, Reading("נ|רות ח|נו|כה בלי ש|מש", "ne|ʁˈot χa|nu|kˈa bli ʃa|mˈaʃ")),
    STONES(12, Reading("אב|ני ה|חו|שן", "ʔav|nˈej ha|χˈo|ʃen")),
    CUPS(4, Reading("כו|סות ב|ליל ה|ס|דר", "ko|sˈot be|lˈel ha|sˈe|deʁ")),
    HADAS(3, Reading("ע|נ|פי ה|דס ב|לו|לב", "ʔa|na|fˈej ha|dˈas ba|lu|lˈav")),
    WILLOWS(2, Reading("ע|נ|פי ע|ר|בה ב|לו|לב", "ʔa|na|fˈej ʔa|ʁa|vˈa ba|lu|lˈav"));

    val spokenNumber = numberReading(amount)
}

// Each page is bijective. In particular the two eights can never compete for the same card.
internal fun countingBoards(level: Difficulty): List<List<CountItem>> {
    val groups = CountItem.entries.chunked(4)
    return when (level) {
        Difficulty.BABY -> groups.take(2).flatMap { it.chunked(2) }
        Difficulty.LITTLE -> groups.take(2).map { it.drop(1) }
        Difficulty.BIG -> groups.take(2)
        Difficulty.TEEN -> groups
    }
}

internal val countingPrompts = MatchingPrompts(
    instruction = Reading("ח|ב|רו כל א|יור ל|מס|פר ה|מת|אים",
        "χa|be|ʁˈu kol ʔi|jˈuʁ la|mis|pˈaʁ ha|mat|ʔˈim"),
    chooseSecond = Reading("כ|מה יש?", "kˈa|ma jˈeʃ"),
    chooseFirst = Reading("ב|ח|רו את ה|א|יור ה|מת|אים", "ba|χa|ʁˈu et ha|ʔi|jˈuʁ ha|mat|ʔˈim"),
    solved = "יפה מאוד! מצאתם את כל המספרים בלוח",
    complete = "יישר כוח! סיימתם את כל הלוחות",
    next = "ללוח הבא",
    sources = listOf("ספרו את הפרטים המסומנים בצבע זהב", "שימו לב להבדל בין השמש לנרות החג",
        "ארבע כוסות בליל הסדר · משנה פסחים י׳, א׳"),
)

@Composable
internal fun NumbersScreen(onHome: () -> Unit, difficulty: Difficulty) {
    val game = remember(difficulty) { NumbersGame(difficulty) }
    MatchingScreen(game, Game.NUMBERS, onHome, countingPrompts,
        firstReading = { it.clue },
        pagePrompts = { game.prompts[it] }) { it.spokenNumber }
}

internal class NumbersGame(level: Difficulty) : LineMatchingGame<CountItem>(countingBoards(level)) {
    val prompts = countingBoards(level).map { page ->
        with(countingPrompts) {
            val tip = when {
                CountItem.CUPS in page -> sources[2]
                CountItem.HANUKKAH in page || CountItem.SHAMASH in page -> sources[1]
                else -> sources[0]
            }
            MatchingPrompts(instruction, chooseSecond, chooseFirst, solved, complete, next, listOf(tip))
        }
    }
    override fun firstTag(item: CountItem) = "count-${item.name}"
    override fun secondTag(item: CountItem) = "number-${item.amount}"

    @Composable
    override fun First(item: CountItem, slot: Int, matched: Boolean, highlight: IntRange?) {
        Column(Modifier.fillMaxSize().padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            CountingPicture(item, Modifier.weight(1f).fillMaxWidth().padding(start = 12.dp))
            BasicText(readAlong(item.clue.text, highlight), Modifier.fillMaxWidth().fillMaxHeight(.32f), maxLines = 2,
                autoSize = TextAutoSize.StepBased(9.sp, 21.sp, .5.sp),
                style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink, textAlign = TextAlign.Center))
        }
    }

    @Composable
    override fun Second(item: CountItem, highlight: IntRange?) {
        BasicText(item.amount.toString(), Modifier.padding(horizontal = 12.dp)
            .semantics { contentDescription = item.spokenNumber.text }, maxLines = 1,
            autoSize = TextAutoSize.StepBased(18.sp, if (highlight != null) 64.sp else 52.sp),
            style = TextStyle(color = Teal, fontFamily = Body, fontWeight = FontWeight.ExtraBold))
    }
}
