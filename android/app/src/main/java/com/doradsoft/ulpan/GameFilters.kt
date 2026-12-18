package com.doradsoft.ulpan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
private fun Choice(label: String, checked: Boolean, tag: String, modifier: Modifier = Modifier,
                   icon: Difficulty? = null, change: (Boolean) -> Unit) {
    Row(modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).testTag(tag)
        .toggleable(value = checked, role = Role.Checkbox, onValueChange = change)
        .padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Checkbox(checked, onCheckedChange = null, colors = CheckboxDefaults.colors(
            checkedColor = Teal, uncheckedColor = Teal, checkmarkColor = Paper))
        if (icon != null) AgeIcon(icon, true, Modifier.size(34.dp))
        Text(label, fontFamily = Body, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
    }
}

@Composable
internal fun FilterBar(filter: GameFilter, update: (GameFilter) -> Unit, choose: () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
        Choice("מעגל השנה", filter.seasonal, "filter-calendar") { update(filter.copy(seasonal = it)) }
        Choice("קטגוריות נבחרות", filter.selected, "filter-selection") { checked ->
            if (checked) choose() else update(filter.copy(selected = false))
        }
    }
    if (filter.selected) {
        val selection = filter.categories.map { it.label } + filter.ages.map { it.label }
        val description = selection.ifEmpty { listOf("כל הקטגוריות והגילים") }.joinToString(" · ")
        Text("$description    לשינוי ›", Modifier.clip(RoundedCornerShape(18.dp))
            .background(androidx.compose.ui.graphics.Color(0xFFDFF1E7))
            .testTag("edit-filters").clickable(role = Role.Button, onClick = choose)
            .padding(horizontal = 15.dp, vertical = 8.dp),
            fontFamily = Body, color = Teal, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

private fun <T> Set<T>.toggle(value: T) = if (value in this) this - value else this + value

@Composable
internal fun FilterDialog(filter: GameFilter, today: HebrewDay, close: () -> Unit, apply: (GameFilter) -> Unit) {
    var draft by rememberSaveable { mutableStateOf(filter.copy(selected = true)) }
    Dialog(close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(26.dp)
        Column(Modifier.padding(10.dp).widthIn(max = 460.dp).fillMaxWidth()
            .clip(shape).background(Paper).border(1.dp, Teal.copy(alpha = .2f), shape)
            .padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("קטגוריות נבחרות", Modifier.weight(1f).semantics { heading() },
                    fontFamily = Heading, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                TextButton(onClick = close) { Text("ביטול", fontFamily = Body, fontSize = 17.sp, color = Teal) }
            }
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                Text("בלי סימון יוצגו כל האפשרויות באותה קבוצה", color = Ink,
                    fontSize = 16.sp, fontFamily = Body)
                GroupHeading("נושאים")
                Category.entries.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { category ->
                            Choice(category.label, category in draft.categories, "category-${category.name}",
                                Modifier.weight(1f)) {
                                draft = draft.copy(categories = draft.categories.toggle(category))
                            }
                        }
                    }
                }
                GroupHeading("גיל")
                Difficulty.entries.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { age ->
                            Choice(age.label, age in draft.ages, "age-${age.name}", Modifier.weight(1f), age) {
                                draft = draft.copy(ages = draft.ages.toggle(age))
                            }
                        }
                    }
                }
                val count = draft.games(today).size
                Text(when (count) {
                    0 -> "אין משחקים מתאימים"
                    1 -> "משחק אחד מתאים"
                    else -> "$count משחקים מתאימים"
                }, Modifier.padding(vertical = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFamily = Body, color = Teal)
            }
            ActionButton("אישור") { apply(draft) }
        }
    }
}

@Composable
private fun GroupHeading(label: String) {
    Text(label, Modifier.padding(top = 12.dp).semantics { heading() },
        fontFamily = Body, fontWeight = FontWeight.ExtraBold, color = Teal, fontSize = 20.sp)
}
