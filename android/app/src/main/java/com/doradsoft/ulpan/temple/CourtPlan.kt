package com.doradsoft.ulpan.temple

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*

private val stone = Color(0xFFBC9158)
private val ivory = Color(0xFFFFF5DB)
private val brown = Color(0xFF75471F)

// A teaching diagram. The order on each wall is significant, distances are illustrative.
internal fun CourtGate.position(): Offset {
    val gates = byWall.getValue(wall)
    val fraction = (gates.indexOf(this) + 0.5f) / gates.size
    return when (wall) {
        Wall.NORTH -> Offset(106f + fraction * 508f, 72f)
        Wall.SOUTH -> Offset(106f + fraction * 508f, 378f)
        Wall.EAST -> Offset(614f, 72f + fraction * 306f)
        Wall.WEST -> Offset(106f, 72f + fraction * 306f)
    }
}

@Composable
internal fun CourtPlan(round: TempleRound, jump: (CourtGate) -> Unit, modifier: Modifier) {
    Box(modifier.clip(RoundedCornerShape(22.dp)).background(Color(0xFFF9EBD0))
        .border(1.dp, Color(0xFFE1D1B6), RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
        BoxWithConstraints(Modifier.aspectRatio(720f / 450f).testTag("court-${round.gate.name}")) {
            val w = maxWidth
            val h = maxHeight
            Canvas(Modifier.fillMaxSize()) {
                withTransform({ scale(size.width / 720f, size.height / 450f, Offset.Zero) }) {
                    drawCourtyard()
                }
            }
            Wall.entries.forEach { wall ->
                val edge = when (wall) {
                    Wall.NORTH -> Alignment.TopCenter
                    Wall.SOUTH -> Alignment.BottomCenter
                    Wall.WEST -> Alignment.CenterEnd
                    Wall.EAST -> Alignment.CenterStart
                }
                Text(wall.title, Modifier.align(edge).padding(horizontal = 2.dp),
                    color = brown, fontWeight = FontWeight.Bold, fontFamily = Body,
                    fontSize = if (w < 380.dp) 13.sp else 18.sp)
            }
            val hit = (h * 0.225f).coerceAtMost(68.dp)
            for (gate in CourtGate.entries) {
                val position = gate.position()
                val step = round.order.indexOf(gate)
                val active = round.gate == gate
                val done = gate in round.completed
                val positionInWall = byWall.getValue(gate.wall).indexOf(gate) + 1
                Box(Modifier.align(Alignment.TopEnd)
                    .absoluteOffset(w * (position.x / 720f) - hit / 2, h * (position.y / 450f) - hit / 2)
                    .size(hit).clip(CircleShape).testTag("arch-${gate.name}")
                    .clickable(role = Role.Button) { jump(gate) }
                    .semantics {
                        contentDescription = "שער ${step + 1}, ${gate.wall.title}, מספר $positionInWall ${gate.wall.direction}"
                        selected = active
                        stateDescription = if (done) "הושלם" else "טרם הושלם"
                    }, contentAlignment = Alignment.Center) {
                    val marker = if (active) Modifier.fillMaxSize(0.98f)
                        .background(Color(0xFFFFD573), CircleShape).border(3.dp, Color(0xFFAD391E), CircleShape)
                    else if (done) Modifier.fillMaxSize(0.78f).background(Teal, CircleShape)
                    else Modifier.fillMaxSize(if (gate.extra) 0.56f else 0.72f)
                    Box(marker, contentAlignment = Alignment.Center) {
                        if (done) {
                            Text("✓", color = if (active) Ink else Color.White,
                                fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Canvas(Modifier.fillMaxSize(if (active) 0.62f else 1f)) {
                                withTransform({ scale(size.width / 48f, size.height / 48f, Offset.Zero) }) {
                                    drawGateway(if (active) Color(0xFFAF3418) else Teal)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun DrawScope.drawGateway(door: Color) {
    drawRect(brown, Offset(4f, 6f), Size(40f, 39f))
    drawRect(ivory, Offset(7f, 7f), Size(34f, 35f))
    drawRect(brown, Offset(1f, 2f), Size(46f, 8f))
    drawRect(Color(0xFFFFD37D), Offset(3f, 3f), Size(42f, 4f))
    drawRect(door, Offset(13f, 14f), Size(22f, 29f))
    drawLine(ivory, Offset(24f, 14f), Offset(24f, 43f), 1.6f)
    for (x in listOf(20f, 28f)) drawCircle(ivory, 1.5f, Offset(x, 30f))
}

internal fun DrawScope.drawCourtyard() {
    drawRect(Color(0xFFD5B884), Offset(93f, 65f), Size(542f, 341f))
    drawRect(ivory, Offset(104f, 72f), Size(510f, 306f))
    for (i in 1..16) {
        val x = 104f + i * 30f
        drawLine(Color(0xFFEEDDBF), Offset(x, 72f), Offset(x, 380f), 1f)
    }
    for (i in 1..9) {
        val y = 72f + i * 30f
        drawLine(Color(0xFFEEDDBF), Offset(104f, y), Offset(614f, y), 1f)
    }
    for (y in listOf(72f, 378f)) {
        for (i in 0..16) {
            val x = 95f + i * 31f
            drawRect(stone, Offset(x, y - 12f), Size(31f, 32f))
            drawRect(Color(0xFFF6DAA0), Offset(x + 1f, y - 11f), Size(29f, 21f))
            drawRect(ivory, Offset(x + 1f, y - 11f), Size(29f, 3f))
        }
    }
    for (x in listOf(106f, 614f)) {
        for (i in 0..10) {
            val y = 59f + i * 30f
            drawRect(stone, Offset(x - 12f, y), Size(26f, 30f))
            drawRect(Color(0xFFF6DAA0), Offset(x - 11f, y + 1f), Size(23f, 28f))
        }
    }

    // The sanctuary is on the west, with the broad entrance hall facing the altar on the east.
    fun block(x: Float, y: Float, w: Float, h: Float, fill: Color) {
        drawRect(Color(0x25000000), Offset(x + 9f, y + 10f), Size(w, h))
        drawRect(stone, Offset(x, y), Size(w, h))
        drawRect(fill, Offset(x + 3f, y + 3f), Size(w - 6f, h - 8f))
    }
    for (i in 0..6) {
        drawRect(if (i % 2 == 0) ivory else Color(0xFFE1BD80),
            Offset(369f + 5f * i, 155f), Size(5f, 140f))
    }
    block(169f, 148f, 182f, 154f, Color(0xFFFFEABB))
    block(185f, 165f, 149f, 120f, Color(0xFFFFF9E9))
    block(313f, 121f, 60f, 208f, Color(0xFFFFF9E9))
    drawRect(Brush.horizontalGradient(listOf(stone, Color(0xFFFFD965), brown), 355f, 382f),
        Offset(355f, 190f), Size(26f, 70f))
    for (y in listOf(138f, 158f, 178f, 272f, 292f, 312f)) {
        drawCircle(stone, 7f, Offset(360f, y))
        drawCircle(ivory, 5f, Offset(359f, y - 2f))
    }
    block(466f, 255f, 35f, 76f, Color(0xFFF4DFC2))
    block(444f, 185f, 80f, 80f, Color(0xFFF4DFC2))
    block(452f, 193f, 64f, 64f, Color(0xFFEBC98B))
    for (x in listOf(455f, 513f)) for (y in listOf(195f, 253f)) drawCircle(ivory, 5f, Offset(x, y))
    drawPath(Path().apply {
        moveTo(472f, 235f)
        quadraticTo(461f, 223f, 484f, 201f)
        quadraticTo(484f, 215f, 493f, 213f)
        quadraticTo(515f, 241f, 482f, 243f)
        close()
    }, Color(0xFFB84821))
    drawCircle(Color(0xFFFFD05B), 7f, Offset(484f, 233f))
}
