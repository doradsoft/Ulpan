package com.doradsoft.ulpan.blessings

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.matching.MatchState
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class FragranceTest {
    @Test fun eachItemHasItsSpecificWeekdayBlessing() {
        val cases = mapOf(
            "בורא עצי בשמים" to setOf("הדס", "ורד", "יסמין", "רוזמרין", "יערה"),
            "בורא עשבי בשמים" to setOf("סיגל ריחני", "יקינתון", "נרקיס בר בעל גבעול רך", "ריחן רך וחד־שנתי"),
            "הנותן ריח טוב בפירות" to setOf("תפוח", "תפוז", "אתרוג", "אננס"),
            "בורא מיני בשמים" to setOf("ורד וסיגל", "הדס ויקינתון", "רוזמרין וסיגל", "יסמין ויקינתון")
                .map { "$it טחונים יחד" }.toSet(),
        )
        assertEquals(cases, Fragrance.entries.groupBy { it.blessing.words.text }
            .mapValues { (_, items) -> items.map { it.label.text }.toSet() })
        assertEquals(Fragrance.entries.size, Fragrance.entries.map { it.image }.distinct().size)
        assertEquals(listOf("עץ", "עשב", null, null), ScentBlessing.entries.map { it.clue })
    }

    @Test fun shuffledBoardsAreSolvableWithoutReusingAnyIllustration() {
        val levels = listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN)
        assertEquals(levels.toSet(), Game.FRAGRANCE.levels)
        for ((index, level) in levels.withIndex()) {
            val expected = ScentBlessing.entries.take(index + 2).toSet()
            val openings = mutableSetOf<Set<Fragrance>>()
            val seen = mutableSetOf<Fragrance>()
            repeat(32) { seed ->
                val game = FragranceGame(level, Random(seed))
                val boards = fragranceBoards(level, Random(seed))
                assertEquals(4, game.pages)
                assertEquals(game.opening, boards.first().toSet())
                openings.add(game.opening)
                assertEquals(game.pages * expected.size, boards.flatten().distinct().size)
                seen.addAll(boards.flatten())
                var state = MatchState(seed)
                for (board in boards) {
                    assertEquals(expected, board.map { it.blessing }.toSet())
                    val items = game.first(state)
                    assertEquals(board.toSet(), items.toSet())
                    val answers = game.second(state).map { it.blessing }
                    val wrong = answers.indexOfFirst { it != items.first().blessing }
                    val miss = game.pickSecond(game.pickFirst(state, 0), wrong)
                    assertTrue(miss.mismatch && miss.matched.isEmpty())
                    for ((slot, item) in items.withIndex()) {
                        state = game.pickFirst(game.pickSecond(state, answers.indexOf(item.blessing)), slot)
                    }
                    assertTrue(game.solved(state))
                    state = game.advance(state)
                }
                assertEquals(0, state.page)
            }
            assertTrue(openings.size > 4)
            assertEquals(Fragrance.entries.filter { it.blessing in expected }.toSet(), seen)
        }
    }
}
