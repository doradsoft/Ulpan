package com.doradsoft.ulpan

import com.doradsoft.ulpan.money.Goods
import com.doradsoft.ulpan.money.MoneyRound
import com.doradsoft.ulpan.money.MoneyTask
import com.doradsoft.ulpan.money.fewest
import com.doradsoft.ulpan.money.moneyReading
import com.doradsoft.ulpan.money.moneyRounds
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyTest {
    @Test fun everyDealCanBePaidFromItsDrawer() {
        for (level in Difficulty.entries) for (seed in 0..300) {
            for (round in moneyRounds(level, Random(seed))) {
                assertTrue(round.target > 0)
                round.readings + round.autoReadings
                for (item in round.goods) assertTrue(item.id, File("src/main/assets/objects/${item.picture}.webp").exists())
                if (round.task == MoneyTask.MACHINE) {
                    assertEquals(true, round.put(round.target))
                    continue
                }
                // The hints lead to a correct tray that is not crowded.
                while (round.sum < round.target) round.put(round.nextPiece!!)
                assertTrue("$level ${round.task} ${round.tray}", round.tray.size <= 9)
                assertEquals(true, round.check())
            }
        }
    }

    @Test fun machineTakesOnlyItsOwnCoin() {
        val round = MoneyRound(MoneyTask.MACHINE, listOf(Goods("car", 500)), 0, listOf(500, 200))
        assertEquals(false, round.put(200))
        assertEquals(true, round.put(500))
    }

    @Test fun anyCorrectCombinationPaysAndPiecesReturnToTheTill() {
        val round = MoneyRound(MoneyTask.PAY, listOf(Goods("apple", 400)), 0, listOf(100, 200, 500))
        assertNull(round.check())
        round.put(500)
        assertEquals(false, round.check())
        assertTrue(round.revealed)
        round.takeBack(0)
        assertTrue(!round.revealed)
        round.put(200)
        repeat(2) { round.put(100) }
        assertEquals(true, round.check())
    }

    @Test fun changeBreakingAndFewestFollowTheirOwnRules() {
        val change = MoneyRound(MoneyTask.CHANGE, listOf(Goods("book", 1250), Goods("bell", 520)), 2000, listOf(10, 200))
        assertEquals(230, change.target)
        val broken = MoneyRound(MoneyTask.BREAK, emptyList(), 500, listOf(100, 200, 500))
        broken.put(500)
        assertEquals(false, broken.check())
        val least = MoneyRound(MoneyTask.FEWEST, listOf(Goods("coat", 7300)), 0, listOf(100, 200, 1000, 2000, 5000))
        assertEquals(listOf(5000, 2000, 200, 100), fewest(7300))
        for (piece in listOf(5000, 1000, 1000, 200, 100)) least.put(piece)
        assertEquals(false, least.check())
        repeat(2) { least.takeBack(1) }
        least.put(2000)
        assertEquals(true, least.check())
    }

    @Test fun pricesAreSpokenInMasculineShekels() {
        fun spoken(agorot: Int) = moneyReading(agorot).ipa
        assertEquals("ʃˈekel,ʔeχˈad", spoken(100))
        assertEquals("ʃnˈej,ʃkalˈim", spoken(200))
        assertEquals("ʃiʃˈa,ʃkalˈim,vaχˈetsi", spoken(650))
        assertEquals("ʃnˈejm,ʔasˈaʁ,ʃkalˈim", spoken(1200))
        assertEquals("ʃivʔˈim,veʃloʃˈa,ʃkalˈim", spoken(7300))
        assertEquals("meʔˈa,ʃloʃˈim,veʃiʃˈa,ʃkalˈim", spoken(13_600))
        assertEquals("ʃloʃˈa,ʃkalˈim,veʃivʔˈim,ʔaɡoʁˈot", spoken(370))
        assertEquals("ʔˈeseʁ,ʔaɡoʁˈot", spoken(10))
        assertEquals("₪3.70", moneyReading(370).text)
    }
}
