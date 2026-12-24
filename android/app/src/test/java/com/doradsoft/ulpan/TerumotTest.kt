package com.doradsoft.ulpan

import com.doradsoft.ulpan.terumot.Basket
import com.doradsoft.ulpan.terumot.CountRound
import com.doradsoft.ulpan.terumot.Deed
import com.doradsoft.ulpan.terumot.Duty
import com.doradsoft.ulpan.terumot.FieldRound
import com.doradsoft.ulpan.terumot.GiveRound
import com.doradsoft.ulpan.terumot.KitchenRound
import com.doradsoft.ulpan.terumot.WheelRound
import com.doradsoft.ulpan.terumot.Year
import com.doradsoft.ulpan.terumot.eyes
import com.doradsoft.ulpan.terumot.terumotRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TerumotTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Game.TERUMOT.levels) for (seed in 0..200) for (round in terumotRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is GiveRound -> {
                    if (round.ordered) assertEquals(false, round.give(round.gifts[1], round.gifts[1].taker))
                    for (gift in round.gifts) {
                        assertEquals(false, round.give(gift, round.takers.first { it != gift.taker }))
                        last = round.give(gift, gift.taker)
                    }
                }
                is WheelRound -> for (year in Year.entries) {
                    assertEquals(false, round.paint(year, round.cards.first { it != year.kind }))
                    last = round.paint(year, year.kind)
                }
                is CountRound -> for (share in round.shares) {
                    round.mark(0)
                    if (share.need > 1) assertNull(round.rest())
                    for (i in 0..share.need) round.mark(i)
                    assertEquals(false, round.rest())
                    for (i in 0 until share.need) round.mark(i)
                    last = round.rest()
                }
                is KitchenRound -> {
                    assertEquals(false, round.act(round.basket.extra))
                    for (deed in round.basket.deeds) last = round.act(deed)
                }
                is FieldRound -> for (one in round.produce) {
                    assertEquals(false, round.put(one, Duty.entries.first { it != one.duty }))
                    last = round.put(one, one.duty)
                }
                else -> error(round)
            }
            assertEquals(true, last)
        }
    }

    @Test fun measuresAndOrderAreExact() {
        assertEquals(listOf(40, 50, 60), eyes.map { it.total / it.need })
        assertEquals(listOf("א׳", "ב׳", "ד׳", "ה׳"), Year.entries.filter { it.kind == Year.ONE.kind }.map { it.letter })
        val before = listOf(Deed.CUT, Deed.BLESS)
        assertFalse(Basket.SURE_SECOND.fits(Deed.WRAP, before))
        assertTrue(Basket.SURE_SECOND.fits(Deed.WRAP, before + Deed.SAY))
        assertFalse(Basket.SURE_SECOND.fits(Deed.SAY, listOf(Deed.CUT)))
    }
}
