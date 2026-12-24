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
}

/** Something that one says about a friend or to a friend. */
internal data class Saying(val reading: Reading, val good: Boolean)

private val harm = listOf(
    Reading("הוא ת|מיד מ|א|חר", "hˈu ta|mˈid me|ʔa|χˈeʁ"), Reading("הוא נכ|של ב|מב|חן", "hˈu niχ|ʃˈal ba|miv|χˈan"), Reading("רון צ|חק ע|לי|ך", "ʁˈon tsa|χˈak ʔa|lˈe|χa"),
    Reading("יו|סי כו|עס ע|לי|ך", "jˈo|si ko|ʔˈes ʔa|lˈe|χa"), Reading("אי|זה אף מצ|חיק", "ʔˈej|ze ʔˈaf mats|χˈik"), Reading("א|תה לא יו|ד|ע כלום", "ʔa|tˈa lˈo jo|dˈe|ʔa klˈum"),
)
private val kind = listOf(
    Reading("בוא ל|ש|חק", "bˈo le|sa|χˈek"), Reading("כל ה|כ|בוד", "kˈol ha|ka|vˈod"), Reading("א|ני מצ|ט|ער", "ʔa|nˈi mits|ta|ʔˈeʁ"), Reading("תו|דה ש|ע|זר|ת", "to|dˈa ʃe|ʔa|zˈaʁ|ta"), Reading("אפ|שר ל|ע|זור?", "ʔef|ʃˈaʁ la|ʔa|zˈoʁ"),
)

private val inPlace = Reading("ה|כול ב|מ|קום!", "ha|kˈol ba|ma|kˈom")
private val notThere = Reading("לא לשם", "lˈo leʃˈam")
private val namedWallet = Thing(Reading("אר|נק עם שם", "ʔaʁ|nˈak ʔˈim ʃˈem"), "wallet")
private val namedBook = Thing(Reading("ס|פר עם שם", "sˈe|feʁ ʔˈim ʃˈem"), "book")
private val ribbonKey = Thing(Reading("מפ|ת|ח עם ס|רט", "maf|tˈe|aχ ʔˈim sˈe|ʁet"), "key")
private val streetCoin = Thing(Reading("מט|ב|ע ב|ר|חוב", "mat|bˈe|ʔa ba|ʁe|χˈov"), "coin")
private val streetCandy = Thing(Reading("סו|כר|ייה ב|ר|חוב", "su|kaʁ|jˈa ba|ʁe|χˈov"), "candy")

private val lostSorting = Sorting(Reading("מ|צ|אנו! מה עו|שים?", "ma|tsˈa|nu mˈa ʔo|sˈim"), "מה שיש בו סימן מכריזים עליו, בבא מציעא כ״א", inPlace, notThere)
private val dutySorting = Sorting(Reading("מי ח|ייב ל|ה|ח|זיר?", "mˈi χa|jˈav le|ha|χa|zˈiʁ"), "בבא מציעא כ״א ול׳, חושן משפט רס״א–רס״ג", inPlace, notThere)
private val honorSorting = Sorting(Reading("כי|בוד או מו|רא?", "ki|bˈud ʔˈo mo|ʁˈa"), "קידושין ל״א: איזהו מורא ואיזהו כיבוד", inPlace, notThere)
private val speechSorting = Sorting(Reading("אי|זה די|בור זה?", "ʔˈej|ze di|bˈuʁ zˈe"), "רמב״ם דעות ז׳, בבא מציעא נ״ח", Reading("שומ|רים על ה|ל|שון!", "ʃom|ʁˈim ʔˈal ha|la|ʃˈon"), notThere)
private val tellSorting = Sorting(Reading("ל|ס|פר ל|מו|רה?", "le|sa|pˈeʁ la|mo|ʁˈe"), "חפץ חיים: רק כדי למנוע נזק", inPlace, notThere)

private val wasteSorting = Sorting(Reading("בל תש|חית: מה א|סור?", "bˈal taʃ|χˈit mˈa ʔa|sˈuʁ"), "רמב״ם מלכים ו׳ ח׳–י׳: אסור להשחית לחינם", inPlace, notThere)

private fun sort(sorting: Sorting, places: List<Thing>, cards: List<List<Thing>>, random: Random) = SortRound(sorting, places, cards.flatMapIndexed { i, things -> things.map { it to i } }.shuffled(random))

internal fun lost(random: Random) = sort(lostSorting, listOf(Thing(Reading("מכ|רי|זים", "maχ|ʁi|zˈim"), "megaphone"), Thing(Reading("מו|תר ל|ק|חת", "mu|tˈaʁ la|kˈa|χat"), "hand")), listOf(listOf(namedWallet, namedBook, ribbonKey), listOf(streetCoin, streetCandy)), random)

internal fun duty(random: Random) = sort(
    dutySorting, listOf(Thing(Reading("ח|יי|בים", "χa|ja|vˈim"), "megaphone"), Thing(Reading("פטו|רים", "ptu|ʁˈim"), "hand")),
    listOf(listOf(namedWallet, ribbonKey).shuffled(random), listOf(streetCoin, Thing(Reading("נז|רק ב|כ|וו|נה", "niz|ʁˈak be|χa|va|nˈa"), "bin_green"), Thing(Reading("ז|קן, לא ל|פי כבו|דו", "za|kˈen lˈo le|fˈi kvo|dˈo"), "grandpa"))), random,
)

