package com.doradsoft.ulpan.boards

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.writing.rememberLetterNames

@Composable
internal fun ArrowCrosswordScreen(home: () -> Unit, level: Difficulty) {
    val assets = LocalContext.current.assets
    val bank = remember(assets) {
        assets.open("arrow_crossword.json").bufferedReader().use { ArrowCrosswords.parse(it.readText()) }
    }
    ChallengeRounds(Game.ARROW_CROSSWORD, home, level, bank::deal)
}

internal class ArrowCrosswordRound(val grid: ArrowGrid) : Challenge {
    override val question = Reading("הש|לי|מו את ה|תש|חץ", "haʃ|lˈi|mu ʔˈet ha|taʃ|χˈets")
    override val varietyKey = grid.entries.joinToString { it.word }
    override val acceptsText = true
    override val hint = TimedHint(3500)
    override fun minimumHeightFor(width: Dp) = if (width < 650.dp) 710.dp else 520.dp
    override val source = "בחרו הגדרה ומלאו את האותיות לפי החץ"

    val letters = mutableStateMapOf<Int, Char>()
    var chosen by mutableIntStateOf(0)
        private set
    var index by mutableIntStateOf(0)
        private set
    val cells get() = grid.runs[chosen]
    val focus get() = cells[index]
    val entry get() = grid.entries[chosen]
    val illustrated get() = grid.side == 6
    fun correct(cell: Int) = letters[cell] == grid.expected.getValue(cell)
    val solved get() = grid.expected.keys.all(::correct)
    override val progressValue get() = grid.runs.count { run -> run.all(::correct) }
    val guide: Int? get() {
        if (!hint.visible) return null
        if (!correct(focus)) return focus
        for (offset in grid.runs.indices) {
            grid.runs[(chosen + offset) % grid.runs.size].firstOrNull { !correct(it) }?.let { return it }
        }
        return null
    }

    fun selectClue(id: Int) {
        hint.dismiss()
        chosen = id
        index = cells.indexOfFirst { !correct(it) }.coerceAtLeast(0)
    }

    fun selectCell(cell: Int) {
        val choices = grid.owners.getOrNull(cell) ?: return
        if (choices.isEmpty()) return
        hint.dismiss()
        chosen = when {
            cell == focus && choices.size > 1 -> choices[(choices.indexOf(chosen) + 1) % choices.size]
            chosen in choices -> chosen
            else -> choices.first()
        }
        index = cells.indexOf(cell)
    }

    fun backspace(backwards: Boolean = true) {
        if (solved) return
        val slot = if (backwards && focus !in letters && index > 0) index - 1 else index
        if (cells[slot] !in letters) return
        hint.dismiss()
        index = slot
        letters.remove(focus)
    }

    private fun write(cell: Int, letter: Char, inserted: (Char) -> Unit) {
        val final = "ךםןףץ".getOrNull("כמנפצ".indexOf(letter))
        val value = if (final != null && final == grid.expected[cell]) final else letter
        if (letters.put(cell, value) != value) inserted(value)
    }

    fun enter(raw: String, inserted: (Char) -> Unit = {}): Boolean {
        if (solved) return false
        val input = raw.filter { it in 'א'..'ת' }
        if (input.isEmpty()) return false
        hint.dismiss()
        // A full pasted answer includes letters that are already shared with other words.
        val start = if (input.length == cells.size) 0 else index
        for ((i, letter) in input.withIndex()) {
            if (start + i >= cells.size) break
            index = start + i
            write(focus, letter, inserted)
        }
        if (correct(focus)) {
            for (offset in 1 until cells.size) {
                val next = (index + offset) % cells.size
                if (!correct(cells[next])) {
                    index = next
                    break
                }
            }
        }
        return solved
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val names = rememberLetterNames(hebrew = true)
        // The field's selected character is the active grid cell, including at a crossing.
        rememberSaveable(saver = Saver<ArrowCrosswordRound, IntArray>(
            save = { intArrayOf(chosen, index) + letters.flatMap { (cell, letter) -> listOf(cell, letter.code) } },
            restore = { values ->
                chosen = values[0]
                index = values[1]
                for (i in 2 until values.size step 2) letters[values[i]] = values[i + 1].toChar()
                this
            },
        )) { this }
        ArrowCrosswordBoard(this, solved) { raw ->
            val inserted = mutableListOf<Reading>()
            val finished = enter(raw) { inserted += names.getValue(it) }
            if (inserted.isNotEmpty()) reader.commit(inserted)
            if (finished) answer(true)
        }
    }
}
