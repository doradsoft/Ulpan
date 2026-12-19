package com.doradsoft.ulpan.perception

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

internal fun plateRounds(level: Difficulty, random: Random): List<PlateRound> {
    val sizes = when (level) {
        Difficulty.BABY -> listOf(48, 100)
        Difficulty.LITTLE -> listOf(46, 73, 100)
        Difficulty.BIG -> listOf(46, 64, 82, 100)
        Difficulty.TEEN -> listOf(58, 72, 86, 100)
    }
    return List(5) { PlateRound(sizes, random) }
}

private val platePrompt = Reading("ה|ני|חו כל ל|חם ב|צ|ל|חת ה|מת|אי|מה",
    "ha|nˈi|χu kol lˈe|χem ba|tsa|lˈa|χat ha|mat|ʔi|mˈa")

internal class PlateRound(private val sizes: List<Int>, random: Random) :
    DropRound<Int, Int>(sizes, random, { it }) {
    override val minimumHeight = 440.dp
    override val question = platePrompt
    override val source = "וְאֶקְחָה פַת לֶחֶם\nבראשית י״ח, ה׳"
    override val instruction = "גררו לחם ושחררו מעל הצלחת"
    override fun pieceName(item: Int) = "לחם בגודל ${sizes.indexOf(item) + 1} מתוך ${sizes.size}"
    override fun targetName(target: Int) = "צלחת בגודל ${sizes.indexOf(target) + 1} מתוך ${sizes.size}"

    @Composable
    override fun Piece(item: Int) = Canvas(Modifier.fillMaxSize()) { drawPlaceSetting(item, false, true) }

    @Composable
    override fun Target(target: Int, contents: List<Int>, newest: Int?) =
        Canvas(Modifier.fillMaxSize()) { drawPlaceSetting(target, true, contents.isNotEmpty()) }
}

// Both shelves have equal-sized slots. A loaf should fit the inner rim exactly.
private fun DrawScope.drawPlaceSetting(percent: Int, plate: Boolean, bread: Boolean) {
    val unit = size.minDimension * percent / 10_000f
    withTransform({
        translate(center.x, center.y)
        scale(unit, unit, Offset.Zero)
    }) {
        if (plate) {
            drawCircle(Color(0x311A594C), 47f, Offset(0f, 2f))
            drawCircle(Color(0xFF347F8A), 47f, Offset.Zero)
            drawCircle(Color(0xFFF8FFFF), 45.5f, Offset.Zero)
            drawCircle(Color(0xFF2D94A8), 42.5f, Offset.Zero, style = Stroke(2f))
            repeat(24) { i ->
                rotate(15f * i, Offset.Zero) {
                    drawCircle(Color(0xFF4BAABD), 1.05f, Offset(0f, 39f))
                }
            }
            drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFDBEDEE), Color(0xFFA0C9CD)),
                Offset(3f, 5f), 40f), 36f, Offset.Zero)
        }
        if (bread) {
            drawCircle(Color(0x444F220F), 36f, Offset(0f, 1.5f))
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE697), Color(0xFFF5AF3D),
                Color(0xFFCE6720), Color(0xFF82350C)), Offset(-8f, -10f), 46f), 35.5f, Offset.Zero)
            drawCircle(Color(0xFF97471A), 35.5f, Offset.Zero, style = Stroke(1.3f))
            rotate(-28f, Offset.Zero) {
                for (y in listOf(-15f, 0f, 15f)) {
                    val radius = if (y == 0f) 23f else 19f
                    for ((color, dy) in listOf(Color(0xFFAC4A11) to 0f, Color(0xFFFFE6A4) to 2.8f)) {
                        drawArc(color, 196f, 148f, false, Offset(-radius, y - 5f + dy),
                            Size(radius * 2, 12f), style = Stroke(4f, cap = StrokeCap.Round))
                    }
                }
            }
            repeat(18) { i ->
                rotate(i * 20f, Offset.Zero) {
                    drawOval(Color(0xFFFFE7A7), Offset(-1f, -31f + (i % 3)), Size(1.7f, 3.3f))
                }
            }
        }
    }
}
