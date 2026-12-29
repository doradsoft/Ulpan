package com.doradsoft.ulpan.sanctity

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.jigsaw.PuzzleLayout
import com.doradsoft.ulpan.jigsaw.ShadowRound
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

// Rambam, Beit HaBechirah 7:11–22. Eretz Yisrael is the setting of these ten levels.
internal val degrees = listOf(
    Reading("ע|יי|רות מו|ק|פות חו|מה", "ʔa|ja|ʁˈot mu|ka|fˈot χo|mˈa"),
    Reading("י|רו|ש|לים", "je|ʁu|ʃa|lˈajim"),
    Reading("הר ה|בית", "hˈaʁ ha|bˈajit"),
    Reading("ה|חיל", "ha|χˈel"),
    Reading("עז|רת נ|שים", "ʔez|ʁˈat na|ʃˈim"),
    Reading("עז|רת יש|ר|אל", "ʔez|ʁˈat jis|ʁa|ʔˈel"),
    Reading("עז|רת כ|ה|נים", "ʔez|ʁˈat ko|ha|nˈim"),
    Reading("בין ה|או|לם ו|ל|מז|בח", "bˈejn ha|ʔu|lˈam ve|la|miz|bˈeaχ"),
    Reading("ה|הי|כל", "ha|hej|χˈal"),
    Reading("קו|דש ה|קו|ד|שים", "kˈo|deʃ ha|ko|da|ʃˈim"),
)
internal val camps = listOf(
    Reading("מ|ח|נה יש|ר|אל", "ma|χa|nˈe jis|ʁa|ʔˈel"),
    Reading("מ|ח|נה ל|וי|ה", "ma|χa|nˈe le|vi|jˈa"),
    Reading("מ|ח|נה שכי|נה", "ma|χa|nˈe ʃχi|nˈa"),
)

// Bamidbar 2 and 10:14–28. Only the four banners, no invented seating within a banner.
internal val banners = listOf(
    listOf(Reading("י|הו|דה", "je|hu|dˈa"), Reading("יש|ש|כר", "ji|sa|χˈaʁ"), Reading("ז|בו|לון", "ze|vu|lˈun")),
    listOf(Reading("ר|או|בן", "ʁe|ʔu|vˈen"), Reading("שמ|עון", "ʃim|ʔˈon"), Reading("גד", "ɡˈad")),
    listOf(Reading("אפ|רים", "ʔef|ʁˈajim"), Reading("מ|נ|שה", "me|na|ʃˈe"), Reading("בנ|י|מין", "bin|ja|mˈin")),
    listOf(Reading("דן", "dˈan"), Reading("א|שר", "ʔa|ʃˈeʁ"), Reading("נפ|ת|לי", "naf|ta|lˈi")),
)

internal enum class Formation(val title: String, val citation: String, val prompt: Reading) {
    INDIVIDUAL("ראשונים לציון · לפני ייסוד הרבנות הראשית", "שנות מינוי נבחרות · המוקדמת למעלה",
        Reading("מי הת|מ|נה רא|שון?", "mˈi hit|ma|nˈa ʁi|ʃˈon")),
    JOINT("תחילת הכהונה המשותפת · המוקדמת למעלה", "בכל זוג הראשון לציון ולצידו הרב הראשי האשכנזי",
        Reading("אי|זה זוג כי|הן קו|דם?", "ʔˈej|ze zˈuɡ ki|hˈen kˈo|dem")),
    RANKS("עשר קדושות בארץ ישראל · מן החוץ פנימה", "כלים א׳ ו׳–ט׳ · רמב״ם, בית הבחירה ז׳ י״ב–כ״ב",
        Reading("מה ס|דר ה|ק|דו|שות?", "ma sˈe|deʁ ha|ke|du|ʃˈot")),
    DESERT("במדבר · מסביב למשכן", "במדבר ב׳ · רמב״ם, בית הבחירה ז׳ י״א",
        Reading("הי|כן ח|נו ה|מ|ח|נות?", "hej|χˈan χa|nˈu ha|ma|χa|nˈot")),
    CITY("בירושלים · בימי בית המקדש", "רמב״ם, הלכות בית הבחירה ז׳ י״א",
        Reading("הי|כן ה|מ|ח|נות בי|רו|ש|לים?", "hej|χˈan ha|ma|χa|nˈot bi|ʁu|ʃa|lˈajim")),
    REST("בחניה · ארבעת הדגלים", "במדבר ב׳",
        Reading("ב|אי|זה צד ח|נה כל ש|בט?", "be|ʔˈej|ze tsˈad χa|nˈa kol ʃˈe|vet")),
    BOX("במסע · כתיבה · כבחניה", "רש״י לבמדבר י׳ כ״ה · ירושלמי עירובין ה׳ א׳",
        Reading("ב|אי|זה צד נ|סע כל ש|בט?", "be|ʔˈej|ze tsˈad na|sˈa kol ʃˈe|vet")),
    COLUMN("במסע · כקורה · לפי סדר הדגלים", "במדבר י׳ י״ד–כ״ח · רש״י שם כ״ה",
        Reading("מה ס|דר ה|ד|ג|לים?", "ma sˈe|deʁ ha|de|ɡa|lˈim")),
}

