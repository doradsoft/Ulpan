package com.doradsoft.ulpan

import com.doradsoft.ulpan.feeding.Diet
import com.doradsoft.ulpan.feeding.feedingRounds
import com.doradsoft.ulpan.feeding.guests
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedingTest {
    @Test fun everySittingFillsAllTablesWithDifferentGuests() {
        for (level in Game.ANIMAL_DIET.levels) for (seed in 0..300) {
            val rounds = feedingRounds(level, Random(seed))
            assertEquals(if (level == Difficulty.BIG) listOf(6, 6, 4, 4) else listOf(4, 4, 5, 5), rounds.map { it.tray.size })
            assertEquals(List(4) { level == Difficulty.BIG && it >= 2 }, rounds.map { it.masked })
            for (round in rounds) {
                assertEquals(Diet.entries.toSet(), round.tray.map { it.diet }.toSet())
                assertEquals(round.tray.size, round.tray.toSet().size)
                assertTrue(!round.masked || round.tray.all { it.teeth })
            }
        }
    }

    @Test fun guestsSitOnlyAtTheirOwnTable() {
        val round = feedingRounds(Difficulty.LITTLE, Random(5)).first()
        for ((place, guest) in round.tray.withIndex()) {
            for (diet in Diet.entries - guest.diet) assertEquals(false, round.seat(guest, diet))
            assertEquals(guest.reading, round.missReading)
            assertEquals(if (place == round.tray.lastIndex) true else null, round.seat(guest, guest.diet))
            assertNull(round.seat(guest, guest.diet))
        }
        assertEquals(round.tray, round.seated)
        assertEquals(round.tray.last().reading, round.completionReading)
    }

    @Test fun aGuestInDisguiseIsNotNamedAfterAMiss() {
        val round = feedingRounds(Difficulty.BIG, Random(5)).last()
        val guest = round.tray.first()
        assertEquals(false, round.seat(guest, Diet.entries.first { it != guest.diet }))
        assertNull(round.missReading)
    }

    @Test fun everyPictureIsBundled() {
        val stems = guests.flatMap { it.foods + it.picture } + Diet.entries.flatMap { it.menu }
        for (stem in stems.toSet()) assertTrue(stem, File("src/main/assets/${stem.substringBefore('_')}s/$stem.webp").isFile)
        assertEquals(guests.size, guests.map { it.id }.toSet().size)
    }
}
