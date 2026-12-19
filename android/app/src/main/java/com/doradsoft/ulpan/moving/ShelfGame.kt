package com.doradsoft.ulpan.moving

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.addition.numberReading
import com.doradsoft.ulpan.colors.Paint
import com.doradsoft.ulpan.moving.ShelfShape.*
import com.doradsoft.ulpan.speech.Reading
import kotlin.math.abs
import kotlin.random.Random

internal enum class ShelfMode(
    val levels: Set<Difficulty> = Difficulty.entries.toSet(), val arithmetic: Boolean = false,
) {
    NUMBER,
    COLOR(Difficulty.entries.toSet() - Difficulty.TEEN),
    GEOMETRY,
    ADD(Difficulty.entries.toSet() - Difficulty.BABY, true),
    SUBTRACT(setOf(Difficulty.BIG, Difficulty.TEEN), true),
    MULTIPLY(setOf(Difficulty.BIG, Difficulty.TEEN), true),
    POWER(setOf(Difficulty.TEEN), true),
}

internal enum class ShelfKind { BANANAS, YOGURTS, EGGS, COLOR, COOKIE }

internal enum class ShelfShape(val label: Reading) {
    CIRCLE(Reading("עי|גול", "ʔi|ɡˈul")),
    TRIANGLE(Reading("מ|שו|לש", "me|ʃu|lˈaʃ")),
    SQUARE(Reading("רי|בו|ע", "ʁi|bˈu|a")),
    RECTANGLE(Reading("מל|בן", "mal|bˈen")),
    STAR(Reading("כו|כב", "ko|χˈav")),
    HEART(Reading("לב", "lˈev")),
    OVAL(Reading("א|ליפ|סה מ|או|ר|כת", "ʔe|lˈip|sa me|ʔo|ʁˈe|χet")),
    DIAMOND(Reading("מ|עו|ין", "me|ʔu|jˈan")),
    PENTAGON(Reading("מ|חו|מש", "me|χu|mˈaʃ")),
    HEXAGON(Reading("מ|שו|שה", "me|ʃu|ʃˈe")),
}

private val containers = listOf(ShelfKind.BANANAS, ShelfKind.YOGURTS, ShelfKind.EGGS)
private val fruits = listOf(Paint.RED, Paint.YELLOW, Paint.GREEN, Paint.PURPLE, Paint.ORANGE, Paint.PINK)
private val grapefruit = Reading("אש|כו|לית", "ʔeʃ|ko|lˈit")

internal data class ShelfItem(
    val kind: ShelfKind, val count: Int = 1, val paint: Paint? = null, val shape: ShelfShape? = null,
    val rotation: Float = 0f,
) {
    init {
        require(count in 1..12 && (kind in containers || count == 1))
        require((kind == ShelfKind.COLOR) == (paint != null))
        require((kind == ShelfKind.COOKIE) == (shape != null))
    }

    val reading = when (kind) {
        ShelfKind.COLOR -> if (paint == Paint.PINK) grapefruit else checkNotNull(paint).subject
        ShelfKind.COOKIE -> checkNotNull(shape).label
        else -> quantityReading(kind, count)
    }
}

// One speech span per printed numeral, including multiword Hebrew numbers.
private fun digitSound(n: Int) = numberReading(n).ipa.replace(' ', ',')

internal data class ShelfExpression(
    val mode: ShelfMode, val left: Int, val right: Int, val missingOperand: Boolean,
) {
    init {
        if (mode == ShelfMode.POWER) require(missingOperand && right in 2..3)
    }

    private val value = when (mode) {
        ShelfMode.ADD -> left + right
        ShelfMode.SUBTRACT -> left - right
        ShelfMode.MULTIPLY -> left * right
        ShelfMode.POWER -> (1..right).fold(1) { n, _ -> n * left }
        else -> error("Expected a calculation")
    }

    // Older learners can solve larger calculations while every answer still fits on a shelf.
    val answer = when {
        !missingOperand -> value
        mode == ShelfMode.POWER -> left
        else -> right
    }
    val reading = when (mode) {
        ShelfMode.ADD -> binary("+", "veʔˈod")
        ShelfMode.SUBTRACT -> binary("−", "paχˈot")
        ShelfMode.MULTIPLY -> binary("×", "kafˈul")
        ShelfMode.POWER -> Reading("?|${if (right == 2) '²' else '³'} = $value",
            "kˈama|beχezkˈat,${digitSound(right)} ʃavˈe ${digitSound(value)}")
        else -> error("Expected a calculation")
    }

    private fun binary(symbol: String, sound: String) = if (missingOperand)
        Reading("$left $symbol ? = $value", "${digitSound(left)} $sound kˈama ʃavˈe ${digitSound(value)}")
    else Reading("$left $symbol $right", "${digitSound(left)} $sound ${digitSound(right)}")

    fun commonMistakes(): List<Int> = when (mode) {
        ShelfMode.ADD -> if (missingOperand) listOf(answer + 10, answer - 10) else listOf(abs(left - right))
        ShelfMode.SUBTRACT -> listOf(left + right, abs(left % 10 - right % 10))
        ShelfMode.MULTIPLY -> if (missingOperand) listOf(left) else listOf(left + right, value - left, value - right)
        ShelfMode.POWER -> listOf(value / right, right)
        else -> emptyList()
    }
}

