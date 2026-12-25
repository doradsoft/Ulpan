package com.doradsoft.ulpan.mirrors

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.prayer.Hand
import com.doradsoft.ulpan.prayer.Line
import com.doradsoft.ulpan.puzzles.Command
import com.doradsoft.ulpan.puzzles.restart
import com.doradsoft.ulpan.puzzles.rtl
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import com.doradsoft.ulpan.weather.rememberPictures
import com.doradsoft.ulpan.weather.rememberSceneClock
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

private val findHalf = Reading("מו|צ|אים את ה|ח|צי ה|ח|סר!", "mo|tse|ʔˈim ʔˈet ha|χˈe|tsi ha|χa|sˈeʁ")
private val completeSide = Reading("מש|לי|מים את ה|תמו|נה ב|מר|אה!", "maʃ|li|mˈim ʔˈet ha|tmu|nˈa ba|maʁ|ʔˈa")
private val paintWater = Reading("מ|ציי|רים את ה|הש|תק|פות ב|מ|ים!", "me|tsaj|ʁˈim ʔˈet ha|hiʃ|tak|fˈut ba|mˈa|jim")
private val completeSlant = Reading("מש|לי|מים מ|ע|בר ל|א|לכ|סון!", "maʃ|li|mˈim me|ʔˈe|veʁ la|ʔa|laχ|sˈon")
private val completeRug = Reading("מש|לי|מים את ה|ש|טי|ח!", "maʃ|li|mˈim ʔˈet ha|ʃa|tˈi|aχ")
private val completeWheel = Reading("מש|לי|מים את ה|גל|גל ה|מס|תו|בב!", "maʃ|li|mˈim ʔˈet ha|ɡal|ɡˈal ha|mis|to|vˈev")
private val findMirror = Reading("מו|צ|אים את קו ה|מר|אה!", "mo|tse|ʔˈim ʔˈet kˈav ha|maʁ|ʔˈa")
private val findMirrors = Reading("מו|צ|אים את כל ק|ווי ה|מר|אה!", "mo|tse|ʔˈim ʔˈet kˈol ka|vˈej ha|maʁ|ʔˈa")
private val foldIt = Reading("מ|קפ|לים!", "me|kap|lˈim")
private val noMore = Reading("אין עוד!", "ʔˈejn ʔˈod")
private val notThatHalf = Reading("זה לא ה|ח|צי ה|מת|אים!", "zˈe lˈo ha|χˈe|tsi ha|mat|ʔˈim")
private val noMatch = Reading("לא מת|ל|כד!", "lˈo mit|la|kˈed")
private val notDone = Reading("עוד לא!", "ʔˈod lˈo")
private val likeMirror = Reading("ב|דיוק כמו ב|מר|אה!", "be|djˈuk kmˈo ba|maʁ|ʔˈa")
private val matches = Reading("מת|ל|כד ב|דיוק!", "mit|la|kˈed be|djˈuk")
private val foundAll = Reading("מ|צ|אנו את כו|לם!", "ma|tsˈa|nu ʔˈet ku|lˈam")
private val wheelTurns = Reading("ה|גל|גל מס|תו|בב!", "ha|ɡal|ɡˈal mis|to|vˈev")

private val GLOW = Color(0xFF9DF3FF)
private val GOLD = Color(0xFFFFC23C)
private val night = Brush.verticalGradient(listOf(Color(0xFF3B2F6B), Color(0xFF241C49)))

