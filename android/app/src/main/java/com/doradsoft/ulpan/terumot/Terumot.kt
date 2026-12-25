package com.doradsoft.ulpan.terumot

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

/** Who gets a gift, or where it is eaten. */
internal enum class Taker(val picture: String, val reading: Reading) {
    KOHEN("kohen", Reading("כו|הן", "ko|hˈen")),
    LEVI("levi", Reading("ל|וי", "le|vˈi")),
    POOR("poor_man", Reading("ע|ני", "ʔa|nˈi")),
    JERUSALEM("jerusalem", Reading("י|רו|ש|ל|ים", "je|ʁu|ʃa|lˈa|jim")),
}

/** The gifts from a harvest of the Land of Israel, in the order of their separation. [size] is their part of about a hundred fruits. */
internal enum class Gift(val reading: Reading, val taker: Taker, val size: Int) {
    TERUMAH(Reading("תרו|מה גדו|לה", "tʁu|mˈa ɡdo|lˈa"), Taker.KOHEN, 2),
    FIRST(Reading("מ|ע|שר רא|שון", "ma|ʔa|sˈeʁ ʁi|ʃˈon"), Taker.LEVI, 10),
    OF_FIRST(Reading("תרו|מת מ|ע|שר", "tʁu|mˈat ma|ʔa|sˈeʁ"), Taker.KOHEN, 1),
    SECOND(Reading("מ|ע|שר ש|ני", "ma|ʔa|sˈeʁ ʃe|nˈi"), Taker.JERUSALEM, 9),
    POOR(Reading("מ|ע|שר ע|ני", "ma|ʔa|sˈeʁ ʔa|nˈi"), Taker.POOR, 9),
}

/** What a year of the seven asks for after the first tithe. */
internal enum class Kind(val picture: String, val reading: Reading, val color: Long) {
    SECOND("jerusalem", Gift.SECOND.reading, 0xFFE3B04B),
    POOR("poor_man", Gift.POOR.reading, 0xFF5AA469),
    FREE("sprout", Reading("שמי|טה: הפ|קר", "ʃmi|tˈa hef|kˈeʁ"), 0xFF8E7CC3),
}

/** The seven years. */
internal enum class Year(val letter: String, val reading: Reading, val kind: Kind) {
    ONE("א׳", Reading("ש|נה רא|שו|נה", "ʃa|nˈa ʁi|ʃo|nˈa"), Kind.SECOND),
    TWO("ב׳", Reading("ש|נה שני|יה", "ʃa|nˈa ʃni|jˈa"), Kind.SECOND),
    THREE("ג׳", Reading("ש|נה שלי|שית", "ʃa|nˈa ʃli|ʃˈit"), Kind.POOR),
    FOUR("ד׳", Reading("ש|נה ר|בי|עית", "ʃa|nˈa ʁe|vi|ʔˈit"), Kind.SECOND),
    FIVE("ה׳", Reading("ש|נה ח|מי|שית", "ʃa|nˈa χa|mi|ʃˈit"), Kind.SECOND),
    SIX("ו׳", Reading("ש|נה שי|שית", "ʃa|nˈa ʃi|ʃˈit"), Kind.POOR),
    SEVEN("ז׳", Reading("ש|נה שבי|עית", "ʃa|nˈa ʃvi|ʔˈit"), Kind.FREE),
}

/** One pile of [total] fruits, of which [need] go to the [taker]. */
internal class Share(val total: Int, val need: Int, val name: Reading, val part: Reading, val taker: Taker)

private val oneOfTen = Reading("א|חד מ|ע|ש|רה", "ʔe|χˈad me|ʔa|sa|ʁˈa")
private fun first(total: Int) = Share(total, total / 10, Gift.FIRST.reading, oneOfTen, Taker.LEVI)

/** What the sages measured for a generous, a middling and a grudging eye. */
internal val eyes = listOf(
    Share(120, 3, Reading("ע|ין י|פה", "ʔˈa|jin ja|fˈa"), Reading("א|חד מ|אר|ב|עים", "ʔe|χˈad me|ʔaʁ|ba|ʔˈim"), Taker.KOHEN),
    Share(100, 2, Reading("ע|ין בי|נו|נית", "ʔˈa|jin be|no|nˈit"), Reading("א|חד מ|ח|מי|שים", "ʔe|χˈad me|χa|mi|ʃˈim"), Taker.KOHEN),
    Share(120, 2, Reading("ע|ין ר|עה", "ʔˈa|jin ʁa|ʔˈa"), Reading("א|חד מ|שי|שים", "ʔe|χˈad mi|ʃi|ʃˈim"), Taker.KOHEN),
)

/** What is done today in a kitchen. */
internal enum class Deed(val picture: String, val reading: Reading) {
    CUT("kitchen_knife", Reading("חות|כים יו|תר מ|מ|אית", "χot|χˈim jo|tˈeʁ mi|me|ʔˈit")),
    BLESS("siddur", Reading("ב|ר|כה", "be|ʁa|χˈa")),
    SAY("notebook", Reading("נו|סח ה|הפ|ר|שה", "nˈo|saχ ha|haf|ʁa|ʃˈa")),
    REDEEM("coin", Reading("פו|דים על מט|ב|ע", "po|dˈim ʔˈal mat|bˈe|a")),
    GIVE("poor_man", Reading("נות|נים ל|ע|ני", "not|nˈim le|ʔa|nˈi")),
    WRAP("wrapped", Reading("עוט|פים ב|כ|בוד", "ʔot|fˈim be|χa|vˈod")),
}

