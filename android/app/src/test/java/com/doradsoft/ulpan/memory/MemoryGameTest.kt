package com.doradsoft.ulpan.memory

import android.icu.util.HebrewCalendar
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.HebrewDay
import com.doradsoft.ulpan.Parasha
import com.doradsoft.ulpan.pictures.PictureScene
import com.doradsoft.ulpan.pictures.PictureScene.*
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class MemoryGameTest {
    private val game = MemoryGame(listOf(EDEN, ARK, EDEN, ARK))

    @Test
    fun eachPaintingHasDistinctSpokenObjectsAndEachFrameContainsItsClue() {
        val scenes = PictureScene.entries
        val names = scenes.map { it.memorySubject.name }
        assertEquals(scenes.size, names.map { it.text }.distinct().size)
        for (scene in scenes) {
            val subjects = scene.memorySubjects()
            assertTrue(scene.name, subjects.size >= 2)
            for (crop in subjects) {
                val clue = scene.details.single { it.name === crop.name }
                assertTrue(crop.name.ipa.isNotBlank())
                assertTrue(crop.left >= 0 && crop.right <= scene.width)
                assertTrue(crop.top >= 0 && crop.bottom <= scene.height)
                assertTrue(clue.x in crop.left until crop.right && clue.y in crop.top until crop.bottom)
                assertTrue((crop.right - crop.left) * (crop.bottom - crop.top) < scene.width * scene.height / 5)
            }
        }
        assertEquals(names, MemoryRound(MemoryGame(scenes + scenes)).readings)
    }

    @Test
    fun aTurnNeedsTwoDifferentUnmatchedCardsAndAMismatchPausesPlay() {
        val initial = MemoryState()
        val first = game.flip(initial, 2)
        assertEquals(MemoryState(first = 2), first)
        assertSame(first, first.conceal())
        for (index in listOf(-1, 2, 4)) assertSame(first, game.flip(first, index))
        val miss = game.flip(first, 1)
        assertEquals(MemoryState(first = 2, second = 1, moves = 1), miss)
        assertEquals(listOf(1, 2), game.deck.indices.filter(miss::revealed))
        for (index in game.deck.indices) assertSame(miss, game.flip(miss, index))
        assertEquals(MemoryState(moves = 1), miss.conceal())
    }

    @Test
    fun pairsStayVisibleAcrossLaterMistakesAndFinishingLocksTheBoard() {
        val board = MemoryGame(listOf(EDEN, ARK, EDEN, CAMP, ARK, CAMP))
        fun turn(state: MemoryState, a: Int, b: Int) = board.flip(board.flip(state, a), b)
        val found = turn(MemoryState(), 2, 0)
        assertEquals(MemoryState(matched = setOf(0, 2), moves = 1), found)
        assertSame(found, board.flip(found, 0))
        val afterMiss = turn(found, 1, 5).conceal()
        assertEquals(listOf(0, 2), board.deck.indices.filter(afterMiss::revealed))
        val final = turn(turn(afterMiss, 4, 1), 3, 5)
        assertEquals(MemoryState(matched = board.deck.indices.toSet(), moves = 4), final)
        for (index in board.deck.indices) assertSame(final, board.flip(final, index))
    }

    @Test
    fun rejectEmptyAndUnpairedDecks() {
        for (deck in listOf(emptyList(), listOf(ARK), listOf(ARK, ARK, ARK, EDEN))) {
            assertThrows(IllegalArgumentException::class.java) { MemoryGame(deck) }
        }
    }

    @Test
    fun eachLevelDealsThreeSeededBoardsUsingAllAvailableVariety() {
        val day = HebrewDay(HebrewCalendar.HESHVAN, 1)
        for ((level, pairs) in Difficulty.entries.zip(listOf(2, 4, 6, 10))) {
            fun deal(seed: Int) = dealMemoryGames(level, Random(seed), day)
            val boards = deal(7)
            assertEquals(3, boards.size)
            assertEquals(boards.map { it.deck }, deal(7).map { it.deck })
            assertNotEquals(boards.map { it.deck }, deal(8).map { it.deck })
            for (board in boards) {
                assertEquals(pairs, board.pairCount)
                assertEquals(pairs, board.deck.distinct().size)
                assertTrue(board.deck.groupingBy { it }.eachCount().values.all { it == 2 })
            }
            assertEquals(minOf(pairs * 3, PictureScene.entries.size), boards.flatMap { it.deck }.distinct().size)
        }
    }

    @Test
    fun pesachKeepsRoomForOtherSubjectsAndEveryPairHasItsOwnSpokenName() {
        val day = HebrewDay(HebrewCalendar.NISAN, 15)
        for (seed in 0..40) {
            val boards = dealMemoryGames(Difficulty.TEEN, Random(seed), day)
            assertEquals(9, boards.first().deck.distinct().count { it.matches(day) })
            assertEquals(30, boards.flatMap { it.deck }.distinct().size)
            for (board in boards) {
                assertEquals(10, board.subjects.values.map { it.name.text }.distinct().size)
            }
        }
    }

    @Test
    fun noachAndShavuotFeatureSeasonalSceneFirstAndRotateFreshPaintingsAcrossBoards() {
        for (today in listOf(HebrewDay(HebrewCalendar.HESHVAN, 3, setOf(Parasha.NOACH)),
                            HebrewDay(HebrewCalendar.SIVAN, 6))) {
            val sets = dealMemoryGames(Difficulty.BABY, Random(12), today).map { it.deck.toSet() }
            assertEquals(3, sets.distinct().size)
            assertEquals(6, sets.flatten().distinct().size)
            assertEquals(1, sets.first().count { it.matches(today) })
        }
    }

    @Test
    fun bothThePortionAndOccasionGetPriorityOnOpeningBoardWhileLaterBoardsRotateFreshly() {
        val day = HebrewDay(HebrewCalendar.TISHRI, 16, setOf(Parasha.BERESHIT))
        val boards = dealMemoryGames(Difficulty.LITTLE, Random(21), day)
        val preferred = setOf(HARVEST, EDEN)
        assertTrue(boards.first().deck.containsAll(preferred))
        assertEquals(12, boards.flatMap { it.deck }.distinct().size)
        val openingSubjects = (0..25).map { seed ->
            dealMemoryGames(Difficulty.LITTLE, Random(seed), day).first().subjectOf(EDEN).name.text
        }.toSet()
        assertTrue(openingSubjects.size >= 2)
    }
}
