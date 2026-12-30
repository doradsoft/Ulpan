package com.doradsoft.ulpan

import android.text.Html
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.addition.AdditionScreen
import com.doradsoft.ulpan.afterblessing.tableRounds
import com.doradsoft.ulpan.anatomy.anatomyRounds
import com.doradsoft.ulpan.anatomy.facePartRounds
import com.doradsoft.ulpan.articulation.articulationRounds
import com.doradsoft.ulpan.blessings.BlessingsScreen
import com.doradsoft.ulpan.blessings.FragranceScreen
import com.doradsoft.ulpan.boards.checkersRounds
import com.doradsoft.ulpan.boards.chessRounds
import com.doradsoft.ulpan.boards.lightSequenceRounds
import com.doradsoft.ulpan.boards.blockModelsRounds
import com.doradsoft.ulpan.boards.TangramScreen
import com.doradsoft.ulpan.boards.slidingPictureRounds
import com.doradsoft.ulpan.boards.ParkingScreen
import com.doradsoft.ulpan.boards.WarehouseScreen
import com.doradsoft.ulpan.boards.ServiceScreen
import com.doradsoft.ulpan.boards.ServiceMapScreen
import com.doradsoft.ulpan.boards.ColorPathsScreen
import com.doradsoft.ulpan.boards.WordSearchScreen
import com.doradsoft.ulpan.boards.ArrowCrosswordScreen
import com.doradsoft.ulpan.boards.sumPyramidRounds
import com.doradsoft.ulpan.boards.magicTriangleRounds
import com.doradsoft.ulpan.boards.sudokuRounds
import com.doradsoft.ulpan.clock.clockLessons
import com.doradsoft.ulpan.clock.dialRounds
import com.doradsoft.ulpan.clock.digitalRounds
import com.doradsoft.ulpan.clock.hebrewCalendarRounds
import com.doradsoft.ulpan.listening.ListeningScreen
import com.doradsoft.ulpan.language.AdventureScreen
import com.doradsoft.ulpan.language.LanguageScreen
import com.doradsoft.ulpan.clock.journeyRounds
import com.doradsoft.ulpan.colors.ColorsScreen
import com.doradsoft.ulpan.compass.compassRounds
import com.doradsoft.ulpan.counting.NumbersScreen
import com.doradsoft.ulpan.creation.creationRounds
import com.doradsoft.ulpan.currency.currencyRounds
import com.doradsoft.ulpan.emergency.emergencyRounds
import com.doradsoft.ulpan.emotions.emotionRounds
import com.doradsoft.ulpan.feeding.feedingRounds
import com.doradsoft.ulpan.fractions.FractionsScreen
import com.doradsoft.ulpan.fractions.basketRounds
import com.doradsoft.ulpan.fractions.scalesRounds
import com.doradsoft.ulpan.fractions.sliceRounds
import com.doradsoft.ulpan.friends.friendsRounds
import com.doradsoft.ulpan.gates.GatesScreen
import com.doradsoft.ulpan.geometry.AnglesScreen
import com.doradsoft.ulpan.geometry.MarkAnglesScreen
import com.doradsoft.ulpan.geometry.TrianglesScreen
import com.doradsoft.ulpan.grammar.grammarRounds
import com.doradsoft.ulpan.hanoi.hanoiRounds
import com.doradsoft.ulpan.hanukkiah.hanukkiahRounds
import com.doradsoft.ulpan.homes.homeRounds
import com.doradsoft.ulpan.jigsaw.jigsawRounds
import com.doradsoft.ulpan.kitchen.kitchenRounds
import com.doradsoft.ulpan.kosher.kosherRounds
import com.doradsoft.ulpan.length.lengthRounds
import com.doradsoft.ulpan.lulav.lulavRounds
import com.doradsoft.ulpan.melachot.melachotRounds
import com.doradsoft.ulpan.memory.MemoryScreen
import com.doradsoft.ulpan.mezuzah.mezuzahRounds
import com.doradsoft.ulpan.mirrors.mirrorRounds
import com.doradsoft.ulpan.money.moneyRounds
import com.doradsoft.ulpan.moon.moonRounds
import com.doradsoft.ulpan.moving.ShelfScreen
import com.doradsoft.ulpan.niqqud.NiqqudNamesScreen
import com.doradsoft.ulpan.niqqud.niqqudDrawingRounds
import com.doradsoft.ulpan.niqqud.niqqudWordRounds
import com.doradsoft.ulpan.numberlogic.NumberLogicScreen
import com.doradsoft.ulpan.opposites.oppositeRounds
import com.doradsoft.ulpan.patterns.PatternScreen
import com.doradsoft.ulpan.patterns.directionOddRounds
import com.doradsoft.ulpan.patterns.gyroMazeRounds
import com.doradsoft.ulpan.patterns.mazeRounds
import com.doradsoft.ulpan.patterns.pegSolitaireRounds
import com.doradsoft.ulpan.perception.animalSilhouetteRounds
import com.doradsoft.ulpan.perception.arkRounds
import com.doradsoft.ulpan.perception.plateRounds
import com.doradsoft.ulpan.perception.rolesRounds
import com.doradsoft.ulpan.perception.sizeRounds
import com.doradsoft.ulpan.phonemes.trainRounds
import com.doradsoft.ulpan.pictures.pictureRounds
import com.doradsoft.ulpan.plurals.pluralRounds
import com.doradsoft.ulpan.prayer.osehRounds
import com.doradsoft.ulpan.prayer.prayerRounds
import com.doradsoft.ulpan.problems.ProblemsScreen
import com.doradsoft.ulpan.quiz.ContinentScreen
import com.doradsoft.ulpan.quiz.QuizScreen
import com.doradsoft.ulpan.recycling.recyclingRounds
import com.doradsoft.ulpan.refuge.refugeRounds
import com.doradsoft.ulpan.rhymes.rhymeRounds
import com.doradsoft.ulpan.river.riverRounds
import com.doradsoft.ulpan.road.roadRounds
import com.doradsoft.ulpan.roots.rootRounds
import com.doradsoft.ulpan.sabbath.sabbathRounds
import com.doradsoft.ulpan.sanctity.AppointmentScreen
import com.doradsoft.ulpan.sanctity.campRounds
import com.doradsoft.ulpan.sanctity.sanctityRounds
import com.doradsoft.ulpan.sanctity.tribeRounds
import com.doradsoft.ulpan.science.CircuitScreen
import com.doradsoft.ulpan.science.ClassificationScreen
import com.doradsoft.ulpan.science.ElementScreen
import com.doradsoft.ulpan.science.LogicGatesScreen
import com.doradsoft.ulpan.science.PaintScreen
import com.doradsoft.ulpan.science.TemperatureScreen
import com.doradsoft.ulpan.sequences.SeriesScreen
import com.doradsoft.ulpan.shofar.shofarRounds
import com.doradsoft.ulpan.shopping.shoppingRounds
import com.doradsoft.ulpan.signs.signRounds
import com.doradsoft.ulpan.squares.squareRounds

