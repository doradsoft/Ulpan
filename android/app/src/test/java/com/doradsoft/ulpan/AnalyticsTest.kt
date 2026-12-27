package com.doradsoft.ulpan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsTest {
    private val sent = mutableListOf<String>()
    private var time = 0L
    private val visit = newVisit()

    private fun newVisit() = Visit("1.2", "tablet", "16", clock = { time }) { sent += it }
    private fun names() = sent.map { it.value("name") }
    private fun String.value(key: String) = Regex("\"$key\":\"?([^\",}]*)").find(this)!!.groupValues[1]

    @Test
    fun aGameReportsItsStartBoardsAndTotals() {
        visit.library(null)
        visit.start(Game.GATES, Difficulty.LITTLE, "home")
        time += 3_000
        visit.mistake()
        visit.hint()
        visit.board(last = false)
        time += 4_000
        visit.board(last = true)
        visit.library(null)
        assertEquals(listOf("page_view", "page_view", "game_start", "hint_use", "board_finish", "game_finish", "page_view"),
            names())
        val finish = sent[5]
        assertTrue(finish.contains(""""game":"GATES","level":"LITTLE","boards":2,"mistakes":1,"hints":1,"seconds":7}"""))
        assertEquals("4000", finish.value("engagement_time_msec"))
        assertEquals("https://ulpan.games/game/gates/", finish.value("page_location"))
        assertEquals("home", sent[2].value("opened_from"))
    }

    @Test
    fun leavingAnUnfinishedGameIsReportedOnce() {
        visit.start(Game.GATES, Difficulty.BIG, "random")
        visit.library(null)
        visit.library(null)
        assertEquals(listOf("page_view", "game_start", "game_leave", "page_view"), names())
    }

    @Test
    fun anotherRoundStartsWithTheNextAction() {
        visit.start(Game.GATES, Difficulty.BIG, "home")
        visit.board(last = true)
        assertEquals("game_finish", names().last())
        visit.board(last = false)
        assertEquals(listOf("game_start", "board_finish"), names().takeLast(2))
        assertEquals("replay", sent[sent.size - 2].value("opened_from"))
    }

    @Test
    fun aNewLevelStartsTheTotalsAgain() {
        visit.start(Game.GATES, Difficulty.BIG, "home")
        visit.mistake()
        visit.level(Difficulty.BIG)
        visit.level(Difficulty.TEEN)
        visit.board(last = true)
        assertEquals(listOf("level_change", "game_finish"), names().takeLast(2))
        assertEquals("TEEN", sent.last().value("level"))
        assertEquals("0", sent.last().value("mistakes"))
    }

    @Test
    fun timeInTheBackgroundIsNotCounted() {
        visit.start(Game.GATES, Difficulty.BIG, "home")
        time += 2_000
        visit.pause()
        time += 60_000
        visit.resume()
        visit.board(last = true)
        assertEquals("2", sent.last().value("seconds"))
    }

    @Test
    fun anEventHoldsNothingThatIdentifiesAPlayerOrDevice() {
        visit.start(Game.GATES, Difficulty.BIG, "home")
        visit.board(last = true)
        val keys = Regex("\"(\\w+)\":").findAll(sent.last()).map { it.groupValues[1] }.toList()
        assertEquals(
            listOf(
                "client_id", "consent", "ad_user_data", "ad_personalization",
                "device", "category", "operating_system", "operating_system_version",
                "events", "name", "params", "session_id", "engagement_time_msec", "source_platform", "app_version",
                "page_title", "page_location", "game", "level", "boards", "mistakes", "hints", "seconds",
            ), keys,
        )
        assertFalse(sent.any { "GRANTED" in it })
    }

    @Test
    fun eachVisitHasItsOwnNumber() {
        visit.library(null)
        visit.start(Game.GATES, Difficulty.BIG, "home")
        assertEquals(1, sent.map { it.value("client_id") }.distinct().size)
        newVisit().library(null)
        assertEquals(2, sent.map { it.value("client_id") }.distinct().size)
    }

    @Test
    fun debugAnalyticsIsDisabledAndStableAcrossVersionBumps() {
        assertFalse(Analytics.enabled)
        // JaCoCo identifies a class by its bytes, including inlined constants.
        val bytes = checkNotNull(Analytics.javaClass.getResourceAsStream("Analytics.class"))
            .use { it.readBytes() }
        assertFalse(bytes.toString(Charsets.ISO_8859_1).contains(BuildConfig.VERSION_NAME))
    }
}
