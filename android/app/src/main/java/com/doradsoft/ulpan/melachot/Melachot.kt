package com.doradsoft.ulpan.melachot

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

/** Something to do at home. Only what has to be [early] is done before Shabbat. Keep everything here in sync with SwiftUI. */
internal enum class Deed(val reading: Reading, val picture: String, val early: Boolean) {
    SOUP(Reading("מ|בש|לים מ|רק", "me|vaʃ|lˈim ma|ʁˈak"), "pot_fire", true),
    PAPER(Reading("גוז|רים ני|יר", "ɡoz|ʁˈim ne|jˈaʁ"), "scissors", true),
    WRITE(Reading("כות|בים", "kot|vˈim"), "pencil", true),
    FLOWER(Reading("קוט|פים פ|רח", "kot|fˈim pˈe|ʁaχ"), "flower", true),
    LIGHT(Reading("מד|לי|קים אור", "mad|li|kˈim ʔˈoʁ"), "bulb", true),
    CAR(Reading("נוס|עים ב|ר|כב", "nos|ʔˈim ba|ʁˈe|χev"), "car", true),
    SOW(Reading("זור|עים זר|עים", "zoʁ|ʔˈim zʁa|ʔˈim"), "sprout", true),
    BOOK(Reading("קור|אים ס|פר", "koʁ|ʔˈim sˈe|feʁ"), "book", false),
    KIDDUSH(Reading("עו|שים קי|דוש", "ʔo|sˈim ki|dˈuʃ"), "kiddush_cup", false),
    CHALLAH(Reading("אוכ|לים ח|לה", "ʔoχ|lˈim χa|lˈa"), "challah", false),
    WALK(Reading("מ|טיי|לים ב|גי|נה", "me|taj|lˈim ba|ɡi|nˈa"), "tree_green", false),
    TEDDY(Reading("מ|ש|ח|קים ב|דו|בי", "me|sa|χa|kˈim be|dˈu|bi"), "teddy", false),
    PRAY(Reading("מת|פ|ל|לים", "mit|pa|le|lˈim"), "siddur", false),
    REST(Reading("נ|חים", "na|χˈim"), "bed", false),
}

/** A card or a place, with an optional picture. A card with [said] shows these words when it is in its place. */
internal data class Thing(val reading: Reading, val picture: String? = null, val said: Reading? = null)

/** The words of one kind of sorting. */
internal data class Sorting(val question: Reading, val source: String, val done: Reading, val miss: Reading) {
    companion object {
        private val allInPlace = Reading("ה|כול ב|מ|קום!", "ha|kˈol ba|ma|kˈom")
        private val notThere = Reading("לא לשם", "lˈo leʃˈam")
        private val whatWhere = Reading("מה הו|לך ל|אן?", "mˈa ho|lˈeχ le|ʔˈan")
        val NAMES = Sorting(Reading("אי|זו מ|ל|אכה זו?", "ʔˈej|zo me|la|χˈa zˈo"), "משנה שבת ז׳ ב׳", Reading("כל ה|כ|בוד!", "kˈol ha|ka|vˈod"), Reading("מ|ל|אכה א|ח|רת", "me|la|χˈa ʔa|χˈe|ʁet"))
        val MOVING = Sorting(Reading("מה מו|תר ל|ה|זיז?", "mˈa mu|tˈaʁ le|ha|zˈiz"), "בשבת לא מזיזים מוקצה", allInPlace, notThere)
        val KINDS = Sorting(Reading("אי|זה מוק|צה?", "ʔˈej|ze muk|tsˈe"), "שולחן ערוך אורח חיים ש״ח", allInPlace, Reading("מוק|צה א|חר", "muk|tsˈe ʔa|χˈeʁ"))
        val VESSELS = Sorting(whatWhere, "משנה שבת ג׳ ה׳: תבלינים רק לקערה", allInPlace, notThere)
        val FAMILIES = Sorting(whatWhere, "11, 13, 9 ו־6 מלאכות. יחד ל״ט", Reading("כמו ב|מש|כן!", "kmˈo ba|miʃ|kˈan"), Reading("קבו|צה א|ח|רת", "kvu|tsˈa ʔa|χˈe|ʁet"))
    }
}

