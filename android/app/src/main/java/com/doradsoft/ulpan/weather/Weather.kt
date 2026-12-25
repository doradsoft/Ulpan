package com.doradsoft.ulpan.weather

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import com.doradsoft.ulpan.Challenge
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.science.illustration
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.plus
import com.doradsoft.ulpan.speech.spokenTens
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** What the boy can put on, in the order of drawing: every item is a layer over the one before. Keep in sync with SwiftUI. */
internal enum class Wear(val reading: Reading) {
    BOOTS(Reading("מ|ג|פ|יים", "ma|ɡa|fˈa|jim")),
    SANDALS(Reading("סנ|ד|לים", "san|da|lˈim")),
    SWEATER(Reading("סוו|דר", "svˈe|deʁ")),
    COAT(Reading("מ|עיל חם", "me|ʔˈil χˈam")),
    RAINCOAT(Reading("מ|עיל ג|שם", "me|ʔˈil ɡˈe|ʃem")),
    SCARF(Reading("צ|עיף", "tsa|ʔˈif")),
    GLOVES(Reading("כפ|פות", "kfa|fˈot")),
    SUNGLASSES(Reading("מש|ק|פי ש|מש", "miʃ|ke|fˈej ʃˈe|meʃ")),
    SUNHAT(Reading("כו|בע ש|מש", "kˈo|va ʃˈe|meʃ")),
    WOOL_HAT(Reading("כו|בע צ|מר", "kˈo|va tsˈe|meʁ")),
    BOTTLE(Reading("בק|בוק מ|ים", "bak|bˈuk mˈa|jim")),
    UMBRELLA(Reading("מט|רי|יה", "mit|ʁi|jˈa"));

    val layer = "wear_${name.lowercase()}"
    val item = "item_${name.lowercase()}"
}

/** A weather, with what fits it and what does not. Nobody goes out without what he [must] wear. */
internal enum class Sky(val reading: Reading, val fits: List<Wear>, val clash: List<Wear>, val face: String, val complaint: Reading, val must: Wear? = null) {
    SUN(Reading("חם מ|אוד ב|חוץ", "χˈam me|ʔˈod ba|χˈuts"), listOf(Wear.SUNHAT, Wear.BOTTLE, Wear.SANDALS, Wear.SUNGLASSES),
        listOf(Wear.COAT, Wear.WOOL_HAT, Wear.SCARF, Wear.GLOVES, Wear.SWEATER), "child_hot", Reading("חם לי!", "χˈam lˈi")),
    RAIN(Reading("יו|רד ג|שם", "jo|ʁˈed ɡˈe|ʃem"), listOf(Wear.UMBRELLA, Wear.BOOTS, Wear.RAINCOAT),
        listOf(Wear.SANDALS, Wear.SUNHAT, Wear.SUNGLASSES), "child_cold", Reading("א|ני נר|טב!", "ʔa|nˈi niʁ|tˈav")),
    SNOW(Reading("יו|רד ש|לג", "jo|ʁˈed ʃˈe|leɡ"), listOf(Wear.COAT, Wear.WOOL_HAT, Wear.GLOVES, Wear.SCARF, Wear.BOOTS),
        listOf(Wear.SANDALS, Wear.SUNHAT, Wear.SUNGLASSES), "child_cold", Reading("קר לי!", "kˈaʁ lˈi"), must = Wear.COAT),
    WIND(Reading("רו|ח קרי|רה", "ʁˈu|aχ kʁi|ʁˈa"), listOf(Wear.SWEATER, Wear.SCARF),
        listOf(Wear.SANDALS, Wear.SUNHAT, Wear.SUNGLASSES), "child_cold", Reading("קר לי!", "kˈaʁ lˈi")),
}

private val units = listOf("", "ʔaχˈat", "ʃtˈej", "ʃalˈoʃ", "ʔˈaʁba", "χamˈeʃ", "ʃˈeʃ", "ʃˈeva", "ʃmˈone", "tˈeʃa", "ʔˈeseʁ")
private val teens = listOf("ʔaχˈat", "ʃtˈejm", "ʃlˈoʃ", "ʔaʁbˈa", "χamˈeʃ", "ʃˈeʃ", "ʃvˈa", "ʃmˈone", "tʃˈa")

