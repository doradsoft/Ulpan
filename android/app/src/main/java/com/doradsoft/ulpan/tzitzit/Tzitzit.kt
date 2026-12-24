package com.doradsoft.ulpan.tzitzit

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

/** What hangs on the line. Only a garment with four corners [needs] ציצית. Keep in sync with SwiftUI. */
internal enum class Garment(val reading: Reading, val needs: Boolean = false, val reason: Reading = Reading("אין לה כנ|פות", "ʔˈejn lˈa kna|fˈot")) {
    KATAN(Reading("ט|לית ק|טן", "ta|lˈit ka|tˈan"), true),
    GADOL(Reading("ט|לית ג|דול", "ta|lˈit ɡa|dˈol"), true),
    SCARF(Reading("מט|פ|חת", "mit|pˈa|χat"), reason = Reading("רק ש|לוש כנ|פות", "ʁˈak ʃa|lˈoʃ kna|fˈot")),
    CAPE(Reading("גלי|מה", "ɡli|mˈa")),
    SHIRT(Reading("חול|צה", "χul|tsˈa"));

    val picture = "garment_${name.lowercase()}"
}

/** A corner of a garment on the line, from the top left. */
internal data class Corner(val garment: Garment, val index: Int)

/** How many times the long string goes around between the five knots, by custom. */
internal enum class Winding(val title: Reading, val turns: List<Int>) {
    ASHKENAZ(Reading("מנ|הג אש|כ|נז", "min|hˈaɡ ʔaʃ|ke|nˈaz"), listOf(7, 8, 11, 13)),
    SEPHARAD(Reading("מנ|הג ספ|רד", "min|hˈaɡ sfa|ʁˈad"), listOf(10, 5, 6, 5)),
}

/** A garment to put on, and how its blessing ends. */
internal enum class Wrap(val garment: Garment, val blessing: Reading) {
    KATAN(Garment.KATAN, Reading("על מצ|וות צי|צית", "ʔˈal mits|vˈat tsi|tsˈit")),
    GADOL(Garment.GADOL, Reading("ל|הת|ע|טף ב|צי|צית", "le|hit|ʔa|tˈef ba|tsi|tsˈit")),
}

/** The state of one corner. [ends] are the lengths of its eight ends, and [hole] is how many thumbs the hole is from the edge. */
internal enum class State(val fit: Boolean, val ends: List<Float> = List(8) { 1f }, val hole: Float = 2f) {
    WHOLE(true),
    SHORT(true, listOf(1f, 1f, 1f, 0.55f, 1f, 1f, 1f, 1f)),
    TORN(false, listOf(1f, 1f, 1f, 0.03f, 0.03f, 1f, 1f, 1f)),
    THREE(false, List(6) { 1f }),
    FAR(false, hole = 4.2f),
    EDGE(false, hole = 0.2f),
}

internal fun tzitzitRounds(level: Difficulty, random: Random): List<Challenge> = when (level) {
    Difficulty.BABY, Difficulty.LITTLE -> {
        val rest = listOf(Garment.SCARF, Garment.CAPE, Garment.SHIRT).shuffled(random)
        listOf(HangRound(listOf(Garment.KATAN, rest[0]).shuffled(random)), ThreadRound(), HangRound(listOf(Garment.GADOL, Garment.KATAN, rest[1], rest[2]).shuffled(random)))
    }
    Difficulty.BIG -> listOf(DawnRound(random.nextBoolean()), TieRound(Winding.ASHKENAZ, 0, 2), SumRound(random))
    Difficulty.TEEN -> {
        val first = random.nextBoolean()
        listOf(InspectRound.deal(random), if (first) TieRound(Winding.SEPHARAD, 0, 4) else TieRound(Winding.ASHKENAZ, 2, 4), ThirdRound(random.nextBoolean()),
            InspectRound.deal(random), if (first) TieRound(Winding.ASHKENAZ, 2, 4) else TieRound(Winding.SEPHARAD, 0, 4))
    }
}
