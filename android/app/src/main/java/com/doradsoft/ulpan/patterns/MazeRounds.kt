package com.doradsoft.ulpan.patterns

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

internal fun mazeRounds(level: Difficulty, random: Random): List<MazeRound> {
    val size = when (level) {
        Difficulty.BABY -> 4
        Difficulty.LITTLE -> 6
        Difficulty.BIG -> 8
        Difficulty.TEEN -> 11
    }
    return List(3) { MazeRound(MazeGrid.generate(size, size, random)) }
}

internal fun gyroMazeRounds(level: Difficulty, random: Random): List<GyroMazeRound> {
    val size = when (level) {
        Difficulty.BABY -> 4
        Difficulty.LITTLE -> 5
        Difficulty.BIG -> 7
        Difficulty.TEEN -> 9
    }
    return List(3) { GyroMazeRound(MazeGrid.generate(size, size, random)) }
}

internal class MazeRound(val grid: MazeGrid) : Challenge {
    override val question = Reading("מצ|או את ה|ד|רך אל ה|י|צי|אה", "mits|ʔˈu ʔˈet ha|dˈe|ʁeχ ʔˈel ha|je|tsi|ʔˈa")
    override val source = "גררו אצבע במסדרונות או השתמשו בחצים כדי להגיע לכוכב"
    override val varietyKey get() = "${grid.cols}x${grid.rows}:${grid.start.col},${grid.start.row}:${grid.passages[0]}"
    override val hint = TimedHint(4200)
    override val minimumHeight = 490.dp

    private var position by mutableStateOf(grid.start)
    private var trail by mutableStateOf(listOf(grid.start))

    internal fun currentCell(): MazeCell = position

    /** Move one cell in [dir]; returns true when the goal is reached, null otherwise. */
    internal fun move(dir: MazeDir): Boolean? {
        val next = grid.canStep(position, dir) ?: return null
        hint.dismiss()
        position = next
        trail = if (trail.size >= 2 && trail[trail.lastIndex - 1] == next) trail.dropLast(1) else trail + next
        return if (next == grid.goal) true else null
    }

    internal fun tapCell(target: MazeCell): Boolean? {
        val path = grid.straightLinePath(position, target) ?: return null
        hint.dismiss()
        for (step in path) {
            position = step
            trail = if (trail.size >= 2 && trail[trail.lastIndex - 1] == step) trail.dropLast(1) else trail + step
        }
        return if (position == grid.goal) true else null
    }

    override fun onNumber(index: Int): Boolean? {
        val dir = MazeDir.entries.getOrNull(index) ?: return null
        return move(dir)
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val hintPath = remember(position, hint.visible) {
            if (hint.visible) grid.shortestPath(position).take(6) else emptyList()
        }
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val side = minOf(maxWidth, maxHeight, 440.dp)
                val panel = RoundedCornerShape(20.dp)
                Box(
                    Modifier.size(side)
                        .background(Color.White, panel)
                        .border(1.5.dp, Color(0xFFB5D3CF), panel)
                        .padding(10.dp)
                        .testTag("maze-board")
                        .semantics { contentDescription = "לוח מבוך ${grid.cols} על ${grid.rows}" }
                        .pointerInput(grid, solved) {
                            detectTapGestures { offset ->
                                if (solved) return@detectTapGestures
                                val c = (offset.x / (size.width.toFloat() / grid.cols)).toInt().coerceIn(0, grid.cols - 1)
                                val r = (offset.y / (size.height.toFloat() / grid.rows)).toInt().coerceIn(0, grid.rows - 1)
                                tapCell(MazeCell(c, r))?.let(answer)
                            }
                        }
                        .pointerInput(grid, solved) {
                            detectDragGestures { change, _ ->
                                if (solved) return@detectDragGestures
                                change.consume()
                                val c = (change.position.x / (size.width.toFloat() / grid.cols)).toInt().coerceIn(0, grid.cols - 1)
                                val r = (change.position.y / (size.height.toFloat() / grid.rows)).toInt().coerceIn(0, grid.rows - 1)
                                val target = MazeCell(c, r)
                                if (target != position) {
                                    tapCell(target)?.let(answer)
                                }
                            }
                        },
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawMazeGrid(grid, trail, hintPath)
                        val cw = size.width / grid.cols
                        val ch = size.height / grid.rows
                        drawPlayerDisc(
                            Offset((position.col + 0.5f) * cw, (position.row + 0.5f) * ch),
                            minOf(cw, ch) * 0.30f,
                            if (solved) Color(0xFF1F9D55) else Teal,
                        )
                    }
                }
            }
            DirectionalPad(
                tagPrefix = "maze",
                enabled = !solved,
                onDir = { dir -> move(dir)?.let(answer) },
            )
        }
    }
}