/** The IPA of 0 to 119 degrees, which are feminine. The words are joined by commas, so that the amount is one unit. */
private fun spoken(n: Int): String {
    val parts = mutableListOf<String>()
    if (n >= 100) parts += "meʔˈa"
    val rest = n % 100
    val and = if (parts.isEmpty()) "" else "ve"
    when {
        n == 0 -> parts += "ʔˈefes"
        rest == 0 -> Unit
        rest <= 10 -> parts += and + if (rest == 2 && n > 100) "ʃtˈajim" else units[rest]
        rest < 20 -> parts += "$and${teens[rest - 11]},ʔesʁˈe"
        rest % 10 == 0 -> parts += and + spokenTens[rest / 10]
        else -> parts += "${spokenTens[rest / 10]},ve${if (rest % 10 == 2) "ʃtˈajim" else units[rest % 10]}"
    }
    return parts.joinToString(",") + ",maʔalˈot"
}

private val minus = Reading("מי|נוס", "mˈi|nus")

/** A temperature in words. Keep in sync with Swift. */
internal fun degrees(n: Int): Reading = when {
    n < 0 -> minus + degrees(-n)
    n == 1 -> Reading("מ|ע|לה א|חת", "ma|ʔa|lˈa ʔa|χˈat")
    else -> Reading("$n\u00a0מעלות", spoken(n))
}

/** A change of temperature, of two degrees or more. */
internal fun byDegrees(n: Int) = Reading("ב־$n\u00a0מעלות", "be,${spoken(n)}")

internal fun weatherRounds(level: Difficulty, random: Random): List<Challenge> {
    fun dress(sky: Sky, needs: Int, extra: Int) = DressRound(sky, (sky.fits.shuffled(random).sortedBy { it != sky.must }.take(needs) + sky.clash.shuffled(random).take(extra)).shuffled(random))
    fun pick(range: IntRange) = range.random(random)
    return when (level) {
        Difficulty.BABY -> {
            val skies = listOf(Sky.SUN, Sky.RAIN, Sky.SNOW).shuffled(random)
            skies.take(2).map { dress(it, 1, 2) } + dress(skies[2], 2, 1) + dress(skies[0], 2, 2)
        }
        Difficulty.LITTLE -> {
            val skies = listOf(dress(Sky.RAIN, 3, 2), dress(Sky.SNOW, 3, 2), dress(Sky.WIND, 2, 3), dress(Sky.SUN, 3, 2)).shuffled(random)
            val zones = ThermoRound.zones(random)
            listOf(skies[0], zones[0], IceCreamRound.deal(random), skies[1], zones[1])
        }
        Difficulty.BIG -> {
            val morning = pick(8..16)
            val noon = pick(22..30)
            listOf(ThermoRound.set(pick(3..34).let { if (it % 5 == 0) it + 1 else it }), forecast(3, false, random), ThermoRound.change(morning, pick(6..12)),
                if (random.nextBoolean()) ThermoRound.boil() else ThermoRound.body(), ThermoRound.change(noon, -pick(7..12)))
        }
        Difficulty.TEEN -> {
            val night = -pick(2..7)
            val day = pick(2..6)
            listOf(ThermoRound.change(night, -night + pick(3..9)), ThermoRound.abroad(listOf(0, 10, 20, 30).random(random)), forecast(5, true, random),
                ThermoRound.change(day, -day - pick(2..7)))
        }
    }
}

/** The time since the round began, for everything that moves in the scene. */
@Composable
internal fun rememberSceneClock(): FloatState {
    val clock = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var before = withInfiniteAnimationFrameNanos { it }
        while (true) withInfiniteAnimationFrameNanos {
            clock.floatValue += (it - before) / 1e9f
            before = it
        }
    }
    return clock
}

@Composable
internal fun rememberPictures(names: List<String>): Map<String, ImageBitmap> {
    val assets = LocalContext.current.assets
    return remember { names.associateWith { checkNotNull(assets.illustration("object_$it")) { it } } }
}

internal val childLayers = listOf("child", "child_happy", "child_calm", "child_cold", "child_hot")

/** The boy with a [face] and everything that he wears. The picture is 300 by 420. */
@Composable
internal fun Child(pictures: Map<String, ImageBitmap>, face: String, worn: Collection<Wear>, modifier: Modifier) = Box(modifier) {
    for (layer in listOf("child", face) + worn.sorted().map { it.layer }) Image(pictures.getValue(layer), null, Modifier.fillMaxSize())
}

private fun mix(from: Color, to: Color, part: Float) = androidx.compose.ui.graphics.lerp(from, to, part.coerceIn(0f, 1f))

