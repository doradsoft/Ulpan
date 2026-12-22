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

    fun degrees(level: Difficulty, random: Random, largest: Boolean = false) = when (this) {
        // With adjacent sides of 100 and 89 the marked angle is largest above 63.6°.
        ACUTE -> when {
            level == Difficulty.TEEN -> random.nextInt(74, 84)
            largest -> random.nextInt(68, 78)
            else -> random.nextInt(36, 67)
        }
        RIGHT -> 90
        OBTUSE -> if (level == Difficulty.TEEN) random.nextInt(98, 110) else random.nextInt(112, 137)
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
        Reading("ח|ב|רו כל מ|שו|לש ל|פי ה|צל|עות", "χa|be|ʁˈu kol me|ʃu|lˈaʃ le|fˈi ha|tsla|ʔˈot"),
        "סימנים זהים מציינים צלעות שוות באורכן",
        listOf(
            GeometryCard("equilateral", triangle(0f, 50f * sqrt(3f), 3),
                Reading("ש|ווה צל|עות", "ʃa|vˈe tsla|ʔˈot"),
                Reading("ש|לוש צל|עות ש|וות", "ʃa|lˈoʃ tsla|ʔˈot ʃa|vˈot")),
            GeometryCard("isosceles", triangle(0f, if (random.nextBoolean()) {
                if (level == Difficulty.TEEN) random.nextInt(104, 126).toFloat()
                else random.nextInt(114, 138).toFloat()
            } else {
                if (level == Difficulty.TEEN) random.nextInt(61, 76).toFloat()
                else random.nextInt(34, 55).toFloat()
            }, 2),
                Reading("ש|ווה שו|ק|יים", "ʃa|vˈe ʃo|kˈa|jim"),
                Reading("רק שתי צל|עות ש|וות", "ʁˈak ʃtˈej tsla|ʔˈot ʃa|vˈot"), "כאן רק שתיים שוות"),
            GeometryCard("scalene", triangle(random.nextInt(14, 28) * (if (random.nextBoolean()) 1f else -1f),
                random.nextInt(38, 56).toFloat(), 0),
                Reading("שו|נה צל|עות", "ʃo|nˈe tsla|ʔˈot"),
                Reading("כל ה|צל|עות שו|נות", "kol ha|tsla|ʔˈot ʃo|nˈot")),
        ),
    )
    val angles = Lesson(
        if (level == Difficulty.LITTLE)
            Reading("ח|ב|רו את ה|מ|שו|לש ל|סוג ש|לו ל|פי ה|ז|ווית ה|מ|סו|מ|נת",
                "χa|be|ʁˈu ʔet ha|me|ʃu|lˈaʃ la|sˈuɡ ʃe|lˈo le|fˈi ha|za|vˈit ha|me|su|mˈe|net")
        else Reading("ח|ב|רו את ה|מ|שו|לש ל|סוג ש|לו", "χa|be|ʁˈu ʔet ha|me|ʃu|lˈaʃ la|sˈuɡ ʃe|lˈo"),
        "במשולש חד זווית כל שלוש הזוויות קטנות מ־90°",
        AngleKind.entries.map { kind ->
            val deg = kind.degrees(level, random, largest = true)
            // Keep the marked angle strictly largest: for acute angles, adjacent side must stay close to 100.
            val len = if (kind == AngleKind.ACUTE) random.nextInt(86, 97).toFloat()
                else random.nextInt(70, 96).toFloat()
            GeometryCard("triangle-${kind.name}",
                Triangle.withAngle(deg, len, random.rotation(level),
                    highlight = level != Difficulty.TEEN, mirror = random.nextBoolean()),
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
            GeometryCard("ray-${kind.name}", RayAngle(kind.degrees(level, random), random.rotation(level)),
                kind.label, kind.clue)
        },
    ))
    add(Lesson(
        Reading("ח|ב|רו ל|פי ה|ז|ווית ה|מ|סו|מ|נת", "χa|be|ʁˈu le|fˈi ha|za|vˈit ha|me|su|mˈe|net"),
        "התבוננו רק בזווית הכתומה שבמשולש",
        AngleKind.entries.map { kind ->
            GeometryCard("corner-${kind.name}",
                Triangle.withAngle(kind.degrees(level, random), random.nextInt(66, 94).toFloat(),
                    random.rotation(level), mirror = random.nextBoolean()),
                kind.label, kind.clue)
        },
    ))
    if (level == Difficulty.LITTLE) return@buildList
    val measures = (30..150 step 30).shuffled(random).take(if (level == Difficulty.TEEN) 4 else 3)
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
            GeometryCard("pair-${relation.name}", PairDiagram(Crossings.deal(level, random, relation), relation),
                relation.title, relation.clue)
        },
    ))
}
