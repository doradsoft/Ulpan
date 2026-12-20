package com.doradsoft.ulpan.sanctity

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import java.io.File
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class AppointmentsTest {
    private val assets = File("src/main/assets")
    private fun roster(game: Game) = assets.resolve(game.name.lowercase() + ".tsv")
        .readLines().map(Appointment::parse)

    @Test fun datesAreDistinctAndJointTermsKeepBothRabbisTogether() {
        val early = roster(Game.FIRST_ZION)
        val pairs = roster(Game.CHIEF_RABBIS)
        assertEquals(21, early.size)
        assertEquals(11, pairs.size)
        assertTrue(early.all { it.year < 1921 && it.names.size == 1 })
        assertTrue(pairs.all { it.year >= 1921 && it.names.size == 2 })
        assertEquals(listOf("הרב יעקב מאיר", "הרב אברהם יצחק הכהן קוק"), pairs.first().names)
        assertEquals(listOf("הרב דוד יוסף", "הרב קלמן מאיר בר"), pairs.last().names)
        assertTrue((early + pairs).zipWithNext().all { (a, b) -> a.year < b.year && a.date != b.date })
        val pictures = assets.resolve("rabbi_portraits.tsv").readLines().associate {
            it.substringBefore('\t') to it.substringAfter('\t')
        }
        assertEquals(22, pictures.size)
        assertEquals(4, early.count { it.names.single() in pictures })
        assertTrue(pictures.keys.containsAll(pairs.flatMap { it.names }))
        for (stem in pictures.values) assertTrue(assets.resolve("portraits/$stem.webp").isFile)
    }

    @Test fun eachSessionHasNineDistinctAppointmentsAndChronologicalTargets() {
        for (game in listOf(Game.CHIEF_RABBIS, Game.FIRST_ZION)) for (level in game.levels) {
            val data = roster(game)
            val starts = mutableSetOf<List<Int>>()
            repeat(40) { seed ->
                val rounds = appointmentRounds(data, level, Random(seed))
                assertEquals(3, rounds.size)
                assertEquals(9, rounds.flatMap { it.appointments }.distinct().size)
                starts += rounds.first().appointments.map { it.year }
                for (round in rounds) {
                    val terms = round.appointments
                    val layout = round.layout(320f, 420f, 1f)
                    assertEquals(terms.sortedBy { it.year }, terms)
                    assertNotEquals(listOf(0, 1, 2), round.tray)
                    assertEquals(terms.map { it.date }, (0..2).map(round::placeName))
                    for (i in 0..2) {
                        assertEquals(terms[i].names.joinToString(" "), round.pieceReading(i).text)
                        assertEquals(i, layout.dropAt(layout.places[i].center, i))
                        assertTrue(layout.places[i].right < layout.pockets[i].left)
                    }
                }
            }
            assertTrue(starts.size > 4)
        }
    }
}
