package com.doradsoft.ulpan.fractions

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.MainActivity
import com.doradsoft.ulpan.Subcategory
import com.doradsoft.ulpan.awaitApplause
import com.doradsoft.ulpan.libraryCard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SliceScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val heap get() = ui.onNodeWithTag("slice-heap")
    private val mold get() = ui.onNodeWithTag("slice-mold")
    private val check get() = ui.onNodeWithTag("slice-check")
    private val undo get() = ui.onNodeWithTag("slice-undo")

    private fun target(): Pair<Int, Int> {
        val tag = ui.onAllNodes(SemanticsMatcher("requested fraction") {
            it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("slice-target-") == true
        }).fetchSemanticsNodes().single().config[SemanticsProperties.TestTag]
        val (n, d) = tag.removePrefix("slice-target-").split('-')
        return n.toInt() to d.toInt()
    }

    private fun count(n: Int, total: Int) =
        ui.onNodeWithTag("slice-count").assertTextEquals("$n מתוך $total")

    @Test
    fun dragToARealSectorAndRejectTheRimAndDuplicateDrop() {
        ui.libraryCard(Subcategory.FRACTIONS, Game.SLICES).performClick()
        val total = target().second
        val from = heap.fetchSemanticsNode().boundsInRoot.center
        val plate = mold.fetchSemanticsNode().boundsInRoot
        val sector = plate.center + radialPoint(180f / total - 90f, plate.width * .25f)
        check.assertIsNotEnabled()
        ui.onRoot().performTouchInput { swipe(from, plate.topLeft + Offset(4f, 4f), 250) }
        count(0, total)
        ui.onRoot().performTouchInput { swipe(from, sector, 250) }
        count(1, total)
        ui.onRoot().performTouchInput { swipe(from, sector, 250) }
        count(1, total)
        ui.onRoot().performTouchInput { click(sector) }
        count(0, total)
        check.assertIsNotEnabled()
        undo.assertIsNotEnabled()
    }

    @Test
    fun explicitCheckAllowsCorrectionAfterRotationAndApplaudsOnlyOnCompletion() {
        ui.libraryCard(Subcategory.FRACTIONS, Game.SLICES).performClick()
        repeat(5) { index ->
            val (needed, total) = target()
            count(0, total)
            repeat(needed) { heap.performClick() }
            count(needed, total)
            ui.onNodeWithTag("next-round").assertDoesNotExist()
            if (index == 0) {
                heap.performClick()
                check.performClick()
                ui.onNodeWithText("נסו שוב").assertExists()
                ui.activityRule.scenario.recreate()
                assertEquals(needed to total, target())
                count(needed + 1, total)
                undo.performClick()
                count(needed, total)
            }
            check.performClick().assertIsNotEnabled()
            heap.assertIsNotEnabled()
            undo.assertIsNotEnabled()
            if (index == 4) ui.awaitApplause()
            ui.onNodeWithTag(if (index == 4) "replay-rounds" else "next-round").performClick()
        }
        count(0, target().second)
        check.assertIsNotEnabled()
    }
}
