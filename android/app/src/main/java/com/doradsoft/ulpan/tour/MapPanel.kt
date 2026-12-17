package com.doradsoft.ulpan.tour

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R
import kotlin.math.roundToInt

internal enum class MapDetail(val title: String) {
    ROUTE("מפת המסלול"), AERIAL("תצלום אוויר"),
}

@Composable
internal fun MapPanel(tour: Tour, progress: Float, modifier: Modifier, open: (MapDetail) -> Unit) {
    BoxWithConstraints(modifier) {
        // On a short, wide phone map give the photo its own space beside the wall.
        val beside = maxWidth > maxHeight * 1.9f
        val previewWidth = if (beside) maxWidth * 0.4f else minOf(120.dp, maxWidth * 0.28f)
        val route = if (beside) Modifier.padding(end = previewWidth) else Modifier
        Box(route.fillMaxSize().testTag("tour-map").semantics {
            contentDescription = "הגדלת מפת הסיור, שער ${tour.index + 1} מתוך ${tour.route.size}"
        }.clickable(role = Role.Button) { open(MapDetail.ROUTE) }) {
            TourMap(tour, progress, Modifier.fillMaxSize())
            Text("⤢", Modifier.align(Alignment.TopStart).padding(8.dp).size(30.dp)
                .background(Paper, CircleShape), color = Teal, fontSize = 21.sp,
                textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
        }
        val frame = RoundedCornerShape(14.dp)
        val thumbnail = if (beside) Modifier.fillMaxHeight() else Modifier.padding(7.dp)
            .height(minOf(maxHeight * 0.22f, 82.dp)).clip(frame).border(2.dp, Paper, frame)
        Box(Modifier.align(Alignment.BottomEnd).then(thumbnail).width(previewWidth)
            .testTag("aerial-preview").clickable(role = Role.Button) { open(MapDetail.AERIAL) }) {
            Image(painterResource(R.drawable.temple_mount), null,
                Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Text(MapDetail.AERIAL.title, Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Ink.copy(alpha = 0.9f)).padding(vertical = if (beside) 6.dp else 2.dp),
                color = Color.White, fontFamily = Body, fontWeight = FontWeight.Bold,
                fontSize = if (beside) 17.sp else 14.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
internal fun MapDialog(tour: Tour, progress: Float, detail: MapDetail, onChange: (MapDetail?) -> Unit) {
    Dialog(onDismissRequest = { onChange(null) }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.padding(12.dp).widthIn(max = 1040.dp).fillMaxWidth()
            .background(Paper, RoundedCornerShape(24.dp)).padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                MapDetail.entries.forEach { item ->
                    val selected = detail == item
                    Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape)
                        .background(if (selected) Teal else Color.Transparent)
                        .selectable(selected, role = Role.Tab) { onChange(item) },
                        contentAlignment = Alignment.Center) {
                        Text(item.title, fontFamily = Body, fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else Ink, fontSize = 17.sp,
                            textAlign = TextAlign.Center)
                    }
                }
                TextButton(onClick = { onChange(null) }) {
                    Text("סגירה", fontFamily = Body, fontWeight = FontWeight.Bold, color = Teal, fontSize = 17.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.weight(1f, fill = false).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (detail == MapDetail.AERIAL) {
                    AerialView()
                } else {
                    TourMap(tour, progress, Modifier.aspectRatio(1.1f)
                        .clip(RoundedCornerShape(14.dp)).testTag("tour-expanded-map"))
                }
            }
            val caption = if (detail == MapDetail.AERIAL)
                "הר הבית במבט מדרום  ·  Andrew Shiva / Wikipedia\nהקישו פעמיים להגדלה וגררו כדי להתבונן מקרוב"
            else "הסמן האדום מראה היכן אנחנו. הקו הירוק מסמן את הדרך שעברנו."
            Text(caption, Modifier.padding(top = 10.dp), fontFamily = Body, color = Ink,
                textAlign = TextAlign.Center, fontSize = 16.sp)
        }
    }
}

@Composable
private fun AerialView() {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    // Keep the point under the fingers fixed while zooming. Never pan beyond the photograph.
    fun transform(center: Offset, pivot: Offset, pan: Offset, zoom: Float) {
        val next = (scale * zoom).coerceIn(1f, 5f)
        val moved = pivot + (offset - pivot) * (next / scale) + pan
        val limit = center * (next - 1f)
        offset = Offset(moved.x.coerceIn(-limit.x, limit.x), moved.y.coerceIn(-limit.y, limit.y))
        scale = next
    }

    Box(Modifier.aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp)).testTag("tour-aerial")
        .semantics {
            contentDescription = "הר הבית במבט מדרום"
            stateDescription = "${(scale * 100).roundToInt()}%"
        }
        .pointerInput(Unit) {
            detectTapGestures(onDoubleTap = { point ->
                val center = Offset(size.width / 2f, size.height / 2f)
                transform(center, point - center, Offset.Zero, if (scale == 1f) 2.5f else 1f / scale)
            })
        }.pointerInput(Unit) {
            detectTransformGestures { centroid, pan, zoom, _ ->
                val center = Offset(size.width / 2f, size.height / 2f)
                transform(center, centroid - center, pan, zoom)
            }
        }) {
        Image(painterResource(R.drawable.temple_mount), null, Modifier.fillMaxSize().graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationX = offset.x
            translationY = offset.y
        })
    }
}
