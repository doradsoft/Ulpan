package com.doradsoft.ulpan.anatomy

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.random.Random

internal data class FaceZone(val cx: Float, val cy: Float, val rx: Float, val ry: Float) {
    fun contains(x: Float, y: Float, pad: Float = 1f): Boolean {
        val dx = (x - cx) / (rx * pad)
        val dy = (y - cy) / (ry * pad)
        return dx * dx + dy * dy <= 1f
    }

    fun normalizedDistance(x: Float, y: Float): Float = hypot((x - cx) / rx, (y - cy) / ry)
}

internal enum class FacePart(
    val label: String,
    val prompt: Reading,
    val nameReading: Reading,
    val zones: List<FaceZone>,
) {
    EYEBROWS(
        "גבות",
        Reading("הי|כן ה|ג|בות?", "hej|χˈan ha|ɡa|bˈot"),
        Reading("ג|בות", "ɡa|bˈot"),
        listOf(FaceZone(136f, 134f, 44f, 18f), FaceZone(264f, 134f, 44f, 18f)),
    ),
    EYELASHES(
        "ריסים",
        Reading("הי|כן ה|רי|סים?", "hej|χˈan ha|ʁi|sˈim"),
        Reading("רי|סים", "ʁi|sˈim"),
        listOf(FaceZone(136f, 166f, 38f, 16f), FaceZone(264f, 166f, 38f, 16f)),
    ),
    EYES(
        "עיניים",
        Reading("הי|כן ה|עי|נ|יים?", "hej|χˈan ha|ʔej|nˈa|jim"),
        Reading("עי|נ|יים", "ʔej|nˈa|jim"),
        listOf(FaceZone(136f, 200f, 35f, 23f), FaceZone(264f, 200f, 35f, 23f)),
    ),
    EARS(
        "אוזניים",
        Reading("הי|כן ה|אוז|נ|יים?", "hej|χˈan ha|ʔoz|nˈa|jim"),
        Reading("אוז|נ|יים", "ʔoz|nˈa|jim"),
        listOf(FaceZone(58f, 224f, 32f, 48f), FaceZone(342f, 224f, 32f, 48f)),
    ),
    NOSE(
        "אף",
        Reading("הי|כן ה|אף?", "hej|χˈan ha|ʔˈaf"),
        Reading("אף", "ʔˈaf"),
        listOf(FaceZone(200f, 250f, 30f, 32f)),
    ),
    CHEEKS(
        "לחיים",
        Reading("הי|כן ה|ל|ח|י|ים?", "hej|χˈan ha|le|χa|jˈa|jim"),
        Reading("ל|ח|י|ים", "le|χa|jˈa|jim"),
        listOf(FaceZone(112f, 278f, 40f, 28f), FaceZone(288f, 278f, 40f, 28f)),
    ),
    MOUTH(
        "פה",
        Reading("הי|כן ה|פה?", "hej|χˈan ha|pˈe"),
        Reading("פה", "pˈe"),
        listOf(FaceZone(200f, 328f, 58f, 30f)),
    );

    fun hit(x: Float, y: Float, pad: Float = 1f): Boolean = zones.any { it.contains(x, y, pad) }
}

internal data class FacePalette(
    val skin: Color,
    val skinEdge: Color,
    val hair: Color,
    val iris: Color,
    val cheek: Color,
)

private val facePalettes = listOf(
    FacePalette(Color(0xFFFBD7B8), Color(0xFFC28458), Color(0xFF6B4423), Color(0xFF2D5A5E), Color(0xFFF49A9A)),
    FacePalette(Color(0xFFF6C9A2), Color(0xFFB5774B), Color(0xFF3E2A1E), Color(0xFF4F3824), Color(0xFFEF8F94)),
    FacePalette(Color(0xFFFDE0C6), Color(0xFFC88F65), Color(0xFF9C662C), Color(0xFF3B6E8C), Color(0xFFF5A3A3)),
    FacePalette(Color(0xFFE7B68E), Color(0xFFA0663C), Color(0xFF2E2119), Color(0xFF3A5A40), Color(0xFFE58285)),
)

internal fun faceHitPart(x: Float, y: Float, target: FacePart): FacePart? {
    if (target.hit(x, y, pad = 1.18f)) return target
    return FacePart.entries
        .mapNotNull { part ->
            val best = part.zones.minOf { it.normalizedDistance(x, y) }
            if (best <= 1.08f) part to best else null
        }
        .minByOrNull { it.second }
        ?.first
}

