package com.doradsoft.ulpan.roots

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.plus
import kotlin.random.Random

/** The names of the letters. Keep everything here in sync with SwiftUI. */
internal val letterNames = mapOf(
    'כ' to Reading("כ״ף", "kˈaf"),
    'ת' to Reading("תי״ו", "tˈav"),
    'ב' to Reading("בי״ת", "bˈet"),
    'ש' to Reading("שי״ן", "ʃˈin"),
    'מ' to Reading("מ״ם", "mˈem"),
    'ר' to Reading("רי״ש", "ʁˈeʃ"),
    'ל' to Reading("ל|מ״ד", "lˈa|med"),
    'ד' to Reading("ד|ל״ת", "dˈa|let"),
    'ק' to Reading("קו״ף", "kˈuf"),
    'ס' to Reading("ס|מ״ך", "sˈa|meχ"),
    'פ' to Reading("פ״א", "pˈe"),
    'ח' to Reading("חי״ת", "χˈet"),
    'ז' to Reading("ז|י״ן", "zˈa|jin"),
    'נ' to Reading("נו״ן", "nˈun"),
    'י' to Reading("יו״ד", "jˈod"),
    'ו' to Reading("וי״ו", "vˈav"),
    'ג' to Reading("גי|מ״ל", "ɡˈi|mel"),
    'ע' to Reading("ע|י״ן", "ʔˈa|jin"),
)

/** A word whose letters lead to the root. Every character of [pattern] is the place of that letter in the root, or a dash. */
internal data class Opening(val word: Reading, val pattern: String) {
    fun place(letter: Int) = pattern[letter].digitToIntOrNull()
}

/**
 * A root with words of its family, and strays that look like them but come from other roots. A [deep] root loses a letter in some of
 * its words, or has four letters. When a letter is missing in the first of the [openings], the second one shows it.
 */
internal data class Root(val letters: String, val deep: Boolean, val openings: List<Opening>, val family: List<Reading>, val strays: List<Reading>) {
    val reading get() = letters.map { letterNames.getValue(it) }.reduce(Reading::plus)

    /** How a letter looks in its place. The last one gets its final form. */
    fun shape(place: Int) = letters[place].let { if (place == letters.lastIndex) mapOf('נ' to 'ן', 'מ' to 'ם').getOrDefault(it, it) else it }.toString()
}

