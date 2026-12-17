package com.doradsoft.ulpan

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.gates.GatesScreen
import com.doradsoft.ulpan.tour.TourScreen

enum class Game(val title: String, val description: String, val progressLabel: String) {
    GATES("התאמה בקווים", "חברו בקו כל שער לשמו", "לוח"),
    TOUR("סיבוב שערים", "צאו לסיור סביב החומות וזהו את השערים", "שער"),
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
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.letter), contentDescription = null,
                Modifier.size(if (wide) 66.dp else 54.dp).background(Teal, RoundedCornerShape(16.dp)))
            Spacer(Modifier.width(14.dp))
            Text(stringResource(R.string.app_name), color = Ink, fontFamily = Heading,
                fontWeight = FontWeight.ExtraBold, fontSize = if (wide) 68.sp else 54.sp)
        }
        Text("לומדים ברוח ישראל סבא", Modifier.padding(top = 4.dp, bottom = 22.dp),
            color = Teal, fontSize = if (wide) 25.sp else 21.sp, fontWeight = FontWeight.SemiBold, fontFamily = Body)
        Image(painterResource(R.drawable.landscape), contentDescription = null,
            Modifier.fillMaxWidth().aspectRatio(2f).clip(RoundedCornerShape(26.dp)))
    }
}

@Composable
private fun Menu(modifier: Modifier, wide: Boolean, open: (Game) -> Unit) {
    var credits by rememberSaveable { mutableStateOf(false) }
    if (credits) {
        val assets = LocalContext.current.assets
        val text = remember { assets.open("gates.txt").bufferedReader().use { it.readText() } }
        AlertDialog(
            onDismissRequest = { credits = false },
            containerColor = Paper,
            title = { Text("מקורות וקריינות", fontFamily = Heading, color = Ink) },
            text = {
                SelectionContainer {
                    Text(text, Modifier.verticalScroll(rememberScrollState()), color = Ink)
                }
            },
            confirmButton = {
                TextButton(onClick = { credits = false }) { Text("סגירה", color = Teal) }
            },
        )
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text("שערי ירושלים", textAlign = TextAlign.Center, fontFamily = Heading,
            fontSize = if (wide) 44.sp else 34.sp, color = Ink, fontWeight = FontWeight.ExtraBold)
        Game.entries.forEachIndexed { index, game ->
            val primary = game == Game.GATES
            val textColor = if (primary) Color.White else Ink
            Pressable(Modifier.fillMaxWidth(), if (primary) Teal else Color(0xFFFFE9B5),
                if (primary) Ink else Color(0xFFDFB464), onClick = { open(game) }) {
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
        TextButton(onClick = { credits = true }) {
            Text("מקורות וקריינות", fontFamily = Body, fontSize = 16.sp, color = Teal)
        }
    }
}

@Composable
fun GameHeader(game: Game, board: Int, total: Int, onHome: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Pressable(Modifier, Color.White, Color(0xFFDDD4C2), onClick = onHome) {
            Text("הביתה", Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                fontSize = 17.sp, fontFamily = Body, fontWeight = FontWeight.Bold, color = Teal)
        }
        BoxWithConstraints(Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
            Text(game.title, color = Ink, fontFamily = Heading,
                fontSize = if (maxWidth < 175.dp) 22.sp else 27.sp,
                fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        }
        Column(Modifier.width(92.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${game.progressLabel} $board מתוך $total", fontFamily = Body, fontWeight = FontWeight.Bold,
                color = Ink, fontSize = 16.sp, textAlign = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(total) { i ->
                    val color = if (i < board) Teal else Color(0xFFE2D6C1)
                    Box(Modifier.weight(1f).height(7.dp).background(color, CircleShape))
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
