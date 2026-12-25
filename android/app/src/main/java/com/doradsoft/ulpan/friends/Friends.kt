package com.doradsoft.ulpan.friends

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.melachot.SortRound
import com.doradsoft.ulpan.melachot.Sorting
import com.doradsoft.ulpan.melachot.Thing
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

/** Somebody or something in a comic. [x] is its middle and [foot] its bottom, as parts of the frame, and [height] is a part of the frame's size. Keep everything here in sync with SwiftUI. */
internal data class Actor(val picture: String, val x: Float, val foot: Float, val height: Float)

/** Something that the player may carry, with its name. */
internal data class Mover(val reading: Reading, val actor: Actor)

internal enum class Backdrop { BUS, HOME, STREET }

/** A comic of three frames. In the middle one the first of the [movers] has to go to the first of the [targets]. */
internal enum class Story(
    val backdrop: Backdrop, val question: Reading, val source: String, val miss: Reading, val before: List<Actor>, val thought: String,
    val still: List<Actor>, val movers: List<Mover>, val targets: List<Actor>, val after: List<Actor>, val end: List<Actor>,
) {
    TEDDY(
        Backdrop.STREET, Reading("של מי ה|דו|בי?", "ʃˈel mˈi ha|dˈu|bi"), "השבת אבידה, דברים כ״ב", Reading("לא ש|לו", "lˈo ʃe|lˈo"),
        listOf(Actor("kid_girl_sad", 0.4f, 0.95f, 0.72f), Actor("teddy", 0.82f, 0.96f, 0.2f)), "teddy",
        listOf(Actor("kid_girl_sad", 0.2f, 0.95f, 0.66f), Actor("kid_friend", 0.8f, 0.95f, 0.68f)), listOf(Mover(Reading("דו|בי", "dˈu|bi"), Actor("teddy", 0.5f, 0.97f, 0.24f))),
        listOf(Actor("kid_girl_sad", 0.2f, 0.95f, 0.66f), Actor("kid_friend", 0.8f, 0.95f, 0.68f)),
        listOf(Actor("kid_girl", 0.2f, 0.95f, 0.66f), Actor("kid_friend", 0.8f, 0.95f, 0.68f), Actor("teddy", 0.35f, 0.72f, 0.24f)), listOf(Actor("kid_girl", 0.42f, 0.95f, 0.72f), Actor("teddy", 0.66f, 0.72f, 0.26f)),
    ),
    BAGS(
        Backdrop.HOME, Reading("איך עוז|רים ל|אי|מא?", "ʔˈeχ ʔoz|ʁˈim le|ʔˈi|ma"), "כיבוד הורים", Reading("לא זה", "lˈo zˈe"),
        listOf(Actor("mom", 0.4f, 0.96f, 0.76f), Actor("basket", 0.68f, 0.97f, 0.26f)), "basket",
        listOf(Actor("mom", 0.2f, 0.96f, 0.74f), Actor("kid_boy_wave", 0.8f, 0.96f, 0.66f)), listOf(Mover(Reading("סל", "sˈal"), Actor("basket", 0.38f, 0.97f, 0.26f)), Mover(Reading("כ|דור", "ka|dˈuʁ"), Actor("ball", 0.58f, 0.97f, 0.18f))),
        listOf(Actor("kid_boy_wave", 0.8f, 0.96f, 0.66f), Actor("mom", 0.2f, 0.96f, 0.74f)),
        listOf(Actor("mom", 0.2f, 0.96f, 0.74f), Actor("kid_boy", 0.78f, 0.96f, 0.66f), Actor("basket", 0.9f, 0.88f, 0.26f), Actor("ball", 0.55f, 0.97f, 0.18f)), listOf(Actor("mom", 0.3f, 0.96f, 0.76f), Actor("kid_boy", 0.68f, 0.96f, 0.66f), Actor("basket", 0.88f, 0.84f, 0.26f)),
    ),
    GUEST(
        Backdrop.HOME, Reading("מה נות|נים ל|או|ר|ח?", "mˈa not|nˈim la|ʔo|ʁˈe|aχ"), "הכנסת אורחים", Reading("לא זה", "lˈo zˈe"),
        listOf(Actor("guest", 0.4f, 0.96f, 0.78f), Actor("suitcase", 0.74f, 0.97f, 0.28f)), "sun",
        listOf(Actor("guest", 0.8f, 0.96f, 0.78f)), listOf(Mover(Reading("מיץ", "mˈits"), Actor("juice", 0.14f, 0.95f, 0.26f)), Mover(Reading("מ|גף", "ma|ɡˈaf"), Actor("item_boots", 0.33f, 0.95f, 0.22f)), Mover(Reading("כ|דור", "ka|dˈuʁ"), Actor("ball", 0.52f, 0.95f, 0.18f))),
        listOf(Actor("guest", 0.8f, 0.96f, 0.78f)),
        listOf(Actor("guest", 0.7f, 0.96f, 0.78f), Actor("juice", 0.9f, 0.68f, 0.26f), Actor("item_boots", 0.33f, 0.95f, 0.22f), Actor("ball", 0.52f, 0.95f, 0.18f)), listOf(Actor("guest", 0.38f, 0.96f, 0.78f), Actor("juice", 0.62f, 0.7f, 0.24f)),
    ),
    CHARITY(
        Backdrop.HOME, Reading("מה נות|נים ל|צד|קה?", "mˈa not|nˈim li|tsda|kˈa"), "פתוח תפתח את ידך, דברים ט״ו", Reading("לא זה", "lˈo zˈe"),
        listOf(Actor("kid_boy", 0.32f, 0.96f, 0.68f), Actor("tzedaka_box", 0.74f, 0.96f, 0.36f)), "coin",
        listOf(Actor("kid_boy", 0.16f, 0.96f, 0.66f), Actor("tzedaka_box", 0.8f, 0.96f, 0.42f)), listOf(Mover(Reading("מט|ב|ע", "mat|bˈe|ʔa"), Actor("coin", 0.36f, 0.95f, 0.17f)), Mover(Reading("א|בן", "ʔˈe|ven"), Actor("stone", 0.52f, 0.96f, 0.17f))),
        listOf(Actor("tzedaka_box", 0.8f, 0.96f, 0.42f)),
        listOf(Actor("kid_boy_wave", 0.16f, 0.96f, 0.66f), Actor("coin", 0.8f, 0.63f, 0.15f), Actor("tzedaka_box", 0.8f, 0.96f, 0.42f), Actor("stone", 0.52f, 0.96f, 0.17f)), listOf(Actor("kid_boy_wave", 0.36f, 0.96f, 0.68f), Actor("tzedaka_box", 0.76f, 0.96f, 0.36f)),
    ),
    BUS(
        Backdrop.BUS, Reading("מי י|קום?", "mˈi ja|kˈum"), "מפני שיבה תקום, ויקרא י״ט", Reading("ל|ס|בא ק|שה ל|ע|מוד", "le|sˈa|ba ka|ʃˈe la|ʔa|mˈod"),
        listOf(Actor("bus_seat", 0.28f, 0.95f, 0.5f), Actor("kid_boy_sit", 0.28f, 0.92f, 0.6f), Actor("grandpa", 0.7f, 0.96f, 0.76f)), "leg",
        listOf(Actor("bus_seat", 0.2f, 0.95f, 0.56f)), listOf(Mover(Reading("ה|י|לד", "ha|jˈe|led"), Actor("kid_boy_sit", 0.2f, 0.92f, 0.62f)), Mover(Reading("ס|בא", "sˈa|ba"), Actor("grandpa", 0.8f, 0.96f, 0.78f))),
        listOf(Actor("kid_boy", 0.5f, 0.96f, 0.66f)),
        listOf(Actor("bus_seat", 0.2f, 0.95f, 0.56f), Actor("grandpa_sit", 0.2f, 0.93f, 0.66f), Actor("kid_boy", 0.55f, 0.96f, 0.66f)), listOf(Actor("bus_seat", 0.3f, 0.95f, 0.5f), Actor("grandpa_sit", 0.3f, 0.93f, 0.6f), Actor("kid_boy_wave", 0.72f, 0.96f, 0.64f)),
    ),
    CHAIR(
        Backdrop.HOME, Reading("אי|פה ה|י|לד יו|שב?", "ʔˈej|fo ha|jˈe|led jo|ʃˈev"), "לא יושבים במקום של אבא, יורה דעה ר״מ", Reading("זה ה|מ|קום של א|בא", "zˈe ha|ma|kˈom ʃˈel ʔˈa|ba"),
        listOf(Actor("chair_dad", 0.36f, 0.96f, 0.6f), Actor("dad", 0.36f, 0.98f, 0.74f)), "crown",
        listOf(Actor("chair_dad", 0.18f, 0.95f, 0.66f), Actor("chair_kid", 0.5f, 0.95f, 0.5f)), listOf(Mover(Reading("ה|י|לד", "ha|jˈe|led"), Actor("kid_boy", 0.84f, 0.96f, 0.68f))),
        listOf(Actor("chair_kid", 0.5f, 0.95f, 0.5f), Actor("chair_dad", 0.18f, 0.95f, 0.66f)),
        listOf(Actor("chair_dad", 0.18f, 0.95f, 0.66f), Actor("chair_kid", 0.5f, 0.95f, 0.5f), Actor("kid_boy_sit", 0.5f, 0.93f, 0.6f)), listOf(Actor("dad", 0.3f, 0.98f, 0.76f), Actor("chair_kid", 0.7f, 0.95f, 0.5f), Actor("kid_boy_sit", 0.7f, 0.93f, 0.6f)),
    ),
    SHARE(
        Backdrop.STREET, Reading("איך מ|שמ|חים או|תה?", "ʔˈeχ me|sam|χˈim ʔo|tˈa"), "ואהבת לרעך כמוך, ויקרא י״ט", Reading("לא זה", "lˈo zˈe"),
        listOf(Actor("kid_boy", 0.3f, 0.96f, 0.66f), Actor("icecream", 0.5f, 0.94f, 0.2f), Actor("kid_girl_sad", 0.74f, 0.96f, 0.66f)), "icecream",
        listOf(Actor("kid_boy", 0.16f, 0.96f, 0.66f), Actor("kid_girl_sad", 0.82f, 0.96f, 0.66f)), listOf(Mover(Reading("גלי|דה", "ɡli|dˈa"), Actor("icecream", 0.36f, 0.95f, 0.26f)), Mover(Reading("א|בן", "ʔˈe|ven"), Actor("stone", 0.54f, 0.96f, 0.16f))),
        listOf(Actor("kid_girl_sad", 0.82f, 0.96f, 0.66f)),
        listOf(Actor("kid_boy", 0.16f, 0.96f, 0.66f), Actor("kid_girl", 0.82f, 0.96f, 0.66f), Actor("icecream", 0.66f, 0.72f, 0.22f), Actor("stone", 0.54f, 0.96f, 0.16f)), listOf(Actor("kid_boy", 0.3f, 0.96f, 0.66f), Actor("kid_girl", 0.68f, 0.96f, 0.66f), Actor("icecream", 0.5f, 0.88f, 0.22f)),
    ),
    SICK(
        Backdrop.HOME, Reading("מה מ|בי|אים ל|חו|לה?", "mˈa me|vi|ʔˈim la|χo|lˈe"), "ביקור חולים, יורה דעה של״ה", Reading("לא זה", "lˈo zˈe"),
        listOf(Actor("sick_man", 0.4f, 0.96f, 0.68f)), "guest",
        listOf(Actor("sick_man", 0.72f, 0.96f, 0.7f)), listOf(Mover(Reading("מ|רק", "ma|ʁˈak"), Actor("bowl_soup", 0.16f, 0.97f, 0.24f)), Mover(Reading("תוף", "tˈof"), Actor("drum", 0.38f, 0.96f, 0.26f))),
        listOf(Actor("sick_man", 0.72f, 0.96f, 0.7f)),
        listOf(Actor("sick_man", 0.72f, 0.96f, 0.7f), Actor("bowl_soup", 0.5f, 0.92f, 0.24f), Actor("kid_boy", 0.2f, 0.96f, 0.66f)), listOf(Actor("sick_man", 0.68f, 0.96f, 0.7f), Actor("bowl_soup", 0.4f, 0.94f, 0.2f), Actor("kid_boy", 0.22f, 0.96f, 0.66f)),
    ),
    HUNGRY(
        Backdrop.STREET, Reading("מה נות|נים ל|ר|עב?", "mˈa not|nˈim la|ʁa|ʔˈev"), "הלוא פרוס לרעב לחמך, ישעיהו נ״ח", Reading("לא זה", "lˈo zˈe"),
        listOf(Actor("poor_man", 0.4f, 0.98f, 0.56f)), "spoon",
        listOf(Actor("poor_man", 0.78f, 0.98f, 0.56f)), listOf(Mover(Reading("ל|חם", "lˈe|χem"), Actor("bread", 0.14f, 0.95f, 0.2f)), Mover(Reading("א|בן", "ʔˈe|ven"), Actor("stone", 0.34f, 0.96f, 0.16f)), Mover(Reading("מ|גף", "ma|ɡˈaf"), Actor("item_boots", 0.52f, 0.96f, 0.2f))),
        listOf(Actor("poor_man", 0.78f, 0.98f, 0.56f)),
        listOf(Actor("poor_man", 0.78f, 0.98f, 0.56f), Actor("bread", 0.52f, 0.93f, 0.2f), Actor("kid_boy", 0.2f, 0.96f, 0.66f)), listOf(Actor("poor_man", 0.7f, 0.98f, 0.56f), Actor("kid_boy", 0.24f, 0.96f, 0.66f), Actor("bread", 0.46f, 0.9f, 0.18f)),
    ),
    COLD(
        Backdrop.STREET, Reading("מה עו|זר ל|ח|בר?", "mˈa ʔo|zˈeʁ la|χa|vˈeʁ"), "ואהבת לרעך כמוך, ויקרא י״ט", Reading("קר לו", "kˈaʁ lˈo"),
        listOf(Actor("kid_friend", 0.4f, 0.96f, 0.68f), Actor("snow_cloud", 0.4f, 0.3f, 0.28f)), "snowman",
        listOf(Actor("kid_friend", 0.8f, 0.96f, 0.68f), Actor("snow_cloud", 0.8f, 0.28f, 0.26f)), listOf(Mover(Reading("מ|עיל", "me|ʔˈil"), Actor("coat", 0.18f, 0.95f, 0.36f)), Mover(Reading("גלי|דה", "ɡli|dˈa"), Actor("icecream", 0.46f, 0.95f, 0.26f))),
        listOf(Actor("kid_friend", 0.8f, 0.96f, 0.68f)),
        listOf(Actor("kid_friend", 0.8f, 0.96f, 0.68f), Actor("coat", 0.8f, 0.86f, 0.36f), Actor("snow_cloud", 0.8f, 0.28f, 0.26f), Actor("kid_boy", 0.24f, 0.96f, 0.66f)), listOf(Actor("kid_friend", 0.62f, 0.96f, 0.68f), Actor("coat", 0.62f, 0.88f, 0.34f), Actor("kid_boy", 0.28f, 0.96f, 0.66f)),
    ),
    RAIN(
        Backdrop.STREET, Reading("איך לא נר|ט|בים?", "ʔˈeχ lˈo niʁ|ta|vˈim"), "עוזרים לחברה", Reading("ה|ג|שם יו|רד!", "ha|ɡˈe|ʃem jo|ʁˈed"),
        listOf(Actor("kid_girl_sad", 0.4f, 0.96f, 0.66f), Actor("rain_cloud", 0.4f, 0.3f, 0.3f)), "puddle",
        listOf(Actor("kid_girl_sad", 0.8f, 0.96f, 0.66f), Actor("rain_cloud", 0.8f, 0.28f, 0.28f)), listOf(Mover(Reading("מט|רי|יה", "mit|ʁi|jˈa"), Actor("item_umbrella", 0.18f, 0.95f, 0.4f)), Mover(Reading("כ|דור", "ka|dˈuʁ"), Actor("ball", 0.48f, 0.96f, 0.17f))),
        listOf(Actor("kid_girl_sad", 0.8f, 0.96f, 0.66f)),
        listOf(Actor("kid_girl", 0.72f, 0.96f, 0.66f), Actor("rain_cloud", 0.8f, 0.28f, 0.28f), Actor("item_umbrella", 0.76f, 0.8f, 0.7f), Actor("ball", 0.48f, 0.96f, 0.17f)), listOf(Actor("kid_girl", 0.4f, 0.96f, 0.66f), Actor("kid_boy", 0.64f, 0.96f, 0.66f), Actor("item_umbrella", 0.53f, 0.84f, 0.66f)),
    ),
    HURT(
        Backdrop.STREET, Reading("מה עו|זר ל|פ|צע?", "mˈa ʔo|zˈeʁ la|pˈe|tsa"), "גמילות חסדים", Reading("לא זה", "lˈo zˈe"),
        listOf(Actor("kid_girl_sad", 0.4f, 0.96f, 0.66f), Actor("stone", 0.66f, 0.96f, 0.16f)), "leg",
        listOf(Actor("kid_girl_sad", 0.8f, 0.96f, 0.66f)), listOf(Mover(Reading("פלס|טר", "plˈas|teʁ"), Actor("bandage", 0.2f, 0.94f, 0.22f)), Mover(Reading("כ|דור", "ka|dˈuʁ"), Actor("ball", 0.46f, 0.96f, 0.17f))),
        listOf(Actor("kid_girl_sad", 0.8f, 0.96f, 0.66f)),
        listOf(Actor("kid_girl", 0.8f, 0.96f, 0.66f), Actor("bandage", 0.77f, 0.88f, 0.08f), Actor("kid_boy", 0.24f, 0.96f, 0.66f)), listOf(Actor("kid_girl", 0.64f, 0.96f, 0.66f), Actor("bandage", 0.62f, 0.88f, 0.08f), Actor("kid_boy", 0.32f, 0.96f, 0.66f)),
    ),
    SUITCASE(
        Backdrop.STREET, Reading("מי סו|חב את ה|מז|וו|דה?", "mˈi so|χˈev ʔˈet ha|miz|va|dˈa"), "והדרת פני זקן, ויקרא י״ט", Reading("כ|בד ל|ס|בא", "ka|vˈed le|sˈa|ba"),
        listOf(Actor("grandpa", 0.36f, 0.96f, 0.74f), Actor("suitcase", 0.62f, 0.97f, 0.28f)), "stone",
        listOf(Actor("grandpa", 0.2f, 0.96f, 0.74f), Actor("kid_boy", 0.82f, 0.96f, 0.66f)), listOf(Mover(Reading("מז|וו|דה", "miz|va|dˈa"), Actor("suitcase", 0.5f, 0.97f, 0.28f))),
        listOf(Actor("kid_boy", 0.82f, 0.96f, 0.66f), Actor("grandpa", 0.2f, 0.96f, 0.74f)),
        listOf(Actor("grandpa", 0.2f, 0.96f, 0.74f), Actor("kid_boy", 0.66f, 0.96f, 0.66f), Actor("suitcase", 0.87f, 0.97f, 0.28f)), listOf(Actor("grandpa", 0.32f, 0.96f, 0.74f), Actor("kid_boy", 0.62f, 0.96f, 0.66f), Actor("suitcase", 0.82f, 0.97f, 0.28f)),
    ),
    PEEL(
        Backdrop.STREET, Reading("ל|אן ה|קלי|פה?", "le|ʔˈan ha|kli|pˈa"), "לא משאירים מכשול ברחוב", Reading("אפ|שר ל|הח|ליק!", "ʔef|ʃˈaʁ le|haχ|lˈik"),
        listOf(Actor("peel", 0.4f, 0.97f, 0.18f), Actor("grandpa", 0.76f, 0.94f, 0.7f)), "sign_bad",
        listOf(Actor("bin_green", 0.18f, 0.95f, 0.44f), Actor("grandpa", 0.84f, 0.94f, 0.72f)), listOf(Mover(Reading("קלי|פה", "kli|pˈa"), Actor("peel", 0.52f, 0.97f, 0.18f))),
        listOf(Actor("bin_green", 0.18f, 0.95f, 0.44f), Actor("grandpa", 0.84f, 0.94f, 0.72f)),
        listOf(Actor("bin_green", 0.18f, 0.95f, 0.44f), Actor("kid_boy", 0.42f, 0.96f, 0.66f), Actor("grandpa", 0.84f, 0.94f, 0.72f)), listOf(Actor("kid_boy", 0.28f, 0.96f, 0.66f), Actor("grandpa", 0.66f, 0.94f, 0.72f)),
    ),
    QUIET(
        Backdrop.HOME, Reading("ב|מה מ|ש|ח|קים עכ|שיו?", "ba|mˈe me|sa|χa|kˈim ʔaχ|ʃˈav"), "לא מרעישים ליד מי שנח", Reading("ס|בא נח", "sˈa|ba nˈaχ"),
        listOf(Actor("grandpa_sit", 0.42f, 0.93f, 0.6f), Actor("bed", 0.46f, 0.96f, 0.34f)), "hush",
        listOf(Actor("grandpa_sit", 0.24f, 0.93f, 0.54f), Actor("bed", 0.28f, 0.96f, 0.3f), Actor("kid_boy", 0.86f, 0.96f, 0.66f)), listOf(Mover(Reading("ס|פר", "sˈe|feʁ"), Actor("book", 0.5f, 0.97f, 0.18f)), Mover(Reading("תוף", "tˈof"), Actor("drum", 0.66f, 0.97f, 0.2f))),
        listOf(Actor("kid_boy", 0.86f, 0.96f, 0.66f)),
        listOf(Actor("grandpa_sit", 0.24f, 0.93f, 0.54f), Actor("bed", 0.28f, 0.96f, 0.3f), Actor("kid_boy", 0.86f, 0.96f, 0.66f), Actor("book", 0.72f, 0.76f, 0.2f)), listOf(Actor("grandpa_sit", 0.3f, 0.95f, 0.66f), Actor("kid_boy", 0.7f, 0.96f, 0.66f), Actor("book", 0.52f, 0.9f, 0.18f)),
    ),
    JOIN(
        Backdrop.STREET, Reading("ל|אן ה|ח|בר ה|ח|דש?", "le|ʔˈan ha|χa|vˈeʁ ha|χa|dˈaʃ"), "ואהבת לרעך כמוך, ויקרא י״ט", Reading("הוא ל|בד", "hˈu le|vˈad"),
        listOf(Actor("kid_friend", 0.4f, 0.96f, 0.68f)), "ball",
        listOf(Actor("tree_green", 0.2f, 0.94f, 0.5f), Actor("kids", 0.71f, 0.96f, 0.54f)), listOf(Mover(Reading("ח|בר", "χa|vˈeʁ"), Actor("kid_friend", 0.42f, 0.96f, 0.6f))),
        listOf(Actor("kids", 0.71f, 0.96f, 0.54f), Actor("tree_green", 0.2f, 0.94f, 0.5f)),
        listOf(Actor("tree_green", 0.2f, 0.94f, 0.5f), Actor("kids", 0.71f, 0.96f, 0.54f), Actor("kid_friend", 0.4f, 0.96f, 0.56f), Actor("ball", 0.24f, 0.97f, 0.17f)), listOf(Actor("kids", 0.66f, 0.96f, 0.52f), Actor("kid_friend", 0.24f, 0.96f, 0.56f), Actor("ball", 0.42f, 0.97f, 0.17f)),
    ),
    SORRY(
        Backdrop.HOME, Reading("איך מת|פיי|סים?", "ʔˈeχ mit|paj|sˈim"), "מבקשים סליחה, יומא פ״ה", Reading("לא זה", "lˈo zˈe"),
        listOf(Actor("kid_girl_sad", 0.36f, 0.96f, 0.66f), Actor("shards", 0.7f, 0.96f, 0.24f)), "bandage",
        listOf(Actor("kid_boy", 0.16f, 0.96f, 0.66f), Actor("kid_girl_sad", 0.82f, 0.96f, 0.66f)), listOf(Mover(Reading("פר|חים", "pʁa|χˈim"), Actor("bouquet", 0.38f, 0.95f, 0.28f)), Mover(Reading("א|בן", "ʔˈe|ven"), Actor("stone", 0.56f, 0.96f, 0.16f))),
        listOf(Actor("kid_girl_sad", 0.82f, 0.96f, 0.66f)),
        listOf(Actor("kid_boy", 0.16f, 0.96f, 0.66f), Actor("kid_girl", 0.82f, 0.96f, 0.66f), Actor("bouquet", 0.66f, 0.78f, 0.28f), Actor("stone", 0.56f, 0.96f, 0.16f)), listOf(Actor("kid_boy", 0.28f, 0.96f, 0.66f), Actor("kid_girl", 0.7f, 0.96f, 0.66f), Actor("bouquet", 0.5f, 0.9f, 0.26f)),
    ),
}

