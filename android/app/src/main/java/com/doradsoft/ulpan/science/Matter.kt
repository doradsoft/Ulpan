package com.doradsoft.ulpan.science

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.doradsoft.ulpan.ChallengeRounds
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.speech.Reading
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

internal data class Pigment(val label: Reading, val hex: String)
internal data class Chemical(val name: Reading, val symbol: String, val melt: Int, val boil: Int)
internal data class ElementTile(val name: Reading, val symbol: String, val number: Int)
internal data class TableBlock(val group: Int, val period: Int, val columns: Int, val elements: List<ElementTile>) {
    val rows = elements.size / columns
    fun column(index: Int) = group + index % columns
    fun row(index: Int) = period + index / columns
}

internal class Matter(val samples: List<Chemical>, val paints: List<Pigment>,
                      val recipes: List<List<Pigment>>, val blocks: List<TableBlock>) {
    companion object {
        fun parse(json: String): Matter {
            val root = JSONObject(json)
            fun <T> JSONObject.entries(key: String, decode: (JSONObject) -> T): List<T> {
                val a = getJSONArray(key)
                return List(a.length()) { decode(a.getJSONObject(it)) }
            }
            fun JSONObject.label() = Reading(getString("name"), getString("ipa"))
            val materials = root.entries("materials") {
                Chemical(it.label(), it.getString("symbol"), it.getInt("melt"), it.getInt("boil"))
            }
            val paints = root.entries("paints") { Pigment(it.label(), it.getString("hex")) }
            val catalog = paints.associateBy { it.label.text }
            val recipes = root.getJSONArray("recipes")
            val mixes = List(recipes.length()) { i ->
                val row = recipes.getJSONArray(i)
                List(3) { catalog.getValue(row.getString(it)) }
            }
            val blocks = root.entries("blocks") { b ->
                TableBlock(b.getInt("group"), b.getInt("period"), b.getInt("columns"),
                    b.entries("elements") { ElementTile(it.label(), it.getString("symbol"), it.getInt("number")) })
            }
            return Matter(materials, paints, mixes, blocks)
        }
    }

    fun temperatureDeal(level: Difficulty, random: Random): List<ThermalScale> {
        val deal = if (level == Difficulty.BIG) {
            (samples.filter { it.symbol != "H₂O" }.shuffled(random).take(2) +
                samples.first { it.symbol == "H₂O" }).shuffled(random)
        } else samples.shuffled(random).take(5)
        return deal.map { ThermalScale(it, random) }
    }

    fun paintDeal(level: Difficulty, random: Random): List<PaintExercise> {
        require(level in Game.MIX_COLORS.levels)
        val width = if (level == Difficulty.LITTLE) 2 else 4
        val count = width + 2
        val hideInput = if (level == Difficulty.BIG) {
            List(count) { it < count / 2 }.shuffled(random)
        } else List(count) { false }
        return recipes.shuffled(random).take(count).mapIndexed { index, mix ->
            val colors = mix.take(2).shuffled(random) + mix[2]
            val hole = if (hideInput[index]) random.nextInt(2) else 2
            val options = (paints - colors.toSet()).shuffled(random).take(width - 1) + colors[hole]
            PaintExercise(colors, hole, options.shuffled(random))
        }
    }
}

internal data class PaintExercise(val colors: List<Pigment>, val hole: Int, val options: List<Pigment>) {
    val target get() = colors[hole]
}

/** The scale stays linear. Asymmetric margins vary the positions even for familiar materials. */
internal class ThermalScale(val chemical: Chemical, random: Random) {
    private val spread = chemical.boil - chemical.melt
    private val offsetSide = random.nextInt(3)
    private fun margin(side: Int, random: Random) = (spread * if (side == offsetSide) random.nextDouble(.90, 1.05)
        else random.nextDouble(.22, .34)).roundToInt()
    val low = chemical.melt - margin(0, random)
    val high = chemical.boil + margin(1, random)
    private val span = high - low
    private val gap = maxOf(1, span / 8)
    private val upperStart: Int
    private val lowerStart: Int
    init {
        val minHigh = chemical.melt + gap
        val maxLow = chemical.boil - gap
        val tol = maxOf(1, (span * .03).roundToInt())
        var chosenLow = minOf(maxLow, low + span / 3)
        var chosenHigh = maxOf(minHigh, high - span / 3)
        if (chosenLow == chemical.melt) chosenLow = maxOf(low, chosenLow - tol)
        if (chosenHigh == chemical.boil) chosenHigh = minOf(high, chosenHigh + tol)
        for (attempt in 0 until 40) {
            val a = low + (span * random.nextDouble(.14, .42)).roundToInt()
            val b = high - (span * random.nextDouble(.14, .42)).roundToInt()
            if (a <= maxLow && b >= minHigh && b - a >= gap &&
                abs(a - chemical.melt) > tol && abs(b - chemical.boil) > tol
            ) {
                chosenLow = a
                chosenHigh = b
                break
            }
        }
        lowerStart = chosenLow
        upperStart = chosenHigh
    }
    fun target(upper: Boolean) = if (upper) chemical.boil else chemical.melt
    fun position(degrees: Int): Float = (high - degrees).toFloat() / span
    fun start(upper: Boolean) = if (upper) upperStart else lowerStart
    fun valueAt(fraction: Float) = (high - fraction.coerceIn(0f, 1f) * span).roundToInt()

    fun move(upper: Boolean, requested: Int, other: Int, snap: Boolean): Int {
        val target = target(upper)
        val value = if (snap && abs(target - requested) <= span * .018) target else requested
        return if (upper) value.coerceIn(other + gap, high) else value.coerceIn(low, other - gap)
    }
}

@Composable
private fun rememberMatter(): Matter {
    val assets = LocalContext.current.assets
    return remember(assets) {
        Matter.parse(assets.open("matter.json").bufferedReader().use { it.readText() })
    }
}

@Composable
internal fun TemperatureScreen(home: () -> Unit, level: Difficulty) {
    val library = rememberMatter()
    ChallengeRounds(Game.TEMPERATURE, home, level) { difficulty, random ->
        library.temperatureDeal(difficulty, random).map(::TemperatureRound)
    }
}

@Composable
internal fun PaintScreen(home: () -> Unit, level: Difficulty) {
    val library = rememberMatter()
    ChallengeRounds(Game.MIX_COLORS, home, level) { difficulty, random ->
        library.paintDeal(difficulty, random).map(::PaintRound)
    }
}

@Composable
internal fun ElementScreen(home: () -> Unit, level: Difficulty) {
    val library = rememberMatter()
    ChallengeRounds(Game.ELEMENTS, home, level) { difficulty, random ->
        library.blocks.shuffled(random).take(4).map { ElementRound(it, difficulty, random) }
    }
}
