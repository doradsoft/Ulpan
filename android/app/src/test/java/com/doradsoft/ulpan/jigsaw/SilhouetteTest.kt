package com.doradsoft.ulpan.jigsaw

import androidx.compose.ui.geometry.Offset
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.Parasha
import com.doradsoft.ulpan.perception.Animal
import com.doradsoft.ulpan.perception.animalSilhouetteRounds
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class SilhouetteTest {
    @Test fun animalCardHasItsOwnSubjectAndOnlyDealsAnimals() {
        val game = Game.ANIMAL_SILHOUETTES
        assertEquals("חיות ובהמות", game.title)
        assertEquals(setOf(Parasha.BERESHIT, Parasha.NOACH), game.parashot)
        val rounds = animalSilhouetteRounds(Difficulty.BIG, Random(4))
        assertEquals("למי שייך הצל?", rounds.first().question.text)
        val animals = Animal.entries.map { Cutout(it.image, it.nameReading) }.toSet()
        assertEquals(animals, rounds.flatMap { it.items }.toSet())
        assertTrue(rounds.zipWithNext().all { (a, b) -> a.items.none { it in b.items } })
    }

    @Test fun twoPicturesCanMatchEitherPosition() {
        val orders = (0..15).flatMap { seed ->
            animalSilhouetteRounds(Difficulty.BABY, Random(seed)).map { it.tray }
        }.toSet()
        assertEquals(setOf(listOf(0, 1), listOf(1, 0)), orders)
    }

    @Test fun variedDeckWithOneShadowForEachPictureFitsInBothOrientations() {
        for (level in Game.ANIMAL_SILHOUETTES.levels) {
            val rounds = animalSilhouetteRounds(level, Random(13))
            val count = (level.ordinal + 1) * 2
            assertEquals(5, rounds.size)
            assertEquals(rounds.map { it.items }, animalSilhouetteRounds(level, Random(13)).map { it.items })
            assertNotEquals(rounds.map { it.items }, animalSilhouetteRounds(level, Random(24)).map { it.items })
            for (round in rounds) {
                assertEquals(count, round.count)
                assertEquals(count, round.readings.distinctBy { it.text }.size)
                assertEquals((0 until count).toList(), round.tray.sorted())
                assertEquals(level == Difficulty.BIG, round.turns.all { it != 0f })
                for ((w, h) in listOf(300f to 440f, 800f to 240f, 350f to 250f)) {
                    val layout = round.layout(w, h, 1f)
                    val all = layout.pockets + layout.places
                    assertEquals(2 * count, all.size)
                    for (box in all) {
                        assertTrue(box.left >= 0f && box.top >= 0f && box.right <= w && box.bottom <= h)
                        assertTrue(minOf(box.width, box.height) >= 48f)
                        assertEquals(1, all.count { it.overlaps(box) })
                    }
                    for ((id, rect) in layout.places.withIndex()) {
                        assertEquals(id, layout.dropAt(rect.center, id))
                        assertEquals(id, layout.dropAt(rect.center, (id + 1) % count))
                        assertEquals(id, layout.dropAt(rect.centerLeft - Offset(1f, 0f), id))
                        assertNull(layout.dropAt(layout.pockets.first().center, id))
                    }
                }
            }
        }
    }
}
