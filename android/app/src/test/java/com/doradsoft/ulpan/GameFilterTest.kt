package com.doradsoft.ulpan

import android.icu.util.HebrewCalendar
import com.doradsoft.ulpan.moving.ShelfMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameFilterTest {
    private val seasonal = GameFilter(seasonal = true)
    private val gateGames = listOf(Game.GATES, Game.TOUR, Game.TEMPLE)
    private val fractionGames = listOf(Game.FRACTIONS, Game.BASKET, Game.SCALES, Game.SLICES)
    private val arithmeticGames = listOf(Game.ADDITION, Game.SHELF_NUMBERS, Game.SHELF_ADD,
        Game.SHELF_SUBTRACT, Game.SHELF_MULTIPLY, Game.WORD_PROBLEMS, Game.SUM_PYRAMID, Game.MAGIC_TRIANGLE)
    private val geometryGames = listOf(Game.TRIANGLES, Game.ANGLES, Game.MARK_ANGLES, Game.SHELF_SHAPES)
    private val writingGames = listOf(Game.TYPING, Game.TRACE)
    private val points = listOf(Game.NIQQUD_NAMES, Game.NIQQUD_DRAW, Game.NIQQUD_WORDS)
    private val studyGames = writingGames + Game.ADDITION
    private val observationGames = listOf(Game.DIFFERENCE, Game.HIDDEN)
    private val pictureGames = observationGames + listOf(Game.JIGSAW, Game.MEMORY, Game.SLIDING_PICTURE)
    private val otherVisualGames = listOf(Game.SIZE_COMPARE, Game.PLATES, Game.ARK,
        Game.COLORS, Game.SHELF_COLORS, Game.ANIMAL_SILHOUETTES, Game.MIX_COLORS, Game.SYMBOL_SERIES)
    private val patterns = listOf(Game.ODD_ONE, Game.MOTION_PATTERNS, Game.VISUAL_MATRIX, Game.SHAPE_ANALOGY,
        Game.PATTERN_PATCH, Game.PAPER_FOLDING, Game.SYMMETRY, Game.DIRECTION_ODD)
    private val reading = listOf(Game.WORD_RELATIONS, Game.COMPLETE_SENTENCE, Game.NEXT_SENTENCE, Game.PASSAGES,
        Game.OPPOSITES, Game.SYNONYMS, Game.PLURALS, Game.GENDER_NUMBERS, Game.WORD_ROOTS, Game.PHONEMES, Game.RHYMES, Game.CIPHER, Game.CURSIVE_MATCH, Game.WORD_SEARCH, Game.ARROW_CROSSWORD)
    private val world = listOf(Game.CONTINENTS, Game.CAPITALS, Game.SEA_LAND)
    private val physics = listOf(Game.TRAVEL, Game.ELECTRIC_POWER, Game.WEATHER, Game.MOON_PHASES)
    private val algebra = listOf(Game.SHELF_POWER, Game.ARITHMETIC_SERIES, Game.PICTURE_EQUATIONS,
        Game.HIDDEN_DIGIT, Game.INEQUALITIES)
    private val places = listOf(Game.GATES, Game.TOUR, Game.REFUGE, Game.SANCTITY, Game.JUDEA_SAMARIA_MAP)
    private val anatomy = listOf(Game.CIRCULATION, Game.DIGESTION, Game.NERVES, Game.RESPIRATION, Game.SKELETON, Game.FACE_PARTS)
    private val matter = listOf(Game.STATES, Game.TEMPERATURE, Game.MAGNETS)
    private val taxonomy = listOf(Game.ARK, Game.DOMAINS, Game.KINGDOMS, Game.PHYLA, Game.CLASSES,
        Game.ANIMAL_DIET, Game.ANIMAL_HOMES)
    private val environment = listOf(Game.RECYCLING)
    private val safety = listOf(Game.ROAD_SAFETY, Game.EMERGENCY)
    private val services = setOf(Subcategory.IDF, Subcategory.POLICE, Subcategory.MDA, Subcategory.FIRE_RESCUE)
    private val dedicated = mapOf(
        Subcategory.IDF to listOf(Game.IDF_RANKS, Game.IDF_UNITS, Game.IDF_DEPOT),
        Subcategory.POLICE to listOf(Game.POLICE_RANKS, Game.POLICE_UNITS, Game.POLICE_MAP, Game.POLICE_DEPOT),
        Subcategory.MDA to listOf(Game.MDA_RANKS, Game.MDA_MAP, Game.MDA_DEPOT),
        Subcategory.FIRE_RESCUE to listOf(Game.FIRE_RESCUE_RANKS, Game.FIRE_RESCUE_UNITS, Game.FIRE_RESCUE_MAP, Game.FIRE_RESCUE_DEPOT),
    )
    private val serviceGames = dedicated.mapValues { listOf(Game.EMERGENCY) + it.value }
    private val economics = listOf(Game.SHEKELS, Game.SMART_SHOPPING, Game.CURRENCY)
    private val measurements = listOf(Game.LENGTH_MEASURE, Game.KITCHEN_MEASURE)
    private val emotions = listOf(Game.EMOTIONS)
    private val timeGames = listOf(Game.CLOCK, Game.WEEKDAYS, Game.DIGITAL_CLOCK, Game.DIGITAL_DURATION, Game.ANALOG_DURATION, Game.HEBREW_CALENDAR)
    private val halachaGames = listOf(Game.ROLES, Game.CAMPS, Game.MEZUZAH, Game.TZITZIT, Game.TEFILLIN,
        Game.KOSHER_KITCHEN, Game.KOSHER_SIGNS, Game.PRAYER_ORDER, Game.OSEH_SHALOM, Game.HAND_WASHING,
            Game.SHABBAT_HAVDALAH, Game.SHABBAT_MELACHOT,
        Game.TERUMOT, Game.LULAV, Game.HANUKKIAH, Game.SHOFAR, Game.BEIN_ADAM, Game.HAMAN)
    private val tanakhGames = listOf(Game.REFUGE, Game.TRIBES, Game.KOSHER_SIGNS, Game.CREATION, Game.HAMAN)
    private val mishnaGames = listOf(Game.TEMPLE, Game.BLESSINGS, Game.FRAGRANCE, Game.SANCTITY, Game.AFTER_BLESSING)
    private val tevetFast = HebrewDay(HebrewCalendar.TEVET, 10)

    @Test
    fun reviewBuildsOfferOnlyTheListedGames() {
        assertEquals(null, parseReviewGames(""))
        val review = parseReviewGames("CURSIVE_MATCH, MAZE")
        assertEquals(setOf(Game.CURSIVE_MATCH, Game.MAZE), review)
        assertEquals(review, GameFilter().games(tevetFast, review).toSet())
        assertEquals(Game.entries, GameFilter().games(tevetFast, null))
    }

    @Test
    fun everySubcategoryBelongsToItsLabeledParent() {
        val hierarchy = mapOf(
            Category.MATH to setOf(Subcategory.ARITHMETIC, Subcategory.FRACTIONS,
                Subcategory.GEOMETRY, Subcategory.ALGEBRA),
            Category.DAILY_LIFE to setOf(Subcategory.TIME, Subcategory.SAFETY, Subcategory.ENVIRONMENT, Subcategory.ECONOMICS, Subcategory.MEASUREMENTS, Subcategory.EMOTIONS) + services,
            Category.HEBREW to setOf(Subcategory.READING, Subcategory.WRITING, Subcategory.NIQQUD,
                Subcategory.ARTICULATION),
            Category.TORAH to setOf(Subcategory.PARASHA, Subcategory.TANAKH, Subcategory.MISHNA, Subcategory.HALACHA, Subcategory.JERUSALEM),
            Category.HISTORY to setOf(Subcategory.YISHUV),
            Category.LOGIC to setOf(Subcategory.VISUAL_PERCEPTION, Subcategory.PUZZLES, Subcategory.MEMORY,
                Subcategory.QUANTITY, Subcategory.DIGITAL_SYSTEMS),
            Category.SCIENCE to setOf(Subcategory.PHYSICS),
            Category.GEOGRAPHY to setOf(Subcategory.DIRECTIONS, Subcategory.GEOGRAPHY, Subcategory.WORLD),
            Category.BIOLOGY to setOf(Subcategory.ANATOMY, Subcategory.PHYSIOLOGY),
            Category.CHEMISTRY to setOf(Subcategory.MATTER, Subcategory.ATOM),
            Category.TAXONOMY to setOf(Subcategory.TAXONOMY),
            Category.ELECTRONICS to setOf(Subcategory.LOW_VOLTAGE),
            Category.LANGUAGES to setOf(Subcategory.LANG_READING, Subcategory.LANG_WRITING,
                Subcategory.LANG_VOCABULARY, Subcategory.LANG_GRAMMAR),
        )
        assertEquals(hierarchy.keys, Category.entries.toSet())
        assertEquals(hierarchy.values.flatten().toSet(), Subcategory.entries.toSet())
        for ((parent, children) in hierarchy) {
            assertTrue(parent.label.isNotBlank())
            assertEquals(parent.name, children, parent.subcategories)
            for (child in children) {
                assertTrue(child.label.isNotBlank())
                assertEquals(child.name, parent, child.category)
            }
        }
    }

    @Test
    fun catalogDerivesCategoriesFromTheAssignedSubcategories() {
        val assignments = mapOf(
            Game.SANCTITY to setOf(Subcategory.MISHNA, Subcategory.GEOGRAPHY),
            Game.JUDEA_SAMARIA_MAP to setOf(Subcategory.GEOGRAPHY),
            Game.CAMPS to setOf(Subcategory.HALACHA),
            Game.TRIBES to setOf(Subcategory.TANAKH),
            Game.NIQQUD_NAMES to setOf(Subcategory.NIQQUD),
            Game.NIQQUD_DRAW to setOf(Subcategory.NIQQUD),
            Game.NIQQUD_WORDS to setOf(Subcategory.NIQQUD),
            Game.ARTICULATION to setOf(Subcategory.ARTICULATION),
            Game.ROLES to setOf(Subcategory.HALACHA),
            Game.REFUGE to setOf(Subcategory.TANAKH, Subcategory.GEOGRAPHY),
            Game.CLOCK to setOf(Subcategory.TIME),
            Game.COMPASS to setOf(Subcategory.DIRECTIONS),
            Game.ANIMAL_SILHOUETTES to setOf(Subcategory.VISUAL_PERCEPTION),
            Game.GATES to setOf(Subcategory.JERUSALEM, Subcategory.READING, Subcategory.GEOGRAPHY),
            Game.TOUR to setOf(Subcategory.JERUSALEM, Subcategory.GEOGRAPHY),
            Game.TEMPLE to setOf(Subcategory.JERUSALEM, Subcategory.MISHNA),
            Game.FRACTIONS to setOf(Subcategory.FRACTIONS),
            Game.BASKET to setOf(Subcategory.FRACTIONS),
            Game.SCALES to setOf(Subcategory.FRACTIONS),
            Game.TYPING to setOf(Subcategory.WRITING, Subcategory.PARASHA),
            Game.TRACE to setOf(Subcategory.WRITING, Subcategory.PARASHA),
            Game.ADDITION to setOf(Subcategory.ARITHMETIC),
            Game.DIFFERENCE to setOf(Subcategory.VISUAL_PERCEPTION),
            Game.HIDDEN to setOf(Subcategory.VISUAL_PERCEPTION),
            Game.JIGSAW to setOf(Subcategory.PUZZLES),
            Game.MEMORY to setOf(Subcategory.MEMORY),
            Game.SLICES to setOf(Subcategory.FRACTIONS),
            Game.SIZE_COMPARE to setOf(Subcategory.VISUAL_PERCEPTION),
            Game.PLATES to setOf(Subcategory.VISUAL_PERCEPTION),
            Game.ARK to setOf(Subcategory.VISUAL_PERCEPTION, Subcategory.TAXONOMY),
            Game.NUMBERS to setOf(Subcategory.QUANTITY),
            Game.TRIANGLES to setOf(Subcategory.GEOMETRY),
            Game.ANGLES to setOf(Subcategory.GEOMETRY),
            Game.MARK_ANGLES to setOf(Subcategory.GEOMETRY),
            Game.COLORS to setOf(Subcategory.VISUAL_PERCEPTION),
            Game.BLESSINGS to setOf(Subcategory.MISHNA),
            Game.FRAGRANCE to setOf(Subcategory.MISHNA),
            Game.SHELF_NUMBERS to setOf(Subcategory.ARITHMETIC),
            Game.SHELF_COLORS to setOf(Subcategory.VISUAL_PERCEPTION),
            Game.SHELF_SHAPES to setOf(Subcategory.GEOMETRY),
            Game.SHELF_ADD to setOf(Subcategory.ARITHMETIC),
            Game.SHELF_SUBTRACT to setOf(Subcategory.ARITHMETIC),
            Game.SHELF_MULTIPLY to setOf(Subcategory.ARITHMETIC),
            Game.SHELF_POWER to setOf(Subcategory.ALGEBRA),
            Game.MIX_COLORS to setOf(Subcategory.VISUAL_PERCEPTION),
            Game.CIRCULATION to setOf(Subcategory.ANATOMY),
            Game.DIGESTION to setOf(Subcategory.ANATOMY),
            Game.NERVES to setOf(Subcategory.ANATOMY),
            Game.RESPIRATION to setOf(Subcategory.ANATOMY),
            Game.SKELETON to setOf(Subcategory.ANATOMY),
            Game.HORMONES to setOf(Subcategory.PHYSIOLOGY),
            Game.STATES to setOf(Subcategory.MATTER),
            Game.TEMPERATURE to setOf(Subcategory.MATTER),
            Game.MAGNETS to setOf(Subcategory.MATTER),
            Game.ELEMENTS to setOf(Subcategory.ATOM),
            Game.DOMAINS to setOf(Subcategory.TAXONOMY),
            Game.KINGDOMS to setOf(Subcategory.TAXONOMY),
            Game.PHYLA to setOf(Subcategory.TAXONOMY),
            Game.CLASSES to setOf(Subcategory.TAXONOMY),
            Game.CIRCUIT to setOf(Subcategory.LOW_VOLTAGE),
            Game.LOGIC_GATES to setOf(Subcategory.DIGITAL_SYSTEMS),
            Game.SYMBOL_SERIES to setOf(Subcategory.VISUAL_PERCEPTION),
            Game.ARITHMETIC_SERIES to setOf(Subcategory.ALGEBRA),
            Game.ODD_ONE to setOf(Subcategory.VISUAL_PERCEPTION),
            Game.MOTION_PATTERNS to setOf(Subcategory.VISUAL_PERCEPTION),
            Game.VISUAL_MATRIX to setOf(Subcategory.VISUAL_PERCEPTION),
            Game.SHAPE_ANALOGY to setOf(Subcategory.VISUAL_PERCEPTION),
            Game.PATTERN_PATCH to setOf(Subcategory.VISUAL_PERCEPTION),
            Game.PAPER_FOLDING to setOf(Subcategory.VISUAL_PERCEPTION),
            Game.NUMBER_FIGURES to setOf(Subcategory.QUANTITY),
            Game.PICTURE_EQUATIONS to setOf(Subcategory.ALGEBRA),
            Game.HIDDEN_DIGIT to setOf(Subcategory.ALGEBRA),
            Game.INEQUALITIES to setOf(Subcategory.ALGEBRA),
            Game.WORD_PROBLEMS to setOf(Subcategory.ARITHMETIC),
            Game.TRAVEL to setOf(Subcategory.PHYSICS),
            Game.ELECTRIC_POWER to setOf(Subcategory.PHYSICS, Subcategory.LOW_VOLTAGE),
            Game.WORD_RELATIONS to setOf(Subcategory.READING),
            Game.COMPLETE_SENTENCE to setOf(Subcategory.READING),
            Game.NEXT_SENTENCE to setOf(Subcategory.READING),
            Game.PASSAGES to setOf(Subcategory.READING),
            Game.DOT_PUZZLES to setOf(Subcategory.QUANTITY),
            Game.CONTINENTS to setOf(Subcategory.WORLD),
            Game.CAPITALS to setOf(Subcategory.WORLD),
            Game.FIRST_ZION to setOf(Subcategory.YISHUV),
            Game.CHIEF_RABBIS to setOf(Subcategory.YISHUV),
            Game.OPPOSITES to setOf(Subcategory.READING),
            Game.SYNONYMS to setOf(Subcategory.READING),
            Game.PLURALS to setOf(Subcategory.READING),
            Game.MEZUZAH to setOf(Subcategory.HALACHA),
            Game.TZITZIT to setOf(Subcategory.HALACHA),
            Game.TEFILLIN to setOf(Subcategory.HALACHA),
            Game.AFTER_BLESSING to setOf(Subcategory.MISHNA),
            Game.KOSHER_KITCHEN to setOf(Subcategory.HALACHA),
            Game.KOSHER_SIGNS to setOf(Subcategory.TANAKH, Subcategory.HALACHA),
            Game.CREATION to setOf(Subcategory.TANAKH),
            Game.ANIMAL_DIET to setOf(Subcategory.TAXONOMY),
            Game.ANIMAL_HOMES to setOf(Subcategory.TAXONOMY),
            Game.RECYCLING to setOf(Subcategory.ENVIRONMENT),
            Game.ROAD_SAFETY to setOf(Subcategory.SAFETY),
            Game.EMERGENCY to services + Subcategory.SAFETY,
            Game.PRAYER_ORDER to setOf(Subcategory.HALACHA),
            Game.OSEH_SHALOM to setOf(Subcategory.HALACHA),
            Game.HAND_WASHING to setOf(Subcategory.HALACHA),
            Game.SHABBAT_HAVDALAH to setOf(Subcategory.HALACHA),
            Game.SHABBAT_MELACHOT to setOf(Subcategory.HALACHA),
            Game.TERUMOT to setOf(Subcategory.HALACHA),
            Game.LULAV to setOf(Subcategory.HALACHA),
            Game.HANUKKIAH to setOf(Subcategory.HALACHA),
            Game.SHOFAR to setOf(Subcategory.HALACHA),
            Game.BEIN_ADAM to setOf(Subcategory.HALACHA),
            Game.GENDER_NUMBERS to setOf(Subcategory.READING),
            Game.WORD_ROOTS to setOf(Subcategory.READING),
            Game.PHONEMES to setOf(Subcategory.READING),
            Game.WEEKDAYS to setOf(Subcategory.TIME),
            Game.WEATHER to setOf(Subcategory.PHYSICS),
            Game.MOON_PHASES to setOf(Subcategory.PHYSICS),
            Game.SHEKELS to setOf(Subcategory.ECONOMICS),
            Game.SMART_SHOPPING to setOf(Subcategory.ECONOMICS),
            Game.CURRENCY to setOf(Subcategory.ECONOMICS),
            Game.DIGITAL_CLOCK to setOf(Subcategory.TIME),
            Game.DIGITAL_DURATION to setOf(Subcategory.TIME),
            Game.ANALOG_DURATION to setOf(Subcategory.TIME),
            Game.LENGTH_MEASURE to setOf(Subcategory.MEASUREMENTS),
            Game.KITCHEN_MEASURE to setOf(Subcategory.MEASUREMENTS),
            Game.EMOTIONS to setOf(Subcategory.EMOTIONS),
            Game.RIVER_CROSSING to setOf(Subcategory.PUZZLES),
            Game.TOWER_OF_HANOI to setOf(Subcategory.PUZZLES),
            Game.MAGIC_SQUARES to setOf(Subcategory.PUZZLES),
            Game.MATCHSTICKS to setOf(Subcategory.PUZZLES),
            Game.SYMMETRY to setOf(Subcategory.VISUAL_PERCEPTION),
            Game.RHYMES to setOf(Subcategory.READING),
            Game.FACE_PARTS to setOf(Subcategory.ANATOMY),
            Game.DIRECTION_ODD to setOf(Subcategory.VISUAL_PERCEPTION),
            Game.CIPHER to setOf(Subcategory.READING, Subcategory.PUZZLES),
            Game.CURSIVE_MATCH to setOf(Subcategory.READING),
            Game.MAZE to setOf(Subcategory.PUZZLES),
            Game.GYRO_MAZE to setOf(Subcategory.PUZZLES),
            Game.CHESS to setOf(Subcategory.PUZZLES),
            Game.CHECKERS to setOf(Subcategory.PUZZLES),
            Game.PEG_SOLITAIRE to setOf(Subcategory.PUZZLES),
            Game.SUDOKU to setOf(Subcategory.PUZZLES),
            Game.LIGHT_SEQUENCE to setOf(Subcategory.MEMORY),
            Game.BLOCK_MODELS to setOf(Subcategory.PUZZLES),
            Game.TANGRAM to setOf(Subcategory.PUZZLES),
            Game.SLIDING_PICTURE to setOf(Subcategory.PUZZLES),
            Game.PARKING to setOf(Subcategory.PUZZLES),
            Game.WAREHOUSE to setOf(Subcategory.PUZZLES),
            Game.COLOR_PATHS to setOf(Subcategory.PUZZLES),
            Game.WORD_SEARCH to setOf(Subcategory.READING),
            Game.ARROW_CROSSWORD to setOf(Subcategory.READING),
            Game.SUM_PYRAMID to setOf(Subcategory.ARITHMETIC),
            Game.MAGIC_TRIANGLE to setOf(Subcategory.ARITHMETIC),
            Game.HAMAN to setOf(Subcategory.TANAKH, Subcategory.HALACHA),
            Game.SEA_LAND to setOf(Subcategory.WORLD),
            Game.HEBREW_CALENDAR to setOf(Subcategory.TIME),
            Game.LANG_DAILY to setOf(Subcategory.LANG_VOCABULARY, Subcategory.LANG_WRITING),
            Game.LANG_TALK to setOf(Subcategory.LANG_GRAMMAR, Subcategory.LANG_READING),
            Game.LANG_TORAH to setOf(Subcategory.LANG_VOCABULARY, Subcategory.LANG_READING),
            Game.LANG_ROOM to setOf(Subcategory.LANG_VOCABULARY, Subcategory.LANG_GRAMMAR),
            Game.LANG_STORY to setOf(Subcategory.LANG_READING, Subcategory.LANG_VOCABULARY),
            Game.LANG_SHOP to setOf(Subcategory.LANG_VOCABULARY, Subcategory.LANG_GRAMMAR),
        ) + dedicated.flatMap { (topic, cards) -> cards.map { it to setOf(topic) } }
        assertEquals(assignments, Game.entries.associateWith { it.subcategories })
        for ((game, children) in assignments) {
            assertEquals(game.name, children.map { it.category }.toSet(), game.categories)
        }
    }

    @Test
    fun eachShelfActivityOpensItsOwnModeWithThatModesDifficultyLevels() {
        val modes = mapOf(
            Game.SHELF_NUMBERS to ShelfMode.NUMBER,
            Game.SHELF_COLORS to ShelfMode.COLOR,
            Game.SHELF_SHAPES to ShelfMode.GEOMETRY,
            Game.SHELF_ADD to ShelfMode.ADD,
            Game.SHELF_SUBTRACT to ShelfMode.SUBTRACT,
            Game.SHELF_MULTIPLY to ShelfMode.MULTIPLY,
            Game.SHELF_POWER to ShelfMode.POWER,
        )
        assertEquals(modes, Game.entries.associateWith { it.shelfMode }.filterValues { it != null })
        assertEquals(ShelfMode.entries.toSet(), modes.values.toSet())
        for ((game, mode) in modes) {
            assertEquals(game.name, mode.levels, game.levels)
            assertTrue(game.name, game.dates.isEmpty() && game.parashot.isEmpty())
        }
    }

    @Test
    fun studyGamesCoverEveryReadingAndOccasionIncludingHandwritingForBeginners() {
        for (game in studyGames) {
            assertEquals(game.name, Parasha.entries.toSet(), game.parashot)
            assertEquals(game.name, Occasion.entries.toSet(), game.dates)
        }
        val writing = seasonal.copy(selected = true, subcategories = setOf(Subcategory.WRITING))
        assertEquals(writingGames, writing.games(tevetFast))
        assertTrue(writing.copy(age = Difficulty.BABY).games(tevetFast).isEmpty())
        assertEquals(writingGames, writing.copy(seasonal = false).games(tevetFast))
    }

    @Test
    fun logicGamesFollowTheirReadingsAndFestivals() {
        val logic = seasonal.copy(selected = true, subcategories = Category.LOGIC.subcategories)
        val readings = Parasha.entries.takeWhile { it != Parasha.MISHPATIM } + setOf(Parasha.BAMIDBAR,
            Parasha.VAETCHANAN, Parasha.EIKEV, Parasha.KI_TAVO)
        for (portion in Parasha.entries) {
            val date = HebrewDay(HebrewCalendar.HESHVAN, 1, setOf(portion))
            val pictures = if (portion in readings) pictureGames else emptyList()
            val otherGames = when (portion) {
                Parasha.BERESHIT -> listOf(Game.SIZE_COMPARE, Game.ANIMAL_SILHOUETTES)
                Parasha.NOACH -> listOf(Game.SIZE_COMPARE, Game.ARK, Game.ANIMAL_SILHOUETTES)
                Parasha.VAYERA -> listOf(Game.PLATES)
                Parasha.SHEMINI, Parasha.REEH -> listOf(Game.ARK)
                Parasha.SHLACH, Parasha.KI_TETZE, Parasha.TERUMAH, Parasha.BEHAALOTCHA -> listOf(Game.NUMBERS)
                else -> emptyList()
            }
            assertEquals(portion.name, (pictures + otherGames).sortedBy { it.ordinal }, logic.games(date))
        }
        for (day in 8..22) {
            val pesach = HebrewDay(HebrewCalendar.NISAN, day)
            val sukkot = HebrewDay(HebrewCalendar.TISHRI, day)
            assertEquals("Nisan $day", if (day in 9..21) pictureGames else emptyList(), logic.games(pesach))
            assertEquals("Tishri $day", if (day in 11..21) pictureGames else emptyList(), logic.games(sukkot))
        }
        assertEquals(pictureGames, logic.games(HebrewDay(HebrewCalendar.SIVAN, 6)))
        assertEquals(listOf(Game.NUMBERS), logic.games(HebrewDay(HebrewCalendar.KISLEV, 25)))
    }

    @Test
    fun selectingAParentIncludesAllItsGamesWhileAChildExcludesItsSiblings() {
        val byParent = mapOf(
            Category.MATH to (fractionGames + arithmeticGames + geometryGames + algebra).sortedBy { it.ordinal },
            Category.DAILY_LIFE to (timeGames + safety + dedicated.values.flatten() + environment + economics + measurements + emotions).sortedBy { it.ordinal },
            Category.HEBREW to listOf(Game.GATES) + writingGames + points + Game.ARTICULATION + reading,
            Category.TORAH to (gateGames + writingGames + mishnaGames + halachaGames + tanakhGames).distinct().sortedBy { it.ordinal },
            Category.HISTORY to listOf(Game.FIRST_ZION, Game.CHIEF_RABBIS),
            Category.LOGIC to (pictureGames + otherVisualGames + Game.NUMBERS + Game.LOGIC_GATES + patterns + Game.NUMBER_FIGURES + Game.DOT_PUZZLES + Game.RIVER_CROSSING + Game.TOWER_OF_HANOI + Game.MAGIC_SQUARES + Game.MATCHSTICKS + Game.CIPHER + Game.MAZE + Game.GYRO_MAZE + Game.CHESS + Game.CHECKERS + Game.PEG_SOLITAIRE + Game.SUDOKU + Game.LIGHT_SEQUENCE + Game.BLOCK_MODELS + Game.TANGRAM + Game.PARKING + Game.WAREHOUSE + Game.COLOR_PATHS).sortedBy { it.ordinal },
            Category.SCIENCE to physics,
            Category.GEOGRAPHY to (places + Game.COMPASS + world).sortedBy { it.ordinal },
            Category.BIOLOGY to (anatomy + Game.HORMONES).sortedBy { it.ordinal },
            Category.CHEMISTRY to matter + Game.ELEMENTS,
            Category.TAXONOMY to taxonomy,
            Category.ELECTRONICS to listOf(Game.CIRCUIT, Game.ELECTRIC_POWER),
        )
        val byChild = mapOf(
            Subcategory.ALGEBRA to algebra,
            Subcategory.ARITHMETIC to arithmeticGames,
            Subcategory.TIME to timeGames,
            Subcategory.SAFETY to safety, Subcategory.ENVIRONMENT to environment,
            Subcategory.ECONOMICS to economics,
            Subcategory.MEASUREMENTS to measurements,
            Subcategory.EMOTIONS to emotions,
            Subcategory.DIRECTIONS to listOf(Game.COMPASS),
            Subcategory.GEOGRAPHY to places,
            Subcategory.WORLD to world, Subcategory.PHYSICS to physics,
            Subcategory.HALACHA to halachaGames,
            Subcategory.NIQQUD to points,
            Subcategory.ARTICULATION to listOf(Game.ARTICULATION),
            Subcategory.TANAKH to tanakhGames,
            Subcategory.GEOMETRY to geometryGames,
            Subcategory.FRACTIONS to fractionGames,
            Subcategory.READING to listOf(Game.GATES) + reading,
            Subcategory.WRITING to writingGames,
            Subcategory.PARASHA to writingGames,
            Subcategory.JERUSALEM to gateGames,
            Subcategory.YISHUV to listOf(Game.FIRST_ZION, Game.CHIEF_RABBIS),
            Subcategory.MISHNA to mishnaGames,
            Subcategory.VISUAL_PERCEPTION to observationGames + otherVisualGames + patterns,
            Subcategory.PUZZLES to listOf(Game.JIGSAW, Game.RIVER_CROSSING, Game.TOWER_OF_HANOI, Game.MAGIC_SQUARES, Game.MATCHSTICKS, Game.CIPHER, Game.MAZE, Game.GYRO_MAZE, Game.CHESS, Game.CHECKERS, Game.PEG_SOLITAIRE, Game.SUDOKU, Game.BLOCK_MODELS, Game.TANGRAM, Game.SLIDING_PICTURE, Game.PARKING, Game.WAREHOUSE, Game.COLOR_PATHS),
            Subcategory.MEMORY to listOf(Game.MEMORY, Game.LIGHT_SEQUENCE),
            Subcategory.QUANTITY to listOf(Game.NUMBERS, Game.NUMBER_FIGURES, Game.DOT_PUZZLES),
            Subcategory.ANATOMY to anatomy,
            Subcategory.PHYSIOLOGY to listOf(Game.HORMONES),
            Subcategory.MATTER to matter,
            Subcategory.ATOM to listOf(Game.ELEMENTS),
            Subcategory.TAXONOMY to taxonomy,
            Subcategory.DIGITAL_SYSTEMS to listOf(Game.LOGIC_GATES),
            Subcategory.LOW_VOLTAGE to listOf(Game.CIRCUIT, Game.ELECTRIC_POWER),
        ) + serviceGames
        for ((parent, games) in byParent) {
            val filter = GameFilter(selected = true, subcategories = parent.subcategories)
            assertEquals(parent.name, games, filter.games(tevetFast))
            for (child in parent.subcategories) {
                val narrowed = filter.copy(subcategories = setOf(child))
                assertEquals(child.name, byChild[child].orEmpty(), narrowed.games(tevetFast))
            }
        }
    }

    @Test
    fun sectionsFollowEnumOrderAndRepeatMultiTaggedGamesOnlyForDisplay() {
        val filter = GameFilter()
        val games = filter.games(tevetFast)
        val sections = filter.sections(games)
        assertEquals(Category.entries, sections.keys.toList())
        assertEquals(mapOf(Subcategory.TIME to timeGames, Subcategory.SAFETY to safety, Subcategory.ENVIRONMENT to environment, Subcategory.ECONOMICS to economics,
            Subcategory.MEASUREMENTS to measurements, Subcategory.EMOTIONS to emotions) + serviceGames,
            sections[Category.DAILY_LIFE])
        assertEquals(mapOf(Subcategory.DIRECTIONS to listOf(Game.COMPASS), Subcategory.GEOGRAPHY to places, Subcategory.WORLD to world),
            sections[Category.GEOGRAPHY])
        assertEquals(mapOf(Subcategory.ANATOMY to anatomy, Subcategory.PHYSIOLOGY to listOf(Game.HORMONES)),
            sections[Category.BIOLOGY])
        assertEquals(mapOf(Subcategory.MATTER to matter, Subcategory.ATOM to listOf(Game.ELEMENTS)),
            sections[Category.CHEMISTRY])
        assertEquals(mapOf(Subcategory.TAXONOMY to taxonomy), sections[Category.TAXONOMY])
        val math = sections.getValue(Category.MATH)
        assertEquals(listOf(Subcategory.ARITHMETIC, Subcategory.FRACTIONS, Subcategory.GEOMETRY, Subcategory.ALGEBRA),
            math.keys.toList())
        assertEquals(algebra, math[Subcategory.ALGEBRA])
        assertEquals(geometryGames, math[Subcategory.GEOMETRY])
        assertEquals(arithmeticGames, math[Subcategory.ARITHMETIC])
        assertEquals(fractionGames, math[Subcategory.FRACTIONS])
        assertEquals(mapOf(Subcategory.READING to listOf(Game.GATES) + reading, Subcategory.WRITING to writingGames,
            Subcategory.NIQQUD to points, Subcategory.ARTICULATION to listOf(Game.ARTICULATION)),
            sections[Category.HEBREW])
        val torah = sections.getValue(Category.TORAH)
        assertEquals(listOf(Subcategory.PARASHA, Subcategory.TANAKH, Subcategory.MISHNA, Subcategory.HALACHA, Subcategory.JERUSALEM), torah.keys.toList())
        assertEquals(mapOf(Subcategory.YISHUV to listOf(Game.FIRST_ZION, Game.CHIEF_RABBIS)), sections[Category.HISTORY])
        assertEquals(writingGames, torah[Subcategory.PARASHA])
        assertEquals(mishnaGames, torah[Subcategory.MISHNA])
        assertEquals(gateGames, torah[Subcategory.JERUSALEM])
        assertEquals(mapOf(Subcategory.VISUAL_PERCEPTION to observationGames + otherVisualGames + patterns,
            Subcategory.PUZZLES to listOf(Game.JIGSAW, Game.RIVER_CROSSING, Game.TOWER_OF_HANOI, Game.MAGIC_SQUARES, Game.MATCHSTICKS, Game.CIPHER, Game.MAZE, Game.GYRO_MAZE, Game.CHESS, Game.CHECKERS, Game.PEG_SOLITAIRE, Game.SUDOKU, Game.BLOCK_MODELS, Game.TANGRAM, Game.SLIDING_PICTURE, Game.PARKING, Game.WAREHOUSE, Game.COLOR_PATHS),
            Subcategory.MEMORY to listOf(Game.MEMORY, Game.LIGHT_SEQUENCE), Subcategory.QUANTITY to listOf(Game.NUMBERS, Game.NUMBER_FIGURES, Game.DOT_PUZZLES),
            Subcategory.DIGITAL_SYSTEMS to listOf(Game.LOGIC_GATES)),
            sections[Category.LOGIC])
        assertEquals(Game.entries, games)
    }

    @Test
    fun blessingsFollowEikevWithoutAFixedCalendarDate() {
        assertEquals(setOf(Parasha.EIKEV), Game.BLESSINGS.parashot)
        assertTrue(Game.BLESSINGS.dates.isEmpty())
        val mishna = seasonal.copy(selected = true, subcategories = setOf(Subcategory.MISHNA))
        assertEquals(listOf(Game.BLESSINGS, Game.AFTER_BLESSING), mishna.games(HebrewDay.inYear(5786, HebrewCalendar.AV, 18)))
    }

    @Test
    fun sectionsHideUnselectedRowsAndRowsEmptiedByAgeOrSeason() {
        val filter = GameFilter(
            selected = true, seasonal = true, age = Difficulty.LITTLE,
            subcategories = setOf(Subcategory.READING, Subcategory.MISHNA, Subcategory.FRACTIONS),
        )
        assertEquals(
            mapOf(Category.HEBREW to mapOf(Subcategory.READING to listOf(Game.GATES)),
                Category.TORAH to mapOf(Subcategory.MISHNA to listOf(Game.SANCTITY))),
            filter.sections(filter.games(tevetFast)),
        )
        assertTrue(filter.sections(filter.games(tevetFast.copy(day = 11))).isEmpty())
    }

    @Test
    fun threeWeeksIncludeEveryDayFromSeventeenthOfTammuzThroughNinthOfAv() {
        val days = (17..29).map { HebrewDay(HebrewCalendar.TAMUZ, it) } +
            (1..9).map { HebrewDay(HebrewCalendar.AV, it) }
        for (date in days) {
            assertEquals(date.toString(), gateGames + studyGames + Game.SANCTITY, seasonal.games(date))
        }
        assertEquals(emptyList<Game>(), seasonal.games(HebrewDay(HebrewCalendar.TAMUZ, 16)))
        assertEquals(emptyList<Game>(), seasonal.games(HebrewDay(HebrewCalendar.AV, 10)))
    }

    @Test
    fun singleDayOccasionsShowOnlyTheirOwnGames() {
        val occasions = mapOf(
            HebrewDay(HebrewCalendar.IYAR, 28) to listOf(Game.GATES, Game.TOUR) + studyGames,
            HebrewDay(HebrewCalendar.SIVAN, 6) to
                (listOf(Game.FRACTIONS, Game.SLICES) + studyGames + pictureGames).sortedBy { it.ordinal },
        )
        for ((date, games) in occasions) {
            assertEquals(date.toString(), games, seasonal.games(date))
            assertEquals(emptyList<Game>(), seasonal.games(date.copy(day = date.day - 1)))
            assertEquals(emptyList<Game>(), seasonal.games(date.copy(day = date.day + 1)))
        }
    }

    @Test
    fun tevetStartsAWeekEarlyAndIncludesTheFast() {
        for (day in 2..11) {
            val expected = when (day) {
                2 -> studyGames + Game.NUMBERS + Game.HANUKKIAH // last day of Hanukkah in a year with a full Kislev
                in 3..10 -> gateGames + studyGames + Game.SANCTITY
                else -> emptyList()
            }
            assertEquals("Tevet $day", expected, seasonal.games(tevetFast.copy(day = day)))
        }
        assertEquals(gateGames + studyGames + Game.NUMBERS + Game.SANCTITY + Game.HANUKKIAH, seasonal.games(tevetFast.copy(day = 3, shortKislev = true)))
    }

    @Test
    fun adarAndElulStartOnTheFirstDayOfRoshChodeshAndSpanMonthAndYearChanges() {
        fun on(month: Int, day: Int) = seasonal.games(HebrewDay(month, day))
        val adar = listOf(Game.BASKET) + studyGames + Game.HAMAN
        assertTrue(on(HebrewCalendar.SHEVAT, 29).isEmpty())
        assertEquals(adar, on(HebrewCalendar.SHEVAT, 30))
        assertEquals(adar, on(HebrewCalendar.ADAR_1, 1))
        assertEquals(adar, on(HebrewCalendar.ADAR_1, 30))
        assertEquals(adar, on(HebrewCalendar.ADAR, 1))
        assertEquals(adar, on(HebrewCalendar.ADAR, 29))
        assertTrue(on(HebrewCalendar.NISAN, 1).isEmpty())
        val highHolidays = listOf(Game.SCALES) + studyGames + Game.SHOFAR
        assertTrue(on(HebrewCalendar.AV, 29).isEmpty())
        assertEquals(highHolidays, on(HebrewCalendar.AV, 30))
        assertEquals(highHolidays, on(HebrewCalendar.ELUL, 1))
        assertEquals(highHolidays, on(HebrewCalendar.ELUL, 29))
        assertEquals(highHolidays, on(HebrewCalendar.TISHRI, 1))
        assertEquals(highHolidays, on(HebrewCalendar.TISHRI, 10))
        assertEquals((studyGames + pictureGames + Game.LULAV).sortedBy { it.ordinal }, on(HebrewCalendar.TISHRI, 11))
    }

    @Test
    fun eitherTheDateOrTheWeeklyReadingCanMatchAndOtherFiltersStillApply() {
        fun games(year: Int, month: Int, day: Int) = seasonal.games(HebrewDay.inYear(year, month, day))
        assertEquals((listOf(Game.FRACTIONS, Game.SLICES, Game.PLATES) + studyGames + pictureGames).sortedBy { it.ordinal },
            games(5786, HebrewCalendar.HESHVAN, 11))
        assertEquals(listOf(Game.SCALES) + studyGames + Game.BEIN_ADAM, games(5786, HebrewCalendar.IYAR, 8)) // second of a double portion
        assertEquals(studyGames + Game.LULAV + Game.SHOFAR, games(5787, HebrewCalendar.IYAR, 8)) // אמור
        assertEquals(listOf(Game.TEMPLE, Game.BASKET) + studyGames + Game.NUMBERS + Game.SANCTITY + Game.HAMAN, games(5787, HebrewCalendar.ADAR_1, 6))
        val shoftim = HebrewDay.inYear(5786, HebrewCalendar.ELUL, 2)
        assertEquals(listOf(Game.GATES, Game.TOUR, Game.SCALES) + studyGames + Game.REFUGE + Game.SHOFAR, seasonal.games(shoftim))
        val math = seasonal.copy(selected = true, subcategories = Category.MATH.subcategories)
        assertEquals(listOf(Game.SCALES, Game.ADDITION), math.games(shoftim))
        assertEquals(listOf(Game.ADDITION), math.copy(age = Difficulty.BABY).games(shoftim))
        assertEquals(listOf(Game.SCALES) + studyGames + Game.SHOFAR + Game.BEIN_ADAM, seasonal.games(shoftim.copy(parashot = setOf(Parasha.KEDOSHIM))))
    }

    @Test
    fun emptyOrInactiveCategoriesLeaveAllGamesAndSupportedLevelsAvailable() {
        val inactive = GameFilter(subcategories = Category.MATH.subcategories)
        val allSections = GameFilter().sections(Game.entries)
        for (filter in listOf(GameFilter(), GameFilter(selected = true), inactive)) {
            assertEquals(Game.entries, filter.games(tevetFast))
            assertEquals(allSections, filter.sections(Game.entries))
            for (game in Game.entries) assertEquals(game.levels, filter.levelsFor(game))
        }
        assertEquals(gateGames + studyGames + Game.SANCTITY, inactive.copy(seasonal = true).games(tevetFast))
    }

    @Test
    fun sharedAgeBoundariesAndAccessibleDescriptions() {
        assertEquals(listOf("1½–3½", "3½–6½", "6½–10½", "10½+"), Difficulty.entries.map { it.ageRange })
        assertEquals("מגיל שנה וחצי עד גיל שלוש וחצי", Difficulty.BABY.ageDescription)
        assertEquals("מגיל עשר וחצי ומעלה", Difficulty.TEEN.ageDescription)
        assertEquals(setOf(Difficulty.LITTLE, Difficulty.BIG), Game.MIX_COLORS.levels)
    }

    @Test
    fun eachAgeOffersOnlyGamesThatSupportIt() {
        val supported = mapOf(
            Difficulty.BABY to (listOf(Game.GATES, Game.ADDITION, Game.BLESSINGS,
                Game.NUMBERS, Game.SHELF_NUMBERS, Game.SHELF_SHAPES, Game.OPPOSITES, Game.PLURALS,
                Game.KOSHER_KITCHEN, Game.CREATION, Game.ANIMAL_HOMES, Game.RECYCLING, Game.ROAD_SAFETY,
                Game.PRAYER_ORDER, Game.HAND_WASHING, Game.SHABBAT_HAVDALAH, Game.HANUKKIAH, Game.SHOFAR, Game.BEIN_ADAM,
                Game.PHONEMES, Game.WEEKDAYS, Game.WEATHER, Game.MOON_PHASES, Game.SHEKELS,
                Game.LENGTH_MEASURE, Game.KITCHEN_MEASURE, Game.EMOTIONS, Game.TOWER_OF_HANOI, Game.SYMMETRY, Game.RHYMES, Game.FACE_PARTS, Game.DIRECTION_ODD, Game.MAZE, Game.HAMAN, Game.SEA_LAND) + (pictureGames - Game.SLIDING_PICTURE) +
                (otherVisualGames - setOf(Game.MIX_COLORS, Game.ARK)) + Game.DOT_PUZZLES)
                .sortedBy { it.ordinal },
            Difficulty.LITTLE to Game.entries - setOf(
                Game.IDF_RANKS, Game.IDF_UNITS,
                Game.POLICE_RANKS, Game.POLICE_UNITS,
                Game.MDA_RANKS,
                Game.FIRE_RESCUE_RANKS, Game.FIRE_RESCUE_UNITS,
                Game.TEMPLE, Game.MARK_ANGLES, Game.SHELF_SUBTRACT,
                Game.SHELF_MULTIPLY, Game.SHELF_POWER, Game.ARTICULATION, Game.HORMONES, Game.TEMPERATURE,
                Game.MAGNETS, Game.ELEMENTS, Game.DOMAINS, Game.PHYLA, Game.LOGIC_GATES,
                Game.VISUAL_MATRIX, Game.SHAPE_ANALOGY, Game.TRAVEL, Game.ELECTRIC_POWER,
                Game.NUMBER_FIGURES, Game.PICTURE_EQUATIONS, Game.HIDDEN_DIGIT, Game.PASSAGES,
                Game.COMPLETE_SENTENCE, Game.NEXT_SENTENCE, Game.TEFILLIN, Game.WORD_ROOTS,
                Game.SMART_SHOPPING, Game.CURRENCY, Game.CIPHER, Game.FACE_PARTS, Game.HAND_WASHING, Game.LANG_TALK, Game.TANGRAM, Game.ARROW_CROSSWORD, Game.MAGIC_TRIANGLE),
            Difficulty.BIG to Game.entries - setOf(Game.SHELF_POWER, Game.ARTICULATION, Game.HORMONES, Game.DOMAINS, Game.WEEKDAYS, Game.FACE_PARTS, Game.HAND_WASHING,
                Game.DIRECTION_ODD, Game.CURSIVE_MATCH),
            Difficulty.TEEN to Game.entries - setOf(Game.GATES, Game.COLORS, Game.SHELF_COLORS,
                Game.ANIMAL_SILHOUETTES, Game.MIX_COLORS, Game.DOT_PUZZLES, Game.PLURALS,
                Game.ANIMAL_HOMES, Game.PHONEMES, Game.WEEKDAYS, Game.EMOTIONS, Game.RHYMES, Game.FACE_PARTS, Game.HAND_WASHING,
                Game.DIRECTION_ODD, Game.CURSIVE_MATCH, Game.CREATION, Game.ANIMAL_DIET, Game.OSEH_SHALOM),
        )
        for ((level, games) in supported) {
            val filter = GameFilter(age = level)
            val matches = filter.games(tevetFast)
            assertEquals(level.name, games, matches)
            val rows = filter.sections(matches).values.flatMap { it.values }
            assertEquals(level.name, games.toSet(), rows.flatten().toSet())
            for (game in games) assertEquals(game.name, setOf(level), filter.levelsFor(game))
        }
    }

    @Test
    fun toddlerMathSeparatesCountingFromShapesAndOmitsTheOtherShelfActivities() {
        val filter = GameFilter(selected = true, subcategories = Category.MATH.subcategories,
            age = Difficulty.BABY)
        val games = filter.games(tevetFast)
        assertEquals(listOf(Game.ADDITION, Game.SHELF_NUMBERS, Game.SHELF_SHAPES), games)
        assertEquals(mapOf(Category.MATH to mapOf(
            Subcategory.GEOMETRY to listOf(Game.SHELF_SHAPES),
            Subcategory.ARITHMETIC to listOf(Game.ADDITION, Game.SHELF_NUMBERS),
        )), filter.sections(games))
    }

    @Test
    fun agesApplyIndependentlyOfCategoriesAndCombineWithTheCalendar() {
        val teen = seasonal.copy(subcategories = Category.MATH.subcategories, age = Difficulty.TEEN)
        assertEquals(listOf(Game.TOUR, Game.TEMPLE) + studyGames + Game.SANCTITY, teen.games(tevetFast))
        assertEquals(listOf(Game.ADDITION), teen.copy(selected = true).games(tevetFast))
        assertTrue(teen.levelsFor(Game.COLORS).isEmpty())
        val younger = teen.copy(seasonal = false, age = Difficulty.LITTLE)
        assertEquals(setOf(Difficulty.LITTLE), younger.levelsFor(Game.COLORS))
        assertTrue(younger.levelsFor(Game.MARK_ANGLES).isEmpty())
        val allAges = younger.copy(age = null)
        assertEquals(Game.entries, allAges.games(tevetFast))
        assertEquals(Game.COLORS.levels, allAges.levelsFor(Game.COLORS))
        assertEquals(Game.MARK_ANGLES.levels, allAges.levelsFor(Game.MARK_ANGLES))
    }

    @Test
    fun overlappingSubcategoriesMatchOnceInCatalogOrderAtTheSelectedLevel() {
        val filter = GameFilter(
            selected = true,
            subcategories = setOf(Subcategory.MISHNA, Subcategory.READING, Subcategory.JERUSALEM, Subcategory.GEOGRAPHY),
            age = Difficulty.BIG,
        )
        val games = filter.games(tevetFast)
        assertEquals((gateGames + Game.BLESSINGS + Game.FRAGRANCE + Game.REFUGE + Game.SANCTITY + Game.JUDEA_SAMARIA_MAP + Game.AFTER_BLESSING + reading - Game.CURSIVE_MATCH).sortedBy { it.ordinal }, games)
        for (game in games) assertEquals(setOf(Difficulty.BIG), filter.levelsFor(game))
        assertEquals(places, filter.sections(games)[Category.GEOGRAPHY]?.get(Subcategory.GEOGRAPHY))
    }

    @Test
    fun subcategoryAgeAndSeasonMustAllMatchEvenWhenThatLeavesNoGames() {
        val bySubcategory = GameFilter(
            selected = true,
            subcategories = setOf(Subcategory.FRACTIONS, Subcategory.MISHNA, Subcategory.READING),
        )
        assertEquals((listOf(Game.GATES, Game.TEMPLE) + fractionGames + Game.BLESSINGS + Game.FRAGRANCE + Game.SANCTITY + Game.AFTER_BLESSING + reading).sortedBy { it.ordinal }, bySubcategory.games(tevetFast))
        val younger = bySubcategory.copy(age = Difficulty.LITTLE)
        assertEquals(
            (listOf(Game.GATES) + fractionGames + Game.BLESSINGS + Game.FRAGRANCE + Game.SANCTITY + Game.AFTER_BLESSING +
                listOf(Game.WORD_RELATIONS, Game.OPPOSITES, Game.SYNONYMS, Game.PLURALS, Game.GENDER_NUMBERS, Game.PHONEMES, Game.RHYMES, Game.CURSIVE_MATCH, Game.WORD_SEARCH)).sortedBy { it.ordinal },
            younger.games(tevetFast),
        )
        assertEquals(emptySet<Difficulty>(), younger.levelsFor(Game.TEMPLE))
        val combined = younger.copy(seasonal = true)
        assertEquals(listOf(Game.GATES, Game.SANCTITY), combined.games(tevetFast))
        val shavuot = HebrewDay(HebrewCalendar.SIVAN, 6)
        assertEquals(listOf(Game.FRACTIONS, Game.SLICES), combined.games(shavuot))
        assertEquals(emptyList<Game>(), combined.copy(age = Difficulty.BABY).games(shavuot))
    }

    @Test
    fun seriesFilterStatesCoverZeroOneAndMultipleMatches() {
        val seen = mutableSetOf<Game>()
        for (series in GameSeries.entries) {
            assertTrue(series.name, series.title.isNotBlank() && series.subtitle.isNotBlank())
            assertTrue(series.name, series.games.size >= 2)
            for (game in series.games) assertTrue("Duplicate $game", seen.add(game))
        }

        // 0 matching games: series is omitted entirely.
        val babyFilter = GameFilter(age = Difficulty.BABY)
        val babyGeometry = babyFilter.rowItems(babyFilter.games(tevetFast))[Category.MATH]?.get(Subcategory.GEOMETRY).orEmpty()
        assertEquals(listOf(LibraryItem.Single(Game.SHELF_SHAPES)), babyGeometry)
        val tevetFractions = seasonal.rowItems(seasonal.games(tevetFast))[Category.MATH]?.get(Subcategory.FRACTIONS)
        assertEquals(null, tevetFractions)

        // Exactly 1 matching game: rendered as a single standalone card, not a series.
        val babyArithmetic = babyFilter.rowItems(babyFilter.games(tevetFast))[Category.MATH]?.get(Subcategory.ARITHMETIC)
        assertEquals(listOf(LibraryItem.Single(Game.ADDITION), LibraryItem.Single(Game.SHELF_NUMBERS)), babyArithmetic)
        val littleFilter = GameFilter(age = Difficulty.LITTLE)
        val littleGeometry = littleFilter.rowItems(littleFilter.games(tevetFast))[Category.MATH]?.get(Subcategory.GEOMETRY)
        assertEquals(
            listOf(LibraryItem.Single(Game.TRIANGLES), LibraryItem.Single(Game.ANGLES), LibraryItem.Single(Game.SHELF_SHAPES)),
            littleGeometry,
        )
        val littleReading = littleFilter.rowItems(littleFilter.games(tevetFast))[Category.HEBREW]?.get(Subcategory.READING)
        assertEquals(
            listOf(
                LibraryItem.Single(Game.GATES),
                LibraryItem.Single(Game.WORD_RELATIONS),
                LibraryItem.SeriesGroup(GameSeries.VOCABULARY_SERIES, listOf(Game.OPPOSITES, Game.SYNONYMS, Game.PLURALS)),
                LibraryItem.SeriesGroup(GameSeries.HEBREW_GRAMMAR, listOf(Game.PHONEMES, Game.RHYMES, Game.GENDER_NUMBERS)),
                LibraryItem.Single(Game.CURSIVE_MATCH),
                LibraryItem.Single(Game.WORD_SEARCH),
            ),
            littleReading,
        )
        val purim = HebrewDay(HebrewCalendar.ADAR, 14)
        val purimFractions = seasonal.rowItems(seasonal.games(purim))[Category.MATH]?.get(Subcategory.FRACTIONS)
        assertEquals(listOf(LibraryItem.Single(Game.BASKET)), purimFractions)

        // 2 or more matching games: rendered as a Series with only matching games in recommended order.
        val bigFilter = GameFilter(age = Difficulty.BIG)
        val bigGeometry = bigFilter.rowItems(bigFilter.games(tevetFast))[Category.MATH]?.get(Subcategory.GEOMETRY)
        assertEquals(
            listOf(
                LibraryItem.Single(Game.TRIANGLES),
                LibraryItem.SeriesGroup(GameSeries.ANGLES_SERIES, listOf(Game.ANGLES, Game.MARK_ANGLES)),
                LibraryItem.Single(Game.SHELF_SHAPES),
            ),
            bigGeometry,
        )
        val shavuot = HebrewDay(HebrewCalendar.SIVAN, 6)
        val shavuotFractions = seasonal.rowItems(seasonal.games(shavuot))[Category.MATH]?.get(Subcategory.FRACTIONS)
        assertEquals(
            listOf(LibraryItem.SeriesGroup(GameSeries.FRACTIONS_JOURNEY, listOf(Game.FRACTIONS, Game.SLICES))),
            shavuotFractions,
        )
        val littleTaxonomy = littleFilter.rowItems(littleFilter.games(tevetFast))[Category.TAXONOMY]?.get(Subcategory.TAXONOMY)
        assertEquals(
            listOf(
                LibraryItem.Single(Game.ARK),
                LibraryItem.SeriesGroup(GameSeries.LIVING_TAXONOMY, listOf(Game.KINGDOMS, Game.CLASSES)),
                LibraryItem.SeriesGroup(GameSeries.ANIMAL_WORLD, listOf(Game.ANIMAL_HOMES, Game.ANIMAL_DIET)),
            ),
            littleTaxonomy,
        )
        val teenFilter = GameFilter(age = Difficulty.TEEN)
        val teenTaxonomy = teenFilter.rowItems(teenFilter.games(tevetFast))[Category.TAXONOMY]?.get(Subcategory.TAXONOMY)
        assertEquals(
            listOf(
                LibraryItem.Single(Game.ARK),
                LibraryItem.SeriesGroup(GameSeries.LIVING_TAXONOMY, listOf(Game.DOMAINS, Game.KINGDOMS, Game.PHYLA, Game.CLASSES)),
            ),
            teenTaxonomy,
        )
    }

    @Test
    fun lessonEligibilityUsesBothLanguagesAndEachGameAppearsOnlyOnceInRandomPlay() {
        val options = LanguageSelection(StudyLanguage.FRENCH, StudyLanguage.SPANISH)
        val lessons = listOf(Game.LANG_DAILY, Game.LANG_TALK, Game.LANG_TORAH,
            Game.LANG_ROOM, Game.LANG_STORY, Game.LANG_SHOP)
        val missing = GameFilter(languages = options)
        assertEquals(Game.entries - lessons.toSet(), missing.games(tevetFast))
        val selected = missing.copy(selected = true, subcategories = Category.LANGUAGES.subcategories.toSet())
        assertTrue(selected.games(tevetFast).isEmpty())
        for (available in listOf(options.withPrimary(StudyLanguage.ENGLISH), options.withSecondary(StudyLanguage.ENGLISH))) {
            val filter = selected.copy(languages = available)
            assertEquals(lessons, filter.games(tevetFast))
            assertEquals(lessons - Game.LANG_TALK, filter.copy(age = Difficulty.LITTLE).games(tevetFast))
            assertTrue(filter.copy(age = Difficulty.BABY).games(tevetFast).isEmpty())
            assertEquals(listOf(Game.LANG_TALK, Game.LANG_TORAH, Game.LANG_STORY),
                filter.copy(subcategories = setOf(Subcategory.LANG_READING)).games(tevetFast))
        }
    }

    @Test
    fun languagesCategorySupportsHardcodedHebrewPlusPrimaryAndOptionalSecondary() {
        assertEquals(
            listOf("קריאה", "כתיבה", "אוצר מילים", "דקדוק"),
            Category.LANGUAGES.subcategories.map { it.label },
        )
        val initial = LanguageSelection()
        assertEquals("עברית", initial.nativeLabel)
        assertEquals(listOf("עברית", "אנגלית"), initial.activeLanguages)
        val withSecondary = initial.withSecondary(StudyLanguage.FRENCH)
        assertEquals(listOf("עברית", "אנגלית", "צרפתית"), withSecondary.activeLanguages)
        // Selecting the same language as primary clears secondary automatically.
        val deduplicated = withSecondary.withPrimary(StudyLanguage.FRENCH)
        assertEquals(StudyLanguage.FRENCH, deduplicated.primary)
        assertEquals(null, deduplicated.secondary)
        assertEquals(listOf("עברית", "צרפתית"), deduplicated.activeLanguages)
        // Secondary cannot duplicate primary.
        assertEquals(null, deduplicated.withSecondary(StudyLanguage.FRENCH).secondary)
    }
}
