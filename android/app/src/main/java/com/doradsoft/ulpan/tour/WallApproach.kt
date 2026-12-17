package com.doradsoft.ulpan.tour

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin

private val limestone = listOf(0xFFE9C18C, 0xFFF0CD99, 0xFFE1B780, 0xFFF6D7AA, 0xFFE6BD8F).map { Color(it) }
private val paving = listOf(0xFFDDC4A5, 0xFFE6CFAD, 0xFFEED9BC, 0xFFDDC6AA, 0xFFE8D0B6).map { Color(it) }

@Composable
internal fun WallApproach(progress: Float, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val travel = 4.5f * progress.coerceIn(0f, 1f)
        val stride = travel * 4.25f
        val eye = 1.63f + .024f * cos(2f * stride)
        val sway = .034f * sin(stride)
        val horizon = h * (.465f + .0025f * cos(2f * stride))
        val focal = h * .88f
        val center = w * .5f - focal * wallPerspective

        // World coordinates in metres. Project the near and far edges separately as we walk.
        fun at(x: Float, y: Float, z: Float): Offset {
            val scale = focal / (z - travel).coerceAtLeast(1f)
            return Offset(center + (x - sway) * scale, horizon + (eye - y) * scale)
        }

        val path = Path()
        val joint = Stroke(width = (h * .0017f).coerceAtLeast(.65f))
        fun face(color: Color, a: Offset, b: Offset, c: Offset, d: Offset, seams: Boolean = false) {
            path.reset()
            path.moveTo(a.x, a.y)
            path.lineTo(b.x, b.y)
            path.lineTo(c.x, c.y)
            path.lineTo(d.x, d.y)
            path.close()
            drawPath(path, color)
            if (seams) drawPath(path, Color(0x665F452D), style = joint)
        }

        drawRect(Brush.verticalGradient(listOf(Color(0xFF87C3D4), Color(0xFFFFE6B8)), endY = horizon))
        val sun = Offset(.215f * w, .218f * h)
        drawCircle(Brush.radialGradient(listOf(Color(0xB0FFF5C7), Color(0x00FFF3BA)), sun, .24f * h),
            .24f * h, sun)
        drawCircle(Color(0xFFFFF7D5), .043f * h, sun)
        for (layer in 0..1) {
            val y = horizon - (.105f - layer * .048f) * h
            path.reset()
            path.moveTo(0f, y)
            path.cubicTo(w * .15f, y - h * .09f, w * .26f, y + .11f * h, w * .45f, y)
            path.lineTo(w, horizon)
            path.lineTo(0f, horizon)
            path.close()
            drawPath(path, if (layer == 0) Color(0xFFBEAAA0) else Color(0xFF899478))
        }
        // Sunlit rooftops beyond the valley.
        for (i in 0..18) {
            val x = .022f * i * w
            val roof = horizon - h * (.044f + .008f * (i * 3 % 5))
            if (i % 6 == 2) drawCircle(Color(0xFFEFDBB5), .011f * w, Offset(x + .012f * w, roof))
            drawRect(Color(0xFFD3B28E), Offset(x, roof), Size(.024f * w, horizon - roof))
            drawRect(Color(0xFFF6DFBA), Offset(x, roof), Size(.016f * w, horizon - roof))
        }

        drawRect(Color(0xFFA8A667), Offset(0f, horizon), Size(w, h - horizon))
        val near = travel + 1f
        face(Color(0xFFDAC1A1), Offset(center, horizon), at(3f, 0f, near),
            at(-1.95f, 0f, near), Offset(center, horizon))
        for (row in 35 downTo 0) {
            val z = row * .82f
            val end = z + .82f
            if (end <= near) break
            for (col in -1..5) {
                val left = -1.95f + (col + (row % 2) * .5f) * .825f
                val x = left.coerceAtLeast(-1.95f)
                val right = (left + .825f).coerceAtMost(3f)
                if (x >= right) continue
                face(paving[(row * 3 + col + 1) % paving.size],
                    at(x, 0f, z), at(right, 0f, z), at(right, 0f, end), at(x, 0f, end), true)
            }
            face(Color(0xFFF8E2BF), at(-2.16f, .08f, z), at(-1.95f, .08f, z),
                at(-1.95f, .08f, end), at(-2.16f, .08f, end), true)
        }

        // Cypresses and their long shadows along the verge.
        for (i in 12 downTo 0) {
            val z = 3f + i * 2.65f
            if (z <= near) break
            val x = -2.78f - (i % 3) * .3f
            val height = 3.45f + (i * 3 % 5) * .38f
            face(Color(0x2950514A), at(x, 0f, z), at(-.45f, 0f, z - .8f),
                at(x + height * 1.1f, 0f, z - .7f), at(-.9f, 0f, z + .05f))
            val base = at(x, .34f, z)
            val top = at(x, height, z)
            val radius = .44f * focal / (z - travel)
            drawLine(Color(0xFF72533B), base, at(x, 0f, z), radius * .33f)
            for (side in -1..1 step 2) {
                val edge = base.x + side * radius
                path.reset()
                path.moveTo(top.x, top.y)
                path.cubicTo(edge, top.y + radius * 2f, edge, base.y, base.x, base.y)
                path.close()
                drawPath(path, if (side < 0) Color(0xFF477656) else Color(0xFF234F43))
            }
        }

        fun wall(color: Color, x: Float, low: Float, high: Float, z: Float, end: Float, seams: Boolean = false) {
            face(color, at(x, low, z), at(x, high, z), at(x, high, end), at(x, low, end), seams)
        }
        wall(Color(0xFFE4C497), 3f, 0f, 4f, near, 500f)
        for (row in 0..9) {
            val y = row * .4f
            for (i in 0..37) {
                val z = (i + .5f * (row % 2)) * 1.05f
                val end = z + 1.05f
                if (end <= near || at(3f, y, end).x > w) continue
                val tone = ((i * 73 + row * 53) xor (i * row * 7)) % limestone.size
                wall(limestone[tone], 3f, y, y + .4f, z, end, true)
                if (end < travel + 12f) {
                    drawLine(Color(0x8AFFF1CB), at(3f, y + .385f, z + .02f),
                        at(3f, y + .385f, end - .02f), h * .002f)
                }
            }
        }
        wall(Color(0xFFAE7952), 3f, 3.77f, 3.9f, near, 500f)
        wall(Color(0xFFFFE4B6), 2.93f, 3.9f, 4.03f, near, 500f)
        for (i in 28 downTo 0) {
            val z = i * 1.84f
            if (z <= near) break
            face(Color(0xFFA4724E), at(3f, 4f, z), at(3.38f, 4f, z),
                at(3.38f, 4.72f, z), at(3f, 4.72f, z))
            wall(Color(0xFFF0CC93), 3f, 4f, 4.72f, z, z + .98f, true)
            wall(Color(0xFFFFE6B6), 2.98f, 4.64f, 4.74f, z, z + .98f)
        }
    }
}
