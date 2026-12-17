package com.doradsoft.ulpan.quiz

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoundTest {
    @Test
    fun eachQuestionHasASourceAndFourDistinctChoices() {
        assertTrue(questions.isNotEmpty())
        for (question in questions) {
            with(question) {
                val choices = alternatives + answer
                val fields = listOf(quote, source, prompt, explanation) + choices
                assertTrue(prompt, fields.all { it.isNotBlank() })
                assertEquals(prompt, 4, choices.size)
                assertEquals(prompt, 4, choices.distinct().size)
            }
        }
    }

    @Test
    fun aWrongAnswerCanBeReplacedWithoutSkippingTheQuestion() {
        val round = Round(seed = 42)
        val answer = round.current!!.answer
        val miss = round.pick(round.options.indexOfFirst { it != answer })
        assertEquals(Status.TRY_AGAIN, miss.status)
        assertEquals(round.current, miss.advance().current)
        val retry = miss.pick(miss.options.indexOf(answer))
        assertEquals(Status.CORRECT, retry.status)
        assertEquals(round.current, retry.current)
    }

    @Test
    fun solveEveryQuestionAndPlayAgain() {
        var round = Round(seed = 7)
        val seen = mutableListOf<Question>()
        repeat(questions.size) {
            assertEquals(Status.PLAYING, round.status)
            val question = checkNotNull(round.current)
            seen += question
            assertEquals((question.alternatives + question.answer).sorted(), round.options.sorted())
            val solved = round.pick(round.options.indexOf(question.answer))
            assertEquals(Status.CORRECT, solved.status)
            round = solved.advance()
        }
        assertEquals(questions.toSet(), seen.toSet())
        assertEquals(Status.COMPLETE, round.status)
        assertNull(round.current)
        val replay = round.advance()
        assertEquals(Status.PLAYING, replay.status)
        assertEquals(0, replay.index)
    }

    @Test
    fun restoringASavedRoundPreservesChoiceOrderAndSelection() {
        val round = Round(seed = 17, index = questions.lastIndex).pick(2)
        val bytes = ByteArrayOutputStream()
        ObjectOutputStream(bytes).use { it.writeObject(round) }
        val restored = ObjectInputStream(ByteArrayInputStream(bytes.toByteArray())).use {
            it.readObject() as Round
        }
        assertEquals(round.current, restored.current)
        assertEquals(round.options, restored.options)
        assertEquals(round.selection, restored.selection)
        assertEquals(round.status, restored.status)
    }
}
