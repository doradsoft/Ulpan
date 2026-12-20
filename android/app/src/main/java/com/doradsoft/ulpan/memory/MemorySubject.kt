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
    PictureScene.ARK -> frame("ארנב", 237, 386, 32, 37)
    PictureScene.CAMP -> frame("דקל", 697, 69, 53, 67)
    PictureScene.HARVEST -> frame("גלגל", 111, 274, 39, 39)
}
