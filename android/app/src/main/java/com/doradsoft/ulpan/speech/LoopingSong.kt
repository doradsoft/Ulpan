package com.doradsoft.ulpan.speech

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.io.IOException
import kotlinx.coroutines.awaitCancellation

/** Plays a bundled song over and over, below the voice, until it leaves the screen, the app pauses or sound is off. */
@Composable
internal fun LoopingSong(asset: String, soundOn: Boolean) {
    val assets = LocalContext.current.applicationContext.assets
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(asset, soundOn, lifecycle) {
        if (!soundOn) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val player = MediaPlayer()
            try {
                player.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                assets.openFd(asset).use(player::setDataSource)
                player.isLooping = true
                player.setVolume(SONG_VOLUME, SONG_VOLUME)
                player.prepare()
                player.start()
                awaitCancellation()
            } catch (e: IOException) {
                Log.e("Ulpan", "Could not play $asset", e)
            } finally {
                player.release()
            }
        }
    }
}

private const val SONG_VOLUME = 0.45f
