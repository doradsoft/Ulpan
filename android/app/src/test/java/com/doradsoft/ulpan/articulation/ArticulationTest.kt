package com.doradsoft.ulpan.articulation

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.writing.letterName
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ArticulationTest {
    @Test
    fun theFivePlacesAccountForEveryHebrewLetterOnce() {
        assertEquals(listOf(
            "אהח״ע" to "גרון", "גיכ״ק" to "חיך", "דטלנ״ת" to "לשון",
            "זשרס״ץ" to "שיניים", "בומ״ף" to "פה (שפתיים)",
        ), Place.entries.map { it.mnemonic to it.label })
        assertEquals("אבגדהוזחטיכלמנסעפצקרשת".toList(), Place.entries.flatMap { it.letters.toList() }.sorted())
        assertEquals("אותיות בומ״ף יוצאות מן השפתיים", Place.LIPS.explanation)
    }

    @Test
    fun eachWrittenLetterGetsOnePlaybackSpanWithItsOrdinaryName() {
        for (place in Place.entries) {
            val round = ArticulationRound(place)
            assertEquals("מהיכן הוגים את האותיות?", round.question.text)
            val spelling = round.autoReadings.single()
            assertSame(spelling, round.readings.single())
            assertEquals(place.mnemonic, spelling.text)
            assertEquals(place.letters.length, spelling.syllables.size)
            assertEquals(place.mnemonic.indices.filter { place.mnemonic[it] != '״' },
                spelling.syllables.map { it.first })
            assertEquals(place.letters.map { letterName(it).ipa }, spelling.ipa.split(','))
        }
        assertTrue(Place.TEETH.spelling.ipa.endsWith(letterName('צ').ipa))
        assertTrue(Place.LIPS.spelling.ipa.endsWith(letterName('פ').ipa))
    }

    @Test
    fun teenDealsShuffleTheQuestionsWhileNumberedAnswersStayFixed() {
        for (level in Difficulty.entries - Difficulty.TEEN) {
            assertThrows(IllegalArgumentException::class.java) { articulationRounds(level, Random(1)) }
        }
        fun deal(seed: Int) = articulationRounds(Difficulty.TEEN, Random(seed))
        val orders = List(12) { seed -> deal(seed).map { it.target } }
        assertEquals(orders.first(), deal(0).map { it.target })
        assertTrue(orders.distinct().size > 1)
        for (order in orders) assertEquals(Place.entries, order.sortedBy { it.number })
        for (round in deal(1)) {
            assertNull(round.onNumber(-1))
            assertNull(round.onNumber(5))
            for (place in Place.entries) assertEquals(place == round.target, round.onNumber(place.number - 1))
        }
    }
}
