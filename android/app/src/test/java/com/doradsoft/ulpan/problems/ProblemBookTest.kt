package com.doradsoft.ulpan.problems

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.speech.Reading
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.math.abs
import kotlin.random.Random

class ProblemBookTest {
    private val book = ProblemBook(File("src/main/assets/problem_lines.tsv").readText())
    private fun Reading.numbers() = Regex("\\d+").findAll(text.replace("אחת", "1")).map { it.value.toInt() }.toList()

    @Test fun shuffledUniqueQuestionsChoicesAndPronunciationsSurviveRecreation() {
        for (game in listOf(Game.WORD_PROBLEMS, Game.TRAVEL, Game.ELECTRIC_POWER)) for (level in game.levels) {
            val choiceCount = if (level == Difficulty.LITTLE) 3 else 4
            val openings = mutableSetOf<List<String>>()
            val positions = mutableSetOf<Int>()
            repeat(50) { seed ->
                val boards = book.deal(game, level, Random(seed))
                val restored = book.deal(game, level, Random(seed))
                assertEquals(5, boards.size)
                val stories = boards.map { p -> p.lines.map { it.text } }
                assertEquals(5, stories.distinct().size)
                assertEquals(stories, restored.map { p -> p.lines.map { it.text } })
                assertEquals(boards.map { it.choices }, restored.map { it.choices })
                openings += stories.first()
                for (p in boards) {
                    assertEquals(choiceCount, p.choices.size)
                    assertEquals(choiceCount, p.choices.distinct().size)
                    assertNull(p.matches(choiceCount))
                    assertNull(p.matches(-1))
                    positions += p.choices.indices.single { p.matches(it) == true }
                    for (line in p.lines) {
                        assertFalse('@' in line.text || '@' in line.ipa)
                        assertEquals(line.syllables.size, line.sounds.size)
                        assertTrue('ˈ' in line.ipa)
                    }
                    if (game == Game.WORD_PROBLEMS) assertNull(p.table)
                    else {
                        assertEquals(2, p.table!!.rows.distinct().size)
                        assertEquals(3, p.table.headers.distinct().size)
                        assertTrue(p.table.headers.all { '\n' in it })
                    }
                }
            }
            assertTrue(openings.size > 30)
            assertEquals((0 until choiceCount).toSet(), positions)
        }
    }

    @Test fun littleUsesOneOperationWithinTenAndFeminineNumbersForAllEightObjects() {
        val seen = mutableSetOf<Int>()
        val singles = mutableSetOf<String>()
        repeat(100) { seed ->
            val deal = book.deal(Game.WORD_PROBLEMS, Difficulty.LITTLE, Random(seed))
            assertEquals(5, deal.distinctBy { it.lines.last().text }.size)
            assertEquals(5, deal.distinctBy { it.answer }.size)
            assertTrue(deal.count { it.lines[1].text.startsWith("הוסיפו") } in 2..3)
            for (story in deal) {
                assertEquals(3, story.lines.size)
                assertEquals(story.lines[0].numbers().single(), story.startingCount)
                assertTrue(story.choices.all { it.toInt() in 1..10 })
                val adding = story.lines[1].text.startsWith("הוסיפו")
                assertTrue(story.hint.contains(if (adding) "הוסיפו" else "נמחקו"))
                for ((i, line) in story.lines.take(2).withIndex()) {
                    val n = line.numbers().single()
                    assertTrue(n in 1..10)
                    seen += n
                    if (i == 0) assertEquals(n == 1, "הייתה" in line.text)
                    when (n) {
                        1 -> {
                            assertTrue(line.text.endsWith(" אחת."))
                            assertTrue(line.ipa.endsWith("ʔaχˈat"))
                            singles += line.text.split(' ').dropLast(1).last()
                        }
                        2 -> assertTrue("ʃtˈej " in line.ipa)
                        10 -> assertTrue("ʔˈeseʁ " in line.ipa)
                    }
                }
            }
        }
        assertEquals((1..10).toSet(), seen)
        assertEquals(setOf("עוגייה", "מדבקה", "גולה", "סוכרייה", "בננה", "לחמנייה", "מחברת", "גלויה"), singles)
    }

