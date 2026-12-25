package com.doradsoft.ulpan.signs

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.melachot.SortRound
import com.doradsoft.ulpan.melachot.Sorting
import com.doradsoft.ulpan.melachot.Thing
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

/** Something to look for with the glass. Keep everything here in sync with SwiftUI. */
internal enum class Sign(val reading: Reading, val yes: Reading, val no: Reading) {
    HOOF(Reading("פר|סה שסו|עה", "paʁ|sˈa ʃsu|ʔˈa"), Reading("פר|סה שסו|עה", "paʁ|sˈa ʃsu|ʔˈa"), Reading("אין פר|סה שסו|עה", "ʔˈejn paʁ|sˈa ʃsu|ʔˈa")),
    CUD(Reading("מ|ע|לה ג|רה", "ma|ʔa|lˈe ɡe|ʁˈa"), Reading("מ|ע|לה ג|רה", "ma|ʔa|lˈe ɡe|ʁˈa"), Reading("לא מ|ע|לה ג|רה", "lˈo ma|ʔa|lˈe ɡe|ʁˈa")),
    FIN(Reading("סנ|פיר", "sna|pˈiʁ"), Reading("יש סנ|פיר", "jˈeʃ sna|pˈiʁ"), Reading("אין סנ|פיר", "ʔˈejn sna|pˈiʁ")),
    SCALE(Reading("קש|ק|שת", "kas|kˈe|set"), Reading("יש קש|ק|שת", "jˈeʃ kas|kˈe|set"), Reading("אין קש|ק|שת", "ʔˈejn kas|kˈe|set")),
    PREY(Reading("לא דו|רס", "lˈo do|ʁˈes"), Reading("לא דו|רס", "lˈo do|ʁˈes"), Reading("עוף דו|רס", "ʔˈof do|ʁˈes")),
    TOE(Reading("אצ|בע י|ת|רה", "ʔˈets|ba je|te|ʁˈa"), Reading("יש אצ|בע י|ת|רה", "jˈeʃ ʔˈets|ba je|te|ʁˈa"), Reading("אין אצ|בע י|ת|רה", "ʔˈejn ʔˈets|ba je|te|ʁˈa")),
    CROP(Reading("ז|פק", "zˈe|fek"), Reading("יש ז|פק", "jˈeʃ zˈe|fek"), Reading("אין ז|פק", "ʔˈejn zˈe|fek")),
    GIZZARD(Reading("קור|ק|בן נק|לף", "kuʁ|ka|vˈan nik|lˈaf"), Reading("קור|ק|בן נק|לף", "kuʁ|ka|vˈan nik|lˈaf"), Reading("קור|ק|בן לא נק|לף", "kuʁ|ka|vˈan lˈo nik|lˈaf")),
    TRADITION(Reading("מ|סו|רת", "ma|sˈo|ʁet"), Reading("יש מ|סו|רת", "jˈeʃ ma|sˈo|ʁet"), Reading("אין מ|סו|רת", "ʔˈejn ma|sˈo|ʁet"));

    fun said(present: Boolean) = if (present) yes else no
}

/** Where a sign is on the picture, in parts of it from its top left, and what the glass shows there. */
internal data class Mark(val sign: Sign, val x: Float, val y: Float, val present: Boolean, val closeup: String)

internal enum class Home { LAND, SEA, SHOP, YARD }

private fun split(x: Float, y: Float) = Mark(Sign.HOOF, x, y, true, "sign_hoof_split")
private fun foot(x: Float, y: Float, closeup: String) = Mark(Sign.HOOF, x, y, false, closeup)
private fun cud(x: Float, y: Float, present: Boolean) = Mark(Sign.CUD, x, y, present, if (present) "sign_cud_yes" else "sign_cud_no")
private fun scaly() = listOf(Mark(Sign.FIN, 0.57f, 0.15f, true, "sign_fin_yes"), Mark(Sign.SCALE, 0.63f, 0.55f, true, "sign_scale_yes"))

/** The four signs of a kosher bird, and the scroll for whether it is known as one. */
private fun bird(beak: Pair<Float, Float>, crop: Pair<Float, Float>, gizzard: Pair<Float, Float>, toe: Pair<Float, Float>, known: Boolean) = listOf(
    Mark(Sign.PREY, beak.first, beak.second, true, "sign_prey_no"), Mark(Sign.TOE, toe.first, toe.second, true, "sign_toe_yes"),
    Mark(Sign.CROP, crop.first, crop.second, true, "sign_crop_yes"), Mark(Sign.GIZZARD, gizzard.first, gizzard.second, true, "sign_gizzard_yes"), scroll(known),
)
private fun scroll(known: Boolean) = Mark(Sign.TRADITION, 1.18f, 0.82f, known, if (known) "sign_tradition_yes" else "sign_tradition_no")

