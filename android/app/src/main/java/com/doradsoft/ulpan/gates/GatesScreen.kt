package com.doradsoft.ulpan.gates

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.matching.LineMatchingGame
import com.doradsoft.ulpan.matching.MatchingPrompts
import com.doradsoft.ulpan.matching.MatchingScreen
import com.doradsoft.ulpan.speech.*

internal val matchGates = Reading("ח|ב|רו ב|קו כל ש|ער ל|שמו", "χa|be|ʁˈu be|kˈav kol ʃˈa|ʔaʁ li|ʃmˈo")
internal val nameGate = Reading("מה שם ה|ש|ער ש|ב|חר|תם?", "ma ʃˈem ha|ʃˈa|ʔaʁ ʃe|be|χaʁ|tˈem")
internal val findGate = Reading("ב|ח|רו את ה|תמו|נה ה|מת|אי|מה", "ba|χa|ʁˈu et ha|tmu|nˈa ha|mat|ʔi|mˈa")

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

class JerusalemGatesGame(difficulty: Difficulty = Difficulty.BIG) : LineMatchingGame<Gate>(
    Gate.entries,
    boardSize = when (difficulty) {
        Difficulty.BABY -> 2
        Difficulty.LITTLE -> 3
        Difficulty.BIG -> 4
        Difficulty.TEEN -> error("Gates ends at BIG")
    },
) {
    override fun firstTag(item: Gate) = "photo-${item.name}"
    override fun secondTag(item: Gate) = "name-${item.name}"

    @Composable
    override fun First(item: Gate, slot: Int, matched: Boolean, highlight: IntRange?) {
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))) {
            Image(
                painterResource(item.photo), if (matched) item.label else "תמונת שער מספר ${slot + 1}",
                Modifier.fillMaxWidth().weight(1f).background(Ink).testTag("gate-picture-${item.name}"),
                contentScale = ContentScale.Fit,
            )
            if (highlight != null) {
                // Fit the entire gate above the caption and keep the card still while syllables grow.
                Box(Modifier.fillMaxWidth().height(28.dp).background(Paper),
                    contentAlignment = Alignment.Center) {
                    GateName(item, highlight, Modifier.testTag("gate-caption-${item.name}").padding(horizontal = 5.dp))
                }
            }
        }
    }

    @Composable
    override fun Second(item: Gate, highlight: IntRange?) {
        GateName(item, highlight, Modifier.padding(top = 14.dp, start = 6.dp, end = 6.dp, bottom = 3.dp))
    }
}

@Composable
internal fun GateName(item: Gate, highlight: IntRange?, modifier: Modifier) {
    BasicText(readAlong(item.label, highlight), modifier, maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 22.sp, stepSize = 0.5.sp),
        style = TextStyle(textAlign = TextAlign.Center, color = Ink,
            fontWeight = FontWeight.SemiBold, fontFamily = Body))
}

private val gatePrompts = MatchingPrompts(
    instruction = matchGates,
    chooseSecond = nameGate,
    chooseFirst = findGate,
    solved = "יפה מאוד! התאמתם את כל השערים בלוח",
    complete = "יישר כוח! זיהיתם את כל שמונת השערים",
    next = "לשערים הבאים",
    sources = listOf("עֹמְדוֹת הָיוּ רַגְלֵינוּ בִּשְׁעָרַיִךְ יְרוּשָׁלָ͏ִם\nתהלים קכ״ב, ב׳"),
)

@Composable
fun GatesScreen(onHome: () -> Unit, difficulty: Difficulty = Difficulty.BIG) {
    val game = remember(difficulty) { JerusalemGatesGame(difficulty) }
    MatchingScreen(game, Game.GATES, onHome, gatePrompts) { it.reading }
}
