package com.doradsoft.ulpan.plurals

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.plus
import kotlin.random.Random

/** The endings of the dual and the plural. */
internal enum class Ending(val reading: Reading) {
    IM(Reading("ים", "ʔˈim")), OT(Reading("ות", "ʔˈot")), AYIM(Reading("י|ים", "ʔˈa|jim"))
}

/** A word that gets an ending. */
internal data class Part(val one: Reading, val many: Reading, val ending: Ending)

/** A picture that is multiplied when all its words get their ending. It becomes [two], or many. */
internal data class Spell(val picture: String, val two: Boolean, val parts: List<Part>) {
    constructor(picture: String, two: Boolean, vararg parts: Part) : this(picture, two, parts.toList())

    val one get() = parts.map { it.one }.reduce(Reading::plus)
    val many get() = parts.map { it.many }.reduce(Reading::plus)
}

/** A thing with the words for one and for many. */
internal data class Things(val picture: String, val one: Reading, val many: Reading)

// Keep everything here in sync with SwiftUI. The plurals follow the Academy of the Hebrew Language.
internal val regularIm = listOf(
    Spell("book", false, Part(Reading("ס|פר", "sˈe|feʁ"), Reading("ספ|רים", "sfa|ʁˈim"), Ending.IM)),
    Spell("flower", false, Part(Reading("פ|רח", "pˈe|ʁaχ"), Reading("פר|חים", "pʁa|χˈim"), Ending.IM)),
    Spell("balloon", false, Part(Reading("ב|לון", "ba|lˈon"), Reading("ב|לו|נים", "ba|lo|nˈim"), Ending.IM)),
    Spell("apple", false, Part(Reading("ת|פו|ח", "ta|pˈu|aχ"), Reading("ת|פו|חים", "ta|pu|χˈim"), Ending.IM)),
)

internal val regularOt = listOf(
    Spell("notebook", false, Part(Reading("מח|ב|רת", "maχ|bˈe|ʁet"), Reading("מח|ב|רות", "maχ|ba|ʁˈot"), Ending.OT)),
    Spell("car", false, Part(Reading("מ|כו|נית", "me|χo|nˈit"), Reading("מ|כו|ני|ות", "me|χo|ni|jˈot"), Ending.OT)),
    Spell("banana", false, Part(Reading("ב|נ|נה", "ba|nˈa|na"), Reading("ב|נ|נות", "ba|na|nˈot"), Ending.OT)),
    Spell("cake", false, Part(Reading("עו|גה", "ʔu|ɡˈa"), Reading("עו|גות", "ʔu|ɡˈot"), Ending.OT)),
)

internal val body = listOf(
    Spell("hand", true, Part(Reading("יד", "jˈad"), Reading("י|די|ים", "ja|dˈa|jim"), Ending.AYIM)),
    Spell("eye", true, Part(Reading("ע|ין", "ʔˈa|jin"), Reading("עי|ני|ים", "ʔe|nˈa|jim"), Ending.AYIM)),
    Spell("ear", true, Part(Reading("או|זן", "ʔˈo|zen"), Reading("אוז|ני|ים", "ʔoz|nˈa|jim"), Ending.AYIM)),
    Spell("shoe", true, Part(Reading("נ|על", "nˈa|ʔal"), Reading("נ|ע|לי|ים", "na|ʔa|lˈa|jim"), Ending.AYIM)),
    Spell("leg", true, Part(Reading("ר|גל", "ʁˈe|ɡel"), Reading("רג|לי|ים", "ʁaɡ|lˈa|jim"), Ending.AYIM)),
)

internal val masculineOt = listOf(
    Spell("table", false, Part(Reading("שול|חן", "ʃul|χˈan"), Reading("שול|ח|נות", "ʃul|χa|nˈot"), Ending.OT)),
    Spell("window", false, Part(Reading("ח|לון", "χa|lˈon"), Reading("ח|לו|נות", "χa|lo|nˈot"), Ending.OT)),
    Spell("chair_kid", false, Part(Reading("כי|סא", "ki|sˈe"), Reading("כיס|אות", "kis|ʔˈot"), Ending.OT)),
    Spell("closet", false, Part(Reading("א|רון", "ʔa|ʁˈon"), Reading("א|רו|נות", "ʔa|ʁo|nˈot"), Ending.OT)),
    Spell("pencil", false, Part(Reading("עי|פ|רון", "ʔi|pa|ʁˈon"), Reading("עפ|רו|נות", "ʔef|ʁo|nˈot"), Ending.OT)),
    Spell("street", false, Part(Reading("ר|חוב", "ʁe|χˈov"), Reading("ר|חו|בות", "ʁe|χo|vˈot"), Ending.OT)),
)

