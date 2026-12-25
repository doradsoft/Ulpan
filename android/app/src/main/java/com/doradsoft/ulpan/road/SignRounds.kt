package com.doradsoft.ulpan.road

import androidx.compose.animation.core.*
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.science.illustration
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import kotlin.random.Random

/** Israeli road signs, each with a drawn place that needs it. Keep in sync with SwiftUI. */
internal enum class RoadSign(val reading: Reading, val picture: String, val place: String, val street: Reading) {
    CROSSWALK(crosswalkName, "sign_crosswalk", "place_crosswalk", Reading("פ|סים ל|ב|נים", "pa|sˈim le|va|nˈim")),
    CHILDREN(Reading("ז|הי|רות, י|ל|דים", "ze|hi|ʁˈut je|la|dˈim"), "sign_children", "place_school", Reading("י|ל|דים ל|יד בית ס|פר", "je|la|dˈim le|jˈad bˈejt sˈe|feʁ")),
    STOP(Reading("ע|צור", "ʔa|tsˈoʁ"), "sign_stop", "place_junction", Reading("קו ל|בן לפ|ני צו|מת", "kˈav la|vˈan lif|nˈej tsˈo|met")),
    BIKE_PATH(Reading("שביל או|פ|נ|יים", "ʃvˈil ʔo|fa|nˈa|jim"), "sign_bike_path", "place_bike_path", Reading("שביל א|דום", "ʃvˈil ʔa|dˈom")),
    RAILWAY(Reading("פ|סי ר|כ|בת", "pa|sˈej ʁa|kˈe|vet"), "sign_railway", "place_railway", Reading("כביש ש|חו|צה מ|סי|לה", "kvˈiʃ ʃe|χo|tsˈe me|si|lˈa")),
    LIGHT(Reading("רמ|זור ל|פ|ני|נו", "ʁam|zˈoʁ le|fa|nˈej|nu"), "sign_light", "place_lights", Reading("צו|מת עם רמ|זו|רים", "tsˈo|met ʔˈim ʁam|zo|ʁˈim")),
    BUMP(Reading("פס ה|א|טה", "pˈas ha|ʔa|tˈa"), "sign_bump", "place_bump", Reading("פס בו|לט ב|כביש", "pˈas bo|lˈet ba|kvˈiʃ")),
    PARKING(Reading("ח|נ|יה", "χa|na|jˈa"), "sign_parking", "place_car_park", Reading("מ|כו|ני|ות ב|שו|רה", "me|χo|ni|jˈot be|ʃu|ʁˈa")),
    NO_ENTRY(Reading("אין כני|סה", "ʔˈejn kni|sˈa"), "sign_no_entry", "place_one_way", Reading("מ|כו|ני|ות ב|אות מו|ל|נו", "me|χo|ni|jˈot ba|ʔˈot mu|lˈe|nu")),
    ROUNDABOUT(Reading("מ|ע|גל תנו|עה", "ma|ʔa|ɡˈal tnu|ʔˈa"), "sign_roundabout", "place_roundabout", Reading("כי|כר", "ki|kˈaʁ")),
    DEAD_END(Reading("ד|רך ל|לא מו|צא", "dˈe|ʁeχ le|lˈo mo|tsˈa"), "sign_dead_end", "place_dead_end", Reading("קיר ב|סוף ה|ד|רך", "kˈiʁ be|sˈof ha|dˈe|ʁeχ")),
    NO_STOPPING(Reading("אין ע|צי|רה", "ʔˈejn ʔa|tsi|ʁˈa"), "sign_no_stopping", "place_curb", Reading("מד|ר|כה א|דו|מה ל|ב|נה", "mid|ʁa|χˈa ʔa|du|mˈa le|va|nˈa")),
}

private val putQuestion = Reading("ה|צי|בו את ה|תמ|רו|רים", "ha|tsˈi|vu ʔˈet ha|tam|ʁu|ʁˈim")

/** The player puts every sign on the post of the street that needs it. */
internal class SignRound(val signs: List<RoadSign>, val tray: List<RoadSign>) : Challenge {
    override val question = putQuestion
    override val source = "התבוננו ברחובות: מה הנהגים צריכים לדעת כאן?"
    override val readings get() = signs.flatMap { listOf(it.reading, it.street) }
    override val completionReading get() = last?.reading
    override val missReading get() = missed?.reading
    override val varietyKey get() = signs.joinToString(",")
    override val hint = TimedHint(4200)
    override val minimumHeight = 600.dp
    override val progressValue get() = placed.size

