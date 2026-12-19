package com.doradsoft.ulpan.writing

import android.icu.util.HebrewCalendar
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.doradsoft.ulpan.*
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class WordTraceScreenTest {
    @get:Rule val ui = createComposeRule()

    private fun letter(index: Int) = ui.onNodeWithTag("trace-word-letter-$index")
    private fun neighbor(index: Int) = ui.onNodeWithTag("trace-neighbor-$index")

    @Test
    fun writeInBothViewsRestoreUndoAndCompleteRepeatedLettersAndFinalMem() {
        val word = WritingWord("שמיים", "פרשת בראשית")
        val restore = StateRestorationTester(ui)
        restore.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                ChallengeRounds(Game.TRACE, {}, Difficulty.BIG) { level, _ -> listOf(TraceRound(word, level)) }
            }
        }
        val pad = ui.onNodeWithTag("trace-pad")
        val context = ui.onNodeWithTag("trace-neighbors")
        fun strokes(index: Int) = traceLetters.single { it.letter == word.word[index] }.strokes
        fun draw(index: Int, stroke: Int) = pad.performTouchInput {
            val path = strokes(index)[stroke]
            val unit = width / 100f
            down(path.first() * unit)
            for (point in path.drop(1)) moveTo(point * unit)
            up()
        }
        letter(0).assert(hasStateDescription("בכתיבה"))
        letter(1).assert(hasStateDescription("טרם נכתב"))
        neighbor(1).assertIsDisplayed()
        draw(0, 0)
        context.assertIsOn().performClick().assertIsOff()
        neighbor(1).assertDoesNotExist()
        restore.emulateSavedInstanceStateRestore()
        context.assertIsOff()
        draw(0, 1)
        letter(0).assert(hasStateDescription("הושלם"))
        letter(1).assert(hasStateDescription("בכתיבה"))
        context.performClick().assertIsOn()
        val focus = pad.fetchSemanticsNode().boundsInRoot.center.x
        assertTrue(neighbor(0).assertIsDisplayed().fetchSemanticsNode().boundsInRoot.center.x > focus)
        assertTrue(neighbor(2).assertIsDisplayed().fetchSemanticsNode().boundsInRoot.center.x < focus)
        ui.onNodeWithTag("trace-undo").performClick()
        letter(0).assert(hasStateDescription("בכתיבה"))
        draw(0, 1)
        for (index in 1..word.word.lastIndex) {
            letter(index).assert(hasStateDescription("בכתיבה"))
            for (stroke in strokes(index).indices) draw(index, stroke)
        }
        ui.awaitApplause()
        ui.onNodeWithTag("replay-rounds").assertIsEnabled()
    }

    @Test
    fun switchBetweenWordsAndStandaloneLetters() {
        ui.setContent { TraceScreen({}, Difficulty.BIG, HebrewDay(HebrewCalendar.SIVAN, 6)) }
        val words = ui.onNodeWithTag("trace-words")
        words.assertIsSelected()
        letter(0).assertIsDisplayed()
        ui.onNodeWithTag("trace-letters").performClick().assertIsSelected()
        letter(0).assertDoesNotExist()
        ui.onNodeWithTag("trace-pad").assertIsDisplayed()
        words.performClick().assertIsSelected()
        letter(0).assertIsDisplayed()
    }
}
