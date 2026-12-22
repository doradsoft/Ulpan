package com.doradsoft.ulpan.moving

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.colors.Paint
import kotlin.math.*

/** Each edible unit is drawn separately so a spoken number always matches the picture. */
@Composable
internal fun ShelfItem(item: ShelfItem, modifier: Modifier) {
    when (item.kind) {
        ShelfKind.COLOR -> {
            val paint = checkNotNull(item.paint)
            val fruit = when {
                item.variant == 0 -> if (paint == Paint.PINK) R.drawable.food_pink else paint.drawable
                paint == Paint.RED -> R.drawable.fruit_strawberry
                paint == Paint.GREEN -> R.drawable.fruit_pear
                paint == Paint.YELLOW -> R.drawable.fruit_banana
                paint == Paint.ORANGE -> R.drawable.fruit_apricot
                paint == Paint.PURPLE -> R.drawable.fruit_plum
                paint == Paint.PINK -> R.drawable.fruit_guava
                else -> error("Unknown fruit color")
            }
            Image(painterResource(fruit), null, modifier)
        }
        ShelfKind.COOKIE -> Canvas(modifier) { biscuit(checkNotNull(item.shape), item.rotation, item.variant) }
        ShelfKind.EGGS -> {
            val egg = ImageBitmap.imageResource(R.drawable.shelf_egg)
            Canvas(modifier) { carton(egg, item.count, item.variant) }
        }
        ShelfKind.YOGURTS, ShelfKind.BANANAS -> {
            val bananas = item.kind == ShelfKind.BANANAS
            val unit = ImageBitmap.imageResource(if (bananas) R.drawable.shelf_banana else R.drawable.shelf_yogurt)
            Canvas(modifier) { bunch(unit, item.count, bananas) }
        }
    }
}

private fun DrawScope.foodUnit(image: ImageBitmap, x: Float, y: Float, height: Float) {
    val width = height * image.width / image.height
    drawImage(image, dstOffset = IntOffset((x - width / 2).roundToInt(), (y - height / 2).roundToInt()),
        dstSize = IntSize(max(1, width.roundToInt()), max(1, height.roundToInt())), filterQuality = FilterQuality.Medium)
}

private fun DrawScope.bunch(image: ImageBitmap, count: Int, bananas: Boolean) {
    // Split large packs into two balanced rows. Incomplete rows stay centered.
    val rows = if (count > (if (bananas) 6 else 4)) 2 else 1
    val columns = (count + rows - 1) / rows
    val pitch = if (bananas) .46f else .95f
    val h = min(size.height / (rows * 1.09f), size.width / (columns * pitch + .13f))
    val step = h * pitch
    repeat(rows) { row ->
        val n = min(columns, count - row * columns)
        val y = center.y + (row - (rows - 1) / 2f) * h * 1.09f
        val left = center.x - (n - 1) * step / 2
        if (n > 1) {
            val dy = y - h * if (bananas) .435f else .341f
            val start = left + if (bananas) h * .035f else 0f
            val end = start + (n - 1) * step
            drawLine(if (bananas) Color(0xFF805429) else Color(0xFFAD1725),
                Offset(start, dy), Offset(end, dy), h * .095f, StrokeCap.Round)
            drawLine(if (bananas) Color(0xFFBAC03B) else Color(0xFFFF5248),
                Offset(start, dy - .018f * h), Offset(end, dy - .018f * h), .046f * h, StrokeCap.Round)
        }
        repeat(n) { i ->
            val x = left + i * step
            val angle = if (bananas) (n - 1 - 2 * i) * 1.85f else 0f
            rotate(angle, Offset(x, y)) { foodUnit(image, x, y, h) }
        }
    }
}

private val cartonOrders = listOf(
    listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11),
    listOf(5, 4, 3, 2, 1, 0, 11, 10, 9, 8, 7, 6),
    listOf(6, 7, 8, 9, 10, 11, 0, 1, 2, 3, 4, 5),
    listOf(0, 6, 1, 7, 2, 8, 3, 9, 4, 10, 5, 11),
    listOf(5, 11, 4, 10, 3, 9, 2, 8, 1, 7, 0, 6),
    listOf(0, 7, 2, 9, 4, 11, 6, 1, 8, 3, 10, 5),
)