/** A basket in the kitchen: the year, and whether anything was already separated. An [extra] deed does not belong to it, for the [reason]. */
internal enum class Basket(val title: Reading, val poor: Boolean, val deeds: List<Deed>, val extra: Deed, val reason: Reading) {
    SURE_SECOND(Reading("ט|בל ו|דאי, ש|נה רא|שו|נה", "tˈe|vel va|dˈaj ʃa|nˈa ʁi|ʃo|nˈa"), false, listOf(Deed.CUT, Deed.BLESS, Deed.SAY, Deed.REDEEM, Deed.WRAP), Deed.GIVE, Reading("ה|ש|נה מ|ע|שר ש|ני", "ha|ʃa|nˈa ma|ʔa|sˈeʁ ʃe|nˈi")),
    SURE_POOR(Reading("ט|בל ו|דאי, ש|נה שלי|שית", "tˈe|vel va|dˈaj ʃa|nˈa ʃli|ʃˈit"), true, listOf(Deed.CUT, Deed.BLESS, Deed.SAY, Deed.GIVE, Deed.WRAP), Deed.REDEEM, Reading("ה|ש|נה מ|ע|שר ע|ני", "ha|ʃa|nˈa ma|ʔa|sˈeʁ ʔa|nˈi")),
    DOUBT(Reading("ס|פק ט|בל, ש|נה שני|יה", "sa|fˈek tˈe|vel ʃa|nˈa ʃni|jˈa"), false, listOf(Deed.CUT, Deed.SAY, Deed.REDEEM, Deed.WRAP), Deed.BLESS, Reading("ב|ס|פק בלי ב|ר|כה", "be|sa|fˈek blˈi be|ʁa|χˈa"));

    /** Whether [deed] may be done after [past]. The last deeds may change places. */
    fun fits(deed: Deed, past: List<Deed>) = deed in deeds && deeds.subList(0, minOf(deeds.indexOf(deed), deeds.indexOf(Deed.SAY) + 1)).all { it in past }
}

internal enum class Duty(val reading: Reading, val color: Long) {
    BLESSED(Reading("מפ|רי|שים ב|ב|ר|כה", "maf|ʁi|ʃˈim bi|ve|ʁa|χˈa"), 0xFF4BA35A),
    UNSURE(Reading("מפ|רי|שים בלי ב|ר|כה", "maf|ʁi|ʃˈim blˈi be|ʁa|χˈa"), 0xFFE0A02B),
    EXEMPT(Reading("פ|טור", "pa|tˈuʁ"), 0xFF6D8FB3),
}

private val ofTheLand = Reading("ג|דל ב|א|רץ יש|ר|אל", "ɡa|dˈal be|ʔˈe|ʁets jis|ʁa|ʔˈel")
private val inDoubt = Reading("יש ס|פק", "jˈeʃ sa|fˈek")
private val abroad = Reading("ג|דל בחוץ ל|א|רץ", "ɡa|dˈal beχˈuts la|ʔˈa|ʁets")
private val free = Reading("שמי|טה היא הפ|קר", "ʃmi|tˈa hˈi hef|kˈeʁ")

internal enum class Produce(val picture: String, val reading: Reading, val duty: Duty, val reason: Reading) {
    ORANGES("orange", Reading("ת|פו|זים מ|ה|ש|רון", "ta|pu|zˈim me|ha|ʃa|ʁˈon"), Duty.BLESSED, ofTheLand),
    TOMATOES("tomato", Reading("עג|ב|ניות מ|ה|ג|ליל", "ʔaɡ|va|njˈot me|ha|ɡa|lˈil"), Duty.BLESSED, ofTheLand),
    POMEGRANATES("pomegranate", Reading("רי|מו|נים מ|י|הו|דה", "ʁi|mo|nˈim mi|je|hu|dˈa"), Duty.BLESSED, ofTheLand),
    CUCUMBERS("cucumber", Reading("ס|פק אם הופ|רש", "sa|fˈek ʔˈim huf|ʁˈaʃ"), Duty.UNSURE, inDoubt),
    PEARS("pear", Reading("לא י|דו|ע אם הופ|רש", "lˈo ja|dˈu|a ʔˈim huf|ʁˈaʃ"), Duty.UNSURE, inDoubt),
    APPLES("apple", Reading("ת|פו|חים מ|צר|פת", "ta|pu|χˈim mi|tsaʁ|fˈat"), Duty.EXEMPT, abroad),
    BANANAS("banana", Reading("ב|נ|נות מ|אק|וו|דור", "ba|nˈa|not me|ʔek|va|dˈoʁ"), Duty.EXEMPT, abroad),
    GRAPES("grapes", Reading("ע|נ|בים של שמי|טה", "ʔa|na|vˈim ʃˈel ʃmi|tˈa"), Duty.EXEMPT, free),
}

internal fun terumotRounds(level: Difficulty, random: Random): List<Challenge> = when (level) {
    Difficulty.BABY, Difficulty.LITTLE -> {
        val last = listOf(Gift.SECOND, Gift.POOR).shuffled(random)
        listOf(GiveRound(last[0], false, random), CountRound(listOf(10, 20, 30).map(::first)), GiveRound(last[1], true, random))
    }
    Difficulty.BIG -> listOf(
        WheelRound(random),
        CountRound(listOf(first(100), Share(10, 1, Gift.OF_FIRST.reading, oneOfTen, Taker.KOHEN), Share(90, 9, Gift.POOR.reading, oneOfTen, Taker.POOR))),
        KitchenRound(Basket.SURE_SECOND, random),
    )
    Difficulty.TEEN -> {
        fun two(duty: Duty) = Produce.entries.filter { it.duty == duty }.shuffled(random).take(2)
        listOf(FieldRound(Duty.entries.flatMap(::two).shuffled(random)), KitchenRound(Basket.SURE_POOR, random), CountRound(eyes.shuffled(random)), KitchenRound(Basket.DOUBT, random))
    }
}
