package com.doradsoft.ulpan

import com.doradsoft.ulpan.opposites.MirrorRound
import com.doradsoft.ulpan.opposites.Scene
import com.doradsoft.ulpan.opposites.Side
import com.doradsoft.ulpan.opposites.Story
import com.doradsoft.ulpan.opposites.StoryRound
import com.doradsoft.ulpan.opposites.TurnRound
import com.doradsoft.ulpan.opposites.ideas
import com.doradsoft.ulpan.opposites.oppositeRounds
import com.doradsoft.ulpan.opposites.traits
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OppositesTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Game.OPPOSITES.levels) for (seed in 0..200) for (round in oppositeRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is TurnRound -> {
                    assertFalse(round.turn(0.5f))
                    last = round.turn(0.5f)
                }
                is MirrorRound -> for (pair in round.pairs.indices) last = round.put(round.cards.indexOf(Side(pair, false)), round.cards.indexOf(Side(pair, true)))
                is StoryRound -> for ((i, bit) in round.story.bits.withIndex()) last = round.put(round.words.indexOf(bit.to), i)
            }
            assertEquals("$level $seed $round", true, last)
        }
    }

    @Test fun everyWordHasOneOppositeInItsRound() {
        for (pairs in listOf(Scene.entries.map { it.pair }, traits, ideas)) {
            val words = pairs.flatMap { listOf(it.a.text, it.b.text) }
            assertEquals(words.size, words.toSet().size)
        }
        for (story in Story.entries) for (seed in 0..50) {
            val words = StoryRound(story, Random(seed)).words
            assertEquals(words.size, words.toSet().size)
        }
    }

    @Test fun aSceneTurnsBothWays() {
        val round = TurnRound(Scene.DAY, back = true)
        assertEquals(Scene.DAY.b, round.from)
        assertFalse(round.turn(0.6f))
        assertFalse(round.turn(-0.3f))
        assertTrue(round.turn(0.7f))
    }

    @Test fun aCardThatIsNotTheOppositeIsAMiss() {
        val round = MirrorRound(traits.take(2), Random(1))
        val card = round.cards.indexOf(Side(0, false))
        assertNull(round.put(card, card))
        assertEquals(false, round.put(card, round.cards.indexOf(Side(1, true))))
        assertNull(round.put(card, round.cards.indexOf(Side(0, true))))
        assertNull(round.put(card, round.cards.indexOf(Side(1, true))))
    }
}
