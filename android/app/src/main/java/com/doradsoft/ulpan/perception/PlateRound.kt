package com.doradsoft.ulpan.perception

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.HebrewDay
import com.doradsoft.ulpan.Occasion
import com.doradsoft.ulpan.Parasha
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.preferMatching
import com.doradsoft.ulpan.speech.Reading
import kotlin.math.roundToInt
import kotlin.random.Random

internal enum class TableSetting(
    spelling: String,
    sounds: String,
    vesselName: String,
    vesselSounds: String,
    val image: Int? = null,
    val dates: Set<Occasion> = emptySet(),
    val parashot: Set<Parasha> = emptySet(),
) {
    BREAD("ל|חם", "lˈe|χem", "צ|ל|חת", "tsa|lˈa|χat",
        parashot = setOf(Parasha.VAYERA, Parasha.BESHALACH)),
    APPLE("ת|פו|ח", "ta|pˈu|aχ", "סל", "sˈal", R.drawable.color_green,
        dates = setOf(Occasion.HIGH_HOLIDAYS)),
    ORANGE("ת|פוז", "ta|pˈuz", "ק|ע|רה", "ke|ʔa|ʁˈa", R.drawable.color_orange),
    CAKE("עו|גה", "ʔu|ɡˈa", "תב|נית", "tav|nˈit",
        parashot = setOf(Parasha.VAYERA)),
    COOKIE("עו|גי|יה", "ʔu|ɡi|jˈa", "קופ|סת פח", "kuf|sˈat pˈaχ"),
    CHOCOLATE("טב|לת שו|קו|לד", "tav|lˈat ʃo|ko|lˈad", "קופ|סה", "kuf|sˈa"),
    EGG("בי|צה", "bej|tsˈa", "ג|בי|ע", "ɡa|vˈi|a", R.drawable.shelf_egg,
        dates = setOf(Occasion.PESACH, Occasion.THREE_WEEKS));

    val food = Reading(spelling, sounds)
    val vessel = vesselName.replace("|", "")
    val question = Reading("הת|אי|מו כל $spelling ל|$vesselName ל|פי ה|גו|דל",
        "hat|ʔˈi|mu kol $sounds la|$vesselSounds le|fˈi ha|ɡˈo|del")
    fun matches(today: HebrewDay) = dates.any { today in it } || parashot.any { it in today.parashot }
}

internal fun plateRounds(level: Difficulty, random: Random, today: HebrewDay? = null): List<PlateRound> {
    // Keep the connection to Vayera, but vary the other foods and prioritize seasonal matches first.
    val extras = (TableSetting.entries - TableSetting.BREAD)
        .preferMatching(today, random, TableSetting::matches).take(4)
    val settings = (extras + TableSetting.BREAD).preferMatching(today, random, TableSetting::matches)
    val (count, smallest) = when (level) {
        Difficulty.BABY -> 2 to 43..52
        Difficulty.LITTLE -> 3 to 44..52
        Difficulty.BIG -> 4 to 43..49
        Difficulty.TEEN -> 4 to 56..62
    }
    return settings.zip(smallest.shuffled(random)) { setting, start ->
        val sizes = List(count) { i -> start + (i * (100f - start) / (count - 1)).roundToInt() }
        PlateRound(setting, sizes, random)
    }
}

internal class PlateRound(val setting: TableSetting, private val sizes: List<Int>, random: Random) :
    DropRound<Int, Int>(sizes, random, { it }) {
    override val labelled = false
    override val minimumHeight = 440.dp
    override val question = setting.question
    override val readings = listOf(setting.food)
    override fun reading(item: Int) = setting.food
    override val source = if (setting == TableSetting.BREAD) "וְאֶקְחָה פַת לֶחֶם\nבראשית י״ח, ה׳"
        else "השוו את גודל המאכל למקום הפנוי בתוך הכלי"
    override val instruction = "גררו מאכל ושחררו מעל הכלי"
    override fun pieceName(item: Int) = "${setting.food.text} בגודל ${sizes.indexOf(item) + 1} מתוך ${sizes.size}"
    override fun targetName(target: Int) = "${setting.vessel} בגודל ${sizes.indexOf(target) + 1} מתוך ${sizes.size}"

    @Composable
    override fun Piece(item: Int) = SettingImage(item, vessel = false, food = true)

    @Composable
    override fun Target(target: Int, contents: List<Int>, newest: Int?) =
        SettingImage(target, vessel = true, food = contents.isNotEmpty())

    // Both shelves use equal slots. Keep the food and the inside of its vessel at the same scale.
    @Composable
    private fun SettingImage(percent: Int, vessel: Boolean, food: Boolean) {
        val image = setting.image?.let { ImageBitmap.imageResource(it) }
        Canvas(Modifier.fillMaxSize()) {
            val unit = size.minDimension * percent / 10_000f
            withTransform({
                translate(center.x, center.y)
                scale(unit, unit, Offset.Zero)
            }) {
                if (vessel) drawVessel(setting)
                if (food) drawFood(setting, image)
                if (vessel && setting == TableSetting.EGG) drawEggCup()
            }
        }
    }
}
