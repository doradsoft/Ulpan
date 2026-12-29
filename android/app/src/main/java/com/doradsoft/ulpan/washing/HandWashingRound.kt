package com.doradsoft.ulpan.washing

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.TimedHint
import com.doradsoft.ulpan.science.illustration
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.teaches
import kotlin.random.Random
import kotlinx.coroutines.delay

/** The player's own hands. [middle] is on a board 400 units wide, and right is on the right in every layout direction. */
internal enum class Hand(val reading: Reading, val middle: Float) {
    RIGHT(Reading("י|מין", "ja|mˈin"), 290f),
    LEFT(Reading("שמאל", "smˈol"), 110f),
}

/** Three pours on each hand. */
internal const val POURS = 6
internal const val POUR_MILLIS = 700

/** The right hand comes first, and then the hands take turns (או״ח ד׳, י׳). */
internal fun nextHand(poured: Int) = if (poured % 2 == 0) Hand.RIGHT else Hand.LEFT

/** How many times this hand was washed. */
internal fun Hand.washed(poured: Int) = if (this == Hand.RIGHT) (poured + 1) / 2 else poured / 2

/**
 * The hand under a dragged cup. A cup that already poured there has to pass near the middle
 * of the board before it can pour on the same hand again.
 */
internal fun handUnder(x: Float, used: Hand?): Hand? = when {
    x >= (if (used == Hand.RIGHT) 215f else 245f) -> Hand.RIGHT
    x <= (if (used == Hand.LEFT) 185f else 155f) -> Hand.LEFT
    else -> null
}

/** The help fades: the next hand glows at once, then only after a wait. */
internal fun glowDelay(round: Int, poured: Int) = if (poured == 0) 0L else listOf(0L, 2500L, 5000L)[round]

internal data class Look(val skin: Color, val edge: Color, val sleeve: Color, val wall: Color)

private val skins = listOf(0xFFFBD7B8 to 0xFFC28458, 0xFFF0BF95 to 0xFFAD7044, 0xFFD9A077 to 0xFF8F5A35)
private val sleeves = listOf(0xFFE4573D, 0xFF3D9A8B, 0xFF7A63C7, 0xFFE5A02B, 0xFF4C86D6)
private val walls = listOf(0xFFDFF1EC, 0xFFFDECCB, 0xFFE9E4FB, 0xFFDCEBFB)

/** Three children wash in turn. No color repeats within a game. */
@Suppress("UNUSED_PARAMETER")
internal fun handWashingRounds(level: Difficulty, random: Random): List<HandWashingRound> {
    val sleeve = sleeves.shuffled(random)
    val wall = walls.shuffled(random)
    return skins.shuffled(random).mapIndexed { i, (skin, edge) ->
        HandWashingRound(i, Look(Color(skin), Color(edge), Color(sleeve[i]), Color(wall[i])))
    }
}

/** A new identity for every pour restarts the water. */
internal class Pour(val hand: Hand, val missed: Boolean)

internal class HandWashingRound(private val index: Int, val look: Look) : Challenge {
    override val question = Reading("פ|עם י|מין, פ|עם שמאל, ש|לוש פ|ע|מים", "pˈa|ʔam ja|mˈin, pˈa|ʔam smˈol, ʃa|lˈoʃ pe|ʔa|mˈim")
    override val readings = Hand.entries.map { it.reading }
    override val completionReading = Hand.LEFT.reading
    override val source = "מתחילים ביד ימין. אותה יד פעמיים? חוזרים להתחלה"
    override val varietyKey get() = look.toString()
    override val hint = TimedHint(4200)
    override val minimumHeight = 520.dp

    var poured by mutableIntStateOf(0)
        private set
    var stream by mutableStateOf<Pour?>(null)
        private set
    /** The count that the last mistake emptied. */
    var spilled by mutableIntStateOf(0)
        private set
    /** Every good pour is progress, also after a mistake. */
    override var progressValue by mutableIntStateOf(0)
        private set
    /** Where the player holds the cup. */
    internal var cup by mutableStateOf<Offset?>(null)
        private set
    private var used: Hand? = null

    /** Returns false when the turn is broken. Nothing happens while the water still runs. */
    fun pour(hand: Hand): Boolean? {
        if (stream != null || poured == POURS) return null
        hint.dismiss()
        val missed = hand != nextHand(poured)
        stream = Pour(hand, missed)
        if (missed) {
            spilled = poured
            poured = 0
            return false
        }
        spilled = 0
        poured++
        progressValue++
        return null
    }

