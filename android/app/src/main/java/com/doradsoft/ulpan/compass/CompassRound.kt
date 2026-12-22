package com.doradsoft.ulpan.compass

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.jigsaw.ShadowRound
import com.doradsoft.ulpan.jigsaw.dialLayout
import com.doradsoft.ulpan.jigsaw.dialSlot
import com.doradsoft.ulpan.jigsaw.puzzleArea
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

// Clockwise from north. Screen positions stay physical even in a Hebrew layout.
internal enum class Direction(val spoken: Reading) {
    NORTH(Reading("צ|פון", "tsa|fˈon")),
    NORTH_EAST(Reading("צ|פון מז|רח", "tsa|fˈon miz|ʁˈaχ")),
    EAST(Reading("מז|רח", "miz|ʁˈaχ")),
    SOUTH_EAST(Reading("ד|רום מז|רח", "da|ʁˈom miz|ʁˈaχ")),
    SOUTH(Reading("ד|רום", "da|ʁˈom")),
    SOUTH_WEST(Reading("ד|רום מ|ע|רב", "da|ʁˈom ma|ʔa|ʁˈav")),
    WEST(Reading("מ|ע|רב", "ma|ʔa|ʁˈav")),
    NORTH_WEST(Reading("צ|פון מ|ע|רב", "tsa|fˈon ma|ʔa|ʁˈav")),
}

private val positions = listOf("למעלה", "למעלה מימין", "מימין", "למטה מימין",
    "למטה", "למטה משמאל", "משמאל", "למעלה משמאל")

internal fun compassRounds(level: Difficulty, random: Random): List<CompassRound> {
    val all = Direction.entries
    val main = all.filter { it.ordinal % 2 == 0 }
    fun board(dial: List<Direction>, missing: List<Direction>, north: Int = 0) =
        CompassRound(dial, missing, north, random)
    return when (level) {
        Difficulty.LITTLE -> {
            val pairs = main.groupBy { it.ordinal % 4 }.values.shuffled(random)
            listOf(board(main, pairs[0]), board(main, pairs[1]),
                board(main, main - main.random(random)), board(main, main))
        }
        Difficulty.BIG -> listOf(
            board(main, main),
            board(all, all - main.toSet()),
            board(all, all - all.shuffled(random).take(2).toSet()),
            board(all, all, listOf(0, 2, 4, 6).random(random)),
        )
        Difficulty.TEEN -> (1..7).shuffled(random).take(4).map { board(all, all, it) }
        Difficulty.BABY -> error("Compass lessons start at LITTLE")
    }
}

internal class CompassRound(
    val dial: List<Direction>, val missing: List<Direction>, val north: Int, random: Random,
) : ShadowRound(missing.size, random, "compass") {
    override val question = Reading("אי|פה כל כי|וון ב|מצ|פן?", "ʔˈej|fo kol ki|vˈun ba|mats|pˈen")
    override val autoReadings = listOf(Reading("ה|חוד ה|א|דום מצ|בי|ע ל|צ|פון",
        "ha|χˈud ha|ʔa|dˈom mats|bˈi|a la|tsa|fˈon"))
    override val instruction = "גררו כל כיוון למקומו במצפן"
    override val selectedInstruction = "בחרו את המקום המתאים במצפן"
    override val source = "החוד האדום מצביע לצפון\n״יָמָּה וָקֵדְמָה וְצָפֹנָה וָנֶגְבָּה״ · בראשית כ״ח, י״ד"
    override val minimumHeight = 620.dp
    override val boardWidth = 1060.dp
    private val step = 8 / dial.size
    fun position(direction: Direction) = (north + direction.ordinal) % 8 / step
    override fun layout(width: Float, height: Float, dp: Float) =
        dialLayout(width, height, dp, missing.map(::position), dial.size)
    override fun pieceReading(id: Int) = missing[id].spoken
    override fun hintLabel(id: Int) = pieceReading(id)
    override fun placeName(id: Int) = positions[position(missing[id]) * step]

    @Composable
    override fun Background(modifier: Modifier) {
        BoxWithConstraints(modifier, contentAlignment = AbsoluteAlignment.TopLeft) {
            CompassFace(north, dial.size, positions[north], Modifier.fillMaxSize())
            val frame = Rect(Offset.Zero, Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()))
            for (direction in dial) if (direction !in missing) {
                val area = dialSlot(frame, position(direction), dial.size)
                DirectionCard(direction.spoken.text, CardStyle.GIVEN, puzzleArea(area))
            }
        }
    }

    @Composable
    override fun Piece(id: Int, selected: Boolean, modifier: Modifier) =
        DirectionCard(pieceReading(id).text, if (selected) CardStyle.SELECTED else CardStyle.LOOSE, modifier)

    @Composable
    override fun Shadow(id: Int, filled: Boolean, wrong: Boolean, hint: Boolean, modifier: Modifier) {
        val style = when {
            filled -> CardStyle.PLACED
            wrong -> CardStyle.ERROR
            hint -> CardStyle.HINT
            else -> CardStyle.EMPTY
        }
        DirectionCard(when (style) {
            CardStyle.EMPTY -> "?"
            CardStyle.ERROR -> "×"
            else -> pieceReading(id).text
        }, style, modifier)
    }
}
