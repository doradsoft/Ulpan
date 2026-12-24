package com.doradsoft.ulpan.synonyms

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.opposites.Bit
import com.doradsoft.ulpan.opposites.StoryRound
import com.doradsoft.ulpan.opposites.Tale
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

/** Two words for the same thing. Keep everything here in sync with SwiftUI. */
internal data class Twins(val word: Reading, val twin: Reading)

internal val daily = listOf(
    Twins(Reading("ג|דול", "ɡa|dˈol"), Reading("ע|נק", "ʔa|nˈak")), Twins(Reading("ק|טן", "ka|tˈan"), Reading("ז|עיר", "za|ʔˈiʁ")), Twins(Reading("י|פה", "ja|fˈe"), Reading("נ|אה", "na|ʔˈe")),
    Twins(Reading("ש|מ|ח", "sa|mˈe|aχ"), Reading("ע|ליז", "ʔa|lˈiz")), Twins(Reading("מ|הר", "ma|hˈeʁ"), Reading("ב|זרי|זות", "bi|zʁi|zˈut")), Twins(Reading("ח|כם", "χa|χˈam"), Reading("נ|בון", "na|vˈon")),
    Twins(Reading("ח|בר", "χa|vˈeʁ"), Reading("י|דיד", "je|dˈid")), Twins(Reading("ע|צוב", "ʔa|tsˈuv"), Reading("ע|גום", "ʔa|ɡˈum")), Twins(Reading("ש|קט", "ʃˈe|ket"), Reading("דמ|מה", "dma|mˈa")),
)
internal val rich = listOf(
    Twins(Reading("י|ר|ח", "ja|ʁˈe|aχ"), Reading("ל|ב|נה", "le|va|nˈa")), Twins(Reading("ש|מש", "ʃˈe|meʃ"), Reading("ח|מה", "χa|mˈa")), Twins(Reading("ב|ית", "bˈa|jit"), Reading("מ|עון", "ma|ʔˈon")),
    Twins(Reading("ד|רך", "dˈe|ʁeχ"), Reading("נ|תיב", "na|tˈiv")), Twins(Reading("ש|קט", "ʃˈe|ket"), Reading("דמ|מה", "dma|mˈa")), Twins(Reading("מ|ת|נה", "ma|ta|nˈa"), Reading("תשו|רה", "tʃu|ʁˈa")),
    Twins(Reading("ג|שם", "ɡˈe|ʃem"), Reading("מ|טר", "ma|tˈaʁ")), Twins(Reading("ז|הב", "za|hˈav"), Reading("פז", "pˈaz")),
)
internal val high = listOf(
    Twins(Reading("ע|שיר", "ʔa|ʃˈiʁ"), Reading("א|מיד", "ʔa|mˈid")), Twins(Reading("פת|אום", "pit|ʔˈom"), Reading("ל|פ|תע", "le|fˈe|ta")), Twins(Reading("או|לי", "ʔu|lˈaj"), Reading("יי|ת|כן", "ji|ta|χˈen")),
    Twins(Reading("עכ|שיו", "ʔaχ|ʃˈav"), Reading("כ|עת", "ka|ʔˈet")), Twins(Reading("ל|כן", "la|χˈen"), Reading("על כן", "ʔˈal kˈen")), Twins(Reading("סוף", "sˈof"), Reading("קץ", "kˈets")),
    Twins(Reading("ט|עות", "ta|ʔˈut"), Reading("שג|גה", "ʃɡa|ɡˈa")), Twins(Reading("ל|הס|תיר", "le|has|tˈiʁ"), Reading("ל|הצ|פין", "le|hats|pˈin")),
)

/** Words of one kind, from the weakest to the strongest. */
internal enum class Strength(val question: Reading, val words: List<Reading>) {
    SIZE(Reading("מ|ה|ק|טן ל|ג|דול", "me|ha|ka|tˈan la|ɡa|dˈol"), listOf(Reading("ז|עיר", "za|ʔˈiʁ"), Reading("ק|טן", "ka|tˈan"), Reading("ג|דול", "ɡa|dˈol"), Reading("ע|נק", "ʔa|nˈak"))),
    HEAT(Reading("מ|ה|קר ל|חם", "me|ha|kˈaʁ la|χˈam"), listOf(Reading("ק|פוא", "ka|fˈu"), Reading("קר", "kˈaʁ"), Reading("חם", "χˈam"), Reading("רו|ת|ח", "ʁo|tˈe|aχ"))),
    VOICE(Reading("מ|ה|ש|קט ל|רו|עש", "me|ha|ʃa|kˈet la|ʁo|ʔˈeʃ"), listOf(Reading("לו|חש", "lo|χˈeʃ"), Reading("מ|ד|בר", "me|da|bˈeʁ"), Reading("צו|עק", "tso|ʔˈek"), Reading("שו|אג", "ʃo|ʔˈeɡ"))),
    PACE(Reading("מ|ה|אי|טי ל|מ|היר", "me|ha|ʔi|tˈi la|ma|hˈiʁ"), listOf(Reading("זו|חל", "zo|χˈel"), Reading("הו|לך", "ho|lˈeχ"), Reading("רץ", "ʁˈats"), Reading("דו|הר", "do|hˈeʁ"))),
}

