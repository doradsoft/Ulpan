package com.doradsoft.ulpan

import com.doradsoft.ulpan.weather.DressRound
import com.doradsoft.ulpan.weather.ForecastRound
import com.doradsoft.ulpan.weather.IceCreamRound
import com.doradsoft.ulpan.weather.Sky
import com.doradsoft.ulpan.weather.ThermoRound
import com.doradsoft.ulpan.weather.Wear
import com.doradsoft.ulpan.weather.degrees
import com.doradsoft.ulpan.weather.fahrenheit
import com.doradsoft.ulpan.weather.weatherRounds
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherTest {
    @Test fun everyRoundCanBeFinished() {
        for (level in Difficulty.entries) for (seed in 0..100) for (round in weatherRounds(level, Random(seed))) when (round) {
            is DressRound -> {
                for (item in round.tray - round.needs.toSet()) assertEquals(false, round.wear(item))
                assertEquals(true, round.needs.map { round.wear(it) }.last())
            }
            is ThermoRound -> {
                assertTrue(round.place.from <= round.target.first && round.target.last <= round.place.to)
                assertNull(round.settle())
                round.move(round.target.first)
                assertEquals(true, round.settle())
            }
            is ForecastRound -> {
                for ((day, forecast) in round.days.withIndex()) assertEquals(listOf(round.plans[day]), round.plans.filter { it.fits(forecast) })
                assertEquals(false, round.put(round.plans[0], 1))
                assertEquals(true, round.plans.withIndex().map { (day, plan) -> round.put(plan, day) }.last())
            }
            is IceCreamRound -> {
                assertTrue(round.degrees[1 - round.target] - round.degrees[round.target] >= 9)
                assertEquals(false, round.put(1 - round.target))
                assertEquals(true, round.put(round.target))
            }
            else -> error(round)
        }
    }

    @Test fun guidancePointsTowardTheGoalOnlyAfterAnAdjustment() {
        assertNull(numericGuidance(null, -3))
        assertEquals(NumericGuidance.TOO_LOW, numericGuidance(-5, -3))
        assertEquals(NumericGuidance.TOO_HIGH, numericGuidance(-1, -3))
        assertNull(numericGuidance(-3, -3))

        val round = ThermoRound.set(-3)
        assertNull(round.guidance)
        round.settle()
        assertNull(round.guidance)
        round.move(-8)
        assertNull(round.guidance)
        assertNull(round.settle())
        assertEquals("נמוך מדי ↑", round.guidance?.text)
        round.move(-2)
        assertNull(round.guidance)
        assertNull(round.settle())
        assertEquals("גבוה מדי ↓", round.guidance?.text)
        round.move(-3)
        assertEquals(true, round.settle())
        assertNull(round.guidance)

        for (zone in ThermoRound.zones(Random(1))) {
            zone.move(zone.start + 1)
            zone.settle()
            assertNull(zone.guidance)
        }
    }

    @Test fun clothesNeverFitAndClashAtOnce() {
        for (sky in Sky.entries) assertTrue(sky.fits.none { it in sky.clash })
    }

    @Test fun degreesAreReadInFeminine() {
        assertEquals("ʔesʁˈim,veʃtˈajim,maʔalˈot", degrees(22).ipa)
        assertEquals("ʃmˈone,ʔesʁˈe,maʔalˈot", degrees(18).ipa)
        assertEquals("מינוס מעלה אחת", degrees(-1).text)
        assertEquals("meʔˈa,veʔˈaʁba,maʔalˈot", degrees(104).ipa)
        assertEquals(listOf(5, 32, 104), listOf(-15, 0, 40).map(::fahrenheit))
    }

    @Test fun nobodyGoesOutToTheSnowWithoutACoat() {
        for (level in listOf(Difficulty.BABY, Difficulty.LITTLE)) for (seed in 0..200) {
            for (round in weatherRounds(level, Random(seed))) if (round is DressRound && round.sky == Sky.SNOW) assertTrue(Wear.COAT in round.needs)
        }
    }
}
