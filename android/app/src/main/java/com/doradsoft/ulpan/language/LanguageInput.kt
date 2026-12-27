package com.doradsoft.ulpan.language

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.Body
import com.doradsoft.ulpan.Ink
import com.doradsoft.ulpan.LocalGameOptions
import com.doradsoft.ulpan.Pressable
import com.doradsoft.ulpan.Teal
import com.doradsoft.ulpan.writing.KeyboardLanguageButton

private val accepted = Color(0xFFD7F0E7)
private val rejected = Color(0xFFAB351D)
private val shape = RoundedCornerShape(16.dp)

@Composable
internal fun Spelling(pack: LanguagePack, input: String, solved: Boolean, incorrect: Boolean,
                      onInput: (String) -> Unit, onCheck: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (!solved) focus.requestFocus() }
    Row(Modifier.widthIn(max = 500.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        KeyboardLanguageButton(focus, solved)
        BasicTextField(input, onInput, readOnly = solved, singleLine = true,
            modifier = Modifier.weight(1f).testTag("language-input").focusRequester(focus)
                .semantics {
                    contentDescription = "הקלדה ב${pack.label}"
                    if (incorrect) error("בדקו את האיות")
                }
                .onPreviewKeyEvent {
                    if (it.key != Key.Enter && it.key != Key.NumPadEnter) false
                    else {
                        if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) onCheck()
                        true
                    }
                },
            textStyle = TextStyle(color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold,
                fontSize = 28.sp, textAlign = TextAlign.Center,
                textDirection = if (pack.rtl) TextDirection.Rtl else TextDirection.Ltr),
            cursorBrush = SolidColor(Teal),
            keyboardOptions = KeyboardOptions(keyboardType = if (pack.entries.all { word -> word.text.all { it.code < 128 } })
                    KeyboardType.Ascii else KeyboardType.Text,
                hintLocales = LocaleList(pack.locale), autoCorrectEnabled = false, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onCheck() }),
            decorationBox = { field ->
                Box(Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    .background(if (solved) accepted else Color.White, shape)
                    .border(2.dp, if (incorrect) rejected else Teal, shape).padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center) { field() }
            })
        if (!solved) CheckButton(input.isNotBlank(), onCheck)
    }
}

@Composable
internal fun Sentence(pack: LanguagePack, exercise: Exercise, order: List<Int>, solved: Boolean,
                      incorrect: Boolean, hint: Boolean, onPick: (Int) -> Unit, onUndo: () -> Unit,
                      onSpeak: (String) -> Unit, onCheck: () -> Unit) {
    val words = exercise.tiles
    val sound = LocalGameOptions.current.soundOn
    val answer = exercise.target.text.split(' ')
    val firstError = order.indices.firstOrNull { words[order[it]] != answer[it] }
    val next = if (hint && firstError == null) answer.getOrNull(order.size) else null
    val direction = if (pack.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        FlowRow(Modifier.widthIn(max = 740.dp).fillMaxWidth().heightIn(min = 70.dp)
            .background(if (solved) accepted else Color.White, shape)
            .border(2.dp, if (incorrect) rejected else Teal, shape)
            .testTag("language-sentence").padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((position, id) in order.withIndex()) {
                val mark = hint && firstError == position
                Text(words[id], Modifier.testTag("language-placed-$position").clip(shape)
                    .background(if (mark) Color(0xFFFFE1D9) else accepted)
                    .clickable(enabled = sound, role = Role.Button) { onSpeak(words[id]) }
                    .padding(horizontal = 12.dp, vertical = 10.dp), color = if (mark) rejected else Ink,
                    fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 21.sp)
            }
            if (order.size < words.size) Box(Modifier.size(54.dp, 48.dp).padding(top = 45.dp).background(Teal, shape))
        }
        if (!solved) FlowRow(Modifier.widthIn(max = 740.dp).fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            words.forEachIndexed { index, word ->
                val used = index in order
                val highlight = !used && word == next
                val fill = when {
                    used -> Color(0xFFF0EADB)
                    highlight -> Color(0xFFFFDF88)
                    else -> Color.White
                }
                Pressable(Modifier, fill, if (used) Color(0xFFDED5C1) else Teal, !used, "language-tile-$index",
                    onClick = { onPick(index) }, onPreview = { onSpeak(word) }) {
                    Text(word, Modifier.padding(horizontal = 14.dp, vertical = 11.dp), fontSize = 21.sp,
                        color = if (used) Color(0xFF857D6A) else Ink, fontFamily = Body, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    if (!solved) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CheckButton(order.size == words.size, onCheck)
        Pressable(Modifier, Color.White, Teal, order.isNotEmpty(), "language-undo", onClick = onUndo) {
            Text("ביטול מילה", Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                color = Teal, fontSize = 19.sp, fontFamily = Body, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CheckButton(enabled: Boolean, onCheck: () -> Unit) {
    Pressable(Modifier, if (enabled) Teal else Color(0xFF7E9993), Ink, enabled, "language-check", onClick = onCheck) {
        Text("בדיקה", Modifier.padding(horizontal = 20.dp, vertical = 12.dp), color = Color.White,
            fontSize = 19.sp, fontFamily = Body, fontWeight = FontWeight.Bold)
    }
}
