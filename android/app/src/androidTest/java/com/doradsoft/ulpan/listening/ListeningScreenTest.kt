package com.doradsoft.ulpan.listening

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.science.illustration
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

class ListeningScreenTest {
    @get:Rule val ui = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val data by lazy { context.assets.open("listening.json").bufferedReader().use { ListeningData.parse(it.readText()) } }

    @Test
    fun everyLevelDealsItsOwnCalls() {
        for (thing in data.things + data.names) assertNotNull(thing.art, context.assets.illustration(thing.art))
        val verses = mutableSetOf<String?>()
        for (seed in 0..40) for (level in Difficulty.entries) {
            val sea = listeningRounds(data, Game.SEA_LAND, level, Random(seed))
            assertEquals(3, sea.size)
            for (round in sea) {
                assertFalse(round.haman)
                var before = LAND
                for (call in round.first.calls) {
                    if (call.art != null) assertEquals(call.target, data.things.first { it.art == call.art }.mark)
                    if (call.decoy) {
                        assertEquals("Only a stay", before, call.target)
                        assertTrue(call.spoken in data.lures.decoys[1 - before])
                    } else if (' ' in call.spoken.text) {
                        val not = call.spoken == data.lures.nots[call.target]
                        assertTrue(call.spoken.text, not || call.spoken in data.lures.starts[call.target])
                        val named = data.sides[if (not) 1 - call.target else call.target].text
                        assertEquals("Moves count from the side itself", named,
                            call.spoken.text.substring(call.spoken.syllables[call.key].first))
                    }
                    before = call.target
                }
            }
            val megillah = listeningRounds(data, Game.HAMAN, level, Random(seed))
            assertEquals(3, megillah.size)
            for (round in megillah) {
                assertTrue(round.haman)
                val calls = round.first.calls
                // המן is named wherever noise is expected, and nowhere else.
                for (call in calls) assertEquals(call.spoken.text, call.target == LAND, call.spoken.text.split(' ').any { it.trimStart('ו', 'ל', 'מ', 'ש', 'כ', 'ב') == "המן" })
                if (level != Difficulty.BABY) verses += round.first.source
            }
            // Only נוער meets a verse without him.
            assertEquals(if (level == Difficulty.TEEN) 1 else 0, megillah.count { round -> round.first.calls.none { it.target == LAND } })
        }
        assertEquals(data.verses.map { it.source }.toSet(), verses)
    }

    private fun show(game: Game, round: ListeningRound) {
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalGameOptions provides GameOptions(round.level, {}, false, {})) {
                FocusedWindow { Box(Modifier.background(Paper)) { ChallengeRounds(game, {}, round.level) { _, _ -> listOf(round) } } }
            }
        }
        ui.onNodeWithTag("listening-start").performScrollTo()
        capture(round, "start")
        ui.onNodeWithTag("listening-start").performClick()
    }

    private fun until(done: () -> Boolean) = ui.mainClock.advanceTimeUntil(30_000) { done() }

    private fun capture(round: ListeningRound, name: String) {
        if (InstrumentationRegistry.getArguments().getString("captureListening") != "true") return
        val image = ui.onRoot().captureToImage().asAndroidBitmap()
        context.openFileOutput("listening-${if (round.haman) "haman" else "sea"}-${round.level}-$name.png", Context.MODE_PRIVATE).use {
            check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }

    @Test
    fun jumpByTapsSwipesAndKeysAndStartOverAfterAMistake() {
        val round = ListeningRound(data.dealSea(Difficulty.LITTLE, 0, Random(3)), Difficulty.LITTLE, 0)
        val run = round.run
        show(Game.SEA_LAND, round)
        until { run.phase == CallPhase.REACT }
        // Whatever was called, being in the other place is a mistake.
        if (run.call.target == run.place) ui.onNodeWithTag("side-${1 - run.place}").performClick()
        until { run.phase == CallPhase.MISSED }
        ui.onNodeWithText("נסו שוב").assertExists()
        until { run.phase == CallPhase.LISTEN }
        assertEquals(0, run.index)
        var way = 0
        while (true) {
            until { run.phase == CallPhase.REACT || run.phase == CallPhase.DONE }
            if (run.phase == CallPhase.DONE) break
            val target = run.call.target
            val index = run.index
            if (run.place != target) when (way++ % 3) {
                0 -> ui.onNodeWithTag("side-$target").performClick()
                1 -> ui.onRoot().performKeyInput { pressKey(if (target == SEA) Key.One else Key.Two) }
                else -> ui.onNodeWithTag("listening-board").performTouchInput {
                    val far = width * 0.3f
                    swipe(center, center + Offset(if (target == SEA) -far else far, 0f), 120)
                }
            }
            if (index == 1) capture(round, "call")
            until { run.index != index || run.phase == CallPhase.DONE || run.phase == CallPhase.MISSED }
            assertNotEquals("Call $index", CallPhase.MISSED, run.phase)
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
        capture(round, "done")
    }

    @Test
    fun swingAtHamanAndLetTheReaderGoOn() {
        val verse = data.dealHaman(Difficulty.BIG, Random(5)).first { calls -> calls.calls.any { it.target == LAND } }
        val round = ListeningRound(verse, Difficulty.BIG, 0)
        val run = round.run
        show(Game.HAMAN, round)
        until { run.phase == CallPhase.LISTEN && round.now > 0 }
        ui.onNodeWithTag("gragger").performClick()
        until { run.phase == CallPhase.MISSED || run.phase == CallPhase.NOISE }
        if (run.phase == CallPhase.NOISE) assertEquals("Only at המן", LAND, run.call.target)
        until { run.phase == CallPhase.LISTEN && run.place == SEA }
        var swung = false
        while (run.phase != CallPhase.DONE) {
            until { run.phase == CallPhase.REACT && run.call.target == LAND || run.phase == CallPhase.DONE || run.phase == CallPhase.MISSED }
            assertNotEquals(CallPhase.MISSED, run.phase)
            if (run.phase == CallPhase.DONE) break
            if (swung) ui.onNodeWithTag("gragger").performClick()
            else ui.onNodeWithTag("listening-board").performTouchInput {
                down(center)
                repeat(6) { moveBy(Offset(if (it % 2 == 0) 200f else -200f, 0f), 100) }
                up()
            }
            swung = true
            until { run.phase != CallPhase.REACT }
            assertEquals(CallPhase.NOISE, run.phase)
            capture(round, "noise")
            until { run.phase == CallPhase.HUSH }
            capture(round, "hush")
            until { run.phase == CallPhase.LISTEN || run.phase == CallPhase.DONE }
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test
    fun toddlersSeeWhoIsNamed() {
        val round = ListeningRound(data.dealHaman(Difficulty.BABY, Random(2)).first(), Difficulty.BABY, 0)
        show(Game.HAMAN, round)
        until { round.run.phase == CallPhase.REACT && round.run.call.target == LAND }
        ui.onNodeWithTag("call", useUnmergedTree = true).assertTextEquals("המן")
        capture(round, "name")
        ui.mainClock.advanceTimeBy(20_000)
        assertEquals("The game waits", CallPhase.REACT, round.run.phase)
        ui.onNodeWithTag("gragger").performClick()
        until { round.run.phase == CallPhase.LISTEN }
        assertEquals(LAND, round.first.calls[round.run.index - 1].target)
    }
}