    internal var placed by mutableStateOf(emptySet<RoadSign>())
        private set
    private var picked by mutableStateOf<RoadSign?>(null)
    private var last by mutableStateOf<RoadSign?>(null)
    private var missed by mutableStateOf<RoadSign?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun pick(sign: RoadSign) {
        if (sign !in placed) picked = sign
    }

    /** Returns false on the wrong post, and true when every street has its sign. */
    internal fun put(sign: RoadSign, place: RoadSign): Boolean? {
        if (sign in placed || place in placed) return null
        hint.dismiss()
        picked = null
        if (sign != place) {
            missed = sign
            attempt++
            return false
        }
        missed = null
        last = sign
        placed = placed + sign
        return if (placed.size == signs.size) true else null
    }

    override fun onNumber(index: Int): Boolean? {
        tray.getOrNull(index)?.let(::pick)
        return null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val assets = LocalContext.current.assets
        val pictures = remember { signs.flatMap { listOf(it.picture, it.place) }.associateWith { checkNotNull(assets.illustration("object_$it")) { it } } }
        val places = remember { mutableStateMapOf<RoadSign, Rect>() }
        var over by remember { mutableStateOf<RoadSign?>(null) }
        val hinted = if (hint.visible) picked ?: tray.firstOrNull { it !in placed } else null
        fun give(sign: RoadSign, place: RoadSign) {
            val before = placed.size
            val result = put(sign, place)
            if (result == null && placed.size > before) reader.preview(sign.reading)
            result?.let(answer)
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), Alignment.Center) {
                val columns = if (maxWidth > maxHeight * 1.5f) minOf(3, signs.size) else if (signs.size == 3 || maxWidth < 300.dp) 1 else 2
                val rows = signs.chunked(columns)
                val height = minOf((maxHeight - 8.dp * (rows.size - 1)) / rows.size, (maxWidth - 8.dp * (columns - 1)) / columns / 1.2f)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    for (row in rows) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (place in row) Street(place, pictures, solved || place in placed, over == place || hinted == place || picked != null && place !in placed,
                            Modifier.size(minOf(height * 1.6f, (this@BoxWithConstraints.maxWidth - 8.dp * (columns - 1)) / columns), height)
                                .onGloballyPositioned { places[place] = it.boundsInRoot() }
                                .answerClick(enabled = !solved && place !in placed, onPreview = { reader.preview(place.street) }) { picked?.let { give(it, place) } ?: reader.preview(place.street) })
                    }
                }
            }
            if (!solved) {
                val shake = rememberShake(attempt)
                Row(Modifier.fillMaxWidth().zIndex(1f).background(Color(0xFFE8D8BC), RoundedCornerShape(20.dp)).padding(8.dp),
                    Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                    for (sign in tray) {
                        val size = Modifier.weight(1f, fill = false).widthIn(max = 108.dp).aspectRatio(1f)
                        if (sign in placed) Spacer(size) else DragCard("sign-$sign", sign.reading, sign == picked || sign == hinted, if (sign == missed) shake.value else 0f, places, reader,
                            { over = it }, { give(sign, it) }, { pick(sign); reader.preview(sign.reading) }, size) {
                            Image(pictures.getValue(sign.picture), null, Modifier.fillMaxSize(0.84f))
                        }
                    }
                }
            }
        }
    }

    /** A street with an empty post, or with its sign. */
    @Composable
    private fun Street(place: RoadSign, pictures: Map<String, ImageBitmap>, full: Boolean, lit: Boolean, modifier: Modifier) {
        val land = remember { Animatable(if (full) 1f else 0f) }
        LaunchedEffect(full) { if (full) land.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 320f)) }
        val shape = RoundedCornerShape(18.dp)
        BoxWithConstraints(modifier.clip(shape).testTag("street-$place").semantics { contentDescription = if (full) place.reading.text else "רחוב בלי תמרור" }) {
            Image(pictures.getValue(place.place), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            val tall = maxHeight
            val side = tall * 0.5f
            Box(Modifier.align(AbsoluteAlignment.CenterRight).padding(end = 6.dp).size(side, tall), Alignment.TopCenter) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRoundRect(Color(0xFF8E97A5), Offset(size.width * 0.46f, size.height * 0.3f), androidx.compose.ui.geometry.Size(size.width * 0.08f, size.height * 0.68f))
                    if (!full) {
                        drawCircle(Color.White.copy(alpha = if (lit) 0.95f else 0.75f), size.width * 0.44f, Offset(size.width / 2, size.height * 0.3f))
                        drawCircle(if (lit) Color(0xFFE79D13) else Color(0xFF8E97A5), size.width * 0.44f, Offset(size.width / 2, size.height * 0.3f),
                            style = Stroke((if (lit) 4 else 2).dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx()))))
                    }
                }
                if (full) Image(pictures.getValue(place.picture), null, Modifier.offset(y = tall * 0.05f).size(side).graphicsLayer {
                    scaleX = land.value
                    scaleY = land.value
                })
                else Text("?", Modifier.padding(top = (tall * 0.3f - 22.dp).coerceAtLeast(0.dp)), color = Color(0xFF5C6675), fontFamily = Body, fontWeight = FontWeight.ExtraBold,
                    fontSize = 32.sp, lineHeight = 44.sp)
            }
        }
    }
}

