package com.doradsoft.ulpan

import com.doradsoft.ulpan.melachot.BorerRound
import com.doradsoft.ulpan.melachot.Deed
import com.doradsoft.ulpan.melachot.EveRound
import com.doradsoft.ulpan.melachot.SortRound
import com.doradsoft.ulpan.melachot.Sorting
import com.doradsoft.ulpan.melachot.families
import com.doradsoft.ulpan.melachot.melachotRounds
import com.doradsoft.ulpan.melachot.vessels
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MelachotTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Game.SHABBAT_MELACHOT.levels) for (seed in 0..200) for (round in melachotRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is EveRound -> {
                    assertTrue(round.deeds.any { !it.early })
                    for (deed in round.deeds) if (deed.early) last = round.finish(deed) else assertEquals(false, round.finish(deed))
                }
                is SortRound -> for ((i, card) in round.cards.withIndex()) {
                    if (round.sorting != Sorting.VESSELS) assertEquals(false, round.put(i, (card.second + 1) % round.places.size))
                    last = round.put(i, card.second)
                }
                is BorerRound -> {
                    assertEquals(false, round.choose(false))
                    repeat(2) { assertNull(round.choose(true)) }
                    for ((i, food) in round.bowl.withIndex()) if (food) last = round.take(i) else assertEquals(false, round.take(i))
                }
            }
            assertEquals("$level $seed $round", true, last)
        }
    }

    @Test fun thirtyNineInFourGroups() {
        assertEquals(listOf(11, 13, 9, 6), families.map { it.size })
        assertEquals(39, families.flatten().distinct().size)
    }

    @Test fun aNewDealHasOtherMelachot() {
        val rounds = melachotRounds(Difficulty.TEEN, Random(4)).filterIsInstance<SortRound>().filter { it.sorting == Sorting.FAMILIES }
        assertEquals(16, rounds.flatMap { it.cards }.distinct().size)
    }

    /** The pot is a first vessel on the fire and off it, and either card may go to either pot. */
    @Test fun twoCardsOfAFirstVessel() {
        val round = vessels(Random(1))
        val firsts = round.cards.indices.filter { round.cards[it].second < 2 }
        assertNull(round.put(firsts[0], round.cards[firsts[1]].second))
        assertNull(round.put(firsts[0], round.cards[firsts[0]].second))
        assertEquals(2, round.placed.size)
    }

    @Test fun aTreeMayBeVisitedButNotPicked() {
        assertTrue(Deed.FLOWER.early)
        assertTrue(!Deed.WALK.early)
    }
}
