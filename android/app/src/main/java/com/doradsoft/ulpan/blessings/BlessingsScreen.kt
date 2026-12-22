package com.doradsoft.ulpan.blessings

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.matching.*
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.ReadAlongText
import com.doradsoft.ulpan.speech.readAlong
import kotlin.random.Random

// Teach just the distinguishing words. Each food is considered on its own before eating.
internal enum class Blessing(val words: Reading, val picture: Int? = null, val description: String? = null) {
    HAMOTZI(Reading("ה|מו|ציא ל|חם מן ה|א|רץ", "ha|mo|tsˈi lˈe|χem min ha|ʔˈa|ʁets")),
    MEZONOT(Reading("בו|רא מי|ני מ|זו|נות", "bo|ʁˈe mi|nˈej me|zo|nˈot")),
    GEFEN(Reading("בו|רא פ|רי ה|ג|פן", "bo|ʁˈe pe|ʁˈi ha|ɡˈe|fen")),
    TREE(Reading("בו|רא פ|רי ה|עץ", "bo|ʁˈe pe|ʁˈi ha|ʔˈets"), R.drawable.food_tree, "עץ"),
    GROUND(Reading("בו|רא פ|רי ה|א|ד|מה", "bo|ʁˈe pe|ʁˈi ha|ʔa|da|mˈa"), R.drawable.food_soil, "אדמה"),
    SHEHAKOL(Reading("ש|ה|כל נה|יה ב|דב|רו", "ʃe|ha|kˈol nih|jˈa bi|dva|ʁˈo")),
}

internal enum class Food(
    val image: Int,
    val label: Reading,
    val blessing: Blessing,
    val dates: Set<Occasion> = emptySet(),
    val parashot: Set<Parasha> = emptySet(),
) {
    APPLE(R.drawable.color_green, Reading("ת|פו|ח", "ta|pˈu|aχ"), Blessing.TREE,
        dates = setOf(Occasion.HIGH_HOLIDAYS)),
    GRAPES(R.drawable.color_purple, Reading("ע|נ|בים", "ʔa|na|vˈim"), Blessing.TREE,
        dates = setOf(Occasion.SHAVUOT, Occasion.SUKKOT),
        parashot = setOf(Parasha.NOACH, Parasha.SHLACH, Parasha.EIKEV, Parasha.KI_TAVO)),
    POMEGRANATE(R.drawable.color_red, Reading("רי|מון", "ʁi|mˈon"), Blessing.TREE,
        dates = setOf(Occasion.HIGH_HOLIDAYS, Occasion.SHAVUOT),
        parashot = setOf(Parasha.SHLACH, Parasha.EIKEV, Parasha.KI_TAVO)),
    ORANGE(R.drawable.color_orange, Reading("ת|פוז", "ta|pˈuz"), Blessing.TREE),
    PEAR(R.drawable.fruit_pear, Reading("א|גס", "ʔa|ɡˈas"), Blessing.TREE),
    PLUM(R.drawable.fruit_plum, Reading("ש|זיף", "ʃe|zˈif"), Blessing.TREE),
    APRICOT(R.drawable.fruit_apricot, Reading("מש|מש", "miʃ|mˈeʃ"), Blessing.TREE),
    CUCUMBER(R.drawable.food_cucumber, Reading("מ|ל|פ|פון", "me|la|fe|fˈon"), Blessing.GROUND,
        parashot = setOf(Parasha.BEHAALOTCHA)),
    TOMATO(R.drawable.food_tomato, Reading("ע|גב|ניי|ה", "ʔa|ɡva|ni|jˈa"), Blessing.GROUND),
    WATERMELON(R.drawable.food_watermelon, Reading("א|ב|טי|ח", "ʔa|va|tˈi|aχ"), Blessing.GROUND,
        parashot = setOf(Parasha.BEHAALOTCHA)),
    PEPPER(R.drawable.food_pepper, Reading("פל|פל", "pil|pˈel"), Blessing.GROUND),
    STRAWBERRY(R.drawable.fruit_strawberry, Reading("תות ש|דה", "tˈut sa|dˈe"), Blessing.GROUND),
    BREAD(R.drawable.food_bread, Reading("ל|חם חי|טה", "lˈe|χem χi|tˈa"), Blessing.HAMOTZI,
        dates = setOf(Occasion.SHAVUOT), parashot = setOf(Parasha.VAYERA, Parasha.BESHALACH, Parasha.EIKEV)),
    NOODLES(R.drawable.food_noodles, Reading("א|ט|רי|ות חי|טה", "ʔi|ta|ʁi|jˈot χi|tˈa"), Blessing.MEZONOT,
        parashot = setOf(Parasha.EIKEV)),
    JUICE(R.drawable.food_juice, Reading("מיץ ע|נ|בים ט|הור", "mˈits ʔa|na|vˈim ta|hˈoʁ"), Blessing.GEFEN,
        dates = setOf(Occasion.PESACH, Occasion.ADAR, Occasion.SUKKOT),
        parashot = setOf(Parasha.NOACH, Parasha.SHLACH, Parasha.EIKEV)),
    MILK(R.drawable.food_milk, Reading("ח|לב", "χa|lˈav"), Blessing.SHEHAKOL,
        dates = setOf(Occasion.SHAVUOT), parashot = setOf(Parasha.VAYERA, Parasha.SHLACH, Parasha.EIKEV)),
    EGG(R.drawable.food_egg, Reading("בי|צה ק|שה", "bej|tsˈa ka|ʃˈa"), Blessing.SHEHAKOL,
        dates = setOf(Occasion.PESACH, Occasion.THREE_WEEKS));

    fun matches(today: HebrewDay) = dates.any { today in it } || parashot.any { it in today.parashot }
}

