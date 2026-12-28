package com.doradsoft.ulpan

import com.doradsoft.ulpan.prayer.AmidahDay
import com.doradsoft.ulpan.prayer.AmidahRound
import com.doradsoft.ulpan.prayer.OrderRound
import com.doradsoft.ulpan.prayer.PackRound
import com.doradsoft.ulpan.prayer.SkyRound
import com.doradsoft.ulpan.prayer.Slip
import com.doradsoft.ulpan.prayer.amidah
import com.doradsoft.ulpan.prayer.prayerRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerTest {
    @Test fun turnAndHintKeepTheChosenSlipAndPriorBlessings() {
        val prayer = AmidahRound(null, listOf(Slip.RAIN, Slip.LEADER, Slip.COME))
        assertEquals(0, prayer.currentPage)
        assertEquals(null, prayer.put(Slip.RAIN, 2))
        prayer.pick(Slip.COME)
        prayer.showHintPage()
        prayer.setPage(2)
        assertEquals(1, prayer.currentPage)
        assertEquals(Slip.COME, prayer.picked)
        assertEquals(1, prayer.progressValue)
        assertEquals(null, prayer.put(Slip.COME, 17))
        prayer.showHintPage()
        prayer.setPage(-1)
        assertEquals(0, prayer.currentPage)
        assertEquals(true, prayer.put(Slip.LEADER, 8))
        assertEquals(3, prayer.progressValue)
    }

    @Test fun everyRoundCanBeFinished() {
        for (level in Game.PRAYER_ORDER.levels) for (seed in 0..200) for (round in prayerRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is SkyRound -> for (deed in round.deeds) {
                    assertEquals(false, round.choose(round.times.first { it != deed.time }))
                    round.move(deed.time.at + 0.05f)
                    last = round.rest()
                }
                is OrderRound -> {
                    assertEquals(false, round.put(1, 0))
                    for (step in round.steps.indices) last = round.put(step, step)
                }
                is PackRound -> {
                    for (extra in round.cards - round.day.extras) assertEquals(false, round.pack(extra))
                    for (extra in round.day.extras) last = round.pack(extra)
                }
                is AmidahRound -> {
                    for (slip in round.slips - round.needed.toSet()) assertEquals(false, round.put(slip, slip.blessings.first()))
                    for (slip in round.needed) last = round.put(slip, slip.blessings.first())
                }
                else -> error(round)
            }
            assertEquals(true, last)
        }
    }

    @Test fun additionsBelongToTheirBlessings() {
        assertEquals(19, amidah.size)
        fun name(slip: Slip) = slip.blessings.map { amidah[it - 1].text }
        assertEquals(listOf("גבורות"), name(Slip.RAIN))
        assertEquals(listOf("ברכת השנים"), name(Slip.DEW))
        assertEquals(listOf("דעת"), name(Slip.SHABBAT_ENDS))
        assertEquals(listOf("שומע תפילה"), name(Slip.FAST))
        assertEquals(listOf("גאולה", "רפואה"), name(Slip.LEADER))
        for (day in listOf(AmidahDay.SUKKOT, AmidahDay.ELUL)) assertTrue(Slip.RAIN !in day.slips && Slip.DEW !in day.slips)
    }
}
