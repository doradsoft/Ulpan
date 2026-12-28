package com.doradsoft.ulpan.boards

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class TangramTest {
    private val triangle = listOf(IntOffset.Zero, IntOffset(2, 0), IntOffset(0, 2))
    private val square = listOf(IntOffset.Zero, IntOffset(2, 0), IntOffset(2, 2), IntOffset(0, 2))
    private val origin = IntOffset.Zero
    private val right = IntOffset(2, 0)

    @Test
    fun quarterCellSamplesDistinguishDiagonalCoverageFromEqualAreaOverlap() {
        val target = TangramTarget("ריבוע", TanPolygon(square), listOf(TanPose(origin, 0), TanPose(origin, 2)))
        val pair = Tangrams(listOf(triangle, triangle), listOf(target))
        assertEquals(16, target.outline.regions.size)
        assertEquals(8, pair.form(0, 0).regions.size)
        assertTrue(pair.covers(target, target.example))
        // The other diagonal is an equally good solution despite sharing neither seam nor orientation.
        assertTrue(pair.covers(target, listOf(TanPose(origin, 1), TanPose(origin, 3))))
        assertFalse(pair.covers(target, listOf(TanPose(origin, 0), TanPose(origin, 1))))
        assertFalse(pair.covers(target, listOf(TanPose(origin, 0), TanPose(IntOffset(1, 0), 2))))
        assertFalse(pair.covers(target, listOf(TanPose(origin, 0), TanPose(null, 2))))
        val upper = TanPolygon(listOf(origin, IntOffset(1, 0), IntOffset(0, 1)))
        assertEquals(setOf(IntOffset(2, 1), IntOffset(1, 2)), upper.regions)
    }

    @Test
    fun reflectionPrecedesRotationAndOnlyTheParallelogramNeedsAFlip() {
        val vertices = listOf(origin, IntOffset(2, 0), IntOffset(4, 2), IntOffset(2, 2))
        assertEquals(listOf(IntOffset(2, 4), IntOffset(2, 2), origin, IntOffset(0, 2)), orientedTan(vertices, 5))
        val mirrored = TanPolygon(orientedTan(vertices, 4))
        for (k in 0..3) assertNotEquals(mirrored.regions, TanPolygon(orientedTan(vertices, k)).regions)
    }

    @Test
    fun aPlacedPieceMayMoveAndAnInvalidMoveNeverErasesIt() {
        val outline = TanPolygon(listOf(origin, IntOffset(4, 0), IntOffset(4, 2), IntOffset(0, 2)))
        val goal = TangramTarget("מלבן", outline, listOf(TanPose(origin, 0), TanPose(origin, 2),
            TanPose(right, 0), TanPose(right, 2)))
        val kit = Tangrams(List(4) { triangle }, listOf(goal))
        val run = TangramRound(kit, goal, Difficulty.BIG, Random(151))
        assertEquals("הרכיבו את הצללית", run.question.text)
        val form = run.form(0)
        assertNull(run.place(run.snap(0, form.center + Offset(.4f, .35f))))
        assertEquals(origin, run.poses[0].origin)
        assertEquals(0, run.pieceAt(Offset(.5f, .6f)))
        assertNull(run.place(run.snap(0, Offset(2.3f, .5f), Offset(.3f, .5f))))
        assertEquals(right, run.poses[0].origin)
        assertEquals(false, run.place(TanMove(0, IntOffset(-1, 0))))
        assertEquals(right, run.poses[0].origin)
        assertEquals(false, run.place(TanMove(2, right)))
        assertEquals(1, run.count)
        run.undo()
        assertEquals(origin, run.poses[0].origin)
        run.takeBack(0)
        assertEquals(0, run.count)
        run.reset()
        assertFalse(run.canUndo)
        assertNull(run.chosen)
        for (id in 3 downTo 0) {
            run.onNumber(run.tray.indexOf(id))
            assertEquals(id, run.chosen)
            run.turn()
            val answer = run.place(TanMove(id, goal.example[id].origin!!))
            if (id == 0) assertEquals(true, answer) else assertNull(answer)
        }
        assertTrue(kit.covers(goal, run.poses))
    }

    @Test
    fun physicalPointerCoordinatesStayAlignedOnTallAndWideScreens() {
        assertEquals(setOf(Difficulty.BIG, Difficulty.TEEN), Game.TANGRAM.levels)
        val outline = TanPolygon(listOf(origin, IntOffset(10, 0), IntOffset(10, 6), IntOffset(0, 6)))
        for ((width, height) in listOf(296f to 405f, 924f to 286f, 650f to 770f)) {
            val layout = TangramLayout(width, height, 1f, outline)
            assertEquals(7, layout.pockets.size)
            for (pocket in layout.pockets) {
                assertTrue(pocket.left >= -.01f && pocket.right <= width + .01f)
                assertTrue(pocket.top >= -.01f && pocket.bottom <= height + .01f)
                assertFalse(layout.panel.overlaps(pocket))
            }
            assertEquals(0f, layout.grid(layout.board.topLeft).getDistance(), .001f)
            val at = Offset(3.5f, 2.25f)
            assertTrue((at - layout.grid(layout.cell(at).center)).getDistance() < .001f)
        }
    }
}
