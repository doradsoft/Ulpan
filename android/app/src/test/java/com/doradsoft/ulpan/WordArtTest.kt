package com.doradsoft.ulpan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WordArtTest {
    private val art = WordArt(mapOf("מים" to "water", "המים" to "water", "ים" to "sea",
        "עץ" to "tree", "פרי" to "fruit", "עץ פרי" to "fruit_tree"))

    @Test fun exactTermsIncludePointedWordsAndWholePhrases() {
        assertEquals(listOf("fruit_tree"), art.prompt(" עֵץ פְּ|רִי "))
        assertEquals(listOf("water"), art.prompt("מַ|יִם"))
        assertEquals(listOf("sea"), art.prompt("ים"))
        assertTrue(art.prompt("שמיים, ימים, מעץ, במים.").isEmpty())
        assertTrue(art.prompt("").isEmpty())
        assertTrue(art.prompt("___ ← ?").isEmpty())
    }

    @Test fun visibleWordsFollowReadingOrderAndOnlyTwoDistinctPicturesAppear() {
        assertEquals(listOf("water", "tree"), art.prompt("המים! מַיִם, מים.\nעץ ← ים"))
        assertEquals(listOf("tree", "sea"), art.prompt("עץ ___? ים, פרי"))
    }

    @Test fun pictureEveryShortAnswerOrNoneIncludingDistractors() {
        val options = listOf("ים", "עץ ← פרי", "המים")
        assertEquals(listOf("sea", "tree", "water"), art.answers(options))
        assertTrue(art.answers(options + "אדמה").isEmpty())
        assertTrue(art.answers(options + "מים ".repeat(9)).isEmpty())
        assertTrue(art.answers(emptyList()).isEmpty())
    }
}