/** The shape of a sign tells what it does. */
internal enum class SignShape(val reading: Reading, val picture: String, val blue: Boolean) {
    TRIANGLE(Reading("מ|שו|לש מז|היר", "me|ʃu|lˈaʃ maz|hˈiʁ"), "shape_triangle", false),
    RED_CIRCLE(Reading("עי|גול א|דום או|סר", "ʔi|ɡˈul ʔa|dˈom ʔo|sˈeʁ"), "shape_red_circle", false),
    BLUE_CIRCLE(Reading("עי|גול כ|חול מו|רה", "ʔi|ɡˈul ka|χˈol mo|ʁˈe"), "shape_blue_circle", true),
    BLUE_SQUARE(Reading("רי|בו|ע כ|חול מו|די|ע", "ʁi|bˈu|a ka|χˈol mo|dˈi|a"), "shape_blue_square", true),
}

internal enum class SignSymbol(val picture: String, val word: String) {
    CHILDREN("symbol_children", "ילדים"), BICYCLE("symbol_bicycle", "אופניים"), TRAIN("symbol_train", "רכבת"), LIGHT("symbol_light", "רמזור"),
    NUMBER("symbol_number", "חמישים"), LETTER("symbol_letter", "חניה"), ARROW("symbol_arrow", "חץ"), PERSON("symbol_person", "הולך רגל"),
}

internal enum class SignOrder(val reading: Reading, val shape: SignShape, val symbol: SignSymbol, val picture: String) {
    CHILDREN(Reading("הז|הי|רו: י|ל|דים ב|ד|רך", "haz|hˈi|ʁu je|la|dˈim ba|dˈe|ʁeχ"), SignShape.TRIANGLE, SignSymbol.CHILDREN, "sign_children"),
    TRAIN(Reading("הז|הי|רו: ר|כ|בת ל|פ|ני|נו", "haz|hˈi|ʁu ʁa|kˈe|vet le|fa|nˈej|nu"), SignShape.TRIANGLE, SignSymbol.TRAIN, "sign_railway"),
    LIGHT(Reading("הז|הי|רו: רמ|זור ל|פ|ני|נו", "haz|hˈi|ʁu ʁam|zˈoʁ le|fa|nˈej|nu"), SignShape.TRIANGLE, SignSymbol.LIGHT, "sign_light"),
    BIKES(Reading("הז|הי|רו: או|פ|נ|יים ב|ד|רך", "haz|hˈi|ʁu ʔo|fa|nˈa|jim ba|dˈe|ʁeχ"), SignShape.TRIANGLE, SignSymbol.BICYCLE, "sign_bikes"),
    SPEED(Reading("אס|רו: לא מ|הר מ|ח|מי|שים", "ʔis|ʁˈu lˈo ma|hˈeʁ me|χa|mi|ʃˈim"), SignShape.RED_CIRCLE, SignSymbol.NUMBER, "sign_speed"),
    BIKE_PATH(Reading("הו|רו: כאן רק או|פ|נ|יים", "ho|ʁˈu kˈan ʁˈak ʔo|fa|nˈa|jim"), SignShape.BLUE_CIRCLE, SignSymbol.BICYCLE, "sign_bike_path"),
    STRAIGHT(Reading("הו|רו: נוס|עים י|שר", "ho|ʁˈu nos|ʔˈim ja|ʃˈaʁ"), SignShape.BLUE_CIRCLE, SignSymbol.ARROW, "sign_straight"),
    PARKING(Reading("הו|די|עו: כאן חנ|יון", "ho|dˈi|ʔu kˈan χan|jˈon"), SignShape.BLUE_SQUARE, SignSymbol.LETTER, "sign_parking"),
    CROSSWALK(Reading("הו|די|עו: מ|ע|בר ח|צי|יה", "ho|dˈi|ʔu ma|ʔa|vˈaʁ χa|tsi|jˈa"), SignShape.BLUE_SQUARE, SignSymbol.PERSON, "sign_crosswalk"),
}

