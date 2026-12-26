package com.doradsoft.ulpan

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import kotlin.random.Random

/**
 * Anonymous play counts for Google Analytics, sent without its SDK. The visit number is random, lives in
 * memory and changes on every launch, so nothing connects two visits or identifies a player or device.
 * Builds without a key, including debug and pull request builds, send nothing.
 */
internal object Analytics {
    val enabled get() = BuildConfig.GA_ID.isNotEmpty() && BuildConfig.GA_SECRET.isNotEmpty()

    private val visit = Visit()
    private val sender by lazy {
        Executors.newSingleThreadExecutor { work -> Thread(work, "analytics").apply { isDaemon = true } }
    }

    fun gameStart(game: Game, level: Difficulty) = send("game_start", game, level)
    fun gameFinish(game: Game, level: Difficulty) = send("game_finish", game, level)

    private fun send(event: String, game: Game, level: Difficulty) {
        if (!enabled) return
        val body = visit.body(event, game, level).toByteArray()
        sender.execute {
            try {
                post(body)
            } catch (_: IOException) {
                // Offline play is normal. Drop the count instead of storing it on the device.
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

internal class Visit(random: Random = Random.Default) {
    private val client = "${random.nextInt(1, Int.MAX_VALUE)}.${random.nextInt(1, Int.MAX_VALUE)}"
    private val session = random.nextInt(1, Int.MAX_VALUE)

    /** Every value is a fixed identifier or a number, so the JSON needs no escaping. */
    fun body(event: String, game: Game, level: Difficulty) =
        """{"client_id":"$client","consent":{"ad_user_data":"DENIED","ad_personalization":"DENIED"},""" +
            """"events":[{"name":"$event","params":{"session_id":"$session","engagement_time_msec":1,""" +
            """"app":"android","game":"${game.name}","level":"${level.name}"}}]}"""
}
