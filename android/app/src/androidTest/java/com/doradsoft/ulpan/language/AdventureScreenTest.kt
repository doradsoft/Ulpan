package com.doradsoft.ulpan.language

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class AdventureScreenTest {
    @get:Rule val ui = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val sound = mutableStateOf(false)
    private val restore by lazy { StateRestorationTester(ui) }
    private fun node(tag: String) = ui.onNodeWithTag(tag)
    private fun click(tag: String) = node(tag).performSemanticsAction(SemanticsActions.OnClick)
    private fun line(index: Int) = ui.onNodeWithTag("adventure-line-$index", useUnmergedTree = true)
        .fetchSemanticsNode().config[SemanticsProperties.Text].single()
    private fun show(game: Game, level: Difficulty): AdventurePack {
        restore.setContent {
            CompositionLocalProvider(LocalGameOptions provides GameOptions(level, {}, sound.value, { sound.value = it }),
                LocalLayoutDirection provides LayoutDirection.Rtl) {
                AdventureScreen(game, {}, level)
            }
        }
        return loadAdventurePack(context.assets, game)
    }

    @Test fun catalogLoadsEveryRequestAndEverySceneWithOfflineSpeechAndArt() {
        val pack = loadAdventurePack(context.assets, Game.LANG_ROOM)
        val words = pack.words
        val daily = loadLanguagePack(context.assets, Game.LANG_DAILY)
        assertTrue(words.values.all { it in daily.entries })
        val spoken = words.values.map { it.text } + Position.entries.map { it.spoken } +
            pack.room.map { it.text } + pack.shop.flatMap { listOf(it.text, it.which, it.howMany) } +
            listOf("Which item?", "How many?") +
            pack.stories.flatMap { story -> story.scenes.values.map { it.text } + story.question }
        spoken.forEach { assertEquals(it, "ljspeech", pack.pronunciations.getValue(it).speaker) }
        for (story in pack.stories) {
            assertTrue(story.title in pack.pronunciations)
            assertEquals(3, story.scenes.size)
            assertTrue(story.answer in story.scenes)
            for (entry in story.scenes.values) {
                assertNotEquals(entry.art, 0, context.resources.getIdentifier(entry.art, "drawable", context.packageName))
                assertEquals("noa", pack.readings.getValue(entry.he).speaker)
            }
        }
        for (entry in words.values) assertEquals("noa", pack.readings.getValue(entry.he).speaker)
    }

    @Test fun roomSupportsRealDragThenTapsWithoutLosingTheFirstPlacement() {
        val pack = show(Game.LANG_ROOM, Difficulty.TEEN)
        fun current() = pack.room.single { it.text == line(0).text }
        val first = current()
        val item = "room-item-${first.item}"
        val destination = first.place.name.lowercase()
        val on = node("room-place-on").fetchSemanticsNode().boundsInRoot.center
        val under = node("room-place-under").fetchSemanticsNode().boundsInRoot.center
        val next = node("room-place-next").fetchSemanticsNode().boundsInRoot.center
        assertTrue(on.y < under.y && under.x < next.x)
        node(item).performTouchInput { longClick() }
        node("room-placed-$destination").assertDoesNotExist()
        click("hint")
        node("language-meaning").assertTextEquals(first.he)
        click("hint")
        click(item)
        click("room-place-${Position.entries.first { it != first.place }.name.lowercase()}")
        ui.onNodeWithText("נסו שוב").assertExists()
        val start = node(item).fetchSemanticsNode().boundsInRoot.center
        val end = node("room-place-$destination").fetchSemanticsNode().boundsInRoot.center
        ui.onRoot().performTouchInput { swipe(start, end, 350) }
        node("room-placed-$destination").assertIsDisplayed()
        node(item).assertDoesNotExist()
        val second = current()
        assertNotEquals(first.item, second.item)
        assertNotEquals(first.place, second.place)
        restore.emulateSavedInstanceStateRestore()
        assertEquals(second, current())
        node("room-placed-$destination").assertIsDisplayed().performClick()
        click("room-item-${second.item}")
        node("room-place-${second.place.name.lowercase()}").performTouchInput { longClick() }
        node("next-round").assertDoesNotExist()
        click("room-place-${second.place.name.lowercase()}")
        node("language-meaning").assertTextEquals(second.he)
        click("next-round")
        node("room-placed-$destination").assertDoesNotExist()
        node("language-meaning").assertDoesNotExist()
        assertNotEquals(first, current())
    }

    @Test fun storyLetsTeensListenBeforeRevealingTextAndReorderAfterAnswering() {
        val pack = show(Game.LANG_STORY, Difficulty.TEEN)
        // Muting must leave an English transcript so this level remains playable.
        ui.onNodeWithTag("adventure-line-3", useUnmergedTree = true).assertExists()
        sound.value = true
        ui.onNodeWithTag("adventure-line-0", useUnmergedTree = true).assertDoesNotExist()
        click("hint")
        val story = pack.stories.single { it.question == line(3).text }
        val items = story.scenes.keys.toList()
        assertEquals(story.scenes.values.first().text, line(0).text)
        node("language-meaning").assertTextContains(story.questionHe, substring = true)
        click("hint")
        val answer = "story-card-${story.answer}"
        node(answer).performTouchInput { longClick() }
        node("story-timeline").assertDoesNotExist()
        click("story-card-${items.first { it != story.answer }}")
        ui.onNodeWithText("נסו שוב").assertExists()
        click(answer)
        node("story-timeline").assertExists()
        node("language-check").assertIsNotEnabled()
        items.reversed().forEach { click("story-card-$it") }
        click("language-check")
        ui.onNodeWithText("נסו שוב").assertExists()
        repeat(3) { click("language-undo") }
        click("story-card-${items[0]}")
        restore.emulateSavedInstanceStateRestore()
        node("story-placed-0").assertExists()
        items.drop(1).forEach { click("story-card-$it") }
        node("language-check").assertDoesNotExist()
        node("language-meaning").assertTextEquals(story.he)
        click("next-round")
        node("story-timeline").assertDoesNotExist()
        ui.onNodeWithTag("adventure-line-0", useUnmergedTree = true).assertDoesNotExist()
        click("hint")
        assertNotEquals(story.question, line(3).text)
    }

    @Test fun littleStoryPlaysEveryLineAndQuestionAndReplaysWithoutNeedingAnInstalledVoice() {
        sound.value = true
        val pack = show(Game.LANG_STORY, Difficulty.LITTLE)
        val story = pack.stories.single { it.question == line(3).text }
        (story.scenes.values.map { it.text } + story.question).forEachIndexed { index, text ->
            assertEquals(text, line(index).text)
            ui.waitUntil(30_000) { line(index).spanStyles.isNotEmpty() }
        }
        click("language-replay")
        ui.waitUntil(30_000) { line(0).spanStyles.isNotEmpty() }
        sound.value = false
        node("language-replay").assertIsNotEnabled()
        click("story-card-${story.answer}")
        node("story-timeline").assertDoesNotExist()
        node("next-round").assertExists()
    }

    @Test fun tappingAWordHighlightsOnlyThatWordAndTheSignStillReplaysTheLine() {
        sound.value = true
        show(Game.LANG_ROOM, Difficulty.LITTLE)
        fun lit() = line(0).let { text ->
            text.spanStyles.map { text.text.substring(it.start, it.end) }
        }
        val words = line(0).text.split(' ')
        ui.waitUntil(30_000) { lit().isNotEmpty() }
        ui.waitUntil(20_000) { lit().isEmpty() }
        val text = ui.onNodeWithTag("adventure-line-0", useUnmergedTree = true)
        text.performTouchInput { click(Offset(width * .12f, height * .3f)) }
        ui.waitUntil(5_000) { lit() == words.take(1) }
        ui.waitUntil(20_000) { lit().isEmpty() }
        val actions = node("language-replay").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(words, actions.map { it.label })
        ui.runOnIdle { actions.last().action() }
        ui.waitUntil(5_000) { lit() == words.takeLast(1) }
        ui.waitUntil(20_000) { lit().isEmpty() }
        // The whole highlight for "the" can fall between two Compose
        // queries. Check progress across the line through its final word at
        // both replay speeds, instead of requiring that particular frame.
        repeat(2) {
            click("language-replay")
            val heard = mutableSetOf<String>()
            ui.waitUntil(20_000) {
                heard += lit()
                words.last() in heard
            }
            assertTrue("Expected a full replay of $words, observed $heard",
                heard.size >= 3 && words.take(3).any { it in heard })
            ui.waitUntil(5_000) { lit().isEmpty() }
        }
        sound.value = false
        assertTrue(node("language-replay").fetchSemanticsNode().config[SemanticsActions.CustomActions].isEmpty())
    }

    @Test fun shopClarifiesBothLinesKeepsExtrasAfterAMissAndResetsAfterServing() {
        val pack = show(Game.LANG_SHOP, Difficulty.TEEN)
        val requests = (0..1).map { index -> pack.shop.single { it.text == line(index).text } }
        click("shop-which")
        node("shop-caption").assertTextEquals(requests.joinToString(" ") { it.which })
        click("shop-how-many")
        node("shop-caption").assertTextEquals(requests.joinToString(" ") { it.howMany })
        val extra = requests.first().item
        node("shop-item-$extra").performTouchInput { longClick() }
        node("language-check").assertIsNotEnabled()
        click("shop-item-$extra")
        click("language-clear")
        node("shop-count-$extra").assertDoesNotExist()
        click("hint")
        node("language-meaning").assertTextEquals(requests.joinToString("\n") { it.he })
        for (line in requests.reversed()) repeat(line.count) { click("shop-item-${line.item}") }
        restore.emulateSavedInstanceStateRestore()
        click("shop-item-$extra")
        click("language-check")
        node("shop-count-$extra").assertTextEquals((requests.first().count + 1).toString())
        ui.onNodeWithText("נסו שוב").assertExists()
        click("language-undo")
        click("language-check")
        click("next-round")
        node("shop-count-$extra").assertDoesNotExist()
        node("language-check").assertIsNotEnabled()
    }
}
