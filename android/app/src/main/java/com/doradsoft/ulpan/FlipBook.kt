package com.doradsoft.ulpan

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Pure state & angle math for the reusable RTL/LTR FlipBook page-turn component (#116). */
internal data class FlipBookModel(
    val pageCount: Int,
    val currentPage: Int = 0,
    val rtl: Boolean = true,
) {
    init {
        require(pageCount >= 1)
    }

    val clampedPage: Int get() = currentPage.coerceIn(0, pageCount - 1)
    val canGoNext: Boolean get() = clampedPage < pageCount - 1
    val canGoPrev: Boolean get() = clampedPage > 0

    fun next(): FlipBookModel = if (canGoNext) copy(currentPage = clampedPage + 1) else this
    fun prev(): FlipBookModel = if (canGoPrev) copy(currentPage = clampedPage - 1) else this
    fun jumpTo(page: Int): FlipBookModel = copy(currentPage = page.coerceIn(0, pageCount - 1))

    /**
     * Compute Y-axis rotation degrees for a leaf turning from [0f..1f].
     * In RTL (Hebrew books), turning forward flips the page around the right spine (pivotX = 1f)
     * from 0° toward +180°. In LTR, it flips around the left spine (pivotX = 0f) toward -180°.
     */
    fun turnAngle(progress: Float, forward: Boolean): Float {
        val p = progress.coerceIn(0f, 1f)
        val sign = if (rtl) 1f else -1f
        return if (forward) sign * p * 180f else sign * (1f - p) * 180f
    }

    /** Peak fold shadow opacity at 90° mid-flip for realistic 3D depth. */
    fun foldShadowAlpha(progress: Float): Float =
        (sin(progress.coerceIn(0f, 1f) * PI) * 0.34).toFloat()
}

/**
 * Reusable interactive 3D page-turning book/calendar component for Ulpan (#116).
 * Supports full Hebrew RTL flipping (right spine), drag-to-turn scrubbing,
 * accessible previous/next page buttons, and a locked single-page mode (`canFlip = false`).
 */
@Composable
internal fun FlipBook(
    pageCount: Int,
    currentPage: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    rtl: Boolean = true,
    canFlip: Boolean = true,
    pageLabel: (Int) -> String = { "עמוד ${it + 1} מתוך $pageCount" },
    pageContent: @Composable (Int) -> Unit,
) {
    val model = remember(pageCount, currentPage, rtl) { FlipBookModel(pageCount, currentPage, rtl) }
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var turningTo by remember { mutableStateOf<Int?>(null) }
    var turningForward by remember { mutableStateOf(true) }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    fun animateFlip(target: Int, forward: Boolean) {
        if (!canFlip || target == model.clampedPage || target !in 0 until pageCount) return
        scope.launch {
            turningTo = target
            turningForward = forward
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
            onPageChange(target)
            turningTo = null
            progress.snapTo(0f)
        }
    }

    val panel = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier.testTag("flip-book"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .weight(1f, fill = true)
                .fillMaxWidth()
                .clip(panel)
                .background(Color(0xFFF5EEDB), panel)
                .border(1.5.dp, Color(0xFFCBB894), panel)
                .pointerInput(model.clampedPage, canFlip, pageCount) {
                    if (!canFlip || pageCount <= 1) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onDragCancel = {
                            scope.launch {
                                progress.animateTo(0f, tween(180))
                                turningTo = null
                            }
                        },
                        onDragEnd = {
                            val target = turningTo
                            if (target != null && progress.value >= 0.28f) {
                                scope.launch {
                                    progress.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
                                    onPageChange(target)
                                    turningTo = null
                                    progress.snapTo(0f)
                                }
                            } else {
                                scope.launch {
                                    progress.animateTo(0f, tween(180))
                                    turningTo = null
                                }
                            }
                        },
                    ) { change, dragAmount ->
                        change.consume()
                        dragAccum += dragAmount
                        // In RTL, swiping left-to-right (dragAmount > 0) turns to the next Hebrew page;
                        // swiping right-to-left (dragAmount < 0) turns back.
                        val forward = if (rtl) dragAccum > 0f else dragAccum < 0f
                        val candidate = if (forward) model.clampedPage + 1 else model.clampedPage - 1
                        if (candidate in 0 until pageCount) {
                            turningTo = candidate
                            turningForward = forward
                            val ratio = (abs(dragAccum) / (size.width * 0.65f)).coerceIn(0f, 1f)
                            scope.launch { progress.snapTo(ratio) }
                        }
                    }
                },
        ) {
            val underPage = turningTo ?: model.clampedPage
            val activeFlip = turningTo != null
            val p = progress.value
            val shadowAlpha = model.foldShadowAlpha(p)

            // Underneath destination page revealed during the flip
            Box(Modifier.fillMaxSize()) {
                pageContent(if (activeFlip && turningForward) underPage else model.clampedPage)
            }

            // Dynamic book spine shading
            Box(
                Modifier
                    .fillMaxHeight()
                    .width(12.dp)
                    .align(if (rtl) Alignment.CenterEnd else Alignment.CenterStart)
                    .background(
                        Brush.horizontalGradient(
                            if (rtl) listOf(Color.Transparent, Color(0x285B4636))
                            else listOf(Color(0x285B4636), Color.Transparent),
                        ),
                    ),
            )

            // Animated 3D turning leaf
            if (activeFlip) {
                val leafPage = if (turningForward) model.clampedPage else underPage
                val angle = model.turnAngle(p, turningForward)
                val showBack = abs(angle) > 90f
                val spineX = if (rtl) 1f else 0f
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            rotationY = angle
                            cameraDistance = 14f * density
                            transformOrigin = TransformOrigin(spineX, 0.5f)
                        }
                        .background(Color(0xFFFFFCF4)),
                ) {
                    if (!showBack) {
                        pageContent(leafPage)
                    } else {
                        // Back side of the turning sheet (warm paper texture with mirrored shadow)
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(Color(0xFFF6EFE0)),
                        )
                    }
                    // Realistic crease highlight & shadow during curl
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = shadowAlpha)),
                    )
                }
            }
        }

        if (canFlip && pageCount > 1) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Pressable(
                    Modifier.width(106.dp).height(40.dp),
                    if (model.canGoPrev) Color.White else Color(0xFFEDE8DF),
                    if (model.canGoPrev) Teal else Color(0xFFB5B0A6),
                    enabled = model.canGoPrev && turningTo == null,
                    tag = "flip-prev",
                    onClick = { animateFlip(model.clampedPage - 1, forward = false) },
                ) {
                    Text(
                        "הקודם ◀",
                        Modifier.fillMaxSize().wrapContentHeight()
                            .semantics { contentDescription = "דפדוף לעמוד הקודם" },
                        color = if (model.canGoPrev) Ink else Color(0xFF8C867B),
                        fontFamily = Body,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                    )
                }
                Text(
                    pageLabel(model.clampedPage),
                    Modifier.testTag("flip-page-label"),
                    color = Ink,
                    fontFamily = Body,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                )
                Pressable(
                    Modifier.width(106.dp).height(40.dp),
                    if (model.canGoNext) Color.White else Color(0xFFEDE8DF),
                    if (model.canGoNext) Teal else Color(0xFFB5B0A6),
                    enabled = model.canGoNext && turningTo == null,
                    tag = "flip-next",
                    onClick = { animateFlip(model.clampedPage + 1, forward = true) },
                ) {
                    Text(
                        "▶ הבא",
                        Modifier.fillMaxSize().wrapContentHeight()
                            .semantics { contentDescription = "דפדוף לעמוד הבא" },
                        color = if (model.canGoNext) Ink else Color(0xFF8C867B),
                        fontFamily = Body,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
