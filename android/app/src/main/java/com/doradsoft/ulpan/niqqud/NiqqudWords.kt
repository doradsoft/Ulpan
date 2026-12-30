package com.doradsoft.ulpan.niqqud

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.ReadAlongText
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.answerDragCancelled
import com.doradsoft.ulpan.speech.readAlong
import com.doradsoft.ulpan.writing.letterName
import kotlin.random.Random

internal fun niqqudWordRounds(level: Difficulty, random: Random): List<Challenge> =
    niqqudBoards(level, random).map(::NiqqudWord)

private val amber = Color(0xFFE2A435)
private val honey = Color(0xFFFFECC0)
private val mint = Color(0xFFC8EFE1)
private val edge = Color(0xFFB5D4CC)

private class Locations {
    var origin = Offset.Zero
    val cards = mutableMapOf<Mark, Rect>()
    val letters = mutableMapOf<Int, Rect>()
    fun card(p: Offset) = cards.entries.firstOrNull { p + origin in it.value }?.key
    fun letter(p: Offset) = letters.entries.firstOrNull { p + origin in it.value }?.key
}

internal class NiqqudWord(val board: WordBoard) : Challenge {
    private val example = board.example
    override val question = Reading("גר|רו את סי|מ|ני ה|ני|קוד", "ɡiʁ|ʁˈu et si|ma|nˈej ha|ni|kˈud")
    override val autoReadings = listOf(example.reading)
    override val readings = autoReadings + board.cards.map { it.label }
    override val hint = TimedHint(4000)
    override val source = "בראשית א, ${example.verse} · אפשר גם לגעת בסימן ואז באות"
    override val minimumHeight = 456.dp
    override val varietyKey get() = "${example.reading.text}:${board.holes.keys.sorted()}"

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val positions = remember { Locations() }
        var filled by rememberSaveable { mutableStateOf<Set<Int>>(emptySet()) }
        var chosen by rememberSaveable { mutableStateOf<Mark?>(null) }
        var wrong by remember { mutableStateOf<Int?>(null) }
        var dragging by remember { mutableStateOf<Mark?>(null) }
        var cursor by remember { mutableStateOf(Offset.Zero) }
        val hover = if (dragging == null) null else positions.letter(cursor)
        val highlight = reader.highlightFor(example.reading)
        fun select(mark: Mark) {
            reader.read(mark.label)
            chosen = mark
            wrong = null
        }
        fun place(index: Int, mark: Mark) {
            if (solved) return
            val ok = board.check(filled, index, mark) ?: return
            chosen = null
            wrong = if (ok) null else index
            if (!ok) {
                answer(false)
                return
            }
            filled = filled + index
            if (filled.size == board.holes.size) answer(true)
        }
        val drop by rememberUpdatedState(::place)
        Box(Modifier.fillMaxSize().onGloballyPositioned { positions.origin = it.positionInRoot() }
            .pointerInput(solved, reader) {
                if (solved) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val mark = positions.card(down.position) ?: return@awaitEachGesture
                    try {
                        while (true) {
                            val move = awaitPointerEvent(PointerEventPass.Initial).changes
                                .firstOrNull { it.id == down.id } ?: break
                            if (answerDragCancelled(down, move, dragging != null)) break
                            if (dragging == null && (move.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                reader.lift(mark.label)
                                dragging = mark
                            }
                            if (dragging != null) {
                                move.consume()
                                cursor = move.position
                            }
                            if (!move.pressed) {
                                if (dragging != null) positions.letter(move.position)?.let { reader.drop { drop(it, mark) } }
                                break
                            }
                        }
                    } finally {
                        dragging = null
                    }
                }
            }) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically) {
                    WordImages(rememberWordPictures(example.reading.text).prompt, 48.dp)
                    Pressable(Modifier.weight(1f, fill = false).height(48.dp), if (highlight == null) Color.White else honey, edge,
                        tag = "listen-word", onClick = { reader.read(example.reading) }) {
                        Text("האזנה  ·  ${filled.size} מתוך ${board.holes.size}",
                            Modifier.fillMaxHeight().wrapContentHeight().padding(horizontal = 10.dp),
                            fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink, fontSize = 18.sp)
                    }
                }
                val letters = example.letters
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val count = letters.count { it.text != " " }
                    val gap = if (count < letters.size) 14.dp else 0.dp
                    val width = minOf(104.dp, (maxWidth - gap) / count, maxHeight * .71f)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        for ((i, letter) in letters.withIndex()) {
                            if (letter.text == " ") {
                                Spacer(Modifier.width(gap))
                                continue
                            }
                            val open = i in board.holes && i !in filled
                            val reading = highlight?.contains(letter.start) == true
                            val shown = if (!open || hint.visible) letter.text else letter.incomplete
                            val shape = RoundedCornerShape(12.dp)
                            val fill = when {
                                wrong == i -> Color(0xFFFFDCD4)
                                i in filled -> mint
                                reading || open && (hover == i || hint.visible) -> honey
                                else -> Color.White
                            }
                            val outline = when {
                                wrong == i -> Color(0xFFB2422A)
                                open && hover != i -> amber
                                i in filled || open -> Teal
                                else -> edge
                            }
                            val font = with(LocalDensity.current) { (width * if (reading) .95f else .74f).toSp() }
                            Box(Modifier.size(width, width * 1.4f).onGloballyPositioned { positions.letters[i] = it.boundsInRoot() }
                                .testTag("letter-$i").padding(horizontal = 1.dp)
                                .background(fill, shape).border(if (open) 2.dp else 1.dp, outline, shape)
                                .answerClick(onPreview = { reader.preview(letterName(shown.first())) }) {
                                    val mark = chosen
                                    if (open && mark != null) place(i, mark) else reader.read(example.reading)
                                }.semantics {
                                    contentDescription = "אות ${letter.text.first()}, מקום ${i + 1}"
                                    stateDescription = if (open && !hint.visible) "חסר ניקוד"
                                        else letter.mark?.label?.text ?: "ללא תנועה"
                                }, contentAlignment = Alignment.Center) {
                                Text(shown, Modifier.clearAndSetSemantics {}, fontFamily = Heading,
                                    fontWeight = if (reading) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    fontSize = font, lineHeight = font * 1.25, color = Ink, maxLines = 1)
                                if (open && !hint.visible) {
                                    Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                                        .height(4.dp).fillMaxWidth(.5f).background(amber, shape))
                                }
                            }
                        }
                    }
                }
                Row(Modifier.widthIn(max = 520.dp).fillMaxWidth().heightIn(max = 154.dp).weight(.85f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (mark in board.cards) {
                        val active = (dragging ?: chosen) == mark
                        Pressable(Modifier.weight(1f).fillMaxHeight().onGloballyPositioned {
                            positions.cards[mark] = it.boundsInRoot()
                        },
                            if (active) honey else Color.White, if (active) amber else edge,
                            tag = "mark-${mark.name}", onPreview = { reader.read(mark.label) },
                            onClick = { select(mark) }) {
                            Column(Modifier.fillMaxSize().padding(4.dp).semantics { selected = active },
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                MarkPicture(mark, Modifier.weight(1f).fillMaxWidth(), active)
                                ReadAlongText(readAlong(mark.label.text, reader.highlightFor(mark.label)),
                                    maxLines = 1, autoSize = TextAutoSize.StepBased(9.sp, 20.sp),
                                    style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink))
                            }
                        }
                    }
                }
            }
            dragging?.let { sign ->
                MarkPicture(sign, Modifier.align(AbsoluteAlignment.TopLeft)
                    .absoluteOffset { (cursor - Offset(34.dp.toPx(), 76.dp.toPx())).round() }
                    .size(68.dp).background(honey, RoundedCornerShape(14.dp)).clearAndSetSemantics {}, true)
            }
        }
    }
}
