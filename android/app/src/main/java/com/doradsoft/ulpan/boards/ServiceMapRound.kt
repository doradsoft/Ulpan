package com.doradsoft.ulpan.boards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.AnswerReadings
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.answerClick
import org.json.JSONObject
import kotlin.math.roundToInt
import kotlin.math.sin

private val palette = longArrayOf(0xFFA9D8B8, 0xFFF3A6C0, 0xFFB0B9D9, 0xFFF5A676, 0xFFE6C79A, 0xFFCDB6EA, 0xFFFFD97A,
    0xFF9CC9EC, 0xFFBFDC7A, 0xFFF7B7A3, 0xFF7FD0CA, 0xFFD9A9D0).map { Color(it) }
private val border = Color(0xFF3F5663)
private val land = Color(0xFFE8E0CB)
private val sea = Color(0xFFC5E5F2)
private val amber = Color(0xFFE79D13)

@Composable
internal fun ServiceMapScreen(game: Game, home: () -> Unit, level: Difficulty) {
    val assets = LocalContext.current.assets
    val (map, voice) = remember(assets, game) {
        fun read(name: String) = assets.open(name).bufferedReader().use { it.readText() }
        val file = if (game == Game.CONTINENTS) "world_regions.json" else "service_regions.json"
        ServiceMap(JSONObject(read(file)).getJSONObject(game.name.removeSuffix("_MAP"))) to AnswerReadings(::read)
    }
    ChallengeRounds(game, home, level, { age, random -> map.parts(age, random).map { it.puzzle } }) { age, random -> map.deal(age, random).map { ServiceMapRound(it, voice) } }
}

private fun outline(rings: List<MapRing>) = Path().apply {
    fillType = PathFillType.EvenOdd
    for (ring in rings) {
        ring.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
        close()
    }
}

internal class ServiceMapRound(val deal: MapDeal, private val voice: AnswerReadings) : Challenge {
    private fun say(text: String) = checkNotNull(voice.resolve(text)) { text }

    val board = deal.board
    val cards = deal.cards
    val names = cards.map { say(it.name) }
    val regions = board.pieces.map { say(it.name) }
    override val question = say(deal.question)
    override val readings = (names + regions).distinctBy { it.text }
    override val varietyKey = board.puzzle + cards.joinToString { it.name }
    override val hint = TimedHint(4000)
    override val foundation = deal.puzzle && board.stations.isNotEmpty()
    override val boardWidth = 1100.dp
    override val source = when {
        deal.puzzle -> "גררו כל חלק למקומו במפה, או געו בחלק ואז במקום"
        cards.any { it.shape.isNotEmpty() } -> "גררו כל מדינה ליבשת שלה, או געו במדינה ואז ביבשת"
        else -> "גררו כל שם לאזור שלו, או געו בשם ואז באזור"
    }
    override fun minimumHeightFor(width: Dp) = if (width < 600.dp) 680.dp else 470.dp
    override val progressValue get() = placed.size
    val paths = board.pieces.map { outline(it.rings) }
    val shapes = cards.map { outline(it.shape) }
    val back = outline(board.land)
    val water = outline(board.sea)

    var placed by mutableStateOf(emptyList<Int>())
        private set
    var selected by mutableStateOf<Int?>(null)
        private set
    var missed by mutableStateOf<Int?>(null)
        private set
    private var attempt by mutableIntStateOf(0)
    val slots get() = deal.slots(placed)
    val hand get() = slots.filterNotNull()

    fun shown(region: Int) = region in deal.ready || (deal.puzzle && placed.any { cards[it].region == region })

    fun place(card: Int, region: Int): Boolean? {
        if (card !in hand || region !in board.pieces.indices) return null
        if (cards[card].region != region) {
            selected = card
            missed = card
            attempt++
            return false
        }
        hint.dismiss()
        selected = null
        missed = null
        placed = placed + card
        return true.takeIf { placed.size == cards.size }
    }

    override fun onNumber(index: Int, reader: BoardReader<Reading>): Boolean? {
        slots.getOrNull(index)?.let { choose(it, reader) }
        return null
    }

