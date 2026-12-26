package com.doradsoft.ulpan

import kotlin.random.Random

/**
 * One run of the app, as Google Analytics sees it. The visit number is random, lives in memory and changes on
 * every launch, so nothing connects two visits or identifies a player or device. See Play counts in spec.md.
 */
internal class Visit(
    private val version: String,
    private val device: String,
    private val system: String,
    random: Random = Random.Default,
    private val clock: () -> Long = { System.nanoTime() / 1_000_000 },
    private val send: (String) -> Unit,
) {
    private class Play(val game: Game, var level: Difficulty, var from: String, var began: Long) {
        var started = true
        var boards = 0
        var mistakes = 0
        var hints = 0

        fun reset(now: Long) {
            began = now
            boards = 0
            mistakes = 0
            hints = 0
        }
    }

    private val client = "${random.nextInt(1, Int.MAX_VALUE)}.${random.nextInt(1, Int.MAX_VALUE)}"
    private val session = random.nextInt(1, Int.MAX_VALUE).toString()
    private var play: Play? = null
    private var title = ""
    private var path = ""
    private var idle = 0L
    private var stopped: Long? = null
    private var last = clock()

    /** Time with the app on screen. */
    private fun now() = (stopped ?: clock()) - idle

    fun pause() {
        if (stopped == null) stopped = clock()
    }

    fun resume() {
        stopped?.let { idle += clock() - it }
        stopped = null
    }

    /** Home, or a series when one is open. Coming back from an unfinished game also reports leaving it. */
    fun library(series: GameSeries?) {
        play?.let { if (it.started) event("game_leave", *it.totals()) }
        play = null
        if (series == null) page("Home", "") else page("Series/${series.name}", "series/${series.name.lowercase()}/")
    }

    fun start(game: Game, level: Difficulty, from: String) {
        page("Game/${game.name}", "game/${game.name.lowercase()}/")
        play = Play(game, level, from, now()).also { it.reportStart() }
    }

    fun level(level: Difficulty) {
        val play = play ?: return
        if (play.level == level) return
        play.level = level
        play.reset(now())
        if (play.started) event("level_change", *play.names())
    }

    fun mistake() {
        active()?.let { it.mistakes++ }
    }

    fun hint() {
        val play = active() ?: return
        play.hints++
        event("hint_use", *play.names(), "board" to play.boards + 1)
    }

    fun study() {
        val play = play ?: return
        event("study_open", *play.names())
    }

    fun board(last: Boolean) {
        val play = active() ?: return
        play.boards++
        event(if (last) "game_finish" else "board_finish", *play.totals())
        if (last) {
            // Another round of the same game begins with the player's next action.
            play.started = false
            play.from = "replay"
            play.reset(now())
        }
    }

    private fun active() = play?.also {
        if (!it.started) {
            it.started = true
            it.reportStart()
        }
    }

    private fun Play.reportStart() = event("game_start", *names(), "opened_from" to from)
    private fun Play.names() = arrayOf<Pair<String, Any>>("game" to game.name, "level" to level.name)
    private fun Play.totals() = arrayOf<Pair<String, Any>>(*names(), "boards" to boards, "mistakes" to mistakes, "hints" to hints,
        "seconds" to (now() - began) / 1000)

    private fun page(title: String, path: String) {
        if (title == this.title) return
        this.title = title
        this.path = path
        event("page_view")
    }

    /** Every value is a fixed identifier or a number, so the JSON needs no escaping. */
    private fun event(name: String, vararg details: Pair<String, Any>) {
        val now = now()
        val params = listOf<Pair<String, Any>>(
            "session_id" to session, "engagement_time_msec" to (now - last).coerceAtLeast(1),
            "source_platform" to "Android", "app_version" to version,
            "page_title" to title, "page_location" to "https://ulpan.games/$path",
        ) + details
        last = now
        val json = params.joinToString(",") { (key, value) -> "\"$key\":" + if (value is Number) value else "\"$value\"" }
        send(
            """{"client_id":"$client","consent":{"ad_user_data":"DENIED","ad_personalization":"DENIED"},""" +
                """"device":{"category":"$device","operating_system":"Android","operating_system_version":"$system"},""" +
                """"events":[{"name":"$name","params":{$json}}]}""",
        )
    }
}
