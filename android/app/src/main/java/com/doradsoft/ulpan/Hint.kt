package com.doradsoft.ulpan

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun HintButton(modifier: Modifier = Modifier, open: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(modifier.heightIn(min = 48.dp).testTag("hint").clip(shape)
        .background(Color(0xFFFFE9B5)).border(1.dp, Color(0xFFDFB464), shape)
        .clickable(role = Role.Button, onClickLabel = "הצגת כל שמות השערים", onClick = open)
        .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Canvas(Modifier.size(19.dp)) {
            val u = size.width / 20f
            drawCircle(Ink, 6.2f * u, Offset(10f * u, 7.5f * u), style = Stroke(2f * u))
            for (y in listOf(15.7f, 18.5f)) {
                drawLine(Ink, Offset(8f * u, y * u), Offset(12f * u, y * u), 2f * u, StrokeCap.Round)
            }
        }
        Text("רמז", fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink)
    }
}
