package com.doradsoft.ulpan.creation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.*
import kotlin.math.sin

private val gold = Color(0xFFFFCD50)
private val duskPanel = RoundedCornerShape(20.dp)

/** Keep every touch target in place as the stars turn into pictures. */
@Composable
internal fun CreationRound.TwilightLights(reader: BoardReader<Reading>, drift: () -> Float) {
    BoxWithConstraints(Modifier.fillMaxWidth().fillMaxHeight(.54f), contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth / 5, maxHeight / 2, 82.dp).coerceAtLeast(48.dp)
        Column(Modifier.widthIn(max = 620.dp).fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
            repeat(2) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    repeat(5) { column ->
                        val index = row * 5 + column
                        val gift = gifts[index]
                        val found = index in discoveries
                        val selected = selectedGift == gift
                        val lit = hintedLight == index
                        Box(Modifier.size(side).testTag("twilight-light-$index")
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClickLabel = if (found) "הצגה חוזרת" else "גילוי") {
                                onNumber(index, reader)
                            }.semantics {
                                contentDescription = if (found) gift.name.text else "אור ${index + 1}"
                                stateDescription = when {
                                    lit -> "רמז, געו באור הזה"
                                    selected -> "מוצג עכשיו"
                                    found -> "התגלה"
                                    else -> "טרם התגלה"
                                }
                            }.padding(3.dp), contentAlignment = Alignment.Center) {
                            if (found) {
                                Image(painterResource(gift.art), null, Modifier.fillMaxSize().background(Paper, CircleShape)
                                    .border(if (selected) 4.dp else 2.dp, if (selected) gold else Teal, CircleShape)
                                    .clip(CircleShape).padding(5.dp))
                            } else {
                                Canvas(Modifier.fillMaxSize().then(if (lit) Modifier.border(4.dp, gold, CircleShape) else Modifier)) {
                                    val glow = .83f + .17f * sin(3 * drift() + 2 * index)
                                    drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = glow), Color.Transparent),
                                        radius = size.minDimension / 2))
                                    drawStar(center, size.minDimension * (if (lit) .44f else .32f) * glow, 1f)
                                    drawCircle(Color.White, size.minDimension * .08f * glow)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CreationRound.TwilightDetails(reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
    val gift = selectedGift
    val count = "גיליתם ${discoveries.size} מתוך ${gifts.size}"
    val replay = if (gift == null) Modifier else Modifier.clickable(
        enabled = reader.soundOn, role = Role.Button, onClickLabel = "הקראה חוזרת",
    ) { reader.readPrompt(gift.name, listOf(gift.detail)) }
    Row(Modifier.widthIn(max = 640.dp).fillMaxWidth().height(114.dp).testTag("twilight-detail")
        .clip(duskPanel).background(Color(0xFFFFF1D4)).border(1.dp, Color(0xFFECC584), duskPanel)
        .then(replay).padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically) {
        if (gift != null) Image(painterResource(gift.art), null, Modifier.size(80.dp))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(count, color = Teal, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            if (gift == null) {
                Text("געו באורות המנצנצים", color = Ink, fontFamily = Heading, fontWeight = FontWeight.Bold,
                    fontSize = 23.sp, textAlign = TextAlign.Center)
            } else {
                TwilightLine(gift.name, reader, Modifier.height(33.dp), heading = true)
                TwilightLine(gift.detail, reader, Modifier.height(54.dp))
            }
        }
        if (gift != null && reader.soundOn) SpeakerIcon()
    }
    if (!allFound) return

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < 576.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                twilightAdditions.forEachIndexed { i, line ->
                    Opinion(i, line, reader, Modifier.fillMaxWidth().height(72.dp))
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                twilightAdditions.forEachIndexed { i, line ->
                    Opinion(i, line, reader, Modifier.weight(1f).height(84.dp))
                }
            }
        }
    }
    val ring = if (hint?.visible == true) Modifier.border(4.dp, gold, duskPanel) else Modifier
    Pressable(Modifier.widthIn(max = 320.dp).fillMaxWidth().then(ring), Teal, Ink, tag = "twilight-finish",
        onClick = { finishTwilight()?.let(answer) }) {
        Text("לקראת שבת", Modifier.fillMaxWidth().padding(vertical = 12.dp), color = Color.White,
            fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 20.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Opinion(index: Int, line: Reading, reader: BoardReader<Reading>, modifier: Modifier) {
    Row(modifier.testTag("twilight-opinion-$index").clip(duskPanel).background(Color(0xFFE9E8FB))
        .clickable(enabled = reader.soundOn, role = Role.Button, onClickLabel = "הקראה") {
            reader.readPrompt(line, emptyList())
        }.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (reader.soundOn) SpeakerIcon()
        TwilightLine(line, reader, Modifier.weight(1f))
    }
}

@Composable
private fun TwilightLine(line: Reading, reader: BoardReader<Reading>, modifier: Modifier, heading: Boolean = false) {
    ReadAlongText(readAlong(line.text, reader.highlightFor(line)), modifier,
        autoSize = TextAutoSize.StepBased(11.sp, if (heading) 25.sp else 19.sp, .5.sp),
        maxLines = if (heading) 1 else 3,
        style = TextStyle(color = Ink, fontFamily = Body, textAlign = TextAlign.Center,
            fontWeight = if (heading) FontWeight.Bold else FontWeight.SemiBold))
}
