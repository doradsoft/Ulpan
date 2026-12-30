package com.doradsoft.ulpan

import com.doradsoft.ulpan.problems.ProblemBook
import com.doradsoft.ulpan.problems.ProblemRound
import com.doradsoft.ulpan.quiz.QuizRound
import com.doradsoft.ulpan.quiz.quizDeal
import com.doradsoft.ulpan.science.Chemical
import com.doradsoft.ulpan.science.TemperatureRound
import com.doradsoft.ulpan.science.ThermalScale
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.writing.TypingRound
import java.io.File
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class DealHistoryTest {
    @Before
    fun reset() {
        DealHistory.clear()
    }

    @Test
    fun dealFreshAvoidsRepeatingRecentOpeningSignaturesWhenAlternativesExist() {
        val seen = mutableListOf<String>()
        val pool = listOf("A", "B", "C", "D", "E")
        var counter = 0
        repeat(4) {
            val (_, value) = DealHistory.dealFresh(
                key = "TEST:GAME",
                attempts = 32,
                signature = { it },
            ) { _ ->
                // Deterministically cycle so collisions would happen without history filtering.
                pool[(counter++) % pool.size]
            }
            seen += value
        }
        assertEquals(4, seen.distinct().size)
    }

    @Test
    fun freshFirstExerciseWinsOverChangingOnlyTheTail() {
        fun checkOpening(game: Game, rounds: List<Challenge>) {
            val (a, b, c, d) = rounds
            val first = freshChallenges(game, Difficulty.BIG) { listOf(a, b) }
            assertSame(a, first.second.first())
            val seeds = mutableListOf<Int>()
            val next = freshChallenges(game, Difficulty.BIG) { seed ->
                seeds += seed
                if (seeds.size == 1) listOf(a, c) else listOf(d, c)
            }
            assertEquals(2, seeds.size)
            assertEquals(seeds.last(), next.first)
            assertSame(d, next.second.first())
            // The same game on another level has independent history.
            var calls = 0
            freshChallenges(game, Difficulty.TEEN) { calls++; listOf(a, c) }
            assertEquals(1, calls)
        }

        checkOpening(Game.TYPING, listOf("מים", "לחם", "אש", "עץ").map { TypingRound(it, "בראשית") })
        val sentences = File("src/main/assets/quiz_complete_sentence.tsv").readLines().map { it.split('\t') }
        checkOpening(Game.COMPLETE_SENTENCE, quizDeal(sentences, Difficulty.BIG, Random(5)).map { QuizRound(it) })
        val problems = ProblemBook(File("src/main/assets/problem_lines.tsv").readText())
        checkOpening(Game.WORD_PROBLEMS, problems.deal(Game.WORD_PROBLEMS, Difficulty.BIG, Random(6)).map(::ProblemRound))
        checkOpening(Game.TEMPERATURE, listOf(
            Chemical(Reading("מים", "mˈajim"), "H₂O", 0, 100),
            Chemical(Reading("אתנול", "ʔetanˈol"), "C₂H₅OH", -114, 78),
            Chemical(Reading("ברום", "bʁˈom"), "Br₂", -7, 59),
            Chemical(Reading("כספית", "kaspˈit"), "Hg", -39, 357),
        ).map { TemperatureRound(ThermalScale(it, Random(1))) })
    }

    @Test
    fun forcedOpenerPrefersNewTailAndStopsWhenThePoolIsExhausted() {
        var calls = 0
        fun next(build: () -> String) = DealHistory.dealFresh<String>("forced", attempts = 3,
            signature = { it }, opening = { it.take(1) }) { calls++; build() }.second
        assertEquals("AB", next { "AB" })
        assertEquals("AC", next { if (calls == 3) "AC" else "AB" })
        assertEquals(4, calls)
        assertEquals("AB", next { "AB" })
        assertEquals(7, calls)
    }

    @Test
    fun pickGameAvoidsImmediateRepeatsAcrossLaunches() {
        val games = listOf(Game.ADDITION, Game.CIRCUIT, Game.CLOCK, Game.ODD_ONE)
        val picks = List(20) { DealHistory.pickGame(games) }
        assertTrue(picks.all { it in games })
        assertTrue(picks.zipWithNext().all { (a, b) -> a != b })
    }

    @Test
    fun pickGameHandlesSingleEligibleGameGracefully() {
        val only = listOf(Game.ADDITION)
        repeat(5) {
            assertEquals(Game.ADDITION, DealHistory.pickGame(only))
        }
    }

    @Test
    fun aSubjectComesBackOnlyAfterTheOthersWerePlayed() {
        val round = TypingRound("מים", "בראשית")
        fun play(level: Difficulty, count: Int): List<String> {
            fun subjects(seed: Int) = ('A'..'F').map { "$it" }.shuffled(Random(seed)).take(count)
            return subjects(freshChallenges(Game.POLICE_MAP, level, ::subjects) { listOf(round) }.first)
        }
        val picks = List(12) { play(Difficulty.BIG, 1).single() }
        for (cycle in picks.chunked(6)) assertEquals(6, cycle.toSet().size)
        assertTrue(picks.zipWithNext().all { (a, b) -> a != b })
        DealHistory.clear()
        // Another level goes on with the same cycle.
        val mixed = play(Difficulty.BIG, 1) + play(Difficulty.TEEN, 2) + play(Difficulty.TEEN, 2) + play(Difficulty.BIG, 1)
        assertEquals(6, mixed.toSet().size)
    }
}
