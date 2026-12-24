package com.doradsoft.ulpan

import com.doradsoft.ulpan.melachot.SortRound
import com.doradsoft.ulpan.moon.MONTH
import com.doradsoft.ulpan.moon.OrderRound
import com.doradsoft.ulpan.moon.SkyRound
import com.doradsoft.ulpan.moon.blessings
import com.doradsoft.ulpan.moon.eclipses
import com.doradsoft.ulpan.moon.everyone
import com.doradsoft.ulpan.moon.full
import com.doradsoft.ulpan.moon.lap
import com.doradsoft.ulpan.moon.moonRounds
import com.doradsoft.ulpan.moon.quarters
import com.doradsoft.ulpan.moon.shapes
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoonTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Game.MOON_PHASES.levels) for (seed in 0..200) for (round in moonRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is SkyRound -> do {
                    assertNull(round.wish.name.text, round.rest())
                    assertFalse(round.wish.name.text, round.there)
                    round.move(round.way())
                    last = round.rest()
                    assertTrue(round.wish.name.text, round.there)
                } while (round.next())
                is OrderRound -> for (day in round.days) last = round.put(day, day)
                is SortRound -> for ((i, card) in round.cards.withIndex()) last = round.put(i, card.second)
            }
            assertEquals("$level $seed $round", true, last)
        }
    }

    @Test fun theSkyFollowsScienceAndHalacha() {
        // A solar eclipse comes only at the molad, and a lunar one only at a full moon.
        assertTrue(quarters[0].fits(eclipses[0].days[0]) && quarters[2].fits(eclipses[1].days[0]))
        assertTrue(full.all { shapes[0].fits(it.days[0]) })
        // As soon as it is seen, after three days, and after seven.
        assertTrue(blessings[0].fits(1f) && !blessings[0].fits(3.5f))
        assertTrue(blessings[1].fits(3.1f) && !blessings[1].fits(2.5f))
        assertTrue(blessings[2].fits(7.1f) && !blessings[2].fits(6.5f))
        // By all of them: after seven days, and before half of the month.
        assertTrue(everyone.fits(7.1f) && everyone.fits(14.6f) && !everyone.fits(6.9f) && !everyone.fits(MONTH / 2))
        assertEquals(29 + (12 + 793 / 1080f) / 24, MONTH, 0.01f)
    }

    @Test fun aWholeTurnTakesAMonth() {
        val round = SkyRound(listOf(lap), orbit = true)
        round.move(15f)
        assertNull(round.rest())
        round.move(14.6f)
        assertEquals(true, round.rest())
    }
}
