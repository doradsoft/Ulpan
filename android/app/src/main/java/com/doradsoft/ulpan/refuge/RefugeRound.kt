package com.doradsoft.ulpan.refuge

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.jigsaw.PuzzleLayout
import com.doradsoft.ulpan.jigsaw.ShadowRound
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

// Positions on the 1000 × 1200 illustration are schematic. The three pairs
// follow Joshua 20:7–8 and Makkot 9b. The eastern sites in particular are uncertain.
internal enum class RefugeCity(
    val city: Reading, val region: String, val clue: Reading,
    val west: Boolean, val x: Int, val y: Int,
) {
    KEDESH(Reading("ק|דש", "kˈe|deʃ"), "הגליל",
        Reading("ק|דש ב|ג|ליל", "kˈe|deʃ ba|ɡa|lˈil"), true, 523, 196),
    SHECHEM(Reading("שכם", "ʃχˈem"), "הר אפרים",
        Reading("שכם ב|הר אפ|ר|ים", "ʃχˈem be|hˈaʁ ʔef|ʁˈa|jim"), true, 425, 621),
    HEBRON(Reading("חב|רון", "χev|ʁˈon"), "הר יהודה",
        Reading("חב|רון ב|הר י|הו|דה", "χev|ʁˈon be|hˈaʁ je|hu|dˈa"), true, 350, 932),
    GOLAN(Reading("גו|לן", "ɡo|lˈan"), "הבשן",
        Reading("גו|לן ב|ב|שן", "ɡo|lˈan ba|ba|ʃˈan"), false, 715, 243),
    RAMOTH(Reading("רא|מות", "ʁa|mˈot"), "הגלעד",
        Reading("רא|מות ב|גל|עד", "ʁa|mˈot ba|ɡil|ʔˈad"), false, 730, 577),
    BEZER(Reading("ב|צר", "bˈe|tseʁ"), "המישור",
        Reading("ב|צר ב|א|רץ ה|מי|שור", "bˈe|tseʁ be|ʔˈe|ʁets ha|mi|ʃˈoʁ"), false, 691, 900),
}

internal fun refugeRounds(level: Difficulty, random: Random): List<RefugeRound> {
    require(level != Difficulty.BABY)
    val all = RefugeCity.entries
    if (level != Difficulty.LITTLE) return listOf(RefugeRound(all, level, random))

    // Visit each side first, then practise both together. Every city appears exactly twice.
    val (west, east) = all.partition { it.west }
    val mixed = west.shuffled(random).take(2) + east.random(random)
    val boards = listOf(west, east).shuffled(random) + listOf(mixed, all - mixed.toSet()).shuffled(random)
    return boards.map { RefugeRound(it, level, random) }
}

internal class RefugeRound(
    val cities: List<RefugeCity>, private val level: Difficulty, random: Random,
) : ShadowRound(cities.size, random, "refuge") {
    override val minimumHeight = 560.dp
    override val boardWidth = 1100.dp
    override val question = Reading("אי|פה נמ|צ|אות ע|רי ה|מק|לט?",
        "ʔˈej|fo nim|tsa|ʔˈot ʔa|ʁˈej ha|mik|lˈat")
    override val instruction = "גררו שם של עיר אל המפה"
    override val selectedInstruction = "בחרו את מקום העיר במפה"
    override val source = "יהושע כ׳, ז׳–ח׳ · מכות ט׳ ע״ב\nהמיקומים במפה משוערים"

    override fun pieceReading(id: Int) = cities[id].let { if (level == Difficulty.LITTLE) it.clue else it.city }
    override fun placeLabel(id: Int) = cities[id].region.takeUnless { level == Difficulty.TEEN }
    override fun hintLabel(id: Int) = cities[id].city
    override fun placeName(id: Int): String {
        val city = cities[id]
        val side = if (city.west) "ממערב לירדן" else "ממזרח לירדן"
        val area = if (level == Difficulty.TEEN) when (city) {
            RefugeCity.KEDESH, RefugeCity.GOLAN -> "צפון"
            RefugeCity.SHECHEM, RefugeCity.RAMOTH -> "מרכז"
            RefugeCity.HEBRON, RefugeCity.BEZER -> "דרום"
        } else city.region
        return "$area · $side"
    }

    override fun layout(width: Float, height: Float, dp: Float): PuzzleLayout {
        // A map always has absolute east and west. Only the loose cards read right to left.
        val side = width >= 360 * dp && width > height
        val columns = when {
            !side -> 3
            cities.size == 3 || height >= 500 * dp && width < height * 1.24f -> 1
            else -> 2
        }
        val rows = cities.size / columns
        val gap = minOf(10 * dp, width / 48, height / 42)
        val cardW = minOf(164 * dp, ((if (side) width * .4f else width) - gap * (columns - 1)) / columns)
        val cardH = if (side) minOf(100 * dp, cardW * .8f, (height - (rows - 1) * gap) / rows)
            else minOf(84 * dp, maxOf(50 * dp, height * .125f), height * .33f / rows)
        val rackW = (cardW + gap) * columns - gap
        val rackH = (cardH + gap) * rows - gap
        val freeW = if (side) width - rackW - 2 * gap else width
        val freeH = if (side) height else height - rackH - 2 * gap
        val mapW = minOf(freeW, freeH * 1.12f)
        val mapH = minOf(freeH, freeW * 1.34f)
        val board = Rect(Offset((freeW - mapW) / 2, (freeH - mapH) / 2), Size(mapW, mapH))
        val x = if (side) board.right + gap * 2 else (width - rackW) / 2
        val y = if (side) (height - rackH) / 2 else board.bottom + gap * 2
        val pockets = cities.indices.map { i ->
            Rect(Offset(x + (columns - 1 - i % columns) * (cardW + gap), y + i / columns * (cardH + gap)),
                Size(cardW, cardH))
        }
        val targets = cities.map { city ->
            val w = minOf(162 * dp, mapW * .275f)
            val h = minOf(mapH * .25f, maxOf(48 * dp, minOf(80 * dp, mapH * .125f)))
            // Keep tags on the outer sides of their pins so the river remains visible.
            val anchor = Offset(board.left + city.x * mapW / 1000, board.top + city.y * mapH / 1200)
            Rect(anchor - Offset(w * if (city.west) .92f else .08f, h / 2), Size(w, h))
        }
        return PuzzleLayout(board, pockets, targets)
    }

    @Composable
    override fun Background(modifier: Modifier) = RefugeMap(modifier)

    @Composable
    override fun Piece(id: Int, selected: Boolean, modifier: Modifier) =
        CityCard(cities[id], selected, level == Difficulty.LITTLE, modifier)

    @Composable
    override fun Shadow(id: Int, filled: Boolean, wrong: Boolean, hint: Boolean, modifier: Modifier) =
        CityPin(cities[id], filled, wrong, hint, level != Difficulty.TEEN, modifier)
}
