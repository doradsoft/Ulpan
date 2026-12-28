package com.doradsoft.ulpan.boards

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.delay

@Composable
internal fun WordSearchScreen(home: () -> Unit, level: Difficulty) {
    val assets = LocalContext.current.assets
    val book = remember(assets) {
        assets.open("word_search.json").bufferedReader().use { WordSearchBook.parse(it.readText()) }
    }
    ChallengeRounds(Game.WORD_SEARCH, home, level, book::deal)
}

internal class WordSearchRound(val topic: String, val square: SearchSquare) : Challenge {
    override val question = Reading("מצ|או את ה|מי|לים", "mits|ʔˈu ʔˈet ha|mi|lˈim")
    override val readings = square.terms.map { it.reading }
    override val varietyKey = "$topic:${square.letters}"
    override val hint = TimedHint(4600)
    override val source = if (square.side == 9) "מימין לשמאל, מלמעלה למטה או באלכסון שמאלה ולמטה"
        else "מימין לשמאל או מלמעלה למטה"
    override fun minimumHeightFor(width: Dp) = if (width < 620.dp) 610.dp else 486.dp

    val found = mutableStateMapOf<Int, List<Int>>()
    override val progressValue get() = found.size
    val guide get() = if (hint.visible) square.terms.indices.firstOrNull { it !in found } else null
    var anchor by mutableStateOf<Int?>(null)
        private set
    var miss by mutableStateOf<List<Int>?>(null)
        private set
    private var attempts by mutableIntStateOf(0)

    /** A single tap anchors a selection. A drag supplies both ends in one gesture. */
    fun choose(last: Int, start: Int? = anchor): Boolean? {
        if (found.size == square.terms.size || last !in square.letters.indices) return null
        miss = null
        anchor = if (start == null) last else null
        if (start == null || start == last) return null
        val path = square.run(start, last)
        val id = path?.let(square::match)
        if (path == null || id == null) {
            miss = path ?: listOf(start, last)
            attempts++
            return false
        }
        if (id in found) return null
        found[id] = path
        hint.dismiss()
        return true.takeIf { found.size == square.terms.size }
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        LaunchedEffect(attempts) {
            if (miss != null) {
                delay(470)
                miss = null
            }
        }
        WordSearchBoard(this, reader, solved) { start, last ->
            val result = if (start == null) choose(last) else choose(last, start)
            if (result != null) answer(result)
        }
    }
}
