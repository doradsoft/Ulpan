package com.doradsoft.ulpan.temple

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import java.io.Serializable
import kotlin.random.Random

internal enum class Wall(val title: String, val direction: String) {
    NORTH("צפון", "ממערב למזרח"), SOUTH("דרום", "ממערב למזרח"),
    EAST("מזרח", "מצפון לדרום"), WEST("מערב", "מצפון לדרום"),
}

// Middot 1:4–5, 2:6. The order within each wall is also used for the study guide
// and the diagram. Northern aliases follow Tiferet Yisrael, Yachin on Middot 2:6.
internal enum class CourtGate(
    val wall: Wall, spelling: String, sounds: String, val extra: Boolean = false,
    val alias: Reading? = null,
) {
    SPARK(Wall.NORTH, "ש|ער ה|ני|צוץ", "ʃˈa|ʔaʁ ha|ni|tsˈots",
        alias = Reading("ש|ער י|כנ|יה", "ʃˈa|ʔaʁ je|χon|jˈa")),
    OFFERING(Wall.NORTH, "ש|ער ה|קר|בן", "ʃˈa|ʔaʁ ha|koʁ|bˈan"),
    WOMEN(Wall.NORTH, "ש|ער ה|נ|שים", "ʃˈa|ʔaʁ ha|na|ʃˈim", extra = true),
    HEARTH(Wall.NORTH, "ש|ער בית ה|מו|קד", "ʃˈa|ʔaʁ bˈet ha|mo|kˈed",
        alias = Reading("ש|ער ה|שיר", "ʃˈa|ʔaʁ ha|ʃˈiʁ")),

    UPPER(Wall.SOUTH, "ש|ער ה|על|יון", "ʃˈa|ʔaʁ ha|ʔel|jˈon", extra = true),
    KINDLING(Wall.SOUTH, "ש|ער ה|ד|לק", "ʃˈa|ʔaʁ ha|dˈe|lek"),
    FIRSTBORN(Wall.SOUTH, "ש|ער ה|ב|כו|רות", "ʃˈa|ʔaʁ ha|be|χo|ʁˈot"),
    WATER(Wall.SOUTH, "ש|ער ה|מ|ים", "ʃˈa|ʔaʁ ha|mˈa|jim"),

    NORTH_WICKET(Wall.EAST, "פש|פש צפו|ני", "piʃ|pˈaʃ tsfo|nˈi", extra = true),
    NICANOR(Wall.EAST, "ש|ער ני|ק|נור", "ʃˈa|ʔaʁ ni|ka|nˈoʁ"),
    SOUTH_WICKET(Wall.EAST, "פש|פש דרו|מי", "piʃ|pˈaʃ dʁo|mˈi", extra = true),

    // These two have no names in the Mishnah. Only describe their relative positions.
    NORTH_WEST(Wall.WEST, "פ|תח מ|ע|ר|בי צפו|ני", "pˈe|taχ ma|ʔa|ʁa|vˈi tsfo|nˈi", extra = true),
    SOUTH_WEST(Wall.WEST, "פ|תח מ|ע|ר|בי דרו|מי", "pˈe|taχ ma|ʔa|ʁa|vˈi dʁo|mˈi", extra = true);

    val reading = Reading(if (extra) "($spelling)" else spelling, sounds)
    val label get() = reading.text
}

internal val byWall = CourtGate.entries.groupBy { it.wall }
internal val courtQuestion = Reading("אי|זה ש|ער מ|סו|מן?", "ˈe|ze ʃˈa|ʔaʁ me|su|mˈan")

internal data class TempleRound(
    val seed: Int = Random.nextInt(),
    val index: Int = 0,
    val selection: CourtGate? = null,
    val completed: Set<CourtGate> = emptySet(),
    val difficulty: Difficulty = Difficulty.BIG,
) : Serializable {
    val order = CourtGate.entries.shuffled(Random(seed))
    val gate = order[index]
    val options: List<CourtGate> = Random(seed + index + 1).let { random ->
        val count = when (difficulty) {
            Difficulty.BIG -> 4
            Difficulty.TEEN -> 6
            else -> error("Temple starts at BIG")
        }
        val sameWall = (order - gate).filter { it.wall == gate.wall }.shuffled(random)
        val otherWalls = (order - gate).filter { it.wall != gate.wall }.shuffled(random)
        // On TEEN, prioritize same-wall distractors so players must know gate positions along each wall.
        val other = if (difficulty == Difficulty.TEEN) {
            (sameWall.take(minOf(3, sameWall.size)) + otherWalls).take(count - 1)
        } else {
            (order - gate).shuffled(random).take(count - 1)
        }
        (other + gate).shuffled(random)
    }
    val solved get() = gate in completed
    val complete get() = completed.size == order.size

    fun withDifficulty(level: Difficulty) = if (level == difficulty) this else
        copy(difficulty = level, selection = gate.takeIf { solved })

    fun jump(target: CourtGate) = if (target == gate) this else
        copy(index = order.indexOf(target), selection = target.takeIf { it in completed })

    fun pick(answer: CourtGate) = when {
        solved || answer !in options -> this
        answer == gate -> copy(selection = answer, completed = completed + answer)
        else -> copy(selection = answer)
    }
    fun advance() = when {
        !solved -> this
        complete -> generateSequence { TempleRound(difficulty = difficulty) }
            .first { it.gate != gate && it.order != order }
        else -> jump((order.drop(index + 1) + order.take(index)).first { it !in completed })
    }
}
