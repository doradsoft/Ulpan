package com.doradsoft.ulpan

import com.doradsoft.ulpan.opposites.StoryRound
import com.doradsoft.ulpan.synonyms.PathRound
import com.doradsoft.ulpan.synonyms.Strength
import com.doradsoft.ulpan.synonyms.Tidings
import com.doradsoft.ulpan.synonyms.daily
import com.doradsoft.ulpan.synonyms.high
import com.doradsoft.ulpan.synonyms.rich
import com.doradsoft.ulpan.synonyms.stairs
import com.doradsoft.ulpan.synonyms.synonymRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SynonymsTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Game.SYNONYMS.levels) for (seed in 0..200) for (round in synonymRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is PathRound -> for ((i, step) in round.steps.withIndex()) last = round.put(round.cards.indexOf(step.card), i)
                is StoryRound -> for ((i, bit) in round.bits.withIndex()) last = round.put(round.words.indexOf(bit.to), i)
            }
            assertEquals("$level $seed $round", true, last)
        }
    }

    @Test fun everyCardFitsOnePlaceOnly() {
        for (level in Game.SYNONYMS.levels) for (seed in 0..100) for (round in synonymRounds(level, Random(seed))) {
            val cards = when (round) {
                is PathRound -> round.cards
                is StoryRound -> round.words
                else -> emptyList()
            }.map { it.text }
            assertEquals(cards.size, cards.toSet().size)
        }
        for (twins in listOf(daily, rich, high)) assertEquals(twins.size * 2, twins.flatMap { listOf(it.word.text, it.twin.text) }.toSet().size)
        for (story in Tidings.entries) assertEquals(true, story.bits.none { it.from == it.to })
    }

    @Test fun theBoyWalksOnlyAsFarAsThePlanksGo() {
        val round = stairs(Strength.HEAT, Random(1))
        fun put(card: Int, step: Int) = round.put(round.cards.indexOf(round.steps[card].card), step)
        assertNull(put(1, 1))
        assertEquals(0, round.walked)
        assertEquals(false, put(2, 0))
        assertNull(put(0, 0))
        assertEquals(2, round.walked)
    }
}