internal enum class Creature(val reading: Reading, val picture: String, val home: Home, val marks: List<Mark>) {
    COW(Reading("פ|רה", "pa|ʁˈa"), "cow", Home.LAND, listOf(split(0.43f, 0.94f), cud(0.05f, 0.34f, true))),
    SHEEP(Reading("כב|שה", "kiv|sˈa"), "sheep", Home.LAND, listOf(split(0.43f, 0.95f), cud(0.23f, 0.5f, true))),
    GOAT(Reading("עז", "ʔˈez"), "goat", Home.LAND, listOf(split(0.62f, 0.95f), cud(0.1f, 0.44f, true))),
    DEER(Reading("צבי", "tsvˈi"), "deer", Home.LAND, listOf(split(0.4f, 0.97f), cud(0.12f, 0.37f, true))),
    HORSE(Reading("סוס", "sˈus"), "horse", Home.LAND, listOf(foot(0.48f, 0.9f, "sign_hoof_whole"), cud(0.06f, 0.45f, false))),
    DOG(Reading("כ|לב", "kˈe|lev"), "dog", Home.LAND, listOf(foot(0.5f, 0.94f, "sign_paw"), cud(0.4f, 0.48f, false))),
    ELEPHANT(Reading("פיל", "pˈil"), "elephant", Home.LAND, listOf(foot(0.34f, 0.94f, "sign_foot_elephant"), cud(0.24f, 0.5f, false))),
    CAT(Reading("ח|תול", "χa|tˈul"), "cat", Home.LAND, listOf(foot(0.45f, 0.95f, "sign_paw"), cud(0.12f, 0.38f, false))),
    PIG(Reading("ח|זיר", "χa|zˈiʁ"), "pig", Home.LAND, listOf(split(0.42f, 0.94f), cud(0.2f, 0.6f, false))),
    CAMEL(Reading("ג|מל", "ɡa|mˈal"), "camel", Home.LAND, listOf(foot(0.55f, 0.94f, "sign_foot_camel"), cud(0.06f, 0.28f, true))),
    HYRAX(Reading("ש|פן", "ʃa|fˈan"), "hyrax", Home.LAND, listOf(foot(0.45f, 0.92f, "sign_paw"), cud(0.1f, 0.58f, true))),
    RABBIT(Reading("אר|נ|בת", "ʔaʁ|nˈe|vet"), "rabbit", Home.LAND, listOf(foot(0.4f, 0.95f, "sign_paw"), cud(0.17f, 0.53f, true))),
    CARP(Reading("קר|פי|ון", "kaʁ|pi|jˈon"), "carp", Home.SEA, scaly()),
    SALMON(Reading("סל|מון", "sˈal|mon"), "salmon", Home.SEA, scaly()),
    TILAPIA(Reading("אמ|נון", "ʔam|nˈun"), "tilapia", Home.SEA, scaly()),
    SHARK(Reading("כ|ריש", "ka|ʁˈiʃ"), "shark", Home.SEA, listOf(Mark(Sign.FIN, 0.7f, 0.14f, true, "sign_fin_yes"), Mark(Sign.SCALE, 0.45f, 0.24f, false, "sign_scale_skin"))),
    OCTOPUS(Reading("תמ|נון", "tam|nˈun"), "octopus", Home.SEA, listOf(Mark(Sign.FIN, 0.12f, 0.52f, false, "sign_fin_arm"), Mark(Sign.SCALE, 0.52f, 0.42f, false, "sign_scale_soft"))),
    CRAB(Reading("סר|טן", "saʁ|tˈan"), "crab", Home.SEA, listOf(Mark(Sign.FIN, 0.28f, 0.2f, false, "sign_fin_claw"), Mark(Sign.SCALE, 0.5f, 0.68f, false, "sign_scale_shell"))),

    /** The fin was cut off, and only the scales can tell. */
    SLICE(Reading("נ|תח דג", "nˈe|taχ dˈaɡ"), "fish_slice", Home.SHOP, listOf(Mark(Sign.SCALE, 0.5f, 0.42f, true, "sign_scale_yes"))),
    ROOSTER(Reading("תר|נ|גול", "taʁ|ne|ɡˈol"), "rooster", Home.YARD, bird(0.16f to 0.27f, 0.24f to 0.52f, 0.5f to 0.6f, 0.47f to 0.92f, true)),
    STRANGER(Reading("עוף לא מו|כר", "ʔˈof lˈo mu|kˈaʁ"), "bird_unknown", Home.YARD, bird(0.9f to 0.25f, 0.76f to 0.5f, 0.52f to 0.6f, 0.55f to 0.94f, false)),
    EAGLE(Reading("ע|יט", "ʔˈa|jit"), "eagle", Home.YARD, listOf(Mark(Sign.PREY, 0.22f, 0.92f, false, "sign_prey_yes"), scroll(false)));

    val good = marks.all { it.present }
    val isBird = home == Home.YARD
}

private val inPlace = Reading("ה|כול ב|מ|קום!", "ha|kˈol ba|ma|kˈom")
private val notThere = Reading("לא לשם", "lˈo leʃˈam")

private fun sort(sorting: Sorting, places: List<Thing>, cards: List<List<Thing>>, random: Random) = SortRound(sorting, places, cards.flatMapIndexed { i, things -> things.map { it to i } }.shuffled(random))
private fun Creature.thing() = Thing(reading, picture)

