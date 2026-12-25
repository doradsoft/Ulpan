package com.doradsoft.ulpan.river

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

internal enum class Kind(val reading: Reading, val picture: String) {
    FARMER(Reading("אי|כר", "ʔi|kˈaʁ"), "farmer"),
    SHEPHERD(Reading("רו|עה", "ʁo|ʔˈe"), "farmer"),
    WOLF(Reading("ז|אב", "ze|ʔˈev"), "wolf"),
    SHEEP(Reading("כב|שה", "kiv|sˈa"), "sheep"),
    GOAT(Reading("עז", "ʔˈez"), "goat"),
    CABBAGE(Reading("כרוב", "kʁˈuv"), "cabbage"),
    FOX(Reading("שו|על", "ʃu|ʔˈal"), "face_fox"),
    HEN(Reading("תר|נ|גו|לת", "taʁ|ne|ɡˈo|let"), "hen"),
    CORN(Reading("תי|רס", "tˈi|ʁas"), "corn"),
    RABBIT(Reading("אר|נ|בון", "ʔaʁ|na|vˈon"), "rabbit"),
    CARROT(Reading("ג|זר", "ɡˈe|zeʁ"), "carrot"),
    DOG(Reading("כ|לב", "kˈe|lev"), "dog"),
    CAT(Reading("ח|תול", "χa|tˈul"), "cat"),
    MOUSE(Reading("עכ|בר", "ʔaχ|bˈaʁ"), "mouse"),
    CHEESE(Reading("גבי|נה", "ɡvi|nˈa"), "cheese"),
    MAN(Reading("איש", "ʔˈiʃ"), "dad"),
    BOY(Reading("י|לד", "jˈe|led"), "kid_boy"),
    GIRL(Reading("יל|דה", "jal|dˈa"), "kid_girl"),
    GRANDPA(Reading("ס|בא", "sˈa|ba"), "grandpa"),
    CARTON(Reading("אר|גז", "ʔaʁ|ɡˈaz"), "carton"),
}

/** What makes a crossing hard. */
internal enum class Rule {
    /** Only the farmer rows, and some passengers eat others when the farmer is away. */
    EATEN,

    /** The boat carries only so much. */
    WEIGHT,

    /** Wolves may never outnumber the shepherds that are with them. */
    WOLVES,

    /** A bridge at night. Two may cross with the lantern, at the pace of the slower one, until it goes out. */
    LANTERN,
}

/** [value] is a weight or a time. */
internal data class Passenger(val kind: Kind, val value: Int = 0)

/** Where everyone stands. */
internal const val NEAR = 0
internal const val ISLAND = 1
internal const val FAR = 2

private const val NEVER = Int.MAX_VALUE

/** A crossing that is known to have a way over. Equal passengers stand next to each other. Keep everything here in sync with SwiftUI. */
internal class Crossing(val rule: Rule, val who: List<Passenger>, val seats: Int, limit: Int = 0, val island: Boolean = false, eats: List<Pair<Kind, Kind>> = emptyList()) {
    /** Who eats whom, as places in [who]. */
    val eats = eats.map { (eater, eaten) -> who.indexOfFirst { it.kind == eater } to who.indexOfFirst { it.kind == eaten } }
    private val places = if (island) listOf(NEAR, ISLAND, FAR) else listOf(NEAR, FAR)

    /** Every group that may cross together, as a set of bits. */
    private val crews = (1 until (1 shl who.size)).filter { it.countOneBits() <= seats && fits(it.members(), if (rule == Rule.WEIGHT) limit else NEVER) }

    /** The fewest crossings, or minutes, to bring everyone over. */
    private val left = distances()

    /** The most that the boat carries, or how many minutes the lantern shines: exactly as many as are needed. */
    val limit = if (rule == Rule.LANTERN) left(IntArray(who.size), NEAR) else limit
    val best get() = left(IntArray(who.size), NEAR)
    val solvable get() = best != NEVER