// The roots follow the Academy of the Hebrew Language.
internal val roots = listOf(
    Root(
        "כתב", false,
        listOf(Opening(Reading("מכ|תב", "miχ|tˈav"), "-012")),
        listOf(Reading("כתי|בה", "kti|vˈa"), Reading("כתו|בת", "ktˈo|vet"), Reading("מכ|ת|בה", "miχ|ta|vˈa")), listOf(Reading("כו|בע", "kˈo|va"), Reading("כ|תף", "ka|tˈef")),
    ),
    Root(
        "שמר", false,
        listOf(Opening(Reading("מש|מ|רת", "miʃ|mˈe|ʁet"), "-012-")),
        listOf(Reading("שו|מר", "ʃo|mˈeʁ"), Reading("שמי|רה", "ʃmi|ʁˈa"), Reading("שמו|רה", "ʃmu|ʁˈa")), listOf(Reading("ש|מש", "ʃˈe|meʃ"), Reading("מר|אה", "maʁ|ʔˈa")),
    ),
    Root(
        "למד", false,
        listOf(Opening(Reading("תל|מיד", "tal|mˈid"), "-01-2")),
        listOf(Reading("לי|מוד", "li|mˈud"), Reading("למי|דה", "lemi|dˈa"), Reading("תל|מוד", "tal|mˈud")), listOf(Reading("מ|לך", "mˈe|leχ"), Reading("ל|חם", "lˈe|χem")),
    ),
    Root(
        "קדש", false,
        listOf(Opening(Reading("מק|דש", "mik|dˈaʃ"), "-012")),
        listOf(Reading("ק|דוש", "ka|dˈoʃ"), Reading("קי|דוש", "ki|dˈuʃ"), Reading("קדו|שה", "kdu|ʃˈa")), listOf(Reading("ק|שת", "kˈe|ʃet"), Reading("ד|שא", "dˈe|ʃe")),
    ),
    Root(
        "ספר", false,
        listOf(Opening(Reading("ספ|רי|יה", "sif|ʁi|jˈa"), "012---")),
        listOf(Reading("סי|פור", "si|pˈuʁ"), Reading("סו|פר", "so|fˈeʁ"), Reading("ספ|רן", "saf|ʁˈan")), listOf(Reading("רו|פא", "ʁo|fˈe"), Reading("פרס", "pʁˈas")),
    ),
    Root(
        "שחק", false,
        listOf(Opening(Reading("מש|חק", "mis|χˈak"), "-012")),
        listOf(Reading("שח|קן", "saχ|kˈan"), Reading("ל|ש|חק", "le|sa|χˈek"), Reading("מש|ח|קים", "mis|χa|kˈim")), listOf(Reading("שוק", "ʃˈuk"), Reading("חו|שך", "χˈo|ʃeχ")),
    ),
    Root(
        "חשב", false,
        listOf(Opening(Reading("מח|שב", "maχ|ʃˈev"), "-012")),
        listOf(Reading("חש|בון", "χeʃ|bˈon"), Reading("מח|ש|בה", "maχ|ʃa|vˈa"), Reading("ח|שוב", "χa|ʃˈuv")), listOf(Reading("ש|בת", "ʃa|bˈat"), Reading("ח|בל", "χˈe|vel")),
    ),
    Root(
        "זכר", false,
        listOf(Opening(Reading("זי|כ|רון", "zi|ka|ʁˈon"), "0-12--")),
        listOf(Reading("מז|כ|רת", "maz|kˈe|ʁet"), Reading("אז|כ|רה", "ʔaz|ka|ʁˈa"), Reading("תז|כו|רת", "tiz|kˈo|ʁet")), listOf(Reading("זכו|כית", "zχu|χˈit"), Reading("כ|רית", "ka|ʁˈit")),
    ),
    Root(
        "גדל", false,
        listOf(Opening(Reading("מג|דל", "miɡ|dˈal"), "-012")),
        listOf(Reading("ג|דול", "ɡa|dˈol"), Reading("גדי|לה", "ɡdi|lˈa"), Reading("הג|ד|לה", "haɡ|da|lˈa")), listOf(Reading("ד|גל", "dˈe|ɡel"), Reading("גלי|דה", "ɡli|dˈa")),
    ),
    Root(
        "חבר", false,
        listOf(Opening(Reading("מח|ב|רת", "maχ|bˈe|ʁet"), "-012-")),
        listOf(Reading("ח|בר", "χa|vˈeʁ"), Reading("חי|בור", "χi|bˈuʁ"), Reading("חב|רה", "χev|ʁˈa")), listOf(Reading("ב|חור", "ba|χˈuʁ"), Reading("ח|רב", "χˈe|ʁev")),
    ),
    Root(
        "פתח", false,
        listOf(Opening(Reading("מפ|ת|ח", "maf|tˈe|aχ"), "-012")),
        listOf(Reading("פתי|חה", "pti|χˈa"), Reading("פ|תו|ח", "pa|tˈu|aχ"), Reading("לפ|תו|ח", "lif|tˈo|aχ")), listOf(Reading("ת|פו|ח", "ta|pˈu|aχ"), Reading("פ|חות", "pa|χˈot")),
    ),
    Root(
        "בשל", false,
        listOf(Opening(Reading("תב|שיל", "tav|ʃˈil"), "-01-2")),
        listOf(Reading("בי|שול", "bi|ʃˈul"), Reading("ל|ב|של", "le|va|ʃˈel"), Reading("מ|ב|ש|לת", "me|va|ʃˈe|let")), listOf(Reading("שביל", "ʃvˈil"), Reading("ל|בוש", "le|vˈuʃ")),
    ),
    Root(
        "סדר", false,
        listOf(Opening(Reading("סי|דור", "si|dˈuʁ"), "0-1-2")),
        listOf(Reading("ס|דר", "sˈe|deʁ"), Reading("מ|סו|דר", "me|su|dˈaʁ"), Reading("ל|ס|דר", "le|sa|dˈeʁ")), listOf(Reading("ס|רט", "sˈe|ʁet"), Reading("ד|רך", "dˈe|ʁeχ")),
    ),
    Root(
        "רקד", false,
        listOf(Opening(Reading("רי|קוד", "ʁi|kˈud"), "0-1-2")),
        listOf(Reading("רק|דן", "ʁak|dˈan"), Reading("לר|קוד", "liʁ|kˈod"), Reading("רוק|דים", "ʁok|dˈim")), listOf(Reading("ק|רוב", "ka|ʁˈov"), Reading("י|רוק", "ja|ʁˈok")),
    ),
    Root(
        "עבד", false,
        listOf(Opening(Reading("מע|ב|דה", "maʔ|ba|dˈa"), "-012-")),
        listOf(Reading("ע|בו|דה", "ʔa|vo|dˈa"), Reading("עו|בד", "ʔo|vˈed"), Reading("עי|בוד", "ʔi|bˈud")), listOf(Reading("ב|גד", "bˈe|ɡed"), Reading("ע|רב", "ʔˈe|ʁev")),
    ),
    Root(
        "נתנ", true,
        listOf(Opening(Reading("מ|ת|נה", "ma|ta|nˈa"), "-12-"), Opening(Reading("נתי|נה", "nti|nˈa"), "01-2-")),
        listOf(Reading("נו|תן", "no|tˈen"), Reading("מ|תן", "ma|tˈan"), Reading("נ|תון", "na|tˈun")), listOf(Reading("ת|נור", "ta|nˈuʁ"), Reading("ני|תו|ח", "ni|tˈu|aχ")),
    ),
    Root(
        "ישב", true,
        listOf(Opening(Reading("מו|שב", "mo|ʃˈav"), "--12"), Opening(Reading("י|שי|בה", "je|ʃi|vˈa"), "01-2-")),
        listOf(Reading("יו|שב", "jo|ʃˈev"), Reading("תו|שב", "to|ʃˈav"), Reading("מו|ש|בה", "mo|ʃa|vˈa")), listOf(Reading("ש|בת", "ʃa|bˈat"), Reading("ח|שוב", "χa|ʃˈuv")),
    ),
    Root(
        "נפל", true,
        listOf(Opening(Reading("מ|פל", "ma|pˈal"), "-12"), Opening(Reading("נפי|לה", "nefi|lˈa"), "01-2-")),
        listOf(Reading("נו|פל", "no|fˈel"), Reading("מ|פו|לת", "ma|pˈo|let"), Reading("ה|פיל", "hi|pˈil")), listOf(Reading("תפי|לה", "tfi|lˈa"), Reading("פ|לא", "pˈe|le")),
    ),
    Root(
        "נסע", true,
        listOf(Opening(Reading("מ|סע", "ma|sˈa"), "-12"), Opening(Reading("נסי|עה", "nesi|ʔˈa"), "01-2-")),
        listOf(Reading("נו|ס|ע", "no|sˈe|a"), Reading("הס|עה", "hasa|ʔˈa"), Reading("ל|הסי|ע", "le|hasˈi|a")), listOf(Reading("מס|ע|דה", "mis|ʔa|dˈa"), Reading("ע|סק", "ʔˈe|sek")),
    ),
    Root(
        "שוב", true,
        listOf(Opening(Reading("תשו|בה", "tʃu|vˈa"), "-012-")),
        listOf(Reading("ל|שוב", "la|ʃˈuv"), Reading("שי|בה", "ʃi|vˈa"), Reading("ה|ש|בה", "ha|ʃa|vˈa")), listOf(Reading("ח|שוב", "χa|ʃˈuv"), Reading("ש|בט", "ʃˈe|vet")),
    ),
    Root(
        "בני", true,
        listOf(Opening(Reading("בנ|יין", "bin|jˈan"), "0122-")),
        listOf(Reading("מב|נה", "miv|nˈe"), Reading("ב|נאי", "ba|nˈaj"), Reading("בני|יה", "bni|jˈa")), listOf(Reading("ה|ב|נה", "ha|va|nˈa"), Reading("ב|נ|נה", "ba|nˈa|na")),
    ),
    Root(
        "תרגמ", true,
        listOf(Opening(Reading("תר|גום", "taʁ|ɡˈum"), "012-3")),
        listOf(Reading("מ|תר|גם", "me|taʁ|ɡˈem"), Reading("מ|תור|גם", "me|tuʁ|ɡˈam"), Reading("תר|גו|מון", "taʁ|ɡu|mˈon")), listOf(Reading("תר|גיל", "taʁ|ɡˈil"), Reading("גרם", "ɡʁˈam")),
    ),
    Root(
        "פרסמ", true,
        listOf(Opening(Reading("פר|סום", "piʁ|sˈum"), "012-3")),
        listOf(Reading("מ|פר|סם", "me|faʁ|sˈem"), Reading("מ|פור|סם", "me|fuʁ|sˈam"), Reading("פר|סו|מת", "piʁ|sˈo|met")), listOf(Reading("פרו|סה", "pʁu|sˈa"), Reading("סי|פור", "si|pˈuʁ")),
    ),
    Root(
        "כלכל", true,
        listOf(Opening(Reading("כל|כ|לה", "kal|ka|lˈa"), "0123-")),
        listOf(Reading("כל|כ|לן", "kal|ke|lˈan"), Reading("כל|כ|לי", "kal|ka|lˈi"), Reading("ל|כל|כל", "le|χal|kˈel")), listOf(Reading("כלי", "klˈi"), Reading("או|כל", "ʔˈo|χel")),
    ),
)

