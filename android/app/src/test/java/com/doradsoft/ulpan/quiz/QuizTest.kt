package com.doradsoft.ulpan.quiz

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import java.io.File
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class QuizTest {
    private fun rows(game: Game) =
        File("src/main/assets/quiz_" + game.name.lowercase() + ".tsv").readLines().map { it.split('\t') }

    @Test fun uniqueGroupsAndSingleAnswerSurviveRestorationAtEverySupportedLevel() {
        for (game in listOf(Game.WORD_RELATIONS, Game.COMPLETE_SENTENCE, Game.NEXT_SENTENCE, Game.PASSAGES,
            Game.DOT_PUZZLES, Game.CAPITALS, Game.OPPOSITES, Game.SYNONYMS, Game.PLURALS,
            Game.MEZUZAH, Game.TZITZIT, Game.TEFILLIN,
            Game.GENDER_NUMBERS, Game.WORD_ROOTS, Game.PHONEMES)) {
            val source = rows(game)
            for (level in game.levels) {
                val starts = mutableSetOf<String>()
                repeat(32) { seed ->
                    val boards = quizDeal(source, level, Random(seed))
                    assertEquals(5, boards.distinctBy { it.group }.size)
                    assertEquals(5, boards.distinctBy { it.text }.size)
                    starts += boards.first().text
                    assertEquals(boards.map { it.text to it.choices },
                        quizDeal(source, level, Random(seed)).map { it.text to it.choices })
                    for (p in boards) {
                        assertEquals(minOf(4, level.ordinal + 2), p.choices.toSet().size)
                        assertEquals(1, p.choices.indices.count { p.matches(it) == true })
                        assertNull(p.matches(-1))
                        assertNull(p.matches(p.choices.size))
                        assertTrue(p.clue.isNotBlank())
                        assertFalse("___" in p.revealed())
                        if (game == Game.DOT_PUZZLES) {
                            val (total, known, side) = p.counters
                            assertEquals(total, known + p.answer.toInt())
                            assertTrue(side in 0..1 && total <= listOf(5, 9, 12)[level.ordinal])
                        } else assertEquals(p.text.replace('\n', ' '), p.body!!.text)
                    }
                }
                assertTrue(game.name, starts.size > 4)
            }
        }
    }

    @Test fun onlyBlanksHaveOneHumAtTheMatchingHighlight() {
        for (row in rows(Game.COMPLETE_SENTENCE)) {
            val reading = quizDeal(listOf(row), Difficulty.TEEN, Random(0)).single().body!!
            val blanks = reading.syllables.indices.filter { "___" in reading.text.substring(reading.syllables[it]) }
            val hums = reading.sounds.indices.filter { reading.ipa.substring(reading.sounds[it]).trim('.') == "m".repeat(26) }
            assertTrue(blanks.size in 2..3)
            assertEquals(reading.text, blanks, hums)
        }
    }

    @Test fun capitalsUseFullSpokenQuestionsAndCountrySpecificMapsInBothDirections() {
        val capitals = rows(Game.CAPITALS).filter { it[2] == "city" }.associate { it[3] to it[6] }
        val world = File("src/main/assets/continents.tsv").readLines().map { it.split('\t') }
        val regions = world.associate { it[0] to it[2] }
        assertEquals("ירושלים", capitals["ישראל"])
        assertEquals("אסיה", regions["ישראל"])
        assertEquals(6, regions.values.toSet().size)
        assertEquals(capitals.keys, regions.keys)
        assertEquals(39, capitals.size)
        for (row in rows(Game.CAPITALS)) {
            if (row[2] == "country") {
                val data = capitals
                assertEquals(row[3], data[row[6]])
                assertTrue(row[7].split('|').none { data[it] == row[3] })
            }
            val stage = quizDeal(listOf(row), Difficulty.TEEN, Random(0)).single()
            val (x, y) = stage.point
            assertTrue(x in -180f..180f && y in -58f..86f)
            val country = if (stage.key == "country") stage.answer else stage.text
            assertEquals(row[1], country)
            val title = if (stage.key == "city") "מהי עיר הבירה של $country?" else
                stage.text + " היא עיר הבירה של איזו מדינה?"
            assertEquals(title, stage.question.text)
            assertTrue(stage.question.ipa.contains(stage.body!!.ipa))
            assertEquals(world.single { it[0] == country }[4], stage.mapArt)
            assertTrue(File("src/main/assets/world/" + stage.mapArt + ".webp").isFile)
            assertTrue(stage.matches(stage.choices.indexOf(row[6])) == true)
        }
    }

    @Test fun mitzvahObjectBanksPreserveCustomsAndHalachicDetails() {
        fun answerFor(game: Game, group: String, level: Difficulty): String {
            val row = rows(game).single { it[1] == group }
            val stage = quizDeal(listOf(row), level, Random(0)).single()
            assertTrue(stage.matches(stage.choices.indexOf(stage.answer)) == true)
            return stage.answer
        }
        assertEquals("באלכסון שראשה נוטה כלפי פנים הבית", answerFor(Game.MEZUZAH, "t_ashkenaz_angle", Difficulty.TEEN))
        assertEquals("זקופה ומאונכת לאורך המשקוף", answerFor(Game.MEZUZAH, "t_sephardi_angle", Difficulty.TEEN))
        assertEquals("שבע, שמונה, אחת עשרה, שלוש עשרה", answerFor(Game.TZITZIT, "t_ashkenaz_windings", Difficulty.TEEN))
        assertEquals("עשר, חמש, שש, חמש", answerFor(Game.TZITZIT, "t_sephardi_windings", Difficulty.TEEN))
        assertEquals("ברכה אחת להניח תפילין על שתיהן", answerFor(Game.TEFILLIN, "t_sephardi_blessing", Difficulty.TEEN))
        assertEquals("שתי ברכות: להניח תפילין ועל מצוות תפילין", answerFor(Game.TEFILLIN, "t_ashkenazi_blessing", Difficulty.TEEN))
        assertEquals("זרוע ימין", answerFor(Game.TEFILLIN, "g_left_handed", Difficulty.BIG))
    }

    @Test fun hebrewGrammarAndPhonemeBanksFollowAcademyRules() {
        fun answerFor(game: Game, group: String, level: Difficulty): String {
            val row = rows(game).single { it[1] == group }
            val stage = quizDeal(listOf(row), level, Random(0)).single()
            assertTrue(stage.matches(stage.choices.indexOf(stage.answer)) == true)
            return stage.answer
        }
        assertEquals("שלושה גרביים", answerFor(Game.GENDER_NUMBERS, "g_3_socks", Difficulty.BIG))
        assertEquals("שלוש כוסות", answerFor(Game.GENDER_NUMBERS, "g_3_cups", Difficulty.BIG))
        assertEquals("פי שלושה", answerFor(Game.GENDER_NUMBERS, "t_pi_3", Difficulty.TEEN))
        assertEquals("זכר ונקבה כאחד", answerFor(Game.GENDER_NUMBERS, "t_dual_gender", Difficulty.TEEN))
        assertEquals("נ ת ן", answerFor(Game.WORD_ROOTS, "t_ntn", Difficulty.TEEN))
        assertEquals("בניין התפעל", answerFor(Game.WORD_ROOTS, "t_hitpael", Difficulty.TEEN))
        assertEquals("האות נון סופית", answerFor(Game.PHONEMES, "l_close_n", Difficulty.LITTLE))
        assertEquals("נר", answerFor(Game.PHONEMES, "g_chain_rimon", Difficulty.BIG))
    }
}
