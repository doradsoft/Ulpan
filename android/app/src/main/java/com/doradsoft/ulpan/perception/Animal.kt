package com.doradsoft.ulpan.perception

import com.doradsoft.ulpan.HebrewDay
import com.doradsoft.ulpan.Occasion
import com.doradsoft.ulpan.Parasha
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.speech.Reading

internal enum class Animal(
    val image: Int,
    val nameReading: Reading,
    val clean: Boolean,
    val shoulderCm: Int?,
    val dates: Set<Occasion> = emptySet(),
    val parashot: Set<Parasha> = emptySet(),
) {
    COW(R.drawable.animal_cow, Reading("פ|רה", "pa|ʁˈa"), true, 143,
        parashot = setOf(Parasha.MIKETZ, Parasha.CHUKAT, Parasha.VAYIKRA)),
    SHEEP(R.drawable.animal_sheep, Reading("כ|בש", "kˈe|ves"), true, 69,
        dates = setOf(Occasion.PESACH, Occasion.HIGH_HOLIDAYS),
        parashot = setOf(Parasha.VAYERA, Parasha.VAYETZEI, Parasha.BO, Parasha.VAYIKRA, Parasha.PINCHAS)),
    GOAT(R.drawable.animal_goat, Reading("עז", "ʔˈez"), true, 78,
        dates = setOf(Occasion.HIGH_HOLIDAYS, Occasion.PESACH),
        parashot = setOf(Parasha.TOLDOT, Parasha.VAYETZEI, Parasha.VAYESHEV, Parasha.BO, Parasha.ACHAREI_MOT)),
    DEER(R.drawable.animal_deer, Reading("א|ייל", "ʔa|jˈal"), true, 89,
        parashot = setOf(Parasha.VAYECHI, Parasha.REEH)),
    CAMEL(R.drawable.animal_camel, Reading("ג|מל", "ɡa|mˈal"), false, 200,
        parashot = setOf(Parasha.CHAYEI_SARA, Parasha.VAYISHLACH, Parasha.VAYESHEV, Parasha.SHEMINI, Parasha.REEH)),
    DONKEY(R.drawable.animal_donkey, Reading("ח|מור", "χa|mˈoʁ"), false, 108,
        parashot = setOf(Parasha.VAYERA, Parasha.VAYIGASH, Parasha.VAYECHI, Parasha.BO, Parasha.MISHPATIM, Parasha.BALAK)),
    RABBIT(R.drawable.animal_rabbit, Reading("אר|נב", "ʔaʁ|nˈav"), false, 15,
        parashot = setOf(Parasha.SHEMINI, Parasha.REEH)),
    PIG(R.drawable.animal_pig, Reading("ח|זיר", "χa|zˈiʁ"), false, 80,
        parashot = setOf(Parasha.SHEMINI, Parasha.REEH)),
    GAZELLE(R.drawable.animal_gazelle, Reading("צבי", "tsvˈi"), true, 65,
        parashot = setOf(Parasha.REEH)),
    IBEX(R.drawable.animal_ibex, Reading("י|על", "ja|ʔˈel"), true, 85,
        parashot = setOf(Parasha.REEH)),
    BUFFALO(R.drawable.animal_buffalo, Reading("ת|או ה|מים", "te|ʔˈo ha|mˈajim"), true, 165,
        parashot = setOf(Parasha.REEH)),
    LION(R.drawable.animal_lion, Reading("אר|יה", "ʔaʁ|jˈe"), false, 115,
        parashot = setOf(Parasha.VAYECHI, Parasha.BALAK, Parasha.VEZOT_HABERACHA)),
    ZEBRA(R.drawable.animal_zebra, Reading("זב|רה", "zˈeb|ʁa"), false, 135),
    ELEPHANT(R.drawable.animal_elephant, Reading("פיל", "pˈil"), false, 300);

    fun matches(today: HebrewDay) = dates.any { today in it } || parashot.any { it in today.parashot }
}
