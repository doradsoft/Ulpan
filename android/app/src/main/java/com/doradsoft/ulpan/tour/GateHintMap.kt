package com.doradsoft.ulpan.tour

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.Body
import com.doradsoft.ulpan.Paper
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.Teal
import com.doradsoft.ulpan.gates.Gate

// Left to right in the photograph, so no leader crosses another one.
private val upper = listOf(Gate.NEW, Gate.DAMASCUS, Gate.FLOWERS, Gate.LIONS)
private val lower = listOf(Gate.JAFFA, Gate.ZION, Gate.DUNG, Gate.MERCY)

@Composable
internal fun GateHintMap(tour: Tour, modifier: Modifier = Modifier) {
    val photo = ImageBitmap.imageResource(R.drawable.jerusalem_walls)
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val narrow = maxWidth < 480.dp
        val height = minOf(maxHeight, maxWidth * 0.74f, maxWidth * 0.38f + 116.dp)
        val band = minOf(height * 0.22f, if (narrow) 60.dp else 52.dp)
        // Reserve room for the outermost pins even when the dialog is short and wide.
        val width = minOf(maxWidth, (height - band * 2) * 3.1f)
        Box(Modifier.size(width, height).clip(RoundedCornerShape(16.dp))) {
            // Only the leaders extend past the photo, ending underneath the two rows of names.
            Canvas(Modifier.matchParentSize().padding(vertical = band).testTag("hint-photo")) {
                val frame = MapFrame(size)
                clipRect {
                    withTransform({
                        translate(frame.origin.x, frame.origin.y)
                        scale(frame.scale, frame.scale, pivot = Offset.Zero)
                    }) {
                        drawImage(photo, dstSize = IntSize(1180, 724))
                    }
                    drawRect(Color(0x280F211C))
                }

                fun leaders(gates: List<Gate>, y: Float) {
                    gates.forEachIndexed { i, gate ->
                        val label = Offset(size.width * (i + 0.5f) / gates.size, y)
                        val point = frame.origin + gate.mapPoint * frame.scale
                        drawLine(Paper, label, point, 4.dp.toPx())
                        drawLine(if (gate == tour.gate) pin else Teal, label, point, 2.dp.toPx())
                    }
                }
                leaders(upper, -band.toPx() / 2f)
                leaders(lower, size.height + band.toPx() / 2f)
                withTransform({
                    translate(frame.origin.x, frame.origin.y)
                    scale(frame.scale, frame.scale, pivot = Offset.Zero)
                }) {
                    for (gate in tour.route) {
                        if (gate == tour.gate) continue
                        drawCircle(Paper, 18f, gate.mapPoint)
                        drawCircle(Teal, 13f, gate.mapPoint)
                    }
                    drawPin(tour.gate.mapPoint, tour.gate.photoAngle, 19f)
                }
            }

            val row = Modifier.fillMaxWidth().height(band)
            HintLabels(upper, tour.gate, row.align(Alignment.TopCenter))
            HintLabels(lower, tour.gate, row.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun HintLabels(gates: List<Gate>, current: Gate, modifier: Modifier) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val shape = RoundedCornerShape(10.dp)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        for (gate in if (rtl) gates.asReversed() else gates) {
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.widthIn(max = 184.dp).fillMaxWidth().fillMaxHeight(0.8f)
                        .padding(horizontal = 3.dp)
                        .background(if (gate == current) pin else Teal, shape)
                        .border(1.5.dp, Paper, shape)
                        .semantics(mergeDescendants = true) { selected = gate == current }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        gate.label,
                        style = TextStyle(color = Color.White, fontFamily = Body,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                        maxLines = 2,
                        autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 20.sp),
                    )
                }
            }
        }
    }
}
