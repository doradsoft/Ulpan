package com.doradsoft.ulpan.quiz

import com.doradsoft.ulpan.Difficulty
import java.io.File
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class ContinentsTest {
    private val world = Continents(File("src/main/assets/continents.tsv").readLines())

    @Test fun regionalPicturesAndReadingsStayTiedToTheirCountries() {
        val countries = world.countries
        assertEquals(39, countries.distinctBy { it.name.text }.size)
        assertEquals(39, countries.distinctBy { it.map }.size)
        assertEquals(6, countries.distinctBy { it.region }.size)
        assertEquals("אסיה", countries.single { it.name.text == "ישראל" }.region.text)
        for (card in countries) {
            assertTrue(card.name.ipa.isNotBlank())
            assertTrue(card.region.ipa.isNotBlank())
            assertTrue(card.map, File("src/main/assets/world/${card.map}.webp").length() > 0)
        }
    }

    @Test fun distinctCountriesAcrossAllThreeRoundsAndSeedRestoresTheWholeDeal() {
        val levels = listOf(Difficulty.LITTLE to 3, Difficulty.BIG to 4, Difficulty.TEEN to 6)
        for ((level, targetCount) in levels) {
            val cardsPerRound = if (level == Difficulty.TEEN) 10 else 2 * targetCount
            val starts = mutableSetOf<String>()
            repeat(100) { seed ->
                val rounds = world.deal(level, Random(seed))
                starts += rounds.first().pieces.first().name.text
                val restored = world.deal(level, Random(seed))
                assertEquals(3, rounds.size)
                assertEquals(rounds.map { it.pieces }, restored.map { it.pieces })
                assertEquals(rounds.map { it.targets }, restored.map { it.targets })
                assertEquals(3 * cardsPerRound, rounds.flatMap { it.pieces }.distinctBy { it.name.text }.size)
                assertEquals(6, rounds.flatMap { it.targets }.distinct().size)
                for (round in rounds) {
                    assertEquals(targetCount, round.targets.size)
                    assertEquals(cardsPerRound, round.total)
                    assertEquals(round.targets.toSet(), round.pieces.map { it.region }.toSet())
                    for (piece in round.pieces.indices) {
                        assertEquals(1, round.targets.indices.count { round.accepts(piece, it) })
                    }
                }
            }
            assertTrue(starts.size > 12)
        }
    }

    @Test fun replaceOnlyTheScoredSlotThenDrainWithoutRevealingTheDeckOnAMiss() {
        val random = Random(918)
        repeat(32) {
            for (board in world.deal(Difficulty.TEEN, random)) {
                var tray = board.initial
                val targets = board.targets.toList()
                repeat(board.total) { n ->
                    val visible = tray.slots.filterNotNull()
                    assertEquals(minOf(3, board.total - n), visible.distinct().size)
                    assertTrue(visible.none { it in tray.progress.matched })
                    val piece = visible.random(random)
                    val goal = board.targets.indexOf(board.pieces[piece].region)
                    tray = tray.copy(progress = board.pickFirst(tray.progress, piece))
                    assertSame(tray, board.place(tray, piece, (goal + 1) % board.targets.size))
                    assertSame(tray, board.place(tray, piece, -1))
                    assertSame(tray, board.place(tray, n + 3, goal))
                    val next = board.place(tray, piece, goal)
                    assertSame(next, board.place(next, piece, goal))
                    assertEquals(n + 1, next.progress.matched.size)
                    assertNull(next.progress.first)
                    for ((i, id) in tray.slots.withIndex()) {
                        val expected = if (id == piece) (n + 3).takeIf { it < board.total } else id
                        assertEquals(expected, next.slots[i])
                    }
                    assertEquals(targets, board.targets)
                    assertEquals(board.pieces[piece], board.contents(next.progress, goal).last())
                    tray = next
                }
                assertTrue(board.solved(tray.progress))
                assertTrue(tray.slots.all { it == null })
            }
        }
    }
}
