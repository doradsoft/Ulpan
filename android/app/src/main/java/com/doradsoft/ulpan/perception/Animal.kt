package com.doradsoft.ulpan.perception

import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.speech.Reading

internal enum class Animal(
    val image: Int, val nameReading: Reading, val clean: Boolean, val shoulderCm: Int?,
) {
    COW(R.drawable.animal_cow, Reading("פ|רה", "pa|ʁˈa"), true, 143),
    SHEEP(R.drawable.animal_sheep, Reading("כ|בש", "kˈe|ves"), true, 69),
    GOAT(R.drawable.animal_goat, Reading("עז", "ʔˈez"), true, 78),
    DEER(R.drawable.animal_deer, Reading("א|ייל", "ʔa|jˈal"), true, 89),
    CAMEL(R.drawable.animal_camel, Reading("ג|מל", "ɡa|mˈal"), false, 200),
    DONKEY(R.drawable.animal_donkey, Reading("ח|מור", "χa|mˈoʁ"), false, 108),
    RABBIT(R.drawable.animal_rabbit, Reading("אר|נב", "ʔaʁ|nˈav"), false, 15),
    PIG(R.drawable.animal_pig, Reading("ח|זיר", "χa|zˈiʁ"), false, null),
}
