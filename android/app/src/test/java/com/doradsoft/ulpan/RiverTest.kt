package com.doradsoft.ulpan

import com.doradsoft.ulpan.river.Crossing
import com.doradsoft.ulpan.river.Kind
import com.doradsoft.ulpan.river.Passenger
import com.doradsoft.ulpan.river.FAR
import com.doradsoft.ulpan.river.ISLAND
import com.doradsoft.ulpan.river.RiverRound
import com.doradsoft.ulpan.river.Rule
import com.doradsoft.ulpan.river.riverRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RiverTest {
    private fun wolves(each: Int, seats: Int) = Crossing(Rule.WOLVES, List(each) { Passenger(Kind.SHEPHERD) } + List(each) { Passenger(Kind.WOLF) }, seats)
    private fun lantern(vararg minutes: Int) = Crossing(Rule.LANTERN, listOf(Kind.BOY, Kind.GIRL, Kind.MAN, Kind.GRANDPA).zip(minutes.toList(), ::Passenger), 2)

    /** The hint leads everyone over, in the fewest steps. */
    @Test fun theHintBringsEveryoneOver() {
        for (level in Game.RIVER_CROSSING.levels) for (seed in 0..60) for (round in riverRounds(level, Random(seed)).filterIsInstance<RiverRound>()) {
            assertTrue("$level $seed", round.crossing.solvable && round.crossing.best >= 3)
            var last: Boolean? = null
            var cost = 0
            while (last != true) {
                val (crew, to) = round.next()!!
                for (i in crew) if (i !in round.aboard) assertTrue(round.board(i))
                cost += round.crossing.cost(crew)
                last = round.sail(to)
                assertFalse("$level $seed $crew $to", last == false)
            }
            assertEquals(round.crossing.best, cost)
            assertTrue(round.at.all { it == FAR })
        }
    }

    @Test fun theFamousPuzzlesTakeWhatTheyShould() {
        assertEquals(11, wolves(3, 2).best)
        assertEquals(9, wolves(4, 3).best)
        assertFalse(wolves(4, 2).solvable)
        assertEquals(17, lantern(1, 2, 5, 10).limit)
        assertEquals(18, lantern(1, 3, 6, 8).limit)
        val eats = listOf(Kind.GOAT to Kind.CABBAGE, Kind.GOAT to Kind.CARROT, Kind.GOAT to Kind.CORN)
        val who = listOf(Kind.FARMER, Kind.GOAT, Kind.CABBAGE, Kind.CARROT, Kind.CORN).map { Passenger(it) }
        assertFalse(Crossing(Rule.EATEN, who, 2, eats = eats).solvable)
        assertTrue(Crossing(Rule.EATEN, who, 2, island = true, eats = eats).solvable)
    }

    @Test fun aCrossingThatGoesWrongIsNotMade() {
        val round = RiverRound(Crossing(Rule.EATEN, listOf(Kind.FARMER, Kind.WOLF, Kind.SHEEP, Kind.CABBAGE).map { Passenger(it) }, 2, eats = listOf(Kind.WOLF to Kind.SHEEP, Kind.SHEEP to Kind.CABBAGE)))
        assertEquals(7, round.crossing.best)
        round.board(1)
        assertEquals(false, round.sail(FAR))
        assertTrue(round.at.all { it == 0 } && round.progressValue == 0)
        // The boat has one more place, so the sheep takes the place of the wolf.
        round.board(2)
        assertEquals(listOf(0, 2), round.aboard)
        assertNull(round.sail(FAR))
        assertEquals(listOf(0 to FAR, 1 to 0, 2 to FAR, 3 to 0), round.at.withIndex().map { it.index to it.value })
        round.undo()
        assertTrue(round.at.all { it == 0 })
    }

    @Test fun boxesDoNotRowAndTheLanternGoesOut() {
        val goods = RiverRound(Crossing(Rule.WEIGHT, listOf(Passenger(Kind.MAN, 80), Passenger(Kind.CARTON, 30)), 2, 100))
        goods.board(1)
        assertNull(goods.sail(FAR))
        assertEquals(0, goods.progressValue)
        goods.board(0)
        assertEquals(false, goods.sail(FAR))
        val night = RiverRound(lantern(1, 2, 5, 10))
        fun walk(to: Int, vararg crew: Int): Boolean? {
            crew.forEach(night::board)
            return night.sail(to)
        }
        // The fastest one goes with everybody: 19 minutes, and the light is enough for 17.
        assertNull(walk(FAR, 0, 3))
        assertNull(walk(0, 0))
        assertNull(walk(FAR, 0, 2))
        assertNull(night.next())
        assertNull(walk(0, 0))
        assertEquals(false, walk(FAR, 0, 1))
        assertTrue(night.at.all { it == 0 } && night.used == 0)
        assertNull(night.sail(ISLAND))
    }
}
