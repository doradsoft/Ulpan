package com.doradsoft.ulpan.problems

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.speech.Reading
import kotlin.math.abs
import kotlin.random.Random

internal data class ScratchTable(val rows: List<String>, val headers: List<String>)

internal data class Problem(
    val lines: List<Reading>,
    val choices: List<String>,
    val answer: String,
    val hint: String,
    val source: String,
    val table: ScratchTable? = null,
    val startingCount: Int? = null,
) {
    fun matches(index: Int): Boolean? = choices.getOrNull(index)?.let { it == answer }
}

private data class Phrase(val spelling: String, val pronunciation: String) {
    val text get() = spelling.replace("|", "")
}

private fun options(result: Int, random: Random, vararg mistakes: Int): List<String> {
    val neighbours = listOf(1, 2, 3, 5, 10).flatMap { listOf(result - it, result + it) }
    val pool = mistakes.toList().shuffled(random) + neighbours.shuffled(random)
    val wrong = pool.distinct().filter { it > 0 && it != result }.take(3)
    return (wrong + result).shuffled(random).map { it.toString() }
}

/** The marked lines, including grammatical number forms, are shared with Swift. */
internal class ProblemBook(tsv: String) {
    private val phrases = tsv.lineSequence().filter { it.isNotBlank() }.associate {
        val (key, spelling, ipa) = it.split('\t')
        key to Phrase(spelling, ipa)
    }

    private fun line(key: String, vararg slots: String): Reading {
        var (spelling, ipa) = phrases.getValue(key)
        for (slot in slots) {
            val word = phrases[slot] ?: run {
                // Male numbers over 20 may combine tens and units. Highlight the numeral as a whole.
                val n = slot.removePrefix("m").toInt()
                val tens = phrases.getValue("m" + n / 10 * 10)
                val ones = phrases.getValue("m" + n % 10)
                Phrase(n.toString(), tens.pronunciation + ",ve" + ones.pronunciation)
            }
            spelling = spelling.replaceFirst("@", word.spelling)
            ipa = ipa.replaceFirst("@", word.pronunciation)
        }
        return Reading(spelling, ipa)
    }

    fun deal(game: Game, level: Difficulty, random: Random): List<Problem> = when (game) {
        Game.WORD_PROBLEMS -> {
            val objects = listOf("cookies", "stickers", "marbles", "sweets", "bananas", "rolls", "notebooks", "cards")
            val operations = listOf(true, false, true, false, random.nextBoolean()).shuffled(random)
            val remaining = (1..10).toMutableList()
            objects.shuffled(random).take(5).mapIndexed { index, item ->
                val add = operations[index]
                if (level == Difficulty.LITTLE) {
                    // A positive addition cannot end at one, nor a subtraction at ten.
                    val result = remaining.filter { if (add) it > 1 else it < 10 }.random(random)
                    remaining.remove(result)
                    littleStory(item, add, result, random)
                } else story(item, add, level, random)
            }
        }
        Game.TRAVEL -> {
            val riders = listOf("david", "uri", "yosef", "yaakov", "meir", "yoel", "noam", "amit", "itai", "alon")
                .shuffled(random)
            riders.chunked(2).map { (a, b) -> travel(a, b, level == Difficulty.TEEN, random) }
        }
        Game.ELECTRIC_POWER -> {
            val devices = listOf("motor", "fan", "screen", "speaker", "lamp", "fridge", "oven", "heater", "pump", "mixer")
                .shuffled(random)
            val targets = if (level == Difficulty.TEEN) {
                val pool = listOf("currentGap", "voltageGap", "powerGap", "total")
                listOf("currentGap", "voltageGap", "powerGap") + List(2) { pool.random(random) }
            } else {
                listOf("total", "powerGap", "total", "powerGap", if (random.nextBoolean()) "total" else "powerGap")
            }
            val order = targets.shuffled(random)
            devices.chunked(2).mapIndexed { i, (a, b) -> electric(a, b, order[i], random) }
        }
        else -> error("Unknown word problem game")
    }

    private fun littleStory(item: String, add: Boolean, result: Int, random: Random): Problem {
        val start = (if (add) 1 until result else (result + 1)..10).random(random)
        fun counted(key: String, amount: Int) = if (amount == 1) line(key, "one_$item", "f1")
            else line(key, "f$amount", item)
        val rows = listOf(
            counted(if (start == 1) "initialOne" else "initial", start),
            counted(if (add) "add" else "take", abs(result - start)),
            line("now", item),
        )
        val wrong = (1..10).filter { abs(it - result) in 1..4 }.shuffled(random).take(2)
        val choices = (wrong + result).shuffled(random).map { it.toString() }
        val hint = if (add) "הוסיפו את הנקודות הזהובות לירוקות" else "ספרו את הנקודות שלא נמחקו"
        return Problem(rows, choices, result.toString(), hint, "הקשיבו לסיפור ובחרו תשובה", startingCount = start)
    }

