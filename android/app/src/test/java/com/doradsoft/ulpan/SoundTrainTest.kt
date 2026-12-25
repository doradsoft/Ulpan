package com.doradsoft.ulpan

import com.doradsoft.ulpan.phonemes.*
import com.doradsoft.ulpan.pictures.pictureWords
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.text.Normalizer
import kotlin.random.Random

class SoundTrainTest {
    private fun deal(level: Difficulty, seed: Int) = trainRounds(level, Random(seed)).map { it as TrainRound }

    @Test
    fun soundsFollowTheSpokenWord() {
        fun word(id: String) = pictureWords.getValue(id)
        assertEquals("ts", word("turtle").opening)
        assertEquals("v", word("turtle").closing)
        assertEquals("k", word("monkey").opening)
        assertEquals("k", word("jug").opening)
        assertEquals("χ", word("apple").closing)
        assertNull(word("egg").closing)
        for (word in pictureWords.values) {
            val folder = word.picture.substringBefore('_') + "s"
            assertTrue(word.picture, File("src/main/assets/$folder/${word.picture}.webp").isFile)
        }
        for ((id, sign) in syllableSigns) {
            val bare = Normalizer.normalize(sign, Normalizer.Form.NFD).filter { it in 'א'..'ת' }
            assertEquals(id, word(id).reading.text.first(), bare.first())
        }
    }

    @Test
    fun everyWagonHasExactlyOneAnswerPerSound() {
        assertEquals(setOf(Difficulty.BABY, Difficulty.LITTLE, Difficulty.BIG), Game.PHONEMES.levels)
        val rules = mapOf(
            Difficulty.BABY to List(3) { TrainRule.SAME_START } + TrainRule.SAME_END,
            Difficulty.LITTLE to List(2) { TrainRule.FIRST_LETTER } + List(2) { TrainRule.LAST_LETTER },
            Difficulty.BIG to List(2) { TrainRule.SYLLABLE } + List(2) { TrainRule.CHAIN },
        )
        for ((level, expected) in rules) for (seed in 0 until 40) {
            val rounds = deal(level, seed)
            assertEquals(expected, rounds.map { it.rule })
            for (round in rounds) {
                assertEquals(round.tray.size, round.tray.distinct().size)
                assertTrue(round.order.all { it in round.tray } && round.engine !in round.tray)
                assertEquals(round.order.size, round.signs.size)
                for (wagon in round.order.indices) {
                    val fitting = round.tray.filter { it !in round.loaded.values && round.fits(it, wagon) }
                    if (round.rule.sampled) assertEquals(round.order.size - wagon, fitting.size)
                    else assertEquals("${round.rule} $wagon", listOf(round.order[wagon]), fitting)
                    round.load(round.order[wagon], wagon)
                }
                assertEquals(round.order.size, round.loaded.size)
            }
        }
    }

    @Test
    fun wrongPictureStaysOnThePlatform() {
        for (level in Game.PHONEMES.levels) for (round in deal(level, 6)) {
            val wrong = round.tray.first { !round.fits(it, 0) }
            assertEquals(false, round.load(wrong, 0))
            assertTrue(round.loaded.isEmpty())
            val results = round.order.mapIndexed { wagon, word -> round.load(word, wagon) }
            assertEquals(List(results.size - 1) { null } + true, results)
            assertNull(round.load(round.order[0], 0))
        }
    }
}
