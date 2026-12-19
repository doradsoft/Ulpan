package com.doradsoft.ulpan.moving

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.addition.numberReading
import com.doradsoft.ulpan.colors.Paint
import com.doradsoft.ulpan.moving.ShelfShape.*
import com.doradsoft.ulpan.speech.Reading
import kotlin.math.abs
import kotlin.random.Random

internal const val SHELF_PHASES = 3
internal const val SHELF_STEPS = 4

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
private val fruitNames = mapOf(
    Paint.RED to listOf(Paint.RED.subject, Reading("תות", "tˈut")),
    Paint.YELLOW to listOf(Paint.YELLOW.subject, Reading("ב|נ|נה", "ba|na|nˈa")),
    Paint.GREEN to listOf(Paint.GREEN.subject, Reading("א|גס", "ʔa|ɡˈas")),
    Paint.PURPLE to listOf(Paint.PURPLE.subject, Reading("ש|זיף", "ʃe|zˈif")),
    Paint.ORANGE to listOf(Paint.ORANGE.subject, Reading("מש|מש", "miʃ|mˈeʃ")),
    Paint.PINK to listOf(Reading("אש|כו|לית", "ʔeʃ|ko|lˈit"), Reading("גו|יא|בה", "ɡu|jˈa|va")),
)

