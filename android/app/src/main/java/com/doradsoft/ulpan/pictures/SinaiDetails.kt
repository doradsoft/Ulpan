package com.doradsoft.ulpan.pictures

// Keep the staff blue, the water flowing and the camp on the far bank.
internal val shemot17Details = listOf(
    detail(505, 83, 72, 30, "מ|טה", "ma|tˈe"),
    detail(729, 229, 60, 21, "או|ה|לים", "ʔo|ha|lˈim", scaleBy(1.65f)),
    detail(327, 302, 56, 54, "מ|ים", "mˈa|jim", tint(Hue.BLUE)),
    detail(737, 101, 52, 40, "פס|גה", "pis|ɡˈa", mirror()),
    detail(656, 256, 22, 17, "שיח", "sˈiaχ", copyFrom(613, 257)),
    detail(144, 104, 44, 44, "ס|דק", "sˈe|dek", mirror()),
    detail(444, 397, 42, 31, "א|בן", "ʔˈe|ven", scaleBy(1.75f)),
    detail(88, 381, 62, 48, "ס|לע", "sˈe|laʔ", tint(Hue.RED)),
)

// The opening and the poles distinguish the central tent from the smaller ones behind it.
internal val shemot18Details = listOf(
    detail(399, 134, 82, 26, "פ|תח ה|או|הל", "pˈe|taχ ha|ʔˈo|hel",
        tint(Hue.BLUE, 320, 108, 376, 121, 437, 128, 475, 121, 467, 145, 446, 149, 387, 134, 337, 119)),
    detail(392, 241, 47, 44, "מט|פ|חת", "mit|pˈa|χat",
        tint(Hue.GREEN, 354, 268, 367, 227, 384, 206, 409, 204, 428, 222, 432, 266, 417, 280, 385, 271)),
    detail(190, 373, 45, 68, "פ|סים", "pa|sˈim",
        tint(Hue.RED, 145, 435, 165, 350, 195, 322, 222, 315, 196, 386, 187, 441)),
    detail(587, 259, 49, 48, "תל|ת|לים", "tal|ta|lˈim", scaleBy(1.5f)),
    detail(259, 315, 28, 27, "ק|שר", "kˈe|ʃeʁ", scaleBy(1.75f)),
    detail(302, 46, 23, 22, "מוט", "mˈot", scaleBy(1.65f)),
    detail(731, 28, 61, 28, "ע|נן", "ʔa|nˈan", mirror()),
    detail(692, 219, 35, 26, "כי|סוי ראש", "ki|sˈuj ʁˈoʃ", tint(Hue.BLUE)),
)

// The upper panel illustrates the comparison. The lower one shows the camps at the sea.
internal val shemot19Details = listOf(
    detail(477, 66, 61, 48, "נ|שר", "nˈe|ʃeʁ"),
    detail(710, 266, 47, 52, "ע|מוד אש", "ʔa|mˈud ʔˈeʃ", scaleBy(1.55f)),
    detail(151, 139, 56, 31, "חץ", "χˈets", scaleBy(1.6f)),
    detail(301, 42, 42, 39, "גו|זל", "ɡo|zˈal", scaleBy(1.55f)),
    detail(121, 414, 35, 35, "גל|גל", "ɡal|ɡˈal", tint(Hue.RED)),
    detail(568, 421, 21, 28, "כד", "kˈad",
        tint(Hue.BLUE, 558, 405, 573, 403, 575, 413, 581, 427, 576, 438, 562, 439, 554, 431, 561, 414)),
    detail(414, 427, 34, 22, "סל", "sˈal", tint(Hue.GREEN)),
    detail(368, 289, 64, 56, "ע|נן", "ʔa|nˈan", mirror()),
)

internal val shemot20Details = listOf(
    detail(657, 128, 37, 48, "ב|רק", "ba|ʁˈak", mirror()),
    detail(300, 134, 48, 49, "פס|גה", "pis|ɡˈa", scaleBy(1.55f)),
    detail(481, 68, 70, 39, "ל|ה|בה", "le|ha|vˈa", scaleBy(1.6f)),
    detail(492, 392, 61, 56, "גלי|מה", "ɡli|mˈa",
        tint(Hue.BLUE, 432, 393, 451, 358, 482, 351, 517, 348, 533, 365, 552, 445, 434, 445)),
    detail(235, 326, 30, 29, "כי|פה", "ki|pˈa",
        tint(Hue.GREEN, 213, 337, 226, 311, 244, 301, 255, 309, 248, 332, 222, 345)),
    detail(551, 166, 55, 47, "ע|שן", "ʔa|ʃˈan", mirror()),
    detail(697, 285, 35, 32, "מצ|נ|פת", "mits|nˈe|fet", tint(Hue.RED)),
    detail(44, 142, 42, 43, "קר|ני ש|מש", "kaʁ|nˈej ʃˈe|meʃ"),
)
