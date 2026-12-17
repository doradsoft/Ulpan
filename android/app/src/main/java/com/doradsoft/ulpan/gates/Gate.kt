package com.doradsoft.ulpan.gates

import com.doradsoft.ulpan.speech.Reading

enum class Gate(spelling: String, pronunciation: String) {
    JAFFA("ש|ער י|פו", "ʃˈa|ʔaʁ jˈa|fo"),
    DAMASCUS("ש|ער שכם", "ʃˈa|ʔaʁ ʃχˈem"),
    ZION("ש|ער צ|יון", "ʃˈa|ʔaʁ tsi|jˈon"),
    MERCY("ש|ער ה|ר|ח|מים", "ʃˈa|ʔaʁ ha|ʁa|χa|mˈim"),
    DUNG("ש|ער ה|אש|פות", "ʃˈa|ʔaʁ ha|ʔaʃ|pˈot"),
    LIONS("ש|ער ה|א|ר|יות", "ʃˈa|ʔaʁ ha|ʔa|ʁa|jˈot"),
    NEW("ה|ש|ער ה|ח|דש", "ha|ʃˈa|ʔaʁ he|χa|dˈaʃ"),
    FLOWERS("ש|ער ה|פר|חים", "ʃˈa|ʔaʁ ha|pʁa|χˈim");

    val reading = Reading(spelling, pronunciation)
    val label get() = reading.text
}
