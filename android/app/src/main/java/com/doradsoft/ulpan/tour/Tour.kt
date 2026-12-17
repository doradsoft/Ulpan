package com.doradsoft.ulpan.tour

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

private class Stop(seed: Int, index: Int) {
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
        val others = (gates - answer).shuffled(shuffle).take(3)
        options = (others + answer).shuffled(shuffle)
    }
}

data class Tour(
    val seed: Int = Random.nextInt(),
    val index: Int = 0,
    val selection: Gate? = null,
) : Serializable {
    // Keep only the seed, index and selection in the Android saved state.
    @Transient private var cached: Stop? = null
    private val stop get() = cached ?: Stop(seed, index).also { cached = it }

    val clockwise: Boolean get() = stop.clockwise
    val route: List<Gate> get() = stop.route
    val gate: Gate get() = route[index]
    val options: List<Gate> get() = stop.options

    val solved get() = selection == gate
    val mistake get() = selection != null && !solved
    val complete get() = solved && index == perimeter.size - 1

    fun pick(gate: Gate) = if (solved || gate !in options) this else copy(selection = gate)

    fun advance(): Tour = when {
        !solved -> this
        complete -> generateSequence { Tour() }.first { it.route != route }
        else -> copy(index = index + 1, selection = null)
    }
}
