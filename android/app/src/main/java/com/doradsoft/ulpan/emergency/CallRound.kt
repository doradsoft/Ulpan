package com.doradsoft.ulpan.emergency

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.weather.rememberPictures

/** Who answers in Israel. The numbers are checked against the list of B144. Keep in sync with SwiftUI. */
internal enum class Service(val number: String, val reading: Reading, val vehicle: String) {
    POLICE("100", Reading("זה ה|מס|פר של ה|מש|ט|רה", "zˈe ha|mis|pˈaʁ ʃˈel ha|miʃ|ta|ʁˈa"), "police_car"),
    AMBULANCE("101", Reading("זה ה|מס|פר של מ|ד״א", "zˈe ha|mis|pˈaʁ ʃˈel ma|dˈa"), "ambulance"),
    FIRE("102", Reading("זה ה|מס|פר של ה|כ|ב|אים", "zˈe ha|mis|pˈaʁ ʃˈel ha|ka|ba|ʔˈim"), "fire_engine"),
    POWER("103", Reading("זה ה|מס|פר של חב|רת ה|חש|מל", "zˈe ha|mis|pˈaʁ ʃˈel χev|ʁˈat ha|χaʃ|mˈal"), "service_van"),
    HOME_FRONT("104", Reading("זה ה|מס|פר של פי|קוד ה|עו|רף", "zˈe ha|mis|pˈaʁ ʃˈel pi|kˈud ha|ʔˈo|ʁef"), "dispatcher"),
    CITY("106", Reading("זה ה|מס|פר של ה|עי|רי|יה", "zˈe ha|mis|pˈaʁ ʃˈel ha|ʔi|ʁi|jˈa"), "service_van"),
    ABROAD("112", Reading("זה מס|פר ה|חי|רום ב|חוץ ל|א|רץ", "zˈe mis|pˈaʁ ha|χe|ʁˈum be|χˈuts la|ʔˈa|ʁets"), "ambulance"),
    RESCUE("1221", Reading("זה ה|מס|פר של אי|חוד ה|צ|לה", "zˈe ha|mis|pˈaʁ ʃˈel ʔi|χˈud ha|tsa|lˈa"), "ambulance"),
}

/** Something that happened. [services] are all the right numbers, the best one first. An empty list is no emergency, and a grown-up helps. */
internal enum class Mishap(val story: Reading, val picture: String, vararg val services: Service) {
    BURNING(Reading("פר|צה שרי|פה", "paʁ|tsˈa sʁe|fˈa"), "burning", Service.FIRE),
    HURT(Reading("מי|ש|הו נפ|צע", "mˈi|ʃe|hu nif|tsˈa"), "bandage", Service.AMBULANCE, Service.RESCUE),
    SICK(Reading("ס|בא לא מר|גיש טוב", "sˈa|ba lˈo maʁ|ɡˈiʃ tˈov"), "sick_man", Service.AMBULANCE, Service.RESCUE),
    THIEF(Reading("גנ|בו לי את ה|או|פ|נ|יים", "ɡan|vˈu lˈi ʔˈet ha|ʔo|fa|nˈa|jim"), "bicycle", Service.POLICE),
    WALLET(Reading("גנ|בו לי את ה|אר|נק", "ɡan|vˈu lˈi ʔˈet ha|ʔaʁ|nˈak"), "wallet", Service.POLICE),
    SNAKE(Reading("נ|חש ה|כיש מי|ש|הו", "na|χˈaʃ hi|kˈiʃ mˈi|ʃe|hu"), "snake", Service.AMBULANCE, Service.RESCUE),
    BAG(Reading("מ|צ|אנו ח|פץ ח|שוד", "ma|tsˈa|nu χˈe|fets χa|ʃˈud"), "bag", Service.POLICE),
    DARK(Reading("אין חש|מל ב|כל ה|ר|חוב", "ʔˈejn χaʃ|mˈal be|χˈol ha|ʁe|χˈov"), "dark_street", Service.POWER),
    WIRE(Reading("חוט חש|מל נ|פל ל|כביש", "χˈut χaʃ|mˈal na|fˈal la|kvˈiʃ"), "fallen_wire", Service.POWER, Service.FIRE, Service.POLICE),
    SHELTER(Reading("אי|פה ה|מק|לט ה|ק|רוב?", "ʔˈej|fo ha|mik|lˈat ha|ka|ʁˈov"), "room_mamad", Service.HOME_FRONT, Service.CITY),
    LAMP(Reading("פ|נס ה|ר|חוב לא דו|לק", "pa|nˈas ha|ʁe|χˈov lˈo do|lˈek"), "street_lamp", Service.CITY),
    BIN(Reading("ה|פח ב|ר|חוב מ|לא", "ha|pˈaχ ba|ʁe|χˈov ma|lˈe"), "bin_green", Service.CITY),
    GAS(Reading("יש רי|ח ח|זק של גז", "jˈeʃ ʁˈe|aχ χa|zˈak ʃˈel ɡˈaz"), "gas", Service.FIRE),
    ABROAD(Reading("א|נח|נו ב|חוץ ל|א|רץ ו|צ|ריך עז|רה", "ʔa|nˈaχ|nu be|χˈuts la|ʔˈa|ʁets ve|tsa|ʁˈiχ ʔez|ʁˈa"), "airplane", Service.ABROAD),
    HOMEWORK(Reading("לא ה|בנ|תי את שי|עו|רי ה|ב|ית", "lˈo he|vˈan|ti ʔˈet ʃi|ʔu|ʁˈej ha|bˈa|jit"), "notebook"),
    BALL(Reading("ה|כ|דור נת|קע על ה|עץ", "ha|ka|dˈuʁ nit|kˈa ʔˈal ha|ʔˈets"), "ball"),
    TEDDY(Reading("לא מ|צ|אתי את ה|דו|בי", "lˈo ma|tsˈa|ti ʔˈet ha|dˈu|bi"), "teddy"),
}

