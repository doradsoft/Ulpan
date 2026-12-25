package com.doradsoft.ulpan

import com.doradsoft.ulpan.rhymes.RhymeRound
import com.doradsoft.ulpan.rhymes.rhymeFamilies
import com.doradsoft.ulpan.rhymes.rhymeRounds
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.random.Random

class RhymeTest {
    private fun deal(level: Difficulty, seed: Int) = rhymeRounds(level, Random(seed)).map { it as RhymeRound }

    /** The sound from the stressed vowel to the end of the word. */
    private fun rhyme(ipa: String) = ipa.substringAfter('ˈ')

    @Test
    fun everyFamilyRhymesByEarAndInWritingAndHasPictures() {
        for (level in Game.RHYMES.levels) {
            val families = rhymeFamilies(level)
            assertEquals("Two families of one level cannot rhyme", families.size,
                families.map { rhyme(it.words.first().reading.ipa) }.distinct().size)
            for (family in families) {
                assertEquals(family.words.map { it.reading.text }.toString(), 1, family.words.map { rhyme(it.reading.ipa) }.distinct().size)
                for (word in family.words) {
                    assertTrue(word.reading.text, word.reading.text.endsWith(family.ending))
                    val folder = word.picture.substringBefore('_') + "s"
                    assertTrue(word.picture, File("src/main/assets/$folder/${word.picture}.webp").isFile)
                }
            }
        }
    }

    @Test
    fun boardsGrowWithTheLevel() {
        assertEquals(setOf(Difficulty.BABY, Difficulty.LITTLE, Difficulty.BIG), Game.RHYMES.levels)
        for ((level, shape) in mapOf(Difficulty.BABY to Triple(4, 2, 2), Difficulty.LITTLE to Triple(3, 4, 2), Difficulty.BIG to Triple(4, 3, 3))) {
            val (rounds, families, length) = shape
            for (seed in 0 until 20) {
                val dealt = deal(level, seed)
                assertEquals(rounds, dealt.size)
                for (round in dealt) {
                    assertEquals(families, round.families.size)
                    assertEquals(length, round.length)
                    assertEquals(families * length, round.beads.distinctBy { it.reading.text }.size)
                    if (length == 2) assertEquals("Each pair crosses the board", families,
                        round.beads.take(families).map { bead -> round.families.indexOfFirst { bead in it.words } }.distinct().size)
                }
                if (length == 2) assertEquals("No rhyme repeats in a game", rounds * families,
                    dealt.flatMap { it.families }.distinctBy { it.ending to it.words.first().id }.size)
            }
        }
    }

    @Test
    fun wrongBeadSnapsTheThreadAndFinishedStringsStay() {
        for (level in Game.RHYMES.levels) for (round in deal(level, 4)) {
            val groups = round.beads.indices.groupBy(round::family).values.toList()
            // The first half of the pairs stands on the right, so the last bead is always on the other side.
            assertNull(round.thread(groups[0].first()))
            val stranger = round.beads.indices.last { round.family(it) != round.family(groups[0].first()) }
            assertEquals(false, round.thread(stranger))
            assertTrue(round.strung.isEmpty())
            for ((index, group) in groups.withIndex()) {
                val results = group.map(round::thread)
                assertTrue(results.dropLast(1).all { it == null })
                assertEquals(if (index == groups.lastIndex) true else null, results.last())
                assertEquals(index + 1, round.found.size)
                assertNull("A finished bead stays on its string", round.thread(group.first()))
            }
        }
        val round = deal(Difficulty.LITTLE, 4).first()
        round.thread(0)
        round.thread(1)
        assertEquals("Another bead of the same side replaces the first", listOf(1), round.strung)
    }
}
