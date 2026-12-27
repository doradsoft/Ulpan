package com.doradsoft.ulpan.speech

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.gates.Gate
import com.doradsoft.ulpan.colors.Paint
import com.doradsoft.ulpan.moving.ShelfItem
import com.doradsoft.ulpan.moving.ShelfKind
import com.doradsoft.ulpan.niqqud.Mark
import com.doradsoft.ulpan.refuge.RefugeCity
import com.doradsoft.ulpan.temple.CourtGate
import com.doradsoft.ulpan.writing.wordReading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class ReadingTest {
    @Test fun speakerIsPartOfTheClipIdentityAndControlsDurationWithoutChangingIpa() {
        val local = Reading("apple", "ˈæpəl")
        val english = Reading("apple", "ˈæpəl", speaker = "ljspeech")
        assertEquals("noa", local.speaker)
        assertEquals(2, setOf(local, english, Reading("apple", "ˈæpəl", speaker = "ljspeech")).size)
        assertEquals(" ˈæpəl .", NoaInput(english).text)
        assertEquals(" ˈæpəl.", NoaInput(local).text)
        assertEquals(1.5f, NoaInput(local).duration)
        assertEquals(1.22f, NoaInput(english).duration)
        assertEquals(english.speaker, (english + english).speaker)
        assertThrows(IllegalArgumentException::class.java) { english + local }
    }

    @Test fun boostOnlyHumsWithSmoothEdgesAndIndependentPeakLimits() {
        val reading = Reading("חסר ___ ועוד ___.", "χasˈeʁ mmm veʔˈod mmm")
        val pcm = ShortArray(2_000) { 2_000 }
        pcm[1750] = -20_000
        reading.boostHums(pcm, List(4) { it * 500 until (it + 1) * 500 })
        assertTrue((0..500).all { pcm[it].toInt() == 2_000 })
        assertTrue((999..1500).all { pcm[it].toInt() == 2_000 })
        assertEquals(3_550, pcm[610].toInt())
        assertEquals(5_100, pcm[720].toInt())
        assertEquals(3_550, pcm[889].toInt())
        assertEquals(-29_500, pcm[1750].toInt())
        assertEquals(2_000, pcm[1999].toInt())
    }

    @Test fun olderReadersSeeWholeWordsWhileYoungerReadersSeeSyllables() {
        val gate = Gate.JAFFA.reading
        assertEquals(listOf(0..2, 4..6), gate.words)
        for (level in Difficulty.entries) {
            val shown = gate.syllables.indices.map { gate.highlightAt(it, level) }
            val expected = when (level) {
                Difficulty.BABY, Difficulty.LITTLE -> listOf(0..0, 1..2, 4..4, 5..6)
                Difficulty.BIG, Difficulty.TEEN -> listOf(0..2, 0..2, 4..6, 4..6)
            }
            assertEquals(expected, shown)
        }
        assertEquals(listOf(0..0, 1..2, 4..4, 5..6), gate.syllables)
    }

    @Test
    fun firstConsonantGetsAWordBoundaryOnlyInTheSynthesizer() {
        val mark = Mark.QAMATS.label
        val input = NoaInput(mark)
        assertEquals("קמץ", mark.text)
        assertEquals("kamˈats", mark.ipa)
        assertEquals(" kamˈats.", input.text)
        assertEquals(listOf(2, 6), mark.sounds.map { input.frameIndex(it.first) })
        assertEquals(16, input.frameIndex(mark.sounds.last().last + 1))
        assertEquals(" χatˈaf kamˈats.", NoaInput(Mark.HATAF_QAMATS.label).text)
        assertEquals(" χiʁˈik.", NoaInput(Mark.HIRIQ.label).text)
        assertEquals(" patˈaχ?", NoaInput(Reading("פ|תח?", "pa|tˈaχ")).text)
    }

    @Test
    fun speechDistinguishesTheMeaningOfTheSameSpelling() {
        assertEquals("פתח", Mark.PATAH.label.text)
        assertEquals("patˈaχ", Mark.PATAH.label.ipa)
        assertEquals("χatˈaf patˈaχ", Mark.HATAF_PATAH.label.ipa)
        assertEquals("pˈetaχ", CourtGate.NORTH_WEST.reading.ipa.substringBefore(' '))
        assertEquals("seɡˈol", Mark.SEGOL.label.ipa)
        assertEquals("saɡˈol", Paint.PURPLE.label.ipa)
        assertEquals("ʃχˈem", RefugeCity.SHECHEM.city.ipa)
        assertEquals(RefugeCity.SHECHEM.city.ipa, RefugeCity.SHECHEM.clue.ipa.substringBefore(' '))
        assertEquals("ʔaχˈad ʔasˈaʁ ɡviʔˈej jˈoɡuʁt", ShelfItem(ShelfKind.YOGURTS, 11).reading.ipa)
    }

    @Test
    fun stressAndHardOrSoftSoundsStayOutOfTheKeyboardAnswer() {
        val examples = mapOf("תפוחים" to "tapuχˈim", "תפילה" to "tefilˈa", "אבן" to "ʔˈeven",
            "שבת" to "ʃabˈat", "כוכבים" to "koχavˈim")
        for ((word, ipa) in examples) {
            val reading = wordReading(word)
            assertEquals(word, reading.text)
            assertEquals(ipa, reading.ipa)
            assertEquals(word, reading.syllables.joinToString("") { word.substring(it) })
        }
    }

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

    @Test fun wordsOfALineKeepTheirSoundsAndSpeakerWithoutPunctuation() {
        val line = Reading("Two apples, please.", "tˈuː ˈæpəlz plˈiːz", speaker = "ljspeech")
        val words = line.eachWord()
        assertEquals(listOf("Two", "apples", "please"), words.map { it.text })
        assertEquals(listOf("tˈuː", "ˈæpəlz", "plˈiːz"), words.map { it.ipa })
        assertTrue(words.all { it.speaker == "ljspeech" })
        assertEquals("apples,", line.text.substring(line.words[1]))
        val hebrew = Reading("נ|סו שוב", "na|sˈu ʃˈuv").word(0)
        assertEquals(listOf(0..0, 1..2), hebrew.syllables)
        assertTrue(hebrew.eachWord().isEmpty())
    }
}
