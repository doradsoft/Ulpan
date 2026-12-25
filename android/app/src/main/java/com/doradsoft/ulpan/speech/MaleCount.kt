package com.doradsoft.ulpan.speech

private val male = listOf("", "ʔeχˈad", "ʃnˈej", "ʃloʃˈa", "ʔaʁbaʔˈa", "χamiʃˈa", "ʃiʃˈa", "ʃivʔˈa", "ʃmonˈa", "tiʃʔˈa", "ʔasaʁˈa")
private val hundreds = listOf("", "meʔˈa", "matˈajim") + listOf("ʃlˈoʃ", "ʔaʁbˈa", "χamˈeʃ", "ʃˈeʃ", "ʃvˈa", "ʃmˈone", "tʃˈa").map { "$it,meʔˈot" } + "ʔˈelef"
private val teens = listOf("ʔaχˈad", "ʃnˈejm") + male.drop(3).dropLast(1)
/** Ten is feminine, for ten agorot. */
internal val spokenTens = listOf("", "ʔˈeseʁ", "ʔesʁˈim", "ʃloʃˈim", "ʔaʁbaʔˈim", "χamiʃˈim", "ʃiʃˈim", "ʃivʔˈim", "ʃmonˈim", "tiʃʔˈim")

/**
 * The IPA of 1 to 1000 masculine units, such as shekels or centimeters. Words are joined by commas,
 * so that the whole amount is spoken as one unit. Keep in sync with Swift.
 */
internal fun maleCount(n: Int, one: String, many: String): String {
    if (n == 1) return "$one,ʔeχˈad"
    val parts = mutableListOf<String>()
    if (n >= 100) parts += hundreds[n / 100]
    val rest = n % 100
    val and = if (parts.isEmpty()) "" else "ve"
    when {
        rest == 0 -> Unit
        // "Two" is said in full after a hundred: מאה ושניים שקלים.
        rest <= 10 -> parts += and + if (rest == 2 && parts.isNotEmpty()) "ʃnˈajim" else male[rest]
        rest < 20 -> parts += "$and${teens[rest - 11]},ʔasˈaʁ"
        rest % 10 == 0 -> parts += and + spokenTens[rest / 10]
        else -> parts += "${spokenTens[rest / 10]},ve${if (rest % 10 == 2) "ʃnˈajim" else male[rest % 10]}"
    }
    return parts.joinToString(",") + ",$many"
}
