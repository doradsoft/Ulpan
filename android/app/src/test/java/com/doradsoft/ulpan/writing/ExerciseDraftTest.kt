package com.doradsoft.ulpan.writing

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.*
import org.junit.Test

class ExerciseDraftTest {
    @Test fun bothAlphabetsHaveExactlyOneKeyForEachLetter() {
        assertEquals(('א'..'ת').toList(), hebrewKeys.joinToString("").toList().sorted())
        assertEquals(('a'..'z').toList(), englishKeys.joinToString("").toList().sorted())
    }

    @Test fun rapidHebrewEntriesKeepRepeatedLettersAndSpeakOnlyTheAcceptedMistake() {
        val draft = ExerciseDraft("שמיים")
        fun key(value: String) = draft.edit(draft.key(value))
        assertEquals("שמי", key("שָׁמי"))
        assertEquals("א", key("איים"))
        assertEquals("", key("י"))
        assertEquals("", key(""))
        assertEquals("", key(""))
        assertEquals("שמי", draft.text)
        assertEquals("י", key("י"))
        assertEquals("ם", key("ם"))
        assertEquals("", key("ן"))
        assertEquals(TextRange(5), draft.value.selection)
        assertEquals("שמיים", draft.text)
    }

    @Test fun onlyACommittedReplacementIsSpokenAndScored() {
        val draft = ExerciseDraft("שלום")
        val pending = TextFieldValue("שלום", TextRange(4), TextRange(0, 4))
        assertEquals("", draft.edit(pending))
        assertEquals("", draft.text)
        assertEquals("שלום", draft.value.text)
        assertEquals("שלומ", draft.edit(TextFieldValue("שלומ")))
        assertTrue(requireNotNull(draft.progress).wrong)
        assertEquals("", draft.edit(pending))
        assertEquals("שלומ", draft.value.text)
        assertEquals("", draft.edit(draft.value.copy(selection = TextRange(0, 4))))
        assertEquals("", draft.edit(draft.key("")))
        assertEquals("שלו", draft.text)
        assertEquals("ם", draft.edit(TextFieldValue("שלום")))
        assertEquals("", draft.edit(TextFieldValue("שלום")))
        assertEquals(TextRange(4), draft.value.selection)
    }

    @Test fun wrongScalarAndOverlongSuggestionsNeverReplaceLockedText() {
        val draft = ExerciseDraft("שלום")
        assertEquals("ש", draft.edit(draft.key("ש")))
        assertEquals("", draft.edit(TextFieldValue("ש".repeat(49))))
        assertEquals("🙂", draft.edit(draft.key("🙂ב")))
        assertEquals("ש🙂", draft.text)
        assertEquals("", draft.edit(draft.key("")))
        assertEquals("ש", draft.text)
    }

    @Test fun anInternalSpaceCanBeEnteredOnItsOwn() {
        val draft = ExerciseDraft("יום טוב")
        for (key in "יום טוב") draft.edit(draft.key(key.toString()))
        assertEquals("יום טוב", draft.text)
        assertFalse(requireNotNull(draft.progress).wrong)
    }

    @Test fun englishRestoresSelectionAndReportsOnlyLettersInsertedAtTheCaret() {
        val draft = ExerciseDraft()
        assertEquals("boX", draft.edit(draft.key("boX")))
        assertEquals("", draft.edit(draft.value.copy(selection = TextRange(2, 3))))
        assertEquals("ok", draft.edit(draft.key("ok")))
        assertEquals("book", draft.text)
        assertEquals(TextRange(4), draft.value.selection)
        assertEquals("", draft.edit(draft.value.copy(selection = TextRange(2))))
        assertEquals("o", draft.edit(draft.key("o")))
        assertEquals("boook", draft.text)
        assertEquals("", draft.edit(draft.key("")))
        assertEquals("book", draft.text)
        draft.lock()
        assertEquals("", draft.edit(draft.key("!")))
        assertEquals("book", draft.text)
    }

    @Test fun suggestionsWithTheSameTextAnnounceOnlyOnceAfterCompositionEnds() {
        val draft = ExerciseDraft()
        val proposed = TextFieldValue("apple", TextRange(5), TextRange(0, 5))
        assertEquals("", draft.edit(proposed))
        assertEquals("", draft.text)
        val committed = proposed.copy(composition = null)
        assertEquals("apple", draft.edit(committed))
        assertEquals("", draft.edit(committed))
        assertEquals("", draft.edit(committed.copy(selection = TextRange(1, 3))))
        assertEquals("pp", draft.value.text.substring(draft.value.selection.start, draft.value.selection.end))
    }
}
