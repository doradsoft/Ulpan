package com.doradsoft.ulpan.writing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*

internal class TracePractice(val words: MutableState<Boolean>, val neighbors: MutableState<Boolean>)

@Composable
internal fun TraceScreen(onHome: () -> Unit, difficulty: Difficulty, today: HebrewDay) {
    val words = rememberSaveable { mutableStateOf(true) }
    val neighbors = rememberSaveable { mutableStateOf(true) }
    val practice = remember { TracePractice(words, neighbors) }
    key(difficulty) {
        // Keep both notebooks. Switching the zoom changes only how the active word is drawn.
        val notebooks = rememberSaveableStateHolder()
        val wordMode = words.value
        notebooks.SaveableStateProvider(wordMode) {
            ChallengeRounds(Game.TRACE, onHome, difficulty) { level, random ->
                if (wordMode) writingWords(level, random, today).map { TraceRound(it, level, practice) }
                else traceRounds(level, random, practice)
            }
        }
    }
}

@Composable
internal fun TraceSettings(practice: TracePractice?, wordMode: Boolean, neighbors: MutableState<Boolean>) {
    Row(Modifier.widthIn(max = 500.dp).fillMaxWidth().height(52.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (practice != null) {
            Row(Modifier.weight(1.2f, fill = false).widthIn(max = 240.dp).fillMaxWidth()
                .background(Color(0xFFE3F0EB), CircleShape).selectableGroup().padding(2.dp)) {
                for (words in listOf(false, true)) {
                    val selected = words == wordMode
                    Box(Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                        .background(if (selected) Teal else Color.Transparent)
                        .testTag(if (words) "trace-words" else "trace-letters")
                        .selectable(selected, role = Role.RadioButton) { practice.words.value = words },
                        contentAlignment = Alignment.Center) {
                        TraceText(if (words) "מילים" else "אותיות", Modifier.fillMaxWidth(),
                            if (selected) Color.White else Ink)
                    }
                }
            }
        }
        if (wordMode) {
            Spacer(Modifier.width(6.dp))
            Row(Modifier.weight(1f, fill = false).height(48.dp).clip(CircleShape)
                .testTag("trace-neighbors").toggleable(neighbors.value, role = Role.Checkbox) {
                    neighbors.value = it
                }, verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = neighbors.value, onCheckedChange = null, colors = CheckboxDefaults.colors(
                    checkedColor = Teal, uncheckedColor = Teal))
                TraceText("אותיות סמוכות", Modifier.weight(1f, fill = false), Ink)
            }
        }
    }
}

@Composable
internal fun TraceText(label: String, modifier: Modifier, color: Color) {
    BasicText(label, modifier.padding(horizontal = 4.dp), maxLines = 1,
        autoSize = TextAutoSize.StepBased(10.sp, 19.sp, .5.sp),
        style = TextStyle(color = color, fontFamily = Body, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold))
}
