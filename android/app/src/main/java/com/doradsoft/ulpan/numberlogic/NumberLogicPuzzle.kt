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
        Game.PICTURE_EQUATIONS -> listOf(
            listOf("🍏", "🍓", "🍋"), listOf("⚽", "🏀", "🎾"), listOf("🚌", "🚗", "🚲"),
            listOf("🎻", "🎺", "🎷"), listOf("🐘", "🐢", "🐬"), listOf("🌻", "🌷", "🌹"),
            listOf("🥕", "🍅", "🌽"), listOf("🐌", "🐝", "🐞"),
        ).shuffled(random).take(5).mapIndexed { i, items -> picture(i, items.shuffled(random)) }.shuffled(random)
        Game.HIDDEN_DIGIT -> {
            val icons = listOf("♥", "♣", "★", "♦", "●", "▲").shuffled(random)
            (1..(if (little) 8 else 9)).shuffled(random).take(5).mapIndexed { i, digit ->
                hidden(i, digit, icons[i])
            }.shuffled(random)
        }
        Game.INEQUALITIES -> inequalities()
        else -> error("Unsupported number logic game")
    }

    private fun numbers(
        answer: Int, tip: String, clue: String, lines: List<String> = emptyList(),
        prompt: NumberPrompt = NumberPrompt.MISSING, blank: String = "?", diagram: NumberDiagram? = null,
    ): NumberLogicPuzzle {
        val range = if (prompt == NumberPrompt.DIGIT) 1..9 else maxOf(0, answer - 5)..answer + 5
        val alternatives = (range.toList() - answer).shuffled(random).take(if (little) 2 else 3)
        val choices = (alternatives + answer).shuffled(random).map(Int::toString)
        return NumberLogicPuzzle(prompt, tip, clue, choices, answer.toString(), lines, blank, diagram)
    }

    private fun figure(shape: NumberFigure): NumberLogicPuzzle {
        fun board(rows: List<List<Int>>, missing: Int, tip: String, clue: String): NumberLogicPuzzle {
            val d = NumberDiagram(shape, rows, random.nextInt(rows.size), missing)
            return numbers(d.answer, tip, clue, diagram = d)
        }
        return when (shape) {
            NumberFigure.STEPS, NumberFigure.MACHINE -> {
                val machine = shape == NumberFigure.MACHINE
                val k = if (little) 1 else pick(2, if (teen) 8 else 5)
                val offset = if (little) pick(2, 8) else if (teen) pick(1, 5) else 0
                val rows = (1..11).shuffled(random).take(if (machine) 5 else 6)
                    .let { if (machine) it else it.sorted() }
                    .map { listOf(it, k * it + offset) }
                val tip = if (machine) "אותו כלל בכל החצים" else "בכל מדרגה עוברים מלמטה למעלה באותו כלל"
                val rule = when {
                    little -> "מוסיפים $offset לכל מספר"
                    teen -> "כופלים ב־$k ומוסיפים $offset"
                    else -> "כופלים ב־$k"
                }
                board(rows, if (teen || !machine && random.nextBoolean()) 0 else 1, tip, rule)
            }
            NumberFigure.HOUSES -> {
                val rows = List(3) {
                    val floors = List(4) { pick(1, if (little) 5 else if (teen) 20 else 10) }
                    floors + floors.sum()
                }
                board(rows, if (teen) pick(0, 3) else 4, "בכל בית מחברים את כל המספרים שבקומות",
                    if (teen) "חסרו מהגג את סכום הקומות הגלויות" else "כתבו בגג את סכום הקומות")
            }
            NumberFigure.PAIRS, NumberFigure.TRIANGLES -> {
                val pairs = shape == NumberFigure.PAIRS
                val offset = if (teen && !pairs && random.nextBoolean()) pick(1, 4) else 0
                val operands = (2..9).shuffled(random)
                val rows = operands.take(if (pairs) 4 else 3).mapIndexed { i, a ->
                    val b = operands[i + 4]
                    listOf(a, b, if (little) a + b else a * b - offset)
                }
                val tip = if (pairs) "בעיגול הקטן מופיעה תוצאת הפעולה" else "מהבסיס לקודקוד פועלים באותו כלל"
                val rule = when {
                    little -> "מחברים את שני המספרים"
                    offset > 0 -> "כופלים את שני המספרים ומחסרים $offset"
                    else -> "כופלים את שני המספרים"
                }
                board(rows, if (pairs || teen || !little && random.nextBoolean()) pick(0, 1) else 2, tip, rule)
            }
        }
    }

    private fun picture(i: Int, icons: List<String>): NumberLogicPuzzle {
        val (x, y, z) = icons
        val (b, c, extra) = (2..8).shuffled(random)
        val a = if (little) b + extra else b * c
        val rows = mutableListOf(when {
            little || i % 2 == 0 -> "$x + $x = " + (2 * a)
            else -> "$x × $extra = " + a * extra
        })
        rows += if (little || i % 2 == 0) "$y + $x = " + (a + b) else "$x − $y = " + (a - b)
        if (!little) rows += if (i % 2 == 0) "$x ÷ $y = $z" else "$y × $z = $x"
        val (target, answer) = when {
            little && i % 2 == 0 -> "$x + $y + $y = ?" to a + 2 * b
            little -> "$y + ? = $x" to a - b
            teen && i % 2 == 0 -> "$z + $x × $y = ?" to c + a * b
            i % 2 == 0 -> "$x + $y + $z = ?" to a + b + c
            else -> "$y + $z + ? = $x" to a - b - c
        }
        rows += target
        return numbers(answer, "לכל ציור ערך קבוע בכל השורות", "$x = $a     $y = $b" +
            if (little) "" else "     $z = $c", rows)
    }

    private fun hidden(i: Int, digit: Int, icon: String): NumberLogicPuzzle {
        val n = pick(digit, 9)
        val k = pick(2, if (little) 8 else 9)
        val equation = when {
            i == 0 -> "$icon$n − $icon = $icon" + (n - digit)
            i == 1 && little -> "$icon$icon + $k = " + (11 * digit + k)
            i == 2 && little -> "$icon$k + $icon = " + (11 * digit + k)
            i == 4 && little -> "$k$icon + $icon = " + (10 * k + 2 * digit)
            i == 1 -> "$icon$icon × $icon = " + (11 * digit * digit)
            i == 2 -> "$icon$k + $k$icon = " + (11 * (digit + k))
            i == 3 && teen -> "$icon$k$icon − $icon = " + (100 * digit + 10 * k)
            i == 3 -> "$icon$icon − $icon = " + (10 * digit)
            teen -> "$k$icon$icon + $icon = " + (100 * k + 12 * digit)
            else -> "$k$icon × $icon = " + ((10 * k + digit) * digit)
        }
        return numbers(digit, "בכל מקום הסמל מחליף את אותה ספרה",
            if (i == 1 || i == 3 && !teen) "שתי ספרות זהות יוצרות כפולה של 11"
            else "הציבו את אותה ספרה בכל הסמלים ובדקו את האחדות",
            listOf(equation), NumberPrompt.DIGIT, icon)
    }

    private fun inequalities(): List<NumberLogicPuzzle> {
        val signs = listOf("<", "=", ">").shuffled(random)
        val bases = (4..13).shuffled(random)
        return bases.take(5).mapIndexed { i, x ->
            val a = pick(2, 5)
            val b = pick(2, 6)
            if (i < (if (teen) 1 else 3)) {
                val sign = signs[i]
                val delta = when (sign) { "<" -> 1; ">" -> -1; else -> 0 }
                val line = when {
                    little -> "$x + $a ? ${a + delta} + $x"
                    teen -> "$a − $b × $x ? " + (a + delta) + " − " + (b * x)
                    else -> "$x × $a ? " + (x * a + delta - b) + " + $b"
                }
                val tip = if (little) "השוו בלי לחשב את הסכומים" else "השוו את שני הצדדים"
                val clue = if (little) "בשני הצדדים מוסיפים $x. השוו את המספרים האחרים"
                    else "הפתח פונה לצד הגדול. לשוויון בחרו בסימן ="
                NumberLogicPuzzle(NumberPrompt.SIGN, tip, clue,
                    signs.shuffled(random), sign, listOf(line))
            } else {
                val line = when {
                    little -> "${x - 1} < x < ${x + 1}"
                    !teen -> "${a * (x - 1)} < $a × x < ${a * (x + 1)}"
                    i % 2 == 0 -> "$a×x + ${b * (x - 1)} < ${a + b}×x < $a×x + ${b * (x + 1)}"
                    else -> {
                        val top = a * (x + b)
                        "${a * (b - 1)} < $top − $a × x < ${a * (b + 1)}"
                    }
                }
                val clue = when {
                    little -> "חפשו את המספר שבין שני הגבולות"
                    !teen -> "חלקו את שני הגבולות ב־$a"
                    i % 2 == 0 -> "חסרו מכל שלושת האגפים את הביטוי $a" + "x"
                    else -> "כשמחלקים במספר שלילי הופכים את סימני האי־שוויון"
                }
                numbers(x, "מצאו ערך שלם של x שמקיים את שני התנאים", clue,
                    listOf(line), NumberPrompt.INTEGER, "x")
            }
        }.shuffled(random)
    }
}
