package com.doradsoft.ulpan

import android.text.Html
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.gates.GatesScreen
import com.doradsoft.ulpan.temple.TempleScreen
import com.doradsoft.ulpan.tour.TourScreen

enum class Game(val title: String, val description: String, val progressLabel: String) {
    GATES("התאמה בקווים", "חברו בקו כל שער לשמו", "לוח"),
    TOUR("סיבוב שערים", "צאו לסיור סביב החומות וזהו את השערים", "שער"),
    TEMPLE("שערי המקדש", "זהו את שערי העזרה לפי המשנה", "שער"),
}

@Composable
fun Ulpan() {
    var game by rememberSaveable { mutableStateOf<Game?>(null) }
    val home = { game = null }
    BackHandler(enabled = game != null, onBack = home)
    Box(
        Modifier.fillMaxSize().background(Paper).safeDrawingPadding().onPreviewKeyEvent {
            if (it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ESCAPE && game != null) {
                home()
                true
            } else false
        },
    ) {
        when (game) {
            null -> Home { game = it }
            Game.GATES -> GatesScreen(home)
            Game.TOUR -> TourScreen(home)
            Game.TEMPLE -> TempleScreen(home)
        }
    }
}

@Composable
private fun Home(open: (Game) -> Unit) {
    BoxWithConstraints(
        Modifier.fillMaxSize().gameKeys(Unit, { Game.entries.getOrNull(it)?.let(open) }),
        contentAlignment = Alignment.Center,
    ) {
        val wide = maxWidth >= 800.dp
        val content = Modifier.widthIn(max = if (wide) 1360.dp else 540.dp)
            .fillMaxWidth().verticalScroll(rememberScrollState()).padding(22.dp)
        if (wide) {
            Row(content, horizontalArrangement = Arrangement.spacedBy(48.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Welcome(Modifier.weight(1.4f), true)
                Menu(Modifier.weight(1f), true, open)
            }
        } else {
            Column(content, verticalArrangement = Arrangement.spacedBy(24.dp)) {
                Welcome(Modifier.fillMaxWidth(), false)
                Menu(Modifier.fillMaxWidth(), false, open)
            }
        }
    }
}

@Composable
private fun Welcome(modifier: Modifier, wide: Boolean) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.ulpan), contentDescription = null,
                Modifier.size(if (wide) 110.dp else 82.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.app_name), color = Ink, fontFamily = Heading,
                fontWeight = FontWeight.ExtraBold, fontSize = if (wide) 68.sp else 54.sp)
        }
        Image(painterResource(R.drawable.landscape), contentDescription = null,
            Modifier.fillMaxWidth().aspectRatio(2f).clip(RoundedCornerShape(26.dp)))
    }
}

private enum class InfoPage(val title: String, val asset: String) {
    CREDITS("מקורות וקריינות", "gates.txt"),
    PRIVACY("מדיניות פרטיות", "index.html"),
}

