package com.doradsoft.ulpan.speech

import android.media.AudioAttributes
import android.media.AudioTrack
import android.os.SystemClock
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class AudioLifetimeTest {
    @Test fun interruptAndReplay() = runBlocking {
        val tracks = mutableListOf<AudioTrack>()
        val output = GameAudio(create = { type -> newGameTrack(type).also(tracks::add) })
        val clip = SpeechClip(ShortArray(sampleRate), listOf(0..171, 172 until sampleRate))
        val last = SpeechClip(ShortArray(sampleRate / 4), listOf(0..171, 172 until sampleRate / 4))
        withContext(Dispatchers.Main) {
            try {
                repeat(96) { i ->
                    val kind = if (i % 6 == 0) AudioAttributes.CONTENT_TYPE_SONIFICATION else AudioAttributes.CONTENT_TYPE_SPEECH
                    val job = launch(start = CoroutineStart.UNDISPATCHED) { output.play(clip, kind) {} }
                    if (i % 4 == 0) delay(40)
                    job.cancelAndJoin()
                }
                val indices = mutableListOf<Int?>()
                output.play(last) { indices.add(it) }
                assertTrue("The replacement must start at frame zero", indices.first() == 0)
                assertTrue("The clock must advance after an interruption", 1 in indices)
                assertEquals(2, tracks.size)
                assertTrue(tracks.all { it.playState != AudioTrack.PLAYSTATE_PLAYING })
            } finally {
                output.releaseIfIdle()
            }
            assertTrue(tracks.all { it.state == AudioTrack.STATE_UNINITIALIZED })
        }
    }

    @Test fun shortAndLongClipsResetTheClockAndIdleOutputCloses() = runBlocking {
        val created = mutableListOf<AudioTrack>()
        val output = GameAudio(create = { type -> newGameTrack(type).also(created::add) }, idleMillis = 250L)
        withContext(Dispatchers.Main) {
            try {
                val full = SpeechClip(ShortArray(sampleRate), listOf(0 until 3000, 3000 until sampleRate))
                val short = SpeechClip(ShortArray(800), listOf(0 until 800))
                val progress = mutableListOf<Int?>()
                output.play(short) {}
                output.play(full) { progress.add(it) }
                assertEquals(0, progress.first())
                assertTrue(1 in progress)
                output.play(short) {}
                assertEquals(1, created.size)
                withTimeout(5_000) {
                    while (created.single().state != AudioTrack.STATE_UNINITIALIZED) delay(30)
                }
                output.play(short) {}
                assertEquals(2, created.size)
            } finally {
                output.releaseIfIdle()
            }
        }
    }

    @Test fun slowSpeechPlaysEveryPartLongerAndTheNextClipReturnsToRegularSpeed() = runBlocking {
        val tracks = mutableListOf<AudioTrack>()
        val output = GameAudio(create = { type -> newGameTrack(type).also(tracks::add) })
        val clip = SpeechClip(ShortArray(sampleRate * 4), listOf(0 until sampleRate * 2, sampleRate * 2 until sampleRate * 4))
        withContext(Dispatchers.Main) {
            try {
                suspend fun length(speed: Float): Long {
                    val heard = mutableSetOf<Int?>()
                    val start = SystemClock.elapsedRealtime()
                    output.play(clip, speed = speed) { heard += it }
                    assertTrue(heard.containsAll(listOf(0, 1)))
                    assertEquals(speed, tracks.single().playbackParams.speed, .01f)
                    return SystemClock.elapsedRealtime() - start
                }
                val slow = length(SLOW_SPEED)
                val regular = length(1f)
                assertTrue("$slow ms slow, $regular ms at regular speed", slow > regular * 1.25)
            } finally {
                output.releaseIfIdle()
            }
        }
    }

    @Test fun deadStreamIsReplacedOnceWithoutHighlightingAnUnstartedClip() = runBlocking {
        val tracks = mutableListOf<AudioTrack>()
        var writes = 0
        val output = GameAudio(
            create = { type ->
                assertTrue(tracks.all { it.state == AudioTrack.STATE_UNINITIALIZED })
                newGameTrack(type).also(tracks::add)
            },
            writeSamples = { track, pcm, offset ->
                when (++writes) {
                    1 -> 0
                    2 -> AudioTrack.ERROR_DEAD_OBJECT
                    else -> track.write(pcm, offset, pcm.size - offset, AudioTrack.WRITE_NON_BLOCKING)
                }
            },
        )
        withContext(Dispatchers.Main) {
            try {
                val short = SpeechClip(ShortArray(800), listOf(0 until 800))
                var started = false
                output.play(short) {
                    assertTrue(writes >= 3)
                    started = true
                }
                assertTrue(started)
                assertEquals(2, tracks.size)
            } finally {
                output.releaseIfIdle()
            }
        }
    }
}
