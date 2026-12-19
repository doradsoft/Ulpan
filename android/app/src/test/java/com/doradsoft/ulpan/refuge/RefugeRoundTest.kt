package com.doradsoft.ulpan.refuge

import androidx.compose.ui.geometry.Offset
import com.doradsoft.ulpan.Difficulty
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class RefugeRoundTest {
    @Test
    fun beginnersVisitThreeCitiesAtATimeAndEachCityTwice() {
        fun deal(seed: Int) = refugeRounds(Difficulty.LITTLE, Random(seed))
        assertThrows(IllegalArgumentException::class.java) { refugeRounds(Difficulty.BABY, Random(0)) }
        val starts = mutableSetOf<List<RefugeCity>>()
        repeat(50) { seed ->
            val rounds = deal(seed)
            assertEquals(4, rounds.size)
            assertEquals(setOf(0, 3), rounds.take(2).map { it.cities.count(RefugeCity::west) }.toSet())
            assertEquals(setOf(1, 2), rounds.takeLast(2).map { it.cities.count(RefugeCity::west) }.toSet())
            assertEquals(rounds.map { it.cities to it.tray }, deal(seed).map { it.cities to it.tray })
            starts += rounds.first().tray.map { rounds.first().cities[it] }
            for (pair in rounds.chunked(2)) {
                assertEquals(RefugeCity.entries.toSet(), pair.flatMap { it.cities }.toSet())
            }
            for (round in rounds) {
                assertEquals(3, round.count)
                assertEquals(listOf(0, 1, 2), round.tray.sorted())
                for ((i, city) in round.cities.withIndex()) {
                    assertEquals(city.clue, round.pieceReading(i))
                    assertTrue(round.pieceReading(i).text.startsWith(city.city.text))
                    assertTrue(round.placeName(i).contains(city.region))
                }
            }
        }
        assertTrue(starts.size > 2)
    }

    @Test
    fun sixRegionsPairAcrossTheJordanAsInMakkotWithoutRevealingAnswers() {
        val big = refugeRounds(Difficulty.BIG, Random(7)).single()
        val teen = refugeRounds(Difficulty.TEEN, Random(7)).single()
        val west = big.cities.filter { it.west }.sortedBy { it.y }
        val east = big.cities.filterNot { it.west }.sortedBy { it.y }
        assertEquals(listOf("קדש בגליל", "שכם בהר אפרים", "חברון בהר יהודה"), west.map { it.clue.text })
        assertEquals(listOf("גולן בבשן", "ראמות בגלעד", "בצר בארץ המישור"), east.map { it.clue.text })
        assertTrue(west.all { it.x < 540 })
        assertTrue(east.all { it.x > 610 })
        assertTrue(west.zip(east).all { (a, b) -> abs(a.y - b.y) < 100 })
        for (round in listOf(big, teen)) {
            assertEquals((0 until 6).toList(), round.tray.sorted())
            assertTrue(round.source.contains("משוערים"))
            assertEquals(6, round.cities.indices.map { round.placeName(it) }.distinct().size)
            for ((i, city) in round.cities.withIndex()) {
                assertEquals(city.city, round.pieceReading(i))
                assertFalse(round.placeName(i).contains(city.city.text))
                assertEquals(round === big, round.placeName(i).contains(city.region))
            }
        }
    }

    @Test
    fun positionsAndDropZonesAreDistinctInBothOrientations() {
        val boards = refugeRounds(Difficulty.LITTLE, Random(6)) + refugeRounds(Difficulty.TEEN, Random(3))
        val viewports = listOf(288 to 325, 340 to 526, 380 to 342, 690 to 291, 602 to 510, 1070 to 547)
        for (round in boards) for ((w, h) in viewports) for (density in listOf(1f, 2.625f)) {
            val layout = round.layout(w * density, h * density, density)
            val zones = layout.pockets + layout.places
            assertEquals(round.count * 2, zones.size)
            for (box in zones) {
                assertTrue(box.left >= -.01f && box.top >= -.01f)
                assertTrue(box.right <= w * density + .01f && box.bottom <= h * density + .01f)
                assertTrue(box.width >= 47.99f * density && box.height >= 47.99f * density)
                assertEquals(1, zones.count { it.overlaps(box) })
            }
            assertTrue(layout.pockets.none { layout.board.overlaps(it) })
            for ((id, city) in round.cities.withIndex()) {
                val pin = layout.board.topLeft + Offset(layout.board.width * city.x / 1000,
                    layout.board.height * city.y / 1200)
                assertTrue(layout.places[id].contains(pin))
                assertEquals(id, layout.dropAt(pin, id))
                val other = (id + 1) % round.count
                assertEquals(other, layout.dropAt(layout.places[other].center, id))
                assertNull(layout.dropAt(layout.pockets[id].center, id))
            }
        }
    }
}
