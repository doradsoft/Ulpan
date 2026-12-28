package com.doradsoft.ulpan.boards

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.*
import org.junit.Test

class ParkingTest {
    private val red = ParkedCar(0, 2, 2, false)
    private val barrier = ParkedCar(2, 1, 2, true)
    private val lot = ParkingLot(listOf(red, barrier))

    @Test
    fun everyCrossedSpaceMattersAndTheRedCarMustActuallyReachTheExit() {
        val start = lot.initial
        assertEquals(0..0, lot.travel(start, 0))
        assertEquals(start, lot.move(start, ParkingMove(0, 4))) // End position itself would be empty.
        assertEquals(start, lot.move(start, ParkingMove(0, -1)))
        assertEquals(start, lot.move(start, ParkingMove(1, -2)))
        val clear = lot.move(start, ParkingMove(1, -1))
        assertFalse(lot.solved(clear))
        assertEquals(0..4, lot.travel(clear, 0))
        val near = lot.move(clear, ParkingMove(0, 3))
        assertFalse(lot.solved(near))
        val goal = lot.move(near, ParkingMove(0, 1))
        assertTrue(lot.solved(goal))
        assertEquals(0, lot.coordinate(goal, 1))
        assertEquals(goal, lot.move(goal, ParkingMove(0, -1)))
        assertEquals(emptyList<ParkingMove>(), lot.shortest(goal))
    }

    @Test
    fun shortestPathAdaptsToTheCurrentPositionIncludingDetours() {
        val round = ParkingRound(lot)
        assertEquals(2, lot.shortest(round.state)!!.size)
        assertFalse(round.slide(0, 4))
        assertFalse(round.canUndo)
        assertFalse(round.slide(1, 2))
        assertFalse(round.slide(0, 1))
        assertEquals(listOf(ParkingMove(0, 3)), lot.shortest(round.state))
        round.undo()
        assertEquals(listOf(ParkingMove(0, 4)), lot.shortest(round.state))
        assertTrue(round.slide(0, 4))
        round.restart()
        assertEquals(lot.initial, round.state)
        assertFalse(round.canUndo)
        assertEquals(0, round.selected)
    }

    @Test
    fun axesStayPhysicalAndBlockedLayoutsHaveNoSolution() {
        val layout = ParkingLayout(728f, 640f)
        val redStart = layout.rect(red, 0f)
        val across = layout.rect(red, 4f).center - redStart.center
        val down = layout.rect(barrier, 2f).center - layout.rect(barrier, 0f).center
        assertTrue((across - Offset(400f, 0f)).getDistance() < .01f)
        assertTrue((down - Offset(0f, 200f)).getDistance() < .01f)
        val trapped = ParkingLot(listOf(red, barrier, ParkedCar(2, 3, 3, true), ParkedCar(2, 0, 2, false),
            ParkedCar(0, 0, 2, false), ParkedCar(4, 0, 2, false)))
        assertNull(trapped.shortest(trapped.initial))
    }

}