/** What can be told to the one who answers. The street and what happened are needed. */
internal enum class Say(val needed: Boolean) { PLACE(true), STORY(true), FOOD(false), BYE(false) }

private val callQuestion = Reading("ל|מי מת|קש|רים?", "le|mˈi mit|kaʃ|ʁˈim")
private val callOrNotQuestion = Reading("מת|קש|רים או שו|א|לים מ|בו|גר?", "mit|kaʃ|ʁˈim ʔˈo ʃo|ʔa|lˈim me|vu|ɡˈaʁ")
private val tellQuestion = Reading("מה מס|פ|רים ל|מו|קד?", "mˈa me|sap|ʁˈim la|mo|kˈed")
private val helpComes = Reading("עז|רה ב|ד|רך", "ʔez|ʁˈa ba|dˈe|ʁeχ")
private val adultHelps = Reading("מ|בו|גר עו|זר ל|נו", "me|vu|ɡˈaʁ ʔo|zˈeʁ lˈa|nu")
private val noNumber = Reading("זה לא ה|מס|פר ש|צ|ריך", "zˈe lˈo ha|mis|pˈaʁ ʃe|tsa|ʁˈiχ")
private val realEmergency = Reading("זה חי|רום א|מי|תי", "zˈe χe|ʁˈum ʔa|mi|tˈi")
private val noEmergency = Reading("זה לא מק|רה חי|רום", "zˈe lˈo mik|ʁˈe χe|ʁˈum")
private val stayOnLine = Reading("לא מנ|ת|קים ע|ד|יין", "lˈo me|nat|kˈim ʔa|dˈa|jin")
private val notNow = Reading("זה לא ח|שוב עכ|שיו", "zˈe lˈo χa|ʃˈuv ʔaχ|ʃˈav")
private val askAdult = Reading("שו|א|לים מ|בו|גר", "ʃo|ʔa|lˈim me|vu|ɡˈaʁ")
private val dial = Reading("מת|קש|רים", "mit|kaʃ|ʁˈim")
private val erase = Reading("מ|חי|קה", "me|χi|kˈa")
private val placeWords = Reading("אנ|ח|נו בר|חוב ה|ז|ית", "ʔa|nˈaχ|nu biʁ|χˈov ha|zˈa|jit")
private val foodWords = Reading("מה אוכ|לים ה|יום?", "mˈa ʔoχ|lˈim ha|jˈom")
private val byeWords = Reading("ל|הת|ר|אות!", "le|hit|ʁa|ʔˈot")

