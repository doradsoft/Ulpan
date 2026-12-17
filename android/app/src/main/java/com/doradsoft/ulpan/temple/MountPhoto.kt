package com.doradsoft.ulpan.temple

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R


@Composable
internal fun MountPhoto(modifier: Modifier, open: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(18.dp)).testTag("aerial-preview").clickable(onClick = open)) {
        Image(painterResource(R.drawable.temple_mount), null,
            Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Text("הר הבית במבט מדרום  ⤢", Modifier.align(Alignment.BottomStart)
            .background(Ink.copy(alpha = 0.9f), RoundedCornerShape(topEnd = 14.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp), color = Color.White,
            fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
internal fun PhotoDialog(close: () -> Unit) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.padding(12.dp).widthIn(max = 1040.dp).fillMaxWidth()
            .background(Paper, RoundedCornerShape(24.dp)).padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("הר הבית במבט מדרום", Modifier.weight(1f), fontFamily = Heading,
                    fontWeight = FontWeight.Bold, color = Ink, fontSize = 22.sp)
                TextButton(onClick = close) {
                    Text("סגירה", fontFamily = Body, fontWeight = FontWeight.Bold, color = Teal, fontSize = 17.sp)
                }
            }
            Box(Modifier.weight(1f, fill = false).fillMaxWidth(), contentAlignment = Alignment.Center) {
                AerialView(R.drawable.temple_mount, "הר הבית במבט מדרום", "temple-aerial")
            }
            Text("הקישו פעמיים להגדלה וגררו כדי להתבונן מקרוב\nAndrew Shiva / Wikipedia · 2013",
                Modifier.padding(top = 10.dp), fontFamily = Body, color = Ink,
                textAlign = TextAlign.Center, fontSize = 16.sp)
        }
    }
}