/** How the people and the things that a card may be brought to are called. */
internal val actorNames = mapOf(
    "mom" to Reading("אי|מא", "ʔˈi|ma"), "guest" to Reading("או|ר|ח", "ʔo|ʁˈe|aχ"), "kid_boy" to Reading("י|לד", "jˈe|led"), "kid_boy_wave" to Reading("י|לד", "jˈe|led"),
    "kid_girl_sad" to Reading("יל|דה", "jal|dˈa"), "kid_friend" to Reading("ח|בר", "χa|vˈeʁ"), "kids" to Reading("י|ל|דים", "je|la|dˈim"), "grandpa" to Reading("ס|בא", "sˈa|ba"),
    "sick_man" to Reading("חו|לה", "χo|lˈe"), "poor_man" to Reading("א|דם ר|עב", "ʔa|dˈam ʁa|ʔˈev"), "tzedaka_box" to Reading("קו|פת צד|קה", "ku|pˈat tsda|kˈa"),
    "chair_kid" to Reading("כי|סא", "ki|sˈe"), "chair_dad" to Reading("ה|כי|סא של א|בא", "ha|ki|sˈe ʃˈel ʔˈa|ba"), "bin_green" to Reading("פח", "pˈaχ"), "tree_green" to Reading("עץ", "ʔˈets"),
)