    private fun Int.members() = who.indices.filter { this shr it and 1 == 1 }

    private fun fits(crew: List<Int>, load: Int) = when (rule) {
        Rule.EATEN -> 0 in crew
        Rule.WEIGHT -> crew.any { who[it].kind != Kind.CARTON } && crew.sumOf { who[it].value } <= load
        Rule.WOLVES -> !many(crew)
        Rule.LANTERN -> true
    }

    fun mayCross(crew: Collection<Int>) = crew.isNotEmpty() && crew.size <= seats && fits(crew.toList(), if (rule == Rule.WEIGHT) limit else NEVER)
    fun cost(crew: Collection<Int>) = if (rule == Rule.LANTERN) crew.maxOf { who[it].value } else 1

    private fun many(group: List<Int>): Boolean {
        val shepherds = group.count { who[it].kind == Kind.SHEPHERD }
        return shepherds > 0 && group.size > shepherds * 2
    }

    /** Those who are in trouble while the boat is at [boat]: the one who eats, and the one who is eaten. */
    fun trouble(at: IntArray, boat: Int): Pair<Int, Int>? = when (rule) {
        Rule.EATEN -> eats.firstOrNull { (eater, eaten) -> at[eater] == at[eaten] && at[eater] != boat }
        Rule.WOLVES -> places.map { place -> who.indices.filter { at[it] == place } }.firstOrNull(::many)?.let { group -> group.last() to group.first() }
        else -> null
    }

    /** A number for the places of everyone. Equal passengers can change places. */
    private fun code(at: IntArray, boat: Int): Int {
        val sorted = at.copyOf()
        var from = 0
        for (i in 1..who.size) if (i == who.size || who[i] != who[from]) {
            sorted.sort(from, i)
            from = i
        }
        return sorted.fold(boat) { sum, place -> sum * 3 + place }
    }

    /** Every crossing can be made back, so the way is counted from the end. */
    private fun distances(): IntArray {
        var size = 3
        repeat(who.size) { size *= 3 }
        val found = IntArray(size) { NEVER }
        val queue = MutableList(1) { mutableListOf<Pair<IntArray, Int>>() }
        val end = IntArray(who.size) { FAR }
        found[code(end, FAR)] = 0
        queue[0] += end to FAR
        var cost = 0
        while (cost < queue.size) {
            var next = 0
            while (next < queue[cost].size) {
                val (at, boat) = queue[cost][next++]
                if (found[code(at, boat)] < cost) continue
                forEachCrossing(at, boat) { crew, to, after ->
                    val sum = cost + cost(crew.members())
                    val code = code(after, to)
                    if (sum < found[code]) {
                        found[code] = sum
                        while (queue.size <= sum) queue += mutableListOf<Pair<IntArray, Int>>()
                        queue[sum] += after to to
                    }
                }
            }
            cost++
        }
        return found
    }

    private inline fun forEachCrossing(at: IntArray, boat: Int, use: (Int, Int, IntArray) -> Unit) {
        var here = 0
        for (i in at.indices) if (at[i] == boat) here = here or (1 shl i)
        for (crew in crews) if (crew and here == crew) for (to in places) if (to != boat) {
            val after = IntArray(at.size) { if (crew shr it and 1 == 1) to else at[it] }
            if (trouble(after, to) == null) use(crew, to, after)
        }
    }

    fun left(at: IntArray, boat: Int) = left[code(at, boat)]

    /** The group that should cross now, and where to. */
    fun next(at: IntArray, boat: Int): Pair<List<Int>, Int>? {
        var best: Pair<List<Int>, Int>? = null
        var least = NEVER
        forEachCrossing(at, boat) { crew, to, after ->
            val rest = left(after, to)
            val sum = if (rest == NEVER) NEVER else rest + cost(crew.members())
            if (sum < least) {
                least = sum
                best = crew.members() to to
            }
        }
        return best
    }
}

