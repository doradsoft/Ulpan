package com.doradsoft.ulpan

import com.doradsoft.ulpan.kitchen.CupRound
import com.doradsoft.ulpan.kitchen.Liquid
import com.doradsoft.ulpan.kitchen.Powder
import com.doradsoft.ulpan.kitchen.SCALE
import com.doradsoft.ulpan.kitchen.ScaleRound
import com.doradsoft.ulpan.kitchen.SpoonRound
import com.doradsoft.ulpan.kitchen.grams
import com.doradsoft.ulpan.kitchen.kitchenRounds
import com.doradsoft.ulpan.kitchen.milliliters
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KitchenTest {
    @Test fun everyRecipeCanBeMeasured() {
        for (level in Difficulty.entries) for (seed in 0..200) {
            for (round in kitchenRounds(level, Random(seed))) {
                round.autoReadings + round.readings + listOfNotNull(round.completionReading)
                if (round is CupRound) {
                    assertTrue(round.target in 0..round.marks)
                    val mark = 1f / round.marks
                    var done: Boolean? = null
                    while (done == null) {
                        val way = if (round.level * round.marks > round.target) -1 else 1
                        round.pour(way * mark)
                        done = round.settle(pouring = way > 0)
                    }
                    assertEquals(true, done)
                } else if (round is ScaleRound) {
                    assertTrue(round.target > round.inside && round.bowl + round.target <= SCALE)
                    round.reset()
                    var done: Boolean? = null
                    while (done == null) done = round.add(if (round.target - round.inside >= 100) 100 else 50)
                    assertEquals(true, done)
                } else if (round is SpoonRound) {
                    repeat(round.target) {
                        assertTrue(!round.ready)
                        assertNull(round.add(1))
                    }
                    assertTrue(round.ready)
                    assertEquals(false, round.add(1))
                    assertEquals("יותר מדי", round.missReading.text)
                    assertNull(round.add(-1))
                    assertTrue(round.ready)
                }
            }
        }
    }

    @Test fun onlyTooMuchIsAMiss() {
        val cup = CupRound(grams(1), Liquid.MILK, 4, 2)
        cup.pour(0.3f)
        assertNull(cup.settle())
        assertEquals(0.25f, cup.level)
        cup.pour(0.7f)
        assertEquals(false, cup.settle())
        cup.pour(-0.25f)
        assertNull(cup.settle(pouring = false))
        cup.pour(-0.2f)
        assertEquals(true, cup.settle(pouring = false))
    }

    @Test fun bowlCountsUntilTheScaleIsSetToZero() {
        val scale = ScaleRound(Powder.RICE, 300, bowl = 200, recipe = emptyList())
        assertEquals(200, scale.shown)
        assertEquals(false, scale.add(100))
        assertEquals("גם הקערה שוקלת", scale.missReading.text)
        assertNull(scale.add(100))
        assertEquals(true, scale.add(100))
        val clean = ScaleRound(Powder.RICE, 300, bowl = 200, recipe = emptyList())
        clean.reset()
        assertEquals(0, clean.shown)
        assertEquals(listOf(null, null, null, false), listOf(100, 100, 50, 100).map(clean::add))
        assertEquals("יותר מדי", clean.missReading.text)
        assertEquals(true, clean.add(-50))
    }

    @Test fun amountsAreSpoken() {
        assertEquals("ʃlˈoʃ,meʔˈot,veχamiʃˈim,ɡʁˈam", grams(350).ipa)
        assertEquals("meʔˈa,milalˈiteʁ", milliliters(100).ipa)
        assertEquals("ʔˈelef,milalˈiteʁ", milliliters(1000).ipa)
    }
}
