package com.doradsoft.ulpan

import com.doradsoft.ulpan.sabbath.Act
import com.doradsoft.ulpan.sabbath.ActsRound
import com.doradsoft.ulpan.sabbath.Evening
import com.doradsoft.ulpan.sabbath.Meal
import com.doradsoft.ulpan.sabbath.MealsRound
import com.doradsoft.ulpan.sabbath.PlaceRound
import com.doradsoft.ulpan.sabbath.SetRound
import com.doradsoft.ulpan.sabbath.Spice
import com.doradsoft.ulpan.sabbath.SpiceRound
import com.doradsoft.ulpan.sabbath.Thing
import com.doradsoft.ulpan.sabbath.sabbathRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SabbathTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Game.SHABBAT_HAVDALAH.levels) for (seed in 0..200) for (round in sabbathRounds(level, Random(seed))) {
            var last: Boolean? = null
            when (round) {
                is SetRound -> {
                    if (Thing.COVER in round.things) assertEquals(false, round.put(Thing.COVER, Thing.COVER.spot))
                    for (thing in round.things.sorted()) {
                        assertEquals(false, round.put(thing, round.spots.first { it != thing.spot }))
                        last = round.put(thing, thing.spot)
                    }
                }
                is ActsRound -> for (act in round.evening.acts) {
                    for (other in round.cards) if (round.evening.acts.indexOf(other) !in 0..round.done) assertEquals(false, round.act(other))
                    last = round.act(act)
                }
                is MealsRound -> {
                    assertEquals(false, round.serve(round.loaves.indexOf(false), Meal.NIGHT))
                    val whole = round.loaves.indices.filter { round.loaves[it] }
                    for ((i, loaf) in whole.withIndex()) {
                        if (i == 2) assertNull(round.serve(loaf, Meal.NIGHT))
                        last = round.serve(loaf, Meal.entries[i / 2])
                    }
                    assertTrue(Meal.entries.all { round.count(it) == 2 })
                }
                is SpiceRound -> for (spice in Spice.entries) {
                    assertEquals(false, round.put(spice, if (round.ashkenaz) 0 else (spice.ordinal + 1) % 3))
                    last = round.put(spice, round.shelf(spice))
                }
                is PlaceRound -> for (table in round.tables) if (table.meal) last = round.put(table) else assertEquals(false, round.put(table))
                else -> error(round)
            }
            assertEquals(true, last)
        }
    }

    @Test fun eveningsKeepTheirOrder() {
        assertEquals(listOf("יין", "בשמים", "נר", "הבדלה"), Evening.YAVNEH.acts.map { it.reading.text })
        assertEquals(listOf("יין", "קידוש", "נר", "הבדלה", "זמן"), Evening.YAKNEHAZ.acts.map { it.reading.text })
        assertTrue(Evening.FRIDAY_COVERED.acts.run { indexOf(Act.COVER) < indexOf(Act.KIDDUSH) })
        for (evening in Evening.entries) assertTrue(evening.acts.all { it.spot == null || it.spot in evening.spots })
    }
}
