package com.doradsoft.ulpan

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.gates.Gate
import com.doradsoft.ulpan.gates.JerusalemGatesGame
import com.doradsoft.ulpan.matching.Endpoint
import com.doradsoft.ulpan.matching.MatchState
import com.doradsoft.ulpan.tour.Tour
import com.doradsoft.ulpan.tour.TourMap
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class GateViewTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun holdingANamePreviewsOnlyThatEndpointWhileThePhotoStaysAnonymous() {
        val game = JerusalemGatesGame()
        val board = MatchState(seed = 1, first = 0)
        val gate = game.first(board).first()
        val name = Endpoint(false, game.second(board).indexOf(gate))
        val heard = mutableListOf<Endpoint>()
        val updates = mutableListOf<MatchState>()
        ui.setContent {
            game.Board(board, Modifier.size(300.dp, 320.dp),
                preview = { heard += it }, update = { next, _ -> updates += next })
        }
        val read = SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick)
        val photo = ui.onNodeWithTag("photo-${gate.name}").assert(!read)
        val label = ui.onNodeWithTag("name-${gate.name}").assert(read)
        photo.performTouchInput { longClick() }
        label.performTouchInput { longClick() }
        ui.runOnIdle {
            assertEquals(listOf(name), heard)
            assertTrue(updates.isEmpty())
        }
        label.performSemanticsAction(SemanticsActions.OnLongClick)
        ui.runOnIdle {
            assertEquals(listOf(name, name), heard)
            assertTrue(updates.isEmpty())
        }
        label.performTouchInput { click() }
        ui.runOnIdle { assertEquals(setOf(0), updates.single().matched) }
    }

    @Test
    fun onlyMovementBeforeTheHoldStartsADrag() {
        val game = JerusalemGatesGame()
        val board = MatchState(seed = 1)
        val gate = game.first(board).first()
        val updates = mutableListOf<MatchState>()
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                game.Board(board, Modifier.size(300.dp, 320.dp), update = { next, _ -> updates += next })
            }
        }
        val start = ui.onNodeWithTag("name-${gate.name}").fetchSemanticsNode().boundsInRoot.center
        val end = ui.onNodeWithTag("photo-${gate.name}").fetchSemanticsNode().boundsInRoot.center
        ui.onRoot().performTouchInput {
            down(start)
            advanceEventTime(2_000)
            moveTo(end)
            up()
        }
        ui.runOnIdle { assertTrue(updates.isEmpty()) }
        ui.onRoot().performTouchInput {
            down(start)
            moveTo((start + end) / 2f)
            advanceEventTime(2_000)
            moveTo(end)
            up()
        }
        ui.runOnIdle { assertEquals(setOf(0), updates.single().matched) }
    }

    @Test
    fun matchingReadAlongStaysBelowThePhotoOnACompactBoard() {
        val game = JerusalemGatesGame()
        val board = MatchState(seed = 1, first = 0)
        val gate = game.first(board).first()
        val highlight = mutableStateOf<IntRange?>(null)
        ui.setContent {
            game.Board(board, Modifier.size(300.dp, 320.dp),
                highlight = { if (it == Endpoint(true, 0)) highlight.value else null },
                update = { _, _ -> })
        }
        val card = ui.onNodeWithTag("photo-${gate.name}")
        val initial = card.fetchSemanticsNode().boundsInRoot
        val picture = ui.onNodeWithTag("gate-picture-${gate.name}", useUnmergedTree = true)
        val name = ui.onNodeWithTag("gate-caption-${gate.name}", useUnmergedTree = true)
        val initialPicture = picture.fetchSemanticsNode().boundsInRoot
        for (syllable in gate.reading.syllables) {
            ui.runOnIdle { highlight.value = syllable }
            assertEquals(initial, card.fetchSemanticsNode().boundsInRoot)
            val bounds = picture.fetchSemanticsNode().boundsInRoot
            assertEquals(initialPicture, bounds)
            assertTrue(bounds.height > 0 && bounds.bottom <= name.fetchSemanticsNode().boundsInRoot.top)
        }
    }

    @Test
    fun mercyGateFacesLeftWhetherStartingClockwiseOrFinishingCounterclockwise() {
        val tours = (0..255).map { Tour(seed = it) }
        val start = tours.first { it.clockwise && it.gate == Gate.MERCY }
        val finish = tours.first { !it.clockwise && it.route.last() == Gate.MERCY }.jump(Gate.MERCY)
        val current = mutableStateOf(start)
        ui.setContent {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                TourMap(current.value, 1f, Modifier.size(300.dp, 130.dp).testTag("map"))
            }
        }
        val tip = redTip()
        // Average over the arrowhead so a 10° tilt and pixel rounding still read as left.
        val direction = tip.fold(Offset.Zero) { sum, pixel -> sum + pixel }
        assertTrue("The arrow should face left at Mercy Gate",
            tip.isNotEmpty() && direction.x < -3f * abs(direction.y))
        ui.runOnIdle { current.value = finish }
        assertEquals(tip, redTip())
    }

    // Sample only red pixels beyond the circular pin (radius 22 in the map's frame).
    private fun redTip(): Set<Offset> {
        val pixels = ui.onNodeWithTag("map").captureToImage().toPixelMap()
        val scale = minOf(pixels.width / 898f, pixels.height / 348f)
        val center = Offset(pixels.width / 2f, pixels.height / 2f) + Offset(826f - 483f, 353f - 381f) * scale
        val extent = (38 * scale).toInt() + 1
        return buildSet {
            for (y in center.y.toInt() - extent..center.y.toInt() + extent) {
                for (x in center.x.toInt() - extent..center.x.toInt() + extent) {
                    val delta = (Offset(x + .5f, y + .5f) - center) / scale
                    if (delta.getDistance() !in 25f..37f) continue
                    val color = pixels[x, y]
                    if (color.red > .7f && color.green < .28f && color.blue < .2f) add(delta)
                }
            }
        }
    }
}