    private fun story(item: String, add: Boolean, level: Difficulty, random: Random): Problem {
        val bags = (4..9).random(random)
        val count = (5..9).random(random)
        val total = bags * count
        val rows = mutableListOf(line("pack", "f$bags", "f$count", item))
        // Every seven consecutive integers contain a multiple of three.
        val valid = (3..9).flatMap { delta ->
            val remaining = total + if (add) delta else -delta
            val divisors = if (level == Difficulty.TEEN) (3..9).filter { remaining % it == 0 } else listOf(1)
            divisors.map { delta to it }
        }
        val (change, groups) = valid.random(random)
        val clue = "הכפילו את מספר השקיות בכמות שבכל אחת" +
            (if (add) ", הוסיפו" else ", החסירו") + (if (groups > 1) " ואז חלקו" else "")
        rows += line(if (add) "add" else "take", "f$change", item)
        if (groups > 1) rows += line(if (add) "share" else "rest", "f$groups")
        rows += line(if (groups > 1) "each" else "now", item)
        val net = total + if (add) change else -change
        val result = net / groups
        return Problem(rows, options(result, random, total / groups, (2 * total - net) / groups),
            result.toString(), clue, "קראו את הסיפור ובחרו את התשובה")
    }

    private fun travel(a: String, b: String, delayStart: Boolean, random: Random): Problem {
        // Each offered speed divides 60, so the trip always takes a whole number of minutes.
        val speeds = (if (delayStart) listOf(6, 10, 12, 15, 20, 30, 60) else listOf(10, 12, 15, 20, 30)).shuffled(random)
        // Signed delay of rider B relative to rider A.
        val delay = if (!delayStart) 0 else (3..9).random(random) * if (random.nextBoolean()) 1 else -1
        val km = (3..12).random(random)
        val timeA = km * 60 / speeds[0]
        val other = (3..12).filter { it != km && abs(timeA - it * 60 / speeds[1] - delay) >= 2 }.random(random)
        val timeB = other * 60 / speeds[1] + delay
        val rows = listOf(
            when {
                delay > 0 -> line("later", b, "f$delay", a)
                delay < 0 -> line("later", a, "f" + abs(delay), b)
                else -> line("together")
            },
            line("ride", a, "m$km", "m" + speeds[0]),
            line("ride", b, "m$other", "m" + speeds[1]),
            line("first"),
        )
        val names = listOf(a, b).map { phrases.getValue(it).text }
        val gap = abs(timeA - timeB)
        val withoutDelay = abs(timeA - (timeB - delay))
        val wrong = if (withoutDelay >= 2 && withoutDelay != gap) withoutDelay
            else (maxOf(2, gap - 5)..gap + 5).filter { it != gap }.random(random)
        fun choice(name: String, minutes: Int) = "$name · $minutes דק׳"
        return Problem(rows, names.flatMap { listOf(choice(it, gap), choice(it, wrong)) }.shuffled(random),
            choice(names[if (timeA < timeB) 0 else 1], gap),
            "הכפילו את הדרך ב־60 וחלקו במהירות" + if (delayStart) ". הוסיפו את האיחור" else ". השוו זמנים",
            "כל רוכב נע במהירות קבועה",
            ScratchTable(names, listOf("דרך\nק״מ", "מהירות\nקמ״ש", "זמן\nדקות")))
    }

    private fun electric(a: String, b: String, target: String, random: Random): Problem {
        val volts = listOf(3, 4, 5, 6, 8, 9, 12, 15).shuffled(random)
        val amps = (3..9).shuffled(random)
        val i1 = amps[0]
        val i2 = amps[1]
        val v1 = volts.first { it * i1 < 100 }
        val v2 = volts.first { it != v1 && it * i2 < 100 && it * i2 != v1 * i1 }
        val p1 = v1 * i1
        val p2 = v2 * i2
        fun device(name: String, v: Int, i: Int) = when (target) {
            "currentGap" -> line("current", name, "m" + v * i, "m$v")
            "voltageGap" -> line("voltage", name, "m" + v * i, "m$i")
            else -> line("power", name, "m$v", "m$i")
        }
        val (result, clue) = when (target) {
            "currentGap" -> abs(i1 - i2) to "חלקו כל הספק במתח והשוו את הזרמים"
            "voltageGap" -> abs(v1 - v2) to "חלקו כל הספק בזרם והשוו את המתחים"
            "powerGap" -> abs(p1 - p2) to "הכפילו מתח בזרם לכל מכשיר וחשבו את ההפרש"
            else -> (p1 + p2) to "הכפילו מתח בזרם לכל מכשיר וחברו את ההספקים"
        }
        val choices = when (target) {
            "currentGap" -> options(result, random, i1 + i2, maxOf(i1, i2))
            "voltageGap" -> options(result, random, v1 + v2, maxOf(v1, v2))
            "powerGap" -> options(result, random, p1 + p2, if (random.nextBoolean()) p1 else p2)
            else -> options(result, random, abs(p1 - p2), if (random.nextBoolean()) p1 else p2, result + i1)
        }
        return Problem(listOf(device(a, v1, i1), device(b, v2, i2), line(target)),
            choices, result.toString(), clue, "שני המכשירים פועלים בזרם ישר קבוע",
            ScratchTable(listOf(a, b).map { phrases.getValue(it).text },
                listOf("מתח\nוולט", "זרם\nאמפר", "הספק\nואט")))
    }
}
