package com.doradsoft.ulpan.boards

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

class LightSequenceScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun recallWithTouchesAndKeysThenStartOverOrFinish() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val scores = context.getSharedPreferences("light_sequence", Context.MODE_PRIVATE)
        val original = scores.getInt(Difficulty.TEEN.name, -1)
        val little = scores.getInt(Difficulty.LITTLE.name, -1)
        val sound = mutableStateOf(true)
        val run = LightSequenceRound(Difficulty.TEEN, Random(149))
        val lights = run.sequence
        val keys = listOf(Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six)
        fun tap(tag: String) = ui.onNodeWithTag(tag).performScrollTo().performClick()
        val focused = mutableStateOf(true)
        fun listen() {
            // The flashes and the audio-loading timeout run on the Compose clock. A busy
            // emulator can take more wall time than this to render those same frames.
            ui.mainClock.advanceTimeUntil(8_000) { run.phase == LightPhase.RECALL }
            for (i in 0..5) ui.onNodeWithTag("light-$i").assertIsEnabled()
        }
        fun key(index: Int) = ui.onRoot().performKeyInput { pressKey(keys[index]) }
        try {
            ui.setContent {
                FocusedWindow(focused) {
                    val options = GameOptions(Difficulty.TEEN, {}, sound.value, { sound.value = it })
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, LocalGameOptions provides options) {
                        Box(Modifier.background(Paper)) {
                            ChallengeRounds(Game.LIGHT_SEQUENCE, {}, Difficulty.TEEN) { _, _ -> listOf(run) }
                        }
                    }
                }
            }
            for (i in 0..5) ui.onNodeWithTag("light-$i").assertIsNotEnabled()
            tap("lights-start")
            key(lights.first())
            assertEquals(LightPhase.SHOWING, run.phase)
            assertEquals(0, run.entered)
            if (InstrumentationRegistry.getArguments().getString("captureLights") == "true") {
                ui.waitUntil(5_000) {
                    ui.onAllNodes(hasTestTag("light-${lights.first()}") and isSelected()).fetchSemanticsNodes().isNotEmpty()
                }
                val image = ui.onRoot().captureToImage().asAndroidBitmap()
                context.openFileOutput("lights-board.png", Context.MODE_PRIVATE).use {
                    check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
            }
            listen()
            tap("light-${lights.first()}")
            assertEquals(1, run.entered)
            // Losing the window mid-answer restarts the demonstration only after focus returns.
            focused.value = false
            ui.waitForIdle()
            ui.mainClock.advanceTimeBy(8_000)
            assertEquals(LightPhase.SHOWING, run.phase)
            assertEquals(0, run.entered)
            assertEquals(lights, run.sequence)
            focused.value = true
            listen()
            tap("light-${lights.first()}")
            assertEquals(1, run.entered)
            tap("lights-replay")
            assertEquals(0, run.entered)
            assertEquals(lights, run.sequence)
            tap("sound-button")
            assertFalse(sound.value)
            listen()
            lights.forEachIndexed { position, light -> if (position % 2 == 0) key(light) else tap("light-$light") }
            ui.waitForIdle()
            assertEquals(lights, run.sequence.dropLast(1))
            assertEquals(maxOf(original, lights.size), scores.getInt(Difficulty.TEEN.name, 0))
            assertEquals(little, scores.getInt(Difficulty.LITTLE.name, -1))
            listen()
            tap("light-${(lights.first() + 1) % 6}")
            ui.onNodeWithText("נסו שוב").assertExists()
            ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
            ui.onNodeWithTag("lights-start").assertTextContains("משחק חדש")
            tap("lights-start")
            assertEquals(0, run.recalled)
            assertEquals(maxOf(original, lights.size), scores.getInt(Difficulty.TEEN.name, 0))
            tap("lights-finish")
            ui.onNodeWithTag("replay-rounds").assertExists()
            assertEquals(LightPhase.FINISHED, run.phase)
        } finally {
            // A test run must not set a child's personal record.
            val edit = scores.edit()
            if (original < 0) edit.remove(Difficulty.TEEN.name) else edit.putInt(Difficulty.TEEN.name, original)
            edit.apply()
        }
    }
}
