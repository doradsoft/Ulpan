package com.doradsoft.ulpan.kosher

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Hand
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.weather.rememberPictures
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val sortQuestion = Reading("ל|אן זה ש|ייך?", "le|ʔˈan zˈe ʃa|jˈaχ")
private val kasherQuestion = Reading("איך מכ|שי|רים?", "ʔˈeχ maχ|ʃi|ʁˈim")
private val tidy = Reading("ה|מט|בח כ|שר ו|מ|סו|דר!", "ha|mit|bˈaχ ka|ʃˈeʁ u|me|su|dˈaʁ")
private val serveQuestion = Reading("מה מ|גי|שים?", "mˈa ma|ɡi|ʃˈim")
private val toolQuestion = Reading("מה מת|אים?", "mˈa mat|ʔˈim")
private val served = Reading("ב|תי|א|בון!", "be|te|ʔa|vˈon")

/** The player puts foods and vessels into the cabinets of a kosher kitchen, or vessels into the station that makes them kosher. Keep in sync with SwiftUI. */
internal class SortRound(val wares: List<Ware>, val zones: List<Zone>) : Challenge {
    private val kasher = zones[0].picture != null
    override val question = if (kasher) kasherQuestion else sortQuestion
    override val source = if (kasher) "כבולעו כך פולטו: כל כלי נכשר בדרך שבה בלע" else "לכל מאכל וכלי יש ארון במטבח הכשר"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = wares.map { it.reading } + zones.map { it.reading }
    override val completionReading get() = tidy
    override val missReading get() = missed?.reason
    override val varietyKey get() = wares.sorted().toString()
    override val hint = TimedHint(6000)
    override val minimumHeight = 620.dp
    override val progressValue get() = placed.size

    internal var placed by mutableStateOf(emptyList<Ware>())
        private set
    internal var picked by mutableStateOf<Ware?>(null)
        private set
    private var missed by mutableStateOf<Ware?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun pick(ware: Ware) {
        hint.dismiss()
        picked = if (picked == ware) null else ware
    }

    internal fun put(ware: Ware, zone: Zone): Boolean? {
        if (ware in placed) return null
        hint.dismiss()
        picked = null
        if (ware.zone != zone) {
            missed = ware
            attempt++
            return false
        }
        placed = placed + ware
        return if (placed.size == wares.size) true else null
    }

    override fun onNumber(index: Int): Boolean? {
        wares.getOrNull(index)?.takeIf { it !in placed }?.let(::pick)
        return null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures((wares.map { it.picture } + zones.mapNotNull { it.picture }).distinct())
        val places = remember { mutableStateMapOf<Zone, Rect>() }
        var over by remember { mutableStateOf<Zone?>(null) }
        val shake = rememberShake(attempt)
        fun give(ware: Ware, zone: Zone) {
            if (solved) return
            val result = put(ware, zone)
            if (result == null && ware in placed) reader.preview(ware.reading)
            result?.let(answer)
        }
        val next = if (hint.visible) picked ?: wares.firstOrNull { it !in placed } else null
        val inside = if (solved) wares else placed
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Color(0xFFF1E3C8)).padding(8.dp), Arrangement.spacedBy(8.dp)) {
                for (zone in zones) {
                    val lit = over == zone || next?.zone == zone || picked != null && !solved
                    Column(Modifier.weight(1f).fillMaxHeight().onGloballyPositioned { places[zone] = it.boundsInRoot() }.clip(RoundedCornerShape(16.dp)).background(Color(zone.color))
                        .border(if (lit) 5.dp else 0.dp, if (lit) Color(0xFFFFC23C) else Color.Transparent, RoundedCornerShape(16.dp))
                        .answerClick(onPreview = { reader.preview(zone.reading) }) { picked?.let { give(it, zone) } ?: reader.preview(zone.reading) }.padding(8.dp).testTag("zone-$zone"),
                        Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
                        Line(zone.reading.text, 21.sp, color = Color.White, lines = 1)
                        if (zone.picture != null) Station(zone, pictures.getValue(zone.picture), Modifier.fillMaxWidth().weight(0.8f))
                        Cabinet(zone, inside.filter { it.zone == zone }, zone.picture != null || over == zone || inside.any { it.zone == zone }, pictures, Modifier.fillMaxWidth().weight(1f))
                    }
                }
            }
            if (!solved) Hand(wares.indices.toList(), { wares[it] !in placed }, if (wares.size > 3) 92.dp else 112.dp, 3) { i, modifier ->
                val ware = wares[i]
                WareCard(ware, pictures, picked == ware || next == ware, if (missed == ware) shake.value else 0f, places, reader, { over = it }, { give(ware, it) }, { pick(ware); reader.preview(ware.reading) }, modifier)
            }
        }
    }
}

