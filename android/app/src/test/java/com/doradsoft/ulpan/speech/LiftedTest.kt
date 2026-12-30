package com.doradsoft.ulpan.speech

import org.junit.Assert.assertEquals
import org.junit.Test

class LiftedTest {
    private val lion = Reading("אר|יה", "aʁ|jˈe")
    private val den = Reading("מ|אורה", "me|ʔuʁˈa")
    private val again = Reading("נ|סו שוב", "na|sˈu ʃˈuv")

    @Test fun aDropDoesNotRepeatTheNameThatWasReadInTheHand() {
        val lifted = Lifted()
        lifted.reading = lion
        assertEquals(listOf(lion), lifted.rest(listOf(lion)))
        lifted.drop {
            assertEquals(emptyList<Reading>(), lifted.rest(listOf(lion)))
            assertEquals(listOf(den, again), lifted.rest(listOf(den, lion, again)))
        }
        // A tap or a long press after the drop still reads it.
        assertEquals(listOf(lion), lifted.rest(listOf(lion)))
    }

    @Test fun aThingWithoutANameInTheHandIsNamedByItsDrop() {
        val lifted = Lifted()
        lifted.drop { assertEquals(listOf(lion), lifted.rest(listOf(lion))) }
        lifted.reading = den
        lifted.drop { assertEquals(listOf(lion), lifted.rest(listOf(lion))) }
    }
}
