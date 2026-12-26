package com.doradsoft.ulpan.memory

import com.doradsoft.ulpan.pictures.PictureScene
import com.doradsoft.ulpan.speech.Reading

internal class MemorySubject(
    val name: Reading,
    val left: Int, val top: Int, val right: Int, val bottom: Int,
)

// Reuse the painting's reviewed spoken name. The frame can include more than the
// search hit area, e.g. show the whole camel even though the clue points to its head.
private fun PictureScene.frame(label: String, x: Int, y: Int, rx: Int, ry: Int): MemorySubject {
    val detail = details.single { it.name.text == label }
    return MemorySubject(detail.name, x - rx, y - ry, x + rx, y + ry)
}

// Physical painting coordinates, also exported to iOS by ios/tools/visual.py.
internal val PictureScene.memorySubject: MemorySubject get() = when (this) {
    PictureScene.EDEN -> frame("מפל", 679, 167, 64, 57)
    PictureScene.RAINBOW -> frame("קשת", 165, 105, 128, 104)
    PictureScene.SHEPHERDS -> frame("עץ", 155, 66, 49, 36)
    PictureScene.WELL -> frame("דלי", 116, 177, 35, 43)
    PictureScene.CAMELS -> frame("גמל", 125, 256, 88, 92)
    PictureScene.STEW -> frame("עדשים", 503, 311, 113, 85)
    PictureScene.FLOCKS -> frame("כד", 590, 281, 28, 32)
    PictureScene.SHELTERS -> frame("תמרים", 71, 82, 28, 34)
    PictureScene.SHEAVES -> frame("אלומה", 552, 363, 86, 80)
    PictureScene.COWS -> frame("פרח מים", 680, 411, 32, 22)
    PictureScene.GIFTS -> frame("חמור", 328, 320, 47, 69)
    PictureScene.DOE -> frame("אילה", 472, 106, 81, 57)
    PictureScene.SIX_BABIES -> frame("תינוק", 417, 201, 67, 64)
    PictureScene.MOSES_BASKET -> frame("תיבה", 664, 169, 72, 43)
    PictureScene.BURNING_BUSH -> frame("להבה", 409, 111, 44, 79)
    PictureScene.STAFF_SNAKE -> frame("נחש", 661, 140, 89, 63)
    PictureScene.STRAW -> frame("קש", 241, 245, 51, 42)
    PictureScene.BRICKMAKERS -> frame("סל מלא", 666, 80, 60, 51)
    PictureScene.WATER_SEARCH -> frame("מעדר", 262, 212, 46, 51)
    PictureScene.WILD_BEASTS -> frame("אריה", 315, 128, 98, 102)
    PictureScene.HAIL -> frame("אבן ברד", 526, 71, 78, 70)
    PictureScene.LOCUSTS -> frame("חגב מעופף", 90, 85, 62, 45)
    PictureScene.VESSELS -> frame("כד זהב", 612, 202, 52, 55)
    PictureScene.MATZOT -> frame("מצה", 580, 315, 130, 57)
    PictureScene.PILLARS -> frame("עמוד אש", 528, 111, 60, 110)
    PictureScene.SEA_CROSSING -> frame("צדף", 124, 395, 29, 20)
    PictureScene.ELIM -> frame("מעיין", 135, 360, 65, 32)
    PictureScene.QUAIL -> frame("שליו", 545, 310, 58, 55)
    PictureScene.HOREB -> frame("מטה", 503, 80, 93, 45)
    PictureScene.MOSES_TENT -> frame("פתח האוהל", 402, 124, 125, 46)
    PictureScene.EAGLE -> frame("נשר", 473, 72, 79, 66)
    PictureScene.SINAI -> frame("ברק", 655, 127, 42, 50)
    PictureScene.ARK -> frame("ארנב", 237, 386, 32, 37)
    PictureScene.CAMP -> frame("דקל", 697, 69, 53, 67)
    PictureScene.HARVEST -> frame("גלגל", 111, 274, 39, 39)
}

/** Curated plus detail-derived crops per painting so replays draw fresh memory cards. */
internal fun PictureScene.memorySubjects(): List<MemorySubject> {
    val primary = memorySubject
    val extras = details.filter { it.name.text != primary.name.text }.map { d ->
        val rx = maxOf(d.rx, 40).coerceAtMost(width / 5)
        val ry = maxOf(d.ry, 36).coerceAtMost(height / 4)
        val left = (d.x - rx).coerceIn(0, width - rx * 2)
        val top = (d.y - ry).coerceIn(0, height - ry * 2)
        MemorySubject(d.name, left, top, (left + rx * 2).coerceAtMost(width), (top + ry * 2).coerceAtMost(height))
    }
    return listOf(primary) + extras
}
