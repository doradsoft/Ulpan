package com.doradsoft.ulpan.writing

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

internal fun traceRounds(difficulty: Difficulty, random: Random): List<Challenge> {
    val letters = when (difficulty) {
        Difficulty.BABY, Difficulty.LITTLE -> traceLetters.filter { it.letter !in "ךםןףץ" }
        Difficulty.BIG, Difficulty.TEEN -> traceLetters
    }
    return letters.shuffled(random).take(5).map { TraceRound(it, difficulty) }
}

internal class TraceRound(val model: TraceLetter, difficulty: Difficulty) : Challenge {
    override val question = model.prompt
    override val readings = listOf(model.reading)
    override val source = "התחילו בנקודה והמשיכו בכיוון החץ"

    // Distance between successive dashes in the 100-unit notebook square.
    val dashSpacing = when (difficulty) {
        Difficulty.BABY -> 6f
        Difficulty.LITTLE -> 10f
        Difficulty.BIG -> 16f
        Difficulty.TEEN -> null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        TraceBoard(this, solved, reader, answer)
    }
}

private fun List<Offset>.length() = zipWithNext { a, b -> (b - a).getDistance() }.sum()

/** Sample by distance along the stroke so pausing or changing speed has no effect. */
internal fun sampleStroke(points: List<Offset>, length: Float = points.length()): List<Offset> {
    var next = 1
    var start = 0f
    var segment = (points[next] - points[0]).getDistance()
    return List(65) { index ->
        val distance = length * index / 64
        while (start + segment < distance && next < points.lastIndex) {
            start += segment
            next++
            segment = (points[next] - points[next - 1]).getDistance()
        }
        val progress = if (segment == 0f) 0f else ((distance - start) / segment).coerceIn(0f, 1f)
        lerp(points[next - 1], points[next], progress)
    }
}

/** Compare ordered paths, not just a bag of touched dots. A backwards stroke,
 * a shortcut across a curve and a scribble all need a new attempt. */
internal fun matchesStroke(model: List<Offset>, ink: List<Offset>): Boolean {
    val targetLength = model.length()
    val inkLength = ink.length()
    if (inkLength !in targetLength * .55f..targetLength * 1.7f) return false
    if ((ink.first() - model.first()).getDistance() > 12f || (ink.last() - model.last()).getDistance() > 12f) return false
    val distances = sampleStroke(model, targetLength).zip(sampleStroke(ink, inkLength)) { a, b ->
        (a - b).getDistance()
    }
    return distances.max() <= 17f && distances.average() <= 9.0
}
