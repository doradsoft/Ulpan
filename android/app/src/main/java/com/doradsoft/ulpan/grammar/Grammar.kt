package com.doradsoft.ulpan.grammar

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.melachot.SortRound
import com.doradsoft.ulpan.melachot.Sorting
import com.doradsoft.ulpan.melachot.Thing
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.plus
import kotlin.random.Random

/** The numbers as they stand next to a noun. 8 is left out, because without niqqud both of its forms look the same. Keep everything here in sync with SwiftUI. */
internal val male = mapOf(1 to Reading("א|חד", "ʔe|χˈad"), 2 to Reading("שני", "ʃnˈej"), 3 to Reading("שלו|שה", "ʃlo|ʃˈa"), 4 to Reading("אר|ב|עה", "ʔaʁ|ba|ʔˈa"), 5 to Reading("ח|מי|שה", "χa|mi|ʃˈa"), 6 to Reading("שי|שה", "ʃi|ʃˈa"), 7 to Reading("שב|עה", "ʃiv|ʔˈa"), 9 to Reading("תש|עה", "tiʃ|ʔˈa"), 10 to Reading("ע|ש|רה", "ʔa|sa|ʁˈa"), 12 to Reading("שנים ע|שר", "ʃnˈejm ʔa|sˈaʁ"), 13 to Reading("שלו|שה ע|שר", "ʃlo|ʃˈa ʔa|sˈaʁ"), 14 to Reading("אר|ב|עה ע|שר", "ʔaʁ|ba|ʔˈa ʔa|sˈaʁ"), 15 to Reading("ח|מי|שה ע|שר", "χa|mi|ʃˈa ʔa|sˈaʁ"), 16 to Reading("שי|שה ע|שר", "ʃi|ʃˈa ʔa|sˈaʁ"), 17 to Reading("שב|עה ע|שר", "ʃiv|ʔˈa ʔa|sˈaʁ"))
internal val female = mapOf(1 to Reading("א|חת", "ʔa|χˈat"), 2 to Reading("שתי", "ʃtˈej"), 3 to Reading("ש|לוש", "ʃa|lˈoʃ"), 4 to Reading("אר|בע", "ʔaʁ|bˈa"), 5 to Reading("ח|מש", "χa|mˈeʃ"), 6 to Reading("שש", "ʃˈeʃ"), 7 to Reading("ש|בע", "ʃˈe|va"), 9 to Reading("ת|שע", "tˈe|ʃa"), 10 to Reading("ע|שר", "ʔˈe|seʁ"), 12 to Reading("שתים עש|רה", "ʃtˈejm ʔes|ʁˈe"), 13 to Reading("שלוש עש|רה", "ʃlˈoʃ ʔes|ʁˈe"), 14 to Reading("אר|בע עש|רה", "ʔaʁ|bˈa ʔes|ʁˈe"), 15 to Reading("ח|מש עש|רה", "χa|mˈeʃ ʔes|ʁˈe"), 16 to Reading("שש עש|רה", "ʃˈeʃ ʔes|ʁˈe"), 17 to Reading("שבע עש|רה", "ʃvˈa ʔes|ʁˈe"))

/** Orders that come in the same round. The ones of [PLAIN] show the number, and the others show as many things. */
internal enum class Group { FEW, TEN, TEENS, PLAIN }

/** A number that is missing next to a word. [masculine] is the form of the number. */
internal data class Order(val number: Int, val masculine: Boolean, val picture: String, val before: Reading?, val after: Reading?, val group: Group) {
    val answer get() = (if (masculine) male else female).getValue(number)
    val said get() = listOfNotNull(before, answer, after).reduce(Reading::plus)

    /** The words on the reel: this number and one next to it, in both forms. It never starts at the answer. */
    fun words(random: Random): List<Reading> {
        val other = listOf(number + 1, number - 1).filter { it in male && it in female && (it > 10) == (number > 10) }.shuffled(random).first()
        val words = listOf(number, other).flatMap { listOf(male.getValue(it), female.getValue(it)) }.shuffled(random)
        return if (words[0] == answer) words.reversed() else words
    }
}

