package com.doradsoft.ulpan.speech

import com.doradsoft.ulpan.addition.numberReading
import com.doradsoft.ulpan.writing.letterName

/** Resolve only the displayed label, independently of the question and its solution. */
internal class AnswerReadings(private val load: (String) -> String) {
    private fun rows(name: String) = load("$name.tsv").lineSequence()
        .filter { it.isNotBlank() }.map { it.split('\t') }

    private val labels by lazy {
        rows("answer_labels").associate { (label, spelling, ipa) -> label to Reading(spelling, ipa) }
    }
    private val choices by lazy { rows("quiz_readings").associate { (text, ipa) -> text to Reading(text, ipa) } }
    private val riders by lazy {
        rows("problem_lines").filter { it.first() in setOf("david", "uri", "yosef", "yaakov", "meir", "yoel") }
            .map { (_, spelling, ipa) -> Reading(spelling, ipa) }.associateBy { it.text }
    }

    fun resolve(text: String): Reading? {
        text.toIntOrNull()?.let { return numeral(it) }
        if (text.startsWith("דרגה ")) {
            val number = text.substringAfter(' ').toIntOrNull()?.let(::numeral) ?: return null
            return Reading("דרגה " + number.text, "daʁɡˈa " + number.ipa)
        }
        if (text.endsWith(" דק׳")) {
            val rider = riders[text.substringBefore(" · ")] ?: return null
            val minutes = text.substringAfter(" · ").removeSuffix(" דק׳").toIntOrNull() ?: return null
            val count = if (minutes == 2) Reading("שתי", "ʃtˈej") else numeral(minutes) ?: return null
            return Reading("${rider.text} ${count.text} דקות", "${rider.ipa} ${count.ipa} dakˈot")
        }
        labels[text]?.let { return it }
        // Appointment dates are displayed in Hebrew letters.
        if ('״' in text && text.all { it == '״' || it in 'א'..'ת' }) {
            val letters = text.replace('ם', 'מ').filterNot { it == '״' }.map(::letterName)
            if (letters.isNotEmpty()) return Reading(letters.joinToString(" ") { it.text }, letters.joinToString(" ") { it.ipa })
        }
        return choices[text]
    }

    private fun numeral(n: Int): Reading? = when (n) {
        0 -> Reading("א|פס", "ʔˈe|fes")
        in 1..999 -> numberReading(n)
        in -999..-1 -> numberReading(-n).let { Reading("מינוס " + it.text, "mˈinus " + it.ipa) }
        else -> null
    }
}
