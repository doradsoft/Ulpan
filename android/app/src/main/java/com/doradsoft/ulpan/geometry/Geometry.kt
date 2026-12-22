package com.doradsoft.ulpan.geometry

import androidx.compose.ui.geometry.Offset
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal fun direction(degrees: Float): Offset {
    val radians = degrees * PI / 180
    return Offset(cos(radians).toFloat(), sin(radians).toFloat())
}

internal fun Offset.heading() = (atan2(y, x) * 180 / PI).toFloat()

internal sealed interface Diagram

internal enum class AngleMark { NONE, HIGHLIGHT, RIGHT_SQUARE }

/** The first vertex is the apex. With two equal sides, both meet there. */
internal class Triangle(
    val vertices: List<Offset>,
    val equalSides: Int = 0,
    val angleMark: AngleMark = AngleMark.NONE,
) : Diagram {
    fun rotated(turn: Float) = Triangle(vertices.map { point ->
        direction(turn) * point.x + direction(turn + 90f) * point.y
    }, equalSides, angleMark)

    companion object {
        fun withAngle(
            degrees: Int,
            length: Float,
            turn: Float,
            highlight: Boolean = true,
            mirror: Boolean = false,
        ): Triangle {
            val start = 90f - degrees / 2f + turn
            val mark = when {
                highlight -> AngleMark.HIGHLIGHT
                degrees == 90 -> AngleMark.RIGHT_SQUARE
                else -> AngleMark.NONE
            }
            val first = direction(start) * if (mirror) length else 100f
            val second = direction(start + degrees) * if (mirror) 100f else length
            return Triangle(listOf(Offset.Zero, first, second), angleMark = mark)
        }
    }
}

internal class RayAngle(val degrees: Int, val turn: Float, val graduated: Boolean = false) : Diagram

// Four sectors at each crossing, clockwise from the rightward ray along the parallel.
// Sectors 0,1 at the first crossing and 6,7 at the second face into the strip.
internal enum class Relation(
    val title: Reading, val clue: Reading, val question: Reading, private val mask: Int,
) {
    ALTERNATE(
        Reading("מת|חל|פות", "mit|χal|fˈot"),
        Reading("בין ה|י|ש|רים, מ|צד|דים שו|נים", "bˈen ha|je|ʃa|ʁˈim, mi|tsda|dˈim ʃo|nˈim"),
        Reading("סמ|נו ז|ווית מת|ח|ל|פת עם ה|כתו|מה", "sam|nˈu za|vˈit mit|χa|lˈe|fet ʔim ha|ktu|mˈa"), 6),
    CORRESPONDING(
        Reading("מת|אי|מות", "mat|ʔi|mˈot"),
        Reading("ב|או|תו מ|קום ב|כל חי|תוך", "be|ʔo|tˈo ma|kˈom be|χˈol χi|tˈuχ"),
        Reading("סמ|נו ז|ווית מת|אי|מה ל|כתו|מה", "sam|nˈu za|vˈit mat|ʔi|mˈa la|ktu|mˈa"), 4),
    VERTICAL(
        Reading("קוד|קו|די|ות", "kod|ko|di|jˈot"),
        Reading("זו מול זו ב|או|תו חי|תוך", "zˈo mˈul zˈo be|ʔo|tˈo χi|tˈuχ"),
        Reading("סמ|נו ז|ווית קוד|קו|דית ל|כתו|מה", "sam|nˈu za|vˈit kod|ko|dˈit la|ktu|mˈa"), 2),
    SAME_SIDE(
        Reading("חד צד|די|ות", "χˈad tsda|di|jˈot"),
        Reading("בין ה|י|ש|רים, ב|או|תו צד", "bˈen ha|je|ʃa|ʁˈim, be|ʔo|tˈo tsˈad"),
        Reading("סמ|נו ז|ווית חד צד|דית עם ה|כתו|מה", "sam|nˈu za|vˈit χˈad tsda|dˈit ʔim ha|ktu|mˈa"), 7);

    // Bit 2 changes crossings, bit 1 takes the opposite sector, and 3 reflects across a parallel.
    fun partner(reference: Int): Int = reference xor mask
}

internal data class Sector(val center: Offset, val start: Float, val sweep: Float) {
    val badge = center + direction(start + sweep / 2) * 46f
    fun contains(point: Offset): Boolean {
        val delta = point - center
        return delta.getDistance() in 4f..63f && (delta.heading() - start + 720f) % 360f < sweep
    }
}

/** One coordinate system for the small matching cards, the large notebook and tap targets. */
internal class Crossings(val reference: Int, val turn: Float, val slant: Float) {
    private val along = direction(turn)
    private val across = direction(turn + slant)
    private val distance = 64f / sin(slant * PI / 180).toFloat()
    val parallels = List(2) { i ->
        val center = across * (if (i == 0) -distance else distance)
        (center - along * 104f) to (center + along * 104f)
    }
    val transversal = across * -147f to across * 147f
    val sectors = List(8) { index ->
        val center = across * (if (index < 4) -distance else distance)
        val start = turn + ((index % 4) / 2) * 180f
        if (index % 2 == 0) Sector(center, start, slant)
        else Sector(center, start + slant, 180f - slant)
    }
    fun hit(point: Offset): Int? = sectors.indices.firstOrNull { sectors[it].contains(point) }

    companion object {
        fun deal(level: Difficulty, random: Random, relation: Relation? = null): Crossings {
            val turn = when (level) {
                Difficulty.TEEN -> listOf(-90f, -74f, -16f, 16f, 74f, 90f).random(random)
                Difficulty.BIG -> listOf(0f, 0f, -16f, 16f, 90f).random(random)
                else -> 0f
            }
            val slant = listOf(62f, 72f, 108f, 118f).random(random)
            val refs = when (relation) {
                Relation.CORRESPONDING, Relation.VERTICAL -> (0..7).toList()
                else -> listOf(0, 1, 6, 7)
            }
            return Crossings(refs.random(random), turn, slant)
        }
    }
}

internal class PairDiagram(val lines: Crossings, val relation: Relation) : Diagram