internal val orders = listOf(
    Order(1, true, "book", Reading("ס|פר", "sˈe|feʁ"), null, Group.FEW),
    Order(2, true, "house", null, Reading("ב|תים", "ba|tˈim"), Group.FEW),
    Order(3, true, "apple", null, Reading("ת|פו|חים", "ta|pu|χˈim"), Group.FEW),
    Order(4, true, "ball", null, Reading("כ|דו|רים", "ka|du|ʁˈim"), Group.FEW),
    Order(5, true, "balloon", null, Reading("ב|לו|נים", "ba|lo|nˈim"), Group.FEW),
    Order(1, false, "cookie", Reading("עו|גי|יה", "ʔu|ɡi|jˈa"), null, Group.FEW),
    Order(2, false, "car", null, Reading("מ|כו|ני|ות", "me|χo|ni|jˈot"), Group.FEW),
    Order(3, false, "banana", null, Reading("ב|נ|נות", "ba|na|nˈot"), Group.FEW),
    Order(4, false, "cake", null, Reading("עו|גות", "ʔu|ɡˈot"), Group.FEW),
    Order(5, false, "candy", null, Reading("סו|כר|יות", "su|kaʁ|jˈot"), Group.FEW),
    Order(5, true, "pencil", null, Reading("עפ|רו|נות", "ʔef|ʁo|nˈot"), Group.TEN),
    Order(6, true, "key", null, Reading("מפ|ת|חות", "maf|te|χˈot"), Group.TEN),
    Order(7, true, "fork_meat", null, Reading("מז|ל|גות", "maz|le|ɡˈot"), Group.TEN),
    Order(9, true, "chair_kid", null, Reading("כיס|אות", "kis|ʔˈot"), Group.TEN),
    Order(4, true, "window", null, Reading("ח|לו|נות", "χa|lo|nˈot"), Group.TEN),
    Order(3, false, "glass_juice", null, Reading("כו|סות", "ko|sˈot"), Group.TEN),
    Order(6, false, "egg", null, Reading("בי|צים", "be|tsˈim"), Group.TEN),
    Order(7, false, "stone", null, Reading("א|ב|נים", "ʔa|va|nˈim"), Group.TEN),
    Order(9, false, "spoon", null, Reading("כ|פות", "ka|pˈot"), Group.TEN),
    Order(10, false, "tooth", null, Reading("שי|ני|ים", "ʃi|nˈa|jim"), Group.TEN),
    Order(12, true, "book", null, Reading("ספ|רים", "sfa|ʁˈim"), Group.TEENS),
    Order(13, true, "key", null, Reading("מפ|ת|חות", "maf|te|χˈot"), Group.TEENS),
    Order(15, true, "orange", null, Reading("ת|פו|זים", "ta|pu|zˈim"), Group.TEENS),
    Order(17, true, "ball", null, Reading("כ|דו|רים", "ka|du|ʁˈim"), Group.TEENS),
    Order(12, false, "egg", null, Reading("בי|צים", "be|tsˈim"), Group.TEENS),
    Order(13, false, "stone", null, Reading("א|ב|נים", "ʔa|va|nˈim"), Group.TEENS),
    Order(14, false, "spoon", null, Reading("כ|פות", "ka|pˈot"), Group.TEENS),
    Order(16, false, "banana", null, Reading("ב|נ|נות", "ba|na|nˈot"), Group.TEENS),
    Order(5, false, "bus_side", Reading("קו", "kˈav"), null, Group.PLAIN),
    Order(4, false, "books", Reading("כי|תה", "ki|tˈa"), null, Group.PLAIN),
    Order(7, false, "book", Reading("ע|מוד", "ʔa|mˈud"), null, Group.PLAIN),
    Order(6, false, "house", Reading("די|רה", "di|ʁˈa"), null, Group.PLAIN),
    Order(3, true, "balloon", Reading("פי", "pˈi"), null, Group.PLAIN),
    Order(4, true, "tree_green", Reading("פי", "pˈi"), null, Group.PLAIN),
    Order(3, true, "clock", null, Reading("ב|מרץ", "be|mˈeʁts"), Group.PLAIN),
    Order(9, true, "leaves", null, Reading("ב|אב", "be|ʔˈav"), Group.PLAIN),
)

