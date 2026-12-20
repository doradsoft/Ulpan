package com.doradsoft.ulpan.anatomy

import androidx.compose.ui.geometry.Rect
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.Subcategory
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class AnatomyTest {
    @Test fun dealsCoverEveryStructureAndKeepContextOnTheBoard() {
        val games = Game.entries.filter { Subcategory.ANATOMY in it.subcategories }
        assertEquals(AnatomyDiagram.entries.map { it.name }.toSet(), games.map { it.name }.toSet())
        for (game in games) {
            val all = AnatomyDiagram.valueOf(game.name).organs
            assertEquals(5, all.map { it.name.text }.toSet().size)
            assertEquals(5, all.map { it.position }.toSet().size)
            assertThrows(IllegalArgumentException::class.java) {
                anatomyRounds(game, Difficulty.BABY, Random(0))
            }
            for (level in game.levels) {
                val starts = mutableSetOf<Set<Organ>>()
                for (seed in 0..20) {
                    val rounds = anatomyRounds(game, level, Random(seed))
                    assertEquals(3, rounds.size)
                    assertEquals(3, rounds.map { it.missing.toSet() }.toSet().size)
                    assertEquals(all.toSet(), rounds.flatMap { it.missing }.toSet())
                    assertEquals(rounds.map { it.missing to it.tray },
                        anatomyRounds(game, level, Random(seed)).map { it.missing to it.tray })
                    starts += rounds.first().missing.toSet()
                    for (round in rounds) {
                        assertEquals(level.ordinal + 1, round.count)
                        assertTrue(round.count < all.size)
                        assertEquals(round.missing.indices.toSet(), round.tray.toSet())
                        assertEquals(round.missing.map { it.name }.toSet(), round.readings.toSet())
                    }
                }
                assertTrue(starts.size > 2)
            }
        }
    }

    @Test fun everyCutFitsOneUnmirroredTargetInPortraitAndLandscape() {
        val sizes = listOf(280 to 350, 344 to 540, 650 to 230, 1140 to 750, 750 to 1000)
        for (diagram in AnatomyDiagram.entries) for (level in Game.valueOf(diagram.name).levels) {
            for (round in anatomyRounds(Game.valueOf(diagram.name), level, Random(12))) {
                for ((width, height) in sizes) {
                    val layout = round.layout(width.toFloat(), height.toFloat(), 1f)
                    val screen = Rect(0f, 0f, width.toFloat(), height.toFloat())
                    val boxes = layout.pockets + diagram.organs.map { it.frame(layout.board) }
                    for ((i, box) in boxes.withIndex()) {
                        assertTrue(box.width > 0f && box.height > 0f)
                        assertTrue(screen.contains(box.topLeft) && screen.contains(box.bottomRight))
                        for (other in boxes.drop(i + 1)) assertFalse(box.overlaps(other))
                    }
                    for ((index, organ) in round.missing.withIndex()) {
                        val target = layout.places[index]
                        assertEquals(organ.frame(layout.board), target)
                        assertEquals(organ.position, round.placeName(index))
                        for (dragged in round.tray) assertEquals(index, layout.dropAt(target.center, dragged))
                    }
                }
            }
        }
    }

    @Test fun anatomicalRightAndLeftUseTheDepictedPersonsPerspective() {
        val front = listOf(AnatomyDiagram.CIRCULATION, AnatomyDiagram.RESPIRATION)
        for (diagram in front) {
            for (organ in diagram.organs) {
                if ("ימני" in organ.name.text) assertTrue(organ.x + organ.width <= 240)
                if ("שמאלי" in organ.name.text) assertTrue(organ.x >= 240)
            }
        }
        val back = AnatomyDiagram.NERVES.organs
        assertTrue(back.single { "ימין" in it.name.text }.x > 240)
        assertTrue(back.single { "שמאל" in it.name.text }.x < 240)
    }
}
