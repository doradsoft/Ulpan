package com.doradsoft.ulpan

import com.doradsoft.ulpan.friends.LadderRound
import com.doradsoft.ulpan.friends.Story
import com.doradsoft.ulpan.friends.StoryRound
import com.doradsoft.ulpan.friends.TalkRound
import com.doradsoft.ulpan.friends.friendsRounds
import com.doradsoft.ulpan.melachot.SortRound
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendsTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Game.BEIN_ADAM.levels) for (seed in 0..200) for (round in friendsRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is StoryRound -> {
                    for (i in round.story.movers.indices) for (j in round.story.targets.indices) if (i + j > 0) assertEquals(false, round.put(i, j))
                    last = round.put(0, 0)
                }
                is TalkRound -> for ((i, saying) in round.sayings.withIndex()) if (saying.good) assertEquals(false, round.burst(i)) else last = round.burst(i)
                is LadderRound -> for (step in round.missing) {
                    assertEquals(false, round.put(step, (step + 1) % 8))
                    last = round.put(step, step)
                }
                is SortRound -> for ((i, card) in round.cards.withIndex()) {
                    assertEquals(false, round.put(i, (card.second + 1) % round.places.size))
                    last = round.put(i, card.second)
                }
            }
            assertEquals("$level $seed $round", true, last)
        }
    }

    @Test fun everybodyStandsInsideTheFrame() {
        for (story in Story.entries) for (actor in story.before + story.still + story.after + story.end + story.targets + story.movers.map { it.actor }) {
            // Only a cloud may reach the top of the picture.
            val top = if (actor.picture.endsWith("cloud")) 0f else 0.099f
            assertTrue("$story $actor", actor.x in 0.1f..0.95f && actor.foot <= 0.98f && actor.foot - actor.height >= top)
        }
    }

    @Test fun theBoyClimbsOverEveryStepThatIsThere() {
        val round = LadderRound(listOf(0, 6, 3))
        assertEquals(1, round.climbed)
        assertNull(round.put(6, 6))
        assertEquals(4, round.climbed)
        round.put(3, 3)
        assertEquals(7, round.climbed)
        assertEquals(true, round.put(0, 0))
        assertEquals(8, round.climbed)
    }

    @Test fun twoTalksHaveSixDifferentHarmfulSayings() {
        val talks = friendsRounds(Difficulty.BIG, Random(3)).filterIsInstance<TalkRound>()
        assertEquals(6, talks.flatMap { it.sayings }.filter { !it.good }.distinct().size)
    }
}