internal val simpleMale = listOf(
    Thing(Reading("ס|פר", "sˈe|feʁ"), "book", Reading("ס|פר ג|דול", "sˈe|feʁ ɡa|dˈol")),
    Thing(Reading("ת|פו|ח", "ta|pˈu|aχ"), "apple", Reading("ת|פו|ח א|דום", "ta|pˈu|aχ ʔa|dˈom")),
    Thing(Reading("כ|דור", "ka|dˈuʁ"), "ball", Reading("כ|דור ח|דש", "ka|dˈuʁ χa|dˈaʃ")),
    Thing(Reading("כ|לב", "kˈe|lev"), "dog", Reading("כ|לב ק|טן", "kˈe|lev ka|tˈan")),
    Thing(Reading("ב|ית", "bˈa|jit"), "house", Reading("ב|ית י|פה", "bˈa|jit ja|fˈe")),
    Thing(Reading("ב|לון", "ba|lˈon"), "balloon", Reading("ב|לון א|דום", "ba|lˈon ʔa|dˈom")),
)
internal val simpleFemale = listOf(
    Thing(Reading("ב|נ|נה", "ba|nˈa|na"), "banana", Reading("ב|נ|נה צ|הו|בה", "ba|nˈa|na tse|hu|bˈa")),
    Thing(Reading("מ|כו|נית", "me|χo|nˈit"), "car", Reading("מ|כו|נית ח|ד|שה", "me|χo|nˈit χa|da|ʃˈa")),
    Thing(Reading("עו|גה", "ʔu|ɡˈa"), "cake", Reading("עו|גה ט|עי|מה", "ʔu|ɡˈa te|ʔi|mˈa")),
    Thing(Reading("פ|רה", "pa|ʁˈa"), "cow", Reading("פ|רה גדו|לה", "pa|ʁˈa ɡdo|lˈa")),
    Thing(Reading("סו|כר|ייה", "su|kaʁ|jˈa"), "candy", Reading("סו|כר|ייה קט|נה", "su|kaʁ|jˈa kta|nˈa")),
)
internal val trickyMale = listOf(
    Thing(Reading("ג|רב", "ɡˈe|ʁev"), "socks", Reading("ג|רב ח|דש", "ɡˈe|ʁev χa|dˈaʃ")),
    Thing(Reading("מז|לג", "maz|lˈeɡ"), "fork_meat", Reading("מז|לג נ|קי", "maz|lˈeɡ na|kˈi")),
    Thing(Reading("מש|ק|פי|ים", "miʃ|ka|fˈa|jim"), "glasses", Reading("מש|ק|פי|ים ח|ד|שים", "miʃ|ka|fˈa|jim χa|da|ʃˈim")),
    Thing(Reading("מכ|נ|סי|ים", "miχ|na|sˈa|jim"), "pants", Reading("מכ|נ|סי|ים א|רו|כים", "miχ|na|sˈa|jim ʔa|ʁu|kˈim")),
    Thing(Reading("או|פ|ני|ים", "ʔo|fa|nˈa|jim"), "bicycle", Reading("או|פ|ני|ים מ|הי|רים", "ʔo|fa|nˈa|jim me|hi|ʁˈim")),
    Thing(Reading("צו|מת", "tsˈo|met"), "place_junction", Reading("צו|מת מר|כ|זי", "tsˈo|met meʁ|ka|zˈi")),
)
internal val trickyFemale = listOf(
    Thing(Reading("כוס", "kˈos"), "glass_juice", Reading("כוס מ|ל|אה", "kˈos me|le|ʔˈa")),
    Thing(Reading("ע|ין", "ʔˈa|jin"), "eye", Reading("ע|ין פקו|חה", "ʔˈa|jin pku|χˈa")),
    Thing(Reading("יד", "jˈad"), "hand", Reading("יד י|מ|נית", "jˈad je|ma|nˈit")),
    Thing(Reading("א|בן", "ʔˈe|ven"), "stone", Reading("א|בן כב|דה", "ʔˈe|ven kve|dˈa")),
    Thing(Reading("אש", "ʔˈeʃ"), "flame", Reading("אש ח|מה", "ʔˈeʃ χa|mˈa")),
    Thing(Reading("שן", "ʃˈen"), "tooth", Reading("שן ל|ב|נה", "ʃˈen le|va|nˈa")),
)
internal val both = listOf(
    Thing(Reading("ס|כין", "sa|kˈin"), "kitchen_knife", Reading("ס|כין חד או ח|דה", "sa|kˈin χˈad ʔˈo χa|dˈa")),
    Thing(Reading("ש|מש", "ʃˈe|meʃ"), "sun", Reading("ש|מש חם או ח|מה", "ʃˈe|meʃ χˈam ʔˈo χa|mˈa")),
    Thing(Reading("רו|ח", "ʁˈu|aχ"), "wind", Reading("רו|ח ח|זק או ח|ז|קה", "ʁˈu|aχ χa|zˈak ʔˈo χa|za|kˈa")),
    Thing(Reading("מט|ב|ע", "mat|bˈe|a"), "coin", Reading("מט|ב|ע ק|טן או קט|נה", "mat|bˈe|a ka|tˈan ʔˈo kta|nˈa")),
)

