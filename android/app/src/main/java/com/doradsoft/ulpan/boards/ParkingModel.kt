package com.doradsoft.ulpan.boards

import com.doradsoft.ulpan.Difficulty
import org.json.JSONObject
import kotlin.random.Random

internal data class ParkingMove(val id: Int, val delta: Int)

internal data class ParkedCar(val x: Int, val y: Int, val length: Int, val vertical: Boolean) {
    val start = if (vertical) y else x
    val lane = if (vertical) x else y

    init {
        require(length in 2..3 && lane in 0..5 && start in 0..6 - length)
    }

    // Each bit in a footprint represents one of the 36 physical parking spaces.
    val footprints = LongArray(7 - length) { at ->
        var cells = 0L
        repeat(length) { part ->
            val cell = if (vertical) (at + part) * 6 + lane else lane * 6 + at + part
            cells = cells or (1L shl cell)
        }
        cells
    }
}

internal class ParkingLot(val cars: List<ParkedCar>, val witness: List<ParkingMove> = emptyList()) {
    // Only the coordinate along the car's axis changes. Three bits per car fit every lot in a Long.
    val initial = cars.indices.fold(0L) { state, id -> state or (cars[id].start.toLong() shl (3 * id)) }

    init {
        require(cars.size in 1..18 && !cars[0].vertical && cars[0].y == 2 && cars[0].length == 2)
        require(occupied(initial).countOneBits() == cars.sumOf { it.length })
    }

    fun coordinate(state: Long, id: Int) = ((state ushr (3 * id)) and 7L).toInt()
    fun solved(state: Long) = coordinate(state, 0) == 4

    private fun occupied(state: Long): Long {
        var mask = 0L
        for (id in cars.indices) mask = mask or cars[id].footprints[coordinate(state, id)]
        return mask
    }

    fun travel(state: Long, id: Int): IntRange = travel(state, id, occupied(state))

    private fun travel(state: Long, id: Int, occupied: Long): IntRange {
        val footprints = cars[id].footprints
        val current = coordinate(state, id)
        val others = occupied xor footprints[current]
        var low = current
        var high = current
        while (low > 0 && (footprints[low - 1] and others) == 0L) low--
        while (high < footprints.lastIndex && (footprints[high + 1] and others) == 0L) high++
        return (low - current)..(high - current)
    }

    fun move(state: Long, move: ParkingMove): Long {
        if (solved(state) || move.id !in cars.indices || move.delta !in travel(state, move.id)) return state
        return state + (move.delta.toLong() shl (3 * move.id))
    }

    /** Breadth first over complete slides, not individual squares. Hints remain valid after a detour. */
    fun shortest(start: Long): List<ParkingMove>? {
        if (solved(start)) return emptyList()
        data class Step(val state: Long, val previous: Step?, val move: ParkingMove?)
        val seen = hashSetOf(start)
        val queue = ArrayDeque<Step>()
        queue.add(Step(start, null, null))
        while (queue.isNotEmpty()) {
            val here = queue.removeFirst()
            val mask = occupied(here.state)
            for (id in cars.indices) {
                for (delta in travel(here.state, id, mask)) {
                    if (delta == 0) continue
                    val next = here.state + (delta.toLong() shl (3 * id))
                    if (!seen.add(next)) continue
                    val step = Step(next, here, ParkingMove(id, delta))
                    if (solved(next)) {
                        return generateSequence(step) { it.previous }.mapNotNull { it.move }.toList().asReversed()
                    }
                    queue.add(step)
                }
            }
        }
        return null
    }
}

internal class ParkingLots(val lots: List<ParkingLot>) {
    fun deal(level: Difficulty, random: Random): List<ParkingRound> {
        val lengths = when (level) {
            Difficulty.BABY, Difficulty.LITTLE -> 2..3
            Difficulty.BIG -> 4..6
            Difficulty.TEEN -> 7..11
        }
        return lots.filter { it.witness.size in lengths }.shuffled(random).take(4)
            .sortedBy { it.witness.size }.map(::ParkingRound)
    }

    companion object {
        fun parse(json: String): ParkingLots {
            val data = JSONObject(json).getJSONArray("boards")
            return ParkingLots(List(data.length()) { index ->
                val board = data.getJSONObject(index)
                val cars = board.getJSONArray("cars")
                val moves = board.getJSONArray("moves")
                ParkingLot(List(cars.length()) { id ->
                    val car = cars.getJSONArray(id)
                    ParkedCar(car.getInt(0), car.getInt(1), car.getInt(2), car.getInt(3) == 1)
                }, List(moves.length()) { step ->
                    val move = moves.getJSONArray(step)
                    ParkingMove(move.getInt(0), move.getInt(1))
                })
            })
        }
    }
}
