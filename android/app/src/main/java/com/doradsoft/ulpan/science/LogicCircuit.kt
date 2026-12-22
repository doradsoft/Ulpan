package com.doradsoft.ulpan.science

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

internal enum class LogicGate(val art: Int, val rule: Reading) {
    NOT(R.drawable.logic_not, Reading("ה|נו|רה דו|ל|קת רק כש|ה|ק|לט כ|בוי",
        "ha|no|ʁˈa do|lˈe|ket ʁˈak kʃe|ha|kˈe|let ka|vˈuj")),
    AND(R.drawable.logic_and, Reading("ה|נו|רה דו|ל|קת רק כש|שני ה|ק|ל|טים דול|קים",
        "ha|no|ʁˈa do|lˈe|ket ʁˈak kʃe|ʃnˈej ha|ke|la|tˈim dol|kˈim")),
    OR(R.drawable.logic_or, Reading("ה|נו|רה דו|ל|קת אם ל|פ|חות ק|לט א|חד דו|לק",
        "ha|no|ʁˈa do|lˈe|ket ʔˈim le|fa|χˈot kˈe|let ʔe|χˈad do|lˈek")),
    XOR(R.drawable.logic_xor, Reading("ה|נו|רה דו|ל|קת רק כש|ה|ק|ל|טים שו|נים",
        "ha|no|ʁˈa do|lˈe|ket ʁˈak kʃe|ha|ke|la|tˈim ʃo|nˈim")),
    NAND(R.drawable.logic_nand, Reading("ה|נו|רה כ|בו|יה רק כש|שני ה|ק|ל|טים דול|קים",
        "ha|no|ʁˈa ke|vu|jˈa ʁˈak kʃe|ʃnˈej ha|ke|la|tˈim dol|kˈim")),
    NOR(R.drawable.logic_nor, Reading("ה|נו|רה דו|ל|קת רק כש|שני ה|ק|ל|טים כ|בו|יים",
        "ha|no|ʁˈa do|lˈe|ket ʁˈak kʃe|ʃnˈej ha|ke|la|tˈim ke|vu|jˈim"));

    fun output(a: Boolean, b: Boolean) = when (this) {
        NOT -> !a
        AND -> a && b
        OR -> a || b
        XOR -> a != b
        NAND -> !(a && b)
        NOR -> !(a || b)
    }
}

/** Switches A, B and C occupy the three low bits, in that order. */
internal data class LogicCircuit(val first: LogicGate, val second: LogicGate? = null) {
    val gates = listOfNotNull(first, second)
    val switches = when {
        second != null -> 3
        first == LogicGate.NOT -> 1
        else -> 2
    }
    val states = 0 until (1 shl switches)

    fun lamps(bits: Int): List<Boolean> {
        val middle = first.output(bits and 1 != 0, bits and 2 != 0)
        return listOfNotNull(middle, second?.output(middle, bits and 4 != 0))
    }

    // Enumerate the small truth table, so the goal is achievable and a two-gate
    // puzzle always uses C, even if the other input could force the final output.
    fun exercises(): List<LogicExercise> = states.map(::lamps).distinct().flatMap { target ->
        val dependsOnC = second == null || second.output(target[0], false) != second.output(target[0], true)
        if (!dependsOnC) emptyList() else states.map { LogicExercise(this, it, target) }
            .filter { it.distance(it.start) >= gates.size }
    }
}

internal data class LogicExercise(val circuit: LogicCircuit, val start: Int, val target: List<Boolean>) {
    private val solutions = circuit.states.filter { circuit.lamps(it) == target }
    fun distance(bits: Int) = solutions.minOf { (bits xor it).countOneBits() }
    fun hint(bits: Int): Int? {
        val remaining = distance(bits)
        return (0 until circuit.switches).firstOrNull { distance(bits xor (1 shl it)) < remaining }
    }
    fun solved(bits: Int) = bits in solutions
}

internal fun logicDeal(level: Difficulty, random: Random): List<LogicExercise> {
    require(level == Difficulty.BIG || level == Difficulty.TEEN)
    val cascade = level == Difficulty.TEEN
    val gates = LogicGate.entries.filter { !cascade || it != LogicGate.NOT }.shuffled(random)
    val seconds = if (cascade) {
        // Sample a uniform derangement (not only a constant cyclic shift) so every valid pair combination can appear.
        var candidate: List<LogicGate>
        do {
            candidate = gates.shuffled(random)
        } while (gates.indices.any { gates[it] == candidate[it] })
        candidate
    } else emptyList()
    return gates.mapIndexed { index, first ->
        val second = if (cascade) seconds[index] else null
        // Sample target uniformly first so asymmetric truth tables (AND/OR/NAND/NOR) don't skew 75/25.
        val byTarget = LogicCircuit(first, second).exercises().groupBy { it.target }
        byTarget.values.random(random).random(random)
    }
}