internal fun foodBoards(level: Difficulty, seed: Int, today: HebrewDay? = null): List<List<Food>> {
    val random = Random(seed)
    val decks = Food.entries.groupBy { it.blessing }.mapValues { (_, items) ->
        items.preferMatching(today, random, Food::matches)
    }
    val bigExtras = if (level == Difficulty.BIG) {
        val extras = listOf(Blessing.HAMOTZI, Blessing.MEZONOT, Blessing.GEFEN, Blessing.SHEHAKOL)
            .preferMatching(today, random) { blessing, day -> decks.getValue(blessing).first().matches(day) }
        val a = extras.take(2)
        val b = extras.drop(2)
        val hasMatch = today != null && a.any { decks.getValue(it).first().matches(today) }
        if (hasMatch) listOf(a) + listOf(b, a, b).shuffled(random) else listOf(a, b, a, b).shuffled(random)
    } else emptyList()
    val cursors = Blessing.entries.associateWith { 0 }.toMutableMap()
    return List(4) { page ->
        val extra = when (level) {
            Difficulty.BABY, Difficulty.LITTLE -> emptyList()
            Difficulty.BIG -> bigExtras[page]
            Difficulty.TEEN -> listOf(Blessing.HAMOTZI, Blessing.MEZONOT, Blessing.GEFEN, Blessing.SHEHAKOL)
        }
        (listOf(Blessing.TREE, Blessing.GROUND) + extra).map { blessing ->
            val choices = decks.getValue(blessing)
            val index = cursors.getValue(blessing)
            cursors[blessing] = index + 1
            choices[index % choices.size]
        }
    }
}

internal fun blessingPrompts(level: Difficulty) = MatchingPrompts(
    instruction = Reading("ח|ב|רו כל מ|א|כל ל|ב|ר|כה ש|לו",
        "χa|be|ʁˈu kol ma|ʔa|χˈal la|be|ʁa|χˈa ʃe|lˈo"),
    chooseSecond = Reading("מה מ|ב|ר|כים?", "mˈa me|va|ʁe|χˈim"),
    chooseFirst = Reading("ב|ח|רו את ה|מ|א|כל", "ba|χa|ʁˈu et ha|ma|ʔa|χˈal"),
    solved = "יפה מאוד! מצאתם את הברכות המתאימות",
    complete = "יישר כוח! סיימתם את כל לוחות הברכות",
    next = "ללוח הבא",
    sources = listOf(when (level) {
        Difficulty.BABY -> "התבוננו בציור הקטן ליד כל פרי"
        Difficulty.LITTLE -> "געו בעץ או באדמה כדי לשמוע את הברכה"
        Difficulty.BIG -> "מה מברכים לפני שאוכלים כל מאכל בפני עצמו?"
        Difficulty.TEEN -> "המג״ע א״ש · כל מאכל בפני עצמו, לפני האכילה"
    }),
)

@Composable
internal fun BlessingsScreen(onHome: () -> Unit, difficulty: Difficulty, today: HebrewDay? = null) {
    DealtMatchingScreen(Game.BLESSINGS, onHome,
        deal = { BlessingsGame(difficulty, it.nextInt(), today) },
        pagePrompts = { game, _ -> game.prompts },
        firstReading = { it.label }, reading = { it.blessing.words },
        changed = { old, next -> old.foods != next.foods })
}

internal class BlessingsGame private constructor(private val level: Difficulty, boards: List<List<Food>>) :
    LineMatchingGame<Food>(boards) {
    constructor(level: Difficulty, seed: Int, today: HebrewDay? = null) : this(level, foodBoards(level, seed, today))
    val foods = boards.flatten().toSet()
    val prompts = blessingPrompts(level)
    override val secondCardHeight = .89f
    override fun firstLabelled(item: Food) = true
    override fun secondLabelled(item: Food) = true
    override fun firstTag(item: Food) = "food-${item.name}"
    override fun secondTag(item: Food) = "blessing-${item.blessing.name}"

    @Composable
    override fun First(item: Food, slot: Int, matched: Boolean, highlight: IntRange?) {
        Column(Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Image(painterResource(item.image), item.label.text, Modifier.fillMaxSize().padding(start = 12.dp))
                if (level == Difficulty.BABY) {
                    Image(painterResource(checkNotNull(item.blessing.picture)), null,
                        Modifier.align(Alignment.BottomStart).fillMaxSize(.32f))
                }
            }
            if (level >= Difficulty.BIG) Words(item.label, highlight, Modifier.fillMaxHeight(.29f))
        }
    }

    @Composable
    override fun Second(item: Food, highlight: IntRange?) {
        val answer = item.blessing
        if (level <= Difficulty.LITTLE) {
            Image(painterResource(checkNotNull(answer.picture)), answer.description, Modifier.fillMaxSize().padding(8.dp))
        } else {
            Words(answer.words, highlight, Modifier.fillMaxWidth().padding(start = 20.dp, end = 6.dp), 2)
        }
    }

    @Composable
    private fun Words(reading: Reading, highlight: IntRange?, modifier: Modifier, lines: Int = 1) {
        Box(modifier, contentAlignment = Alignment.Center) {
            ReadAlongText(readAlong(reading.text, highlight), maxLines = lines,
                autoSize = TextAutoSize.StepBased(10.sp, 26.sp, .5.sp),
                style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink,
                    textAlign = TextAlign.Center))
        }
    }
}
