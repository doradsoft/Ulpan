package com.doradsoft.ulpan.fractions

import androidx.compose.ui.geometry.Offset
import com.doradsoft.ulpan.Difficulty
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class SliceRoundTest {
    @Test
    fun uniqueTargetsAreSpokenAndReproducibleAtEachLevel() {
        for ((level, cap) in listOf(Difficulty.LITTLE to 4, Difficulty.BIG to 6, Difficulty.TEEN to 10)) {
            fun deal(seed: Int) = sliceRounds(level, Random(seed)).map {
                val fraction = it.part
                assertTrue(fraction.denominator in 2..cap)
                assertTrue(fraction.numerator in 1 until fraction.denominator)
                assertTrue(fraction.reading.text in it.question.text)
                fraction.key
            }
            assertEquals(5, deal(42).distinct().size)
            assertEquals(deal(12), deal(12))
            assertTrue((1..10).map(::deal).distinct().size > 1)
        }
    }

    @Test
    fun arbitrarySlotsCountOnceAndUndoReturnsTheLatestSlice() {
        val target = fractionsFor(Difficulty.BIG).first { it.key == "2-5" }
        val first = SliceCake(5).place(4)
        assertSame(first, first.place(null))
        assertSame(first, first.place(5))
        assertSame(first, first.place(4))
        assertFalse(first.matches(target))
        val pair = first.place(1)
        assertTrue(pair.matches(target))
        assertEquals(3, pair.remaining)
        assertEquals(first, pair.undo())
        assertEquals(first, pair.toggle(1))
        assertEquals(listOf(1, 4), pair.toggle(4).toggle(4).filled)
        val extra = pair.addNext()
        assertEquals(listOf(4, 1, 0), extra.filled)
        assertFalse(extra.matches(target))
        val full = extra.addNext().addNext()
        assertEquals(0, full.remaining)
        assertSame(full, full.addNext())
        assertEquals(1, full.toggle(3).remaining)
    }

    @Test
    fun eachVisibleSectorMapsToItsOwnSlotAndThePlateRimIsOutside() {
        for ((w, h) in listOf(350f to 620f, 710f to 241f, 357f to 357f)) for (n in 2..10) {
            val layout = SliceLayout(w, h, n)
            assertNull(layout.slotAt(layout.heap.center))
            assertTrue(layout.plate.right < layout.heap.left || layout.plate.bottom < layout.heap.top)
            assertTrue(layout.heap.right <= w && layout.heap.bottom <= h)
            for (i in 0 until n) {
                for (edge in listOf(.01f, .5f, .99f)) {
                    val angle = -90f + (i + edge) * 360f / n
                    assertEquals(i, layout.slotAt(layout.center + radialPoint(angle, 79f * layout.scale)))
                    assertNull(layout.slotAt(layout.center + radialPoint(angle, 90f * layout.scale)))
                }
            }
            assertEquals(0, layout.slotAt(layout.center + Offset(layout.scale, -40f * layout.scale)))
        }
    }
}
