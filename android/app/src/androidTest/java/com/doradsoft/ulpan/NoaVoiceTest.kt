package com.doradsoft.ulpan

import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.addition.numberReading
import com.doradsoft.ulpan.blessings.*
import com.doradsoft.ulpan.clock.ClockRound
import com.doradsoft.ulpan.clock.clockLessons
import com.doradsoft.ulpan.compass.compassRounds
import com.doradsoft.ulpan.colors.ColorsGame
import com.doradsoft.ulpan.colors.Paint
import com.doradsoft.ulpan.counting.CountItem
import com.doradsoft.ulpan.counting.countingPrompts
import com.doradsoft.ulpan.geometry.angleLessons
import com.doradsoft.ulpan.geometry.markAngleRounds
import com.doradsoft.ulpan.geometry.triangleLessons
import com.doradsoft.ulpan.perception.*
import com.doradsoft.ulpan.fractions.basketRounds
import com.doradsoft.ulpan.fractions.scalesRounds
import com.doradsoft.ulpan.fractions.sliceRounds
import com.doradsoft.ulpan.pictures.PictureScene
import com.doradsoft.ulpan.jigsaw.jigsawRounds
import com.doradsoft.ulpan.memory.memoryRounds
import com.doradsoft.ulpan.niqqud.Mark
import com.doradsoft.ulpan.moving.*
import com.doradsoft.ulpan.pictures.pictureRounds
import com.doradsoft.ulpan.writing.TypingRound
import com.doradsoft.ulpan.writing.TraceRound
import com.doradsoft.ulpan.writing.WritingWord
import com.doradsoft.ulpan.writing.traceLetters
import com.doradsoft.ulpan.gates.Gate
import com.doradsoft.ulpan.gates.findGate
import com.doradsoft.ulpan.gates.matchGates
import com.doradsoft.ulpan.gates.nameGate
import com.doradsoft.ulpan.speech.retry
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.sampleRate
import com.doradsoft.ulpan.speech.NoaVoice
import com.doradsoft.ulpan.temple.CourtGate
import com.doradsoft.ulpan.temple.courtQuestion
import com.doradsoft.ulpan.tour.tourQuestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.random.Random

class NoaVoiceTest {
    @Test fun successiveBoardsLoadTheVoiceAndProduceTimedSpeech() {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        for (reading in listOf(numberReading(1), numberReading(2))) {
            val clip = NoaVoice(assets).use { it.synthesize(reading) }
            assertTrue(clip.pcm.any { it > 100 })
            assertEquals(reading.syllables.size, clip.spans.size)
            assertTrue(clip.spans.all { !it.isEmpty() && it.first >= 0 && it.last < clip.pcm.size })
        }
    }

    @Test fun pencilSentenceRendersTwoAudibleHumsWithSeparateHighlights() {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val row = assets.open("quiz_complete_sentence.tsv").bufferedReader().useLines { lines ->
            lines.first { "העיפרון" in it }.split('\t')
        }
        val reading = Reading(row[3], row[4])
        val clip = NoaVoice(assets).use { it.synthesize(reading) }
        val blanks = reading.syllables.indices.filter { "___" in reading.text.substring(reading.syllables[it]) }
        assertEquals(2, blanks.size)
        for (index in blanks) {
            val span = clip.spans[index]
            assertEquals(index, clip.syllableAt((span.first + span.last) / 2))
            // Ignore silence when checking that the cue is more than a short click.
            val audible = span.count { kotlin.math.abs(clip.pcm[it].toInt()) >= 1_000 }
            assertTrue(audible >= sampleRate / 3)
            assertTrue(span.all { clip.pcm[it].toInt() in -29_500..29_500 })
        }
    }

    @Test
    fun fridgeSpeaksEachKindOfRequestAndEachGroupOfFood() {
        val shelves = Difficulty.entries.flatMap { age ->
            ShelfMode.entries.filter { age in it.levels }.flatMap { mode -> shelfGames(age, Random(9), mode) }
        }
        val prompts = shelves.distinctBy { it.mode to it.question.text }.flatMap { listOf(it.question, it.prompt) }
        val groups = shelves.flatMap { it.choices }.distinctBy { Triple(it.kind, it.paint, it.variant) }
            .map { it.reading }
        NoaVoice(InstrumentationRegistry.getInstrumentation().targetContext.assets).use { voice ->
            for (reading in prompts + groups) {
                val clip = voice.synthesize(reading)
                assertEquals(reading.text, reading.syllables.size, clip.spans.size)
                assertTrue(reading.text, clip.pcm.any { it > 100 })
            }
        }
    }

    @Test
    fun compassAndClockPlacementInstructionsAndPiecesCanBeSpokenOffline() {
        val random = Random(15)
        val boards = clockLessons(Difficulty.TEEN, random).filterNot { it is ClockRound } +
            compassRounds(Difficulty.TEEN, random).first()
        val readings = boards.flatMap { it.readings + it.question + it.autoReadings }
        NoaVoice(InstrumentationRegistry.getInstrumentation().targetContext.assets).use { voice ->
            for (reading in readings.distinctBy { it.ipa }) {
                val clip = voice.synthesize(reading)
                assertEquals(reading.text, reading.syllables.size, clip.spans.size)
                assertTrue(reading.text, clip.pcm.any { it > 100 })
            }
        }
    }

