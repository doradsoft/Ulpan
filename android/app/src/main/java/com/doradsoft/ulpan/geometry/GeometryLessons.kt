package com.doradsoft.ulpan.geometry

import androidx.compose.ui.geometry.Offset
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.addition.numberReading
import com.doradsoft.ulpan.matching.MatchingPrompts
import com.doradsoft.ulpan.speech.Reading
import kotlin.math.sqrt
import kotlin.random.Random

internal class GeometryCard(
    val id: String,
    val diagram: Diagram,
    val label: Reading,
    val clue: Reading,
    val subtitle: String? = null,
)

internal class Lesson(val instruction: Reading, val tip: String, val cards: List<GeometryCard>) {
    val prompts = MatchingPrompts(
        instruction, Reading("ב|ח|רו את ה|תי|אור ה|מת|אים", "ba|χa|ʁˈu ʔˈet ha|te|ʔˈuʁ ha|mat|ʔˈim"),
        Reading("ב|ח|רו את ה|שר|טוט ה|מת|אים", "ba|χa|ʁˈu ʔˈet ha|siʁ|tˈut ha|mat|ʔˈim"),
        solved = "כל הכבוד! חיברתם את כל הזוגות",
        complete = "יישר כוח! השלמתם את כל הלוחות",
        next = "ללוח הבא", sources = listOf(tip),
    )
}

private enum class AngleKind(val label: Reading, val triangle: Reading, val clue: Reading) {
    ACUTE(Reading("ח|דה", "χa|dˈa"), Reading("חד ז|ווית", "χˈad za|vˈit"),
        Reading("פ|חות מ|תש|עים מ|ע|לות", "pa|χˈot mi|tiʃ|ʔˈim ma|ʔa|lˈot")),
    RIGHT(Reading("י|ש|רה", "je|ʃa|ʁˈa"), Reading("י|שר ז|ווית", "ja|ʃˈaʁ za|vˈit"),
        Reading("תש|עים מ|ע|לות", "tiʃ|ʔˈim ma|ʔa|lˈot")),
    OBTUSE(Reading("ק|הה", "ke|hˈa"), Reading("ק|הה ז|ווית", "ke|hˈe za|vˈit"),
        Reading("יו|תר מ|תש|עים מ|ע|לות", "jo|tˈeʁ mi|tiʃ|ʔˈim ma|ʔa|lˈot"));

    fun degrees(level: Difficulty, onTriangle: Boolean = false) = when (this) {
        ACUTE -> if (onTriangle) 72 else if (level == Difficulty.TEEN) 76 else 45
        RIGHT -> 90
        OBTUSE -> if (level == Difficulty.TEEN) 106 else 126
    }
}

private fun Random.rotation(level: Difficulty): Float = when (level) {
    Difficulty.LITTLE -> 0f
    Difficulty.BIG -> nextInt(-30, 31).toFloat()
    Difficulty.TEEN -> nextInt(360).toFloat()
    Difficulty.BABY -> error("Geometry starts at LITTLE")
}