private fun DrawScope.outline(points: List<Offset>, color: Color, stroke: Float = 0f) {
    val path = Path().apply {
        for ((i, point) in points.withIndex()) if (i == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
        close()
    }
    if (stroke > 0) drawPath(path, color, style = Stroke(stroke)) else drawPath(path, color)
}

/** A mirror of light that breathes. */
private fun DrawScope.mirror(from: Offset, to: Offset, clock: Float, color: Color = GLOW) {
    val breath = 0.5f + 0.5f * sin(clock * 2.4f)
    drawLine(color.copy(alpha = 0.14f + 0.1f * breath), from, to, 22.dp.toPx(), StrokeCap.Round)
    drawLine(color.copy(alpha = 0.35f), from, to, 11.dp.toPx(), StrokeCap.Round)
    drawLine(Color.White, from, to, 4.dp.toPx(), StrokeCap.Round)
    val run = (clock * 0.35f) % 1
    drawCircle(Color.White, 6.dp.toPx(), from + (to - from) * run)
}

private fun DrawScope.sky(clock: Float) {
    for (i in 0..36) drawCircle(Color.White.copy(alpha = 0.12f + 0.1f * sin(clock * 1.5f + i)), (1 + i % 3).dp.toPx(), Offset(size.width * ((i * 37 % 101) / 101f), size.height * ((i * 53 % 97) / 97f)))
}

/** Half a picture stands at a mirror, and the half that is brought to it completes it. */
internal class HalfRound(val twin: Twin, val pieces: List<Piece>) : Challenge {
    override val question = findHalf
    override val source = "שני החצאים נראים כמו משני צדי המראה"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = pieces.map { it.twin.reading } + notThatHalf
    override val completionReading get() = likeMirror
    override val missReading get() = notThatHalf
    override val varietyKey get() = "$pieces"
    override val hint = TimedHint(6000)
    override val minimumHeight = 520.dp
    override var progressValue by mutableIntStateOf(0)
        private set
    private var tried by mutableStateOf<Piece?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun put(piece: Piece): Boolean {
        hint.dismiss()
        tried = piece
        attempt++
        return (piece == Piece(twin)).also { if (it) progressValue++ }
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val clock = rememberSceneClock()
        val pictures = rememberPictures(pieces.map { it.twin.picture }.distinct())
        val frames = remember { mutableStateMapOf<Int, Rect>() }
        var over by remember { mutableStateOf<Int?>(null) }
        // A half that does not fit stays for a moment, so that the funny creature is seen.
        LaunchedEffect(attempt) {
            if (tried != null && tried != Piece(twin)) {
                delay(1300)
                tried = null
            }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(12.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(night), Alignment.Center) {
                    val side = minOf(maxWidth * 0.86f, maxHeight * 0.84f, 460.dp)
                    Canvas(Modifier.fillMaxSize()) { sky(clock.floatValue) }
                    Canvas(Modifier.size(side).testTag("picture")) {
                        val fit = tried == Piece(twin) || solved
                        scale(if (fit) 0.86f + 0.14f * cos(clock.floatValue * 5) else 1f, 1f) {
                            half(pictures.getValue(twin.picture), false, true)
                            tried?.let { half(pictures.getValue(it.twin.picture), true, it.mirrored) }
                        }
                    }
                    if (tried == null && !solved) Row(Modifier.size(side)) {
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.weight(1f).fillMaxHeight().padding(6.dp).border(if (over != null) 5.dp else 3.dp, if (over != null || hint.visible) GOLD else GLOW.copy(alpha = 0.5f), RoundedCornerShape(20.dp)).onGloballyPositioned { frames[0] = it.boundsInRoot() }.testTag("place"))
                    }
                    Canvas(Modifier.size(side)) { if (!solved) mirror(Offset(size.width / 2, -size.height * 0.05f), Offset(size.width / 2, size.height * 1.05f), clock.floatValue) }
                }
                if (!solved) Hand(pieces.indices.toList(), { true }, 128.dp, pieces.size) { i, modifier ->
                    val piece = pieces[i]
                    DragCard("half-$i", piece.twin.reading, hint.visible && piece == Piece(twin), 0f, frames, reader, { over = it }, { answer(put(piece)) }, { answer(put(piece)) }, modifier) {
                        Canvas(Modifier.size(108.dp).graphicsLayer { translationX = -27.dp.toPx() }) { half(pictures.getValue(piece.twin.picture), true, piece.mirrored) }
                    }
                }
            }
        }
    }

    /** The left half of a picture on the left, or on the right as in a mirror, or on the right without turning it. */
    private fun DrawScope.half(image: ImageBitmap, right: Boolean, mirrored: Boolean) {
        val side = Size(size.width / 2, size.height)
        fun draw(x: Float) = drawImage(image, IntOffset.Zero, IntSize(image.width / 2, image.height), IntOffset(x.roundToInt(), 0), IntSize(side.width.roundToInt() + 1, side.height.roundToInt()))
        if (right && mirrored) scale(-1f, 1f) { draw(0f) } else draw(if (right) side.width else 0f)
    }
}

