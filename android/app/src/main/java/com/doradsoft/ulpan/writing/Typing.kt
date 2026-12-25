package com.doradsoft.ulpan.writing

import android.content.pm.PackageManager
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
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
    val typed = unpointed(input)
    private val prefix = word.commonPrefixWith(typed)
    val locked = prefix.length
    val wrong = typed.length > locked

    fun edit(proposed: String): String {
        if (proposed.length > 48 || typed == word) return input
        val next = unpointed(proposed)
        if (wrong) return if (prefix.startsWith(next)) prefix else input
        if (!next.startsWith(prefix)) return input
        // A keyboard may append a space to a suggestion. It must not block the next letter.
        if (word.startsWith(next)) return if (next == word) proposed else proposed.trimEnd()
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
    val word = model.word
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
            Box(Modifier.size(48.dp).testTag("typing-replay"), contentAlignment = Alignment.Center) {
                if (reader.soundOn) SpeakerIcon()
            }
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
        var input by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
        var rejected by rememberSaveable { mutableStateOf(false) }
        val focus = remember { FocusRequester() }
        // Several IME edits can arrive in a single frame, before recomposition.
        val progress by remember(word) { derivedStateOf { TypingProgress(word, input.text) } }
        fun submit() {
            val typed = progress.typed
            if (solved || typed.isEmpty()) return
            rejected = typed != word
            answer(!rejected)
        }
        // A word that is typed to its end needs no button.
        LaunchedEffect(progress.typed) { if (progress.typed == word) submit() }
        LaunchedEffect(Unit) { if (!solved) focus.requestFocus() }
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val compact = maxHeight < 225.dp
            val checkWidth = if (maxWidth < 360.dp) 72.dp else 90.dp
            val shape = RoundedCornerShape(18.dp)
            val edge = when {
                rejected || progress.wrong -> Mistake
                progress.locked > 0 -> Teal
                else -> Color(0xFF75AA9C)
            }
            Column(Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 18.dp)) {
                WordCard(reader, solved, compact, progress, Modifier.fillMaxWidth().weight(1f, fill = false)
                    .height(if (compact) 78.dp else 120.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KeyboardLanguageButton(focus, solved)
                    BasicTextField(value = input, onValueChange = { proposal ->
                        val next = progress.edit(proposal.text)
                        if (next != input.text) rejected = false
                        val end = TextRange(next.length)
                        input = if (next == proposal.text) proposal.copy(selection = end)
                            else TextFieldValue(next, end)
                    }, readOnly = solved, singleLine = true,
                        modifier = Modifier.weight(1f).focusRequester(focus).testTag("typing-input")
                            .semantics {
                                contentDescription = "הקלדת המילה"
                                if (rejected || progress.wrong) error("המילה שונה מהדוגמה")
                            }
                            .onPreviewKeyEvent {
                                if (it.key != Key.Enter && it.key != Key.NumPadEnter) false
                                else {
                                    if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) submit()
                                    true
                                }
                            },
                        textStyle = TextStyle(color = Teal, fontFamily = Body, fontWeight = FontWeight.Bold,
                            fontSize = if (compact) 26.sp else 31.sp, textAlign = TextAlign.Center,
                            textDirection = TextDirection.Rtl),
                        visualTransformation = { raw ->
                            val marked = buildAnnotatedString {
                                append(raw)
                                if (progress.wrong && progress.locked < length) {
                                    addStyle(SpanStyle(color = Mistake, background = MistakeBackground,
                                        textDecoration = TextDecoration.Underline), progress.locked, length)
                                }
                            }
                            TransformedText(marked, OffsetMapping.Identity)
                        },
                        cursorBrush = SolidColor(Teal),
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done,
                            hintLocales = LocaleList("he-IL")),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        decorationBox = { field ->
                            Box(Modifier.background(if (solved) CorrectBackground else Color.White, shape)
                                .border(2.dp, edge, shape).heightIn(min = 60.dp).padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center) {
                                if (input.text.isEmpty()) Text("הקלידו כאן", fontFamily = Body, fontSize = 18.sp,
                                    color = Color(0xFF56736E))
                                field()
                            }
                        })
                    val enabled = !solved && progress.typed.isNotEmpty()
                    Pressable(Modifier.width(checkWidth), if (enabled) Teal else Color(0xFFD7EAE3),
                        if (enabled) Ink else Color(0xFF91B6AB), enabled, "typing-check", ::submit) {
                        Text(if (solved) "✓" else "בדיקה", Modifier.fillMaxWidth().padding(vertical = 13.dp),
                            color = if (enabled) Color.White else Ink, fontSize = 20.sp,
                            fontWeight = FontWeight.Bold, fontFamily = Body, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyboardLanguageButton(focus: FocusRequester, solved: Boolean) {
    val context = LocalContext.current
    val manager = remember(context) {
        if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_INPUT_METHODS))
            context.getSystemService(InputMethodManager::class.java) else null
    } ?: return
    // The Hebrew locale hint is advisory. The system picker keeps keyboard choice with the user.
    Column(Modifier.size(56.dp, 60.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFD7EAE3))
        .testTag("typing-language").semantics { contentDescription = "החלפת שפת המקלדת" }
        .clickable(enabled = !solved, role = Role.Button) {
            focus.requestFocus()
            manager.showInputMethodPicker()
        }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        val color = if (solved) Color.Gray else Teal
        Text("א/A", fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = color)
        Text("שפה", fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = color)
    }
}
