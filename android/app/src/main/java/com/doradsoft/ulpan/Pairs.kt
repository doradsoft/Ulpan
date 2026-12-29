package com.doradsoft.ulpan

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.ObserverModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.observeReads
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.delay

/**
 * Joins cards with places in every game that has both. A card is dragged to its place, or both are tapped, and either of them may be
 * the first. The names of both are heard, one after the other. [state] changes whenever the board accepted or refused something.
 * Keep in sync with SwiftUI.
 */
internal class Pairs(private val reader: BoardReader<Reading>, private val round: () -> Any) {
    private var joins = 0
    private fun state() = round() to joins
    /** Everything on the board that can be tapped and tells its name. */
    internal val named = mutableListOf<NamedNode>()
    internal val boards = mutableListOf<() -> Collection<Rect>>()
    /** A place that was tapped before its card. */
    internal var chosen by mutableStateOf<Rect?>(null)
    private var heard: Offset? = null

    /** A board that answers later, such as after a fall, tells that a pair was joined. */
    internal fun joined() {
        joins++
    }

    internal fun begin() {
        // A canceled lift must leave a destination tapped first waiting for its card.
        heard = null
    }

    /** Reads the name of a [place] once, after the name of the card that is held over it. */
    internal fun hear(place: Rect, card: Any?) {
        if (heard == place.center) return
        heard = place.center
        val target = named.filter { it.card != card || card == null }.maxByOrNull { place.shared(it.area) }?.takeIf { place.shared(it.area) > 0.4f } ?: return
        reader.politely {
            reader.forget()
            target.read()
        }
    }

    /** A place was tapped. Without a card that waits for it, it waits for one. */
    internal fun tapped(node: NamedNode, click: () -> Unit) {
        val place = if (node.card != null) null else boards.flatMap { it() }.maxByOrNull { it.shared(node.area) }?.takeIf { it.shared(node.area) > 0.4f }
        if (place == null) return click()
        val again = chosen?.center == place.center
        val before = state()
        reader.stopPreview()
        reader.politely {
            node.read()
            click()
        }
        chosen = place.takeIf { !again && state() == before }
    }

    /** A card was tapped. It goes to the place that waits, and else it does what a tap on it does. */
    internal fun <T> tap(places: Map<T, Rect>, read: () -> Unit, drop: (T) -> Unit, otherwise: () -> Unit) {
        val at = chosen?.center
        chosen = null
        val place = at?.let { places.entries.firstOrNull { (_, area) -> area.contains(it) } } ?: return otherwise()
        val before = state()
        reader.politely {
            read()
            drop(place.key)
        }
        if (state() == before) otherwise()
    }

    /** A card was dropped on a place. */
    internal fun <T> drop(place: T, area: Rect?, card: Any?, act: (T) -> Unit) {
        chosen = null
        if (area != null) hear(area, card)
        reader.politely { act(place) }
    }

    /** How much of both areas is common to them. */
    private fun Rect.shared(other: Rect): Float {
        if (!overlaps(other)) return 0f
        val common = intersect(other).let { it.width * it.height }
        return common / (width * height + other.width * other.height - common)
    }
}

internal val LocalPairs = compositionLocalOf<Pairs?> { null }

/** A second ComposeView has its own (0, 0). Match its named places with cards in the game root. */
internal val LocalPlacementOrigin = compositionLocalOf { Offset.Zero }

/** Tells the [Pairs] of the board about the places of its cards, and reads the place [over] which a card is held for a moment. */
@Composable
internal fun <T> JoinsPlaces(places: Map<T, Rect>, over: T?, card: Any?) {
    val pairs = LocalPairs.current ?: return
    val latest by rememberUpdatedState(places)
    DisposableEffect(pairs) {
        val board = { latest.values }
        pairs.boards += board
        onDispose { pairs.boards -= board }
    }
    LaunchedEffect(over) {
        if (over != null) {
            delay(180)
            latest[over]?.let { pairs.hear(it, card) }
        }
    }
}

/** Something that can be tapped and tells its name. A [card] is not a place by itself. */
internal class NamedNode(var card: Any?, var read: () -> Unit) : Modifier.Node(), CompositionLocalConsumerModifierNode, ObserverModifierNode, GlobalPositionAwareModifierNode {
    private var at: LayoutCoordinates? = null
    private var pairs: Pairs? = null
    private var origin = Offset.Zero
    val area get() = at?.takeIf { it.isAttached }?.boundsInRoot()?.translate(origin) ?: Rect.Zero

    override fun onAttach() = onObservedReadsChanged()

    override fun onObservedReadsChanged() = observeReads {
        origin = currentValueOf(LocalPlacementOrigin)
        join(currentValueOf(LocalPairs))
    }

    override fun onDetach() = join(null)

    private fun join(next: Pairs?) {
        if (next === pairs) return
        pairs?.named?.remove(this)
        pairs = next
        next?.named?.add(this)
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        at = coordinates
    }

    fun click(act: () -> Unit) = pairs?.tapped(this, act) ?: act()
}

/** Lets the click of a modifier find its node. */
internal class NamedLink { var node: NamedNode? = null }

internal data class NamedElement(val card: Any?, val link: NamedLink, val read: () -> Unit) : ModifierNodeElement<NamedNode>() {
    override fun create() = NamedNode(card, read).also { link.node = it }
    override fun update(node: NamedNode) {
        node.card = card
        node.read = read
        link.node = node
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "named"
    }
}

/** The board of a round, with a ring around a place that waits for its card. */
@Composable
internal fun Paired(pairs: Pairs, content: @Composable () -> Unit) {
    var corner by remember { mutableStateOf(Offset.Zero) }
    Box(Modifier.fillMaxSize().onGloballyPositioned { corner = it.positionInRoot() }) {
        CompositionLocalProvider(LocalPairs provides pairs, content = content)
        Canvas(Modifier.fillMaxSize()) {
            val place = pairs.chosen ?: return@Canvas
            for ((color, wide) in listOf(Color.White to 9.dp.toPx(), Color(0xFFE79D13) to 5.dp.toPx()))
                drawRoundRect(color, place.topLeft - corner, Size(place.width, place.height), CornerRadius(18.dp.toPx()), Stroke(wide))
        }
    }
}

/** The names of places that have only a number, or nothing at all, until their card comes. */
internal val placeNames = listOf(
    Reading("מ|קום רא|שון", "ma|kˈom ʁi|ʃˈon"), Reading("מ|קום ש|ני", "ma|kˈom ʃe|nˈi"), Reading("מ|קום שלי|שי", "ma|kˈom ʃli|ʃˈi"), Reading("מ|קום ר|בי|עי", "ma|kˈom ʁe|vi|ʔˈi"),
    Reading("מ|קום ח|מי|שי", "ma|kˈom χa|mi|ʃˈi"), Reading("מ|קום שי|שי", "ma|kˈom ʃi|ʃˈi"), Reading("מ|קום שבי|עי", "ma|kˈom ʃvi|ʔˈi"), Reading("מ|קום שמי|ני", "ma|kˈom ʃmi|nˈi"),
)
