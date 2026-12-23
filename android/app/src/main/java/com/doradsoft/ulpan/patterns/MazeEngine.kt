package com.doradsoft.ulpan.patterns

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

internal data class MazeCell(val col: Int, val row: Int)

internal enum class MazeDir(val dc: Int, val dr: Int, val bit: Int) {
    NORTH(0, -1, 1),
    EAST(1, 0, 2),
    SOUTH(0, 1, 4),
    WEST(-1, 0, 8);

    val opposite: MazeDir
        get() = when (this) {
            NORTH -> SOUTH
            EAST -> WEST
            SOUTH -> NORTH
            WEST -> EAST
        }
}

/** Perfect spanning-tree maze: every cell is reachable and every pair has a unique shortest path. */
internal class MazeGrid(
    val cols: Int,
    val rows: Int,
    val passages: IntArray,
    val start: MazeCell,
    val goal: MazeCell,
) {
    fun index(col: Int, row: Int): Int = row * cols + col

    fun inBounds(col: Int, row: Int): Boolean = col in 0 until cols && row in 0 until rows

    fun isOpen(col: Int, row: Int, dir: MazeDir): Boolean =
        inBounds(col, row) && (passages[index(col, row)] and dir.bit) != 0

    fun canStep(from: MazeCell, dir: MazeDir): MazeCell? {
        if (!isOpen(from.col, from.row, dir)) return null
        val nc = from.col + dir.dc
        val nr = from.row + dir.dr
        return if (inBounds(nc, nr)) MazeCell(nc, nr) else null
    }

    /** If [target] lies in a straight unobstructed corridor from [from], return the step list. */
    fun straightLinePath(from: MazeCell, target: MazeCell): List<MazeCell>? {
        if (from == target) return null
        val dir = when {
            from.col == target.col && target.row < from.row -> MazeDir.NORTH
            from.col == target.col && target.row > from.row -> MazeDir.SOUTH
            from.row == target.row && target.col > from.col -> MazeDir.EAST
            from.row == target.row && target.col < from.col -> MazeDir.WEST
            else -> return null
        }
        val steps = mutableListOf<MazeCell>()
        var cur = from
        while (cur != target) {
            cur = canStep(cur, dir) ?: return null
            steps += cur
        }
        return steps
    }

    /** Shortest path from [from] to [goal] via BFS (always exists in a spanning-tree maze). */
    fun shortestPath(from: MazeCell): List<MazeCell> {
        val parent = HashMap<MazeCell, MazeCell?>()
        val queue = ArrayDeque<MazeCell>()
        parent[from] = null
        queue.add(from)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            if (cur == goal) break
            for (dir in MazeDir.entries) {
                val next = canStep(cur, dir) ?: continue
                if (next !in parent) {
                    parent[next] = cur
                    queue.add(next)
                }
            }
        }
        val path = mutableListOf<MazeCell>()
        var cur: MazeCell? = goal
        while (cur != null) {
            path += cur
            cur = parent[cur]
        }
        return path.reversed()
    }

    /** Advance a rolling ball `(bx, by)` in continuous cell coordinates with wall collision clamping. */
    fun stepBall(
        bx: Float,
        by: Float,
        vx: Float,
        vy: Float,
        ax: Float,
        ay: Float,
        dt: Float,
        radius: Float = 0.28f,
    ): FloatArray {
        val damping = 0.90f
        var nvx = ((vx + ax * dt) * damping).coerceIn(-4.2f, 4.2f)
        var nvy = ((vy + ay * dt) * damping).coerceIn(-4.2f, 4.2f)
        var nx = bx + nvx * dt
        var ny = by + nvy * dt

        val col = bx.toInt().coerceIn(0, cols - 1)
        val row = by.toInt().coerceIn(0, rows - 1)

        // Clamp against closed walls of the current cell
        if (!isOpen(col, row, MazeDir.WEST) && nx < col + radius) {
            nx = col + radius; nvx = max(0f, nvx)
        }
        if (!isOpen(col, row, MazeDir.EAST) && nx > col + 1f - radius) {
            nx = col + 1f - radius; nvx = min(0f, nvx)
        }
        if (!isOpen(col, row, MazeDir.NORTH) && ny < row + radius) {
            ny = row + radius; nvy = max(0f, nvy)
        }
        if (!isOpen(col, row, MazeDir.SOUTH) && ny > row + 1f - radius) {
            ny = row + 1f - radius; nvy = min(0f, nvy)
        }

        // Prevent corner clipping into perpendicular wall posts
        val fx = nx - col
        val fy = ny - row
        if (fx < radius && fy < radius && (!isOpen(col, row, MazeDir.WEST) || !isOpen(col, row, MazeDir.NORTH))) {
            if (abs(fx - radius) < abs(fy - radius)) nx = col + radius else ny = row + radius
        }
        if (fx > 1f - radius && fy < radius && (!isOpen(col, row, MazeDir.EAST) || !isOpen(col, row, MazeDir.NORTH))) {
            if (abs(1f - radius - fx) < abs(fy - radius)) nx = col + 1f - radius else ny = row + radius
        }
        if (fx < radius && fy > 1f - radius && (!isOpen(col, row, MazeDir.WEST) || !isOpen(col, row, MazeDir.SOUTH))) {
            if (abs(fx - radius) < abs(1f - radius - fy)) nx = col + radius else ny = row + 1f - radius
        }
        if (fx > 1f - radius && fy > 1f - radius && (!isOpen(col, row, MazeDir.EAST) || !isOpen(col, row, MazeDir.SOUTH))) {
            if (abs(1f - radius - fx) < abs(1f - radius - fy)) nx = col + 1f - radius else ny = row + 1f - radius
        }

        nx = nx.coerceIn(radius, cols - radius)
        ny = ny.coerceIn(radius, rows - radius)
        return floatArrayOf(nx, ny, nvx, nvy)
    }

    companion object {
        fun generate(cols: Int, rows: Int, random: Random): MazeGrid {
            val passages = IntArray(cols * rows)
            val visited = BooleanArray(cols * rows)
            val corners = listOf(
                MazeCell(0, 0) to MazeCell(cols - 1, rows - 1),
                MazeCell(cols - 1, 0) to MazeCell(0, rows - 1),
                MazeCell(0, rows - 1) to MazeCell(cols - 1, 0),
                MazeCell(cols - 1, rows - 1) to MazeCell(0, 0),
            )
            val (start, goal) = corners[random.nextInt(corners.size)]
            val stack = ArrayDeque<MazeCell>()
            visited[start.row * cols + start.col] = true
            stack.addLast(start)
            while (stack.isNotEmpty()) {
                val cur = stack.last()
                val neighbors = MazeDir.entries.mapNotNull { dir ->
                    val nc = cur.col + dir.dc
                    val nr = cur.row + dir.dr
                    if (nc in 0 until cols && nr in 0 until rows && !visited[nr * cols + nc]) {
                        dir to MazeCell(nc, nr)
                    } else null
                }
                if (neighbors.isEmpty()) {
                    stack.removeLast()
                } else {
                    val (dir, next) = neighbors[random.nextInt(neighbors.size)]
                    passages[cur.row * cols + cur.col] = passages[cur.row * cols + cur.col] or dir.bit
                    passages[next.row * cols + next.col] = passages[next.row * cols + next.col] or dir.opposite.bit
                    visited[next.row * cols + next.col] = true
                    stack.addLast(next)
                }
            }
            return MazeGrid(cols, rows, passages, start, goal)
        }
    }
}