    @Test
    fun geometryAnimalsCountsAndColorsHavePlayableVoicePrompts() {
        val level = Difficulty.TEEN
        val rng = Random(18)
        val lessons = angleLessons(level, rng) + triangleLessons(level, rng)
        val prompts = lessons.map { it.prompts } + ColorsGame(Difficulty.BIG).questions + countingPrompts +
            Difficulty.entries.map(::blessingPrompts)
        val challenges = sizeRounds(level, rng) + plateRounds(level, rng) + arkRounds(level, rng) +
            markAngleRounds(level, rng) +
            com.doradsoft.ulpan.refuge.refugeRounds(Difficulty.LITTLE, rng) +
            com.doradsoft.ulpan.refuge.refugeRounds(Difficulty.BIG, rng) +
            animalSilhouetteRounds(Difficulty.BIG, rng)
        val animals = listOf(Animal.RABBIT, Animal.GOAT, Animal.CAMEL)
        val comparisons = listOf(2, 3).flatMap { count ->
            listOf(true, false).map { SizeRound(animals.take(count), false, it).question }
        }
        val readings = comparisons + challenges.flatMap { it.readings + it.question } +
            prompts.flatMap { listOf(it.instruction, it.chooseFirst, it.chooseSecond) } +
            lessons.flatMap { lesson -> lesson.cards.flatMap { listOf(it.label, it.clue) } } +
            Paint.entries.flatMap { listOf(it.label, it.subject) } + CountItem.entries.map { it.clue } +
            Food.entries.map { it.label } + Blessing.entries.map { it.words }
        NoaVoice(InstrumentationRegistry.getInstrumentation().targetContext.assets).use { voice ->
            for (reading in readings.distinctBy { it.ipa }) {
                val clip = voice.synthesize(reading)
                assertEquals(reading.text, reading.syllables.size, clip.spans.size)
                assertTrue(reading.text, clip.pcm.any { it > 100 })
            }
        }
    }

    @Test
    fun newGamesSpeakThePromptsAndHighlightWordsAndShortClues() {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val today = HebrewDay.today()
        val random = Random(7)
        val copy = TypingRound("ירושלים", "יום ירושלים")
        val clips = listOf(
            copy.question, copy.wholeWord, copy.spelling, numberReading(312),
            jigsawRounds(Difficulty.LITTLE, random, today).first().question,
            memoryRounds(Difficulty.BIG, random, today).first().question,
            TraceRound(WritingWord("ירושלים", "יום ירושלים"), Difficulty.BIG).question,
            traceLetters.first().prompt, traceLetters.last().prompt,
            sliceRounds(Difficulty.LITTLE, random).first().question,
            pictureRounds(Game.HIDDEN, Difficulty.BIG, random, today).first().question,
            pictureRounds(Game.DIFFERENCE, Difficulty.BIG, random, today).first().question,
        ) + PictureScene.entries.flatMap { scene -> scene.details.map { it.name } }.distinctBy { it.ipa }
        NoaVoice(assets).use { voice ->
            for (reading in clips) {
                val clip = voice.synthesize(reading)
                assertEquals(reading.text, reading.syllables.size, clip.spans.size)
                assertTrue(reading.text, clip.spans.all { !it.isEmpty() && it.last < clip.pcm.size })
                assertTrue(reading.text, clip.pcm.any { it > 100 })
            }
        }
    }

    @Test
    fun retryCueComesBeforeTheHebrewSpeechAndHighlights() {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val bytes = assets.open("uh_oh.pcm").use { it.readBytes() }
        val cue = ShortArray(bytes.size / 2)
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(cue)
        val clip = NoaVoice(assets).use { it.synthesize(retry) }
        assertEquals("נסו שוב", retry.text)
        assertArrayEquals(cue, clip.pcm.copyOf(cue.size))
        assertTrue(clip.spans.first().first >= cue.size)
        assertTrue(clip.spans.last().last < clip.pcm.size)
        assertTrue(clip.pcm.drop(cue.size).any { it > 100 })
    }

    @Test
    fun gatesAndQuestionsProduceAudibleSpeechWithOrderedSyllableTimings() {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val sampleRate = 22_050
        val random = Random(42)
        val challenges = Game.BASKET.levels.flatMap { level ->
            basketRounds(level, random) + scalesRounds(level, random)
        }
        val readings = Gate.entries.map { it.reading } +
            CourtGate.entries.flatMap { listOfNotNull(it.reading, it.alias) } +
            listOf(tourQuestion, matchGates, nameGate, findGate, courtQuestion) +
            Mark.entries.map { it.label } +
            challenges.flatMap { it.readings + it.question }.distinctBy { it.ipa }
        NoaVoice(assets).use { voice ->
            for (reading in readings) {
                val clip = voice.synthesize(reading)
                assertTrue(reading.text, clip.pcm.size in sampleRate / 2..sampleRate * 8)
                assertTrue(reading.text, clip.pcm.any { it > 0 } && clip.pcm.any { it < 0 })
                assertEquals(reading.text, reading.syllables.size, clip.spans.size)
                var next = 0
                for ((i, span) in clip.spans.withIndex()) {
                    assertTrue(reading.text, !span.isEmpty() && span.first >= next && span.last < clip.pcm.size)
                    if (span.first > next) assertNull(reading.text, clip.syllableAt(next))
                    assertEquals(reading.text, i, clip.syllableAt(span.first))
                    assertEquals(reading.text, i, clip.syllableAt(span.last))
                    next = span.last + 1
                }
                assertNull(reading.text, clip.syllableAt(next))
            }
        }
    }
}
