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
                    if (round.night < 8) assertEquals(false, round.place(round.night))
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

    /** They are put in on one side in any order, and are lit from the new one on (או״ח תרע״ו ה׳, and the ט״ז there from the other side). */
    @Test fun bothCustomsAreKept() {
        for ((cups, lights) in listOf(listOf(1, 0, 2) to listOf(2, 1, 0), listOf(6, 7, 5) to listOf(5, 6, 7))) {
            val round = LightRound(3, ordered = true, bless = false)
            assertEquals(false, round.place(3))
            assertNull(round.place(cups[0]))
            // The other side does not go with the side that was chosen.
            assertEquals(false, round.place(7 - cups[0]))
            cups.drop(1).forEach { assertNull(round.place(it)) }
            assertEquals(false, round.light(lights[0]))
            round.take()
            assertEquals(false, round.light(lights[2]))
            assertNull(round.light(lights[0]))
            assertNull(round.light(lights[1]))
            assertEquals(true, round.light(lights[2]))
        }
    }

    @Test fun theEighthNightIsLitFromEitherSide() {
        for (lights in listOf((0..7).toList(), (7 downTo 0).toList())) {
            val round = LightRound(8, ordered = true, bless = false)
            for (cup in listOf(3, 0, 7, 1, 6, 2, 5, 4)) assertNull(round.place(cup))
            round.take()
            assertNull(round.light(lights[0]))
            assertEquals(false, round.light(lights[7]))
            for (cup in lights.drop(1).dropLast(1)) assertNull(round.light(cup))
            assertEquals(true, round.light(lights[7]))
        }
    }

    @Test fun babiesPutACandleAnywhere() {
        val round = LightRound(2, ordered = false, bless = false)
        round.place(7)
        round.place(5)
        assertEquals(2, round.placed)
        round.take()
        assertNull(round.light(0))
        assertEquals(true, round.light(1))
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
