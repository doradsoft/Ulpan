package com.doradsoft.ulpan.tour

import com.doradsoft.ulpan.gates.Gate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GateViewTest {
    @Test
    fun thePhotoDeterminesTheViewOnEveryRouteAndJump() {
        val views = (0..255).map { Tour(it) }.distinctBy { it.route }
        assertEquals(16, views.size)
        for (tour in views) {
            for (gate in Gate.entries) {
                val stop = tour.jump(gate)
                assertEquals(gate.photoAngle, stop.viewAngle(1f, null), 0f)
                assertEquals(gate.photoAngle, stop.viewAngle(1f, 95f), 0f)
                assertEquals(gate.photoAngle, stop.viewAngle(1f, -85f), 0f)
            }
        }
        assertTrue(Gate.MERCY.photoAngle in -180f..-160f)
        assertTrue(Gate.ZION.photoAngle in -150f..-90f)
        assertTrue(Gate.DUNG.photoAngle in 30f..90f)
    }

    @Test
    fun theViewTurnsWithThePhotographTakingTheShortWayAcrossWest() {
        val tour = (0..255).map { Tour(it) }.first { it.clockwise }.jump(Gate.MERCY)
        assertEquals(0f, photoOpacity(0.54f), 0.001f)
        assertEquals(0.5f, photoOpacity(0.77f), 0.001f)
        assertEquals(1f, photoOpacity(1f), 0.001f)
        val walking = tour.viewAngle(0.25f, 163f)
        assertEquals(170f, walking, 0.001f)
        assertEquals(177f, tour.viewAngle(0.77f, 163f), 0.001f)
        assertEquals(-176f, tour.viewAngle(1f, 163f), 0.001f)
        val reverse = (0..255).map { Tour(it) }.first { !it.clockwise }
        assertEquals(-7f, reverse.viewAngle(0.25f, 0f), 0.001f)
    }
}