internal class GyroMazeRound(val grid: MazeGrid) : Challenge {
    override val question = Reading("ה|טו את ה|מ|בוך ו|גל|ג|לו את ה|כ|דור ל|י|עד", "ha|tˈu ʔˈet ha|ma|vˈoχ ve|ɡal|ɡe|lˈu ʔˈet ha|ka|dˈuʁ la|jˈa|ʔad")
    override val source = "הטו את המכשיר או לחצו על חיצי ההטיה כדי לגלגל את הכדור לכוכב"
    override val varietyKey get() = "gyro:${grid.cols}x${grid.rows}:${grid.start.col},${grid.start.row}:${grid.passages[0]}"
    override val hint = TimedHint(4200)
    override val minimumHeight = 490.dp

    private var bx by mutableFloatStateOf(grid.start.col + 0.5f)
    private var by by mutableFloatStateOf(grid.start.row + 0.5f)
    private var vx = 0f
    private var vy = 0f
    private var sensorAx = 0f
    private var sensorAy = 0f
    private var manualAx by mutableFloatStateOf(0f)
    private var manualAy by mutableFloatStateOf(0f)

    internal fun ballCell(): MazeCell =
        MazeCell(bx.toInt().coerceIn(0, grid.cols - 1), by.toInt().coerceIn(0, grid.rows - 1))

    /** Apply one physics tick; returns true when ball reaches goal center. */
    internal fun tick(dt: Float, ax: Float, ay: Float): Boolean {
        val next = grid.stepBall(bx, by, vx, vy, ax, ay, dt)
        bx = next[0]; by = next[1]; vx = next[2]; vy = next[3]
        return hypot(bx - (grid.goal.col + 0.5f), by - (grid.goal.row + 0.5f)) < 0.36f
    }

    /** Nudge ball one full cell in [dir] when the passage is open (accessible & keyboard fallback). */
    internal fun nudge(dir: MazeDir): Boolean? {
        val cur = ballCell()
        val next = grid.canStep(cur, dir) ?: return null
        hint.dismiss()
        bx = next.col + 0.5f
        by = next.row + 0.5f
        vx = 0f
        vy = 0f
        return if (next == grid.goal) true else null
    }

    override fun onNumber(index: Int): Boolean? {
        val dir = MazeDir.entries.getOrNull(index) ?: return null
        return nudge(dir)
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val context = LocalContext.current
        DisposableEffect(context, solved) {
            if (solved) return@DisposableEffect onDispose {}
            val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val sensor = manager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
                ?: manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    // Tilt left/right maps to -x, tilt forward/back maps to +y in portrait coordinates.
                    val gx = (-event.values[0]).coerceIn(-9.8f, 9.8f)
                    val gy = (event.values[1]).coerceIn(-9.8f, 9.8f)
                    sensorAx = if (kotlin.math.abs(gx) > 0.6f) gx * 1.4f else 0f
                    sensorAy = if (kotlin.math.abs(gy) > 0.6f) gy * 1.4f else 0f
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            if (sensor != null) {
                manager?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
            }
            onDispose { manager?.unregisterListener(listener) }
        }

        LaunchedEffect(grid, solved) {
            while (!solved) {
                val ax = sensorAx + manualAx
                val ay = sensorAy + manualAy
                if (ax != 0f || ay != 0f || vx != 0f || vy != 0f) {
                    if (tick(0.032f, ax, ay)) {
                        answer(true)
                        break
                    }
                }
                delay(32)
            }
        }

        val hintPath = remember(ballCell(), hint.visible) {
            if (hint.visible) grid.shortestPath(ballCell()).take(6) else emptyList()
        }

        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val side = minOf(maxWidth, maxHeight, 440.dp)
                val panel = RoundedCornerShape(20.dp)
                Box(
                    Modifier.size(side)
                        .background(Color(0xFFFBF8F1), panel)
                        .border(2.dp, Color(0xFF7CA4CC), panel)
                        .padding(10.dp)
                        .testTag("gyro-maze-board")
                        .semantics { contentDescription = "לוח מבוך ג׳ירוסקופ ${grid.cols} על ${grid.rows}" }
                        .pointerInput(grid, solved) {
                            detectDragGestures(
                                onDragEnd = { manualAx = 0f; manualAy = 0f },
                                onDragCancel = { manualAx = 0f; manualAy = 0f },
                            ) { change, dragAmount ->
                                if (solved) return@detectDragGestures
                                change.consume()
                                manualAx = (dragAmount.x * 0.45f).coerceIn(-12f, 12f)
                                manualAy = (dragAmount.y * 0.45f).coerceIn(-12f, 12f)
                            }
                        },
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawMazeGrid(grid, emptyList(), hintPath)
                        val cw = size.width / grid.cols
                        val ch = size.height / grid.rows
                        drawPlayerDisc(
                            Offset(bx * cw, by * ch),
                            minOf(cw, ch) * 0.28f,
                            if (solved) Color(0xFF1F9D55) else Color(0xFFD95D39),
                        )
                    }
                }
            }
            DirectionalPad(
                tagPrefix = "gyro",
                enabled = !solved,
                onDir = { dir -> nudge(dir)?.let(answer) },
            )
        }
    }
}

