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

    private fun maleNumber(n: Int): Phrase {
        phrases["m$n"]?.let { return it }
        if (n >= 100) {
            val h = phrases.getValue("m" + n / 100 * 100)
            val rem = n % 100
            if (rem == 0) return h
            return Phrase(n.toString(), h.pronunciation + ",ve" + maleNumber(rem).pronunciation)
        }
        val tens = phrases.getValue("m" + n / 10 * 10)
        val ones = phrases.getValue("m" + n % 10)
        return Phrase(n.toString(), tens.pronunciation + ",ve" + ones.pronunciation)
    }

    private fun mSlot(n: Int) = if (n == 2) "mc2" else "m$n"

    private fun line(key: String, vararg slots: String): Reading {
        var (spelling, ipa) = phrases.getValue(key)
        for (slot in slots) {
            val word = phrases[slot] ?: maleNumber(slot.removePrefix("m").toInt())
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
            if (level == Difficulty.LITTLE) {
                objects.shuffled(random).take(5).mapIndexed { index, item ->
                    val add = operations[index]
                    // A positive addition cannot end at one, nor a subtraction at ten.
                    val result = remaining.filter { if (add) it > 1 else it < 10 }.random(random)
                    remaining.remove(result)
                    littleStory(item, add, result, random)
                }
            } else {
                val chosen = objects.shuffled(random).take(3)
                val stories = chosen.mapIndexed { index, item -> story(item, operations[index], level, random) }
                (stories + listOf(weightStory(level, random), depositStory(level, random))).shuffled(random)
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

    /** Gross, net and tare weight problems (#63) in grams and kilograms. */
    private fun weightStory(level: Difficulty, random: Random): Problem {
        val gramContainers = listOf(
            Triple("bowl_flour", "bowl_empty", "flour"),
            Triple("jar_jam", "jar_empty", "jam"),
            Triple("jar_honey", "jar_empty", "honey"),
        )
        val kgContainers = listOf("crate_empty" to "oranges", "basket_empty" to "apples")
        if (level == Difficulty.BIG) {
            return when (random.nextInt(3)) {
                0 -> {
                    val (full, empty, content) = gramContainers.random(random)
                    val tare = listOf(150, 200, 250, 300).random(random)
                    val net = listOf(350, 400, 450, 500, 550, 600, 650).random(random)
                    val gross = net + tare
                    Problem(
                        listOf(line("g_gross_f", full, "m$gross"), line("g_tare_f", empty, "m$tare"), line("g_ask_net", content)),
                        options(net, random, gross + tare, net + 50, net - 50, tare),
                        net.toString(), "נטו שווה ברוטו פחות טרה", "ברוטו = נטו + טרה",
                    )
                }
                1 -> {
                    val (empty, fruit) = kgContainers.random(random)
                    val tare = (2..5).random(random)
                    val net = (8..22).random(random)
                    val gross = net + tare
                    Problem(
                        listOf(line("kg_tare_m", empty, mSlot(tare)), line("kg_add_net", mSlot(net), fruit), line("kg_ask_gross")),
                        options(gross, random, net - tare, gross + tare, net),
                        gross.toString(), "ברוטו שווה נטו ועוד טרה", "ברוטו = נטו + טרה",
                    )
                }
                else -> {
                    val (full, empty, content) = gramContainers.random(random)
                    val tare = listOf(150, 200, 250, 300, 350).random(random)
                    val net = listOf(350, 400, 450, 500, 550, 600).random(random)
                    val gross = net + tare
                    Problem(
                        listOf(line("g_gross_f", full, "m$gross"), line("g_net_f", content, "m$net"), line("g_ask_tare", empty)),
                        options(tare, random, gross + net, tare + 50, tare - 50, net),
                        tare.toString(), "טרה שווה ברוטו פחות נטו", "ברוטו = נטו + טרה",
                    )
                }
            }
        }
        return when (random.nextInt(3)) {
            0 -> {
                val boxes = (3..6).random(random)
                val tare = (2..4).random(random)
                val net = (5..12).random(random)
                val totalGross = boxes * (net + tare)
                Problem(
                    listOf(
                        line("kg_multi_boxes", mSlot(boxes)),
                        line("kg_each_tare_net", mSlot(tare), mSlot(net)),
                        line("kg_ask_total_gross"),
                    ),
                    options(totalGross, random, boxes * net, boxes * net + tare, boxes * (net - tare)),
                    totalGross.toString(), "חברו טרה ונטו לארגז אחד והכפילו במספר הארגזים", "ברוטו = נטו + טרה",
                )
            }
            1 -> {
                val boxes = (3..6).random(random)
                val tare = (2..4).random(random)
                val net = (6..12).random(random)
                val grossEach = net + tare
                val totalNet = boxes * net
                Problem(
                    listOf(
                        line("kg_multi_boxes", mSlot(boxes)),
                        line("kg_each_gross_tare", mSlot(grossEach), mSlot(tare)),
                        line("kg_ask_total_net"),
                    ),
                    options(totalNet, random, boxes * grossEach, boxes * grossEach - tare, boxes * (grossEach + tare)),
                    totalNet.toString(), "החסירו את הטרה מהברוטו לכל ארגז והכפילו במספר הארגזים", "ברוטו = נטו + טרה",
                )
            }
            else -> {
                val (full, empty, content) = gramContainers.random(random)
                val kg = listOf(1, 2).random(random)
                val tare = listOf(200, 250, 300, 350, 400, 450).random(random)
                val net = kg * 1000 - tare
                Problem(
                    listOf(line("kg_to_g_gross", full, mSlot(kg)), line("g_tare_f", empty, "m$tare"), line("g_ask_net", content)),
                    options(net, random, kg * 1000 + tare, net + 100, net - 100),
                    net.toString(), "המירו קילוגרם לגרם (1,000 גרם לק״ג) והחסירו את הטרה", "1 ק״ג = 1,000 גרם · נטו = ברוטו − טרה",
                )
            }
        }
    }

    /** Israeli bottle deposit problems (#65): 30 agorot regular, 1.20 ILS reusable glass. */
    private fun depositStory(level: Difficulty, random: Random): Problem {
        val pairs = listOf(
            2 to 2, 4 to 4, 6 to 1, 6 to 6, 8 to 3, 10 to 5, 12 to 2, 14 to 4, 16 to 1, 20 to 5,
        )
        if (level == Difficulty.BIG && random.nextBoolean()) {
            val shekels = listOf(3, 6, 9, 12, 15).random(random)
            val bottles = shekels * 100 / 30
            return Problem(
                listOf(line("dep_count_a", mSlot(shekels)), line("dep_ask_bottles")),
                options(bottles, random, shekels * 3, bottles + 10, maxOf(2, bottles - 10)),
                bottles.toString(), "המירו שקלים לאגורות וחלקו ב־30 אגורות לבקבוק", "חוק הפיקדון: 30 אג׳ לבקבוק או פחית רגילים",
            )
        }
        val (regular, glass) = pairs.random(random)
        val totalShekels = (regular * 30 + glass * 120) / 100
        return if (level == Difficulty.TEEN && random.nextBoolean()) {
            Problem(
                listOf(line("dep_rev_a", mSlot(regular)), line("dep_rev_b", mSlot(totalShekels)), line("dep_ask_glass")),
                options(glass, random, glass + 1, glass + 2, maxOf(1, glass - 1)),
                glass.toString(), "החסירו את פיקדון הבקבוקים הרגילים מהסכום וחלקו ב־1.20 ₪",
                "חוק הפיקדון: 30 אג׳ לרגיל · 1.20 ₪ לזכוכית רב־פעמי",
            )
        } else {
            Problem(
                listOf(line("dep_mix_a", mSlot(regular)), line("dep_mix_b", mSlot(glass)), line("dep_ask_shekels")),
                options(totalShekels, random, totalShekels + 3, maxOf(1, totalShekels - 3), regular + glass),
                totalShekels.toString(), "הכפילו כל סוג בסכום הפיקדון שלו וחברו לשקלים",
                "חוק הפיקדון: 30 אג׳ לרגיל · 1.20 ₪ לזכוכית רב־פעמי",
            )
        }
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
