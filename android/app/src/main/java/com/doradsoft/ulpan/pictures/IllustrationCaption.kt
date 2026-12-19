package com.doradsoft.ulpan.pictures

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*

@Composable
internal fun IllustrationCaption(scene: PictureScene) {
    val caption = scene.caption
    var expanded by rememberSaveable(scene) { mutableStateOf(false) }
    if (caption != null && expanded) {
        AlertDialog(
            onDismissRequest = { expanded = false },
            containerColor = Paper,
            title = { Text(scene.story, color = Teal, fontFamily = Heading, fontWeight = FontWeight.Bold) },
            text = {
                Text(caption, Modifier.testTag("full-caption").verticalScroll(rememberScrollState()),
                    color = Ink, fontFamily = FontFamily.Serif, fontSize = 24.sp, lineHeight = 38.sp)
            },
            confirmButton = {
                TextButton(onClick = { expanded = false }) {
                    Text("סגירה", fontFamily = Body, color = Teal, fontSize = 18.sp)
                }
            },
        )
    }
    val open = if (caption == null) Modifier else Modifier.clip(RoundedCornerShape(14.dp))
        .clickable(role = Role.Button, onClickLabel = "הצגת הכיתוב המלא") { expanded = true }
    BoxWithConstraints(Modifier.widthIn(max = 980.dp).fillMaxSize().testTag("illustration-caption").then(open),
        contentAlignment = Alignment.Center) {
        val compact = maxHeight < 80.dp
        val captionSize = if (compact || maxWidth < 480.dp) 18.sp else 21.sp
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Use Android's Hebrew serif face for the cantillation marks in the original captions.
            if (caption != null) Text(caption, color = Ink, textAlign = TextAlign.Center,
                fontFamily = FontFamily.Serif, fontSize = captionSize,
                lineHeight = 27.sp, maxLines = if (compact) 1 else 2, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BasicText(scene.story, Modifier.weight(1f, fill = false), maxLines = 1,
                    autoSize = TextAutoSize.StepBased(11.sp, 17.sp, .5.sp),
                    style = TextStyle(color = Teal, fontFamily = Body, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center))
                if (caption != null) Canvas(Modifier.size(14.dp)) {
                    val line = 1.6.dp.toPx()
                    for (x in listOf(0f, size.width)) for (y in listOf(0f, size.height)) {
                        val corner = Offset(x, y)
                        drawLine(Teal, corner, Offset(x + (center.x - x) * .62f, y), line, StrokeCap.Round)
                        drawLine(Teal, corner, Offset(x, y + (center.y - y) * .62f), line, StrokeCap.Round)
                    }
                }
            }
        }
    }
}
