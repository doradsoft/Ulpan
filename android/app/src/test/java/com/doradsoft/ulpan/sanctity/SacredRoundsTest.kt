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
        var sawNonContiguous = false
        repeat(30) { seed ->
            val boards = sanctityRounds(Difficulty.BIG, Random(seed))
            assertEquals(degrees.toSet(), boards.flatMap { it.labels }.toSet())
            for (board in boards) {
                assertEquals(3, board.ranks.distinct().size)
                assertEquals(board.ranks.sorted(), board.ranks)
                assertEquals(board.ranks.map(degrees::get), board.labels)
                if (board.ranks.last() - board.ranks.first() > 2) sawNonContiguous = true
            }
        }
        assertTrue(sawNonContiguous)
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
        for (board in campRounds(level, rng) + tribeRounds(level, rng) + sanctityRounds(level, rng)) {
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
