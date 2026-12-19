package com.doradsoft.ulpan.writing

import androidx.compose.ui.geometry.Offset
import com.doradsoft.ulpan.Difficulty
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class TraceRoundTest {
    @Test
    fun aWordKeepsEachOccurrenceAndItsInkWhileSteppingForwardAndBack() {
        val word = WritingWord("שמיים", "פרשת בראשית")
        val round = TraceRound(word, Difficulty.BIG)
        assertEquals(word.source, round.source)
        assertEquals("כתבו את המילה", round.question.text)
        assertEquals(listOf(word.wholeWord, word.spelling), round.autoReadings)
        assertEquals(word.word.toList(), round.models.map { it.letter })
        val ink = round.models.flatMap { it.strokes }.mapIndexed { i, line ->
            line.map { it + Offset(i * .1f, 1f) }
        }
        val order = round.models.flatMapIndexed { i, letter -> List(letter.strokes.size) { i } }
        assertEquals(ink.size, round.strokeCount)
        for (n in ink.size downTo 0) {
            assertEquals(order.getOrElse(n) { round.models.lastIndex }, round.focus(n))
            val written = ink.take(n)
            for (i in round.models.indices) {
                assertEquals(written.filterIndexed { j, _ -> order[j] == i }, round.inkFor(i, written))
            }
        }
    }

    @Test
    fun everyHebrewLetterHasReadableGuidesAndAcceptsANaturalStroke() {
        assertEquals(('א'..'ת').toList(), traceLetters.map { it.letter }.sorted())
        for (letter in traceLetters) {
            val name = letterName(letter.letter)
            assertTrue(letter.prompt.text.endsWith(name.text))
            assertTrue(letter.prompt.ipa.endsWith(name.ipa))
            assertTrue(letter.strokes.isNotEmpty())
            for (stroke in letter.strokes) {
                val samples = sampleStroke(stroke)
                assertTrue(samples.all { it.x in 0f..100f && it.y in 5f..95f })
                assertTrue(samples.any { (it - samples.first()).getDistance() >= 13f })
                assertTrue(matchesStroke(stroke, stroke))
                val slow = samples.flatMap { listOf(it, it + Offset(.1f, .1f)) }
                assertTrue(matchesStroke(stroke, slow.map { it + Offset(3f, -4f) }))
                assertFalse(matchesStroke(stroke, stroke.reversed()))
                assertFalse(matchesStroke(stroke, stroke + stroke.reversed() + stroke))
            }
        }
    }

    @Test
    fun tapsShortcutsAndOffLineStrokesNeedAnotherAttempt() {
        val curve = traceLetters.single { it.letter == 'כ' }.strokes.single()
        assertFalse(matchesStroke(curve, emptyList()))
        assertFalse(matchesStroke(curve, listOf(curve.first())))
        assertFalse(matchesStroke(curve, listOf(curve.first(), curve.last())))
        assertFalse(matchesStroke(curve, curve.map { it + Offset(0f, 22f) }))
        val vertical = traceLetters.single { it.letter == 'ד' }.strokes.last()
        assertFalse(matchesStroke(vertical, listOf(vertical.first(), Offset(36f, 50f), vertical.last())))
    }

    @Test
    fun seededDealsReduceTheGuidesThenRemoveThemAndAddFinalForms() {
        fun deal(age: Difficulty, seed: Int) = traceRounds(age, Random(seed))
        val spacing = Difficulty.entries.map { deal(it, 5).first().dashSpacing }
        assertEquals(listOf(6f, 10f, 16f, null), spacing)
        for (age in Difficulty.entries) {
            val seen = mutableSetOf<Char>()
            repeat(80) { seed ->
                val deck = deal(age, seed).map { it.models.single().letter }
                assertEquals(deck, deal(age, seed).map { it.models.single().letter })
                assertEquals(5, deck.size)
                assertEquals(5, deck.distinct().size)
                seen.addAll(deck)
            }
            val expected = if (age <= Difficulty.LITTLE) ('א'..'ת').toSet() - "ךםןףץ".toSet() else ('א'..'ת').toSet()
            assertEquals(expected, seen)
        }
    }
}
