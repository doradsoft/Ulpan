package com.doradsoft.ulpan.afterblessing

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.plus
import kotlin.random.Random

/** What the player puts next to a plate: a blessing, or the name of a measure or of its time. Volumes are never named. */
internal enum class Card(val reading: Reading, val pictures: List<String> = emptyList()) {
    HAMAZON(Reading("בר|כת ה|מ|זון", "biʁ|kˈat ha|ma|zˈon"), listOf("bread")),
    MEEIN(Reading("מ|עין ש|לוש", "me|ʔˈejn ʃa|lˈoʃ"), listOf("cake", "wine", "grapes")),
    MICHYA(Reading("על ה|מח|יה", "ʔˈal ha|miχ|jˈa"), listOf("cake")),
    GEFEN(Reading("על ה|ג|פן", "ʔˈal ha|ɡˈe|fen"), listOf("wine")),
    ETZ(Reading("על ה|עץ", "ʔˈal ha|ʔˈets"), listOf("pomegranate")),
    NEFASHOT(Reading("בו|רא נ|פ|שות", "bo|ʁˈe ne|fa|ʃˈot"), listOf("apple", "egg")),
    NONE(Reading("לא מ|בר|כים", "lˈo me|vaʁ|χˈim")),
    OLIVE(Reading("כ|ז|ית", "ke|zˈa|jit")),
    QUARTER(Reading("ר|בי|עית", "ʁe|vi|ʔˈit")),
    OLIVE_TIME(Reading("כ|די א|כי|לת פרס", "ke|dˈej ʔa|χi|lˈat pʁˈas")),
    QUARTER_TIME(Reading("כ|די שתי|ית ר|בי|עית", "ke|dˈej ʃti|jˈat ʁe|vi|ʔˈit"));

    val measure get() = this >= OLIVE
}

private val loaf = Reading("ל|חם הוא פת", "lˈe|χem hˈu pˈat")
private val grain = Reading("זה מ|ח|מ|שת מי|ני ד|גן", "zˈe me|χa|mˈe|ʃet mi|nˈej da|ɡˈan")
private val vine = Reading("זה פ|רי ה|ג|פן", "zˈe pe|ʁˈi ha|ɡˈe|fen")
private val seven = Reading("זה מ|שב|עת ה|מי|נים", "zˈe mi|ʃiv|ʔˈat ha|mi|nˈim")
private val other = Reading("זה לא מ|שב|עת ה|מי|נים", "zˈe lˈo mi|ʃiv|ʔˈat ha|mi|nˈim")
private val exception = Reading("או|רז יו|צא דו|פן", "ʔˈo|ʁez jo|tsˈe dˈo|fen")

/** A [liquid] is drunk from a glass. */
internal enum class Food(val picture: String, val reading: Reading, val card: Card, val reason: Reading, val liquid: Long? = null) {
    BREAD("bread", Reading("ל|חם", "lˈe|χem"), Card.HAMAZON, loaf),
    PITA("pita", Reading("פי|תה", "pˈi|ta"), Card.HAMAZON, Reading("פי|תה היא פת", "pˈi|ta hˈi pˈat")),
    CAKE("cake", Reading("עו|גת חי|טה", "ʔu|ɡˈat χi|tˈa"), Card.MICHYA, grain),
    COOKIE("cookie", Reading("עו|גיי|ת חי|טה", "ʔu|ɡi|jˈat χi|tˈa"), Card.MICHYA, grain),
    PASTA("spaghetti", Reading("א|ט|רי|ות חי|טה", "ʔi|ta|ʁi|jˈot χi|tˈa"), Card.MICHYA, grain),
    JUICE("wine", Reading("מיץ ע|נ|בים", "mˈits ʔa|na|vˈim"), Card.GEFEN, vine, 0xFF7B2450),
    GRAPES("grapes", Reading("ע|נ|בים", "ʔa|na|vˈim"), Card.ETZ, seven),
    POMEGRANATE("pomegranate", Reading("רי|מון", "ʁi|mˈon"), Card.ETZ, seven),
    DATES("dates", Reading("תמ|רים", "tma|ʁˈim"), Card.ETZ, seven),
    FIGS("figs", Reading("ת|א|נים", "te|ʔe|nˈim"), Card.ETZ, seven),
    OLIVES("olive", Reading("זי|תים", "zej|tˈim"), Card.ETZ, seven),
    APPLE("apple", Reading("ת|פו|ח", "ta|pˈu|aχ"), Card.NEFASHOT, other),
    BANANA("banana", Reading("ב|נ|נה", "ba|nˈa|na"), Card.NEFASHOT, other),
    PEAR("pear", Reading("א|גס", "ʔa|ɡˈas"), Card.NEFASHOT, other),
    ORANGE("orange", Reading("ת|פוז", "ta|pˈuz"), Card.NEFASHOT, other),
    CUCUMBER("cucumber", Reading("מ|ל|פ|פון", "me|la|fe|fˈon"), Card.NEFASHOT, other),
    TOMATO("tomato", Reading("ע|גב|ניי|ה", "ʔa|ɡva|ni|jˈa"), Card.NEFASHOT, other),
    EGG("egg", Reading("בי|צה", "bej|tsˈa"), Card.NEFASHOT, other),
    RICE("rice_bowl", Reading("או|רז", "ʔˈo|ʁez"), Card.NEFASHOT, exception),
    WATER("water", Reading("מ|ים ק|רים", "mˈa|jim ka|ʁˈim"), Card.NEFASHOT, other, 0xFF8FD0EE),
    MILK("milk", Reading("ח|לב קר", "χa|lˈav kˈaʁ"), Card.NEFASHOT, other, 0xFFFFFDF6);

