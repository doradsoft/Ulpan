package com.doradsoft.ulpan.boards

import android.view.KeyEvent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.*
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.jigsaw.puzzleArea

private val lettering = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold,
    textAlign = TextAlign.Center, textDirection = TextDirection.Rtl, color = Ink)
private val amber = Color(0xFFFFD077)

@Composable
internal fun ArrowCrosswordBoard(round: ArrowCrosswordRound, solved: Boolean, enter: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(solved) { if (solved) keyboard?.hide() else focus.requestFocus() }
    BoxWithConstraints(Modifier.fillMaxSize().onPreviewKeyEvent { event ->
        val key = event.nativeKeyEvent
        if (solved || key.action != KeyEvent.ACTION_DOWN || key.isCtrlPressed || key.isMetaPressed || key.isAltPressed) {
            return@onPreviewKeyEvent false
        }
        val letter = key.unicodeChar.toChar()
        when {
            key.keyCode == KeyEvent.KEYCODE_DEL -> round.backspace()
            key.keyCode == KeyEvent.KEYCODE_FORWARD_DEL -> round.backspace(false)
            letter in 'א'..'ת' -> enter(letter.toString())
            else -> return@onPreviewKeyEvent false
        }
        true
    }.focusRequester(focus).focusable(!solved), contentAlignment = Alignment.Center) {
        if (maxWidth >= 606.dp && maxWidth > maxHeight) {
            val tools = minOf(400.dp, maxWidth * .48f)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(15.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically) {
                CrosswordGrid(round, solved, Modifier.weight(1f, fill = false))
                Column(Modifier.width(tools), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CurrentClue(round, solved, enter)
                    LetterKeys(round, solved, enter)
                }
            }
        } else {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
                CurrentClue(round, solved, enter)
                CrosswordGrid(round, solved, Modifier.weight(1f, fill = false))
                LetterKeys(round, solved, enter)
            }
        }
    }
}