@Composable
private fun DirectionalPad(tagPrefix: String, enabled: Boolean, onDir: (MazeDir) -> Unit) {
    // Physical directions stay LTR so right arrow is on the right and left arrow is on the left.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val items = listOf(
                Triple(MazeDir.WEST, "◀", "left"),
                Triple(MazeDir.NORTH, "▲", "up"),
                Triple(MazeDir.SOUTH, "▼", "down"),
                Triple(MazeDir.EAST, "▶", "right"),
            )
            for ((dir, symbol, name) in items) {
                Pressable(
                    Modifier.size(width = 58.dp, height = 46.dp),
                    Color.White,
                    Teal,
                    enabled = enabled,
                    tag = "$tagPrefix-$name",
                    onClick = { onDir(dir) },
                ) {
                    Text(
                        symbol,
                        Modifier.fillMaxSize().wrapContentHeight(),
                        color = Ink,
                        fontFamily = Body,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawMazeGrid(grid: MazeGrid, trail: List<MazeCell>, hintPath: List<MazeCell>) {
    val cw = size.width / grid.cols
    val ch = size.height / grid.rows
    val wallStroke = maxOf(3f, minOf(cw, ch) * 0.10f)

    // Trail path
    if (trail.size >= 2) {
        val path = Path().apply {
            moveTo((trail[0].col + 0.5f) * cw, (trail[0].row + 0.5f) * ch)
            for (i in 1 until trail.size) {
                lineTo((trail[i].col + 0.5f) * cw, (trail[i].row + 0.5f) * ch)
            }
        }
        drawPath(path, Color(0xFF9ED4C8), style = Stroke(minOf(cw, ch) * 0.24f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    // Hint breadcrumb path
    if (hintPath.size >= 2) {
        val path = Path().apply {
            moveTo((hintPath[0].col + 0.5f) * cw, (hintPath[0].row + 0.5f) * ch)
            for (i in 1 until hintPath.size) {
                lineTo((hintPath[i].col + 0.5f) * cw, (hintPath[i].row + 0.5f) * ch)
            }
        }
        drawPath(path, Color(0xFFE9B44C), style = Stroke(minOf(cw, ch) * 0.18f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    // Start marker & Goal star
    val startCenter = Offset((grid.start.col + 0.5f) * cw, (grid.start.row + 0.5f) * ch)
    drawCircle(Color(0xFFD7F0E7), minOf(cw, ch) * 0.34f, startCenter)

    val goalCenter = Offset((grid.goal.col + 0.5f) * cw, (grid.goal.row + 0.5f) * ch)
    drawStar(goalCenter, minOf(cw, ch) * 0.34f, Color(0xFFE9B44C))

    // Walls
    for (r in 0 until grid.rows) {
        for (c in 0 until grid.cols) {
            val x0 = c * cw
            val y0 = r * ch
            val x1 = x0 + cw
            val y1 = y0 + ch
            if (!grid.isOpen(c, r, MazeDir.NORTH)) {
                drawLine(Ink, Offset(x0, y0), Offset(x1, y0), strokeWidth = wallStroke, cap = StrokeCap.Round)
            }
            if (!grid.isOpen(c, r, MazeDir.WEST)) {
                drawLine(Ink, Offset(x0, y0), Offset(x0, y1), strokeWidth = wallStroke, cap = StrokeCap.Round)
            }
            if (r == grid.rows - 1 && !grid.isOpen(c, r, MazeDir.SOUTH)) {
                drawLine(Ink, Offset(x0, y1), Offset(x1, y1), strokeWidth = wallStroke, cap = StrokeCap.Round)
            }
            if (c == grid.cols - 1 && !grid.isOpen(c, r, MazeDir.EAST)) {
                drawLine(Ink, Offset(x1, y0), Offset(x1, y1), strokeWidth = wallStroke, cap = StrokeCap.Round)
            }
        }
    }
}

private fun DrawScope.drawPlayerDisc(center: Offset, radius: Float, color: Color) {
    drawCircle(color, radius, center)
    drawCircle(Color.White.copy(alpha = 0.45f), radius * 0.35f, center - Offset(radius * 0.25f, radius * 0.25f))
}

private fun DrawScope.drawStar(center: Offset, radius: Float, color: Color) {
    val p = Path().apply {
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) radius else radius * 0.45f
            val a = -PI / 2 + i * PI / 5
            val x = center.x + (r * cos(a)).toFloat()
            val y = center.y + (r * sin(a)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(p, color)
}
