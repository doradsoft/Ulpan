package com.doradsoft.ulpan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CarouselHeaderTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun compactPhoneKeepsTheVisualPerceptionTitleAndAllPageButtonsReadable() = checkHeader(360.dp)

    @Test
    fun smallPhoneBalancesWrappedPageButtons() = checkHeader(320.dp)

    @Test
    fun narrowMixedRowAlignsFacesAndLeavesRoomForTheStackAndBadge() = checkFaces(320.dp)

    @Test
    fun wideMixedRowAlignsFacesAndLeavesRoomForTheStackAndBadge() = checkFaces(900.dp)

    @Test
    fun resizingReplacesOnlyTheOverflowPagerAndKeepsItsSelectedCard() {
        val filter = GameFilter(selected = true, subcategories = setOf(Subcategory.JERUSALEM))
        val wide = mutableStateOf(false)
        ui.setContent {
            BoxWithConstraints {
                val width = if (wide.value) 1050.dp else 360.dp
                val density = Density(LocalDensity.current.density * minOf(1f, maxWidth / width))
                CompositionLocalProvider(LocalDensity provides density, LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(Modifier.width(width)) { Home(filter, {}, {}) }
                }
            }
        }
        val inRow = hasAnyAncestor(hasTestTag("carousel-JERUSALEM"))
        val horizontal = inRow and SemanticsMatcher.keyIsDefined(SemanticsProperties.HorizontalScrollAxisRange)
        val second = ui.onNode(inRow and hasContentDescription("הצגת ${Game.TOUR.title}"))
        ui.inLibrary("carousel-JERUSALEM")
        ui.onNode(horizontal).assertExists()
        second.performClick().assertIsSelected()

        ui.runOnIdle { wide.value = true }
        ui.inLibrary("carousel-JERUSALEM")
        ui.onNode(horizontal).assertDoesNotExist()
        second.assertDoesNotExist()
        for (game in listOf(Game.GATES, Game.TOUR, Game.TEMPLE)) {
            ui.onNode(inRow and hasTestTag("game-${game.name}")).assertIsDisplayed().assertHasClickAction()
        }

        ui.runOnIdle { wide.value = false }
        ui.inLibrary("carousel-JERUSALEM")
        second.assertIsSelected()
        ui.onNode(inRow and hasTestTag("game-TOUR")).assertIsDisplayed()
    }

    @Test
    fun recycledSlotShowsTheNewIllustrationAndRestoresTheFirstWhenScrollingBack() {
        val game = mutableStateOf(Game.ADDITION)
        ui.setContent {
            val (art) = gameCardStyle(game.value)
            LibraryArt(art, 62.dp, Modifier.testTag("art").background(Color.White))
        }
        val slot = ui.onNodeWithTag("art")
        val bounds = slot.getUnclippedBoundsInRoot()
        fun picture() = slot.captureToImage().asAndroidBitmap()
        fun hasInk(image: android.graphics.Bitmap): Boolean {
            val pixels = IntArray(image.width * image.height)
            image.getPixels(pixels, 0, image.width, 0, 0, image.width, image.height)
            return pixels.count { it != android.graphics.Color.WHITE } > pixels.size / 100
        }
        ui.waitUntil(5_000) { hasInk(picture()) }
        val first = picture()
        // The addition logo is WebP and the after-blessing logo is a vector.
        ui.runOnIdle { game.value = Game.AFTER_BLESSING }
        ui.waitUntil(5_000) { picture().let { hasInk(it) && !it.sameAs(first) } }
        assertEquals(bounds, slot.getUnclippedBoundsInRoot())
        ui.runOnIdle { game.value = Game.ADDITION }
        ui.waitUntil(5_000) { picture().sameAs(first) }
        assertEquals(bounds, slot.getUnclippedBoundsInRoot())
    }

    private fun checkFaces(width: Dp) {
        val filter = GameFilter(selected = true, subcategories = setOf(Subcategory.GEOMETRY), age = Difficulty.BIG)
        val played = mutableStateOf(emptySet<Game>())
        ui.setContent {
            BoxWithConstraints {
                // Exercise the wide breakpoint even when the instrumented device is a phone.
                val density = Density(LocalDensity.current.density * minOf(1f, maxWidth / width))
                CompositionLocalProvider(LocalDensity provides density, LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(Modifier.width(width)) { Home(filter, {}, {}, played.value) }
                }
            }
        }
        ui.inLibrary("carousel-GEOMETRY")
        fun bounds(tag: String) = ui.onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()
        fun titleTop(text: String) = ui.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot().top
        val single = bounds("game-TRIANGLES")
        val singleArt = bounds("art-game-TRIANGLES")
        val back = bounds("series-back-ANGLES_SERIES")
        val middle = bounds("series-middle-ANGLES_SERIES")
        for (progress in listOf(false, true)) {
            if (progress) ui.runOnIdle { played.value = setOf(Game.ANGLES) }
            val face = bounds("series-ANGLES_SERIES")
            val art = bounds("art-series-ANGLES_SERIES")
            assertEquals(single.top.value, face.top.value, 1f)
            assertEquals(single.bottom.value, face.bottom.value, 1f)
            assertEquals((single.right - single.left).value, (face.right - face.left).value, 1f)
            assertEquals(singleArt.top.value, art.top.value, 1f)
            assertEquals(singleArt.bottom.value, art.bottom.value, 1f)
            assertEquals(titleTop(Game.TRIANGLES.title).value, titleTop(GameSeries.ANGLES_SERIES.title).value, 1f)

            val badge = ui.onNodeWithTag("series-badge-ANGLES_SERIES")
                .assertTextEquals(if (progress) "סדרה · 1/2" else "סדרה · 2 משחקים")
                .getUnclippedBoundsInRoot()
            assertTrue(back.top < middle.top && middle.top < face.top)
            assertTrue(back.left < badge.left && badge.right < back.right)
            assertEquals((face.left + face.right).value / 2, (badge.left + badge.right).value / 2, 1f)
            assertTrue(badge.top < face.top && badge.bottom > face.top && badge.bottom < art.top)
        }
    }

    private fun checkHeader(width: Dp) {
        val topic = Subcategory.VISUAL_PERCEPTION
        val filter = GameFilter(selected = true, subcategories = setOf(topic))
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(Modifier.width(width)) { Home(filter, {}, {}) }
            }
        }
        val heading = ui.inLibrary(hasText(topic.label))
        val layouts = mutableListOf<TextLayoutResult>()
        heading.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val title = layouts.single()
        assertEquals(1, title.lineCount)
        assertFalse(title.isLineEllipsized(0))
        assertEquals(topic.label.length, title.getLineEnd(0, visibleEnd = true))
        // RTL line coordinates are relative to the available width, even for a wrap-content title.
        assertTrue(title.getLineRight(0) - title.getLineLeft(0) <= title.size.width + 1f)

        val pages = groupRowItems(Game.entries.filter { topic in it.subcategories }).dropLast(1) // two cards per page
        val bottom = heading.getUnclippedBoundsInRoot().bottom
        val buttonRows = pages.map { item ->
            val button = ui.onNodeWithContentDescription("הצגת ${item.label}").assertHasClickAction()
            val bounds = button.getUnclippedBoundsInRoot()
            assertTrue(bounds.top >= bottom && bounds.right - bounds.left >= 39.dp)
            bounds.top
        }.groupingBy { it }.eachCount().values
        assertTrue(buttonRows.max() - buttonRows.min() <= 1)
        ui.onNodeWithContentDescription("הצגת ${pages.last().label}")
            .performScrollTo().performClick().assertIsSelected()
    }
}
