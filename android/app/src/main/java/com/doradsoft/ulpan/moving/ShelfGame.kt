package com.doradsoft.ulpan.moving

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.addition.numberReading
import com.doradsoft.ulpan.colors.Paint
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

internal enum class ShelfMode(val title: String, val arithmetic: Boolean = false) {
    NUMBER("מספרים"), COLOR("צבעים"), GEOMETRY("צורות"),
    ADD("חיבור", true), SUBTRACT("חיסור", true), MULTIPLY("כפל", true), POWER("חזקות", true),
}

internal fun shelfModes(level: Difficulty) = ShelfMode.entries.filter {
    when (it) {
        ShelfMode.NUMBER, ShelfMode.GEOMETRY -> true
        ShelfMode.COLOR -> level != Difficulty.TEEN
        ShelfMode.ADD -> level >= Difficulty.LITTLE
        ShelfMode.SUBTRACT, ShelfMode.MULTIPLY -> level >= Difficulty.BIG
        ShelfMode.POWER -> level == Difficulty.TEEN
    }
}

internal enum class ShelfKind { BANANAS, YOGURTS, EGGS, COLOR, COOKIE }

internal enum class ShelfShape(val label: Reading) {
    CIRCLE(Reading("עי|גול", "ʔi|ɡˈul")),
    TRIANGLE(Reading("מ|שו|לש", "me|ʃu|lˈaʃ")),
    SQUARE(Reading("רי|בו|ע", "ʁi|bˈu|a")),
    RECTANGLE(Reading("מל|בן", "mal|bˈen")),
    STAR(Reading("כו|כב", "ko|χˈav")),
    HEART(Reading("לב", "lˈev")),
}

private val containers = listOf(ShelfKind.BANANAS, ShelfKind.YOGURTS, ShelfKind.EGGS)
private val fruits = listOf(Paint.RED, Paint.YELLOW, Paint.GREEN, Paint.PURPLE, Paint.ORANGE)

internal data class ShelfItem(
    val kind: ShelfKind, val count: Int = 1, val paint: Paint? = null, val shape: ShelfShape? = null,
) {
    init {
        require(count in 1..12 && (kind in containers || count == 1))
        require((kind == ShelfKind.COLOR) == (paint != null))
        require((kind == ShelfKind.COOKIE) == (shape != null))
    }

    val reading = when (kind) {
        ShelfKind.COLOR -> checkNotNull(paint).subject
        ShelfKind.COOKIE -> checkNotNull(shape).label
        else -> quantityReading(kind, count)
    }
}

// One speech span per printed numeral, including multiword Hebrew numbers.
private fun digitSound(n: Int) = if (n == 0) "ʔˈefes" else numberReading(n).ipa.replace(' ', ',')

internal data class ShelfExpression(val mode: ShelfMode, val left: Int, val right: Int) {
    val result = when (mode) {
        ShelfMode.ADD -> left + right
        ShelfMode.SUBTRACT -> left - right
        ShelfMode.MULTIPLY -> left * right
        ShelfMode.POWER -> (1..right).fold(1) { n, _ -> n * left }
        else -> error("Expected a calculation")
    }

    val reading: Reading = when (mode) {
        ShelfMode.ADD -> Reading("$left + $right", "${digitSound(left)} plˈus ${digitSound(right)}")
        ShelfMode.SUBTRACT -> Reading("$left − $right", "${digitSound(left)} mˈinus ${digitSound(right)}")
        ShelfMode.MULTIPLY -> Reading("$left × $right", "${digitSound(left)} kaˈful ${digitSound(right)}")
        ShelfMode.POWER -> Reading("$left|${"⁰¹²³"[right]}", "${digitSound(left)}|beχezkˈat,${digitSound(right)}")
        else -> error("Expected a calculation")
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
        require(target in choices.indices && choices.size in 2..4)
        require(if (mode.arithmetic) expression?.mode == mode && expression.result == answer.count
            else expression == null)
    }

    override val question = when (mode) {
        ShelfMode.NUMBER -> Reading("מצ|או את ה|כ|מות ה|מת|אי|מה", "mits|ʔˈu ʔet ha|ka|mˈut ha|mat|ʔi|mˈa")
        ShelfMode.COLOR -> Reading("מצ|או פ|רי ב|צ|בע ה|זה", "mits|ʔˈu pe|ʁˈi ba|tsˈe|va ha|zˈe")
        ShelfMode.GEOMETRY -> Reading("מצ|או עו|גי|יה ב|צו|רה ה|זאת", "mits|ʔˈu ʔu|ɡi|jˈa ba|tsu|ʁˈa ha|zˈot")
        else -> Reading("פת|רו ו|ב|ח|רו את ה|כ|מות ה|מת|אי|מה",
            "pit|ʁˈu ve|va|χa|ʁˈu ʔet ha|ka|mˈut ha|mat|ʔi|mˈa")
    }
    override val prompt = when (mode) {
        ShelfMode.NUMBER -> Reading(answer.count.toString(), digitSound(answer.count))
        ShelfMode.COLOR -> checkNotNull(answer.paint).label
        ShelfMode.GEOMETRY -> checkNotNull(answer.shape).label
        else -> checkNotNull(expression).reading
    }
}

