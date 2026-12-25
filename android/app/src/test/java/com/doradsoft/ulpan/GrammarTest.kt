package com.doradsoft.ulpan

import com.doradsoft.ulpan.grammar.Group
import com.doradsoft.ulpan.grammar.ReelRound
import com.doradsoft.ulpan.grammar.both
import com.doradsoft.ulpan.grammar.grammarRounds
import com.doradsoft.ulpan.grammar.orders
import com.doradsoft.ulpan.grammar.simpleFemale
import com.doradsoft.ulpan.grammar.simpleMale
import com.doradsoft.ulpan.grammar.trickyFemale
import com.doradsoft.ulpan.grammar.trickyMale
import com.doradsoft.ulpan.melachot.SortRound
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class GrammarTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Game.GENDER_NUMBERS.levels) for (seed in 0..200) for (round in grammarRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is SortRound -> for ((i, card) in round.cards.withIndex()) last = round.put(i, card.second)
                is ReelRound -> {
                    assertEquals(2, round.orders.map { it.masculine }.toSet().size)
                    while (round.done < round.orders.size) {
                        assertNotEquals(round.order.answer, round.reel[round.shown])
                        while (round.reel[round.shown] != round.order.answer) round.turn(1)
                        last = round.print()
                    }
                }
            }
            assertEquals("$level $seed $round", true, last)
        }
    }

    @Test fun theMachineSaysWhatIsWrong() {
        val eggs = orders.first { it.picture == "egg" && it.number == 6 }
        val round = ReelRound(listOf(eggs), Random(1))
        val said = round.reel.indices.associate { i ->
            while (round.shown != i) round.turn(1)
            val word = round.reel[i].text
            word to if (word == "שש") "" else { round.print(); round.missReading!!.text }
        }
        assertEquals("זה בנקבה", said["שישה"])
        assertEquals(2, said.values.count { it == "סופרים שוב" })
    }

    @Test fun numbersAndWordsFollowTheAcademy() {
        val said = orders.map { it.said.text }
        for (phrase in listOf("ספר אחד", "שני בתים", "שתי מכוניות", "חמישה עפרונות", "שש ביצים", "שנים עשר ספרים", "שתים עשרה ביצים", "שלוש עשרה אבנים", "קו חמש", "פי שלושה", "שלושה במרץ", "תשעה באב")) assertEquals(phrase, 1, said.count { it == phrase })
        assertEquals(said.size, said.toSet().size)
        assertEquals(true, orders.none { it.number == 8 })
        assertEquals(true, Group.entries.all { group -> orders.count { it.group == group && it.masculine } >= 2 && orders.count { it.group == group && !it.masculine } >= 2 })
        val sides = listOf(simpleMale + trickyMale, simpleFemale + trickyFemale, both).map { side -> side.map { it.reading.text }.toSet() }
        assertEquals(sides.sumOf { it.size }, sides.flatten().toSet().size)
    }
}