/** Something that one says about a friend or to a friend. */
internal data class Saying(val reading: Reading, val good: Boolean)

/** Words that harm, by their kind: about somebody, from one to another, and to somebody. */
private val harm = listOf(
    listOf(Reading("הוא ת|מיד מ|א|חר", "hˈu ta|mˈid me|ʔa|χˈeʁ"), Reading("הוא נכ|של ב|מב|חן", "hˈu niχ|ʃˈal ba|miv|χˈan"), Reading("הוא קמ|צן", "hˈu kam|tsˈan"), Reading("ה|ב|גד ש|לו מ|כו|ער", "ha|bˈe|ɡed ʃe|lˈo me|χo|ʔˈaʁ"), Reading("היא לא יו|ד|עת ל|שיר", "hˈi lˈo jo|dˈa|ʔat la|ʃˈiʁ")),
    listOf(Reading("רון צ|חק ע|לי|ך", "ʁˈon tsa|χˈak ʔa|lˈe|χa"), Reading("יו|סי כו|עס ע|לי|ך", "jˈo|si ko|ʔˈes ʔa|lˈe|χa"), Reading("ר|חל סיפ|רה ע|לי|ך", "ʁa|χˈel sip|ʁˈa ʔa|lˈe|χa"), Reading("גד לא רו|צה או|ת|ך", "ɡˈad lˈo ʁo|tsˈe ʔo|te|χˈa"), Reading("ד|ני א|מר ש|א|תה עצ|לן", "dˈa|ni ʔa|mˈaʁ ʃe|ʔa|tˈa ʔats|lˈan")),
    listOf(Reading("אי|זה אף מצ|חיק", "ʔˈej|ze ʔˈaf mats|χˈik"), Reading("א|תה לא יו|ד|ע כלום", "ʔa|tˈa lˈo jo|dˈe|ʔa klˈum"), Reading("לך מ|כאן", "lˈeχ mi|kˈan"), Reading("א|תה ת|מיד מפ|סיד", "ʔa|tˈa ta|mˈid maf|sˈid"), Reading("לא רו|צים או|ת|ך כאן", "lˈo ʁo|tsˈim ʔo|te|χˈa kˈan")),
)
private val kind = listOf(
    Reading("בוא ל|ש|חק", "bˈo le|sa|χˈek"), Reading("כל ה|כ|בוד", "kˈol ha|ka|vˈod"), Reading("א|ני מצ|ט|ער", "ʔa|nˈi mits|ta|ʔˈeʁ"), Reading("תו|דה ש|ע|זר|ת", "to|dˈa ʃe|ʔa|zˈaʁ|ta"), Reading("אפ|שר ל|ע|זור?", "ʔef|ʃˈaʁ la|ʔa|zˈoʁ"),
    Reading("א|תה ח|בר טוב", "ʔa|tˈa χa|vˈeʁ tˈov"), Reading("רו|צה ח|צי?", "ʁo|tsˈe χˈe|tsi"), Reading("סלי|חה", "sli|χˈa"), Reading("בוא, שב אי|תי", "bˈo ʃˈev ʔi|tˈi"), Reading("הצ|לח|ת!", "hits|lˈaχ|ta"),
)

