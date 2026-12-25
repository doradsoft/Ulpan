package com.doradsoft.ulpan.tefillin

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Hand
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.weather.rememberPictures
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.sin

private val ready = Reading("בו|קר טוב!", "bˈo|keʁ tˈov")
private val inTheBag = Reading("ה|כול ב|תיק!", "ha|kˈol ba|tˈik")
private val weakHand = Reading("על ה|יד ה|ח|ל|שה", "ʔˈal ha|jˈad ha|χa|la|ʃˈa")
private val higher = Reading("ג|בו|ה יו|תר", "ɡa|vˈo|ha jo|tˈeʁ")
private val onTheHead = Reading("על ה|ראש", "ʔˈal ha|ʁˈoʃ")
private val onTheArm = Reading("על ה|זרו|ע", "ʔˈal ha|zʁˈo|ʔa")
private val onTheBody = Reading("על ה|גוף", "ʔˈal ha|ɡˈuf")
private val noTalk = Reading("לא מ|דב|רים ע|כשיו", "lˈo me|dab|ʁˈim ʔaχ|ʃˈav")
private val windQuestion = Reading("ש|בע כרי|כות", "ʃˈe|va kʁi|χˈot")
private val nextTo = Reading("ל|פי ה|ס|דר", "le|fˈi ha|sˈe|deʁ")
private val handQuestion = Reading("כור|כים על כף ה|יד", "koʁ|χˈim ʔˈal kˈaf ha|jˈad")
private val whatsUp = Reading("מה נש|מע?", "mˈa niʃ|mˈa")

/** The boy in the mirror of the player. He writes with the hand that holds the pencil, so the other arm is the weak one. */
@Composable
private fun Boy(lefty: Boolean, worn: List<Piece>, turns: Int, hand: Int, modifier: Modifier, content: @Composable BoxWithConstraintsScope.() -> Unit) {
    val pictures = rememberPictures(listOf("tefillin_boy", "tefillin_tallit_worn", "tefillin_yad_worn", "tefillin_rosh_worn", "pencil"))
    BoxWithConstraints(modifier.aspectRatio(400f / 450f)) {
        val wide = maxWidth
        val high = maxHeight
        Box(Modifier.fillMaxSize().graphicsLayer { scaleX = if (lefty) -1f else 1f }) {
            Image(pictures.getValue("tefillin_boy"), null, Modifier.fillMaxSize())
            for (piece in Piece.entries) if (piece in worn) Image(pictures.getValue("tefillin_${piece.name.lowercase()}_worn"), null, Modifier.fillMaxSize())
            Canvas(Modifier.fillMaxSize()) {
                fun strap(y: Float) = drawLine(Color(0xFF17181D), Offset(size.width * (0.86f - 0.17f * y), size.height * (0.004f + y)), Offset(size.width * (1.02f - 0.2f * y), size.height * (y - 0.004f)), size.height * 0.013f, StrokeCap.Round)
                for (i in 0 until turns) strap(0.72f + i * 0.0245f)
                for (i in 0 until hand) strap(0.9f + i * 0.021f)
            }
            Image(pictures.getValue("pencil"), null, Modifier.offset(wide * 0.06f, high * 0.8f).size(wide * 0.2f))
        }
        content()
    }
}

/** Where [spot] is on the picture. A boy who writes with his left hand is the same picture, mirrored. */
@Composable
private fun BoxWithConstraintsScope.at(spot: Spot, lefty: Boolean): Modifier {
    val x = if (lefty) 1 - spot.x else spot.x
    return Modifier.offset(maxWidth * (x - spot.width / 2), maxHeight * (spot.y - spot.height / 2)).size(maxWidth * spot.width, maxHeight * spot.height)
}

/**
 * Everything is put on in its order and in its place: the arm and its seven turns, the head, and then the turns of the hand.
 * Nothing is said between the arm and the head.
 */
internal class DressRound(val lefty: Boolean, val tallit: Boolean) : Challenge {
    val pieces = Piece.entries.filter { tallit || it != Piece.TALLIT }
    override val question get() = if (winding) windQuestion else if (handing) handQuestion else putOn
    override val source get() = if (winding) "כך נהוג. העבירו אצבע למעלה ולמטה, מהמרפק אל כף היד" else if (handing) "הכריכות על כף היד הן לפי המנהג, וכל כריכה טובה" else "על היד שלא כותבים בה, ובראש היכן שמתחיל השיער"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = pieces.map { it.reading } + pieces.dropLast(1).map { it.before } + listOf(weakHand, higher, onTheHead, onTheArm, onTheBody, noTalk, whatsUp, windQuestion, handQuestion, nextTo)
    override val completionReading get() = ready
    override val missReading get() = missed
    override val varietyKey get() = "dress$lefty$tallit"
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = worn.size + turns + hand

