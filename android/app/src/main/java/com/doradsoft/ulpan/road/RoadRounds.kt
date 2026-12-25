package com.doradsoft.ulpan.road

import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import kotlin.random.Random

internal fun roadRounds(level: Difficulty, random: Random): List<Challenge> {
    val used = mutableSetOf<RoadSign>()
    fun street(vararg spots: Spot, bike: Boolean = false) = CrossRound(spots.toList().shuffled(random), bike)
    return when (level) {
        Difficulty.BABY -> listOf(CrossRound(listOf(Spot.LIGHT)), street(Spot.LIGHT, Spot.PARKED), street(Spot.LIGHT, Spot.BUS), street(Spot.LIGHT, Spot.PARKED, Spot.BUS))
        Difficulty.LITTLE -> {
            val simple = listOf(RoadSign.CROSSWALK, RoadSign.CHILDREN, RoadSign.STOP, RoadSign.BIKE_PATH, RoadSign.RAILWAY, RoadSign.LIGHT)
            listOf(street(Spot.LIGHT, Spot.PARKED), signRound(simple, 3, used, random), street(Spot.ZEBRA, Spot.BUS), signRound(simple, 3, used, random),
                street(Spot.ZEBRA, Spot.PARKED, Spot.BUS))
        }
        Difficulty.BIG -> {
            val press = pressRounds(3, random)
            listOf(press[0], street(Spot.ZEBRA, Spot.PARKED, Spot.BUS, bike = true), press[1], signRound(RoadSign.entries - RoadSign.NO_STOPPING, 4, used, random), press[2])
        }
        Difficulty.TEEN -> {
            val junctions = priorityRounds(4, random)
            junctions.take(2) + signRound(RoadSign.entries.drop(4), 6, used, random) + junctions.drop(2)
        }
    }
}
