package com.doradsoft.ulpan.perception

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.Body
import com.doradsoft.ulpan.Difficulty
import com.doradsoft.ulpan.HebrewDay
import com.doradsoft.ulpan.Ink
import com.doradsoft.ulpan.Occasion
import com.doradsoft.ulpan.Parasha
import com.doradsoft.ulpan.R
import com.doradsoft.ulpan.Teal
import com.doradsoft.ulpan.preferMatching
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import com.doradsoft.ulpan.speech.ReadAlongText
import com.doradsoft.ulpan.speech.readAlong
import kotlin.random.Random

internal enum class RoleGroup(val label: String, val accent: Color) {
    KOHEN("כהן", Teal),
    LEVI("לוי", Color(0xFF37558B)),
    YISRAEL("ישראל", Color(0xFF85421A)),
}

private const val aliyahSource = "גיטין ה׳, ח׳"
private const val templeSource = "דה״א כ״ג, ה׳"

// Each clue describes one person's task in its named setting. In particular, the father
// and the donkey owner owe the redemption, while the recipient is a different person.
internal enum class RoleClue(
    val group: RoleGroup,
    val picture: Int,
    val source: String,
    val spoken: Reading,
    val aliyah: Int? = null,
    val emphasis: String? = null,
    val dates: Set<Occasion> = emptySet(),
    val parashot: Set<Parasha> = emptySet(),
) {
    FIRST(RoleGroup.KOHEN, R.drawable.role_scroll, aliyahSource,
        Reading("ע|לי|יה רא|שו|נה ל|תו|רה", "ʔa|li|jˈa ʁi|ʃo|nˈa la|to|ʁˈa"), aliyah = 1),
    BLESSING(RoleGroup.KOHEN, R.drawable.role_blessing, "במדבר ו׳, כ״ג",
        Reading("מ|ב|רך ב|נ|שי|את כ|פי|ים", "me|va|ʁˈeχ bi|ne|si|ʔˈat ka|pˈa|jim"),
        dates = setOf(Occasion.PESACH, Occasion.SHAVUOT, Occasion.SUKKOT, Occasion.HIGH_HOLIDAYS),
        parashot = setOf(Parasha.NASO)),
    ALTAR(RoleGroup.KOHEN, R.drawable.role_altar, "ויקרא א׳, ח׳",
        Reading("עו|רך נ|ת|חים על ה|מז|בח", "ʔo|ʁˈeχ ne|ta|χˈim ʔal ha|miz|bˈeaχ"),
        parashot = setOf(Parasha.VAYIKRA, Parasha.TZAV, Parasha.SHEMINI)),
    INCENSE(RoleGroup.KOHEN, R.drawable.role_incense, "במדבר י״ז, ה׳",
        Reading("מק|טיר ק|טו|רת ב|הי|כל", "mak|tˈiʁ ke|tˈo|ʁet ba|hej|χˈal"),
        dates = setOf(Occasion.HIGH_HOLIDAYS),
        parashot = setOf(Parasha.TETZAVEH, Parasha.KI_TISA, Parasha.ACHAREI_MOT, Parasha.KORACH)),
    TRUMPETS(RoleGroup.KOHEN, R.drawable.role_trumpets, "במדבר י׳, ח׳–י׳",
        Reading("תו|ק|ע ב|ח|צו|צרות על ה|קור|בן", "to|kˈe|a ba|χa|tso|tsʁˈot ʔal ha|koʁ|bˈan"),
        parashot = setOf(Parasha.BEHAALOTCHA)),

    SECOND(RoleGroup.LEVI, R.drawable.role_scroll, aliyahSource,
        Reading("ע|לי|יה שני|יה ל|תו|רה", "ʔa|li|jˈa ʃni|jˈa la|to|ʁˈa"), aliyah = 2),
    SONG(RoleGroup.LEVI, R.drawable.role_song, templeSource,
        Reading("שר על ה|קור|בן ב|מק|דש", "ʃˈaʁ ʔal ha|koʁ|bˈan ba|mik|dˈaʃ"),
        dates = setOf(Occasion.SUKKOT, Occasion.PESACH, Occasion.SHAVUOT, Occasion.THREE_WEEKS)),
    CARRIER(RoleGroup.LEVI, R.drawable.role_ark, "במדבר ד׳, ט״ו",
        Reading("נו|שא את ה|א|רון ב|מד|בר", "no|sˈe ʔet ha|ʔa|ʁˈon ba|mid|bˈaʁ"),
        parashot = setOf(Parasha.BAMIDBAR, Parasha.NASO)),
    GATES(RoleGroup.LEVI, R.drawable.role_gates, templeSource,
        Reading("שו|ער ב|שע|רי ה|מק|דש", "ʃo|ʔˈeʁ be|ʃa|ʔaʁˈej ha|mik|dˈaʃ"),
        dates = setOf(Occasion.THREE_WEEKS, Occasion.TEVET, Occasion.JERUSALEM_DAY)),
    TITHE(RoleGroup.LEVI, R.drawable.role_tithe, "במדבר י״ח, כ״א",
        Reading("מ|ק|בל מ|ע|שר על ע|בו|דת או|הל מו|עד",
            "me|ka|bˈel ma|ʔa|sˈeʁ ʔal ʔa|vo|dˈat ʔˈo|hel mo|ʔˈed"),
        parashot = setOf(Parasha.KORACH, Parasha.REEH)),

    THIRD(RoleGroup.YISRAEL, R.drawable.role_scroll, aliyahSource,
        Reading("ע|לי|יה ש|לי|שית ל|תו|רה", "ʔa|li|jˈa ʃe|li|ʃˈit la|to|ʁˈa"), aliyah = 3),
    FIELD(RoleGroup.YISRAEL, R.drawable.role_field, "יהושע י״ד, ד׳",
        Reading("קי|בל ח|לק ב|נ|ח|לת שב|טו", "ki|bˈel χˈe|lek be|na|χa|lˈat ʃiv|tˈo"),
        parashot = setOf(Parasha.PINCHAS, Parasha.MASEI)),
    KING(RoleGroup.YISRAEL, R.drawable.role_king, "דה״א כ״ח, ד׳",
        Reading("ד|וד ה|מ|לך מ|ש|בט י|הו|דה", "da|vˈid ha|mˈe|leχ mi|ʃˈe|vet je|hu|dˈa"),
        dates = setOf(Occasion.SHAVUOT, Occasion.JERUSALEM_DAY),
        parashot = setOf(Parasha.VAYECHI)),
    FATHER(RoleGroup.YISRAEL, R.drawable.role_father, "רמב״ם, ביכורים י״א",
        Reading("ה|אב ש|ח|ייב לפ|דות את בנו ה|ב|כור",
            "ha|ʔˈav ʃe|χa|jˈav lif|dˈot ʔet bnˈo ha|be|χˈoʁ"), emphasis = "האב",
        parashot = setOf(Parasha.BO, Parasha.KORACH)),
    OWNER(RoleGroup.YISRAEL, R.drawable.animal_donkey, "בכורות א׳, א׳",
        Reading("ב|על ה|א|תון ש|ח|ייב לפ|דות פ|טר ח|מור",
            "bˈa|ʔal ha|ʔa|tˈon ʃe|χa|jˈav lif|dˈot pˈe|teʁ χa|mˈoʁ"), emphasis = "בעל האתון",
        parashot = setOf(Parasha.BO, Parasha.KI_TISA));

    fun matches(today: HebrewDay) = dates.any { today in it } || parashot.any { it in today.parashot }
}