    internal var worn by mutableStateOf(emptyList<Piece>())
        private set
    internal var turns by mutableIntStateOf(0)
        private set
    internal var hand by mutableIntStateOf(0)
        private set
    internal val winding get() = Piece.YAD in worn && turns < TURNS
    internal val handing get() = Piece.ROSH in worn && hand < HAND_TURNS
    internal val next get() = pieces.getOrNull(worn.size)

    /** Somebody talks to the boy after the arm and before the head. */
    internal val disturbed get() = worn.lastOrNull() == Piece.YAD && !winding
    private var missed by mutableStateOf<Reading?>(null)
    private var attempt by mutableIntStateOf(0)

    private fun miss(reading: Reading): Boolean {
        missed = reading
        attempt++
        return false
    }

    internal fun put(piece: Piece, spot: Spot): Boolean? {
        val wanted = next
        if (piece in worn || wanted == null || winding) return null
        hint.dismiss()
        if (piece != wanted) return miss(wanted.before)
        val fault = when (piece) {
            Piece.TALLIT -> if (spot == Spot.CHEST || spot == Spot.STRONG_ARM || spot == Spot.WEAK_ARM) null else onTheBody
            Piece.YAD -> when (spot) {
                Spot.WEAK_ARM -> null
                Spot.WEAK_HAND -> higher
                Spot.STRONG_ARM, Spot.STRONG_HAND -> weakHand
                else -> onTheArm
            }
            Piece.ROSH -> when (spot) {
                Spot.HAIR -> null
                Spot.BROW -> higher
                else -> onTheHead
            }
        }
        if (fault != null) return miss(fault)
        worn = worn + piece
        return null
    }

    /** A pass over the arm at [place], which goes from 0 at the elbow to 1 at the wrist, or a tap. A turn far from the last one has to wait. */
    internal fun wind(place: Float?): Boolean? {
        hint.dismiss()
        if (handing) hand++
        else if (winding) {
            if (place != null && place * TURNS - turns !in -0.6f..2.2f) return miss(nextTo)
            turns++
        }
        return if (hand == HAND_TURNS) true else null
    }

