package com.doradsoft.ulpan.clock

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.addition.numberReading
import com.doradsoft.ulpan.speech.Reading
import kotlin.math.roundToInt
import kotlin.random.Random

/** Minutes since twelve on a twelve-hour dial. Angles increase clockwise from the top. */
internal data class ClockTime(val minutes: Int) {
    init { require(minutes in 0 until 720 && minutes % 5 == 0) }

    val hour get() = (minutes / 60 + 11) % 12 + 1
    val minute get() = minutes % 60
    val digital get() = "$hour:" + minute.toString().padStart(2, '0')
    val hourAngle get() = minutes * .5f
    val minuteAngle get() = minute * 6f

    fun shift(by: Int) = ClockTime((minutes + by).mod(720))

    fun atMark(angle: Float, hand: Hand, step: Int): ClockTime {
        val unit = if (hand == Hand.HOUR) 30f else 6f * step
        val mark = (angle / unit).roundToInt()
        return when (hand) {
            Hand.HOUR -> ClockTime(mark.mod(12) * 60 + minute)
            Hand.MINUTE -> ClockTime(minutes - minute + (mark * step).mod(60))
        }
    }

    // A drag turns the hands relative to where the child grabbed them. The minute
    // hand can pass twelve in either direction, carrying the hour hand with it.
    fun turn(degrees: Float, hand: Hand, step: Int): ClockTime = when (hand) {
        Hand.HOUR -> shift((degrees / 30f).roundToInt() * 60)
        Hand.MINUTE -> shift((degrees / (6f * step)).roundToInt() * step)
    }

    fun reading(): Reading {
        val h = clockNumber(hour)
        return when (minute) {
            0 -> Reading("${h.first} ב|די|וק", "${h.second} be|di|jˈuk")
            15 -> Reading("${h.first} ו|ר|בע", "${h.second} va|ʁˈe|va")
            30 -> Reading("${h.first} ו|ח|צי", "${h.second} va|χˈe|tsi")
            else -> if (minute > 30) {
                val next = clockNumber(hour % 12 + 1)
                val (spelling, sound) = if (minute == 45) "ר|בע" to "ʁˈe|va"
                else clockNumber(60 - minute).let { "${it.first} ד|קות" to "${it.second} da|kˈot" }
                val prefix = if (hour == 1 || hour == 7 || hour == 11) "li" else "le"
                Reading("$spelling ל|${next.first}", "$sound $prefix|${next.second}")
            } else {
                val m = clockNumber(minute)
                Reading("${h.first} ו|${m.first} ד|קות", "${h.second} ve|${m.second} da|kˈot")
            }
        }
    }
}

// Preserve the app's numeral syllables and word boundaries when adding prefixes.
internal fun clockNumber(value: Int): Pair<String, String> {
    val n = numberReading(value)
    fun marked(word: String, spans: List<IntRange>) = buildString {
        for (range in spans) {
            if (range.first > 0) append(if (word[range.first - 1] == ' ') ' ' else '|')
            append(word.substring(range))
        }
    }
    return marked(n.text, n.syllables) to marked(n.ipa, n.sounds)
}

internal enum class Hand { HOUR, MINUTE }

internal fun clockRounds(level: Difficulty, random: Random): List<ClockRound> {
    val step = when (level) {
        Difficulty.LITTLE -> 60
        Difficulty.BIG -> 15
        Difficulty.TEEN -> 5
        Difficulty.BABY -> error("Clock lessons start at LITTLE")
    }
    val hours = (0..11).shuffled(random)
    val minutes = when (step) {
        60 -> List(8) { 0 }
        15 -> {
            val quarters = listOf(0, 15, 30, 45)
            quarters.shuffled(random).zip(quarters.shuffled(random)).flatMap { listOf(it.first, it.second) }
        }
        else -> {
            // Mix non-quarter five-minute marks with 1–2 quarter/o'clock marks so all 5-minute marks stay practiced.
            val nonQuarters = listOf(5, 10, 20, 25, 35, 40, 50, 55).shuffled(random)
            val quarters = listOf(0, 15, 30, 45).shuffled(random)
            val qCount = random.nextInt(0, 3)
            (nonQuarters.take(8 - qCount) + quarters.take(qCount)).shuffled(random)
        }
    }
    return minutes.mapIndexed { i, minute ->
        val target = ClockTime(hours[i] * 60 + minute)
        if (i % 2 == 0) {
            val choices = when (step) {
                60 -> {
                    val hour = if (random.nextBoolean()) 60 else -60
                    listOf(0, hour, listOf(-180, -120, 120, 180).random(random)).map(target::shift)
                }
                else -> {
                    // Vary distractor patterns so the target is not always the middle minute of three same-hour choices.
                    val nearHour = if (minute >= 35) 60 else if (minute <= 25 && minute > 0) -60
                        else if (random.nextBoolean()) 60 else -60
                    val mirrored = ClockTime((target.minutes - minute + (60 - minute) % 60).mod(720))
                    val swappedMinute = ((target.hour % 12) * 5 / step * step) % 60
                    val swappedHour = (minute / 5) % 12
                    val swapped = ClockTime(swappedHour * 60 + swappedMinute)
                    val candidateSets = listOf(
                        listOf(target.shift(nearHour), target.shift(step), target.shift(-step)),
                        listOf(target.shift(nearHour), target.shift(step), target.shift(2 * step)),
                        listOf(target.shift(nearHour), target.shift(-step), target.shift(-2 * step)),
                        listOf(target.shift(nearHour), mirrored, target.shift(if (random.nextBoolean()) step else -step)),
                        listOf(target.shift(nearHour), swapped, target.shift(if (random.nextBoolean()) step else -step)),
                        listOf(target.shift(60), target.shift(-60), target.shift(if (random.nextBoolean()) step else -step)),
                    )
                    val distractors = candidateSets.shuffled(random)
                        .first { set -> (set + target).distinct().size == 4 }
                    distractors + target
                }
            }
            ClockRound(target, step, target, choices.shuffled(random))
        } else {
            val startHour = (hours[i] + random.nextInt(1, 12)) % 12
            val startMinute = if (step == 60) 0 else ((0 until 60 step step) - minute).random(random)
            ClockRound(target, step, ClockTime(startHour * 60 + startMinute), emptyList())
        }
    }
}
