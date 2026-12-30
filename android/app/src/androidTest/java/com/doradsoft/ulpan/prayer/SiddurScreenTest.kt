package com.doradsoft.ulpan.prayer

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

class SiddurScreenTest {
    @get:Rule val ui = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val prefs get() = context.getSharedPreferences("siddur", Context.MODE_PRIVATE)
    private val rites by lazy { context.assets.open("siddur.tsv").bufferedReader().useLines(::siddurRites) }
    private var original: String? = null

    @Before fun defaultRite() {
        original = prefs.getString("rite", null)
        prefs.edit().remove("rite").apply()
    }

    @After fun restoreRite() {
        prefs.edit().putString("rite", original).apply()
    }

    private fun show(level: () -> Difficulty, deal: (Difficulty) -> Challenge) {
        ui.setContent {
            val difficulty = level()
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(difficulty, {}, true, {})) {
                ChallengeRounds(Game.PRAYER_ORDER, {}, difficulty) { current, _ -> listOf(deal(current)) }
            }
        }
    }

    private fun tag(name: String) = ui.onNodeWithTag(name)
    private fun open() {
        tag("siddur-open").performClick()
        ui.waitUntil(10_000) { ui.onAllNodesWithTag("siddur-text").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("סידור לימות החול").assertIsDisplayed()
    }

    private fun expectPage(rite: SiddurRite, index: Int) {
        val page = rite.pages[index]
        val expected = hasTestTag("siddur-text") and hasText(page.text)
        ui.waitUntil(5_000) { ui.onAllNodes(expected).fetchSemanticsNodes().size == 1 }
        tag("siddur-rite").assertTextContains("נוסח ${rite.name}")
        tag("siddur-service").assertTextContains(page.serviceName)
        tag("siddur-section").assertTextContains(page.title)
        tag("siddur-title").assertTextEquals(page.title)
    }

    private fun capture(name: String) {
        if (InstrumentationRegistry.getArguments().getString("captureBooks") != "true") return
        val image = tag("siddur-reader").captureToImage().asAndroidBitmap()
        context.openFileOutput("$name.png", Context.MODE_PRIVATE).use {
            check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }

    @Test fun olderChildrenCanTurnPagesJumpToAPrayerAndResumeTheirMorningOrder() {
        val order = OrderRound(shacharit, true, Random(31))
        show({ Difficulty.BIG }) { order }
        tag("step-0").performClick()
        tag("place-0").performClick()
        assertEquals(setOf(0), order.placed)
        val rite = rites.first()
        val start = rite.opening(Difficulty.BIG)
        open()
        expectPage(rite, start)
        capture("siddur-shacharit")
        val scroll = tag("siddur-page").fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        if (scroll.maxValue() > 0f) {
            tag("flip-viewport").performTouchInput { swipeUp() }
            ui.waitUntil(5_000) { scroll.value() > 0f }
            tag("siddur-text").assertTextEquals(rite.pages[start].text)
        }
        tag("flip-viewport").performTouchInput {
            swipe(Offset(width * .12f, center.y), Offset(width * .82f, center.y), 350)
        }
        expectPage(rite, start + 1)
        tag("flip-prev").performClick()
        expectPage(rite, start)
        val sections = rite.sections.getValue("mincha")
        val amidah = sections.first { rite.pages[it].title == "עמידה · אבות" }
        tag("siddur-service").performClick()
        tag("siddur-service-mincha").performScrollTo().performClick()
        expectPage(rite, sections.first())
        tag("siddur-section").performClick()
        tag("siddur-section-$amidah").performScrollTo().performClick()
        expectPage(rite, amidah)
        tag("siddur-close").performClick()
        tag("step-0").assertDoesNotExist()
        tag("step-1").assertExists()
        tag("replay-rounds").assertDoesNotExist()
        assertEquals(setOf(0), order.placed)
    }

    @Test fun changingRiteInTheAmidahPersistsAndKeepsBothPlacedAndPickedSlips() {
        val round = AmidahRound(null, listOf(Slip.LEADER, Slip.RAIN))
        show({ Difficulty.TEEN }) { round }
        tag("slip-LEADER").performClick()
        tag("blessing-8").performClick()
        tag("slip-RAIN").performClick()
        val first = rites.first()
        val other = rites[1]
        val index = first.opening(Difficulty.TEEN)
        open()
        expectPage(first, index)
        capture("siddur-amidah")
        tag("siddur-rite").performClick()
        tag("siddur-rite-${other.id}").performClick()
        expectPage(other, other.corresponding(first.pages[index], Difficulty.TEEN))
        capture("siddur-rite-${other.id}")
        tag("siddur-close").performClick()
        assertEquals(other.id, prefs.getString("rite", null))
        open()
        expectPage(other, other.opening(Difficulty.TEEN))
        tag("siddur-close").performClick()
        assertEquals(Slip.RAIN, round.picked)
        assertEquals(mapOf(Slip.LEADER to 8), round.placed)
        tag("blessing-2").performClick()
        tag("replay-rounds").assertExists()
    }

    @Test fun readerIsAlsoOfferedDuringPackingAndAbsentForYoungerChildren() {
        var level by mutableStateOf(Difficulty.BABY)
        show({ level }) { difficulty ->
            if (difficulty == Difficulty.BIG) PackRound(SpecialDay.SHABBAT, Random(3))
            else prayerRounds(difficulty, Random(3)).first()
        }
        tag("siddur-open").assertDoesNotExist()
        ui.runOnIdle { level = Difficulty.LITTLE }
        tag("siddur-open").assertDoesNotExist()
        ui.runOnIdle { level = Difficulty.BIG }
        tag("siddur-open").assertIsDisplayed()
        tag("siddur").assertExists()
    }
}
