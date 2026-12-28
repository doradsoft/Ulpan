package com.doradsoft.ulpan.boards

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.HebrewDay
import com.doradsoft.ulpan.Parasha
import com.doradsoft.ulpan.pictures.dealScenes
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class SlidingPictureTest {
    @Test
    fun everyScrambleReversesThroughTheSameLegalMovesAtEachLevel() {
        val levels = mapOf(Difficulty.LITTLE to (3 to 8), Difficulty.BIG to (4 to 32), Difficulty.TEEN to (5 to 80))
        assertEquals(levels.keys, Game.SLIDING_PICTURE.levels)
        for ((level, settings) in levels) {
            val (side, steps) = settings
            val starts = mutableSetOf<List<Int>>()
            repeat(80) { seed ->
                val deal = SlidingDeal(level, Random(seed))
                val play = SlidingPosition(deal)
                assertEquals(side, deal.side)
                assertEquals(steps, deal.solution.size)
                assertEquals((0 until side * side).toList(), play.tiles.sorted())
                assertTrue(play.tiles.indices.count { play.tiles[it] != it } > 2)
                starts.add(play.tiles)
                var previous = -1
                for ((index, from) in deal.solution.withIndex()) {
                    val blank = play.blank
                    assertNotEquals(previous, from)
                    assertEquals(1, abs(from / side - blank / side) + abs(from % side - blank % side))
                    val id = play.tiles[from]
                    play.slide(from)
                    assertEquals(id, play.tiles[blank])
                    assertEquals(from, play.blank)
                    assertEquals(index == steps - 1, play.complete)
                    previous = blank
                }
                assertEquals(side * side - 1, play.blank)
                play.slide(play.blank - 1)
                assertTrue(play.complete)
            }
            assertTrue(starts.size > 25)
        }
    }

    @Test
    fun noWrappingDiagonalOrLongJumpAndUndoOnlyRecordsLegalMoves() {
        val deal = SlidingDeal(Difficulty.BIG, Random(152))
        assertFalse(deal.neighbors(3, 4))
        assertFalse(deal.neighbors(3, 6))
        assertFalse(deal.neighbors(1, 9))
        assertTrue(deal.neighbors(3, 7))
        val play = SlidingPosition(deal)
        for (slot in -1..16) {
            if (!play.canSlide(slot)) play.slide(slot)
        }
        assertFalse(play.canUndo)
        assertEquals(deal.initial, play.tiles)
        play.slide(deal.solution.first())
        val afterFirst = play.tiles
        play.slide(deal.solution[1])
        play.slide(play.blank)
        play.undo()
        assertEquals(afterFirst, play.tiles)
        play.undo()
        play.undo()
        assertFalse(play.canUndo)
        assertEquals(deal.initial, play.tiles)
        deal.solution.take(5).forEach(play::slide)
        play.restart()
        assertEquals(deal.initial, play.tiles)
        assertFalse(play.canUndo)
    }

    @Test
    fun usesTheSameThreeDatedStoriesAndCaptionsAsThePaintingGames() {
        val today = HebrewDay(1, 4, setOf(Parasha.NOACH))
        val rounds = slidingPictureRounds(Difficulty.LITTLE, Random(152), today).map { it as SlidingPictureRound }
        assertEquals(dealScenes(Random(152), today), rounds.map { it.scene })
        assertEquals(3, rounds.map { it.scene }.distinct().size)
        assertTrue(rounds.first().scene.matches(today))
        for (round in rounds) {
            assertEquals(round.scene.story, round.source)
            assertNotNull(round.caption)
            assertEquals("השלימו את התמונה", round.question.text)
        }
    }
}
