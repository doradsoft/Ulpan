package com.doradsoft.ulpan.emergency

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.weather.rememberPictures
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.sin

/** Keep in sync with SwiftUI. */
internal enum class Room(val reading: Reading, val out: Boolean = false) {
    MAMAD(Reading("מ|מ״ד", "ma|mˈad")),
    STAIRS(Reading("ח|דר מד|ר|גות", "χa|dˈaʁ mad|ʁe|ɡˈot")),
    INNER(Reading("ח|דר פני|מי", "χˈe|deʁ pni|mˈi")),
    TABLE(Reading("מ|ת|חת ל|שול|חן", "mi|tˈa|χat la|ʃul|χˈan")),
    ELEVATOR(Reading("מ|ע|לית", "ma|ʔa|lˈit")),
    WINDOW(Reading("ל|יד ה|ח|לון", "le|jˈad ha|χa|lˈon")),
    BALCONY(Reading("מר|פ|סת", "miʁ|pˈe|set")),
    YARD(Reading("ש|טח פ|תו|ח", "ʃˈe|taχ pa|tˈu|aχ"), true),
    LIE(Reading("שוכ|בים ו|מ|גי|נים על ה|ראש", "ʃoχ|vˈim u|me|ɡi|nˈim ʔˈal ha|ʁˈoʃ"), true),
    TREE(Reading("ל|יד ה|עץ", "le|jˈad ha|ʔˈets"), true),
    POLE(Reading("ל|יד ע|מוד חש|מל", "le|jˈad ʔa|mˈud χaʃ|mˈal"), true),
    CAR(Reading("ב|תוך ה|מ|כו|נית", "be|tˈoχ ha|me|χo|nˈit"), true);

    val picture = "room_${name.lowercase()}"
}

private val siren = Reading("נש|מ|עת אז|ע|קה", "niʃ|mˈa|ʔat ʔaz|ʔa|kˈa")
private val quake = Reading("ה|א|ד|מה רו|ע|דת", "ha|ʔa|da|mˈa ʁo|ʔˈe|det")
private val noElevator = Reading("לא נכ|נ|סים ל|מ|ע|לית", "lˈo niχ|na|sˈim la|ma|ʔa|lˈit")
private val awayFromWindows = Reading("מת|ר|ח|קים מ|ח|לו|נות", "mit|ʁa|χa|kˈim me|χa|lo|nˈot")
private val goInside = Reading("נכ|נ|סים ל|מ|קום מו|גן", "niχ|na|sˈim le|ma|kˈom mu|ɡˈan")
private val betterPlace = Reading("יש מ|קום ב|טו|ח יו|תר", "jˈeʃ ma|kˈom ba|tˈu|aχ jo|tˈeʁ")
private val awayFromTall = Reading("מת|ר|ח|קים מ|ע|צים ו|מ|ע|מו|דים", "mit|ʁa|χa|kˈim me|ʔe|tsˈim u|me|ʔa|mu|dˈim")
private val leaveCar = Reading("יוצ|אים מ|ה|מ|כו|נית", "jots|ʔˈim me|ha|me|χo|nˈit")
private val whereQuestion = Reading("ל|אן הול|כים?", "le|ʔˈan hol|χˈim")
private val doorQuestion = Reading("מה עו|שים עם ה|ד|לת?", "mˈa ʔo|sˈim ʔˈim ha|dˈe|let")
private val closeDoor = Reading("סוג|רים את ה|ד|לת", "soɡ|ʁˈim ʔˈet ha|dˈe|let")
private val openDoor = Reading("מש|אי|רים פ|תו|חה", "maʃ|ʔi|ʁˈim pe|tu|χˈa")
private val mustClose = Reading("ב|אז|ע|קה סוג|רים את ה|ד|לת", "be|ʔaz|ʔa|kˈa soɡ|ʁˈim ʔˈet ha|dˈe|let")
private val mustOpen = Reading("ה|ד|לת ע|לו|לה ל|הי|ת|קע", "ha|dˈe|let ʔa|lu|lˈa le|hi|ta|kˈa")
private val safeSiren = Reading("נש|א|רים עד ש|פי|קוד ה|עו|רף מו|די|ע", "niʃ|ʔa|ʁˈim ʔˈad ʃe|pi|kˈud ha|ʔˈo|ʁef mo|dˈi|a")
private val safeQuake = Reading("כאן ב|טו|ח", "kˈan ba|tˈu|aχ")

