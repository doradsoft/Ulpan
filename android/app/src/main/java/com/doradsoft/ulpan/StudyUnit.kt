package com.doradsoft.ulpan

import android.annotation.SuppressLint
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.doradsoft.ulpan.refuge.CityPin
import com.doradsoft.ulpan.refuge.RefugeCity
import com.doradsoft.ulpan.refuge.RefugeMap
import com.doradsoft.ulpan.sanctity.AppointmentPlate
import com.doradsoft.ulpan.sanctity.camps
import com.doradsoft.ulpan.sanctity.degrees
import com.doradsoft.ulpan.sanctity.rememberTimeline
import com.doradsoft.ulpan.temple.CourtHintMap
import org.json.JSONArray
import org.json.JSONObject

@Composable
internal fun StudyButton(open: () -> Unit) {
    IconButton(onClick = open, modifier = Modifier.size(48.dp).testTag("study")) {
        Column(Modifier.size(42.dp).background(Color(0xFFD8F3ED), CircleShape),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Canvas(Modifier.size(21.dp, 19.dp)) {
                val w = size.width
                val h = size.height
                val book = Path().apply {
                    moveTo(.5f * w, .26f * h)
                    quadraticTo(.27f * w, .09f * h, .05f * w, .16f * h)
                    lineTo(.05f * w, .8f * h)
                    quadraticTo(.27f * w, .73f * h, .5f * w, .9f * h)
                    quadraticTo(.73f * w, .73f * h, .95f * w, .8f * h)
                    lineTo(.95f * w, .16f * h)
                    quadraticTo(.73f * w, .09f * h, .5f * w, .26f * h)
                    close()
                }
                drawPath(book, Color.White)
                drawPath(book, Teal, style = Stroke(.08f * w))
                drawLine(Teal, Offset(w * .5f, h * .26f), Offset(w * .5f, h * .9f), .08f * w, StrokeCap.Round)
            }
            BasicText("לימוד", Modifier.size(35.dp, 17.dp), maxLines = 1,
                autoSize = TextAutoSize.StepBased(8.sp, 15.sp),
                style = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, color = Ink))
        }
    }
}

