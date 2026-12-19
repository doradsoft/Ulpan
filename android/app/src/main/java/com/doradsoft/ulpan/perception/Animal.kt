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
    GAZELLE(R.drawable.animal_gazelle, Reading("צבי", "tsvˈi"), true, null),
    IBEX(R.drawable.animal_ibex, Reading("י|על", "ja|ʔˈel"), true, null),
    BUFFALO(R.drawable.animal_buffalo, Reading("ת|או ה|מים", "te|ʔˈo ha|mˈajim"), true, null),
    LION(R.drawable.animal_lion, Reading("אר|יה", "ʔaʁ|jˈe"), false, null),
    ZEBRA(R.drawable.animal_zebra, Reading("זב|רה", "zˈeb|ʁa"), false, null),
    ELEPHANT(R.drawable.animal_elephant, Reading("פיל", "pˈil"), false, null),
}
