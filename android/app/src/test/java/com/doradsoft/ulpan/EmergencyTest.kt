package com.doradsoft.ulpan

import com.doradsoft.ulpan.emergency.CallRound
import com.doradsoft.ulpan.emergency.Room
import com.doradsoft.ulpan.emergency.Say
import com.doradsoft.ulpan.emergency.Scene
import com.doradsoft.ulpan.emergency.Service
import com.doradsoft.ulpan.emergency.ShelterRound
import com.doradsoft.ulpan.emergency.Mishap
import com.doradsoft.ulpan.emergency.emergencyRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmergencyTest {
    private fun CallRound.dial(number: String): Boolean? {
        number.forEach(::press)
        return call()
    }

    @Test fun everyRoundHasOneSafeWay() {
        for (level in Game.EMERGENCY.levels) for (seed in 0..200) {
            val rounds = emergencyRounds(level, Random(seed))
            assertEquals(rounds.size, rounds.map { it.varietyKey }.toSet().size)
            for (round in rounds) when (round) {
                is CallRound -> {
                    val services = round.trouble.services
                    val wrong = Service.entries.first { it !in services }
                    assertEquals(false, round.dial(wrong.number))
                    assertEquals("", round.digits)
                    assertEquals(false, round.dial("9"))
                    if (services.isEmpty()) {
                        assertTrue(round.choose)
                        assertEquals(true, round.askAdult())
                    } else if (round.talk) {
                        assertEquals(false, round.askAdult())
                        assertNull(round.dial(services.first().number))
                        assertEquals(false, round.tell(Say.BYE))
                        assertEquals(false, round.tell(Say.FOOD))
                        assertNull(round.tell(Say.PLACE))
                        assertEquals(true, round.tell(Say.STORY))
                    } else assertEquals(true, round.dial(services.first().number))
                }
                is ShelterRound -> {
                    assertEquals(4, round.rooms.toSet().size)
                    for (room in round.rooms) if (room != round.safest) assertEquals(false, round.go(room))
                    if (round.safest == Room.MAMAD) {
                        assertNull(round.go(Room.MAMAD))
                        assertEquals(false, round.door(close = round.scene.shakes))
                        assertEquals(true, round.door(close = !round.scene.shakes))
                    } else assertEquals(true, round.go(round.safest))
                }
                else -> error("$round")
            }
        }
    }

    @Test fun numbersAndPlacesFollowTheGuidance() {
        fun best(trouble: Mishap) = trouble.services.first().number
        assertEquals(listOf("102", "101", "100", "103", "106", "112", "102"),
            listOf(Mishap.BURNING, Mishap.HURT, Mishap.THIEF, Mishap.DARK, Mishap.LAMP, Mishap.ABROAD, Mishap.GAS).map(::best))
        assertEquals(Room.MAMAD, Scene.HOME_SIREN.rooms.first())
        assertEquals(Room.YARD, Scene.GROUND_QUAKE.rooms.first())
        // An elevator, a window and a balcony are never the safe place.
        for (scene in Scene.entries) assertTrue(scene.rooms.first() !in listOf(Room.ELEVATOR, Room.WINDOW, Room.BALCONY, Room.TREE, Room.POLE, Room.CAR))
        assertNotEquals(Scene.HOME_SIREN.shakes, Scene.HIGH_QUAKE.shakes)
    }
}
