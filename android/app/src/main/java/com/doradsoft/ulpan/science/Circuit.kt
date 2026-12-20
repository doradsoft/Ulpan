package com.doradsoft.ulpan.science

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import java.io.Serializable
import kotlin.random.Random

internal enum class CircuitPart(val nameReading: Reading) {
    CELL(Reading("סו|ל|לה", "so|le|lˈa")),
    BULB(Reading("נו|רה", "nu|ʁˈa")),
    SWITCH(Reading("מ|תג", "mˈe|teɡ")),
}

internal data class Lead(val a: Int, val b: Int) : Serializable {
    fun other(pin: Int) = when (pin) { a -> b; b -> a; else -> null }
}

internal data class Wiring(val leads: List<Lead> = emptyList(), val closed: Boolean = false) : Serializable {
    fun at(pin: Int) = leads.firstOrNull { it.other(pin) != null }
    fun unplug(pin: Int) = copy(leads = leads.filter { it.other(pin) == null })
}

internal data class Circuit(
    val parts: List<CircuitPart>, val positiveLeft: Boolean, val start: Wiring = Wiring(),
) {
    val terminals = 0 until parts.size * 2
    val hasSwitch = CircuitPart.SWITCH in parts
    val question = when (parts.size) {
        2 -> Reading("חב|רו את ה|סו|ל|לה ל|נו|רה", "χab|ʁˈu et ha|so|le|lˈa la|nu|ʁˈa")
        3 -> Reading("חב|רו את ה|מ|ע|גל ו|סג|רו את ה|מ|תג", "χab|ʁˈu et ha|ma|ʔa|ɡˈal ve|siɡ|ʁˈu et ha|mˈe|teɡ")
        else -> Reading("חב|רו שתי נו|רות ב|טור ו|סג|רו את ה|מ|תג",
            "χab|ʁˈu ʃtˈej nu|ʁˈot be|tˈuʁ ve|siɡ|ʁˈu et ha|mˈe|teɡ")
    }
    fun lit(state: Wiring) = state.leads.size == parts.size && (!hasSwitch || state.closed)

    fun name(pin: Int): String {
        val part = parts[pin / 2]
        val side = if (pin % 2 == 0) "שמאל" else "ימין"
        val label = part.nameReading.text
        return when (part) {
            CircuitPart.CELL -> if ((pin % 2 == 0) == positiveLeft) "סוללה, פלוס" else "סוללה, מינוס"
            CircuitPart.SWITCH -> "$label, $side"
            CircuitPart.BULB -> "$label ${parts.take(pin / 2 + 1).count { it == part }}, $side"
        }
    }

    fun connect(state: Wiring, a: Int, b: Int): Wiring? {
        if (a !in terminals || b !in terminals || a / 2 == b / 2) return null
        if (state.at(a) != null || state.at(b) != null) return null
        // Each part pairs two terminals. Follow the existing path to its free end,
        // treating the switch as closed to reserve one series loop for the whole board.
        var end = a xor 1
        while (true) {
            val next = state.at(end)?.other(end) ?: break
            end = next xor 1
        }
        if (end == b && state.leads.size + 1 != parts.size) return null
        return state.copy(leads = state.leads + Lead(a, b))
    }

    fun suggest(state: Wiring, selected: Int?): Lead? {
        val a = selected ?: terminals.firstOrNull { state.at(it) == null } ?: return null
        val b = terminals.firstOrNull { connect(state, a, it) != null } ?: return null
        return Lead(a, b)
    }

    companion object {
        fun deal(level: Difficulty, random: Random): List<Circuit> {
            val count = level.ordinal + 1
            require(count in 2..4)
            val options = buildList {
                for (cell in 0 until count) {
                    val switches = if (count == 2) listOf(-1) else (0 until count).filter { it != cell }
                    for (switch in switches) {
                        val parts = List(count) { when (it) {
                            cell -> CircuitPart.CELL
                            switch -> CircuitPart.SWITCH
                            else -> CircuitPart.BULB
                        } }
                        add(Circuit(parts, false))
                        add(Circuit(parts, true))
                    }
                }
            }
            return options.shuffled(random).take(4).mapIndexed { index, board ->
                if (count == 2 && index < 2) {
                    val pin = random.nextInt(2)
                    board.copy(start = Wiring(listOf(Lead(pin, pin + 2))))
                } else board
            }
        }
    }
}
