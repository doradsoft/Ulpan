package com.doradsoft.ulpan.patterns

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.ConsumeAnswerHold
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.delay
import kotlin.random.Random

internal enum class DirectionIcon(val label: String, val asymmetric: Boolean = true) {
    ROCKET("טיל", false),
    AIRPLANE("מטוס", false),
    FISH("דג", true),
    ARROW("חץ", false),
    BOAT("סירה", true),
    CAR("מכונית", true),
    PENCIL("עיפרון", false),
    KEY("מפתח", true),
    UMBRELLA("מטרייה", true),
    LEAF("עלה", false),
}

internal data class DirectionPose(val degrees: Float, val mirrorX: Boolean = false)

internal data class DirectionPuzzle(
    val icon: DirectionIcon,
    val color: Color,
    val poses: List<DirectionPose>,
    val oddIndex: Int,
) {
    fun matches(index: Int): Boolean? = if (index in poses.indices) index == oddIndex else null
}

private val iconColors = listOf(
    Color(0xFF2B7A78),
    Color(0xFFD95D39),
    Color(0xFF3E6CB8),
    Color(0xFF8E54B5),
    Color(0xFF3B8C4F),
    Color(0xFFC27B1A),
)

internal fun directionOddRounds(level: Difficulty, random: Random): List<DirectionOddRound> {
    val icons = DirectionIcon.entries.shuffled(random).take(5)
    val colors = iconColors.shuffled(random)
    val count = when (level) {
        Difficulty.BABY -> 3
        Difficulty.LITTLE -> 4
        Difficulty.BIG -> 5
        Difficulty.TEEN -> 6
    }
    return icons.mapIndexed { idx, icon ->
        val color = colors[idx % colors.size]
        val baseAngle = when (level) {
            Difficulty.BABY -> listOf(0f, 180f, -45f, 135f)[random.nextInt(4)]
            Difficulty.LITTLE -> listOf(-45f, 45f, 0f, 90f, 180f, 270f)[random.nextInt(6)]
            Difficulty.BIG -> listOf(0f, 45f, 90f, 135f, 180f, 225f, 270f, 315f)[random.nextInt(8)]
            Difficulty.TEEN -> (random.nextInt(8) * 45).toFloat()
        }
        val basePose = DirectionPose(baseAngle, false)
        val oddPose = when (level) {
            Difficulty.BABY -> DirectionPose((baseAngle + 180f) % 360f)
            Difficulty.LITTLE -> {
                val delta = if (random.nextBoolean()) 180f else if (random.nextBoolean()) 90f else 270f
                DirectionPose((baseAngle + delta) % 360f)
            }
            Difficulty.BIG -> {
                if (icon.asymmetric && random.nextInt(3) == 0) DirectionPose(baseAngle, mirrorX = true)
                else DirectionPose((baseAngle + if (random.nextBoolean()) 90f else 270f) % 360f)
            }
            Difficulty.TEEN -> {
                if (icon.asymmetric && random.nextInt(3) == 0) DirectionPose(baseAngle, mirrorX = true)
                else DirectionPose((baseAngle + if (random.nextBoolean()) 45f else 315f) % 360f)
            }
        }
        val oddIndex = random.nextInt(count)
        val poses = List(count) { if (it == oddIndex) oddPose else basePose }
        DirectionOddRound(DirectionPuzzle(icon, color, poses, oddIndex))
    }
}

internal class DirectionOddRound(val puzzle: DirectionPuzzle) : Challenge {
    override val question = Reading("אי|זה פריט פו|נה ל|כי|וון שו|נה?", "ʔˈej|ze pʁˈit po|nˈe le|χi|vˈun ʃo|nˈe")
    override val source = "הצבע והגודל זהים — חפשו את הפריט שפונה לכיוון שונה"
    override val varietyKey get() = "${puzzle.icon.name}:${puzzle.oddIndex}:${puzzle.poses[puzzle.oddIndex]}"
    override val hint = TimedHint(4200)
    override val minimumHeight = 420.dp

