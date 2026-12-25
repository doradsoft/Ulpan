package com.doradsoft.ulpan.mezuzah

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

/** A height on a doorpost, as a [part] of it from the top. */
internal enum class Height(val part: Float, val reading: Reading) {
    EDGE(0.09f, Reading("ל|יד ה|מש|קוף", "le|jˈad ha|maʃ|kˈof")), THIRD(0.27f, Reading("ה|שליש ה|על|יון", "ha|ʃlˈiʃ ha|ʔel|jˈon")), MIDDLE(0.3f, Reading("ב|אמ|צע", "ba|ʔˈem|tsa")), LOW(0.34f, Reading("ל|מ|טה", "le|mˈa|ta"))
}

/** A place on one of the doorposts, as the player sees them. */
internal data class Place(val right: Boolean, val height: Height)

/** How the mezuzah stands, by custom. [start] is the angle that the player turns it from. */
internal enum class Tilt(val title: Reading, val start: Int, val miss: Reading) {
    ASHKENAZ(Reading("מנ|הג אש|כ|נז: ב|א|לכ|סון", "min|hˈaɡ ʔaʃ|ke|nˈaz ba|ʔa|laχ|sˈon"), 0, Reading("ה|ראש כל|פי פנים", "ha|ʁˈoʃ kla|pˈej pnˈim")),
    SEPHARAD(Reading("מנ|הג ספ|רד: זקו|פה", "min|hˈaɡ sfa|ʁˈad zku|fˈa"), 45, Reading("זקו|פה", "zku|fˈa"));

    fun right(angle: Int) = if (this == SEPHARAD) angle == 0 else angle in -45..-30
}

/** A room or a door, and whether it needs a mezuzah. */
internal enum class Room(val picture: String, val reading: Reading, val needs: Boolean, val color: Long) {
    ENTRANCE("door", Reading("ד|לת ה|כני|סה", "dˈe|let ha|kni|sˈa"), true, 0xFFF6D9A8),
    LIVING("couch", Reading("ס|לון", "sa|lˈon"), true, 0xFFFFE9B8),
    BEDROOM("bed", Reading("ח|דר ש|נה", "χa|dˈaʁ ʃe|nˈa"), true, 0xFFD5E4F8),
    KITCHEN("soup", Reading("מט|בח", "mit|bˈaχ"), true, 0xFFFBD8C6),
    CHILDREN("teddy", Reading("ח|דר י|ל|דים", "χa|dˈaʁ je|la|dˈim"), true, 0xFFDDF0CC),
    STUDY("books", Reading("ח|דר לי|מוד", "χa|dˈaʁ li|mˈud"), true, 0xFFE9DDF5),
    BATH("bathtub", Reading("ח|דר רח|צה", "χa|dˈaʁ ʁaχ|tsˈa"), false, 0xFFCDEBF0),
    TOILET("toilet", Reading("שי|רו|תים", "ʃe|ʁu|tˈim"), false, 0xFFDFE7EA),
    SUKKAH("sukkah", Reading("סו|כת ה|חג", "su|kˈat he|χˈaɡ"), false, 0xFFDCEFD6),
    CLOSET("broom", Reading("א|רון מט|א|טאים", "ʔa|ʁˈon mat|ʔa|tʔˈim"), false, 0xFFE8DCC8),
}

/** A passage of the Torah by its opening words. The first two are in a mezuzah, and all four are in tefillin. */
internal enum class Passage(val reading: Reading) {
    SHEMA(Reading("שמע יש|ר|אל", "ʃmˈa jis|ʁa|ʔˈel")),
    VEHAYA(Reading("ו|ה|יה אם ש|מו|ע", "ve|ha|jˈa ʔˈim ʃa|mˈo|a")),
    KADESH(Reading("ק|דש לי כל ב|כור", "ka|dˈeʃ lˈi kˈol be|χˈoʁ")),
    COME(Reading("ו|ה|יה כי י|בי|א|ך", "ve|ha|jˈa kˈi je|vi|ʔa|χˈa")),
}

/** A door between two rooms in a plan from above: the side that it [opensUp] to, and the side of its hinge. */
internal data class Hinge(val opensUp: Boolean, val hingeRight: Boolean)

internal fun mezuzahRounds(level: Difficulty, random: Random): List<Challenge> {
    fun house(needs: List<Room>, exempt: List<Room>) = HouseRound((needs + exempt).shuffled(random))
    return when (level) {
        Difficulty.BABY, Difficulty.LITTLE -> listOf(FixRound(false, null, random.nextInt(3)), house(listOf(Room.ENTRANCE, Room.LIVING, Room.BEDROOM), listOf(Room.TOILET)),
            FixRound(false, null, 3 + random.nextInt(3)), house(listOf(Room.ENTRANCE, Room.KITCHEN, Room.CHILDREN, Room.STUDY), listOf(Room.BATH, Room.TOILET)))
        Difficulty.BIG -> listOf(FixRound(true, null, random.nextInt(6)), ScrollRound(random), house(listOf(Room.ENTRANCE, Room.LIVING, Room.KITCHEN, Room.CHILDREN).shuffled(random).take(3), listOf(Room.BATH, Room.TOILET, Room.SUKKAH)))
        Difficulty.TEEN -> {
            val tilts = Tilt.entries.shuffled(random)
            val doors = listOf(true, false).map { Hinge(it, random.nextBoolean()) }
            listOf(FixRound(false, tilts[0], random.nextInt(3)), HingeRound((doors + Hinge(random.nextBoolean(), random.nextBoolean())).shuffled(random)), FixRound(false, tilts[1], 3 + random.nextInt(3)),
                house(listOf(Room.STUDY, Room.KITCHEN, Room.LIVING, Room.BEDROOM).shuffled(random).take(3), listOf(Room.SUKKAH, Room.CLOSET, listOf(Room.BATH, Room.TOILET).random(random))))
        }
    }
}
