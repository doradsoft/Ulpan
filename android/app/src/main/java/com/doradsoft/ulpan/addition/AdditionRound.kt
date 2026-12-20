package com.doradsoft.ulpan.addition

import androidx.compose.runtime.Composable
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

internal enum class AdditionMode(val label: String) {
    ITEMS("פריטים"), NUMBERS("מספרים"),
}

private val countQuestion = Reading("כ|מה יש ב|י|חד?", "kˈa|ma jˈeʃ be|jˈa|χad")
private val sumQuestion = Reading("מה ה|סכום?", "mˈa ha|sχˈum")

internal class AdditionRound(
    val left: Int,
    val right: Int,
    val choices: List<Int>,
    val topic: StudyTopic?,
    val showDots: Boolean,
    private val changeMode: (AdditionMode) -> Unit,
) : Challenge {
    val sum = left + right
    val mode = if (topic == null) AdditionMode.NUMBERS else AdditionMode.ITEMS
    override val readings = listOf(numberReading(left), numberReading(right))
    override val question = if (topic == null) sumQuestion else countQuestion
    override val source = if (topic == null) "לחצו על מספר כדי לשמוע אותו"
        else "${topic.item} · ${topic.source}\nלחצו על קבוצה כדי לגלות כמה יש בה"

    override fun onNumber(index: Int): Boolean? = choices.getOrNull(index)?.let { it == sum }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        AdditionBoard(this, solved, reader, answer, changeMode)
    }
}

internal fun additionRounds(
    difficulty: Difficulty,
    random: Random,
    today: HebrewDay,
    mode: AdditionMode = AdditionMode.ITEMS,
    changeMode: (AdditionMode) -> Unit = {},
): List<AdditionRound> {
    val items = mode == AdditionMode.ITEMS
    val topics = if (items) studyTopics(today) else emptyList()
    // Even on the highest level, an illustrated group fits in three rows of five.
    val (totals, operands) = when (difficulty) {
        Difficulty.BABY -> 2..5 to 1..4
        Difficulty.LITTLE -> 4..10 to 1..7
        Difficulty.BIG -> if (items) 11..18 to 1..10 else 20..99 to 10..89
        Difficulty.TEEN -> if (items) 19..30 to 4..15 else 200..999 to 100..899
    }
    val pairs = if (difficulty == Difficulty.BABY) {
        // Four possible totals for five rounds. Never repeat a pair, even reversed.
        listOf(1 to 1, 1 to 2, 1 to 3, 2 to 2, 1 to 4, 2 to 3).shuffled(random).take(5)
            .map { (a, b) -> if (random.nextBoolean()) a to b else b to a }
    } else {
        totals.shuffled(random).take(5).map { sum ->
            val low = maxOf(operands.first, sum - operands.last)
            val high = minOf(operands.last, sum - operands.first)
            val left = (low..high).random(random)
            left to sum - left
        }
    }
    val distractors = when (difficulty) {
        Difficulty.BABY -> 1
        Difficulty.LITTLE -> 2
        else -> 3
    }
    return pairs.mapIndexed { index, (a, b) ->
        val sum = a + b
        // Include missed carries among the plausible mistakes for multi-digit sums.
        val steps = if (totals.last <= 30) listOf(1, 2, 3) else listOf(1, 2, 10, 20, 100)
        val wrong = steps.flatMap { listOf(sum - it, sum + it) }
            .filter { it in 1..totals.last }.shuffled(random).take(distractors)
        val topic = if (items) topics[index % topics.size] else null
        AdditionRound(a, b, (wrong + sum).shuffled(random), topic, difficulty == Difficulty.BABY, changeMode)
    }
}
