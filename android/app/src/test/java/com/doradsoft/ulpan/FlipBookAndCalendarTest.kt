package com.doradsoft.ulpan

import com.doradsoft.ulpan.clock.hebrewCalendarRounds
import com.doradsoft.ulpan.clock.hebrewYearPages
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class FlipBookAndCalendarTest {
    @Test
    fun flipBookModelEnforcesBoundsAndRtlTurnAngles() {
        val m = FlipBookModel(pageCount = 12, currentPage = 0, rtl = true)
        assertFalse(m.canGoPrev)
        assertTrue(m.canGoNext)
        assertEquals(0, m.prev().clampedPage)
        assertEquals(1, m.next().clampedPage)
        assertEquals(11, m.jumpTo(99).clampedPage)
        assertFalse(m.jumpTo(11).canGoNext)
        // RTL forward flip rotates around right spine from 0 to +180 degrees; LTR from 0 to -180.
        assertEquals(90f, m.turnAngle(0.5f, forward = true), 0.01f)
        assertEquals(-90f, m.copy(rtl = false).turnAngle(0.5f, forward = true), 0.01f)
        assertTrue(m.foldShadowAlpha(0.5f) > m.foldShadowAlpha(0.1f))
    }

    @Test
    fun hebrewYearPagesMatchAstronomicalLengthsLeapYearsAndGregorianDates() {
        val y5786 = hebrewYearPages(5786) // Common year 5786 (354 days, 12 months)
        assertEquals(12, y5786.size)
        assertEquals(354, y5786.sumOf { it.daysCount })
        // 1 Tishri 5786 = Tuesday, September 23, 2025
        assertEquals(2, y5786.first().firstWeekday)
        assertEquals(Triple(2025, 9, 23), y5786.first().gregorianOf(1))
        // Shevat always has 30 days -> Adar has 2-day Rosh Chodesh
        val adar5786 = y5786.single { it.monthSlot == 6 }
        assertEquals("אדר", adar5786.name)
        assertTrue(adar5786.roshChodeshTwoDays)

        val y5787 = hebrewYearPages(5787) // Leap year 5787 (13 months: Adar I + Adar II)
        assertEquals(13, y5787.size)
        // 1 Tishri 5787 = Shabbat, September 12, 2026
        assertEquals(6, y5787.first().firstWeekday)
        assertEquals(Triple(2026, 9, 12), y5787.first().gregorianOf(1))
        assertEquals("אדר א׳", y5787.single { it.monthSlot == 5 }.name)
        assertEquals(30, y5787.single { it.monthSlot == 5 }.daysCount)
        assertEquals("אדר ב׳", y5787.single { it.monthSlot == 6 }.name)
        assertEquals(29, y5787.single { it.monthSlot == 6 }.daysCount)
    }

    @Test
    fun hebrewCalendarRoundsEnforceFlipLockOnLittleAndSolveAcrossAllLevels() {
        for (level in listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN)) {
            val rounds = hebrewCalendarRounds(level, Random(level.ordinal + 80))
            assertEquals(4, rounds.size)
            for (round in rounds) {
                assertEquals(level != Difficulty.LITTLE, round.task.canFlip)
                assertTrue(round.task.targets.isNotEmpty())
                // Tap a non-target day -> returns false without solving
                val firstPage = round.task.startPage
                val wrongDay = (1..round.task.pages[firstPage].daysCount)
                    .firstOrNull { com.doradsoft.ulpan.clock.CalendarTarget(firstPage, it) !in round.task.targets }
                if (wrongDay != null) {
                    assertEquals(false, round.tapDay(firstPage, wrongDay))
                }
                // Solve by tapping every required target
                var solved: Boolean? = null
                for (t in round.task.targets) {
                    round.setPage(t.monthIndex)
                    solved = round.tapDay(t.monthIndex, t.day)
                }
                assertEquals(true, solved)
            }
        }
    }
}
