package com.doradsoft.ulpan.jigsaw

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

internal class PuzzleLayout(
    val board: Rect,
    override val pockets: List<Rect>,
    override val places: List<Rect>,
) : PuzzleGeometry {
    init { require(pockets.size == places.size) }

    override fun dropAt(point: Offset, piece: Int): Int? {
        // A near miss in the gap is fine, but never steal a neighbouring target.
        val exact = places.indexOfFirst { it.contains(point) }
        if (exact >= 0) return exact
        val target = places[piece]
        return piece.takeIf { target.inflate(minOf(target.width, target.height) * .18f).contains(point) }
    }
}

/** Replace each shadow with its piece on a successful match. Map labels and silhouettes
 * supply different artwork and positions, while sharing input and saved progress with jigsaws. */
internal abstract class ShadowRound(
    final override val count: Int, random: Random, tag: String,
) : PuzzleRound<PuzzleLayout>(tag, hintMillis = 4200) {
    init { require(count in 2..31) }
    override val tray = (0 until count).shuffled(random).let { ids ->
        // With just two pieces, excluding the original order would always give away the match.
        if (count > 2 && ids.indices.all { ids[it] == it }) ids.reversed() else ids
    }
    abstract override fun pieceReading(id: Int): Reading
    override val readings by lazy { tray.map(::pieceReading) }

    @Composable abstract fun Background(modifier: Modifier)
    @Composable abstract fun Piece(id: Int, selected: Boolean, modifier: Modifier)
    @Composable abstract fun Shadow(id: Int, filled: Boolean, wrong: Boolean, hint: Boolean, modifier: Modifier)

    @Composable
    open fun Dragged(drag: Drag, pocket: Rect, destination: Rect) {
        val ghost = Rect(drag.at - Offset(pocket.width / 2f, pocket.height * .76f), pocket.size)
        Piece(drag.id, true, puzzleArea(ghost).clearAndSetSemantics {})
    }

    @Composable
    final override fun Art(layout: PuzzleLayout, placed: Int, chosen: Int?, miss: Int?, drag: Drag?) {
        Background(puzzleArea(layout.board))
        for ((id, rect) in layout.places.withIndex()) {
            Shadow(id, placed.hasPiece(id), miss == id, hint.visible, puzzleArea(rect))
        }
        for ((index, id) in tray.withIndex()) {
            if (!placed.hasPiece(id) && id != drag?.id) {
                Piece(id, chosen == id, puzzleArea(layout.pockets[index]))
            }
        }
        if (drag != null) {
            val pocket = layout.pockets[tray.indexOf(drag.id)]
            Dragged(drag, pocket, layout.places[drag.id])
        }
    }
}

/** Keep the labeled card in the tray. Only the artwork moves, at the board's scale. */
internal abstract class CutoutRound(count: Int, random: Random, tag: String) : ShadowRound(count, random, tag) {
    @Composable abstract fun Card(id: Int, selected: Boolean, lifted: Boolean, modifier: Modifier)
    @Composable abstract fun CutoutArt(id: Int, modifier: Modifier)

    @Composable
    final override fun Piece(id: Int, selected: Boolean, modifier: Modifier) =
        Card(id, selected, false, modifier)

    @Composable
    final override fun Dragged(drag: Drag, pocket: Rect, destination: Rect) {
        Card(drag.id, true, true, puzzleArea(pocket))
        val preview = destination.translate(drag.at - destination.center)
        CutoutArt(drag.id, puzzleArea(preview).clearAndSetSemantics { testTag = "$tag-cutout" })
    }
}
