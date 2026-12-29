package com.doradsoft.ulpan.temple

import android.annotation.SuppressLint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.doradsoft.ulpan.*
import org.json.JSONArray

/** A camera stop in the shared Second Temple reconstruction. Coordinates are from the physical top left. */
internal data class MountStation(
    val id: String, val scene: Int, val walk: Int, val plan: Int, val pin: Offset,
    val clue: String, val source: String,
)

@SuppressLint("DiscouragedApi", "LocalContextResourcesRead")
@Composable
internal fun rememberMountStations(): List<MountStation> {
    val context = LocalContext.current
    return remember(context) {
        val data = JSONArray(context.assets.open("har_habayit.json").bufferedReader().use { it.readText() })
        fun art(stem: String) = context.resources.getIdentifier(stem, "drawable", context.packageName)
        List(data.length()) { index ->
            val place = data.getJSONObject(index)
            MountStation(
                place.getString("id"), art(place.getString("scene")), art(place.optString("walk")),
                art(place.getString("plan")),
                Offset(place.getDouble("x").toFloat(), place.getDouble("y").toFloat()),
                place.getString("clue"), place.getString("source"),
            )
        }
    }
}

/** Enlarge either camera view without changing the selected place or exposing the answer. */
@Composable
internal fun MountView(
    station: MountStation, modifier: Modifier, planOnly: Boolean = false, hovered: Boolean = false,
    pictureModifier: Modifier = Modifier,
) {
    var plan by rememberSaveable(station.id) { mutableStateOf(planOnly) }
    var expanded by rememberSaveable(station.id) { mutableStateOf(false) }
    val art = if (plan) station.plan else station.scene
    val description = if (plan) "מבט מלמעלה עם סימון המקום" else "מבט אל התחנה"
    val shape = RoundedCornerShape(18.dp)
    val frame = remember(station.id) { Animatable(if (plan || station.walk == 0) 16f else 0f) }
    LaunchedEffect(frame) {
        if (frame.value < 16f) frame.animateTo(16f, tween(1050, easing = LinearEasing))
    }

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.weight(1f, fill = false).aspectRatio(16f / 9f).then(pictureModifier).clip(shape)
            .then(if (hovered) Modifier.border(4.dp, Color(0xFFFFC445), shape) else Modifier)
            .testTag(if (plan) "mount-plan" else "mount-scene")
            .clickable(onClickLabel = "הגדלה") { expanded = true }) {
            Image(painterResource(art), description, Modifier.fillMaxSize())
            if (plan) LocationPin(station.pin)
            else if (frame.value < 16f) Approach(station.walk, frame.value)
        }
        Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText("הדמיית בית שני", Modifier.weight(1f).padding(horizontal = 6.dp), maxLines = 1,
                autoSize = TextAutoSize.StepBased(11.sp, 17.sp),
                style = TextStyle(color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold))
            if (!planOnly) TextButton(modifier = Modifier.testTag("mount-toggle"), onClick = { plan = !plan }) {
                Text(if (plan) "תמונה" else "מפה", color = Teal, fontFamily = Body,
                    fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
            TextButton(onClick = { expanded = true }) {
                Text("הגדלה", color = Teal, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        }
    }
    if (expanded) Dialog(onDismissRequest = { expanded = false },
        properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.padding(10.dp).widthIn(max = 1280.dp).fillMaxWidth().background(Paper, shape).padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("הדמיית בית שני", Modifier.weight(1f), color = Ink, fontFamily = Heading,
                    fontSize = 21.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = { expanded = false }) {
                    Text("סגירה", color = Teal, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            }
            Box(Modifier.weight(1f, fill = false).fillMaxWidth(), contentAlignment = Alignment.Center) {
                AerialView(art, description, "mount-zoom") { zoom ->
                    if (plan) LocationPin(station.pin, zoom)
                }
            }
            Text("הקישו פעמיים להגדלה וגררו כדי להתבונן מקרוב\n${station.source}",
                Modifier.padding(top = 6.dp), color = Ink, fontFamily = Body, textAlign = TextAlign.Center,
                fontSize = 16.sp)
        }
    }
}

// Each row in the frame sheet follows the physical camera path, even in a Hebrew layout.
@Composable
private fun Approach(walk: Int, frame: Float) {
    val sheet = ImageBitmap.imageResource(walk)
    val cell = IntSize(sheet.width / 4, sheet.height / 4)
    Canvas(Modifier.fillMaxSize()) {
        val i = frame.toInt()
        drawImage(sheet, srcOffset = IntOffset((i % 4) * cell.width, (i / 4) * cell.height),
            srcSize = cell, dstSize = IntSize(size.width.toInt(), size.height.toInt()),
            alpha = ((16f - frame) / 2f).coerceIn(0f, 1f))
    }
}

@Composable
private fun LocationPin(pin: Offset, zoom: Float = 1f) {
    Canvas(Modifier.fillMaxSize().testTag("mount-pin")) {
        val here = Offset(size.width * pin.x, size.height * pin.y)
        val r = 9.dp.toPx() / zoom
        drawCircle(Color.Black.copy(alpha = .38f), r * 1.4f, here)
        drawCircle(Color.White, r * 1.2f, here)
        drawCircle(Color(0xFFC73216), r, here)
        drawCircle(Color.White, r * .36f, here)
        drawCircle(Color.White, r * 1.7f, here, style = Stroke(1.5.dp.toPx() / zoom))
    }
}