/** A deed of today and the melacha it belongs to. */
private val names = listOf(
    Thing(Deed.FLOWER.reading, "flower") to Reading("קו|צר", "ko|tsˈeʁ"),
    Thing(Deed.SOW.reading, "sprout") to Reading("זו|ר|ע", "zo|ʁˈe|ʔa"),
    Thing(Reading("מד|בי|קים ד|פים", "mad|bi|kˈim da|pˈim"), "glue_pages") to Reading("תו|פר", "to|fˈeʁ"),
    Thing(Deed.WRITE.reading, "pencil") to Reading("כו|תב", "ko|tˈev"),
    Thing(Reading("סו|ח|טים מט|לית", "so|χa|tˈim mat|lˈit"), "wet_cloth") to Reading("מ|ל|בן", "me|la|bˈen"),
    Thing(Deed.SOUP.reading, "pot_fire") to Reading("מ|ב|של", "me|va|ʃˈel"),
    Thing(Reading("ל|שים ב|צק", "la|ʃˈim ba|tsˈek"), "dough") to Reading("לש", "lˈaʃ"),
    Thing(Reading("מד|לי|קים נר", "mad|li|kˈim nˈeʁ"), "candle") to Reading("מב|עיר", "mav|ʔˈiʁ"),
)

private val movable = listOf(Thing(Reading("ס|פר", "sˈe|feʁ"), "book"), Thing(Reading("צ|ל|חת", "tsa|lˈa|χat"), "plate_dairy"), Thing(Reading("דו|בי", "dˈu|bi"), "teddy"), Thing(Reading("ח|לה", "χa|lˈa"), "challah"), Thing(Reading("כף", "kˈaf"), "spoon"))
private val stone = Thing(Reading("א|בן", "ʔˈe|ven"), "stone")
private val branch = Thing(Reading("ע|נף", "ʔa|nˈaf"), "branches")
private val coin = Thing(Reading("מט|ב|ע", "mat|bˈe|ʔa"), "coin")
private val set = listOf(stone, branch, coin, Thing(Reading("ט|ל|פון", "te|lˈe|fon"), "phone"))

/** The kinds: a thing for a forbidden use, a thing that is no vessel, and a dear thing that is kept from any other use. */
private val kinds = listOf(
    listOf(Thing(Reading("פ|טיש", "pa|tˈiʃ"), "hammer"), Thing(Reading("מס|פ|רי|ים", "mis|pa|ʁˈa|jim"), "scissors"), Thing(Reading("עי|פ|רון", "ʔi|pa|ʁˈon"), "pencil")),
    listOf(stone, branch, coin),
    listOf(Thing(Reading("ס|כין ש|חי|טה", "sa|kˈin ʃe|χi|tˈa"), "kitchen_knife"), Thing(Reading("סחו|רה י|ק|רה", "sχo|ʁˈa je|ka|ʁˈa"), "package"), Thing(Reading("מצ|ל|מה י|ק|רה", "mats|le|mˈa je|ka|ʁˈa"), "camera")),
)

/** The 39 melachot in the order of the Mishnah, in the four groups of the work. */
internal val families = listOf(
    listOf(
        Reading("זו|ר|ע", "zo|ʁˈe|ʔa"), Reading("חו|רש", "χo|ʁˈeʃ"), Reading("קו|צר", "ko|tsˈeʁ"), Reading("מ|ע|מר", "me|ʔa|mˈeʁ"), Reading("דש", "dˈaʃ"), Reading("זו|רה", "zo|ʁˈe"),
        Reading("בו|רר", "bo|ʁˈeʁ"), Reading("טו|חן", "to|χˈen"), Reading("מ|ר|קד", "me|ʁa|kˈed"), Reading("לש", "lˈaʃ"), Reading("או|פה", "ʔo|fˈe"),
    ),
    listOf(
        Reading("גו|זז", "ɡo|zˈez"), Reading("מ|ל|בן", "me|la|bˈen"), Reading("מ|נ|פץ", "me|na|pˈets"), Reading("צו|ב|ע", "tso|vˈe|ʔa"), Reading("טו|וה", "to|vˈe"), Reading("מי|סך", "me|sˈeχ"),
        Reading("עו|שה ב|תי ני|רין", "ʔo|sˈe ba|tˈej ni|ʁˈin"), Reading("או|רג", "ʔo|ʁˈeɡ"), Reading("פו|צ|ע", "po|tsˈe|ʔa"), Reading("קו|שר", "ko|ʃˈeʁ"), Reading("מ|תיר", "ma|tˈiʁ"), Reading("תו|פר", "to|fˈeʁ"), Reading("קו|ר|ע", "ko|ʁˈe|ʔa"),
    ),
    listOf(
        Reading("צד", "tsˈad"), Reading("שו|חט", "ʃo|χˈet"), Reading("מפ|שיט", "maf|ʃˈit"), Reading("מו|ל|ח", "mo|lˈe|aχ"), Reading("מ|ע|בד", "me|ʔa|bˈed"), Reading("מ|מ|חק", "me|ma|χˈek"),
        Reading("מ|ח|תך", "me|χa|tˈeχ"), Reading("כו|תב", "ko|tˈev"), Reading("מו|חק", "mo|χˈek"),
    ),
    listOf(
        Reading("בו|נה", "bo|nˈe"), Reading("סו|תר", "so|tˈeʁ"), Reading("מ|כ|בה", "me|χa|bˈe"), Reading("מב|עיר", "mav|ʔˈiʁ"), Reading("מ|כה ב|פ|טיש", "ma|kˈe be|fa|tˈiʃ"), Reading("מו|ציא", "mo|tsˈi"),
    ),
)
private val groups = listOf(
    Thing(Reading("ל|חם", "lˈe|χem"), "bread"), Thing(Reading("ב|גד", "bˈe|ɡed"), "garment_shirt"), Thing(Reading("עור ו|כתי|בה", "ʔˈoʁ u|χti|vˈa"), "scroll_rolled"), Thing(Reading("בנ|יין, אש ו|הו|צ|אה", "bin|jˈan ʔˈeʃ ve|ho|tsa|ʔˈa"), "house"),
)

