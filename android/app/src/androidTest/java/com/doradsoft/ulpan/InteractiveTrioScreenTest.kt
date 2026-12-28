package com.doradsoft.ulpan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.doradsoft.ulpan.afterblessing.Card
import com.doradsoft.ulpan.afterblessing.Food as Dish
import com.doradsoft.ulpan.afterblessing.Part
import com.doradsoft.ulpan.afterblessing.TableRound
import com.doradsoft.ulpan.anatomy.FacePart
import com.doradsoft.ulpan.anatomy.facePartRounds
import com.doradsoft.ulpan.boards.Aim
import com.doradsoft.ulpan.boards.BoardRound
import com.doradsoft.ulpan.boards.CHESS_START
import com.doradsoft.ulpan.boards.Chess
import com.doradsoft.ulpan.boards.sudokuRounds
import com.doradsoft.ulpan.clock.DayTime
import com.doradsoft.ulpan.clock.DialRound
import com.doradsoft.ulpan.clock.FixClockRound
import com.doradsoft.ulpan.clock.JourneyRound
import com.doradsoft.ulpan.clock.Missing
import com.doradsoft.ulpan.clock.SetClockRound
import com.doradsoft.ulpan.clock.Story
import com.doradsoft.ulpan.clock.hebrewCalendarRounds
import com.doradsoft.ulpan.creation.CreationRound
import com.doradsoft.ulpan.creation.creationRounds
import com.doradsoft.ulpan.creation.stampQuestion
import com.doradsoft.ulpan.creation.twilightAdditions
import com.doradsoft.ulpan.creation.twilightQuestion
import com.doradsoft.ulpan.currency.ExchangeRound
import com.doradsoft.ulpan.currency.PostcardRound
import com.doradsoft.ulpan.currency.RateRound
import com.doradsoft.ulpan.currency.ShopsRound
import com.doradsoft.ulpan.currency.currencyRounds
import com.doradsoft.ulpan.emergency.CallRound
import com.doradsoft.ulpan.emergency.Mishap
import com.doradsoft.ulpan.emergency.Scene
import com.doradsoft.ulpan.emergency.ShelterRound
import com.doradsoft.ulpan.emotions.Emotion
import com.doradsoft.ulpan.emotions.FaceRound
import com.doradsoft.ulpan.emotions.HelpRound
import com.doradsoft.ulpan.emotions.Trouble
import com.doradsoft.ulpan.feeding.Diet
import com.doradsoft.ulpan.feeding.feedingRounds
import com.doradsoft.ulpan.friends.LadderRound
import com.doradsoft.ulpan.friends.Story as Comic
import com.doradsoft.ulpan.friends.StoryRound
import com.doradsoft.ulpan.friends.TalkRound
import com.doradsoft.ulpan.friends.friendsRounds
import com.doradsoft.ulpan.grammar.ReelRound
import com.doradsoft.ulpan.grammar.orders
import com.doradsoft.ulpan.hanoi.HanoiRound
import com.doradsoft.ulpan.hanoi.Towers
import com.doradsoft.ulpan.hanukkiah.DoorRound
import com.doradsoft.ulpan.hanukkiah.ForgeRound
import com.doradsoft.ulpan.hanukkiah.LightRound
import com.doradsoft.ulpan.hanukkiah.Meeting
import com.doradsoft.ulpan.hanukkiah.MeetingRound
import com.doradsoft.ulpan.hanukkiah.OilRound
import com.doradsoft.ulpan.homes.Animal
import com.doradsoft.ulpan.homes.HomeRound
import com.doradsoft.ulpan.kitchen.CupRound
import com.doradsoft.ulpan.kitchen.Liquid
import com.doradsoft.ulpan.kitchen.Powder
import com.doradsoft.ulpan.kitchen.ScaleRound
import com.doradsoft.ulpan.kitchen.SpoonRound
import com.doradsoft.ulpan.kitchen.grams
import com.doradsoft.ulpan.kitchen.kitchenRounds
import com.doradsoft.ulpan.kosher.Custom
import com.doradsoft.ulpan.kosher.GatherRound
import com.doradsoft.ulpan.kosher.RinseRound
import com.doradsoft.ulpan.kosher.Setting
import com.doradsoft.ulpan.kosher.SortRound
import com.doradsoft.ulpan.kosher.WaitRound
import com.doradsoft.ulpan.kosher.Ware
import com.doradsoft.ulpan.kosher.Zone
import com.doradsoft.ulpan.length.BridgeRound
import com.doradsoft.ulpan.length.LengthRound
import com.doradsoft.ulpan.length.LengthTask
import com.doradsoft.ulpan.length.Measured
import com.doradsoft.ulpan.length.SizeRound
import com.doradsoft.ulpan.length.Sized
import com.doradsoft.ulpan.length.Tool
import com.doradsoft.ulpan.melachot.BorerRound
import com.doradsoft.ulpan.melachot.Deed as FridayDeed
import com.doradsoft.ulpan.melachot.EveRound
import com.doradsoft.ulpan.melachot.vessels
import com.doradsoft.ulpan.mezuzah.FixRound
import com.doradsoft.ulpan.mezuzah.Hinge
import com.doradsoft.ulpan.mezuzah.HingeRound
import com.doradsoft.ulpan.mezuzah.HouseRound
import com.doradsoft.ulpan.mezuzah.Room as MezuzahRoom
import com.doradsoft.ulpan.mezuzah.ScrollRound
import com.doradsoft.ulpan.mezuzah.Tilt
import com.doradsoft.ulpan.mirrors.FoldRound
import com.doradsoft.ulpan.mirrors.PaintRound
import com.doradsoft.ulpan.mirrors.Paper
import com.doradsoft.ulpan.mirrors.Way
import com.doradsoft.ulpan.mirrors.squares
import com.doradsoft.ulpan.money.BalanceRound
import com.doradsoft.ulpan.money.Goods
import com.doradsoft.ulpan.money.MoneyRound
import com.doradsoft.ulpan.money.MoneyTask
import com.doradsoft.ulpan.moon.OrderRound as MoonOrderRound
import com.doradsoft.ulpan.moon.SkyRound as MoonSkyRound
import com.doradsoft.ulpan.moon.quarters
import com.doradsoft.ulpan.opposites.MirrorRound
import com.doradsoft.ulpan.opposites.Scene as OppositeScene
import com.doradsoft.ulpan.opposites.Side
import com.doradsoft.ulpan.opposites.Story as OppositeStory
import com.doradsoft.ulpan.opposites.TurnRound
import com.doradsoft.ulpan.patterns.MazeDir
import com.doradsoft.ulpan.patterns.STEER_STEP
import com.doradsoft.ulpan.patterns.directionOddRounds
import com.doradsoft.ulpan.patterns.gyroMazeRounds
import com.doradsoft.ulpan.patterns.mazeRounds
import com.doradsoft.ulpan.patterns.pegSolitaireRounds
import com.doradsoft.ulpan.phonemes.TrainRound
import com.doradsoft.ulpan.phonemes.trainRounds
import com.doradsoft.ulpan.plurals.BubbleRound
import com.doradsoft.ulpan.plurals.SpellRound
import com.doradsoft.ulpan.plurals.floating
import com.doradsoft.ulpan.plurals.timeTwo
import com.doradsoft.ulpan.prayer.AmidahDay
import com.doradsoft.ulpan.prayer.AmidahRound
import com.doradsoft.ulpan.prayer.DayPart
import com.doradsoft.ulpan.prayer.Deed
import com.doradsoft.ulpan.prayer.OrderRound
import com.doradsoft.ulpan.prayer.PackRound
import com.doradsoft.ulpan.prayer.SkyRound
import com.doradsoft.ulpan.prayer.Slip
import com.doradsoft.ulpan.prayer.SpecialDay
import com.doradsoft.ulpan.prayer.shacharit
import com.doradsoft.ulpan.recycling.Bin
import com.doradsoft.ulpan.recycling.RecyclingRound
import com.doradsoft.ulpan.recycling.things
import com.doradsoft.ulpan.rhymes.RhymeRound
import com.doradsoft.ulpan.rhymes.rhymeRounds
import com.doradsoft.ulpan.river.Crossing
import com.doradsoft.ulpan.river.FAR
import com.doradsoft.ulpan.river.Kind as RiverKind
import com.doradsoft.ulpan.river.Passenger
import com.doradsoft.ulpan.river.RiverRound
import com.doradsoft.ulpan.river.Rule as RiverRule
import com.doradsoft.ulpan.road.CrossRound
import com.doradsoft.ulpan.road.Junction
import com.doradsoft.ulpan.road.PressRound
import com.doradsoft.ulpan.road.PriorityRound
import com.doradsoft.ulpan.road.RoadSign
import com.doradsoft.ulpan.road.SignOrder
import com.doradsoft.ulpan.road.SignRound
import com.doradsoft.ulpan.road.SignSymbol
import com.doradsoft.ulpan.road.Spot
import com.doradsoft.ulpan.roots.StreetRound
import com.doradsoft.ulpan.roots.TreeRound
import com.doradsoft.ulpan.roots.roots
import com.doradsoft.ulpan.sabbath.Act
import com.doradsoft.ulpan.sabbath.ActsRound
import com.doradsoft.ulpan.sabbath.Evening
import com.doradsoft.ulpan.sabbath.MealsRound
import com.doradsoft.ulpan.sabbath.PlaceRound
import com.doradsoft.ulpan.sabbath.SetRound
import com.doradsoft.ulpan.sabbath.Spice
import com.doradsoft.ulpan.sabbath.SpiceRound
import com.doradsoft.ulpan.sabbath.Thing
import com.doradsoft.ulpan.shopping.Food
import com.doradsoft.ulpan.shopping.MealRound
import com.doradsoft.ulpan.shopping.Need
import com.doradsoft.ulpan.shopping.Pack
import com.doradsoft.ulpan.shopping.Product
import com.doradsoft.ulpan.shopping.ReceiptRound
import com.doradsoft.ulpan.shopping.ShopRound
import com.doradsoft.ulpan.signs.Creature
import com.doradsoft.ulpan.signs.Egg
import com.doradsoft.ulpan.signs.EggRound
import com.doradsoft.ulpan.signs.InspectRound as AnimalRound
import com.doradsoft.ulpan.squares.Magic
import com.doradsoft.ulpan.squares.SquareRound
import com.doradsoft.ulpan.sticks.Exercise
import com.doradsoft.ulpan.sticks.StickRound
import com.doradsoft.ulpan.sticks.Task as StickTask
import com.doradsoft.ulpan.synonyms.PathRound
import com.doradsoft.ulpan.synonyms.synonymRounds
import com.doradsoft.ulpan.tefillin.Day as TefillinDay
import com.doradsoft.ulpan.tefillin.DaysRound
import com.doradsoft.ulpan.tefillin.DressRound as TefillinDress
import com.doradsoft.ulpan.tefillin.HeadRound
import com.doradsoft.ulpan.tefillin.Match
import com.doradsoft.ulpan.tefillin.MatchRound
import com.doradsoft.ulpan.tefillin.UndressRound
import com.doradsoft.ulpan.terumot.Basket
import com.doradsoft.ulpan.terumot.CountRound
import com.doradsoft.ulpan.terumot.Gift
import com.doradsoft.ulpan.terumot.GiveRound
import com.doradsoft.ulpan.terumot.Kind
import com.doradsoft.ulpan.terumot.KitchenRound
import com.doradsoft.ulpan.terumot.Share
import com.doradsoft.ulpan.terumot.Taker
import com.doradsoft.ulpan.terumot.WheelRound as HarvestWheelRound
import com.doradsoft.ulpan.terumot.Year
import com.doradsoft.ulpan.tzitzit.DawnRound
import com.doradsoft.ulpan.tzitzit.Garment
import com.doradsoft.ulpan.tzitzit.HangRound
import com.doradsoft.ulpan.tzitzit.InspectRound
import com.doradsoft.ulpan.tzitzit.State as FringeState
import com.doradsoft.ulpan.tzitzit.SumRound
import com.doradsoft.ulpan.tzitzit.ThirdRound
import com.doradsoft.ulpan.tzitzit.ThreadRound
import com.doradsoft.ulpan.tzitzit.TieRound
import com.doradsoft.ulpan.tzitzit.Winding
import com.doradsoft.ulpan.weather.DressRound
import com.doradsoft.ulpan.weather.IceCreamRound
import com.doradsoft.ulpan.weather.Sky
import com.doradsoft.ulpan.weather.ThermoRound
import com.doradsoft.ulpan.weather.Wear
import com.doradsoft.ulpan.weather.forecast
import com.doradsoft.ulpan.week.BuildWeekRound
import com.doradsoft.ulpan.week.Day
import com.doradsoft.ulpan.week.RideRound
import com.doradsoft.ulpan.writing.CIPHER_ALPHABET
import com.doradsoft.ulpan.writing.CodeRound
import com.doradsoft.ulpan.writing.CursiveFrame
import com.doradsoft.ulpan.writing.CursiveMatchScreen
import com.doradsoft.ulpan.writing.WheelRound
import com.doradsoft.ulpan.writing.cipherRounds
import com.doradsoft.ulpan.writing.cursiveLetters
import com.doradsoft.ulpan.writing.cursiveOutline
import com.doradsoft.ulpan.writing.cursivePool
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class InteractiveTrioScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test fun facePartsRespondsToWrongAndRightFeatureTaps() {
        val round = facePartRounds(Difficulty.BABY, Random(1)).first()
        val wrong = FacePart.entries.first { it != round.target }
        ui.setContent {
            ChallengeRounds(Game.FACE_PARTS, {}, Difficulty.BABY) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("question-replay").assertTextEquals(round.target.prompt.text)
        ui.onNodeWithTag("face-canvas").assertIsDisplayed()
        ui.onNodeWithTag("face-part-${wrong.name}").performTouchInput { click() }
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
        ui.onNodeWithTag("face-part-${round.target.name}").performTouchInput { click() }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun directionOddFindsTheStrayAndSteersItBack() {
        val round = directionOddRounds(Difficulty.LITTLE, Random(4)).last()
        ui.setContent {
            ChallengeRounds(Game.DIRECTION_ODD, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("question-replay").assertTextEquals("מי פונה לכיוון שונה?")
        ui.onNodeWithTag("hint").performClick()
        ui.onNodeWithTag("flock-${(round.wave.stray + 1) % round.plan.size}").performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        for (wave in round.waves) {
            ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
            ui.onNodeWithTag("flock-${wave.stray}").performClick()
            val button = if (wave.turn > 0) "steer-left" else "steer-right"
            repeat(abs(wave.turn) / STEER_STEP) { ui.onNodeWithTag(button).performClick() }
            ui.onNodeWithTag("flock-dial").assertDoesNotExist()
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun creationThrowsPicturesIntoTheWorldAndRestsOnTheSeventhDay() {
        val rounds = creationRounds(Difficulty.BIG, Random(3)).map { it as CreationRound }
        val third = rounds[2]
        ui.setContent {
            ChallengeRounds(Game.CREATION, {}, Difficulty.BIG) { _, _ -> listOf(third, rounds.last()) }
        }
        ui.onNodeWithTag("creation-${third.tray.first { it !in third.targets }.name}").performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("creation-${third.targets.first().name}").performTouchInput { swipeUp(endY = top - 2 * height) }
        for (item in third.targets.drop(1)) ui.onNodeWithTag("creation-${item.name}").performClick()
        ui.onNodeWithText(stampQuestion.text).assertExists()
        repeat(2) { ui.onNodeWithTag("creation-stamp").performClick() }
        ui.onNodeWithTag("creation-done").performClick()
        ui.onNodeWithTag("next-round").performClick()
        ui.waitUntil(15_000) { ui.onAllNodesWithTag("replay-rounds").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun twilightLightsRevealTheTenBeforeShabbat() {
        val rounds = creationRounds(Difficulty.BIG, Random(71)).map { it as CreationRound }
        val sixth = rounds[5]
        sixth.targets.forEach { sixth.place(it) }
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(Modifier.background(com.doradsoft.ulpan.Paper)) {
                    ChallengeRounds(Game.CREATION, {}, Difficulty.BIG) { _, _ -> listOf(sixth, rounds.last()) }
                }
            }
        }
        fun capture(stage: String) {
            if (InstrumentationRegistry.getArguments().getString("captureTwilight") != "true") return
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val image = ui.onRoot().captureToImage().asAndroidBitmap()
            context.openFileOutput("twilight-$stage.png", Context.MODE_PRIVATE).use {
                check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        }
        ui.onNodeWithTag("creation-stamp").performScrollTo().performClick()
        ui.onNodeWithTag("creation-done").performClick()
        ui.onNodeWithText(twilightQuestion.text).assertExists()
        ui.onNodeWithTag("game-toolbar").performScrollTo()
        ui.mainClock.advanceTimeBy(1300)
        capture("start")
        ui.onNodeWithTag("hint").performClick()
        ui.onNodeWithTag("twilight-light-0").assertHasClickAction().performClick()
        ui.onNodeWithText(sixth.gifts.first().name.text).assertExists()
        ui.onNodeWithText(sixth.gifts.first().detail.text).assertExists()
        capture("first")
        ui.onNodeWithTag("twilight-light-0").performClick()
        ui.onNodeWithText("גיליתם 1 מתוך 10").assertExists()
        for (index in 1..9) {
            ui.onNodeWithTag("twilight-opinion-0").assertDoesNotExist()
            ui.onNodeWithTag("twilight-finish").assertDoesNotExist()
            ui.onNodeWithTag("twilight-light-$index").performScrollTo().performClick()
        }
        ui.onNodeWithText("גיליתם 10 מתוך 10").assertExists()
        ui.onNodeWithText(sixth.gifts.last().name.text).assertExists()
        ui.onNodeWithTag("next-round").assertDoesNotExist()
        ui.onNodeWithTag("twilight-finish").performScrollTo()
        capture("all")
        twilightAdditions.forEachIndexed { index, line ->
            ui.onNodeWithText(line.text).assertExists()
            ui.onNodeWithTag("twilight-opinion-$index").performScrollTo().performClick()
        }
        ui.onNodeWithTag("twilight-light-1").performScrollTo().performClick()
        ui.onNodeWithText(sixth.gifts[1].name.text).assertExists()
        ui.onNodeWithTag("twilight-finish").performScrollTo().performClick()
        ui.onNodeWithText("״והנה טוב מאד״ · בראשית א׳, ל״א").assertExists()
        ui.onNodeWithTag("next-round").performClick()
        // Compose's test clock may finish the candle animation before the click returns.
        ui.waitUntil(15_000) { ui.onAllNodesWithTag("replay-rounds").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("״וישבת ביום השביעי״ · בראשית ב׳, ב׳").assertExists()
    }

    @Test fun rhymesAreThreadedByDraggingAndTapping() {
        val round = rhymeRounds(Difficulty.LITTLE, Random(4)).first() as RhymeRound
        ui.setContent {
            ChallengeRounds(Game.RHYMES, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
        }
        fun tag(bead: Int) = "rhyme-${round.beads[bead].id}"
        val groups = round.beads.indices.groupBy(round::family).values.toList()
        ui.onNodeWithTag(tag(0)).performClick()
        ui.onNodeWithTag(tag(round.beads.indices.last { round.family(it) != round.family(0) })).performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        val board = ui.onNodeWithTag("rhyme-board")
        fun center(bead: Int) = ui.onNodeWithTag(tag(bead)).fetchSemanticsNode().boundsInRoot.center - board.fetchSemanticsNode().boundsInRoot.topLeft
        val (from, to) = groups[0].map(::center)
        board.performTouchInput { swipe(from, to, 400) }
        ui.runOnIdle { assertEquals(listOf(round.family(groups[0][0])), round.found) }
        for (bead in groups.drop(1).flatten()) ui.onNodeWithTag(tag(bead)).performClick()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun pictureIsDraggedToTheEndOfTheJourney() {
        // Nine to eleven are on the road, and the ride takes an hour.
        val round = JourneyRound(Missing.END, Story.RIDE, 9 * 60 + 30, listOf(60), 30, false)
        ui.setContent {
            ChallengeRounds(Game.DIGITAL_DURATION, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
        }
        assertEquals(9 * 60 to 11 * 60, round.from to round.to)
        ui.onNodeWithTag("road").performTouchInput { swipe(Offset(width * 0.25f, height * 0.6f), Offset(width * 0.5f, height * 0.6f)) }
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("road").performTouchInput {
            val margin = 34.dp.toPx()
            swipe(Offset(width * 0.5f, height * 0.6f), Offset(margin + (width - margin * 2) * 0.75f, height * 0.6f))
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun timerIsSetToTheLengthOfTheJourney() {
        val round = JourneyRound(Missing.LENGTH, Story.TRAIN, 15 * 60 + 15, listOf(75), 15, false)
        ui.setContent {
            ChallengeRounds(Game.DIGITAL_DURATION, {}, Difficulty.BIG) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("minute-down").performTouchInput { click() }
        ui.onNodeWithTag("hour-up").performTouchInput { click() }
        ui.runOnIdle { assertEquals(105, round.timer) }
        ui.onNodeWithTag("minute-up").performTouchInput { click() }
        ui.onNodeWithTag("minute-up").performTouchInput { click() }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun streetIsCrossedAfterLookingBothWays() {
        val round = CrossRound(listOf(Spot.PARKED, Spot.ZEBRA))
        round.clock = 1.5f
        ui.setContent {
            ChallengeRounds(Game.ROAD_SAFETY, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("spot-0").performTouchInput { click() }
        ui.onNodeWithTag("rule").assertExists()
        ui.onNodeWithTag("spot-1").performTouchInput { click() }
        for (word in listOf("שמאלה", "ימינה", "שמאלה")) ui.onNodeWithTag("control-$word").performTouchInput { click() }
        ui.onNodeWithTag("control-חוצים!").performTouchInput { click() }
        ui.onNodeWithText("מחכים שהכביש יתפנה").assertExists()
        ui.runOnIdle { round.clock = 5f }
        ui.onNodeWithTag("control-חוצים!").performTouchInput { click() }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun signsArePlacedPressedAndObeyed() {
        val signs = SignRound(listOf(RoadSign.STOP, RoadSign.CHILDREN), listOf(RoadSign.CHILDREN, RoadSign.STOP))
        val press = PressRound(SignOrder.CHILDREN, listOf(SignSymbol.TRAIN, SignSymbol.CHILDREN), true)
        val junction = PriorityRound(Junction.all.first(), 0)
        val shown = mutableStateOf<Challenge>(signs)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.ROAD_SAFETY, {}, Difficulty.TEEN) { _, _ -> listOf(shown.value) } }
        }
        val from = ui.onNodeWithTag("sign-STOP").fetchSemanticsNode().boundsInRoot.center
        val to = ui.onNodeWithTag("street-STOP").fetchSemanticsNode().boundsInRoot.center
        ui.onNodeWithTag("sign-STOP").performTouchInput { swipe(center, center + (to - from), 400) }
        ui.runOnIdle { assertEquals(setOf(RoadSign.STOP), signs.placed) }
        ui.onNodeWithTag("sign-CHILDREN").performTouchInput { click() }
        ui.onNodeWithTag("street-CHILDREN").performTouchInput { click() }
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = press }
        ui.onNodeWithTag("shape-BLUE_CIRCLE").performTouchInput { click() }
        ui.onNodeWithTag("symbol-CHILDREN").performTouchInput { click() }
        ui.runOnIdle { assertEquals(null to SignSymbol.CHILDREN, press.shape to press.symbol) }
        ui.onNodeWithTag("shape-TRIANGLE").performTouchInput { click() }
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = junction }
        ui.onNodeWithTag("mover-YELLOW").performTouchInput { click() }
        ui.onNodeWithTag("rule").assertExists()
        for (mover in listOf("BLUE", "RED", "YELLOW")) ui.onNodeWithTag("mover-$mover").performTouchInput { click() }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun theKosherKitchenIsSortedServedAndWaitsForMilk() {
        val sort = SortRound(listOf(Ware.STEAK, Ware.MILK), listOf(Zone.MEAT, Zone.DAIRY))
        val meal = GatherRound(Setting.BY_SHULCHAN_ARUCH, listOf(Ware.RICE, Ware.STEAK, Ware.CHEESE))
        val wait = WaitRound(Custom.THREE, 720, 60)
        val rinse = RinseRound(Random(1))
        val shown = mutableStateOf<Challenge>(sort)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.KOSHER_KITCHEN, {}, Difficulty.TEEN) { _, _ -> listOf(shown.value) } }
        }
        fun tap(tag: String) = ui.onNodeWithTag(tag).performTouchInput { click() }
        fun drag(tag: String, to: String) {
            val way = ui.onNodeWithTag(to).fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag(tag).performTouchInput { swipe(center, center + way, 400) }
        }
        drag("ware-STEAK", "zone-MEAT")
        tap("ware-MILK")
        tap("zone-DAIRY")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = meal }
        drag("ware-RICE", "table")
        tap("ware-CHEESE")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = wait }
        // From twelve to a quarter turn later, which is three hours.
        ui.onNodeWithTag("dial").performTouchInput {
            down(Offset(centerX, height * 0.2f))
            for (step in 1..18) moveTo(center + Offset(kotlin.math.sin(step * Math.PI / 36).toFloat(), -kotlin.math.cos(step * Math.PI / 36).toFloat()) * (width * 0.3f))
            up()
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = rinse }
        drag("bite-BREAD", "boy")
        tap("bite-WATER")
        drag("bite-CHICKEN", "boy")
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun theSabbathTableIsSetLitAndServed() {
        val table = SetRound(listOf(Thing.COVER, Thing.CHALLOT, Thing.CUP))
        val evening = ActsRound(Evening.YAKNEHAZ, false, Random(1))
        val meals = MealsRound(Random(1))
        val smells = SpiceRound(false, Random(1))
        val shown = mutableStateOf<Challenge>(table)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.SHABBAT_HAVDALAH, {}, Difficulty.TEEN) { _, _ -> listOf(shown.value) } }
        }
        fun tap(tag: String) = ui.onNodeWithTag(tag).performTouchInput { click() }
        fun drag(tag: String, to: String) {
            val way = ui.onNodeWithTag(to).fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag(tag).performTouchInput { swipe(center, center + way, 400) }
        }
        drag("thing-CHALLOT", "spot-CHALLOT")
        drag("thing-COVER", "spot-CHALLOT")
        tap("thing-CUP")
        tap("spot-CUP")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = evening }
        drag("act-HOLIDAY_WINE", "room")
        tap("act-SPICES")
        ui.onNodeWithText("נסו שוב").assertExists()
        for (act in Evening.YAKNEHAZ.acts.drop(1)) tap("act-$act")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = meals }
        for ((i, loaf) in meals.loaves.indices.filter { meals.loaves[it] }.withIndex()) if (i == 0) drag("loaf-$loaf", "meal-THIRD") else tap("loaf-$loaf")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = smells }
        for (spice in Spice.entries) drag("spice-$spice", "shelf-${smells.shelf(spice)}")
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun aPictureIsPaintedInTheMirrorAndAPaperIsFolded() {
        val mosaic = squares(Way.SIDE, listOf("ry..yr", "rr..rr")) { x, y -> minOf(x, 5 - x) to y }
        val painted = PaintRound(mosaic)
        val folded = FoldRound(Paper("rhombus", listOf(Offset(0f, -1f), Offset(0.5f, 0f), Offset(0f, 1f), Offset(-0.5f, 0f)), listOf(0f, 90f)), true, 90f)
        ui.setContent { ChallengeRounds(Game.SYMMETRY, {}, Difficulty.TEEN) { _, _ -> listOf(painted, folded) } }
        fun stroke(vararg cells: Int) = ui.onNodeWithTag("mosaic").performTouchInput {
            val (unit, corner) = painted.spread(width.toFloat(), height.toFloat())
            fun middle(cell: Int) = Offset(cell % 6 + 0.5f, cell / 6 + 0.5f) * unit + corner
            down(middle(cells[0]))
            for (cell in cells.drop(1)) moveTo(middle(cell))
            up()
        }
        stroke(5, 11, 10)
        ui.runOnIdle { assertEquals(3, painted.put.size) }
        ui.onNodeWithTag("pot-y").performClick()
        stroke(4)
        ui.onNodeWithTag("next-round").performClick()
        ui.onNodeWithTag("fold").performClick()
        ui.waitUntil(5000) { folded.found.size == 1 }
        ui.mainClock.advanceTimeBy(2000)
        ui.onNodeWithTag("paper").performTouchInput { click(Offset(width * 0.9f, height / 2f)) }
        ui.onNodeWithTag("fold").performClick()
        ui.waitUntil(5000) { folded.found.size == 2 }
        ui.mainClock.advanceTimeBy(2000)
        ui.onNodeWithTag("no-more").performClick()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun aStickMendsAnExercise() {
        val field = Exercise(listOf(1, 1, 1), times = false)
        val round = StickRound(StickTask(field, field.write(listOf(6, 4, 4), minus = false), field.write(listOf(0, 4, 4), minus = false), 1))
        ui.setContent { ChallengeRounds(Game.MATCHSTICKS, {}, Difficulty.LITTLE) { _, _ -> listOf(round) } }
        fun drag(from: Int, to: Int) = ui.onNodeWithTag("sticks").performTouchInput {
            val (unit, corner, tall) = round.spread(width.toFloat(), height.toFloat(), 120.dp.toPx())
            fun middle(place: Int) = field.shape(tall)[place].let { Offset((it.x1 + it.x2) / 2, (it.y1 + it.y2) / 2) * unit + corner }
            swipe(middle(from), middle(to), 400)
        }
        // The middle of the 6 goes first to a wrong place, and then to its upper right.
        drag(6, 7)
        ui.runOnIdle { assertEquals(1, round.moved) }
        ui.onNodeWithTag("undo").performClick()
        drag(6, 1)
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun stonesFillAMagicSquare() {
        val round = SquareRound(Magic(3, listOf(2, 7, 6, 9, 5, 1, 4, 3, 8), listOf(0, 4), listOf(5, 2), told = true))
        ui.setContent { ChallengeRounds(Game.MAGIC_SQUARES, {}, Difficulty.LITTLE) { _, _ -> listOf(round) } }
        ui.onNodeWithTag("stone-0").performClick()
        ui.onNodeWithTag("cell-0").performClick()
        ui.onNodeWithTag("cell-0").performClick()
        ui.runOnIdle { assertTrue(round.put.isEmpty()) }
        ui.onNodeWithTag("stone-0").performClick()
        ui.onNodeWithTag("cell-4").performClick()
        val way = ui.onNodeWithTag("cell-0").fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag("stone-1").fetchSemanticsNode().boundsInRoot.center
        ui.onNodeWithTag("stone-1").performTouchInput { swipe(center, center + way, 400) }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun aTowerIsBuiltWithTapsAndDrags() {
        val round = HanoiRound(Towers(listOf(0, 0), 2))
        ui.setContent { ChallengeRounds(Game.TOWER_OF_HANOI, {}, Difficulty.BABY) { _, _ -> listOf(round) } }
        ui.onNodeWithTag("peg-0").performClick()
        ui.onNodeWithTag("peg-1").performClick()
        ui.runOnIdle { assertEquals(listOf(1, 0), round.at) }
        ui.onNodeWithTag("towers").performTouchInput { swipe(Offset(width * 0.17f, height * 0.6f), Offset(width * 0.83f, height * 0.5f), 400) }
        ui.runOnIdle { assertEquals(listOf(1, 2), round.at) }
        ui.onNodeWithTag("peg-1").performClick()
        ui.onNodeWithTag("peg-2").performClick()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun theFarmerSailsEveryoneOver() {
        val who = listOf(RiverKind.FARMER, RiverKind.CAT, RiverKind.MOUSE, RiverKind.CHEESE).map { Passenger(it) }
        val round = RiverRound(Crossing(RiverRule.EATEN, who, 3, eats = listOf(RiverKind.CAT to RiverKind.MOUSE, RiverKind.MOUSE to RiverKind.CHEESE)))
        ui.setContent { ChallengeRounds(Game.RIVER_CROSSING, {}, Difficulty.LITTLE) { _, _ -> listOf(round) } }
        ui.onNodeWithTag("sail-$FAR").performClick()
        ui.runOnIdle { assertEquals(0, round.progressValue) }
        for (step in 1..3) {
            val (crew, to) = checkNotNull(round.next())
            for (i in crew) if (i !in round.aboard) ui.onNodeWithTag("rider-$i").performClick()
            ui.onNodeWithTag("sail-$to").performClick()
            ui.waitForIdle()
            ui.mainClock.advanceTimeBy(1500)
            ui.waitForIdle()
            ui.runOnIdle { assertEquals(step, round.progressValue) }
        }
        ui.waitUntil(5_000) { ui.onAllNodesWithTag("replay-rounds").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun anAnimalGoesIntoItsHome() {
        val guests = listOf(Animal.DOG, Animal.BEE, Animal.FISH)
        val round = HomeRound(guests.map { it.home }, guests)
        ui.setContent { ChallengeRounds(Game.ANIMAL_HOMES, {}, Difficulty.BABY) { _, _ -> listOf(round) } }
        ui.onNodeWithTag("guest-DOG").performClick()
        ui.onNodeWithTag("home-HIVE").performClick()
        ui.runOnIdle { assertTrue(round.inside.isEmpty()) }
        ui.onNodeWithTag("home-KENNEL").performClick()
        for (guest in guests.drop(1)) {
            val way = ui.onNodeWithTag("home-${guest.home.name}").fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag("guest-${guest.name}").fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag("guest-${guest.name}").performTouchInput { swipe(center, center + way, 400) }
        }
        ui.onNodeWithTag("inside-FISH", useUnmergedTree = true).assertExists()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun theMoonIsDraggedAroundTheEarthAndHungOnItsDays() {
        val sky = MoonSkyRound(listOf(quarters[2], quarters[0]), orbit = true)
        val order = MoonOrderRound(listOf(3, 15, 27), Random(1))
        val shown = mutableStateOf<Challenge>(sky)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.MOON_PHASES, {}, Difficulty.BIG) { _, _ -> listOf(shown.value) } }
        }
        // The sun is on the right, so the full moon is on the left.
        ui.onNodeWithTag("orbit").performScrollTo().performTouchInput { swipe(Offset(width * 0.44f, height * 0.12f), Offset(width * 0.12f, height * 0.5f), 400) }
        ui.waitForIdle()
        ui.mainClock.advanceTimeBy(2500)
        ui.waitUntil(10_000) { sky.at == 1 }
        while (!sky.there) ui.onNodeWithTag("later").performClick()
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = order }
        for (day in order.days) {
            val way = ui.onNodeWithTag("day-$day").fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag("moon-$day").fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag("moon-$day").performTouchInput { swipe(center, center + way, 400) }
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun aTreeGrowsFromItsRootAndVerbsGoHome() {
        val tree = TreeRound(roots.first { it.letters == "נתנ" }, Random(1))
        val street = StreetRound(Random(1))
        val shown = mutableStateOf<Challenge>(tree)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.WORD_ROOTS, {}, Difficulty.TEEN) { _, _ -> listOf(shown.value) } }
        }
        fun drag(card: Int, to: String) {
            val way = ui.onNodeWithTag(to).fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag("card-$card").fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag("card-$card").performTouchInput { swipe(center, center + way, 400) }
        }
        while (!tree.grown) {
            ui.onNodeWithTag("letter-${tree.opening.pattern.indices.first { i -> tree.opening.place(i)?.let { it !in tree.fallen } == true }}").performClick()
            ui.waitForIdle()
        }
        for (word in tree.root.family) drag(tree.cards.indexOf(word), "tree")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = street }
        for ((i, verb) in street.verbs.withIndex()) drag(i, "building-${verb.first.ordinal}")
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun anEndingMultipliesAndBubblesPop() {
        val spell = SpellRound(timeTwo.take(2))
        val bubbles = BubbleRound(floating.take(2), Random(1))
        val shown = mutableStateOf<Challenge>(spell)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.PLURALS, {}, Difficulty.BIG) { _, _ -> listOf(shown.value) } }
        }
        for (i in spell.spells.indices) {
            ui.waitUntil(10_000) { spell.at == i && !spell.multiplied }
            val card = "ending-${spell.spell.parts[0].ending.name}"
            val way = ui.onNodeWithTag("word-0").fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag(card).fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag(card).performTouchInput { swipe(center, center + way, 400) }
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = bubbles }
        for (i in bubbles.calls) ui.onNodeWithTag("bubble-$i").performClick()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun aReelOfNumbersPrintsEveryOrder() {
        val machine = ReelRound(orders.filter { it.picture == "egg" }, Random(1))
        ui.setContent { ChallengeRounds(Game.GENDER_NUMBERS, {}, Difficulty.BIG) { _, _ -> listOf(machine) } }
        for (i in machine.orders.indices) {
            while (machine.reel[machine.shown] != machine.order.answer) {
                ui.onNodeWithTag("down").performClick()
                ui.waitForIdle()
            }
            ui.onNodeWithTag("print").performClick()
            ui.waitForIdle()
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun aBridgeOfWordsIsBuilt() {
        val bridge = synonymRounds(Difficulty.LITTLE, Random(1))[0] as PathRound
        ui.setContent { ChallengeRounds(Game.SYNONYMS, {}, Difficulty.LITTLE) { _, _ -> listOf(bridge) } }
        for ((i, step) in bridge.steps.withIndex()) {
            val card = "card-${bridge.cards.indexOf(step.card)}"
            val way = ui.onNodeWithTag("step-$i").fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag(card).fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag(card).performTouchInput { swipe(center, center + way, 400) }
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun aPictureTurnsAndWordsFindTheirOpposites() {
        val turn = TurnRound(OppositeScene.DAY, back = false)
        val mirror = MirrorRound(listOf(OppositeScene.BIG.pair, OppositeScene.UP.pair), Random(1))
        val story = OppositeStory.KING.round(Random(1))
        val shown = mutableStateOf<Challenge>(turn)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.OPPOSITES, {}, Difficulty.BIG) { _, _ -> listOf(shown.value) } }
        }
        fun drag(tag: String, to: String) {
            val way = ui.onNodeWithTag(to).fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag(tag).performTouchInput { swipe(center, center + way, 400) }
        }
        fun over() = ui.onNodeWithTag("replay-rounds").assertExists()
        ui.onNodeWithTag("scene").performTouchInput { swipe(topCenter + Offset(0f, 5f), bottomCenter - Offset(0f, 5f), 400) }
        over()
        ui.runOnIdle { shown.value = mirror }
        drag("side-${mirror.cards.indexOf(Side(0, false))}", "side-${mirror.cards.indexOf(Side(0, true))}")
        for (second in listOf(true, false)) ui.onNodeWithTag("side-${mirror.cards.indexOf(Side(1, second))}").performTouchInput { click() }
        over()
        ui.runOnIdle { shown.value = story }
        for ((i, bit) in story.bits.withIndex()) drag("word-${story.words.indexOf(bit.to)}", "bit-$i")
        over()
    }

    @Test fun aGlassFindsSignsAndAStampEndsIt() {
        val eggs = EggRound(listOf(Egg.GOOD, Egg.SWAPPED, Egg.ROUND, Egg.GOOD, Egg.SHARP, Egg.SWAPPED))
        val animal = AnimalRound(Creature.PIG)
        val shown = mutableStateOf<Challenge>(animal)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.KOSHER_SIGNS, {}, Difficulty.TEEN) { _, _ -> listOf(shown.value) } }
        }
        fun over() = ui.onNodeWithTag("replay-rounds").assertExists()
        // The glass goes over the whole scene, line by line.
        ui.onNodeWithTag("glass").performTouchInput {
            down(Offset(width / 2f, 2f))
            for (line in 0..24) for (i in 0..16) moveTo(Offset(width * (if (line % 2 == 0) i else 16 - i) / 16f, height * line / 24f))
            up()
        }
        ui.runOnIdle { assertEquals(2, animal.found.size) }
        val way = ui.onNodeWithTag("glass").fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag("stamp-false").fetchSemanticsNode().boundsInRoot.center
        ui.onNodeWithTag("stamp-false").performTouchInput { swipe(center, center + way, 400) }
        over()
        ui.runOnIdle { shown.value = eggs }
        for (i in listOf(0, 3)) ui.onNodeWithTag("egg-$i").performTouchInput { click() }
        over()
    }

    @Test fun aComicIsFinishedWordsAreBurstAndALadderIsBuilt() {
        val ladder = LadderRound(listOf(5, 2, 7, 0))
        val talk = friendsRounds(Difficulty.BIG, Random(1))[1] as TalkRound
        val shown = mutableStateOf<Challenge>(ladder)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.BEIN_ADAM, {}, Difficulty.TEEN) { _, _ -> listOf(shown.value) } }
        }
        fun tap(tag: String) = ui.onNodeWithTag(tag).performTouchInput { click() }
        fun drag(tag: String, to: String) {
            val way = ui.onNodeWithTag(to).fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag(tag).performTouchInput { swipe(center, center + way, 400) }
        }
        fun over() = ui.onNodeWithTag("replay-rounds").assertExists()
        for (step in listOf(5, 2, 7)) drag("step-$step", "rung-$step")
        tap("step-0")
        tap("rung-0")
        over()
        ui.runOnIdle { shown.value = talk }
        for ((i, saying) in talk.sayings.withIndex()) if (!saying.good) tap("saying-$i")
        over()
        for (story in Comic.entries) {
            ui.runOnIdle { shown.value = StoryRound(story) }
            drag("mover-0", "target-0")
            over()
        }
        ui.runOnIdle { shown.value = StoryRound(Comic.GUEST) }
        tap("mover-0")
        tap("target-0")
        over()
    }

    @Test fun fridayEndsWithCandlesAndMelachotAreSorted() {
        val eve = EveRound(listOf(FridayDeed.SOUP, FridayDeed.BOOK, FridayDeed.CAR))
        val borer = BorerRound(Random(2))
        val sort = vessels(Random(1))
        val shown = mutableStateOf<Challenge>(eve)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.SHABBAT_MELACHOT, {}, Difficulty.BIG) { _, _ -> listOf(shown.value) } }
        }
        fun tap(tag: String) = ui.onNodeWithTag(tag).performTouchInput { click() }
        fun drag(tag: String, to: String) {
            val way = ui.onNodeWithTag(to).fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag(tag).performTouchInput { swipe(center, center + way, 400) }
        }
        fun over() = ui.onNodeWithTag("replay-rounds").assertExists()
        tap("deed-SOUP")
        tap("deed-CAR")
        over()
        ui.runOnIdle { shown.value = borer }
        repeat(2) { tap("choose-true") }
        val food = borer.bowl.indices.filter { borer.bowl[it] }
        for (i in food.dropLast(1)) drag("bowl-$i", "plate")
        tap("bowl-${food.last()}")
        over()
        ui.runOnIdle { shown.value = sort }
        for ((i, card) in sort.cards.withIndex()) if (i == 0) {
            tap("card-0")
            tap("place-${card.second}")
        } else if (i !in sort.placed) drag("card-$i", "place-${sort.cards.indices.first { it !in sort.placed && sort.cards[it].first == card.first }.let { sort.cards[it].second }}")
        over()
    }

    @Test fun tefillinArePutOnWoundAndTakenOff() {
        val dress = TefillinDress(lefty = true, tallit = true)
        val head = HeadRound(Random(1))
        val rooms = MatchRound(Match.ROOMS, Random(1))
        val shin = MatchRound(Match.SHIN, Random(1))
        val days = DaysRound(listOf(TefillinDay.SHABBAT, TefillinDay.PURIM, TefillinDay.HANUKKAH, TefillinDay.KIPPUR))
        val undress = UndressRound(lefty = false, tallit = false)
        val shown = mutableStateOf<Challenge>(dress)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.TEFILLIN, {}, Difficulty.TEEN) { _, _ -> listOf(shown.value) } }
        }
        fun tap(tag: String) = ui.onNodeWithTag(tag).performTouchInput { click() }
        fun drag(tag: String, to: String) {
            val way = ui.onNodeWithTag(to).fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag(tag).performTouchInput { swipe(center, center + way, 400) }
        }
        fun over() = ui.onNodeWithTag("replay-rounds").assertExists()
        drag("piece-TALLIT", "spot-CHEST")
        drag("piece-YAD", "spot-WEAK_ARM")
        // He writes with his left hand, so the arm is mirrored, and the canvas with it.
        ui.onNodeWithTag("arm").performTouchInput {
            down(Offset(width * 0.82f, centerY - 90.dp.toPx()))
            for (pass in 1..4) for (step in 1..10) moveTo(Offset(width * (0.88f - 0.089f * pass), centerY + (if (pass % 2 == 1) -90 + step * 18 else 90 - step * 18).dp.toPx()))
            up()
        }
        ui.runOnIdle { assertEquals(4, dress.turns) }
        repeat(3) { tap("arm") }
        ui.onNodeWithTag("friend").assertExists()
        tap("piece-ROSH")
        tap("spot-HAIR")
        repeat(3) { tap("arm") }
        over()
        ui.runOnIdle { shown.value = head }
        ui.onNodeWithTag("head").performTouchInput {
            val k = width / 400f
            swipe(Offset(if (head.box < 0.5f) 98f else 300f, if (head.box < 0.5f) 145f else 55f) * k, Offset(155f, 45f) * k, 500)
            swipe(Offset(if (head.tied < 0.5f) 344f else 325f, if (head.tied < 0.5f) 125f else 365f) * k, Offset(341f, 224f) * k, 500)
        }
        over()
        ui.runOnIdle { shown.value = rooms }
        drag("card-0", "slot-4")
        for (i in 1..4) drag("card-$i", "slot-${i - 1}")
        over()
        ui.runOnIdle { shown.value = shin }
        drag("card-0", "slot-0")
        tap("card-1")
        tap("slot-1")
        over()
        ui.runOnIdle { shown.value = days }
        tap("day-PURIM")
        tap("day-HANUKKAH")
        over()
        ui.runOnIdle { shown.value = undress }
        drag("worn-ROSH", "bag")
        tap("worn-YAD")
        over()
    }

    @Test fun aTzitzitIsHungWoundAndChecked() {
        val line = HangRound(listOf(Garment.KATAN, Garment.SCARF))
        val threads = ThreadRound()
        val tie = TieRound(Winding.SEPHARAD, 3, 4)
        val sum = SumRound(Random(1))
        val dawn = DawnRound(false)
        val check = InspectRound(listOf(FringeState.WHOLE, FringeState.TORN, FringeState.SHORT, FringeState.FAR))
        val third = ThirdRound(true)
        val shown = mutableStateOf<Challenge>(line)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.TZITZIT, {}, Difficulty.TEEN) { _, _ -> listOf(shown.value) } }
        }
        fun tap(tag: String) = ui.onNodeWithTag(tag).performTouchInput { click() }
        fun drag(tag: String, to: String) {
            val way = ui.onNodeWithTag(to).fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag(tag).performTouchInput { swipe(center, center + way, 400) }
        }
        fun over() = ui.onNodeWithTag("replay-rounds").assertExists()
        for (i in 0..2) drag("tassel-card", "corner-KATAN-$i")
        tap("corner-KATAN-3")
        over()
        ui.runOnIdle { shown.value = threads }
        drag("string-card", "corner")
        repeat(3) { tap("string-card") }
        tap("tie")
        over()
        ui.runOnIdle { shown.value = tie }
        // Five passes of the finger over the strings.
        ui.onNodeWithTag("strings").performTouchInput {
            down(Offset(centerX - 90.dp.toPx(), centerY))
            for (pass in 1..5) for (step in 1..10) moveTo(Offset(centerX + (if (pass % 2 == 1) -90 + step * 18 else 90 - step * 18).dp.toPx(), centerY))
            up()
        }
        ui.runOnIdle { assertEquals(5, tie.turns) }
        tap("tie")
        over()
        ui.runOnIdle { shown.value = sum }
        drag("part-WORD", "sum")
        tap("part-STRINGS")
        tap("part-KNOTS")
        over()
        ui.runOnIdle { shown.value = dawn }
        ui.onNodeWithTag("sky").performTouchInput { swipe(Offset(centerX, height * 0.9f), Offset(centerX, height * 0.3f), 400) }
        tap("bless")
        drag("words-KATAN", "wrap-KATAN")
        tap("words-GADOL")
        tap("wrap-GADOL")
        over()
        ui.runOnIdle { shown.value = check }
        tap("corner-1")
        tap("corner-3")
        over()
        ui.runOnIdle { shown.value = third }
        ui.onNodeWithTag("third").performTouchInput { swipe(center, center - Offset(0f, height * 0.82f * 0.39f + 18.dp.toPx()), 600) }
        over()
    }

    @Test fun aHanukkiahIsForgedFilledAndLit() {
        val light = LightRound(3, ordered = true, bless = true)
        val forge = ForgeRound(listOf(2, 2, 2, 2, 2, 2, 2, 3, 2))
        val door = DoorRound()
        val friday = MeetingRound(Meeting.FRIDAY, false)
        val oil = OilRound(false, 2)
        val shown = mutableStateOf<Challenge>(light)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.HANUKKIAH, {}, Difficulty.TEEN) { _, _ -> listOf(shown.value) } }
        }
        fun tap(tag: String) = ui.onNodeWithTag(tag).performTouchInput { click() }
        fun middle(tag: String) = ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center
        fun drag(tag: String, to: String) {
            val way = middle(to) - middle(tag)
            ui.onNodeWithTag(tag).performTouchInput { swipe(center, center + way, 400) }
        }
        drag("candle-card", "cup-0")
        for (i in 1..2) tap("cup-$i")
        tap("shamash")
        tap("words-LIGHT")
        tap("words-MIRACLES")
        // The shamash goes over the candles from the new one to the first.
        val corner = ui.onNodeWithTag("window").fetchSemanticsNode().boundsInRoot.topLeft
        val stops = listOf(middle("shamash"), middle("cup-2"), middle("cup-1"), middle("cup-0")).map { it - corner }
        ui.onNodeWithTag("window").performTouchInput {
            down(stops[0])
            for (i in 1..3) for (step in 1..10) moveTo(stops[i - 1] + (stops[i] - stops[i - 1]) * (step / 10f))
            up()
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = forge }
        ui.onNodeWithTag("arm-4").performTouchInput { swipe(center, center - Offset(0f, 80.dp.toPx()), 400) }
        ui.runOnIdle { assertTrue(forge.heights[4] > 2) }
        while (forge.heights[7] != 2) tap("arm-7")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = door }
        drag("hanukkiah-card", "spot-false-LOW")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = friday }
        drag("match-card", "thing-HANUKKIAH")
        tap("thing-SHABBAT")
        tap("thing-KIDDUSH")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = oil }
        ui.onNodeWithTag("times").assertExists()
        ui.mainClock.autoAdvance = false
        for (cup in 0..1) {
            ui.onNodeWithTag("cup-$cup").performTouchInput { down(center) }
            ui.waitForIdle()
            // A cup of a weekday is full after a little more than a second.
            repeat(10) { if (oil.levels[cup] < oil.need) ui.mainClock.advanceTimeBy(200) }
            ui.onNodeWithTag("cup-$cup").performTouchInput { up() }
            ui.waitForIdle()
            ui.mainClock.advanceTimeByFrame()
        }
        ui.mainClock.autoAdvance = true
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun aMezuzahIsWrittenRolledAndFixed() {
        val door = FixRound(true, null, 0)
        val tilted = FixRound(false, Tilt.ASHKENAZ, 1)
        val house = HouseRound(listOf(MezuzahRoom.LIVING, MezuzahRoom.BATH, MezuzahRoom.ENTRANCE, MezuzahRoom.KITCHEN))
        val scroll = ScrollRound(Random(1))
        val hinge = HingeRound(listOf(Hinge(true, false), Hinge(false, false)))
        val shown = mutableStateOf<Challenge>(door)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.MEZUZAH, {}, Difficulty.TEEN) { _, _ -> listOf(shown.value) } }
        }
        fun tap(tag: String) = ui.onNodeWithTag(tag).performTouchInput { click() }
        fun drag(tag: String, to: String) {
            val way = ui.onNodeWithTag(to).fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag(tag).performTouchInput { swipe(center, center + way, 400) }
        }
        drag("mezuzah-card", "place-false-THIRD")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = tilted }
        tap("place-true-THIRD")
        repeat(2) { tap("turn-left") }
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = house }
        for (room in house.needs) drag("mezuzah-card", "room-$room")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = scroll }
        drag("passage-SHEMA", "parchment")
        tap("passage-VEHAYA")
        ui.onNodeWithTag("parchment").performTouchInput { swipe(Offset(width * 0.05f, centerY), Offset(width * 0.98f, centerY), 400) }
        ui.runOnIdle { assertTrue(scroll.rolled > 0.8f) }
        tap("parchment")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = hinge }
        drag("mezuzah-card", "post-true")
        tap("post-false")
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun aHarvestIsCountedGivenAndSeparated() {
        val give = GiveRound(Gift.SECOND, false, Random(1))
        val wheel = HarvestWheelRound(Random(1))
        val count = CountRound(listOf(Share(20, 2, Gift.FIRST.reading, Gift.FIRST.reading, Taker.LEVI), Share(100, 10, Gift.FIRST.reading, Gift.FIRST.reading, Taker.LEVI)))
        val kitchen = KitchenRound(Basket.DOUBT, Random(1))
        val shown = mutableStateOf<Challenge>(give)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.TERUMOT, {}, Difficulty.TEEN) { _, _ -> listOf(shown.value) } }
        }
        fun tap(tag: String) = ui.onNodeWithTag(tag).performTouchInput { click() }
        fun drag(tag: String, to: String) {
            val way = ui.onNodeWithTag(to).fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag(tag).performTouchInput { swipe(center, center + way, 400) }
        }
        for (gift in give.gifts) drag("gift-$gift", "taker-${gift.taker}")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = wheel }
        drag("kind-FREE", "year-SEVEN")
        for (year in Year.entries - Year.SEVEN) {
            tap("kind-${year.kind}")
            tap("year-$year")
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = count }
        // Two fruits, and then a quick finger over a whole row of ten.
        ui.onNodeWithTag("crate").performTouchInput { swipe(Offset(width * 0.05f, height * 0.25f), Offset(width * 0.15f, height * 0.25f), 200) }
        ui.runOnIdle { assertEquals(1, count.at) }
        ui.onNodeWithTag("crate").performTouchInput { swipe(Offset(width * 0.05f, height * 0.25f), Offset(width * 0.95f, height * 0.25f), 60) }
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = kitchen }
        for (deed in Basket.DOUBT.deeds) tap("deed-$deed")
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun theSunMovesAndTheSiddurIsPacked() {
        val sky = SkyRound(listOf(Deed.SHEMA, Deed.MODEH), listOf(DayPart.MORNING, DayPart.NIGHT))
        val order = OrderRound(shacharit, true, Random(1))
        val pack = PackRound(SpecialDay.SHABBAT, Random(1))
        val pages = AmidahRound(AmidahDay.SUKKOT, listOf(Slip.RAIN, Slip.COME))
        val shown = mutableStateOf<Challenge>(sky)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.PRAYER_ORDER, {}, Difficulty.TEEN) { _, _ -> listOf(shown.value) } }
        }
        fun tap(tag: String) = ui.onNodeWithTag(tag).performTouchInput { click() }
        fun drag(tag: String, to: String) {
            val way = ui.onNodeWithTag(to).fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag(tag).performTouchInput { swipe(center, center + way, 400) }
        }
        ui.onNodeWithTag("sky").performTouchInput { swipe(Offset(width * 0.6f, height * 0.3f), Offset(width * 0.1f, height * 0.3f), 500) }
        ui.runOnIdle { assertEquals(1, sky.at) }
        tap("time-MORNING")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = order }
        for (i in shacharit.indices) drag("step-$i", "place-$i")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = pack }
        tap("page-HALLEL")
        ui.onNodeWithText("נסו שוב").assertExists()
        drag("page-TORAH", "siddur")
        tap("page-MUSAF")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = pages }
        if (ui.onAllNodesWithTag("flip-next").fetchSemanticsNodes().isNotEmpty()) {
            ui.onNodeWithTag("flip-next").performClick()
            ui.waitUntil(5_000) { pages.currentPage == 1 }
        }
        val target = ui.onNodeWithTag("blessing-17").fetchSemanticsNode().boundsInWindow.center
        val slip = ui.onNodeWithTag("slip-COME")
        val by = target - slip.fetchSemanticsNode().boundsInWindow.center
        slip.performTouchInput { swipe(center, center + by, 400) }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun theMealIsEatenAndThenBlessed() {
        val table = TableRound(Difficulty.TEEN, listOf(Part(Dish.DATES), Part(Dish.EGG), Part(Dish.WATER, little = true)), listOf(Card.ETZ, Card.NEFASHOT, Card.NONE))
        ui.setContent { ChallengeRounds(Game.AFTER_BLESSING, {}, Difficulty.TEEN) { _, _ -> listOf(table) } }
        fun drag(tag: String, to: String) {
            val way = ui.onNodeWithTag(to).fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag(tag).performTouchInput { swipe(center, center + way, 400) }
        }
        // The time of the board and not of the device, which may draw it slowly.
        ui.mainClock.advanceTimeUntil(20_000) { table.eating == null }
        ui.onNodeWithTag("food-0").assertExists()
        drag("card-NONE", "booklet")
        ui.onNodeWithText("נסו שוב").assertExists()
        drag("card-NEFASHOT", "booklet")
        ui.onNodeWithTag("placed-NEFASHOT", useUnmergedTree = true).assertExists()
        ui.onNodeWithTag("card-ETZ").performTouchInput { click() }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun aPlaceMayBeTappedBeforeItsCard() {
        val order = MoonOrderRound(listOf(3, 15, 27), Random(1))
        ui.setContent { ChallengeRounds(Game.MOON_PHASES, {}, Difficulty.LITTLE) { _, _ -> listOf(order) } }
        for (day in order.days) {
            ui.onNodeWithTag("day-$day").performTouchInput { click() }
            ui.runOnIdle { assertTrue(day !in order.placed) }
            val moon = ui.onNodeWithTag("moon-$day")
            if (day == order.days.first()) {
                val from = moon.fetchSemanticsNode().boundsInRoot.center
                val to = ui.onNodeWithTag("day-$day").fetchSemanticsNode().boundsInRoot.center
                ui.onRoot().performTouchInput {
                    down(from)
                    moveTo(to)
                    cancel()
                }
                ui.runOnIdle { assertTrue(day !in order.placed) }
            }
            moon.performTouchInput { click() }
            ui.runOnIdle { assertTrue(day in order.placed) }
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun currencyIsMatchedExchangedComparedAndMoved() {
        val all = currencyRounds(Difficulty.TEEN, Random(3))
        val cards = all.filterIsInstance<PostcardRound>().first()
        val counter = all.filterIsInstance<ExchangeRound>()[1]
        val shops = all.filterIsInstance<ShopsRound>().first()
        val rate = all.filterIsInstance<RateRound>().first()
        val shown = mutableStateOf<Challenge>(cards)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.CURRENCY, {}, Difficulty.TEEN) { _, _ -> listOf(shown.value) } }
        }
        fun tap(tag: String) = ui.onNodeWithTag(tag).performTouchInput { click() }
        fun drag(tag: String, to: String) {
            val way = ui.onNodeWithTag(to).fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag(tag).performTouchInput { swipe(center, center + way, 400) }
        }
        for (note in cards.notes) drag("note-$note", "card-$note")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = counter }
        while (counter.next != null) {
            val value = counter.next
            tap("cash-$value")
            ui.waitForIdle()
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = shops }
        for (shop in shops.order) tap("shop-${shop.currency}")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = rate }
        repeat(kotlin.math.abs(rate.target - rate.start) / 10) { tap(if (rate.target > rate.start) "up" else "down") }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun shoppingKeepsTheBudgetTheFoodAndTheReceipt() {
        val shop = ShopRound(listOf(Need(Product.JUICE, 2)), listOf(Pack(Product.JUICE, 1, 700), Pack(Product.JUICE, 2, 1500)))
        val meals = MealRound(listOf(Food(Product.BREAD, 1), Food(Product.MILK, 0)), 2)
        val receipt = ReceiptRound.deal(4, 1, Random(2))
        val shown = mutableStateOf<Challenge>(shop)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.SMART_SHOPPING, {}, Difficulty.BIG) { _, _ -> listOf(shown.value) } }
        }
        fun tap(tag: String) = ui.onNodeWithTag(tag).performTouchInput { click() }
        fun drag(tag: String, to: String) {
            val way = ui.onNodeWithTag(to).fetchSemanticsNode().boundsInRoot.center - ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag(tag).performTouchInput { swipe(center, center + way, 400) }
        }
        tap("pack-1")
        ui.onNodeWithText("נסו שוב").assertExists()
        tap("cart-0")
        ui.runOnIdle { assertTrue(shop.cart.isEmpty()) }
        tap("pack-0")
        drag("pack-0", "cart")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = meals }
        drag("food-0", "day-0")
        ui.onNodeWithText("נסו שוב").assertExists()
        drag("food-1", "day-0")
        tap("food-0")
        tap("day-1")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = receipt }
        tap("charge-${receipt.charges.indexOfFirst { it.mistake != null }}")
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun helpIsCalledAndTheFamilyFindsTheSafePlace() {
        val call = CallRound(Mishap.HURT, note = false, talk = true, choose = true)
        val shelter = ShelterRound(Scene.HOME_SIREN, Scene.HOME_SIREN.rooms)
        val shown = mutableStateOf<Challenge>(call)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.EMERGENCY, {}, Difficulty.BIG) { _, _ -> listOf(shown.value) } }
        }
        fun tap(tag: String) = ui.onNodeWithTag(tag).performTouchInput { click() }
        for (key in "102#") tap("key-$key")
        ui.runOnIdle { assertEquals("", call.digits) }
        for (key in "101#") tap("key-$key")
        tap("say-PLACE")
        tap("say-STORY")
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = shelter }
        tap("room-ELEVATOR")
        ui.onNodeWithText("לא נכנסים למעלית").assertExists()
        val from = ui.onNodeWithTag("family").fetchSemanticsNode().boundsInRoot.center
        val to = ui.onNodeWithTag("room-MAMAD").fetchSemanticsNode().boundsInRoot.center
        ui.onNodeWithTag("family").performTouchInput { swipe(center, center + (to - from), 400) }
        ui.runOnIdle { assertTrue(shelter.atDoor) }
        tap("close")
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun boyIsDressedAndTheThermometerChangesTheDay() {
        val dress = DressRound(Sky.RAIN, listOf(Wear.UMBRELLA, Wear.SUNHAT, Wear.BOOTS))
        val thermo = ThermoRound.change(-4, 10)
        val week = forecast(3, false, Random(4))
        val shown = mutableStateOf<Challenge>(dress)
        ui.setContent {
            key(shown.value) { ChallengeRounds(Game.WEATHER, {}, Difficulty.TEEN) { _, _ -> listOf(shown.value) } }
        }
        ui.onNodeWithTag("wear-SUNHAT").performTouchInput { click() }
        ui.onNodeWithText("אני נרטב!").assertExists()
        val from = ui.onNodeWithTag("wear-UMBRELLA").fetchSemanticsNode().boundsInRoot.center
        val to = ui.onNodeWithTag("doorstep").fetchSemanticsNode().boundsInRoot.center
        ui.onNodeWithTag("wear-UMBRELLA").performTouchInput { swipe(center, center + (to - from), 400) }
        ui.runOnIdle { assertEquals(listOf(Wear.UMBRELLA), dress.worn) }
        ui.onNodeWithTag("wear-BOOTS").performTouchInput { click() }
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = thermo }
        ui.onNodeWithTag("thermometer").performTouchInput { click(Offset(width / 2f, height * 0.06f)) }
        ui.runOnIdle { assertEquals(40, thermo.value) }
        repeat(34) { ui.onNodeWithTag("colder").performTouchInput { click() } }
        ui.runOnIdle { assertEquals(6, thermo.value) }
        ui.onNodeWithTag("replay-rounds").assertExists()
        ui.runOnIdle { shown.value = week }
        for ((day, plan) in week.plans.withIndex()) {
            ui.onNodeWithTag("plan-$plan").performTouchInput { click() }
            ui.onNodeWithTag("day-$day").performTouchInput { click() }
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun yardIsCleanedAndAJarIsTakenApart() {
        val round = RecyclingRound(listOf(Bin.ORANGE, Bin.PURPLE, Bin.GREEN, Bin.HELPER), things.filter { it.id in setOf("peel", "jar") })
        ui.setContent {
            ChallengeRounds(Game.RECYCLING, {}, Difficulty.BIG) { _, _ -> listOf(round) }
        }
        fun drag(id: String, bin: Bin) {
            val from = ui.onNodeWithTag("thing-$id").fetchSemanticsNode().boundsInRoot.center
            val to = ui.onNodeWithTag("bin-$bin").fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag("thing-$id").performTouchInput { swipe(center, center + (to - from), 400) }
        }
        drag("jar", Bin.PURPLE)
        ui.onNodeWithText("קודם מפרקים").assertExists()
        drag("jar", Bin.HELPER)
        drag("jar_open", Bin.PURPLE)
        ui.onNodeWithTag("thing-jar_open").assertDoesNotExist()
        ui.onNodeWithTag("thing-jar_lid").performTouchInput { click() }
        ui.onNodeWithTag("bin-GREEN").performTouchInput { click() }
        ui.onNodeWithTag("rule").assertExists()
        drag("jar_lid", Bin.ORANGE)
        drag("peel", Bin.GREEN)
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun handPaintsTimeOnTheDial() {
        val round = DialRound(JourneyRound(Missing.END, Story.RIDE, 10 * 60, listOf(60), 30, false))
        ui.setContent {
            ChallengeRounds(Game.ANALOG_DURATION, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
        }
        fun turn(vararg angles: Int) = ui.onNodeWithTag("dial").performTouchInput {
            val stops = angles.map { center + Offset(kotlin.math.sin(it * Math.PI / 180).toFloat(), -kotlin.math.cos(it * Math.PI / 180).toFloat()) * (width * 0.35f) }
            down(stops.first())
            stops.drop(1).forEach { moveTo(it) }
            up()
        }
        // Half a turn is not a miss, so the turn can go on from there.
        turn(0, 90, 180)
        ui.runOnIdle { assertEquals(10 * 60 + 30, round.trip.at) }
        ui.onNodeWithText("נסו שוב").assertDoesNotExist()
        turn(180, 270, 360, 450, 540)
        ui.onNodeWithText("נסו שוב").assertExists()
        turn(180, 90, 0)
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun handTurnsFromOneClockToTheOther() {
        val round = DialRound(JourneyRound(Missing.LENGTH, Story.TRAIN, 15 * 60 + 15, listOf(45), 15, false))
        ui.setContent {
            ChallengeRounds(Game.ANALOG_DURATION, {}, Difficulty.BIG) { _, _ -> listOf(round) }
        }
        fun turn(vararg angles: Int) = ui.onNodeWithTag("dial").performTouchInput {
            val stops = angles.map { center + Offset(kotlin.math.sin(it * Math.PI / 180).toFloat(), -kotlin.math.cos(it * Math.PI / 180).toFloat()) * (width * 0.35f) }
            down(stops.first())
            stops.drop(1).forEach { moveTo(it) }
            up()
        }
        turn(90, 180, 270)
        ui.onNodeWithText("חצי שעה").assertExists()
        ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
        turn(270, 360)
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun clockRingsAtTheRightTime() {
        val round = SetClockRound(DayTime(7 * 60 + 30, false), DayTime(9 * 60, false), 30, 0, sign = false)
        ui.setContent {
            ChallengeRounds(Game.DIGITAL_CLOCK, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("question-replay").assertHasClickAction().performTouchInput { click() }
        ui.onNodeWithTag("time-card").assertHasClickAction().performTouchInput { click() }
        ui.runOnIdle { assertEquals("9:00", round.time.text) }
        ui.onNodeWithTag("minute-up").performTouchInput { click() }
        ui.onNodeWithTag("hour-down").performTouchInput { click() }
        ui.runOnIdle { assertEquals("8:30", round.time.text) }
        // One stretch down turns the hours back by one.
        ui.onNodeWithTag("digit-1").performTouchInput { swipe(center, center + Offset(0f, 56.dp.toPx())) }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun darkDigitIsLitSegmentBySegment() {
        val round = FixClockRound(DayTime(16 * 60 + 30, false), setOf(1), 0)
        ui.setContent {
            ChallengeRounds(Game.DIGITAL_CLOCK, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
        }
        // A segment that was lit by mistake is turned off again.
        for (segment in "aabcfg") ui.onNodeWithTag("segment-1-$segment").performTouchInput { click() }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun weekIsHungInOrder() {
        val round = BuildWeekRound(Day.entries.reversed())
        ui.setContent {
            ChallengeRounds(Game.WEEKDAYS, {}, Difficulty.BABY) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("day-MONDAY").performTouchInput { click() }
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.runOnIdle { assertEquals(0, round.hung) }
        ui.onNodeWithTag("day-SUNDAY").performTouchInput { swipe(center, center - Offset(0f, 160.dp.toPx())) }
        ui.onNodeWithTag("hung-SUNDAY").assertExists()
        for (day in Day.entries.drop(1)) ui.onNodeWithTag("day-${day.name}").performTouchInput { click() }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun rideGoesFromOneWeekToTheNext() {
        val round = RideRound(Day.FRIDAY, 3, 0, masked = true)
        ui.setContent {
            ChallengeRounds(Game.WEEKDAYS, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("cabin-TUESDAY").performTouchInput { click() }
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("cabin-MONDAY").performTouchInput { click() }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun faceIsShapedByTapsAndDrags() {
        val round = FaceRound(Emotion.SAD, 0, Emotion.ANGRY.face.copy(mouth = Emotion.SURPRISED.face.mouth), emptyList())
        ui.setContent {
            ChallengeRounds(Game.EMOTIONS, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("part-BROWS").performTouchInput { click() }
        ui.runOnIdle { assertEquals(Emotion.SAD.face.brows, round.face.brows) }
        // Pulled down, the mouth goes back from an O to a frown.
        ui.onNodeWithTag("part-MOUTH").performTouchInput { swipe(center, center + Offset(0f, 80.dp.toPx())) }
        ui.runOnIdle { assertEquals(Emotion.SAD.face, round.face) }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun friendGetsTheThingThatHelps() {
        val round = HelpRound(Trouble.DARK, 1, listOf("spoon", "flashlight", "hammer"))
        ui.setContent {
            ChallengeRounds(Game.EMOTIONS, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("help-spoon").performTouchInput { click() }
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("help-flashlight").performTouchInput { swipe(center, center - Offset(0f, 200.dp.toPx())) }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun theLockedBalanceIsLetGo() {
        val round = BalanceRound(listOf(5000), listOf(1000, 1000, 500, 200, 100))
        ui.setContent {
            ChallengeRounds(Game.SHEKELS, {}, Difficulty.BIG) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("pan-1").performTouchInput { click() }
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("pan-0").performTouchInput { click() }
        ui.onNodeWithText("₪50").assertExists()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun sizesGoBackToTheirThings() {
        val round = SizeRound(listOf(Sized.ANT, Sized.PENCIL, Sized.DOOR, Sized.BUS), listOf(Sized.BUS, Sized.ANT, Sized.DOOR, Sized.PENCIL))
        ui.setContent {
            ChallengeRounds(Game.LENGTH_MEASURE, {}, Difficulty.TEEN) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("tag-ANT").performTouchInput { click() }
        ui.onNodeWithTag("size-BUS").performTouchInput { click() }
        ui.onNodeWithText("נסו שוב").assertExists()
        for (thing in round.things) {
            ui.onNodeWithTag("tag-$thing").performTouchInput { click() }
            ui.onNodeWithTag("size-$thing").performTouchInput { click() }
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun iceCreamCupAndSpoonsGoToTheirPlaces() {
        val ice = IceCreamRound(listOf(30, 5))
        val kiddush = PlaceRound(Random(1))
        val spoons = SpoonRound(Powder.SUGAR, 2)
        ui.setContent {
            ChallengeRounds(Game.WEATHER, {}, Difficulty.LITTLE) { _, _ -> listOf(ice, kiddush, spoons) }
        }
        fun drag(from: String, to: String) {
            val target = ui.onNodeWithTag(to).fetchSemanticsNode().boundsInRoot.center
            val start = ui.onNodeWithTag(from).fetchSemanticsNode().boundsInRoot.center
            ui.onNodeWithTag(from).performTouchInput { swipe(center, center + target - start, 400) }
        }
        drag("icecream", "yard-0")
        ui.onNodeWithText("נסו שוב").assertExists()
        drag("icecream", "yard-1")
        ui.onNodeWithTag("next-round").performClick()
        drag("cup", "table-FRUIT")
        ui.onNodeWithText("נסו שוב").assertExists()
        drag("cup", "table-CAKE")
        drag("cup", "table-BREAD")
        ui.onNodeWithTag("next-round").performClick()
        ui.onNodeWithTag("spoon").performClick()
        ui.onNodeWithTag("spoon").performClick()
        ui.onNodeWithTag("spoon").performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
        // The bowl mixes by itself once the player stops at the right number.
        ui.onNodeWithTag("spoon-back").performClick()
        ui.mainClock.advanceTimeBy(1000)
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun jugAndCupPourWhenTheyAreTilted() {
        val round = CupRound(kitchenRounds(Difficulty.LITTLE, Random(1)).first().question, Liquid.WATER, 4, 2)
        ui.setContent {
            ChallengeRounds(Game.KITCHEN_MEASURE, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
        }
        ui.mainClock.autoAdvance = false
        val cup = ui.onNodeWithTag("cup")
        // The jug stands at the right end of the rim of the cup.
        fun tilt(from: Offset, by: Float, until: (Float) -> Boolean) {
            cup.performTouchInput {
                down(from)
                moveBy(Offset(by, 0f))
            }
            var frames = 0
            while (!until(round.level) && frames++ < 400) ui.mainClock.advanceTimeByFrame()
            cup.performTouchInput { up() }
            ui.mainClock.advanceTimeBy(300)
        }
        val size = cup.fetchSemanticsNode().size
        val tall = minOf(size.height * 0.68f, size.width * 0.74f)
        val side = minOf(size.height * 0.3f, size.width * 0.4f)
        val lip = Offset(size.width / 2 + tall * 0.78f * 0.22f, size.height * 0.94f - tall - side * 0.12f)
        tilt(lip + Offset(side * 0.4f, side * 0.4f), -side) { it > 0.68f }
        ui.runOnIdle { assertEquals(0.75f, round.level) }
        ui.onNodeWithText("נסו שוב").assertExists()
        // A cup that leans pours out down to its rim.
        tilt(Offset(size.width / 2f, size.height * 0.94f - tall / 2), tall * 0.6f * 55 / 78) { it < 0.52f }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun scaleStopsAtTheRightWeight() {
        val round = ScaleRound(Powder.FLOUR, 150, bowl = 200, recipe = listOf(grams(150)))
        ui.setContent {
            ChallengeRounds(Game.KITCHEN_MEASURE, {}, Difficulty.TEEN) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("tare").performClick()
        ui.runOnIdle { assertEquals(0, round.shown) }
        ui.onNodeWithTag("scoop-100").performClick()
        ui.onNodeWithTag("scoop-50").performClick()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun ribbonIsCutToTheLengthOfAThing() {
        val round = LengthRound(LengthTask.MATCH, listOf(Measured(Tool.KEY, 65)), 65, 5, shift = 20)
        ui.setContent {
            ChallengeRounds(Game.LENGTH_MEASURE, {}, Difficulty.BIG) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("bench").performTouchInput { swipe(center, center.copy(x = center.x + width * 0.13f), 400) }
        ui.runOnIdle { assertTrue("${round.rulerAt}", round.rulerAt in 10..24) }
        ui.onNodeWithTag("ribbon").performTouchInput { swipe(centerLeft, center, 400) }
        ui.runOnIdle { assertEquals(70, round.cut) }
        // A wrong ribbon is laid beside the thing, and a right one is cut without a button.
        ui.mainClock.advanceTimeBy(1000)
        ui.runOnIdle { assertEquals(70, round.wrong) }
        ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
        ui.onNodeWithTag("cut-less").performClick()
        ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
        ui.mainClock.advanceTimeBy(1000)
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun onlyTheLongPlankCrossesTheStream() {
        val round = BridgeRound(listOf(0.5f, 1.16f), 0)
        ui.setContent {
            ChallengeRounds(Game.LENGTH_MEASURE, {}, Difficulty.BABY) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("plank-0").performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        ui.onNodeWithTag("plank-1").performTouchInput { swipe(center, center.copy(y = -height * 2f), 400) }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun moneyMovesBetweenTheTillAndTheTray() {
        val round = MoneyRound(MoneyTask.PAY, listOf(Goods("apple", 700)), 0, listOf(100, 200, 500))
        ui.setContent {
            ChallengeRounds(Game.SHEKELS, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("cash-500").performClick()
        ui.onNodeWithTag("cash-100").performTouchInput { swipe(center, center.copy(y = -height.toFloat()), 300) }
        ui.runOnIdle { assertEquals(listOf(500, 100), round.tray) }
        ui.onNodeWithTag("placed-1").performClick()
        ui.runOnIdle { assertEquals(listOf(500), round.tray) }
        // The right sum ends the round by itself.
        ui.onNodeWithTag("cash-200").performClick()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun guestsAreDraggedOrTappedToTheirTables() {
        val round = feedingRounds(Difficulty.LITTLE, Random(4)).first()
        ui.setContent {
            ChallengeRounds(Game.ANIMAL_DIET, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
        }
        fun table(diet: Diet) = ui.onNodeWithTag("table-${diet.name}")
        val first = round.tray.first()
        ui.onNodeWithTag("guest-${first.id}").performClick()
        table(Diet.entries.first { it != first.diet }).performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        val guest = ui.onNodeWithTag("guest-${first.id}")
        val from = guest.fetchSemanticsNode().boundsInRoot
        val to = table(first.diet).fetchSemanticsNode().boundsInRoot.center
        guest.performTouchInput { swipe(center, to - from.topLeft, 400) }
        ui.runOnIdle { assertEquals(listOf(first), round.seated) }
        // A miss after a right answer is announced too.
        ui.mainClock.advanceTimeBy(4000)
        ui.onNodeWithText("נסו שוב").assertDoesNotExist()
        val second = round.tray[1]
        ui.onNodeWithTag("guest-${second.id}").performClick()
        table(Diet.entries.first { it != second.diet }).performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        for (other in round.tray.drop(1)) {
            ui.onNodeWithTag("guest-${other.id}").performClick()
            table(other.diet).performClick()
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun trainTakesDraggedAndTappedPictures() {
        val round = trainRounds(Difficulty.LITTLE, Random(4)).first() as TrainRound
        ui.setContent {
            ChallengeRounds(Game.PHONEMES, {}, Difficulty.LITTLE) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("cargo-${round.order[1].id}").performClick()
        ui.onNodeWithTag("wagon-0").performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        val cargo = ui.onNodeWithTag("cargo-${round.order[0].id}")
        val from = cargo.fetchSemanticsNode().boundsInRoot
        val to = ui.onNodeWithTag("wagon-0").fetchSemanticsNode().boundsInRoot.center
        cargo.performTouchInput { swipe(center, to - from.topLeft, 400) }
        ui.runOnIdle { assertEquals(mapOf(0 to round.order[0]), round.loaded) }
        ui.onNodeWithTag("loaded-${round.order[0].id}").assertHasClickAction()
        for (wagon in 1..3) {
            ui.onNodeWithTag("cargo-${round.order[wagon].id}").performClick()
            ui.onNodeWithTag("wagon-$wagon").performClick()
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun cipherWheelTurnsAnimalsIntoHebrew() {
        val round = cipherRounds(Difficulty.BIG, Random(7)).last() as WheelRound
        ui.setContent {
            ChallengeRounds(Game.CIPHER, {}, Difficulty.BIG) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("question-replay").assertTextEquals("מה כתוב במכתב הסודי?")
        ui.onNodeWithTag("cipher-seal").performClick()
        ui.onNodeWithText("נסו שוב").assertExists()
        for (key in round.keys) {
            ui.onNodeWithTag("replay-rounds").assertDoesNotExist()
            repeat((key - round.turn).mod(22)) { ui.onNodeWithTag("cipher-turn-right").performClick() }
            ui.onNodeWithTag("cipher-seal").performClick()
        }
        ui.onNodeWithTag("cipher-source").assertTextEquals(round.saying.source)
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun cipherCodeBreaksWithTheLetterKeys() {
        val round = cipherRounds(Difficulty.TEEN, Random(7)).first() as CodeRound
        ui.setContent {
            ChallengeRounds(Game.CIPHER, {}, Difficulty.TEEN) { _, _ -> listOf(round) }
        }
        val letters = round.saying.letters.distinct() - round.given
        // A full but wrong message has to say so, although its last letter also counts as progress.
        for ((index, letter) in letters.withIndex()) {
            ui.onNodeWithTag("cipher-slot-${round.saying.letters.indexOf(letter)}").performClick()
            ui.onNodeWithTag("cipher-key-${CIPHER_ALPHABET[letters[(index + 1) % letters.size]]}").performClick()
        }
        ui.onNodeWithText("נסו שוב").assertExists()
        for (letter in letters) {
            ui.onNodeWithTag("cipher-slot-${round.saying.letters.indexOf(letter)}").performClick()
            ui.onNodeWithTag("cipher-key-${CIPHER_ALPHABET[letter]}").performClick()
        }
        ui.onNodeWithTag("cipher-source").assertTextEquals(round.saying.source)
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun mazeAndGyroMazeRenderAndSolveViaDirectionalControls() {
        val maze = mazeRounds(Difficulty.BABY, Random(11)).first()
        ui.setContent {
            ChallengeRounds(Game.MAZE, {}, Difficulty.BABY) { _, _ -> listOf(maze) }
        }
        ui.onNodeWithTag("maze-board").assertIsDisplayed()
        ui.onNodeWithTag("hint").performClick()
        val path = maze.grid.shortestPath(maze.grid.start)
        for (i in 0 until path.lastIndex) {
            val cur = path[i]; val next = path[i + 1]
            val tag = when {
                next.col > cur.col -> "maze-right"
                next.col < cur.col -> "maze-left"
                next.row > cur.row -> "maze-down"
                else -> "maze-up"
            }
            ui.onNodeWithTag(tag).performClick()
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun gyroMazeSolvesViaNudgePadAndCursiveMatchRendersBoard() {
        val gyro = gyroMazeRounds(Difficulty.LITTLE, Random(12)).first()
        ui.setContent {
            ChallengeRounds(Game.GYRO_MAZE, {}, Difficulty.LITTLE) { _, _ -> listOf(gyro) }
        }
        ui.onNodeWithTag("gyro-maze-board").assertIsDisplayed()
        val path = gyro.grid.shortestPath(gyro.grid.start)
        for (i in 0 until path.lastIndex) {
            val cur = path[i]; val next = path[i + 1]
            val tag = when {
                next.col > cur.col -> "gyro-right"
                next.col < cur.col -> "gyro-left"
                next.row > cur.row -> "gyro-down"
                else -> "gyro-up"
            }
            ui.onNodeWithTag(tag).performClick()
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun cursiveMatchOpensPrintAndCursiveColumns() {
        ui.setContent { CursiveMatchScreen({}) }
        ui.onNodeWithTag("question-replay").assertTextEquals("חברו כל אות בדפוס לכתב יד")
        val onBoard = cursivePool.filter {
            ui.onAllNodesWithTag("print-${it.letter}").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(3, onBoard.size)
        for (item in onBoard) {
            ui.onNodeWithTag("print-${item.letter}").performClick()
            ui.onNodeWithTag("cursive-${item.letter}").performClick()
        }
        ui.onNodeWithText("כל הכבוד! חיברתם את כל האותיות בלוח").assertExists()
    }

    @Test fun handwritingFontDrawsEveryLetterInsideItsCard() {
        val font = InstrumentationRegistry.getInstrumentation().targetContext.resources.getFont(R.font.gveretlevin)
        val paint = Paint().apply { typeface = font }
        val shapes = cursiveLetters.map { item ->
            assertTrue("${item.letter}", paint.hasGlyph(item.letter.toString()))
            val ink = cursiveOutline(item.letter, font).getBounds()
            assertTrue("${item.letter} $ink", ink.width in 1f..CursiveFrame.WIDTH)
            assertTrue("${item.letter} $ink", ink.top >= CursiveFrame.TOP && ink.bottom <= CursiveFrame.BOTTOM)
            ink
        }
        assertEquals(cursiveLetters.size, shapes.toSet().size)
    }

    @Test fun theComputerAnswersInChessAndAMoveIsTakenBack() {
        val round = BoardRound(Aim.GAME, Chess.of(CHESS_START, rights = 15))
        ui.setContent { ChallengeRounds(Game.CHESS, {}, Difficulty.BIG) { _, _ -> listOf(round) } }
        ui.onNodeWithTag("board").performTouchInput { click(Offset(width * 4.5f / 8, height * 6.5f / 8)) }
        ui.onNodeWithTag("board").performTouchInput { click(Offset(width * 4.5f / 8, height * 4.5f / 8)) }
        ui.waitUntil(8000) { round.made == 2 }
        ui.onNodeWithTag("board").performTouchInput { swipe(Offset(width * 3.5f / 8, height * 6.5f / 8), Offset(width * 3.5f / 8, height * 5.5f / 8), 400) }
        ui.waitForIdle()
        ui.waitUntil(8000) { round.made == 4 }
        ui.onNodeWithTag("undo").performClick()
        ui.runOnIdle { assertEquals(2, round.made) }
    }

    @Test fun aMateEndsAChessPuzzle() {
        val round = BoardRound(Aim.MATE_IN_ONE, Chess.of("8/5K1k/3Q2p1/8/8/8/8/8"))
        ui.setContent { ChallengeRounds(Game.CHESS, {}, Difficulty.BIG) { _, _ -> listOf(round) } }
        val move = round.advice()!!
        for (square in listOf(move.from, move.to)) ui.onNodeWithTag("board").performTouchInput { click(Offset(width * (square % 8 + 0.5f) / 8, height * (square / 8 + 0.5f) / 8)) }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun sudokuIsFilledWithTheKeys() {
        val round = sudokuRounds(Difficulty.LITTLE, Random(22)).first()
        ui.setContent { ChallengeRounds(Game.SUDOKU, {}, Difficulty.LITTLE) { _, _ -> listOf(round) } }
        for (cell in round.clues.indices.filter { round.clues[it] == 0 }) {
            ui.onNodeWithTag("cell-$cell").performClick()
            ui.onNodeWithTag("key-${round.full[cell]}").performClick()
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun checkersAndPegSolitaireRenderAndSolveOnScreen() {
        val peg = pegSolitaireRounds(Difficulty.LITTLE, Random(23)).first()
        ui.setContent {
            ChallengeRounds(Game.PEG_SOLITAIRE, {}, Difficulty.LITTLE) { _, _ -> listOf(peg) }
        }
        ui.onNodeWithTag("peg-board").assertIsDisplayed()
        for (jump in peg.solution) {
            ui.onNodeWithTag("peg-${jump.from.col}-${jump.from.row}").performClick()
            ui.onNodeWithTag("peg-${jump.to.col}-${jump.to.row}").performClick()
        }
        ui.onNodeWithTag("replay-rounds").assertExists()
    }

    @Test fun hebrewCalendarFlipsPagesWithFlipBookAndMarksTargetDate() {
        val round = hebrewCalendarRounds(Difficulty.BIG, Random(24))
            .first { it.task.targets.single().monthIndex != it.task.startPage }
        val target = round.task.targets.single()
        ui.setContent {
            ChallengeRounds(Game.HEBREW_CALENDAR, {}, Difficulty.BIG) { _, _ -> listOf(round) }
        }
        ui.onNodeWithTag("flip-book").assertIsDisplayed()
        val steps = target.monthIndex - round.task.startPage
        val btn = if (steps > 0) "flip-next" else "flip-prev"
        repeat(kotlin.math.abs(steps)) {
            val before = round.currentPage()
            ui.onNodeWithTag(btn).performClick()
            ui.waitUntil(5_000) { before != round.currentPage() }
        }
        ui.onNodeWithTag("cal-day-${target.monthIndex}-${target.day}").performClick()
        ui.onNodeWithTag("replay-rounds").assertExists()
    }
}
