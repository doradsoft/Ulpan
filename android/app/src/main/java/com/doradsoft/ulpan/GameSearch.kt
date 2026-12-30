package com.doradsoft.ulpan

import android.view.KeyEvent
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.text.Normalizer

private val marks = Regex("\\p{M}+")
private val spaces = Regex("[\\s\\p{Z}]+")
internal fun String.titleSearchKey(): String = Normalizer.normalize(lowercase(), Normalizer.Form.NFD)
    .replace(marks, "").trim().replace(spaces, " ")

private val titles by lazy { Game.entries.associateWith { it.title.titleSearchKey() } }

/** GameFilter.games supplies each eligible game once, even if it appears on several shelves. */
internal fun List<Game>.matchingTitles(query: String): List<Game> {
    val needle = query.titleSearchKey()
    return if (needle.isEmpty()) this else filter { needle in titles.getValue(it) }
}

private const val label = "חיפוש משחק"

// Keyboard users can search without scrolling back to the top of the library.
internal fun Modifier.searchShortcut(show: () -> Unit) = onPreviewKeyEvent {
    val key = it.nativeKeyEvent
    if (key.keyCode == KeyEvent.KEYCODE_SEARCH || (key.isCtrlPressed && key.keyCode == KeyEvent.KEYCODE_F)) {
        if (key.action == KeyEvent.ACTION_DOWN && key.repeatCount == 0) show()
        true
    } else false
}

@Composable
internal fun SearchButton(modifier: Modifier, show: () -> Unit) {
    Box(modifier.size(48.dp).testTag("open-search").clip(CircleShape).background(Color(0xFFDDF1EA))
        .semantics { contentDescription = label }.clickable(role = Role.Button, onClick = show),
        contentAlignment = Alignment.Center) { Magnifier() }
}

@Composable
private fun Magnifier() {
    Canvas(Modifier.size(25.dp)) {
        val unit = size.width / 24
        drawCircle(Teal, 7.5f * unit, Offset(10f, 10f) * unit, style = Stroke(2.5f * unit))
        drawLine(Teal, Offset(15.5f, 15.5f) * unit, Offset(22f, 22f) * unit, 3f * unit, StrokeCap.Round)
    }
}

@Composable
internal fun GameSearch(games: List<Game>, close: () -> Unit, open: (Game) -> Unit) {
    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    var lastChoice by rememberSaveable { mutableStateOf<String?>(null) }
    val results = remember(games, query.text) { games.matchingTitles(query.text) }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val focus = remember { FocusRequester() }
        val keyboard = LocalSoftwareKeyboardController.current
        val shape = RoundedCornerShape(22.dp)
        Column(Modifier.safeDrawingPadding().padding(10.dp).widthIn(max = 960.dp).fillMaxSize()
            .testTag("search-panel").clip(shape).background(Paper).padding(12.dp)
            .semantics { paneTitle = label }
            .onPreviewKeyEvent {
                if (it.nativeKeyEvent.keyCode != KeyEvent.KEYCODE_ESCAPE) false
                else {
                    if (it.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) close()
                    true
                }
            }, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth().background(Color.White, shape).border(2.dp, Teal, shape)
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Magnifier()
                BasicTextField(query, onValueChange = { value ->
                    if (value.text.isEmpty() && query.text.isNotEmpty()) close() else {
                        if (query.text != value.text) lastChoice = null
                        query = value
                    }
                }, modifier = Modifier.weight(1f).focusRequester(focus).testTag("search-field")
                    .semantics { contentDescription = label },
                    singleLine = true, textStyle = TextStyle(fontFamily = Body, fontSize = 22.sp, color = Ink),
                    cursorBrush = SolidColor(Teal),
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                    decorationBox = { field ->
                        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                            if (query.text.isEmpty()) Text(label, Modifier.clearAndSetSemantics {},
                                fontFamily = Body, fontSize = 20.sp, color = Teal)
                            field()
                        }
                    })
                Canvas(Modifier.size(48.dp).testTag("close-search").clip(CircleShape)
                    .semantics { contentDescription = "סגירת החיפוש" }.clickable(role = Role.Button, onClick = close)
                    .padding(16.dp)) {
                    drawLine(Teal, Offset.Zero, Offset(size.width, size.height), 3.dp.toPx(), StrokeCap.Round)
                    drawLine(Teal, Offset(size.width, 0f), Offset(0f, size.height), 3.dp.toPx(), StrokeCap.Round)
                }
            }
            LaunchedEffect(focus) { if (lastChoice == null) focus.requestFocus() }
            if (results.isEmpty()) {
                Text("לא נמצאו משחקים", Modifier.align(Alignment.CenterHorizontally)
                    .semantics { liveRegion = LiveRegionMode.Polite }, fontFamily = Body, fontWeight = FontWeight.Bold,
                    fontSize = 20.sp, color = Ink)
            } else key(results) {
                // A new set starts at the top. Its scrolling is independent of the library behind it.
                val grid = rememberLazyGridState()
                // Saveable grid coordinates are exact at the same size. A rotation
                // or a dismissed IME can change how many columns or rows fit.
                LaunchedEffect(grid) {
                    val chosen = lastChoice ?: return@LaunchedEffect
                    val index = results.indexOfFirst { it.name == chosen }
                    if (index < 0) return@LaunchedEffect
                    val layout = snapshotFlow { grid.layoutInfo }.first { it.visibleItemsInfo.isNotEmpty() }
                    val item = layout.visibleItemsInfo.firstOrNull { it.key == chosen }
                    if (item == null || item.offset.y < layout.viewportStartOffset ||
                        item.offset.y + item.size.height > layout.viewportEndOffset) grid.scrollToItem(index)
                }
                LazyVerticalGrid(GridCells.Adaptive(272.dp), state = grid, modifier = Modifier.testTag("search-results"),
                    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)) {
                    items(results, key = { it.name }) { game ->
                        val (art, fill, edge) = gameCardStyle(game)
                        Pressable(Modifier.fillMaxWidth(), fill, edge, tag = "search-game-${game.name}", onClick = {
                            lastChoice = game.name
                            keyboard?.hide()
                            open(game)
                        }) {
                            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Image(painterResource(art), null, Modifier.size(62.dp))
                                BasicText(game.title, Modifier.weight(1f), maxLines = 2,
                                    autoSize = TextAutoSize.StepBased(13.sp, 22.sp, .5.sp),
                                    style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink))
                            }
                        }
                    }
                }
            }
        }
    }
}
