package com.doradsoft.ulpan.anatomy

import androidx.compose.ui.geometry.Rect
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.Subcategory
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class AnatomyTest {
    private val stageCounts = mapOf(
        Game.CIRCULATION to 4, Game.DIGESTION to 2, Game.NERVES to 2,
        Game.RESPIRATION to 3, Game.SKELETON to 3,
    )

    @Test fun eachStageHasADifferentIllustrationAndKeepsContextOnTheBoard() {
        val games = Game.entries.filter { Subcategory.ANATOMY in it.subcategories && it != Game.FACE_PARTS }
        assertEquals(stageCounts.keys, games.toSet())
        assertEquals(stageCounts.values.sum(), AnatomyDiagram.entries.map { it.base }.distinct().size)
        for (game in games) {
            val diagrams = AnatomyDiagram.entries.filter { it.name.substringBefore('_') == game.name }
            assertEquals(stageCounts.getValue(game), diagrams.size)
            for (diagram in diagrams) {
                assertEquals(5, diagram.organs.map { it.name.text }.toSet().size)
                assertEquals(5, diagram.organs.map { it.position }.toSet().size)
            }
            assertThrows(IllegalArgumentException::class.java) {
                anatomyRounds(game, Difficulty.BABY, Random(0))
            }
            for (level in game.levels) {
                val starts = mutableSetOf<AnatomyDiagram>()
                val dealt = mutableSetOf<Organ>()
                for (seed in 0..40) {
                    val rounds = anatomyRounds(game, level, Random(seed))
                    assertEquals(diagrams.size, rounds.size)
                    assertEquals(diagrams.toSet(), rounds.map { it.diagram }.toSet())
                    dealt += rounds.flatMap { it.missing }
                    assertEquals(rounds.map { it.missing to it.tray },
                        anatomyRounds(game, level, Random(seed)).map { it.missing to it.tray })
                    starts += rounds.first().diagram
                    for (round in rounds) {
                        assertEquals(level.ordinal + 1, round.count)
                        assertTrue(round.count < round.diagram.organs.size)
                        assertTrue(round.diagram.organs.containsAll(round.missing))
                        assertEquals(round.missing.indices.toSet(), round.tray.toSet())
                        assertEquals(round.missing.map { it.name }.toSet(), round.readings.toSet())
                    }
                }
                assertEquals(diagrams.toSet(), starts)
                assertEquals(diagrams.flatMap { it.organs }.toSet(), dealt)
            }
        }
    }

    @Test fun everyCutFitsOneUnmirroredTargetInPortraitAndLandscape() {
        val sizes = listOf(280 to 350, 344 to 540, 650 to 230, 1140 to 750, 750 to 1000)
        for (game in stageCounts.keys) for (level in game.levels) {
            for (round in anatomyRounds(game, level, Random(12))) {
                val diagram = round.diagram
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
        val front = listOf(AnatomyDiagram.CIRCULATION, AnatomyDiagram.CIRCULATION_ORGANS,
            AnatomyDiagram.CIRCULATION_PULMONARY, AnatomyDiagram.RESPIRATION)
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

    @Test fun bloodCirculationCoversBothCircuitsAndAbdominalOrgans() {
        fun names(diagram: AnatomyDiagram) = diagram.organs.map { it.name.text }.toSet()
        assertEquals(setOf("נימי הראש", "הווריד הנבוב העליון", "אבי העורקים",
            "הווריד הנבוב התחתון", "עורקי הרגליים"), names(AnatomyDiagram.CIRCULATION_SYSTEMIC))
        assertEquals(setOf("נימי הריאה", "עורקי הריאה", "ורידי הריאה", "חדר ימני", "עלייה שמאלית"),
            names(AnatomyDiagram.CIRCULATION_PULMONARY))
        assertEquals(setOf("לב", "כבד", "אבי העורקים הבטני", "כליה ימנית", "כליה שמאלית"),
            names(AnatomyDiagram.CIRCULATION_ORGANS))
    }
}
