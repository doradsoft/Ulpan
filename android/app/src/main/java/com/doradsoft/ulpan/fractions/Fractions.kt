package com.doradsoft.ulpan.fractions

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading

internal class Fraction(val numerator: Int, val denominator: Int, val spelling: String, val pronunciation: String) {
    val reading = Reading(spelling, pronunciation)
    val key = "$numerator-$denominator"
}

// Both sides of a pair share this exact spelling and one synthesized clip.
internal fun fractionsFor(difficulty: Difficulty): List<Fraction> = when (difficulty) {
    Difficulty.BABY -> error("Fractions starts at LITTLE")
    Difficulty.LITTLE -> listOf(
        Fraction(1, 2, "ח|צי", "χˈe|tsi"),
        Fraction(1, 3, "שליש", "ʃlˈiʃ"),
        Fraction(1, 4, "ר|בע", "ʁˈe|va"),
        Fraction(3, 4, "שלו|שה ר|ב|עים", "ʃlo|ʃˈa ʁe|va|ʔˈim"),
    )
    Difficulty.BIG -> listOf(
        Fraction(2, 3, "שני שלי|שים", "ʃnˈej ʃli|ʃˈim"),
        Fraction(1, 5, "ח|מי|שית", "χa|mi|ʃˈit"),
        Fraction(2, 5, "שתי ח|מי|שי|ות", "ʃtˈej χa|mi|ʃi|jˈot"),
        Fraction(4, 5, "אר|בע ח|מי|שי|ות", "ʔˈaʁ|ba χa|mi|ʃi|jˈot"),
        Fraction(1, 6, "שי|שית", "ʃi|ʃˈit"),
        // A short pause keeps the two adjacent sh sounds distinct in the narration.
        Fraction(5, 6, "ח|מש שי|שי|ות", "χa|mˈeʃ, ʃi|ʃi|jˈot"),
    )
    Difficulty.TEEN -> listOf(
        Fraction(3, 5, "ש|לוש ח|מי|שי|ות", "ʃa|lˈoʃ χa|mi|ʃi|jˈot"),
        Fraction(3, 7, "ש|לוש שבי|עי|ות", "ʃa|lˈoʃ, ʃvi|ʔi|jˈot"),
        Fraction(5, 7, "ח|מש שבי|עי|ות", "χa|mˈeʃ, ʃvi|ʔi|jˈot"),
        Fraction(3, 8, "ש|לוש שמי|ני|ות", "ʃa|lˈoʃ, ʃmi|ni|jˈot"),
        Fraction(7, 8, "ש|בע שמי|ני|ות", "ʃˈe|va ʃmi|ni|jˈot"),
        Fraction(4, 9, "אר|בע ת|שי|עי|ות", "ʔˈaʁ|ba te|ʃi|ʔi|jˈot"),
        Fraction(8, 9, "שמו|נה ת|שי|עי|ות", "ʃmˈo|ne te|ʃi|ʔi|jˈot"),
        Fraction(7, 10, "ש|בע ע|שי|רי|ות", "ʃˈe|va ʔa|si|ʁi|jˈot"),
    )
}