import com.doradsoft.ulpan.sticks.stickRounds
import com.doradsoft.ulpan.synonyms.synonymRounds
import com.doradsoft.ulpan.tefillin.tefillinRounds
import com.doradsoft.ulpan.temple.TempleScreen
import com.doradsoft.ulpan.terumot.terumotRounds
import com.doradsoft.ulpan.tour.TourScreen
import com.doradsoft.ulpan.tzitzit.tzitzitRounds
import com.doradsoft.ulpan.washing.handWashingRounds
import com.doradsoft.ulpan.weather.weatherRounds
import com.doradsoft.ulpan.week.weekRounds
import com.doradsoft.ulpan.writing.CursiveMatchScreen
import com.doradsoft.ulpan.writing.TraceScreen
import com.doradsoft.ulpan.writing.cipherRounds
import com.doradsoft.ulpan.writing.typingRounds

internal class GameOptions(
    val difficulty: Difficulty,
    val setDifficulty: (Difficulty) -> Unit,
    val soundOn: Boolean,
    val setSound: (Boolean) -> Unit,
    /** Whether a foundation was completed since the game was opened. Leaving the game forgets it. */
    val built: MutableState<Boolean> = mutableStateOf(false),
)

internal val LocalGameOptions = compositionLocalOf { GameOptions(Difficulty.BIG, {}, true, {}) }

