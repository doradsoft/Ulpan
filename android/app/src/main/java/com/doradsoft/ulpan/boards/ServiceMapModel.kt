package com.doradsoft.ulpan.boards

import com.doradsoft.ulpan.Difficulty
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.hypot
import kotlin.random.Random

/** Points and outlines are in board units, from the physical top left. */
internal data class MapPoint(val x: Float, val y: Float)
internal typealias MapRing = List<MapPoint>
/** A country has a [shape] for its card, in a square of 100 units. */
internal data class MapStation(val name: String, val at: MapPoint, val shape: List<MapRing> = emptyList())
/** The first of the [rings] is the outline. The others are islands, or holes for a country within this one. */
internal class MapPiece(
    val name: String, val label: MapPoint, val rings: List<MapRing>, val stations: List<MapStation>,
    /** Too small for a loose piece, so it is on the map from the start. */
    val fixed: Boolean = false,
) {
    val outline get() = rings.first()
    val left = rings.minOf { ring -> ring.minOf { it.x } }
    val top = rings.minOf { ring -> ring.minOf { it.y } }
    val width = rings.maxOf { ring -> ring.maxOf { it.x } } - left
    val height = rings.maxOf { ring -> ring.maxOf { it.y } } - top

    operator fun contains(point: MapPoint): Boolean {
        var hit = false
        for (ring in rings) {
            var b = ring.last()
            for (a in ring) {
                if ((a.y > point.y) != (b.y > point.y) && point.x < (b.x - a.x) * (point.y - a.y) / (b.y - a.y) + a.x) hit = !hit
                b = a
            }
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

/**
 * [puzzle] asks for the pieces of the map, and [stations] for the stations after it, if there are any.
 * [land] is without a name, and lies behind the pieces.
 */
internal class RegionBoard(
    val puzzle: String, val stations: String, val pieces: List<MapPiece>, val lens: MapLens?,
    val width: Float, val height: Float, val land: List<MapRing>,
    /** Whether the board is a part of the country, with land around it and not sea. */
    val inland: Boolean,
    /** The sea beside an inland board, behind the pieces. */
    val sea: List<MapRing> = emptyList(),
) {
    /** The map of the world, or of a continent. */
    val world get() = !inland && lens == null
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

internal data class MapCard(val name: String, val region: Int, val at: MapPoint? = null, val shape: List<MapRing> = emptyList())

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

    /** The cards beside the map. A new card takes the slot of the placed one, and the others stay where they are. */
    fun slots(placed: List<Int>): List<Int?> {
        val slots = MutableList(HAND) { it.takeIf(cards.indices::contains) }
        placed.forEachIndexed { i, card -> slots[slots.indexOf(card)] = (HAND + i).takeIf(cards.indices::contains) }
        return slots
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
    private fun JSONArray.ring() = List(length() / 2) { point(it * 2) }
    private fun JSONArray.rings() = List(length()) { getJSONArray(it).ring() }
    private fun JSONArray.point(i: Int = 0) = MapPoint(getDouble(i).toFloat(), getDouble(i + 1).toFloat())

    private fun board(data: JSONObject) = RegionBoard(data.getString("puzzle"), data.getString("stations"), data.getJSONArray("pieces").objects().map { piece ->
        MapPiece(piece.getString("name"), piece.getJSONArray("label").point(),
            listOf(piece.getJSONArray("outline").ring()) + piece.optJSONArray("islands")?.rings().orEmpty(),
            piece.getJSONArray("stations").objects().map {
                MapStation(it.getString("name"), it.getJSONArray("at").point(), it.optJSONArray("shape")?.rings().orEmpty())
            }, piece.optBoolean("fixed"))
    }, data.optJSONObject("lens")?.let { lens ->
        fun value(key: String) = lens.getDouble(key).toFloat()
        MapLens(value("x"), value("y"), value("w"), value("h"), value("zoom"), value("dx"), value("dy"))
    }, data.optJSONArray("size")?.getDouble(0)?.toFloat() ?: RegionBoard.WIDTH, data.optJSONArray("size")?.getDouble(1)?.toFloat() ?: RegionBoard.HEIGHT,
        data.optJSONArray("land")?.rings().orEmpty(), !data.has("lens") && !data.has("size"),
        data.optJSONArray("sea")?.rings().orEmpty())

    private fun puzzle(board: RegionBoard, level: Difficulty, random: Random): MapDeal {
        val (fixed, loose) = board.pieces.indices.partition { board.pieces[it].fixed }
        val order = loose.shuffled(random)
        val count = minOf(order.size, when {
            level == Difficulty.LITTLE -> 6
            // A continent has more countries than fit in one round. The others help to find the place.
            board.stations.isEmpty() -> if (level == Difficulty.BIG) 8 else 12
            else -> order.size
        })
        return MapDeal(board, true, board.puzzle, order.take(count).map { MapCard(board.pieces[it].name, it) },
            (order.drop(count) + fixed).toSet(), level != Difficulty.TEEN, false)
    }

    private fun stations(board: RegionBoard, level: Difficulty, random: Random): MapDeal {
        // Take one station of every region before a second one of any.
        val rows = board.pieces.mapIndexed { region, piece -> piece.stations.shuffled(random).map { MapCard(it.name, region, it.at, it.shape) } }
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

    /** The large regions of a deal. They are drawn before anything else, so the same [random] always gives the same ones. */
    fun parts(level: Difficulty, random: Random) =
        if (level == Difficulty.LITTLE) emptyList() else districts.shuffled(random).take(if (level == Difficulty.TEEN) 2 else 1)

    /**
     * The whole country first. Where a service divides its large regions, the older levels go on
     * to one or two of them and put the stations there. Otherwise the stations go on the country,
     * and the older levels get its other stations too. The countries always go on the world,
     * and the older levels go on to build one or two of the continents.
     */
    fun deal(level: Difficulty, random: Random): List<MapDeal> = buildList {
        val parts = parts(level, random)
        add(puzzle(country, level, random))
        if (parts.all { it.stations.isEmpty() }) add(stations(country, level, random))
        for (part in parts) {
            add(puzzle(part, level, random))
            if (part.stations.isNotEmpty()) add(stations(part, level, random))
        }
        if (level != Difficulty.LITTLE) for (board in more) add(stations(board, level, random))
    }
}
