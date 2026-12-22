package com.doradsoft.ulpan.numberlogic

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.Game
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

internal enum class NumberFigure { STEPS, HOUSES, PAIRS, TRIANGLES, MACHINE }

internal enum class NumberPrompt(val reading: Reading) {
    MISSING(Reading("מה ה|מס|פר ה|ח|סר?", "mˈa ha|mis|pˈaʁ ha|χa|sˈeʁ")),
    DIGIT(Reading("אי|זו ספ|רה מס|ת|ת|רת?", "ʔˈej|zo sif|ʁˈa mis|ta|tˈe|ʁet")),
    SIGN(Reading("אי|זה סי|מן מת|אים?", "ʔˈej|ze si|mˈan mat|ʔˈim")),
    INTEGER(Reading("אי|זה מס|פר ש|לם מת|אים?", "ʔˈej|ze mis|pˈaʁ ʃa|lˈem mat|ʔˈim")),
}

internal data class NumberDiagram(
    val figure: NumberFigure,
    val rows: List<List<Int>>,
    val missingRow: Int,
    val missing: Int,
) {
    val answer get() = rows[missingRow][missing]
}

internal data class NumberLogicPuzzle(
    val prompt: NumberPrompt,
    val tip: String,
    val clue: String,
    val choices: List<String>,
    val answer: String,
    val lines: List<String> = emptyList(),
    val blank: String = "?",
    val diagram: NumberDiagram? = null,
    val quantities: Pair<Int, Int>? = null,
) {
    fun matches(index: Int) = choices.getOrNull(index)?.let { it == answer }
    fun completed(line: String) = line.replace(blank, answer)
}

internal fun numberLogicDeal(game: Game, level: Difficulty, random: Random): List<NumberLogicPuzzle> {
    require(level in game.levels)
    return NumberLogicDealer(level, random).deal(game)
}

private class NumberLogicDealer(private val level: Difficulty, private val random: Random) {
    private val little = level == Difficulty.LITTLE
    private val teen = level == Difficulty.TEEN
    private fun pick(lo: Int, hi: Int) = random.nextInt(lo, hi + 1)

    fun deal(game: Game): List<NumberLogicPuzzle> = when (game) {
        Game.NUMBER_FIGURES -> NumberFigure.entries.shuffled(random).map(::figure)
        Game.PICTURE_EQUATIONS -> {
            val templates = (0..5).shuffled(random).take(5)
            listOf(
                listOf("🍏", "🍓", "🍋"), listOf("⚽", "🏀", "🎾"), listOf("🚌", "🚗", "🚲"),
                listOf("🎻", "🎺", "🎷"), listOf("🐘", "🐢", "🐬"), listOf("🌻", "🌷", "🌹"),
                listOf("🥕", "🍅", "🌽"), listOf("🐌", "🐝", "🐞"),
            ).shuffled(random).take(5).mapIndexed { i, items -> picture(templates[i], items.shuffled(random)) }
                .shuffled(random)
        }
        Game.HIDDEN_DIGIT -> {
            val icons = listOf("♥", "♣", "★", "♦", "●", "▲").shuffled(random)
            val schemas = (0..9).shuffled(random).take(5)
            (1..9).shuffled(random).take(5).mapIndexed { i, digit ->
                hidden(schemas[i], digit, icons[i])
            }.shuffled(random)
        }
        Game.INEQUALITIES -> inequalities()
        else -> error("Unsupported number logic game")
    }

    private fun numbers(
        answer: Int, tip: String, clue: String, lines: List<String> = emptyList(),
        prompt: NumberPrompt = NumberPrompt.MISSING, blank: String = "?", diagram: NumberDiagram? = null,
        plausible: List<Int> = emptyList(),
    ): NumberLogicPuzzle {
        val range = when (prompt) {
            NumberPrompt.DIGIT -> 1..9
            NumberPrompt.INTEGER -> (answer - 5)..(answer + 5)
            else -> maxOf(0, answer - 6)..answer + 6
        }
        val traps = plausible.filter { it != answer && (prompt != NumberPrompt.DIGIT || it in 1..9) &&
            (prompt == NumberPrompt.INTEGER || it >= 0) }.distinct().shuffled(random)
        val nearby = (range.toList() - answer - traps.toSet()).shuffled(random)
        val alternatives = (traps.take(2) + nearby).distinct().take(3)
        val choices = (alternatives + answer).shuffled(random).map(Int::toString)
        return NumberLogicPuzzle(prompt, tip, clue, choices, answer.toString(), lines, blank, diagram)
    }

