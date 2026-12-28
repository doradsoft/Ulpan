package com.doradsoft.ulpan.boards

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

@Composable
internal fun ParkingScreen(home: () -> Unit, level: Difficulty) {
    val assets = LocalContext.current.assets
    val catalog = remember(assets) {
        assets.open("parking.json").bufferedReader().use { ParkingLots.parse(it.readText()) }
    }
    ChallengeRounds(Game.PARKING, home, level, catalog::deal)
}

internal class ParkingRound(val lot: ParkingLot) : Challenge {
    private val history = mutableStateListOf(lot.initial)
    val state get() = history.last()
    val canUndo get() = history.size > 1
    var selected by mutableIntStateOf(0)
        private set
    private var advice by mutableStateOf<ParkingMove?>(null)
    val guide get() = advice.takeIf { hint.visible }

    override val question = Reading("פ|נו ד|רך ל|מ|כו|נית ה|א|דו|מה", "pa|nˈu dˈe|ʁeχ la|me|χo|nˈit ha|ʔa|du|mˈa")
    override val hint = TimedHint(5500)
    override val minimumHeight = 530.dp
    override val varietyKey = lot.cars.joinToString()
    override val progressValue get() = history.size - 1
    override val source: String get() {
        val step = guide
        return when {
            lot.solved(state) -> "המכונית הגיעה ליציאה!"
            step != null -> {
                val direction = when {
                    lot.cars[step.id].vertical -> if (step.delta < 0) "למעלה" else "למטה"
                    else -> if (step.delta < 0) "שמאלה" else "ימינה"
                }
                val amount = if (abs(step.delta) == 1) "משבצת אחת" else "${abs(step.delta)} משבצות"
                "הזיזו את המכונית המסומנת $amount $direction"
            }
            else -> "גררו מכונית או בחרו בה ולחצו על חץ"
        }
    }

    fun select(id: Int) {
        if (id in lot.cars.indices && !lot.solved(state)) selected = id
    }

    private fun clearHint() {
        hint.dismiss()
        advice = null
    }

    fun slide(id: Int, delta: Int): Boolean {
        val next = lot.move(state, ParkingMove(id, delta))
        if (next == state) return false
        select(id)
        clearHint()
        history.add(next)
        return lot.solved(next)
    }

    fun undo() {
        if (!canUndo) return
        clearHint()
        history.removeAt(history.lastIndex)
    }

    fun restart() {
        clearHint()
        history.subList(1, history.size).clear()
        selected = 0
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val at = state
        LaunchedEffect(at, hint.visible) {
            advice = null
            if (hint.visible && !solved) {
                val step = withContext(Dispatchers.Default) { lot.shortest(at)?.firstOrNull() }
                if (step != null && at == state && hint.visible) {
                    advice = step
                    select(step.id)
                }
            }
        }
        ParkingBoard(this, solved) { answer(true) }
    }
}
