package com.doradsoft.ulpan

import com.doradsoft.ulpan.kosher.Bite
import com.doradsoft.ulpan.kosher.GatherRound
import com.doradsoft.ulpan.kosher.RinseRound
import com.doradsoft.ulpan.kosher.Setting
import com.doradsoft.ulpan.kosher.SortRound
import com.doradsoft.ulpan.kosher.WaitRound
import com.doradsoft.ulpan.kosher.Ware
import com.doradsoft.ulpan.kosher.kosherRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KosherTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Game.KOSHER_KITCHEN.levels) for (seed in 0..200) for (round in kosherRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is SortRound -> for (ware in round.wares) {
                    assertEquals(false, round.put(ware, round.zones.first { it != ware.zone }))
                    last = round.put(ware, ware.zone)
                }
                is GatherRound -> {
                    assertTrue(round.needed.size >= 3 && round.needed.size < round.wares.size)
                    for (ware in round.wares - round.needed.toSet()) assertEquals(false, round.put(ware))
                    for (ware in round.needed) last = round.put(ware)
                }
                is WaitRound -> {
                    assertTrue(round.start % 60 == 0 || round.start % 60 == 30)
                    round.turn(round.custom.hours * 60 - 30)
                    if (round.waited != round.custom.hours * 60) assertFalse(round.check())
                    round.turn(round.custom.hours * 60 + 4)
                    last = round.check()
                }
                is RinseRound -> {
                    assertEquals(false, round.give(Bite.CHICKEN))
                    round.give(Bite.BREAD)
                    assertEquals(false, round.give(Bite.CHICKEN))
                    round.give(Bite.WATER)
                    last = round.give(Bite.CHICKEN)
                }
                else -> error(round)
            }
            assertEquals(true, last)
        }
    }

    @Test fun mealsNeverMixAndFishStaysAlone() {
        for (level in Game.KOSHER_KITCHEN.levels) for (seed in 0..200) for (round in kosherRounds(level, Random(seed))) if (round is GatherRound) assertFalse(Ware.FISH in round.wares)
        assertNull(Setting.BY_SHULCHAN_ARUCH.refusal(Ware.RICE))
        assertNotNull(Setting.BY_REMA.refusal(Ware.RICE))
        assertNotNull(Setting.DAIRY_MEAL.refusal(Ware.STEAK))
        assertNotNull(Setting.MEAT_MEAL.refusal(Ware.CHEESE))
    }
}