internal fun sanctityRounds(level: Difficulty, random: Random): List<Challenge> = listOf(
    SanctityRound(SanctityStage.TOUR, level, random),
    SanctityRound(SanctityStage.MAP, level, random),
    SacredRound(Formation.RANKS, degrees, level, random, 0),
)

internal fun campRounds(level: Difficulty, random: Random): List<SacredRound> {
    val formations = listOf(Formation.DESERT, Formation.CITY).let {
        if (level == Difficulty.LITTLE) it else it.shuffled(random)
    }
    return formations.map { SacredRound(it, camps, level, random) }
}

internal fun tribeRounds(level: Difficulty, random: Random): List<SacredRound> {
    val formations = listOf(Formation.REST, Formation.BOX, Formation.COLUMN).let {
        if (level == Difficulty.LITTLE) it else it.shuffled(random)
    }
    return formations.flatMap { formation ->
        val groups = banners.map { it.shuffled(random) }
        List(level.ordinal) { wave ->
            val turn = if (level == Difficulty.LITTLE || formation == Formation.COLUMN) 0 else random.nextInt(4)
            SacredRound(formation, groups.map { it[wave] }, level, random, compassTurn = turn)
        }
    }
}

internal class SacredRound(
    val formation: Formation, val labels: List<Reading>, val level: Difficulty, random: Random, val start: Int = 0,
    val appointments: List<Appointment> = emptyList(),
    val ranks: List<Int> = List(labels.size) { start + it },
    val compassTurn: Int = 0,
) : ShadowRound(labels.size, random, "sacred") {
    override val question = formation.prompt
    override val source = formation.title + "\n" + formation.citation
    override val varietyKey get() = "${formation.name}:${ranks.joinToString(",")}:${labels.joinToString(",") { it.text }}:$compassTurn"
    override val instruction = if (appointments.isEmpty()) "בחרו שם והניחו במקום המתאים" else "התאימו כל כרטיס לשנה שלו"
    override val selectedInstruction = "בחרו מקום בתרשים"
    override val minimumHeight = 520.dp
    override fun pieceReading(id: Int) = labels[id]
    override fun placeLabel(id: Int) = placeName(id)
    override fun hintLabel(id: Int) = pieceReading(id)
    override fun placeName(id: Int) = when (formation) {
        Formation.INDIVIDUAL, Formation.JOINT -> appointments[id].date
        Formation.RANKS -> "דרגה ${ranks[id] + 1}"
        Formation.DESERT -> listOf("דגלי השבטים", "סביב המשכן", "מחצר המשכן פנימה")[id]
        Formation.CITY -> listOf("משערי העיר עד הר הבית", "מהר הבית עד שער העזרה", "משער העזרה פנימה")[id]
        Formation.COLUMN -> listOf("ראשון", "שני", "שלישי", "רביעי")[id]
        else -> listOf("מזרח", "דרום", "מערב", "צפון")[id]
    }

    fun clue(id: Int): String = when {
        level == Difficulty.TEEN -> ""
        count == 4 && level == Difficulty.BIG -> "דגל " + banners[id].first().text
        level != Difficulty.LITTLE -> ""
        count == 3 && formation != Formation.RANKS -> listOf("חיצוני", "אמצעי", "פנימי")[id]
        else -> placeName(id)
    }

    override fun layout(width: Float, height: Float, dp: Float): PuzzleLayout {
        if (appointments.isNotEmpty()) return timelineLayout(width, height, dp)
        if (count == 10) return tenRingsLayout(width, height, dp)
        val side = width >= height * 1.3f
        val gap = minOf(9 * dp, width / 48, height / 48)
        val columns = if (side) 1 else if (count == 4) 2 else 3
        val rows = count / columns
        val w = if (side) minOf(width * .25f, 184 * dp) else (width + gap) / columns - gap
        val h = minOf(84 * dp, ((if (side) height else height * .30f) + gap) / rows - gap)
        val board = Rect(0f, 0f, if (side) width - w - gap else width,
            if (side) height else height - rows * (h + gap))
        val pockets = labels.indices.map { i ->
            val x = width - w - (i % columns) * (w + gap)
            val y = (if (side) (height - rows * (h + gap) + gap) / 2 else board.bottom + gap) + i / columns * (h + gap)
            Rect(x, y, x + w, y + h)
        }
        val targets = labels.indices.map { i ->
            val (x, y) = target(i)
            val hw = board.width * if (count == 3) .244f else if (formation == Formation.COLUMN) .31f else .167f
            val hh = board.height * if (formation == Formation.COLUMN) .105f else .132f
            Rect(board.width * x - hw, board.height * y - hh, board.width * x + hw, board.height * y + hh)
        }
        return PuzzleLayout(board, pockets, targets)
    }

    /** Unified 10-ring layout: non-overlapping concentric rings + 2x5 target grid + 10-piece tray. */
    private fun tenRingsLayout(width: Float, height: Float, dp: Float): PuzzleLayout {
        val side = width >= height * 1.15f
        val gap = minOf(6f * dp, width / 64f, height / 64f).coerceAtLeast(2f)
        val board: Rect
        val pockets: List<Rect>
        if (side) {
            val trayW = minOf(width * 0.34f, 300f * dp)
            val pw = (trayW - gap) / 2f
            val ph = minOf(62f * dp, (height - gap * 4f) / 5f)
            val trayTop = (height - (ph * 5f + gap * 4f)) / 2f
            board = Rect(0f, 0f, width - trayW - gap, height)
            pockets = labels.indices.map { i ->
                val x = width - pw - (i % 2) * (pw + gap)
                val y = trayTop + (i / 2) * (ph + gap)
                Rect(x, y, x + pw, y + ph)
            }
        } else {
            val cols = 5
            val rows = 2
            val pw = (width - gap * (cols - 1)) / cols
            val ph = minOf(60f * dp, (height * 0.34f - gap) / rows)
            val used = rows * ph + (rows + 1) * gap
            board = Rect(0f, 0f, width, height - used)
            pockets = labels.indices.map { i ->
                val x = width - pw - (i % cols) * (pw + gap)
                val y = board.bottom + gap + (i / cols) * (ph + gap)
                Rect(x, y, x + pw, y + ph)
            }
        }
        val ringFraction = if (side) 0.38f else 0.35f
        val slotsLeft = board.width * ringFraction + gap
        val slotsW = board.width - slotsLeft - gap
        val sw = (slotsW - gap) / 2f
        val sh = minOf(62f * dp, (board.height - gap * 6f) / 5f)
        val slotsTop = (board.height - (sh * 5f + gap * 4f)) / 2f
        val targets = labels.indices.map { i ->
            val colFromLeft = 1 - i / 5 // 0..4 on right column, 5..9 on left column (RTL order)
            val row = i % 5
            val x = slotsLeft + colFromLeft * (sw + gap)
            val y = slotsTop + row * (sh + gap)
            Rect(x, y, x + sw, y + sh)
        }
        return PuzzleLayout(board, pockets, targets)
    }

    fun target(i: Int) = when {
        count == 3 -> .737f to (.20f + i * .30f)
        formation == Formation.COLUMN -> .56f to (.143f + i * .238f)
        else -> listOf(.817f to .5f, .5f to .84f, .183f to .5f, .5f to .16f)[(i + compassTurn) % 4]
    }

    @Composable override fun Background(modifier: Modifier) {
        if (appointments.isNotEmpty()) Timeline(modifier) else Diagram(this, modifier)
    }
    @Composable override fun Piece(id: Int, selected: Boolean, modifier: Modifier) =
        if (appointments.isNotEmpty()) AppointmentPlate(appointments[id], true, level == Difficulty.LITTLE,
            selected, false, false, modifier)
        else NamePlate(labels[id].text, clue(id), selected, false, false, modifier)
    @Composable override fun Shadow(id: Int, filled: Boolean, wrong: Boolean, hint: Boolean, modifier: Modifier) =
        if (appointments.isNotEmpty()) AppointmentPlate(appointments[id], filled || hint, true,
            hint && !filled, filled, wrong, modifier)
        else NamePlate(if (filled || hint) labels[id].text else placeName(id),
            if (filled || hint) placeName(id) else "", hint && !filled, filled, wrong, modifier)
}
