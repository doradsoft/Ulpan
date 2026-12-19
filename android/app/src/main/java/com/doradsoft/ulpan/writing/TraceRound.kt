package com.doradsoft.ulpan.writing

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

internal fun traceRounds(difficulty: Difficulty, random: Random, practice: TracePractice? = null): List<TraceRound> {
    val letters = when (difficulty) {
        Difficulty.BABY, Difficulty.LITTLE -> traceLetters.filter { it.letter !in "ךםןףץ" }
        Difficulty.BIG, Difficulty.TEEN -> traceLetters
    }
    return letters.shuffled(random).take(5).map { TraceRound(it, difficulty, practice) }
}

private val writeWord = Reading("כת|בו את ה|מי|לה", "kit|vˈu ʔˈet ha|mi|lˈa")

internal class TraceRound private constructor(
    val models: List<TraceLetter>,
    val word: WritingWord?,
    difficulty: Difficulty,
    val practice: TracePractice?,
) : Challenge {
    constructor(letter: TraceLetter, difficulty: Difficulty, practice: TracePractice? = null) :
        this(listOf(letter), null, difficulty, practice)
    constructor(word: WritingWord, difficulty: Difficulty, practice: TracePractice? = null) :
        this(word.word.map { ch -> traceLetters.first { it.letter == ch } }, word, difficulty, practice)

    override val question = if (word == null) models.single().prompt else writeWord
    override val readings = word?.readings ?: listOf(models.single().reading)
    override val autoReadings = word?.autoReadings.orEmpty()
    override val source = word?.source ?: "התחילו בנקודה והמשיכו בכיוון החץ"
    override val minimumHeight = if (word == null) 440.dp else 510.dp

    // The stroke count is the single cursor. Undo naturally crosses a letter boundary,
    // including two consecutive occurrences of the same letter.
    private val boundaries = models.runningFold(0) { count, letter -> count + letter.strokes.size }
    val strokeCount = boundaries.last()
    fun focus(count: Int) = boundaries.indexOfLast { it <= count }.coerceAtMost(models.lastIndex)
    fun inkFor(index: Int, strokes: List<List<Offset>>): List<List<Offset>> =
        strokes.subList(minOf(boundaries[index], strokes.size), minOf(boundaries[index + 1], strokes.size))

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