internal fun facePartRounds(level: Difficulty, random: Random): List<FacePartsRound> {
    val palette = facePalettes[random.nextInt(facePalettes.size)]
    val all = FacePart.entries.shuffled(random)
    val selected = if (level == Difficulty.BABY) {
        val core = listOf(FacePart.EYES, FacePart.NOSE, FacePart.MOUTH, FacePart.EARS).shuffled(random).first()
        listOf(core) + all.filter { it != core }.take(4)
    } else {
        all
    }
    return selected.map { FacePartsRound(it, palette) }
}

internal class FacePartsRound(
    val target: FacePart,
    private val palette: FacePalette,
) : Challenge {
    override val question = target.prompt
    override val completionReading = target.nameReading
    override val source = "געו באיבר המבוקש על גבי הפנים"
    override val varietyKey get() = target.name
    override val hint = TimedHint(4200)
    override val minimumHeight = 470.dp

    private var wrongPart by mutableStateOf<FacePart?>(null)
    private var attempt by mutableIntStateOf(0)

    override fun onNumber(index: Int): Boolean? {
        val chosen = FacePart.entries.getOrNull(index) ?: return null
        return submit(chosen)
    }

    internal fun submit(chosen: FacePart): Boolean {
        hint.dismiss()
        val ok = chosen == target
        wrongPart = chosen.takeUnless { ok }
        attempt++
        return ok
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        LaunchedEffect(attempt) {
            if (wrongPart != null) {
                delay(850)
                wrongPart = null
            }
        }
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val ratio = 400f / 440f
                val w = minOf(maxWidth, maxHeight * ratio, 440.dp)
                val h = w / ratio
                val panel = RoundedCornerShape(24.dp)
                Box(
                    Modifier.size(w, h)
                        .background(Color.White, panel)
                        .border(1.5.dp, Color(0xFFC2DBD7), panel)
                        .testTag("face-canvas")
                        .semantics { contentDescription = "איור פנים לזיהוי ${target.label}" }
                        .pointerInput(target, solved) {
                            detectTapGestures { offset ->
                                if (solved) return@detectTapGestures
                                val x = offset.x * 400f / size.width
                                val y = offset.y * 440f / size.height
                                val hit = faceHitPart(x, y, target) ?: return@detectTapGestures
                                answer(submit(hit))
                            }
                        },
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawFace(palette, target, solved, hint.visible, wrongPart)
                    }
                    // Accessible invisible touch targets for screen readers and UI tests.
                    for (part in FacePart.entries) {
                        val zone = part.zones.first()
                        Box(
                            Modifier
                                .offset(
                                    x = w * ((zone.cx - zone.rx) / 400f),
                                    y = h * ((zone.cy - zone.ry) / 440f),
                                )
                                .size(w * (zone.rx * 2f / 400f), h * (zone.ry * 2f / 440f))
                                .testTag("face-part-${part.name}")
                                .semantics { contentDescription = part.label },
                        )
                    }
                }
            }
            Text(
                if (solved) target.label else if (hint.visible) "חפשו את הסימון המוזהב: ${target.label}" else source,
                color = Teal,
                fontFamily = Body,
                fontWeight = FontWeight.Bold,
                fontSize = if (solved) 24.sp else 18.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun DrawScope.drawFace(
    p: FacePalette,
    target: FacePart,
    solved: Boolean,
    hint: Boolean,
    wrong: FacePart?,
) {
    val sx = size.width / 400f
    val sy = size.height / 440f
    fun pt(x: Float, y: Float) = Offset(x * sx, y * sy)
    fun sz(w: Float, h: Float) = Size(w * sx, h * sy)

    // Ears
    drawOval(p.skin, pt(32f, 180f), sz(52f, 88f))
    drawOval(p.skinEdge, pt(32f, 180f), sz(52f, 88f), style = Stroke(3.2f * sx))
    drawOval(p.skin, pt(316f, 180f), sz(52f, 88f))
    drawOval(p.skinEdge, pt(316f, 180f), sz(52f, 88f), style = Stroke(3.2f * sx))
    // Inner ear curves
    drawArc(p.skinEdge, 110f, 140f, false, pt(44f, 198f), sz(26f, 52f), style = Stroke(2.4f * sx, cap = StrokeCap.Round))
    drawArc(p.skinEdge, 290f, 140f, false, pt(330f, 198f), sz(26f, 52f), style = Stroke(2.4f * sx, cap = StrokeCap.Round))

    // Hair back crown
    drawOval(p.hair, pt(54f, 24f), sz(292f, 190f))

    // Face oval
    drawOval(p.skin, pt(64f, 56f), sz(272f, 344f))
    drawOval(p.skinEdge, pt(64f, 56f), sz(272f, 344f), style = Stroke(3.5f * sx))

    // Hair bangs
    val hairPath = Path().apply {
        moveTo(68f * sx, 134f * sy)
        cubicTo(82f * sx, 54f * sy, 138f * sx, 34f * sy, 200f * sx, 34f * sy)
        cubicTo(262f * sx, 34f * sy, 318f * sx, 54f * sy, 332f * sx, 134f * sy)
        cubicTo(300f * sx, 94f * sy, 256f * sx, 84f * sy, 200f * sx, 94f * sy)
        cubicTo(144f * sx, 84f * sy, 100f * sx, 94f * sy, 68f * sx, 134f * sy)
        close()
    }
    drawPath(hairPath, p.hair)

    // Eyebrows (y ~ 134)
    val leftBrow = Path().apply {
        moveTo(98f * sx, 138f * sy)
        quadraticTo(136f * sx, 116f * sy, 174f * sx, 138f * sy)
    }
    val rightBrow = Path().apply {
        moveTo(226f * sx, 138f * sy)
        quadraticTo(264f * sx, 116f * sy, 302f * sx, 138f * sy)
    }
    drawPath(leftBrow, p.hair, style = Stroke(8f * sx, cap = StrokeCap.Round))
    drawPath(rightBrow, p.hair, style = Stroke(8f * sx, cap = StrokeCap.Round))

    // Eyelashes (prominent curved fan at y ~ 156..178)
    fun lashes(cx: Float) {
        val offsets = listOf(-24f to -14f, -12f to -18f, 0f to -20f, 12f to -18f, 24f to -14f)
        for ((dx, dy) in offsets) {
            drawLine(
                Color(0xFF232323),
                pt(cx + dx * 0.85f, 180f),
                pt(cx + dx * 1.15f, 178f + dy),
                strokeWidth = 3.6f * sx,
                cap = StrokeCap.Round,
            )
        }
    }
    lashes(136f)
    lashes(264f)

    // Eyes (y ~ 200)
    fun eye(cx: Float) {
        drawOval(Color.White, pt(cx - 32f, 180f), sz(64f, 40f))
        drawOval(Color(0xFF26383A), pt(cx - 32f, 180f), sz(64f, 40f), style = Stroke(3f * sx))
        drawCircle(p.iris, 14f * sx, pt(cx, 200f))
        drawCircle(Color(0xFF151C1D), 7f * sx, pt(cx, 200f))
        drawCircle(Color.White, 3.2f * sx, pt(cx + 5f, 195f))
    }
    eye(136f)
    eye(264f)

    // Cheeks (y ~ 278)
    drawOval(p.cheek.copy(alpha = 0.62f), pt(78f, 256f), sz(68f, 44f))
    drawOval(p.cheek.copy(alpha = 0.62f), pt(254f, 256f), sz(68f, 44f))

    // Nose (y ~ 250)
    val nose = Path().apply {
        moveTo(200f * sx, 224f * sy)
        cubicTo(216f * sx, 244f * sy, 222f * sx, 268f * sy, 200f * sx, 274f * sy)
        cubicTo(178f * sx, 268f * sy, 184f * sx, 244f * sy, 200f * sx, 224f * sy)
        close()
    }
    drawPath(nose, Color(0xFFE7AC82))
    drawPath(nose, p.skinEdge, style = Stroke(3f * sx, join = StrokeJoin.Round))

    // Mouth (y ~ 328)
    val mouth = Path().apply {
        moveTo(150f * sx, 314f * sy)
        quadraticTo(200f * sx, 360f * sy, 250f * sx, 314f * sy)
        quadraticTo(200f * sx, 330f * sy, 150f * sx, 314f * sy)
        close()
    }
    drawPath(mouth, Color(0xFFD65A4F))
    drawPath(mouth, Color(0xFF99352C), style = Stroke(3.2f * sx, join = StrokeJoin.Round))

    // Highlight rings (solved green, hint gold, wrong red)
    fun ring(part: FacePart, color: Color) {
        for (z in part.zones) {
            drawRoundRect(
                color.copy(alpha = 0.22f),
                pt(z.cx - z.rx, z.cy - z.ry),
                sz(z.rx * 2f, z.ry * 2f),
                CornerRadius(24f * sx, 24f * sy),
            )
            drawRoundRect(
                color,
                pt(z.cx - z.rx, z.cy - z.ry),
                sz(z.rx * 2f, z.ry * 2f),
                CornerRadius(24f * sx, 24f * sy),
                style = Stroke(4.5f * sx),
            )
        }
    }
    if (solved) ring(target, Color(0xFF1F9D55))
    else {
        if (hint) ring(target, Color(0xFFD99A1E))
        if (wrong != null) ring(wrong, Color(0xFFC03927))
    }
}
