package com.doradsoft.ulpan.writing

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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.*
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
    // One playback span per letter, including the full name of a final letter.
    val spelling = Reading(word.toList().joinToString("|"),
        word.map { letterName(it).ipa.replace(" ", ",") }.joinToString(",|"))
    override val readings = listOf(spelling)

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
            val shape = RoundedCornerShape(18.dp)
            val edge = when {
                rejected -> Color(0xFFB94725)
                solved -> Teal
                else -> Color(0xFF75AA9C)
            }
            Column(Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 18.dp)) {
                Row(Modifier.fillMaxWidth().weight(1f, fill = false)
                    .height(if (compact) 78.dp else 130.dp)
                    .background(Color(0xFFFFEDC1), shape).testTag("typing-word")
                    .clickable(enabled = reader.soundOn && !solved, role = Role.Button,
                        onClickLabel = "איות המילה") { reader.read(spelling) }
                    .padding(horizontal = 12.dp), horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically) {
                    BasicText(readAlong(word, reader.highlightFor(spelling)), maxLines = 1,
                        autoSize = TextAutoSize.StepBased(16.sp, if (compact) 40.sp else 60.sp, 1.sp),
                        style = TextStyle(fontFamily = Body, fontWeight = FontWeight.ExtraBold, color = Ink))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Pressable(Modifier.width(90.dp), if (enabled) Teal else Color(0xFFD7EAE3),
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
