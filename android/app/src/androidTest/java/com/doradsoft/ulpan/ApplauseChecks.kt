package com.doradsoft.ulpan

import android.media.AudioAttributes
import android.media.AudioManager
import android.os.SystemClock
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse

private val audio by lazy {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    checkNotNull(context.getSystemService(AudioManager::class.java))
}

// Narration also uses USAGE_GAME. Its speech content type must never satisfy this check.
private fun applausePlaying() = audio.activePlaybackConfigurations.any {
    it.audioAttributes.usage == AudioAttributes.USAGE_GAME &&
        it.audioAttributes.contentType == AudioAttributes.CONTENT_TYPE_SONIFICATION
}

internal fun ComposeTestRule.awaitApplause() {
    waitUntil(timeoutMillis = 30_000) { applausePlaying() }
}

internal fun ComposeTestRule.awaitStageApplause() {
    awaitApplause()
    // A short cue should end on its own well before the 2.35-second finale.
    waitUntil(timeoutMillis = 1_800) { !applausePlaying() }
}

internal fun ComposeTestRule.assertNoApplause() {
    val start = SystemClock.elapsedRealtime()
    waitUntil(timeoutMillis = 5_000) {
        assertFalse("Unexpected applause", applausePlaying())
        SystemClock.elapsedRealtime() - start >= 500
    }
}