private val inPlace = Reading("ה|כול ב|מ|קום!", "ha|kˈol ba|ma|kˈom")
private val notThere = Reading("לא לשם", "lˈo leʃˈam")
private val namedWallet = Thing(Reading("אר|נק עם שם", "ʔaʁ|nˈak ʔˈim ʃˈem"), "wallet")
private val namedBook = Thing(Reading("ס|פר עם שם", "sˈe|feʁ ʔˈim ʃˈem"), "book")
private val ribbonKey = Thing(Reading("מפ|ת|ח עם ס|רט", "maf|tˈe|aχ ʔˈim sˈe|ʁet"), "key")
private val streetCoin = Thing(Reading("מט|ב|ע ב|ר|חוב", "mat|bˈe|ʔa ba|ʁe|χˈov"), "coin")
private val namedUmbrella = Thing(Reading("מט|רי|יה עם שם", "mit|ʁi|jˈa ʔˈim ʃˈem"), "umbrella")
private val namedBottle = Thing(Reading("בק|בוק עם שם", "bak|bˈuk ʔˈim ʃˈem"), "item_bottle")
private val scattered = Thing(Reading("פי|רות מ|פו|ז|רים", "pe|ʁˈot me|fu|za|ʁˈim"), "orange")
private val signed = listOf(namedWallet, namedBook, ribbonKey, namedUmbrella, namedBottle)
private val streetCandy = Thing(Reading("סו|כר|ייה ב|ר|חוב", "su|kaʁ|jˈa ba|ʁe|χˈov"), "candy")