@Composable
private fun CurrentClue(round: ArrowCrosswordRound, solved: Boolean, enter: (String) -> Unit) {
    val entry = round.entry
    val keyboard = LocalSoftwareKeyboardController.current
    Row(Modifier.fillMaxWidth().height(62.dp).background(Color(0xFFFFEDC6), RoundedCornerShape(14.dp))
        .padding(horizontal = 7.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        if (round.illustrated) Image(studyPicture(entry.art), null, Modifier.size(47.dp))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(entry.clue, Modifier.weight(1f, fill = false).testTag("crossword-clue")
                .semantics { liveRegion = LiveRegionMode.Polite }, style = lettering, maxLines = 2,
                autoSize = TextAutoSize.StepBased(10.sp, 21.sp, .5.sp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                BasicText("${entry.word.length} אותיות", style = lettering.copy(color = Teal, fontSize = 14.sp))
                ClueArrow(entry.down, Teal, Modifier.size(16.dp))
            }
        }
        // The selected cell is the input's selected range. IME edits and pasting update the grid itself.
        val text = round.cells.map { round.letters[it] ?: '·' }.joinToString("")
        val current = round.index
        var composing by remember(text, current) { mutableStateOf<TextFieldValue?>(null) }
        BasicTextField(value = composing ?: TextFieldValue(text, TextRange(current, current + 1)), onValueChange = { proposal ->
            composing = proposal.takeIf { it.composition != null }
            val next = proposal.text
            if (composing == null && next != text) {
                val before = text.take(current)
                val after = text.drop(current + 1)
                val input = if (next.length >= before.length + after.length && next.startsWith(before) && next.endsWith(after))
                    next.substring(before.length, next.length - after.length) else next
                if (input.isEmpty()) round.backspace() else enter(input)
            }
        }, readOnly = solved, singleLine = true,
            modifier = Modifier.width(104.dp).height(50.dp).testTag("crossword-input")
                .semantics { contentDescription = "הקלדה במקלדת המכשיר" },
            textStyle = lettering.copy(color = Teal, fontSize = 19.sp),
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done,
                hintLocales = LocaleList("he-IL")),
            keyboardActions = KeyboardActions(onDone = { keyboard?.hide() }),
            decorationBox = { field ->
                Column(Modifier.background(Color.White, RoundedCornerShape(10.dp)).padding(2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    BasicText("מקלדת", style = lettering.copy(color = Teal, fontSize = 13.sp))
                    field()
                }
            })
    }
}

@Composable
private fun CrosswordGrid(round: ArrowCrosswordRound, solved: Boolean, modifier: Modifier) {
    val grid = round.grid
    val frame = RoundedCornerShape(13.dp)
    BoxWithConstraints(modifier.aspectRatio(1f).testTag("crossword-board").background(Ink, frame).padding(4.dp),
        contentAlignment = AbsoluteAlignment.TopLeft) {
        val unit = constraints.maxWidth.toFloat() / grid.side
        val shape = RoundedCornerShape(5.dp)
        val hint = round.guide
        for (cell in grid.owners.indices) {
            val area = Rect(Offset(cell % grid.side * unit, cell / grid.side * unit), Size(unit, unit))
            val tile = puzzleArea(area).padding(1.dp).clip(shape)
            val id = grid.clues.indexOf(cell)
            when {
                id >= 0 -> ClueTile(round, id, solved, tile)
                cell !in grid.expected -> Box(tile.background(Color(0xFF345D5B)))
                else -> {
                    val active = cell == round.focus && !solved
                    val line = cell in round.cells && !solved
                    val wrong = cell in round.letters && !round.correct(cell)
                    val fill = when {
                        hint == cell -> Color(0xFFFFE08C)
                        wrong -> Color(0xFFFFDEDA)
                        active -> Color(0xFFFFF0C4)
                        line -> Color(0xFFBAECDD)
                        round.correct(cell) -> Color(0xFFE0F5E9)
                        else -> Color.White
                    }
                    val row = cell / grid.side + 1
                    val column = cell % grid.side + 1
                    val letter = if (hint == cell) grid.expected[cell] else round.letters[cell]
                    Box(tile.background(fill).then(if (active) Modifier.border(3.dp, Color(0xFFD88720), shape) else Modifier)
                        .testTag("crossword-cell-$cell").semantics {
                            selected = active
                            contentDescription = "שורה $row, טור $column משמאל"
                            stateDescription = when {
                                hint == cell -> "רמז"
                                wrong -> "אות שגויה"
                                round.correct(cell) -> "אות נכונה"
                                else -> "משבצת ריקה"
                            }
                        }.clickable(enabled = !solved, role = Role.Button,
                            onClickLabel = if (grid.owners[cell].size > 1) "בחירת אות או החלפת כיוון" else "בחירת אות") {
                            round.selectCell(cell)
                        }, contentAlignment = Alignment.Center) {
                        if (letter != null) BasicText(letter.toString(), style = lettering.copy(
                            color = if (wrong && hint != cell) Color(0xFFB32D21) else Ink), maxLines = 1,
                            autoSize = TextAutoSize.StepBased(10.sp, 36.sp, .5.sp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ClueTile(round: ArrowCrosswordRound, id: Int, solved: Boolean, modifier: Modifier) {
    val entry = round.grid.entries[id]
    val active = round.chosen == id && !solved
    val complete = round.grid.runs[id].all(round::correct)
    val fill = when {
        active -> amber
        complete -> Color(0xFF9DE8BF)
        else -> Color(0xFFE4F2F8)
    }
    val direction = if (entry.down) "למטה" else "שמאלה"
    Column(modifier.background(fill).testTag("crossword-at-${entry.at}").semantics {
        contentDescription = "${entry.clue}, $direction"
        selected = active
        if (complete) stateDescription = "הושלם"
    }.clickable(enabled = !solved, role = Role.Button) { round.selectClue(id) }.padding(1.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        val body = Modifier.weight(1f).fillMaxWidth()
        if (round.illustrated) Image(studyPicture(entry.art), null, body)
        else Box(body, contentAlignment = Alignment.Center) {
            BasicText(entry.clue, style = lettering, maxLines = 3, autoSize = TextAutoSize.StepBased(6.sp, 17.sp, .5.sp))
        }
        ClueArrow(entry.down, Ink, Modifier.weight(.39f).fillMaxWidth())
    }
}

@Composable
private fun ClueArrow(down: Boolean, ink: Color, modifier: Modifier) {
    Canvas(modifier) {
        val d = minOf(size.height, size.width)
        val axis = if (down) Offset(0f, 1f) else Offset(-1f, 0f)
        val tip = center + axis * (d * .37f)
        val across = Offset(-axis.y, axis.x)
        drawLine(ink, center - axis * (d * .38f), tip, d * .146f, StrokeCap.Round)
        for (s in listOf(1f, -1f)) drawLine(ink, tip, tip + (across * s - axis) * (d * .27f),
            d * .146f, StrokeCap.Round)
    }
}

@Composable
private fun LetterKeys(round: ArrowCrosswordRound, solved: Boolean, enter: (String) -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    Column(Modifier.widthIn(max = 505.dp).fillMaxWidth().padding(top = 3.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        for (row in "אבגדהוזחטיכלמנסעפצקרשתךםןףץ⌫".chunked(7)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (letter in row) {
                    val erase = letter == '⌫'
                    val shape = RoundedCornerShape(9.dp)
                    Box(Modifier.weight(1f).height(40.dp).clip(shape)
                        .background(if (erase) Color(0xFFFFE5B1) else Color.White)
                        .border(1.dp, if (erase) Color(0xFFEAB961) else Color(0xFF95C2BA), shape)
                        .testTag(if (erase) "crossword-delete" else "crossword-key-$letter")
                        .semantics { if (erase) contentDescription = "מחיקת אות" }
                        .clickable(enabled = !solved, role = Role.Button) {
                            keyboard?.hide()
                            if (erase) round.backspace() else enter(letter.toString())
                        }, contentAlignment = Alignment.Center) {
                        BasicText(letter.toString(), style = lettering, maxLines = 1,
                            autoSize = TextAutoSize.StepBased(10.sp, 24.sp, .5.sp))
                    }
                }
            }
        }
    }
}
