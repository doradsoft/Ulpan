package com.doradsoft.ulpan.boards

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import com.doradsoft.ulpan.Difficulty
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

internal const val PARALLELOGRAM = 6

/** Coordinates are physical, with positive y down the page. Mirror before rotating. */
internal fun orientedTan(vertices: List<IntOffset>, orientation: Int): List<IntOffset> {
    val points = vertices.map { vertex ->
        var point = if (orientation >= 4) IntOffset(-vertex.x, vertex.y) else vertex
        repeat(orientation % 4) { point = IntOffset(-point.y, point.x) }
        point
    }
    val topLeft = IntOffset(points.minOf { it.x }, points.minOf { it.y })
    return points.map { it - topLeft }
}

internal class TanPolygon(val vertices: List<IntOffset>) {
    val width = vertices.maxOf { it.x }
    val height = vertices.maxOf { it.y }
    // The seven pieces are triangles and parallelograms, so the vertex mean lies inside.
    val center = Offset(vertices.sumOf { it.x }.toFloat(), vertices.sumOf { it.y }.toFloat()) / vertices.size.toFloat()

    fun contains(point: Offset): Boolean {
        var inside = false
        var a = vertices.last()
        for (b in vertices) {
            if ((a.y > point.y) != (b.y > point.y) && point.x < a.x + (point.y - a.y) * (b.x - a.x) / (b.y - a.y)) {
                inside = !inside
            }
            a = b
        }
        return inside
    }

    // A grid cell splits along its diagonals. None of the four samples can lie on
    // a legal edge. Store in quarter-units so translation and overlap are exact.
    val regions: Set<IntOffset> = buildSet {
        val probes = listOf(IntOffset(2, 1), IntOffset(3, 2), IntOffset(2, 3), IntOffset(1, 2))
        for (x in 0 until width) for (y in 0 until height) for (probe in probes) {
            val sample = IntOffset(x * 4, y * 4) + probe
            if (this@TanPolygon.contains(Offset(sample.x / 4f, sample.y / 4f))) add(sample)
        }
    }

    fun at(origin: IntOffset): Set<IntOffset> {
        val shift = IntOffset(origin.x * 4, origin.y * 4)
        return regions.mapTo(hashSetOf()) { it + shift }
    }
}

internal data class TanPose(val origin: IntOffset?, val orientation: Int)
internal class TangramTarget(val name: String, val outline: TanPolygon, val example: List<TanPose>)

internal class Tangrams(shapes: List<List<IntOffset>>, val targets: List<TangramTarget>) {
    private val forms = shapes.map { corners -> List(8) { TanPolygon(orientedTan(corners, it)) } }

    fun form(id: Int, orientation: Int) = forms[id][orientation]

    /** Score only geometric coverage. The example is used for hints and the initial orientation. */
    fun covers(target: TangramTarget, poses: List<TanPose>): Boolean {
        if (poses.size != forms.size) return false
        val covered = hashSetOf<IntOffset>()
        for ((id, pose) in poses.withIndex()) {
            val samples = form(id, pose.orientation).at(pose.origin ?: return false)
            if (!samples.all { covered.add(it) }) return false
        }
        return covered == target.outline.regions
    }

    fun deal(level: Difficulty, random: Random): List<TangramRound> {
        val count = if (level == Difficulty.BIG) 3 else 4
        return targets.shuffled(random).take(count).map { TangramRound(this, it, level, random) }
    }

    companion object {
        fun parse(json: String): Tangrams {
            fun <T> JSONArray.rows(read: (JSONArray) -> T) = List(length()) { read(getJSONArray(it)) }
            fun JSONArray.point() = IntOffset(getInt(0), getInt(1))
            fun JSONArray.polygon() = rows { it.point() }
            val data = JSONObject(json)
            val shapes = data.getJSONArray("shapes").rows { it.polygon() }
            val entries = data.getJSONArray("targets")
            return Tangrams(shapes, List(entries.length()) { i ->
                val row = entries.getJSONObject(i)
                TangramTarget(row.getString("name"), TanPolygon(row.getJSONArray("outline").polygon()),
                    row.getJSONArray("solution").rows { TanPose(it.point(), it.getInt(2)) })
            })
        }
    }
}
