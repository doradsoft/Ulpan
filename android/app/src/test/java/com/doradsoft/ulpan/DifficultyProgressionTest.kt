package com.doradsoft.ulpan

import com.doradsoft.ulpan.Difficulty.BIG
import com.doradsoft.ulpan.Difficulty.LITTLE
import com.doradsoft.ulpan.Difficulty.TEEN
import com.doradsoft.ulpan.boards.Aim
import com.doradsoft.ulpan.boards.checkersRounds
import com.doradsoft.ulpan.boards.chessRounds
import com.doradsoft.ulpan.boards.sudokuRounds
import com.doradsoft.ulpan.clock.DialRound
import com.doradsoft.ulpan.clock.FixClockRound
import com.doradsoft.ulpan.clock.JourneyRound
import com.doradsoft.ulpan.clock.Missing
import com.doradsoft.ulpan.clock.SetClockRound
import com.doradsoft.ulpan.clock.dialRounds
import com.doradsoft.ulpan.clock.digitalRounds
import com.doradsoft.ulpan.clock.journeyRounds
import com.doradsoft.ulpan.shopping.MealRound
import com.doradsoft.ulpan.shopping.ReceiptRound
import com.doradsoft.ulpan.shopping.shoppingRounds
import com.doradsoft.ulpan.squares.SquareRound
import com.doradsoft.ulpan.squares.squareRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Check what players must solve on every deal, independent of whether the hint can solve it. */
class DifficultyProgressionTest {
    @Test fun clocksAddFiveMinuteStepsThenConversionAndMoreDarkDigits() {
        for (seed in 0..7) for ((level, dark) in listOf(LITTLE to 2, BIG to 3, TEEN to 4)) {
            val rounds = digitalRounds(level, Random(seed))
            val settings = rounds.filterIsInstance<SetClockRound>()
            assertEquals(setOf(if (level == LITTLE) 30 else 5), settings.map { it.step }.toSet())
            assertEquals(if (level == TEEN) 1 else 0, settings.count { it.sign })
            assertEquals(level == TEEN, settings.any { it.target.full })
            assertTrue(settings.all { it.target.minutes % it.step == 0 })
            assertEquals(dark, rounds.filterIsInstance<FixClockRound>().maxOf { it.dead.size })
        }
    }

    @Test fun bothDurationGamesAddReverseProblemsThenTwoLegs() {
        for (seed in 0..7) for ((level, step) in listOf(LITTLE to 30, BIG to 15, TEEN to 5)) {
            val trips = journeyRounds(level, Random(seed)).map { it as JourneyRound }
            val dials = dialRounds(level, Random(seed)).map { (it as DialRound).trip }
            for (rounds in listOf(trips, dials)) {
                assertEquals(setOf(step), rounds.map { it.step }.toSet())
                assertEquals(level != LITTLE, rounds.any { it.missing == Missing.START })
                assertEquals(level == TEEN, rounds.any { it.lengths.size == 2 })
            }
            assertEquals(level == TEEN, trips.any { it.start < 1440 && it.end >= 1440 })
            if (level == TEEN) assertTrue(dials.any { it.missing == Missing.LENGTH && it.total > 60 })
        }
    }

    @Test fun boardGamesChangeTheTacticalGoalAndTheBoard() {
        for (level in listOf(LITTLE, BIG, TEEN)) {
            val random = Random(42)
            val chess = chessRounds(level, random)
            val checkers = checkersRounds(level, random)
            val puzzles = checkers.filter { it.aim == Aim.FEAST }
            val captures = puzzles.map { it.now.cells.count { piece -> piece < 0 } }.sorted()
            val sizes = sudokuRounds(level, random).map { it.grid.size }
            when (level) {
                LITTLE -> {
                    assertEquals(listOf(Aim.STARS, Aim.STARS, Aim.RACE), chess.map { it.aim })
                    assertEquals(listOf(1, 2), captures)
                    assertEquals(listOf(4, 4, 4), sizes)
                }
                BIG -> {
                    assertEquals(listOf(Aim.MATE_IN_ONE, Aim.MATE_IN_ONE, Aim.GAME), chess.map { it.aim })
                    assertEquals(listOf(2, 3), captures)
                    assertEquals(listOf(4, 6), sizes)
                }
                TEEN -> {
                    assertEquals(listOf(Aim.MATE_IN_TWO, Aim.MATE_IN_TWO, Aim.GAME), chess.map { it.aim })
                    assertEquals(listOf(4, 5), captures)
                    assertEquals(listOf(6, 9), sizes)
                }
                else -> error("Unexpected level")
            }
            assertEquals(if (level == LITTLE) 6 else 8, checkers.single { it.aim == Aim.GAME }.now.side)
        }
    }

    @Test fun magicSquaresRequireInferringTheSumThenUsingSignedAndTypedNumbers() {
        for (seed in 0..7) {
            fun boards(level: Difficulty) = squareRounds(level, Random(seed)).map { (it as SquareRound).magic }
            assertTrue(boards(LITTLE).all { it.told && it.blanks.size in 2..3 })
            assertTrue(boards(BIG).all { !it.told && it.blanks.size in 4..5 })
            val advanced = boards(TEEN)
            assertTrue(advanced.any { it.size == 4 })
            assertTrue(advanced.any { it.sum == 0 && it.solution.any { n -> n < 0 } })
            assertTrue(advanced.any { it.tray.isEmpty() })
        }
    }

    @Test fun shoppingAddsSurplusFoodAndTwoIndependentReceiptErrors() {
        for (seed in 0..7) for (level in listOf(BIG, TEEN)) {
            val rounds = shoppingRounds(level, Random(seed))
            val meals = rounds.filterIsInstance<MealRound>().single()
            assertEquals(if (level == TEEN) 1 else 0, meals.foods.size - meals.days)
            val receipt = rounds.filterIsInstance<ReceiptRound>().single()
            assertEquals(if (level == TEEN) 2 else 1, receipt.charges.count { it.mistake != null })
        }
    }
}