internal fun rolesRounds(level: Difficulty, random: Random, today: HebrewDay? = null): List<RolesRound> {
    require(level != Difficulty.BABY)
    // A role has five clues and a board needs at most two. Cycling the shuffled
    // deck covers all five before any repeat, without overlaps on adjacent boards.
    val decks = RoleGroup.entries.associateWith { group ->
        val pool = RoleClue.entries.filter { it.group == group }
        val first = pool.preferMatching(today, random, RoleClue::matches)
        // Shuffle within second-pass pairs while keeping adjacent boards disjoint and all 5 boards distinct.
        val second = listOf(first[0]) + listOf(first[1], first[2]).shuffled(random) +
            listOf(first[3], first[4]).shuffled(random)
        (first + second).iterator()
    }
    val extraOrder = RoleGroup.entries.shuffled(random)
    return List(5) { index ->
        val pieces = decks.flatMap { (group, deck) ->
            val extra = level == Difficulty.TEEN ||
                (level == Difficulty.BIG && group == extraOrder[index % extraOrder.size])
            List(if (extra) 2 else 1) { deck.next() }
        }
        RolesRound(pieces, random)
    }
}

private val roleQuestion = Reading("ל|מי מת|אים כל כר|טיס, ל|כ|הן, ל|ל|וי או ל|יש|ר|אל?",
    "le|mˈi mat|ʔˈim kol kaʁ|tˈis, la|ko|hˈen, la|le|vˈi ʔˈo le|jis|ʁa|ʔˈel")
