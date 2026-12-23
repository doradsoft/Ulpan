package com.doradsoft.ulpan

import com.doradsoft.ulpan.afterblessing.Card
import com.doradsoft.ulpan.afterblessing.Food
import com.doradsoft.ulpan.afterblessing.Plate
import com.doradsoft.ulpan.afterblessing.tableRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AfterBlessingTest {
    @Test fun everyTableCanBeFinished() {
        for (level in Game.AFTER_BLESSING.levels) for (seed in 0..200) for (table in tableRounds(level, Random(seed))) {
            var last: Boolean? = null
            for ((i, plate) in table.plates.withIndex()) {
                val answer = plate.answer(level)
                if (plate.bites > 0) assertNull(table.put(answer.first(), i))
                while (!table.finished(i)) assertTrue(table.eat(i))
                assertTrue(table.cards.containsAll(answer))
                table.cards.firstOrNull { it !in answer }?.let { assertEquals(false, table.put(it, i)) }
                for (card in answer) last = table.put(card, i)
            }
            assertEquals(true, last)
        }
    }

    @Test fun rulingsFollowTheShulchanAruch() {
        fun answer(vararg foods: Food, meal: Boolean = false) = Plate(foods.toList(), meal = meal).answer(Difficulty.TEEN)
        assertEquals(setOf(Card.NEFASHOT), answer(Food.RICE))
        assertEquals(setOf(Card.ETZ), answer(Food.DATES, Food.APPLE))
        assertEquals(setOf(Card.ETZ, Card.NEFASHOT), answer(Food.DATES, Food.CUCUMBER))
        assertEquals(setOf(Card.MICHYA, Card.GEFEN), answer(Food.CAKE, Food.JUICE))
        assertEquals(setOf(Card.HAMAZON), answer(Food.BREAD, Food.APPLE, meal = true))
        assertEquals(setOf(Card.NONE), Plate(listOf(Food.APPLE), slow = true).answer(Difficulty.TEEN))
        assertEquals(setOf(Card.MEEIN), Plate(listOf(Food.GRAPES)).answer(Difficulty.LITTLE))
    }
}
