package com.doradsoft.ulpan.homes

import androidx.compose.ui.geometry.Rect
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.melachot.SortRound
import com.doradsoft.ulpan.melachot.Sorting
import com.doradsoft.ulpan.melachot.Thing
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

/**
 * A home with an opening. Its guest shows behind the picture, with its middle at ([x], [y]) and as large as [size]; [dark] is the room
 * behind the opening. All are parts of the picture. Keep everything here in sync with SwiftUI.
 */
internal enum class Dwelling(val reading: Reading, val picture: String, val x: Float, val y: Float, val size: Float, val dark: Rect?) {
    NEST(Reading("קן", "kˈen"), "home_nest", 0.5f, 0.47f, 0.42f, null),
    HIVE(Reading("כ|וו|רת", "ka|vˈe|ʁet"), "home_hive", 0.5f, 0.725f, 0.3f, Rect(0.37f, 0.6f, 0.63f, 0.85f)),
    KENNEL(Reading("מלו|נה", "melu|nˈa"), "home_kennel", 0.5f, 0.74f, 0.42f, Rect(0.32f, 0.48f, 0.68f, 0.91f)),
    SHELL(Reading("שר|יון", "ʃiʁ|jˈon"), "home_shell_turtle", 0.5f, 0.5f, 1f, null),
    SEA(Reading("ים", "jˈam"), "home_sea", 0.5f, 0.62f, 0.42f, null),
    WEB(Reading("קו|רים", "ku|ʁˈim"), "home_web", 0.5f, 0.5f, 0.36f, null),
    BARN(Reading("ר|פת", "ʁˈe|fet"), "home_barn", 0.5f, 0.72f, 0.48f, Rect(0.28f, 0.5f, 0.72f, 0.92f)),
    COOP(Reading("לול", "lˈul"), "home_coop", 0.5f, 0.65f, 0.42f, Rect(0.29f, 0.49f, 0.71f, 0.78f)),
    PEN(Reading("דיר", "dˈiʁ"), "home_pen", 0.5f, 0.62f, 0.56f, null),
    STABLE(Reading("אור|ווה", "ʔuʁ|vˈa"), "home_stable", 0.5f, 0.56f, 0.5f, Rect(0.26f, 0.385f, 0.74f, 0.705f)),
    DOVECOTE(Reading("שו|בך", "ʃo|vˈaχ"), "home_dovecote", 0.5f, 0.56f, 0.32f, Rect(0.375f, 0.38f, 0.625f, 0.68f)),
    BURROW(Reading("מחי|לה", "meχi|lˈa"), "home_burrow", 0.5f, 0.77f, 0.36f, Rect(0.28f, 0.61f, 0.72f, 0.93f)),
    DEN(Reading("מאו|רה", "meʔu|ʁˈa"), "home_den", 0.5f, 0.76f, 0.46f, Rect(0.27f, 0.515f, 0.73f, 0.95f)),
    SNAIL(Reading("קונ|כי|יה", "kon|χi|jˈa"), "home_shell_snail", 0.5f, 0.5f, 1f, null),
    ANTHILL(Reading("קן נ|מ|לים", "kˈen ne|ma|lˈim"), "home_anthill", 0.5f, 0.735f, 0.27f, Rect(0.365f, 0.62f, 0.635f, 0.84f)),
    DAM(Reading("ס|כר", "sˈe|χeʁ"), "home_dam", 0.5f, 0.67f, 0.26f, Rect(0.37f, 0.54f, 0.63f, 0.8f)),
    MOUND(Reading("תל טר|מי|טים", "tˈel teʁ|mi|tˈim"), "home_termites", 0.5f, 0.8f, 0.27f, Rect(0.38f, 0.655f, 0.62f, 0.975f)),
    CAVE(Reading("מע|רה", "meʔa|ʁˈa"), "home_cave", 0.5f, 0.68f, 0.42f, Rect(0.14f, 0.4f, 0.88f, 1f)),
    CLIFF(Reading("קן על צוק", "kˈen ʔˈal tsˈuk"), "home_cliff", 0.73f, 0.46f, 0.38f, null),
    HERMIT(Reading("קונ|כי|יה רי|קה", "kon|χi|jˈa ʁe|kˈa"), "home_shell_empty", 0.3f, 0.62f, 0.42f, null),
}