private val LocalRoleReader = staticCompositionLocalOf<BoardReader<Reading>> { error("Missing board reader") }

internal class RolesRound(clues: List<RoleClue>, random: Random) :
    DropRound<RoleClue, RoleGroup>(clues, random, { it.group }) {
    override val minimumHeight = if (total > 4) 640.dp else 520.dp
    override val readings = clues.map { it.spoken }
    override val question = roleQuestion
    override val instruction = "גררו כל כרטיס לקבוצה שלו"
    override val source = listOfNotNull(
        if (clues.any { it.aliyah != null }) "סדר העליות הרגיל כששלושתם בבית הכנסת" else null,
        if (RoleClue.FATHER in clues) "בפדיון הבן מדובר כאן בבכור לאם בת ישראל" else null,
    ).joinToString("\n").ifEmpty { "חפשו את המקור מתחת לכל כרטיס שמיינתם" }

    override fun pieceName(item: RoleClue) = item.spoken.text
    override fun targetName(target: RoleGroup) = target.label
    override fun reading(item: RoleClue) = item.spoken

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        CompositionLocalProvider(LocalRoleReader provides reader) {
            super.Play(solved, reader, answer)
        }
    }

    @Composable
    override fun Piece(item: RoleClue) = BoxWithConstraints(Modifier.fillMaxSize().padding(4.dp)) {
        if (maxWidth > maxHeight * 1.6f) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                RolePicture(item, Modifier.weight(.4f).fillMaxHeight())
                ClueLabel(item, Modifier.weight(.6f))
            }
        } else {
            val labelHeight = maxHeight * .55f
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                RolePicture(item, Modifier.weight(1f).fillMaxWidth())
                ClueLabel(item, Modifier.heightIn(max = labelHeight))
            }
        }
    }

    @Composable
    override fun Target(target: RoleGroup, contents: List<RoleClue>, newest: RoleClue?) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            BoardText(target.label, Modifier.height(32.dp).background(target.accent), Color.White)
            Column(Modifier.fillMaxSize().padding(3.dp), verticalArrangement = Arrangement.spacedBy(3.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                if (contents.isEmpty()) {
                    BoardText("+", Modifier.fillMaxHeight(), target.accent)
                }
                for (clue in contents) {
                    Column(Modifier.fillMaxWidth().weight(1f).testTag("role-placed-${clue.name}")
                        .background(if (newest == clue) Color(0xFFCCF1DD) else Color.White),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        RolePicture(clue, Modifier.fillMaxWidth().weight(1f))
                        BoardText(clue.source, Modifier.height(22.dp), target.accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun RolePicture(clue: RoleClue, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        if (clue == RoleClue.OWNER) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Bottom) {
                Image(painterResource(clue.picture), null, Modifier.weight(.58f).fillMaxHeight())
                Image(painterResource(R.drawable.animal_sheep), null, Modifier.weight(.42f).fillMaxHeight(.75f))
            }
        } else {
            Image(painterResource(clue.picture), null, Modifier.fillMaxSize())
            clue.aliyah?.let { number ->
                BoardText(number.toString(), Modifier.size(26.dp).background(Teal, CircleShape), Color.White)
            }
        }
    }
}

@Composable
private fun ClueLabel(clue: RoleClue, modifier: Modifier) {
    val highlight = LocalRoleReader.current.highlightFor(clue.spoken)
    val text = buildAnnotatedString {
        append(readAlong(clue.spoken.text, highlight))
        clue.emphasis?.let {
            addStyle(SpanStyle(color = Color(0xFF762F50), fontWeight = FontWeight.ExtraBold), 0, it.length)
        }
    }
    ReadAlongText(text, modifier.fillMaxWidth(), maxLines = 3, autoSize = TextAutoSize.StepBased(10.sp, 20.sp, .5.sp),
        style = TextStyle(fontFamily = Body, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
            color = Ink))
}
