package com.doradsoft.ulpan.articulation

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.TimedHint
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.writing.letterName
import kotlin.random.Random

// ספר יצירה, נוסח הגר״א ב׳ ג׳. For זשרס״ץ see רבנו בחיי on שמות ד׳ י׳.
// The numbers follow the physical profile from throat to lips throughout the game.
internal enum class Place(val mnemonic: String, val label: String, val x: Float, val y: Float) {
    THROAT("אהח״ע", "גרון", .240f, .700f),
    PALATE("גיכ״ק", "חיך", .495f, .320f),
    TONGUE("דטלנ״ת", "לשון", .535f, .660f),
    TEETH("זשרס״ץ", "שיניים", .735f, .444f),
    LIPS("בומ״ף", "פה (שפתיים)", .902f, .556f);

    val number get() = ordinal + 1
    val explanation get() = "אותיות $mnemonic יוצאות מן ה" + if (this == LIPS) "שפתיים" else label

    // Keep the gershayim on screen without a spoken beat. ץ and ף are ordinary
    // letters here, unlike exercises that ask for the name of the final shape.
    val letters = mnemonic.replace("״", "").replace('ץ', 'צ').replace('ף', 'פ')
    private val names = letters.map(::letterName)
    val spokenLetters = names.joinToString(", ") { it.text }
    val spelling = Reading(mnemonic.toList().joinToString("|").replace("|״", "״"),
        names.joinToString(",|") { it.ipa })
}

internal fun articulationRounds(level: Difficulty, random: Random): List<ArticulationRound> {
    require(level == Difficulty.TEEN)
    return Place.entries.shuffled(random).map { target ->
        val buttons = Place.entries.shuffled(random)
        when (random.nextInt(10)) {
            in 0..3 -> ArticulationRound(target, buttonOrder = buttons)
            in 4..6 -> {
                val letter = target.letters[random.nextInt(target.letters.length)]
                val name = letterName(letter)
                val text = letter.toString()
                ArticulationRound(target, text, Reading(text, name.ipa), name.text, buttons)
            }
            else -> {
                val count = if (random.nextBoolean()) 2 else 3
                val picked = target.letters.toList().shuffled(random).take(count)
                val names = picked.map(::letterName)
                val text = picked.joinToString(" ")
                val spelling = Reading(text, names.joinToString(" ") { it.ipa.replace(' ', ',') })
                ArticulationRound(target, text, spelling, names.joinToString(", ") { it.text }, buttons)
            }
        }
    }
}

internal class ArticulationRound(
    val target: Place,
    val promptText: String = target.mnemonic,
    val promptReading: Reading = target.spelling,
    val promptSpoken: String = target.spokenLetters,
    val buttonOrder: List<Place> = Place.entries,
) : Challenge {
    override val question = Reading("מ|הי|כן הו|גים את ה|או|תי|ות?", "me|he|χˈan ho|ɡˈim ʔet ha|ʔo|ti|jˈot")
    override val autoReadings = listOf(promptReading)
    override val readings = if (promptReading === target.spelling) autoReadings else listOf(promptReading, target.spelling)
    override val source = "על פי ספר יצירה, פרק ב׳"
    override val hint = TimedHint(4000)
    override val varietyKey get() = "${target.name}:$promptText"
    override fun minimumHeightFor(width: Dp) = if (width >= 564.dp) 368.dp else 568.dp
    override val boardWidth = 1240.dp

    override fun onNumber(index: Int): Boolean? = Place.entries.getOrNull(index)?.let { it == target }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        ArticulationBoard(this, solved, hint.visible, reader) { answer(it == target) }
    }
}