@Composable
private fun InfoDialog(page: InfoPage, close: () -> Unit) {
    val assets = LocalContext.current.assets
    val sections = remember(page) {
        val text = assets.open(page.asset).bufferedReader().use { it.readText() }
        if (page == InfoPage.CREDITS) listOf("" to listOf(text))
        else {
            // Keep the web page's headings navigable with TalkBack.
            text.substringAfter("<main>").substringBefore("</main>").split("<h2>").map { section ->
                val body = Html.fromHtml(section.substringAfter("</h2>"), Html.FROM_HTML_MODE_COMPACT)
                section.substringBefore("</h2>", "") to body.toString().trim().lines()
            }
        }
    }
    AlertDialog(
        onDismissRequest = close,
        containerColor = Paper,
        title = { Text(page.title, Modifier.semantics { heading() }, fontFamily = Heading, color = Ink) },
        text = {
            SelectionContainer {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for ((title, paragraphs) in sections) {
                        if (title.isNotEmpty()) {
                            Text(title, Modifier.padding(top = 6.dp).semantics { heading() }, color = Teal,
                                fontSize = 20.sp, lineHeight = 25.sp, fontFamily = Body, fontWeight = FontWeight.Bold)
                        }
                        for (paragraph in paragraphs) {
                            Text(paragraph, color = Ink, fontFamily = Body, fontSize = 17.sp, lineHeight = 24.sp)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text("סגירה", color = Teal) } },
    )
}

@Composable
private fun Menu(modifier: Modifier, wide: Boolean, open: (Game) -> Unit) {
    var info by rememberSaveable { mutableStateOf<InfoPage?>(null) }
    info?.let { page -> InfoDialog(page) { info = null } }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text("שערי ירושלים והמקדש", textAlign = TextAlign.Center, fontFamily = Heading,
            fontSize = if (wide) 39.sp else 32.sp, color = Ink, fontWeight = FontWeight.ExtraBold)
        Game.entries.forEachIndexed { index, game ->
            val primary = game == Game.GATES
            val textColor = if (primary) Color.White else Ink
            val fill = when (game) {
                Game.GATES -> Teal
                Game.TOUR -> Color(0xFFFFE9B5)
                Game.TEMPLE -> Color(0xFFD8EDE4)
            }
            val edge = when (game) {
                Game.GATES -> Ink
                Game.TOUR -> Color(0xFFDFB464)
                Game.TEMPLE -> Color(0xFF87B9A7)
            }
            Pressable(Modifier.fillMaxWidth(), fill, edge, onClick = { open(game) }) {
                Row(Modifier.fillMaxWidth().padding(if (wide) 20.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(32.dp).background(Paper, CircleShape), contentAlignment = Alignment.Center) {
                        Text((index + 1).toString(), fontSize = 18.sp, color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(game.title, fontFamily = Body, color = textColor,
                            fontSize = if (wide) 28.sp else 23.sp, fontWeight = FontWeight.ExtraBold)
                        Text(game.description, fontFamily = Body, color = textColor, fontSize = if (wide) 20.sp else 16.sp)
                    }
                    Text("←", color = textColor, fontSize = 25.sp)
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.Center) {
            for (page in InfoPage.entries) {
                TextButton(onClick = { info = page }) {
                    Text(page.title, fontFamily = Body, fontSize = 16.sp, color = Teal)
                }
            }
        }
    }
}

@Composable
fun GameHeader(game: Game, board: Int, total: Int, onHome: () -> Unit,
               completed: Set<Int> = emptySet(), onStep: ((Int) -> Unit)? = null) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Pressable(Modifier, Color.White, Color(0xFFDDD4C2), onClick = onHome) {
                Text("לאולפן", Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    fontSize = 17.sp, fontFamily = Body, fontWeight = FontWeight.Bold, color = Teal)
            }
            BoxWithConstraints(Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                Text(game.title, color = Ink, fontFamily = Heading,
                    fontSize = if (maxWidth < 175.dp) 22.sp else 27.sp,
                    fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            }
            Column(Modifier.width(if (total > 9) 104.dp else 92.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // A player can finish on any gate after jumping past it earlier.
                val progress = if (completed.size == total) total else board
                Text("${game.progressLabel} $progress מתוך $total", fontFamily = Body, fontWeight = FontWeight.Bold,
                    color = Ink, fontSize = 16.sp, textAlign = TextAlign.Center)
                if (onStep == null) Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(total) { i ->
                        val color = if (i < board) Teal else Color(0xFFE2D6C1)
                        Box(Modifier.weight(1f).height(7.dp).background(color, CircleShape))
                    }
                }
            }
        }
        if (onStep != null) StepButtons(board - 1, total, completed, onStep)
    }
}

@Composable
private fun StepButtons(current: Int, total: Int, completed: Set<Int>, onStep: (Int) -> Unit) {
    Row(Modifier.widthIn(max = (total * 52).dp).fillMaxWidth().height(40.dp)) {
        repeat(total) { index ->
            val done = index in completed
            val active = index == current
            Box(Modifier.weight(1f).fillMaxHeight().testTag("step-$index")
                .clip(CircleShape).clickable(role = Role.Button) { onStep(index) }
                .semantics {
                    selected = active
                    contentDescription = "שער ${index + 1}"
                    stateDescription = if (done) "הושלם" else "טרם הושלם"
                }, contentAlignment = Alignment.Center) {
                val background = when {
                    done -> Teal
                    active -> Color(0xFFFFDB8D)
                    else -> Color(0xFFF2E8D5)
                }
                Box(Modifier.sizeIn(maxWidth = 29.dp, maxHeight = 29.dp).aspectRatio(1f).background(background, CircleShape)
                    .then(if (active) Modifier.border(2.dp, Color(0xFFAD620E), CircleShape) else Modifier),
                    contentAlignment = Alignment.Center) {
                    Text(if (done) "✓" else (index + 1).toString(),
                        fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (done) Color.White else Ink)
                }
            }
        }
    }
}

val matchingLetters = "אבגדהוזחטיכלמנסעפצקרשת"

private fun KeyEvent.letterIndex(): Int {
    val letter = unicodeChar.toChar().lowercaseChar()
    return when {
        letter in 'a'..'z' -> letter - 'a'
        letter == '\u0000' && keyCode in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z ->
            keyCode - KeyEvent.KEYCODE_A
        else -> matchingLetters.indexOf(letter)
    }
}

// Physical shortcuts work immediately. Enter belongs to the focused control.
@Composable
fun Modifier.gameKeys(
    key: Any,
    onNumber: (Int) -> Unit,
    onLetter: ((Int) -> Unit)? = null,
    onEnter: (() -> Unit)? = null,
): Modifier {
    val focus = remember { FocusRequester() }
    var rootFocused by remember { mutableStateOf(false) }
    LaunchedEffect(key) { focus.requestFocus() }
    return onPreviewKeyEvent { event ->
        val k = event.nativeKeyEvent
        if (k.action != KeyEvent.ACTION_DOWN || k.isAltPressed ||
            k.isCtrlPressed || k.isMetaPressed
        ) return@onPreviewKeyEvent false
        val action = when (k.keyCode) {
            in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_9 -> { -> onNumber(k.keyCode - KeyEvent.KEYCODE_1) }
            in KeyEvent.KEYCODE_NUMPAD_1..KeyEvent.KEYCODE_NUMPAD_9 -> { -> onNumber(k.keyCode - KeyEvent.KEYCODE_NUMPAD_1) }
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> if (rootFocused) onEnter else null
            else -> onLetter?.let { select ->
                val index = k.letterIndex()
                if (index in matchingLetters.indices) ({ select(index) }) else null
            }
        } ?: return@onPreviewKeyEvent false
        if (k.repeatCount == 0) action()
        true
    }.focusRequester(focus).onFocusChanged { rootFocused = it.isFocused }.focusable()
}
