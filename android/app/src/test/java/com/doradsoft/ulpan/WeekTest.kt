package com.doradsoft.ulpan

import com.doradsoft.ulpan.week.BuildWeekRound
import com.doradsoft.ulpan.week.Day
import com.doradsoft.ulpan.week.RideRound
import com.doradsoft.ulpan.week.weekRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekTest {
    @Test fun everyWeekCanBeBuiltAndRidden() {
        for (level in listOf(Difficulty.BABY, Difficulty.LITTLE)) for (seed in 0..200) {
            val rounds = weekRounds(level, Random(seed))
            val build = rounds.first() as BuildWeekRound
            assertEquals(Day.entries.toSet(), build.tray.toSet())
            assertEquals(List(6) { null } + true, Day.entries.map(build::hang))
            val rides = rounds.drop(1).map { it as RideRound }
            for (ride in rides) assertEquals(true, ride.pick(ride.target))
            // Some rides pass from Shabbat to Sunday or back.
            assertEquals(if (level == Difficulty.BABY) 1 else 2, rides.count { it.today.ordinal + it.jump !in 0..6 })
        }
    }

    @Test fun mondayUsesTheOrdinalInTheQuestionAndFeedback() {
        val build = BuildWeekRound(Day.entries)
        assertEquals(false, build.hang(Day.MONDAY))
        assertEquals("ʃenˈi", build.missReading?.ipa)
        assertEquals("ʃenˈi", RideRound(Day.SUNDAY, 1, 0).completionReading.ipa)
        assertTrue(RideRound(Day.MONDAY, 1, 0).question.ipa.endsWith("jˈom ʃenˈi"))
    }

    @Test fun onlyTheNextDayHangs() {
        val round = BuildWeekRound(Day.entries)
        assertEquals(false, round.hang(Day.SHABBAT))
        assertNull(round.hang(Day.SUNDAY))
        // A day that hangs already only tells its name.
        assertNull(round.hang(Day.SUNDAY))
        assertEquals(1, round.hung)
    }

    @Test fun weekGoesAround() {
        assertEquals(Day.SUNDAY, Day.SHABBAT.plus(1))
        assertEquals(Day.SHABBAT, Day.SUNDAY.plus(-1))
        assertEquals(Day.SUNDAY, Day.FRIDAY.plus(2))
        val ride = RideRound(Day.SHABBAT, 1, 0)
        assertEquals("איזה יום בא אחרי שבת?", ride.question.text)
        assertNull(ride.pick(Day.SHABBAT))
        assertEquals(false, ride.pick(Day.FRIDAY))
        assertTrue(ride.pick(Day.SUNDAY) == true)
    }
}
