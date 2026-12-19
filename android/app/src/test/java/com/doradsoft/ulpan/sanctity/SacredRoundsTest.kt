package com.doradsoft.ulpan.sanctity

import com.doradsoft.ulpan.Difficulty
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class SacredRoundsTest {
    @Test fun degreesAndBoundaries() {
        assertEquals(listOf("עיירות מוקפות חומה", "ירושלים", "הר הבית", "החיל", "עזרת נשים", "עזרת ישראל",
            "עזרת כהנים", "בין האולם ולמזבח", "ההיכל", "קודש הקודשים"), degrees.map { it.text })
        val city = campRounds(Difficulty.LITTLE, Random(4)).last()
        assertEquals(listOf("מחנה ישראל", "מחנה לויה", "מחנה שכינה"), city.labels.map { it.text })
        assertEquals("משער העזרה פנימה", city.placeName(2))
        repeat(30) { seed ->
            val boards = sanctityRounds(Difficulty.BIG, Random(seed))
            assertEquals(degrees.toSet(), boards.flatMap { it.labels }.toSet())
            for (board in boards) assertEquals(degrees.subList(board.start, board.start + 3), board.labels)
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
        assertEquals("מזרח", rounds[3].placeName(0))
        assertEquals("רביעי", rounds.last().placeName(3))
        assertTrue(rounds[3].target(0).first > rounds[3].target(2).first)
        assertTrue(rounds[6].target(1).second < rounds[6].target(2).second)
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
