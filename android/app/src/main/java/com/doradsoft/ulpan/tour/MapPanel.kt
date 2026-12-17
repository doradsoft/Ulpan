package com.doradsoft.ulpan.tour

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.gates.Gate

private const val aerialDescription = "העיר העתיקה והר הבית במבט מדרום"

internal enum class MapDetail(val title: String) {
    ROUTE("מפת המסלול"), HINT("כל השמות"), AERIAL("תצלום אוויר"),
}

@Composable
internal fun MapPanel(
    tour: Tour, progress: Float, modifier: Modifier, onGate: (Gate) -> Unit, open: (MapDetail) -> Unit,
) {
    Box(modifier) {
        val expand = { open(MapDetail.ROUTE) }
        TourMap(tour, progress, Modifier.fillMaxSize().testTag("tour-map").semantics {
            contentDescription = "מפת הסיור, שער ${tour.index + 1} מתוך ${tour.route.size}"
            onClick("הגדלת מפת הסיור") {
                expand()
                true
            }
        }, onGate = onGate, onBackground = expand)
        MapControl(MapDetail.ROUTE, Modifier.align(Alignment.TopStart).testTag("map-expand"), expand)
        MapControl(MapDetail.AERIAL, Modifier.align(Alignment.TopEnd).testTag("aerial-preview")) {
            open(MapDetail.AERIAL)
        }
    }
}

@Composable
private fun MapControl(detail: MapDetail, modifier: Modifier, open: () -> Unit) {
    val camera = detail == MapDetail.AERIAL
    Canvas(modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = open)
        .semantics { contentDescription = if (camera) "פתיחת תצלום האוויר" else "הגדלת מפת הסיור" }
        .padding(7.dp).background(Paper, CircleShape).padding(7.dp)) {
        val u = size.width / 20
        if (camera) {
            drawRoundRect(Teal, Offset(0f, 5 * u), Size(20 * u, 13 * u), CornerRadius(2 * u))
            drawRect(Teal, Offset(6 * u, 2 * u), Size(8 * u, 4 * u))
            drawCircle(Paper, 4.5f * u, Offset(10 * u, 11 * u))
            drawCircle(Teal, 2.6f * u, Offset(10 * u, 11 * u))
        } else {
            for (x in -1..1 step 2) for (y in -1..1 step 2) {
                val corner = center + Offset(x * 8 * u, y * 8 * u)
                drawLine(Teal, corner, corner - Offset(x * 5 * u, 0f), 2.4f * u, StrokeCap.Round)
                drawLine(Teal, corner, corner - Offset(0f, y * 5 * u), 2.4f * u, StrokeCap.Round)
            }
        }
    }
}

@Composable
internal fun MapDialog(
    tour: Tour, progress: Float, detail: MapDetail, onGate: (Gate) -> Unit, onChange: (MapDetail?) -> Unit,
) {
    Dialog(onDismissRequest = { onChange(null) }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.padding(8.dp).widthIn(max = 1520.dp).fillMaxWidth()
            .background(Paper, RoundedCornerShape(24.dp)).padding(12.dp),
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
            val area = Modifier.fillMaxWidth().weight(1f, fill = false)
            when (detail) {
                MapDetail.HINT -> GateHintMap(tour, area.testTag("hint-map"))
                MapDetail.AERIAL -> Box(area, contentAlignment = Alignment.Center) {
                    AerialView(R.drawable.jerusalem_walls, aerialDescription, "tour-aerial")
                }
                MapDetail.ROUTE -> Box(area, contentAlignment = Alignment.Center) {
                    TourMap(tour, progress, Modifier.aspectRatio(2.25f)
                        .clip(RoundedCornerShape(14.dp)).testTag("tour-expanded-map"), onGate = onGate)
                }
            }
            val caption = when (detail) {
                MapDetail.AERIAL -> "$aerialDescription  ·  Avraham Graicer\nהקישו פעמיים להגדלה וגררו כדי להתבונן מקרוב"
                MapDetail.HINT -> "הסמן האדום מציין את השער שלפנינו"
                MapDetail.ROUTE -> "הקישו על עיגול כדי לעבור לשער. הקו הירוק מסמן את הדרך שעברנו."
            }
            Text(caption, Modifier.padding(top = 10.dp), fontFamily = Body, color = Ink,
                textAlign = TextAlign.Center, fontSize = 16.sp)
        }
    }
}
