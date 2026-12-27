package com.doradsoft.ulpan.writing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Teal
import com.doradsoft.ulpan.WordImages
import com.doradsoft.ulpan.rememberWordPictures
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.SpeakerIcon

/** Keep the illustration in the replay slot so that the letter strip still fits above the keyboard. */
@Composable
internal fun WordReplay(word: String, soundOn: Boolean, modifier: Modifier) {
    val pictures = rememberWordPictures(word).prompt
    if (pictures.isEmpty() && !soundOn) return
    val side = when {
        pictures.isEmpty() -> 48.dp
        word.length > 5 -> 54.dp
        else -> 68.dp
    }
    Box(modifier.size(side), contentAlignment = Alignment.Center) {
        WordImages(pictures, side - 6.dp)
        if (soundOn) {
            if (pictures.isEmpty()) SpeakerIcon()
            else Box(Modifier.align(Alignment.BottomStart).size(26.dp)) { SpeakerIcon() }
        }
    }
}

@Composable
internal fun TraceWord(
    round: TraceRound,
    strokes: List<List<Offset>>,
    liveInk: List<Offset>,
    reader: BoardReader<Reading>,
    modifier: Modifier,
) {
    val word = requireNotNull(round.word)
    val focus = round.focus(strokes.size)
    var spoken by remember { mutableIntStateOf(-1) }
    val highlighted = reader.highlightFor(word.wholeWord) ?: reader.letterHighlightFor(word.spelling)
        ?: spoken.takeIf { it >= 0 && reader.active === word.letters[it] }?.let { it..it }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(modifier.testTag("trace-word").semantics { contentDescription = word.word },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            val replay = if (!reader.soundOn) Modifier else
                Modifier.clip(RoundedCornerShape(16.dp)).testTag("trace-replay")
                    .clickable(role = Role.Button, onClickLabel = "הקראת המילה ואיותה") {
                        reader.read(word.wholeWord, word.spelling)
                    }.semantics { contentDescription = "הקראת המילה ואיותה" }
            WordReplay(word.word, reader.soundOn, replay)
            Row(Modifier.weight(1f, fill = false).widthIn(max = (round.models.size * 64).dp).fillMaxWidth()
                .fillMaxHeight().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                round.models.forEachIndexed { index, model ->
                    val paths = round.inkFor(index, strokes)
                    val done = paths.size == model.strokes.size
                    val active = focus == index && !done
                    val lit = highlighted?.contains(index) == true
                    val shape = RoundedCornerShape(12.dp)
                    val fill = when {
                        lit -> Color(0xFFFFE3A0)
                        active -> Color(0xFFFFF0C8)
                        done -> Color(0xFFDAF1E7)
                        else -> Color.White
                    }
                    val edge = if (active) Color(0xFFD08B16) else if (done) Teal else Color(0xFFDCD7C8)
                    Canvas(Modifier.weight(1f).fillMaxHeight().clip(shape).background(fill)
                        .border(if (active) 2.dp else 1.dp, edge, shape)
                        .testTag("trace-word-letter-$index").semantics {
                            contentDescription = model.reading.text
                            selected = active
                            stateDescription = when {
                                done -> "הושלם"
                                active -> "בכתיבה"
                                else -> "טרם נכתב"
                            }
                        }.clickable(enabled = reader.soundOn, role = Role.Button, onClickLabel = "הקראת האות") {
                            spoken = index
                            reader.read(model.reading)
                        }.padding(3.dp)) {
                        drawWordLetter(model, paths, if (active) liveInk else emptyList(), lit)
                    }
                }
            }
        }
    }
}
