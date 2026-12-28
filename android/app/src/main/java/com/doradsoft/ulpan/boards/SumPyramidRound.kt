package com.doradsoft.ulpan.boards

import androidx.compose.runtime.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.TimedHint
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading

internal class SumPyramidRound(
    val shape: PyramidShape, val values: List<Int>, val given: Set<Int>,
) : Challenge {
    override val question = Reading("הש|לי|מו את ה|פי|ר|מי|דה", "haʃ|lˈi|mu ʔˈet ha|pi|ʁa|mˈi|da")
    override val source = "כל לבנה היא סכום שתי הלבנים שמתחתיה"
    override val varietyKey = values.joinToString()
    override val hint = TimedHint(4400)
    override val acceptsText = true
    override fun minimumHeightFor(width: Dp) = if (width < 640.dp) 705.dp else 506.dp
    var known by mutableStateOf(given)
        private set
    private var selected by mutableStateOf(shape.next(given)?.target)
    private val drafts = mutableStateMapOf<Int, String>()
    var errors by mutableStateOf(emptySet<Int>())
        private set
    override val progressValue get() = known.size - given.size
    val guide get() = if (hint.visible) shape.next(known, selected) else null
    val focus get() = guide?.target ?: selected
    val canCheck get() = focus?.let { !drafts[it].isNullOrEmpty() } == true
    fun text(id: Int) = if (id in known) values[id].toString() else drafts[id].orEmpty()

    fun select(id: Int) {
        if (id !in values.indices || id in known) return
        hint.dismiss()
        selected = id
    }

    fun edit(key: Char) {
        val id = focus ?: return
        val old = text(id)
        val next = when (key) {
            '⌫' -> old.dropLast(1)
            '×' -> ""
            in '0'..'9' -> {
                val prefix = if (id in errors || old == "0") "" else old
                if (prefix.length >= 3) return
                prefix + key
            }
            else -> return
        }
        select(id)
        drafts[id] = next
        errors = errors - id
    }

    fun check(): Boolean? {
        val id = focus ?: return null
        if (!canCheck) return null
        select(id)
        if (text(id).toIntOrNull() != values[id]) {
            errors = errors + id
            return false
        }
        known = known + id
        selected = shape.next(known)?.target
        return if (known.size == shape.size) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        SumPyramidBoard(this, solved) { check()?.let(answer) }
    }
}
