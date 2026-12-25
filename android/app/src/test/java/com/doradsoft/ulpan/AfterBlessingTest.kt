package com.doradsoft.ulpan

import com.doradsoft.ulpan.afterblessing.Card
import com.doradsoft.ulpan.afterblessing.Food
import com.doradsoft.ulpan.afterblessing.MeasureRound
import com.doradsoft.ulpan.afterblessing.Part
import com.doradsoft.ulpan.afterblessing.TableRound
import com.doradsoft.ulpan.afterblessing.blessings
import com.doradsoft.ulpan.afterblessing.measures
import com.doradsoft.ulpan.afterblessing.tableRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test

class AfterBlessingTest {
    companion object {
        /** The foods are used before anything else of their file, which once left an empty food in the bread meals. */
        @BeforeClass @JvmStatic fun foodsComeFirst() = assertEquals("bread", Food.BREAD.picture)
    }

    @Test fun everyTableCanBeFinished() {
        for (level in Game.AFTER_BLESSING.levels) for (seed in 0..200) for (round in tableRounds(level, Random(seed))) {
            var last: Boolean? = null
            if (round is TableRound) {
                assertTrue(round.cards.containsAll(round.right))
                for (card in round.cards - round.right) assertEquals(false, round.put(card)).also { round.missReading!! }
                for (card in round.right.shuffled(Random(seed))) {
                    assertNull(last)
                    last = round.put(card)
                    for (wrong in round.cards - round.right) if (last == null) assertEquals(false, round.put(wrong))
                }
            }
            if (round is MeasureRound) for ((i, food) in round.foods.withIndex()) {
                round.cards.firstOrNull { it !in measures(level, food) }?.let { assertEquals(false, round.put(it, i)) }
                for (card in measures(level, food)) last = round.put(card, i)
            }
            assertEquals(true, last)
        }
    }

    @Test fun theGameEatsTheMealByItself() {
        val round = TableRound(Difficulty.BIG, listOf(Part(Food.CAKE), Part(Food.WATER, little = true)), Card.entries)
        repeat(3) { round.bite() }
        assertEquals(1, round.eating)
        round.bite()
        assertNull(round.eating)
        round.bite()
        assertEquals(listOf(3, 1), round.eaten)
    }

    @Test fun rulingsFollowTheShulchanAruch() {
        fun answer(vararg foods: Food) = blessings(Difficulty.TEEN, foods.map { Part(it) })
        assertEquals(setOf(Card.NEFASHOT), answer(Food.RICE))
        assertEquals(setOf(Card.NEFASHOT), answer(Food.APPLE, Food.EGG, Food.WATER))
        assertEquals(setOf(Card.ETZ), answer(Food.DATES, Food.APPLE))
        assertEquals(setOf(Card.ETZ, Card.NEFASHOT), answer(Food.DATES, Food.EGG))
        assertEquals(setOf(Card.MICHYA, Card.GEFEN), answer(Food.CAKE, Food.JUICE))
        assertEquals(setOf(Card.GEFEN), answer(Food.JUICE, Food.WATER))
        assertEquals(setOf(Card.HAMAZON), answer(Food.BREAD, Food.JUICE, Food.EGG))
        assertEquals(setOf(Card.NONE), blessings(Difficulty.TEEN, listOf(Part(Food.APPLE, slow = true))))
        assertEquals(setOf(Card.MICHYA), blessings(Difficulty.TEEN, listOf(Part(Food.CAKE), Part(Food.WATER, little = true))))
        assertEquals(setOf(Card.MEEIN), blessings(Difficulty.LITTLE, listOf(Part(Food.GRAPES), Part(Food.CAKE))))
    }

    /** Opinions differ on these, so no meal has them. */
    @Test fun disputedMealsAreNeverDealt() {
        val grain = setOf(Food.CAKE, Food.COOKIE, Food.PASTA)
        for (level in Game.AFTER_BLESSING.levels) for (seed in 0..400) for (round in tableRounds(level, Random(seed)).filterIsInstance<TableRound>()) {
            val foods = round.meal.filter { it.counts }.map { it.food }
            if (foods.any { it.card == Card.HAMAZON }) continue
            if (foods.any { it in grain }) assertTrue("$foods", foods.none { it.card == Card.NEFASHOT && it != Food.EGG && !(it.tree && foods.any { other -> other.card == Card.ETZ }) })
            if (foods.any { it.card == Card.ETZ }) assertFalse("$foods", Food.CUCUMBER in foods || Food.TOMATO in foods)
            val drinks = round.meal.map { it.food }.filter { it.liquid != null }
            if (Food.JUICE in drinks) assertEquals("$foods", Food.JUICE, drinks[0])
        }
    }
}