@Composable
internal fun <T> WareCard(ware: Ware, pictures: Map<String, ImageBitmap>, lit: Boolean, shake: Float, places: Map<T, Rect>, reader: BoardReader<Reading>, hover: (T?) -> Unit, onDrop: (T) -> Unit, onTap: () -> Unit,
    modifier: Modifier) = DragCard("ware-$ware", ware.reading, lit, shake, places, reader, hover, onDrop, onTap, modifier) {
    Column(Modifier.fillMaxSize().padding(4.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f)) {
            Image(pictures.getValue(ware.picture), null, Modifier.fillMaxHeight())
            ware.badge?.let { Image(pictures.getValue(it), null, Modifier.align(Alignment.BottomStart).offset(x = 22.dp).size(32.dp)) }
        }
        // A package shows its label, and the others their name.
        Line(ware.reading.text, 14.sp, if (ware.label) Modifier.background(Color(0xFFFFF3C4), RoundedCornerShape(6.dp)).border(1.dp, Color(0xFFC9A94B), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp) else Modifier)
    }
}

/** Boiling water, a fire, or shards. */
@Composable
private fun Station(zone: Zone, picture: ImageBitmap, modifier: Modifier) = BoxWithConstraints(modifier, Alignment.Center) {
    val time by rememberInfiniteTransition(label = "heat").animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "heat")
    val side = minOf(maxWidth, maxHeight)
    Image(picture, null, Modifier.size(side * 0.86f).graphicsLayer {
        if (zone == Zone.FIRE) {
            transformOrigin = TransformOrigin(0.5f, 1f)
            scaleY = 1f + 0.07f * sin(time * 4 * PI.toFloat())
            scaleX = 1f + 0.04f * sin(time * 6 * PI.toFloat())
        }
    })
    if (zone == Zone.BOIL) Canvas(Modifier.size(side)) {
        for (i in 0..6) {
            val part = (time + i * 0.37f).mod(1f)
            drawCircle(Color.White.copy(alpha = (1 - part) * 0.85f), size.width * (0.025f + 0.03f * part), Offset(size.width * (0.24f + 0.087f * i), size.height * (0.24f - 0.2f * part)))
        }
    }
}

/** A cabinet with two doors that swing open. */
@Composable
private fun Cabinet(zone: Zone, wares: List<Ware>, open: Boolean, pictures: Map<String, ImageBitmap>, modifier: Modifier) = BoxWithConstraints(modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF5B3D26)), Alignment.Center) {
    val swing by animateFloatAsState(if (open) 1f else 0f, tween(420), label = "doors")
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF6E4C30), Color(0xFF4A301D))))
        for (y in listOf(0.34f, 0.67f, 1f)) drawRect(Color(0xFFA57A4C), Offset(0f, size.height * y - 6.dp.toPx()), Size(size.width, 6.dp.toPx()))
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 6.dp)) {
        for (shelf in 0..2) Row(Modifier.fillMaxWidth().weight(1f).padding(bottom = 6.dp, top = 5.dp), Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally), Alignment.Bottom) {
            for (ware in wares.drop(shelf * 2).take(2)) Image(pictures.getValue(ware.picture), ware.reading.text, Modifier.weight(1f, fill = false).fillMaxHeight(), alignment = Alignment.BottomCenter)
        }
    }
    for (left in listOf(true, false)) {
        val color = lerp(Color(zone.color), Color.White, 0.22f)
        Box(Modifier.align(if (left) Alignment.CenterEnd else Alignment.CenterStart).fillMaxHeight().width(maxWidth / 2).graphicsLayer {
            transformOrigin = TransformOrigin(if (left) 0f else 1f, 0.5f)
            scaleX = 1f - 0.9f * swing
        }.background(color).border(2.dp, lerp(Color(zone.color), Color.Black, 0.25f)).padding(9.dp), if (left) Alignment.CenterStart else Alignment.CenterEnd) {
            Box(Modifier.fillMaxSize().border(3.dp, lerp(Color(zone.color), Color.White, 0.45f), RoundedCornerShape(6.dp)))
            Box(Modifier.padding(horizontal = 6.dp).size(7.dp, 34.dp).background(Color(0xFFFFE7A8), RoundedCornerShape(4.dp)))
        }
    }
}