private class Meal(vararg val eats: Pair<Kind, Kind>) {
    fun crossing(seats: Int, random: Random, island: Boolean = false) =
        Crossing(Rule.EATEN, listOf(Passenger(Kind.FARMER)) + eats.flatMap { listOf(it.first, it.second) }.distinct().shuffled(random).map { Passenger(it) }, seats, island = island, eats = eats.toList())
}

private val threes = listOf(
    Meal(Kind.WOLF to Kind.SHEEP, Kind.SHEEP to Kind.CABBAGE), Meal(Kind.FOX to Kind.HEN, Kind.HEN to Kind.CORN),
    Meal(Kind.CAT to Kind.MOUSE, Kind.MOUSE to Kind.CHEESE), Meal(Kind.FOX to Kind.RABBIT, Kind.RABBIT to Kind.CARROT),
)
private val fours = listOf(
    Meal(Kind.DOG to Kind.CAT, Kind.CAT to Kind.MOUSE, Kind.MOUSE to Kind.CHEESE),
    Meal(Kind.WOLF to Kind.SHEEP, Kind.WOLF to Kind.GOAT, Kind.SHEEP to Kind.CABBAGE, Kind.GOAT to Kind.CABBAGE),
    Meal(Kind.FOX to Kind.HEN, Kind.FOX to Kind.RABBIT, Kind.HEN to Kind.CORN, Kind.RABBIT to Kind.CARROT),
)

/** One who eats all the others. With a single place in the boat, only an island helps. */
private val islands = listOf(
    Meal(Kind.GOAT to Kind.CABBAGE, Kind.GOAT to Kind.CARROT, Kind.GOAT to Kind.CORN),
    Meal(Kind.MOUSE to Kind.CHEESE, Kind.MOUSE to Kind.CORN, Kind.MOUSE to Kind.CARROT),
)

internal fun riverRounds(level: Difficulty, random: Random): List<Challenge> {
    fun ten(from: Int, to: Int) = random.nextInt(from, to + 1) * 10

    /** Weights are drawn until the way is neither too short nor too long. */
    fun weights(way: IntRange, draw: () -> Crossing) = generateSequence { draw() }.first { it.best in way }
    fun family() = weights(5..5) { Crossing(Rule.WEIGHT, listOf(Passenger(Kind.MAN, ten(7, 9)), Passenger(Kind.BOY, ten(3, 5)), Passenger(Kind.GIRL, ten(3, 5))), 2, 100) }
    fun goods() = weights(7..11) {
        val boxes = List(random.nextInt(1, 3)) { Passenger(Kind.CARTON, ten(2, 6)) }.sortedBy { it.value }
        Crossing(Rule.WEIGHT, listOf(Passenger(Kind.MAN, ten(6, 9)), Passenger(Kind.BOY, ten(3, 5)), Passenger(Kind.GIRL, ten(3, 5))) + boxes, 3, listOf(90, 100, 110).random(random))
    }
    fun wolves(each: Int, seats: Int, island: Boolean = false) = Crossing(Rule.WOLVES, List(each) { Passenger(Kind.SHEPHERD) } + List(each) { Passenger(Kind.WOLF) }, seats, island = island)
    fun lantern(): Crossing {
        val slow = random.nextInt(5, 8)
        return Crossing(Rule.LANTERN, listOf(Passenger(Kind.BOY, 1), Passenger(Kind.GIRL, random.nextInt(2, 4)), Passenger(Kind.MAN, slow), Passenger(Kind.GRANDPA, slow + random.nextInt(2, 6))), 2)
    }
    return when (level) {
        Difficulty.TEEN -> listOf(wolves(3, 2), lantern(), listOf(wolves(4, 3), wolves(3, 2, true)).random(random), lantern())
        Difficulty.BIG -> listOf(fours.random(random).crossing(3, random), goods(), islands.random(random).crossing(2, random, true))
        else -> {
            val meals = threes.shuffled(random)
            listOf(meals[0].crossing(3, random), family(), meals[1].crossing(2, random))
        }
    }.map(::RiverRound)
}
