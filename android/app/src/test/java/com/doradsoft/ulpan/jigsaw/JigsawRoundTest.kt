package com.doradsoft.ulpan.jigsaw

import android.icu.util.HebrewCalendar
import androidx.compose.ui.geometry.Offset
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.HebrewDay
import com.doradsoft.ulpan.Parasha
import com.doradsoft.ulpan.pictures.PictureScene
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class JigsawRoundTest {
    @Test
    fun eachTrayIsCompleteAndAllSharedEdgesInterlock() {
        for (level in Difficulty.entries) for (seed in 0..25) {
            val round = JigsawRound(PictureScene.GIFTS, level, Random(seed))
            assertEquals(listOf(4, 6, 12, 20)[level.ordinal], round.count)
            assertEquals(round.pieces.indices.toList(), round.tray.sorted())
            assertNotEquals(round.tray.sorted(), round.tray)
            for ((i, cuts) in round.pieces.withIndex()) {
                val x = i % round.columns
                assertEquals(x == 0, cuts.left == 0)
                assertEquals(x == round.columns - 1, cuts.right == 0)
                assertEquals(i < round.columns, cuts.top == 0)
                assertEquals(i >= round.count - round.columns, cuts.bottom == 0)
                if (x > 0) assertEquals(-round.pieces[i - 1].right, cuts.left)
                if (i >= round.columns) assertEquals(-round.pieces[i - round.columns].bottom, cuts.top)
            }
        }
    }

    @Test
    fun readingLeadsAndTheSameSeedRestoresEveryCutAndTrayPosition() {
        val today = HebrewDay(HebrewCalendar.TEVET, 4, setOf(Parasha.VAYIGASH))
        fun deal(seed: Int) = jigsawRounds(Difficulty.BIG, Random(seed), today)
        val rounds = deal(1)
        assertEquals(PictureScene.GIFTS, rounds.first().scene)
        assertEquals(3, rounds.distinctBy { it.scene }.size)
        assertEquals(rounds.map { it.scene to it.pieces }, deal(1).map { it.scene to it.pieces })
        assertEquals(rounds.map { it.tray }, deal(1).map { it.tray })
        assertNotEquals(rounds.first().tray, deal(2).first().tray)
        assertNotEquals(rounds.first().pieces, deal(2).first().pieces)
    }

    @Test
    fun everyCellFitsAndAcceptsTheCorrectDropOnPortraitAndLandscapeBoards() {
        val viewports = listOf(290 to 258, 348 to 500, 740 to 158, 812 to 700, 1280 to 580)
        for (level in Difficulty.entries) for (scene in listOf(PictureScene.GIFTS, PictureScene.ARK)) {
            val round = JigsawRound(scene, level, Random(1))
            for ((w, h) in viewports) {
                val layout = JigsawLayout(round, w.toFloat(), h.toFloat(), 9f)
                assertFalse(layout.tray.overlaps(layout.board))
                assertEquals(scene.aspect, layout.board.width / layout.board.height, .001f)
                for (box in layout.places + layout.pockets) {
                    assertTrue(box.left >= -.01f && box.top >= -.01f)
                    assertTrue(box.right <= w + .01f && box.bottom <= h + .01f)
                }
                for (id in 0 until round.count) {
                    val other = (id + 1) % round.count
                    assertEquals(id, layout.dropAt(layout.places[id].center, id))
                    assertEquals(other, layout.dropAt(layout.places[other].center, id))
                    assertNull(layout.dropAt(layout.pockets[id].center, id))
                    assertNull(layout.dropAt(Offset(-100f, -100f), id))
                }
            }
        }
    }
}
