package com.doradsoft.ulpan.boards

import com.doradsoft.ulpan.Difficulty
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.hypot
import kotlin.random.Random

/** Points and outlines are in board units, from the physical top left. */
internal data class MapPoint(val x: Float, val y: Float)
internal data class MapStation(val name: String, val at: MapPoint)
internal class MapPiece(val name: String, val label: MapPoint, val outline: List<MapPoint>, val stations: List<MapStation>) {
    val left = outline.minOf { it.x }
    val top = outline.minOf { it.y }
    val width = outline.maxOf { it.x } - left
    val height = outline.maxOf { it.y } - top

    operator fun contains(point: MapPoint): Boolean {
        var hit = false
        var b = outline.last()
        for (a in outline) {
            if ((a.y > point.y) != (b.y > point.y) && point.x < (b.x - a.x) * (point.y - a.y) / (b.y - a.y) + a.x) hit = !hit
            b = a
        }
        return hit
    }
}

/** An enlarged window over the sea, for the small regions of the center. */
internal data class MapLens(val x: Float, val y: Float, val w: Float, val h: Float, val zoom: Float, val dx: Float, val dy: Float) {
    operator fun contains(point: MapPoint) = point.x in x..x + w && point.y in y..y + h

    /** Whether a name fits in the lens. It is then written there, and not on the small map. */
    fun fits(name: String, at: MapPoint) =
        MapPoint((at.x - name.length) * zoom + dx, (at.y - 2) * zoom + dy) in this && MapPoint((at.x + name.length) * zoom + dx, (at.y + 2) * zoom + dy) in this
}

/** [puzzle] asks for the pieces of the map, and [stations] for the stations after it. */
internal class RegionBoard(val puzzle: String, val stations: String, val pieces: List<MapPiece>, val lens: MapLens?) {
    fun zoomAt(point: MapPoint) = if (lens != null && point in lens) lens.zoom else 1f

    /** The place on the map under a point of the board, which may be seen through the lens. */
    fun mapPoint(point: MapPoint) =
        if (lens != null && point in lens) MapPoint((point.x - lens.dx) / lens.zoom, (point.y - lens.dy) / lens.zoom) else point

    /** Towns that lie inside another region come last, and win. */
    fun regionAt(point: MapPoint): Int? = mapPoint(point).let { at -> pieces.indexOfLast { at in it } }.takeIf { it >= 0 }

    companion object {
        const val WIDTH = 360f
        const val HEIGHT = 490f
    }
}

internal data class MapCard(val name: String, val region: Int, val at: MapPoint? = null)

/** One board of a deal. Keep in sync with SwiftUI and the website. */
internal class MapDeal(
    val board: RegionBoard, val puzzle: Boolean, val question: String, val cards: List<MapCard>,
    /** Regions that are on the map from the start. */
    val ready: Set<Int>,
    /** Whether the empty places are outlined, and whether the stations wait on the map. */
    val outlined: Boolean, val dots: Boolean,
) {
    /**
     * Where a card lands. A puzzle piece snaps from nearby. Nothing happens in the sea
     * or on a region that is already in place, so neither counts as a mistake.
     */
    fun landing(placed: Collection<Int>, card: Int, point: MapPoint): Int? {
        val region = cards[card].region
        val under = board.regionAt(point)
        if (!puzzle || under == region) return under
        val at = board.mapPoint(point)
        val home = board.pieces[region].label
        if (hypot(at.x - home.x, at.y - home.y) * board.zoomAt(point) <= SNAP) return region
        return under?.takeIf { it !in ready && placed.none { i -> cards[i].region == it } }
    }

    companion object {
        /** A piece snaps when its middle is this close to its place, in board units. */
        const val SNAP = 20f
        /** How many cards wait beside the map at once. */
        const val HAND = 4
    }
}

internal class ServiceMap(data: JSONObject) {
    val country = board(data.getJSONObject("country"))
    /** The divisions of a large region, for the services that have them. */
    val districts = data.getJSONArray("districts").objects().map(::board)
    /** The same country with more stations, for the older levels. */
    val more = data.optJSONArray("more")?.objects().orEmpty().map(::board)
    val boards get() = listOf(country) + districts + more

    private fun JSONArray.objects() = List(length()) { getJSONObject(it) }
    private fun JSONArray.point(i: Int = 0) = MapPoint(getDouble(i).toFloat(), getDouble(i + 1).toFloat())

    private fun board(data: JSONObject) = RegionBoard(data.getString("puzzle"), data.getString("stations"), data.getJSONArray("pieces").objects().map { piece ->
        val line = piece.getJSONArray("outline")
        MapPiece(piece.getString("name"), piece.getJSONArray("label").point(), List(line.length() / 2) { line.point(it * 2) },
            piece.getJSONArray("stations").objects().map { MapStation(it.getString("name"), it.getJSONArray("at").point()) })
    }, data.optJSONObject("lens")?.let { lens ->
        fun value(key: String) = lens.getDouble(key).toFloat()
        MapLens(value("x"), value("y"), value("w"), value("h"), value("zoom"), value("dx"), value("dy"))
    })

    private fun puzzle(board: RegionBoard, level: Difficulty, random: Random): MapDeal {
        val order = board.pieces.indices.shuffled(random)
        val count = if (level == Difficulty.LITTLE) minOf(6, order.size) else order.size
        return MapDeal(board, true, board.puzzle, order.take(count).map { MapCard(board.pieces[it].name, it) },
            order.drop(count).toSet(), level != Difficulty.TEEN, false)
    }

    private fun stations(board: RegionBoard, level: Difficulty, random: Random): MapDeal {
        // Take one station of every region before a second one of any.
        val rows = board.pieces.mapIndexed { region, piece -> piece.stations.shuffled(random).map { MapCard(it.name, region, it.at) } }
            .shuffled(random)
        val all = (0 until rows.maxOf { it.size }).flatMap { i -> rows.mapNotNull { it.getOrNull(i) } }
        val count = when (level) {
            Difficulty.LITTLE -> 4
            Difficulty.TEEN -> 8
            else -> 6
        }
        return MapDeal(board, false, board.stations, all.take(count).shuffled(random), board.pieces.indices.toSet(), true,
            level == Difficulty.LITTLE)
    }

    /**
     * The whole country first. Where a service divides its large regions, the older levels go on
     * to one or two of them and put the stations there. Otherwise the stations go on the country,
     * and the older levels get its other stations too.
     */
    fun deal(level: Difficulty, random: Random): List<MapDeal> = buildList {
        add(puzzle(country, level, random))
        val parts = if (level == Difficulty.LITTLE) emptyList() else districts.shuffled(random).take(if (level == Difficulty.TEEN) 2 else 1)
        if (parts.isEmpty()) add(stations(country, level, random))
        for (part in parts) {
            add(puzzle(part, level, random))
            add(stations(part, level, random))
        }
        if (level != Difficulty.LITTLE) for (board in more) add(stations(board, level, random))
    }
}
