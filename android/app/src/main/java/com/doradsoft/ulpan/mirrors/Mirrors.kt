package com.doradsoft.ulpan.mirrors

import androidx.compose.ui.geometry.Offset
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** A picture that is the same on both sides. Only its left half is used, and the other one is its mirror image. */
internal enum class Twin(val picture: String, val reading: Reading) {
    BUTTERFLY("butterfly", Reading("פר|פר", "paʁ|pˈaʁ")),
    BEAR("face_bear", Reading("דוב", "dˈov")),
    LION("face_lion", Reading("אר|יה", "ʔaʁ|jˈe")),
    RABBIT("face_rabbit", Reading("אר|נב", "ʔaʁ|nˈav")),
    MOUSE("face_mouse", Reading("עכ|בר", "ʔaχ|bˈaʁ")),
    FOX("face_fox", Reading("שו|על", "ʃu|ʔˈal")),
    FROG("frog", Reading("צפר|ד|ע", "tsfaʁ|dˈe|a")),
    OWL("owl", Reading("ינ|שוף", "jan|ʃˈuf")),
    CROWN("crown", Reading("כ|תר", "kˈe|teʁ")),
    FLOWER("flower", Reading("פ|רח", "pˈe|ʁaχ")),
}

/** A half that is offered: the mirror image of a left half, or a copy of it that was not turned. */
internal data class Piece(val twin: Twin, val mirrored: Boolean = true)

internal enum class Paint(val sign: Char, val color: Long, val reading: Reading) {
    RED('r', 0xFFE5533D, Reading("א|דום", "ʔa|dˈom")),
    ORANGE('o', 0xFFFF9A3D, Reading("כ|תום", "ka|tˈom")),
    YELLOW('y', 0xFFFFD24A, Reading("צ|הוב", "tsa|hˈov")),
    GREEN('g', 0xFF56B85F, Reading("י|רוק", "ja|ʁˈok")),
    BLUE('b', 0xFF3F97E0, Reading("כ|חול", "ka|χˈol")),
    PURPLE('p', 0xFFA06BD6, Reading("ס|גול", "se|ɡˈol")),
    BROWN('n', 0xFF9A6A45, Reading("חום", "χˈum")),
}

/** How the missing part follows from the part that is given. */
internal enum class Way { SIDE, WATER, SLANT, QUARTERS, HALF_TURN, THIRD_TURN }

/** A mosaic. Every cell has an outline, the paint it should have or null, and the given cell that it repeats. */
internal class Mosaic(val way: Way, val cells: List<List<Offset>>, val want: List<Paint?>, val twins: List<Int>, val mirrors: List<Pair<Offset, Offset>>) {
    val given get() = cells.indices.filter { twins[it] == it }
    val open get() = cells.indices.filter { twins[it] != it }
    val paints get() = Paint.entries.filter { it in want }
}

/** A mosaic of squares. [twin] tells for a column and a row which cell they repeat. */
internal fun squares(way: Way, rows: List<String>, twin: (Int, Int) -> Pair<Int, Int>): Mosaic {
    val high = rows.size
    val wide = rows[0].length
    val all = (0 until high).flatMap { y -> (0 until wide).map { x -> x to y } }
    val w = wide.toFloat()
    val h = high.toFloat()
    val upright = Offset(w / 2, 0f) to Offset(w / 2, h)
    val level = Offset(0f, h / 2) to Offset(w, h / 2)
    return Mosaic(
        way,
        all.map { (x, y) -> listOf(0 to 0, 1 to 0, 1 to 1, 0 to 1).map { (a, b) -> Offset((x + a).toFloat(), (y + b).toFloat()) } },
        all.map { (x, y) -> Paint.entries.firstOrNull { it.sign == rows[y][x] } },
        all.map { (x, y) -> twin(x, y).let { (a, b) -> b * wide + a } },
        when (way) {
            Way.SIDE -> listOf(upright)
            Way.WATER -> listOf(level)
            Way.SLANT -> listOf(if (twin(wide - 1, 0) == wide - 1 to 0 && twin(0, high - 1) == 0 to high - 1) Offset(0f, h) to Offset(w, 0f) else Offset.Zero to Offset(w, h))
            else -> listOf(upright, level)
        },
    )
}

/** Left halves. */
private val halves = listOf(
    listOf(".r.", "rrr", "rrr", ".rr", "..r"),
    listOf("..g", ".gg", "ggg", "..n", "..n"),
    listOf("bb.", "byb", "..b", "byb", "bb."),
    listOf("..r", ".rr", "rrr", "yyy", "yyb"),
    listOf("y.y", "yyy", "yry", "yyy"),
    listOf(".rr", "rry", "rrr", "..y", "..y"),
    listOf(".yy", "yby", "yyy", "yrr", ".yy"),
)

