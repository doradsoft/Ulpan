package com.doradsoft.ulpan

import com.doradsoft.ulpan.roots.Binyan
import com.doradsoft.ulpan.roots.StreetRound
import com.doradsoft.ulpan.roots.TreeRound
import com.doradsoft.ulpan.roots.rootRounds
import com.doradsoft.ulpan.roots.roots
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RootsTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Game.WORD_ROOTS.levels) for (seed in 0..200) for (round in rootRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is TreeRound -> {
                    while (!round.grown) assertNull(round.tap(round.opening.pattern.indices.first { i -> round.opening.place(i)?.let { it !in round.fallen } == true }))
                    for (word in round.root.family) last = round.hang(round.cards.indexOf(word))
                }
                is StreetRound -> for ((i, verb) in round.verbs.withIndex()) last = round.enter(i, verb.first.ordinal)
            }
            assertEquals("$level $seed $round", true, last)
        }
    }

    @Test fun theLettersOfEveryOpeningAreTheRoot() {
        val finals = mapOf('ן' to 'נ', 'ם' to 'מ', 'ך' to 'כ', 'ף' to 'פ', 'ץ' to 'צ')
        for (root in roots) {
            for (opening in root.openings) {
                assertEquals(opening.word.text, opening.word.text.length, opening.pattern.length)
                for (i in opening.pattern.indices) opening.place(i)?.let { assertEquals(opening.word.text, root.letters[it], opening.word.text[i].let { c -> finals[c] ?: c }) }
            }
            assertEquals(root.letters, root.letters.indices.toSet(), root.openings.flatMap { it.pattern.mapNotNull(Char::digitToIntOrNull) }.toSet())
            assertTrue(root.letters, (root.family + root.strays).map { it.text }.toSet().size == 5)
        }
        assertEquals("ן", roots.first { it.letters == "נתנ" }.shape(2))
        assertEquals(7, Binyan.entries.size)
    }

    @Test fun aLostLetterComesBackInAnotherWord() {
        val round = TreeRound(roots.first { it.letters == "ישב" }, Random(1))
        assertEquals("מושב", round.opening.word.text)
        assertEquals(false, round.tap(1))
        round.tap(2)
        round.tap(3)
        assertEquals("ישיבה", round.opening.word.text)
        round.tap(0)
        assertTrue(round.grown)
        assertEquals(false, round.hang(round.cards.indexOfFirst { it.text == "שבת" }))
    }
}