/** A separate window keeps keyboard input and taps away from the paused board. */
@Composable
internal fun StudyUnit(game: Game, close: () -> Unit) {
    val assets = LocalContext.current.assets
    val unit = remember(game) {
        assets.open("study.json").bufferedReader().use { JSONObject(it.readText()).getJSONObject(game.name) }
    }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(Modifier.padding(8.dp).widthIn(max = 1100.dp).fillMaxWidth().testTag("study-unit")
                .background(Paper, RoundedCornerShape(24.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(unit.getString("title"), Modifier.weight(1f).semantics { heading() },
                        fontFamily = Heading, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Ink)
                    TextButton(onClick = close, modifier = Modifier.testTag("study-close")) {
                        Text("חזרה למשחק", color = Teal, fontFamily = Body, fontSize = 17.sp,
                            fontWeight = FontWeight.Bold)
                    }
                }
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                    val scroll = Modifier.verticalScroll(rememberScrollState())
                    if (maxWidth >= 600.dp) {
                        Row(Modifier.fillMaxWidth().then(scroll), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Passages(unit, Modifier.weight(1f))
                            Illustration(game, unit, Modifier.weight(if (unit.has("cards")) 1.7f else 1f))
                        }
                    } else {
                        Column(scroll, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Passages(unit, Modifier.fillMaxWidth())
                            Illustration(game, unit, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Passages(unit: JSONObject, modifier: Modifier) {
    Column(modifier.testTag("study-source"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val passages = unit.getJSONArray("passages")
        repeat(passages.length()) { index ->
            val source = passages.getJSONObject(index)
            Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(16.dp)).padding(14.dp)) {
                Text(source.getString("source"), color = Teal, fontFamily = Body, fontSize = 17.sp,
                    fontWeight = FontWeight.Bold)
                Text("״${source.getString("text")}״", Modifier.padding(top = 5.dp), color = Ink,
                    fontFamily = Heading, fontSize = 21.sp, lineHeight = 31.sp)
            }
        }
        Text(unit.getString("explanation"), color = Ink, fontFamily = Body, fontSize = 18.sp,
            lineHeight = 25.sp)
    }
}

@Composable
private fun Illustration(game: Game, unit: JSONObject, modifier: Modifier) {
    Column(modifier.testTag("study-diagram"), verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(unit.getString("diagram"), fontFamily = Body, fontSize = 20.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, color = Teal)
        when (game) {
            Game.FIRST_ZION, Game.CHIEF_RABBIS -> rememberTimeline(game).forEach {
                AppointmentPlate(it, true, true, false, false, false, Modifier.fillMaxWidth()
                    .height(if (it.names.size == 2) 166.dp else 112.dp))
            }
            Game.REFUGE -> AllCities()
            Game.TEMPLE -> CourtHintMap(round = null, modifier = Modifier.fillMaxWidth())
            Game.SANCTITY -> Regions(degrees.map { it.text }, emptyList())
            Game.CAMPS -> Regions(camps.map { it.text }, List(camps.size) { unit.getJSONArray("details").getString(it) })
            else -> StudyCards(unit.getJSONArray("cards"))
        }
        Text(unit.getString("caption"), color = Ink, fontFamily = Body, fontSize = 16.sp,
            textAlign = TextAlign.Center, lineHeight = 22.sp)
    }
}

@Composable
private fun StudyCards(cards: JSONArray) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 480.dp) 2 else 1
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (row in List(cards.length(), cards::getJSONObject).chunked(columns)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { StudyCard(it, Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun StudyCard(card: JSONObject, modifier: Modifier) {
    val subtitle = card.optString("subtitle")
    Column(modifier.background(Color.White, RoundedCornerShape(16.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val art = card.getJSONArray("art")
        StudyArt(List(art.length(), art::getString), card.optBoolean("ltr"))
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically) {
            Text(card.getString("title"), color = Teal, fontFamily = Body,
                fontSize = 18.sp, fontWeight = FontWeight.Bold)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, Modifier.background(Color(0xFFD8F3ED), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp), color = Ink, fontFamily = Body,
                    fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Text(card.getString("detail"), color = Ink, fontFamily = Body, fontSize = 16.sp, lineHeight = 22.sp)
    }
}

/** The name of a bundled picture. Every other piece of a card's art is text, such as + or 12. */
internal val artName = Regex("[a-z][a-z0-9]*(_[a-z0-9]+)+")

/** What the card explains, as pictures joined by signs and numbers. The text of the card repeats it for a screen reader. */
@Composable
private fun StudyArt(pieces: List<String>, ltr: Boolean) {
    val pictures = pieces.count(artName::matches)
    val alone = pieces.size == 1
    val height = when {
        alone && !pieces[0].startsWith("object_") -> 136.dp
        pictures <= 2 -> 80.dp
        pictures == 3 -> 62.dp
        pictures == 4 -> 50.dp
        else -> 38.dp
    }
    CompositionLocalProvider(LocalLayoutDirection provides if (ltr) LayoutDirection.Ltr else LayoutDirection.Rtl) {
        FlowRow(Modifier.fillMaxWidth().padding(bottom = 4.dp).clearAndSetSemantics { testTag = "study-art" },
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            for (piece in pieces) {
                if (artName.matches(piece)) {
                    val picture = studyPicture(piece)
                    val ratio = picture.intrinsicSize.width / picture.intrinsicSize.height
                    Image(picture, null, Modifier.widthIn(max = if (alone) height * ratio else minOf(height * ratio, 116.dp))
                        .then(if (alone) Modifier.fillMaxWidth() else Modifier).aspectRatio(ratio))
                } else {
                    Text(piece, color = Ink, fontFamily = Body, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@SuppressLint("DiscouragedApi", "LocalContextResourcesRead")
@Composable
internal fun studyPicture(name: String): Painter {
    val context = LocalContext.current
    val folder = when (name.substringBefore('_')) {
        "study" -> "study"
        "object" -> "objects"
        "organism" -> "organisms"
        "world" -> "world"
        else -> {
            val id = remember(name) { context.resources.getIdentifier(name, "drawable", context.packageName) }
            return painterResource(id)
        }
    }
    return remember(name) {
        BitmapPainter(context.assets.open("$folder/$name.webp")
            .use { checkNotNull(BitmapFactory.decodeStream(it)).asImageBitmap() })
    }
}

// Each region encloses the following one. Natural text height keeps all the names legible.
private val colors = listOf(0xFFFFEDC1, 0xFFFFD997, 0xFFFFBC86, 0xFFF8D9B4, 0xFFE5EDB6,
    0xFFC2E7B2, 0xFF9ADCC8, 0xFF76C4B0, 0xFF16786B, 0xFF0D514B).map { Color(it) }

@Composable
private fun Regions(labels: List<String>, details: List<String>, index: Int = 0) {
    val shade = index * colors.lastIndex / labels.lastIndex
    val ink = if (shade >= 8) Color.White else Ink
    Column(Modifier.fillMaxWidth().background(colors[shade], RoundedCornerShape(16.dp))
        .padding(horizontal = 5.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text((index + 1).toString(), Modifier.background(Color.White, CircleShape)
                .padding(horizontal = 7.dp, vertical = 2.dp), color = Ink, fontFamily = Body,
                fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(labels[index], Modifier.padding(horizontal = 6.dp), textAlign = TextAlign.Center,
                color = ink, fontFamily = Body, fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
        }
        if (details.isNotEmpty()) Text(details[index], Modifier.padding(vertical = 5.dp),
            color = ink, fontFamily = Body, fontSize = 16.sp, textAlign = TextAlign.Center, lineHeight = 22.sp)
        if (index < labels.lastIndex) {
            Spacer(Modifier.height(5.dp))
            Regions(labels, details, index + 1)
        }
    }
}

@Composable
private fun AllCities() {
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1000f / 1200f), contentAlignment = AbsoluteAlignment.TopLeft) {
        RefugeMap(Modifier.fillMaxSize())
        val width = maxWidth * .275f
        val height = maxHeight * .11f
        for (city in RefugeCity.entries) {
            val x = maxWidth * (city.x / 1000f) - width * if (city.west) .92f else .08f
            val y = maxHeight * (city.y / 1200f) - height / 2
            CityPin(city, filled = true, wrong = false, hint = false, showRegion = false,
                modifier = Modifier.absoluteOffset(x, y).size(width, height))
        }
    }
}