/**
 * A place, what happens in it, and the choices. The safest room is the first, by the order of the Home Front Command. In a siren that is a
 * protected room or a shelter, then an inner staircase, then an inner room. In an earthquake it is the open, then a protected room whose
 * door stays open, then the staircase, then a heavy table.
 */
internal enum class Scene(val shakes: Boolean, val story: Reading, val rooms: List<Room>) {
    HOME_SIREN(false, Reading("א|נח|נו ב|ב|ית", "ʔa|nˈaχ|nu ba|bˈa|jit"), listOf(Room.MAMAD, Room.WINDOW, Room.ELEVATOR, Room.BALCONY)),
    STAIRS_SIREN(false, Reading("אין מ|מ״ד ב|ב|ית", "ʔˈejn ma|mˈad ba|bˈa|jit"), listOf(Room.STAIRS, Room.WINDOW, Room.ELEVATOR, Room.INNER)),
    INNER_SIREN(false, Reading("אין מ|מ״ד ו|אין ח|דר מד|ר|גות", "ʔˈejn ma|mˈad ve|ʔˈejn χa|dˈaʁ mad|ʁe|ɡˈot"), listOf(Room.INNER, Room.WINDOW, Room.BALCONY, Room.YARD)),
    FIELD_SIREN(false, Reading("א|נח|נו ב|ש|טח פ|תו|ח, ו|אין מב|נה ק|רוב", "ʔa|nˈaχ|nu be|ʃˈe|taχ pa|tˈu|aχ ve|ʔˈejn miv|nˈe ka|ʁˈov"), listOf(Room.LIE, Room.CAR, Room.TREE, Room.POLE)),
    GROUND_QUAKE(true, Reading("א|נח|נו ל|יד ה|י|צי|אה", "ʔa|nˈaχ|nu le|jˈad ha|je|tsi|ʔˈa"), listOf(Room.YARD, Room.MAMAD, Room.ELEVATOR, Room.WINDOW)),
    HIGH_QUAKE(true, Reading("א|נח|נו ב|קו|מה גבו|הה", "ʔa|nˈaχ|nu be|ko|mˈa ɡvo|hˈa"), listOf(Room.MAMAD, Room.WINDOW, Room.ELEVATOR, Room.BALCONY)),
    STAIRS_QUAKE(true, Reading("קו|מה גבו|הה בלי מ|מ״ד", "ko|mˈa ɡvo|hˈa blˈi ma|mˈad"), listOf(Room.STAIRS, Room.TABLE, Room.ELEVATOR, Room.WINDOW)),
    TABLE_QUAKE(true, Reading("אי אפ|שר ל|צאת מ|ה|ח|דר", "ʔˈi ʔef|ʃˈaʁ la|tsˈet me|ha|χˈe|deʁ"), listOf(Room.TABLE, Room.WINDOW, Room.ELEVATOR, Room.BALCONY)),
    STREET_QUAKE(true, Reading("א|נח|נו ב|ר|חוב", "ʔa|nˈaχ|nu ba|ʁe|χˈov"), listOf(Room.YARD, Room.TREE, Room.POLE, Room.ELEVATOR));

    /** Why a room is wrong here. */
    fun why(room: Room): Reading = when (room) {
        Room.ELEVATOR -> noElevator
        Room.WINDOW, Room.BALCONY -> awayFromWindows
        Room.TREE, Room.POLE -> if (shakes) awayFromTall else betterPlace
        Room.CAR -> leaveCar
        Room.YARD -> goInside
        else -> betterPlace
    }
}

