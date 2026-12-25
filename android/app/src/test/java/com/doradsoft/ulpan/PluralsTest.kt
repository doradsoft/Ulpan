package com.doradsoft.ulpan

import com.doradsoft.ulpan.plurals.BubbleRound
import com.doradsoft.ulpan.plurals.Ending
import com.doradsoft.ulpan.plurals.SpellRound
import com.doradsoft.ulpan.plurals.agreeing
import com.doradsoft.ulpan.plurals.body
import com.doradsoft.ulpan.plurals.feminineIm
import com.doradsoft.ulpan.plurals.floating
import com.doradsoft.ulpan.plurals.masculineOt
import com.doradsoft.ulpan.plurals.pluralRounds
import com.doradsoft.ulpan.plurals.regularIm
import com.doradsoft.ulpan.plurals.regularOt
import com.doradsoft.ulpan.plurals.special
import com.doradsoft.ulpan.plurals.timeMany
import com.doradsoft.ulpan.plurals.timeTwo
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PluralsTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Game.PLURALS.levels) for (seed in 0..200) for (round in pluralRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is SpellRound -> do {
                    for ((i, part) in round.spell.parts.withIndex()) last = round.put(part.ending, i)
                } while (round.next())
                is BubbleRound -> while (round.popped < round.calls.size) last = round.pop(round.call)
            }
            assertEquals("$level $seed $round", true, last)
        }
    }

    @Test fun everyWordEndsWithItsEnding() {
        val spells = regularIm + regularOt + body + masculineOt + feminineIm + timeTwo + timeMany + special + agreeing
        for (spell in spells) for (part in spell.parts) {
            assertTrue(part.many.text, part.many.text.endsWith(part.ending.reading.text))
            assertEquals(part.many.text, spell.two, part.ending == Ending.AYIM)
        }
        assertEquals(timeTwo.map { it.one.text }, timeMany.map { it.one.text })
        assertTrue(floating.all { it.one != it.many })
    }

    @Test fun aWrongEndingSaysWhy() {
        fun miss(two: Boolean, ending: Ending) = SpellRound(listOf((if (two) timeTwo else timeMany).last())).run {
            assertEquals(false, put(ending, 0))
            missReading!!.text
        }
        assertEquals("כאן יש שניים", miss(true, Ending.OT))
        assertEquals("כאן יש הרבה", miss(false, Ending.AYIM))
        assertEquals("סיומת אחרת", miss(false, Ending.IM))
    }
}