private fun DrawScope.carton(egg: ImageBitmap, count: Int, variant: Int = 0) {
    // Identical cartons keep the remaining eggs as the only clue while varying occupied cup patterns.
    val columns = 6
    val unit = min(size.width / (columns + .32f), size.height / 2.52f)
    val w = (columns + .26f) * unit
    val h = unit * 2.16f
    val left = center.x - w / 2
    val top = center.y - h / 2 + .054f * unit
    val radius = CornerRadius(unit * .22f)
    drawRoundRect(Color(0xFF7D6049), Offset(left, top + unit * .10f), Size(w, h), radius)
    drawRoundRect(Color(0xFFE4CA9F), Offset(left, top), Size(w, h), radius)
    drawRoundRect(Color(0xFFFFEEC2), Offset(left, top), Size(w, h), radius, style = Stroke(unit * .048f))
    val filled = cartonOrders[variant.mod(cartonOrders.size)].take(count).toSet()
    repeat(columns * 2) { i ->
        val x = center.x + (i % columns - (columns - 1) / 2f) * unit
        val y = top + (i / columns + .6f) * unit
        drawOval(Color(0xFFFCE8BA), Offset(x - unit * .445f, y - unit * .35f), Size(.89f * unit, .85f * unit))
        drawOval(Color(0xFF997859), Offset(x - unit * .432f, y - unit * .41f), Size(.864f * unit, .838f * unit))
        if (i in filled) foodUnit(egg, x, y - .13f * unit, 1.025f * unit)
    }
}

private val cookiePalettes = listOf(
    Triple(Color(0xFF894514), Color(0xFFB7601A), listOf(Color(0xFFFFE7A5), Color(0xFFF2A346), Color(0xFFC76A1B))),
    Triple(Color(0xFF5D2D16), Color(0xFF854423), listOf(Color(0xFFD99A6C), Color(0xFFA96235), Color(0xFF773D1A))),
    Triple(Color(0xFF9E6A2C), Color(0xFFC68A3E), listOf(Color(0xFFFFF4C9), Color(0xFFF7CB76), Color(0xFFD89A3F))),
)

private fun DrawScope.biscuit(shape: ShelfShape, angle: Float, variant: Int = 0) {
    val (shadow, rim, fill) = cookiePalettes[variant.mod(cookiePalettes.size)]
    val outline = Path().apply {
        when (shape) {
            ShelfShape.CIRCLE -> addOval(Rect(-46f, -46f, 46f, 46f))
            ShelfShape.OVAL -> addOval(Rect(-61f, -35f, 61f, 35f))
            ShelfShape.SQUARE -> addRect(Rect(-41f, -41f, 41f, 41f))
            ShelfShape.RECTANGLE -> addRect(Rect(-66f, -32f, 66f, 32f))
            ShelfShape.DIAMOND -> {
                moveTo(0f, -48f)
                lineTo(32f, 0f)
                lineTo(0f, 48f)
                lineTo(-32f, 0f)
            }
            ShelfShape.PENTAGON, ShelfShape.HEXAGON -> {
                val n = if (shape == ShelfShape.PENTAGON) 5 else 6
                moveTo(0f, -48f)
                for (i in 1 until n) {
                    val a = (2 * PI * i / n).toFloat()
                    lineTo(48 * sin(a), -48 * cos(a))
                }
            }
            ShelfShape.TRIANGLE -> {
                moveTo(0f, -46f)
                lineTo(-49f, 39f)
                lineTo(49f, 39f)
            }
            ShelfShape.STAR -> repeat(10) { i ->
                val angle = (PI * (i / 5.0 - .5)).toFloat()
                val radius = if (i % 2 == 0) 50f else 26f
                if (i == 0) moveTo(0f, -radius) else lineTo(cos(angle) * radius, sin(angle) * radius)
            }
            ShelfShape.HEART -> {
                moveTo(0f, 45f)
                cubicTo(-94f, -17f, -28f, -67f, 0f, -28f)
                cubicTo(28f, -67f, 94f, -17f, 0f, 45f)
            }
        }
        close()
    }
    // Measure the actual rotated silhouette so long biscuits never leave their shelf slot.
    outline.transform(Matrix().apply { rotateZ(angle) })
    val bounds = outline.getBounds()
    val scale = min(size.width / (bounds.width + 9f), size.height / (bounds.height + 15f))
    withTransform({
        translate(center.x, center.y)
        scale(scale, scale, Offset.Zero)
        translate(-bounds.center.x, -bounds.center.y - 2f)
    }) {
        translate(0f, 4f) { drawPath(outline, shadow, style = Stroke(4f, join = StrokeJoin.Round)) }
        drawPath(outline, rim, style = Stroke(5f, join = StrokeJoin.Round))
        drawPath(outline, Brush.radialGradient(fill, Offset(-4f, -8f), 63f))
        scale(.84f, .84f, Offset.Zero) {
            drawPath(outline, Color(0xFFFFF6D6), style = Stroke(4f, join = StrokeJoin.Round))
        }
        clipPath(outline) {
            repeat(30) { i ->
                drawCircle(Color(0x65974910), .97f, Offset(i * 37f % 97 - 48f, i * 23f % 83 - 41f))
            }
        }
    }
}