internal fun emergencyRounds(level: Difficulty, random: kotlin.random.Random): List<Challenge> {
    fun calls(vararg troubles: Mishap, count: Int, talk: Boolean = false, choose: Boolean = false) =
        troubles.toList().shuffled(random).take(count).map { CallRound(it, note = level == Difficulty.LITTLE, talk = talk && it.services.isNotEmpty(), choose = choose) }
    fun shelter(scene: Scene) = ShelterRound(scene, scene.rooms.shuffled(random))
    return when (level) {
        Difficulty.LITTLE -> {
            val basic = listOf(calls(Mishap.BURNING, count = 1), calls(Mishap.HURT, Mishap.SICK, Mishap.SNAKE, count = 1), calls(Mishap.THIEF, Mishap.WALLET, Mishap.BAG, count = 1)).flatten().shuffled(random)
            listOf(basic[0], shelter(Scene.HOME_SIREN), basic[1], shelter(Scene.STAIRS_SIREN), basic[2])
        }
        Difficulty.BIG -> {
            val real = calls(Mishap.BURNING, Mishap.HURT, Mishap.SICK, Mishap.SNAKE, Mishap.THIEF, Mishap.WALLET, count = 1, talk = true, choose = true)
            val small = calls(Mishap.HOMEWORK, Mishap.BALL, Mishap.TEDDY, count = 1, choose = true)
            val more = calls(Mishap.DARK, Mishap.WIRE, Mishap.SHELTER, count = 1)
            listOf(real[0], shelter(Scene.STAIRS_SIREN), more[0], shelter(listOf(Scene.GROUND_QUAKE, Scene.HIGH_QUAKE).random(random)), small[0], shelter(listOf(Scene.INNER_SIREN, Scene.FIELD_SIREN).random(random)))
        }
        else -> {
            // The same home, once in a siren and once in an earthquake: the door of the protected room is the difference.
            val home = listOf(shelter(Scene.HOME_SIREN), shelter(Scene.HIGH_QUAKE)).shuffled(random)
            listOf(calls(Mishap.GAS, Mishap.WIRE, count = 1, talk = true)[0], home[0], calls(Mishap.LAMP, Mishap.BIN, Mishap.ABROAD, count = 1)[0], home[1],
                shelter(listOf(Scene.STREET_QUAKE, Scene.TABLE_QUAKE, Scene.STAIRS_QUAKE).random(random)), shelter(listOf(Scene.INNER_SIREN, Scene.FIELD_SIREN).random(random)))
        }
    }
}

/**
 * A toy phone that never calls anybody. The player dials the number that helps, and the help comes. With [talk] the player also tells
 * where and what. With [choose] some stories are no emergency, and then the player asks a grown-up. The [note] shows three numbers.
 */
internal class CallRound(val trouble: Mishap, val note: Boolean, val talk: Boolean, val choose: Boolean) : Challenge {
    override val question get() = if (telling) tellQuestion else if (choose) callOrNotQuestion else callQuestion
    override val source = "זה טלפון של משחק, והוא לא מתקשר באמת. למספרי חירום מתקשרים רק במקרה חירום אמיתי"
    override val autoReadings get() = listOf(trouble.story)
    override val readings get() = Service.entries.map { it.reading } + listOf(askAdult, dial, erase, noNumber, noEmergency, realEmergency) +
        if (talk) Say.entries.map(::words) + listOf(stayOnLine, notNow) else emptyList()
    override val completionReading get() = if (trouble.services.isEmpty()) adultHelps else helpComes
    override val missReading get() = missed
    override val varietyKey get() = "$trouble:$talk:$choose"
    override val hint = TimedHint(5000)
    override val minimumHeight = 600.dp
    override val progressValue get() = digits.length + said.size + if (telling) 10 else 0

    internal var digits by mutableStateOf("")
        private set
    internal var telling by mutableStateOf(false)
        private set
    internal var said by mutableStateOf(emptySet<Say>())
        private set
    private var missed by mutableStateOf<Reading?>(null)

    internal fun press(digit: Char) {
        hint.dismiss()
        if (digits.length < 4) digits += digit
    }

    internal fun erase() {
        digits = digits.dropLast(1)
    }

    /** Returns null when somebody answers and wants to hear more. */
    internal fun call(): Boolean? {
        hint.dismiss()
        val service = Service.entries.firstOrNull { it.number == digits }
        if (service == null || service !in trouble.services) {
            missed = if (service == null) noNumber else if (trouble.services.isEmpty()) noEmergency else service.reading
            digits = ""
            return false
        }
        missed = null
        if (!talk) return true
        telling = true
        return null
    }

    internal fun askAdult(): Boolean {
        hint.dismiss()
        missed = if (trouble.services.isEmpty()) null else realEmergency
        return trouble.services.isEmpty()
    }

