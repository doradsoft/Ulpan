package com.doradsoft.ulpan

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.IconButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal class TimedHint(val durationMillis: Long) {
    var visible by mutableStateOf(false)
        private set
    fun toggle() { visible = !visible }
    fun dismiss() { visible = false }
}

@Composable
internal fun HintButton(visible: Boolean, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled,
        modifier = Modifier.size(48.dp).testTag("hint").semantics {
            stateDescription = if (visible) "רמז מוצג" else "רמז מוסתר"
        }) {
        Column(Modifier.size(42.dp).alpha(if (enabled) 1f else .45f)
            .background(if (visible) Teal else Color(0xFFFFE9B5), CircleShape),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            val ink = if (visible) Color.White else Ink
            Canvas(Modifier.size(19.dp)) {
                val u = size.width / 20f
                drawCircle(ink, 6.2f * u, Offset(10f * u, 7.5f * u), style = Stroke(2f * u))
                for (y in listOf(15.7f, 18.5f)) {
                    drawLine(ink, Offset(8f * u, y * u), Offset(12f * u, y * u), 2f * u, StrokeCap.Round)
                }
            }
            BasicText("רמז", Modifier.size(32.dp, 17.dp), maxLines = 1,
                autoSize = TextAutoSize.StepBased(8.sp, 15.sp),
                style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, color = ink))
        }
    }
}
