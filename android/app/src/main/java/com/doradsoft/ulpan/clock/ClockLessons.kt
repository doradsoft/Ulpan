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
        return ClockHandsRound(ClockTime(hour * 60 + minute), random)
    }

    return buildList {
        addAll(pairs[0])
        add(ClockDialRound(marks.take(blanks), minutes = false, random))
        addAll(pairs[1])
        add(hands(minutes[0]))
        addAll(pairs[2])
        add(ClockDialRound(marks.takeLast(blanks), minutes = step != 60, random))
        addAll(pairs[3])
        add(hands(minutes[1]))
    }
}