private val sorting = Sorting(Reading("ז|כר או נ|ק|בה?", "za|χˈaʁ ʔˈo ne|ke|vˈa"), "התואר שמתאים למילה מגלה את המין שלה", Reading("ה|כול ב|מ|קום!", "ha|kˈol ba|ma|kˈom"), Reading("מין א|חר", "mˈin ʔa|χˈeʁ"))
private val male1 = Thing(Reading("ז|כר", "za|χˈaʁ"), "kid_boy")
private val female1 = Thing(Reading("נ|ק|בה", "ne|ke|vˈa"), "kid_girl")
private val both1 = Thing(Reading("גם וגם", "ɡˈam veɡˈam"), "kids")

private fun sort(places: List<Thing>, cards: List<List<Thing>>, random: Random) = SortRound(sorting, places, cards.flatMapIndexed { i, things -> things.map { it to i } }.shuffled(random))

private fun reel(group: Group, count: Int, random: Random): ReelRound {
    // Both forms are needed in every round.
    val some = orders.filter { it.group == group }.shuffled(random)
    val men = some.filter { it.masculine }
    val women = some.filter { !it.masculine }
    return ReelRound((men.take(count / 2) + women.take(count - count / 2)).shuffled(random), random)
}

internal fun grammarRounds(level: Difficulty, random: Random): List<Challenge> = when (level) {
    Difficulty.BABY, Difficulty.LITTLE -> {
        val men = simpleMale.shuffled(random)
        val women = simpleFemale.shuffled(random)
        listOf(sort(listOf(male1, female1), listOf(men.take(3), women.take(3)), random), reel(Group.FEW, 3, random), sort(listOf(male1, female1), listOf(men.drop(3), women.drop(3)), random), reel(Group.FEW, 4, random))
    }
    Difficulty.BIG -> {
        val men = trickyMale.shuffled(random)
        val women = trickyFemale.shuffled(random)
        listOf(sort(listOf(male1, female1), listOf(men.take(3), women.take(3)), random), reel(Group.TEN, 3, random), sort(listOf(male1, female1), listOf(men.drop(3), women.drop(3)), random), reel(Group.TEN, 4, random))
    }
    Difficulty.TEEN -> listOf(
        reel(Group.TEENS, 4, random), sort(listOf(male1, female1, both1), listOf(trickyMale, trickyFemale, both).map { it.shuffled(random).take(2) }, random), reel(Group.PLAIN, 4, random),
        reel(Group.TEENS, 3, random), reel(Group.PLAIN, 4, random),
    )
}