    fun choose(card: Int, reader: BoardReader<Reading>) {
        selected = if (selected == card) null else card
        missed = null
        reader.preview(names[card])
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        val shake = rememberShake(attempt)
        var root by remember { mutableStateOf(Offset.Zero) }
        var area by remember { mutableStateOf(Rect.Zero) }
        var drag by remember { mutableStateOf<Pair<Int, Offset>?>(null) }
        fun onBoard(at: Offset) = if (area.width == 0f || !area.contains(at)) null
            else MapPoint((at.x - area.left) * board.width / area.width, (at.y - area.top) * board.height / area.height)
        fun give(card: Int, region: Int?) {
            if (solved || region == null) return
            val before = placed.size
            place(card, region)?.let(answer) ?: if (placed.size > before) reader.preview(names[card]) else Unit
        }
        fun drop(card: Int, at: Offset) = onBoard(at)?.let { give(card, deal.landing(placed, card, it)) }
        // The names of the empty places stay a riddle.
        fun hear(region: Int?) = region?.takeIf(::shown)?.let { reader.preview(regions[it]) }

        BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { root = it.boundsInRoot().topLeft }, AbsoluteAlignment.TopLeft) {
            val wide = maxWidth > maxHeight
            val map: @Composable (Modifier) -> Unit = { modifier ->
                Box(modifier, Alignment.Center) {
                    Map(solved, Modifier.aspectRatio(board.width / board.height)
                        .onGloballyPositioned { area = it.boundsInRoot() }
                        .pointerInput(solved) {
                            fun region(at: Offset) = onBoard(at + area.topLeft)?.let(board::regionAt)
                            detectTapGestures(onLongPress = { hear(region(it)) }) { at ->
                                val card = selected
                                if (card == null || solved) hear(region(at)) else drop(card, at + area.topLeft)
                            }
                        }, ::hear, ::give)
                }
            }
            val tray: @Composable (Modifier, Int, Dp) -> Unit = { modifier, columns, height ->
                Column(modifier, Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
                    for (row in slots.chunked(columns)) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                        for (i in row) if (i == null) Spacer(Modifier.weight(1f).height(height)) else key(i) {
                            Card(i, drag?.first == i, if (missed == i) shake.value else 0f, { area }, reader,
                                { at -> drag = at?.let { i to it } }, { drop(i, it) }, Modifier.weight(1f).height(height))
                        }
                    }
                }
            }
            if (wide) Row(Modifier.fillMaxSize(), Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                map(Modifier.weight(1f, fill = false).fillMaxHeight())
                if (!solved) tray(Modifier.width(minOf(340.dp, this@BoxWithConstraints.maxWidth * .4f)), 2, minOf(150.dp, this@BoxWithConstraints.maxHeight / 2 - 10.dp))
            } else Column(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                map(Modifier.weight(1f).fillMaxWidth())
                if (!solved) tray(Modifier.widthIn(max = 560.dp).fillMaxWidth(), 4, 92.dp)
            }
            drag?.let { (card, at) -> Ghost(card, at, root, area, onBoard(at)) }
        }
    }

    /** A dragged piece has the size of the map, or of the lens, under the finger, which holds its middle. */
    @Composable
    private fun Ghost(card: Int, at: Offset, root: Offset, area: Rect, over: MapPoint?) =
        Canvas(Modifier.absoluteOffset { IntOffset((at.x - root.x).roundToInt(), (at.y - root.y).roundToInt()) }.size(1.dp).zIndex(9f)) {
            val unit = area.width / board.width * (over?.let(board::zoomAt) ?: 1f)
            if (shape(card, Offset.Zero, 72.dp.toPx())) return@Canvas
            if (!deal.puzzle) return@Canvas pin(Offset.Zero, 2.8.dp.toPx(), true)
            val region = cards[card].region
            val label = board.pieces[region].label
            withTransform({
                scale(unit, unit, Offset.Zero)
                translate(-label.x, -label.y)
            }) {
                withTransform({ translate(3f / unit, 6f / unit) }) { drawPath(paths[region], Color(0x44173D39)) }
                drawPath(paths[region], palette[region % palette.size])
                drawPath(paths[region], border, style = Stroke(2.dp.toPx() / unit, join = StrokeJoin.Round))
            }
        }

    @Composable
    private fun Card(
        i: Int, dragged: Boolean, shake: Float, goal: () -> Rect, reader: BoardReader<Reading>, move: (Offset?) -> Unit,
        drop: (Offset) -> Unit, modifier: Modifier,
    ) {
        var bounds by remember { mutableStateOf(Rect.Zero) }
        val release by rememberUpdatedState(drop)
        val card = cards[i]
        val lit = i == selected || (hint.visible && i == (selected ?: hand.first()))
        val shape = RoundedCornerShape(16.dp)
        Column(modifier.onGloballyPositioned { bounds = it.boundsInRoot() }.testTag("map-card-$i")
            .teaches("map", i == hand.firstOrNull()) { size ->
                val middle = Offset(size.width / 2, size.height / 2)
                if (goal().isEmpty) emptyList() else listOf(middle, middle + (goal().center - bounds.center) * .6f)
            }
            .pointerInput(i) {
                var at = Offset.Zero
                detectDragGestures(onDragStart = {
                    at = bounds.topLeft + it
                    missed = null
                    reader.lift(names[i])
                    move(at)
                }, onDragCancel = { move(null) }, onDragEnd = {
                    move(null)
                    reader.drop { release(at) }
                }) { change, by ->
                    change.consume()
                    at += by
                    move(at)
                }
            }
            .graphicsLayer { translationX = sin(shake * 22f) * 10.dp.toPx() * shake }
            .clip(shape).background(Color.White).border(if (lit) 4.dp else 2.dp, if (lit) amber else Color(0xFFDFD5BF), shape)
            .answerClick(onPreview = { reader.preview(names[i]) }) { choose(i, reader) }
            .semantics(mergeDescendants = true) {
                contentDescription = card.name
                selected = i == this@ServiceMapRound.selected
            }.padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.weight(1f).fillMaxWidth()) {
                if (dragged) return@Canvas
                if (deal.puzzle) {
                    val piece = board.pieces[card.region]
                    val unit = minOf(size.width / piece.width, size.height / piece.height) * .92f
                    withTransform({
                        translate(center.x - (piece.left + piece.width / 2) * unit, center.y - (piece.top + piece.height / 2) * unit)
                        scale(unit, unit, Offset.Zero)
                    }) {
                        drawPath(paths[card.region], palette[card.region % palette.size])
                        drawPath(paths[card.region], border, style = Stroke(1.5.dp.toPx() / unit, join = StrokeJoin.Round))
                    }
                } else if (!shape(i, center, size.minDimension)) pin(Offset(center.x, size.height * .95f), size.height / 17f, true)
            }
            BasicText(card.name, Modifier.fillMaxWidth().height(30.dp).wrapContentHeight().clearAndSetSemantics {}, maxLines = 2,
                autoSize = TextAutoSize.StepBased(9.sp, 17.sp, .5.sp),
                style = TextStyle(color = Ink, fontFamily = Body, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
        }
    }

    @Composable
    private fun Map(solved: Boolean, modifier: Modifier, hear: (Int?) -> Unit, give: (Int, Int) -> Unit) {
        val text = rememberTextMeasurer(64)
        val density = LocalDensity.current
        val hinted = if (hint.visible && !solved) (selected ?: hand.firstOrNull())?.let { cards[it].region } else null
        val shape = RoundedCornerShape(22.dp)
        val around = if (board.inland) listOf(Color(0xFFDDE8D6), Color(0xFFCADBC3)) else listOf(Color(0xFFD9F0F8), Color(0xFFB9DFEE))
        BoxWithConstraints(modifier.clip(shape).background(Brush.verticalGradient(around))
            .border(3.dp, Color(0xFF91BBC1), shape).testTag("service-map"), AbsoluteAlignment.TopLeft) {
            Canvas(Modifier.fillMaxSize()) {
                val unit = size.width / board.width
                layer(text, unit, Offset.Zero, 1f, hinted)
                val lens = board.lens ?: return@Canvas
                val box = Rect(Offset(lens.x, lens.y) * unit, Size(lens.w, lens.h) * unit)
                val corner = CornerRadius(16f * unit)
                val window = Path().apply { addRoundRect(RoundRect(box, corner)) }
                val frame = Stroke(2 * unit)
                val source = Offset((lens.x - lens.dx) / lens.zoom, (lens.y - lens.dy) / lens.zoom) * unit
                drawRoundRect(Color(0xFF35707F), source, box.size / lens.zoom, corner / lens.zoom, frame)
                clipPath(window) {
                    drawRect(sea, box.topLeft, box.size)
                    layer(text, unit * lens.zoom, Offset(lens.dx, lens.dy) * unit, lens.zoom, hinted)
                }
                drawPath(window, Color(0xFF35707F), style = frame)
            }
            // The drawing answers to touch. These places serve a keyboard and a screen reader.
            val unit = maxWidth / board.width
            for ((i, piece) in board.pieces.withIndex()) Box(Modifier
                .absoluteOffset(unit * piece.label.x - 5.dp, unit * piece.label.y - 5.dp).size(10.dp).testTag("map-region-$i")
                .semantics {
                    contentDescription = if (shown(i)) piece.name else "מקום ${i + 1}"
                    role = Role.Button
                    onClick {
                        val card = this@ServiceMapRound.selected
                        if (card == null || solved) hear(i) else if (!deal.puzzle || !shown(i)) give(card, i)
                        true
                    }
                })
        }
    }

    /** Draws the map once at its own size and once through the lens. Lines and names don't grow with it. */
    private fun DrawScope.layer(text: TextMeasurer, unit: Float, origin: Offset, zoom: Float, hinted: Int?) {
        // A map of one district has room for large names.
        val big = if (board.lens == null && !(board.world && board.stations.isNotEmpty())) 1.45f else 1f
        fun written(name: String, at: MapPoint) = (board.lens?.fits(name, at) == true) == zoom > 1f
        val line = (if (board.world) .7f else 1.2f) * unit / zoom * (if (zoom > 1f) 1.4f else 1f)
        fun at(p: MapPoint) = origin + Offset(p.x, p.y) * unit
        withTransform({
            translate(origin.x, origin.y)
            scale(unit, unit, Offset.Zero)
        }) {
            drawPath(water, sea)
            drawPath(back, land)
            for (i in board.pieces.indices) {
                val shown = shown(i)
                drawPath(paths[i], when {
                    shown -> palette[i % palette.size]
                    deal.outlined -> Color(0xFFF7F2E4)
                    else -> land
                })
                val dashes = if (shown) null else PathEffect.dashPathEffect(floatArrayOf(3 * line / unit, 3 * line / unit))
                drawPath(paths[i], if (shown || deal.outlined) border else land,
                    style = Stroke(line / unit, join = StrokeJoin.Round, pathEffect = if (deal.outlined) dashes else null))
            }
            // The hidden places must not cover the border of a piece beside them.
            if (!deal.outlined) for (i in board.pieces.indices) if (shown(i)) {
                drawPath(paths[i], border, style = Stroke(line / unit, join = StrokeJoin.Round))
            }
            if (hinted != null) {
                drawPath(paths[hinted], Color(0x66FFD34D))
                drawPath(paths[hinted], amber, style = Stroke(3 * line / unit, join = StrokeJoin.Round))
            }
        }
        fun write(name: String, center: Offset, height: Float, ink: Color, alpha: Float = 1f) {
            val style = TextStyle(fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = height.toSp())
            val drawn = text.measure(name, style, maxLines = 1, softWrap = false)
            val corner = center - Offset(drawn.size.width / 2f, drawn.size.height / 2f)
            drawText(drawn, Color.White.copy(alpha = .8f * alpha), corner, drawStyle = Stroke(height * .22f, join = StrokeJoin.Round))
            // A text without a style keeps the last one, which is the outline.
            drawText(drawn, ink.copy(alpha = alpha), corner, drawStyle = Fill)
        }
        for ((i, piece) in board.pieces.withIndex()) {
            if (!shown(i) || !written(piece.name, piece.label)) continue
            // The sea and the plain land leave room for the name of a small country, and every word gets a line.
            val lines = if (board.world) piece.name.split(' ') else listOf(piece.name)
            val fit = piece.width * 1.5f / lines.maxOf { it.length }
            val height = minOf(11f * big / zoom, if (board.world) maxOf(7.5f, fit) else fit) * unit * (if (zoom > 1f) 1.15f else 1f)
            for ((k, word) in lines.withIndex()) {
                val middle = at(piece.label) + Offset(0f, (k - (lines.size - 1) / 2f) * height)
                write(word, middle, height, Color(0xFF1F3340), if (deal.puzzle) 1f else .62f)
            }
        }
        for ((i, card) in cards.withIndex()) {
            val spot = card.at?.let(::at) ?: continue
            val done = i in placed
            if (!done && !deal.dots) continue
            val pinned = unit / zoom * (if (zoom > 1f) 1.25f else if (board.world) .85f else big)
            pin(spot, pinned, done)
            if (written(card.name, card.at)) write(card.name, spot + Offset(0f, 6.5f * pinned), (if (board.world) 7.6f else 7f) * pinned, Color(0xFF6D1712))
        }
    }

    /** The shape of a country, if the card has one. */
    private fun DrawScope.shape(card: Int, at: Offset, side: Float): Boolean {
        if (cards[card].shape.isEmpty()) return false
        val unit = side / 100
        withTransform({
            translate(at.x - side / 2, at.y - side / 2)
            scale(unit, unit, Offset.Zero)
        }) {
            drawPath(shapes[card], Color(0xFF8FC58A))
            drawPath(shapes[card], border, style = Stroke(1.dp.toPx() / unit, join = StrokeJoin.Round))
        }
        return true
    }

    private fun DrawScope.pin(at: Offset, unit: Float, full: Boolean) = withTransform({
        translate(at.x, at.y)
        scale(unit, unit, Offset.Zero)
    }) {
        val shape = Path().apply {
            moveTo(0f, 0f)
            lineTo(-4f, -6f)
            arcTo(Rect(Offset(0f, -8.27f), 4.6f), 150.5f, 239f, false)
            close()
        }
        drawPath(shape, if (full) Color(0xFFC4372F) else Color.White)
        drawPath(shape, Color(0xFF5B2320), style = Stroke(.8f, join = StrokeJoin.Round))
    }
}
