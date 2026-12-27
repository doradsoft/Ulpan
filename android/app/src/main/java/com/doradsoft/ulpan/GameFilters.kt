package com.doradsoft.ulpan

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
private fun Choice(label: String, checked: Boolean, tag: String, modifier: Modifier = Modifier,
                   change: (Boolean) -> Unit) {
    Row(modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).testTag(tag)
        .toggleable(value = checked, role = Role.Checkbox, onValueChange = change)
        .padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Checkbox(checked, onCheckedChange = null, colors = CheckboxDefaults.colors(
            checkedColor = Teal, uncheckedColor = Teal, checkmarkColor = Paper))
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
        // Summarize a fully selected branch just once.
        val selection = Category.entries.flatMap { category ->
            if (filter.subcategories.containsAll(category.subcategories)) listOf(category.label)
            else category.subcategories.filter { it in filter.subcategories }.map { it.label }
        }
        val description = selection.ifEmpty { listOf("כל הקטגוריות") }.joinToString(" · ")
        Text("$description    לשינוי ›", Modifier.clip(RoundedCornerShape(18.dp))
            .background(Color(0xFFDFF1E7))
            .testTag("edit-filters").clickable(role = Role.Button, onClick = choose)
            .padding(horizontal = 15.dp, vertical = 8.dp),
            fontFamily = Body, color = Teal, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
    AgeChoices(filter.age) { update(filter.copy(age = it)) }
}

@Composable
private fun AgeChoices(selected: Difficulty?, change: (Difficulty?) -> Unit) {
    Row(Modifier.widthIn(max = 460.dp).fillMaxWidth().selectableGroup().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (age in listOf(null) + Difficulty.entries) {
            val checked = age == selected
            Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                .background(if (checked) Color(0xFFDFF1E7) else Color(0xFFF6F0E3))
                .testTag("age-" + (age?.name ?: "ALL"))
                .semantics { contentDescription = age?.accessibleLabel ?: "כל הגילים" }
                .selectable(selected = checked, role = Role.RadioButton) { change(age) }
                .padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.height(32.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(checked, onClick = null, colors = RadioButtonDefaults.colors(
                        selectedColor = Teal, unselectedColor = Teal))
                    if (age != null) AgeIcon(age, true, Modifier.size(27.dp))
                }
                AgeLabel(age, active = checked)
            }
        }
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
                Text("בלי סימון יוצגו כל הקטגוריות", color = Ink, fontSize = 16.sp, fontFamily = Body)
                val eligible = draft.copy(selected = false).games(today)
                CategoryTree(draft.subcategories, draft.languages, eligible,
                    select = { draft = draft.copy(subcategories = it) },
                    updateLanguages = { draft = draft.copy(languages = it) })
            }
            val count = draft.games(today).size
            Text(when (count) {
                0 -> "אין משחקים מתאימים"
                1 -> "משחק אחד מתאים"
                else -> "$count משחקים מתאימים"
            }, Modifier.padding(vertical = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFamily = Body, color = Teal)
            ActionButton("אישור") { apply(draft) }
        }
    }
}

