package com.doradsoft.ulpan.blessings

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.matching.MatchState
import org.junit.Assert.*
import org.junit.Test

class BlessingsTest {
    @Test
    fun eachPageHasOneFoodForEachAnswerAndOnlyProduceOnThePictureBoards() {
        for (level in Difficulty.entries) {
            for (seed in 1..30) {
                val boards = foodBoards(level, seed)
                assertEquals(4, boards.size)
                val game = BlessingsGame(level, seed)
                val expected = listOf(2, 2, 4, 6)[level.ordinal]
                val used = boards.flatten()
                val produce = setOf(Blessing.GROUND, Blessing.TREE)
                val available = if (level <= Difficulty.LITTLE)
                    Food.entries.filter { it.blessing in produce } else Food.entries
                assertTrue(available.containsAll(used))
                assertTrue(used.containsAll(available.filter { it.blessing !in produce }))
                assertEquals(used.toSet(), game.foods)
                assertEquals(8, used.filter { it.blessing in produce }.distinct().size)
                assertEquals(8, used.count { it.blessing in produce })
                var state = MatchState(seed)
                for (board in boards) {
                    val choices = board.map { it.blessing }.toSet()
                    assertEquals(expected, board.size)
                    assertEquals(board.size, choices.size)
                    assertTrue(choices.containsAll(produce))
                    if (level <= Difficulty.LITTLE) assertTrue(choices.all { it.picture != null })
                    if (level == Difficulty.TEEN) assertEquals(Blessing.entries.toSet(), choices)
                    val items = game.first(state)
                    assertEquals(items, game.first(state.copy()))
                    assertEquals(board.toSet(), items.toSet())
                    for ((i, food) in items.withIndex()) {
                        val second = game.second(state).indexOfFirst { it.blessing == food.blessing }
                        state = game.pickSecond(game.pickFirst(state, i), second)
                    }
                    assertTrue(game.solved(state))
                    state = game.advance(state)
                }
                assertEquals(0, state.page)
            }
        }
    }

    @Test
    fun everyLevelSamplesProduceAcrossSessionsWithoutExhaustingItInOnePlay() {
        assertEquals(Blessing.GROUND, Food.STRAWBERRY.blessing)
        for (food in listOf(Food.PLUM, Food.PEAR, Food.APRICOT)) assertEquals(Blessing.TREE, food.blessing)
        for (level in Difficulty.entries) {
            val sessions = (1..40).map { BlessingsGame(level, it).foods }
            assertTrue(sessions.distinct().size > 1)
            for (blessing in listOf(Blessing.GROUND, Blessing.TREE)) {
                val available = Food.entries.filter { it.blessing == blessing }.toSet()
                assertEquals(available, sessions.flatten().filter { it.blessing == blessing }.toSet())
                assertTrue(sessions.none { it.containsAll(available) })
            }
        }
    }

    @Test
    fun produceNamesGiveNoAnswerAndTheAnswerCardsReadTheBlessing() {
        assertEquals("בורא פרי העץ", Blessing.TREE.words.text)
        assertEquals("בורא פרי האדמה", Blessing.GROUND.words.text)
        for (food in Food.entries) {
            assertFalse(food.label.text.contains("עץ"))
            assertFalse(food.label.text.contains("אדמה"))
        }
        assertTrue((1..30).map { foodBoards(Difficulty.LITTLE, it).first() }.distinct().size > 2)
        for (level in Difficulty.entries) {
            val game = BlessingsGame(level, 1)
            assertSame(game.prompts, game.prompts)
        }
    }
}