internal val feminineIm = listOf(
    Spell("stone", false, Part(Reading("א|בן", "ʔˈe|ven"), Reading("א|ב|נים", "ʔa|va|nˈim"), Ending.IM)),
    Spell("word", false, Part(Reading("מי|לה", "mi|lˈa"), Reading("מי|לים", "mi|lˈim"), Ending.IM)),
    Spell("ant", false, Part(Reading("נ|מ|לה", "ne|ma|lˈa"), Reading("נ|מ|לים", "ne|ma|lˈim"), Ending.IM)),
    Spell("bee", false, Part(Reading("דבו|רה", "dvo|ʁˈa"), Reading("דבו|רים", "dvo|ʁˈim"), Ending.IM)),
    Spell("egg", false, Part(Reading("בי|צה", "be|tsˈa"), Reading("בי|צים", "be|tsˈim"), Ending.IM)),
)

internal val timeTwo = listOf(
    Spell("day", true, Part(Reading("יום", "jˈom"), Reading("יו|מי|ים", "jo|mˈa|jim"), Ending.AYIM)),
    Spell("week", true, Part(Reading("ש|בו|ע", "ʃa|vˈu|a"), Reading("שבו|עי|ים", "ʃvu|ʔˈa|jim"), Ending.AYIM)),
    Spell("month", true, Part(Reading("חו|דש", "χˈo|deʃ"), Reading("חוד|שי|ים", "χod|ʃˈa|jim"), Ending.AYIM)),
    Spell("year", true, Part(Reading("ש|נה", "ʃa|nˈa"), Reading("שנ|תי|ים", "ʃna|tˈa|jim"), Ending.AYIM)),
    Spell("clock", true, Part(Reading("ש|עה", "ʃa|ʔˈa"), Reading("שע|תי|ים", "ʃʔa|tˈa|jim"), Ending.AYIM)),
)

internal val timeMany = listOf(
    Spell("day", false, Part(Reading("יום", "jˈom"), Reading("י|מים", "ja|mˈim"), Ending.IM)),
    Spell("week", false, Part(Reading("ש|בו|ע", "ʃa|vˈu|a"), Reading("ש|בו|עות", "ʃa|vu|ʔˈot"), Ending.OT)),
    Spell("month", false, Part(Reading("חו|דש", "χˈo|deʃ"), Reading("ח|ד|שים", "χo|da|ʃˈim"), Ending.IM)),
    Spell("year", false, Part(Reading("ש|נה", "ʃa|nˈa"), Reading("ש|נים", "ʃa|nˈim"), Ending.IM)),
    Spell("clock", false, Part(Reading("ש|עה", "ʃa|ʔˈa"), Reading("ש|עות", "ʃa|ʔˈot"), Ending.OT)),
)

internal val special = listOf(
    Spell("dad", false, Part(Reading("איש", "ʔˈiʃ"), Reading("א|נ|שים", "ʔa|na|ʃˈim"), Ending.IM)),
    Spell("mom", false, Part(Reading("אי|שה", "ʔi|ʃˈa"), Reading("נ|שים", "na|ʃˈim"), Ending.IM)),
    Spell("house", false, Part(Reading("ב|ית", "bˈa|jit"), Reading("ב|תים", "ba|tˈim"), Ending.IM)),
    Spell("city", false, Part(Reading("עיר", "ʔˈiʁ"), Reading("ע|רים", "ʔa|ʁˈim"), Ending.IM)),
    Spell("kid_girl", false, Part(Reading("א|חות", "ʔa|χˈot"), Reading("א|ח|יות", "ʔa|χa|jˈot"), Ending.OT)),
    Spell("kid_girl", false, Part(Reading("בת", "bˈat"), Reading("ב|נות", "ba|nˈot"), Ending.OT)),
)

