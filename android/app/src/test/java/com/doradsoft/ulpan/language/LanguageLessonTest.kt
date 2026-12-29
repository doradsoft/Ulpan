package com.doradsoft.ulpan.language

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.HebrewDay
import com.doradsoft.ulpan.Parasha
import com.doradsoft.ulpan.speech.Reading
import org.junit.Assert.*
import org.junit.Test

class LanguageLessonTest {
    private val today = HebrewDay(1, 1, setOf(Parasha.BESHALACH))
    private val words = List(14) { Entry("שם $it", "word $it", "art_$it") }

    @Test fun aWrongTileSpeaksItsOwnMeaningInThisSentenceWithExactPunctuation() {
        val morning = Entry("בוקר טוב", "Good morning!", "logo_talk",
            meanings = mapOf("Good" to "טוב", "morning!" to "בוקר"))
        val english = Reading("morning!", "mɔrnɪŋ", speaker = "ljspeech")
        val hebrew = Reading("בוקר", "boker")
        val pack = LanguagePack("אנגלית", "en-US", false, Deck.CONVERSATION, listOf(morning),
            mapOf("בוקר" to hebrew, "טוב" to Reading("טוב", "tov")), emptyMap(), mapOf("morning!" to english))
        val round = Exercise(Mode.SENTENCE, morning, tiles = listOf("morning!", "Good"))
        assertFalse(round.matches(listOf(0, 1)))
        assertEquals(listOf(english, hebrew), pack.tileReadings(round.target, round.tiles.first()))
        assertTrue(pack.tileReadings(round.target, "morning").isEmpty())
    }

    @Test
    fun pictureCountsSpellingsAndAnswerPositionsVaryWithSeedAndLevel() {
        for (level in Game.LANG_DAILY.levels) {
            val count = when (level) {
                Difficulty.LITTLE -> 3
                Difficulty.BIG -> 4
                Difficulty.TEEN -> 5
                else -> error("Unexpected level")
            }
            val positions = mutableSetOf<Int>()
            val openings = mutableSetOf<Entry>()
            repeat(60) { seed ->
                val main = dealLesson(Deck.DAILY, level, words, today, seed)
                assertEquals(main, dealLesson(Deck.DAILY, level, words, today, seed))
                val pictures = main.take(count)
                openings += pictures.first().target
                assertEquals(count, pictures.distinctBy { it.target }.size)
                for (round in pictures) {
                    assertEquals(Mode.PICTURE, round.mode)
                    assertEquals(count - 1, round.pictures.size)
                    assertEquals(count - 1, round.pictures.distinctBy { it.art }.size)
                    assertEquals(1, round.pictures.count { it == round.target })
                    positions += round.pictures.indexOf(round.target)
                }
                val spelling = main.drop(count)
                if (level == Difficulty.LITTLE) assertTrue(spelling.isEmpty())
                else {
                    assertTrue(spelling.all { it.mode == Mode.SPELL })
                    assertEquals(pictures.map { it.target }.toSet(), spelling.map { it.target }.toSet())
                    assertNotEquals(pictures.map { it.target }, spelling.map { it.target })
                    assertTrue(spelling.first().matches("  ${spelling.first().target.text.uppercase()}  "))
                    assertFalse(spelling.first().matches("unrelated"))
                }
            }
            assertEquals((0 until count - 1).toSet(), positions)
            assertTrue(openings.size > 5)
        }
    }

    @Test
    fun currentPortionIsPreferredWithoutLimitingOtherWeeks() {
        val pool = words.mapIndexed { index, word ->
            word.copy(portion = if (index < 2) Parasha.BESHALACH else Parasha.BO, source = "פרק $index")
        }
        val other = HebrewDay(1, 1, setOf(Parasha.NOACH))
        val seen = mutableSetOf<Entry>()
        repeat(50) { seed ->
            val main = dealLesson(Deck.PARASHA, Difficulty.LITTLE, pool, today, seed)
            assertEquals(pool.take(2).toSet(), main.take(2).map { it.target }.toSet())
            assertTrue(main.all { it.target.source.isNotBlank() })
            seen += dealLesson(Deck.PARASHA, Difficulty.LITTLE, pool, other, seed).map { it.target }
        }
        assertEquals(pool.toSet(), seen)
    }

    @Test
    fun sentencesAreShuffledAndGradedByWordsWithPunctuationAndDistinctTiles() {
        val phrases = words.mapIndexed { index, word -> word.copy(text = "I like $index red red apples.") }
        for (level in Game.LANG_TALK.levels) {
            val main = dealLesson(Deck.CONVERSATION, level, phrases, today, 7)
            assertEquals(if (level == Difficulty.BIG) 4 else 5, main.size)
            assertEquals(main.size, main.distinctBy { it.target }.size)
            main.forEach { exercise ->
                assertEquals(Mode.SENTENCE, exercise.mode)
                val printed = exercise.target.text.split(' ')
                val shuffled = exercise.tiles
                assertNotEquals(printed, shuffled)
                assertEquals(printed.sorted(), shuffled.sorted())
                val correct = printed.mapIndexed { index, token ->
                    if (index == 4) shuffled.lastIndexOf(token) else shuffled.indexOf(token)
                }
                assertTrue(exercise.matches(correct))
                assertTrue(exercise.matches(correct.toMutableList().apply { this[4] = correct[3]; this[3] = correct[4] }))
                assertFalse(exercise.matches(correct.toMutableList().apply { this[4] = correct[3] }))
                assertFalse(exercise.matches(correct.dropLast(1)))
                assertFalse(exercise.matches(correct.reversed()))
            }
        }
    }

    @Test
    fun missedExercisesAreRepeatedOnceWithTheSameSkillInASeparateShuffledReview() {
        val main = dealLesson(Deck.DAILY, Difficulty.BIG, words, today, 19)
        var state = LessonProgress()
        val missed = listOf(0, 2, 4, main.lastIndex)
        val orders = mutableSetOf<List<String>>()
        for (index in main.indices) {
            if (index in missed) repeat(2) {
                state = state.answer(false, main.size)
                assertFalse(state.solved)
            }
            state = state.answer(true, main.size)
            assertTrue(state.solved)
            assertEquals(state, state.answer(false, main.size))
            state = state.copy(index = index + 1, solved = false)
        }
        assertEquals(missed, state.missed)
        repeat(20) { seed ->
            val review = state.review(main, words, seed)
            val expected = missed.map { main[it].mode to main[it].target }
            val actual = review.map { it.mode to it.target }
            assertEquals(expected.size, actual.size)
            assertEquals(expected.toSet(), actual.toSet())
            assertNotEquals(expected, actual)
            orders += review.map { it.target.text }
        }
        assertTrue(orders.size > 2)
        val review = state.review(main, words, 19)
        repeat(review.size) {
            state = state.answer(false, main.size)
            assertFalse(state.solved)
            assertEquals(review, state.review(main, words, 19))
            state = state.answer(true, main.size)
            assertTrue(state.solved)
            state = state.copy(index = state.index + 1, solved = false)
        }
        assertEquals(main.size + missed.size, state.index)
    }
}
