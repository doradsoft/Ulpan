package com.doradsoft.ulpan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsTest {
    @Test
    fun anEventHoldsOnlyTheGameLevelAndRandomVisit() {
        val body = Visit().body("game_start", Game.GATES, Difficulty.LITTLE)
        val keys = Regex("\"(\\w+)\":").findAll(body).map { it.groupValues[1] }.toList()
        assertEquals(
            listOf(
                "client_id", "consent", "ad_user_data", "ad_personalization", "events", "name", "params",
                "session_id", "engagement_time_msec", "app", "game", "level",
            ), keys,
        )
        assertTrue(body.contains(""""name":"game_start""""))
        assertTrue(body.contains(""""game":"GATES","level":"LITTLE""""))
        assertFalse(body.contains("GRANTED"))
    }

    @Test
    fun aVisitKeepsItsNumberAndTheNextOneChangesIt() {
        fun client(visit: Visit, event: String) =
            visit.body(event, Game.GATES, Difficulty.BIG).substringAfter("client_id\":\"").substringBefore('"')
        val visit = Visit()
        assertEquals(client(visit, "game_start"), client(visit, "game_finish"))
        assertFalse(client(visit, "game_start") == client(Visit(), "game_start"))
    }

    @Test
    fun testBuildsHaveNoKey() {
        assertEquals("", BuildConfig.GA_ID)
        assertEquals("", BuildConfig.GA_SECRET)
    }
}
