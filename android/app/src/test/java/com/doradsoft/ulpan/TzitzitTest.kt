package com.doradsoft.ulpan

import com.doradsoft.ulpan.tzitzit.Corner
import com.doradsoft.ulpan.tzitzit.DawnRound
import com.doradsoft.ulpan.tzitzit.Garment
import com.doradsoft.ulpan.tzitzit.HangRound
import com.doradsoft.ulpan.tzitzit.InspectRound
import com.doradsoft.ulpan.tzitzit.Part
import com.doradsoft.ulpan.tzitzit.State
import com.doradsoft.ulpan.tzitzit.SumRound
import com.doradsoft.ulpan.tzitzit.Tekhelet
import com.doradsoft.ulpan.tzitzit.TekheletRound
import com.doradsoft.ulpan.tzitzit.ThirdRound
import com.doradsoft.ulpan.tzitzit.ThreadRound
import com.doradsoft.ulpan.tzitzit.TieRound
import com.doradsoft.ulpan.tzitzit.Winding
import com.doradsoft.ulpan.tzitzit.Wrap
import com.doradsoft.ulpan.tzitzit.tzitzitRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TzitzitTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Game.TZITZIT.levels) for (seed in 0..200) for (round in tzitzitRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is HangRound -> for (garment in round.garments.sortedBy { it.needs }) for (i in 0..3) {
                    last = round.hang(Corner(garment, i))
                    if (!garment.needs) assertEquals(false, last)
                }
                is ThreadRound -> {
                    repeat(4) { assertNull(round.put()) }
                    last = round.tie()
                }
                is TieRound -> while (last == null) {
                    val need = round.winding.turns[round.group]
                    if (need > 1) {
                        round.wind()
                        assertEquals(false, round.tie())
                    }
                    while (round.turns < need) assertNull(round.wind())
                    last = round.tie()
                }
                is TekheletRound -> {
                    round.choose(Tekhelet.entries[seed % 4])
                    while (last == null) {
                        assertEquals(false, round.wind(!round.next!!))
                        last = round.wind(round.next!!)
                    }
                }
                is SumRound -> for (part in Part.entries.filter { it.counts }) last = round.add(part)
                is DawnRound -> {
                    assertEquals(false, round.bless())
                    round.rise(0.6f)
                    assertNull(round.bless())
                    for (wrap in Wrap.entries) last = round.give(wrap, wrap)
                }
                is InspectRound -> for ((i, state) in round.corners.withIndex()) if (!state.fit) last = round.pick(i)
                is ThirdRound -> {
                    assertFalse(round.rest())
                    round.pull(1 / 3f - round.part)
                    last = round.rest()
                }
            }
            assertEquals("$level $seed $round", true, last)
        }
    }

    @Test fun theNumbersOfTheCustoms() {
        assertEquals(39, Winding.ASHKENAZ.turns.sum())
        assertEquals(26, Winding.SEPHARAD.turns.sum())
        assertEquals(613, Part.entries.filter { it.counts }.sumOf { it.number })
    }

    @Test fun theWaysOfTekhelet() {
        fun way(it: Tekhelet) = it.groups.joinToString("|") { group -> group.joinToString("") { blue -> if (blue) "ת" else "ל" } }
        assertEquals("לתת|תתת|תתת|תתת|תתת|תתת|תתל", way(Tekhelet.RAMBAM))
        assertEquals("לתלתלתל|לתלתלתל|לתלתלתל|לתלתלתל", way(Tekhelet.RAAVAD))
        assertEquals("לללתתת|לללתתת|לללתתת|ללל", way(Tekhelet.TOSAFOT))
        assertEquals("לללתתתלללתתת|לללתתתלללתתת|לללתתתלללתתת|ללל", way(Tekhelet.GRA))
        assertEquals(listOf(1, 2, 4, 2), Tekhelet.entries.map { it.ends })
    }

    @Test fun oneTurnTooManyOpensTheGroupAgain() {
        val round = TieRound(Winding.ASHKENAZ, 0, 1)
        repeat(7) { round.wind() }
        assertEquals(false, round.wind())
        assertEquals(0, round.turns)
        repeat(7) { round.wind() }
        assertEquals(true, round.tie())
    }

    @Test fun moreThanFourStringsAreTooMany() {
        val round = ThreadRound()
        repeat(4) { round.put() }
        assertEquals(false, round.put())
        assertEquals(4, round.strings)
    }

    /** A short end is still fit, and only the four corners decide which garment needs ציצית. */
    @Test fun whatIsFitAndWhatNeeds() {
        assertEquals(listOf(State.WHOLE, State.SHORT), State.entries.filter { it.fit })
        assertEquals(listOf(Garment.KATAN, Garment.GADOL), Garment.entries.filter { it.needs })
        for (seed in 0..50) assertTrue(State.SHORT in InspectRound.deal(Random(seed)).corners)
    }
}
