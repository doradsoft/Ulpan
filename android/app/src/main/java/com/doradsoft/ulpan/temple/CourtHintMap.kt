package com.doradsoft.ulpan.temple

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.Body
import com.doradsoft.ulpan.Ink
import com.doradsoft.ulpan.Teal

private val highlight = Color(0xFFFFD573)
private val activeInk = Color(0xFF862F18)
private val parchment = Color(0xFFF9EBD0)
private const val planFraction = 0.75f

@Composable
internal fun CourtHintMap(round: TempleRound?, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.TopCenter) {
        val scale = LocalDensity.current.fontScale
        // In the study unit the outer page scrolls and the legend follows wall order.
        val wide = round != null && maxWidth >= 690.dp * scale
        val columns = if (maxWidth < 280.dp * scale) 1 else 2
        val limit = if (wide) (maxHeight * 1.65f).coerceIn(690.dp * scale, 1200.dp * scale) else 460.dp
        Column(
            Modifier.widthIn(max = limit).fillMaxWidth()
                .then(if (round != null) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .background(parchment, RoundedCornerShape(18.dp)).padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (wide) HorizontalLabels(Wall.NORTH, round.gate)
            HintDiagram(round, numbered = !wide)
            if (wide) HorizontalLabels(Wall.SOUTH, round.gate)
            else {
                for (walls in Wall.entries.chunked(columns)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (wall in walls) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Direction(wall, Modifier.padding(top = 6.dp), showOrder = round == null)
                                for (gate in byWall.getValue(wall)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        NumberBadge(gate, round)
                                        Spacer(Modifier.width(4.dp))
                                        GateLabel(gate, round?.gate)
                                    }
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
private fun HorizontalLabels(wall: Wall, active: CourtGate) {
    val gates = byWall.getValue(wall)
    // Both walls run west to east, even when the surrounding Row is RTL.
    val ordered = if (LocalLayoutDirection.current == LayoutDirection.Rtl) gates.asReversed() else gates
    Row(Modifier.fillMaxWidth(planFraction * 508f / 720f),
        verticalAlignment = if (wall == Wall.NORTH) Alignment.Bottom else Alignment.Top) {
        for (gate in ordered) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { GateLabel(gate, active) }
        }
    }
}

@Composable
private fun HintDiagram(round: TempleRound?, numbered: Boolean) {
    val active = round?.gate
    val fraction = if (numbered) 1f else planFraction
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(720f / (450f * fraction))) {
        val width = maxWidth * fraction
        val height = maxHeight
        val margin = (maxWidth - width) / 2
        Canvas(Modifier.align(Alignment.Center).fillMaxWidth(fraction).fillMaxHeight()) {
            withTransform({ scale(size.width / 720f, size.height / 450f, Offset.Zero) }) {
                drawCourtyard()
                if (!numbered) {
                    for (gate in CourtGate.entries) {
                        val point = gate.position()
                        val end = when (gate.wall) {
                            Wall.NORTH -> point.copy(y = 4f)
                            Wall.SOUTH -> point.copy(y = 446f)
                            Wall.WEST -> point.copy(x = 4f)
                            Wall.EAST -> point.copy(x = 716f)
                        }
                        val color = if (gate == active) activeInk else Teal
                        drawLine(color, point, end, 2f)
                        if (gate == active) drawCircle(highlight, 36f, point)
                        withTransform({ translate(point.x - 24f, point.y - 24f) }) { drawGateway(color) }
                    }
                }
            }
        }
        if (round == null) {
            // The east marker is centered on the wall. Keep both labels in the margins,
            // even on a small phone or when system text scaling is high.
            val marginLabel = Modifier.width((width * (106f / 720f) - 14.dp).coerceAtLeast(1.dp)).height(20.dp)
            StudyDirection(Wall.WEST, marginLabel.align(AbsoluteAlignment.CenterLeft))
            StudyDirection(Wall.EAST, marginLabel.align(AbsoluteAlignment.CenterRight))
            val topLabel = Modifier.width(width * .28f).height(height * .15f)
            StudyDirection(Wall.NORTH, topLabel.align(Alignment.TopCenter))
            StudyDirection(Wall.SOUTH, topLabel.align(Alignment.BottomCenter))
        } else if (!numbered || width >= 300.dp * LocalDensity.current.fontScale) {
            Direction(Wall.NORTH, Modifier.align(Alignment.TopCenter))
            Direction(Wall.SOUTH, Modifier.align(Alignment.BottomCenter))
        }
        if (numbered) {
            for (gate in CourtGate.entries) {
                val point = gate.position()
                NumberBadge(gate, round, Modifier.align(AbsoluteAlignment.TopLeft)
                    .absoluteOffset(width * (point.x / 720f) - 12.dp, height * (point.y / 450f) - 12.dp))
            }
        } else {
            for (wall in listOf(Wall.WEST, Wall.EAST)) {
                val side = if (wall == Wall.WEST) AbsoluteAlignment.CenterLeft else AbsoluteAlignment.CenterRight
                Column(Modifier.align(side).width(margin).fillMaxHeight(306f / 450f)) {
                    for (gate in byWall.getValue(wall)) {
                        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            GateLabel(gate, active)
                        }
                    }
                }
                Direction(wall, Modifier.align(if (wall == Wall.WEST) AbsoluteAlignment.TopLeft
                    else AbsoluteAlignment.TopRight).width(margin))
            }
        }
    }
}

@Composable
private fun StudyDirection(wall: Wall, modifier: Modifier) {
    BasicText(wall.title, modifier, maxLines = 1,
        autoSize = TextAutoSize.StepBased(6.sp, 15.sp, 0.5.sp),
        style = TextStyle(color = Color(0xFF75471F), fontFamily = Body, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center))
}

@Composable
private fun Direction(wall: Wall, modifier: Modifier, showOrder: Boolean = false) {
    Text(if (showOrder) "${wall.title} · ${wall.direction}" else wall.title, modifier,
        fontSize = 15.sp, lineHeight = 18.sp, textAlign = TextAlign.Center,
        color = Color(0xFF75471F), fontWeight = FontWeight.Bold, fontFamily = Body)
}

@Composable
private fun NumberBadge(gate: CourtGate, round: TempleRound?, modifier: Modifier = Modifier) {
    val current = gate == round?.gate
    val step = (round?.order?.indexOf(gate) ?: gate.ordinal) + 1
    Box(modifier.size(24.dp).background(if (current) highlight else Teal, CircleShape),
        contentAlignment = Alignment.Center) {
        BasicText(step.toString(), maxLines = 1,
            autoSize = TextAutoSize.StepBased(8.sp, 15.sp, 0.5.sp),
            style = TextStyle(color = if (current) activeInk else Color.White,
                fontFamily = Body, fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun GateLabel(gate: CourtGate, active: CourtGate?) {
    val current = gate == active
    Column(
        Modifier.background(if (current) highlight else Color.Transparent, RoundedCornerShape(8.dp))
            .semantics(mergeDescendants = true) { selected = current }
            .padding(horizontal = 3.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(gate.label, color = if (current) activeInk else Ink, fontFamily = Body,
            fontSize = 16.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        gate.alias?.let {
            Text(it.text, color = if (current) activeInk else Teal, fontFamily = Body,
                fontSize = 15.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
        }
    }
}
