package com.doradsoft.ulpan.writing

import android.content.pm.PackageManager
import android.view.inputmethod.InputMethodManager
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.*
import kotlin.random.Random

private val copyPrompt = Reading("הק|לי|דו את ה|מי|לה", "hak|li|dˈu ʔˈet ha|mi|lˈa")

internal fun typingRounds(level: Difficulty, random: Random, today: HebrewDay): List<TypingRound> {
    // Interleave sources so both halves of a double reading and nearby holidays get a turn.
    val decks = studyTopics(today).map { topic ->
        val words = topic.words.filter {
            when (level) {
                Difficulty.LITTLE -> it.length <= 4
                Difficulty.BIG -> true
                Difficulty.TEEN -> it.length >= 5
                Difficulty.BABY -> error("Typing starts at LITTLE")
            }
        }.shuffled(random)
        words.map { it to topic.source }
    }
    val chosen = linkedMapOf<String, String>()
    repeat(5) {
        for (deck in decks) {
            val (word, source) = deck.firstOrNull { it.first !in chosen } ?: continue
            chosen[word] = source
            if (chosen.size == 5) return chosen.map { TypingRound(it.key, it.value) }
        }
    }
    error("Each reading must supply at least five distinct words for $level")
}

// Pointing and cantillation are optional when copying consonantal Hebrew.
internal fun unpointed(text: String) = text.filterNot {
    it in '\u0591'..'\u05bd' || it == '\u05bf' || it in '\u05c1'..'\u05c2' ||
        it in '\u05c4'..'\u05c5' || it == '\u05c7' || it == '\u200f' || it == '\u200e'
}.trim()

internal class TypingRound(val word: String, override val source: String) : Challenge {
    override val question = copyPrompt
    override val acceptsText = true
    val wholeWord = wordReading(word)
    val letters = word.map(::letterName)
    // One playback span per letter, including the full name of a final letter.
    val spelling = Reading(word.toList().joinToString("|"),
        letters.joinToString(",|") { it.ipa.replace(' ', ',') })
    override val autoReadings = listOf(wholeWord, spelling)
    override val readings = autoReadings + letters.distinct()

    @Composable
    private fun WordCard(reader: BoardReader<Reading>, solved: Boolean, compact: Boolean, modifier: Modifier) {
        // Identical letters share one clip, but a tap should highlight just that occurrence.
        var tapped by remember { mutableIntStateOf(-1) }
        val highlight = reader.highlightFor(wholeWord) ?: reader.highlightFor(spelling)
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
                        Box(Modifier.width(cell).heightIn(max = 88.dp).fillMaxHeight()
                            .padding(horizontal = 1.dp, vertical = 4.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (lit) Color(0xFFFFE49B) else Color(0xFFFFF8E7))
                            .testTag("typing-letter-$index")
                            .semantics { contentDescription = name.text }
                            .clickable(enabled = enabled, role = Role.Button, onClickLabel = "הקראת האות") {
                                tapped = index
                                reader.read(name)
                            }, contentAlignment = Alignment.Center) {
                            BasicText(model.subSequence(index, index + 1), maxLines = 1,
                                autoSize = TextAutoSize.StepBased(12.sp, if (compact) 34.sp else 48.sp, 1.sp),
                                style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink))
                        }
                    }
                }
            }
        }
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        var input by rememberSaveable { mutableStateOf("") }
        var rejected by rememberSaveable { mutableStateOf(false) }
        val focus = remember { FocusRequester() }
        val typed = unpointed(input)
        fun submit() {
            if (solved || typed.isEmpty()) return
            rejected = typed != word
            answer(!rejected)
        }
        LaunchedEffect(Unit) { if (!solved) focus.requestFocus() }
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val compact = maxHeight < 225.dp
            val checkWidth = if (maxWidth < 360.dp) 72.dp else 90.dp
            val shape = RoundedCornerShape(18.dp)
            val edge = when {
                rejected -> Color(0xFFB94725)
                solved -> Teal
                else -> Color(0xFF75AA9C)
            }
            Column(Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 18.dp)) {
                WordCard(reader, solved, compact, Modifier.fillMaxWidth().weight(1f, fill = false)
                    .height(if (compact) 78.dp else 120.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KeyboardLanguageButton(focus, solved)
                    BasicTextField(value = input, onValueChange = {
                        if (it.length <= 48) {
                            input = it
                            rejected = false
                        }
                    }, readOnly = solved, singleLine = true,
                        modifier = Modifier.weight(1f).focusRequester(focus).testTag("typing-input")
                            .semantics {
                                contentDescription = "הקלדת המילה"
                                if (rejected) error("המילה שונה מהדוגמה")
                            }
                            .onPreviewKeyEvent {
                                if (it.key != Key.Enter && it.key != Key.NumPadEnter) false
                                else {
                                    if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) submit()
                                    true
                                }
                            },
                        textStyle = TextStyle(color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold,
                            fontSize = if (compact) 26.sp else 31.sp, textAlign = TextAlign.Center,
                            textDirection = TextDirection.Rtl),
                        cursorBrush = SolidColor(Teal),
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done,
                            hintLocales = LocaleList("he-IL")),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        decorationBox = { field ->
                            Box(Modifier.background(if (solved) Color(0xFFD7F0E7) else Color.White, shape)
                                .border(2.dp, edge, shape).heightIn(min = 60.dp).padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center) {
                                if (input.isEmpty()) Text("הקלידו כאן", fontFamily = Body, fontSize = 18.sp,
                                    color = Color(0xFF56736E))
                                field()
                            }
                        })
                    val enabled = !solved && typed.isNotEmpty()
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
