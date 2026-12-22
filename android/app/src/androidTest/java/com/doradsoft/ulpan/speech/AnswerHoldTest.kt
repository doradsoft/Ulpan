package com.doradsoft.ulpan.speech

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.GameOptions
import com.doradsoft.ulpan.LocalGameOptions
import com.doradsoft.ulpan.blessings.BlessingsScreen
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class AnswerHoldTest {
    @get:Rule val ui = createComposeRule()

    @Test fun holdingAnUnpreparedChoicePlaysAudioAndMuteCancelsItWithoutChoosing() {
        val sound = mutableStateOf(true)
        var taps = 0
        lateinit var reader: BoardReader<String>
        ui.setContent {
            CompositionLocalProvider(LocalGameOptions provides GameOptions(Difficulty.LITTLE, {}, sound.value, {})) {
                reader = rememberBoardReader(emptyMap())
                Box(Modifier.size(140.dp).testTag("answer").answerClick(
                    onPreview = { reader.preview("דוד · 25 דק׳") },
                    onClick = { taps++ },
                ))
            }
        }
        val answer = ui.onNodeWithTag("answer")
        answer.performTouchInput { longClick() }
        // Highlighting begins only after the offline model produced audio and playback started.
        ui.waitUntil(30_000) { reader.highlight != null || reader.failed }
        ui.runOnIdle {
            assertFalse(reader.failed)
            assertEquals(0, taps)
            sound.value = false
        }
        answer.performTouchInput { longClick() }
        ui.runOnIdle {
            assertNull(reader.highlight)
            assertFalse(reader.preparing)
            assertEquals(0, taps)
        }
        answer.performTouchInput { click() }
        ui.runOnIdle { assertEquals(1, taps) }
    }

    @Test fun blessingsSingleTapNarratesImmediatelyWithoutDoubleTap() {
        ui.setContent {
            CompositionLocalProvider(LocalGameOptions provides GameOptions(Difficulty.LITTLE, {}, true, {})) {
                BlessingsScreen({}, Difficulty.LITTLE)
            }
        }
        val foodTag = ui.onAllNodes(SemanticsMatcher("food") {
            it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("food-") == true
        }).fetchSemanticsNodes().first().config[SemanticsProperties.TestTag]
        ui.onNodeWithTag(foodTag).performTouchInput { click() }
        ui.onNodeWithTag(foodTag).assertIsSelected()
        // If BoardReader were recreated on tap, narration would stop before the follow-up highlights.
        ui.waitUntil(30_000) {
            ui.onAllNodesWithText("מה מברכים?").fetchSemanticsNodes().any { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.spanStyles.isNotEmpty() } == true
            }
        }
    }
}
