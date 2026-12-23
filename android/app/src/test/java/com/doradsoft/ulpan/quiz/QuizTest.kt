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
            Game.TERUMOT, Game.HANUKKIAH, Game.BEIN_ADAM)) {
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

    @Test fun mitzvotAndChesedBanksPreserveSourcesAndCustoms() {
        fun answerFor(game: Game, group: String, level: Difficulty): String {
            val row = rows(game).single { it[1] == group }
            val stage = quizDeal(listOf(row), level, Random(0)).single()
            assertTrue(stage.matches(stage.choices.indexOf(stage.answer)) == true)
            return stage.answer
        }
        assertEquals("בברכה על טבל ודאי ובלי ברכה על ספק דמאי", answerFor(Game.TERUMOT, "t_tevel_demai", Difficulty.TEEN))
        assertEquals("חיטה אחת פוטרת את כל הכרי", answerFor(Game.TERUMOT, "t_torah_min", Difficulty.TEEN))
        assertEquals("קודם נרות חנוכה ואחר כך נרות שבת", answerFor(Game.HANUKKIAH, "t_erev_shabbat", Difficulty.TEEN))
        assertEquals("נר אחד לבית, מוסיף והולך לכל המשפחה", answerFor(Game.HANUKKIAH, "t_sephardi_house", Difficulty.TEEN))
        assertEquals("כל אחד מבני הבית מדליק חנוכייה משלו", answerFor(Game.HANUKKIAH, "t_ashkenazi_house", Difficulty.TEEN))
        assertEquals("העמדת עני על רגליו בהלוואה או שותפות", answerFor(Game.BEIN_ADAM, "t_rambam_top", Difficulty.TEEN))
        assertEquals("מותר ואף חובה לספר כדי להציל מסכנה או נזק", answerFor(Game.BEIN_ADAM, "t_toeles", Difficulty.TEEN))
    }
}