/** What stands above the water. */
private val shores = listOf(
    listOf("....r...", "...rry..", "..rrryy.", ".nnnnnn."),
    listOf("..r...g.", ".rrr.ggg", ".yyy.ggg", ".yby..n."),
    listOf("r......r", "p..rr..p", "pppppppp", "ppynnypp"),
    listOf(".yy.....", "oyb....y", ".yyyyyyy", "..yyyyy."),
    listOf("..r..r..", "..o..o..", ".yyyyyy.", "bbybbybb"),
)

/** The same on both sides of the diagonal that goes down to the right. */
private val slants = listOf(
    listOf("rryyb..", "rryyb..", "yyrrb..", "yyrrb..", "bbbb...", ".....n.", "......n"),
    listOf("rr.....", "rbbb...", ".bybb..", ".bbbbr.", "..bbbrr", "...rro.", "....r.y"),
    listOf("ooo....", "oobo...", "obooo..", ".oooop.", "..ooo.p", "...p...", "....p.."),
    listOf("oo.....", "oooo...", ".oooo..", ".oooog.", "..oogg.", "...ggg.", "......g"),
    listOf("ggg....", "gyggg..", "ggyggg.", ".ggygg.", ".gggyg.", "..gggy.", "......n"),
)

private fun side(random: Random, half: List<String>): Mosaic {
    val right = random.nextBoolean()
    return squares(Way.SIDE, half.map { it + it.reversed() }) { x, y -> (if (x < 3 == right) 5 - x else x) to y }
}

private fun water(shore: List<String>) = squares(Way.WATER, shore + shore.reversed()) { x, y -> x to if (y > 3) 7 - y else y }

private fun slant(random: Random, rows: List<String>): Mosaic {
    val flip = random.nextBoolean()
    val above = random.nextBoolean()
    return squares(Way.SLANT, if (flip) rows.map { it.reversed() } else rows) { x, y ->
        val column = if (flip) 6 - x else x
        val (a, b) = if (above == y > column) y to column else column to y
        (if (flip) 6 - a else a) to b
    }
}

/** A rug of four quarters. No paint fills a whole line in the middle, so that the lines never make a plain figure. */
private fun quarters(random: Random): Mosaic {
    val paints = Paint.entries.filter { it != Paint.BROWN }.shuffled(random).take(4)
    val quarter = generateSequence { List(3) { List(3) { paints.random(random) } } }.first { rows ->
        rows.flatten().distinct().size == 4 && rows[2].distinct().size > 1 && rows.map { it[2] }.distinct().size > 1 && rows != List(3) { y -> List(3) { x -> rows[x][y] } }
    }.map { row -> row.joinToString("") { it.sign.toString() } }
    val top = quarter.map { it + it.reversed() }
    return squares(Way.QUARTERS, top + top.reversed()) { x, y -> minOf(x, 5 - x) to minOf(y, 5 - y) }
}

/** A round window of three rings. A part of it is given, and it comes again and again on the way around. */
internal fun wheel(random: Random, turns: Int): Mosaic {
    val part = if (turns == 2) 4 else 3
    val count = part * turns
    val paints = Paint.entries.filter { it != Paint.BROWN }.shuffled(random).take(if (turns == 2) 3 else 4)
    // It is not its own mirror image, and neighbours in a ring differ.
    val rings = generateSequence { List(3) { List(part) { paints.random(random) } } }.first { rings ->
        rings.flatten().distinct().size == paints.size && rings.all { ring -> ring.indices.all { ring[it] != ring[(it + 1) % part] } } &&
            (0 until part).none { shift -> rings.all { ring -> ring.indices.all { ring[it] == ring[(shift + part - it) % part] } } }
    }
    fun at(r: Float, sector: Float) = Offset(sin(sector / count * 2 * PI.toFloat()), -cos(sector / count * 2 * PI.toFloat())) * r
    val all = (0 until 3).flatMap { ring -> (0 until count).map { ring to it } }
    return Mosaic(
        if (turns == 2) Way.HALF_TURN else Way.THIRD_TURN,
        all.map { (ring, sector) ->
            val inner = 0.16f + 0.28f * ring
            (0..6).map { at(inner + 0.28f, sector + it / 6f) } + (6 downTo 0).map { at(inner, sector + it / 6f) }
        },
        all.map { (ring, sector) -> rings[ring][sector % part] },
        all.map { (ring, sector) -> ring * count + sector % part },
        listOf(0, part).map { Offset.Zero to at(1.06f, it.toFloat()) },
    )
}

/** A paper that can be folded, inside a circle of radius 1. [axes] are the angles of its mirrors in degrees, from 0 up to 180. */
internal class Paper(val name: String, val outline: List<Offset>, val axes: List<Float>)

private fun around(angle: Float, r: Float = 1f) = Offset(cos(angle * PI.toFloat() / 180), sin(angle * PI.toFloat() / 180)) * r

