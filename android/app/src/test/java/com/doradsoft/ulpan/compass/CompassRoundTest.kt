package com.doradsoft.ulpan.compass

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.Parasha
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class CompassRoundTest {
    @Test fun easierBoardsLeaveCluesAndBuildUpToTheFullCompass() {
        assertEquals(setOf(Parasha.LECH_LECHA, Parasha.VAYETZEI), Game.COMPASS.parashot)
        assertThrows(IllegalStateException::class.java) { compassRounds(Difficulty.BABY, Random(1)) }
        val main = setOf(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)
        for (seed in 0..24) {
            val little = compassRounds(Difficulty.LITTLE, Random(seed))
            assertEquals(listOf(2, 2, 3, 4), little.map { it.count })
            assertEquals(main, little.take(2).flatMap { it.missing }.toSet())
            assertTrue(little.all { it.dial.toSet() == main })
            val big = compassRounds(Difficulty.BIG, Random(seed))
            assertEquals(listOf(4, 4, 6, 8), big.map { it.count })
            assertEquals(main, big.first().missing.toSet())
            assertEquals(Direction.entries.toSet() - main, big[1].missing.toSet())
            assertTrue(little.all { it.north == 0 })
            assertTrue(big.take(3).all { it.north == 0 })
            assertTrue(big[3].north in listOf(0, 2, 4, 6))
            val teen = compassRounds(Difficulty.TEEN, Random(seed))
            assertEquals(4, teen.map { it.north }.distinct().size)
            assertTrue(teen.all { it.count == 8 } && teen.count { it.north != 0 } >= 3)
        }
    }

    @Test fun eastAlwaysSitsAQuarterTurnClockwiseFromTheRedPoint() {
        val rotations = mutableSetOf<Int>()
        for (level in Game.COMPASS.levels) for (seed in 1..10) {
            val rounds = compassRounds(level, Random(seed))
            assertEquals(rounds.map { it.tray to it.north },
                compassRounds(level, Random(seed)).map { it.tray to it.north })
            for (round in rounds) {
                rotations += round.north
                val n = round.dial.size
                val north = round.position(Direction.NORTH)
                assertEquals((north + n / 4) % n, round.position(Direction.EAST))
                assertEquals((north + n / 2) % n, round.position(Direction.SOUTH))
                assertEquals((north + n * 3 / 4) % n, round.position(Direction.WEST))
                assertEquals((0 until n).toSet(), round.dial.map(round::position).toSet())
                assertEquals(round.count, round.readings.map { it.text }.distinct().size)
                assertEquals(round.count, round.missing.indices.map(round::placeName).distinct().size)
                val layout = round.layout(900f, 510f, 1f)
                for ((id, direction) in round.missing.withIndex()) {
                    assertSame(direction.spoken, round.pieceReading(id))
                    val pin = layout.places[id].center
                    assertEquals(id, layout.dropAt(pin, id))
                    if (round.north == 0 && direction == Direction.EAST) assertTrue(pin.x > layout.board.center.x)
                }
            }
        }
        assertEquals((0..7).toSet(), rotations)
    }
}
