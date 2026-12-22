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
                val rings = stages[0] as SacredRound
                assertEquals(Formation.RANKS, rings.formation)
                assertEquals(degrees, rings.labels)
                assertEquals((0..9).toList(), rings.ranks)
                assertEquals(level == Difficulty.LITTLE, rings.clue(0).isNotEmpty())

                val map = stages[1] as SanctityMapRound
                assertEquals(expectedSteps, map.stations.size)
                assertEquals(expectedSteps, map.stations.distinct().size)
                assertTrue(map.stations.any { it in 0..2 } && map.stations.any { it in 3..6 } && map.stations.any { it in 7..9 })
                for ((i, station) in map.stations.withIndex()) {
                    val opts = map.optionsByStation[i]
                    assertEquals(4, opts.distinct().size)
                    assertTrue(station in opts)
                }

                val tour = stages[2] as SanctityTourRound
                assertEquals(expectedSteps, tour.steps.size)
                if (level == Difficulty.LITTLE) assertTrue(tour.steps.all { it.inward })
                else assertTrue(tour.steps.any { it.inward } && tour.steps.any { !it.inward })
                for ((i, step) in tour.steps.withIndex()) {
                    assertTrue(step.from in degrees.indices && step.answer in degrees.indices)
                    val opts = tour.optionsByStep[i]
                    assertEquals(4, opts.distinct().size)
                    assertTrue(step.answer in opts)
                    assertFalse(step.from in opts)
                }
            }
        }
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
            listOf(sanctityRounds(level, rng).first() as SacredRound)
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
