package com.doradsoft.ulpan.fractions

import androidx.compose.runtime.Composable
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

private val scalesQuestion = Reading("אי|זה ש|בר ג|דול יו|תר?", "ˈe|ze ʃˈe|veʁ ɡa|dˈol jo|tˈeʁ")

internal enum class ScalesChoice(val label: String, val sign: String) {
    LEFT("השמאלי", ">"), EQUAL("שווים", "="), RIGHT("הימני", "<"),
}

internal class ScalesRound(val left: Fraction, val right: Fraction) : Challenge {
    override val question = scalesQuestion
    override val readings = listOf(left.reading, right.reading)
    override val source = "מֹאזְנֵי צֶדֶק אַבְנֵי צֶדֶק\nויקרא י״ט, ל״ו · פרשת קדושים"

    val correct = when (difference(left, right).compareTo(0)) {
        0 -> ScalesChoice.EQUAL
        1 -> ScalesChoice.LEFT
        else -> ScalesChoice.RIGHT
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        ScalesBoard(this, solved, reader, answer)
    }
}

// Comparing cross-products keeps equivalent fractions exactly equal.
private fun difference(a: Fraction, b: Fraction) = a.numerator * b.denominator - b.numerator * a.denominator

// Additional written forms for the scale, shared with Swift through ios/tools/math.py.
internal val extraWeights = listOf(
    Fraction(2, 4, "שני ר|ב|עים", "ʃnˈej ʁe|va|ʔˈim"),
    Fraction(2, 6, "שתי שי|שי|ות", "ʃtˈej ʃi|ʃi|jˈot"),
    Fraction(3, 6, "ש|לוש שי|שי|ות", "ʃa|lˈoʃ, ʃi|ʃi|jˈot"),
    Fraction(4, 6, "אר|בע שי|שי|ות", "ʔˈaʁ|ba ʃi|ʃi|jˈot"),
    Fraction(1, 7, "שבי|עית", "ʃvi|ʔˈit"),
    Fraction(2, 7, "שתי שבי|עי|ות", "ʃtˈej ʃvi|ʔi|jˈot"),
    Fraction(4, 7, "אר|בע שבי|עי|ות", "ʔˈaʁ|ba ʃvi|ʔi|jˈot"),
    Fraction(6, 7, "שש שבי|עי|ות", "ʃˈeʃ, ʃvi|ʔi|jˈot"),
    Fraction(1, 8, "שמי|נית", "ʃmi|nˈit"),
    Fraction(2, 8, "שתי שמי|ני|ות", "ʃtˈej ʃmi|ni|jˈot"),
    Fraction(4, 8, "אר|בע שמי|ני|ות", "ʔˈaʁ|ba ʃmi|ni|jˈot"),
    Fraction(5, 8, "ח|מש שמי|ני|ות", "χa|mˈeʃ, ʃmi|ni|jˈot"),
    Fraction(6, 8, "שש שמי|ני|ות", "ʃˈeʃ, ʃmi|ni|jˈot"),
    Fraction(1, 9, "ת|שי|עית", "te|ʃi|ʔˈit"),
    Fraction(2, 9, "שתי ת|שי|עי|ות", "ʃtˈej te|ʃi|ʔi|jˈot"),
    Fraction(3, 9, "ש|לוש ת|שי|עי|ות", "ʃa|lˈoʃ te|ʃi|ʔi|jˈot"),
    Fraction(5, 9, "ח|מש ת|שי|עי|ות", "χa|mˈeʃ te|ʃi|ʔi|jˈot"),
    Fraction(6, 9, "שש ת|שי|עי|ות", "ʃˈeʃ te|ʃi|ʔi|jˈot"),
    Fraction(7, 9, "ש|בע ת|שי|עי|ות", "ʃˈe|va te|ʃi|ʔi|jˈot"),
    Fraction(1, 10, "ע|שי|רית", "ʔa|si|ʁˈit"),
    Fraction(2, 10, "שתי ע|שי|רי|ות", "ʃtˈej ʔa|si|ʁi|jˈot"),
    Fraction(3, 10, "ש|לוש ע|שי|רי|ות", "ʃa|lˈoʃ ʔa|si|ʁi|jˈot"),
    Fraction(4, 10, "אר|בע ע|שי|רי|ות", "ʔˈaʁ|ba ʔa|si|ʁi|jˈot"),
    Fraction(5, 10, "ח|מש ע|שי|רי|ות", "χa|mˈeʃ ʔa|si|ʁi|jˈot"),
    Fraction(6, 10, "שש ע|שי|רי|ות", "ʃˈeʃ ʔa|si|ʁi|jˈot"),
    Fraction(8, 10, "שמו|נה ע|שי|רי|ות", "ʃmˈo|ne ʔa|si|ʁi|jˈot"),
    Fraction(9, 10, "ת|שע ע|שי|רי|ות", "tˈe|ʃa ʔa|si|ʁi|jˈot"),
)

internal fun scalesRounds(difficulty: Difficulty, random: Random): List<Challenge> {
    require(difficulty != Difficulty.BABY)
    val limit = listOf(0, 4, 6, 10)[difficulty.ordinal]
    val deck = (Difficulty.entries.drop(1).flatMap(::fractionsFor) + extraWeights)
        .filter { it.denominator <= limit }
    // Every denominator divides 2520. Group by exact value before sampling representations.
    val values = deck.groupBy { it.numerator * (2520 / it.denominator) }
    val equivalentsByValue = values.values.filter { it.size > 1 }.shuffled(random)
    val equalCount = if (difficulty == Difficulty.LITTLE || equivalentsByValue.size < 2) 1
        else if (random.nextInt(3) == 0) 2 else 1
    val equalRounds = equivalentsByValue.take(equalCount).map { group ->
        val sorted = group.sortedBy { it.denominator }
        val simple = sorted.first()
        val expanded = sorted.drop(1).random(random)
        if (random.nextBoolean()) simple to expanded else expanded to simple
    }
    val used = equalRounds.flatMap { listOf(it.first, it.second) }.toMutableSet()
    val candidates = buildList {
        for (a in deck) for (b in deck) {
            val delta = difference(a, b)
            if (delta <= 0) continue
            if (difficulty == Difficulty.TEEN &&
                (a.denominator == b.denominator || 6 * delta > a.denominator * b.denominator)) continue
            add(a to b)
        }
    }.shuffled(random).distinctBy { (a, b) ->
        a.numerator * (2520 / a.denominator) to b.numerator * (2520 / b.denominator)
    }.toMutableList()
    val unequalCount = 5 - equalRounds.size
    val leftWins = when {
        difficulty == Difficulty.LITTLE -> 2
        unequalCount == 3 -> if (random.nextBoolean()) 2 else 1
        else -> listOf(1, 2, 2, 3).random(random)
    }
    val rounds = MutableList(unequalCount) { i ->
        val pair = candidates.minBy { (a, b) -> listOf(a, b).count { it in used } }
        candidates.remove(pair)
        val (a, b) = pair
        used.add(a)
        used.add(b)
        if (i < leftWins) ScalesRound(a, b) else ScalesRound(b, a)
    }
    rounds += equalRounds.map { (a, b) -> ScalesRound(a, b) }
    return rounds.shuffled(random)
}
