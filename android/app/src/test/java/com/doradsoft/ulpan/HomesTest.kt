package com.doradsoft.ulpan

import com.doradsoft.ulpan.homes.Animal
import com.doradsoft.ulpan.homes.Dwelling
import com.doradsoft.ulpan.homes.HomeRound
import com.doradsoft.ulpan.homes.homeRounds
import com.doradsoft.ulpan.melachot.SortRound
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomesTest {
    @Test fun everyoneComesHome() {
        for (level in Game.ANIMAL_HOMES.levels) for (seed in 0..200) for (round in homeRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is HomeRound -> {
                    assertEquals(round.guests.map { it.home }.toSet(), round.homes.toSet())
                    assertEquals(round.homes.toSet().size, round.homes.size)
                    assertTrue("$level ${round.homes}", round.homes.size in 3..5)
                    assertEquals(false, round.enter(round.guests[0], round.homes.first { it != round.guests[0].home }))
                    for (guest in round.guests) last = round.enter(guest, guest.home)
                }
                is SortRound -> for ((i, card) in round.cards.withIndex()) last = round.put(i, card.second)
            }
            assertEquals("$level $seed", true, last)
        }
    }

    @Test fun everyHomeHasAGuestAndEveryAnimalIsDealt() {
        assertEquals(Dwelling.entries.toSet(), Animal.entries.map { it.home }.toSet())
        val dealt = Game.ANIMAL_HOMES.levels.flatMap { level -> (0..200).flatMap { homeRounds(level, Random(it)) } }.filterIsInstance<HomeRound>().flatMap { it.guests }.toSet()
        assertEquals(Animal.entries.toSet(), dealt)
    }
}