/** A sign factory: a shape and a symbol are pressed into the ordered sign. */
internal class PressRound(val order: SignOrder, val symbols: List<SignSymbol>, private val key: Boolean) : Challenge {
    override val question = order.reading
    override val source = if (key) "משולש מזהיר, עיגול אדום אוסר, עיגול כחול מורה, ריבוע כחול מודיע" else "בחרו צורה, ואז סמל"
    override val readings get() = SignShape.entries.map { it.reading }
    override val completionReading get() = order.reading
    override val missReading get() = missed?.reading
    override val varietyKey get() = "$order"
    override val hint = TimedHint(4200)
    override val minimumHeight = 560.dp

    internal var shape by mutableStateOf<SignShape?>(null)
        private set
    internal var symbol by mutableStateOf<SignSymbol?>(null)
        private set
    private var missed by mutableStateOf<SignShape?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun choose(next: SignShape): Boolean? {
        shape = next
        return press()
    }

    internal fun choose(next: SignSymbol): Boolean? {
        symbol = next
        return press()
    }

    /** The wrong part falls off, and the right one stays. */
    private fun press(): Boolean? {
        hint.dismiss()
        if (shape == null || symbol == null) return null
        if (shape == order.shape && symbol == order.symbol) return true
        missed = shape.takeIf { it != order.shape }
        if (shape != order.shape) shape = null
        if (symbol != order.symbol) symbol = null
        attempt++
        return false
    }

