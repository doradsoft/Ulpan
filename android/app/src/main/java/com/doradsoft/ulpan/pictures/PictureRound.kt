package com.doradsoft.ulpan.pictures

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

// Each coordinate is measured from the physical top left, independent of layout direction.
internal enum class PictureScene(
    val background: Int,
    val story: String,
    val dates: Set<Occasion>,
    val readings: Set<Parasha>,
    val details: List<Detail>,
    val width: Int = 800,
    val height: Int = 450,
) {
    EDEN(R.drawable.bereshit_2, "ארבעת הנהרות · בראשית ב׳, י׳–י״ד",
        emptySet(), setOf(Parasha.BERESHIT), chapter2),
    RAINBOW(R.drawable.bereshit_9, "הקשת בענן · בראשית ט׳, י״ג",
        emptySet(), setOf(Parasha.NOACH), chapter9),
    SHEPHERDS(R.drawable.bereshit_13, "רועי אברם ורועי לוט · בראשית י״ג, ז׳",
        emptySet(), setOf(Parasha.LECH_LECHA), chapter13),
    WELL(R.drawable.bereshit_21, "שבע הכבשות בבאר שבע · בראשית כ״א, כ״ח–ל׳",
        emptySet(), setOf(Parasha.VAYERA), chapter21),
    CAMELS(R.drawable.bereshit_24, "עשרת הגמלים של עבד אברהם · בראשית כ״ד, י׳",
        emptySet(), setOf(Parasha.CHAYEI_SARA), chapter24),
    STEW(R.drawable.bereshit_25, "לחם ונזיד עדשים · בראשית כ״ה, ל״ד",
        emptySet(), setOf(Parasha.TOLDOT), chapter25),
    FLOCKS(R.drawable.bereshit_29, "שלושה עדרי צאן על הבאר · בראשית כ״ט, ב׳",
        emptySet(), setOf(Parasha.VAYETZEI), chapter29),
    SHELTERS(R.drawable.bereshit_33, "יעקב בונה סוכות למקנה · בראשית ל״ג, י״ז",
        emptySet(), setOf(Parasha.VAYISHLACH), chapter33),
    SHEAVES(R.drawable.bereshit_37, "חלום האלומות של יוסף · בראשית ל״ז, ז׳",
        emptySet(), setOf(Parasha.VAYESHEV), chapter37),
    COWS(R.drawable.bereshit_41, "חלום פרעה על היאור · בראשית מ״א, ב׳–ד׳",
        emptySet(), setOf(Parasha.MIKETZ), chapter41),
    GIFTS(R.drawable.bereshit_45, "יוסף שולח לאביו מטוב מצרים · בראשית מ״ה, כ״ג",
        emptySet(), setOf(Parasha.VAYIGASH), chapter45),
    DOE(R.drawable.bereshit_49, "נפתלי אילה שלוחה · בראשית מ״ט, כ״א",
        emptySet(), setOf(Parasha.VAYECHI), chapter49),
    ARK(R.drawable.scene_ark, "תיבת נח אחרי המבול · בראשית ח׳, י״א–י״ט",
        emptySet(), setOf(Parasha.NOACH), arkDetails, 750, 500),
    CAMP(R.drawable.scene_camp, "מחנה ישראל מול הר סיני · שמות י״ט, ב׳",
        setOf(Occasion.PESACH, Occasion.SHAVUOT), setOf(Parasha.YITRO, Parasha.BAMIDBAR, Parasha.VAETCHANAN),
        campDetails, 750, 500),
    HARVEST(R.drawable.scene_harvest, "סל הביכורים · דברים כ״ו, ב׳",
        setOf(Occasion.SHAVUOT, Occasion.SUKKOT), setOf(Parasha.KI_TAVO, Parasha.EIKEV),
        harvestDetails, 750, 500);

    val aspect = width.toFloat() / height
    fun matches(today: HebrewDay) = dates.any { today in it } || readings.any { it in today.parashot }
}

internal fun dealScenes(random: Random, today: HebrewDay) =
    PictureScene.entries.shuffled(random).sortedByDescending { it.matches(today) }.take(3)

internal class Detail(
    val x: Int, val y: Int, val rx: Int, val ry: Int,
    val name: Reading, val change: Change?,
)

internal fun detail(x: Int, y: Int, rx: Int, ry: Int, spelling: String, ipa: String, change: Change? = null) =
    Detail(x, y, rx, ry, Reading(spelling, ipa), change)

private val compare = Reading("מצ|או את ה|הב|ד|לים", "mits|ʔˈu ʔˈet ha|hev|de|lˈim")
private val seek = Reading("מצ|או את ה|פר|טים", "mits|ʔˈu ʔˈet ha|pʁa|tˈim")

internal class PictureRound(
    val scene: PictureScene, val comparing: Boolean, level: Difficulty, random: Random,
) : Challenge {
    // One panel always shows the untouched original. Either panel accepts every correct tap.
    val alteredSide = if (comparing) random.nextInt(2) else null
    private val candidates = scene.details.filter { !comparing || it.change != null }
    // Easier levels use the first, most recognisable details. All levels vary on replay.
    private val pool = if (level == Difficulty.TEEN) candidates else candidates.take(4 + 2 * level.ordinal)
    val targets = pool.shuffled(random).take(2 + level.ordinal)
    override val question = if (comparing) compare else seek
    override val boardWidth = if (comparing) 1400.dp else 1040.dp
    override val source = scene.story
    override val readings = if (comparing) emptyList() else targets.map { it.name }

    fun hit(x: Float, y: Float, touchRadius: Float): Int? {
        val slop = (touchRadius * scene.width).coerceIn(10f, 45f)
        // Measure in painting space. A tiny detail still has a generous touch target,
        // and tapping a larger one anywhere within its outline takes priority.
        return targets.indices.mapNotNull { i ->
            val d = targets[i]
            val dx = abs(x * scene.width - d.x)
            val dy = abs(y * scene.height - d.y)
            val edge = hypot((dx - d.rx).coerceAtLeast(0f), (dy - d.ry).coerceAtLeast(0f))
            if (edge <= slop) i to (edge + .01f * hypot(dx, dy)) else null
        }.minByOrNull { it.second }?.first
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        PictureBoard(this, solved, reader, answer)
    }
}

internal fun pictureRounds(game: Game, level: Difficulty, random: Random, today: HebrewDay) =
    dealScenes(random, today).map { PictureRound(it, game == Game.DIFFERENCE, level, random) }