/** [n] points on a circle, and points between them on a smaller one. */
private fun star(name: String, n: Int, inner: Float = 0f): Paper {
    val outline = (0 until n).flatMap { i -> listOfNotNull(around(-90f + 360f * i / n), if (inner > 0) around(-90f + 360f * (i + 0.5f) / n, inner) else null) }
    return Paper(name, outline, List(n) { (90f + 180f * it / n) % 180 }.sorted())
}

private fun paper(name: String, axes: List<Float>, vararg points: Double) = Paper(name, points.toList().chunked(2) { Offset(it[0].toFloat(), it[1].toFloat()) }, axes)

private val upright = listOf(90f)
private val both = listOf(0f, 90f)

/** With one mirror. */
private val folded = listOf(
    Paper("heart", (0 until 48).map { i ->
        val t = i / 48f * 2 * PI.toFloat()
        val s = sin(t)
        Offset(16 * s * s * s, -(13 * cos(t) - 5 * cos(2 * t) - 2 * cos(3 * t) - cos(4 * t))) / 17.5f
    }, upright),
    paper("arrow", upright, 0.0, -1.0, 0.75, -0.2, 0.3, -0.2, 0.3, 0.95, -0.3, 0.95, -0.3, -0.2, -0.75, -0.2),
    paper("triangle", upright, 0.0, -1.0, 0.55, 0.8, -0.55, 0.8),
    paper("trapezoid", upright, -0.4, -0.6, 0.4, -0.6, 0.85, 0.5, -0.85, 0.5),
    paper("kite", upright, 0.0, -0.95, 0.6, -0.35, 0.0, 0.95, -0.6, -0.35),
    Paper("half", (0..24).map { around(-180f + it * 7.5f, 0.95f) + Offset(0f, 0.4f) }, upright),
    paper("house", upright, 0.0, -0.95, 0.75, -0.2, 0.6, -0.2, 0.6, 0.75, -0.6, 0.75, -0.6, -0.2, -0.75, -0.2),
)

/** With some mirrors. */
private val many = listOf(
    star("three", 3), star("four", 4), star("five", 5), star("six", 6), star("star five", 5, 0.45f), star("star six", 6, 0.577f), star("star three", 3, 0.32f),
    paper("rectangle", both, -0.9, -0.5, 0.9, -0.5, 0.9, 0.5, -0.9, 0.5), paper("rhombus", both, 0.0, -0.95, 0.55, 0.0, 0.0, 0.95, -0.55, 0.0),
    Paper("ellipse", (0 until 36).map { around(it * 10f).let { point -> Offset(point.x * 0.95f, point.y * 0.55f) } }, both),
)

/** That look even, and have no mirror at all. */
private val none = listOf(
    paper("parallelogram", emptyList(), -0.95, 0.45, -0.35, -0.45, 0.95, -0.45, 0.35, 0.45),
    paper("letter", emptyList(), -0.75, -0.75, 0.35, -0.75, 0.35, 0.4, 0.75, 0.4, 0.75, 0.75, -0.35, 0.75, -0.35, -0.4, -0.75, -0.4),
    paper("lightning", emptyList(), 0.25, -0.95, -0.55, 0.15, -0.05, 0.15, -0.25, 0.95, 0.55, -0.2, 0.05, -0.2),
    paper("flag", emptyList(), -0.6, -0.9, 0.8, -0.5, -0.35, -0.1, -0.35, 0.95, -0.6, 0.95),
)

/** The paper lies turned. */
private fun turned(paper: Paper, by: Float): Paper {
    val x = around(by)
    return Paper("${paper.name}${by.toInt()}", paper.outline.map { Offset(it.x * x.x - it.y * x.y, it.x * x.y + it.y * x.x) }, paper.axes.map { (it + by + 360) % 180 })
}

/** How many degrees are between two mirrors. */
internal fun between(a: Float, b: Float) = abs(a - b).mod(180f).let { minOf(it, 180 - it) }

internal fun mirrorRounds(level: Difficulty, random: Random): List<Challenge> {
    fun fold(papers: List<Paper>, all: Boolean) = FoldRound(turned(papers.random(random), random.nextInt(24) * 15f), all, random.nextInt(12) * 15f + 7)
    return when (level) {
        Difficulty.BABY -> Twin.entries.shuffled(random).chunked(3).take(3).mapIndexed { i, (twin, other, third) ->
            HalfRound(twin, listOfNotNull(Piece(twin), Piece(other), if (i == 0) null else if (i == 1) Piece(third) else Piece(twin, false)).shuffled(random))
        }
        Difficulty.LITTLE -> halves.shuffled(random).take(3).map { PaintRound(side(random, it)) }
        Difficulty.BIG -> listOf(PaintRound(water(shores.random(random))), fold(folded.take(4), false), PaintRound(slant(random, slants.random(random))), fold(folded.drop(4), false))
        Difficulty.TEEN -> listOf(fold(many, true), PaintRound(quarters(random)), fold(none + none + folded, true), PaintRound(wheel(random, 2 + random.nextInt(2))))
    }
}