    val tree get() = this in setOf(APPLE, PEAR, ORANGE)
}

private val lessSolid = Reading("פ|חות מ|כ|ז|ית", "pa|χˈot mi|ke|zˈa|jit")
private val lessLiquid = Reading("פ|חות מ|ר|בי|עית", "pa|χˈot me|ʁe|vi|ʔˈit")
private val tooSlow = Reading("ע|בר יו|תר מ|די זמן", "ʔa|vˈaʁ jo|tˈeʁ mi|dˈaj zmˈan")
private val mealCovers = Reading("בר|כת ה|מ|זון פו|ט|רת ה|כול", "biʁ|kˈat ha|ma|zˈon po|tˈe|ʁet ha|kˈol")
private val treeCovers = Reading("על ה|עץ כו|לל כל פ|רי עץ", "ʔˈal ha|ʔˈets ko|lˈel kˈol pe|ʁˈi ʔˈets")
private val thisIsFood = Reading("זה מ|א|כל", "zˈe ma|ʔa|χˈal")
private val thisIsDrink = Reading("זה מש|קה", "zˈe maʃ|kˈe")
private val inMeal = Reading("סעו|דת ל|חם", "seʔu|dˈat lˈe|χem")

/**
 * Somebody's plate. [little] stops before the measure, and [slow] spreads the bites over a longer time than its measure allows.
 * In a [meal] everything is eaten together with bread. [names] asks for the names of the measures and not for the blessing.
 */
internal class Plate(val foods: List<Food>, val little: Boolean = false, val slow: Boolean = false, val meal: Boolean = false, val names: Boolean = false) {
    val drink get() = foods[0].liquid != null
    val bites get() = if (names) 0 else if (little) 1 else 3
    val label get() = if (meal) reading.text else foods.joinToString(" + ") { it.reading.text }
    val reading get() = (if (meal) listOf(inMeal) else foods.map { it.reading }).reduce(Reading::plus)

    /** All that belongs here. One blessing of the three kinds joins its parts, and "על העץ" is also for other fruits of a tree. */
    fun answer(level: Difficulty): Set<Card> {
        if (names) return if (level == Difficulty.TEEN) if (drink) setOf(Card.QUARTER, Card.QUARTER_TIME) else setOf(Card.OLIVE, Card.OLIVE_TIME)
            else setOf(if (drink) Card.QUARTER else Card.OLIVE)
        if (little || slow) return setOf(Card.NONE)
        if (meal) return setOf(Card.HAMAZON)
        val tree = foods.any { it.card == Card.ETZ }
        return foods.filterNot { tree && it.tree }.map { if (level == Difficulty.LITTLE && it.card in setOf(Card.MICHYA, Card.GEFEN, Card.ETZ)) Card.MEEIN else it.card }.toSet()
    }

    /** Why [card] does not belong here, after [placed] were already put. */
    fun reason(level: Difficulty, card: Card, placed: Set<Card>): Reading = when {
        names -> if (drink) thisIsDrink else thisIsFood
        little -> if (drink) lessLiquid else lessSolid
        slow -> tooSlow
        meal -> mealCovers
        card == Card.NEFASHOT && foods.any { it.tree } && foods.any { it.card == Card.ETZ } -> treeCovers
        else -> foods.first { level == Difficulty.LITTLE || it.card !in placed }.reason
    }
}

