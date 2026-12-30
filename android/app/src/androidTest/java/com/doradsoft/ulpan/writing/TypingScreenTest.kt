package com.doradsoft.ulpan.writing

import android.content.pm.PackageManager
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import com.doradsoft.ulpan.ChallengeRounds
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.MainActivity
import com.doradsoft.ulpan.Subcategory
import com.doradsoft.ulpan.awaitApplause
import com.doradsoft.ulpan.libraryCard
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TypingScreenTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun field() = ui.onNodeWithTag("typing-input")
    private fun input() = field().fetchSemanticsNode().config[SemanticsProperties.EditableText].text
    private fun card() = ui.onNodeWithTag("typing-word")
    private fun target() = card().fetchSemanticsNode().config[SemanticsProperties.Text].single()

    @Test
    fun everyKeyHasTheExpectedOfflineLetterNameAndVoice() {
        val root = ui.activity.assets.open("languages.json").bufferedReader().use { JSONObject(it.readText()) }
        val hebrew = root.letterNames(hebrew = true)
        val english = root.letterNames(hebrew = false)
        assertEquals(('א'..'ת').toSet(), hebrew.keys)
        assertEquals(('a'..'z').toSet(), english.keys)
        for (key in hebrewKeys.joinToString("")) assertEquals(letterName(key), hebrew.getValue(key))
        for (key in englishKeys.joinToString("")) {
            val name = english.getValue(key)
            assertEquals("ljspeech", name.speaker)
            assertEquals(key.uppercase(), name.text)
            assertTrue(name.ipa.isNotBlank())
        }
    }

    @Test
    fun retryAfterRecreationAndFinishWithImeKeyboardAndTouch() {
        ui.libraryCard(Subcategory.WRITING, Game.TYPING).performClick()
        ui.onNodeWithTag("typing-check").assertDoesNotExist()
        val seen = mutableSetOf<String>()
        repeat(5) { index ->
            ui.onNodeWithText("מילה ${index + 1} מתוך 5").assertExists()
            val word = target().text
            assertTrue(seen.add(word))
            field().assertIsFocused().assert(hasImeAction(ImeAction.Done))
            ui.onNodeWithTag("exercise-keyboard").assertExists()
            if (index == 0 && ui.activity.packageManager.hasSystemFeature(PackageManager.FEATURE_INPUT_METHODS)) {
                ui.onNodeWithTag("exercise-native").performSemanticsAction(SemanticsActions.OnClick)
                ui.onNodeWithTag("typing-language").assertHasClickAction()
                ui.onNodeWithTag("exercise-keys").performSemanticsAction(SemanticsActions.OnClick)
            }
            assertEquals("", input())

            if (index == 0) {
                field().performImeAction()
                ui.onNodeWithText("נסו שוב").assertDoesNotExist()
                val incomplete = word.dropLast(1)
                field().performTextInput(incomplete)
                field().performImeAction()
                ui.onNodeWithText("נסו שוב").assertExists()
                ui.onNodeWithTag("next-round").assertDoesNotExist()
                ui.activityRule.scenario.recreate()
                assertEquals(word, target().text)
                assertEquals(incomplete, input())
                field().assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange,
                    TextRange(incomplete.length)))
                field().assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "המילה שונה מהדוגמה"))
                field().performTextReplacement(" $word\u05B0 ")
                field().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
            } else if (index == 1) {
                for (letter in word) ui.onNodeWithTag("exercise-key-$letter")
                    .performSemanticsAction(SemanticsActions.OnClick)
            } else {
                field().performTextInput(word)
            }
            // The whole word is right without a button.
            card().assertIsNotEnabled()
            if (index == 4) {
                ui.awaitApplause()
                // The keyboard can still be sliding away while applause starts. Activate
                // the replay control without relying on a transient screen coordinate.
                ui.onNodeWithTag("replay-rounds").assertIsEnabled()
                    .performSemanticsAction(SemanticsActions.OnClick)
            } else {
                val next = ui.onNodeWithTag("next-round").assertExists()
                if (index == 1) {
                    ui.onRoot().performKeyInput { pressKey(Key.Enter) }
                    assertEquals(word, input())
                    ui.onNodeWithText("מילה 2 מתוך 5").assertExists()
                }
                next.performSemanticsAction(SemanticsActions.OnClick)
            }
        }
        ui.onNodeWithText("מילה 1 מתוך 5").assertExists()
        assertEquals("", input())
        field().assertIsFocused()
    }

    @Test
    fun changingLevelClearsTheDraftAndTappingTheWordHighlightsASpokenLetter() {
        ui.libraryCard(Subcategory.WRITING, Game.TYPING).performClick()
        for ((level, lengths) in listOf("LITTLE" to 2..4, "TEEN" to 5..48)) {
            field().performTextInput("א")
            ui.onNodeWithTag("difficulty-button").performClick()
            ui.onNodeWithTag("level-BABY").assertIsNotEnabled()
            ui.onNodeWithTag("level-$level").performClick()
            assertTrue(target().length in lengths)
            assertEquals("", input())
        }
        card().performSemanticsAction(SemanticsActions.OnClick)
        ui.waitUntil(timeoutMillis = 30_000) {
            target().spanStyles.any { it.end - it.start == 1 }
        }
        ui.onNodeWithTag("sound-button").performClick()
        card().assertIsNotEnabled()
        ui.onNodeWithTag("typing-letter-0").assertIsNotEnabled()
        ui.onNodeWithTag("question-replay").assertIsNotEnabled()
    }

    private fun showRepeatedLetters(): TypingRound {
        val round = TypingRound("שמיים", "פרשת בראשית")
        ui.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    ChallengeRounds(Game.TYPING, {}, Difficulty.BIG) { _, _ -> listOf(round) }
                }
            }
        }
        return round
    }

    @Test
    fun lockCorrectLettersAndKeepTheMistakeUntilTheChildPressesBackspace() {
        val round = showRepeatedLetters()
        fun letter(index: Int) = ui.onNodeWithTag("typing-letter-$index")
        fun backspace() = field().performKeyInput { pressKey(Key.Backspace) }

        for (letter in "ךםןףץ") ui.onNodeWithTag("exercise-key-$letter").assertTextEquals(letter.toString())
        field().assertIsFocused()
        for (letter in "שמי") ui.onNodeWithTag("exercise-key-$letter")
            .performSemanticsAction(SemanticsActions.OnClick)
        ui.onRoot().captureKeys("hebrew")
        for (i in 0..2) letter(i).assert(hasStateDescription("נכון"))
        letter(3).assert(hasStateDescription("טרם הוקלד"))
        backspace()
        assertEquals("שמי", input())

        field().performTextInput("א")
        assertEquals("שמיא", input())
        field().assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error))
        letter(3).assert(hasStateDescription("שגוי"))
        field().performTextInput("י")
        assertEquals("שמיא", input())
        letter(3).assert(hasStateDescription("שגוי"))
        letter(4).assert(hasStateDescription("טרם הוקלד"))

        ui.onNodeWithTag("exercise-backspace").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals("שמי", input())
        field().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
        letter(2).assert(hasStateDescription("נכון"))
        letter(3).assert(hasStateDescription("טרם הוקלד"))
        ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
        field().performTextInput("ים")
        assertEquals(round.word, input())
        for (i in round.word.indices) letter(i).assert(hasStateDescription("נכון"))
        ui.onNodeWithTag("replay-rounds").assertIsEnabled()
    }

    @Test
    fun speakerReadsWholeWordBeforeSpellingAndTapsSelectJustOneOccurrence() {
        val round = showRepeatedLetters()
        fun waitForHighlight(matches: (Int, Int) -> Boolean) {
            ui.waitUntil(timeoutMillis = 30_000) {
                target().spanStyles.any { matches(it.start, it.end) }
            }
        }
        field().performTextInput("ש")
        ui.onNodeWithTag("typing-replay", useUnmergedTree = true).performTouchInput { click() }
        waitForHighlight { start, end -> end - start > 1 }
        waitForHighlight { start, end -> start == 0 && end == 1 }
        // Tap both yods and the final mem while the keyboard has a partially typed word.
        for (i in listOf(3, 2, 4)) {
            ui.onNodeWithTag("typing-letter-$i").assertContentDescriptionEquals(round.letters[i].text)
                .performTouchInput { click() }
            waitForHighlight { start, end -> start == i && end == i + 1 }
            assertEquals("ש", input())
            field().assertIsFocused()
        }
    }
}