@Composable
private fun CategoryTree(
    selected: Set<Subcategory>,
    languages: LanguageSelection,
    eligible: List<Game>,
    select: (Set<Subcategory>) -> Unit,
    updateLanguages: (LanguageSelection) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf<Category?>(null) }
    for (category in Category.entries) {
        val children = category.subcategories
        val state = when {
            selected.containsAll(children) -> ToggleableState.On
            children.none { it in selected } -> ToggleableState.Off
            else -> ToggleableState.Indeterminate
        }
        val open = expanded == category
        val available = eligible.count { category in it.categories }
        val shape = RoundedCornerShape(14.dp)
        Column(Modifier.fillMaxWidth().padding(top = 3.dp).clip(shape)
            .background(if (open) Color(0xFFE6F4ED) else Color(0xFFF6F0E3))) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).testTag("category-${category.name}")
                    .semantics { contentDescription = "כל הנושאים ב${category.label}" }
                    .triStateToggleable(state, role = Role.Checkbox) {
                        select(if (state == ToggleableState.On) selected - children else selected + children)
                    }, contentAlignment = Alignment.Center) {
                    TriStateCheckbox(state, onClick = null, colors = CheckboxDefaults.colors(
                        checkedColor = Teal, uncheckedColor = Teal, checkmarkColor = Paper))
                }
                Row(Modifier.weight(1f).heightIn(min = 48.dp).testTag("expand-${category.name}")
                    .clickable(role = Role.Button, onClickLabel = if (open) "סגירת נושאים" else "הצגת נושאים") {
                        expanded = if (open) null else category
                    }.padding(end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(category.label, Modifier.weight(1f), fontFamily = Body, fontSize = 18.sp,
                        fontWeight = FontWeight.Bold, color = Ink)
                    Text(when (available) {
                        0 -> "ללא משחקים"
                        1 -> "משחק אחד"
                        else -> "$available משחקים"
                    }, fontFamily = Body, fontSize = 15.sp, color = Teal)
                    Spacer(Modifier.width(14.dp))
                    Canvas(Modifier.size(16.dp)) {
                        val y = size.height * if (open) .67f else .33f
                        val point = Offset(center.x, size.height - y)
                        for (x in listOf(.13f, .87f)) {
                            drawLine(Teal, Offset(size.width * x, y), point, 2.dp.toPx(), StrokeCap.Round)
                        }
                    }
                }
            }
            if (open) {
                if (category == Category.LANGUAGES) {
                    LanguagePicker(languages, updateLanguages, Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
                for (child in children) {
                    Row(Modifier.padding(start = 42.dp, end = 14.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically) {
                        Choice(child.label, child in selected, "subcategory-${child.name}", Modifier.weight(1f)) {
                            select(selected.toggle(child))
                        }
                        if (eligible.none { child in it.subcategories }) {
                            Text("ללא משחקים", color = Ink, fontFamily = Body, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun LanguagePicker(
    selection: LanguageSelection,
    update: (LanguageSelection) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.fillMaxWidth().testTag("lang-picker")
            .background(Color.White, shape)
            .border(1.5.dp, Teal.copy(alpha = 0.35f), shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("שפת אם:", fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Ink)
            Text(
                selection.nativeLabel,
                Modifier.testTag("lang-native")
                    .background(Color(0xFFDFF1E7), RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Teal,
            )
        }
        Text("שפה ללימוד:", fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Ink)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (lang in StudyLanguage.entries) {
                val chosen = selection.primary == lang
                LanguageChip(lang.label, chosen, "lang-primary-${lang.name}") {
                    update(selection.withPrimary(lang))
                }
            }
        }
        Text("שפת לימוד משנית (אופציונלית):", fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Ink)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LanguageChip("ללא", selection.secondary == null, "lang-secondary-NONE") {
                update(selection.withSecondary(null))
            }
            for (lang in StudyLanguage.entries) {
                if (lang == selection.primary) continue
                val chosen = selection.secondary == lang
                LanguageChip(lang.label, chosen, "lang-secondary-${lang.name}") {
                    update(selection.withSecondary(lang))
                }
            }
        }
        Text(
            "שפות פעילות: ${selection.activeLanguages.joinToString(" · ")}",
            Modifier.testTag("lang-summary"),
            fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Teal,
        )
        if (!selection.hasAvailablePack) {
            val ready = availableStudyLanguages.joinToString(" או ") { it.label }
            Text("כרגע אפשר ללמוד $ready. שיעורים בשפות נוספות יתווספו בהמשך.",
                color = Ink, fontFamily = Body, fontSize = 16.sp)
            for (language in availableStudyLanguages) {
                TextButton(onClick = { update(selection.withSecondary(language)) },
                    modifier = Modifier.testTag("lang-choose-${language.name.lowercase()}")) {
                    Text("לבחירת ${language.label}", fontFamily = Body, fontSize = 17.sp, color = Teal)
                }
            }
        }
    }
}

@Composable
private fun LanguageChip(label: String, chosen: Boolean, tag: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        Modifier.heightIn(min = 36.dp).clip(shape).testTag(tag)
            .background(if (chosen) Teal else Color(0xFFF6F0E3))
            .border(1.dp, if (chosen) Teal else Color(0xFFCCB993), shape)
            .selectable(selected = chosen, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (chosen) Color.White else Ink,
            fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 14.sp,
        )
    }
}
