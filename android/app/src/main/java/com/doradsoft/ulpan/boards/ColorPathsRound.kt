package com.doradsoft.ulpan.boards

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

@Composable
internal fun ColorPathsScreen(home: () -> Unit, level: Difficulty) {
    val assets = LocalContext.current.assets
    val bank = remember(assets) {
        assets.open("color_paths.json").bufferedReader().use { ColorGrids.parse(it.readText()) }
    }
    ChallengeRounds(Game.COLOR_PATHS, home, level, bank::deal)
}

internal enum class PipeMark(val label: String, val color: Color) {
    STAR("כוכב כתום", Color(0xFFF08021)),
    DIAMOND("מעוין כחול", Color(0xFF2085D5)),
    PLUS("פלוס ירוק", Color(0xFF119770)),
    TRIANGLE("משולש סגול", Color(0xFF9052DC)),
    SQUARE("ריבוע ורוד", Color(0xFFDB3B70)),
}

internal class ColorPathsRound(val grid: ColorGrid, random: Random) : Challenge {
    val marks = PipeMark.entries.shuffled(random).take(grid.example.size)
    private val history = mutableStateListOf(grid.blank)
    private var preview by mutableStateOf<ColorLines?>(null)
    val lines get() = preview ?: history.last()
    val gaps get() = grid.gaps(lines)
    val canUndo get() = history.size > 1
    val guide get() = if (hint.visible) grid.hint(lines) else null
    val count get() = lines.routes.indices.count { grid.connected(it, lines.routes[it]) }

    override val question = Reading("חב|רו זו|גות ו|מל|או את ה|לו|ח", "χab|ʁˈu zu|ɡˈot u|mal|ʔˈu ʔˈet ha|lˈu|aχ")
    override val hint = TimedHint(4700)
    override val varietyKey = grid.example.joinToString { "${it.first()}-${it.last()}" }
    override val progressValue get() = count
    override val minimumHeight = 510.dp
    override val source: String get() = when {
        guide != null -> "דוגמה לשביל אחד. אפשר גם בדרך אחרת"
        gaps.isNotEmpty() -> "נותרו משבצות ריקות. שנו את השבילים כדי למלא אותן"
        count == marks.size -> "כל השבילים מחוברים!"
        else -> "גררו מסימן לסימן או געו במשבצות סמוכות"
    }

    private fun commit(next: ColorLines): Boolean {
        if (next == history.last() || grid.solved(history.last())) return false
        history.add(next)
        hint.dismiss()
        return grid.solved(next)
    }

    fun tap(cell: Int) = commit(grid.tap(lines, cell))

    // The whole gesture is one undo step, including an edit to a previously finished route.
    fun begin(cell: Int) {
        preview = grid.pick(history.last(), cell)
        if (preview != null) hint.dismiss()
    }

    fun visit(cell: Int) {
        val active = preview ?: return
        preview = grid.trace(active, cell)
    }

    fun end(): Boolean {
        val active = preview ?: return false
        preview = null
        return commit(grid.release(active))
    }

    fun cancel() {
        preview = null
    }

    fun undo() {
        cancel()
        hint.dismiss()
        if (canUndo) history.removeAt(history.lastIndex)
    }

    fun reset() {
        cancel()
        hint.dismiss()
        history.subList(1, history.size).clear()
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        ColorPathsBoard(this, solved) { answer(true) }
    }
}