private val unsigned = listOf(streetCoin, streetCandy, scattered)

private val lostSorting = Sorting(Reading("מ|צ|אנו! מה עו|שים?", "ma|tsˈa|nu mˈa ʔo|sˈim"), "מה שיש בו סימן מכריזים עליו, בבא מציעא כ״א", inPlace, notThere)
private val dutySorting = Sorting(Reading("מי ח|ייב ל|ה|ח|זיר?", "mˈi χa|jˈav le|ha|χa|zˈiʁ"), "בבא מציעא כ״א ול׳, חושן משפט רס״א–רס״ג", inPlace, notThere)
private val honorSorting = Sorting(Reading("כי|בוד או מו|רא?", "ki|bˈud ʔˈo mo|ʁˈa"), "קידושין ל״א, יורה דעה ר״מ", inPlace, notThere)
private val speechSorting = Sorting(Reading("אי|זה די|בור זה?", "ʔˈej|ze di|bˈuʁ zˈe"), "רמב״ם דעות ז׳, בבא מציעא נ״ח", Reading("שומ|רים על ה|ל|שון!", "ʃom|ʁˈim ʔˈal ha|la|ʃˈon"), notThere)
private val tellSorting = Sorting(Reading("ל|ס|פר ל|מו|רה?", "le|sa|pˈeʁ la|mo|ʁˈe"), "חפץ חיים: רק כדי למנוע נזק", inPlace, notThere)

