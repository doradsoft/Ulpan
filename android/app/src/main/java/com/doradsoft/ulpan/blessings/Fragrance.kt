package com.doradsoft.ulpan.blessings

import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.matching.MatchingPrompts
import com.doradsoft.ulpan.speech.Reading
import kotlin.random.Random

// The specific weekday blessing when taking a fragrant item for its scent.
// See Orach Chaim 216 and the distinctions and sources in guides/games.md.
internal enum class ScentBlessing(val words: Reading, val clue: String? = null) {
    TREE(Reading("בו|רא ע|צי ב|ש|מים", "bo|ʁˈe ʔa|tsˈej ve|sa|mˈim"), "עץ"),
    HERB(Reading("בו|רא עש|בי ב|ש|מים", "bo|ʁˈe ʔis|vˈej ve|sa|mˈim"), "עשב"),
    FRUIT(Reading("ה|נו|תן רי|ח טוב ב|פי|רות", "ha|no|tˈen ʁˈe|aχ tˈov ba|pe|ʁˈot")),
    MIXED(Reading("בו|רא מי|ני ב|ש|מים", "bo|ʁˈe mi|nˈej ve|sa|mˈim")),
}

internal enum class Fragrance(val image: Int, val label: Reading, val blessing: ScentBlessing) {
    MYRTLE(R.drawable.scent_myrtle, Reading("ה|דס", "ha|dˈas"), ScentBlessing.TREE),
    ROSE(R.drawable.scent_rose, Reading("ו|רד", "vˈe|ʁed"), ScentBlessing.TREE),
    JASMINE(R.drawable.scent_jasmine, Reading("יס|מין", "jas|mˈin"), ScentBlessing.TREE),
    ROSEMARY(R.drawable.scent_rosemary, Reading("רוז|מ|רין", "ʁoz|ma|ʁˈin"), ScentBlessing.TREE),
    HONEYSUCKLE(R.drawable.scent_honeysuckle, Reading("י|ע|רה", "ja|ʔa|ʁˈa"), ScentBlessing.TREE),

    VIOLET(R.drawable.scent_violet, Reading("סי|גל רי|ח|ני", "si|ɡˈal ʁej|χa|nˈi"), ScentBlessing.HERB),
    HYACINTH(R.drawable.scent_hyacinth, Reading("י|קינ|תון", "ja|kin|tˈon"), ScentBlessing.HERB),
    NARCISSUS(R.drawable.scent_narcissus, Reading("נר|קיס בר ב|על גב|עול רך", "naʁ|kˈis bˈaʁ bˈa|ʔal ɡiv|ʔˈol ʁˈaχ"), ScentBlessing.HERB),
    BASIL(R.drawable.scent_basil, Reading("רי|חן רך ו|חד־|ש|נ|תי", "ʁej|χˈan ʁˈaχ ve|χad|ʃe|na|tˈi"), ScentBlessing.HERB),

    APPLE(R.drawable.color_green, Reading("ת|פו|ח", "ta|pˈu|aχ"), ScentBlessing.FRUIT),
    ORANGE(R.drawable.color_orange, Reading("ת|פוז", "ta|pˈuz"), ScentBlessing.FRUIT),
    CITRON(R.drawable.scent_etrog, Reading("את|רוג", "ʔet|ʁˈoɡ"), ScentBlessing.FRUIT),
    PINEAPPLE(R.drawable.scent_pineapple, Reading("א|נ|נס", "ʔa|na|nˈas"), ScentBlessing.FRUIT),

    ROSE_VIOLET(R.drawable.scent_rose_violet,
        Reading("ו|רד ו|סי|גל טחו|נים י|חד", "vˈe|ʁed ve|si|ɡˈal tχu|nˈim jˈa|χad"), ScentBlessing.MIXED),
    MYRTLE_HYACINTH(R.drawable.scent_myrtle_hyacinth,
        Reading("ה|דס ו|י|קינ|תון טחו|נים י|חד", "ha|dˈas ve|ja|kin|tˈon tχu|nˈim jˈa|χad"), ScentBlessing.MIXED),
    ROSEMARY_VIOLET(R.drawable.scent_rosemary_violet,
        Reading("רוז|מ|רין ו|סי|גל טחו|נים י|חד", "ʁoz|ma|ʁˈin ve|si|ɡˈal tχu|nˈim jˈa|χad"), ScentBlessing.MIXED),
    JASMINE_HYACINTH(R.drawable.scent_jasmine_hyacinth,
        Reading("יס|מין ו|י|קינ|תון טחו|נים י|חד", "jas|mˈin ve|ja|kin|tˈon tχu|nˈim jˈa|χad"), ScentBlessing.MIXED),
}

internal val fragrancePrompts = MatchingPrompts(
    instruction = Reading("ח|ב|רו כל רי|ח ל|ב|ר|כה ש|לו", "χa|be|ʁˈu kol ʁˈe|aχ la|be|ʁa|χˈa ʃe|lˈo"),
    chooseSecond = Reading("מה מ|בר|כים?", "mˈa me|vaʁ|χˈim"),
    chooseFirst = Reading("ב|ח|רו מה ל|ה|רי|ח", "ba|χa|ʁˈu mˈa le|ha|ʁˈi|aχ"),
    solved = "יפה מאוד! מצאתם את הברכות המתאימות",
    complete = "יישר כוח! סיימתם את כל לוחות הריח",
    next = "ללוח הבא",
    sources = listOf("ביום חול, מריחים כל פריט בנפרד כדי ליהנות מריחו"),
)

internal fun fragranceBoards(level: Difficulty, random: Random): List<List<Fragrance>> {
    val groups = when (level) {
        Difficulty.BABY, Difficulty.LITTLE -> listOf(ScentBlessing.TREE, ScentBlessing.HERB)
        Difficulty.BIG -> listOf(ScentBlessing.TREE, ScentBlessing.HERB, ScentBlessing.FRUIT)
        Difficulty.TEEN -> ScentBlessing.entries
    }
    // One answer per group makes the lines unambiguous. Each pool covers four boards.
    val decks = groups.map { group -> Fragrance.entries.filter { it.blessing == group }.shuffled(random) }
    return List(4) { page -> decks.map { it[page] } }
}
