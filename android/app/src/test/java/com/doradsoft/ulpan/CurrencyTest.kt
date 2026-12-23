package com.doradsoft.ulpan

import com.doradsoft.ulpan.currency.Currency
import com.doradsoft.ulpan.currency.ExchangeRound
import com.doradsoft.ulpan.currency.PostcardRound
import com.doradsoft.ulpan.currency.RateRound
import com.doradsoft.ulpan.currency.ShopsRound
import com.doradsoft.ulpan.currency.currencyRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Game.CURRENCY.levels) for (seed in 0..200) for (round in currencyRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is PostcardRound -> {
                    assertEquals(false, round.put(round.notes[0], round.notes[1]))
                    for (note in round.notes) last = round.put(note, note)
                }
                is ExchangeRound -> {
                    while (round.next != null) last = round.put(round.next!!)
                    assertEquals(round.target, round.sum)
                }
                is ShopsRound -> {
                    val prices = round.order.map(round::shekels)
                    assertEquals(prices.toSet().sorted(), prices)
                    assertEquals(false, round.choose(round.order[2]))
                    for (shop in round.order) last = round.choose(shop)
                }
                is RateRound -> {
                    assertNotEquals(round.start, round.target)
                    round.move(round.target)
                    last = round.settle()
                }
                else -> error(round)
            }
            assertEquals(true, last)
        }
    }

    @Test fun theWrongColumnIsNotAMissOnTheWay() {
        val round = currencyRounds(Difficulty.TEEN, Random(1)).filterIsInstance<ExchangeRound>().first { it.trap != null }
        var left = round.trap!!
        while (left > 0) {
            val value = round.drawer.filter { it <= left }.max()
            if (value == left) assertFalse(round.trapped)
            if (round.sum + value != round.target) assertNull(round.put(value))
            left -= value
        }
        assertTrue(round.trapped)
        assertFalse(round.reject())
        assertTrue(round.missReading!!.text in setOf("הדלפק מוכר לו", "הדלפק קונה ממנו"))
    }

    @Test fun everyCurrencyHasItsOwnSignAndCode() {
        assertEquals(6, Currency.entries.map { it.symbol }.toSet().size)
        assertEquals(6, Currency.entries.map { it.code }.toSet().size)
    }
}
