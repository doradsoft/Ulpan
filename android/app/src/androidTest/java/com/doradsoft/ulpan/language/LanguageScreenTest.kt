package com.doradsoft.ulpan.language

import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.GameOptions
import com.doradsoft.ulpan.HebrewDay
import com.doradsoft.ulpan.LocalGameOptions
import com.doradsoft.ulpan.Parasha
import com.doradsoft.ulpan.speech.NoaVoice
import com.doradsoft.ulpan.speech.sampleRate
import com.doradsoft.ulpan.writing.captureKeys
import java.util.Locale
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class LanguageScreenTest {
    @get:Rule val ui = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val today = HebrewDay(1, 1, setOf(Parasha.BESHALACH))
    private val sound = mutableStateOf(false)
    private val restore by lazy { StateRestorationTester(ui) }

    private fun show(game: Game, level: Difficulty): LanguagePack {
        restore.setContent {
            CompositionLocalProvider(LocalGameOptions provides GameOptions(level, {}, sound.value, { sound.value = it }),
                LocalLayoutDirection provides LayoutDirection.Rtl) {
                LanguageScreen(game, {}, level, today)
            }
        }
        return loadLanguagePack(context.assets, game)
    }

    private fun node(tag: String) = ui.onNodeWithTag(tag)
    private fun text(tag: String) = ui.onNodeWithTag(tag, useUnmergedTree = true)
        .fetchSemanticsNode().config[SemanticsProperties.Text].single().text
    private fun click(tag: String) = node(tag).performSemanticsAction(SemanticsActions.OnClick)
    private fun picture(target: Entry, count: Int) = (0 until count).single { slot ->
        target.he in node("language-picture-$slot").fetchSemanticsNode().config[SemanticsProperties.ContentDescription]
    }

    @Test fun voiceSelectionRejectsNetworkAndMissingDataEvenAtHigherQuality() {
        val network = Voice("online", Locale.US, Voice.QUALITY_HIGH, Voice.LATENCY_LOW, true, emptySet())
        val absent = Voice("absent", Locale.US, Voice.QUALITY_HIGH, Voice.LATENCY_LOW, false,
            setOf(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED))
        val unrelated = Voice("other", Locale.FRANCE, Voice.QUALITY_HIGH, Voice.LATENCY_LOW, false, emptySet())
        val unusable = setOf(network, absent, unrelated)
        assertNull(installedVoice(Locale.US, unusable))
        val british = Voice("en-GB", Locale.UK, Voice.QUALITY_HIGH, Voice.LATENCY_LOW, false, emptySet())
        val american = Voice("en-US", Locale.US, Voice.QUALITY_LOW, Voice.LATENCY_LOW, false, emptySet())
        assertEquals(british, installedVoice(Locale.US, unusable + british))
        assertEquals(american, installedVoice(Locale.US, unusable + american + british))
    }

    @Test fun actualPacksHaveMatchingArtworkReadingsAndSourceLabels() {
        for (game in listOf(Game.LANG_DAILY, Game.LANG_TORAH, Game.LANG_TALK)) {
            val pack = loadLanguagePack(context.assets, game)
            assertEquals("en-US", pack.locale)
            assertFalse(pack.rtl)
            assertTrue(pack.entries.size >= 5)
            assertEquals(pack.entries.size, pack.entries.map { it.text }.distinct().size)
            assertEquals("אנגלית", pack.label)
            Mode.entries.forEach {
                val instruction = pack.instructions.getValue(it)
                assertTrue(instruction.text in pack.readings)
                assertEquals("noa", instruction.speaker)
            }
            pack.entries.forEach { item ->
                val spoken = if (pack.deck == Deck.CONVERSATION) item.text.split(' ') + item.text else listOf(item.text)
                spoken.forEach { word ->
                    val reading = pack.pronunciations.getValue(word)
                    assertEquals("ljspeech", reading.speaker)
                    assertEquals(word.split(' ').size, reading.sounds.size)
                }
                assertNotEquals(item.art, 0, context.resources.getIdentifier(item.art, "drawable", context.packageName))
                if (game != Game.LANG_TALK) assertTrue(item.he in pack.readings)
                else {
                    assertEquals(item.text.split(' ').toSet(), item.meanings.keys)
                    for ((word, meaning) in item.meanings) {
                        val pair = pack.tileReadings(item, word)
                        assertEquals(listOf(word, meaning), pair.map { it.text })
                        assertEquals(listOf("ljspeech", "noa"), pair.map { it.speaker })
                    }
                }
                if (game == Game.LANG_TORAH) {
                    assertTrue(item.source.isNotBlank())
                    assertNotNull(item.portion)
                }
            }
        }
    }

    @Test fun spellingUsesTheTypedWordFromEitherDeckAndPrefersTheCurrentSense() {
        val daily = loadLanguagePack(context.assets, Game.LANG_DAILY)
        val torah = loadLanguagePack(context.assets, Game.LANG_TORAH)
        for (pack in listOf(daily, torah)) {
            assertEquals("ספל", pack.spellingMeaning("  CUP ")?.text)
            assertEquals("נהר", pack.spellingMeaning("River")?.text)
            assertNull(pack.spellingMeaning("cyp"))
            assertNull(pack.spellingMeaning("cu"))
        }
        val data = context.assets.open("languages.json").bufferedReader().use { JSONObject(it.readText()) }
        val other = data.language("ENGLISH").getJSONArray("parasha")
        other.put(JSONObject(other.getJSONObject(0).toString()).put("text", "cup").put("he", "נהר"))
        assertEquals("ספל", parseLanguagePack(data, "ENGLISH", "LANG_DAILY").spellingMeaning("cup")?.text)
        assertEquals("נהר", parseLanguagePack(data, "ENGLISH", "LANG_TORAH").spellingMeaning("cup")?.text)
    }

    @Test fun anotherPackCanMapAnUnrelatedCardAndSelectItsOwnPromptAndDirection() {
        val data = context.assets.open("languages.json").bufferedReader().use { JSONObject(it.readText()) }
        val second = JSONObject(data.getJSONArray("languages").getJSONObject(0).toString())
        second.put("id", "ARABIC").put("label", "ערבית").put("locale", "ar-IL").put("rtl", true)
        second.remove("speaker")
        second.remove("pronunciations")
        second.getJSONObject("cards").put("daily", "ANOTHER_CARD")
        second.getJSONObject("instructions").put("picture", "בחרו")
        data.getJSONArray("readings").put(JSONObject().put("marked", "בח|רו").put("ipa", "baχ|ʁˈu"))
        second.getJSONArray("daily").getJSONObject(0).put("text", "كوب")
        data.getJSONArray("languages").put(second)
        val pack = parseLanguagePack(data, "ARABIC", "ANOTHER_CARD")
        assertTrue(pack.pronunciations.isEmpty())
        assertEquals("ערבית", pack.label)
        assertEquals("ar-IL", pack.locale)
        assertTrue(pack.rtl)
        assertEquals("בחרו", pack.instructions.getValue(Mode.PICTURE).text)
        assertEquals(Deck.DAILY, pack.deck)
        assertEquals("كوب", pack.entries.first().text)
    }

    @Test fun bundledSpeakerSynthesizesWordsPhrasesAndTilesAlongsideHebrewPreviews() {
        val daily = loadLanguagePack(context.assets, Game.LANG_DAILY)
        val talk = loadLanguagePack(context.assets, Game.LANG_TALK)
        val torah = loadLanguagePack(context.assets, Game.LANG_TORAH)
        val phrase = talk.entries.first().text
        val readings = listOf(
            daily.pronunciations.getValue(daily.entries.first().text),
            daily.readings.getValue(daily.entries.first().he),
            talk.pronunciations.getValue(phrase),
            talk.pronunciations.getValue(phrase.substringBefore(' ')),
            torah.pronunciations.getValue(torah.entries.first().text),
        )
        NoaVoice(context.assets).use { voice ->
            for (reading in readings) {
                val clip = voice.synthesize(reading)
                assertTrue(reading.text, clip.pcm.size > sampleRate / 8)
                assertTrue(reading.text, clip.pcm.any { it > 1000 })
                assertEquals(reading.sounds.size, clip.spans.size)
                assertTrue(reading.text, clip.spans.all { !it.isEmpty() && it.first >= 0 && it.last < clip.pcm.size })
            }
        }
    }

    @Test fun englishStartsAndReplaysUsingTheBundledAudioTrackPlaybackClock() {
        sound.value = true
        val pack = show(Game.LANG_TALK, Difficulty.BIG)
        val target = text("language-model")
        val prompt = pack.pronunciations.getValue(target)
        fun highlights() = ui.onNodeWithTag("language-model", useUnmergedTree = true)
            .fetchSemanticsNode().config[SemanticsProperties.Text].single().spanStyles
        // Only the offline AudioTrack's playback head drives the spoken-word spans.
        fun waitForPlayback() = ui.waitUntil(30_000) {
            highlights().any { span -> (span.start until span.end) in prompt.words }
        }
        waitForPlayback()
        ui.waitUntil(10_000) { highlights().isEmpty() }
        click("language-replay")
        waitForPlayback()
        sound.value = false
        ui.waitUntil(5_000) { highlights().isEmpty() }
        node("language-replay").assertIsNotEnabled()
        assertEquals(target, text("language-model"))
        node("next-round").assertDoesNotExist()
    }

    @Test fun littleUsesPicturesOnlyAndReviewsOneMissOnceEvenAfterAnotherError() {
        val pack = show(Game.LANG_TORAH, Difficulty.LITTLE)
        node("language-replay").assertIsNotEnabled()
        sound.value = true
        node("language-replay").assertIsEnabled()
        click("language-replay")
        click("question-replay")
        sound.value = false
        val first = text("language-model")
        repeat(4) { index ->
            val item = pack.entries.single { it.text == text("language-model") }
            val slot = picture(item, 2)
            val right = "language-picture-$slot"
            node(right).assertTextContains(item.he)
            node("language-input").assertDoesNotExist()
            if (index == 0) {
                node(right).performScrollTo().performTouchInput { longClick() }
                node("next-round").assertDoesNotExist()
                ui.onNodeWithText("נסו שוב").assertDoesNotExist()
                click("hint")
                node("language-meaning").assertTextContains(item.source, substring = true)
            }
            if (index == 0 || index == 3) {
                assertEquals(first, item.text)
                click("language-picture-${1 - slot}")
                ui.onNodeWithText("נסו שוב").assertExists()
                node("replay-rounds").assertDoesNotExist()
            }
            click(right)
            node("language-meaning").assertTextContains(item.he, substring = true)
                .assertTextContains(item.source, substring = true)
            if (index < 3) click("next-round")
        }
        node("language-review").assertExists()
        click("replay-rounds")
        node("language-review").assertDoesNotExist()
        ui.onNodeWithText("תרגיל 1 מתוך 3").assertExists()
    }

    @Test fun spellingReusesTheWordsKeepsMistakesEditableAndAcceptsWhitespaceAndUppercase() {
        val pack = show(Game.LANG_DAILY, Difficulty.BIG)
        val targets = mutableListOf<String>()
        repeat(4) {
            val target = pack.entries.single { it.text == text("language-model") }
            targets += target.text
            click("language-picture-${picture(target, 3)}")
            click("next-round")
        }
        val field = node("language-input")
        val words = mutableListOf<String>()
        repeat(4) { index ->
            val word = text("language-model")
            words += word
            field.assertIsFocused().assert(hasImeAction(ImeAction.Done))
            if (index == 0) {
                click("exercise-key-x")
                ui.onRoot().captureKeys("english")
                field.performKeyInput { pressKey(Key.Y) }
                click("exercise-case")
                click("exercise-key-z")
                field.assertTextEquals("xyZ")
                click("exercise-backspace")
                click("exercise-case")
                click("exercise-key-z")
                field.performImeAction()
                field.performTextInputSelection(TextRange(1, 3))
                restore.emulateSavedInstanceStateRestore()
                field.assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(1, 3)))
                field.assertTextEquals("xyz").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error))
                node("next-round").assertDoesNotExist()
            }
            field.performTextReplacement("  ${word.uppercase()} ")
            node("language-check").assertDoesNotExist()
            node("next-round").assertExists()
            ui.onRoot().performKeyInput { pressKey(Key.Enter) }
            assertEquals(word, text("language-model"))
            click("next-round")
        }
        assertEquals(targets.toSet(), words.toSet())
        assertNotEquals(targets, words)
        node("language-review").assertExists()
        assertEquals(words.first(), text("language-model"))
        for (letter in words.first()) click("exercise-key-$letter")
        node("replay-rounds").assertExists()
    }

    @Test fun teenSentenceModelIsOptionalAndTilesCanBeUndoneAndCheckedInOrder() {
        val pack = show(Game.LANG_TALK, Difficulty.TEEN)
        ui.onNodeWithTag("language-model", useUnmergedTree = true).assertDoesNotExist()
        val phrase = pack.entries.single { it.he == text("language-cue") }.text
        click("hint")
        assertEquals(phrase, text("language-model"))
        val words = phrase.split(' ')
        val tiles = words.indices.map { node("language-tile-$it").fetchSemanticsNode().config[SemanticsProperties.Text].single().text }
        assertNotEquals(words, tiles)
        click("language-tile-0")
        node("language-tile-0").assertIsNotEnabled()
        click("language-undo")
        node("language-tile-0").assertIsEnabled()
        tiles.indices.forEach { click("language-tile-$it") }
        ui.onNodeWithText("נסו שוב").assertDoesNotExist()
        click("language-check")
        ui.onNodeWithText("נסו שוב").assertExists()
        node("next-round").assertDoesNotExist()
        repeat(words.size) { click("language-undo") }
        val remaining = tiles.indices.toMutableSet()
        for ((position, word) in words.withIndex()) {
            val id = remaining.first { tiles[it] == word }
            remaining.remove(id)
            click("language-tile-$id")
            assertEquals(word, text("language-placed-$position"))
        }
        node("language-check").assertDoesNotExist()
        node("next-round").assertExists()
    }
}