private val wasteSorting = Sorting(Reading("בל תש|חית: מה א|סור?", "bˈal taʃ|χˈit mˈa ʔa|sˈuʁ"), "רמב״ם מלכים ו׳ ח׳–י׳: אסור להשחית לחינם", inPlace, notThere)

private fun sort(sorting: Sorting, places: List<Thing>, cards: List<List<Thing>>, random: Random) = SortRound(sorting, places, cards.flatMapIndexed { i, things -> things.map { it to i } }.shuffled(random))

internal fun lost(random: Random) = sort(lostSorting, listOf(Thing(Reading("מכ|רי|זים", "maχ|ʁi|zˈim"), "megaphone"), Thing(Reading("מו|תר ל|ק|חת", "mu|tˈaʁ la|kˈa|χat"), "hand")), listOf(signed.shuffled(random).take(3), unsigned.shuffled(random).take(2)), random)

internal fun duty(random: Random) = sort(
    dutySorting, listOf(Thing(Reading("ח|יי|בים", "χa|ja|vˈim"), "megaphone"), Thing(Reading("פטו|רים", "ptu|ʁˈim"), "hand")),
    listOf(signed.shuffled(random).take(2), listOf(unsigned.random(random), Thing(Reading("נז|רק ב|כ|וו|נה", "niz|ʁˈak be|χa|va|nˈa"), "bin_green"), Thing(Reading("ז|קן, לא ל|פי כבו|דו", "za|kˈen lˈo le|fˈi kvo|dˈo"), "grandpa"))), random,
)