/** Stories in which every marked word gets a word that means the same. */
internal enum class Tidings(val bits: List<Bit>, val deep: Boolean) {
    GIFT(listOf(Bit(Reading("ה|מ|לך", "ha|mˈe|leχ"), Reading("ה|ח|כם", "he|χa|χˈam"), Reading("ה|נ|בון", "ha|na|vˈon")), Bit(Reading("ש|לח", "ʃa|lˈaχ"), Reading("מ|ת|נה", "ma|ta|nˈa"), Reading("תשו|רה", "tʃu|ʁˈa")), Bit(Reading("אל", "ʔˈel"), Reading("ה|ב|ית", "ha|bˈa|jit"), Reading("ה|מ|עון", "ha|ma|ʔˈon"))), false),
    NIGHT(listOf(Bit(Reading("ה|נ|ער", "ha|nˈa|ʔaʁ"), Reading("ה|ש|מ|ח", "ha|sa|mˈe|aχ"), Reading("ה|ע|ליז", "ha|ʔa|lˈiz")), Bit(Reading("הס|ת|כל", "his|ta|kˈel"), Reading("ב|ש|קט", "be|ʃˈe|ket"), Reading("ב|דמ|מה", "bi|dma|mˈa")), Bit(Reading("אל", "ʔˈel"), Reading("ה|י|ר|ח", "ha|ja|ʁˈe|aχ"), Reading("ה|ל|ב|נה", "ha|le|va|nˈa"))), false),
    JUDGE(listOf(Bit(Reading("ה|שו|פט מו|כן", "ha|ʃo|fˈet mu|χˈan"), Reading("ל|הס|כים", "le|has|kˈim"), Reading("ל|הי|אות", "le|he|ʔˈot")), Bit(Reading("ו|רו|צה", "ve|ʁo|tsˈe"), Reading("ל|הת|חיל", "le|hat|χˈil"), Reading("ל|ה|חל", "le|ha|χˈel"))), true),
    SKY(listOf(Bit(Reading("ה|חו|קר או|הב", "ha|χo|kˈeʁ ʔo|hˈev"), Reading("ל|הס|ת|כל", "le|his|ta|kˈel"), Reading("ל|הת|בו|נן", "le|hit|bo|nˈen")), Bit(Reading("ו|לא", "ve|lˈo"), Reading("ל|הפ|סיק", "le|haf|sˈik"), Reading("ל|ח|דול", "la|χa|dˈol"))), true),
    HELP(listOf(Bit(Reading("ה|מ|נ|הל בא", "ha|me|na|hˈel bˈa"), Reading("ל|ע|זור", "la|ʔa|zˈoʁ"), Reading("ל|ס|יי|ע", "le|sa|jˈe|a")), Bit(Reading("ו|גם", "ve|ɡˈam"), Reading("ל|ד|בר", "le|da|bˈeʁ"), Reading("ל|שו|ח|ח", "le|so|χˈe|aχ"))), true);

    fun round(random: Random): StoryRound {
        val others = entries.filter { it != this && it.deep == deep }.flatMap { it.bits }.map { it.to }
        return StoryRound(bits, (bits.map { it.to } + others.shuffled(random).take(if (deep) 2 else 1)).shuffled(random), tale)
    }
}

internal val tale = Tale(Reading("או|תו סי|פור, מי|לים ח|ד|שות", "ʔo|tˈo si|pˈuʁ mi|lˈim χa|da|ʃˈot"), "שמים על כל מילה מודגשת מילה נרדפת לה", Reading("סי|פור י|פה!", "si|pˈuʁ ja|fˈe"), Reading("לא או|תה מש|מ|עות", "lˈo ʔo|tˈa maʃ|ma|ʔˈut"))
internal val bridgeQuestion = Reading("בו|נים ג|שר מי|לים", "bo|nˈim ɡˈe|ʃeʁ mi|lˈim")

internal fun bridge(twins: List<Twins>, spare: Twins, random: Random) = PathRound(bridgeQuestion, twins.map { Step(it.word, it.twin) }, (twins.map { it.twin } + spare.twin).shuffled(random), tale.miss)
internal fun stairs(strength: Strength, random: Random) = PathRound(strength.question, strength.words.map { Step(null, it) }, strength.words.shuffled(random), Reading("לא ב|מ|קום", "lˈo ba|ma|kˈom"))

internal fun synonymRounds(level: Difficulty, random: Random): List<Challenge> {
    val stories = Tidings.entries.filter { it.deep == (level == Difficulty.TEEN) }.shuffled(random)
    val strengths = Strength.entries.shuffled(random)
    return when (level) {
        Difficulty.BABY, Difficulty.LITTLE -> {
            val twins = daily.shuffled(random)
            listOf(bridge(twins.take(3), twins[8], random), stairs(listOf(Strength.SIZE, Strength.HEAT).random(random), random), bridge(twins.drop(3).take(3), twins[8], random), bridge(twins.drop(6), twins[0], random))
        }
        Difficulty.BIG -> {
            val twins = rich.shuffled(random)
            listOf(bridge(twins.take(4), twins[4], random), stairs(strengths[0], random), stories[0].round(random), bridge(twins.drop(4), twins[0], random))
        }
        Difficulty.TEEN -> {
            val twins = high.shuffled(random)
            listOf(bridge(twins.take(4), twins[4], random), stories[0].round(random), stairs(strengths[0], random), bridge(twins.drop(4), twins[0], random), stories[1].round(random))
        }
    }
}