/** A part of a mosaic is given, and the rest is painted with a finger. */
internal class PaintRound(val mosaic: Mosaic) : Challenge {
    private val way = mosaic.way
    private val wheel = way == Way.HALF_TURN || way == Way.THIRD_TURN
    override val question = when (way) {
        Way.SIDE -> completeSide
        Way.WATER -> paintWater
        Way.SLANT -> completeSlant
        Way.QUARTERS -> completeRug
        else -> completeWheel
    }
    override val source = when (way) {
        Way.SIDE -> "בוחרים צבע, וצובעים באצבע את הצד השני"
        Way.WATER -> "מה שקרוב למים קרוב למים גם בהשתקפות"
        Way.SLANT -> "קו המראה עובר באלכסון"
        Way.QUARTERS -> "שני קווי מראה: כל רבע הוא ההשתקפות של שכניו"
        Way.HALF_TURN -> "הגלגל נראה אותו הדבר אחרי חצי סיבוב"
        Way.THIRD_TURN -> "הגלגל נראה אותו הדבר אחרי שליש סיבוב"
    }
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = mosaic.paints.map { it.reading } + listOf(restart, notDone)
    override val completionReading get() = if (wheel) wheelTurns else likeMirror
    override val missReading get() = notDone
    override val varietyKey get() = "$way${mosaic.want}"
    override val hint = TimedHint(12000)
    override val minimumHeight = 540.dp

    /** Counts strokes, except one that filled everything wrongly. */
    override var progressValue by mutableIntStateOf(0)
        private set
    internal var put by mutableStateOf(emptyMap<Int, Paint>())
        private set
    internal var brush by mutableStateOf(mosaic.paints.first())
    private var erasing = false

    /** Cells that were wrong when everything was full. */
    internal var wrong by mutableStateOf(emptySet<Int>())
        private set

    internal fun paint(cell: Int): Paint? = if (mosaic.twins[cell] == cell) mosaic.want[cell] else put[cell]
    internal val right get() = mosaic.open.all { put[it] == mosaic.want[it] }

    /** A stroke that begins on a cell with the paint of the brush cleans. */
    internal fun begin(cell: Int) {
        hint.dismiss()
        wrong = emptySet()
        erasing = put[cell] == brush
    }

    internal fun touch(cell: Int) {
        if (mosaic.twins[cell] != cell) put = if (erasing) put - cell else put + (cell to brush)
    }

    /** The end of a stroke: right, or wrong when nothing is left to be painted. */
    internal fun end(): Boolean? {
        val result = if (right) true else if (!erasing && mosaic.open.all { mosaic.want[it] == null || it in put }) false else null
        if (result == false) wrong = mosaic.open.filter { put[it] != mosaic.want[it] }.toSet() else progressValue++
        return result
    }

    internal fun clean() {
        put = emptyMap()
        wrong = emptySet()
    }

    internal fun next(): Int? = mosaic.open.firstOrNull { it in put && put[it] != mosaic.want[it] } ?: mosaic.open.firstOrNull { put[it] != mosaic.want[it] }

    /** The length of one unit, and where the corner is. */
    internal fun spread(wide: Float, tall: Float): Pair<Float, Offset> {
        val all = mosaic.cells.flatten()
        val left = all.minOf { it.x }
        val right = all.maxOf { it.x }
        val top = all.minOf { it.y }
        val bottom = all.maxOf { it.y }
        val unit = minOf(wide * 0.92f / (right - left), tall * 0.92f / (bottom - top))
        return unit to Offset((wide - unit * (left + right)) / 2, (tall - unit * (top + bottom)) / 2)
    }