/** The family is moved to the safest place. A protected room also has a door: closed in a siren, open in an earthquake. */
internal class ShelterRound(val scene: Scene, val rooms: List<Room>) : Challenge {
    override val question get() = if (atDoor) doorQuestion else whereQuestion
    override val source = "לפי הנחיות פיקוד העורף. המשחק לא מחליף את ההנחיות העדכניות"
    override val autoReadings get() = listOf(if (scene.shakes) quake else siren, scene.story)
    override val readings get() = rooms.map { it.reading } + (rooms - scene.rooms[0]).map(scene::why).distinct() + listOf(closeDoor, openDoor)
    override val completionReading get() = if (scene.shakes) safeQuake else safeSiren
    override val missReading get() = missed
    override val varietyKey get() = "$scene"
    override val hint = TimedHint(5000)
    override val minimumHeight = 560.dp
    override val progressValue get() = if (atDoor) 1 else 0

    val safest = scene.rooms.first()
    internal var atDoor by mutableStateOf(false)
        private set
    private var missed by mutableStateOf<Reading?>(null)
    private var attempt by mutableIntStateOf(0)

    /** Returns null when the family is in the protected room and the door is next. */
    internal fun go(room: Room): Boolean? {
        hint.dismiss()
        if (room != safest) return miss(scene.why(room))
        missed = null
        if (room != Room.MAMAD) return true
        atDoor = true
        return null
    }

    internal fun door(close: Boolean): Boolean {
        hint.dismiss()
        if (close == scene.shakes) return miss(if (close) mustOpen else mustClose)
        missed = null
        return true
    }

    private fun miss(why: Reading): Boolean {
        missed = why
        attempt++
        return false
    }