@Composable
fun Ulpan() {
    var game by rememberSaveable { mutableStateOf<Game?>(null) }
    var activeSeries by rememberSaveable { mutableStateOf<GameSeries?>(null) }
    var playedNames by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val played = remember(playedNames) {
        playedNames.mapNotNull { runCatching { Game.valueOf(it) }.getOrNull() }.toSet()
    }
    var filter by rememberSaveable { mutableStateOf(GameFilter()) }
    var level by rememberSaveable { mutableStateOf(Difficulty.BIG) }
    var soundOn by rememberSaveable { mutableStateOf(true) }
    val homeState = rememberSaveableStateHolder()
    val home = { game = null }
    val leaveSeries = { activeSeries = null }
    fun launchGame(chosen: Game, from: String) {
        val supported = filter.levelsFor(chosen)
        level = level.takeIf { it in supported } ?: supported.minBy { kotlin.math.abs(it.ordinal - level.ordinal) }
        if (chosen.name !in playedNames) playedNames = playedNames + chosen.name
        game = chosen
        Analytics.visit.start(chosen, level, from)
    }
    LaunchedEffect(game == null, activeSeries) {
        if (game == null) Analytics.visit.library(activeSeries)
    }
    BackHandler(enabled = game != null || activeSeries != null) {
        if (game != null) home() else leaveSeries()
    }
    Box(
        Modifier.fillMaxSize().background(Paper).safeDrawingPadding().onPreviewKeyEvent {
            // Handle Back here too. A focused board would spend the first press on giving up its focus.
            val key = it.nativeKeyEvent
            if (key.keyCode in listOf(KeyEvent.KEYCODE_ESCAPE, KeyEvent.KEYCODE_BACK) && (game != null || activeSeries != null)) {
                // One press takes one step, so its release and repeats do nothing more.
                if (key.action == KeyEvent.ACTION_DOWN && key.repeatCount == 0) { if (game != null) home() else leaveSeries() }
                true
            } else false
        },
    ) {
        val current = game
        val series = activeSeries
        if (current == null) {
            if (series == null) {
                homeState.SaveableStateProvider("home") {
                    Home(
                        filter = filter,
                        update = { filter = it },
                        played = played,
                        openSeries = { activeSeries = it },
                        open = { launchGame(it, "home") },
                        openRandom = { launchGame(it, "random") },
                    )
                }
            } else {
                val today = rememberSaveable { HebrewDay.today() }
                val eligible = remember(filter, today) { filter.games(today).toSet() }
                val seriesGames = remember(series, eligible) { series.games.filter { it in eligible } }
                if (seriesGames.size >= 2) {
                    SeriesScreen(series, seriesGames, played, onBack = leaveSeries, open = { launchGame(it, "series") })
                } else {
                    SideEffect { activeSeries = null }
                }
            }
        } else {
            // Freeze the reading for this session, even if midnight passes during a game.
            val today = rememberSaveable { HebrewDay.today() }
            val built = rememberSaveable { mutableStateOf(false) }
            val options = GameOptions(level, {
                if (it in current.levels) {
                    level = it
                    Analytics.visit.level(it)
                }
            }, soundOn, { soundOn = it }, built)
            CompositionLocalProvider(LocalGameOptions provides options) {
                when (current) {
                    Game.GATES -> key(level) { GatesScreen(home, level) }
                    Game.FRACTIONS -> key(level) { FractionsScreen(home, level) }
                    Game.BASKET -> key(level) { ChallengeRounds(current, home, level, ::basketRounds) }
                    Game.SCALES -> key(level) { ChallengeRounds(current, home, level, ::scalesRounds) }
                    Game.SLICES -> key(level) { ChallengeRounds(current, home, level, ::sliceRounds) }
                    Game.TYPING -> key(level) {
                        ChallengeRounds(current, home, level) { age, rng -> typingRounds(age, rng, today) }
                    }
                    Game.TRACE -> TraceScreen(home, level, today)
                    Game.ADDITION -> AdditionScreen(home, level, today)
                    Game.JIGSAW -> key(level) {
                        ChallengeRounds(current, home, level) { age, rng -> jigsawRounds(age, rng, today) }
                    }
                    Game.MEMORY -> MemoryScreen(home, level, today)
                    Game.SIZE_COMPARE -> key(level) {
                        ChallengeRounds(current, home, level) { age, rng -> sizeRounds(age, rng, today) }
                    }
                    Game.PLATES -> key(level) {
                        ChallengeRounds(current, home, level) { age, rng -> plateRounds(age, rng, today) }
                    }
                    Game.ARK -> key(level) {
                        ChallengeRounds(current, home, level) { age, rng -> arkRounds(age, rng, today) }
                    }
                    Game.ROLES -> key(level) {
                        ChallengeRounds(current, home, level) { age, rng -> rolesRounds(age, rng, today) }
                    }
                    Game.REFUGE -> key(level) { ChallengeRounds(current, home, level, ::refugeRounds) }
                    Game.CLOCK -> key(level) { ChallengeRounds(current, home, level, ::clockLessons) }
                    Game.COMPASS -> key(level) { ChallengeRounds(current, home, level, ::compassRounds) }
                    Game.ANIMAL_SILHOUETTES -> key(level) {
                        ChallengeRounds(current, home, level) { age, rng -> animalSilhouetteRounds(age, rng, today) }
                    }
                    Game.NUMBERS -> key(level) { NumbersScreen(home, level, today) }
                    Game.COLORS -> key(level) { ColorsScreen(home, level, today) }
                    Game.BLESSINGS -> key(level) { BlessingsScreen(home, level, today) }
                    Game.FRAGRANCE -> key(level) { FragranceScreen(home, level) }
                    Game.SHELF_NUMBERS, Game.SHELF_COLORS, Game.SHELF_SHAPES, Game.SHELF_ADD,
                    Game.SHELF_SUBTRACT, Game.SHELF_MULTIPLY, Game.SHELF_POWER ->
                        key(level) { ShelfScreen(current, home, level) }
                    Game.TRIANGLES -> TrianglesScreen(home, level)
                    Game.ANGLES -> AnglesScreen(home, level)
                    Game.MARK_ANGLES -> MarkAnglesScreen(home, level)
                    Game.DIFFERENCE, Game.HIDDEN -> key(level) {
                        ChallengeRounds(current, home, level) { age, rng -> pictureRounds(current, age, rng, today) }
                    }
                    Game.TOUR -> TourScreen(home, level)
                    Game.FIRST_ZION, Game.CHIEF_RABBIS -> key(level) { AppointmentScreen(current, home, level) }
                    Game.SANCTITY -> key(level) { ChallengeRounds(current, home, level, ::sanctityRounds) }
                    Game.CAMPS -> key(level) { ChallengeRounds(current, home, level, ::campRounds) }
                    Game.TRIBES -> key(level) { ChallengeRounds(current, home, level, ::tribeRounds) }
                    Game.NIQQUD_NAMES -> key(level) { NiqqudNamesScreen(home, level) }
                    Game.NIQQUD_DRAW -> key(level) { ChallengeRounds(current, home, level, ::niqqudDrawingRounds) }
                    Game.NIQQUD_WORDS -> key(level) { ChallengeRounds(current, home, level, ::niqqudWordRounds) }
                    Game.ARTICULATION -> key(level) { ChallengeRounds(current, home, level, ::articulationRounds) }
                    Game.CIRCULATION, Game.DIGESTION, Game.NERVES, Game.RESPIRATION, Game.SKELETON -> key(level) {
                        ChallengeRounds(current, home, level) { age, rng -> anatomyRounds(current, age, rng) }
                    }
                    Game.FACE_PARTS -> key(level) { ChallengeRounds(current, home, level, ::facePartRounds) }
                    Game.DIRECTION_ODD -> key(level) { ChallengeRounds(current, home, level, ::directionOddRounds) }
                    Game.CREATION -> key(level) { ChallengeRounds(current, home, level, ::creationRounds) }
                    Game.ANIMAL_DIET -> key(level) { ChallengeRounds(current, home, level, ::feedingRounds) }
                    Game.DIGITAL_DURATION -> key(level) { ChallengeRounds(current, home, level, ::journeyRounds) }
                    Game.ROAD_SAFETY -> key(level) { ChallengeRounds(current, home, level, ::roadRounds) }
                    Game.WEATHER -> key(level) { ChallengeRounds(current, home, level, ::weatherRounds) }
                    Game.EMERGENCY -> key(level) { ChallengeRounds(current, home, level, ::emergencyRounds) }
                    Game.SMART_SHOPPING -> key(level) { ChallengeRounds(current, home, level, ::shoppingRounds) }
                    Game.AFTER_BLESSING -> key(level) { ChallengeRounds(current, home, level, ::tableRounds) }
                    Game.JUDEA_SAMARIA_MAP, Game.POLICE_MAP, Game.MDA_MAP, Game.FIRE_RESCUE_MAP -> key(level) { ServiceMapScreen(current, home, level) }
                    Game.IDF_RANKS, Game.IDF_UNITS, Game.IDF_DEPOT,
                    Game.POLICE_RANKS, Game.POLICE_UNITS, Game.POLICE_DEPOT,
                    Game.MDA_RANKS, Game.MDA_DEPOT,
                    Game.FIRE_RESCUE_RANKS, Game.FIRE_RESCUE_UNITS, Game.FIRE_RESCUE_DEPOT -> key(level) { ServiceScreen(current, home, level) }
                    Game.PRAYER_ORDER -> key(level) { ChallengeRounds(current, home, level, ::prayerRounds) }
                    Game.OSEH_SHALOM -> key(level) { ChallengeRounds(current, home, level, ::osehRounds) }
                    Game.KOSHER_KITCHEN -> key(level) { ChallengeRounds(current, home, level, ::kosherRounds) }
                    Game.SHABBAT_HAVDALAH -> key(level) { ChallengeRounds(current, home, level, ::sabbathRounds) }
                    Game.LULAV -> key(level) { ChallengeRounds(current, home, level, ::lulavRounds) }
                    Game.TERUMOT -> key(level) { ChallengeRounds(current, home, level, ::terumotRounds) }
                    Game.MEZUZAH -> key(level) { ChallengeRounds(current, home, level, ::mezuzahRounds) }
                    Game.SHOFAR -> key(level) { ChallengeRounds(current, home, level, ::shofarRounds) }
                    Game.HANUKKIAH -> key(level) { ChallengeRounds(current, home, level, ::hanukkiahRounds) }
                    Game.TZITZIT -> key(level) { ChallengeRounds(current, home, level, ::tzitzitRounds) }
                    Game.TEFILLIN -> key(level) { ChallengeRounds(current, home, level, ::tefillinRounds) }
                    Game.SHABBAT_MELACHOT -> key(level) { ChallengeRounds(current, home, level, ::melachotRounds) }
                    Game.HAND_WASHING -> key(level) { ChallengeRounds(current, home, level, ::handWashingRounds) }
                    Game.BEIN_ADAM -> key(level) { ChallengeRounds(current, home, level, ::friendsRounds) }
                    Game.KOSHER_SIGNS -> key(level) { ChallengeRounds(current, home, level, ::signRounds) }
                    Game.OPPOSITES -> key(level) { ChallengeRounds(current, home, level, ::oppositeRounds) }
                    Game.SYNONYMS -> key(level) { ChallengeRounds(current, home, level, ::synonymRounds) }
                    Game.GENDER_NUMBERS -> key(level) { ChallengeRounds(current, home, level, ::grammarRounds) }
                    Game.PLURALS -> key(level) { ChallengeRounds(current, home, level, ::pluralRounds) }
                    Game.WORD_ROOTS -> key(level) { ChallengeRounds(current, home, level, ::rootRounds) }
                    Game.MOON_PHASES -> key(level) { ChallengeRounds(current, home, level, ::moonRounds) }
                    Game.ANIMAL_HOMES -> key(level) { ChallengeRounds(current, home, level, ::homeRounds) }
                    Game.RIVER_CROSSING -> key(level) { ChallengeRounds(current, home, level, ::riverRounds) }
                    Game.TOWER_OF_HANOI -> key(level) { ChallengeRounds(current, home, level, ::hanoiRounds) }
                    Game.MAGIC_SQUARES -> key(level) { ChallengeRounds(current, home, level, ::squareRounds) }
                    Game.MATCHSTICKS -> key(level) { ChallengeRounds(current, home, level, ::stickRounds) }
                    Game.SYMMETRY -> key(level) { ChallengeRounds(current, home, level, ::mirrorRounds) }
                    Game.CURRENCY -> key(level) { ChallengeRounds(current, home, level, ::currencyRounds) }
                    Game.RECYCLING -> key(level) { ChallengeRounds(current, home, level, ::recyclingRounds) }
                    Game.ANALOG_DURATION -> key(level) { ChallengeRounds(current, home, level, ::dialRounds) }
                    Game.DIGITAL_CLOCK -> key(level) { ChallengeRounds(current, home, level, ::digitalRounds) }
                    Game.WEEKDAYS -> key(level) { ChallengeRounds(current, home, level, ::weekRounds) }
                    Game.EMOTIONS -> key(level) { ChallengeRounds(current, home, level, ::emotionRounds) }
                    Game.KITCHEN_MEASURE -> key(level) { ChallengeRounds(current, home, level, ::kitchenRounds) }
                    Game.LENGTH_MEASURE -> key(level) { ChallengeRounds(current, home, level, ::lengthRounds) }
                    Game.SHEKELS -> key(level) { ChallengeRounds(current, home, level, ::moneyRounds) }
                    Game.PHONEMES -> key(level) { ChallengeRounds(current, home, level, ::trainRounds) }
                    Game.RHYMES -> key(level) { ChallengeRounds(current, home, level, ::rhymeRounds) }
                    Game.CIPHER -> key(level) { ChallengeRounds(current, home, level, ::cipherRounds) }
                    Game.CURSIVE_MATCH -> key(level) { CursiveMatchScreen(home) }
                    Game.MAZE -> key(level) { ChallengeRounds(current, home, level, ::mazeRounds) }
                    Game.GYRO_MAZE -> key(level) { ChallengeRounds(current, home, level, ::gyroMazeRounds) }
                    Game.CHESS -> key(level) { ChallengeRounds(current, home, level, ::chessRounds) }
                    Game.CHECKERS -> key(level) { ChallengeRounds(current, home, level, ::checkersRounds) }
                    Game.PEG_SOLITAIRE -> key(level) { ChallengeRounds(current, home, level, ::pegSolitaireRounds) }
                    Game.SUDOKU -> key(level) { ChallengeRounds(current, home, level, ::sudokuRounds) }
                    Game.LANG_DAILY, Game.LANG_TALK, Game.LANG_TORAH -> key(level) {
                        LanguageScreen(current, home, level, today)
                    }
                    Game.LANG_ROOM, Game.LANG_STORY, Game.LANG_SHOP -> key(level) {
                        AdventureScreen(current, home, level)
                    }
                    Game.LIGHT_SEQUENCE -> key(level) { ChallengeRounds(current, home, level, ::lightSequenceRounds) }
                    Game.BLOCK_MODELS -> key(level) { ChallengeRounds(current, home, level, ::blockModelsRounds) }
                    Game.TANGRAM -> key(level) { TangramScreen(home, level) }
                    Game.SLIDING_PICTURE -> key(level) {
                        ChallengeRounds(current, home, level) { age, rng -> slidingPictureRounds(age, rng, today) }
                    }
                    Game.PARKING -> key(level) { ParkingScreen(home, level) }
                    Game.WAREHOUSE -> key(level) { WarehouseScreen(home, level) }
                    Game.COLOR_PATHS -> key(level) { ColorPathsScreen(home, level) }
                    Game.WORD_SEARCH -> key(level) { WordSearchScreen(home, level) }
                    Game.ARROW_CROSSWORD -> key(level) { ArrowCrosswordScreen(home, level) }
                    Game.SUM_PYRAMID -> key(level) { ChallengeRounds(current, home, level, ::sumPyramidRounds) }
                    Game.MAGIC_TRIANGLE -> key(level) { ChallengeRounds(current, home, level, ::magicTriangleRounds) }
                    Game.HAMAN, Game.SEA_LAND -> key(level) { ListeningScreen(current, home, level) }
                    Game.HEBREW_CALENDAR -> key(level) { ChallengeRounds(current, home, level, ::hebrewCalendarRounds) }
                    Game.STATES, Game.MAGNETS, Game.HORMONES, Game.DOMAINS, Game.KINGDOMS,
                    Game.PHYLA, Game.CLASSES -> key(level) { ClassificationScreen(current, home, level) }
                    Game.ODD_ONE, Game.MOTION_PATTERNS, Game.VISUAL_MATRIX, Game.SHAPE_ANALOGY,
                    Game.PATTERN_PATCH, Game.PAPER_FOLDING -> key(level) { PatternScreen(current, home, level) }
                    Game.NUMBER_FIGURES, Game.PICTURE_EQUATIONS, Game.HIDDEN_DIGIT, Game.INEQUALITIES ->
                        key(level) { NumberLogicScreen(current, home, level) }
                    Game.WORD_PROBLEMS, Game.TRAVEL, Game.ELECTRIC_POWER ->
                        key(level) { ProblemsScreen(current, home, level) }
                    Game.CONTINENTS -> key(level) { ContinentScreen(current, home, level) }
                    Game.WORD_RELATIONS, Game.COMPLETE_SENTENCE, Game.NEXT_SENTENCE, Game.PASSAGES,
                    Game.DOT_PUZZLES, Game.CAPITALS ->
                        key(level) { QuizScreen(current, home, level) }
                    Game.CIRCUIT -> key(level) { CircuitScreen(home, level) }
                    Game.LOGIC_GATES -> key(level) { LogicGatesScreen(home, level) }
                    Game.SYMBOL_SERIES, Game.ARITHMETIC_SERIES -> key(level) { SeriesScreen(current, home, level) }
                    Game.MIX_COLORS -> key(level) { PaintScreen(home, level) }
                    Game.ELEMENTS -> key(level) { ElementScreen(home, level) }
                    Game.TEMPERATURE -> key(level) { TemperatureScreen(home, level) }
                    Game.TEMPLE -> TempleScreen(home, level)
                }
            }
        }
    }
}