/** The Torah names four animals with one sign only. */
internal fun oneSign(random: Random) = sort(
    Sorting(Reading("אי|לו סי|מ|נים יש?", "ʔˈe|lu si|ma|nˈim jˈeʃ"), "ויקרא י״א: ארבעה עם סימן אחד", inPlace, notThere),
    listOf(Thing(Reading("שני ה|סי|מ|נים", "ʃnˈej ha|si|ma|nˈim"), "sign_ok"), Thing(Reading("רק פר|סה שסו|עה", "ʁˈak paʁ|sˈa ʃsu|ʔˈa"), "sign_hoof_split"), Thing(Reading("רק מ|ע|לה ג|רה", "ʁˈak ma|ʔa|lˈe ɡe|ʁˈa"), "sign_cud_yes")),
    listOf(listOf(Creature.COW, Creature.SHEEP, Creature.GOAT, Creature.DEER).shuffled(random).take(2), listOf(Creature.PIG), listOf(Creature.CAMEL, Creature.HYRAX, Creature.RABBIT)).map { row -> row.map { it.thing() } }, random,
)

internal fun birds(random: Random) = sort(
    Sorting(Reading("אי|זה עוף כ|שר?", "ʔˈej|ze ʔˈof ka|ʃˈeʁ"), "העופות הטמאים כתובים בתורה, והכשרים ידועים במסורת", inPlace, notThere),
    listOf(Thing(Reading("כ|שר ב|מ|סו|רת", "ka|ʃˈeʁ be|ma|sˈo|ʁet"), "sign_tradition_yes"), Thing(Reading("עוף ט|מא", "ʔˈof ta|mˈe"), "sign_prey_yes")),
    listOf(
        listOf(Creature.ROOSTER.thing(), Thing(Reading("יו|נה", "jo|nˈa"), "dove"), Thing(Reading("א|ווז", "ʔa|vˈaz"), "goose")),
        listOf(Creature.EAGLE.thing(), Thing(Reading("עו|רב", "ʔo|ʁˈev"), "raven"), Thing(Reading("ינ|שוף", "jan|ʃˈuf"), "owl")),
    ), random,
)

/** What comes from an animal is like the animal, and honey comes from the flowers. */
internal fun products(random: Random) = sort(
    Sorting(Reading("מה כ|שר?", "mˈa ka|ʃˈeʁ"), "היוצא מן הטמא טמא. הדבש בא מהפרחים, בכורות ה׳–ז׳", inPlace, notThere),
    listOf(Thing(kosher, "sign_ok"), Thing(notKosher, "sign_bad")),
    listOf(
        listOf(Thing(Reading("ח|לב עי|זים", "χa|lˈev ʔi|zˈim"), "goat"), Thing(Reading("ביצ|ת תר|נ|גו|לת", "bej|tsˈat taʁ|ne|ɡˈo|let"), "egg"), Thing(Reading("דבש דבו|רים", "dvˈaʃ dvo|ʁˈim"), "honey")),
        listOf(Thing(Reading("ח|לב גמ|לים", "χa|lˈev ɡma|lˈim"), "camel"), Thing(Reading("ח|לב סו|סות", "χa|lˈev su|sˈot"), "horse"), Thing(Reading("ביצ|ת ע|יט", "bej|tsˈat ʔˈa|jit"), "eagle")),
    ), random,
)

internal fun signRounds(level: Difficulty, random: Random): List<Challenge> = when (level) {
    Difficulty.BABY, Difficulty.LITTLE -> {
        val good = listOf(Creature.COW, Creature.SHEEP, Creature.GOAT, Creature.DEER).shuffled(random)
        val bad = listOf(Creature.HORSE, Creature.DOG, Creature.ELEPHANT, Creature.CAT).shuffled(random)
        val land = listOf(good[0], bad[0], if (random.nextBoolean()) good[1] else bad[1]).shuffled(random)
        val sea = listOf(listOf(Creature.CARP, Creature.SALMON, Creature.TILAPIA).random(random), listOf(Creature.SHARK, Creature.OCTOPUS, Creature.CRAB).random(random)).shuffled(random)
        listOf(land[0], sea[0], land[1], sea[1], land[2]).map { InspectRound(it, stars = true) }
    }
    Difficulty.BIG -> {
        val two = listOf(Creature.PIG, listOf(Creature.CAMEL, Creature.HYRAX, Creature.RABBIT).random(random)).shuffled(random)
        listOf(InspectRound(two[0], stars = true), birds(random), InspectRound(Creature.SLICE), InspectRound(two[1]), oneSign(random))
    }
    Difficulty.TEEN -> {
        val three = listOf(Creature.ROOSTER, Creature.STRANGER, Creature.EAGLE).shuffled(random)
        listOf(InspectRound(three[0]), EggRound.deal(random), InspectRound(three[1]), products(random), InspectRound(three[2]))
    }
}

internal val kosher = Reading("כ|שר", "ka|ʃˈeʁ")
internal val notKosher = Reading("לא כ|שר", "lˈo ka|ʃˈeʁ")
