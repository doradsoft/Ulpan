package com.doradsoft.ulpan.clock

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import kotlin.random.Random

/** Each read-and-set pair is followed by a chance to build part of the clock. */
internal fun clockLessons(level: Difficulty, random: Random): List<Challenge> {
    val pairs = clockRounds(level, random).chunked(2)
    val blanks = when (level) {
        Difficulty.LITTLE -> 3
        Difficulty.BIG -> 6
        Difficulty.TEEN -> 12
        Difficulty.BABY -> error("Clock lessons start at LITTLE")
    }
    val marks = (0..11).shuffled(random)
    val spareHours = ((0..11).toList() - pairs.flatten().map { it.target.hour % 12 }).shuffled(random).toMutableList()
    val step = pairs.first().first().step
    val minutes = if (step == 60) listOf(0, 0) else (step until 60 step step).shuffled(random)

    fun hands(minute: Int): ClockHandsRound {
        // Keep the two destinations distinct, even as the short hand approaches the next hour.
        val hour = spareHours.first { (minute / 5 - it).mod(12) >= 2 }
        spareHours.remove(hour)
        return ClockHandsRound(ClockTime(hour * 60 + minute), random, hideNumerals = level == Difficulty.TEEN)
    }

    val checkpoints: List<Challenge> = listOf(
        ClockDialRound(marks.take(blanks), minutes = false, random),
        hands(minutes[0]),
        ClockDialRound(marks.takeLast(blanks), minutes = step != 60, random),
        hands(minutes[1]),
    ).let { if (level == Difficulty.LITTLE) it else it.shuffled(random) }

    return buildList {
        for (i in 0..3) {
            val pair = if (level == Difficulty.LITTLE) pairs[i] else pairs[i].shuffled(random)
            addAll(pair)
            add(checkpoints[i])
        }
    }
}