internal data class ShelfItem(
    val kind: ShelfKind, val count: Int = 1, val paint: Paint? = null, val shape: ShelfShape? = null,
    val rotation: Float = 0f, val variant: Int = 0,
) {
    init {
        require(count in 1..12 && (kind in containers || count == 1))
        require((kind == ShelfKind.COLOR) == (paint != null))
        require((kind == ShelfKind.COOKIE) == (shape != null))
    }

    val reading = when (kind) {
        ShelfKind.COLOR -> fruitNames.getValue(checkNotNull(paint))[variant]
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

/** Indices follow the items around the shelf, independently of the visible keyboard slots. */
internal interface MovingChallenge<T> {
    val choices: List<T>
    val targets: Set<Int>
    val answer: T get() = choices[targets.first()]
    val question: Reading
    val prompt: Reading
    fun accepts(index: Int) = index in targets
}

internal data class ShelfGame(
    val mode: ShelfMode,
    val phase: Int,
    val step: Int,
    override val choices: List<ShelfItem>,
    override val targets: Set<Int>,
    val expression: ShelfExpression? = null,
) : MovingChallenge<ShelfItem> {
    init {
        require(phase in 0 until SHELF_PHASES && step in 0 until SHELF_STEPS)
        require(targets.size in 2..4 && targets.all { it in choices.indices })
        require(choices.size in 8..12 && choices.size % 2 == 0)
        require(if (mode.arithmetic) expression?.mode == mode && expression.answer == answer.count
            else expression == null)
    }

    override val question = when (mode) {
        ShelfMode.NUMBER -> Reading("מצ|או את כל ה|ק|בו|צות ה|מת|אי|מות",
            "mits|ʔˈu ʔet kol ha|ke|vu|tsˈot ha|mat|ʔi|mˈot")
        ShelfMode.COLOR -> Reading("מצ|או את כל ה|פי|רות ב|צ|בע ה|זה",
            "mits|ʔˈu ʔet kol ha|pe|ʁˈot ba|tsˈe|va ha|zˈe")
        ShelfMode.GEOMETRY -> Reading("מצ|או את כל ה|עו|גי|ות ב|צו|רה ה|זאת",
            "mits|ʔˈu ʔet kol ha|ʔu|ɡi|jˈot ba|tsu|ʁˈa ha|zˈot")
        else -> if (expression?.missingOperand == true)
            Reading("מ|הו ה|מס|פר ה|ח|סר? מצ|או את כל ה|הת|א|מות",
                "ma|hˈu ha|mis|pˈaʁ ha|χa|sˈeʁ? mits|ʔˈu ʔet kol ha|hat|ʔa|mˈot")
        else Reading("פת|רו ו|מצ|או את כל ה|הת|א|מות",
            "pit|ʁˈu u|mits|ʔˈu ʔet kol ha|hat|ʔa|mˈot")
    }
    override val prompt = when (mode) {
        ShelfMode.NUMBER -> Reading(answer.count.toString(), digitSound(answer.count))
        ShelfMode.COLOR -> checkNotNull(answer.paint).label
        ShelfMode.GEOMETRY -> checkNotNull(answer.shape).label
        else -> checkNotNull(expression).reading
    }
}

private fun calculations(mode: ShelfMode, level: Difficulty, random: Random): List<ShelfExpression> {
    fun sample(range: IntRange) = range.shuffled(random).take(SHELF_STEPS)
    val pairs = when (mode) {
        ShelfMode.ADD, ShelfMode.SUBTRACT -> if (level == Difficulty.TEEN) {
            // Always cross a tens boundary. The same facts work in either direction.
            (3..12).filterNot { it == 10 }.shuffled(random).take(SHELF_STEPS).map { amount ->
                val known = (2..7).random(random) * 10 + (10 - amount % 10..9).random(random)
                if (mode == ShelfMode.ADD) known to amount else (known + amount) to known
            }
        } else if (mode == ShelfMode.ADD) {
            val minimum = if (level == Difficulty.LITTLE) 1 else 2
            sample(if (level == Difficulty.LITTLE) 3..8 else 6..12).map { sum ->
                val left = (minimum..sum - minimum).random(random)
                left to (sum - left)
            }
        } else {
            sample(2..10).map { difference ->
                val right = (2..14 - difference).random(random)
                (difference + right) to right
            }
        }
        ShelfMode.MULTIPLY -> if (level == Difficulty.TEEN) {
            sample(5..12).map { factor -> ((4..12) - factor).random(random) to factor }
        } else {
            val dozen = if (random.nextBoolean()) 3 to 4 else 2 to 6
            listOf(2 to 2, 2 to 3, 2 to 4, 3 to 3, 2 to 5, dozen).shuffled(random).take(SHELF_STEPS)
                .map { (a, b) -> if (random.nextBoolean()) a to b else b to a }
        }
        ShelfMode.POWER -> {
            // Every set has squares and cubes. Keep the spoken power within numberReading's range.
            val bases = sample(3..12)
            val cubes = bases.filter { it <= 9 }.take(2)
            bases.map { it to if (it in cubes) 3 else 2 }
        }
        else -> error("Expected a calculation")
    }
    val missing = level == Difficulty.TEEN && mode != ShelfMode.SUBTRACT
    return pairs.map { (left, right) -> ShelfExpression(mode, left, right, missing) }
}

private class ShelfContents(val matches: List<ShelfItem>, val others: List<ShelfItem>) {
    fun deal(mode: ShelfMode, phase: Int, step: Int, random: Random, expression: ShelfExpression? = null): ShelfGame {
        // Both scrolling rows carry at least one answer. Position is never the item's identity.
        val upperMatches = (matches.size + random.nextInt(2)) / 2
        val upperOthers = (matches.size + others.size) / 2 - upperMatches
        val choices = (matches.take(upperMatches) + others.take(upperOthers)).shuffled(random) +
            (matches.drop(upperMatches) + others.drop(upperOthers)).shuffled(random)
        val example = matches.first()
        val targets = choices.indices.filterTo(linkedSetOf()) { i ->
            val item = choices[i]
            when (mode) {
                ShelfMode.COLOR -> item.paint == example.paint
                ShelfMode.GEOMETRY -> item.shape == example.shape
                else -> item.count == example.count
            }
        }
        return ShelfGame(mode, phase, step, choices, targets, expression)
    }
}

private fun colorOptions(answer: Paint, size: Int, random: Random): ShelfContents {
    fun pair(paint: Paint) = List(2) { ShelfItem(ShelfKind.COLOR, paint = paint, variant = it) }.shuffled(random)
    val close = when (answer) {
        Paint.RED, Paint.ORANGE, Paint.YELLOW -> listOf(Paint.RED, Paint.ORANGE, Paint.YELLOW)
        Paint.PURPLE, Paint.PINK -> listOf(Paint.PINK, Paint.PURPLE, Paint.RED)
        else -> listOf(Paint.GREEN, Paint.YELLOW, Paint.ORANGE)
    }
    // Show each hue once before adding its second fruit, starting with confusable colors.
    val pairs = (close + fruitNames.keys.shuffled(random)).distinct().filterNot { it == answer }.map(::pair)
    val distractors = pairs.map { it.first() } + pairs.map { it.last() }
    return ShelfContents(pair(answer), distractors.take(size - 2).shuffled(random))
}

private val firstShapes = listOf(CIRCLE, TRIANGLE, SQUARE, STAR, HEART)
private val advancedShapes = listOf(OVAL, RECTANGLE, DIAMOND, PENTAGON, HEXAGON)

private fun shapeOptions(
    answer: ShelfShape, level: Difficulty, size: Int, wins: Int, random: Random,
): ShelfContents {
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
    // A square is both a rectangle and a rhombus. Avoid two valid names on those rounds.
    val shapes = if (level == Difficulty.BABY) firstShapes.shuffled(random)
        else (similar + ShelfShape.entries.shuffled(random)).distinct().filterNot {
            it == SQUARE && (answer == RECTANGLE || answer == DIAMOND)
        }
    // Repeat nearby shapes too. Repetition alone must not identify the right cookies.
    val missCount = size - wins - 2
    val wrong = (shapes - answer).take((missCount + 1) / 2)
    val turn = when (level) {
        Difficulty.BABY -> 7
        Difficulty.LITTLE -> 20
        Difficulty.BIG -> 55
        Difficulty.TEEN -> 179
    }
    val angles = (-turn..turn).shuffled(random).iterator()
    fun cookie(shape: ShelfShape) = ShelfItem(ShelfKind.COOKIE, shape = shape, rotation = angles.next().toFloat())
    val matches = List(wins) { cookie(answer) }
    val otherCookies = List(missCount) { cookie(wrong[it % wrong.size]) }
    val fruit = fruitNames.keys.shuffled(random).take(2).map {
        ShelfItem(ShelfKind.COLOR, paint = it, variant = random.nextInt(2))
    }
    return ShelfContents(matches, (otherCookies + fruit).shuffled(random))
}

private fun quantities(
    answer: Int, expression: ShelfExpression?, size: Int, wins: Int, level: Difficulty, random: Random,
): ShelfContents {
    val limit = when (level) {
        Difficulty.BABY -> 5
        Difficulty.LITTLE -> 9
        else -> 12
    }
    fun packs(count: Int) = containers.filterNot { count == 12 && it == ShelfKind.EGGS }.shuffled(random)
    val kinds = packs(answer)
    val matches = List(wins) { ShelfItem(kinds[it % kinds.size], answer) }
    val pool = (1..limit).filterNot { it == answer }.shuffled(random)
    val missCount = size - matches.size
    val slip = expression?.commonMistakes()?.firstOrNull { it in pool && abs(it - answer) > 1 }
    val near = listOfNotNull(answer - 1, answer + 1, slip).filter { it in pool }
    // Repeat near misses in different packaging too, so matching quantities alone is no shortcut.
    val amounts = (near + pool.sortedBy { abs(it - answer) }).distinct().take(maxOf(3, (missCount + 1) / 2))
    val others = mutableListOf<ShelfItem>()
    repeat(missCount) { i ->
        val count = amounts[i % amounts.size]
        val kind = packs(count).filterNot { kind -> others.any { it.kind == kind && it.count == count } }
            .minBy { kind -> others.count { it.kind == kind } }
        others += ShelfItem(kind, count)
    }
    return ShelfContents(matches, others.shuffled(random))
}

private fun shelfSize(level: Difficulty, phase: Int) = when (level) {
    Difficulty.BABY -> listOf(8, 8, 10)
    Difficulty.LITTLE -> listOf(8, 10, 12)
    Difficulty.BIG -> listOf(10, 10, 12)
    Difficulty.TEEN -> listOf(10, 12, 12)
}[phase]

/** A phase has four different prompts. The seed restores all positions, rotations and variants. */
internal fun shelfGames(level: Difficulty, random: Random, mode: ShelfMode): List<ShelfGame> = buildList {
    require(level in mode.levels)
    val colors = fruitNames.keys.shuffled(random)
    val shapes = when (level) {
        Difficulty.BABY -> firstShapes
        Difficulty.LITTLE -> firstShapes + listOf(OVAL, RECTANGLE)
        Difficulty.BIG -> ShelfShape.entries
        Difficulty.TEEN -> advancedShapes
    }
    val numbers = when (level) {
        Difficulty.BABY -> 1..5
        Difficulty.LITTLE -> 3..8
        Difficulty.BIG -> 4..12
        Difficulty.TEEN -> 7..12
    }
    val shapeDeck = shapes.shuffled(random)
    val numberDeck = numbers.shuffled(random)
    repeat(SHELF_PHASES) { phase ->
        val size = shelfSize(level, phase)
        val wins = phase + 2
        val expressions = if (mode.arithmetic) calculations(mode, level, random) else emptyList()
        val order = (0 until SHELF_STEPS).shuffled(random)
        val prompts = List(SHELF_STEPS) { step ->
            val index = phase * SHELF_STEPS + order[step]
            when (mode) {
                ShelfMode.COLOR -> colorOptions(colors[index % colors.size], size, random)
                ShelfMode.GEOMETRY -> shapeOptions(shapeDeck[index % shapeDeck.size], level, size, wins, random)
                else -> {
                    val expression = expressions.getOrNull(step)
                    val value = expression?.answer ?: numberDeck[index % numberDeck.size]
                    quantities(value, expression, size, wins, level, random)
                }
            }
        }
        val rounds = prompts.mapIndexed { step, contents ->
            contents.deal(mode, phase, step, random, expressions.getOrNull(step))
        }
        if (lastOrNull()?.prompt?.text == rounds.first().prompt.text) {
            addAll((rounds.drop(1) + rounds.first()).mapIndexed { step, game -> game.copy(step = step) })
        } else addAll(rounds)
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
