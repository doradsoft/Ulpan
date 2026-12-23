package com.doradsoft.ulpan.patterns

import com.doradsoft.ulpan.Difficulty
import kotlin.math.abs
import kotlin.random.Random

// ─────────────────────────────────────────────────────────────────────────────
// 1. CHESS (שחמט — strictly NO crosses anywhere, including King's crown!)
// ─────────────────────────────────────────────────────────────────────────────

internal enum class ChessPieceKind(val hebrewName: String) {
    KING("מלך"),
    QUEEN("מלכה"),
    ROOK("צריח"),
    BISHOP("רץ"),
    KNIGHT("פרש"),
    PAWN("רגלי"),
}

internal data class Square(val col: Int, val row: Int) {
    fun inBounds(): Boolean = col in 0..7 && row in 0..7
}

internal data class ChessPiece(val kind: ChessPieceKind, val white: Boolean, val at: Square)

internal data class ChessPuzzle(
    val pieces: List<ChessPiece>,
    val target: Square?, // Star destination on LITTLE, null for capture/mate puzzles
    val solutionFrom: Square,
    val solutionTo: Square,
    val clue: String,
) {
    fun pieceAt(sq: Square): ChessPiece? = pieces.firstOrNull { it.at == sq }

    fun legalMovesFrom(from: Square): List<Square> {
        val mover = pieceAt(from) ?: return emptyList()
        val result = mutableListOf<Square>()
        fun slide(dc: Int, dr: Int) {
            var c = from.col + dc
            var r = from.row + dr
            while (c in 0..7 && r in 0..7) {
                val sq = Square(c, r)
                val occ = pieceAt(sq)
                if (occ == null) {
                    result += sq
                } else {
                    if (occ.white != mover.white) result += sq
                    break
                }
                c += dc; r += dr
            }
        }
        when (mover.kind) {
            ChessPieceKind.ROOK -> { slide(1, 0); slide(-1, 0); slide(0, 1); slide(0, -1) }
            ChessPieceKind.BISHOP -> { slide(1, 1); slide(1, -1); slide(-1, 1); slide(-1, -1) }
            ChessPieceKind.QUEEN -> {
                slide(1, 0); slide(-1, 0); slide(0, 1); slide(0, -1)
                slide(1, 1); slide(1, -1); slide(-1, 1); slide(-1, -1)
            }
            ChessPieceKind.KNIGHT -> {
                for ((dc, dr) in listOf(1 to 2, 2 to 1, -1 to 2, -2 to 1, 1 to -2, 2 to -1, -1 to -2, -2 to -1)) {
                    val sq = Square(from.col + dc, from.row + dr)
                    if (sq.inBounds() && pieceAt(sq)?.white != mover.white) result += sq
                }
            }
            ChessPieceKind.KING -> {
                for (dc in -1..1) for (dr in -1..1) if (dc != 0 || dr != 0) {
                    val sq = Square(from.col + dc, from.row + dr)
                    if (sq.inBounds() && pieceAt(sq)?.white != mover.white) result += sq
                }
            }
            ChessPieceKind.PAWN -> {
                val dir = if (mover.white) -1 else 1
                val fwd = Square(from.col, from.row + dir)
                if (fwd.inBounds() && pieceAt(fwd) == null) result += fwd
                for (dc in listOf(-1, 1)) {
                    val diag = Square(from.col + dc, from.row + dir)
                    if (diag.inBounds() && pieceAt(diag)?.white == !mover.white) result += diag
                }
            }
        }
        return result
    }

    fun isSolution(from: Square, to: Square): Boolean = from == solutionFrom && to == solutionTo
}