/** The sky and the ground. [warm] goes from 0 in the frost to 1 in the heat, and [grey] is the part of the clouds. */
internal fun DrawScope.outdoors(warm: Float, grey: Float, snow: Float, clock: Float) {
    val w = size.width
    val h = size.height
    val clear = if (warm < 0.5f) mix(Color(0xFFA9CDE8), Color(0xFF8FD3F4), warm * 2) else mix(Color(0xFF8FD3F4), Color(0xFFFFD28A), warm * 5 - 4)
    drawRect(Brush.verticalGradient(listOf(mix(clear, Color(0xFF8D9BAA), grey), mix(Color(0xFFF3FAF6), Color(0xFFCBD3DA), grey)), 0f, h * 0.72f))
    if (grey < 1f) {
        val r = h * (0.05f + 0.05f * warm)
        val sun = Offset(w * 0.8f, h * 0.17f)
        val color = mix(Color(0xFFFFE48A), Color(0xFFFFA31A), warm).copy(alpha = (1 - grey * 1.6f).coerceAtLeast(0f))
        rotate(clock * 14, sun) {
            for (i in 0..11) {
                val way = Offset(cos(i * 0.5236f), sin(i * 0.5236f))
                drawLine(color, sun + way * r * 1.35f, sun + way * r * (1.55f + 0.5f * warm), r * 0.16f, StrokeCap.Round)
            }
        }
        drawCircle(color, r, sun)
    }
    for (i in 0..2) if (grey > 0.02f) {
        val x = ((i * 0.37f + clock * 0.008f) % 1.3f - 0.15f) * w
        for ((dx, dy, r) in listOf(Triple(-0.06f, 0f, 0.05f), Triple(0f, -0.025f, 0.065f), Triple(0.07f, 0f, 0.05f)))
            drawCircle(Color(0xFFEDF1F5), r * h * minOf(1f, grey * 2), Offset(x + dx * h, h * (0.1f + 0.06f * (i % 2) + dy)))
    }
    val grass = mix(mix(Color(0xFF7FAE62), Color(0xFFB9B865), warm * 1.6f - 0.8f), Color(0xFFF4F9FD), snow)
    drawOval(mix(grass, Color(0xFF4C7A4A), 0.16f * (1 - snow)), Offset(-w * 0.2f, h * 0.56f), Size(w * 0.9f, h * 0.4f))
    drawRect(grass, Offset(0f, h * 0.7f), Size(w, h * 0.3f))
}

private fun scatter(i: Int, salt: Float) = abs(sin(i * 12.9898f + salt) * 43758.547f) % 1f

internal fun DrawScope.rainfall(clock: Float) {
    for (i in 0..69) {
        val y = (scatter(i, 1f) + clock * (0.9f + scatter(i, 3f) * 0.4f)) % 1f
        val start = Offset((scatter(i, 2f) * 1.1f - y * 0.06f) * size.width, y * size.height)
        drawLine(Color(0xFF5B9BD0).copy(alpha = 0.75f), start, start + Offset(-size.height * 0.006f, size.height * 0.045f), size.height * 0.006f, StrokeCap.Round)
    }
}

internal fun DrawScope.snowfall(clock: Float, amount: Float = 1f) {
    for (i in 0 until (70 * amount).toInt()) {
        val y = (scatter(i, 1f) + clock * (0.1f + scatter(i, 3f) * 0.08f)) % 1f
        drawCircle(Color.White, size.height * (0.006f + 0.006f * scatter(i, 5f)), Offset((scatter(i, 2f) + sin(clock + i) * 0.015f) * size.width, y * size.height))
    }
}

/** Leaves that fly across the street. */
internal fun DrawScope.gusts(clock: Float) {
    for (i in 0..13) {
        val x = (scatter(i, 1f) + clock * (0.22f + 0.16f * scatter(i, 4f))) % 1.1f
        val at = Offset(x * size.width, (0.12f + 0.66f * scatter(i, 2f) + sin(clock * 2.4f + i) * 0.04f) * size.height)
        rotate(clock * 200 + i * 50, at) {
            drawOval(listOf(Color(0xFFD9822B), Color(0xFFC75B2A), Color(0xFFE5B13A))[i % 3], at - Offset(size.height * 0.018f, size.height * 0.009f), Size(size.height * 0.036f, size.height * 0.018f))
        }
    }
    for (i in 0..3) {
        val x = ((i * 0.31f + clock * 0.35f) % 1.4f - 0.3f) * size.width
        drawLine(Color.White.copy(alpha = 0.6f), Offset(x, size.height * (0.2f + 0.13f * i)), Offset(x + size.width * 0.2f, size.height * (0.2f + 0.13f * i)), size.height * 0.007f, StrokeCap.Round)
    }
}
