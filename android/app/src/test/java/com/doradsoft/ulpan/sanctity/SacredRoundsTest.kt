package com.doradsoft.ulpan.sanctity

import com.doradsoft.ulpan.Difficulty
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class SacredRoundsTest {
    @Test fun degreesAndBoundaries() {
        assertEquals(listOf("עיירות מוקפות חומה", "ירושלים", "הר הבית", "החיל", "עזרת נשים", "עזרת ישראל",
            "עזרת כהנים", "בין האולם ולמזבח", "ההיכל", "קודש הקודשים"), degrees.map { it.text })
        val city = campRounds(Difficulty.LITTLE, Random(4)).single { it.formation == Formation.CITY }
        assertEquals(listOf("מחנה ישראל", "מחנה לויה", "מחנה שכינה"), city.labels.map { it.text })
        assertEquals("משער העזרה פנימה", city.placeName(2))
        for (level in listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN)) {
            val expectedSteps = when (level) {
                Difficulty.LITTLE -> 4
                Difficulty.BIG -> 5
                else -> 6
            }
            repeat(20) { seed ->
                val stages = sanctityRounds(level, Random(seed))
                assertEquals(3, stages.size)
                val rings = stages[2] as SacredRound
                assertEquals(Formation.RANKS, rings.formation)
                assertEquals(degrees, rings.labels)
                assertEquals((0..9).toList(), rings.ranks)
                assertEquals(level == Difficulty.LITTLE, rings.clue(0).isNotEmpty())

                val map = stages[1] as SanctityRound
                assertEquals(SanctityStage.MAP, map.stage)
                assertEquals(expectedSteps, map.stations.size)
                assertEquals(expectedSteps, map.stations.distinct().size)
                assertTrue(map.stations.any { it in 0..2 } && map.stations.any { it in 3..6 } && map.stations.any { it in 7..9 })
                for ((i, station) in map.stations.withIndex()) {
                    val opts = map.options[i]
                    assertEquals(4, opts.distinct().size)
                    assertTrue(station in opts)
                    assertEquals(station, map.target)
                    assertEquals(false, map.onNumber(opts.indexOfFirst { it != station }))
                    assertEquals(station, map.target)
                    assertEquals(if (i == map.stations.lastIndex) true else null, map.onNumber(opts.indexOf(station)))
                }

                val tour = stages[0] as SanctityRound
                assertEquals(SanctityStage.TOUR, tour.stage)
                assertEquals(degrees.indices.toList(), tour.stations)
                for ((station, opts) in tour.options.withIndex()) {
                    assertEquals(when (level) {
                        Difficulty.LITTLE -> 2
                        Difficulty.BIG -> 4
                        else -> 6
                    }, opts.distinct().size)
                    assertTrue(station in opts)
                }
            }
        }
    }

    @Test fun tourRetriesJumpsAndWrapsOnlyToUnansweredStations() {
        val tour = sanctityRounds(Difficulty.BIG, Random(19)).first() as SanctityRound
        fun choose(station: Int) = tour.onNumber(tour.options[tour.index].indexOf(station))
        assertEquals("הר הבית", degrees[tour.target].text)
        tour.hint.toggle()
        val wrong = tour.options[tour.index].first { it != tour.target }
        assertEquals(false, choose(wrong))
        assertEquals(degrees[wrong], tour.missReading)
        assertFalse(tour.hint.visible)
        tour.advance()
        assertEquals(2, tour.target)
        assertTrue(tour.completed.isEmpty())
        tour.jump(4)
        assertNull(tour.missReading)
        assertNull(choose(4))
        tour.jump(2)
        assertNull(choose(2))
        tour.jump(4)
        assertNull(choose(4))
        assertEquals(setOf(2, 4), tour.completed)
        tour.jump(2)
        for (station in listOf(3, 5, 6, 7, 8, 9, 0, 1)) {
            tour.advance()
            assertEquals(station, tour.target)
            assertEquals(if (station == 1) true else null, choose(station))
        }
        assertEquals(degrees.indices.toSet(), tour.completed)
        assertNull(choose(1))
        tour.advance()
        assertEquals(1, tour.target)
    }

    @Test fun fourBannersAndTwoDistinctViewsOfTravel() {
        val rounds = tribeRounds(Difficulty.TEEN, Random(42))
        assertEquals(9, rounds.size)
        assertEquals(listOf("יהודה יששכר זבולון", "ראובן שמעון גד", "אפרים מנשה בנימין", "דן אשר נפתלי"),
            banners.map { group -> group.joinToString(" ") { it.text } })
        rounds.chunked(3).forEach { group ->
            for (i in 0..3) assertEquals(banners[i].toSet(), group.map { it.labels[i] }.toSet())
        }
        val box = rounds.first { it.formation == Formation.BOX }
        val column = rounds.first { it.formation == Formation.COLUMN }
        assertEquals("מזרח", box.placeName(0))
        assertEquals("רביעי", column.placeName(3))
        assertEquals(1f, box.target(0).first + box.target(2).first, 0.01f)
        assertEquals(1f, box.target(1).second + box.target(3).second, 0.01f)
        assertTrue(column.target(1).second < column.target(2).second)
        val turns = (0..40).flatMap { tribeRounds(Difficulty.TEEN, Random(it)) }
            .filter { it.formation != Formation.COLUMN }.map { it.compassTurn }.toSet()
        assertEquals(setOf(0, 1, 2, 3), turns)
    }

    @Test fun targetsStayDistinctOnNarrowAndWideBoards() {
        val rng = Random(31)
        val level = Difficulty.LITTLE
        val boards = campRounds(level, rng) + tribeRounds(level, rng) +
            listOf(sanctityRounds(level, rng).last() as SacredRound)
        for (board in boards) {
            for ((w, h) in listOf(290f to 270f, 800f to 280f, 620f to 700f)) {
                val layout = board.layout(w, h, 1f)
                val areas = layout.places + layout.pockets
                for (r in areas) {
                    assertTrue(r.left >= -.01f && r.top >= -.01f && r.right <= w + .01f && r.bottom <= h + .01f)
                    assertEquals(1, areas.count { it.overlaps(r) })
                }
            }
        }
    }
}
