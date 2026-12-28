package com.doradsoft.ulpan.boards

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.TimedHint
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

/** Each letter is a connected block. Transform the whole tiling before dealing the loose pieces. */
internal fun blockTemplates(level: Difficulty): List<String> = when (level) {
    Difficulty.LITTLE -> listOf(
        "AAB/ACB/CCB", "AAA/ABB/CCB", "AAB/AAB/CCC", "AAA/BBB/CCC", "ABB/AAB/ACC",
    )
    Difficulty.BIG -> listOf(
        "AABB/ACBB/DCCE/DDDE", "AAAB/CABB/CDDD/CCEE", "AABC/DABC/DDBC/DEEE",
        "ABBB/ACCB/ACCD/AEED", "AAAB/CAAB/CDDB/CDEE", "AABB/ACBB/ACCE/DDDE",
    )
    Difficulty.TEEN -> listOf(
        "AAABB/ACDBB/CCDEE/FDDGE/FFFGG", "AABBB/AAACB/DDECC/DFEGG/DFFFG",
        "AAABB/CDDEB/CDFEB/CFFEG/CCGGG", "AABBC/DAABC/DDEEC/FFGEC/FFGGG",
        "AABBB/ACDEB/ACDEE/FCDEG/FFDGG", "AABCC/ADBBC/DDEEF/DGEEF/GGGFF",
    )
    Difficulty.BABY -> error("Block models start at LITTLE")
}

internal enum class BlockShade(val label: String, val fill: Color) {
    SKY("תכלת", Color(0xFF52B7EC)), HONEY("צהוב", Color(0xFFFFC33A)), MOSS("ירוק", Color(0xFF87C44C)),
    BERRY("אדום", Color(0xFFF0636A)), VIOLET("סגול", Color(0xFFAE8CEF)), OCEAN("טורקיז", Color(0xFF34BCA6)),
    APRICOT("כתום", Color(0xFFFF914C)),
}

internal fun Collection<IntOffset>.relativeCells(): Set<IntOffset> {
    val origin = IntOffset(minOf { it.x }, minOf { it.y })
    return mapTo(linkedSetOf()) { it - origin }
}

internal fun Set<IntOffset>.quarterTurn() = map { IntOffset(-it.y, it.x) }.relativeCells()

internal data class ModelBlock(val shade: BlockShade, val target: Set<IntOffset>, val initial: Set<IntOffset>) {
    val solution = target.relativeCells()
}

internal fun blockModelsRounds(level: Difficulty, random: Random): List<Challenge> =
    blockTemplates(level).shuffled(random).take(4).map { blockModel(it, random) }

internal fun blockModel(template: String, random: Random): BlockModelsRound {
    val grid = template.split('/')
    val side = grid.size
    val mirror = random.nextBoolean()
    val turns = random.nextInt(4)
    val cells = mutableMapOf<Char, MutableSet<IntOffset>>()
    grid.forEachIndexed { row, line ->
        line.forEachIndexed { column, letter ->
            var cell = IntOffset(if (mirror) side - 1 - column else column, row)
            repeat(turns) { cell = IntOffset(side - 1 - cell.y, cell.x) }
            cells.getOrPut(letter) { linkedSetOf() }.add(cell)
        }
    }
    val palette = BlockShade.entries.shuffled(random)
    val targets = cells.values.toList()
    val shapes = targets.map { it.relativeCells() }
    // Guarantee an asymmetric block one clockwise turn away. A square would not teach rotation.
    val required = if (side == 3) null else shapes.indices.filter { index ->
        shapes[index].quarterTurn().quarterTurn() != shapes[index]
    }.random(random)
    val blocks = targets.mapIndexed { index, target ->
        val twist = when {
            index == required -> 3
            side == 5 -> random.nextInt(4)
            else -> 0
        }
        var shape = shapes[index]
        repeat(twist) { shape = shape.quarterTurn() }
        ModelBlock(palette[index], target, shape)
    }
    return BlockModelsRound(side, blocks, blocks.indices.shuffled(random))
}

internal class BlockModelsRound(val side: Int, val blocks: List<ModelBlock>, val tray: List<Int>) : Challenge {
    override val question = Reading("בנו כמו ב|ד|גם", "bnˈu kmˈo ba|dˈe|ɡem")
    override val hint = TimedHint(4600)
    override val varietyKey = blocks.joinToString { "${it.shade}:${it.target}:${it.initial}" }
    override fun minimumHeightFor(width: Dp) = if (width < 610.dp) 664.dp else 570.dp
    val colors = blocks.flatMap { block -> block.target.map { it to block.shade } }.toMap()
    var shapes by mutableStateOf(blocks.map { it.initial })
        private set
    var placed by mutableStateOf(emptySet<Int>())
        private set
    var chosen by mutableStateOf<Int?>(null)
        private set
    var miss by mutableStateOf<IntOffset?>(null)
        private set
    var attempts by mutableIntStateOf(0)
        private set

    override val progressValue get() = placed.size
    val guide get() = if (hint.visible) chosen ?: tray.firstOrNull { it !in placed } else null
    val needsTurn get() = guide?.let { shapes[it] != blocks[it].solution } == true
    override val source get() = when {
        needsTurn -> "סובבו את החלק המסומן עד שיתאים לדגם"
        chosen != null -> "געו במקום המתאים בלוח"
        else -> "גררו חלק אל הלוח או בחרו חלק ואז מקום"
    }

    fun select(id: Int) {
        if (id !in blocks.indices || id in placed) return
        miss = null
        chosen = id.takeUnless { chosen == id }
    }

    override fun onNumber(index: Int): Boolean? {
        tray.getOrNull(index)?.let(::select)
        return null
    }

    fun turn() {
        val id = chosen ?: return
        if (side == 3) return
        miss = null
        shapes = shapes.toMutableList().also { it[id] = it[id].quarterTurn() }
    }

    /** Any cell under the correctly oriented piece can be its handle. On a miss the
     * preview follows the grabbed square, without silently rotating the block. */
    fun footprint(id: Int, at: IntOffset, handle: IntOffset): Set<IntOffset> {
        val block = blocks[id]
        if (at in block.target && shapes[id] == block.solution) return block.target
        return shapes[id].mapTo(linkedSetOf()) { at + (it - handle) }
    }

    fun fits(id: Int, cells: Set<IntOffset>): Boolean = id !in placed &&
        cells.size == blocks[id].target.size && cells.relativeCells() == shapes[id] &&
        cells.all { colors[it] == blocks[id].shade }

    fun place(id: Int, at: IntOffset, handle: IntOffset = shapes[id].first()): Boolean? {
        if (id in placed || at !in colors) return null
        if (!fits(id, footprint(id, at, handle))) {
            chosen = id
            miss = at
            attempts++
            return false
        }
        hint.dismiss()
        miss = null
        chosen = null
        placed = placed + id
        return true.takeIf { placed.size == blocks.size }
    }

    fun clearMiss() { miss = null }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        BlockBoard(this, solved, answer)
    }
}
