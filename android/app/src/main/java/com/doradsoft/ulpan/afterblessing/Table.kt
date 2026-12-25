package com.doradsoft.ulpan.afterblessing

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.plus
import kotlin.random.Random

/** What the player puts in the booklet or next to a plate: a blessing, or the name of a measure or of its time. Volumes are never named. */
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
    /** Parts of one blessing, which are said together. */
    val threefold get() = this in setOf(MEEIN, MICHYA, GEFEN, ETZ)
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
private val enough = Reading("הוא א|כל שי|עור", "hˈu ʔa|χˈal ʃi|ʔˈuʁ")
private val mealCovers = Reading("בר|כת ה|מ|זון פו|ט|רת ה|כול", "biʁ|kˈat ha|ma|zˈon po|tˈe|ʁet ha|kˈol")
private val treeCovers = Reading("על ה|עץ כו|לל כל פ|רי עץ", "ʔˈal ha|ʔˈets ko|lˈel kˈol pe|ʁˈi ʔˈets")
private val vineCovers = Reading("על ה|ג|פן פו|טר מש|קים", "ʔˈal ha|ɡˈe|fen po|tˈeʁ maʃ|kˈim")
private val thisIsFood = Reading("זה מ|א|כל", "zˈe ma|ʔa|χˈal")
private val thisIsDrink = Reading("זה מש|קה", "zˈe maʃ|kˈe")

/** A part of a meal. [little] stops before the measure, and [slow] spreads the bites over a longer time than its measure allows. */
internal data class Part(val food: Food, val little: Boolean = false, val slow: Boolean = false) {
    val drink get() = food.liquid != null
    val bites get() = if (little) 1 else 3
    val counts get() = !little && !slow
    val lacking get() = if (slow) tooSlow else if (drink) lessLiquid else lessSolid
}

private fun Card.at(level: Difficulty) = if (level == Difficulty.LITTLE && threefold) Card.MEEIN else this

/** All that is said after the whole meal. Whatever is not less than its measure gets one blessing together with all that is like it. */
internal fun blessings(level: Difficulty, meal: List<Part>): Set<Card> {
    val cards = meal.filter { it.counts }.map { it.food }
    if (cards.isEmpty()) return setOf(Card.NONE)
    if (cards.any { it.card == Card.HAMAZON }) return setOf(Card.HAMAZON)
    val tree = cards.any { it.card == Card.ETZ }
    val vine = cards.any { it.card == Card.GEFEN }
    return cards.filterNot { tree && it.tree || vine && it.liquid != null && it.card == Card.NEFASHOT }.map { it.card.at(level) }.toSet()
}

/** Why [card] is not said after the [meal], when [placed] were already chosen. */
internal fun reason(level: Difficulty, meal: List<Part>, card: Card, placed: Set<Card>): Reading {
    val right = blessings(level, meal)
    if (card == Card.NONE) return enough
    if (Card.HAMAZON in right) return mealCovers
    meal.firstOrNull { !it.counts && it.food.card.at(level) == card }?.let { return it.lacking }
    if (Card.NONE in right) return meal[0].lacking
    if (card == Card.NEFASHOT) {
        if (meal.any { it.food.tree }) return treeCovers
        if (meal.any { it.drink && it.food.card == card }) return vineCovers
    }
    val food = meal.filter { it.counts }.map { it.food }.first { val own = it.card.at(level); own in right && own !in placed }
    return if (meal.size == 1) food.reason else food.reading + food.reason
}

/** The name of the measure of [food], and in [TEEN][Difficulty.TEEN] also of its time. */
internal fun measures(level: Difficulty, food: Food): Set<Card> =
    listOfNotNull(if (food.liquid != null) Card.QUARTER else Card.OLIVE, (if (food.liquid != null) Card.QUARTER_TIME else Card.OLIVE_TIME).takeIf { level == Difficulty.TEEN }).toSet()

internal fun measureReason(food: Food) = if (food.liquid != null) thisIsDrink else thisIsFood

/** Eaten with bread, as a part of its meal. */
private val sides get() = listOf(Food.EGG, Food.CUCUMBER, Food.TOMATO, Food.WATER)
private fun of(card: Card) = Food.entries.filter { it.card == card && it != Food.RICE }

