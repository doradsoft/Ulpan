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
            Game.AFTER_BLESSING, Game.KOSHER_KITCHEN, Game.KOSHER_SIGNS,
            Game.CREATION, Game.ANIMAL_DIET, Game.ANIMAL_HOMES,
            Game.RECYCLING, Game.ROAD_SAFETY, Game.EMERGENCY,
            Game.PRAYER_ORDER, Game.SHABBAT_HAVDALAH, Game.SHABBAT_MELACHOT,
            Game.TERUMOT, Game.HANUKKIAH, Game.BEIN_ADAM,
            Game.GENDER_NUMBERS, Game.WORD_ROOTS, Game.PHONEMES,
            Game.WEEKDAYS, Game.WEATHER, Game.MOON_PHASES,
            Game.SHEKELS, Game.SMART_SHOPPING, Game.CURRENCY,
            Game.DIGITAL_CLOCK, Game.DIGITAL_DURATION, Game.ANALOG_DURATION,
            Game.LENGTH_MEASURE, Game.KITCHEN_MEASURE, Game.EMOTIONS,
            Game.RIVER_CROSSING, Game.TOWER_OF_HANOI, Game.MAGIC_SQUARES,
            Game.MATCHSTICKS, Game.SYMMETRY, Game.RHYMES)) {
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
                        p.art?.let { stem ->
                            assertTrue(stem, quizArtId(stem) != 0)
                            assertTrue(stem, File("src/main/res/drawable-nodpi/$stem.webp").isFile)
                        }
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

    @Test fun halachaAndKashrutBanksPreserveHalachicDistinctions() {
        fun checkAnswer(game: Game, id: String, expected: String) {
            val row = rows(game).single { it[1] == id }
            val stage = quizDeal(listOf(row), Difficulty.entries[row[0].toInt()], Random(0)).single()
            assertEquals("$game/$id", expected, stage.answer)
            assertTrue("$game/$id match", stage.matches(stage.choices.indexOf(expected)) == true)
        }
        checkAnswer(Game.AFTER_BLESSING, "teen_rice", "בורא נפשות")
        checkAnswer(Game.AFTER_BLESSING, "big_less_solid", "לא מברכים ברכה אחרונה")
        checkAnswer(Game.AFTER_BLESSING, "teen_date_apple", "על העץ ובורא נפשות")
        checkAnswer(Game.KOSHER_KITCHEN, "teen_nat_sa", "מותר לאוכלו עם חלב")
        checkAnswer(Game.KOSHER_KITCHEN, "teen_nat_rema", "אין אוכלים לכתחילה עם חלב")
        checkAnswer(Game.KOSHER_KITCHEN, "teen_earthenware", "אין לו תקנה בהגעלה")
        checkAnswer(Game.KOSHER_SIGNS, "big_pig", "מפריס פרסה ואינו מעלה גרה")
        checkAnswer(Game.KOSHER_SIGNS, "big_camel", "מעלה גרה ואינו מפריס פרסה")
        checkAnswer(Game.KOSHER_SIGNS, "teen_honey", "אינו מיוצר מגוף הדבורה אלא מצוף")
    }

    @Test fun creationAndAnimalBanksPreserveTorahAndScienceAccuracy() {
        fun checkAnswer(game: Game, id: String, expected: String) {
            val row = rows(game).single { it[1] == id }
            val stage = quizDeal(listOf(row), Difficulty.entries[row[0].toInt()], Random(0)).single()
            assertEquals("$game/$id", expected, stage.answer)
            assertTrue("$game/$id match", stage.matches(stage.choices.indexOf(expected)) == true)
        }
        checkAnswer(Game.CREATION, "g_light_vs_sun", "יום רביעי")
        checkAnswer(Game.CREATION, "t_luminaries", "נבראו בראשון ונתלו ברקיע ברביעי")
        checkAnswer(Game.CREATION, "t_avot_ten", "בערב שבת בין השמשות")
        checkAnswer(Game.ANIMAL_DIET, "l_cow", "אוכל צמחים")
        checkAnswer(Game.ANIMAL_DIET, "l_lion", "אוכל בשר")
        checkAnswer(Game.ANIMAL_DIET, "l_bear", "אוכל כול")
        checkAnswer(Game.ANIMAL_HOMES, "g_cattle", "רפת")
        checkAnswer(Game.ANIMAL_HOMES, "g_flock", "דיר")
        checkAnswer(Game.ANIMAL_HOMES, "g_pigeons", "שובך")
    }

    @Test fun dailySafetyBanksPreserveIsraeliRulesAndGenizahRespect() {
        fun answerFor(game: Game, group: String, level: Difficulty): String {
            val row = rows(game).single { it[1] == group }
            val stage = quizDeal(listOf(row), level, Random(0)).single()
            assertTrue(stage.matches(stage.choices.indexOf(stage.answer)) == true)
            return stage.answer
        }
        assertEquals("פח כתום", answerFor(Game.RECYCLING, "g_milk_carton", Difficulty.BIG))
        assertEquals("תיבת גניזה", answerFor(Game.RECYCLING, "g_genizah_sheet", Difficulty.BIG))
        assertEquals("פח ירוק ולא סגול", answerFor(Game.RECYCLING, "t_broken_glass", Difficulty.TEEN))
        assertEquals("עצור ותן זכות קדימה", answerFor(Game.ROAD_SAFETY, "l_stop_302", Difficulty.LITTLE))
        assertEquals("אין עצירה ואין חניה", answerFor(Game.ROAD_SAFETY, "t_433", Difficulty.TEEN))
        assertEquals("ברעידת אדמה עדיף שטח פתוח ובממד דלת פתוחה", answerFor(Game.EMERGENCY, "t_quake_vs_rocket", Difficulty.TEEN))
        assertEquals("מספר החירום הבינלאומי 112", answerFor(Game.EMERGENCY, "t_112", Difficulty.TEEN))
    }

    @Test fun shabbatAndPrayerBanksPreserveCustomsAndSources() {
        fun answerFor(game: Game, group: String, level: Difficulty): String {
            val row = rows(game).single { it[1] == group }
            val stage = quizDeal(listOf(row), level, Random(0)).single()
            assertTrue(stage.matches(stage.choices.indexOf(stage.answer)) == true)
            return stage.answer
        }
        assertEquals("בברכת שומע תפילה", answerFor(Game.PRAYER_ORDER, "t_aneinu_yachid", Difficulty.TEEN))
        assertEquals("ברכה בפני עצמה בין גואל ישראל לרפאנו", answerFor(Game.PRAYER_ORDER, "t_aneinu_shatz", Difficulty.TEEN))
        assertEquals("מברכת קודם ואחר כך מדליקה", answerFor(Game.SHABBAT_HAVDALAH, "t_candles_sephardi", Difficulty.TEEN))
        assertEquals("מדליקה, מכסה עיניים ומברכת", answerFor(Game.SHABBAT_HAVDALAH, "t_candles_ashkenaz", Difficulty.TEEN))
        assertEquals("יין, קידוש, נר, הבדלה וזמן בלי בשמים", answerFor(Game.SHABBAT_HAVDALAH, "t_yaknehaz", Difficulty.TEEN))
        assertEquals("אוכל מתוך פסולת, ביד ולאלתר", answerFor(Game.SHABBAT_MELACHOT, "g_borer", Difficulty.BIG))
        assertEquals("שתיהן אסורות מדאורייתא", answerFor(Game.SHABBAT_MELACHOT, "t_av_toladah", Difficulty.TEEN))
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

    @Test fun timeWeatherAndMoonBanksPreserveScienceAndHalacha() {
        fun answerFor(game: Game, group: String, level: Difficulty): String {
            val row = rows(game).single { it[1] == group }
            val stage = quizDeal(listOf(row), level, Random(0)).single()
            assertTrue(stage.matches(stage.choices.indexOf(stage.answer)) == true)
            return stage.answer
        }
        assertEquals("יום ראשון", answerFor(Game.WEEKDAYS, "b_after_shabbat", Difficulty.BABY))
        assertEquals("יום ראשון", answerFor(Game.WEEKDAYS, "l_plus2_fri", Difficulty.LITTLE))
        assertEquals("עשר מעלות", answerFor(Game.WEATHER, "t_diff_neg", Difficulty.TEEN))
        assertEquals("שלושים ושתיים מעלות פרנהייט", answerFor(Game.WEATHER, "t_f_freeze", Difficulty.TEEN))
        assertEquals("רק במולד הלבנה בראש חודש", answerFor(Game.MOON_PHASES, "t_solar_eclipse", Difficulty.TEEN))
        assertEquals("רק בירח מלא בטו בחודש", answerFor(Game.MOON_PHASES, "t_lunar_eclipse", Difficulty.TEEN))
        assertEquals("אחרי שבעה ימים מהמולד", answerFor(Game.MOON_PHASES, "t_kl_sephardi", Difficulty.TEEN))
        assertEquals("אחרי שלושה ימים מהמולד", answerFor(Game.MOON_PHASES, "t_kl_ashkenaz", Difficulty.TEEN))
        assertEquals("מיד כשנראית הלבנה ונהנים מאורה", answerFor(Game.MOON_PHASES, "t_kl_yemen", Difficulty.TEEN))
    }

    @Test fun economyBanksVerifyCurrencyMathDealsAndExchangeRates() {
        fun answerFor(game: Game, group: String, level: Difficulty): String {
            val row = rows(game).single { it[1] == group }
            val stage = quizDeal(listOf(row), level, Random(0)).single()
            assertTrue(stage.matches(stage.choices.indexOf(stage.answer)) == true)
            assertTrue(stage.choices.all { it.toIntOrNull() == null })
            return stage.answer
        }
        assertEquals("ארבעה פריטים: חמישים, עשרים, שניים ואחד", answerFor(Game.SHEKELS, "t_min_73", Difficulty.TEEN))
        assertEquals("שבעה שקלים", answerFor(Game.SHEKELS, "g_change_20_13", Difficulty.BIG))
        assertEquals("אריזת מאתיים וחמישים הגרם בארבעה שקלים למאה גרם", answerFor(Game.SMART_SHOPPING, "t_unit_trap_250_400", Difficulty.TEEN))
        assertEquals("שתי ההצעות שוות בדיוק, חמישה עשר שקלים", answerFor(Game.SMART_SHOPPING, "t_25pct_vs_5ils", Difficulty.TEEN))
        assertEquals("שלושים אחוזי הנחה על כל פריט", answerFor(Game.SMART_SHOPPING, "t_second_half_vs_30", Difficulty.TEEN))
        assertEquals("שלוש מאות ושמונים שקלים לפי שער המכירה", answerFor(Game.CURRENCY, "t_buy_fx_counter", Difficulty.TEEN))
        assertEquals("שלוש מאות ותשעים שקלים לפי שער הקנייה", answerFor(Game.CURRENCY, "t_sell_fx_counter", Difficulty.TEEN))
        assertEquals("השקל התחזק והמוצר נעשה זול יותר בשקלים", answerFor(Game.CURRENCY, "t_strong_shekel", Difficulty.TEEN))
    }

    @Test fun clocksAndDurationBanksVerifyTimeFormatsAndElapsedMath() {
        fun answerFor(game: Game, group: String, level: Difficulty): String {
            val row = rows(game).single { it[1] == group }
            val stage = quizDeal(listOf(row), level, Random(0)).single()
            assertTrue(stage.matches(stage.choices.indexOf(stage.answer)) == true)
            assertTrue(stage.choices.all { it.toIntOrNull() == null })
            return stage.answer
        }
        assertEquals("ארבע וחצי אחר הצהריים", answerFor(Game.DIGITAL_CLOCK, "t_1630", Difficulty.TEEN))
        assertEquals("שתים עשרה ורבע בלילה", answerFor(Game.DIGITAL_CLOCK, "t_0015", Difficulty.TEEN))
        assertEquals("19:00", answerFor(Game.DIGITAL_CLOCK, "t_to_1900", Difficulty.TEEN))
        assertEquals("04:45", answerFor(Game.DIGITAL_DURATION, "g_candles_back", Difficulty.BIG))
        assertEquals("00:15", answerFor(Game.DIGITAL_DURATION, "t_midnight_cross", Difficulty.TEEN))
        assertEquals("16:10", answerFor(Game.DIGITAL_DURATION, "t_two_steps_1510", Difficulty.TEEN))
        assertEquals("עשרים וחמש דקות", answerFor(Game.DIGITAL_DURATION, "t_bus_wait_1620", Difficulty.TEEN))
        assertEquals("רבע עיגול, חמש עשרה דקות", answerFor(Game.ANALOG_DURATION, "g_quarter_slice", Difficulty.BIG))
        assertEquals("השעה ארבע ורבע", answerFor(Game.ANALOG_DURATION, "t_235_plus_1h40", Difficulty.TEEN))
        assertEquals("השעה שתיים וחמישים", answerFor(Game.ANALOG_DURATION, "t_back_415_1h25", Difficulty.TEEN))
    }

    @Test fun measurementAndEmotionBanksVerifyRulerTareAndEmpathy() {
        fun answerFor(game: Game, group: String, level: Difficulty): String {
            val row = rows(game).single { it[1] == group }
            val stage = quizDeal(listOf(row), level, Random(0)).single()
            assertTrue(stage.matches(stage.choices.indexOf(stage.answer)) == true)
            assertTrue(stage.choices.all { it.toIntOrNull() == null })
            return stage.answer
        }
        assertEquals("שישה סנטימטרים", answerFor(Game.LENGTH_MEASURE, "g_start_at_1", Difficulty.BIG))
        assertEquals("שבעים ושלושה מילימטרים", answerFor(Game.LENGTH_MEASURE, "t_73mm", Difficulty.TEEN))
        assertEquals("שבעה סנטימטרים ושבעה מילימטרים", answerFor(Game.LENGTH_MEASURE, "t_broken_35_112", Difficulty.TEEN))
        assertEquals("איפוס הקערה טרה", answerFor(Game.KITCHEN_MEASURE, "t_tare_button", Difficulty.TEEN))
        assertEquals("שלוש מאות וחמישים גרם", answerFor(Game.KITCHEN_MEASURE, "t_tare_math", Difficulty.TEEN))
        assertEquals("ליטר אחד, אלף מיליליטר", answerFor(Game.KITCHEN_MEASURE, "t_double_challah", Difficulty.TEEN))
        assertEquals("מאתיים וחמישים מיליליטר", answerFor(Game.KITCHEN_MEASURE, "t_half_challah", Difficulty.TEEN))
        assertEquals("גבות מורמות, עיניים פקוחות לרווחה ופה פתוח בעיגול", answerFor(Game.EMOTIONS, "l_build_surprised", Difficulty.LITTLE))
        assertEquals("לגשת אליו, לשאול לשלומו ולקרוא לעזרה", answerFor(Game.EMOTIONS, "g_empathy_fall", Difficulty.BIG))
    }

    @Test fun classicPuzzleBanksVerifyOptimalMovesAndMagicSums() {
        fun answerFor(game: Game, group: String, level: Difficulty): String {
            val row = rows(game).single { it[1] == group }
            val stage = quizDeal(listOf(row), level, Random(0)).single()
            assertTrue(stage.matches(stage.choices.indexOf(stage.answer)) == true)
            assertTrue(stage.choices.all { it.toIntOrNull() == null })
            return stage.answer
        }
        assertEquals("שבע חציות", answerFor(Game.RIVER_CROSSING, "g_wgc_7_moves", Difficulty.BIG))
        assertEquals("אחת עשרה חציות", answerFor(Game.RIVER_CROSSING, "t_3s_3w_moves", Difficulty.TEEN))
        assertEquals("שבע עשרה דקות", answerFor(Game.RIVER_CROSSING, "t_bridge_1_2_5_10", Difficulty.TEEN))
        assertEquals("שמונה עשרה דקות", answerFor(Game.RIVER_CROSSING, "t_bridge_1_3_6_8", Difficulty.TEEN))
        assertEquals("שבעה צעדים", answerFor(Game.TOWER_OF_HANOI, "l_3_rings_moves", Difficulty.LITTLE))
        assertEquals("חמישה עשר צעדים", answerFor(Game.TOWER_OF_HANOI, "g_4_rings_moves", Difficulty.BIG))
        assertEquals("שלושים ואחד צעדים", answerFor(Game.TOWER_OF_HANOI, "t_5_rings_moves", Difficulty.TEEN))
        assertEquals("עשרים ושישה צעדים", answerFor(Game.TOWER_OF_HANOI, "t_linear_3_rings", Difficulty.TEEN))
        assertEquals("המספר שלושים וארבע", answerFor(Game.MAGIC_SQUARES, "t_4x4_sum", Difficulty.TEEN))
        assertEquals("המספר אפס", answerFor(Game.MAGIC_SQUARES, "t_neg_sum", Difficulty.TEEN))
        assertEquals("המספר עשרים ושבע", answerFor(Game.MAGIC_SQUARES, "t_shift_3x3", Difficulty.TEEN))
    }

    @Test fun matchsticksSymmetryAndRhymesBanksVerifyEquationsAxesAndEndings() {
        fun answerFor(game: Game, group: String, level: Difficulty): String {
            val row = rows(game).single { it[1] == group }
            val stage = quizDeal(listOf(row), level, Random(0)).single()
            assertTrue(stage.matches(stage.choices.indexOf(stage.answer)) == true)
            assertTrue(stage.choices.all { it.toIntOrNull() == null })
            return stage.answer
        }
        assertEquals("שש פחות שלוש שווה שלוש", answerFor(Game.MATCHSTICKS, "l_fix_9_3_3", Difficulty.LITTLE))
        assertEquals("תשע פחות ארבע שווה חמש", answerFor(Game.MATCHSTICKS, "t_2move_5_4_3", Difficulty.TEEN))
        assertEquals("אפס ועוד תשע שווה תשע", answerFor(Game.MATCHSTICKS, "t_2remove_8_8_9", Difficulty.TEEN))
        assertEquals("בונים פירמידה תלת ממדית של ארבעה משולשים", answerFor(Game.MATCHSTICKS, "t_6sticks_4tri", Difficulty.TEEN))
        assertEquals("שני צירי סימטריה", answerFor(Game.SYMMETRY, "g_rect_axes", Difficulty.BIG))
        assertEquals("אפס צירי מראה וסימטריה סיבובית של מאה ושמונים מעלות", answerFor(Game.SYMMETRY, "t_parallelogram", Difficulty.TEEN))
        assertEquals("מינוס שלוש, פסיק שתיים", answerFor(Game.SYMMETRY, "t_coord_y_axis", Difficulty.TEEN))
        assertEquals("חיתול", answerFor(Game.RHYMES, "b_cat", Difficulty.BABY))
        assertEquals("רימון", answerFor(Game.RHYMES, "g_bell", Difficulty.BIG))
        assertEquals("אופניים", answerFor(Game.RHYMES, "g_glasses", Difficulty.BIG))
    }
}