internal fun dealChessPuzzles(level: Difficulty, random: Random): List<ChessPuzzle> {
    val pool: List<ChessPuzzle> = when (level) {
        Difficulty.BABY, Difficulty.LITTLE -> listOf(
            ChessPuzzle(
                listOf(ChessPiece(ChessPieceKind.ROOK, true, Square(1, 5))),
                Square(6, 5), Square(1, 5), Square(6, 5),
                "הצריח נע בקו ישר לאורך השורה או הטור",
            ),
            ChessPuzzle(
                listOf(ChessPiece(ChessPieceKind.BISHOP, true, Square(2, 6))),
                Square(6, 2), Square(2, 6), Square(6, 2),
                "הרץ נע באלכסון לאורך משבצות באותו צבע",
            ),
            ChessPuzzle(
                listOf(ChessPiece(ChessPieceKind.KNIGHT, true, Square(3, 5))),
                Square(4, 3), Square(3, 5), Square(4, 3),
                "הפרש קופץ בצורת האות ר׳ — שתי משבצות ואחת הצידה",
            ),
            ChessPuzzle(
                listOf(ChessPiece(ChessPieceKind.QUEEN, true, Square(1, 6))),
                Square(5, 2), Square(1, 6), Square(5, 2),
                "המלכה נעה ישר או באלכסון כמה משבצות שרוצים",
            ),
            ChessPuzzle(
                listOf(ChessPiece(ChessPieceKind.KING, true, Square(4, 4))),
                Square(5, 3), Square(4, 4), Square(5, 3),
                "המלך צועד משבצת אחת לכל כיוון",
            ),
            ChessPuzzle(
                listOf(ChessPiece(ChessPieceKind.PAWN, true, Square(4, 5))),
                Square(4, 4), Square(4, 5), Square(4, 4),
                "הרגלי מתקדם משבצת אחת קדימה",
            ),
            ChessPuzzle(
                listOf(ChessPiece(ChessPieceKind.ROOK, true, Square(5, 7))),
                Square(5, 1), Square(5, 7), Square(5, 1),
                "הצריח עולה ישר לאורך הטור",
            ),
        )
        Difficulty.BIG -> listOf(
            ChessPuzzle(
                listOf(
                    ChessPiece(ChessPieceKind.ROOK, true, Square(2, 6)),
                    ChessPiece(ChessPieceKind.KNIGHT, false, Square(2, 2)),
                    ChessPiece(ChessPieceKind.KING, true, Square(6, 7)),
                    ChessPiece(ChessPieceKind.KING, false, Square(7, 0)),
                ),
                null, Square(2, 6), Square(2, 2),
                "הכו עם הצריח את הפרש החשוף לאורך הטור",
            ),
            ChessPuzzle(
                listOf(
                    ChessPiece(ChessPieceKind.BISHOP, true, Square(1, 6)),
                    ChessPiece(ChessPieceKind.ROOK, false, Square(5, 2)),
                    ChessPiece(ChessPieceKind.KING, true, Square(6, 7)),
                    ChessPiece(ChessPieceKind.KING, false, Square(0, 0)),
                ),
                null, Square(1, 6), Square(5, 2),
                "הכו עם הרץ את הצריח באלכסון הפתוח",
            ),
            ChessPuzzle(
                listOf(
                    ChessPiece(ChessPieceKind.KNIGHT, true, Square(4, 5)),
                    ChessPiece(ChessPieceKind.QUEEN, false, Square(5, 3)),
                    ChessPiece(ChessPieceKind.KING, true, Square(6, 7)),
                    ChessPiece(ChessPieceKind.KING, false, Square(0, 0)),
                ),
                null, Square(4, 5), Square(5, 3),
                "קפצו עם הפרש כדי להכות את המלכה",
            ),
            ChessPuzzle(
                listOf(
                    ChessPiece(ChessPieceKind.PAWN, true, Square(3, 4)),
                    ChessPiece(ChessPieceKind.BISHOP, false, Square(4, 3)),
                    ChessPiece(ChessPieceKind.KING, true, Square(6, 7)),
                    ChessPiece(ChessPieceKind.KING, false, Square(0, 0)),
                ),
                null, Square(3, 4), Square(4, 3),
                "הרגלי מכה משבצת אחת באלכסון קדימה",
            ),
            ChessPuzzle(
                listOf(
                    ChessPiece(ChessPieceKind.QUEEN, true, Square(2, 5)),
                    ChessPiece(ChessPieceKind.ROOK, false, Square(6, 5)),
                    ChessPiece(ChessPieceKind.KING, true, Square(6, 7)),
                    ChessPiece(ChessPieceKind.KING, false, Square(0, 0)),
                ),
                null, Square(2, 5), Square(6, 5),
                "הכו עם המלכה את הצריח בשורה החמישית",
            ),
            ChessPuzzle(
                listOf(
                    ChessPiece(ChessPieceKind.KING, true, Square(4, 4)),
                    ChessPiece(ChessPieceKind.PAWN, false, Square(3, 3)),
                    ChessPiece(ChessPieceKind.KING, false, Square(7, 0)),
                ),
                null, Square(4, 4), Square(3, 3),
                "המלך יכול להכות כלי בלתי מוגן שצמוד אליו",
            ),
        )
        Difficulty.TEEN -> listOf(
            // Back-rank rook mate
            ChessPuzzle(
                listOf(
                    ChessPiece(ChessPieceKind.KING, false, Square(6, 0)),
                    ChessPiece(ChessPieceKind.PAWN, false, Square(5, 1)),
                    ChessPiece(ChessPieceKind.PAWN, false, Square(6, 1)),
                    ChessPiece(ChessPieceKind.PAWN, false, Square(7, 1)),
                    ChessPiece(ChessPieceKind.ROOK, true, Square(3, 5)),
                    ChessPiece(ChessPieceKind.KING, true, Square(6, 7)),
                ),
                null, Square(3, 5), Square(3, 0),
                "מט שורה אחורית — הצריח עולה לשורה העליונה",
            ),
            // Queen supported by King (kiss of death mate)
            ChessPuzzle(
                listOf(
                    ChessPiece(ChessPieceKind.KING, false, Square(4, 0)),
                    ChessPiece(ChessPieceKind.KING, true, Square(4, 2)),
                    ChessPiece(ChessPieceKind.QUEEN, true, Square(1, 1)),
                ),
                null, Square(1, 1), Square(4, 1),
                "מט בעזרת המלך — המלכה צמודה למלך היריב ומוגנת",
            ),
            // Two rooks ladder mate
            ChessPuzzle(
                listOf(
                    ChessPiece(ChessPieceKind.KING, false, Square(3, 0)),
                    ChessPiece(ChessPieceKind.ROOK, true, Square(7, 1)),
                    ChessPiece(ChessPieceKind.ROOK, true, Square(0, 5)),
                    ChessPiece(ChessPieceKind.KING, true, Square(6, 7)),
                ),
                null, Square(0, 5), Square(0, 0),
                "מט מדרגות בשני צריחים — צריח אחד סוגר את השורה השנייה והשני נותן מט",
            ),
            // Smothered knight mate
            ChessPuzzle(
                listOf(
                    ChessPiece(ChessPieceKind.KING, false, Square(7, 0)),
                    ChessPiece(ChessPieceKind.ROOK, false, Square(6, 0)),
                    ChessPiece(ChessPieceKind.PAWN, false, Square(6, 1)),
                    ChessPiece(ChessPieceKind.PAWN, false, Square(7, 1)),
                    ChessPiece(ChessPieceKind.KNIGHT, true, Square(4, 3)),
                    ChessPiece(ChessPieceKind.KING, true, Square(6, 7)),
                ),
                null, Square(4, 3), Square(5, 1),
                "מט חנק — הפרש נותן שח למלך שחסום בכליו",
            ),
            // Queen + Bishop battery mate
            ChessPuzzle(
                listOf(
                    ChessPiece(ChessPieceKind.KING, false, Square(6, 0)),
                    ChessPiece(ChessPieceKind.PAWN, false, Square(5, 1)),
                    ChessPiece(ChessPieceKind.PAWN, false, Square(7, 1)),
                    ChessPiece(ChessPieceKind.BISHOP, true, Square(3, 4)),
                    ChessPiece(ChessPieceKind.QUEEN, true, Square(6, 4)),
                    ChessPiece(ChessPieceKind.KING, true, Square(6, 7)),
                ),
                null, Square(6, 4), Square(6, 1),
                "המלכה עולה למשבצת המוגנת על ידי הרץ ונותנת מט",
            ),
            // Back-rank Queen mate
            ChessPuzzle(
                listOf(
                    ChessPiece(ChessPieceKind.KING, false, Square(1, 0)),
                    ChessPiece(ChessPieceKind.PAWN, false, Square(0, 1)),
                    ChessPiece(ChessPieceKind.PAWN, false, Square(1, 1)),
                    ChessPiece(ChessPieceKind.PAWN, false, Square(2, 1)),
                    ChessPiece(ChessPieceKind.QUEEN, true, Square(5, 4)),
                    ChessPiece(ChessPieceKind.KING, true, Square(6, 7)),
                ),
                null, Square(5, 4), Square(5, 0),
                "המלכה תוקפת את השורה האחורית למט מיידי",
            ),
        )
    }
    return pool.shuffled(random).take(5).map { puzzle ->
        // Randomly mirror horizontally on 50% of deals for extra visual freshness!
        if (random.nextBoolean()) {
            fun flip(sq: Square) = Square(7 - sq.col, sq.row)
            ChessPuzzle(
                pieces = puzzle.pieces.map { it.copy(at = flip(it.at)) },
                target = puzzle.target?.let(::flip),
                solutionFrom = flip(puzzle.solutionFrom),
                solutionTo = flip(puzzle.solutionTo),
                clue = puzzle.clue,
            )
        } else puzzle
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2. CHECKERS (דמקה)
// ─────────────────────────────────────────────────────────────────────────────

internal data class CheckerPiece(val at: Square, val white: Boolean, val king: Boolean = false)

internal data class CheckersPuzzle(
    val initial: List<CheckerPiece>,
    val clue: String,
)

internal fun checkerCapturesFrom(pieces: List<CheckerPiece>, from: Square): List<Pair<Square, Square>> {
    val mover = pieces.firstOrNull { it.at == from } ?: return emptyList()
    val dirs = if (mover.king) listOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1)
    else if (mover.white) listOf(-1 to -1, 1 to -1)
    else listOf(-1 to 1, 1 to 1)
    val result = mutableListOf<Pair<Square, Square>>()
    for ((dc, dr) in dirs) {
        val mid = Square(from.col + dc, from.row + dr)
        val land = Square(from.col + dc * 2, from.row + dr * 2)
        if (land.inBounds() &&
            pieces.any { it.at == mid && it.white != mover.white } &&
            pieces.none { it.at == land }
        ) {
            result += land to mid
        }
    }
    return result
}

internal fun dealCheckersPuzzles(level: Difficulty, random: Random): List<CheckersPuzzle> {
    val pool = when (level) {
        Difficulty.BABY, Difficulty.LITTLE -> listOf(
            CheckersPuzzle(
                listOf(CheckerPiece(Square(2, 5), true), CheckerPiece(Square(3, 4), false)),
                "קפצו באלכסון מעל הכלי האדום כדי להכות אותו",
            ),
            CheckersPuzzle(
                listOf(CheckerPiece(Square(5, 6), true), CheckerPiece(Square(4, 5), false)),
                "דלגו משבצת אחת באלכסון מעל היריב",
            ),
            CheckersPuzzle(
                listOf(CheckerPiece(Square(3, 4), true), CheckerPiece(Square(4, 3), false)),
                "בחרו את הכלי וקפצו מעל היריב באלכסון",
            ),
            CheckersPuzzle(
                listOf(CheckerPiece(Square(4, 5), true), CheckerPiece(Square(3, 4), false)),
                "הכאה באלכסון קדימה מעל היריב",
            ),
            CheckersPuzzle(
                listOf(CheckerPiece(Square(1, 6), true), CheckerPiece(Square(2, 5), false)),
                "דלגו מעל הכלי האדום למשבצת הפנויה שמאחוריו",
            ),
        )
        Difficulty.BIG -> listOf(
            // Double jump!
            CheckersPuzzle(
                listOf(
                    CheckerPiece(Square(1, 6), true),
                    CheckerPiece(Square(2, 5), false),
                    CheckerPiece(Square(4, 3), false),
                ),
                "הכאה כפולה — המשיכו לקפוץ באותו כלי",
            ),
            CheckersPuzzle(
                listOf(
                    CheckerPiece(Square(5, 6), true),
                    CheckerPiece(Square(4, 5), false),
                    CheckerPiece(Square(2, 3), false),
                ),
                "בצעו שתי הכאות רצופות באלכסון",
            ),
            CheckersPuzzle(
                listOf(
                    CheckerPiece(Square(2, 5), true),
                    CheckerPiece(Square(3, 4), false),
                    CheckerPiece(Square(3, 2), false),
                ),
                "קפצו ימינה ואחר כך שמאלה בהכאה כפולה",
            ),
            CheckersPuzzle(
                listOf(
                    CheckerPiece(Square(4, 5), true),
                    CheckerPiece(Square(3, 4), false),
                    CheckerPiece(Square(3, 2), false),
                ),
                "שתי הכאות ברצף עד השורה העליונה להכתרה למלכה",
            ),
            CheckersPuzzle(
                listOf(
                    CheckerPiece(Square(3, 6), true),
                    CheckerPiece(Square(4, 5), false),
                    CheckerPiece(Square(4, 3), false),
                ),
                "קפצו מעל שני הכלים בזיגזג",
            ),
        )
        Difficulty.TEEN -> listOf(
            // Triple jump + king backwards capture!
            CheckersPuzzle(
                listOf(
                    CheckerPiece(Square(1, 6), true),
                    CheckerPiece(Square(2, 5), false),
                    CheckerPiece(Square(4, 3), false),
                    CheckerPiece(Square(4, 1), false),
                ),
                "הכאה משולשת עד להכתרה בשורה העליונה",
            ),
            CheckersPuzzle(
                listOf(
                    CheckerPiece(Square(2, 1), true, king = true),
                    CheckerPiece(Square(3, 2), false),
                    CheckerPiece(Square(5, 4), false),
                    CheckerPiece(Square(5, 6), false),
                ),
                "מלכה יכולה להכות גם אחורה וגם קדימה — נקו את כל הכלים",
            ),
            CheckersPuzzle(
                listOf(
                    CheckerPiece(Square(6, 1), true, king = true),
                    CheckerPiece(Square(5, 2), false),
                    CheckerPiece(Square(3, 4), false),
                    CheckerPiece(Square(3, 6), false),
                ),
                "שרשרת של שלוש הכאות עם המלכה",
            ),
            CheckersPuzzle(
                listOf(
                    CheckerPiece(Square(5, 6), true),
                    CheckerPiece(Square(4, 5), false),
                    CheckerPiece(Square(2, 3), false),
                    CheckerPiece(Square(2, 1), false),
                ),
                "שלוש קפיצות רצופות באלכסון",
            ),
            CheckersPuzzle(
                listOf(
                    CheckerPiece(Square(1, 2), true, king = true),
                    CheckerPiece(Square(2, 3), false),
                    CheckerPiece(Square(4, 5), false),
                    CheckerPiece(Square(6, 5), false),
                ),
                "המלכה קופצת מטה ומעלה כדי לאסוף את שלושת הכלים",
            ),
        )
    }
    return pool.shuffled(random).take(5).map { p ->
        if (random.nextBoolean()) {
            CheckersPuzzle(p.initial.map { it.copy(at = Square(7 - it.at.col, it.at.row)) }, p.clue)
        } else p
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 3. PEG SOLITAIRE (מחשבת — classic 7x7 33-hole board, reverse-jump guaranteed solvable)
// ─────────────────────────────────────────────────────────────────────────────

internal data class PegJump(val from: Square, val over: Square, val to: Square)

internal object PegBoard {
    fun isValidHole(col: Int, row: Int): Boolean {
        if (col !in 0..6 || row !in 0..6) return false
        val inCorner = (col < 2 || col > 4) && (row < 2 || row > 4)
        return !inCorner
    }

    val allHoles: List<Square> = buildList {
        for (r in 0..6) for (c in 0..6) if (isValidHole(c, r)) add(Square(c, r))
    }

    fun validJumps(pegs: Set<Square>): List<PegJump> {
        val result = mutableListOf<PegJump>()
        for (from in pegs) {
            for ((dc, dr) in listOf(0 to -1, 1 to 0, 0 to 1, -1 to 0)) {
                val over = Square(from.col + dc, from.row + dr)
                val to = Square(from.col + dc * 2, from.row + dr * 2)
                if (isValidHole(to.col, to.row) && over in pegs && to !in pegs) {
                    result += PegJump(from, over, to)
                }
            }
        }
        return result
    }

    /** Generates a guaranteed-solvable Peg Solitaire puzzle by reverse-jumping from 1 peg. */
    fun generate(targetPegs: Int, random: Random): Pair<Set<Square>, List<PegJump>> {
        val pegs = linkedSetOf(Square(3, 3))
        val solutionReverse = mutableListOf<PegJump>()
        var attempts = 0
        while (pegs.size < targetPegs && attempts < 200) {
            attempts++
            val candidates = mutableListOf<PegJump>()
            for (land in pegs) {
                for ((dc, dr) in listOf(0 to -1, 1 to 0, 0 to 1, -1 to 0)) {
                    val over = Square(land.col + dc, land.row + dr)
                    val from = Square(land.col + dc * 2, land.row + dr * 2)
                    if (isValidHole(over.col, over.row) && isValidHole(from.col, from.row) &&
                        over !in pegs && from !in pegs
                    ) {
                        candidates += PegJump(from, over, land)
                    }
                }
            }
            if (candidates.isEmpty()) break
            val chosen = candidates[random.nextInt(candidates.size)]
            pegs.remove(chosen.to)
            pegs.add(chosen.from)
            pegs.add(chosen.over)
            solutionReverse += chosen
        }
        return pegs.toSet() to solutionReverse.reversed()
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 4. SUDOKU (סודוקו — 4x4 LITTLE, 6x6 BIG, 9x9 TEEN with randomized permutations)
// ─────────────────────────────────────────────────────────────────────────────

internal data class SudokuPuzzle(
    val size: Int,
    val boxCols: Int,
    val boxRows: Int,
    val solution: IntArray,
    val givens: IntArray, // 0 = empty cell to fill
) {
    fun valueAt(col: Int, row: Int): Int = solution[row * size + col]
    fun givenAt(col: Int, row: Int): Int = givens[row * size + col]
}

private val base4 = intArrayOf(
    1, 2, 3, 4,
    3, 4, 1, 2,
    2, 1, 4, 3,
    4, 3, 2, 1,
)

private val base6 = intArrayOf(
    1, 2, 3, 4, 5, 6,
    4, 5, 6, 1, 2, 3,
    2, 3, 1, 5, 6, 4,
    5, 6, 4, 2, 3, 1,
    3, 1, 2, 6, 4, 5,
    6, 4, 5, 3, 1, 2,
)

private val base9 = intArrayOf(
    5, 3, 4, 6, 7, 8, 9, 1, 2,
    6, 7, 2, 1, 9, 5, 3, 4, 8,
    1, 9, 8, 3, 4, 2, 5, 6, 7,
    8, 5, 9, 7, 6, 1, 4, 2, 3,
    4, 2, 6, 8, 5, 3, 7, 9, 1,
    7, 1, 3, 9, 2, 4, 8, 5, 6,
    9, 6, 1, 5, 3, 7, 2, 8, 4,
    2, 8, 7, 4, 1, 9, 6, 3, 5,
    3, 4, 5, 2, 8, 6, 1, 7, 9,
)

internal fun generateSudoku(level: Difficulty, random: Random): SudokuPuzzle {
    val (size, boxCols, boxRows, base, blanks) = when (level) {
        Difficulty.BABY, Difficulty.LITTLE -> arrayOf(4, 2, 2, base4, 5)
        Difficulty.BIG -> arrayOf(6, 3, 2, base6, 10)
        Difficulty.TEEN -> arrayOf(9, 3, 3, base9, 18)
    }
    val n = size as Int
    val bc = boxCols as Int
    val br = boxRows as Int
    val src = base as IntArray
    val emptyCount = blanks as Int

    // Permute digits 1..n, permute rows inside bands, permute cols inside stacks, permute bands & stacks!
    val digits = (1..n).shuffled(random)
    val rowOrder = (0 until n / br).shuffled(random).flatMap { band ->
        (0 until br).shuffled(random).map { band * br + it }
    }
    val colOrder = (0 until n / bc).shuffled(random).flatMap { stack ->
        (0 until bc).shuffled(random).map { stack * bc + it }
    }
    val sol = IntArray(n * n)
    for (r in 0 until n) for (c in 0 until n) {
        sol[r * n + c] = digits[src[rowOrder[r] * n + colOrder[c]] - 1]
    }
    val givens = sol.copyOf()
    val indices = (0 until n * n).shuffled(random).take(emptyCount)
    for (i in indices) givens[i] = 0
    return SudokuPuzzle(n, bc, br, sol, givens)
}
