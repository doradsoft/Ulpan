package com.doradsoft.ulpan.boards

import androidx.compose.runtime.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.TimedHint
import com.doradsoft.ulpan.addition.numberReading
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading

internal class MagicTriangleRound(val triangle: MagicTriangle, val tray: List<Int>) : Challenge {
    override val question = Reading("הש|וו את סכו|מי ה|צל|עות", "haʃ|vˈu ʔˈet sχu|mˈej ha|tsla|ʔˈot")
    override val readings = triangle.numbers.map(::numberReading)
    override val hint = TimedHint(4800)
    override val varietyKey = tray.joinToString()
    override fun minimumHeightFor(width: Dp) = if (width < 625.dp) 666.dp else 542.dp

    private val history = mutableStateListOf(List(triangle.count) { 0 })
    val slots get() = history.last()
    val totals get() = triangle.totals(slots)
    val full get() = 0 !in slots
    val canUndo get() = history.size > 1 && !complete
    override val progressValue get() = history.size - 1
    var selected by mutableStateOf<Int?>(null)
        private set
    var rejected by mutableStateOf(false)
        private set
    var complete by mutableStateOf(false)
        private set
    val guide by derivedStateOf { if (hint.visible) triangle.hint(slots, selected) else null }
    override val source: String get() = when {
        guide?.compatible == false -> "הנה מהלך לדוגמה. אפשר להזיז גם מספרים שכבר מונחים"
        guide != null -> "העבירו את המספר המסומן למקום המודגש"
        full -> "בדקו אם הסכומים שווים בכל הצלעות"
        selected != null -> "בחרו מקום למספר או החזירו אותו למגש"
        else -> "כל פינה משתתפת בסכום של שתי צלעות"
    }

    private fun changed() {
        hint.dismiss()
        selected = null
        rejected = false
    }

    fun move(number: Int, target: Int?) {
        if (complete || number !in tray || (target != null && target !in slots.indices)) return
        val from = slots.indexOf(number)
        if (from == (target ?: -1)) return
        val updated = slots.toMutableList()
        if (from >= 0) updated[from] = if (target == null) 0 else slots[target]
        if (target != null) updated[target] = number
        history.add(updated)
        changed()
    }

    fun tapTray(value: Int) {
        if (complete || value !in tray) return
        if (value in slots) {
            selected?.let { move(it, null) }
        } else {
            selected = value.takeUnless { selected == it }
        }
    }

    fun tapSlot(index: Int) {
        if (complete || index !in slots.indices) return
        val active = selected
        when {
            active == null -> selected = slots[index].takeIf { it != 0 }
            active == slots[index] -> move(active, null)
            else -> move(active, index)
        }
    }

    fun undo() {
        if (!canUndo) return
        history.removeAt(history.lastIndex)
        changed()
    }

    fun reset() {
        if (complete) return
        history.subList(1, history.size).clear()
        changed()
    }

    fun check(): Boolean? {
        if (complete || !full) return null
        hint.dismiss()
        selected = null
        complete = triangle.solved(slots)
        rejected = !complete
        return complete
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        LaunchedEffect(slots) {
            if (!solved && full && triangle.solved(slots)) check()?.let(answer)
        }
        MagicTriangleBoard(this, solved, { value ->
            reader.read(readings[triangle.numbers.indexOf(value)])
        }) { check()?.let(answer) }
    }
}