    override fun onNumber(index: Int): Boolean? = if (atDoor) null else rooms.getOrNull(index)?.let(::go)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(rooms.map { it.picture } + listOf("room_mamad_closed", "family"))
        val places = remember { mutableStateMapOf<Room, Rect>() }
        var over by remember { mutableStateOf<Room?>(null) }
        val clock by rememberSceneClock()
        val calm by animateFloatAsState(if (solved) 0f else 1f, label = "calm")
        val shake = rememberShake(attempt)
        fun give(room: Room) {
            if (!solved && !atDoor) go(room)?.let(answer)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            Row(Modifier.background(Color.White, RoundedCornerShape(18.dp)).border(3.dp, Color(if (missed != null && !solved) 0xFFD33A44 else 0xFFB8D4E3), RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 5.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                Canvas(Modifier.size(40.dp)) {
                    // Soft waves for the siren, and a trembling line for the earth.
                    val middle = Offset(size.width / 2, size.height / 2)
                    if (scene.shakes) drawPath(Path().apply {
                        for (i in 0..8) {
                            val y = middle.y + (if (i % 2 == 0) 1 else -1) * size.height * 0.36f * sin(i * 0.39f) * (0.6f + 0.4f * sin(clock * 6)) * calm
                            if (i == 0) moveTo(0f, middle.y) else lineTo(size.width * i / 8, y)
                        }
                    }, Color(0xFF8A5A33), style = Stroke(3.dp.toPx())) else {
                        drawCircle(Color(0xFFE8785E), size.width * 0.16f, middle)
                        for (i in 0..1) {
                            val wave = (clock * 0.5f + i * 0.5f) % 1f
                            drawCircle(Color(0xFFE8785E).copy(alpha = (1 - wave) * calm), size.width * (0.16f + 0.32f * wave), middle, style = Stroke(2.5f.dp.toPx()))
                        }
                    }
                }
                Column(Modifier.weight(1f, fill = false), horizontalAlignment = Alignment.CenterHorizontally) {
                    val lines = if (missed != null && !solved) listOf(missed!!) else autoReadings
                    for (line in lines) Text(line.text, Modifier.answerClick(onPreview = { reader.preview(line) }) { reader.preview(line) }.testTag(if (missed != null) "why" else "story"),
                        color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 25.sp, textAlign = TextAlign.Center)
                }
            }
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), Alignment.Center) {
                val indoor = rooms.count { it.out } <= 1
                val roof = if (indoor) minOf(46.dp, maxHeight * 0.12f) else 0.dp
                val height = minOf((maxHeight - roof - 8.dp) / 2, (maxWidth - 24.dp) / 2 / 1.15f)
                val width = minOf((maxWidth - 24.dp) / 2, height * 1.7f)
                Column(Modifier.graphicsLayer { if (scene.shakes) translationX = sin(clock * 34) * 2.5f.dp.toPx() * calm }, horizontalAlignment = Alignment.CenterHorizontally) {
                    if (indoor) Canvas(Modifier.size(width * 2 + 24.dp, roof)) {
                        drawPath(Path().apply {
                            moveTo(0f, size.height)
                            lineTo(size.width * 0.12f, 0f)
                            lineTo(size.width * 0.88f, 0f)
                            lineTo(size.width, size.height)
                            close()
                        }, Color(0xFFC8452C))
                    }
                    Column(Modifier.background(if (indoor) Color(0xFF8A5A33) else Color.Transparent).padding(if (indoor) 8.dp else 0.dp), Arrangement.spacedBy(8.dp)) {
                        for (row in rooms.chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (room in row) Tile(room, pictures, solved, over == room || hint.visible && !atDoor && room == safest, reader, { give(room) },
                                Modifier.size(width, height).onGloballyPositioned { places[room] = it.boundsInRoot() })
                        }
                    }
                }
            }
            if (!solved) Row(Modifier.fillMaxWidth().height(96.dp).zIndex(1f), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                if (atDoor) for ((words, close) in listOf(closeDoor to true, openDoor to false)) Pressable(Modifier.weight(1f, fill = false).widthIn(max = 220.dp).height(62.dp),
                    Color(if (hint.visible && close != scene.shakes) 0xFFE79D13 else 0xFF2F78C8), Color(0x55000000), tag = if (close) "close" else "open",
                    onClick = { answer(door(close)) }, onPreview = { reader.preview(words) }) {
                    Box(Modifier.fillMaxSize(), Alignment.Center) {
                        Text(words.text, color = Color.White, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, lineHeight = 22.sp, textAlign = TextAlign.Center)
                    }
                } else DragCard("family", whereQuestion, hint.visible, shake.value, places, reader, { over = it }, ::give, { reader.preview(whereQuestion) }, Modifier.size(96.dp)) {
                    Image(pictures.getValue("family"), "משפחה", Modifier.fillMaxSize(0.92f))
                }
            }
        }
    }

    @Composable
    private fun Tile(room: Room, pictures: Map<String, ImageBitmap>, solved: Boolean, lit: Boolean, reader: BoardReader<Reading>, onClick: () -> Unit, modifier: Modifier) {
        val here = room == safest && (solved || atDoor)
        val shape = RoundedCornerShape(12.dp)
        Box(modifier.clip(shape).answerClick(enabled = !solved, onPreview = { reader.preview(room.reading) }, onClick = onClick).testTag("room-$room").semantics { contentDescription = room.reading.text }) {
            val name = if (room == Room.MAMAD && solved && !scene.shakes) "room_mamad_closed" else room.picture
            Image(pictures.getValue(name), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            if (here && room != Room.LIE) Image(pictures.getValue("family"), null, Modifier.align(Alignment.BottomCenter).fillMaxHeight(0.72f).testTag("arrived"))
            Text(room.reading.text, Modifier.align(Alignment.TopCenter).padding(4.dp).background(Color.White.copy(alpha = 0.88f), RoundedCornerShape(9.dp)).padding(horizontal = 8.dp),
                color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp, textAlign = TextAlign.Center)
            if (lit || here) Box(Modifier.fillMaxSize().border(5.dp, if (here) Color(0xFF3FA35B) else Color(0xFFE79D13), shape))
        }
    }
}
