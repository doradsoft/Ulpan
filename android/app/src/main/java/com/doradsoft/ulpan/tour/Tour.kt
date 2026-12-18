package com.doradsoft.ulpan.tour

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.gates.Gate
import java.io.Serializable
import kotlin.random.Random

data class Location(val latitude: Double, val longitude: Double)

// Clockwise around the Old City. Approximate WGS84 positions from Wikidata (P625, CC0).
private val perimeter = linkedMapOf(
    Gate.JAFFA to Location(31.776531, 35.227689),    // https://www.wikidata.org/wiki/Q312812#P625
    Gate.NEW to Location(31.779306, 35.226278),      // https://www.wikidata.org/wiki/Q1256221#P625
    Gate.DAMASCUS to Location(31.781639, 35.230500), // https://www.wikidata.org/wiki/Q947597#P625
    Gate.FLOWERS to Location(31.783000, 35.233750),  // https://www.wikidata.org/wiki/Q1484405#P625
    Gate.LIONS to Location(31.780833, 35.236944),    // https://www.wikidata.org/wiki/Q129278#P625
    Gate.MERCY to Location(31.778889, 35.236944),    // https://www.wikidata.org/wiki/Q1367167#P625
    Gate.DUNG to Location(31.774722, 35.233889),     // https://www.wikidata.org/wiki/Q204719#P625
    Gate.ZION to Location(31.772864, 35.229517),     // https://www.wikidata.org/wiki/Q205416#P625
)

val Gate.location: Location get() = perimeter.getValue(this)

private class Stop(seed: Int, index: Int, difficulty: Difficulty) {
    val clockwise: Boolean
    val route: List<Gate>
    val options: List<Gate>

    init {
        val gates = perimeter.keys.toList()
        val random = Random(seed)
        val start = random.nextInt(gates.size)
        clockwise = random.nextBoolean()
        val step = if (clockwise) 1 else -1
        route = List(gates.size) { gates[(start + step * it + gates.size) % gates.size] }

        val shuffle = Random(seed + index + 1)
        val answer = route[index]
        val count = when (difficulty) {
            Difficulty.LITTLE -> 2
            Difficulty.BIG -> 4
            Difficulty.TEEN -> 6
            Difficulty.BABY -> error("Tour starts at LITTLE")
        }
        val others = (gates - answer).shuffled(shuffle).take(count - 1)
        options = (others + answer).shuffled(shuffle)
    }
}

data class Tour(
    val seed: Int = Random.nextInt(),
    val index: Int = 0,
    val selection: Gate? = null,
    val completed: Set<Gate> = emptySet(),
    // Leg i joins route[i] to route[i + 1]. Marker jumps never add a leg.
    val walked: Set<Int> = emptySet(),
    val walkingFrom: Gate? = null,
    val difficulty: Difficulty = Difficulty.BIG,
) : Serializable {
    // Recreate the route and choices from the saved seed.
    @Transient private var cached: Stop? = null
    private val stop get() = cached ?: Stop(seed, index, difficulty).also { cached = it }

    val clockwise: Boolean get() = stop.clockwise
    val route: List<Gate> get() = stop.route
    val gate: Gate get() = route[index]
    val options: List<Gate> get() = stop.options

    val solved get() = gate in completed
    val mistake get() = selection != null && !solved
    val complete get() = completed.size == perimeter.size

    fun withDifficulty(level: Difficulty) = if (level == difficulty) this else
        copy(difficulty = level, selection = gate.takeIf { solved })

    fun pick(gate: Gate): Tour = when {
        solved || gate !in options -> this
        gate == this.gate -> copy(selection = gate, completed = completed + gate)
        else -> copy(selection = gate)
    }

    fun jump(target: Gate): Tour {
        if (target == gate) return this
        return copy(index = route.indexOf(target), selection = target.takeIf { it in completed }, walkingFrom = null)
    }

    fun advance(): Tour {
        if (!solved) return this
        if (complete) return generateSequence { Tour(difficulty = difficulty) }.first { it.route != route }

        val next = route.drop(index + 1).firstOrNull { it !in completed }
            ?: route.first { it !in completed }
        if (next != route.getOrNull(index + 1)) return jump(next)
        return copy(index = index + 1, selection = null, walked = walked + index, walkingFrom = gate)
    }
}
