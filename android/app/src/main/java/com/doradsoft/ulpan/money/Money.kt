package com.doradsoft.ulpan.money

import com.doradsoft.ulpan.speech.Reading

/** Israeli money, by its value in agorot. Keep in sync with Swift. */
internal val coins = listOf(10, 50, 100, 200, 500, 1000)
internal val notes = listOf(2000, 5000, 10_000, 20_000)
internal val cash = coins + notes

private val male = listOf("", "ʔeχˈad", "ʃnˈej", "ʃloʃˈa", "ʔaʁbaʔˈa", "χamiʃˈa", "ʃiʃˈa", "ʃivʔˈa", "ʃmonˈa", "tiʃʔˈa", "ʔasaʁˈa")
private val teens = listOf("ʔaχˈad", "ʃnˈejm") + male.drop(3).dropLast(1)
private val tens = listOf("", "ʔˈeseʁ", "ʔesʁˈim", "ʃloʃˈim", "ʔaʁbaʔˈim", "χamiʃˈim", "ʃiʃˈim", "ʃivʔˈim", "ʃmonˈim", "tiʃʔˈim")

/** Words are joined by commas, so that a price is spoken as one unit. */
private fun shekels(n: Int): String {
    if (n == 1) return "ʃˈekel,ʔeχˈad"
    val parts = mutableListOf<String>()
    if (n >= 100) parts += if (n >= 200) "matˈajim" else "meʔˈa"
    val rest = n % 100
    val and = if (parts.isEmpty()) "" else "ve"
    when {
        rest == 0 -> Unit
        // "Two" is said in full after a hundred: מאה ושניים שקלים.
        rest <= 10 -> parts += and + if (rest == 2 && parts.isNotEmpty()) "ʃnˈajim" else male[rest]
        rest < 20 -> parts += "$and${teens[rest - 11]},ʔasˈaʁ"
        rest % 10 == 0 -> parts += and + tens[rest / 10]
        else -> parts += "${tens[rest / 10]},ve${if (rest % 10 == 2) "ʃnˈajim" else male[rest % 10]}"
    }
    return parts.joinToString(",") + ",ʃkalˈim"
}

/** ₪6.50 or 50 אג׳, the way an Israeli price tag shows it. */
internal fun moneyText(agorot: Int): String = when {
    agorot < 100 -> "$agorot\u00a0אג׳"
    agorot % 100 == 0 -> "₪${agorot / 100}"
    else -> "₪${agorot / 100}.${agorot % 100}"
}

internal fun moneyReading(agorot: Int): Reading {
    val whole = agorot / 100
    val part = agorot % 100
    val sound = when {
        whole == 0 -> "${tens[part / 10]},ʔaɡoʁˈot"
        part == 0 -> shekels(whole)
        part == 50 && whole == 1 -> "ʃˈekel,vaχˈetsi"
        part == 50 -> shekels(whole) + ",vaχˈetsi"
        else -> shekels(whole) + ",ve${tens[part / 10]},ʔaɡoʁˈot"
    }
    return Reading(moneyText(agorot), sound)
}

/** The fewest coins and notes for a sum. Taking the largest first is best with Israeli money. */
internal fun fewest(sum: Int): List<Int> {
    var rest = sum
    return buildList {
        for (piece in cash.asReversed()) while (rest >= piece) {
            add(piece)
            rest -= piece
        }
    }
}
