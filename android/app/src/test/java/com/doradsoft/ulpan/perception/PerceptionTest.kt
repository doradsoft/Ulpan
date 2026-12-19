package com.doradsoft.ulpan.perception

import androidx.compose.ui.geometry.Offset
import com.doradsoft.ulpan.Difficulty
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class PerceptionTest {
    @Test
    fun compareTwoAnimalsAndUseSuperlativesOnlyForGroups() {
        val group = listOf(Animal.RABBIT, Animal.GOAT, Animal.CAMEL)
        for (scaled in listOf(true, false)) {
            val pair = group.take(2)
            assertEquals("איזו חיה גבוהה יותר?", SizeRound(pair, scaled, true).question.text)
            assertEquals("איזו חיה נמוכה יותר?", SizeRound(pair, scaled, false).question.text)
            assertEquals("איזו חיה הכי גבוהה?", SizeRound(group, scaled, true).question.text)
            assertEquals("איזו חיה הכי נמוכה?", SizeRound(group, scaled, false).question.text)
        }
    }

    @Test
    fun sizesUseDistinctWellSeparatedAdultsAndOnlyScaleTheEasierCards() {
        for (level in Difficulty.entries) {
            val deals = (0..15).map { seed ->
                val rounds = sizeRounds(level, Random(seed))
                assertEquals(5, rounds.map { it.animals.toSet() }.distinct().size)
                for (round in rounds) {
                    val heights = round.animals.map { it.shoulderCm!! }.sorted()
                    assertEquals(if (level == Difficulty.TEEN) 3 else 2, heights.size)
                    assertTrue(heights.zipWithNext().all { (a, b) -> b >= a * 1.55f })
                    assertEquals(if (round.tallest) heights.last() else heights.first(), round.winner.shoulderCm)
                    assertNull(round.onNumber(-1))
                    for ((i, animal) in round.animals.withIndex()) {
                        assertEquals(animal == round.winner, round.onNumber(i))
                        val expected = if (level <= Difficulty.LITTLE)
                            animal.shoulderCm!!.toFloat() / heights.last() else 1f
                        assertEquals(expected, round.pictureScale(animal), .0001f)
                    }
                }
                rounds.map { it.animals }
            }
            assertEquals(deals.first(), sizeRounds(level, Random(0)).map { it.animals })
            assertTrue(deals.distinct().size > 1)
        }
    }

    @Test
    fun eachFoodFitsOneVesselAndEachArkGroupCollectsSeveralSpecies() {
        for (level in Difficulty.entries) {
            for (round in plateRounds(level, Random(23))) {
                assertEquals(round.pieces.sorted(), round.targets.sorted())
                assertEquals(round.total, round.targets.size)
                for (piece in round.pieces.indices) {
                    val correct = round.targets.indexOf(round.pieces[piece])
                    assertEquals(listOf(correct), round.targets.indices.filter { round.accepts(piece, it) })
                }
                checkDrops(round)
            }
            for (round in arkRounds(level, Random(47))) {
                assertEquals(ArkGroup.entries.toSet(), round.targets.toSet())
                val state = checkDrops(round)
                for ((slot, group) in round.targets.withIndex()) {
                    val animals = round.contents(state, slot)
                    assertEquals(level.ordinal + 1, animals.size)
                    for (animal in animals) {
                        val clean = animal in setOf(Animal.COW, Animal.GOAT, Animal.SHEEP, Animal.DEER,
                            Animal.GAZELLE, Animal.IBEX, Animal.BUFFALO)
                        assertEquals(if (clean) 7 else 2, group.copies)
                    }
                }
            }
        }
    }

    @Test
    fun tableSettingsChangeBothFoodsAndSizesWhileKeepingBreadInTheSession() {
        for (level in Difficulty.entries) {
            val deals = (0..40).map { seed ->
                val boards = plateRounds(level, Random(seed))
                val settings = boards.map { it.setting }
                assertEquals(5, settings.size)
                assertEquals(5, settings.distinct().size)
                assertTrue(TableSetting.BREAD in settings)
                assertEquals(5, boards.map { it.pieces.sorted() }.distinct().size)
                assertEquals(boards.map { it.setting to it.pieces },
                    plateRounds(level, Random(seed)).map { it.setting to it.pieces })
                for (board in boards) {
                    val sizes = board.pieces.sorted()
                    assertEquals(listOf(2, 3, 4, 4)[level.ordinal], sizes.size)
                    assertEquals(100, sizes.last())
                    val gaps = listOf(48..57, 24..28, 17..19, 12..15)[level.ordinal]
                    assertTrue(sizes.zipWithNext().all { (a, b) -> b - a in gaps })
                    val food = board.setting.food.text
                    val vessel = board.setting.vessel
                    assertEquals("התאימו כל $food ל$vessel לפי הגודל", board.question.text)
                    for ((i, size) in sizes.withIndex()) {
                        assertEquals("$food בגודל ${i + 1} מתוך ${sizes.size}", board.pieceName(size))
                        assertEquals("$vessel בגודל ${i + 1} מתוך ${sizes.size}", board.targetName(size))
                        assertEquals(food, board.reading(size).text)
                    }
                }
                settings
            }
            assertEquals(TableSetting.entries.toSet(), deals.flatten().toSet())
            assertTrue(deals.map { it.toSet() }.distinct().size > 1)
            assertTrue(deals.map { it.first() }.distinct().size > 1)
        }
    }

    @Test
    fun arkDealsDifferentSpeciesOnEveryBoardEvenAtTheHardestLevel() {
        for (level in Difficulty.entries) for (seed in 0..30) {
            val sets = arkRounds(level, Random(seed)).map { it.pieces.toSet() }
            assertEquals(5, sets.distinct().size)
            assertEquals(sets, arkRounds(level, Random(seed)).map { it.pieces.toSet() })
            assertEquals(minOf(Animal.entries.size, 10 * (level.ordinal + 1)), sets.flatten().distinct().size)
            for ((previous, next) in sets.zipWithNext()) {
                assertEquals(if (level == Difficulty.TEEN) 2 else 0, previous.intersect(next).size)
            }
        }
    }

    private fun checkDrops(round: DropRound<*, *>) = with(round) {
        var state = start
        for (piece in pieces.indices.reversed()) {
            val good = targets.indices.single { accepts(piece, it) }
            val bad = targets.indices.first { it != good }
            assertSame(state, drop(state, piece, bad))
            state = drop(pickFirst(state, piece), piece, good)
            assertTrue(piece in state.matched)
            assertNull(state.first)
            assertSame(state, drop(state, piece, good))
            assertEquals(piece == 0, solved(state))
        }
        state
    }

    @Test
    fun gravityFallsIntoTheLaneBelowTheReleaseInBothOrientations() {
        for ((width, height) in listOf(330f to 500f, 820f to 285f)) {
            val layout = DropLayout(width, height, 8, 2, 7f)
            assertTrue(layout.targets[0].center.x > layout.targets[1].center.x)
            for (piece in layout.pieces) assertNull(layout.lane(piece.center))
            for ((i, target) in layout.targets.withIndex()) {
                assertEquals(i, layout.lane(target.center))
                assertEquals(i, layout.lane(Offset(target.center.x, height / 2)))
            }
            assertNull(layout.lane(Offset(-1f, height)))
        }
    }
}
