package com.doradsoft.ulpan.writing

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.doradsoft.ulpan.language.language
import com.doradsoft.ulpan.speech.Reading
import org.json.JSONObject

internal fun JSONObject.letterNames(hebrew: Boolean): Map<Char, Reading> {
    val alphabet = if (hebrew) "HEBREW" else "ENGLISH"
    val speaker = if (hebrew) "noa" else language(alphabet).getString("speaker")
    val names = getJSONObject("letterNames").getJSONObject(alphabet)
    return names.keys().asSequence().associate { key ->
        val entry = names.getJSONObject(key)
        key.single() to Reading(entry.getString("marked"), entry.getString("ipa"), speaker = speaker)
    }
}

@Composable
internal fun rememberExerciseDraft(copyWord: String? = null): ExerciseDraft {
    val saved = rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    return remember(copyWord) { ExerciseDraft(copyWord, saved) }
}

/** All input methods go through one commit path. Only the IME owns uncommitted composition. */
internal class ExerciseDraft(
    val copyWord: String? = null, saved: MutableState<TextFieldValue> = mutableStateOf(TextFieldValue()),
) {
    private var committed by saved
    private var composition by mutableStateOf<TextFieldValue?>(null)
    private var locked = false
    fun lock() { locked = true }
    val value get() = composition ?: committed
    val text get() = committed.text
    val progress get() = copyWord?.let { TypingProgress(it, text) }

    fun key(insert: String): TextFieldValue {
        val field = value
        val range = field.selection
        val from = if (insert.isEmpty() && range.collapsed && range.start > 0)
            field.text.offsetByCodePoints(range.start, -1) else range.min
        return TextFieldValue(field.text.replaceRange(from, range.max, insert), TextRange(from + insert.length))
    }

    /** Return just the inserted characters, including repeated letters and the first accepted mistake. */
    fun edit(proposal: TextFieldValue): String {
        if (locked) return ""
        val before = progress
        if (before != null && proposal.text.length > 48) {
            composition = null
            return ""
        }
        if (proposal.composition != null) {
            composition = proposal.takeIf {
                before == null || (!before.wrong && unpointed(it.text).startsWith(before.typed))
            }
            return ""
        }
        composition = null
        val old = before?.typed ?: text
        val next = before?.edit(proposal.text) ?: proposal.text
        committed = if (before == null || (next == text && next == proposal.text && !proposal.selection.collapsed))
            proposal else TextFieldValue(next, TextRange(next.length))
        val new = progress?.typed ?: text
        if (new == old) return ""
        val prefix = old.commonPrefixWith(new).length
        val suffix = old.drop(prefix).commonSuffixWith(new.drop(prefix)).length
        return new.substring(prefix, new.length - suffix)
    }
}
