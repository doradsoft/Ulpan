package com.doradsoft.ulpan.prayer

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.doradsoft.ulpan.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val bookTitle = "סידור לימות החול"

/** Keep the board composed underneath a separate input window. Load the text only on first open. */
@Composable
internal fun SiddurButton(level: Difficulty, modifier: Modifier, pause: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    var rites by remember { mutableStateOf<List<SiddurRite>?>(null) }
    Pressable(modifier.width(76.dp).height(44.dp), Teal, Ink, tag = "siddur-open", onClick = {
        pause()
        open = true
    }) {
        Line("סידור", 18.sp, Modifier.fillMaxSize().wrapContentHeight(), Color.White, lines = 1)
    }
    if (!open) return
    val context = LocalContext.current
    LaunchedEffect(context) {
        if (rites == null) rites = withContext(Dispatchers.IO) {
            context.assets.open("siddur.tsv").bufferedReader().useLines(::siddurRites)
        }
    }
    Dialog(onDismissRequest = { open = false },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(Modifier.fillMaxSize().background(Paper).safeDrawingPadding()
                .testTag("siddur-reader").semantics { paneTitle = bookTitle }, Alignment.TopCenter) {
                val loaded = rites
                if (loaded == null) {
                    Line("פותחים את הסידור…", 20.sp, Modifier.align(Alignment.Center))
                } else {
                    SiddurReader(loaded, level) { open = false }
                }
            }
        }
    }
}

@Composable
private fun SiddurReader(rites: List<SiddurRite>, level: Difficulty, close: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("siddur", Context.MODE_PRIVATE) }
    var riteId by rememberSaveable { mutableStateOf(preferences.getString("rite", null)) }
    val rite = rites.firstOrNull { it.id == riteId } ?: rites.first()
    var index by rememberSaveable { mutableIntStateOf(rite.opening(level)) }
    val page = rite.pages[index]
    Column(Modifier.widthIn(max = 780.dp).fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            BasicText(bookTitle, Modifier.weight(1f).semantics { heading() }, maxLines = 2,
                autoSize = TextAutoSize.StepBased(13.sp, 24.sp, .5.sp),
                style = TextStyle(fontFamily = Heading, fontWeight = FontWeight.Bold, color = Ink))
            SiddurMenu(Modifier.weight(1.4f), "siddur-rite", "נוסח", "נוסח ${rite.name}",
                rites, { it.id }, { it.name }) { next ->
                if (next.id != rite.id) {
                    index = next.corresponding(page, level)
                    riteId = next.id
                    preferences.edit().putString("rite", next.id).apply()
                }
            }
            TextButton(onClick = close, modifier = Modifier.testTag("siddur-close"),
                contentPadding = PaddingValues(horizontal = 4.dp)) {
                Text("חזרה למשחק", fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Teal)
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            SiddurMenu(Modifier.weight(1f), "siddur-service", "תפילה", page.serviceName,
                rite.services, { rite.pages[it].service }, { rite.pages[it].serviceName }) { index = it }
            SiddurMenu(Modifier.weight(1.8f), "siddur-section", "חלק בתפילה", page.title,
                rite.sections.getValue(page.service), { it.toString() }, { rite.pages[it].title }) { index = it }
        }
        key(rite.id) {
            FlipBook(rite.pages.size, index, { index = it }, Modifier.fillMaxWidth().weight(1f)) { number ->
                key(number) { PrayerPage(rite.pages[number]) }
            }
        }
    }
}

@Composable
private fun <T> SiddurMenu(
    modifier: Modifier, tag: String, label: String, selected: String,
    items: List<T>, id: (T) -> String, title: (T) -> String, choose: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Box(modifier) {
        Row(Modifier.fillMaxWidth().height(48.dp).clip(shape).background(Color.White).border(1.dp, Teal, shape)
            .testTag(tag).semantics { contentDescription = if (selected.startsWith(label)) selected else "$label, $selected" }
            .clickable(role = Role.Button) { expanded = true }.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BasicText(selected, Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(12.sp, 19.sp, .5.sp),
                style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink, textAlign = TextAlign.Center))
            Text("▾", fontSize = 17.sp, color = Teal)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, containerColor = Paper) {
            for (item in items) {
                DropdownMenuItem(
                    text = { Text(title(item), fontFamily = Body, fontSize = 18.sp, color = Ink) },
                    modifier = Modifier.testTag("$tag-${id(item)}"),
                    onClick = {
                        expanded = false
                        choose(item)
                    },
                )
            }
        }
    }
}

@Composable
private fun PrayerPage(page: SiddurPage) {
    Column(Modifier.fillMaxSize()
        .background(Brush.horizontalGradient(listOf(Color(0xFFFFFCF5), Color(0xFFFFFCF5), Color(0xFFF6EBD1))))
        .testTag("siddur-page").verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(page.title, Modifier.testTag("siddur-title").semantics { heading() },
            fontFamily = Heading, fontWeight = FontWeight.Bold, color = Teal, fontSize = 23.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.width(88.dp).height(2.dp).background(Color(0xFFC9A76C)))
        Text(remember(page.text) { prayerText(page.text) }, Modifier.fillMaxWidth().testTag("siddur-text"),
            style = TextStyle(fontFamily = Body, color = Color(0xFF1F3330), fontSize = 25.sp, lineHeight = 39.sp,
                textDirection = TextDirection.Rtl))
    }
}

/** The source marks directions in brackets, including nested notes. Keep the words intact. */
private fun prayerText(text: String) = buildAnnotatedString {
    append(text)
    val note = SpanStyle(fontSize = 19.sp, color = Color(0xFF755022))
    var depth = 0
    var start = 0
    for ((index, c) in text.withIndex()) {
        when (c) {
            '[' -> if (depth++ == 0) start = index
            ']' -> if (depth > 0 && --depth == 0) addStyle(note, start, index + 1)
        }
    }
}
