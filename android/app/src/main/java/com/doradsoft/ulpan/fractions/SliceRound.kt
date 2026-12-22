package com.doradsoft.ulpan.fractions

import androidx.compose.runtime.Composable
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import java.io.Serializable
import kotlin.random.Random

internal fun sliceRounds(difficulty: Difficulty, random: Random): List<SliceRound> {
    val deck = fractionsFor(difficulty)
    val choices = when (difficulty) {
        Difficulty.LITTLE -> deck + Fraction(2, 4, "שני ר|ב|עים", "ʃnˈej ʁe|va|ʔˈim")
        Difficulty.BIG -> deck + extraWeights.filter { it.denominator in 5..6 }
        Difficulty.TEEN -> deck + extraWeights.filter { it.denominator in 7..10 }
        Difficulty.BABY -> error("Fractions starts at LITTLE")
    }
    return choices.shuffled(random).take(5).map { part ->
        val angle = if (difficulty == Difficulty.LITTLE) -90f else -90f + random.nextInt(12) * 30f
        SliceRound(part, baseAngle = angle, flavor = random.nextInt(cakeFlavors.size))
    }
}

internal class SliceRound(
    val part: Fraction,
    val baseAngle: Float = -90f,
    val flavor: Int = 0,
) : Challenge {
    override val question = Reading(
        "הר|כי|בו ${part.spelling} מ|ה|עו|גה",
        "haʁ|kˈi|vu ${part.pronunciation} me|ha|ʔu|ɡˈa",
    )
    override val source = "לוּשִׁי וַעֲשִׂי עֻגוֹת\nבראשית י״ח, ו׳ · פרשת וירא"
    override val varietyKey get() = "${part.key}|$baseAngle|$flavor"

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        SliceBoard(part, solved, answer, baseAngle, flavor)
    }
}

// Only completed drops belong to the cake. Preserve their order so undo works after rotation.
internal data class SliceCake(val total: Int, val filled: List<Int> = emptyList()) : Serializable {
    init {
        require(total >= 2 && filled.distinct().size == filled.size && filled.all { it in 0 until total })
    }

    val remaining get() = total - filled.size
    fun place(slot: Int?): SliceCake =
        if (slot == null || slot !in 0 until total || slot in filled) this else copy(filled = filled + slot)

    fun addNext() = place((0 until total).firstOrNull { it !in filled })
    fun toggle(slot: Int) = if (slot in filled) copy(filled = filled - slot) else place(slot)
    fun undo() = copy(filled = filled.dropLast(1))
    fun matches(target: Fraction) = total == target.denominator && filled.size == target.numerator
}
