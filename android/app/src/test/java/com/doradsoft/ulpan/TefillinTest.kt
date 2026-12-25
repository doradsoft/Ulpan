package com.doradsoft.ulpan

import com.doradsoft.ulpan.tefillin.Day
import com.doradsoft.ulpan.tefillin.DaysRound
import com.doradsoft.ulpan.tefillin.DressRound
import com.doradsoft.ulpan.tefillin.HeadRound
import com.doradsoft.ulpan.tefillin.Match
import com.doradsoft.ulpan.tefillin.MatchRound
import com.doradsoft.ulpan.tefillin.Piece
import com.doradsoft.ulpan.tefillin.Spot
import com.doradsoft.ulpan.tefillin.UndressRound
import com.doradsoft.ulpan.tefillin.TURNS
import com.doradsoft.ulpan.tefillin.tefillinRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TefillinTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Game.TEFILLIN.levels) for (seed in 0..200) for (round in tefillinRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is DressRound -> for (piece in round.pieces) {
                    assertNull(round.put(piece, when (piece) { Piece.TALLIT -> Spot.CHEST; Piece.YAD -> Spot.WEAK_ARM; Piece.ROSH -> Spot.HAIR }))
                    while (last == null && (round.winding || round.handing)) last = round.wind(null)
                }
                is UndressRound -> for (piece in round.pieces.reversed()) last = round.take(piece)
                is HeadRound -> for (knot in listOf(true, false)) {
                    assertEquals(false, round.rest(knot))
                    round.slide(knot, if (knot) 0.4f else 0.5f)
                    last = round.rest(knot)
                }
                is MatchRound -> for (slot in 0 until round.match.slots) last = round.put(round.match.right.indices.first { slot in round.match.right[it] && it !in round.placed.values }, slot)
                is DaysRound -> for (day in round.days) if (day.worn) last = round.stamp(day)
            }
            assertEquals("$level $seed $round", true, last)
        }
    }

    @Test fun theArmComesFirstAndGoesOnTheWeakArm() {
        val round = DressRound(lefty = false, tallit = false)
        assertEquals(false, round.put(Piece.ROSH, Spot.HAIR))
        for (spot in Spot.entries) if (spot != Spot.WEAK_ARM) assertEquals(false, round.put(Piece.YAD, spot))
        assertFalse(round.disturbed)
        assertNull(round.put(Piece.YAD, Spot.WEAK_ARM))
        // The seven turns come before the head.
        assertFalse(round.disturbed)
        assertNull(round.put(Piece.ROSH, Spot.HAIR))
        assertEquals(listOf(Piece.YAD), round.worn)
        repeat(TURNS) { assertNull(round.wind((it + 0.5f) / TURNS)) }
        assertTrue(round.disturbed)
        assertFalse(round.talk())
        assertEquals(false, round.put(Piece.ROSH, Spot.BROW))
        assertNull(round.put(Piece.ROSH, Spot.HAIR))
        // Every turn of the hand is good.
        assertNull(round.wind(-3f))
        assertNull(round.wind(5f))
        assertEquals(true, round.wind(null))
    }

    @Test fun theHeadComesOffFirst() {
        val round = UndressRound(lefty = false, tallit = true)
        assertEquals(false, round.take(Piece.YAD))
        assertNull(round.take(Piece.ROSH))
        assertEquals(false, round.take(Piece.TALLIT))
    }

    @Test fun rashiAndRabbenuTamDifferOnlyInTheTwoLast() {
        assertEquals(listOf(0, 1), (0..3).filter { Match.RASHI.right[it] == Match.TAM.right[it] })
        for (match in Match.entries) assertEquals(match.cards.size, match.right.size)
    }

    @Test fun aFarTurnHasToWait() {
        val round = DressRound(lefty = false, tallit = false)
        round.put(Piece.YAD, Spot.WEAK_ARM)
        assertEquals(false, round.wind(0.9f))
        assertNull(round.wind(0.1f))
        assertEquals(1, round.turns)
    }

    @Test fun shabbatAndHolidaysAreASign() {
        val round = DaysRound(listOf(Day.SHABBAT, Day.PURIM))
        assertEquals(false, round.stamp(Day.SHABBAT))
        assertEquals(true, round.stamp(Day.PURIM))
    }
}