    internal fun cell(point: Offset): Int? = mosaic.cells.indices.firstOrNull { inside(mosaic.cells[it], point) }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val clock = rememberSceneClock()
        val help = if (hint.visible && !solved) next() else null
        val since = remember(solved) { clock.floatValue }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(night)) {
                    val density = LocalDensity.current
                    val (unit, corner) = spread(with(density) { maxWidth.toPx() }, with(density) { maxHeight.toPx() })
                    Canvas(
                        Modifier.fillMaxSize().pointerInput(solved, unit) {
                            if (!solved) awaitEachGesture {
                                val down = awaitFirstDown()
                                var last = cell((down.position - corner) / unit) ?: return@awaitEachGesture
                                down.consume()
                                begin(last)
                                touch(last)
                                while (!right) {
                                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    change.consume()
                                    val now = cell((change.position - corner) / unit) ?: continue
                                    if (now != last) touch(now)
                                    last = now
                                }
                                end()?.let(answer)
                            }
                        }.testTag("mosaic"),
                    ) {
                        val time = clock.floatValue
                        fun spot(point: Offset) = alive(point, if (solved) time - since else 0f, time) * unit + corner
                        sky(time)
                        if (way == Way.WATER) {
                            drawRect(Brush.verticalGradient(listOf(Color(0xFF2F86B8), Color(0xFF16456F)), size.height / 2, size.height), Offset(0f, size.height / 2), Size(size.width, size.height / 2))
                            for (i in 0..14) drawLine(Color.White.copy(alpha = 0.16f), Offset(size.width * ((i * 41 % 97) / 97f) + 8.dp.toPx() * sin(time + i), size.height * (0.53f + 0.03f * i)), Offset(size.width * ((i * 41 % 97) / 97f + 0.09f) + 8.dp.toPx() * sin(time + i), size.height * (0.53f + 0.03f * i)), 3.dp.toPx(), StrokeCap.Round)
                        }
                        for ((i, cell) in mosaic.cells.withIndex()) {
                            val paint = paint(i)
                            val open = mosaic.twins[i] != i
                            val middle = spot(cell.fold(Offset.Zero, Offset::plus) / cell.size.toFloat())
                            val points = cell.map { middle + (spot(it) - middle) * 0.93f }
                            if (paint == null) {
                                if (!solved) outline(points, Color.White.copy(alpha = if (open) 0.2f else 0.07f))
                            } else {
                                val color = Color(paint.color)
                                outline(points, lerp(color, Color.Black, 0.28f))
                                outline(cell.map { middle + (spot(it) - middle) * 0.84f - Offset(0f, unit * 0.02f) }, lerp(color, Color.White, 0.1f))
                            }
                            if (i in wrong) outline(points, Color.White, (3 + 2 * sin(time * 8)).dp.toPx())
                            if (help != null && (i == help || i == mosaic.twins[help])) outline(points, GOLD, 5.dp.toPx())
                        }
                        if (!solved) for ((from, to) in mosaic.mirrors) mirror(from * unit + corner, to * unit + corner, time)
                    }
                }
                if (!solved) Row(Modifier.fillMaxWidth().height(66.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                    for (paint in mosaic.paints) {
                        val chosen = brush == paint
                        val lit = help != null && mosaic.want[help] == paint
                        val rise by animateFloatAsState(if (chosen) 1f else 0.78f, spring(0.5f), label = "pot")
                        Box(
                            Modifier.size(64.dp).graphicsLayer {
                                scaleX = rise
                                scaleY = rise
                            }.background(Brush.verticalGradient(listOf(lerp(Color(paint.color), Color.White, 0.35f), Color(paint.color))), CircleShape)
                                .border(if (chosen) 5.dp else if (lit) 7.dp else 2.dp, if (chosen) Color(0xFF241C49) else if (lit) GOLD else Color.White, CircleShape)
                                .answerClick(onPreview = { reader.preview(paint.reading) }) {
                                    brush = paint
                                    reader.preview(paint.reading)
                                }.testTag("pot-${paint.sign}"),
                        )
                    }
                    Command(restart, Color(0xFFE6E0F5), put.isNotEmpty(), Modifier.width(92.dp).testTag("restart"), reader, act = ::clean)
                }
            }
        }
    }

    /** Where a point of the finished mosaic is, when it came alive [since] seconds ago. */
    private fun alive(point: Offset, since: Float, clock: Float): Offset {
        if (since <= 0) return point
        val ease = minOf(1f, since)
        return when (way) {
            // It flaps.
            Way.SIDE -> Offset(3 + (point.x - 3) * (1 - ease * (0.16f - 0.16f * cos(clock * 5))), point.y)
            // Waves pass in the water.
            Way.WATER -> if (point.y > 4) point + Offset(ease * 0.1f * (point.y - 4) * sin(clock * 3 + point.y * 1.6f), 0f) else point + Offset(0f, 0f)
            // It flies along the mirror.
            Way.SLANT -> mosaic.mirrors[0].let { (from, to) -> point + (to - from) / 7f * (ease * 0.22f * sin(clock * 4)) }
            Way.QUARTERS -> Offset(3f, 3f).let { it + (point - it) * (1 - ease * 0.07f * (1 + sin(clock * 4 - (point - it).getDistance() * 1.4f))) }
            else -> {
                val angle = maxOf(0f, since - 0.2f) * 0.9f
                Offset(point.x * cos(angle) - point.y * sin(angle), point.x * sin(angle) + point.y * cos(angle))
            }
        }
    }
}

