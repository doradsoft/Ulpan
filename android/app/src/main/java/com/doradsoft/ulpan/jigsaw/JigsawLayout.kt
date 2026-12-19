package com.doradsoft.ulpan.jigsaw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size

/** Keep the whole tray accessible while dragging, even on a short landscape display. */
internal class JigsawLayout(round: JigsawRound, width: Float, height: Float, padding: Float) : PuzzleGeometry {
    val board: Rect
    val tray: Rect
    override val places: List<Rect>
    override val pockets: List<Rect>
    val looseScale: Float

    init {
        val pad = minOf(padding, width / 16, height / 16)
        val aspect = round.scene.aspect
        // Work in fractions of the painting width. Allow space for two opposing tabs.
        val pieceWidth = 1f / round.columns
        val pieceHeight = 1f / (aspect * round.rows)
        val space = .68f * minOf(pieceWidth, pieceHeight)
        val cellWidth = pieceWidth + space
        val cellHeight = pieceHeight + space
        // Try every tray column count beside and below the board. Prefer a large
        // painting, but leave enough room to recognise and pick up each loose piece.
        var best = -1f
        var beside = false
        var across = 1
        var boardWidth = 0f
        var looseWidth = 0f
        for (side in listOf(true, false)) for (cols in 1..round.count) {
            val rows = (round.count + cols - 1) / cols
            val w = cols * cellWidth
            val h = rows * cellHeight
            val big = if (side) minOf(height * aspect, (width - 4 * pad) / (1f + .68f * w))
                else minOf(width, (height - 4 * pad) / (1f / aspect + .68f * h))
            val small = if (side) minOf(big, (width - 4 * pad - big) / w, (height - 2 * pad) / h)
                else minOf(big, (width - 2 * pad) / w, (height - 4 * pad - big / aspect) / h)
            val score = big * big * small * (.65f + .35f * round.count / (rows * cols))
            if (score > best) {
                best = score
                beside = side
                across = cols
                boardWidth = big
                looseWidth = small
            }
        }
        val rackWidth = across * cellWidth * looseWidth + 2 * pad
        val rackHeight = ((round.count + across - 1) / across) * cellHeight * looseWidth + 2 * pad
        val boardHeight = boardWidth / aspect
        val boardSize = Size(boardWidth, boardHeight)
        val rackSize = Size(rackWidth, rackHeight)
        if (beside) {
            val x = (width - rackWidth - boardWidth - 2 * pad) / 2
            tray = Rect(Offset(x, (height - rackHeight) / 2), rackSize)
            board = Rect(Offset(tray.right + 2 * pad, (height - boardHeight) / 2), boardSize)
        } else {
            val y = (height - rackHeight - boardHeight - 2 * pad) / 2
            board = Rect(Offset((width - boardWidth) / 2, y), boardSize)
            tray = Rect(Offset((width - rackWidth) / 2, board.bottom + 2 * pad), rackSize)
        }
        fun cells(box: Rect, inset: Float, cols: Int, w: Float, h: Float) = List(round.count) { index ->
            val x = box.left + inset + index % cols * w
            val y = box.top + inset + index / cols * h
            Rect(Offset(x, y), Size(w, h))
        }
        places = cells(board, 0f, round.columns, boardWidth * pieceWidth, boardWidth * pieceHeight)
        pockets = cells(tray, pad, across, cellWidth * looseWidth, cellHeight * looseWidth)
        looseScale = looseWidth / boardWidth
    }

    // Accept a drop on a protruding tab, even if it extends into the next cell.
    override fun dropAt(point: Offset, piece: Int): Int? {
        val target = places[piece]
        if (target.inflate(minOf(target.width, target.height) * .24f).contains(point)) return piece
        return places.indexOfFirst { it.contains(point) }.takeIf { it >= 0 }
    }
}