/** A selection follows the item's slot, regardless of its current position on screen. */
internal interface MovingChallenge<T> {
    val choices: List<T>
    val target: Int
    val answer: T get() = choices[target]
    val question: Reading
    val prompt: Reading
    fun accepts(index: Int) = index == target
}

internal data class ShelfGame(
    val mode: ShelfMode,
    override val choices: List<ShelfItem>,
    override val target: Int,
    val expression: ShelfExpression? = null,
) : MovingChallenge<ShelfItem> {
    init {
        require(target in choices.indices && choices.size in 2..6)
        require(if (mode.arithmetic) expression?.mode == mode && expression.answer == answer.count
            else expression == null)
    }

    override val question = when (mode) {
        ShelfMode.NUMBER -> Reading("מצ|או את ה|כ|מות ה|מת|אי|מה", "mits|ʔˈu ʔet ha|ka|mˈut ha|mat|ʔi|mˈa")
        ShelfMode.COLOR -> Reading("מצ|או פ|רי ב|צ|בע ה|זה", "mits|ʔˈu pe|ʁˈi ba|tsˈe|va ha|zˈe")
        ShelfMode.GEOMETRY -> Reading("מצ|או עו|גי|יה ב|צו|רה ה|זאת", "mits|ʔˈu ʔu|ɡi|jˈa ba|tsu|ʁˈa ha|zˈot")
        else -> if (expression?.missingOperand == true)
            Reading("מ|הו ה|מס|פר ה|ח|סר?", "ma|hˈu ha|mis|pˈaʁ ha|χa|sˈeʁ")
        else Reading("פת|רו ו|ב|ח|רו את ה|כ|מות ה|מת|אי|מה",
            "pit|ʁˈu ve|va|χa|ʁˈu ʔet ha|ka|mˈut ha|mat|ʔi|mˈa")
    }
    override val prompt = when (mode) {
        ShelfMode.NUMBER -> Reading(answer.count.toString(), digitSound(answer.count))
        ShelfMode.COLOR -> checkNotNull(answer.paint).label
        ShelfMode.GEOMETRY -> checkNotNull(answer.shape).label
        else -> checkNotNull(expression).reading
    }
}

private fun calculations(mode: ShelfMode, level: Difficulty, random: Random): List<ShelfExpression> {
    fun five(range: IntRange) = range.shuffled(random).take(5)
    val pairs = when (mode) {
        ShelfMode.ADD, ShelfMode.SUBTRACT -> if (level == Difficulty.TEEN) {
            // Always cross a tens boundary. The same facts work in either direction.
            (3..12).filterNot { it == 10 }.shuffled(random).take(5).map { amount ->
                val known = (2..7).random(random) * 10 + (10 - amount % 10..9).random(random)
                if (mode == ShelfMode.ADD) known to amount else (known + amount) to known
            }
        } else if (mode == ShelfMode.ADD) {
            val minimum = if (level == Difficulty.LITTLE) 1 else 2
            five(if (level == Difficulty.LITTLE) 3..8 else 6..12).map { sum ->
                val left = (minimum..sum - minimum).random(random)
                left to (sum - left)
            }
        } else {
            five(2..10).map { difference ->
                val right = (2..14 - difference).random(random)
                (difference + right) to right
            }
        }
        ShelfMode.MULTIPLY -> if (level == Difficulty.TEEN) {
            five(5..12).map { factor -> ((4..12) - factor).random(random) to factor }
        } else {
            val dozen = if (random.nextBoolean()) 3 to 4 else 2 to 6
            listOf(2 to 2, 2 to 3, 2 to 4, 3 to 3, 2 to 5, dozen).shuffled(random).take(5)
                .map { (a, b) -> if (random.nextBoolean()) a to b else b to a }
        }
        ShelfMode.POWER -> {
            // Every set has squares and cubes. Keep the spoken power within numberReading's range.
            val bases = five(3..12)
            val cubes = bases.filter { it <= 9 }.take(2)
            bases.map { it to if (it in cubes) 3 else 2 }
        }
        else -> error("Expected a calculation")
    }
    val missing = level == Difficulty.TEEN && mode != ShelfMode.SUBTRACT
    return pairs.map { (left, right) -> ShelfExpression(mode, left, right, missing) }
}