private fun inside(outline: List<Offset>, point: Offset): Boolean {
    var inside = false
    for ((i, a) in outline.withIndex()) {
        val b = outline[(i + 1) % outline.size]
        if (a.y > point.y != b.y > point.y && point.x < (b.x - a.x) * (point.y - a.y) / (b.y - a.y) + a.x) inside = !inside
    }
    return inside
}

/** A mirror is turned over a paper, and then the paper is folded along it. When both parts meet, the mirror stays. */
internal class FoldRound(val paper: Paper, val all: Boolean, start: Float) : Challenge {
    override val question = if (all) findMirrors else findMirror
    override val source = if (all) "מסובבים את המראה ומקפלים. יש צורות בלי אף קו" else "מסובבים את המראה באצבע, ומקפלים"
    override val autoReadings get() = emptyList<Reading>()
    override val readings get() = listOfNotNull(foldIt, noMore.takeIf { all }, matches, noMatch)
    override val completionReading get() = if (all) foundAll else matches
    override val missReading get() = if (early) notDone else noMatch
    override val varietyKey get() = paper.name
    override val hint = TimedHint(12000)
    override val minimumHeight = 540.dp
    override var progressValue by mutableIntStateOf(0)
        private set

    /** Of the mirror, in degrees. */
    internal var angle by mutableFloatStateOf(start)
    internal var found by mutableStateOf(emptyList<Float>())
        private set
    private var early by mutableStateOf(false)

    private fun near() = paper.axes.minByOrNull { between(it, angle) }?.takeIf { between(it, angle) < 7 }

    /** Folds along the mirror: true when it was the last one, false when the parts do not meet. */
    internal fun fold(): Boolean? {
        hint.dismiss()
        early = false
        val axis = near() ?: return false
        angle = axis
        if (axis !in found) {
            found = found + axis
            progressValue++
        }
        return if (all) null else true
    }

    /** Says that there are no more mirrors. */
    internal fun finish(): Boolean {
        hint.dismiss()
        early = true
        return (found.size == paper.axes.size).also { if (it) progressValue++ }
    }

