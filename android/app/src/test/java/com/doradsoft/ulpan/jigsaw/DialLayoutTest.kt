package com.doradsoft.ulpan.jigsaw

import androidx.compose.ui.geometry.Rect
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class DialLayoutTest {
    @Test
    fun cardinalPointsAreClockwiseAndMissingLabelsShareThePrintedScale() {
        for (divisions in listOf(4, 8, 12)) {
            val missing = listOf(divisions - 1, 0, divisions / 2)
            val layout = dialLayout(325f, 450f, 1f, missing, divisions)
            val board = layout.board
            val slots = List(divisions) { dialSlot(board, it, divisions) }
            val (north, east, south, west) = List(4) { slots[it * divisions / 4].center }
            assertEquals(board.center.x, north.x, .001f)
            assertEquals(board.center.x, south.x, .001f)
            assertEquals(board.center.y, east.y, .001f)
            assertEquals(board.center.y, west.y, .001f)
            assertTrue(north.y < south.y)
            assertTrue(east.x > west.x)
            assertEquals(missing.map(slots::get), layout.places)
            val radius = (north - board.center).getDistance()
            val spacing = (slots[1].center - north).getDistance()
            for ((index, slot) in slots.withIndex()) {
                assertEquals(radius, (slot.center - board.center).getDistance(), .001f)
                assertEquals(spacing, (slot.center - slots[(index + 1) % divisions].center).getDistance(), .001f)
                assertEquals(divisions != 12, slot.width > slot.height + 1f)
            }
        }
    }

    @Test
    fun traysAndEverySlotFitWithoutOverlapOnPhonesTabletsAndPc() {
        val sizes = listOf(290 to 355, 310 to 380, 360 to 360, 390 to 490, 500 to 360,
            550 to 840, 760 to 219, 950 to 510, 1210 to 760)
        val random = Random(112)
        for ((width, height) in sizes) for (density in listOf(1f, 2.625f)) {
            val window = Rect(0f, 0f, width * density, height * density)
            fun fits(parent: Rect, child: Rect) {
                assertTrue(child.left >= parent.left - .01f && child.right <= parent.right + .01f)
                assertTrue(child.top >= parent.top - .01f && child.bottom <= parent.bottom + .01f)
            }
            for (divisions in listOf(4, 8, 12)) for (count in 2..divisions) {
                val labels = (0 until divisions).shuffled(random).take(count)
                val layout = dialLayout(window.width, window.height, density, labels, divisions)
                val board = layout.board
                fits(window, board)
                assertEquals(board.width, board.height, .001f)
                assertEquals(count, layout.pockets.size)
                assertEquals(count, layout.places.size)
                val slots = List(divisions) { dialSlot(board, it, divisions) }
                for (slot in slots) fits(board, slot)
                for (card in layout.pockets) {
                    fits(window, card)
                    assertTrue(if (width > height) card.left > board.right else card.top > board.bottom)
                }
                for ((a, b) in layout.pockets.zipWithNext()) {
                    if (abs(a.top - b.top) < .001f) assertTrue(a.left > b.right)
                    else assertTrue(a.bottom < b.top)
                }
                val all = slots + layout.pockets
                for (box in all) {
                    assertEquals(1, all.count(box::overlaps))
                    val smallest = when {
                        minOf(width, height) >= 360 && maxOf(width, height) >= 490 -> 48f
                        minOf(width, height) >= 290 -> 35f
                        else -> 28f
                    }
                    assertTrue(minOf(box.width, box.height) >= (smallest - .01f) * density)
                }
                for ((id, position) in labels.withIndex()) {
                    assertEquals(id, layout.dropAt(slots[position].center, id))
                    val other = (id + 1) % count
                    assertEquals(other, layout.dropAt(layout.places[other].center, id))
                    assertNull(layout.dropAt(layout.pockets[id].center, id))
                }
            }
        }
    }

    @Test
    fun invalidDivisionsAndDuplicateOrOutOfRangePositionsAreRejected() {
        fun invalid(divisions: Int, vararg positions: Int) {
            assertThrows(IllegalArgumentException::class.java) {
                dialLayout(320f, 370f, 1f, positions.toList(), divisions)
            }
        }
        invalid(6, 1, 3)
        invalid(12)
        invalid(12, 1, 1)
        invalid(8, 0, -1)
        invalid(4, 0, 4)
    }
}