/** The seven patterns of verbs. Their name, בניינים, also means buildings. */
internal enum class Binyan(val reading: Reading, val verbs: List<Reading>) {
    PAAL(Reading("פ|על", "pa|ʔˈal"), listOf(Reading("ש|מר", "ʃa|mˈaʁ"), Reading("כ|תב", "ka|tˈav"), Reading("ל|מד", "la|mˈad"))),
    NIFAL(Reading("נפ|על", "nif|ʔˈal"), listOf(Reading("נש|מר", "niʃ|mˈaʁ"), Reading("נכ|תב", "niχ|tˈav"), Reading("נכ|נס", "niχ|nˈas"))),
    PIEL(Reading("פי|על", "pi|ʔˈel"), listOf(Reading("לי|מד", "li|mˈed"), Reading("סי|פר", "si|pˈeʁ"), Reading("די|בר", "di|bˈeʁ"))),
    PUAL(Reading("פו|על", "pu|ʔˈal"), listOf(Reading("בו|של", "bu|ʃˈal"), Reading("שו|פץ", "ʃu|pˈats"), Reading("צו|לם", "tsu|lˈam"))),
    HIFIL(Reading("הפ|עיל", "hif|ʔˈil"), listOf(Reading("הכ|תיב", "hiχ|tˈiv"), Reading("הז|כיר", "hiz|kˈiʁ"), Reading("הד|ליק", "hid|lˈik"))),
    HUFAL(Reading("הופ|על", "huf|ʔˈal"), listOf(Reading("הוכ|תב", "huχ|tˈav"), Reading("הוז|כר", "huz|kˈaʁ"), Reading("הוד|לק", "hud|lˈak"))),
    HITPAEL(Reading("הת|פ|על", "hit|pa|ʔˈel"), listOf(Reading("הת|כ|תב", "hit|ka|tˈev"), Reading("הת|ל|בש", "hit|la|bˈeʃ"), Reading("הת|ק|דש", "hit|ka|dˈeʃ"))),
}

internal fun rootRounds(level: Difficulty, random: Random): List<Challenge> {
    val some = roots.filter { it.deep == (level == Difficulty.TEEN) }.shuffled(random)
    if (level != Difficulty.TEEN) return some.take(4).map { TreeRound(it, random) }
    // A root that loses a letter opens, and one of four letters comes in every game.
    val (long, short) = some.partition { it.letters.length == 4 }
    return listOf(TreeRound(short[0], random), StreetRound(random), TreeRound(long[0], random), TreeRound(short[1], random), StreetRound(random))
}
