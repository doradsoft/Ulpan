package com.doradsoft.ulpan

import android.content.Context
import android.graphics.Bitmap
import android.view.KeyEvent
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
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

    private fun show(game: Game, level: Difficulty, round: Challenge, narrow: Boolean = false, wide: Boolean = false) {
        ui.setContent {
            root = LocalView.current.rootView
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(level, {}, true, {})) {
                val width = if (narrow) Modifier.widthIn(max = 390.dp) else Modifier
                BoxWithConstraints(width) {
                    // Exercise the desktop control on the phone-only CI jobs too.
                    val density = LocalDensity.current
                    val window = if (wide && maxWidth < 720.dp) Density(density.density * (maxWidth / 720.dp)) else density
                    CompositionLocalProvider(LocalDensity provides window) {
                        Box(Modifier.background(Paper).testTag("book-stage")) {
                            ChallengeRounds(game, {}, level) { _, _ -> listOf(round) }
                        }
                    }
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

    private fun turnFirstSheet(vertical: Boolean) {
        val viewport = tag("flip-viewport").performScrollTo()
        val reader = ui.runOnIdle {
            root.allViews.filterIsInstance<NativeBook>().single().also {
                assertEquals(NativeBook.TransitionStyle.PAGE_CURL, it.transitionStyle)
                // Device farms often disable animations. Override only this test reader.
                it.reducedMotionProvider = { false }
            }
        }
        viewport.performTouchInput {
            val travel = if (vertical) Offset(0f, -height * .45f) else Offset(width * .45f, 0f)
            val start = center - travel * .90f
            down(start)
            moveTo(start + travel * .25f, 50)
            moveTo(start + travel, 120)
        }
        // Keep the actual pointer down across the frame capture. The game still owns page zero.
        ui.runOnIdle {
            assertEquals(0, reader.position)
            val sheet = requireNotNull(reader.currentPage())
            assertTrue(sheet.left in 1 until reader.width)
            assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS, sheet.importantForAccessibility)
        }
        capture(if (vertical) "calendar-curl" else "amidah-curl")
        viewport.performTouchInput { up() }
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
        val sheet = ui.runOnIdle { requireNotNull(root.allViews.filterIsInstance<NativeBook>().single().currentPage()) }
        swipeRight()
        ui.runOnIdle { assertEquals(0, sheet.left) }
        assertEquals(0, round.currentPage())
        tag("flip-viewport").performTouchInput {
            down(Offset(center.x, height * .85f))
            moveTo(center)
            moveTo(Offset(center.x, height * .20f))
            cancel()
        }
        // The first day can already be visible partway through the native rollback.
        ui.waitUntil(5_000) {
            ui.runOnUiThread {
                sheet.left == 0 && sheet.importantForAccessibility != View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            }
        }
        first.assertIsDisplayed()
        assertEquals(0, round.currentPage())
        turnFirstSheet(vertical = true)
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
        // The native reader cancels an in-flight turn when a new viewport is laid out.
        ui.waitUntil(5_000) {
            ui.runOnUiThread {
                root.allViews.filterIsInstance<NativeBook>().singleOrNull()?.run {
                    isShown && isLaidOut && !isLayoutRequested && position == 0
                } == true
            }
        }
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
        tag("amidah-layout").assertDoesNotExist()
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
        turnFirstSheet(vertical = false)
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

    @Test fun wideAmidahCanSwitchLayoutsWithoutLosingTheSelectedSlipOrItsHint() {
        val round = AmidahRound(null, listOf(Slip.LEADER, Slip.COME))
        show(Game.PRAYER_ORDER, Difficulty.TEEN, round, wide = true)
        val layout = tag("amidah-layout")
        tag("amidah-spread").assertIsDisplayed()
        tag("slip-LEADER").performClick()
        tag("blessing-8").performClick()
        tag("slip-COME").performClick()
        tag("hint").performClick()
        layout.assertTextContains("דפדוף").performClick()
        tag("amidah-spread").assertDoesNotExist()
        ui.waitUntil(5_000) { round.currentPage == 1 }
        tag("blessing-17").assertExists()
        assertEquals(Slip.COME, round.picked)
        tag("flip-prev").performClick()
        ui.waitUntil(5_000) { round.currentPage == 0 }
        tag("blessing-8").assertTextContains(Slip.LEADER.reading.text)
        layout.assertTextContains("שני עמודים").performClick()
        tag("flip-next").assertDoesNotExist()
        tag("amidah-spread").assertIsDisplayed()
        tag("blessing-8").assertTextContains(Slip.LEADER.reading.text)
        tag("blessing-17").performClick()
        tag("replay-rounds").assertExists()
        assertEquals(mapOf(Slip.LEADER to 8, Slip.COME to 17), round.placed)
    }
}
