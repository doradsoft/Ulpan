package com.doradsoft.ulpan.science

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class MatterTest {
    private val samples = listOf(
        Chemical(Reading("מים", "mˈajim"), "H₂O", 0, 100),
        Chemical(Reading("אתנול", "ʔetanˈol"), "C₂H₅OH", -114, 78),
        Chemical(Reading("ברום", "bʁˈom"), "Br₂", -7, 59),
        Chemical(Reading("כספית", "kaspˈit"), "Hg", -39, 357),
        Chemical(Reading("חמצן", "χamtsˈan"), "O₂", -219, -183),
        Chemical(Reading("חנקן", "χankˈan"), "N₂", -210, -196),
    )

    @Test fun thermalScalesHaveTwoReachableTargetsInEitherOrderAndNeverCross() {
        val library = Matter(samples, emptyList(), emptyList(), emptyList())
        val waterPositions = mutableSetOf<Float>()
        for (level in Game.TEMPERATURE.levels) for (seed in 0..50) {
            val deal = library.temperatureDeal(level, Random(seed))
            assertEquals(if (level == Difficulty.BIG) 3 else 5, deal.map { it.chemical }.distinct().size)
            if (level == Difficulty.BIG) assertTrue(deal.any { it.chemical == samples.first() })
            for (scale in deal) {
                if (scale.chemical == samples.first()) waterPositions += scale.position(0)
                for (upper in listOf(true, false)) {
                    val other = scale.start(!upper)
                    val target = scale.target(upper)
                    assertNotEquals(target, scale.start(upper))
                    assertEquals(target, scale.valueAt(scale.position(target)))
                    assertEquals(target, scale.move(upper, target, other, false))
                    assertEquals(target, scale.move(upper, target, scale.target(!upper), true))
                    val forced = scale.move(upper, if (upper) scale.low else scale.high, other, true)
                    assertTrue(if (upper) forced > other else forced < other)
                }
            }
        }
        assertTrue(waterPositions.size > 10)
        val water = ThermalScale(samples.first(), Random(1))
        assertEquals(100, water.move(true, 99, 0, true))
        assertEquals(99, water.move(true, 99, 0, false))
        assertEquals(0, water.move(false, -1, 100, true))
    }

    @Test fun eachPaintQuestionHasOneCorrectChoiceEvenWhenAnInputIsMissing() {
        val paints = materialReadings.take(12).mapIndexed { index, reading -> Pigment(reading, index.toString()) }
        val recipes = (0..6).map { listOf(paints[it], paints[it + 1], paints[it + 2]) }
        val library = Matter(samples, paints, recipes, emptyList())
        val hidden = mutableSetOf<Int>()
        for (level in Game.MIX_COLORS.levels) for (seed in 0..20) {
            val deal = library.paintDeal(level, Random(seed))
            assertEquals(if (level == Difficulty.LITTLE) 4 else 6, deal.map { it.colors[2] }.distinct().size)
            if (level == Difficulty.BIG) {
                assertEquals(3, deal.count { it.hole == 2 })
                assertEquals(3, deal.count { it.hole in 0..1 })
            } else {
                assertTrue(deal.all { it.hole == 2 })
            }
            for (mix in deal) {
                val round = PaintRound(mix)
                hidden += mix.hole
                assertEquals(if (level == Difficulty.LITTLE) 2 else 4, mix.options.distinct().size)
                assertEquals(listOf(mix.target), mix.options.filter { it in mix.colors })
                assertEquals(1, mix.options.indices.count { round.onNumber(it) == true })
                assertNull(round.onNumber(mix.options.size))
                assertFalse(mix.target.label in round.autoReadings)
            }
        }
        assertEquals(setOf(0, 1, 2), hidden)
    }

    @Test fun tableRetainsLeftToRightGroupsAndRealPeriodsInPortraitAndLandscape() {
        val metals = listOf("Fe", "Co", "Ni", "Cu", "Ru", "Rh", "Pd", "Ag")
        val table = TableBlock(8, 4, 4, metals.mapIndexed { i, symbol ->
            ElementTile(Reading(symbol, symbol), symbol, (if (i < 4) 26 else 44) + i % 4)
        })
        assertEquals(11, table.column(7))
        assertEquals(5, table.row(7))
        for (level in Game.ELEMENTS.levels) for (seed in 0..12) {
            val round = ElementRound(table, level, Random(seed))
            assertEquals(if (level == Difficulty.BIG) 3 else 5, round.missing.distinct().size)
            for ((width, height) in listOf(320f to 400f, 820f to 270f)) {
                val layout = round.layout(width, height, 1f)
                val grid = TableGrid(layout.board.width, layout.board.height, table, 1f)
                assertTrue(grid.cell(0).center.x < grid.cell(1).center.x)
                assertTrue(grid.cell(0).center.y < grid.cell(4).center.y)
                for ((id, index) in round.missing.withIndex()) {
                    assertEquals(grid.cell(index), layout.places[id])
                    assertEquals(metals[index], round.pieceReading(id).text)
                    assertFalse(layout.board.overlaps(layout.pockets[id]))
                    for (dragged in round.tray) assertEquals(id, layout.dropAt(grid.cell(index).center, dragged))
                }
            }
        }
    }
}