    private var miss by mutableStateOf<Int?>(null)
    private var attempt by mutableIntStateOf(0)

    override fun onNumber(index: Int): Boolean? {
        val right = puzzle.matches(index) ?: return null
        hint.dismiss()
        miss = index.takeUnless { right }
        attempt++
        return right
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        LaunchedEffect(attempt) {
            if (miss != null) {
                delay(850)
                miss = null
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val count = puzzle.poses.size
            val perRow = when {
                count <= 3 -> count
                count == 4 -> if (maxWidth >= 560.dp) 4 else 2
                count == 5 -> if (maxWidth >= 680.dp) 5 else 3
                else -> if (maxWidth >= 780.dp) 6 else 3
            }
            val rows = (count + perRow - 1) / perRow
            val tileW = minOf(175.dp, (maxWidth - 10.dp * (perRow - 1)) / perRow)
            val tileH = minOf(tileW + 20.dp, (maxHeight - 56.dp - 10.dp * (rows - 1)) / rows)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    if (solved) "מצאתם את ה${puzzle.icon.label} שפונה לכיוון השונה!"
                    else if (hint.visible) "עקבו אחרי חץ הכיוון שמתחת לכל ${puzzle.icon.label}"
                    else source,
                    color = Teal,
                    fontFamily = Body,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center,
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    puzzle.poses.indices.chunked(perRow).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (index in row) {
                                val right = solved && index == puzzle.oddIndex
                                val wrong = miss == index
                                val fill = when {
                                    right -> Color(0xFFCCF1DF)
                                    wrong -> Color(0xFFFFD7CD)
                                    else -> Color.White
                                }
                                Pressable(
                                    Modifier.size(tileW, tileH),
                                    fill,
                                    if (wrong) Color(0xFFB52F1E) else Teal,
                                    enabled = !solved,
                                    tag = "direction-item-$index",
                                    onPreview = ConsumeAnswerHold,
                                    onClick = { onNumber(index)?.let(answer) },
                                ) {
                                    Box(Modifier.fillMaxSize().padding(10.dp)) {
                                        Canvas(Modifier.fillMaxSize()) {
                                            val pose = puzzle.poses[index]
                                            val iconScale = minOf(size.width, size.height) * 0.78f
                                            val cx = size.width / 2f
                                            val cy = size.height / 2f + (if (hint.visible && !solved) -size.height * 0.06f else 0f)
                                            withTransform({
                                                translate(cx, cy)
                                                rotate(pose.degrees, Offset.Zero)
                                                if (pose.mirrorX) scale(-1f, 1f, Offset.Zero)
                                            }) {
                                                drawDirectionIcon(puzzle.icon, puzzle.color, iconScale)
                                            }
                                            if (hint.visible && !solved) {
                                                drawHeadingCue(pose, Offset(cx, size.height - 14f), 11f)
                                            }
                                        }
                                        Text(
                                            if (right) "✓" else if (wrong) "×" else "${index + 1}",
                                            Modifier.align(Alignment.TopStart)
                                                .background(Paper, CircleShape)
                                                .size(20.dp),
                                            fontFamily = Body,
                                            fontWeight = FontWeight.Bold,
                                            color = Ink,
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawHeadingCue(pose: DirectionPose, center: Offset, radius: Float) {
    withTransform({
        translate(center.x, center.y)
        rotate(pose.degrees, Offset.Zero)
        if (pose.mirrorX) scale(-1f, 1f, Offset.Zero)
    }) {
        val c = Color(0xFFD99A1E)
        drawLine(c, Offset(-radius, 0f), Offset(radius, 0f), strokeWidth = 3f, cap = StrokeCap.Round)
        drawLine(c, Offset(radius * 0.35f, -radius * 0.5f), Offset(radius, 0f), strokeWidth = 3f, cap = StrokeCap.Round)
        drawLine(c, Offset(radius * 0.35f, radius * 0.5f), Offset(radius, 0f), strokeWidth = 3f, cap = StrokeCap.Round)
    }
}

/** Draws each icon centered at (0, 0) pointing to +X (right) inside [-s/2, s/2]. */
private fun DrawScope.drawDirectionIcon(icon: DirectionIcon, color: Color, s: Float) {
    val r = s / 2f
    val outline = Color(0xFF1E2D2F)
    val accent = Color(0xFFFFD166)
    val stroke = Stroke(width = s * 0.038f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (icon) {
        DirectionIcon.ROCKET -> {
            // Fins
            val topFin = Path().apply {
                moveTo(-r * 0.65f, -r * 0.28f)
                lineTo(-r * 0.88f, -r * 0.62f)
                lineTo(-r * 0.25f, -r * 0.32f)
                close()
            }
            val botFin = Path().apply {
                moveTo(-r * 0.65f, r * 0.28f)
                lineTo(-r * 0.88f, r * 0.62f)
                lineTo(-r * 0.25f, r * 0.32f)
                close()
            }
            drawPath(topFin, accent)
            drawPath(botFin, accent)
            // Flame
            val flame = Path().apply {
                moveTo(-r * 0.68f, -r * 0.18f)
                lineTo(-r * 0.98f, 0f)
                lineTo(-r * 0.68f, r * 0.18f)
                close()
            }
            drawPath(flame, Color(0xFFE76F51))
            // Body pointing right
            val body = Path().apply {
                moveTo(-r * 0.68f, -r * 0.30f)
                lineTo(r * 0.30f, -r * 0.30f)
                quadraticTo(r * 0.72f, -r * 0.22f, r * 0.96f, 0f)
                quadraticTo(r * 0.72f, r * 0.22f, r * 0.30f, r * 0.30f)
                lineTo(-r * 0.68f, r * 0.30f)
                close()
            }
            drawPath(body, color)
            drawPath(body, outline, style = stroke)
            drawCircle(Color.White, r * 0.16f, Offset(r * 0.18f, 0f))
            drawCircle(outline, r * 0.16f, Offset(r * 0.18f, 0f), style = stroke)
        }
        DirectionIcon.AIRPLANE -> {
            val plane = Path().apply {
                moveTo(r * 0.92f, 0f)
                lineTo(r * 0.35f, -r * 0.15f)
                lineTo(-r * 0.08f, -r * 0.82f)
                lineTo(-r * 0.30f, -r * 0.82f)
                lineTo(-r * 0.12f, -r * 0.15f)
                lineTo(-r * 0.62f, -r * 0.12f)
                lineTo(-r * 0.84f, -r * 0.42f)
                lineTo(-r * 0.95f, -r * 0.42f)
                lineTo(-r * 0.82f, 0f)
                lineTo(-r * 0.95f, r * 0.42f)
                lineTo(-r * 0.84f, r * 0.42f)
                lineTo(-r * 0.62f, r * 0.12f)
                lineTo(-r * 0.12f, r * 0.15f)
                lineTo(-r * 0.30f, r * 0.82f)
                lineTo(-r * 0.08f, r * 0.82f)
                lineTo(r * 0.35f, r * 0.15f)
                close()
            }
            drawPath(plane, color)
            drawPath(plane, outline, style = stroke)
        }
        DirectionIcon.FISH -> {
            // Tail
            val tail = Path().apply {
                moveTo(-r * 0.42f, 0f)
                lineTo(-r * 0.92f, -r * 0.48f)
                lineTo(-r * 0.78f, 0f)
                lineTo(-r * 0.92f, r * 0.48f)
                close()
            }
            drawPath(tail, accent)
            drawPath(tail, outline, style = stroke)
            // Dorsal fin (asymmetric top!)
            val dorsal = Path().apply {
                moveTo(-r * 0.18f, -r * 0.35f)
                lineTo(r * 0.15f, -r * 0.72f)
                lineTo(r * 0.30f, -r * 0.34f)
                close()
            }
            drawPath(dorsal, accent)
            drawPath(dorsal, outline, style = stroke)
            // Body
            drawOval(color, Offset(-r * 0.52f, -r * 0.42f), Size(r * 1.44f, r * 0.84f))
            drawOval(outline, Offset(-r * 0.52f, -r * 0.42f), Size(r * 1.44f, r * 0.84f), style = stroke)
            // Eye on right-top
            drawCircle(Color.White, r * 0.12f, Offset(r * 0.48f, -r * 0.10f))
            drawCircle(outline, r * 0.06f, Offset(r * 0.51f, -r * 0.10f))
        }
        DirectionIcon.ARROW -> {
            val arrow = Path().apply {
                moveTo(-r * 0.88f, -r * 0.24f)
                lineTo(r * 0.12f, -r * 0.24f)
                lineTo(r * 0.12f, -r * 0.62f)
                lineTo(r * 0.92f, 0f)
                lineTo(r * 0.12f, r * 0.62f)
                lineTo(r * 0.12f, r * 0.24f)
                lineTo(-r * 0.88f, r * 0.24f)
                close()
            }
            drawPath(arrow, color)
            drawPath(arrow, outline, style = stroke)
        }
        DirectionIcon.BOAT -> {
            // Mast & asymmetric sail pointing right
            drawLine(outline, Offset(-r * 0.08f, r * 0.18f), Offset(-r * 0.08f, -r * 0.78f), strokeWidth = s * 0.05f, cap = StrokeCap.Round)
            val sail = Path().apply {
                moveTo(-r * 0.04f, -r * 0.74f)
                lineTo(r * 0.70f, r * 0.08f)
                lineTo(-r * 0.04f, r * 0.08f)
                close()
            }
            drawPath(sail, accent)
            drawPath(sail, outline, style = stroke)
            // Hull
            val hull = Path().apply {
                moveTo(-r * 0.84f, r * 0.18f)
                lineTo(r * 0.86f, r * 0.18f)
                lineTo(r * 0.58f, r * 0.64f)
                lineTo(-r * 0.64f, r * 0.64f)
                close()
            }
            drawPath(hull, color)
            drawPath(hull, outline, style = stroke)
        }
        DirectionIcon.CAR -> {
            // Cabin (asymmetric: hood on right)
            val cabin = Path().apply {
                moveTo(-r * 0.64f, 0f)
                lineTo(-r * 0.44f, -r * 0.46f)
                lineTo(r * 0.18f, -r * 0.46f)
                lineTo(r * 0.44f, 0f)
                close()
            }
            drawPath(cabin, color)
            drawPath(cabin, outline, style = stroke)
            // Lower body
            drawRoundRect(color, Offset(-r * 0.86f, -r * 0.04f), Size(r * 1.72f, r * 0.46f), CornerRadius(r * 0.16f, r * 0.16f))
            drawRoundRect(outline, Offset(-r * 0.86f, -r * 0.04f), Size(r * 1.72f, r * 0.46f), CornerRadius(r * 0.16f, r * 0.16f), style = stroke)
            // Headlight on right
            drawCircle(accent, r * 0.11f, Offset(r * 0.76f, r * 0.14f))
            // Wheels
            drawCircle(outline, r * 0.22f, Offset(-r * 0.46f, r * 0.44f))
            drawCircle(Color.White, r * 0.09f, Offset(-r * 0.46f, r * 0.44f))
            drawCircle(outline, r * 0.22f, Offset(r * 0.46f, r * 0.44f))
            drawCircle(Color.White, r * 0.09f, Offset(r * 0.46f, r * 0.44f))
        }
        DirectionIcon.PENCIL -> {
            // Eraser on left
            drawRoundRect(Color(0xFFF28482), Offset(-r * 0.88f, -r * 0.24f), Size(r * 0.28f, r * 0.48f), CornerRadius(r * 0.08f, r * 0.08f))
            // Shaft
            drawRect(color, Offset(-r * 0.62f, -r * 0.24f), Size(r * 1.06f, r * 0.48f))
            drawRect(outline, Offset(-r * 0.62f, -r * 0.24f), Size(r * 1.06f, r * 0.48f), style = stroke)
            // Tip pointing right
            val tip = Path().apply {
                moveTo(r * 0.44f, -r * 0.24f)
                lineTo(r * 0.94f, 0f)
                lineTo(r * 0.44f, r * 0.24f)
                close()
            }
            drawPath(tip, Color(0xFFF6D5A7))
            drawPath(tip, outline, style = stroke)
            val lead = Path().apply {
                moveTo(r * 0.72f, -r * 0.10f)
                lineTo(r * 0.94f, 0f)
                lineTo(r * 0.72f, r * 0.10f)
                close()
            }
            drawPath(lead, outline)
        }
        DirectionIcon.KEY -> {
            // Bow on left
            drawCircle(color, r * 0.36f, Offset(-r * 0.50f, 0f))
            drawCircle(outline, r * 0.36f, Offset(-r * 0.50f, 0f), style = stroke)
            drawCircle(Color.White, r * 0.14f, Offset(-r * 0.50f, 0f))
            drawCircle(outline, r * 0.14f, Offset(-r * 0.50f, 0f), style = stroke)
            // Shaft & asymmetric teeth pointing down-right
            val shaft = Path().apply {
                moveTo(-r * 0.14f, -r * 0.11f)
                lineTo(r * 0.88f, -r * 0.11f)
                lineTo(r * 0.88f, r * 0.11f)
                lineTo(r * 0.72f, r * 0.11f)
                lineTo(r * 0.72f, r * 0.42f)
                lineTo(r * 0.52f, r * 0.42f)
                lineTo(r * 0.52f, r * 0.11f)
                lineTo(r * 0.34f, r * 0.11f)
                lineTo(r * 0.34f, r * 0.34f)
                lineTo(r * 0.16f, r * 0.34f)
                lineTo(r * 0.16f, r * 0.11f)
                lineTo(-r * 0.14f, r * 0.11f)
                close()
            }
            drawPath(shaft, color)
            drawPath(shaft, outline, style = stroke)
        }
        DirectionIcon.UMBRELLA -> {
            // Canopy pointing right
            val canopy = Path().apply {
                moveTo(r * 0.12f, -r * 0.76f)
                quadraticTo(r * 0.92f, -r * 0.56f, r * 0.92f, 0f)
                quadraticTo(r * 0.92f, r * 0.56f, r * 0.12f, r * 0.76f)
                close()
            }
            drawPath(canopy, color)
            drawPath(canopy, outline, style = stroke)
            // Handle with J-hook pointing down (asymmetric!)
            drawLine(outline, Offset(r * 0.12f, 0f), Offset(-r * 0.68f, 0f), strokeWidth = s * 0.06f, cap = StrokeCap.Round)
            drawArc(
                outline,
                180f,
                180f,
                false,
                Offset(-r * 0.88f, 0f),
                Size(r * 0.32f, r * 0.38f),
                style = Stroke(s * 0.06f, cap = StrokeCap.Round),
            )
        }
        DirectionIcon.LEAF -> {
            val leaf = Path().apply {
                moveTo(-r * 0.68f, 0f)
                quadraticTo(-r * 0.10f, -r * 0.72f, r * 0.90f, 0f)
                quadraticTo(-r * 0.10f, r * 0.72f, -r * 0.68f, 0f)
                close()
            }
            drawPath(leaf, color)
            drawPath(leaf, outline, style = stroke)
            // Stem + midrib
            drawLine(outline, Offset(-r * 0.92f, 0f), Offset(r * 0.64f, 0f), strokeWidth = s * 0.045f, cap = StrokeCap.Round)
            drawLine(outline, Offset(-r * 0.15f, 0f), Offset(r * 0.15f, -r * 0.26f), strokeWidth = s * 0.032f, cap = StrokeCap.Round)
            drawLine(outline, Offset(-r * 0.15f, 0f), Offset(r * 0.15f, r * 0.26f), strokeWidth = s * 0.032f, cap = StrokeCap.Round)
        }
    }
}