private fun colorOptions(answer: Paint, size: Int, random: Random): List<ShelfItem> {
    val close = when (answer) {
        Paint.RED, Paint.ORANGE, Paint.YELLOW -> listOf(Paint.RED, Paint.ORANGE, Paint.YELLOW)
        Paint.PURPLE, Paint.PINK -> listOf(Paint.PINK, Paint.PURPLE, Paint.RED)
        else -> listOf(Paint.GREEN, Paint.YELLOW, Paint.ORANGE)
    }
    val options = if (size == 2) fruits.shuffled(random) else close + fruits.shuffled(random)
    return (listOf(answer) + options).distinct().take(size).map { ShelfItem(ShelfKind.COLOR, paint = it) }
}

private val firstShapes = listOf(CIRCLE, TRIANGLE, SQUARE, STAR, HEART)
private val advancedShapes = listOf(OVAL, RECTANGLE, DIAMOND, PENTAGON, HEXAGON)

private fun shapeOptions(answer: ShelfShape, level: Difficulty, size: Int, random: Random): List<ShelfItem> {
    val similar = when (answer) {
        CIRCLE -> listOf(OVAL, HEART)
        OVAL -> listOf(CIRCLE, RECTANGLE)
        TRIANGLE -> listOf(DIAMOND, PENTAGON)
        STAR -> listOf(PENTAGON, HEXAGON)
        HEART -> listOf(OVAL, CIRCLE)
        SQUARE -> listOf(RECTANGLE, DIAMOND)
        DIAMOND -> listOf(RECTANGLE, HEXAGON)
        RECTANGLE -> listOf(DIAMOND, OVAL)
        PENTAGON -> listOf(HEXAGON, STAR)
        HEXAGON -> listOf(PENTAGON, DIAMOND)
    }
    // A square is both a rectangle and a rhombus. Do not offer a second valid cookie.
    val options = if (level == Difficulty.BABY) firstShapes.shuffled(random)
        else (similar + ShelfShape.entries.shuffled(random)).filterNot {
            it == SQUARE && (answer == RECTANGLE || answer == DIAMOND)
        }
    return (listOf(answer) + options).distinct().take(size).map { shape ->
        val angle = when (level) {
            Difficulty.BABY -> 0
            Difficulty.LITTLE -> (10..18).random(random)
            Difficulty.BIG -> (18..35).random(random)
            Difficulty.TEEN -> (1..179).random(random)
        }
        ShelfItem(ShelfKind.COOKIE, shape = shape,
            rotation = if (shape == CIRCLE) 0f else if (random.nextBoolean()) angle.toFloat() else -angle.toFloat())
    }
}

private fun quantities(
    answer: Int, expression: ShelfExpression?, kind: ShelfKind, size: Int, level: Difficulty, random: Random,
): List<ShelfItem> {
    val limit = when (level) {
        Difficulty.BABY -> 5
        Difficulty.LITTLE -> 9
        else -> if (kind == ShelfKind.EGGS) 11 else 12
    }
    val pool = (1..limit).shuffled(random)
    // Keep both adjacent counts and one realistic calculation error, then fill by distance.
    val options = if (level == Difficulty.BABY) pool else {
        val slip = expression?.commonMistakes()?.firstOrNull { it in pool && abs(it - answer) > 1 }
        listOfNotNull(answer - 1, answer + 1, slip).filter { it in pool } + pool.sortedBy { abs(it - answer) }
    }
    return (listOf(answer) + options).distinct().take(size).map { ShelfItem(kind, it) }
}