    private fun figure(shape: NumberFigure): NumberLogicPuzzle {
        fun board(
            rows: List<List<Int>>,
            missing: Int,
            tip: String,
            clue: String,
            plausible: List<Int> = emptyList(),
        ): NumberLogicPuzzle {
            val missingRow = random.nextInt(rows.size)
            val d = NumberDiagram(shape, rows, missingRow, missing)
            return numbers(d.answer, tip, clue, diagram = d, plausible = plausible)
        }
        return when (shape) {
            NumberFigure.STEPS, NumberFigure.MACHINE -> {
                val machine = shape == NumberFigure.MACHINE
                val k = pick(2, if (teen) 8 else 5)
                val sign = if (teen && random.nextBoolean()) -1 else 1
                val offset = if (teen) sign * pick(1, minOf(5, k - 1)) else if (random.nextInt(3) == 0) pick(1, 4) else 0
                val rows = (1..11).shuffled(random).take(if (machine) 5 else 6)
                    .let { if (machine) it else it.sorted() }
                    .map { listOf(it, k * it + offset) }
                val tip = if (machine) "אותו כלל בכל החצים" else "בכל מדרגה עוברים מלמטה למעלה באותו כלל"
                val rule = when {
                    offset > 0 -> "כופלים ב־$k ומוסיפים $offset"
                    offset < 0 -> "כופלים ב־$k ומחסרים ${-offset}"
                    else -> "כופלים ב־$k"
                }
                val missing = if (teen) (if (random.nextInt(4) == 0) 1 else 0)
                    else if (random.nextBoolean()) 0 else 1
                board(rows, missing, tip, rule)
            }
            NumberFigure.HOUSES -> {
                val rows = List(3) {
                    val floors = List(4) { pick(1, if (teen) 20 else 10) }
                    floors + floors.sum()
                }
                val missing = if (teen) (if (random.nextInt(4) == 0) 4 else pick(0, 3))
                    else if (random.nextInt(3) == 0) pick(0, 3) else 4
                board(rows, missing, "בכל בית מחברים את כל המספרים שבקומות",
                    if (missing < 4) "חסרו מהגג את סכום הקומות הגלויות" else "כתבו בגג את סכום הקומות")
            }
            NumberFigure.PAIRS, NumberFigure.TRIANGLES -> {
                val pairs = shape == NumberFigure.PAIRS
                val offset = if (teen && random.nextBoolean()) pick(1, 4) * (if (random.nextBoolean()) 1 else -1) else 0
                val operands = (2..9).shuffled(random)
                val rows = operands.take(if (pairs) 4 else 3).mapIndexed { i, a ->
                    val b = operands[i + 4]
                    listOf(a, b, a * b - offset)
                }
                val tip = if (pairs) "בעיגול הקטן מופיעה תוצאת הפעולה" else "מהבסיס לקודקוד פועלים באותו כלל"
                val rule = when {
                    offset > 0 -> "כופלים את שני המספרים ומחסרים $offset"
                    offset < 0 -> "כופלים את שני המספרים ומוסיפים ${-offset}"
                    else -> "כופלים את שני המספרים"
                }
                val missing = if (random.nextInt(3) == 0) 2 else pick(0, 1)
                val d = NumberDiagram(shape, rows, random.nextInt(rows.size), missing)
                val row = rows[d.missingRow]
                val trap = if (missing == 2) listOf(row[0] + row[1], row[0] * row[1]) else emptyList()
                numbers(d.answer, tip, rule, diagram = d, plausible = trap)
            }
        }
    }