internal fun honor(random: Random) = sort(
    honorSorting, listOf(Thing(Reading("כי|בוד", "ki|bˈud"), "mom"), Thing(Reading("מו|רא", "mo|ʁˈa"), "chair_dad")),
    listOf(
        listOf(Thing(Reading("מ|גי|שים שתי|יה", "ma|ɡi|ʃˈim ʃti|jˈa")), Thing(Reading("מ|גי|שים או|כל", "ma|ɡi|ʃˈim ʔˈo|χel")), Thing(Reading("עוז|רים לל|בוש מ|עיל", "ʔoz|ʁˈim lil|bˈoʃ me|ʔˈil")), Thing(Reading("מ|ל|ווים או|תם", "me|la|vˈim ʔo|tˈam"))).shuffled(random).take(3),
        listOf(Thing(Reading("לא קור|אים ל|הם בש|מם", "lˈo koʁ|ʔˈim la|hˈem biʃ|mˈam")), Thing(Reading("לא יוש|בים במ|קו|מם", "lˈo joʃ|vˈim bim|ko|mˈam")), Thing(Reading("לא סות|רים או|תם", "lˈo sot|ʁˈim ʔo|tˈam")), Thing(Reading("לא עומ|דים במ|קו|מם", "lˈo ʔom|dˈim bim|ko|mˈam"))).shuffled(random).take(3),
    ), random,
)

internal fun speech(random: Random) = sort(
    speechSorting, listOf(Thing(Reading("ל|שון ה|רע", "la|ʃˈon ha|ʁˈa")), Thing(Reading("ר|כי|לות", "ʁe|χi|lˈut")), Thing(Reading("או|נ|את דב|רים", "ʔo|na|ʔˈat dva|ʁˈim"))), harm.map { words -> words.shuffled(random).take(2).map { Thing(it) } }, random,
)