/** Meals on whose blessings the sources agree. Cake with a fruit or a vegetable, and dates with a vegetable, are left out on purpose. */
internal fun tableRounds(level: Difficulty, random: Random): List<Challenge> {
    fun one(card: Card) = of(card).random(random)
    fun many(card: Card, count: Int) = of(card).shuffled(random).take(count)
    fun meal(vararg foods: Food) = foods.map { Part(it) }
    fun table(parts: List<Part>, vararg cards: Card) = TableRound(level, parts.shuffled(random), cards.toList())
    val three = arrayOf(Card.MICHYA, Card.GEFEN, Card.ETZ)
    return when (level) {
        Difficulty.BABY, Difficulty.LITTLE -> {
            val cards = arrayOf(Card.HAMAZON, Card.MEEIN, Card.NEFASHOT)
            val kinds = three.toList().shuffled(random)
            listOf(
                table(meal(one(Card.HAMAZON), sides.random(random)), *cards),
                table(many(Card.NEFASHOT, 2).map { Part(it) }, *cards),
                table(meal(one(kinds[0]), one(kinds[1])), *cards),
                table(meal(one(kinds[2])), *cards),
            ).shuffled(random)
        }
        Difficulty.BIG -> {
            val all = arrayOf(Card.HAMAZON, *three, Card.NEFASHOT)
            val solid = listOf(one(Card.HAMAZON), one(Card.ETZ), one(Card.MICHYA)).shuffled(random).take(2)
            val kinds = three.toList().shuffled(random)
            val less = listOf(Food.WATER, Food.CUCUMBER).random(random)
            listOf(
                table(meal(one(kinds[0]), one(kinds[1])), *all),
                table(meal(one(Card.ETZ), listOf(Food.APPLE, Food.PEAR, Food.ORANGE).random(random)), *all),
                MeasureRound(level, (solid + listOf(Food.WATER, Food.MILK, Food.JUICE).shuffled(random).take(2)).shuffled(random), listOf(Card.OLIVE, Card.QUARTER)),
                table(listOf(Part(one(Card.MICHYA)), Part(less, little = true)), *all, Card.NONE),
                if (random.nextBoolean()) table(listOf(Part(Food.CUCUMBER, little = true), Part(Food.WATER, little = true)), *all, Card.NONE)
                else table(meal(one(Card.HAMAZON), Food.JUICE, sides.random(random)), *all, Card.NONE),
                table(meal(one(kinds[2]), Food.EGG), *all),
            )
        }
        Difficulty.TEEN -> {
            val all = arrayOf(Card.HAMAZON, *three, Card.NEFASHOT, Card.NONE)
            val tree = listOf(Food.APPLE, Food.PEAR, Food.ORANGE).random(random)
            val slow = listOf(Food.APPLE, Food.CUCUMBER, Food.WATER, Food.MILK).shuffled(random)
            listOf(
                MeasureRound(level, listOf(one(Card.ETZ), Food.WATER).shuffled(random), listOf(Card.OLIVE, Card.QUARTER, Card.OLIVE_TIME, Card.QUARTER_TIME)),
                table(meal(Food.RICE, listOf(Food.CUCUMBER, Food.EGG, Food.TOMATO).random(random)), *all),
                // The juice is first, because it does not surely cover what was drunk before it.
                TableRound(level, meal(Food.JUICE, listOf(Food.WATER, Food.MILK).random(random), Food.EGG), all.toList()),
                if (random.nextBoolean()) table(listOf(Part(slow[0], slow = true)), *all) else table(listOf(Part(one(Card.MICHYA)), Part(listOf(Food.WATER, Food.MILK, Food.CUCUMBER).random(random), slow = true)), *all),
                table(meal(one(Card.MICHYA), one(Card.ETZ), tree), *all),
                if (random.nextBoolean()) table(meal(one(Card.MICHYA), Food.JUICE, one(Card.ETZ), Food.EGG), *all) else table(meal(one(Card.HAMAZON), Food.JUICE, Food.EGG, Food.CUCUMBER), *all),
            )
        }
    }
}
