package com.doradsoft.ulpan.refuge

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.Body
import com.doradsoft.ulpan.Paper

// Hand-drawn landforms share the pins' north-up coordinate system. No map service is required.
@Composable
internal fun RefugeMap(modifier: Modifier) {
    val frame = RoundedCornerShape(22.dp)
    BoxWithConstraints(modifier.clip(frame).border(2.dp, Color(0xFFAB8A55), frame),
        contentAlignment = AbsoluteAlignment.TopLeft) {
        Canvas(Modifier.fillMaxSize()) {
            scale(size.width / 1000, size.height / 1200, Offset.Zero) {
                terrain()
                coast()
                jordan()
                details()
            }
        }

        @Composable
        fun label(text: String, x: Int, y: Int, width: Int, onSea: Boolean = false) {
            BasicText(text, Modifier.absoluteOffset(maxWidth * (x / 1000f), maxHeight * (y / 1200f))
                .width(maxWidth * (width / 1000f)).height(maxHeight * .064f),
                maxLines = 1, autoSize = TextAutoSize.StepBased(8.sp, 20.sp, .5.sp),
                style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, color = if (onSea) Paper else Color(0xFF154B61)))
        }
        label("צ", 72, 12, 72, true)
        label("הים הגדול", 28, 232, 214, true)
        label("כנרת", 411, 320, 134)
        label("הירדן", 589, 659, 138)
        label("ים המלח", 578, 987, 186)
    }
}

private fun polygon(vararg points: Int) = Path().apply {
    moveTo(points[0].toFloat(), points[1].toFloat())
    for (i in 2 until points.size step 2) lineTo(points[i].toFloat(), points[i + 1].toFloat())
    close()
}

private fun DrawScope.terrain() {
    drawRect(Brush.verticalGradient(
        0f to Color(0xFFB0D190), .34f to Color(0xFFDFE4A4),
        .68f to Color(0xFFF6D492), 1f to Color(0xFFECAD6F), endY = 1200f), size = Size(1000f, 1200f))
    // The slopes of the two highlands frame the valley.
    drawPath(Path().apply {
        moveTo(611f, 0f)
        cubicTo(525f, 165f, 437f, 131f, 320f, 400f)
        cubicTo(269f, 596f, 332f, 715f, 194f, 945f)
        cubicTo(339f, 1070f, 471f, 912f, 481f, 694f)
        cubicTo(520f, 538f, 499f, 419f, 571f, 252f)
        close()
    }, Brush.verticalGradient(listOf(Color(0xFF75AD75), Color(0xFFACC379), Color(0xFFDEAA67)), endY = 1000f))
    drawPath(Path().apply {
        moveTo(750f, 0f)
        cubicTo(600f, 210f, 656f, 460f, 611f, 670f)
        cubicTo(617f, 801f, 671f, 936f, 589f, 1200f)
        lineTo(1000f, 1200f); lineTo(1000f, 0f)
        close()
    }, Brush.verticalGradient(listOf(Color(0xFF84BC80), Color(0xFFE3C57A), Color(0xFFCE8957)), endY = 1200f))
    for (i in 0..5) {
        val y = 945f + i * 53
        drawPath(Path().apply {
            moveTo(26f, y)
            cubicTo(161f, y - 95, 212f, y + 135, 420f, y + 26)
        }, Color(0x38FFF5BF), style = Stroke(12f, cap = StrokeCap.Round))
    }
}

private val lakeBlue = Color(0xFF2793AB)

