package com.doradsoft.ulpan

import android.content.Context
import android.os.Build
import android.provider.Settings
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Sends anonymous play events to Google Analytics without its SDK. Call from the main thread.
 * Builds without a key, including debug and pull request builds, send nothing.
 */
internal object Analytics {
    val enabled get() = BuildConfig.GA_ID.isNotEmpty() && BuildConfig.GA_SECRET.isNotEmpty() && !testLab

    private var testLab = false
    private var device = "mobile"
    private var version = ""
    private val sender by lazy {
        Executors.newSingleThreadExecutor { work -> Thread(work, "analytics").apply { isDaemon = true } }
    }
    val visit by lazy { Visit(version, device, Build.VERSION.RELEASE.orEmpty(), send = ::send) }

    /** Tells phones, tablets and PCs apart, and real players from robots. It is read once, before the first event. */
    fun begin(context: Context) {
        // Google Play tries every upload with a robot in Firebase Test Lab, which sets this value.
        testLab = Settings.System.getString(context.contentResolver, "firebase.test.lab") == "true"
        // Inlining the version would change JaCoCo's class ID on every unrelated merge.
        if (enabled && version.isEmpty()) {
            @Suppress("DEPRECATION") // The int overload supports our minimum API of 26.
            version = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        }
        device = when {
            context.packageManager.hasSystemFeature("android.hardware.type.pc") ||
                context.packageManager.hasSystemFeature("com.google.android.play.feature.HPE_EXPERIENCE") -> "desktop"
            context.resources.configuration.smallestScreenWidthDp >= 600 -> "tablet"
            else -> "mobile"
        }
    }

    private fun send(body: String) {
        if (!enabled) return
        sender.execute {
            try {
                post(body.toByteArray())
            } catch (_: IOException) {
                // Offline play is normal. Drop the event instead of storing it on the device.
            }
        }
    }

    private fun post(body: ByteArray) {
        val url = "https://www.google-analytics.com/mp/collect" +
            "?measurement_id=${BuildConfig.GA_ID}&api_secret=${BuildConfig.GA_SECRET}"
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            // The default value names the device model and Android build.
            connection.setRequestProperty("User-Agent", "Ulpan")
            connection.outputStream.use { it.write(body) }
            connection.responseCode
        } finally {
            connection.disconnect()
        }
    }
}