    internal fun next() = paper.axes.firstOrNull { it !in found }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val clock = rememberSceneClock()
        val turn = remember { Animatable(0f) }
        var folds by remember { mutableIntStateOf(0) }
        var folding by remember { mutableStateOf(false) }
        var met by remember { mutableStateOf(false) }
        val say by rememberUpdatedState(answer)
        LaunchedEffect(folds) {
            if (folds == 0) return@LaunchedEffect
            val before = found.size
            // The paper is folded first, and only then is it told whether the parts meet.
            met = near() != null
            near()?.let { angle = it }
            turn.animateTo(1f, tween(650))
            val result = fold()
            if (result != null) say(result) else if (found.size > before) reader.preview(matches)
            delay(700)
            turn.animateTo(0f, tween(450))
            folding = false
        }
        val help = hint.visible && !solved
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().padding(vertical = 4.dp), Arrangement.spacedBy(10.dp)) {
                if (all) Line(rtl("קווי מראה: ${found.size}"), 19.sp, Modifier.align(Alignment.CenterHorizontally).background(Color(0xFFE3F1FB), RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 6.dp), lines = 1)
                Canvas(
                    Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).background(night).teaches("paper", !solved) { size -> around(Offset(size.width / 2, size.height / 2), minOf(size.width, size.height) * 0.36f, -30f, 40f) }.pointerInput(solved, folding) {
                        if (!solved && !folding) awaitEachGesture {
                            val down = awaitFirstDown()
                            fun turnTo(point: Offset) {
                                val way = point - Offset(size.width / 2f, size.height / 2f)
                                if (way.getDistance() > 24.dp.toPx()) angle = (atan2(way.y, way.x) * 180 / PI.toFloat() + 360) % 180
                            }
                            down.consume()
                            hint.dismiss()
                            turnTo(down.position)
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id && it.pressed } ?: break
                                change.consume()
                                turnTo(change.position)
                            }
                        }
                    }.testTag("paper"),
                ) {
                    val time = clock.floatValue
                    val r = size.minDimension * 0.39f
                    sky(time)
                    val beat = if (solved && !folding) 1 + 0.04f * sin(time * 5) else 1f
                    fun spot(point: Offset) = center + point * r * beat
                    fun ends(angle: Float, long: Float) = Offset(cos(angle * PI.toFloat() / 180), sin(angle * PI.toFloat() / 180)).let { spot(it * -long) to spot(it * long) }
                    val color = Color(0xFFFFB347)
                    drawCircle(Color.White.copy(alpha = 0.12f), r * 1.16f, style = Stroke(2.dp.toPx()))
                    val way = Offset(cos(angle * PI.toFloat() / 180), sin(angle * PI.toFloat() / 180))
                    val across = Offset(-way.y, way.x)
                    if (turn.value > 0) {
                        val still = cut(paper.outline, across, -1f)
                        val flap = cut(paper.outline, across, 1f).map { it - across * ((it.x * across.x + it.y * across.y) * (1 - cos(turn.value * PI.toFloat()))) }
                        // What was there, what stays, and the part that comes over it.
                        outline(paper.outline.map(::spot), Color.White.copy(alpha = 0.13f))
                        outline(still.map(::spot), color)
                        outline(flap.map(::spot), if (turn.value < 0.5f) color else (if (met) Color(0xFF8BE08F) else Color(0xFFFF7F6B)).copy(alpha = 0.82f))
                    } else {
                        outline(paper.outline.map { spot(it) + Offset(0f, r * 0.03f) }, lerp(color, Color.Black, 0.35f))
                        outline(paper.outline.map(::spot), color)
                        outline(paper.outline.map { spot(it * 0.88f) }, Color(0xFFFFC974))
                    }
                    for (axis in found) ends(axis, 1.1f).let { (from, to) -> drawLine(Color(0xFFFFE08A), from, to, 5.dp.toPx(), StrokeCap.Round) }
                    if (help) next()?.let { axis -> ends(axis, 1.16f).toList().forEach { drawCircle(GOLD.copy(alpha = 0.6f + 0.3f * sin(time * 6)), 20.dp.toPx(), it) } }
                    if (!solved || folding) ends(angle, 1.16f).let { (from, to) ->
                        mirror(from, to, time)
                        for (end in listOf(from, to)) {
                            drawCircle(Color.White, 15.dp.toPx(), end)
                            drawCircle(Color(0xFF3FA9C9), 10.dp.toPx(), end)
                        }
                    }
                }
                if (!solved) Row(Modifier.fillMaxWidth().height(62.dp), Arrangement.spacedBy(10.dp)) {
                    if (all) Command(noMore, if (help && next() == null) GOLD else Color(0xFFE6E0F5), !folding, Modifier.weight(1f).testTag("no-more"), reader) { if (!folding) answer(finish()) }
                    Command(foldIt, Color(0xFFBFEFC4), !folding, Modifier.weight(1.6f).testTag("fold"), reader, "↷") {
                        if (!folding) {
                            hint.dismiss()
                            folding = true
                            folds++
                        }
                    }
                }
            }
        }
    }
}

/** The part of an outline that lies on one side of a line through the middle. */
internal fun cut(outline: List<Offset>, across: Offset, side: Float): List<Offset> = outline.indices.flatMap { i ->
    val a = outline[i]
    val b = outline[(i + 1) % outline.size]
    val from = (a.x * across.x + a.y * across.y) * side
    val to = (b.x * across.x + b.y * across.y) * side
    listOfNotNull(a.takeIf { from >= 0 }, if (from >= 0 != to >= 0) a + (b - a) * (from / (from - to)) else null)
}
