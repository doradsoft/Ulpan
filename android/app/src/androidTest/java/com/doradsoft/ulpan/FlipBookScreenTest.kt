package com.doradsoft.ulpan

import android.content.Context
import android.graphics.Bitmap
import android.view.KeyEvent
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.allViews
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.clock.hebrewCalendarRounds
import com.doradsoft.ulpan.prayer.AmidahRound
import com.doradsoft.ulpan.prayer.Slip
import io.github.doradsoft.flipbook.FlipBook as NativeBook
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

class FlipBookScreenTest {
    @get:Rule val ui = createComposeRule()
    private lateinit var root: View

    private fun show(game: Game, level: Difficulty, round: Challenge, narrow: Boolean = false) {
        ui.setContent {
            root = LocalView.current.rootView
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(level, {}, true, {})) {
                val width = if (narrow) Modifier.widthIn(max = 390.dp) else Modifier
                Box(width.background(Paper).testTag("book-stage")) {
                    ChallengeRounds(game, {}, level) { _, _ -> listOf(round) }
                }
            }
        }
    }

    private fun tag(name: String) = ui.onNodeWithTag(name)
    private fun capture(name: String) {
        if (InstrumentationRegistry.getArguments().getString("captureBooks") != "true") return
        val image = tag("book-stage").captureToImage().asAndroidBitmap()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.openFileOutput("$name.png", Context.MODE_PRIVATE).use {
            check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }

    private fun swipeMonth(forward: Boolean) {
        tag("flip-viewport").performScrollTo().performTouchInput {
            val top = Offset(center.x, height * .17f)
            val bottom = Offset(center.x, height * .83f)
            if (forward) swipe(bottom, top, 350) else swipe(top, bottom, 350)
        }
    }

    private fun swipeRight() {
        tag("flip-viewport").performScrollTo().performTouchInput {
            swipe(Offset(width * .17f, center.y), Offset(width * .83f, center.y), 350)
        }
    }

    @Test fun lockedMonthAcceptsTapsAndIgnoresBothDrags() {
        val round = hebrewCalendarRounds(Difficulty.LITTLE, Random(191)).first { it.task.targets.size > 1 }
        show(Game.HEBREW_CALENDAR, Difficulty.LITTLE, round)
        tag("flip-next").assertDoesNotExist()
        tag("flip-prev").assertDoesNotExist()
        val days = round.task.targets.map { tag("cal-day-0-${it.day}") }
        days.first().performClick()
        swipeMonth(true)
        swipeMonth(false)
        assertEquals(0, round.currentPage())
        for (day in days.drop(1)) day.performClick()
        tag("replay-rounds").assertExists()
    }

    @Test fun festivalLabelDoesNotReplaceTheDateNeededToAnswer() {
        val round = hebrewCalendarRounds(Difficulty.BIG, Random(191)).first {
            it.task.pages[it.task.startPage].monthSlot == 8
        }
        show(Game.HEBREW_CALENDAR, Difficulty.BIG, round)
        val target = round.task.targets.single()
        val month = round.task.pages[target.monthIndex]
        val (_, m, d) = month.gregorianOf(target.day)
        val date = tag("cal-day-${target.monthIndex}-${target.day}")
        date.assertTextContains("ל״ג בעומר").assertTextContains("$d/$m")
        capture("calendar-festival")
        date.performClick()
        tag("replay-rounds").assertExists()
    }

    @Test fun calendarDragCancelAndButtonsReachTheRequiredMonthWithoutAnswering() {
        val round = hebrewCalendarRounds(Difficulty.TEEN, Random(191)).first { it.task.startPage == 0 }
        show(Game.HEBREW_CALENDAR, Difficulty.TEEN, round)
        val target = round.task.targets.single()
        val first = tag("cal-day-0-1")
        val answer = tag("cal-day-${target.monthIndex}-${target.day}")
        tag("flip-prev").assertIsNotEnabled()
        answer.assertDoesNotExist()
        swipeRight()
        assertEquals(0, round.currentPage())
        tag("flip-viewport").performTouchInput {
            down(Offset(center.x, height * .85f))
            moveTo(center)
            moveTo(Offset(center.x, height * .20f))
            cancel()
        }
        // Android's native scroller returns the cancelled page on its own frame clock.
        ui.waitUntil(5_000) { first.isDisplayed() }
        assertEquals(0, round.currentPage())
        swipeMonth(true)
        ui.waitUntil(5_000) { round.currentPage() == 1 }
        first.assertDoesNotExist()
        answer.assertIsDisplayed()
        capture("calendar-book")
        swipeMonth(false)
        ui.waitUntil(5_000) { round.currentPage() == 0 }
        tag("flip-next").performClick()
        ui.waitUntil(5_000) { round.currentPage() == 1 }
        tag("replay-rounds").assertDoesNotExist()
        // Tap the actual date on the outer surface to exercise native hit testing.
        val surface = tag("flip-viewport")
        val offset = answer.fetchSemanticsNode().boundsInWindow.center -
            surface.fetchSemanticsNode().boundsInWindow.topLeft
        surface.performTouchInput { click(offset) }
        tag("replay-rounds").assertExists()
    }

    @Test fun calendarUsesVerticalArrowsAndMouseWheelForMonthTurns() {
        val round = hebrewCalendarRounds(Difficulty.TEEN, Random(191)).first { it.task.startPage == 0 }
        show(Game.HEBREW_CALENDAR, Difficulty.TEEN, round)
        val surface = tag("flip-viewport").performScrollTo()
        fun arrow(code: Int) = ui.runOnIdle {
            val book = root.allViews.filterIsInstance<NativeBook>().single()
            assertTrue(book.requestFocus())
            assertTrue(root.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code)))
            root.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
        }
        arrow(KeyEvent.KEYCODE_DPAD_UP)
        ui.waitUntil(5_000) { round.currentPage() == 1 }
        arrow(KeyEvent.KEYCODE_DPAD_DOWN)
        ui.waitUntil(5_000) { round.currentPage() == 0 }
        surface.performMouseInput { moveTo(center); scroll(1f) }
        ui.waitUntil(5_000) { round.currentPage() == 1 }
        surface.performMouseInput { scroll(-1f) }
        ui.waitUntil(5_000) { round.currentPage() == 0 }
        tag("replay-rounds").assertDoesNotExist()
    }

    @Test fun narrowAmidahKeepsMatchesOnBothPagesAndShowsTheHintedBlessing() {
        val round = AmidahRound(null, listOf(Slip.RAIN, Slip.COME, Slip.MIRACLES))
        show(Game.PRAYER_ORDER, Difficulty.TEEN, round, narrow = true)
        tag("blessing-10").assertExists()
        tag("blessing-11").assertDoesNotExist()
        tag("flip-prev").assertIsNotEnabled()
        tag("blessing-2").performClick()
        tag("slip-RAIN").performClick()
        ui.runOnIdle { assertEquals(2, round.placed[Slip.RAIN]) }
        tag("slip-COME").performClick()
        tag("hint").performClick()
        ui.waitUntil(5_000) { round.currentPage == 1 }
        tag("blessing-1").assertDoesNotExist()
        tag("blessing-19").assertExists()
        tag("flip-next").assertIsNotEnabled()
        assertEquals(Slip.COME, round.picked)
        capture("amidah-book")
        tag("blessing-17").performClick()
        ui.runOnIdle { assertEquals(17, round.placed[Slip.COME]) }
        tag("flip-prev").performClick()
        ui.waitUntil(5_000) { round.currentPage == 0 }
        tag("slip-RAIN").assertDoesNotExist()
        swipeRight()
        ui.waitUntil(5_000) { round.currentPage == 1 }
        tag("slip-COME").assertDoesNotExist()
        val card = tag("slip-MIRACLES").performScrollTo()
        val delta = tag("blessing-18").fetchSemanticsNode().boundsInWindow.center -
            card.fetchSemanticsNode().boundsInWindow.center
        card.performTouchInput { swipe(center, center + delta, 450) }
        ui.runOnIdle { assertEquals(18, round.placed[Slip.MIRACLES]) }
        tag("replay-rounds").assertExists()
    }

    @Test fun completingTheAmidahKeepsTheLeadersSlipOnTheChosenSide() {
        val round = AmidahRound(null, listOf(Slip.LEADER))
        show(Game.PRAYER_ORDER, Difficulty.TEEN, round, narrow = true)
        tag("slip-LEADER").performClick()
        tag("blessing-8").performClick()
        tag("replay-rounds").assertExists()
        tag("blessing-8").assertTextContains(Slip.LEADER.reading.text)
    }

    @Test fun roomyAmidahUsesAnOpenSpreadWhenAvailable() {
        val round = AmidahRound(null, listOf(Slip.RAIN, Slip.COME))
        show(Game.PRAYER_ORDER, Difficulty.TEEN, round)
        val stage = tag("book-stage").fetchSemanticsNode()
        if (stage.size.width < with(ui.density) { 600.dp.roundToPx() }) {
            tag("flip-next").assertExists()
            return
        }
        tag("amidah-spread").assertIsDisplayed()
        tag("flip-next").assertDoesNotExist()
        assertTrue(tag("blessing-1").fetchSemanticsNode().boundsInRoot.center.x >
            tag("blessing-11").fetchSemanticsNode().boundsInRoot.center.x)
        capture("amidah-spread")
    }
}
