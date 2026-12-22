package com.doradsoft.ulpan.articulation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.speech.*

private val gold = Color(0xFFFFD478)
private val outline = Color(0xFF94BEB7)

@Composable
internal fun ArticulationBoard(
    round: ArticulationRound, solved: Boolean, hint: Boolean, reader: BoardReader<Reading>, pick: (Place) -> Unit,
) {
    val target = round.target
    val marked = target.takeIf { solved || hint }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val wide = maxWidth >= 540.dp && maxWidth >= maxHeight
        val compact = wide && maxHeight < 304.dp
        val gap = when {
            compact -> 4.dp
            maxHeight < 500.dp -> 10.dp
            else -> 16.dp
        }
        val title = when {
            compact -> 44.dp
            maxHeight < 500.dp -> 52.dp
            else -> 64.dp
        }
        val choices = when {
            compact -> minOf(maxWidth * .52f, 410.dp)
            wide -> (maxWidth * .30f).coerceIn(208.dp, 320.dp)
            else -> maxWidth
        }
        val answersHeight = when {
            compact -> maxHeight - title - gap
            wide -> minOf(maxHeight, 428.dp)
            else -> (maxHeight * .34f).coerceIn(164.dp, 224.dp)
        }
        val room = when {
            compact -> maxHeight
            wide -> maxHeight - title - gap
            else -> maxHeight - title - answersHeight - gap * 2
        }
        val width = minOf(room * (4f / 3f), if (wide) maxWidth - choices - gap else maxWidth).coerceAtLeast(0.dp)
        val nameRows = @Composable {
            Column(Modifier.width(choices).height(answersHeight),
                verticalArrangement = Arrangement.spacedBy(if (compact) gap else 10.dp)) {
                for (places in round.buttonOrder.chunked(if (wide && !compact) 1 else 2)) {
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (place in places) {
                            Answer(place, place == marked, solved, Modifier.weight(1f).fillMaxHeight(), reader, pick)
                        }
                    }
                }
            }
        }
        val stack = @Composable {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(gap)) {
                Mnemonic(round, solved, reader, Modifier.width(if (compact) choices else minOf(width, 410.dp)).height(title))
                if (!compact) Profile(width, marked, solved, reader, pick)
                if (!wide || compact) nameRows()
            }
        }
        if (wide) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(gap)) {
                if (compact) Profile(width, marked, solved, reader, pick)
                stack()
                if (!compact) nameRows()
            }
        } else stack()
    }
}

@Composable
private fun Mnemonic(round: ArticulationRound, solved: Boolean, reader: BoardReader<Reading>, modifier: Modifier) {
    val place = round.target
    val shown = if (solved) place.mnemonic else round.promptText
    val reading = if (solved) place.spelling else round.promptReading
    val spoken = if (solved) place.spokenLetters else round.promptSpoken
    val label = if (solved) place.explanation else round.promptText
    val active = reader.letterHighlightFor(reading)?.let {
        val i = label.indexOf(shown) + it.first
        i..i
    }
    Pressable(modifier, Color(0xFFFFEDC1), Color(0xFFDFBB75), reader.soundOn,
        "articulation-mnemonic", { reader.read(reading) }) {
        Row(Modifier.fillMaxSize().semantics {
            contentDescription = label.replace(shown, spoken)
        }.padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically) {
            if (reader.soundOn) SpeakerIcon()
            ReadAlongText(readAlong(label, active), Modifier.weight(1f, fill = false),
                maxLines = if (solved) 2 else 1,
                autoSize = TextAutoSize.StepBased(11.sp, if (solved) 24.sp else 40.sp),
                style = TextStyle(fontFamily = Body, fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center, color = Ink))
        }
    }
}

private fun Modifier.answerLabel(place: Place, marked: Boolean, solved: Boolean) = semantics {
    contentDescription = "${place.number}, ${place.label}"
    selected = marked
    if (marked) stateDescription = if (solved) "נכון" else "רמז"
}

@Composable
private fun Profile(width: Dp, marked: Place?, solved: Boolean, reader: BoardReader<Reading>, pick: (Place) -> Unit) {
    // Keep the illustration and all touch targets in the same physical coordinate system.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(Modifier.width(width).aspectRatio(4f / 3f).testTag("articulation-profile")) {
            Image(painterResource(R.drawable.articulation_profile), null,
                Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            val touch = (width * .16f).coerceIn(40.dp, 60.dp)
            val disc = (width * .08f).coerceIn(24.dp, 40.dp)
            for (place in Place.entries) {
                val lit = place == marked
                Box(Modifier.absoluteOffset(width * place.x - touch / 2, width * .75f * place.y - touch / 2)
                    .size(touch).testTag("articulation-pin-${place.number}").answerLabel(place, lit, solved)
                    .answerClick(enabled = !solved, onPreview = { reader.preview(place.label) }) { pick(place) },
                    contentAlignment = Alignment.Center) {
                    val circle = Modifier.size(disc).border(2.dp, if (lit) Ink else Color.White, CircleShape)
                    NumberDisc(place, if (!lit) Teal else if (solved) Color.White else gold, circle)
                }
            }
        }
    }
}

@Composable
private fun Answer(
    place: Place, marked: Boolean, solved: Boolean, modifier: Modifier, reader: BoardReader<Reading>, pick: (Place) -> Unit,
) {
    val correct = marked && solved
    Pressable(modifier,
        if (correct) Teal else if (marked) gold else Color.White, if (marked) Ink else outline,
        !solved, "articulation-name-${place.number}", onClick = { pick(place) },
        onPreview = { reader.preview(place.label) }) {
        Row(Modifier.fillMaxSize().answerLabel(place, marked, solved).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumberDisc(place, if (correct) Color.White else Teal, Modifier.size(32.dp))
            BasicText(place.label, Modifier.weight(1f), maxLines = 1,
                autoSize = TextAutoSize.StepBased(12.sp, 24.sp),
                style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    color = if (correct) Color.White else Ink))
        }
    }
}

@Composable
private fun NumberDisc(place: Place, fill: Color, modifier: Modifier) {
    Box(modifier.background(fill, CircleShape), contentAlignment = Alignment.Center) {
        BasicText(place.number.toString(), Modifier.padding(2.dp), maxLines = 1,
            autoSize = TextAutoSize.StepBased(12.sp, 24.sp),
            style = TextStyle(fontFamily = Body, fontWeight = FontWeight.ExtraBold,
                color = if (fill == Teal) Color.White else Ink))
    }
}
