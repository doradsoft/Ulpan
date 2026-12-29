package com.doradsoft.ulpan.boards

import android.view.KeyEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

internal class WarehouseSession {
    var words by mutableStateOf(false)
    var arrow: ((WarehouseStep) -> Unit)? = null
}

@Composable
internal fun WarehouseScreen(home: () -> Unit, level: Difficulty, game: Game = Game.WAREHOUSE, equipment: List<Equipment> = emptyList()) {
    val assets = LocalContext.current.assets
    val catalog = remember(assets) {
        assets.open("warehouse.json").bufferedReader().use { Warehouses.parse(it.readText()) }
    }
    WarehouseGame(home, level, game) { age, random, session -> catalog.deal(age, random, session, equipment) }
}

@Composable
internal fun WarehouseGame(
    home: () -> Unit, level: Difficulty, game: Game = Game.WAREHOUSE, deal: (Difficulty, Random, WarehouseSession) -> List<WarehouseRound>,
) {
    val session = remember(level) { WarehouseSession() }
    Box(Modifier.fillMaxSize().onPreviewKeyEvent { event ->
        val key = event.nativeKeyEvent
        if (key.action != KeyEvent.ACTION_DOWN || key.isAltPressed || key.isCtrlPressed || key.isMetaPressed) {
            return@onPreviewKeyEvent false
        }
        val step = when (key.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> WarehouseStep.UP
            KeyEvent.KEYCODE_DPAD_DOWN -> WarehouseStep.DOWN
            KeyEvent.KEYCODE_DPAD_LEFT -> WarehouseStep.LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT -> WarehouseStep.RIGHT
            else -> return@onPreviewKeyEvent false
        }
        val move = session.arrow ?: return@onPreviewKeyEvent false
        if (key.repeatCount == 0) move(step)
        true
    }) {
        ChallengeRounds(game, home, level) { age, random -> deal(age, random, session) }
    }
}

internal class WarehouseRound(
    val map: WarehouseMap, val verse: WarehouseVerse?, private val session: WarehouseSession,
    val equipment: List<Equipment> = emptyList(),
) : Challenge {
    private val history = mutableStateListOf(map.initial)
    val position get() = history.last()
    val canUndo get() = history.size > 1
    val delivery = equipment.isNotEmpty()
    val holes = verse?.holes(map.count) ?: equipment.indices.toList()
    private val labels = if (verse == null) equipment.map { it.name } else holes.map { verse.words[it] }
    val wordMode get() = delivery || session.words
    val words get() = if (wordMode) labels else emptyList()
    private var suggestion by mutableStateOf<WarehouseStep?>(null)
    private var stuck by mutableStateOf(false)
    val guide get() = suggestion.takeIf { hint.visible }
    val suggestUndo get() = stuck && hint.visible

    override val question = if (delivery) Reading("דחפו כל ארגז למדף המתאים", "diχfˈu kˈol ʔaʁɡˈaz lamadˈaf hamatʔˈim")
        else Reading("דח|פו את ה|אר|ג|זים ל|מ|קום", "diχ|fˈu ʔˈet ha|ʔaʁ|ɡa|zˈim la|ma|kˈom")
    override val hint = TimedHint(5500)
    override val varietyKey = "${map.rows}:${map.initial}:${map.targets}"
    override val progressValue get() = history.size - 1
    override fun minimumHeightFor(width: Dp) = if (width < 600.dp) 635.dp else 610.dp
    override val source: String get() = when {
        suggestUndo -> "הדרך חסומה. בטלו מהלך ונסו דרך אחרת"
        guide != null -> "התקדמו צעד אחד ${guide?.label}"
        delivery && holes.indices.any(::mismatch) -> "הארגז באדום שייך למדף אחר"
        delivery -> "המספרים על הלוח מסמנים את המדפים במחסן הדמיוני"
        wordMode && holes.indices.any(::mismatch) -> "המילה שבאדום שייכת למקום אחר"
        wordMode -> "דחפו כל מילה למספר המתאים בקטע"
        else -> "הזיזו את המחסנאי ודחפו את הארגזים לסימנים"
    }

    fun atTarget(index: Int): String? = words.getOrNull(position.boxes.indexOf(map.targets[index]))
    fun mismatch(index: Int) = atTarget(index)?.let { it != labels[index] } == true

    private fun clearHint() {
        hint.dismiss()
        suggestion = null
        stuck = false
    }

    fun move(step: WarehouseStep): Boolean {
        if (map.solved(position, words)) return false
        val next = map.move(position, step) ?: return false
        clearHint()
        history.add(next)
        return map.solved(next, words)
    }

    fun undo() {
        if (!canUndo) return
        clearHint()
        history.removeAt(history.lastIndex)
    }

    fun reset() {
        clearHint()
        history.subList(1, history.size).clear()
    }

    fun choose(words: Boolean) {
        if (session.words == words) return
        reset()
        session.words = words
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val at = position
        val names = words
        LaunchedEffect(at, names, hint.visible) {
            suggestion = null
            stuck = false
            if (hint.visible && !solved) {
                val step = withContext(Dispatchers.Default) { map.nextStep(at, names) }
                if (at == position && hint.visible && names == words) {
                    suggestion = step
                    stuck = step == null
                }
            }
        }
        val reply by rememberUpdatedState(answer)
        fun walk(step: WarehouseStep) {
            if (!solved && move(step)) reply(true)
        }
        DisposableEffect(solved) {
            if (!solved) session.arrow = ::walk
            onDispose { session.arrow = null }
        }
        WarehouseBoard(this, solved, ::walk) { reader.preview(it) }
    }
}
