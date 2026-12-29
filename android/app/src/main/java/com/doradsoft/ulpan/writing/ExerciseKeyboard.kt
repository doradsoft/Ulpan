package com.doradsoft.ulpan.writing

import android.content.pm.PackageManager
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.awaitCancellation
import org.json.JSONObject

internal val hebrewKeys = listOf("אבגדהוזחט", "יכלמנסעפצ", "קרשתךםןףץ")
internal val englishKeys = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")

@Composable
internal fun rememberLetterNames(hebrew: Boolean): Map<Char, Reading> {
    val assets = LocalContext.current.assets
    return remember(assets, hebrew) {
        assets.open("languages.json").bufferedReader().use { JSONObject(it.readText()).letterNames(hebrew) }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun ExerciseEditor(
    draft: ExerciseDraft, target: String, solved: Boolean, rejected: Boolean, compact: Boolean,
    reader: BoardReader<Reading>, onEdit: (String) -> Unit, onCheck: () -> Unit,
) {
    val hebrew = draft.copyWord != null
    val names = rememberLetterNames(hebrew)
    var native by rememberSaveable { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    // Keep a real, focused text editor for hardware keys, selection, paste and accessibility.
    val interceptor = remember(native) {
        PlatformTextInputInterceptor { request, next ->
            if (native) next.startInputMethod(request) else awaitCancellation()
        }
    }
    LaunchedEffect(native, solved) {
        if (!solved) focus.requestFocus()
        if (!solved && native) keyboard?.show() else keyboard?.hide()
    }
    fun edit(proposal: TextFieldValue) {
        if (solved) return
        val previous = draft.text
        val inserted = draft.edit(proposal)
        if (previous == draft.text) return
        val lines = inserted.mapNotNull { names[it.lowercaseChar()] }
        if (lines.isNotEmpty()) reader.commit(lines)
        onEdit(draft.text)
    }
    fun check() {
        if (solved) return
        if (draft.value.composition != null) edit(draft.value.copy(composition = null))
        onCheck()
    }
    val progress = draft.progress
    val hasError = rejected || progress?.wrong == true
    val shape = RoundedCornerShape(16.dp)
    val edge = if (hasError) Color(0xFFAB351D) else Teal
    Column(Modifier.widthIn(max = 560.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (native && !solved) KeyboardLanguageButton(focus)
            InterceptPlatformTextInput(interceptor) {
                BasicTextField(draft.value, ::edit, readOnly = solved, singleLine = true,
                    modifier = Modifier.weight(1f).focusRequester(focus)
                        .testTag(if (hebrew) "typing-input" else "language-input")
                        .semantics {
                            contentDescription = if (hebrew) "הקלדת המילה" else "הקלדה באנגלית"
                            if (hasError) error(if (hebrew) "המילה שונה מהדוגמה" else "בדקו את האיות")
                        }
                        .onPreviewKeyEvent {
                            if (it.key != Key.Enter && it.key != Key.NumPadEnter) false
                            else {
                                if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) check()
                                true
                            }
                        },
                    textStyle = TextStyle(color = if (hebrew) Teal else Ink, fontFamily = Body,
                        fontWeight = FontWeight.Bold, fontSize = if (compact) 24.sp else 29.sp,
                        textAlign = TextAlign.Center, textDirection = if (hebrew) TextDirection.Rtl else TextDirection.Ltr),
                    visualTransformation = { raw ->
                        val marked = buildAnnotatedString {
                            append(raw)
                            if (progress?.wrong == true && progress.locked < length) {
                                addStyle(SpanStyle(color = edge, background = Color(0xFFFFE1D9),
                                    textDecoration = TextDecoration.Underline), progress.locked, length)
                            }
                        }
                        TransformedText(marked, OffsetMapping.Identity)
                    },
                    cursorBrush = SolidColor(Teal),
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done,
                        keyboardType = if (hebrew) KeyboardType.Text else KeyboardType.Ascii,
                        hintLocales = LocaleList(if (hebrew) "he-IL" else "en-US")),
                    keyboardActions = KeyboardActions(onDone = { check() }),
                    decorationBox = { field ->
                        Box(Modifier.fillMaxWidth().heightIn(min = if (compact) 48.dp else 56.dp)
                            .background(if (solved) Color(0xFFD7F0E7) else Color.White, shape)
                            .border(2.dp, edge, shape).padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center) {
                            if (hebrew && draft.value.text.isEmpty()) Text("הקלידו כאן", fontFamily = Body,
                                fontSize = 18.sp, color = Color(0xFF56736E))
                            field()
                        }
                    })
            }
            if (!solved && !hebrew) {
                val enabled = draft.text.isNotBlank() && !rejected
                Pressable(Modifier, if (enabled) Teal else Color(0xFF7E9993), Ink, enabled,
                    "language-check", onClick = ::check) {
                    Text("בדיקה", Modifier.padding(horizontal = 14.dp, vertical = 12.dp), color = Color.White,
                        fontSize = 18.sp, fontFamily = Body, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (!solved) {
            if (native) KeyCap("מקלדת המשחק", "exercise-keys", Modifier.fillMaxWidth(), compact, true) {
                native = false
            } else ExerciseKeyboard(hebrew, target, compact, { native = true }) { text ->
                focus.requestFocus()
                edit(draft.key(text))
            }
        }
    }
}

@Composable
private fun ExerciseKeyboard(
    hebrew: Boolean, target: String, compact: Boolean, native: () -> Unit, enter: (String) -> Unit,
) {
    var upper by rememberSaveable { mutableStateOf(target.firstOrNull()?.isUpperCase() == true) }
    val rows = if (hebrew) hebrewKeys else englishKeys
    val direction = if (hebrew) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        Column(Modifier.fillMaxWidth().testTag("exercise-keyboard"), verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            for (row in rows) {
                Row(Modifier.fillMaxWidth(row.length.toFloat() / rows.first().length),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (letter in row) {
                        val text = if (upper) letter.uppercase() else letter.toString()
                        KeyCap(text, "exercise-key-$letter", Modifier.weight(1f), compact) { enter(text) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!hebrew) KeyCap(if (upper) "abc" else "ABC", "exercise-case", Modifier.weight(1f),
                    compact, true) { upper = !upper }
                KeyCap("מקלדת המכשיר", "exercise-native", Modifier.weight(2f), compact, true, native)
                for (separator in target.filterNot(Char::isLetter).toSet()) {
                    val label = if (separator == ' ') "רווח" else separator.toString()
                    KeyCap(label, "exercise-key-$separator", Modifier.weight(1f), compact, true) {
                        enter(separator.toString())
                    }
                }
                KeyCap("מחיקה", "exercise-backspace", Modifier.weight(1f), compact, true) { enter("") }
            }
        }
    }
}

@Composable
private fun KeyCap(
    label: String, tag: String, modifier: Modifier, compact: Boolean, action: Boolean = false, click: () -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(modifier.height(if (compact) 39.dp else 48.dp).clip(shape)
        .background(if (action) Color(0xFFD7EAE3) else Color.White).border(1.dp, Color(0xFF7CB5A9), shape)
        .testTag(tag).clickable(role = Role.Button, onClick = click),
        contentAlignment = Alignment.Center) {
        BasicText(label, maxLines = 1, autoSize = TextAutoSize.StepBased(11.sp, if (action) 17.sp else 26.sp),
            style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                color = if (action) Teal else Ink))
    }
}

@Composable
private fun KeyboardLanguageButton(focus: FocusRequester) {
    val context = LocalContext.current
    val manager = remember(context) {
        if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_INPUT_METHODS))
            context.getSystemService(InputMethodManager::class.java) else null
    } ?: return
    // The locale hint is advisory. The system picker keeps keyboard choice with the user.
    Column(Modifier.size(56.dp, 60.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFD7EAE3))
        .testTag("typing-language").semantics { contentDescription = "החלפת שפת המקלדת" }
        .clickable(role = Role.Button) {
            focus.requestFocus()
            manager.showInputMethodPicker()
        }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("א/A", fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Teal)
        Text("שפה", fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Teal)
    }
}
