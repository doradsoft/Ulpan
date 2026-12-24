package com.doradsoft.ulpan

import com.doradsoft.ulpan.mirrors.FoldRound
import com.doradsoft.ulpan.mirrors.HalfRound
import com.doradsoft.ulpan.mirrors.PaintRound
import com.doradsoft.ulpan.mirrors.Piece
import com.doradsoft.ulpan.mirrors.Way
import com.doradsoft.ulpan.mirrors.between
import com.doradsoft.ulpan.mirrors.mirrorRounds
import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MirrorsTest {
    private inline fun <reified T> deals(level: Difficulty) = (0..60).flatMap { mirrorRounds(level, Random(it)) }.filterIsInstance<T>()

    @Test fun onlyTheMirrorImageCompletesAHalf() {
        val rounds = deals<HalfRound>(Difficulty.BABY)
        for (round in rounds) {
            assertEquals(1, round.pieces.count { it == Piece(round.twin) })
            assertEquals(round.pieces.size, round.pieces.distinct().size)
            assertFalse(round.put(round.pieces.first { it != Piece(round.twin) }))
            assertEquals(0, round.progressValue)
            assertTrue(round.put(Piece(round.twin)))
        }
        assertTrue(rounds.any { round -> Piece(round.twin, false) in round.pieces })
    }

    @Test fun theHintPaintsEveryMosaic() {
        for (level in listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN)) for (round in deals<PaintRound>(level)) {
            val mosaic = round.mosaic
            // Every cell repeats a given one, and something is left to be painted.
            assertTrue(mosaic.cells.indices.all { mosaic.twins[mosaic.twins[it]] == mosaic.twins[it] && mosaic.want[mosaic.twins[it]] == mosaic.want[it] })
            var last: Boolean? = null
            while (last == null) {
                val cell = round.next()!!
                round.brush = mosaic.want[cell]!!
                round.begin(cell)
                round.touch(cell)
                last = round.end()
            }
            assertEquals("${mosaic.way}", true, last)
            assertTrue(round.progressValue in 4..27)
        }
        assertEquals(Way.entries.toSet(), listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN).flatMap { deals<PaintRound>(it) }.map { it.mosaic.way }.toSet())
    }

    @Test fun aFullMosaicThatIsWrongIsAMissAndPaintCanBeCleaned() {
        val round = deals<PaintRound>(Difficulty.BIG).first { it.mosaic.way == Way.WATER }
        val cells = round.mosaic.open.filter { round.mosaic.want[it] != null }
        round.brush = round.mosaic.paints.last()
        round.begin(cells[0])
        cells.forEach(round::touch)
        assertEquals(false, round.end())
        assertEquals(0, round.progressValue)
        assertEquals(cells.filter { round.mosaic.want[it] != round.brush }.toSet(), round.wrong)
        round.begin(cells[0])
        cells.forEach(round::touch)
        assertNull(round.end())
        assertTrue(round.put.isEmpty())
        assertTrue(round.wrong.isEmpty())
    }

    /** Folding by the outline itself finds the same mirrors as the ones that are listed. */
    @Test fun everyPaperMeetsOnlyAlongItsMirrors() {
        for (level in listOf(Difficulty.BIG, Difficulty.TEEN)) for (round in deals<FoldRound>(level)) {
            val outline = round.paper.outline
            fun meets(angle: Float): Boolean {
                val x = cos(angle * PI.toFloat() / 90)
                val y = sin(angle * PI.toFloat() / 90)
                return outline.all { a -> Offset(a.x * x + a.y * y, a.x * y - a.y * x).let { turned -> outline.any { (it - turned).getDistance() < 0.01f } } }
            }
            for (axis in round.paper.axes) assertTrue("${round.paper.name} $axis", meets(axis))
            for (angle in 0 until 180 step 3) if (round.paper.axes.all { between(it, angle.toFloat()) > 1 }) assertFalse("${round.paper.name} $angle", meets(angle.toFloat()))
            assertTrue(round.paper.axes.all { abs(it - 90) <= 90 } && (round.all || round.paper.axes.size == 1))
        }
    }

    @Test fun allMirrorsAreFoundBeforeSayingThatThereAreNoMore() {
        val rounds = deals<FoldRound>(Difficulty.TEEN)
        for (round in rounds) {
            if (round.paper.axes.isNotEmpty()) assertFalse(round.finish())
            while (true) {
                round.angle = round.next() ?: break
                assertNull(round.fold())
            }
            assertEquals(round.paper.axes.size, round.found.size)
            assertTrue(round.finish())
        }
        assertTrue(rounds.any { it.paper.axes.isEmpty() })
        val one = deals<FoldRound>(Difficulty.BIG).first()
        one.angle = (one.paper.axes[0] + 45) % 180
        assertEquals(false, one.fold())
        one.angle = (one.paper.axes[0] + 3) % 180
        assertEquals(true, one.fold())
    }
}
