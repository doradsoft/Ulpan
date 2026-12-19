package com.doradsoft.ulpan.jigsaw

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.Teal
import com.doradsoft.ulpan.perception.Animal
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

internal data class Cutout(val image: Int, val name: Reading)

private val pictures by lazy {
    Animal.entries.map { Cutout(it.image, it.nameReading) } + listOf(
        Cutout(R.drawable.shadow_butterfly, Reading("פר|פר", "paʁ|pˈaʁ")),
        Cutout(R.drawable.fruit_banana, Reading("ב|נ|נה", "ba|na|nˈa")),
        Cutout(R.drawable.fruit_strawberry, Reading("תות", "tˈut")),
        Cutout(R.drawable.fruit_pear, Reading("א|גס", "ʔa|ɡˈas")),
        Cutout(R.drawable.food_pepper, Reading("פל|פל", "pil|pˈel")),
        Cutout(R.drawable.food_cucumber, Reading("מ|ל|פ|פון", "me|la|fe|fˈon")),
        Cutout(R.drawable.role_king, Reading("כ|תר", "kˈe|teʁ")),
        Cutout(R.drawable.role_song, Reading("ת|וים", "ta|vˈim")),
        Cutout(R.drawable.role_scroll, Reading("ס|פר תו|רה", "sˈe|feʁ to|ʁˈa")),
        Cutout(R.drawable.role_tithe, Reading("שי|בו|לים", "ʃi|bo|lˈim")),
    )
}

internal fun silhouetteRounds(level: Difficulty, random: Random): List<SilhouetteRound> {
    val count = when (level) {
        Difficulty.BABY -> 2
        Difficulty.LITTLE -> 4
        Difficulty.BIG -> 6
        Difficulty.TEEN -> error("Unsupported level")
    }
    val deck = pictures.shuffled(random)
    return List(5) { board ->
        val set = List(count) { i -> deck[(board * count + i) % deck.size] }
        SilhouetteRound(set.shuffled(random), level, random)
    }
}

internal class SilhouetteRound(
    val items: List<Cutout>, level: Difficulty, random: Random,
) : ShadowRound(items.size, random, "shadow") {
    override val question = Reading("ל|מי ש|ייך ה|צל?", "le|mˈi ʃa|jˈaχ ha|tsˈel?")
    override val instruction = "גררו כל איור אל הצללית שלו"
    override val selectedInstruction = "לחצו על הצללית המתאימה"
    override val source = "אפשר גם ללחוץ על איור ואז על הצללית שלו"
    override val boardWidth = 1120.dp
    override val minimumHeight = 460.dp
    override fun pieceReading(id: Int) = items[id].name
    override fun placeName(id: Int) = "צללית ${id + 1}"
    val turns = List(count) {
        if (level == Difficulty.BIG) listOf(-40f, -25f, 25f, 40f).random(random) else 0f
    }

    override fun layout(width: Float, height: Float, dp: Float): PuzzleLayout {
        val beside = width > height
        val gap = minOf(12 * dp, minOf(width, height) * .03f)
        val w = if (beside) (width - gap) / 2 else width
        val h = if (beside) height else (height - gap) / 2
        val board = Rect(Offset(if (beside) w + gap else 0f, 0f), Size(w, h))
        val tray = if (beside) Offset.Zero else Offset(0f, h + gap)
        val columns = (1..count).filter { count % it == 0 }.maxBy { minOf(w / it, h / (count / it)) }
        val cell = Size(w / columns, h / (count / columns))
        fun slots(origin: Offset) = List(count) { i ->
            val at = Offset((columns - 1 - i % columns) * cell.width, i / columns * cell.height)
            Rect(origin + at, cell).deflate(gap * .36f)
        }
        return PuzzleLayout(board, slots(tray), slots(board.topLeft))
    }

    @Composable
    override fun Background(modifier: Modifier) {
        Box(modifier.background(Color(0xFFD9EEE9), RoundedCornerShape(22.dp)))
    }

    @Composable
    override fun Piece(id: Int, selected: Boolean, modifier: Modifier) {
        val shape = RoundedCornerShape(18.dp)
        Box(modifier.background(if (selected) Color(0xFFFFE4A1) else Color.White, shape)
            .border(if (selected) 3.dp else 1.dp, if (selected) Teal else Color(0xFFDDCBAA), shape)) {
            Image(painterResource(items[id].image), null, Modifier.fillMaxSize().padding(9.dp))
        }
    }

    @Composable
    override fun Shadow(id: Int, filled: Boolean, wrong: Boolean, hint: Boolean, modifier: Modifier) {
        val shape = RoundedCornerShape(18.dp)
        val rim = when {
            filled -> Teal
            wrong -> Color(0xFFC43726)
            else -> Color.Transparent
        }
        Box(modifier.background(if (filled) Color(0xFFD3F7C9) else Color(0xFFEFF9F6), shape)
            .border(3.dp, rim, shape)) {
            Image(painterResource(items[id].image), if (filled) pieceReading(id).text else null,
                Modifier.fillMaxSize().padding(9.dp).graphicsLayer {
                    rotationZ = turns[id]
                    scaleX = if (turns[id] == 0f) 1f else .73f
                    scaleY = scaleX
                    alpha = if (hint && !filled) .74f else 1f
                }, colorFilter = if (filled || hint) null else ColorFilter.tint(Color(0xFF214C53)))
        }
    }
}
