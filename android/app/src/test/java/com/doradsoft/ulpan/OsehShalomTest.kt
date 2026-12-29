package com.doradsoft.ulpan

import com.doradsoft.ulpan.prayer.Bow
import com.doradsoft.ulpan.prayer.Guide
import com.doradsoft.ulpan.prayer.OsehPhase
import com.doradsoft.ulpan.prayer.OsehRound
import com.doradsoft.ulpan.prayer.OsehWalk
import com.doradsoft.ulpan.prayer.Side
import com.doradsoft.ulpan.prayer.Side.LEFT
import com.doradsoft.ulpan.prayer.Side.RIGHT
import com.doradsoft.ulpan.prayer.osehRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class OsehShalomTest {
    private fun OsehWalk.steps(vararg sides: Side) = sides.fold(this) { walk, side -> walk.step(side) }
    private val back = OsehWalk().steps(RIGHT, LEFT, RIGHT, LEFT)
    private val wait = Bow.entries.fold(back) { walk, bow -> walk.bow(bow) }

    /** The custom of the מגן אברהם puts a tiny step of the right foot first, and the שולחן ערוך starts with the left. */
    @Test fun bothOpeningsEndWithTheFeetSideBySide() {
        assertEquals(OsehWalk(count = 1, right = 0.25f, last = RIGHT), OsehWalk().step(RIGHT))
        assertEquals(OsehWalk(OsehPhase.BOW, left = 2f, right = 2f), back)
        assertEquals(back, OsehWalk().steps(LEFT, RIGHT, LEFT))
    }

    @Test fun aMistakeInTheOrderReturnsToTheStart() {
        for (walk in listOf(OsehWalk().steps(RIGHT, RIGHT), OsehWalk().steps(LEFT, LEFT), back.step(RIGHT), back.bow(Bow.RIGHT)))
            assertEquals(OsehWalk(mistakes = 1), walk)
        assertSame(wait, wait.step(RIGHT))
        assertEquals(OsehWalk(), OsehWalk().bow(Bow.LEFT))
    }

    @Test fun theRoundEndsInPlaceWithoutStepsForward() {
        val done = wait.waited()
        assertEquals(OsehWalk(OsehPhase.DONE, left = 2f, right = 2f), done)
        assertSame(done, done.step(RIGHT))
    }

    @Test fun followingTheGuideFinishesEveryRound() {
        for (level in Game.OSEH_SHALOM.levels) for (round in osehRounds(level, Random(1)).map { it as OsehRound }) {
            assertEquals(false, round.step(RIGHT).also { assertNull(it) } ?: round.step(RIGHT))
            var last: Boolean? = null
            repeat(12) {
                if (last == null) last = when {
                    round.walk.phase == OsehPhase.WAIT -> round.waited()
                    else -> round.walk.nextFoot?.let { round.step(it) } ?: round.walk.nextBow?.let { round.bow(it) }
                }
            }
            assertEquals("$level ${round.varietyKey}", true, last)
        }
    }

    @Test fun onlyTheLastRoundOfTheOlderChildrenIsMirrored() {
        val little = osehRounds(Difficulty.LITTLE, Random(1)).map { it as OsehRound }
        val big = osehRounds(Difficulty.BIG, Random(1)).map { it as OsehRound }
        assertEquals(Guide.entries.toList(), little.map { it.guide })
        assertEquals(listOf(false, false, false), little.map { it.front })
        assertEquals(listOf(false, false, true), big.map { it.front })
        assertEquals(LEFT, big[0].at(LEFT))
        assertEquals(RIGHT, big[2].at(LEFT))
    }
}