    internal fun tell(say: Say): Boolean? {
        hint.dismiss()
        if (say in said) return null
        missed = if (say == Say.BYE) stayOnLine else if (say == Say.FOOD) notNow else null
        if (!say.needed) return false
        said = said + say
        return if (said.size == Say.entries.count { it.needed }) true else null
    }

    override fun onNumber(index: Int): Boolean? {
        if (!telling) press('1' + index)
        return null
    }

    private fun words(say: Say) = when (say) {
        Say.PLACE -> placeWords
        Say.STORY -> trouble.story
        Say.FOOD -> foodWords
        Say.BYE -> byeWords
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val help = trouble.services.firstOrNull()?.vehicle ?: "family"
        val pictures = rememberPictures((listOf(trouble.picture, help, "dispatcher") + Service.entries.take(3).map { it.vehicle }).distinct())
        val drive = remember { Animatable(if (solved) 1f else 0f) }
        LaunchedEffect(solved) { if (solved) drive.animateTo(1f, tween(1400)) }
        BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 4.dp)) {
            val wide = maxWidth > 620.dp
            val phone: @Composable (Modifier) -> Unit = { modifier ->
                if (telling) Talk(pictures.getValue("dispatcher"), reader, answer, modifier) else Phone(reader, answer, modifier)
            }
            if (wide) Row(Modifier.fillMaxSize(), Arrangement.spacedBy(12.dp)) {
                Street(pictures, help, drive.value, solved, reader, Modifier.weight(1f).fillMaxHeight())
                if (!solved) phone(Modifier.width(330.dp).fillMaxHeight())
            } else Column(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp)) {
                Street(pictures, help, drive.value, solved, reader, Modifier.weight(1f).fillMaxWidth())
                if (!solved) phone(Modifier.fillMaxWidth().height(minOf(340.dp, this@BoxWithConstraints.maxHeight * 0.58f)))
            }
        }
    }

    @Composable
    private fun Street(pictures: Map<String, ImageBitmap>, help: String, drive: Float, solved: Boolean, reader: BoardReader<Reading>, modifier: Modifier) =
        BoxWithConstraints(modifier.clip(RoundedCornerShape(24.dp)).testTag("street")) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Brush.verticalGradient(listOf(Color(0xFFBFE6F5), Color(0xFFEFF9F4))))
                drawRect(Color(0xFF9CCB72), Offset(0f, size.height * 0.62f), Size(size.width, size.height * 0.4f))
                drawRect(Color(0xFF6B7280), Offset(0f, size.height * 0.78f), Size(size.width, size.height * 0.17f))
                for (i in 0..8) drawRect(Color.White, Offset(size.width * i / 8, size.height * 0.857f), Size(size.width / 16, size.height * 0.012f))
            }
            val side = minOf(maxHeight * 0.52f, maxWidth * 0.46f)
            Image(pictures.getValue(trouble.picture), null, Modifier.align(AbsoluteAlignment.TopLeft)
                .absoluteOffset(maxWidth * (if (note) 0.3f else 0.36f) - side / 2, maxHeight * 0.8f - side).size(side))
            if (solved) {
                val car = side * 0.9f
                Image(pictures.getValue(help), null, Modifier.align(AbsoluteAlignment.TopLeft)
                    .absoluteOffset(maxWidth * (1.25f - 0.5f * drive) - car / 2, maxHeight * 0.93f - car).size(car).testTag("help")
                    .graphicsLayer { scaleX = if (help == "service_van") -1f else 1f })
            }
            Text(trouble.story.text, Modifier.align(Alignment.TopCenter).padding(10.dp).background(Color.White, RoundedCornerShape(18.dp))
                .border(3.dp, Color(0xFFB8D4E3), RoundedCornerShape(18.dp))
                .answerClick(onPreview = { reader.preview(trouble.story) }) { reader.preview(trouble.story) }.padding(horizontal = 14.dp, vertical = 5.dp).testTag("story"),
                color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 27.sp, textAlign = TextAlign.Center)
            if (note && !solved) Column(Modifier.align(AbsoluteAlignment.CenterRight).padding(end = 10.dp, top = 30.dp).background(Color(0xFFFFF2A8), RoundedCornerShape(10.dp))
                .padding(8.dp).testTag("note"), Arrangement.spacedBy(4.dp)) {
                for (service in Service.entries.take(3)) Row(Modifier.answerClick(onPreview = { reader.preview(service.reading) }) { reader.preview(service.reading) },
                    Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    Image(pictures.getValue(service.vehicle), null, Modifier.size(minOf(46.dp, this@BoxWithConstraints.maxHeight * 0.17f)))
                    Text(service.number, color = Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, lineHeight = 28.sp)
                }
            }
        }

    @Composable
    private fun Phone(reader: BoardReader<Reading>, answer: (Boolean) -> Unit, modifier: Modifier) {
        val best = trouble.services.firstOrNull()?.number.orEmpty()
        val next = if (!hint.visible || best.isEmpty()) null else if (best == digits) '#' else if (best.startsWith(digits)) best[digits.length] else '<'
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(modifier.background(Color(0xFF2B2F3A), RoundedCornerShape(26.dp)).padding(10.dp), Arrangement.spacedBy(7.dp), Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().widthIn(max = 420.dp).weight(1f).background(Color(0xFFD8F0E4), RoundedCornerShape(12.dp)).testTag("screen")
                    .semantics { contentDescription = digits.ifEmpty { "ריק" } }, Alignment.Center) {
                    Text(digits.ifEmpty { "– – –" }, color = if (digits.isEmpty()) Color(0xFF9DB8AC) else Ink, fontFamily = Body, fontWeight = FontWeight.ExtraBold,
                        fontSize = 28.sp, lineHeight = 32.sp, style = TextStyle(letterSpacing = 6.sp))
                }
                for (row in listOf("123", "456", "789", "<0#")) Row(Modifier.fillMaxWidth().widthIn(max = 420.dp).weight(1f), Arrangement.spacedBy(8.dp)) {
                    for (key in row) {
                        val lit = key == next
                        val fill = if (lit) Color(0xFFE79D13) else if (key == '#') Color(0xFF2E8B45) else if (key == '<') Color(0xFF6B7783) else Color(0xFF4A5166)
                        Pressable(Modifier.weight(1f).fillMaxHeight(), fill, Color(0x55000000), tag = "key-$key",
                            onClick = {
                                when (key) {
                                    '#' -> call()?.let(answer)
                                    '<' -> erase()
                                    else -> press(key)
                                }
                            },
                            onPreview = { if (key == '#') reader.preview(dial) else if (key == '<') reader.preview(erase) }) {
                            Box(Modifier.fillMaxSize().semantics { if (!key.isDigit()) contentDescription = if (key == '#') dial.text else erase.text }, Alignment.Center) {
                                Text(if (key == '#') "✆" else if (key == '<') "⌫" else "$key", color = Color.White, fontFamily = if (key.isDigit()) Body else null,
                                    fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, lineHeight = 28.sp)
                            }
                        }
                    }
                }
                if (choose) Button(askAdult, hint.visible && trouble.services.isEmpty(), Color(0xFF8A5AAE), "adult", reader, Modifier.fillMaxWidth().widthIn(max = 420.dp).weight(1f)) { answer(askAdult()) }
            }
        }
    }

    @Composable
    private fun Talk(face: ImageBitmap, reader: BoardReader<Reading>, answer: (Boolean) -> Unit, modifier: Modifier) =
        Column(modifier.background(Color(0xFF2B2F3A), RoundedCornerShape(26.dp)).padding(10.dp), Arrangement.spacedBy(7.dp), Alignment.CenterHorizontally) {
            Image(face, null, Modifier.weight(1.8f).aspectRatio(1f).testTag("dispatcher"))
            for (say in listOf(Say.FOOD, Say.PLACE, Say.BYE, Say.STORY)) {
                val next = hint.visible && say.needed && say !in said
                Button(words(say), next, Color(if (say in said) 0xFF2E8B45 else 0xFF4A5166), "say-$say", reader, Modifier.fillMaxWidth().widthIn(max = 420.dp).weight(1f)) {
                    val before = said.size
                    val result = tell(say)
                    if (result == null && said.size > before) reader.preview(words(say))
                    result?.let(answer)
                }
            }
        }

    @Composable
    private fun Button(words: Reading, lit: Boolean, color: Color, tag: String, reader: BoardReader<Reading>, modifier: Modifier, onClick: () -> Unit) =
        Pressable(modifier, if (lit) Color(0xFFE79D13) else color, Color(0x55000000), tag = tag, onClick = onClick, onPreview = { reader.preview(words) }) {
            Box(Modifier.fillMaxSize(), Alignment.Center) {
                Text(words.text, color = Color.White, fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 23.sp, maxLines = 1,
                    style = TextStyle(textDirection = TextDirection.Rtl))
            }
        }
}
