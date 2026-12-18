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

internal fun scalesRounds(difficulty: Difficulty, random: Random): List<Challenge> {
    val deck = fractionsFor(difficulty)
    val pairs = buildList {
        for (a in deck) for (b in deck) {
            val delta = difference(a, b)
            // At the highest level, use different denominators and a gap of at most one sixth.
            if (delta <= 0) continue
            if (difficulty == Difficulty.TEEN &&
                (a.denominator == b.denominator || 6 * delta > a.denominator * b.denominator)) continue
            add(a to b)
        }
    }
    // Start from four distinct unordered pairs. Put the larger value on each side twice.
    val comparisons = pairs.shuffled(random).take(4).mapIndexed { index, (larger, smaller) ->
        if (index < 2) ScalesRound(larger, smaller) else ScalesRound(smaller, larger)
    }
    val expanded = when (difficulty) {
        Difficulty.LITTLE -> Fraction(2, 4, "שני ר|ב|עים", "ʃnˈej ʁe|va|ʔˈim")
        Difficulty.BIG -> listOf(
            Fraction(2, 6, "שתי שי|שי|ות", "ʃtˈej ʃi|ʃi|jˈot"),
            Fraction(3, 6, "ש|לוש שי|שי|ות", "ʃa|lˈoʃ, ʃi|ʃi|jˈot"),
            Fraction(4, 6, "אר|בע שי|שי|ות", "ʔˈaʁ|ba ʃi|ʃi|jˈot"),
        ).random(random)
        Difficulty.TEEN -> listOf(
            Fraction(6, 8, "שש שמי|ני|ות", "ʃˈeʃ, ʃmi|ni|jˈot"),
            Fraction(4, 10, "אר|בע ע|שי|רי|ות", "ʔˈaʁ|ba, ʔa|si|ʁi|jˈot"),
            Fraction(6, 10, "שש ע|שי|רי|ות", "ʃˈeʃ ʔa|si|ʁi|jˈot"),
        ).random(random)
        Difficulty.BABY -> error("Scales starts at LITTLE")
    }
    val reduced = (deck + fractionsFor(Difficulty.LITTLE) + fractionsFor(Difficulty.BIG))
        .first { difference(expanded, it) == 0 }
    val equal = if (random.nextBoolean()) ScalesRound(expanded, reduced) else ScalesRound(reduced, expanded)
    return (comparisons + equal).shuffled(random)
}