    override fun onNumber(index: Int): Boolean? = SignShape.entries.getOrNull(index)?.let(::choose)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val assets = LocalContext.current.assets
        val pictures = remember {
            (SignShape.entries.map { it.picture } + symbols.map { it.picture } + order.picture).associateWith { checkNotNull(assets.illustration("object_$it")) { it } }
        }
        val shake = rememberShake(attempt)
        val stamp = remember { Animatable(1f) }
        LaunchedEffect(shape, symbol, solved) {
            stamp.snapTo(1.25f)
            stamp.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 380f))
        }
        Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            BoxWithConstraints(Modifier.widthIn(max = 560.dp).fillMaxWidth().weight(1f), Alignment.Center) {
                val side = minOf(maxWidth * 0.62f, maxHeight * 0.74f)
                Canvas(Modifier.fillMaxSize()) {
                    // The arch of the press, and the belt below it.
                    val post = 26.dp.toPx()
                    drawRoundRect(Color(0xFF3E4756), Offset(size.width * 0.06f, 0f), androidx.compose.ui.geometry.Size(size.width * 0.88f, post * 1.3f), androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()))
                    for (x in listOf(0.08f, 0.92f)) drawRect(Color(0xFF5C6675), Offset(size.width * x - post / 2, post), androidx.compose.ui.geometry.Size(post, size.height - post))
                    drawRoundRect(Color(0xFF20242C), Offset(0f, size.height - post * 1.1f), androidx.compose.ui.geometry.Size(size.width, post * 1.1f), androidx.compose.ui.geometry.CornerRadius(post / 2))
                    for (i in 0..11) drawCircle(Color(0xFF8E97A5), post * 0.28f, Offset(size.width * (i + 0.5f) / 12, size.height - post * 0.55f))
                    for (i in 0..7) drawRect(if (i % 2 == 0) Color(0xFFFFD447) else Color(0xFF20242C), Offset(size.width * (0.1f + 0.1f * i), post * 0.4f), androidx.compose.ui.geometry.Size(size.width * 0.1f, post * 0.5f))
                }
                Box(Modifier.size(side).testTag("press").graphicsLayer {
                    translationX = kotlin.math.sin(shake.value * 22f) * 10.dp.toPx() * shake.value
                    scaleX = stamp.value
                    scaleY = stamp.value
                }, Alignment.Center) {
                    if (solved) Image(pictures.getValue(order.picture), order.reading.text, Modifier.fillMaxSize())
                    else {
                        val base = shape
                        if (base != null) Image(pictures.getValue(base.picture), null, Modifier.fillMaxSize())
                        else Canvas(Modifier.fillMaxSize(0.9f)) {
                            drawCircle(Color.White.copy(alpha = 0.8f))
                            drawCircle(Color(0xFF8E97A5), style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 7.dp.toPx()))))
                        }
                        symbol?.let { Symbol(it, pictures, base?.blue == true, Modifier.offset(y = if (base == SignShape.TRIANGLE) side * 0.13f else 0.dp)
                            .size(side * if (it == SignSymbol.PERSON) 0.72f else if (base == SignShape.TRIANGLE) 0.32f else 0.5f)) }
                    }
                }
            }
            if (!solved) {
                Choices(SignShape.entries, { it == shape || hint.visible && shape != order.shape && it == order.shape }, { it.reading }, reader, "shape", { choose(it)?.let(answer) }) {
                    Image(pictures.getValue(it.picture), null, Modifier.fillMaxSize(0.82f))
                }
                Choices(symbols, { it == symbol || hint.visible && shape == order.shape && it == order.symbol }, { null }, reader, "symbol", { choose(it)?.let(answer) }) {
                    Symbol(it, pictures, false, Modifier.fillMaxSize(0.74f))
                }
            }
        }
    }

    @Composable
    private fun Symbol(symbol: SignSymbol, pictures: Map<String, ImageBitmap>, white: Boolean, modifier: Modifier) {
        val plain = symbol == SignSymbol.LIGHT || symbol == SignSymbol.PERSON
        Image(pictures.getValue(symbol.picture), null, modifier, colorFilter = if (white && !plain) ColorFilter.tint(Color.White) else null)
    }

    @Composable
    private fun <T : Enum<T>> Choices(
        all: List<T>, lit: (T) -> Boolean, name: (T) -> Reading?, reader: BoardReader<Reading>, tag: String, choose: (T) -> Unit, content: @Composable (T) -> Unit,
    ) {
        Row(Modifier.widthIn(max = 480.dp).fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            for (one in all) {
                val shape = RoundedCornerShape(18.dp)
                val words = name(one)
                Box(Modifier.weight(1f, fill = false).widthIn(max = 100.dp).aspectRatio(1f).clip(shape).background(Color(0xFFF1E9DA))
                    .border(if (lit(one)) 5.dp else 2.dp, if (lit(one)) Color(0xFFE79D13) else Color(0xFFC9AE80), shape)
                    .answerClick(onPreview = { words?.let(reader::preview) }) { choose(one) }.testTag("$tag-$one")
                    .semantics { contentDescription = words?.text ?: (one as SignSymbol).word }, Alignment.Center) { content(one) }
            }
        }
    }
}

/** What the last mistake was about, above a street. */
@Composable
internal fun BoxScope.RuleSign(rule: Reading) {
    Text(rule.text, Modifier.align(Alignment.TopCenter).padding(8.dp).zIndex(2f).background(Color.White, RoundedCornerShape(14.dp))
        .border(3.dp, Color(0xFFD3202B), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 5.dp).testTag("rule"), color = Ink,
        fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 25.sp, textAlign = TextAlign.Center)
}

internal fun signRound(pool: List<RoadSign>, count: Int, used: MutableSet<RoadSign>, random: Random): SignRound {
    val signs = (pool - used).shuffled(random).take(count)
    used += signs
    return SignRound(signs, signs.shuffled(random))
}

internal fun pressRounds(count: Int, random: Random): List<PressRound> {
    val shapes = SignShape.entries.shuffled(random).take(count)
    return shapes.mapIndexed { i, shape ->
        val order = SignOrder.entries.filter { it.shape == shape }.random(random)
        PressRound(order, ((SignSymbol.entries - order.symbol).shuffled(random).take(3) + order.symbol).shuffled(random), key = i == 0)
    }
}