    @Test fun recountStoriesFromVisibleNumbersAndVerbs() {
        var sawGrossNetTare = 0
        var sawDeposit = 0
        for (level in Game.WORD_PROBLEMS.levels) for (seed in 0..60) {
            val deal = book.deal(Game.WORD_PROBLEMS, level, Random(seed))
            if (level != Difficulty.LITTLE) {
                assertEquals(1, deal.count { "ברוטו" in it.source })
                assertEquals(1, deal.count { "חוק הפיקדון" in it.source })
            }
            for (p in deal) {
                val joined = p.lines.joinToString(" ") { it.text }
                when {
                    "ברוטו" in p.source -> {
                        sawGrossNetTare++
                        val all = p.lines.flatMap { it.numbers() }
                        val expected = when {
                            "ארגזים זהים" in joined && "המשקל ברוטו הכולל" in joined -> all[0] * (all[1] + all[2])
                            "ארגזים זהים" in joined && "משקל הנטו הכולל" in joined -> all[0] * (all[1] - all[2])
                            "ק״ג ברוטו" in joined -> all[0] * 1000 - all[1]
                            "המשקל ברוטו" in joined -> all[0] + all[1]
                            else -> all[0] - all[1]
                        }
                        assertTrue(expected > 0)
                        assertEquals(expected.toString(), p.answer)
                    }
                    "חוק הפיקדון" in p.source -> {
                        sawDeposit++
                        val first = p.lines[0].numbers().first()
                        val expected = when {
                            "כמה בקבוקים החזרנו" in joined -> first * 100 / 30
                            "כמה שקלים נקבל" in joined -> {
                                val glass = p.lines[1].numbers().first()
                                (first * 30 + glass * 120) / 100
                            }
                            else -> {
                                val totalShekels = p.lines[1].numbers().last()
                                (totalShekels * 100 - first * 30) / 120
                            }
                        }
                        assertTrue(expected > 0)
                        assertEquals(expected.toString(), p.answer)
                    }
                    else -> {
                        val n = p.lines.first().numbers()
                        var count = n.reduce(Int::times)
                        for (line in p.lines.drop(1).dropLast(1)) {
                            val amount = line.numbers().single()
                            when {
                                line.text.startsWith("הוסיפו") -> count += amount
                                line.text.startsWith("לקחו") -> count -= amount
                                else -> {
                                    assertEquals(Difficulty.TEEN, level)
                                    assertEquals(0, count % amount)
                                    count /= amount
                                }
                            }
                            assertTrue(count > 0)
                        }
                        assertEquals(count.toString(), p.answer)
                    }
                }
            }
        }
        assertTrue(sawGrossNetTare >= 100)
        assertTrue(sawDeposit >= 100)
    }

    @Test fun compareActualArrivalTimesAndNotOnlyDurations() {
        var reversed = false
        val positions = mutableSetOf<Boolean>()
        val delayedRiders = mutableSetOf<String>()
        for (level in Game.TRAVEL.levels) for (seed in 0..60) {
            for (p in book.deal(Game.TRAVEL, level, Random(seed))) {
                val names = p.table!!.rows
                val firstDelayed = p.lines[0].text.startsWith(names[0])
                val minutes = p.lines[0].numbers().singleOrNull() ?: 0
                val delay = if (firstDelayed) -minutes else minutes
                assertEquals(level == Difficulty.TEEN, delay != 0)
                if (delay != 0) delayedRiders += if (firstDelayed) "first" else "second"
                val (a, b) = p.lines.slice(1..2).map { line ->
                    val (km, speed) = line.numbers()
                    assertEquals(0, km * 60 % speed)
                    km * 60 / speed
                }
                val gap = abs(a - b - delay)
                assertTrue(gap > 0)
                if (a > b && a < b + delay) reversed = true
                if (level == Difficulty.BIG)
                    positions += p.choices.any { it.substringAfter("· ").substringBefore(" ").toInt() < gap }
                val name = names[if (a < b + delay) 0 else 1]
                assertEquals("$name · $gap דק׳", p.answer)
            }
        }
        assertTrue(reversed)
        assertEquals(2, positions.size)
        assertEquals(2, delayedRiders.size)
    }

    @Test fun solveTheTwoDevicesFromOnlyTheStatedUnits() {
        for (level in Game.ELECTRIC_POWER.levels) for (seed in 0..60) {
            for (p in book.deal(Game.ELECTRIC_POWER, level, Random(seed))) {
                val (a, b) = p.lines.take(2).map { line ->
                    val (x, y) = line.numbers()
                    if ("ואט" in line.text) {
                        assertEquals(0, x % y)
                        x / y
                    } else x * y
                }
                val expected = if ("הכולל" in p.lines.last().text) a + b else abs(a - b)
                assertTrue(expected > 0)
                assertEquals(expected.toString(), p.answer)
            }
        }
    }
}
