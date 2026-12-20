package com.doradsoft.ulpan.science

import com.doradsoft.ulpan.Difficulty
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class LogicCircuitTest {
    @Test fun truthTablesUseABOrderAndNotHasOneInput() {
        val tables = mapOf(LogicGate.NOT to "10", LogicGate.AND to "0001", LogicGate.OR to "0111",
            LogicGate.XOR to "0110", LogicGate.NAND to "1110", LogicGate.NOR to "1000")
        assertEquals(LogicGate.entries.toSet(), tables.keys)
        for ((gate, expected) in tables) {
            val circuit = LogicCircuit(gate)
            assertEquals(expected, circuit.states.joinToString("") { if (circuit.lamps(it).single()) "1" else "0" })
        }
    }

    @Test fun everyPairPropagatesTheFirstSignalIntoTheNextAndHintsReachBothTargets() {
        val binary = LogicGate.entries - LogicGate.NOT
        val circuits = LogicGate.entries.map { LogicCircuit(it) } +
            binary.flatMap { a -> (binary - a).map { b -> LogicCircuit(a, b) } }
        for (circuit in circuits) {
            val puzzles = circuit.exercises()
            assertTrue(puzzles.size > 1)
            for (puzzle in puzzles) {
                assertTrue(puzzle.distance(puzzle.start) >= circuit.gates.size)
                circuit.second?.let {
                    assertNotEquals(it.output(puzzle.target[0], false), it.output(puzzle.target[0], true))
                }
                for (bits in circuit.states) {
                    val lamps = circuit.lamps(bits)
                    circuit.second?.let { assertEquals(it.output(lamps.first(), bits and 4 != 0), lamps.last()) }
                    assertEquals(lamps == puzzle.target, puzzle.solved(bits))
                    val toggle = puzzle.hint(bits)
                    if (puzzle.solved(bits)) assertNull(toggle) else {
                        assertTrue(toggle!! in 0 until circuit.switches)
                        assertEquals(puzzle.distance(bits) - 1, puzzle.distance(bits xor (1 shl toggle)))
                    }
                }
            }
        }
    }

    @Test fun replayChangesTheDealAndNoCircuitRepeats() {
        for (level in listOf(Difficulty.BIG, Difficulty.TEEN)) {
            val deals = (0..20).map { logicDeal(level, Random(it)) }
            assertEquals(deals.first(), logicDeal(level, Random(0)))
            assertTrue(deals.distinct().size > 15)
            for (rounds in deals) {
                val expected = LogicGate.entries.filter { level == Difficulty.BIG || it != LogicGate.NOT }
                assertEquals(expected.size, rounds.size)
                assertEquals(expected.toSet(), rounds.map { it.circuit.first }.toSet())
                if (level == Difficulty.TEEN) {
                    assertEquals(expected.toSet(), rounds.map { it.circuit.second }.toSet())
                    assertTrue(rounds.all { it.circuit.first != it.circuit.second })
                } else assertTrue(rounds.all { it.circuit.second == null })
                for (round in rounds) {
                    assertEquals(round.circuit.gates.size, LogicRound(round).readings.size)
                    assertFalse(round.solved(round.start))
                }
            }
        }
    }
}
