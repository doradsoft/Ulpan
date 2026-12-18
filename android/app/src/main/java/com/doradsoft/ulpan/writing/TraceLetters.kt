package com.doradsoft.ulpan.writing

import androidx.compose.ui.geometry.Offset
import com.doradsoft.ulpan.speech.Reading

/** The same pen paths drive the model, hints, demonstration and stroke check. */
internal class TraceLetter(
    val letter: Char,
    name: String,
    ipa: String,
    vararg paths: List<Offset>,
) {
    val reading = Reading(name, ipa)
    val prompt = Reading("כת|בו את ה|אות $name", "kit|vˈu ʔˈet ha|ʔˈot $ipa")
    val strokes = paths.toList()
}

// Coordinates on a square of squared paper, in the order the pen travels.
// The two main rules are at 20 and 80, leaving space for ל and descenders.
private fun stroke(vararg xy: Int) = xy.toList().chunked(2).map { (x, y) -> Offset(x.toFloat(), y.toFloat()) }

internal val traceLetters = listOf(
    TraceLetter('א', "א|לף", "ʔˈa|lef",
        stroke(26,20, 74,80),
        stroke(71,20, 68,36, 64,43, 52,52),
        stroke(42,40, 33,48, 30,56, 30,80)),
    TraceLetter('ב', "בית", "bˈet",
        stroke(26,20, 54,20, 60,21, 65,25, 67,32, 67,80),
        stroke(77,80, 23,80)),
    TraceLetter('ג', "גי|מל", "ɡˈi|mel",
        stroke(33,20, 48,20, 55,22, 58,27, 61,59, 68,80),
        stroke(61,58, 56,65, 48,71, 30,80)),
    TraceLetter('ד', "ד|לת", "dˈa|let",
        stroke(24,20, 76,20),
        stroke(64,20, 64,80)),
    TraceLetter('ה', "הא", "hˈe",
        stroke(26,20, 61,20, 69,23, 73,31, 73,80),
        stroke(28,43, 28,80)),
    TraceLetter('ו', "ויו", "vˈav",
        stroke(43,20, 51,20, 55,24, 55,80)),
    TraceLetter('ז', "ז|ין", "zˈa|jin",
        stroke(31,20, 69,20),
        stroke(50,20, 50,80)),
    TraceLetter('ח', "חית", "χˈet",
        stroke(26,20, 61,20, 69,23, 73,31, 73,80),
        stroke(28,20, 28,80)),
    TraceLetter('ט', "טית", "tˈet",
        stroke(25,20, 25,59, 27,68, 32,75, 40,79, 49,80, 59,79, 67,75, 72,68,
            75,58, 75,33, 72,25, 66,21, 58,20, 46,24)),
    TraceLetter('י', "יוד", "jˈud",
        stroke(41,20, 51,20, 56,22, 58,27, 58,44)),
    TraceLetter('כ', "כף", "kˈaf",
        stroke(26,20, 52,20, 61,22, 68,27, 72,36, 73,50, 72,64, 68,73, 61,78, 52,80, 26,80)),
    TraceLetter('ל', "ל|מד", "lˈa|med",
        stroke(26,6, 26,20, 73,20, 73,37, 70,51, 63,64, 53,73, 35,80)),
    TraceLetter('מ', "מם", "mˈem",
        stroke(24,20, 36,34, 25,80),
        stroke(36,34, 44,24, 54,20, 63,21, 70,26, 74,38, 74,80, 47,80)),
    TraceLetter('נ', "נון", "nˈun",
        stroke(39,20, 53,20, 59,22, 63,30, 63,80, 31,80)),
    TraceLetter('ס', "ס|מך", "sˈa|meχ",
        stroke(23,20, 56,20, 66,23, 73,31, 76,44, 74,62, 69,72, 61,78,
            51,80, 41,78, 33,72, 29,61, 28,35, 32,20)),
    TraceLetter('ע', "ע|ין", "ʔˈa|jin",
        stroke(73,20, 70,45, 66,55, 59,64, 48,70, 24,80),
        stroke(28,20, 48,70)),
    TraceLetter('פ', "פה", "pˈe",
        stroke(30,20, 52,20, 62,22, 69,28, 73,37, 74,51, 72,65, 67,74, 58,79, 47,80, 26,80),
        stroke(30,20, 27,37, 28,44, 35,48, 45,48)),
    TraceLetter('צ', "צ|די", "tsˈa|di",
        stroke(26,20, 72,80, 24,80),
        stroke(74,20, 69,38, 64,46, 52,54)),
    TraceLetter('ק', "קוף", "kˈuf",
        stroke(25,20, 75,20, 74,44, 71,57, 65,68, 51,80),
        stroke(29,42, 29,94)),
    TraceLetter('ר', "ריש", "ʁˈeʃ",
        stroke(27,20, 53,20, 63,22, 70,29, 72,39, 72,80)),
    TraceLetter('ש', "שין", "ʃˈin",
        stroke(19,20, 28,80, 48,80, 61,77, 70,69, 76,56, 81,20),
        stroke(50,20, 46,50, 42,61, 35,69, 27,73)),
    TraceLetter('ת', "תו", "tˈav",
        stroke(26,20, 62,20, 70,23, 74,31, 74,80),
        stroke(35,20, 35,68, 33,76, 27,80, 19,80)),
    TraceLetter('ך', "כף סו|פית", "kˈaf so|fˈit",
        stroke(27,20, 58,20, 66,22, 71,28, 72,37, 72,94)),
    TraceLetter('ם', "מם סו|פית", "mˈem so|fˈit",
        stroke(24,20, 61,20, 70,23, 73,32, 73,80, 28,80, 28,20)),
    TraceLetter('ן', "נון סו|פית", "nˈun so|fˈit",
        stroke(43,20, 51,20, 55,24, 55,94)),
    TraceLetter('ף', "פה סו|פית", "pˈe so|fˈit",
        stroke(30,20, 57,20, 66,23, 72,31, 73,42, 73,94),
        stroke(30,20, 27,37, 28,44, 35,48, 45,48)),
    TraceLetter('ץ', "צ|די סו|פית", "tsˈa|di so|fˈit",
        stroke(29,20, 49,52, 52,61, 52,94),
        stroke(73,20, 69,36, 62,46, 49,52)),
)

internal fun letterName(letter: Char): Reading = traceLetters.first { it.letter == letter }.reading
