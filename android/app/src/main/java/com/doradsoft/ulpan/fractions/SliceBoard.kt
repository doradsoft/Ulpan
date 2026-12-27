package com.doradsoft.ulpan.fractions

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import kotlin.math.roundToInt

@Composable
internal fun SliceBoard(
    part: Fraction,
    solved: Boolean,
    answer: (Boolean) -> Unit,
    baseAngle: Float = -90f,
    flavor: Int = 0,
) {
    var cake by rememberSaveable(part.key) { mutableStateOf(SliceCake(part.denominator)) }
    OnRest(cake.filled, !solved && cake.matches(part)) { answer(true) }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val stage = @Composable { modifier: Modifier ->
            SliceStage(cake, solved, baseAngle, flavor, modifier) { cake = it }
        }
        val status = @Composable { modifier: Modifier ->
            Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                FractionDigits(part, Modifier.size(48.dp, 62.dp).background(Color(0xFFFFE4A8), RoundedCornerShape(14.dp))
                    .testTag("slice-target-${part.key}").padding(4.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    val style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink)
                    val size = TextAutoSize.StepBased(10.sp, 19.sp, .5.sp)
                    BasicText("בתבנית", style = style, maxLines = 1, autoSize = size)
                    BasicText("${cake.filled.size} מתוך ${cake.total}",
                        Modifier.testTag("slice-count").semantics { liveRegion = LiveRegionMode.Polite },
                        style = style.copy(color = Teal), maxLines = 1, autoSize = size)
                }
                val undo = !solved && cake.filled.isNotEmpty()
                Box(Modifier.size(48.dp).testTag("slice-undo").clip(CircleShape)
                    .background(if (undo) Color(0xFFFFDFD2) else Color(0xFFE5E6DE))
                    .semantics { contentDescription = "החזרת הפרוסה האחרונה" }
                    .clickable(enabled = undo, role = Role.Button) { cake = cake.undo() },
                    contentAlignment = Alignment.Center) {
                    Text("−", fontFamily = Body, fontSize = 30.sp, fontWeight = FontWeight.Bold,
                        color = if (undo) Color(0xFF9B341A) else Color(0xFF808881))
                }
            }
        }
        val check = @Composable { modifier: Modifier ->
            val enabled = !solved && cake.filled.isNotEmpty()
            Pressable(modifier, if (enabled) Teal else Color(0xFFDFEAE3),
                if (enabled) Ink else Color(0xFFADC8BB), enabled, "slice-check",
                onClick = { answer(cake.matches(part)) }) {
                Text(if (solved) "מוכן!" else "בדיקה", Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    color = if (enabled) Color.White else Ink, textAlign = TextAlign.Center,
                    fontFamily = Body, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (maxWidth >= 540.dp && maxWidth > maxHeight * 1.45f) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                stage(Modifier.weight(1f).fillMaxHeight())
                Column(Modifier.width((this@BoxWithConstraints.maxWidth * .32f).coerceIn(186.dp, 235.dp)),
                    verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    status(Modifier.fillMaxWidth())
                    check(Modifier.fillMaxWidth())
                }
            }
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                stage(Modifier.weight(1f).fillMaxWidth())
                Row(Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    status(Modifier.weight(1f))
                    check(Modifier.width(88.dp))
                }
            }
        }
    }
}

@Composable
private fun SliceStage(
    cake: SliceCake,
    solved: Boolean,
    baseAngle: Float,
    flavor: Int,
    modifier: Modifier,
    update: (SliceCake) -> Unit,
) {
    BoxWithConstraints(modifier, contentAlignment = AbsoluteAlignment.TopLeft) {
        val layout = remember(constraints, cake.total, baseAngle) {
            SliceLayout(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), cake.total, baseAngle)
        }
        var drag by remember(layout, solved) { mutableStateOf<Offset?>(null) }
        val preview = drag?.let(layout::slotAt)?.takeUnless { it in cake.filled }
        val available = cake.remaining - if (drag == null) 0 else 1
        val density = LocalDensity.current
        fun area(rect: Rect) = with(density) {
            Modifier.absoluteOffset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
                .size(rect.width.toDp(), rect.height.toDp())
        }
        Box(Modifier.fillMaxSize().pointerInput(layout, cake, solved) {
            if (solved) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val fromHeap = layout.heap.contains(down.position) && cake.remaining > 0
                val tapped = layout.slotAt(down.position)
                if (!fromHeap && tapped == null) return@awaitEachGesture
                try {
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes
                            .firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed) break
                        if (drag != null || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                            // A stationary tray press belongs to clickable (also keyboard and TalkBack).
                            if (!fromHeap) break
                            change.consume()
                            drag = change.position
                        }
                        if (change.pressed) continue
                        if (drag != null) update(cake.place(layout.slotAt(change.position)))
                        else if (tapped != null) update(cake.toggle(tapped))
                        break
                    }
                } finally {
                    drag = null
                }
            }
        }, contentAlignment = AbsoluteAlignment.TopLeft) {
            Canvas(area(layout.plate).testTag("slice-mold").semantics {
                contentDescription = "תבנית מחולקת ל־${cake.total} חלקים שווים"
                stateDescription = "${cake.filled.size} מתוך ${cake.total}"
            }) { drawMold(layout, cake, preview, flavor) }

            val shape = RoundedCornerShape(20.dp)
            Column(area(layout.heap).testTag("slice-heap").clip(shape)
                .background(Color(0xFFFFEAC2)).border(2.dp, Color(0xFFE5BC74), shape)
                .clickable(enabled = !solved && cake.remaining > 0, role = Role.Button,
                    onClickLabel = "הוספת פרוסה לתבנית") { update(cake.addNext()) }
                .padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.weight(1f).fillMaxWidth()) { drawHeap(available, layout.sweep, flavor) }
                BasicText(when {
                    solved -> "כל הכבוד!"
                    available == 0 -> "הערמה ריקה"
                    else -> "גררו פרוסה"
                }, maxLines = 1, autoSize = TextAutoSize.StepBased(10.sp, 21.sp, .5.sp),
                    style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = Ink))
            }
            drag?.takeIf { preview == null }?.let { position ->
                Canvas(Modifier.fillMaxSize().testTag("moving-slice")) {
                    drawLooseSlice(position, layout.scale, layout.sweep, flavor)
                }
            }
        }
    }
}
