package com.doradsoft.ulpan

import com.doradsoft.ulpan.mezuzah.FixRound
import com.doradsoft.ulpan.mezuzah.Height
import com.doradsoft.ulpan.mezuzah.Hinge
import com.doradsoft.ulpan.mezuzah.HingeRound
import com.doradsoft.ulpan.mezuzah.HouseRound
import com.doradsoft.ulpan.mezuzah.Passage
import com.doradsoft.ulpan.mezuzah.Place
import com.doradsoft.ulpan.mezuzah.Room
import com.doradsoft.ulpan.mezuzah.ScrollRound
import com.doradsoft.ulpan.mezuzah.Tilt
import com.doradsoft.ulpan.mezuzah.mezuzahRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MezuzahTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Game.MEZUZAH.levels) for (seed in 0..200) for (round in mezuzahRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is FixRound -> {
                    last = round.put(Place(!round.inside, Height.THIRD))
                    while (last == null) last = round.turn(-15)
                }
                is HouseRound -> for (room in round.rooms.sortedBy { it.needs }) {
                    last = round.fix(room)
                    if (!room.needs) assertEquals(false, last)
                }
                is ScrollRound -> {
                    assertNull(round.write(Passage.SHEMA))
                    assertNull(round.write(Passage.VEHAYA))
                    while (last == null) last = round.roll(0.25f)
                }
                is HingeRound -> for (door in round.doors) {
                    assertEquals(false, round.fix(!door.opensUp))
                    last = round.fix(door.opensUp)
                }
            }
            assertEquals("$level $seed $round", true, last)
        }
    }

    /** The right of whoever enters, seen from outside and from the room, at the beginning of the upper third and away from the lintel. */
    @Test fun onlyOnePlaceOnTheDoorIsRight() {
        for (inside in listOf(false, true)) for (right in listOf(false, true)) for (height in Height.entries) {
            val round = FixRound(inside, null, 0)
            assertEquals("$inside $right $height", right != inside && height == Height.THIRD, round.put(Place(right, height)))
        }
    }

    @Test fun bothCustomsOfTheAngleAreKept() {
        assertTrue(Tilt.ASHKENAZ.right(-30))
        assertFalse(Tilt.ASHKENAZ.right(0))
        assertFalse(Tilt.ASHKENAZ.right(30))
        assertTrue(Tilt.SEPHARAD.right(0))
        val round = FixRound(false, Tilt.ASHKENAZ, 0)
        assertNull(round.put(Place(true, Height.THIRD)))
        // The top leans to the inside, which is left for the one who enters.
        assertEquals(false, round.turn(15))
        assertNull(round.turn(-15))
        assertEquals(true, round.turn(-15))
    }

    @Test fun theParchmentHasTwoPassagesInOrderBeforeItIsRolled() {
        val round = ScrollRound(Random(1))
        assertNull(round.roll(0.5f))
        assertEquals(false, round.write(Passage.VEHAYA))
        assertEquals(false, round.write(Passage.KADESH))
        assertNull(round.write(Passage.SHEMA))
        assertEquals(false, round.write(Passage.COME))
        assertNull(round.write(Passage.VEHAYA))
        assertEquals(listOf(Passage.SHEMA, Passage.VEHAYA), round.written)
        assertEquals(0f, round.rolled)
    }

    /** Whoever goes to where the door opens has the right side by the side of the opening alone, wherever the hinge is. */
    @Test fun theHingeSideDoesNotChangeTheAnswer() {
        for (hingeRight in listOf(false, true)) {
            assertEquals(true, HingeRound(listOf(Hinge(true, hingeRight))).fix(true))
            assertEquals(true, HingeRound(listOf(Hinge(false, hingeRight))).fix(false))
        }
    }

    @Test fun roomsWithoutAMezuzahAreExemptByTheHalacha() =
        assertEquals(listOf(Room.BATH, Room.TOILET, Room.SUKKAH, Room.CLOSET), Room.entries.filter { !it.needs })
}
