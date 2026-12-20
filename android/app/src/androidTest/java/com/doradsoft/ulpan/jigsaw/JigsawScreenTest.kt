package com.doradsoft.ulpan.jigsaw

import android.icu.util.HebrewCalendar
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.ChallengeRounds
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.HebrewDay
import com.doradsoft.ulpan.Subcategory
import com.doradsoft.ulpan.Ulpan
import com.doradsoft.ulpan.awaitApplause
import com.doradsoft.ulpan.libraryCard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class JigsawScreenTest {
    @get:Rule val ui = createComposeRule()
    private fun part(id: Int) = ui.onNodeWithTag("jigsaw-piece-$id")
    private fun place(id: Int) = ui.onNodeWithTag("jigsaw-place-$id")
    private fun count(n: Int) = ui.onNodeWithTag("jigsaw-count").assertTextEquals("$n מתוך 4")

    @Test
    fun cardOpensTheBoardAndChangingLevelResetsTheCut() {
        ui.setContent { Ulpan() }
        ui.libraryCard(Subcategory.PUZZLES, Game.JIGSAW).performClick()
        ui.onNodeWithTag("jigsaw-count").assertTextEquals("0 מתוך 12")
        part(3).performClick()
        place(3).performClick()
        ui.onNodeWithTag("difficulty-button").performClick()
        ui.onNodeWithTag("level-LITTLE").performClick()
        ui.onNodeWithTag("jigsaw-count").assertTextEquals("0 מתוך 6")
        part(3).assertIsDisplayed().assertIsNotSelected()
    }

    @Test
    fun retryDragTapRestoreFinishAndReplay() {
        val restore = StateRestorationTester(ui)
        restore.setContent {
            ChallengeRounds(Game.JIGSAW, {}, Difficulty.BABY) { level, random ->
                jigsawRounds(level, random, HebrewDay(HebrewCalendar.SIVAN, 6))
            }
        }
        fun drag(to: Int) {
            val start = part(0).fetchSemanticsNode().boundsInRoot.center
            val end = place(to).fetchSemanticsNode().boundsInRoot.center
            ui.onRoot().performTouchInput { swipe(start, end, 300) }
        }
        drag(1)
        ui.onNodeWithText("נסו שוב").assertExists()
        count(0)
        drag(0)
        count(1)
        part(0).assertDoesNotExist()
        val position = part(1).fetchSemanticsNode().boundsInRoot
        part(1).performClick().assertIsSelected()
        ui.onNodeWithTag("hint").assert(hasAnyAncestor(hasTestTag("game-toolbar")))
            .performClick().assert(hasStateDescription("רמז מוצג"))
        count(1)
        restore.emulateSavedInstanceStateRestore()
        assertEquals(position, part(1).fetchSemanticsNode().boundsInRoot)
        part(1).assertIsSelected()
        count(1)
        place(1).performClick()
        count(2)
        repeat(3) { stage ->
            for (id in (if (stage == 0) 2 else 0) until 4) {
                part(id).performClick()
                place(id).performClick()
            }
            ui.onNodeWithTag("jigsaw-complete").assertIsDisplayed()
            ui.onNodeWithTag("hint").assertIsNotEnabled()
            ui.onNodeWithTag("illustration-caption").assertIsDisplayed()
            if (stage == 2) ui.awaitApplause()
            ui.onNodeWithTag(if (stage == 2) "replay-rounds" else "next-round").performClick()
            count(0)
        }
    }

    @Test
    fun mouseDropPlacesOneOfTwentyPieces() {
        ui.setContent {
            ChallengeRounds(Game.JIGSAW, {}, Difficulty.TEEN) { level, random ->
                jigsawRounds(level, random, HebrewDay(HebrewCalendar.SIVAN, 6))
            }
        }
        val start = part(19).fetchSemanticsNode().boundsInRoot.center
        val end = place(19).fetchSemanticsNode().boundsInRoot.center
        ui.onRoot().performMouseInput {
            moveTo(start)
            press()
            moveTo(end)
            release()
        }
        part(19).assertDoesNotExist()
        ui.onNodeWithTag("jigsaw-count").assertTextEquals("1 מתוך 20")
    }
}
