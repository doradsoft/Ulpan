package com.doradsoft.ulpan

import com.doradsoft.ulpan.shopping.Deal
import com.doradsoft.ulpan.shopping.DealKind
import com.doradsoft.ulpan.shopping.Food
import com.doradsoft.ulpan.shopping.MealRound
import com.doradsoft.ulpan.shopping.Mistake
import com.doradsoft.ulpan.shopping.Product
import com.doradsoft.ulpan.shopping.ReceiptRound
import com.doradsoft.ulpan.shopping.ShopRound
import com.doradsoft.ulpan.shopping.shoppingRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShoppingTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Game.SMART_SHOPPING.levels) for (seed in 0..200) for (round in shoppingRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is ShopRound -> {
                    for (pack in round.packs) assertEquals(0, pack.unitPrice % 10)
                    while (round.nextPack != null) last = round.add(round.nextPack!!)
                    assertEquals(round.budget, round.total)
                }
                is MealRound -> while (round.step != null) last = round.put(round.step!!.first, round.step!!.second)
                is ReceiptRound -> {
                    val bought = round.goods.sumOf { (pack, count) -> pack.cost(count) }
                    assertNotEquals(bought, round.total)
                    for (charge in round.charges) if (charge.mistake != null) last = round.mark(charge)
                    assertEquals(bought, round.total)
                }
                else -> error("$round")
            }
            assertEquals(true, last)
        }
    }

    @Test fun dealsAreCountedLikeAtTheTill() {
        fun cost(kind: DealKind, value: Int = 0) = listOf(1, 2, 3).map { Deal(kind, value).cost(1200, it) }
        assertEquals(listOf(1200, 1200, 2400), cost(DealKind.ONE_FREE))
        assertEquals(listOf(1200, 1800, 3000), cost(DealKind.HALF))
        assertEquals(listOf(1200, 2000, 3200), cost(DealKind.PAIR, 2000))
        assertEquals(listOf(900, 1800, 2700), cost(DealKind.PERCENT, 25))
        assertEquals(listOf(1000, 2000, 3000), cost(DealKind.OFF, 200))
    }

    @Test fun whatSpoilsFirstIsEatenFirst() {
        val milk = Food(Product.MILK, 0)
        val bread = Food(Product.BREAD, 1)
        val round = MealRound(listOf(bread, milk), 2)
        assertEquals(false, round.put(bread, 0))
        assertEquals("משהו אחר יתקלקל קודם", round.missReading?.text)
        assertEquals(false, round.put(milk, 1))
        assertEquals("זה כבר יתקלקל", round.missReading?.text)
        assertNull(round.put(milk, 0))
        assertEquals(true, round.put(bread, 1))
    }

    @Test fun eitherOfTwoEqualLinesIsTheDoubleCharge() {
        val round = (0..50).map { ReceiptRound.deal(4, 1, Random(it)) }.first { check -> check.charges.any { it.mistake == Mistake.TWICE } }
        val twice = round.charges.first { it.mistake == Mistake.TWICE }
        val twin = round.charges.first { it !== twice && it.product == twice.product }
        assertEquals(false, round.mark(round.charges.first { it.product != twice.product }))
        assertEquals(true, round.mark(twin))
        assertTrue(twice in round.found)
    }
}
