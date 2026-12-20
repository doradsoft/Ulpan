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
    return Place.entries.shuffled(random).map(::ArticulationRound)
}

internal class ArticulationRound(val target: Place) : Challenge {
    override val question = Reading("מ|הי|כן הו|גים את ה|או|תי|ות?", "me|he|χˈan ho|ɡˈim ʔet ha|ʔo|ti|jˈot")
    override val autoReadings = listOf(target.spelling)
    override val readings = autoReadings
    override val source = "על פי ספר יצירה, פרק ב׳"
    override val hint = TimedHint(4000)
    override fun minimumHeightFor(width: Dp) = if (width >= 564.dp) 368.dp else 568.dp
    override val boardWidth = 1240.dp

    override fun onNumber(index: Int): Boolean? = Place.entries.getOrNull(index)?.let { it == target }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        ArticulationBoard(target, solved, hint.visible, reader) { answer(it == target) }
    }
}
