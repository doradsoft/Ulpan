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
    val parts: List<CircuitPart>,
    val positiveLeft: Boolean,
    val start: Wiring = Wiring(),
    val vertical: Boolean = false,
    val flipLayout: Boolean = false,
    val flipSwitch: Boolean = false,
    val wireColors: List<Int> = listOf(0, 1, 2, 3),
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
        val side = when {
            vertical -> if (pin % 2 == 0) "למעלה" else "למטה"
            else -> if (pin % 2 == 0) "שמאל" else "ימין"
        }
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
            val partOrders = buildList {
                for (cell in 0 until count) {
                    val switches = if (count == 2) listOf(-1) else (0 until count).filter { it != cell }
                    for (switch in switches) {
                        add(List(count) { when (it) {
                            cell -> CircuitPart.CELL
                            switch -> CircuitPart.SWITCH
                            else -> CircuitPart.BULB
                        } })
                    }
                }
            }
            // Guarantee balanced battery polarity (2 each) and mix 0°/180° horizontal with 90°/270° vertical boards.
            val polarities = listOf(true, true, false, false).shuffled(random)
            val orientations = if (count == 2) listOf(false, false, true, true).shuffled(random)
                else listOf(false, false, true, true).shuffled(random)
            val pickedParts = if (count == 2) {
                // Four distinct (parts, polarity) combinations for 2-part boards.
                listOf(partOrders[0] to true, partOrders[0] to false, partOrders[1] to true, partOrders[1] to false)
                    .shuffled(random)
            } else {
                partOrders.shuffled(random).take(4).zip(polarities)
            }
            return pickedParts.mapIndexed { index, (parts, positiveLeft) ->
                val vertical = orientations[index]
                val flipLayout = random.nextBoolean()
                val flipSwitch = random.nextBoolean()
                val colors = (0 until 6).shuffled(random).take(4)
                val start = if (count == 2 && index < 2) {
                    val pin = random.nextInt(2)
                    val target = if (random.nextBoolean()) pin + 2 else (pin xor 1) + 2
                    Wiring(listOf(Lead(pin, target)))
                } else Wiring()
                Circuit(parts, positiveLeft, start, vertical, flipLayout, flipSwitch, colors)
            }
        }
    }
}
