package com.doradsoft.ulpan.washing

import androidx.compose.ui.geometry.Offset
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HandWashingTest {
    private fun round() = handWashingRounds(Difficulty.BABY, Random(4)).first()

    @Test fun handsTakeTurnsFromTheRightThreeTimesEach() {
        assertEquals(setOf(Difficulty.BABY), Game.HAND_WASHING.levels)
        val round = round()
        repeat(POURS) { step ->
            assertNull(round.pour(if (step % 2 == 0) Hand.RIGHT else Hand.LEFT))
            // Another tap while the water runs is not a mistake.
            assertNull(round.pour(Hand.RIGHT))
            assertEquals(step + 1, round.poured)
            assertEquals(if (step == POURS - 1) true else null, round.settle())
        }
        assertEquals(listOf(3, 3), Hand.entries.map { it.washed(round.poured) })
        assertNull(round.pour(Hand.RIGHT))
    }

    @Test fun aBrokenTurnStartsOverFromEveryStep() {
        for (steps in 0 until POURS) {
            val round = round()
            repeat(steps) { round.pour(nextHand(round.poured)); round.settle() }
            val progress = round.progressValue
            assertEquals(false, round.pour(Hand.entries.first { it != nextHand(steps) }))
            assertEquals(0, round.poured)
            assertEquals(steps, round.spilled)
            // The retry message stays, because progress changes only after a good pour.
            assertEquals(progress, round.progressValue)
            assertNull(round.settle())
            assertNull(round.pour(Hand.RIGHT))
            assertEquals(1, round.poured)
        }
    }

    @Test fun aTremblingCupPoursOnceAndACupThatArrivesEarlyWaits() {
        val round = round()
        fun at(x: Float): Hand? {
            round.hold(Offset(x, 110f))
            return round.reached()
        }
        assertNull(at(200f))
        assertEquals(Hand.RIGHT, at(250f))
        round.pour(Hand.RIGHT)
        assertNull(at(110f))
        round.settle()
        assertEquals(Hand.LEFT, round.reached())
        for (x in listOf(180f, 150f, 184f, 110f)) assertNull(at(x))
        assertNull(at(200f))
        assertEquals(Hand.LEFT, at(150f))
        round.hold(null)
        assertNull(round.reached())
    }

    @Test fun helpFadesAndThreeChildrenLookDifferent() {
        assertEquals(listOf(0L, 0L, 0L), (0..2).map { glowDelay(it, 0) })
        assertEquals(listOf(0L, 2500L, 5000L), (0..2).map { glowDelay(it, 1) })
        for (seed in 0..50) {
            val looks = handWashingRounds(Difficulty.BABY, Random(seed)).map { it.look }
            assertEquals(3, looks.size)
            for (part in listOf(Look::skin, Look::sleeve, Look::wall)) assertEquals(3, looks.map(part).distinct().size)
        }
        assertTrue((0..20).map { handWashingRounds(Difficulty.BABY, Random(it)).first().varietyKey }.distinct().size > 5)
    }
}