private fun mixedModes(level: Difficulty, random: Random): List<ShelfMode> {
    val modes = shelfModes(level)
    val mix = when (level) {
        Difficulty.BABY -> modes + ShelfMode.NUMBER + listOf(ShelfMode.COLOR, ShelfMode.GEOMETRY).random(random)
        Difficulty.LITTLE -> modes + modes.random(random)
        Difficulty.BIG -> modes - modes.filter { it.arithmetic }.random(random)
        Difficulty.TEEN -> modes - listOf(ShelfMode.NUMBER, ShelfMode.GEOMETRY).random(random)
    }
    return mix.shuffled(random)
}

private fun calculations(mode: ShelfMode, level: Difficulty, random: Random): List<ShelfExpression> {
    val pairs = when (mode) {
        ShelfMode.ADD -> {
            val sums = when (level) {
                Difficulty.LITTLE -> 2..7
                Difficulty.BIG -> 4..10
                else -> 7..12
            }
            val minimum = if (level == Difficulty.LITTLE) 1 else 2
            sums.shuffled(random).take(5).map { sum ->
                val left = (minimum..sum - minimum).random(random)
                left to sum - left
            }
        }
        ShelfMode.SUBTRACT -> {
            val differences = if (level == Difficulty.TEEN) 1..12 else 1..10
            differences.shuffled(random).take(5).map { difference ->
                val right = if (level == Difficulty.TEEN) (11..25).random(random)
                    else (1..12 - difference).random(random)
                difference + right to right
            }
        }
        ShelfMode.MULTIPLY -> {
            val dozen = if (random.nextBoolean()) 3 to 4 else 2 to 6
            listOf(2 to 2, 2 to 3, 2 to 4, 3 to 3, 2 to 5, dozen).shuffled(random).take(5)
                .map { (a, b) -> if (random.nextBoolean()) a to b else b to a }
        }
        // These are all nontrivial positive integer powers up to 12, plus the two identities.
        ShelfMode.POWER -> listOf(2 to 2, 2 to 3, 3 to 2, (2..12).random(random) to 0,
            listOf(5, 6, 7, 10, 11, 12).random(random) to 1).shuffled(random)
        else -> error("Expected a calculation")
    }
    return pairs.map { (left, right) -> ShelfExpression(mode, left, right) }
}

/** Deal the same five rounds after recreation, without relying on drawn positions or object identity. */
internal fun shelfGames(level: Difficulty, random: Random, mode: ShelfMode? = null): List<ShelfGame> {
    require(mode == null || mode in shelfModes(level))
    val modes = if (mode == null) mixedModes(level, random) else List(5) { mode }
    val (size, limit) = when (level) {
        Difficulty.BABY -> 2 to 5
        Difficulty.LITTLE -> 3 to 7
        Difficulty.BIG, Difficulty.TEEN -> 4 to 12
    }
    val numbers = (1..limit).shuffled(random).iterator()
    val colors = fruits.shuffled(random).iterator()
    val shapes = ShelfShape.entries.filter { level >= Difficulty.BIG || it != ShelfShape.RECTANGLE }
    val cookies = shapes.shuffled(random).iterator()
    val problems = modes.distinct().filter { it.arithmetic }.associateWith { calculations(it, level, random).iterator() }
    val kinds = containers.shuffled(random)
    var nextKind = 0

    return modes.map { current ->
        val target = random.nextInt(size)
        val problem = problems[current]?.next()
        fun <T> choices(options: List<T>, answer: T): List<T> =
            (options - answer).shuffled(random).take(size - 1).toMutableList().apply { add(target, answer) }

        val items = when (current) {
            ShelfMode.COLOR -> choices(fruits, colors.next()).map { ShelfItem(ShelfKind.COLOR, paint = it) }
            ShelfMode.GEOMETRY -> {
                val shape = cookies.next()
                // A square is also a rectangle. Avoid asking a child to reject it.
                val options = if (shape == ShelfShape.RECTANGLE) shapes - ShelfShape.SQUARE else shapes
                choices(options, shape).map { ShelfItem(ShelfKind.COOKIE, shape = it) }
            }
            else -> {
                val value = problem?.result ?: numbers.next()
                val counts = choices((1..limit).toList(), value)
                val boxes = MutableList(size) { kinds[nextKind++ % kinds.size] }.apply { shuffle(random) }
                // Keep a twelve-place egg tray visibly incomplete.
                val dozen = counts.indexOf(12)
                if (dozen != -1 && boxes[dozen] == ShelfKind.EGGS) {
                    val other = boxes.indexOfFirst { it != ShelfKind.EGGS }
                    boxes[dozen] = boxes[other]
                    boxes[other] = ShelfKind.EGGS
                }
                counts.mapIndexed { i, n -> ShelfItem(boxes[i], n) }
            }
        }
        ShelfGame(current, items, target, problem)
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
