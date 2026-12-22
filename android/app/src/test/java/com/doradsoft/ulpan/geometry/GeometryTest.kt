package com.doradsoft.ulpan.geometry

import androidx.compose.ui.geometry.Offset
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.matching.MatchState
import kotlin.math.acos
import kotlin.math.roundToInt
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class GeometryTest {
    private val levels = listOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN)

    private fun Triangle.apexDegrees(): Int {
        val (apex, b, c) = vertices
        val x = b - apex
        val y = c - apex
        val cosine = (x.x * y.x + x.y * y.y) / (x.getDistance() * y.getDistance())
        return Math.toDegrees(acos(cosine.toDouble())).roundToInt()
    }

    @Test
    fun triangleBoardsClassifyActualSideLengthsAndLargestAnglesSeparately() {
        for (level in levels) repeat(12) { seed ->
            val (sides, angles) = triangleLessons(level, Random(seed))
            assertEquals(listOf("שווה צלעות", "שווה שוקיים", "שונה צלעות"), sides.cards.map { it.label.text })
            for (card in sides.cards) {
                val shape = card.diagram as Triangle
                assertEquals(AngleMark.NONE, shape.angleMark)
                val (a, b, c) = shape.vertices
                val lengths = listOf(a - b, a - c, b - c).map { it.getDistance().roundToInt() }
                val expected = when (lengths.distinct().size) {
                    1 -> 3
                    2 -> 2
                    else -> 0
                }
                assertEquals(expected, shape.equalSides)
                assertEquals(mapOf(3 to "שווה צלעות", 2 to "שווה שוקיים", 0 to "שונה צלעות")[expected], card.label.text)
                if (expected == 2) assertEquals(lengths[0], lengths[1])
            }
            for (card in angles.cards) {
                val triangle = card.diagram as Triangle
                val (a, b, c) = triangle.vertices
                assertTrue((b - c).getDistance() > maxOf((a - b).getDistance(), (a - c).getDistance()))
                val adjective = listOf("חד", "ישר", "קהה")[triangle.apexDegrees().compareTo(90) + 1]
                assertEquals("$adjective זווית", card.label.text)
            }
        }
    }

    @Test
    fun trianglePromptAndCornerCuesDependOnLevel() {
        for (level in levels) {
            val board = triangleLessons(level, Random(21))[1]
            val extra = level == Difficulty.LITTLE
            assertEquals("חברו את המשולש לסוג שלו" + if (extra) " לפי הזווית המסומנת" else "", board.instruction.text)
            assertEquals("χabeʁˈu ʔet hameʃulˈaʃ lasˈuɡ ʃelˈo" + if (extra) " lefˈi hazavˈit hamesumˈenet" else "",
                board.instruction.ipa)
            for (card in board.cards) {
                val shape = card.diagram as Triangle
                val expected = when {
                    level != Difficulty.TEEN -> AngleMark.HIGHLIGHT
                    shape.apexDegrees() == 90 -> AngleMark.RIGHT_SQUARE
                    else -> AngleMark.NONE
                }
                assertEquals(expected, shape.angleMark)
            }
        }
    }

    @Test
    fun angleBoardsMatchTheMarkedCornerThenUseDegreesAndPairsForOlderChildren() {
        for (level in levels) {
            val lessons = angleLessons(level, Random(70))
            assertEquals("חברו לפי הזווית המסומנת", lessons[1].instruction.text)
            val game = GeometryGame(lessons)
            assertEquals(if (level == Difficulty.LITTLE) 2 else 4, game.pages)
            for ((page, lesson) in lessons.withIndex()) {
                val state = MatchState(seed = 44, page = page)
                assertEquals(lesson.cards.toSet(), game.first(state).toSet())
                assertEquals(lesson.cards.toSet(), game.second(state).toSet())
                assertEquals(lesson.cards.size, lesson.cards.distinctBy { it.label.text }.size)
                for (card in lesson.cards) when (val diagram = card.diagram) {
                    is Triangle -> {
                        assertEquals(AngleMark.HIGHLIGHT, diagram.angleMark)
                        assertAngle(diagram.apexDegrees(), card)
                    }
                    is RayAngle -> if (diagram.graduated) {
                        assertEquals("${diagram.degrees}°", card.label.text)
                        assertEquals(0, diagram.degrees % 30)
                    } else assertAngle(diagram.degrees, card)
                    is PairDiagram -> assertEquals(diagram.relation.title.text, card.label.text)
                }
            }
            if (level != Difficulty.LITTLE) {
                assertEquals(if (level == Difficulty.BIG) 3 else 4, lessons[2].cards.size)
                assertEquals(setOf("מתחלפות", "מתאימות", "קודקודיות", "חד צדדיות"),
                    lessons.last().cards.map { it.label.text }.toSet())
            }
        }
    }

    private fun assertAngle(degrees: Int, card: GeometryCard) {
        val name = when {
            degrees < 90 -> "חדה"
            degrees == 90 -> "ישרה"
            else -> "קהה"
        }
        assertEquals(name, card.label.text)
    }

    @Test
    fun examplesVaryWithinEachClassificationAndEveryGraduationIsReachable() {
        for (level in levels) {
            val triangles = mutableSetOf<Int>()
            val rays = mutableSetOf<Int>()
            val measures = mutableSetOf<Int>()
            repeat(60) { seed ->
                val shape = triangleLessons(level, Random(seed))[1].cards.first().diagram as Triangle
                triangles += shape.apexDegrees()
                val lessons = angleLessons(level, Random(seed))
                rays += (lessons.first().cards.first().diagram as RayAngle).degrees
                if (level != Difficulty.LITTLE) measures += lessons[2].cards.map { (it.diagram as RayAngle).degrees }
            }
            assertTrue(triangles.size > 5)
            assertTrue(rays.size > 5)
            if (level != Difficulty.LITTLE) assertEquals(setOf(30, 60, 90, 120, 150), measures)
        }
    }

    @Test
    fun everyInteriorReferenceHasFourDifferentAnswersAndOneHitTargetPerSector() {
        // Alternate, corresponding, vertically opposite, same-side interior.
        val interior = setOf(0, 1, 6, 7)
        for (level in listOf(Difficulty.BIG, Difficulty.TEEN)) {
            val seen = mutableSetOf<Int>()
            val badgeOrders = mutableSetOf<List<Int>>()
            repeat(30) { seed ->
                val rounds = markAngleRounds(level, Random(seed))
                assertEquals(Relation.entries.toSet(), rounds.map { it.relation }.toSet())
                for (round in rounds) {
                    val lines = round.lines
                    seen += lines.reference
                    badgeOrders += round.badges
                    assertEquals((1..8).toSet(), round.badges.toSet())
                    if (round.relation != Relation.CORRESPONDING && round.relation != Relation.VERTICAL) {
                        assertTrue(lines.reference in interior)
                    }
                    assertEquals(round.relation.partner(lines.reference), round.target)
                    assertNull(lines.hit(Offset.Zero))
                    lines.sectors.forEachIndexed { index, sector ->
                        assertEquals(index, lines.hit(sector.badge))
                        assertNull(lines.hit(sector.center))
                    }
                    assertNull(round.onNumber(8))
                    val refKey = round.badges[lines.reference] - 1
                    val targetKey = round.badges[round.target] - 1
                    val wrongKey = round.badges[round.target xor 1] - 1
                    assertNull(round.onNumber(refKey))
                    round.hint.toggle()
                    assertEquals(false, round.onNumber(wrongKey))
                    assertFalse(round.hint.visible)
                    assertEquals(true, round.onNumber(targetKey))
                }
            }
            assertEquals((0..7).toSet(), seen)
            assertTrue(badgeOrders.size > 10)
        }
    }
}