    private fun picture(template: Int, icons: List<String>): NumberLogicPuzzle {
        val (x, y, z) = icons
        val (b, c, extra) = (2..8).shuffled(random)
        val a = b * c
        val rows = mutableListOf<String>()
        val target: String
        val answer: Int
        val traps = mutableListOf<Int>()
        when (template) {
            0 -> {
                rows += "$x + $x = ${2 * a}"
                rows += "$y + $x = ${a + b}"
                rows += "$x ÷ $y = $z"
                if (teen) {
                    target = "$z + $x × $y = ?"
                    answer = c + a * b
                    traps += (c + a) * b
                } else {
                    target = "$x + $y + $z = ?"
                    answer = a + b + c
                }
            }
            1 -> {
                rows += "$x × $extra = ${a * extra}"
                rows += "$x − $y = ${a - b}"
                rows += "$y × $z = $x"
                target = "$y + $z + ? = $x"
                answer = a - b - c
                traps += b + c
            }
            2 -> {
                rows += "$x + $x + $x = ${3 * a}"
                rows += "$x − $y = ${a - b}"
                rows += "$y + $z = ${b + c}"
                if (teen) {
                    target = "$x + $y × $z = ?"
                    answer = a + b * c
                    traps += (a + b) * c
                } else {
                    target = "$x + $z − $y = ?"
                    answer = a + c - b
                    traps += a + b - c
                }
            }
            3 -> {
                rows += "$y + $y = ${2 * b}"
                rows += "$y × $z = $a"
                rows += "$x − $z = ${a - c}"
                if (teen) {
                    target = "$x + $z × $y = ?"
                    answer = a + c * b
                    traps += (a + c) * b
                } else {
                    target = "$x − $y + $z = ?"
                    answer = a - b + c
                }
            }
            4 -> {
                rows += "$z × $extra = ${c * extra}"
                rows += "$y + $z = ${b + c}"
                rows += "$y × $z = $x"
                target = "$y + $z + ? = $x"
                answer = a - b - c
                traps += a - b + c
            }
            else -> {
                rows += "$x + $y = ${a + b}"
                rows += "$x − $y = ${a - b}"
                rows += "$y × $z = ${b * c}"
                if (teen) {
                    target = "$z + $y × $x = ?"
                    answer = c + b * a
                    traps += (c + b) * a
                } else {
                    target = "$y + $z + $x = ?"
                    answer = b + c + a
                }
            }
        }
        rows += target
        return numbers(answer, "לכל ציור ערך קבוע בכל השורות", "$x = $a     $y = $b     $z = $c", rows,
            plausible = traps)
    }

    private fun hidden(schema: Int, digit: Int, icon: String): NumberLogicPuzzle {
        val n = pick(digit, 9)
        val k = pick(2, 9)
        val m = pick(1, 8)
        val (equation, clue) = when (schema) {
            0 -> "$icon$n − $icon = $icon${n - digit}" to "הציבו את אותה ספרה בכל הסמלים ובדקו את האחדות"
            1 -> "$icon$icon × $icon = ${11 * digit * digit}" to "שתי ספרות זהות יוצרות כפולה של 11"
            2 -> "$icon$k + $k$icon = ${11 * (digit + k)}" to "חברו את העשרות והאחדות: הסכום הוא כפולה של 11"
            3 -> if (teen) "$icon$k$icon − $icon = ${100 * digit + 10 * k}" to "חיסור ספרת האחדות מאפס את האחדות"
                else "$icon$icon − $icon = ${10 * digit}" to "שתי ספרות זהות יוצרות כפולה של 11"
            4 -> if (teen) "$k$icon$icon + $icon = ${100 * k + 12 * digit}" to "הציבו ספרה ובדקו את האחדות והעשרות"
                else "$k$icon × $icon = ${(10 * k + digit) * digit}" to "בדקו את ספרת האחדות של המכפלה"
            5 -> "$icon$icon + $icon = ${12 * digit}" to "שתי ספרות זהות הן כפולה של 11, ועוד אחת הן כפולה של 12"
            6 -> "$icon$m + $icon = ${11 * digit + m}" to "בדקו כיצד הספרה מופיעה גם בעשרות וגם באחדות"
            7 -> "$icon × $icon + $icon = ${digit * digit + digit}" to "בדקו איזו ספרה כפול העוקבת שלה נותנת את התוצאה"
            8 -> "$k$icon + $icon = ${10 * k + 2 * digit}" to "חסרו את העשרות וחלקו את השארית ב־2"
            else -> "$icon$icon × $k = ${11 * digit * k}" to "חלקו ב־$k ואז ב־11"
        }
        return numbers(digit, "בכל מקום הסמל מחליף את אותה ספרה", clue,
            listOf(equation), NumberPrompt.DIGIT, icon)
    }

