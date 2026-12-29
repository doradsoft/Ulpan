package com.doradsoft.ulpan.speech

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChoiceSpeechTest {
    private val cup = Reading("cup", "kʌp", speaker = "ljspeech")
    private val meaning = Reading("ספל", "sefel")
    private val book = Reading("ספר", "sefer")

    @Test fun rapidAdditionsKeepRepeatsAndFinishBeforeFeedbackAndNextPrompt() = runBlocking {
        val heard = mutableListOf<String>()
        val release = CompletableDeferred<Unit>()
        val voice = ChoiceSpeech(this, {
            heard += it.text
            release.await()
        }, { heard += it.name })
        voice.enqueue(listOf(cup, meaning))
        yield()
        assertEquals(listOf("cup"), heard)
        voice.enqueue(listOf(cup, meaning))
        voice.enqueue(listOf(book, retry))
        voice.enqueue(emptyList(), Applause.STAGE)
        voice.whenDone { heard += "next" }
        assertTrue(voice.busy)
        release.complete(Unit)
        yield()
        assertEquals(listOf("cup", "ספל", "cup", "ספל", "ספר", "נסו שוב", "STAGE", "next"), heard)
        assertFalse(voice.busy)
    }

    @Test fun muteOrExitCancelsActiveChoiceFeedbackAndPendingPrompt() = runBlocking {
        val heard = mutableListOf<String>()
        val release = CompletableDeferred<Unit>()
        val voice = ChoiceSpeech(this, {
            heard += it.text
            release.await()
        }, { heard += it.name })
        voice.enqueue(listOf(cup, meaning))
        voice.enqueue(listOf(book), Applause.GAME)
        voice.whenDone { heard += "obsolete" }
        yield()
        voice.stop()
        release.complete(Unit)
        yield()
        assertFalse(voice.busy)
        assertEquals(listOf("cup"), heard)
        voice.enqueue(listOf(book))
        yield()
        assertEquals(listOf("cup", "ספר"), heard)
    }

    @Test fun newChoiceReplacesAnAutomaticPromptWaitingBehindThePreviousOne() = runBlocking {
        val heard = mutableListOf<String>()
        val voice = ChoiceSpeech(this, { heard += it.text }, { heard += it.name })
        voice.enqueue(listOf(meaning))
        voice.whenDone { heard += "obsolete" }
        voice.enqueue(listOf(book), Applause.GAME)
        yield()
        assertEquals(listOf("ספל", "ספר", "GAME"), heard)
    }
}
