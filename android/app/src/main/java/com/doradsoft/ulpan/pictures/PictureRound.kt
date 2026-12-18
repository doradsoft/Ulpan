package com.doradsoft.ulpan.pictures

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.pictures.Figure.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.math.hypot
import kotlin.random.Random

// Row-major cells in the transparent 4 × 4 illustration sheet.
internal enum class Figure(spelling: String, ipa: String) {
    DOVE("יו|נה", "jo|nˈa"),
    TURTLE("צב", "tsˈav"),
    BUTTERFLY("פר|פר", "paʁ|pˈaʁ"),
    OLIVE("ע|לה ז|ית", "ʔa|lˈe zˈa|jit"),
    FLASK("נאד מים", "nˈod mˈajim"),
    JUG("כד", "kˈad"),
    RUG("ש|טיח", "ʃa|tˈiaχ"),
    SHOFAR("שו|פר", "ʃo|fˈaʁ"),
    FRUIT("רי|מון", "ʁi|mˈon"),
    GRAPES("ע|נ|בים", "ʔa|na|vˈim"),
    WHEAT("א|לו|מה", "ʔa|lu|mˈa"),
    BASKET("סל", "sˈal"),
    BIRD("צי|פור", "tsi|pˈoʁ"),
    SNAIL("חי|ל|זון", "χi|la|zˈon"),
    FLOWER("כ|ל|נית", "ka|la|nˈit"),
    LAMP("נר שמן", "nˈeʁ ʃˈemen");

    val nameReading = Reading(spelling, ipa)
}

// Percentages from the physical left and top of the picture, independent of text direction.
internal data class Spot(val x: Int, val y: Int)

// The Bible On Site illustrations have a different aspect ratio from the storybook scenes.
// Anchor details in the terrain, leaving faces and the main action clear.
private val outdoors = listOf(DOVE, TURTLE, OLIVE, BUTTERFLY, BIRD, SNAIL, FLOWER, FRUIT)
private val journey = listOf(FLASK, SHOFAR, RUG, BASKET, LAMP, JUG, FRUIT, BIRD, BUTTERFLY)
private val field = listOf(WHEAT, GRAPES, BASKET, OLIVE, FRUIT, DOVE, BUTTERFLY, BIRD, JUG)
private val valley = listOf(Spot(10, 40), Spot(28, 55), Spot(48, 39), Spot(70, 48), Spot(89, 37),
    Spot(12, 79), Spot(36, 83), Spot(57, 72), Spot(84, 81))
private val foreground = listOf(Spot(10, 54), Spot(30, 50), Spot(52, 51), Spot(75, 49),
    Spot(11, 82), Spot(32, 82), Spot(52, 82), Spot(72, 82), Spot(91, 76))

internal enum class PictureScene(
    val background: Int,
    val story: String,
    val dates: Set<Occasion>,
    val readings: Set<Parasha>,
    val figures: List<Figure>,
    val spots: List<Spot>,
    val aspect: Float = 16f / 9f,
) {
    EDEN(R.drawable.bereshit_2, "ארבעת הנהרות · בראשית ב׳, י׳–י״ד",
        emptySet(), setOf(Parasha.BERESHIT), outdoors, valley),
    RAINBOW(R.drawable.bereshit_9, "הקשת בענן · בראשית ט׳, י״ג",
        emptySet(), setOf(Parasha.NOACH), outdoors, foreground),
    SHEPHERDS(R.drawable.bereshit_13, "רועי אברם ורועי לוט · בראשית י״ג, ז׳",
        emptySet(), setOf(Parasha.LECH_LECHA), journey,
        listOf(Spot(10, 62), Spot(29, 55), Spot(47, 51), Spot(66, 43), Spot(85, 55),
            Spot(16, 82), Spot(38, 82), Spot(61, 81), Spot(82, 84))),
    WELL(R.drawable.bereshit_21, "שבע הכבשות בבאר שבע · בראשית כ״א, כ״ח–ל׳",
        emptySet(), setOf(Parasha.VAYERA), journey, foreground),
    CAMELS(R.drawable.bereshit_24, "עשרת הגמלים של עבד אברהם · בראשית כ״ד, י׳",
        emptySet(), setOf(Parasha.CHAYEI_SARA), journey, foreground),
    STEW(R.drawable.bereshit_25, "לחם ונזיד עדשים · בראשית כ״ה, ל״ד",
        emptySet(), setOf(Parasha.TOLDOT), listOf(FRUIT, OLIVE, GRAPES, LAMP, BASKET, FLASK, WHEAT, RUG), valley),
    FLOCKS(R.drawable.bereshit_29, "שלושה עדרי צאן על הבאר · בראשית כ״ט, ב׳",
        emptySet(), setOf(Parasha.VAYETZEI), journey,
        listOf(Spot(10, 33), Spot(26, 55), Spot(55, 56), Spot(86, 43),
            Spot(10, 81), Spot(34, 83), Spot(58, 79), Spot(82, 83))),
    SHELTERS(R.drawable.bereshit_33, "יעקב בונה סוכות למקנה · בראשית ל״ג, י״ז",
        emptySet(), setOf(Parasha.VAYISHLACH), field, foreground),
    SHEAVES(R.drawable.bereshit_37, "חלום האלומות של יוסף · בראשית ל״ז, ז׳",
        emptySet(), setOf(Parasha.VAYESHEV), outdoors, foreground),
    COWS(R.drawable.bereshit_41, "חלום פרעה על היאור · בראשית מ״א, ב׳–ד׳",
        emptySet(), setOf(Parasha.MIKETZ), outdoors, valley),
    GIFTS(R.drawable.bereshit_45, "יוסף שולח לאביו מטוב מצרים · בראשית מ״ה, כ״ג",
        emptySet(), setOf(Parasha.VAYIGASH), field, foreground),
    DOE(R.drawable.bereshit_49, "נפתלי אילה שלוחה · בראשית מ״ט, כ״א",
        emptySet(), setOf(Parasha.VAYECHI), outdoors,
        listOf(Spot(10, 42), Spot(27, 53), Spot(52, 57), Spot(78, 46),
            Spot(12, 80), Spot(33, 82), Spot(56, 84), Spot(74, 77), Spot(91, 69))),
    ARK(R.drawable.scene_ark, "תיבת נח אחרי המבול · בראשית ח׳, י״א–י״ט",
        emptySet(), setOf(Parasha.NOACH),
        listOf(DOVE, OLIVE, BUTTERFLY, SNAIL, GRAPES, WHEAT, FRUIT),
        listOf(Spot(13, 27), Spot(33, 20), Spot(56, 33), Spot(81, 23),
            Spot(24, 62), Spot(48, 60), Spot(76, 58), Spot(91, 75),
            Spot(10, 83), Spot(33, 85), Spot(59, 84)), 1.5f),
    CAMP(R.drawable.scene_camp, "מחנה ישראל מול הר סיני · שמות י״ט, ב׳",
        setOf(Occasion.PESACH, Occasion.SHAVUOT), setOf(Parasha.YITRO, Parasha.BAMIDBAR, Parasha.VAETCHANAN),
        listOf(FLASK, SHOFAR, FRUIT, GRAPES, LAMP, BIRD, BUTTERFLY),
        listOf(Spot(10, 60), Spot(26, 71), Spot(46, 56), Spot(60, 43),
            Spot(77, 55), Spot(90, 39), Spot(12, 85), Spot(43, 83),
            Spot(65, 71), Spot(84, 85)), 1.5f),
    HARVEST(R.drawable.scene_harvest, "סל הביכורים · דברים כ״ו, ב׳",
        setOf(Occasion.SHAVUOT, Occasion.SUKKOT), setOf(Parasha.KI_TAVO, Parasha.EIKEV),
        listOf(WHEAT, FRUIT, BASKET, JUG, DOVE, SNAIL, BUTTERFLY, BIRD),
        listOf(Spot(14, 47), Spot(33, 55), Spot(54, 43), Spot(73, 39),
            Spot(88, 56), Spot(14, 78), Spot(37, 83), Spot(56, 69),
            Spot(72, 85), Spot(91, 83)), 1.5f);

    fun matches(today: HebrewDay) = dates.any { today in it } || readings.any { it in today.parashot }
}

