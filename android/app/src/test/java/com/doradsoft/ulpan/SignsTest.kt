package com.doradsoft.ulpan

import com.doradsoft.ulpan.melachot.SortRound
import com.doradsoft.ulpan.signs.Creature
import com.doradsoft.ulpan.signs.Egg
import com.doradsoft.ulpan.signs.EggRound
import com.doradsoft.ulpan.signs.InspectRound
import com.doradsoft.ulpan.signs.Sign
import com.doradsoft.ulpan.signs.signRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SignsTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Game.KOSHER_SIGNS.levels) for (seed in 0..200) for (round in signRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is InspectRound -> {
                    assertFalse(round.press(round.creature.good))
                    round.creature.marks.forEach { round.find(it.sign) }
                    assertFalse(round.press(!round.creature.good))
                    last = round.press(round.creature.good)
                }
                is EggRound -> for ((i, egg) in round.eggs.withIndex()) if (egg == Egg.GOOD) last = round.take(i) else assertEquals(false, round.take(i))
                is SortRound -> for ((i, card) in round.cards.withIndex()) last = round.put(i, card.second)
            }
            assertEquals("$level $seed $round", true, last)
        }
    }

    @Test fun animalsAreKosherAsInTheTorah() {
        assertEquals(
            setOf(Creature.COW, Creature.SHEEP, Creature.GOAT, Creature.DEER, Creature.CARP, Creature.SALMON, Creature.TILAPIA, Creature.SLICE, Creature.ROOSTER),
            Creature.entries.filter { it.good }.toSet(),
        )
        fun signs(creature: Creature) = creature.marks.filter { it.present }.map { it.sign }
        assertEquals(listOf(Sign.HOOF), signs(Creature.PIG))
        for (creature in listOf(Creature.CAMEL, Creature.HYRAX, Creature.RABBIT)) assertEquals(listOf(Sign.CUD), signs(creature))
    }

    @Test fun oneMissingSignIsEnoughAndOneSignIsNot() {
        val pig = InspectRound(Creature.PIG)
        pig.find(Sign.HOOF)
        assertFalse(pig.press(false))
        pig.find(Sign.CUD)
        assertTrue(pig.press(false))
        val camel = InspectRound(Creature.CAMEL)
        camel.find(Sign.HOOF)
        assertTrue(camel.press(false))
    }

    @Test fun scalesTellAboutTheFinButNotTheOtherWay() {
        val carp = InspectRound(Creature.CARP)
        carp.find(Sign.FIN)
        assertFalse(carp.press(true))
        carp.find(Sign.SCALE)
        assertTrue(carp.press(true))
        val slice = InspectRound(Creature.SLICE)
        slice.find(Sign.SCALE)
        assertTrue(slice.press(true))
    }

    @Test fun aBirdWithoutTraditionIsNotEaten() {
        val bird = InspectRound(Creature.STRANGER)
        for (sign in listOf(Sign.PREY, Sign.TOE, Sign.CROP, Sign.GIZZARD)) bird.find(sign)
        assertFalse(bird.press(true))
        bird.find(Sign.TRADITION)
        assertFalse(bird.press(true))
        assertTrue(bird.press(false))
    }

    @Test fun anEggIsTakenOnce() {
        val round = EggRound(listOf(Egg.GOOD, Egg.SWAPPED, Egg.GOOD))
        assertNull(round.take(0))
        assertNull(round.take(0))
        assertEquals(false, round.take(1))
        assertEquals(true, round.take(2))
    }
}
