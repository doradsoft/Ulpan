package com.doradsoft.ulpan

import com.doradsoft.ulpan.hanukkiah.Blessing
import com.doradsoft.ulpan.hanukkiah.DoorRound
import com.doradsoft.ulpan.hanukkiah.Flame
import com.doradsoft.ulpan.hanukkiah.ForgeRound
import com.doradsoft.ulpan.hanukkiah.Level
import com.doradsoft.ulpan.hanukkiah.LightRound
import com.doradsoft.ulpan.hanukkiah.Meeting
import com.doradsoft.ulpan.hanukkiah.MeetingRound
import com.doradsoft.ulpan.hanukkiah.OilRound
import com.doradsoft.ulpan.hanukkiah.Spot
import com.doradsoft.ulpan.hanukkiah.hanukkiahRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HanukkiahTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Game.HANUKKIAH.levels) for (seed in 0..200) for (round in hanukkiahRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is LightRound -> {
                    assertEquals(false, round.take())
                    repeat(round.night) { assertNull(round.place(it)) }
                    assertEquals(false, round.place(round.night))
                    assertNull(round.take())
                    while (round.blessing) assertNull(round.say(Blessing.entries[round.said]))
                    for (i in round.night - 1 downTo 0) last = round.light(i)
                }
                is ForgeRound -> {
                    assertNull(round.rest())
                    for (slot in 0..8) round.move(slot, if (slot == 4) 3 else 2)
                    last = round.rest()
                }
                is DoorRound -> last = round.put(round.goal)
                is MeetingRound -> for (thing in round.meeting.order) last = round.act(thing)
                is OilRound -> for (cup in 0 until round.cups) while (round.levels[cup] < round.need && last == null) last = round.pour(cup, 0.05f)
            }
            assertEquals("$level $seed $round", true, last)
        }
    }

    /** They are put in from the right and lit from the left (או״ח תרע״ו ה׳), and only by the shamash. */
    @Test fun theOrderIsKept() {
        val round = LightRound(3, ordered = true, bless = false)
        assertEquals(false, round.place(7))
        repeat(3) { round.place(it) }
        assertEquals(false, round.light(2))
        round.take()
        assertEquals(false, round.light(0))
        assertNull(round.light(2))
        assertNull(round.light(1))
        assertEquals(true, round.light(0))
    }

    @Test fun babiesPutACandleAnywhere() {
        val round = LightRound(2, ordered = false, bless = false)
        round.place(7)
        round.place(5)
        assertEquals(2, round.placed)
        round.take()
        assertNull(round.light(0))
        assertEquals(true, round.light(0))
    }

    @Test fun sheheheyanuIsForTheFirstNightOnly() {
        for (night in listOf(1, 2, 8)) {
            val round = LightRound(night, ordered = true, bless = true)
            repeat(night) { round.place(it) }
            round.take()
            assertNull(round.light(night - 1))
            assertEquals(false, round.say(Blessing.MIRACLES))
            assertNull(round.say(Blessing.LIGHT))
            assertEquals(false, round.say(Blessing.TIME))
            assertNull(round.say(Blessing.MIRACLES))
            assertEquals(night == 1, round.blessing)
        }
    }

    @Test fun theShamashMustStandOut() {
        val round = ForgeRound(List(9) { 2 })
        assertNull(round.rest())
        round.move(4, 1)
        assertNull(round.rest())
        round.move(4, 3)
        assertEquals(true, round.rest())
        round.move(0, 1)
        assertNull(round.rest())
    }

    @Test fun onlyOnePlaceAtTheDoorIsRight() {
        for (right in listOf(false, true)) for (level in Level.entries) assertEquals(!right && level == Level.LOW, DoorRound().put(Spot(right, level)))
    }

    @Test fun hanukkahComesBeforeTheCandlesOfShabbat() {
        assertEquals(false, MeetingRound(Meeting.FRIDAY, false).act(Flame.SHABBAT))
        assertEquals(false, MeetingRound(Meeting.SYNAGOGUE, false).act(Flame.HAVDALAH))
        assertEquals(false, MeetingRound(Meeting.HOME, false).act(Flame.HANUKKIAH))
    }

    @Test fun aCupThatGetsTooMuchLeavesNothingForTheOthers() {
        val round = OilRound(eve = true, cups = 3)
        assertEquals(1.5f, round.need)
        assertNull(round.pour(0, 2.2f))
        assertEquals(false, round.pour(1, 2.2f))
        assertTrue(round.levels.all { it == 0f })
    }
}