    /** The water has run down. Returns true after the last pour. */
    fun settle(): Boolean? {
        if (stream == null) return null
        stream = null
        return if (poured == POURS) true else null
    }

    fun hold(at: Offset?) {
        if (cup == null || at == null) used = null
        cup = at
    }

    /** The hand that a dragged cup reached now. */
    fun reached(): Hand? {
        val under = handUnder((cup ?: return null).x, used)
        if (under != used) used = null
        if (stream != null || under == null || used != null) return null
        used = under
        return under
    }

    private fun wash(hand: Hand, reader: BoardReader<Reading>): Boolean? {
        val before = progressValue
        val result = pour(hand)
        if (progressValue > before && poured < POURS) reader.preview(hand.reading)
        return result
    }

    override fun onNumber(index: Int, reader: BoardReader<Reading>): Boolean? =
        Hand.entries.getOrNull(index)?.let { wash(it, reader) }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val assets = LocalContext.current.assets
        val picture = remember { checkNotNull(assets.illustration("object_natla")) }
        val check by rememberUpdatedState(answer)
        val voice by rememberUpdatedState(reader)
        val water = remember { Animatable(0f) }
        val spill = remember { Animatable(1f) }
        fun reach() {
            reached()?.let { wash(it, voice) }?.let(check)
        }
        LaunchedEffect(stream) {
            if (stream != null) {
                water.snapTo(0f)
                water.animateTo(1f, tween(POUR_MILLIS, easing = LinearEasing))
                settle()?.let(check)
            } else reach()
        }
        LaunchedEffect(stream) {
            if (stream?.missed == true) {
                spill.snapTo(0f)
                spill.animateTo(1f, tween(900, easing = LinearEasing))
            }
        }
        var glowing by remember { mutableStateOf(false) }
        LaunchedEffect(stream, solved) {
            glowing = false
            if (stream == null && !solved) {
                delay(glowDelay(index, poured))
                glowing = true
            }
        }
        val pulse by rememberInfiniteTransition(label = "glow").animateFloat(0.45f, 1f,
            infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "glow")
        val target = stream?.let { Offset(it.hand.middle + if (it.hand == Hand.RIGHT) -44f else 44f, 104f) }
        val turn by animateFloatAsState(stream?.let { if (it.hand == Hand.RIGHT) 62f else -62f } ?: 0f, tween(160), label = "turn")
        val free = target ?: cup.takeIf { !solved } ?: CUP_HOME
        val moved by animateOffsetAsState(free, if (cup != null && stream == null) snap() else tween(160), label = "cup")
        BoxWithConstraints(Modifier.fillMaxSize(), Alignment.Center) {
            val width = minOf(maxWidth, maxHeight * (BOARD_WIDTH / BOARD_HEIGHT), 620.dp)
            val unit = width / BOARD_WIDTH
            Box(Modifier.size(width, unit * BOARD_HEIGHT).clip(RoundedCornerShape(24.dp)).testTag("washing-board")) {
                Canvas(Modifier.fillMaxSize()) {
                    washing(
                        look, if (solved) POURS else poured,
                        glow = nextHand(poured).takeIf { !solved && stream == null && (glowing || hint.visible) }, pulse = pulse,
                        stream = stream, water = water.value, spilled = spilled, spill = spill.value,
                        cup = moved, turn = turn, picture = picture, solved = solved,
                    )
                }
                for (hand in Hand.entries) Box(
                    Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(unit * (hand.middle - 88), unit * 165).size(unit * 176, unit * 275)
                        .testTag("hand-${hand.name}")
                        .answerClick(enabled = !solved, onPreview = { reader.preview(hand.reading) }) { wash(hand, reader)?.let(answer) }
                        .semantics { contentDescription = "יד ${hand.reading.text}, ${hand.washed(if (solved) POURS else poured)} מתוך 3" },
                )
                // The place of the cup stays still and only the drawn cup follows the finger.
                if (!solved) Box(
                    Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset(unit * (CUP_HOME.x - 60), unit * (CUP_HOME.y - 60)).size(unit * 120)
                        .testTag("washing-cup").semantics { contentDescription = "כלי" }
                        .teaches("cup", true, 0.5f to 0.6f, 1.2f to 0.9f)
                        .pointerInput(Unit) {
                            detectDragGestures(onDragStart = { hold(CUP_HOME) }, onDragCancel = { hold(null) }, onDragEnd = { hold(null) }) { change, move ->
                                change.consume()
                                hold((cup ?: CUP_HOME) + move * (120f / size.width))
                                reach()
                            }
                        },
                )
            }
        }
    }
}