internal fun triangleLessons(level: Difficulty, random: Random): List<Lesson> {
    fun triangle(apex: Float, height: Float, equal: Int) =
        Triangle(listOf(Offset(apex, -height), Offset(-50f, 0f), Offset(50f, 0f)), equal)
            .rotated(random.rotation(level))
    val sides = Lesson(
        Reading("ח|ב|רו כל מ|שו|לש ל|פי ה|צ|ל|עות", "χa|be|ʁˈu kol me|ʃu|lˈaʃ le|fˈi ha|ts|la|ʔˈot"),
        "סימנים זהים מציינים צלעות שוות באורכן",
        listOf(
            GeometryCard("equilateral", triangle(0f, 50f * sqrt(3f), 3),
                Reading("ש|ווה צ|ל|עות", "ʃa|vˈe ts|la|ʔˈot"),
                Reading("ש|לוש צ|ל|עות ש|וות", "ʃa|lˈoʃ ts|la|ʔˈot ʃa|vˈot")),
            GeometryCard("isosceles", triangle(0f, if (level == Difficulty.TEEN) 70f else 44f, 2),
                Reading("ש|ווה שו|ק|יים", "ʃa|vˈe ʃo|kˈa|jim"),
                Reading("רק שתי צ|ל|עות ש|וות", "ʁˈak ʃtˈej ts|la|ʔˈot ʃa|vˈot"), "כאן רק שתיים שוות"),
            GeometryCard("scalene", triangle(-22f, 42f, 0),
                Reading("שו|נה צ|ל|עות", "ʃo|nˈe ts|la|ʔˈot"),
                Reading("כל ה|צ|ל|עות שו|נות", "kol ha|ts|la|ʔˈot ʃo|nˈot")),
        ),
    )
    val angles = Lesson(
        Reading("ח|ב|רו ל|פי ה|ז|ווית ה|ג|דו|לה ב|יו|תר", "χa|be|ʁˈu le|fˈi ha|za|vˈit ha|ɡe|do|lˈa be|jo|tˈeʁ"),
        "במשולש חד זווית כל שלוש הזוויות קטנות מ־90°",
        AngleKind.entries.map { kind ->
            GeometryCard("triangle-${kind.name}",
                Triangle.withAngle(kind.degrees(level, onTriangle = true), 89f, random.rotation(level)),
                kind.triangle, kind.clue)
        },
    )
    return listOf(sides, angles)
}

internal fun angleLessons(level: Difficulty, random: Random): List<Lesson> = buildList {
    val tip = "זווית ישרה היא בת 90°\nזווית חדה קטנה ממנה וזווית קהה גדולה ממנה"
    add(Lesson(
        Reading("ח|ב|רו כל ז|ווית לש|מה", "χa|be|ʁˈu kol za|vˈit liʃ|mˈa"),
        tip,
        AngleKind.entries.map { kind ->
            GeometryCard("ray-${kind.name}", RayAngle(kind.degrees(level), random.rotation(level)),
                kind.label, kind.clue)
        },
    ))
    add(Lesson(
        Reading("ח|ב|רו ל|פי ה|ז|ווית ה|מ|סו|מ|נת", "χa|be|ʁˈu le|fˈi ha|za|vˈit ha|me|su|mˈe|net"),
        "התבוננו רק בזווית הכתומה שבמשולש",
        AngleKind.entries.map { kind ->
            GeometryCard("corner-${kind.name}",
                Triangle.withAngle(kind.degrees(level), 72f, random.rotation(level)),
                kind.label, kind.clue)
        },
    ))
    if (level == Difficulty.LITTLE) return@buildList
    val measures = if (level == Difficulty.TEEN) listOf(30, 60, 90, 120) else listOf(60, 90, 120)
    add(Lesson(
        Reading("ח|ב|רו כל ז|ווית ל|מס|פר ה|מ|ע|לות", "χa|be|ʁˈu kol za|vˈit le|mis|pˈaʁ ha|ma|ʔa|lˈot"),
        "כל מרווח בין שני סימנים על הקשת הוא 30°",
        measures.map { degrees ->
            val label = Reading("$degrees°", numberReading(degrees).ipa.replace(' ', ',') + ",maʔalˈot")
            GeometryCard("degrees-$degrees", RayAngle(degrees, 0f, graduated = true), label,
                Reading("ספ|רו את ה|מר|וו|חים", "sif|ʁˈu ʔet ha|miʁ|va|χˈim"))
        },
    ))
    add(Lesson(
        Reading("ח|ב|רו כל זוג ז|ווי|ות לש|מו", "χa|be|ʁˈu kol zˈuɡ za|vi|jˈot liʃ|mˈo"),
        "בכל שרטוט ישר חותך שני ישרים מקבילים\nהתבוננו בשתי הזוויות הכתומות",
        Relation.entries.map { relation ->
            GeometryCard("pair-${relation.name}", PairDiagram(Crossings.deal(level, random), relation),
                relation.title, relation.clue)
        },
    ))
}
