package com.doradsoft.ulpan

import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.doradsoft.flipbook.FlipBook as NativeBook

/** The game owns the selection. Only committed turns change it. */
@Composable
internal fun FlipBook(
    pageCount: Int,
    currentPage: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    canFlip: Boolean = true,
    topBound: Boolean = false,
    pageLabel: (Int) -> String = { "עמוד ${it + 1} מתוך $pageCount" },
    pageContent: @Composable (Int) -> Unit,
) {
    require(currentPage in 0 until pageCount)
    val enabled = canFlip && pageCount > 1
    val panel = RoundedCornerShape(20.dp)
    var book by remember { mutableStateOf<NativeBook?>(null) }
    val pairs = LocalPairs.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier.testTag("flip-book"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.weight(1f).fillMaxWidth().clip(panel).background(Color(0xFFF5EEDB))
                .border(1.5.dp, Color(0xFFCBB894), panel).testTag("flip-viewport")) {
                if (!enabled) {
                    // No hidden neighbors or gesture interception on a locked, interactive page.
                    pageContent(currentPage)
                } else key(pageCount, topBound) {
                    val parent = rememberCompositionContext()
                    val selected by rememberUpdatedState(currentPage)
                    val content by rememberUpdatedState(pageContent)
                    val commit by rememberUpdatedState(onPageChange)
                    var origin by remember { mutableStateOf(Offset.Zero) }
                    AndroidView(
                        modifier = Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }
                            .then(if (topBound) Modifier.monthWheel { book } else Modifier),
                        factory = { context ->
                            val host = NativeBook.rightBound(context, 0 until pageCount)
                            host.transitionStyle = NativeBook.TransitionStyle.PAGE_CURL
                            book = host
                            host.adapter = object : NativeBook.PageAdapter {
                                override fun bindPage(position: Int, recycled: View?): View {
                                    val sheet = recycled ?: ComposeView(context).let {
                                        if (topBound) QuarterTurn(it, clockwise = true) else it
                                    }
                                    val page = sheet.upright as ComposeView
                                    page.layoutDirection = View.LAYOUT_DIRECTION_RTL
                                    page.setParentCompositionContext(parent)
                                    page.setContent {
                                        val active = position == selected
                                        // Offscreen neighbors are painted during a turn, but must
                                        // never register matching destinations or accessibility actions.
                                        CompositionLocalProvider(
                                            LocalLayoutDirection provides LayoutDirection.Rtl,
                                            LocalPlacementOrigin provides origin,
                                            LocalPairs provides if (active) pairs else null,
                                        ) {
                                            Box(if (active) Modifier.fillMaxSize()
                                                else Modifier.fillMaxSize().clearAndSetSemantics {}) {
                                                content(position)
                                            }
                                        }
                                    }
                                    return sheet
                                }

                                override fun onPositionCommitted(position: Int) {
                                    pairs?.chosen = null
                                    commit(position)
                                }
                            }
                            if (topBound) TopBoundBook(host) else host
                        },
                        update = { viewport ->
                            val host = viewport.upright as NativeBook
                            if (host.position != currentPage) host.snapTo(currentPage)
                        },
                        onRelease = { viewport ->
                            val host = viewport.upright as NativeBook
                            host.adapter = null
                            if (book === host) book = null
                        },
                    )
                }
            }
            if (enabled) {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    PageButton(false, currentPage > 0, topBound) {
                        book?.turn(next = false)
                    }
                    Text(pageLabel(currentPage), Modifier.weight(1f).testTag("flip-page-label"), color = Ink,
                        fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, textAlign = TextAlign.Center)
                    PageButton(true, currentPage < pageCount - 1, topBound) {
                        book?.turn(next = true)
                    }
                }
            }
        }
    }
}

// Flip Book pages horizontally. Rotate the right-bound track so a rightward
// drag becomes an upward drag, then undo that rotation on each sheet. The native
// transforms apply to touch coordinates and accessibility bounds as well as drawing.
private open class QuarterTurn(val child: View, clockwise: Boolean) : ViewGroup(child.context) {
    init {
        child.pivotX = 0f
        child.pivotY = 0f
        child.rotation = if (clockwise) 90f else -90f
        addView(child)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        child.measure(heightMeasureSpec, widthMeasureSpec)
        setMeasuredDimension(child.measuredHeight, child.measuredWidth)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        if (child.rotation > 0) child.translationX = width.toFloat() else child.translationY = height.toFloat()
        child.layout(0, 0, height, width)
    }
}

private val View.upright: View get() = if (this is QuarterTurn) child else this

private class TopBoundBook(private val reader: NativeBook) : QuarterTurn(reader, clockwise = false) {
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        // The challenge also scrolls on short screens. Reserve drags starting inside the month.
        if (event.actionMasked == MotionEvent.ACTION_DOWN) parent.requestDisallowInterceptTouchEvent(true)
        return super.dispatchTouchEvent(event)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean = when (event.keyCode) {
        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                reader.turn(next = event.keyCode == KeyEvent.KEYCODE_DPAD_UP)
            }
            true
        }
        KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> !reader.isFocused && super.dispatchKeyEvent(event)
        else -> super.dispatchKeyEvent(event)
    }
}

private fun NativeBook.turn(next: Boolean) = handlePageTurnKey(
    KeyEvent(KeyEvent.ACTION_DOWN, if (next) KeyEvent.KEYCODE_PAGE_DOWN else KeyEvent.KEYCODE_PAGE_UP)
)

private fun Modifier.monthWheel(reader: () -> NativeBook?) = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.type != PointerEventType.Scroll) continue
            val change = event.changes.first()
            val dy = change.scrollDelta.y
            val book = reader() ?: continue
            val page = book.position ?: continue
            if (dy == 0f || change.isConsumed || page + (if (dy > 0) 1 else -1) !in book.pageRange) continue
            if (book.turn(next = dy > 0)) change.consume()
        }
    }
}

@Composable
private fun PageButton(next: Boolean, enabled: Boolean, topBound: Boolean, turn: () -> Unit) {
    val label = if (next) "הבא" else "הקודם"
    val arrow = if (topBound) (if (next) "↑" else "↓") else (if (next) "←" else "→")
    Pressable(Modifier.width(86.dp).height(44.dp),
        if (enabled) Color.White else Color(0xFFEDE8DF),
        if (enabled) Teal else Color(0xFFB5B0A6),
        enabled = enabled, tag = if (next) "flip-next" else "flip-prev", onClick = turn,
    ) {
        Text(if (next) "$label $arrow" else "$arrow $label",
            Modifier.fillMaxSize().wrapContentHeight().semantics { contentDescription = "דפדוף לעמוד $label" },
            color = if (enabled) Ink else Color(0xFF8C867B), fontFamily = Body,
            fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
    }
}
