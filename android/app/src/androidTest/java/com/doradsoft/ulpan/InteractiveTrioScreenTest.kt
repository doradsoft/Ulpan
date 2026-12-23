package com.doradsoft.ulpan

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.doradsoft.ulpan.anatomy.FacePart
import com.doradsoft.ulpan.anatomy.facePartRounds
import com.doradsoft.ulpan.patterns.directionOddRounds
import com.doradsoft.ulpan.writing.cipherRounds
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

class InteractiveTrioScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test fun facePartsRespondsToWrongAndRightFeatureTaps() {
        val round = facePartRounds(Difficulty.LITTLE, Random(1)).first()
        val wrong = FacePart.entries.first { it != round.target }
        ui.setContent {
            ChallengeRounds(Game.FACE_PARTS, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("question-replay").assertTextEquals(round.target.prompt.text)
        ui.onNodeWithTag("face-canvas").assertIsDisplayed()
        ui.onNodeWithTag("face-part-${wrong.name}").performTouchInput { click() }
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
        ui.onNodeWithTag("face-part-${round.target.name}").performTouchInput { click() }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun directionOddShowsHintAndAcceptsOnlyTheOddOrientation() {
        val round = directionOddRounds(Difficulty.LITTLE, Random(4)).first()
        val odd = round.puzzle.oddIndex
        val wrong = (odd + 1) % round.puzzle.poses.size
        ui.setContent {
            ChallengeRounds(Game.DIRECTION_ODD, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("question-replay").assertTextEquals("איזה פריט פונה לכיוון שונה?")
        ui.onNodeWithTag("hint").performClick()
        ui.onNodeWithTag("direction-item-$wrong").performScrollTo().performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("direction-item-$odd").performScrollTo().performClick()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun cipherDecodesFullSentenceRightToLeftUsingTheSymbolLegend() {
        val round = cipherRounds(Difficulty.LITTLE, Random(7)).first()
        val p = round.puzzle
        ui.setContent {
            ChallengeRounds(Game.CIPHER, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("question-replay").assertTextEquals("גלו את המשפט בכתב הסתרים")
        val firstChar = p.sentence[p.letterIndices.first()]
        val wrongIdx = p.legend.indexOfFirst { it.first != firstChar }
        ui.onNodeWithTag("cipher-key-$wrongIdx").performScrollTo().performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        for (slot in p.letterIndices) {
            val idx = p.legend.indexOfFirst { it.first == p.sentence[slot] }
            ui.onNodeWithTag("cipher-key-$idx").performScrollTo().performClick()
        }
        ui.onNodeWithText(p.sentence).assertExists()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }
}
