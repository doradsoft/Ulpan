package com.doradsoft.ulpan.compass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.Body
import com.doradsoft.ulpan.Ink
import com.doradsoft.ulpan.Paper
import com.doradsoft.ulpan.Teal
import com.doradsoft.ulpan.wordLines

internal enum class CardStyle(val background: Color, val edge: Color, val ink: Color = Ink) {
    LOOSE(Color.White, Color(0xFFB68038)),
    SELECTED(Color(0xFFFFE39A), Ink),
    GIVEN(Color(0xFFD9F1F4), Ink),
    PLACED(Teal, Ink, Color.White),
    HINT(Color(0xFFFFDB83), Color(0xFF926015)),
    EMPTY(Paper, Color(0xFF946D3E), Color(0xFF735323)),
    ERROR(Color(0xFFFFE8DF), Color(0xFFAB3822), Color(0xFFAB3822)),
}

@Composable
internal fun DirectionCard(text: String, style: CardStyle, modifier: Modifier) {
    val shape = RoundedCornerShape(13.dp)
    val loose = style == CardStyle.LOOSE || style == CardStyle.SELECTED
    Box(modifier.background(style.edge, shape).padding(bottom = if (loose) 4.dp else 0.dp)
        .background(style.background, shape).border(if (loose) 2.dp else 1.dp, style.edge, shape)
        .padding(3.dp), contentAlignment = Alignment.Center) {
        BasicText(text, maxLines = wordLines(text), autoSize = TextAutoSize.StepBased(10.sp, 25.sp, .5.sp),
            style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, color = style.ink,
                textAlign = TextAlign.Center))
    }
}

@Composable
internal fun CompassFace(north: Int, divisions: Int, northPosition: String, modifier: Modifier) {
    Canvas(modifier.semantics { contentDescription = "החוד האדום $northPosition" }) {
        val d = size.minDimension
        val gold = Color(0xFFE7AD4E)
        drawCircle(Ink, .497f * d)
        drawCircle(gold, .487f * d)
        drawCircle(Teal, .477f * d)
        drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFFFE8BD)), radius = .46f * d), .45f * d)
        repeat(72) { i ->
            rotate(i * 5f) {
                val major = i % 9 == 0
                drawLine(if (major) Ink else Color(0xFFAE8651),
                    center - Offset(0f, .44f * d), center - Offset(0f, (if (major) .40f else .422f) * d),
                    strokeWidth = d * if (major) .007f else .003f)
            }
        }
        fun point(length: Float, halfWidth: Float, left: Color, right: Color) {
            for (side in listOf(-1, 1)) {
                drawPath(Path().apply {
                    moveTo(center.x, center.y - length * d)
                    lineTo(center.x + side * d * halfWidth, center.y)
                    lineTo(center.x, center.y)
                    close()
                }, if (side < 0) left else right)
            }
        }
        repeat(divisions) { i ->
            if ((i * 8 / divisions - north) % 4 == 0) return@repeat
            rotate(i * 360f / divisions) {
                point(.21f, .035f, gold, Color(0xFFC88827))
            }
        }
        rotate(45f * north) {
            rotate(180f) { point(.187f, .045f, Color(0xFF294B72), Color(0xFF406E99)) }
            point(.207f, .046f, Color(0xFFFE4928), Color(0xFFB71F16))
        }
        drawCircle(Ink, d * .042f)
        drawCircle(gold, d * .032f)
        drawCircle(Paper, d * .012f, center - Offset(.008f, .008f) * d)
    }
}
