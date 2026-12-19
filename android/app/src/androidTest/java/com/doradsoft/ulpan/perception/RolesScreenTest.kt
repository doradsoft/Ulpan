package com.doradsoft.ulpan.perception

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.ChallengeRounds
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.GameOptions
import com.doradsoft.ulpan.LocalGameOptions
import com.doradsoft.ulpan.speech.NoaVoice
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RolesScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun sortByDraggingAndTappingKeepSourcesAndRejectTheWrongRecipient() {
        val clues = listOf(RoleClue.FATHER, RoleClue.OWNER, RoleClue.FIRST, RoleClue.BLESSING,
            RoleClue.SECOND, RoleClue.SONG)
        val round = RolesRound(clues, Random(21))
        val restore = StateRestorationTester(ui)
        restore.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.TEEN, {}, false, {})) {
                ChallengeRounds(Game.ROLES, {}, Difficulty.TEEN) { _, _ -> listOf(round) }
            }
        }
        fun card(clue: RoleClue) = ui.onNodeWithTag("drop-piece-${round.pieces.indexOf(clue)}")
        fun lane(group: RoleGroup) = ui.onNodeWithTag("drop-target-${round.targets.indexOf(group)}")
        ui.onNodeWithText(round.question.text).assertIsDisplayed()
        ui.onNodeWithText("לאם בת ישראל", substring = true).assertExists()
        for (group in RoleGroup.entries) lane(group).assertContentDescriptionEquals(group.label)
        card(RoleClue.FATHER).performClick().assertIsSelected()
        lane(RoleGroup.KOHEN).performClick()
        ui.mainClock.advanceTimeBy(900)
        ui.onNodeWithText("נסו שוב").assertExists()
        lane(RoleGroup.KOHEN).assert(hasStateDescription("הונחו 0"))
        for (clue in clues) {
            card(clue).assertContentDescriptionEquals(clue.spoken.text)
            if (clue == RoleClue.FATHER) {
                val from = card(clue).fetchSemanticsNode().boundsInRoot.center
                val to = lane(clue.group).fetchSemanticsNode().boundsInRoot.center
                ui.onRoot().performTouchInput { swipe(from, to, 260) }
            } else {
                card(clue).performClick()
                lane(clue.group).performClick()
            }
            ui.mainClock.advanceTimeBy(600)
            if (clue == RoleClue.OWNER) restore.emulateSavedInstanceStateRestore()
            card(clue).assertIsNotEnabled()
            ui.onNodeWithTag("role-placed-${clue.name}", useUnmergedTree = true).assertIsDisplayed()
            lane(clue.group).assertTextContains(clue.source)
        }
        for (group in RoleGroup.entries) lane(group).assert(hasStateDescription("הונחו 2"))
        ui.onNodeWithTag("replay-rounds").assertIsEnabled()
    }

    @Test
    fun allRoleCluesAndTheQuestionCanBeSpokenOffline() {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val question = rolesRounds(Difficulty.LITTLE, Random(1)).first().question
        NoaVoice(assets).use { voice ->
            for (reading in RoleClue.entries.map { it.spoken } + question) {
                val clip = voice.synthesize(reading)
                assertEquals(reading.text, reading.syllables.size, clip.spans.size)
                assertTrue(reading.text, clip.spans.all { !it.isEmpty() && it.last < clip.pcm.size })
                assertTrue(reading.text, clip.pcm.any { it > 100 })
            }
        }
    }
}