internal enum class InfoPage(val title: String, val asset: String) {
    CREDITS("מקורות וקריינות", "gates.txt"),
    PRIVACY("מדיניות פרטיות ותנאי שימוש", "index.html"),
}

@Composable
internal fun InfoDialog(page: InfoPage, close: () -> Unit) {
    val assets = LocalContext.current.assets
    val sections = remember(page) {
        val text = assets.open(page.asset).bufferedReader().use { it.readText() }
        if (page == InfoPage.CREDITS) buildList {
            add("" to listOf(text))
            for (name in listOf("AlHeperek.txt", "GveretLevin.txt", "NotoEmoji.txt", "FlipBook.txt", "onnxruntime-LICENSE")) {
                val license = assets.open("licenses/$name").bufferedReader().use { it.readText() }
                add(name.substringBefore('.') to listOf(license))
            }
        }
        else {
            // Keep the web page's headings navigable with TalkBack.
            text.substringAfter("<main>").substringBefore("</main>").split("<h2>").map { section ->
                val body = Html.fromHtml(section.substringAfter("</h2>"), Html.FROM_HTML_MODE_COMPACT)
                section.substringBefore("</h2>", "") to body.toString().trim().lines()
            }
        }
    }
    AlertDialog(
        onDismissRequest = close,
        containerColor = Paper,
        title = { Text(page.title, Modifier.semantics { heading() }, fontFamily = Heading, color = Ink) },
        text = {
            SelectionContainer {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for ((title, paragraphs) in sections) {
                        if (title.isNotEmpty()) {
                            Text(title, Modifier.padding(top = 6.dp).semantics { heading() }, color = Teal,
                                fontSize = 20.sp, lineHeight = 25.sp, fontFamily = Body, fontWeight = FontWeight.Bold)
                        }
                        for (paragraph in paragraphs) {
                            Text(paragraph, color = Ink, fontFamily = Body, fontSize = 17.sp, lineHeight = 24.sp)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text("סגירה", fontFamily = Body, color = Teal) } },
    )
}

@Composable
internal fun InfoLinks(open: (InfoPage) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.Center) {
        for (page in InfoPage.entries) {
            TextButton(onClick = { open(page) }) {
                Text(page.title, fontFamily = Body, fontSize = 16.sp, color = Teal)
            }
        }
    }
}

@Composable
fun GameHeader(game: Game, board: Int, total: Int, onHome: () -> Unit,
               completed: Set<Int> = emptySet(), onHint: (() -> Unit)? = null,
               hintVisible: Boolean = false, hintEnabled: Boolean = true,
               onStudy: (() -> Unit)? = null,
               onStep: ((Int) -> Unit)? = null) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val options = LocalGameOptions.current
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val small = maxWidth < 485.dp
            val stack = onStudy != null && maxWidth < 354.dp
            Column(Modifier.fillMaxWidth().testTag("game-toolbar")) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    HomeButton(onHome)
                    if (!small) GameProgress(game, board, total, completed, onStep == null)
                    if (stack) Spacer(Modifier.weight(1f))
                    else Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        GameTitle(game, small)
                        if (small) GameProgress(game, board, total, completed, onStep == null)
                    }
                    if (onStudy != null) StudyButton {
                        Analytics.visit.study()
                        onStudy()
                    }
                    if (onHint != null) HintButton(hintVisible, hintEnabled) {
                        if (!hintVisible) Analytics.visit.hint()
                        onHint()
                    }
                    // Keep the picker in the same composition when a PC window is resized.
                    GameControls(game, options.difficulty, options.setDifficulty, options.soundOn, options.setSound)
                }
                if (stack) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    GameTitle(game, small, Modifier.weight(1f))
                    GameProgress(game, board, total, completed, onStep == null)
                }
            }
        }
        if (onStep != null) StepButtons(board - 1, total, completed, onStep)
    }
}

