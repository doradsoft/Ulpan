package com.doradsoft.ulpan

import com.doradsoft.ulpan.length.BridgeRound
import com.doradsoft.ulpan.length.LengthRound
import com.doradsoft.ulpan.length.LengthTask
import com.doradsoft.ulpan.length.Measured
import com.doradsoft.ulpan.length.RULER
import com.doradsoft.ulpan.length.SizeRound
import com.doradsoft.ulpan.length.Sized
import com.doradsoft.ulpan.length.Tool
import com.doradsoft.ulpan.length.lengthReading
import com.doradsoft.ulpan.length.lengthRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LengthTest {
    @Test fun everyRibbonFitsTheRulersAndTheScissors() {
        for (level in Difficulty.entries.drop(1)) for (seed in 0..300) {
            for (round in lengthRounds(level, Random(seed)).filterIsInstance<LengthRound>()) {
                round.autoReadings + round.readings + round.completionReading
                assertEquals(0, round.target % round.step)
                for (thing in round.things) assertTrue(round.shift + thing.length <= RULER)
                round.moveCut(round.target + 3 * round.step)
                assertNull(round.settle())
                if (round.order == null) assertEquals("ארוך מדי", round.told?.text) else assertEquals(lengthReading(round.cut, small = round.step == 1), round.told)
                round.moveCut(round.target)
                assertNull(round.wrong)
                assertEquals(true, round.settle())
            }
        }
    }

    @Test fun aWrongLabelMakesAThingGiantOrTiny() {
        for (seed in 0..50) {
            val round = lengthRounds(Difficulty.TEEN, Random(seed)).filterIsInstance<SizeRound>().single()
            assertEquals(false, round.put(Sized.BUS, Sized.ANT))
            assertEquals("ענק!", round.missReading?.text)
            assertEquals(false, round.put(Sized.ANT, Sized.BUS))
            assertEquals("זעיר!", round.missReading?.text)
            assertEquals(listOf(null, null, null, true), round.things.map { round.put(it, it) })
        }
    }

    @Test fun onePlankCrossesTheStream() {
        for (seed in 0..50) for (round in lengthRounds(Difficulty.BABY, Random(seed)).map { it as BridgeRound }) {
            assertEquals(1, round.planks.count { it > 1 })
            for (plank in round.planks.indices) assertEquals(round.planks[plank] > 1, round.lay(plank))
        }
    }

    @Test fun rulerSnapsToTheThingAndOrdersAreExact() {
        val match = LengthRound(LengthTask.MATCH, listOf(Measured(Tool.KEY, 63)), 63, 1, shift = 20)
        match.moveRuler(10)
        assertEquals(10, match.rulerAt)
        match.moveRuler(18)
        assertEquals(20, match.rulerAt)
        match.moveCut(64)
        assertEquals(true, match.settle())
        val order = LengthRound(LengthTask.ORDER, emptyList(), 63, 1)
        order.moveCut(64)
        assertNull(order.settle())
        assertEquals("63\u00a0מ״מ", order.order?.text)
    }

    @Test fun lengthsAreSpokenInMasculineUnits() {
        assertEquals("ʃnˈej,santimˈetʁim", lengthReading(20).ipa)
        assertEquals("ʔaʁbaʔˈa,santimˈetʁim,vaχˈetsi", lengthReading(45).ipa)
        assertEquals("ʃivʔˈa,santimˈetʁim,veʃloʃˈa,milimˈetʁim", lengthReading(73).ipa)
        assertEquals("ʃivʔˈa,santimˈetʁim,vemilimˈeteʁ,ʔeχˈad", lengthReading(71).ipa)
        assertEquals("ʃivʔˈim,veʃloʃˈa,milimˈetʁim", lengthReading(73, small = true).ipa)
    }
}
