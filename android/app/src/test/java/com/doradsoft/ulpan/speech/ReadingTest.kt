package com.doradsoft.ulpan.speech

import com.doradsoft.ulpan.gates.Gate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ReadingTest {
    @Test
    fun highlightsHebrewSyllablesInReadingOrderAndSkipsWordSpaces() {
        val expected = mapOf(
            Gate.JAFFA to "ש|ער י|פו",
            Gate.DAMASCUS to "ש|ער שכם",
            Gate.ZION to "ש|ער צ|יון",
            Gate.MERCY to "ש|ער ה|ר|ח|מים",
            Gate.DUNG to "ש|ער ה|אש|פות",
            Gate.LIONS to "ש|ער ה|א|ר|יות",
            Gate.NEW to "ה|ש|ער ה|ח|דש",
            Gate.FLOWERS to "ש|ער ה|פר|חים",
        )
        for ((gate, marked) in expected) {
            val reading = gate.reading
            assertEquals(marked.replace("|", ""), gate.label)
            assertEquals(marked.split('|', ' '), reading.syllables.map { reading.text.substring(it) })
        }
        val jaffa = Gate.JAFFA.reading
        assertEquals(listOf(0..0, 1..2, 4..4, 5..6), jaffa.syllables)
        assertEquals(listOf("ʃˈa", "ʔaʁ", "jˈa", "fo"), jaffa.sounds.map { jaffa.ipa.substring(it) })
    }

    @Test
    fun rejectsEmptySegmentsAndDifferentSyllableCounts() {
        for (bad in listOf("", "|אב", "אב|", "א||ב", "א  ב", " אב", "אב ")) {
            assertThrows(IllegalArgumentException::class.java) { Reading(bad, bad) }
        }
        assertThrows(IllegalArgumentException::class.java) { Reading("ש|ער", "ʃaʔaʁ") }
    }
}