    private fun comparisons(signs: List<String>): List<NumberLogicPuzzle> {
        // Different smaller operands keep the four unequal pairs distinct, even reversed.
        val pairs = (1..8).shuffled(random).take(4).mapIndexed { i, smaller ->
            val larger = pick(smaller + 1, 9)
            if (i < 2) smaller to larger else larger to smaller
        }
        val same = pick(1, 9)
        return (pairs + (same to same)).shuffled(random).map { (left, right) ->
            val sign = when {
                left < right -> "<"
                left > right -> ">"
                else -> "="
            }
            NumberLogicPuzzle(NumberPrompt.SIGN, "ספרו את הנקודות בכל צד",
                "הפתח פונה לצד שיש בו יותר נקודות. לשוויון בחרו בסימן =",
                signs.shuffled(random), sign, listOf("$left ? $right"), quantities = left to right)
        }
    }

    private fun inequalities(): List<NumberLogicPuzzle> {
        val signs = listOf("<", "=", ">").shuffled(random)
        if (little) return comparisons(signs)
        val bases = (if (teen) (-3..13) else (4..13)).shuffled(random)
        val signRounds = if (teen) pick(1, 2) else pick(2, 3)
        return bases.take(5).mapIndexed { i, x ->
            val a = pick(2, 5)
            val b = pick(2, 6)
            if (i < signRounds) {
                val sign = signs[i % signs.size]
                val delta = when (sign) { "<" -> 1; ">" -> -1; else -> 0 }
                val posX = if (x <= 0) pick(4, 12) else x
                val line = when {
                    teen && random.nextBoolean() -> "$a − $b × $posX ? ${a + delta} − ${b * posX}"
                    teen -> "${a * posX + b} − $b ? ${a * posX + delta}"
                    random.nextBoolean() -> "$posX × $a ? ${posX * a + delta - b} + $b"
                    else -> "${posX * a + b} − $b ? ${posX * a + delta}"
                }
                val tip = "השוו את שני הצדדים"
                val clue = "הפתח פונה לצד הגדול. לשוויון בחרו בסימן ="
                NumberLogicPuzzle(NumberPrompt.SIGN, tip, clue,
                    signs.shuffled(random), sign, listOf(line))
            } else {
                val posX = if (x <= 0 && !teen) pick(4, 13) else x
                val kind = if (!teen) (if (random.nextBoolean()) 0 else 1) else pick(0, 2)
                val (line, clue) = when {
                    !teen && kind == 0 -> "${a * (posX - 1)} < $a × x < ${a * (posX + 1)}" to
                        "חלקו את שני הגבולות ב־$a"
                    !teen -> "${a * (posX + 1)} > $a × x > ${a * (posX - 1)}" to
                        "חלקו את שני הגבולות ב־$a"
                    kind == 0 && posX >= 2 -> "$a×x + ${b * (posX - 1)} < ${a + b}×x < $a×x + ${b * (posX + 1)}" to
                        "חסרו מכל שלושת האגפים את הביטוי ${a}x"
                    kind == 1 && posX >= 2 -> {
                        val top = a * (posX + b)
                        "${a * (b - 1)} < $top − $a × x < ${a * (b + 1)}" to
                            "כשמחלקים במספר שלילי הופכים את סימני האי־שוויון"
                    }
                    else -> {
                        val lo = a * (x - 1) + b
                        val hi = a * (x + 1) + b
                        "$lo < $a × x + $b < $hi" to "חסרו $b משלושת האגפים ואז חלקו ב־$a"
                    }
                }
                val answer = if (!teen || kind < 2 && posX >= 2) posX else x
                numbers(answer, "מצאו ערך שלם של x שמקיים את שני התנאים", clue,
                    listOf(line), NumberPrompt.INTEGER, "x")
            }
        }.shuffled(random)
    }
}
