package com.doradsoft.ulpan.geometry

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.doradsoft.ulpan.*
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class GeometryScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun matchTrianglesBySidesAndThenAngles() {
        play(triangleLessons(Difficulty.BIG, Random(1))) { TrianglesScreen({}, Difficulty.BIG) }
    }

    @Test
    fun matchRaysTriangleCornersDegreeMeasuresAndAnglePairs() {
        play(angleLessons(Difficulty.TEEN, Random(2))) { AnglesScreen({}, Difficulty.TEEN) }
    }

    private fun play(lessons: List<Lesson>, screen: @Composable () -> Unit) {
        ui.setContent { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { screen() } }
        for ((page, lesson) in lessons.withIndex()) {
            ui.onNodeWithTag("question-replay").assertTextEquals(lesson.instruction.text)
            val cards = if (lesson.cards.first().id.startsWith("degrees-")) {
                (30..150 step 30).filter {
                    ui.onAllNodesWithTag("diagram-degrees-$it").fetchSemanticsNodes().isNotEmpty()
                }.map { "degrees-$it" to "$it°" }
            } else lesson.cards.map { it.id to it.label.text }
            assertEquals(lesson.cards.size, cards.size)
            for ((index, card) in cards.withIndex()) {
                val diagram = ui.onNodeWithTag("diagram-${card.first}")
                val label = ui.onNodeWithTag("label-${card.first}").assertTextContains(card.second)
                if (page == 0 && index == 0) {
                    val start = diagram.fetchSemanticsNode().boundsInRoot.center
                    val end = label.fetchSemanticsNode().boundsInRoot.center
                    ui.onRoot().performTouchInput { swipe(start, end, 300) }
                } else {
                    diagram.performClick()
                    label.performClick()
                }
                diagram.assertTextContains("✓")
                label.assertTextContains("✓")
            }
            ui.onNodeWithText(if (page == lessons.lastIndex) "משחק נוסף" else "ללוח הבא").performClick()
        }
        ui.onNodeWithText("✓").assertDoesNotExist()
        ui.onNodeWithTag("question-replay").assertTextEquals(lessons.first().instruction.text)
    }

    @Test
    fun markRotatedSectorsByTouchAndKeyboardWithHintAndRetry() {
        val rounds = markAngleRounds(Difficulty.TEEN, Random(21))
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                ChallengeRounds(Game.MARK_ANGLES, {}, Difficulty.TEEN) { _, _ -> rounds }
            }
        }
        for ((index, round) in rounds.withIndex()) {
            ui.onNodeWithTag("question-replay").assertTextEquals(round.question.text)
            val answer = ui.onNodeWithTag("angle-sector-${round.target}")
            when (index) {
                0 -> {
                    answer.performTouchInput { longClick() }
                    ui.onNodeWithTag("next-round").assertDoesNotExist()
                    ui.onNodeWithTag("angle-sector-${round.target xor 1}").performTouchInput { click() }
                    ui.onNodeWithText("נסו שוב").assertExists()
                    ui.onNodeWithTag("hint").performClick().assert(hasStateDescription("רמז מוצג"))
                    answer.assert(hasStateDescription("רמז")).performTouchInput { click() }
                }
                1 -> {
                    val digits = listOf(Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight)
                    ui.onRoot().performKeyInput { pressKey(digits[round.badges[round.target] - 1]) }
                }
                2 -> answer.performClick()
                else -> {
                    // Tap inside the wedge near the vertex, away from its number.
                    val sector = round.lines.sectors[round.target]
                    val point = sector.center + (sector.badge - sector.center) * .42f
                    ui.onNodeWithTag("angle-board").performTouchInput { click(center + point * (width / GRID)) }
                }
            }
            answer.assert(hasStateDescription("נכון"))
            ui.onNodeWithTag(if (index == rounds.lastIndex) "replay-rounds" else "next-round").performClick()
        }
        ui.onNodeWithTag("hint").assertIsEnabled()
    }
}
