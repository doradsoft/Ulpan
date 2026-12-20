package com.doradsoft.ulpan.pictures

// The canvas for Genesis is 800 × 450. Trace fabric contours so only the cloth changes.
internal val chapter45 = listOf(
    detail(624, 214, 39, 39, "שמי|כה", "smi|χˈa",
        tint(Hue.GREEN, 602, 184, 623, 187, 657, 192, 646, 218, 641, 247, 591, 241, 592, 209)),
    detail(464, 126, 23, 25, "מפ|רש", "mif|ʁˈas",
        tint(Hue.RED, 455, 104, 471, 124, 475, 137, 455, 134, 459, 124)),
    detail(259, 83, 41, 25, "פי|ר|מי|דה", "pi|ʁa|mˈi|da", scaleBy(.52f)),
    detail(649, 350, 51, 41, "סל", "sˈal", scaleBy(.64f)),
    detail(144, 156, 29, 29, "ב|דים", "ba|dˈim",
        tint(Hue.BLUE, 138, 139, 172, 143, 164, 157, 132, 153)),
    detail(527, 167, 29, 19, "כד", "kˈad",
        tint(Hue.BLUE, 523, 152, 535, 152, 532, 158, 546, 165, 544, 177, 522, 182, 514, 173, 518, 161)),
    detail(404, 84, 28, 31, "ד|קל", "dˈe|kel", scaleBy(1.8f)),
    detail(184, 415, 54, 25, "ס|לע", "sˈe|laʔ", copyFrom(293, 424)),
    detail(745, 76, 42, 63, "ע|מו|דים", "ʔa|mu|dˈim"),
    detail(321, 313, 53, 51, "ח|מור", "χa|mˈoʁ"),
    detail(47, 363, 43, 45, "פר|חים", "pʁa|χˈim"),
)

internal val chapter49 = listOf(
    detail(462, 39, 22, 22, "חו|תם", "χo|tˈam", tint(Hue.BLUE)),
    detail(354, 65, 60, 37, "סר|טים", "sʁa|tˈim",
        tint(Hue.GREEN, 302, 94, 329, 71, 391, 53, 350, 47, 324, 56, 334, 39, 357, 37,
            378, 46, 396, 51, 401, 61, 338, 71)),
    detail(655, 190, 20, 32, "ד|גל", "dˈe|ɡel",
        tint(Hue.RED, 645, 175, 662, 176, 658, 216, 644, 211)),
    detail(778, 117, 20, 23, "תו|רן", "tˈo|ʁen", copyFrom(732, 116)),
    detail(695, 277, 46, 44, "ד|קל", "dˈe|kel", scaleBy(.53f)),
    detail(200, 166, 50, 33, "ז|נב", "za|nˈav", scaleBy(.53f)),
    detail(200, 51, 56, 36, "הר", "hˈaʁ", mirror()),
    detail(601, 383, 51, 32, "ס|לע", "sˈe|laʔ", copyFrom(701, 403)),
    detail(87, 68, 53, 36, "מ|צו|דה", "me|tsu|dˈa"),
    detail(306, 322, 35, 38, "פר|סות", "pʁa|sˈot"),
    detail(500, 113, 45, 40, "אי|לה", "ʔaja|lˈa"),
)

// These three illustrations have a 750 × 500 canvas.
internal val arkDetails = listOf(
    detail(502, 79, 117, 42, "גג", "ɡˈaɡ",
        tint(Hue.RED, 389, 116, 475, 82, 612, 41, 573, 78, 474, 96)),
    detail(366, 338, 37, 20, "צ|בים", "tsa|vˈim", copyFrom(306, 343)),
    detail(694, 368, 38, 29, "צי|פו|רים", "tsi|po|ʁˈim", copyFrom(624, 379)),
    detail(74, 338, 53, 22, "קי|פו|דים", "ki|po|dˈim", mirror()),
    detail(421, 450, 63, 28, "בר|וו|זים", "baʁ|va|zˈim", mirror()),
    detail(397, 203, 39, 37, "ס|לע", "sˈe|laʔ", scaleBy(.53f)),
    detail(255, 175, 24, 36, "מ|פל", "ma|pˈal", copyFrom(203, 175)),
    detail(675, 67, 27, 31, "הר", "hˈaʁ", scaleBy(1.85f)),
    detail(92, 252, 63, 51, "פי|לים", "pi|lˈim"),
    detail(231, 386, 36, 34, "אר|נב", "ʔaʁ|nˈav"),
    detail(213, 302, 38, 30, "זב|רה", "zˈeb|ʁa"),
    detail(594, 258, 42, 49, "א|יי|לים", "ʔa|ja|lˈim"),
)

internal val campDetails = listOf(
    detail(246, 245, 37, 36, "ש|טיח", "ʃa|tˈiaχ",
        tint(Hue.GREEN, 225, 222, 268, 226, 260, 260, 218, 254)),
    detail(155, 307, 25, 36, "כד", "kˈad",
        tint(Hue.BLUE, 144, 276, 165, 275, 163, 282, 174, 292, 169, 314, 161, 337, 145, 338, 135, 296, 146, 282)),
    detail(576, 195, 72, 36, "סכך", "sχˈaχ",
        tint(Hue.RED, 514, 186, 570, 188, 637, 177, 644, 184, 591, 222, 544, 209)),
    detail(628, 417, 53, 30, "ס|לע", "sˈe|laʔ", mirror()),
    detail(100, 49, 28, 40, "ת|מ|רים", "te|ma|ʁˈim", scaleBy(.50f)),
    detail(331, 163, 28, 33, "ע|שן", "ʔa|ʃˈan", scaleBy(1.85f)),
    detail(473, 187, 52, 35, "או|הל", "ʔˈo|hel",
        tint(Hue.BLUE, 425, 176, 476, 157, 517, 171, 500, 181, 462, 177)),
    detail(55, 370, 36, 35, "סל", "sˈal", scaleBy(.58f)),
    detail(523, 42, 56, 37, "פס|גה", "pis|ɡˈa"),
    detail(624, 273, 32, 23, "ט|לה", "ta|lˈe"),
    detail(697, 71, 48, 59, "ד|קל", "dˈe|kel"),
)

internal val harvestDetails = listOf(
    detail(116, 45, 35, 40, "א|פר|ס|קים", "ʔa|faʁ|se|kˈim", tint(Hue.GREEN)),
    detail(673, 196, 29, 32, "שמי|כה", "smi|χˈa",
        tint(Hue.GREEN, 660, 174, 699, 176, 689, 199, 689, 220, 652, 218, 651, 193)),
    detail(111, 274, 42, 42, "גל|גל", "ɡal|ɡˈal", scaleBy(.53f)),
    detail(573, 191, 29, 49, "ש|ער", "ʃˈa|ʔaʁ",
        tint(Hue.BLUE, 554, 145, 588, 151, 589, 234, 557, 237)),
    detail(106, 388, 54, 27, "כ|ל|ניות", "ka|la|njˈot", tint(Hue.VIOLET)),
    detail(515, 46, 44, 41, "ד|קל", "dˈe|kel", scaleBy(.53f)),
    detail(387, 58, 66, 32, "ב|תים", "ba|tˈim", mirror()),
    detail(565, 456, 38, 33, "פר|חים", "pʁa|χˈim", copyFrom(521, 414)),
    detail(329, 183, 38, 32, "ע|נ|בים", "ʔa|na|vˈim"),
    detail(253, 124, 47, 38, "עץ ז|ית", "ʔˈets zˈa|jit"),
    detail(475, 302, 56, 42, "מד|ר|גות", "mad|ʁe|ɡˈot"),
)
