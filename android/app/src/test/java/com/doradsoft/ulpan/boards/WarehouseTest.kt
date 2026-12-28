package com.doradsoft.ulpan.boards

import org.junit.Assert.*
import org.junit.Test

class WarehouseTest {
    private val floor = listOf("######", "#....#", "#....#", "#....#", "#....#", "######")
    private val light = WarehouseVerse("בראשית א׳, ג׳", listOf("יהי", "אור", "ויהי", "אור"), listOf(1, 3, 0))
    private val evening = WarehouseVerse("בראשית א׳, ח׳", listOf("ויהי", "ערב", "ויהי", "בקר", "יום", "שני"), listOf(5, 1, 3))
    private val map = WarehouseMap(floor, WarehousePosition(13, listOf(14)), listOf(8), "DRU")

    @Test
    fun aPushMovesOnlyOneCrateAndWalkingAwayNeverPullsIt() {
        val pair = WarehousePosition(13, listOf(14, 15))
        assertNull(map.move(pair, WarehouseStep.RIGHT))
        assertNull(map.move(map.initial, WarehouseStep.LEFT))
        assertEquals(-1, map.adjacent(11, WarehouseStep.RIGHT))
        val first = map.move(map.initial, WarehouseStep.RIGHT)!!
        assertEquals(WarehousePosition(14, listOf(15)), first)
        assertEquals(WarehousePosition(13, listOf(15)), map.move(first, WarehouseStep.LEFT))
        val againstWall = map.move(first, WarehouseStep.RIGHT)!!
        assertNull(map.move(againstWall, WarehouseStep.RIGHT))
        assertEquals(WarehouseStep.RIGHT, WarehouseStep.swipe(3f, -1f))
        assertEquals(WarehouseStep.UP, WarehouseStep.swipe(1f, -3f))
        assertNull(WarehouseStep.swipe(3f, 3f))
    }

    @Test
    fun hintIsComputedFromTheCurrentPositionAndUndoCanRecoverADeadEnd() {
        val round = WarehouseRound(map, light, WarehouseSession())
        assertEquals(WarehouseStep.DOWN, map.nextStep(round.position, round.words))
        assertFalse(round.move(WarehouseStep.DOWN))
        assertEquals(WarehouseStep.RIGHT, map.nextStep(round.position, round.words))
        round.reset()
        repeat(2) { round.move(WarehouseStep.RIGHT) }
        assertNull(map.nextStep(round.position, round.words))
        assertFalse(round.move(WarehouseStep.RIGHT))
        round.undo()
        assertNotNull(map.nextStep(round.position, round.words))
        round.choose(true)
        assertFalse(round.canUndo)
        assertEquals(map.initial, round.position)
        assertEquals(light, round.verse)
        assertEquals(listOf("אור"), round.words)
        assertFalse(round.move(WarehouseStep.DOWN))
        assertFalse(round.move(WarehouseStep.RIGHT))
        assertTrue(round.move(WarehouseStep.UP))
        assertFalse(round.move(WarehouseStep.LEFT))
    }

    @Test
    fun assignPrioritizedHolesInReadingOrderAndAcceptOnlyEquivalentSwaps() {
        assertEquals(listOf(5), evening.holes(1))
        assertEquals(listOf(1, 5), evening.holes(2))
        assertEquals(listOf(0, 1, 3), light.holes(3))
        val swapped = WarehouseMap(floor, WarehousePosition(21, listOf(15, 14)), listOf(8, 9), "UDLU")
        for (passage in listOf(evening, light)) {
            val round = WarehouseRound(swapped, passage, WarehouseSession())
            round.choose(true)
            val duplicate = passage == light
            assertFalse(round.move(WarehouseStep.UP))
            assertEquals(round.words.first(), round.atTarget(1))
            assertEquals(!duplicate, round.mismatch(1))
            round.move(WarehouseStep.DOWN)
            round.move(WarehouseStep.LEFT)
            assertEquals(duplicate, round.move(WarehouseStep.UP))
            assertTrue(swapped.solved(round.position, emptyList()))
            assertEquals(!duplicate, round.mismatch(0))
        }
    }
}
