package com.doradsoft.ulpan

import android.content.Context
import android.view.KeyEvent
import android.view.View
import android.widget.FrameLayout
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
import io.github.doradsoft.flipbook.ReadingDirection

/** 0.1.2 couples arrow and finger direction. In Hebrew the next page enters from
 * the left (drag right), but the Next button and corresponding key are on the left. */
private class HebrewBook(context: Context, count: Int) : FrameLayout(context) {
    val book = NativeBook(context, count, ReadingDirection.LEFT_TO_RIGHT)

    init {
        addView(book)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (book.isFocused && event.hasNoModifiers()) {
            val key = when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT -> KeyEvent.KEYCODE_PAGE_DOWN
                KeyEvent.KEYCODE_DPAD_RIGHT -> KeyEvent.KEYCODE_PAGE_UP
                else -> null
            }
            if (key != null && book.handlePageTurnKey(KeyEvent(event.downTime, event.eventTime,
                    event.action, key, event.repeatCount))) return true
        }
        return super.dispatchKeyEvent(event)
    }
}

/** The game owns the selection. Only committed turns change it. */
@Composable
internal fun FlipBook(
    pageCount: Int,
    currentPage: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    canFlip: Boolean = true,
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
                } else key(pageCount) {
                    val parent = rememberCompositionContext()
                    val selected by rememberUpdatedState(currentPage)
                    val content by rememberUpdatedState(pageContent)
                    val commit by rememberUpdatedState(onPageChange)
                    var origin by remember { mutableStateOf(Offset.Zero) }
                    AndroidView(
                        modifier = Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() },
                        factory = { context ->
                            val host = HebrewBook(context, pageCount)
                            book = host.book
                            host.book.adapter = object : NativeBook.PageAdapter {
                                override fun bindPage(position: Int, recycled: View?): View {
                                    val page = recycled as? ComposeView ?: ComposeView(context)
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
                                    return page
                                }

                                override fun onPositionCommitted(position: Int) {
                                    pairs?.chosen = null
                                    commit(position)
                                }
                            }
                            host
                        },
                        update = { host ->
                            if (host.book.position != currentPage) host.book.snapTo(currentPage)
                        },
                        onRelease = { host ->
                            host.book.adapter = null
                            if (book === host.book) book = null
                        },
                    )
                }
            }
            if (enabled) {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    PageButton(false, currentPage > 0) {
                        book?.handlePageTurnKey(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_PAGE_UP))
                    }
                    Text(pageLabel(currentPage), Modifier.weight(1f).testTag("flip-page-label"), color = Ink,
                        fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, textAlign = TextAlign.Center)
                    PageButton(true, currentPage < pageCount - 1) {
                        book?.handlePageTurnKey(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_PAGE_DOWN))
                    }
                }
            }
        }
    }
}

@Composable
private fun PageButton(next: Boolean, enabled: Boolean, turn: () -> Unit) {
    val label = if (next) "הבא" else "הקודם"
    Pressable(Modifier.width(86.dp).height(44.dp),
        if (enabled) Color.White else Color(0xFFEDE8DF),
        if (enabled) Teal else Color(0xFFB5B0A6),
        enabled = enabled, tag = if (next) "flip-next" else "flip-prev", onClick = turn,
    ) {
        Text(label, Modifier.fillMaxSize().wrapContentHeight().semantics { contentDescription = "דפדוף לעמוד $label" },
            color = if (enabled) Ink else Color(0xFF8C867B), fontFamily = Body,
            fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
    }
}
