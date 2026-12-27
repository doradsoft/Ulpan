package com.doradsoft.ulpan

import android.os.Bundle
import com.doradsoft.ulpan.speech.gameAudio
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.BLACK)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        Analytics.begin(this)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Ulpan()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Analytics.visit.resume()
    }

    override fun onStop() {
        Analytics.visit.pause()
        super.onStop()
        gameAudio.releaseIfIdle()
    }
}
