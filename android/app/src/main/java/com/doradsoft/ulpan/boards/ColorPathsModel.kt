package com.doradsoft.ulpan.boards

import com.doradsoft.ulpan.Difficulty
import org.json.JSONObject
import kotlin.math.abs
import kotlin.random.Random

internal data class ColorLines(val routes: List<List<Int>>, val active: Int? = null)

internal class ColorGrid(val side: Int, val example: List<List<Int>>) {
    val cells = 0 until side * side
    val blank = ColorLines(List(example.size) { emptyList() })
    private val ends = example.map { setOf(it.first(), it.last()) }
    fun dot(cell: Int) = ends.indexOfFirst { cell in it }

    private fun adjacent(a: Int, b: Int) = abs(a % side - b % side) + abs(a / side - b / side) == 1

    /** Check only the endpoints and geometry, independently of the solution in the asset. */
    fun solved(lines: ColorLines): Boolean {
        if (lines.routes.size != ends.size) return false
        val used = BooleanArray(side * side)
        for ((id, route) in lines.routes.withIndex()) {
            if (!connected(id, route)) return false
            for ((index, cell) in route.withIndex()) {
                if (cell !in cells || used[cell] || (index > 0 && !adjacent(route[index - 1], cell))) return false
                used[cell] = true
            }
        }
        return used.all { it }
    }

    init {
        require(solved(ColorLines(example)))
    }

    fun connected(id: Int, route: List<Int>) = route.size >= 2 && route.first() != route.last() &&
        route.first() in ends[id] && route.last() in ends[id]

    fun gaps(lines: ColorLines): Set<Int> {
        if (!lines.routes.indices.all { connected(it, lines.routes[it]) }) return emptySet()
        return cells.toSet() - lines.routes.flatten().toSet()
    }

    private fun ColorLines.replace(id: Int, route: List<Int>) =
        ColorLines(routes.toMutableList().apply { this[id] = route }, id)

    /** Press an endpoint for a fresh route, or a segment to resume at that cell. */
    fun pick(lines: ColorLines, cell: Int): ColorLines? {
        val end = dot(cell)
        if (end >= 0) return lines.replace(end, listOf(cell))
        val id = lines.routes.indexOfFirst { cell in it }
        if (id < 0) return null
        val route = lines.routes[id]
        return lines.replace(id, route.take(route.indexOf(cell) + 1))
    }

    private fun extend(lines: ColorLines, cell: Int): ColorLines? {
        val id = lines.active ?: return null
        val route = lines.routes[id]
        if (cell !in cells || !adjacent(route.last(), cell)) return null
        if (route.getOrNull(route.lastIndex - 1) == cell) return lines.replace(id, route.dropLast(1))
        if (connected(id, route) || lines.routes.any { cell in it }) return null
        val end = dot(cell)
        if (end >= 0 && end != id) return null
        return lines.replace(id, route + cell)
    }

    fun tap(lines: ColorLines, cell: Int): ColorLines {
        val next = extend(lines, cell) ?: pick(lines, cell) ?: return lines
        return release(next)
    }

    /** Fast pointer samples may span several cells. Never skip an intervening obstacle or infer a corner. */
    fun trace(lines: ColorLines, cell: Int): ColorLines {
        val id = lines.active ?: return lines
        val from = lines.routes[id].last()
        if (cell !in cells || cell == from) return lines
        val step = when {
            cell / side == from / side -> if (cell > from) 1 else -1
            cell % side == from % side -> if (cell > from) side else -side
            else -> return lines
        }
        var path = lines
        var cursor = from
        while (cursor != cell) {
            cursor += step
            path = extend(path, cursor) ?: break
        }
        return path
    }

    fun release(lines: ColorLines): ColorLines {
        val id = lines.active ?: return lines
        return if (connected(id, lines.routes[id])) lines.copy(active = null) else lines
    }

    fun hint(lines: ColorLines): Int? = lines.active
        ?: lines.routes.indices.firstOrNull { !connected(it, lines.routes[it]) }
        ?: lines.routes.indices.firstOrNull { lines.routes[it] != example[it] && lines.routes[it] != example[it].asReversed() }
}

internal class ColorGrids(val grids: List<ColorGrid>) {
    fun deal(level: Difficulty, random: Random): List<ColorPathsRound> {
        val side = when (level) {
            Difficulty.BABY, Difficulty.LITTLE -> 4
            Difficulty.BIG -> 5
            Difficulty.TEEN -> 6
        }
        return grids.filter { it.side == side }.shuffled(random).take(4).map { ColorPathsRound(it, random) }
    }

    companion object {
        fun parse(json: String): ColorGrids {
            val rows = JSONObject(json).getJSONArray("boards")
            return ColorGrids(List(rows.length()) { i ->
                val board = rows.getJSONObject(i)
                val paths = board.getJSONArray("paths")
                ColorGrid(board.getInt("size"), List(paths.length()) { id ->
                    val route = paths.getJSONArray(id)
                    List(route.length()) { route.getInt(it) }
                })
            })
        }
    }
}