internal fun honor(random: Random) = sort(
    honorSorting, listOf(Thing(Reading("כי|בוד", "ki|bˈud"), "mom"), Thing(Reading("מו|רא", "mo|ʁˈa"), "chair_dad")),
    listOf(
        listOf(Thing(Reading("מ|גי|שים או|כל", "ma|ɡi|ʃˈim ʔˈo|χel")), Thing(Reading("עוז|רים לל|בוש מ|עיל", "ʔoz|ʁˈim lil|bˈoʃ me|ʔˈil")), Thing(Reading("מ|ל|ווים או|תם", "me|la|vˈim ʔo|tˈam"))),
        listOf(Thing(Reading("לא יוש|בים במ|קו|מם", "lˈo joʃ|vˈim bim|ko|mˈam")), Thing(Reading("לא סות|רים או|תם", "lˈo sot|ʁˈim ʔo|tˈam")), Thing(Reading("לא עומ|דים במ|קו|מם", "lˈo ʔom|dˈim bim|ko|mˈam"))),
    ), random,
)

internal fun speech(random: Random) = sort(
    speechSorting, listOf(Thing(Reading("ל|שון ה|רע", "la|ʃˈon ha|ʁˈa")), Thing(Reading("ר|כי|לות", "ʁe|χi|lˈut")), Thing(Reading("או|נ|את דב|רים", "ʔo|na|ʔˈat dva|ʁˈim"))), harm.chunked(2).map { pair -> pair.map { Thing(it) } }, random,
)

internal fun telling(random: Random) = sort(
    tellSorting, listOf(Thing(Reading("מ|ספ|רים", "me|sap|ʁˈim"), "megaphone"), Thing(Reading("לא מ|ספ|רים", "lˈo me|sap|ʁˈim"), "hush")),
    listOf(
        listOf(Thing(Reading("מ|צי|קים ל|י|לד", "me|tsi|kˈim le|jˈe|led")), Thing(Reading("י|לד ב|ס|כ|נה", "jˈe|led be|sa|ka|nˈa")), Thing(Reading("מי|ש|הו רו|צה ל|ה|זיק", "mˈi|ʃe|hu ʁo|tsˈe le|ha|zˈik"))),
        listOf(Thing(Reading("הוא קי|בל צי|ון נ|מוך", "hˈu ki|bˈel tsi|jˈun na|mˈuχ")), Thing(Reading("היא בכ|תה את|מול", "hˈi baχ|tˈa ʔet|mˈol")), Thing(Reading("ה|ח|דר ש|לו מ|בול|גן", "ha|χˈe|deʁ ʃe|lˈo me|vul|ɡˈan"))),
    ), random,
)

/** What may be cut, torn or thrown away, and what is wasted for nothing. */
internal fun waste(random: Random) = sort(
    wasteSorting, listOf(Thing(Reading("א|סור", "ʔa|sˈuʁ"), "sign_bad"), Thing(Reading("מו|תר", "mu|tˈaʁ"), "sign_ok")),
    listOf(
        listOf(Thing(Reading("לז|רוק או|כל טוב", "liz|ʁˈok ʔˈo|χel tˈov"), "bread"), Thing(Reading("לק|רו|ע ב|גד", "lik|ʁˈo|a bˈe|ɡed"), "pants"), Thing(Reading("לש|בור כ|לים ב|כ|עס", "liʃ|bˈoʁ ke|lˈim be|χˈa|ʔas"), "shards")),
        listOf(Thing(Reading("לג|זום ע|נ|פים", "liɡ|zˈom ʔa|na|fˈim"), "branches"), Thing(Reading("לכ|רות עץ סרק", "liχ|ʁˈot ʔˈets sʁˈak"), "tree_bare")),
    ), random,
)

internal fun friendsRounds(level: Difficulty, random: Random): List<Challenge> = when (level) {
    Difficulty.BABY -> listOf(Story.TEDDY, Story.BAGS, Story.GUEST, Story.CHARITY).shuffled(random).take(3).map(::StoryRound)
    Difficulty.LITTLE -> (listOf(Story.BUS, Story.CHAIR) + listOf(Story.TEDDY, Story.BAGS, Story.GUEST, Story.CHARITY).shuffled(random).take(2)).shuffled(random).map(::StoryRound)
    Difficulty.BIG -> {
        val bad = harm.shuffled(random)
        val good = kind.shuffled(random)
        fun talk(from: Int) = TalkRound((bad.drop(from).take(3).map { Saying(it, false) } + good.drop(from / 3 * 2).take(3).map { Saying(it, true) }).shuffled(random))
        listOf(lost(random), talk(0), honor(random), talk(3))
    }
    Difficulty.TEEN -> listOf(LadderRound.deal(random), speech(random), waste(random), duty(random), telling(random))
}
