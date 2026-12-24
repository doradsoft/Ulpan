package com.doradsoft.ulpan

import com.doradsoft.ulpan.money.BalanceRound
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
            for (round in moneyRounds(level, Random(seed)).filterIsInstance<MoneyRound>()) {
                assertTrue(round.target > 0)
                round.readings + round.autoReadings
                for (item in round.goods) assertTrue(item.id, File("src/main/assets/objects/${item.picture}.webp").exists())
                if (round.task == MoneyTask.MACHINE) {
                    assertEquals(true, round.put(round.target))
                    continue
                }
                // The hints lead to a correct tray that is not crowded.
                var done: Boolean? = null
                while (done == null) done = round.put(round.nextPiece!!)
                assertEquals(true, done)
                assertEquals(round.target, round.sum)
                assertTrue("$level ${round.task} ${round.tray}", round.tray.size <= 9)
            }
        }
    }

    @Test fun theHeavierHeapIsNotTheOneWithMorePieces() {
        val rounds = (0..200).map { BalanceRound.deal(Random(it)) }
        for (round in rounds) {
            assertTrue(round.sums[round.target] - round.sums[1 - round.target] in 100..1500)
            assertEquals(false, round.choose(1 - round.target))
            assertEquals(moneyReading(round.sums[1 - round.target]), round.missReading)
            assertEquals(true, round.choose(round.target))
        }
        // Counting the pieces does not help.
        val more = rounds.count { listOf(it.left, it.right)[it.target].size > 2 }
        assertTrue("$more", more in 50..150)
        assertEquals(5, moneyRounds(Difficulty.BIG, Random(1)).size)
    }

    @Test fun machineTakesOnlyItsOwnCoin() {
        val round = MoneyRound(MoneyTask.MACHINE, listOf(Goods("car", 500)), 0, listOf(500, 200))
        assertEquals(false, round.put(200))
        assertEquals(true, round.put(500))
    }

    @Test fun anyCorrectCombinationPaysAndPiecesReturnToTheTill() {
        val round = MoneyRound(MoneyTask.PAY, listOf(Goods("apple", 400)), 0, listOf(100, 200, 500))
        assertNull(round.put(200))
        assertNull(round.put(500))
        assertNull(round.takeBack(1))
        assertNull(round.put(100))
        assertEquals(true, round.put(100))
        // Taking the extra coin back also settles the deal.
        val over = MoneyRound(MoneyTask.PAY, listOf(Goods("apple", 500)), 0, listOf(200, 500))
        over.put(200)
        assertNull(over.put(500))
        assertEquals(true, over.takeBack(0))
    }

    @Test fun changeBreakingAndFewestFollowTheirOwnRules() {
        val change = MoneyRound(MoneyTask.CHANGE, listOf(Goods("book", 1250), Goods("bell", 520)), 2000, listOf(10, 200))
        assertEquals(230, change.target)
        val broken = MoneyRound(MoneyTask.BREAK, emptyList(), 500, listOf(100, 200, 500))
        assertEquals(listOf(100, 200), broken.drawer)
        val least = MoneyRound(MoneyTask.FEWEST, listOf(Goods("coat", 7300)), 0, listOf(100, 200, 1000, 2000, 5000))
        assertEquals(listOf(5000, 2000, 200, 100), fewest(7300))
        assertEquals(listOf(null, null, null, null, false), listOf(5000, 1000, 1000, 200, 100).map(least::put))
        assertEquals("אפשר בפחות", least.missReading?.text)
        repeat(2) { least.takeBack(1) }
        assertEquals(true, least.put(2000))
    }

    @Test fun onlyTheSumIsReadAfterTheQuestion() {
        val change = MoneyRound(MoneyTask.CHANGE, listOf(Goods("grapes", 1200), Goods("bell", 550)), 2000, listOf(50, 200))
        assertEquals(listOf("₪2.50"), change.autoReadings.map { it.text })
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

    @Test fun readingsStayEqualWhileARoundIsPlayed() {
        // The board reader starts again when its readings change, and that would cut a spoken word.
        for (level in Difficulty.entries) for (round in moneyRounds(level, Random(3))) assertEquals(round.readings, round.readings)
    }
}