/** The adjective follows the gender of the noun and not its ending. */
internal val agreeing = listOf(
    Spell("table", false, Part(Reading("שול|חן", "ʃul|χˈan"), Reading("שול|ח|נות", "ʃul|χa|nˈot"), Ending.OT), Part(Reading("ע|גול", "ʔa|ɡˈol"), Reading("ע|גו|לים", "ʔa|ɡu|lˈim"), Ending.IM)),
    Spell("window", false, Part(Reading("ח|לון", "χa|lˈon"), Reading("ח|לו|נות", "χa|lo|nˈot"), Ending.OT), Part(Reading("ג|דול", "ɡa|dˈol"), Reading("גדו|לים", "ɡdo|lˈim"), Ending.IM)),
    Spell("chair_kid", false, Part(Reading("כי|סא", "ki|sˈe"), Reading("כיס|אות", "kis|ʔˈot"), Ending.OT), Part(Reading("ח|דש", "χa|dˈaʃ"), Reading("ח|ד|שים", "χa|da|ʃˈim"), Ending.IM)),
    Spell("gem", false, Part(Reading("א|בן", "ʔˈe|ven"), Reading("א|ב|נים", "ʔa|va|nˈim"), Ending.IM), Part(Reading("י|ק|רה", "je|ka|ʁˈa"), Reading("י|ק|רות", "je|ka|ʁˈot"), Ending.OT)),
    Spell("egg", false, Part(Reading("בי|צה", "be|tsˈa"), Reading("בי|צים", "be|tsˈim"), Ending.IM), Part(Reading("קט|נה", "kta|nˈa"), Reading("קט|נות", "kta|nˈot"), Ending.OT)),
    Spell("ant", false, Part(Reading("נ|מ|לה", "ne|ma|lˈa"), Reading("נ|מ|לים", "ne|ma|lˈim"), Ending.IM), Part(Reading("ח|רו|צה", "χa|ʁu|tsˈa"), Reading("ח|רו|צות", "χa|ʁu|tsˈot"), Ending.OT)),
)

internal val floating = listOf(
    Things("apple", Reading("ת|פו|ח", "ta|pˈu|aχ"), Reading("ת|פו|חים", "ta|pu|χˈim")),
    Things("ball", Reading("כ|דור", "ka|dˈuʁ"), Reading("כ|דו|רים", "ka|du|ʁˈim")),
    Things("banana", Reading("ב|נ|נה", "ba|nˈa|na"), Reading("ב|נ|נות", "ba|na|nˈot")),
    Things("bird", Reading("צי|פור", "tsi|pˈoʁ"), Reading("צי|פו|רים", "tsi|po|ʁˈim")),
    Things("flower", Reading("פ|רח", "pˈe|ʁaχ"), Reading("פר|חים", "pʁa|χˈim")),
    Things("star", Reading("כו|כב", "ko|χˈav"), Reading("כו|כ|בים", "ko|χa|vˈim")),
    Things("fish", Reading("דג", "dˈaɡ"), Reading("ד|גים", "da|ɡˈim")),
    Things("tree_green", Reading("עץ", "ʔˈets"), Reading("ע|צים", "ʔe|tsˈim")),
)

internal fun pluralRounds(level: Difficulty, random: Random): List<Challenge> {
    fun round(vararg spells: List<Spell>) = SpellRound(spells.toList().flatten().shuffled(random))
    return when (level) {
        Difficulty.BABY -> {
            val things = floating.shuffled(random)
            listOf(BubbleRound(things.take(2), random), BubbleRound(things.subList(2, 4), random), BubbleRound(things.subList(4, 7), random))
        }
        Difficulty.LITTLE -> {
            val im = regularIm.shuffled(random)
            val ot = regularOt.shuffled(random)
            val two = body.shuffled(random)
            List(3) { i -> round(im.subList(i, i + 1), ot.subList(i, i + 1), two.filterIndexed { k, _ -> k % 3 == i }) }
        }
        else -> {
            val ot = masculineOt.shuffled(random)
            val im = feminineIm.shuffled(random)
            val time = timeTwo.indices.shuffled(random)
            listOf(
                round(ot.take(2), im.take(2)), round(time.take(2).map { timeTwo[it] }, time.drop(2).take(2).map { timeMany[it] }), round(special.shuffled(random).take(4)),
                round(ot.subList(2, 4), im.subList(2, 4)), SpellRound((agreeing.filter { it.parts[0].ending == Ending.OT }.shuffled(random).take(2) + agreeing.filter { it.parts[0].ending == Ending.IM }.shuffled(random).take(1)).shuffled(random)),
            )
        }
    }
}
