package com.doradsoft.ulpan

import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.niqqud.*
import com.doradsoft.ulpan.writing.*
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class WordArtScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test fun dictionaryUsesBundledObjectAndOrganismImages() {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val index = JSONObject(assets.open("word_art.json").bufferedReader().use { it.readText() })
        val art = WordArt.load(assets)
        for (stem in index.keys().asSequence().map { index.getString(it) }.distinct()) {
            assertTrue(stem, stem.startsWith("object_") || stem.startsWith("organism_"))
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            assets.open("${stem.substringBefore('_')}s/$stem.webp").use { BitmapFactory.decodeStream(it, null, bounds) }
            assertTrue(stem, bounds.outWidth > 0 && bounds.outHeight > 0)
        }
        assertEquals(listOf("object_apple"), art.prompt("תפוח"))
        assertEquals(1, art.prompt("מַ|יִם").size)
    }

    private fun show(game: Game, round: Challenge) {
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(Difficulty.BIG, {}, false, {})) {
                Box(Modifier.width(320.dp)) {
                    ChallengeRounds(game, {}, Difficulty.BIG) { _, _ -> listOf(round) }
                }
            }
        }
        ui.onNodeWithTag("word-picture", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test fun pictureLeavesTypingAndFocusIntactOnNarrowScreens() {
        show(Game.TYPING, TypingRound("מים", "בראשית א"))
        ui.onNodeWithTag("typing-input").assertIsFocused().performTextInput("מ")
        ui.onNodeWithTag("typing-letter-0").assert(hasStateDescription("נכון"))
        ui.onNodeWithTag("typing-letter-2").assertIsDisplayed()
    }

    @Test fun traceWordShowsItsPictureWithSpeechOff() {
        show(Game.TRACE, TraceRound(WritingWord("מים", "בראשית א"), Difficulty.BIG))
        ui.onNodeWithTag("trace-word-letter-2").assertIsDisplayed()
        ui.onNodeWithTag("trace-pad").assertExists()
    }

    @Test fun aPointedWordKeepsItsPictureWhileVowelsAreHidden() {
        val water = words.single { it.reading.text == "מַיִם" }
        show(Game.NIQQUD_WORDS, NiqqudWord(WordBoard(water, mapOf(0 to Mark.PATAH),
            listOf(Mark.PATAH, Mark.QAMATS))))
        ui.onNodeWithTag("letter-0").assert(hasStateDescription("חסר ניקוד"))
        ui.onNodeWithTag("mark-PATAH").performClick()
        ui.onNodeWithTag("letter-0").performClick()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }
}