private val compare = Reading("מצ|או את ה|הב|ד|לים", "mits|ʔˈu ʔˈet ha|hev|de|lˈim")
private val seek = Reading("מצ|או את ה|ח|פ|צים", "mits|ʔˈu ʔˈet ha|χa|fa|tsˈim")

internal data class Detail(val figure: Figure, val spot: Spot, val side: Int?, val replacement: Figure? = null) {
    fun onSide(panel: Int) = if (side == null || panel == side) figure else replacement
}

internal class PictureRound(
    val scene: PictureScene, val comparing: Boolean, val size: Float,
    val targets: List<Detail>, val decoration: List<Detail>,
) : Challenge {
    override val question = if (comparing) compare else seek
    override val boardWidth = if (comparing) 1400.dp else 1040.dp
    override val source = scene.story
    override val readings = if (comparing) emptyList() else targets.map { it.figure.nameReading }

    fun distance(spot: Spot, x: Float, y: Float) = hypot(spot.x / 100f - x, (spot.y / 100f - y) / scene.aspect)

    // The missing location counts too. A hit is resolved just once, even with generous touch radii.
    fun hit(x: Float, y: Float, touchRadius: Float): Int? {
        val closest = targets.indices.minBy { distance(targets[it].spot, x, y) }
        val radius = maxOf(size * .57f, touchRadius.coerceAtMost(.095f))
        return closest.takeIf { distance(targets[it].spot, x, y) <= radius }
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        PictureBoard(this, solved, reader, answer)
    }
}

internal fun pictureRounds(game: Game, level: Difficulty, random: Random, today: HebrewDay): List<PictureRound> {
    val comparing = game == Game.DIFFERENCE
    val size = when (level) {
        Difficulty.BABY -> .157f
        Difficulty.LITTLE -> .131f
        Difficulty.BIG -> .104f
        Difficulty.TEEN -> .080f
    }
    val count = 2 + level.ordinal
    val scenes = PictureScene.entries.shuffled(random).sortedByDescending { it.matches(today) }
    return scenes.take(3).map { scene ->
        val figures = scene.figures.shuffled(random)
        val spots = scene.spots.shuffled(random)
        // Vary which picture contains each difference. Extra details appear on both sides.
        val side = random.nextInt(2)
        val swaps = if (comparing) (level.ordinal - 1).coerceAtLeast(0) else 0
        val swapped = (0 until count).shuffled(random).take(swaps)
        val targets = List(count) { i ->
            val replacement = if (i in swapped) figures[count + swapped.indexOf(i)] else null
            Detail(figures[i], spots[i], if (comparing) (side + i) % 2 else null, replacement)
        }
        val decoration = figures.drop(count + swaps).take(minOf(2, level.ordinal)).mapIndexed { i, figure ->
            Detail(figure, spots[i + count], null)
        }
        PictureRound(scene, comparing, size * 1.5f / scene.aspect, targets, decoration)
    }
}
