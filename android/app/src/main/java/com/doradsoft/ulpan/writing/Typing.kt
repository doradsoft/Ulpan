package com.doradsoft.ulpan.writing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.*
import kotlin.random.Random

private val copyPrompt = Reading("הק|לי|דו את ה|מי|לה", "hak|li|dˈu ʔˈet ha|mi|lˈa")
private val Mistake = Color(0xFFAB351D)
private val MistakeBackground = Color(0xFFFFE1D9)
private val CorrectBackground = Color(0xFFD7F0E7)

internal fun typingRounds(level: Difficulty, random: Random, today: HebrewDay): List<TypingRound> {
    check(level != Difficulty.BABY) { "Typing starts at LITTLE" }
    return writingWords(level, random, today).map(::TypingRound)
}

// Pointing and cantillation are optional when copying consonantal Hebrew.
internal fun unpointed(text: String) = text.filterNot {
    it in '\u0591'..'\u05bd' || it == '\u05bf' || it in '\u05c1'..'\u05c2' ||
        it in '\u05c4'..'\u05c5' || it == '\u05c7' || it == '\u200f' || it == '\u200e'
}.trim()

// Keep a locked prefix and at most one mistake. IMEs may replace a whole composing
// word, send several letters together or delete a selection in one edit.
internal class TypingProgress(private val word: String, private val input: String) {
    // A space can be the next required character when copying a short phrase.
    private fun normalized(raw: String): String {
        val plain = unpointed(raw)
        return if (raw.endsWith(' ') && word.startsWith("$plain ")) "$plain " else plain
    }
    val typed = normalized(input)
    private val prefix = word.commonPrefixWith(typed)
    val locked = prefix.length
    val wrong = typed.length > locked

    fun edit(proposed: String): String {
        if (proposed.length > 48 || typed == word) return input
        val next = normalized(proposed)
        if (wrong) return if (prefix.startsWith(next)) prefix else input
        if (!next.startsWith(prefix)) return input
        // A keyboard may append a space to a suggestion. It must not block the next letter.
        if (word.startsWith(next)) return if (next == word || next.endsWith(' ')) proposed else proposed.trimEnd()
        val position = word.commonPrefixWith(next).length
        if (position == word.length) return word
        return next.take(next.offsetByCodePoints(position, 1)).trimEnd()
    }
}

@Composable
private fun LetterMark(correct: Boolean, modifier: Modifier) {
    Canvas(modifier.size(16.dp)) {
        fun line(color: Color, x1: Float, y1: Float, x2: Float, y2: Float) {
            drawLine(color, Offset(size.width * x1, size.height * y1),
                Offset(size.width * x2, size.height * y2), 2.4.dp.toPx(), StrokeCap.Round)
        }
        if (correct) {
            line(Teal, .14f, .48f, .4f, .75f)
            line(Teal, .4f, .75f, .86f, .2f)
        } else {
            line(Mistake, .22f, .22f, .78f, .78f)
            line(Mistake, .22f, .78f, .78f, .22f)
        }
    }
}

internal class TypingRound(model: WritingWord) : Challenge {
    constructor(word: String, source: String) : this(WritingWord(word, source))

    override val question = copyPrompt
    override val acceptsText = true
    override val minimumHeight = 490.dp
    val word = model.word
    override val varietyKey get() = word
    override val source = model.source
    val wholeWord = model.wholeWord
    val letters = model.letters
    val spelling = model.spelling
    override val autoReadings = model.autoReadings
    override val readings = model.readings

    @Composable
    private fun WordCard(reader: BoardReader<Reading>, solved: Boolean, compact: Boolean,
                         progress: TypingProgress, modifier: Modifier) {
        // Identical letters share one clip, but a tap should highlight just that occurrence.
        var tapped by remember { mutableIntStateOf(-1) }
        val highlight = reader.highlightFor(wholeWord) ?: reader.letterHighlightFor(spelling)
            ?: tapped.takeIf { it in letters.indices && reader.active === letters[it] }?.let { it..it }
        val model = readAlong(word, highlight)
        val enabled = reader.soundOn && !solved
        Row(modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xFFFFEDC1))
            .testTag("typing-word").semantics { text = model }
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = "הקראת המילה ואיותה") {
                reader.read(wholeWord, spelling)
            }.padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            WordReplay(word, reader.soundOn, Modifier.testTag("typing-replay"))
            BoxWithConstraints(Modifier.weight(1f, fill = false).fillMaxHeight()) {
                val cell = (maxWidth / word.length).coerceAtMost(if (compact) 48.dp else 60.dp)
                // Fixed RTL slots keep neighboring letters still during read-along enlargement.
                Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
                    letters.forEachIndexed { index, name ->
                        val lit = highlight?.contains(index) == true
                        val correct = index < progress.locked
                        val wrong = index == progress.locked && progress.wrong
                        Box(Modifier.width(cell).heightIn(max = 88.dp).fillMaxHeight()
                            .padding(horizontal = 1.dp, vertical = 4.dp).clip(RoundedCornerShape(10.dp))
                            .background(when {
                                correct -> CorrectBackground
                                wrong -> MistakeBackground
                                lit -> Color(0xFFFFE49B)
                                else -> Color(0xFFFFF8E7)
                            })
                            .testTag("typing-letter-$index")
                            .semantics {
                                contentDescription = name.text
                                stateDescription = when {
                                    correct -> "נכון"
                                    wrong -> "שגוי"
                                    else -> "טרם הוקלד"
                                }
                            }
                            .clickable(enabled = enabled, role = Role.Button, onClickLabel = "הקראת האות") {
                                tapped = index
                                reader.read(name)
                            }, contentAlignment = Alignment.Center) {
                            BasicText(model.subSequence(index, index + 1), Modifier.padding(bottom = 16.dp), maxLines = 1,
                                autoSize = TextAutoSize.StepBased(12.sp, if (compact) 34.sp else 48.sp, 1.sp),
                                style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink))
                            if (correct || wrong) LetterMark(correct, Modifier.align(Alignment.BottomCenter))
                        }
                    }
                }
            }
        }
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val draft = rememberExerciseDraft(word)
        var rejected by rememberSaveable { mutableStateOf(false) }
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val compact = maxHeight < 390.dp
            Column(Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 18.dp)) {
                WordCard(reader, solved, compact, requireNotNull(draft.progress),
                    Modifier.fillMaxWidth().weight(1f, fill = false).height(if (compact) 78.dp else 120.dp))
                ExerciseEditor(draft, word, solved, rejected, compact, reader, onEdit = {
                    rejected = false
                    if (unpointed(it) == word) answer(true)
                }, onCheck = {
                    val typed = unpointed(draft.text)
                    if (!rejected && typed.isNotEmpty() && typed != word) {
                        rejected = true
                        answer(false)
                    }
                })
            }
        }
    }
}
