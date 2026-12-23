package com.doradsoft.ulpan.money

import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.maleCount
import com.doradsoft.ulpan.speech.spokenTens

/** Israeli money, by its value in agorot. Keep in sync with Swift. */
internal val coins = listOf(10, 50, 100, 200, 500, 1000)
internal val notes = listOf(2000, 5000, 10_000, 20_000)
internal val cash = coins + notes

private fun shekels(n: Int) = maleCount(n, "ʃˈekel", "ʃkalˈim")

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
        whole == 0 -> "${spokenTens[part / 10]},ʔaɡoʁˈot"
        part == 0 -> shekels(whole)
        part == 50 && whole == 1 -> "ʃˈekel,vaχˈetsi"
        part == 50 -> shekels(whole) + ",vaχˈetsi"
        else -> shekels(whole) + ",ve${spokenTens[part / 10]},ʔaɡoʁˈot"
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