internal fun telling(random: Random) = sort(
    tellSorting, listOf(Thing(Reading("מ|ספ|רים", "me|sap|ʁˈim"), "megaphone"), Thing(Reading("לא מ|ספ|רים", "lˈo me|sap|ʁˈim"), "hush")),
    listOf(
        listOf(Thing(Reading("מ|צי|קים ל|י|לד", "me|tsi|kˈim le|jˈe|led")), Thing(Reading("י|לד ב|ס|כ|נה", "jˈe|led be|sa|ka|nˈa")), Thing(Reading("מי|ש|הו רו|צה ל|ה|זיק", "mˈi|ʃe|hu ʁo|tsˈe le|ha|zˈik")), Thing(Reading("מח|רי|מים יל|דה", "maχ|ʁi|mˈim jal|dˈa"))).shuffled(random).take(3),
        listOf(Thing(Reading("הוא קי|בל צי|ון נ|מוך", "hˈu ki|bˈel tsi|jˈun na|mˈuχ")), Thing(Reading("היא בכ|תה את|מול", "hˈi baχ|tˈa ʔet|mˈol")), Thing(Reading("ה|ח|דר ש|לו מ|בול|גן", "ha|χˈe|deʁ ʃe|lˈo me|vul|ɡˈan")), Thing(Reading("הוא ש|כח כ|ריך", "hˈu ʃa|χˈaχ ka|ʁˈiχ"))).shuffled(random).take(3),
    ), random,
)

/** What may be cut, torn or thrown away, and what is wasted for nothing. */
internal fun waste(random: Random) = sort(
    wasteSorting, listOf(Thing(Reading("א|סור", "ʔa|sˈuʁ"), "sign_bad"), Thing(Reading("מו|תר", "mu|tˈaʁ"), "sign_ok")),
    listOf(
        listOf(Thing(Reading("לז|רוק או|כל טוב", "liz|ʁˈok ʔˈo|χel tˈov"), "bread"), Thing(Reading("לק|רו|ע ב|גד", "lik|ʁˈo|a bˈe|ɡed"), "pants"), Thing(Reading("לש|בור כ|לים ב|כ|עס", "liʃ|bˈoʁ ke|lˈim be|χˈa|ʔas"), "shards"), Thing(Reading("לכ|רות עץ פרי", "liχ|ʁˈot ʔˈets pʁˈi"), "tree_green")).shuffled(random).take(3),
        listOf(Thing(Reading("לג|זום ע|נ|פים", "liɡ|zˈom ʔa|na|fˈim"), "branches"), Thing(Reading("לכ|רות עץ סרק", "liχ|ʁˈot ʔˈets sʁˈak"), "tree_bare"), Thing(Reading("לז|רוק או|כל מ|קול|קל", "liz|ʁˈok ʔˈo|χel me|kul|kˈal"), "peel")).shuffled(random).take(2),
    ), random,
)

private val keeperSorting = Sorting(Reading("מי מ|ש|לם?", "mˈi me|ʃa|lˈem"), "ארבעה שומרים, בבא מציעא ז׳ ח׳. הפטור נשבע", inPlace, notThere)

/** Who watched over a thing of somebody else, and what happened to it. */
internal fun keepers(random: Random) = sort(
    keeperSorting, listOf(Thing(Reading("מ|ש|לם", "me|ʃa|lˈem"), "coin"), Thing(Reading("פ|טור", "pa|tˈuʁ"), "hand")),
    listOf(
        listOf(Thing(Reading("שו|אל, נג|נב", "ʃo|ʔˈel niɡ|nˈav")), Thing(Reading("שו|אל, או|נס", "ʃo|ʔˈel ʔˈo|nes")), Thing(Reading("שו|מר ש|כר, א|בד", "ʃo|mˈeʁ sa|χˈaʁ ʔa|vˈad")), Thing(Reading("שו|כר, נג|נב", "so|χˈeʁ niɡ|nˈav"))).shuffled(random).take(3),
        listOf(Thing(Reading("שו|מר חי|נם, נג|נב", "ʃo|mˈeʁ χi|nˈam niɡ|nˈav")), Thing(Reading("שו|מר ש|כר, או|נס", "ʃo|mˈeʁ sa|χˈaʁ ʔˈo|nes")), Thing(Reading("שו|מר חי|נם, א|בד", "ʃo|mˈeʁ χi|nˈam ʔa|vˈad"))).shuffled(random).take(2),
    ), random,
)

/** Stories with one thing to carry to one place that is easy to see. */
private val simple = listOf(Story.TEDDY, Story.BAGS, Story.GUEST, Story.CHARITY, Story.SHARE, Story.SICK, Story.HUNGRY, Story.COLD, Story.RAIN, Story.HURT, Story.SORRY)

internal fun friendsRounds(level: Difficulty, random: Random): List<Challenge> = when (level) {
    Difficulty.BABY -> simple.shuffled(random).take(4).map(::StoryRound)
    Difficulty.LITTLE -> ((Story.entries - simple.toSet()).shuffled(random).take(3) + simple.shuffled(random).take(2)).shuffled(random).map(::StoryRound)
    Difficulty.BIG -> {
        val bad = harm.flatten().shuffled(random)
        val good = kind.shuffled(random)
        fun talk(from: Int) = TalkRound((bad.drop(from).take(3).map { Saying(it, false) } + good.drop(from).take(3).map { Saying(it, true) }).shuffled(random))
        listOf(lost(random), talk(0), honor(random), talk(3))
    }
    Difficulty.TEEN -> listOf(LadderRound.deal(random)) + listOf(::speech, ::waste, ::duty, ::telling, ::keepers).shuffled(random).take(4).map { it(random) }
}