private fun DrawScope.coast() {
    val ocean = Path().apply {
        moveTo(468f, -30f)
        cubicTo(386f, 132f, 337f, 220f, 341f, 305f)
        cubicTo(336f, 340f, 301f, 335f, 286f, 323f)
        cubicTo(277f, 449f, 235f, 531f, 202f, 659f)
        cubicTo(163f, 774f, 96f, 924f, -30f, 1089f)
        lineTo(-30f, -30f)
        close()
    }
    drawPath(ocean, Color(0xFFFCE7AE), style = Stroke(32f))
    drawPath(ocean, Brush.horizontalGradient(listOf(Color(0xFF287691), Color(0xFF63C7CF)), endX = 390f))
    drawPath(ocean, Color(0xFFDCF8E9), style = Stroke(7f))
    clipPath(ocean) {
        for (i in 0..19) for (j in 0..3) {
            val x = -45f + 130 * j + (i % 2) * 62
            val y = 42f + i * 57
            drawPath(Path().apply {
                moveTo(x, y)
                relativeCubicTo(28f, -15f, 54f, 17f, 76f, 0f)
            }, Color(0x408BE9E5), style = Stroke(4f, cap = StrokeCap.Round))
        }
    }
    val compass = Offset(108f, 139f)
    drawCircle(Color(0x990D495C), 54f, compass)
    drawCircle(Color(0xFFFAE3A8), 48f, compass, style = Stroke(2.6f))
    repeat(4) {
        rotate(90f * it, compass) {
            drawPath(polygon(108, 76, 108, 139, 93, 124), Paper)
            drawPath(polygon(108, 76, 108, 139, 123, 124), Color(0xFFF9BE57))
        }
    }
    drawCircle(Color(0xFFC45431), 11f, compass)
    // A sailboat sits offshore, well clear of every active city marker.
    drawLine(Color(0xFF65412F), Offset(128f, 374f), Offset(128f, 523f), 6f)
    drawPath(polygon(63, 506, 203, 506, 177, 533, 94, 533), Color(0xFF875635))
    drawPath(polygon(133, 392, 133, 492, 195, 492), Paper)
    drawPath(polygon(121, 419, 68, 493, 121, 493), Color(0xFFFFC34A))
    drawPath(polygon(129, 373, 80, 383, 129, 394), Color(0xFFE75A32))
    drawLine(Paper, Offset(82f, 535f), Offset(193f, 535f), 5f, StrokeCap.Round)
}

private fun DrawScope.jordan() {
    val river = Path().apply {
        moveTo(628f, 0f)
        cubicTo(635f, 38f, 560f, 82f, 602f, 154f)
        cubicTo(607f, 200f, 572f, 227f, 581f, 287f)
        cubicTo(581f, 345f, 522f, 459f, 582f, 512f)
        cubicTo(601f, 551f, 520f, 599f, 561f, 630f)
        cubicTo(590f, 677f, 501f, 709f, 547f, 751f)
        cubicTo(580f, 793f, 531f, 806f, 550f, 851f)
    }
    drawPath(river, Color(0x838AB876), style = Stroke(47f))
    drawPath(river, Color(0xFFE9F6C8), style = Stroke(17f))
    drawPath(river, lakeBlue, style = Stroke(10f))
    drawPath(river, Color(0xFF82DFDF), style = Stroke(3f))
    val kinneret = Path().apply {
        moveTo(582f, 403f)
        cubicTo(557f, 392f, 542f, 344f, 569f, 316f)
        cubicTo(598f, 300f, 626f, 338f, 610f, 361f)
        close()
    }
    val deadSea = Path().apply {
        moveTo(544f, 816f)
        cubicTo(599f, 824f, 581f, 868f, 566f, 920f)
        cubicTo(544f, 976f, 537f, 993f, 507f, 1009f)
        cubicTo(503f, 1023f, 537f, 1005f, 523f, 1064f)
        cubicTo(490f, 1148f, 429f, 1107f, 456f, 1023f)
        cubicTo(502f, 949f, 477f, 848f, 544f, 816f)
    }
    for (lake in listOf(kinneret, deadSea)) {
        drawPath(lake, Color(0xFFFFE7B2), style = Stroke(11f))
        drawPath(lake, lakeBlue)
        drawPath(lake, Color(0xFF70D4CF), style = Stroke(6f))
    }
}

private fun DrawScope.details() {
    fun mountain(x: Int, y: Int, r: Int, snow: Boolean = false) {
        drawPath(polygon(x - r, y, x, y - r, x + r, y), Color(0xFFC08048))
        drawPath(polygon(x - r, y, x, y - r, x - r / 6, y), Color(0xFFF1BA72))
        if (snow) drawPath(polygon(x - r / 2, y - r / 2, x, y - r, x + r / 2, y - r / 2,
            x + r / 5, y - r * 3 / 5, x, y - r / 3, x - r / 5, y - r * 3 / 5), Paper)
    }
    fun grove(x: Float, y: Float) {
        repeat(3) { i ->
            val foot = Offset(x + i * 32, y + if (i == 1) 18 else 0)
            drawLine(Color(0xFF895632), foot, foot - Offset(0f, 27f), 7f)
            drawCircle(Color(0xFF478162), 24f, foot - Offset(0f, 38f))
            drawCircle(Color(0xFF7FAB57), 17f, foot - Offset(6f, 44f))
        }
    }
    mountain(778, 143, 75)
    mountain(708, 131, 98, true)
    mountain(654, 148, 56)
    mountain(381, 295, 38)
    mountain(428, 303, 47)
    mountain(370, 825, 71)
    mountain(428, 827, 39)
    mountain(790, 1146, 76)
    mountain(880, 1155, 61)
    grove(359f, 502f)
    grove(800f, 436f)
    grove(818f, 746f)
    grove(215f, 777f)
}