    internal fun talk(): Boolean = miss(noTalk)

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(Piece.entries.map { it.picture } + "clean_boy")
        val places = remember { mutableStateMapOf<Spot, Rect>() }
        var over by remember { mutableStateOf<Spot?>(null) }
        var picked by remember { mutableStateOf<Piece?>(null) }
        val shake = rememberShake(attempt)
        val clock = rememberSceneClock()
        fun act(result: Boolean?) {
            if (!solved) result?.let(answer)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(listOf(Color(0xFF8FD3F4), Color(0xFFFFE7B8)))), Alignment.BottomCenter) {
                    if (!solved && (winding || handing)) ArmScene(turns, hand.takeIf { handing }, lefty, hint.visible, { shake.value }, { reader.preview(question) }) { act(wind(it)) }
                    else Boy(lefty, if (solved) pieces else worn, if (solved) TURNS else turns, if (solved) HAND_TURNS else hand, Modifier.padding(top = 8.dp)) {
                        for (spot in Spot.entries) {
                            val lit = !solved && (over == spot || hint.visible && (next == Piece.YAD && spot == Spot.WEAK_ARM || next == Piece.ROSH && spot == Spot.HAIR || next == Piece.TALLIT && spot == Spot.CHEST))
                            Box(at(spot, lefty).background(if (lit) Color(0x88FFC23C) else Color.Transparent, RoundedCornerShape(18.dp)).onGloballyPositioned { places[spot] = it.boundsInRoot() }
                                .answerClick(enabled = !solved, onPreview = { reader.preview(spot.reading) }) { picked?.takeIf { it !in worn }?.let { act(put(it, spot)) } ?: reader.preview(spot.reading) }.testTag("spot-$spot"))
                        }
                    }
                    if (disturbed && !solved) Pressable(Modifier.align(Alignment.TopStart).padding(8.dp).size(116.dp, 92.dp).graphicsLayer { translationY = sin(clock.floatValue * 3) * 4.dp.toPx() }, Color.White, Color(0x33000000), tag = "friend", onPreview = { reader.preview(whatsUp) }, onClick = { act(talk()) }) {
                        Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                            Image(pictures.getValue("clean_boy"), null, Modifier.size(50.dp))
                            Line(whatsUp.text + "\u200F", 17.sp, lines = 1)
                        }
                    }
                }
                if (!solved && !winding && !handing) Hand(pieces.indices.toList(), { pieces[it] !in worn }, 104.dp, 3) { i, modifier ->
                    val piece = pieces[i]
                    DragCard("piece-$piece", piece.reading, picked == piece || hint.visible && piece == next, if (piece == next) shake.value else 0f, places, reader, { over = it }, { act(put(piece, it)) }, {
                        picked = piece
                        reader.preview(piece.reading)
                    }, modifier) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(pictures.getValue(piece.picture), null, Modifier.height(62.dp))
                            Line(piece.reading.text, 18.sp, lines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** What was put on last comes off first, so the head never stays without the arm. */
internal class UndressRound(val lefty: Boolean, val tallit: Boolean) : Challenge {
    val pieces = Piece.entries.filter { tallit || it != Piece.TALLIT }
    override val question = takeOff
    override val source = "של ראש אף פעם לא נשארות לבד"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = pieces.map { it.reading } + pieces.drop(1).map { it.before }
    override val completionReading get() = inTheBag
    override val missReading get() = worn.lastOrNull()?.let({ it.before })
    override val varietyKey get() = "undress$lefty$tallit"
    override val hint = TimedHint(6000)
    override val minimumHeight = 560.dp
    override val progressValue get() = pieces.size - worn.size

    internal var worn by mutableStateOf(pieces)
        private set
    private var attempt by mutableIntStateOf(0)

    internal fun take(piece: Piece): Boolean? {
        if (piece !in worn) return null
        hint.dismiss()
        if (piece != worn.last()) {
            attempt++
            return false
        }
        worn = worn - piece
        return if (worn.isEmpty()) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val pictures = rememberPictures(Piece.entries.map { it.picture } + "tefillin_bag")
        val places = remember { mutableStateMapOf<Unit, Rect>() }
        var over by remember { mutableStateOf(false) }
        val shake = rememberShake(attempt)
        fun act(result: Boolean?) {
            if (!solved) result?.let(answer)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                Box(Modifier.fillMaxWidth().weight(1f).zIndex(1f).background(Brush.verticalGradient(listOf(Color(0xFF8FD3F4), Color(0xFFFFE7B8))), RoundedCornerShape(24.dp)), Alignment.BottomCenter) {
                    Boy(lefty, if (solved) emptyList() else worn, if (Piece.YAD in worn && !solved) TURNS else 0, if (Piece.ROSH in worn && !solved) HAND_TURNS else 0, Modifier.padding(top = 8.dp)) {
                        for (piece in worn) if (!solved) {
                            val spot = if (piece == Piece.ROSH) Spot.HAIR else if (piece == Piece.YAD) Spot.WEAK_ARM else Spot.CHEST
                            DragHandle("worn-$piece", piece, pictures, hint.visible && piece == worn.last(), if (piece == worn.last()) shake.value else 0f, places, { over = it }, { act(take(piece)) }, { reader.preview(piece.reading) }, at(spot, lefty))
                        }
                    }
                }
                Row(Modifier.align(Alignment.CenterHorizontally).height(112.dp).background(if (over) Color(0xFFFFD35A) else Color(0xFF2F4F8A), RoundedCornerShape(20.dp)).onGloballyPositioned { places[Unit] = it.boundsInRoot() }.padding(10.dp).testTag("bag"), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    Image(pictures.getValue("tefillin_bag"), null, Modifier.size(88.dp))
                    for (piece in pieces.reversed()) Box(Modifier.size(70.dp)) { if (solved || piece !in worn) Image(pictures.getValue(piece.picture), piece.reading.text, Modifier.fillMaxSize()) }
                }
            }
        }
    }
}

/** A worn piece that follows the finger to the bag. A tap takes it off as well. */
@Composable
private fun DragHandle(tag: String, piece: Piece, pictures: Map<String, ImageBitmap>, lit: Boolean, shake: Float, places: Map<Unit, Rect>, hover: (Boolean) -> Unit, take: () -> Unit, preview: () -> Unit, modifier: Modifier) {
    var drag by remember { mutableStateOf(Offset.Zero) }
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val onTake by rememberUpdatedState(take)
    fun inside() = places[Unit]?.overlaps(bounds.translate(drag)) == true
    Box(modifier.zIndex(if (drag == Offset.Zero) 0f else 2f).onGloballyPositioned { bounds = it.boundsInRoot() }.teaches("card") { size ->
        val middle = Offset(size.width / 2, size.height / 2)
        places[Unit]?.let { listOf(middle, middle + (it.center - bounds.center) * 0.6f) }.orEmpty()
    }.pointerInput(piece) {
        detectDragGestures(onDragCancel = {
            drag = Offset.Zero
            hover(false)
        }, onDragEnd = {
            if (inside()) onTake()
            drag = Offset.Zero
            hover(false)
        }) { change, move ->
            change.consume()
            drag += move
            hover(inside())
        }
    }.answerClick(onPreview = preview, onClick = take).graphicsLayer { translationX = sin(shake * 22f) * 10.dp.toPx() * shake }
        .background(if (lit) Color(0x88FFC23C) else Color.Transparent, RoundedCornerShape(18.dp)).semantics { contentDescription = piece.reading.text }.testTag(tag)) {
        if (drag != Offset.Zero) Image(pictures.getValue(piece.picture), null, Modifier.fillMaxSize().graphicsLayer {
            translationX = drag.x
            translationY = drag.y
            scaleX = 1.3f
            scaleY = 1.3f
        })
    }
}
