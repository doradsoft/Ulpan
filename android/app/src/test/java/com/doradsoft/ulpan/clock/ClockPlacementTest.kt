package com.doradsoft.ulpan.clock

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.jigsaw.dialSlot
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ClockPlacementTest {
    @Test
    fun lessonsPreserveReadingAndSettingAndReduceCluesAsChildrenAdvance() {
        for ((level, blanks) in listOf(Difficulty.LITTLE to 3, Difficulty.BIG to 6, Difficulty.TEEN to 12)) {
            val dials = mutableSetOf<List<Int>>()
            val times = mutableSetOf<ClockTime>()
            repeat(48) { seed ->
                val rounds = clockLessons(level, Random(seed))
                assertEquals(12, rounds.size)
                val pairs = rounds.chunked(3)
                val clockCards = pairs.flatMap { group ->
                    val two = group.take(2).map { it as ClockRound }
                    assertEquals(setOf(false, true), two.map { it.setting }.toSet())
                    if (level == Difficulty.LITTLE) {
                        assertFalse(two[0].setting)
                        assertTrue(two[1].setting)
                    }
                    two
                }
                assertEquals(8, clockCards.distinctBy { it.target.hour }.size)
                val dialRounds = pairs.mapNotNull { it.last() as? ClockDialRound }
                assertEquals(2, dialRounds.size)
                val hours = dialRounds.first { !it.minutes }
                val other = dialRounds.first { it !== hours }
                assertEquals(level != Difficulty.LITTLE, other.minutes)
                if (blanks < 12) assertTrue(hours.positions.intersect(other.positions).isEmpty())
                for (round in listOf(hours, other)) {
                    dials += round.positions
                    assertEquals(blanks, round.count)
                    assertEquals(blanks, round.positions.distinct().size)
                    assertEquals(round.positions.indices.toList(), round.tray.sorted())
                    assertEquals(round.tray.map(round::pieceReading), round.readings)
                    val layout = round.layout(348f, 457f, 1f)
                    for ((id, p) in round.positions.withIndex()) {
                        val slot = dialSlot(layout.board, p, 12)
                        assertEquals(slot, layout.places[id])
                        assertEquals(id, layout.dropAt(slot.center, id))
                    }
                }
                val hands = pairs.mapNotNull { it.last() as? ClockHandsRound }
                assertEquals(2, hands.size)
                assertEquals(10, (hands.map { it.target } + clockCards.map { it.target }).distinctBy { it.hour }.size)
                for (round in hands) {
                    times += round.target
                    assertEquals(level == Difficulty.TEEN, round.hideNumerals)
                    assertEquals(0, round.target.minute % clockCards.first().step)
                    assertEquals(level == Difficulty.LITTLE, round.target.minute == 0)
                    assertEquals(round.target.reading().text, round.autoReadings.single().text)
                    assertEquals(listOf(0, 1), round.tray.sorted())
                    assertEquals(12, round.marks.distinct().size)
                    assertEquals(round.target.hour % 12, round.marks[0])
                    assertEquals(round.target.minute / 5, round.marks[1])
                }
            }
            assertTrue(dials.size > 10)
            assertTrue(times.size > 5)
        }
        assertTrue(showClockNumerals(60, false))
        assertTrue(showClockNumerals(15, false))
        assertFalse(showClockNumerals(5, false))
        assertTrue(showClockNumerals(5, true))
    }

    @Test
    fun everyMinutePositionAndHourHasItsOwnRecitation() {
        val marks = (0..11).toList()
        assertEquals(listOf("00", "05", "10", "15", "20", "25", "30", "35", "40", "45", "50", "55"),
            marks.map { dialLabel(it, true) })
        assertEquals((listOf(12) + (1..11)).map { it.toString() }, marks.map { dialLabel(it, false) })
        val hours = ClockDialRound(marks, false, Random(4))
        val minutes = ClockDialRound(marks, true, Random(4))
        assertEquals("שתים עשרה", hours.pieceReading(0).text)
        assertEquals("אפס", minutes.pieceReading(0).text)
        assertEquals("חמש", minutes.pieceReading(1).text)
        assertEquals("חמישים וחמש", minutes.pieceReading(11).text)
    }

    @Test
    fun handsAcceptBothTheHourNumberAndItsAdvancedPositionBetweenHours() {
        for (minutes in listOf(60, 180 + 45, 690, 710, 25)) {
            val time = ClockTime(minutes)
            val round = ClockHandsRound(time, Random(1))
            for ((width, height) in listOf(324f to 540f, 918f to 336f)) {
                val layout = round.layout(width, height, 1f)
                val center = layout.board.center
                val radius = layout.board.width / 2
                assertEquals(2, layout.pockets.size)
                assertEquals(12, layout.places.size)
                for (id in 0..1) {
                    assertNull(layout.dropAt(center, id))
                    assertNull(layout.dropAt(layout.pockets[id].center, id))
                    for ((spot, rect) in layout.places.withIndex()) {
                        assertEquals(spot, layout.dropAt(rect.center, id))
                    }
                }
                assertEquals(0, layout.dropAt(center + direction(time.hourAngle) * (.44f * radius), 0))
                assertEquals(1, layout.dropAt(center + direction(time.minuteAngle) * (.68f * radius), 1))
            }
        }
    }
}