/** Each card has five rounds of its own subject. The seed also restores all rotations and positions. */
internal fun shelfGames(level: Difficulty, random: Random, mode: ShelfMode): List<ShelfGame> {
    require(level in mode.levels)
    val size = when (level) {
        Difficulty.BABY -> 2
        Difficulty.LITTLE -> 4
        Difficulty.BIG, Difficulty.TEEN -> 6
    }
    fun round(items: List<ShelfItem>, expression: ShelfExpression? = null): ShelfGame {
        val shuffled = items.shuffled(random)
        return ShelfGame(mode, shuffled, shuffled.indexOf(items.first()), expression)
    }
    if (mode == ShelfMode.COLOR) {
        return fruits.shuffled(random).take(5).map { round(colorOptions(it, size, random)) }
    }
    if (mode == ShelfMode.GEOMETRY) {
        val shapes = when (level) {
            Difficulty.BABY -> firstShapes
            Difficulty.LITTLE -> firstShapes + listOf(OVAL, RECTANGLE)
            Difficulty.BIG -> ShelfShape.entries
            Difficulty.TEEN -> advancedShapes
        }
        return shapes.shuffled(random).take(5).map { round(shapeOptions(it, level, size, random)) }
    }

    val problems = if (mode.arithmetic) calculations(mode, level, random) else emptyList()
    val numbers = when (level) {
        Difficulty.BABY -> 1..5
        Difficulty.LITTLE -> 3..8
        Difficulty.BIG -> 4..12
        Difficulty.TEEN -> 7..12
    }
    val values = if (mode.arithmetic) problems.map { it.answer } else numbers.shuffled(random).take(5)
    // Use the same packaging across one board. Choose trays only where even one extra egg fits.
    val eggRounds = values.indices.filter { values[it] <= 10 }.shuffled(random).take(2)
    val others = listOf(ShelfKind.BANANAS, ShelfKind.YOGURTS).shuffled(random)
    var pack = 0
    return values.mapIndexed { i, value ->
        val kind = if (i in eggRounds) ShelfKind.EGGS else others[pack++ % others.size]
        val expression = problems.getOrNull(i)
        round(quantities(value, expression, kind, size, level, random), expression)
    }
}

private fun quantityReading(kind: ShelfKind, count: Int): Reading {
    if (count == 1) return when (kind) {
        ShelfKind.BANANAS -> Reading("ב|נ|נה א|חת", "ba|na|nˈa ʔa|χˈat")
        ShelfKind.EGGS -> Reading("בי|צה א|חת", "bej|tsˈa ʔa|χˈat")
        ShelfKind.YOGURTS -> Reading("ג|בי|ע יו|גורט א|חד", "ɡa|vˈi|a jˈo|ɡuʁt ʔe|χˈad")
        else -> error("Expected a quantity")
    }
    if (kind == ShelfKind.YOGURTS) {
        val (digits, sound) = cupNumbers[count - 2]
        return Reading("$digits גבי|עי יו|גורט", "$sound ɡvi|ʔˈej jˈo|ɡuʁt")
    }
    val digits = if (count == 2) Reading("שתי", "ʃtˈej") else numberReading(count)
    return if (kind == ShelfKind.BANANAS) Reading("${digits.text} ב|נ|נות", "${digits.ipa} ba|na|nˈot")
        else Reading("${digits.text} בי|צים", "${digits.ipa} bej|tsˈim")
}

// Hebrew numerals agree with the masculine noun גביע.
private val cupNumbers = listOf(
    "שני" to "ʃnˈej", "שלו|שה" to "ʃlo|ʃˈa", "אר|ב|עה" to "ʔaʁ|ba|ʔˈa",
    "ח|מי|שה" to "χa|mi|ʃˈa", "שי|שה" to "ʃi|ʃˈa", "שב|עה" to "ʃiv|ʔˈa",
    "שמו|נה" to "ʃmo|nˈa", "תש|עה" to "tiʃ|ʔˈa", "ע|ש|רה" to "ʔa|sa|ʁˈa",
    "א|חד ע|שר" to "ʔe|χˈad ʔa|sˈaʁ", "שנים ע|שר" to "ʃnˈejm ʔa|sˈaʁ",
)
