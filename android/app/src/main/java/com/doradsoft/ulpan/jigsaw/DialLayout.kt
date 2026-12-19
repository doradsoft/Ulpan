package com.doradsoft.ulpan.jigsaw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Measurements in board diameters. On a clock the closest diagonal neighbours are
// 0.418 × (cos 30° − cos 60°) ≈ 0.153 apart on both axes. Leave a visible gap.
private data class Dial(val radius: Float, val width: Float, val height: Float)

private fun dial(divisions: Int) = when (divisions) {
    12 -> Dial(.418f, .143f, .143f)
    8 -> Dial(.35f, .236f, .18f)
    4 -> Dial(.35f, .28f, .18f)
    else -> throw IllegalArgumentException("A clock or compass has 12, 8 or 4 positions")
}

/** Absolute screen coordinates. Index 0 is noon or north, increasing clockwise even in RTL. */
internal fun dialSlot(board: Rect, position: Int, divisions: Int): Rect {
    require(position in 0 until divisions)
    val spec = dial(divisions)
    val d = minOf(board.width, board.height)
    val angle = position * (2 * PI / divisions)
    val direction = Offset(sin(angle).toFloat(), -cos(angle).toFloat())
    val center = board.center + direction * (d * spec.radius)
    return Rect(center - Offset(d * spec.width / 2, d * spec.height / 2), Size(d * spec.width, d * spec.height))
}

/** Give every slot a permanent location, including any labels already supplied as clues.
 * Only the missing positions get drop targets, in the same order as the piece IDs. */
internal fun dialLayout(
    width: Float, height: Float, dp: Float, positions: List<Int>, divisions: Int,
): PuzzleLayout {
    val spec = dial(divisions)
    require(width > 0f && height > 0f && dp > 0f)
    require(positions.isNotEmpty() && positions.distinct().size == positions.size)
    val count = positions.size
    val side = width > height
    val long = maxOf(width, height)
    val short = minOf(width, height)
    val gap = minOf(10 * dp, short / 58)
    val aspect = if (divisions == 12) 1f else 1.65f
    val preferred = 48 * dp
    var bestTouch = -1f
    var best = -1f
    var columns = 1
    var card = 0f
    var diameter = 0f
    for (cols in 1..count) {
        val rows = (count + cols - 1) / cols
        val across = if (side) rows else cols
        val along = if (side) cols else rows
        val rackAcross = if (side) rows.toFloat() else cols * aspect
        val rackAlong = if (side) cols * aspect else rows.toFloat()
        val available = long - gap * (along + 1)
        // Solve for the largest common minimum height of both cards and targets.
        val limit = (short - gap * (across - 1)) / rackAcross
        val touch = minOf(preferred, short * spec.height, limit, available / (rackAlong + 1f / spec.height))
        val size = maxOf(touch, minOf(108 * dp, limit, (available - short) / rackAlong))
        val face = minOf(short, available - size * rackAlong)
        // Prioritise touch size up to 48dp, then the dial. For ties, prefer fuller trays.
        val score = face / short + .09f * size / short + .04f * count / (rows * cols)
        if (touch > bestTouch || touch == bestTouch && score > best) {
            bestTouch = touch
            best = score
            columns = cols
            card = size
            diameter = face
        }
    }
    val rows = (count + columns - 1) / columns
    val cardWidth = card * aspect
    val rackWidth = columns * (cardWidth + gap) - gap
    val rackHeight = rows * (card + gap) - gap
    val left = (width - diameter - if (side) rackWidth + 2 * gap else 0f) / 2
    val top = (height - diameter - if (side) 0f else rackHeight + 2 * gap) / 2
    val board = Rect(Offset(left, top), Size(diameter, diameter))
    val rackCenter = if (side) board.right + 2 * gap + rackWidth / 2 else width / 2
    val rackTop = if (side) (height - rackHeight) / 2 else board.bottom + 2 * gap
    val pockets = positions.indices.map { index ->
        val row = index / columns
        val inRow = minOf(columns, count - row * columns)
        val center = rackCenter + ((inRow - 1) * .5f - index % columns) * (cardWidth + gap)
        Rect(Offset(center - cardWidth / 2, rackTop + row * (card + gap)), Size(cardWidth, card))
    }
    return PuzzleLayout(board, pockets, positions.map { dialSlot(board, it, divisions) })
}