/** The player serves everything that goes on one plate, or brings the vessels of one pot. */
internal class GatherRound(val setting: Setting, val wares: List<Ware>) : Challenge {
    val needed = wares.filter { setting.refusal(it) == null }
    override val question = if (setting.tools) toolQuestion else serveQuestion
    override val source = if (setting.tools) "לכל סיר כלים משלו" else "הגישו את כל מה שמתאים לצלחת"
    override val autoReadings get() = listOf(setting.title)
    override val readings get() = wares.map { it.reading }
    override val completionReading get() = if (setting.tools) tidy else served
    override val missReading get() = missed?.let(setting::refusal)
    override val varietyKey get() = "$setting${wares.sorted()}"
    override val hint = TimedHint(6000)
    override val minimumHeight = 620.dp
    override val progressValue get() = placed.size

    internal var placed by mutableStateOf(emptyList<Ware>())
        private set
    private var missed by mutableStateOf<Ware?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun put(ware: Ware): Boolean? {
        if (ware in placed) return null
        hint.dismiss()
        if (ware !in needed) {
            missed = ware
            attempt++
            return false
        }
        placed = placed + ware
        return if (placed.size == needed.size) true else null
    }

    override fun onNumber(index: Int): Boolean? = wares.getOrNull(index)?.let(::put)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures((wares.map { it.picture } + wares.mapNotNull { it.badge } + setting.picture).distinct())
        val places = remember { mutableStateMapOf<Unit, Rect>() }
        var over by remember { mutableStateOf(false) }
        val shake = rememberShake(attempt)
        fun give(ware: Ware) {
            if (solved) return
            val result = put(ware)
            if (result == null) reader.preview(ware.reading)
            result?.let(answer)
        }
        val inside = if (solved) needed else placed
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            Line(setting.title.text, 23.sp, Modifier.fillMaxWidth().background(Color(if (setting.dairy) Zone.DAIRY.color else Zone.MEAT.color), RoundedCornerShape(14.dp))
                .answerClick(onPreview = { reader.preview(setting.title) }) { reader.preview(setting.title) }.padding(vertical = 7.dp).testTag("title"), Color.White, 1)
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Color(0xFFD9A871)).border(if (over) 5.dp else 0.dp, if (over) Color(0xFFE79D13) else Color.Transparent, RoundedCornerShape(24.dp))
                .onGloballyPositioned { places[Unit] = it.boundsInRoot() }.testTag("table"), Alignment.Center) {
                val side = minOf(maxWidth, maxHeight) * 0.96f
                if (setting.tools) Column(Modifier.fillMaxSize().padding(10.dp), Arrangement.SpaceEvenly, Alignment.CenterHorizontally) {
                    Image(pictures.getValue(setting.picture), null, Modifier.weight(1.4f))
                    Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                        for (i in needed.indices) Box(Modifier.weight(1f, fill = false).widthIn(max = 130.dp).fillMaxSize().background(Color(0x44FFFFFF), RoundedCornerShape(14.dp)).padding(6.dp), Alignment.Center) {
                            inside.getOrNull(i)?.let { Image(pictures.getValue(it.picture), it.reading.text, Modifier.fillMaxSize()) }
                        }
                    }
                } else Box(Modifier.size(side), Alignment.Center) {
                    Image(pictures.getValue(setting.picture), null, Modifier.fillMaxSize())
                    val n = needed.size
                    val food = side * if (n > 4) 0.24f else 0.28f
                    for (i in 0 until n) {
                        val angle = 2 * PI.toFloat() * i / n - PI.toFloat() / 2
                        Box(Modifier.offset(x = side * 0.215f * cos(angle), y = side * 0.215f * sin(angle)).size(food), Alignment.Center) {
                            val ware = inside.getOrNull(i)
                            if (ware == null) Box(Modifier.size(food * 0.62f).border(2.dp, Color(0x55889AA5), CircleShape)) else {
                                Image(pictures.getValue(ware.picture), ware.reading.text, Modifier.fillMaxSize())
                                ware.badge?.let { Image(pictures.getValue(it), null, Modifier.align(Alignment.BottomEnd).size(food * 0.4f)) }
                            }
                        }
                    }
                }
            }
            if (!solved) Hand(wares.indices.toList(), { wares[it] !in placed }, 96.dp, 3) { i, modifier ->
                val ware = wares[i]
                WareCard(ware, pictures, hint.visible && ware in needed, if (missed == ware) shake.value else 0f, places, reader, { over = it != null }, { give(ware) }, { give(ware) }, modifier)
            }
        }
    }
}
