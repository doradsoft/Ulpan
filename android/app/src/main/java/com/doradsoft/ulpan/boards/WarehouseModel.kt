package com.doradsoft.ulpan.boards

import com.doradsoft.ulpan.Difficulty
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.random.Random

internal enum class WarehouseStep(val code: Char, val dx: Int, val dy: Int, val label: String) {
    RIGHT('R', 1, 0, "ימינה"),
    DOWN('D', 0, 1, "למטה"),
    LEFT('L', -1, 0, "שמאלה"),
    UP('U', 0, -1, "למעלה");

    companion object {
        fun swipe(dx: Float, dy: Float): WarehouseStep? = when {
            abs(dx) == abs(dy) -> null
            abs(dx) > abs(dy) -> if (dx > 0) RIGHT else LEFT
            else -> if (dy > 0) DOWN else UP
        }
    }
}

internal data class WarehouseVerse(val source: String, val words: List<String>, val priority: List<Int>) {
    fun holes(count: Int) = priority.take(count).sorted()
}

internal data class WarehousePosition(val player: Int, val boxes: List<Int>)

internal class WarehouseMap(
    val rows: List<String>,
    val initial: WarehousePosition,
    val targets: List<Int>,
    val witness: String,
) {
    val side = rows.size
    val count = targets.size
    fun floor(cell: Int) = cell in 0 until side * side && rows[cell / side][cell % side] == '.'

    init {
        require(rows.all { it.length == side })
        require(initial.boxes.size == count && targets.distinct().size == count)
        require((initial.boxes + initial.player).distinct().size == count + 1)
        require((initial.boxes + initial.player + targets).all(::floor))
    }

    fun adjacent(cell: Int, step: WarehouseStep): Int {
        val x = cell % side + step.dx
        val y = cell / side + step.dy
        return if (x in 0 until side && y in 0 until side) y * side + x else -1
    }

    fun move(at: WarehousePosition, step: WarehouseStep): WarehousePosition? {
        val next = adjacent(at.player, step)
        if (!floor(next)) return null
        val id = at.boxes.indexOf(next)
        if (id < 0) return at.copy(player = next)
        val beyond = adjacent(next, step)
        if (!floor(beyond) || beyond in at.boxes) return null
        return WarehousePosition(next, at.boxes.toMutableList().apply { this[id] = beyond })
    }

    fun solved(at: WarehousePosition, words: List<String>): Boolean = at.boxes.indices.all { id ->
        val target = targets.indexOf(at.boxes[id])
        target >= 0 && (words.isEmpty() || words[id] == words[target])
    }

    /** A live breadth-first search. A null result on an unfinished level calls for undo. */
    fun nextStep(start: WarehousePosition, words: List<String>): WarehouseStep? {
        if (solved(start, words)) return null
        val seen = hashSetOf(start)
        val queue = ArrayDeque<Pair<WarehousePosition, WarehouseStep?>>()
        queue.add(start to null)
        while (queue.isNotEmpty()) {
            val (here, first) = queue.removeFirst()
            for (step in WarehouseStep.entries) {
                val next = move(here, step) ?: continue
                if (!seen.add(next)) continue
                val lead = first ?: step
                if (solved(next, words)) return lead
                queue.add(next to lead)
            }
        }
        return null
    }
}

internal class Warehouses(val maps: List<WarehouseMap>, val verses: List<WarehouseVerse>) {
    fun deal(level: Difficulty, random: Random, session: WarehouseSession, equipment: List<Equipment> = emptyList()): List<WarehouseRound> {
        val count = when (level) {
            Difficulty.BABY, Difficulty.LITTLE -> 1
            Difficulty.BIG -> 2
            Difficulty.TEEN -> 3
        }
        val passages = if (equipment.isEmpty()) verses.shuffled(random) else emptyList()
        val stock = equipment.shuffled(random)
        return maps.filter { it.count == count }.shuffled(random).take(4).sortedBy { it.witness.length }
            .mapIndexed { index, map ->
                // Board witnesses take the i-th crate to the i-th shelf. Shuffle pairs together.
                val supplies = if (stock.isEmpty()) emptyList() else List(count) { stock[(index + it) % stock.size] }.shuffled(random)
                WarehouseRound(map, passages.getOrNull(index), session, supplies)
            }
    }

    companion object {
        fun parse(json: String): Warehouses {
            fun JSONArray.ints() = List(length()) { getInt(it) }
            fun JSONArray.strings() = List(length()) { getString(it) }
            val data = JSONObject(json)
            val verses = data.getJSONArray("verses")
            val boards = data.getJSONArray("boards")
            return Warehouses(List(boards.length()) { i ->
                val map = boards.getJSONObject(i)
                WarehouseMap(map.getJSONArray("rows").strings(),
                    WarehousePosition(map.getInt("player"), map.getJSONArray("boxes").ints()),
                    map.getJSONArray("targets").ints(), map.getString("path"))
            }, List(verses.length()) { i ->
                val verse = verses.getJSONObject(i)
                WarehouseVerse(verse.getString("source"), verse.getJSONArray("words").strings(), verse.getJSONArray("holes").ints())
            })
        }
    }
}