@Composable
private fun GameTitle(game: Game, small: Boolean, modifier: Modifier = Modifier) {
    BasicText(game.title, modifier, maxLines = 1,
        autoSize = TextAutoSize.StepBased(12.sp, if (small) 19.sp else 26.sp),
        style = TextStyle(color = Ink, fontFamily = Heading,
            fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center))
}

@Composable
private fun GameProgress(game: Game, board: Int, total: Int, completed: Set<Int>, showBar: Boolean) {
    Column(Modifier.width(if (game.progressLabel.length >= 4) 120.dp else if (total > 9) 104.dp else 92.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)) {
        // A player can finish on any gate after jumping past it earlier.
        val progress = if (completed.size == total) total else board
        BasicText("${game.progressLabel} $progress מתוך $total", maxLines = 1,
            autoSize = TextAutoSize.StepBased(10.sp, 16.sp, .5.sp),
            style = TextStyle(color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
        if (showBar) Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(total) { i ->
                val color = if (i < board) Teal else Color(0xFFE2D6C1)
                Box(Modifier.weight(1f).height(7.dp).background(color, CircleShape))
            }
        }
    }
}

@Composable
internal fun StepButtons(current: Int, total: Int, completed: Set<Int>, onStep: (Int) -> Unit,
                         label: String = "שער") {
    Row(Modifier.widthIn(max = (total * 52).dp).fillMaxWidth().height(40.dp)) {
        repeat(total) { index ->
            val done = index in completed
            val active = index == current
            Box(Modifier.weight(1f).fillMaxHeight().testTag("step-$index")
                .clip(CircleShape).clickable(role = Role.Button) { onStep(index) }
                .semantics {
                    selected = active
                    contentDescription = "$label ${index + 1}"
                    stateDescription = if (done) "הושלם" else "טרם הושלם"
                }, contentAlignment = Alignment.Center) {
                val background = when {
                    done -> Teal
                    active -> Color(0xFFFFDB8D)
                    else -> Color(0xFFF2E8D5)
                }
                Box(Modifier.sizeIn(maxWidth = 29.dp, maxHeight = 29.dp).aspectRatio(1f).background(background, CircleShape)
                    .then(if (active) Modifier.border(2.dp, Color(0xFFAD620E), CircleShape) else Modifier),
                    contentAlignment = Alignment.Center) {
                    Text(if (done) "✓" else (index + 1).toString(),
                        fontFamily = Body, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (done) Color.White else Ink)
                }
            }
        }
    }
}

val matchingLetters = "אבגדהוזחטיכלמנסעפצקרשת"

private fun KeyEvent.letterIndex(): Int {
    val letter = unicodeChar.toChar().lowercaseChar()
    return when {
        letter in 'a'..'z' -> letter - 'a'
        letter == '\u0000' && keyCode in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z ->
            keyCode - KeyEvent.KEYCODE_A
        else -> matchingLetters.indexOf(letter)
    }
}

// Physical shortcuts work immediately. Enter belongs to the focused control.
@Composable
fun Modifier.gameKeys(
    key: Any,
    onNumber: ((Int) -> Unit)? = null,
    onLetter: ((Int) -> Unit)? = null,
    onEnter: (() -> Unit)? = null,
    physicalLetters: Boolean = false,
): Modifier {
    val focus = remember { FocusRequester() }
    var rootFocused by remember { mutableStateOf(false) }
    LaunchedEffect(key) { focus.requestFocus() }
    return onPreviewKeyEvent { event ->
        val k = event.nativeKeyEvent
        if (k.action != KeyEvent.ACTION_DOWN || k.isAltPressed ||
            k.isCtrlPressed || k.isMetaPressed
        ) return@onPreviewKeyEvent false
        val action = when (k.keyCode) {
            in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_9 -> onNumber?.let { select -> { select(k.keyCode - KeyEvent.KEYCODE_1) } }
            in KeyEvent.KEYCODE_NUMPAD_1..KeyEvent.KEYCODE_NUMPAD_9 -> onNumber?.let { select -> { select(k.keyCode - KeyEvent.KEYCODE_NUMPAD_1) } }
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> if (rootFocused) onEnter else null
            else -> onLetter?.let { select ->
                // Moving items use physical A–C keys even with a Hebrew keyboard layout.
                val index = if (physicalLetters) k.keyCode - KeyEvent.KEYCODE_A else k.letterIndex()
                if (index in 0..25) ({ select(index) }) else null
            }
        } ?: return@onPreviewKeyEvent false
        if (k.repeatCount == 0) action()
        true
    }.focusRequester(focus).onFocusChanged { rootFocused = it.isFocused }.focusable()
}
