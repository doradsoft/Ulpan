package com.doradsoft.ulpan

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import kotlin.math.sin

/** Moves from 1 to 0 after every change of [attempt], to shake what went to the wrong place. */
@Composable
internal fun rememberShake(attempt: Int): Animatable<Float, *> {
    val shake = remember { Animatable(0f) }
    LaunchedEffect(attempt) {
        if (attempt > 0) {
            shake.snapTo(1f)
            shake.animateTo(0f, tween(500))
        }
    }
    return shake
}

/** How far the thing on a card was dragged, for its name to stay on the card. */
private val LocalDragged = compositionLocalOf<() -> Offset> { { Offset.Zero } }

/** The name on a [DragCard] stays where it is when its picture is dragged. */
internal fun Modifier.staysOnCard(): Modifier = composed {
    val dragged = LocalDragged.current
    graphicsLayer {
        translationX = -dragged().x
        translationY = -dragged().y
    }
}

/**
 * Something that is dragged onto one of [places], or tapped. [hover] tells which place is under it on the way. Only the thing itself
 * moves, and its white card and its name stay. A card of [words] is the thing itself, and moves whole. Keep in sync with SwiftUI.
 */
@Composable
internal fun <T> DragCard(
    tag: String, reading: Reading, lit: Boolean, shake: Float, places: Map<T, Rect>, reader: BoardReader<Reading>, hover: (T?) -> Unit,
    onDrop: (T) -> Unit, onTap: () -> Unit, modifier: Modifier, words: Boolean = false, paper: Color = Color.White,
    content: @Composable BoxScope.() -> Unit,
) {
    var drag by remember { mutableStateOf(Offset.Zero) }
    var held by remember { mutableStateOf(false) }
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val pop = remember { Animatable(0.7f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 340f)) }
    val near = with(LocalDensity.current) { 24.dp.toPx() }

    /** The place under the middle of the card, or one that it nearly touches. */
    fun under(): T? {
        val at = bounds.center + drag
        return (places.entries.firstOrNull { (_, area) -> area.contains(at) } ?: places.entries.firstOrNull { (_, area) -> area.inflate(near).contains(at) })?.key
    }
    val drop by rememberUpdatedState(onDrop)
    val shape = RoundedCornerShape(18.dp)
    val pairs = LocalPairs.current
    var over by remember { mutableStateOf<T?>(null) }
    JoinsPlaces(places, over, tag)
    Box(
        // The gesture is outside the layer, so that the larger card still keeps up with the finger.
        modifier.zIndex(if (held) 1f else 0f).onGloballyPositioned { bounds = it.boundsInRoot() }.testTag(tag)
            // The hand shows that a card can be dragged, and stops half way, so that it does not tell where to.
            .teaches("card") { size ->
                val middle = Offset(size.width / 2, size.height / 2)
                val goal = places.values.takeIf { it.isNotEmpty() }?.let { all -> all.fold(Offset.Zero) { sum, area -> sum + area.center } / all.size.toFloat() }
                if (goal == null) emptyList() else listOf(middle, middle + (goal - bounds.center) * 0.6f)
            }.pointerInput(tag) {
            detectDragGestures(onDragStart = {
                held = true
                pairs?.begin()
                reader.lift(reading)
            }, onDragCancel = {
                held = false
                drag = Offset.Zero
                over = null
                hover(null)
            }, onDragEnd = {
                val place = under()
                held = false
                drag = Offset.Zero
                over = null
                hover(null)
                if (place != null) pairs?.drop(place, places[place], tag, drop) ?: reader.drop { drop(place) }
            }) { change, move ->
                change.consume()
                drag += move
                over = under()
                hover(over)
            }
        }.graphicsLayer {
            translationX = (if (words) drag.x else 0f) + sin(shake * 22f) * 10.dp.toPx() * shake
            translationY = if (words) drag.y else 0f
            scaleX = pop.value * if (held && words) 1.12f else 1f
            scaleY = scaleX
        }.then(if (words) Modifier.clip(shape) else Modifier).background(paper, shape).border(if (lit) 5.dp else 2.dp, if (lit) Color(0xFFE79D13) else Color(0xFFDFD5BF), shape)
            .answerClick(onPreview = { reader.preview(reading) }, card = tag) {
                pairs?.tap(places, { reader.preview(reading) }, onDrop, onTap) ?: onTap()
            }.semantics { contentDescription = reading.text },
        contentAlignment = Alignment.Center,
    ) {
        if (words) content() else CompositionLocalProvider(LocalDragged provides { drag }) {
            Box(Modifier.fillMaxSize().graphicsLayer {
                translationX = drag.x
                translationY = drag.y
            }, Alignment.Center, content = content)
        }
    }
}