internal enum class Animal(val reading: Reading, val picture: String, val home: Dwelling) {
    BIRD(Reading("צי|פור", "tsi|pˈoʁ"), "bird", Dwelling.NEST),
    BEE(Reading("דבו|רה", "dvo|ʁˈa"), "bee", Dwelling.HIVE),
    DOG(Reading("כ|לב", "kˈe|lev"), "face_dog", Dwelling.KENNEL),
    TURTLE(Reading("צב", "tsˈav"), "turtle", Dwelling.SHELL),
    FISH(Reading("דג", "dˈaɡ"), "fish", Dwelling.SEA),
    SPIDER(Reading("ע|כ|ביש", "ʔa|ka|vˈiʃ"), "spider", Dwelling.WEB),
    COW(Reading("פ|רה", "pa|ʁˈa"), "face_cow", Dwelling.BARN),
    HEN(Reading("תר|נ|גו|לת", "taʁ|ne|ɡˈo|let"), "hen", Dwelling.COOP),
    SHEEP(Reading("כב|שה", "kiv|sˈa"), "ewe", Dwelling.PEN),
    GOAT(Reading("עז", "ʔˈez"), "goat", Dwelling.PEN),
    HORSE(Reading("סוס", "sˈus"), "face_horse", Dwelling.STABLE),
    PIGEON(Reading("יו|נה", "jo|nˈa"), "pigeon", Dwelling.DOVECOTE),
    RABBIT(Reading("אר|נ|בון", "ʔaʁ|na|vˈon"), "face_rabbit", Dwelling.BURROW),
    MOUSE(Reading("עכ|בר", "ʔaχ|bˈaʁ"), "face_mouse", Dwelling.BURROW),
    LION(Reading("אר|יה", "ʔaʁ|jˈe"), "face_lion", Dwelling.DEN),
    FOX(Reading("שו|על", "ʃu|ʔˈal"), "face_fox", Dwelling.DEN),
    BEAR(Reading("דוב", "dˈov"), "face_bear", Dwelling.DEN),
    SNAIL(Reading("חי|ל|זון", "χi|la|zˈon"), "snail", Dwelling.SNAIL),
    ANT(Reading("נ|מ|לה", "ne|ma|lˈa"), "ant", Dwelling.ANTHILL),
    BEAVER(Reading("בו|נה", "bo|nˈe"), "beaver", Dwelling.DAM),
    TERMITE(Reading("טר|מיט", "teʁ|mˈit"), "termite", Dwelling.MOUND),
    BAT(Reading("עט|לף", "ʔata|lˈef"), "bat", Dwelling.CAVE),
    EAGLE(Reading("ע|יט", "ʔˈa|jit"), "eagle", Dwelling.CLIFF),
    CRAB(Reading("סר|טן נ|זיר", "saʁ|tˈan na|zˈiʁ"), "crab", Dwelling.HERMIT),
    ;

    /** How it looks inside its home: the shells carry only the body that comes out of them. */
    val inside get() = when (this) {
        TURTLE -> "home_turtle_head"
        SNAIL -> "home_snail_body"
        else -> picture
    }
}

/** Animals and where they live in Israel. */
internal val lands = listOf(
    Thing(Reading("מד|בר", "mid|bˈaʁ"), "home_desert") to listOf(Thing(Reading("ג|מל", "ɡa|mˈal"), "camel"), Thing(Reading("ל|ט|אה", "le|ta|ʔˈa"), "lizard")),
    Thing(Reading("חו|רש", "χˈo|ʁeʃ"), "home_woods") to listOf(Thing(Reading("יח|מור", "jaχ|mˈuʁ"), "deer_wood"), Thing(Reading("קי|פוד", "ki|pˈod"), "hedgehog")),
    Thing(Reading("נ|חל", "nˈa|χal"), "home_wetland") to listOf(Thing(Reading("צפר|ד|ע", "tsfaʁ|dˈe|a"), "frog"), Thing(Reading("לוט|רה", "lut|ʁˈa"), "otter")),
    Thing(Reading("שו|נית", "ʃu|nˈit"), "home_reef") to listOf(Thing(Reading("דג שו|ש|נון", "dˈaɡ ʃo|ʃa|nˈon"), "reef_fish"), Thing(Reading("תמ|נון", "tma|nˈun"), "octopus")),
)

private val young = listOf(Animal.BIRD, Animal.BEE, Animal.DOG, Animal.TURTLE, Animal.FISH, Animal.SPIDER, Animal.COW)
private val farm = listOf(Animal.COW, Animal.SHEEP, Animal.GOAT, Animal.HORSE, Animal.HEN, Animal.PIGEON)
private val builders = listOf(Animal.BEAVER, Animal.TERMITE, Animal.BAT, Animal.EAGLE, Animal.CRAB)

internal fun homeRounds(level: Difficulty, random: Random): List<Challenge> {
    /** One animal of every home, so that no home is empty. */
    fun some(from: List<Animal>, count: Int) = from.shuffled(random).distinctBy { it.home }.take(count)
    fun round(guests: List<Animal>) = HomeRound(guests.map { it.home }.distinct().shuffled(random), guests.shuffled(random))
    return when (level) {
        Difficulty.BABY -> {
            val guests = young.shuffled(random)
            listOf(round(guests.take(3)), round(guests.subList(3, 6)), round(listOf(guests[6], guests[0], guests[3], guests[1])))
        }
        Difficulty.LITTLE -> {
            val wild = listOf(Animal.RABBIT, Animal.MOUSE, Animal.LION, Animal.FOX, Animal.BEAR, Animal.SNAIL, Animal.ANT, Animal.TURTLE, Animal.BEE)
            listOf(round(some(farm, 4)), round(some(wild, 4)), round(some(farm, 2) + some(wild, 3)))
        }
        else -> listOf(
            round(farm), round(builders),
            SortRound(Sorting(Reading("מי גר כאן?", "mˈi ɡˈaʁ kˈan"), "בעלי חיים ובתי הגידול שלהם בארץ ישראל", everyoneHome, notMine), lands.map { it.first }, lands.flatMapIndexed { i, land -> land.second.map { it to i } }.shuffled(random)),
            round(some(farm, 2) + some(builders, 3)),
        )
    }
}