private val crumbs = listOf(Food.BREAD, Food.PITA, Food.CAKE, Food.APPLE, Food.CUCUMBER, Food.PEAR, Food.WATER, Food.MILK, Food.JUICE)
private val lingering = listOf(Food.APPLE, Food.CUCUMBER, Food.CAKE, Food.WATER, Food.MILK)
private fun of(card: Card) = Food.entries.filter { it.card == card }

internal fun tableRounds(level: Difficulty, random: Random): List<TableRound> {
    fun pick(vararg cards: Card): List<Food> {
        val used = mutableSetOf<Food>()
        return cards.map { card -> of(card).filter { it !in used && it != Food.RICE }.random(random).also(used::add) }
    }
    fun table(plates: List<Plate>, vararg cards: Card) = TableRound(level, plates.shuffled(random), cards.toList())
    val three = arrayOf(Card.MICHYA, Card.GEFEN, Card.ETZ)
    return when (level) {
        Difficulty.BABY, Difficulty.LITTLE -> {
            val cards = arrayOf(Card.HAMAZON, Card.MEEIN, Card.NEFASHOT)
            val meein = three.toList().shuffled(random)
            listOf(
                table(pick(Card.HAMAZON, Card.NEFASHOT).map { Plate(listOf(it)) }, *cards),
                table(pick(Card.HAMAZON, meein[0], Card.NEFASHOT).map { Plate(listOf(it)) }, *cards),
                table(pick(meein[1], meein[2], Card.NEFASHOT, listOf(Card.HAMAZON, Card.NEFASHOT).random(random)).map { Plate(listOf(it)) }, *cards),
            )
        }
        Difficulty.BIG -> {
            val all = arrayOf(Card.HAMAZON, *three, Card.NEFASHOT)
            val tree = listOf(Food.APPLE, Food.PEAR, Food.ORANGE, Food.BANANA).random(random)
            val solid = pick(Card.HAMAZON, Card.ETZ, Card.NEFASHOT).filter { it.liquid == null }.shuffled(random).take(2)
            val less = crumbs.shuffled(random)
            listOf(
                table((pick(Card.ETZ, listOf(Card.MICHYA, Card.GEFEN, Card.HAMAZON).random(random), Card.ETZ) + tree).map { Plate(listOf(it)) }, *all),
                table((solid + listOf(Food.WATER, Food.MILK, Food.JUICE).shuffled(random).take(4 - solid.size)).map { Plate(listOf(it), names = true) }, Card.OLIVE, Card.QUARTER),
                table(listOf(Plate(listOf(less[0]), little = true)) + pick(Card.GEFEN, Card.ETZ).map { Plate(listOf(it)) }, *all, Card.NONE),
                table(listOf(Plate(listOf(less.first { it.liquid == null && it != less[0] }), little = true), Plate(listOf(less.first { it.liquid != null && it != less[0] }), little = true)) +
                    pick(Card.MICHYA, Card.HAMAZON).map { Plate(listOf(it)) }, *all, Card.NONE),
            )
        }
        Difficulty.TEEN -> {
            val all = arrayOf(Card.HAMAZON, *three, Card.NEFASHOT, Card.NONE)
            val slow = lingering.shuffled(random)
            val together = listOf(
                Plate(listOf(Food.BREAD, listOf(Food.APPLE, Food.EGG, Food.CUCUMBER).random(random)), meal = true),
                Plate(listOf(Food.DATES, Food.CUCUMBER)),
                Plate(listOf(Food.CAKE, Food.JUICE)),
                Plate(listOf(Food.CAKE, Food.EGG)),
                Plate(listOf(Food.FIGS, Food.OLIVES)),
                Plate(listOf(Food.COOKIE, Food.GRAPES)),
            ).shuffled(random)
            val covered = Plate(listOf(listOf(Food.DATES, Food.FIGS, Food.GRAPES).random(random), listOf(Food.APPLE, Food.PEAR, Food.ORANGE).random(random)))
            listOf(
                table(listOf(Plate(listOf(pick(Card.ETZ)[0]), names = true), Plate(listOf(Food.WATER), names = true)), Card.OLIVE, Card.QUARTER, Card.OLIVE_TIME, Card.QUARTER_TIME),
                table(listOf(Plate(listOf(slow[0]), slow = true), Plate(listOf(slow[1])), Plate(listOf(Food.RICE))), *all),
                table(together.take(2) + covered, *all),
                table(listOf(Plate(listOf(slow[2]), slow = true), Plate(listOf(slow[3]), little = true)) + pick(Card.ETZ, Card.HAMAZON).map { Plate(listOf(it)) }, *all),
                table(together.drop(2).take(3), *all),
            )
        }
    }
}
