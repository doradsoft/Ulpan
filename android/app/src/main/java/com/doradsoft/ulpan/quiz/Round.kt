package com.doradsoft.ulpan.quiz

import java.io.Serializable
import kotlin.random.Random

enum class Status { PLAYING, TRY_AGAIN, CORRECT, COMPLETE }

// Only the seed and the learner's position need saving across Android activity recreation.
data class Round(
    val seed: Int = Random.nextInt(),
    val index: Int = 0,
    val selection: Int? = null,
) : Serializable {
    val current get() = questions.getOrNull(index)

    val options: List<String>
        get() {
            val question = current ?: return emptyList()
            return (question.alternatives + question.answer).shuffled(Random(seed + index))
        }

    val status: Status
        get() = when {
            current == null -> Status.COMPLETE
            selection == null -> Status.PLAYING
            options[selection] == current?.answer -> Status.CORRECT
            else -> Status.TRY_AGAIN
        }

    fun pick(slot: Int): Round {
        if (slot !in options.indices || status == Status.CORRECT) return this
        return copy(selection = slot)
    }

    fun advance() = when (status) {
        Status.COMPLETE -> Round()
        Status.CORRECT -> copy(index = index + 1, selection = null)
        else -> this
    }
}