internal fun named(random: Random, from: Int): SortRound {
    val some = names.drop(from).take(4)
    return SortRound(Sorting.NAMES, some.map { it.first }, some.mapIndexed { i, pair -> Thing(pair.second) to i }.shuffled(random))
}

internal fun moving(random: Random) = SortRound(Sorting.MOVING, listOf(Thing(Reading("מו|תר", "mu|tˈaʁ"), "clean_boy"), Thing(Reading("מוק|צה", "muk|tsˈe"), "sign_no_entry")), (movable.shuffled(random).take(3).map { it to 0 } + set.shuffled(random).take(3).map { it to 1 }).shuffled(random))

internal fun kinds(random: Random) = SortRound(
    Sorting.KINDS,
    listOf(Thing(Reading("מ|לאכ|תו ל|אי|סור", "me|laχ|tˈo le|ʔi|sˈuʁ"), "sign_yield"), Thing(Reading("מ|ח|מת גו|פו", "me|χa|mˈat ɡu|fˈo"), "tree_bare"), Thing(Reading("חס|רון כיס", "χes|ʁˈon kˈis"), "ring")),
    kinds.flatMapIndexed { i, things -> things.shuffled(random).take(2).map { it to i } }.shuffled(random),
)

internal fun vessels(random: Random): SortRound {
    val one = Thing(Reading("כלי רא|שון", "klˈi ʁi|ʃˈon"))
    return SortRound(
        Sorting.VESSELS,
        listOf(Thing(Reading("על ה|אש", "ʔˈal ha|ʔˈeʃ"), "pot_fire"), Thing(Reading("י|רד מ|ה|אש", "ja|ʁˈad me|ha|ʔˈeʃ"), "pot_off"), Thing(Reading("קע|רה", "kʔa|ʁˈa"), "bowl_soup")),
        listOf(one to 0, one to 1, Thing(Reading("כלי ש|ני", "klˈi ʃe|nˈi")) to 2, Thing(Reading("תב|לי|נים", "tav|li|nˈim"), "spice_mix") to 2).shuffled(random),
    )
}

/** Two melachot of every group. [dealt] are already used in this game. */
internal fun families(random: Random, dealt: Set<Reading> = emptySet()) = SortRound(Sorting.FAMILIES, groups, families.flatMapIndexed { i, group -> group.filter { it !in dealt }.shuffled(random).take(2).map { Thing(it) to i } }.shuffled(random))

internal fun melachotRounds(level: Difficulty, random: Random): List<Challenge> {
    val early = Deed.entries.filter { it.early }.shuffled(random)
    val late = Deed.entries.filter { !it.early }.shuffled(random)
    return when (level) {
        Difficulty.BABY, Difficulty.LITTLE -> listOf(EveRound((early.take(2) + late.take(2)).shuffled(random)), EveRound((early.drop(2).take(2) + late.drop(2).take(3)).shuffled(random)), EveRound((early.drop(4) + late.drop(4)).shuffled(random)))
        Difficulty.BIG -> {
            val from = random.nextInt(2) * 4
            listOf(named(random, from), BorerRound(random), moving(random), named(random, 4 - from))
        }
        Difficulty.TEEN -> {
            val before = families(random)
            listOf(before, kinds(random), vessels(random), families(random, before.cards.map { it.first.reading }.toSet()))
        }
    }
}
