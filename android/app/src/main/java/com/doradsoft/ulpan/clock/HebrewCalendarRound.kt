package com.doradsoft.ulpan.clock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doradsoft.ulpan.*
import com.doradsoft.ulpan.speech.BoardReader
import com.doradsoft.ulpan.speech.Reading
import kotlinx.coroutines.delay
import kotlin.random.Random

/** Exact offline Hebrew + Gregorian calendar math matching Parasha.kt molad/dechiyot rules (#55). */
internal data class HebrewMonthPage(
    val year: Int,
    val yearLabel: String,
    val monthSlot: Int, // 0=Tishri .. 5=Adar I, 6=Adar/Adar II .. 12=Elul
    val name: String,
    val daysCount: Int,
    val firstWeekday: Int, // 0=Sunday .. 6=Shabbat
    val startEpochDay: Long, // Hebrew molad-epoch day of 1st of month
    val roshChodeshTwoDays: Boolean, // true when preceding month had 30 days (so this month follows a 2-day RC)
) {
    fun weekdayOf(day: Int): Int = (firstWeekday + day - 1) % 7
    fun gregorianOf(day: Int): Triple<Int, Int, Int> = hebrewEpochToGregorian(startEpochDay + day - 1)
    fun badge(day: Int, leap: Boolean): String? = when {
        monthSlot == 0 && day in 1..2 -> "ר״ה"
        monthSlot == 0 && day == 10 -> "כיפור"
        monthSlot == 0 && day == 15 -> "סוכות"
        monthSlot == 0 && day == 22 -> "ש״ת"
        monthSlot == 2 && day == 25 -> "חנוכה"
        monthSlot == 4 && day == 15 -> "ט״ו בשבט"
        monthSlot == 6 && day == 14 -> "פורים"
        monthSlot == 7 && day == 15 -> "פסח"
        monthSlot == 8 && day == 18 -> "ל״ג בעומר"
        monthSlot == 8 && day == 28 -> "ירושלים"
        monthSlot == 9 && day == 6 -> "שבועות"
        day == 1 -> "ר״ח"
        day == 30 -> "ר״ח"
        else -> null
    }
}

internal data class CalendarTarget(val monthIndex: Int, val day: Int)

internal data class CalendarTask(
    val year: Int,
    val pages: List<HebrewMonthPage>,
    val startPage: Int,
    val canFlip: Boolean,
    val showGregorian: Boolean,
    val prompt: String,
    val hintText: String,
    val targets: Set<CalendarTarget>, // All targets must be selected to solve (1 for single date, 4-5 for weekday column)
)

internal val hebrewDayLetters = arrayOf(
    "", "א׳", "ב׳", "ג׳", "ד׳", "ה׳", "ו׳", "ז׳", "ח׳", "ט׳", "י׳",
    "י״א", "י״ב", "י״ג", "י״ד", "ט״ו", "ט״ז", "י״ז", "י״ח", "י״ט", "כ׳",
    "כ״א", "כ״ב", "כ״ג", "כ״ד", "כ״ה", "כ״ו", "כ״ז", "כ״ח", "כ״ט", "ל׳",
)

private val weekdayShort = arrayOf("א׳", "ב׳", "ג׳", "ד׳", "ה׳", "ו׳", "ש׳")
private val weekdayFull = arrayOf("יום ראשון", "יום שני", "יום שלישי", "יום רביעי", "יום חמישי", "יום שישי", "יום שבת")
private val gregMonthNames = arrayOf(
    "", "ינואר", "פברואר", "מרץ", "אפריל", "מאי", "יוני",
    "יולי", "אוגוסט", "ספטמבר", "אוקטובר", "נובמבר", "דצמבר",
)

private fun isHebrewLeap(year: Long): Boolean = (7 * year + 1) % 19 < 7

private fun roshHashanahEpoch(year: Long): Long {
    val months = (235 * year - 234) / 19
    val hour = 1080L
    val molad = 5 * hour + 204 + months * ((29 * 24 + 12) * hour + 793)
    var day = 1 + molad / (24 * hour)
    val time = molad % (24 * hour)
    val wd = (day % 7).toInt() // 0=Sun, 1=Mon, 2=Tue, 3=Wed, 4=Thu, 5=Fri, 6=Sat
    if (time >= 18 * hour ||
        (wd == 2 && !isHebrewLeap(year) && time >= 9 * hour + 204) ||
        (wd == 1 && isHebrewLeap(year - 1) && time >= 15 * hour + 589)
    ) {
        day++
    }
    return when ((day % 7).toInt()) {
        0, 3, 5 -> day + 1
        else -> day
    }
}

/**
 * Convert Hebrew molad-epoch day (where 1 Tishri 5786 = 2025-09-23 = JDN 2460942)
 * to Gregorian (year, month 1..12, day 1..31) via standard Fliegel-Van Flandern JDN algorithm.
 */
internal fun hebrewEpochToGregorian(epochDay: Long): Triple<Int, Int, Int> {
    val jdn = epochDay + 347997L
    val l0 = jdn + 68569L
    val n = (4L * l0) / 146097L
    val l1 = l0 - (146097L * n + 3L) / 4L
    val i = (4000L * (l1 + 1L)) / 1461001L
    val l2 = l1 - (1461L * i) / 4L + 31L
    val j = (80L * l2) / 2447L
    val day = (l2 - (2447L * j) / 80L).toInt()
    val l3 = j / 11L
    val month = (j + 2L - 12L * l3).toInt()
    val year = (100L * (n - 49L) + i + l3).toInt()
    return Triple(year, month, day)
}

internal fun hebrewYearPages(year: Int): List<HebrewMonthPage> {
    val start = roshHashanahEpoch(year.toLong())
    val next = roshHashanahEpoch(year + 1L)
    val length = (next - start).toInt()
    val leap = length > 355
    val yearLabel = when (year) {
        5786 -> "תשפ״ו"
        5787 -> "תשפ״ז"
        5788 -> "תשפ״ח"
        else -> year.toString()
    }
    val lengths = intArrayOf(
        30, if (length % 10 == 5) 30 else 29, if (length % 10 == 3) 29 else 30, 29, 30,
        if (leap) 30 else 0, 29, 30, 29, 30, 29, 30, 29,
    )
    val names = arrayOf(
        "תשרי", "חשוון", "כסלו", "טבת", "שבט", "אדר א׳", if (leap) "אדר ב׳" else "אדר",
        "ניסן", "אייר", "סיוון", "תמוז", "אב", "אלול",
    )
    val result = mutableListOf<HebrewMonthPage>()
    var curDay = start
    var prevLength = 29 // Elul always has 29 days
    for (slot in lengths.indices) {
        val len = lengths[slot]
        if (len == 0) continue
        result += HebrewMonthPage(
            year = year,
            yearLabel = yearLabel,
            monthSlot = slot,
            name = names[slot],
            daysCount = len,
            firstWeekday = (curDay % 7).toInt(),
            startEpochDay = curDay,
            roshChodeshTwoDays = prevLength == 30,
        )
        curDay += len
        prevLength = len
    }
    return result
}

internal fun hebrewCalendarRounds(level: Difficulty, random: Random): List<HebrewCalendarRound> {
    val tasks = mutableListOf<CalendarTask>()
    val pages5786 = hebrewYearPages(5786) // Common year (12 months)
    val pages5787 = hebrewYearPages(5787) // Leap year (13 months: Adar I + Adar II!)

    when (level) {
        Difficulty.BABY, Difficulty.LITTLE -> {
            // Single month page (canFlip = false): column selection, first/last weekday, date lookup
            val m1 = random.nextInt(pages5786.size)
            val wd1 = listOf(0, 1, 5, 6)[random.nextInt(4)]
            val p1 = pages5786[m1]
            val colDays = (1..p1.daysCount).filter { p1.weekdayOf(it) == wd1 }.map { CalendarTarget(0, it) }.toSet()
            tasks += CalendarTask(
                5786, listOf(p1), 0, canFlip = false, showGregorian = false,
                prompt = "סמנו את כל ${weekdayFull[wd1]} בחודש ${p1.name}",
                hintText = "חפשו את עמודת ${weekdayShort[wd1]} וסמנו את כל הימים שבה",
                targets = colDays,
            )

            val m2 = (m1 + 2) % pages5786.size
            val p2 = pages5786[m2]
            val wd2 = listOf(0, 5, 6)[random.nextInt(3)]
            val pickFirst = random.nextBoolean()
            val matching = (1..p2.daysCount).filter { p2.weekdayOf(it) == wd2 }
            val chosenDay = if (pickFirst) matching.first() else matching.last()
            tasks += CalendarTask(
                5786, listOf(p2), 0, canFlip = false, showGregorian = false,
                prompt = "סמנו את ${weekdayFull[wd2]} ${if (pickFirst) "הראשון" else "האחרון"} בחודש ${p2.name}",
                hintText = "עקבו אחרי עמודת ${weekdayShort[wd2]} ובחרו את היום ה${if (pickFirst) "ראשון" else "אחרון"}",
                targets = setOf(CalendarTarget(0, chosenDay)),
            )

            val kislev = pages5786.first { it.monthSlot == 2 }
            val targetDay = listOf(11, 14, 25)[random.nextInt(3)]
            tasks += CalendarTask(
                5786, listOf(kislev), 0, canFlip = false, showGregorian = false,
                prompt = "סמנו את ${hebrewDayLetters[targetDay]} בכסלו",
                hintText = "מצאו בלוח את התאריך ${hebrewDayLetters[targetDay]}",
                targets = setOf(CalendarTarget(0, targetDay)),
            )

            val shvat = pages5786.first { it.monthSlot == 4 }
            tasks += CalendarTask(
                5786, listOf(shvat), 0, canFlip = false, showGregorian = false,
                prompt = "סמנו את ט״ו בשבט (ראש השנה לאילנות)",
                hintText = "חפשו את היום ה־15 בחודש (ט״ו)",
                targets = setOf(CalendarTarget(0, 15)),
            )
        }
        Difficulty.BIG -> {
            // FlipBook enabled across months of 5786!
            val shvatIdx = pages5786.indexOfFirst { it.monthSlot == 4 }
            tasks += CalendarTask(
                5786, pages5786, startPage = 2, canFlip = true, showGregorian = true,
                prompt = "דפדפו לחודש שבט וסמנו את ט״ו בשבט",
                hintText = "דפדפו קדימה מכסלו דרך טבת אל שבט וסמנו ט״ו",
                targets = setOf(CalendarTarget(shvatIdx, 15)),
            )

            val nisanIdx = pages5786.indexOfFirst { it.monthSlot == 7 }
            val startDay = 3
            val jump = listOf(5, 7)[random.nextInt(2)]
            val nisan = pages5786[nisanIdx]
            tasks += CalendarTask(
                5786, pages5786, startPage = nisanIdx, canFlip = true, showGregorian = true,
                prompt = "היום ${weekdayFull[nisan.weekdayOf(startDay)]} ${hebrewDayLetters[startDay]} בניסן — סמנו מה התאריך בעוד ${if (jump == 7) "שבוע בדיוק" else "5 ימים"}",
                hintText = "ספרו $jump ימים קדימה מ־${hebrewDayLetters[startDay]} בניסן",
                targets = setOf(CalendarTarget(nisanIdx, startDay + jump)),
            )

            val sivanIdx = pages5786.indexOfFirst { it.monthSlot == 9 }
            tasks += CalendarTask(
                5786, pages5786, startPage = nisanIdx, canFlip = true, showGregorian = true,
                prompt = "דפדפו לחודש סיוון וסמנו את חג השבועות (ו׳ בסיוון)",
                hintText = "עברו מניסן דרך אייר אל סיוון וסמנו ו׳",
                targets = setOf(CalendarTarget(sivanIdx, 6)),
            )

            // Gregorian parallel lookup!
            val iyarIdx = pages5786.indexOfFirst { it.monthSlot == 8 }
            val iyar = pages5786[iyarIdx]
            val (gy, gm, gd) = iyar.gregorianOf(18)
            tasks += CalendarTask(
                5786, pages5786, startPage = iyarIdx, canFlip = true, showGregorian = true,
                prompt = "סמנו בלוח את התאריך העברי המקביל ל־$gd ב${gregMonthNames[gm]} $gy",
                hintText = "הציצו בתאריך הלועזי הקטן בתחתית כל משבצת בחודש אייר",
                targets = setOf(CalendarTarget(iyarIdx, 18)),
            )
        }
        Difficulty.TEEN -> {
            // 1) Cross-month jump (27 Iyar + 6 days -> 4 Sivan, requires flipping page!)
            val iyarIdx = pages5786.indexOfFirst { it.monthSlot == 8 }
            val sivanIdx = pages5786.indexOfFirst { it.monthSlot == 9 }
            // Iyar always has 29 days: 27 -> 28(1), 29(2), 1 Sivan(3), 2(4), 3(5), 4 Sivan(6)!
            tasks += CalendarTask(
                5786, pages5786, startPage = iyarIdx, canFlip = true, showGregorian = true,
                prompt = "היום כ״ז באייר — דפדפו קדימה וסמנו מה יהיה התאריך בעוד 6 ימים",
                hintText = "באייר יש 29 ימים בלבד, ולכן בעוד 6 ימים כבר נמצאים בחודש סיוון",
                targets = setOf(CalendarTarget(sivanIdx, 4)),
            )

            // 2) Leap year 5787: Purim is in Adar II, NOT Adar I!
            val adar1Idx = pages5787.indexOfFirst { it.monthSlot == 5 }
            val adar2Idx = pages5787.indexOfFirst { it.monthSlot == 6 }
            tasks += CalendarTask(
                5787, pages5787, startPage = adar1Idx, canFlip = true, showGregorian = true,
                prompt = "בשנה המעוברת תשפ״ז — דפדפו לחודש שבו חוגגים פורים וסמנו י״ד בו",
                hintText = "בשנה מעוברת חוגגים פורים באדר ב׳ כדי להסמיך גאולה לגאולה (מגילה ו׳ ב׳)",
                targets = setOf(CalendarTarget(adar2Idx, 14)),
            )

            // 3) 2-day Rosh Chodesh: 30th day of a full (30-day) month!
            val fullMonthIdx = pages5786.indexOfFirst { it.monthSlot == 4 } // Shevat always has 30 days -> 30 Shevat is Day 1 of RC Adar!
            tasks += CalendarTask(
                5786, pages5786, startPage = fullMonthIdx - 1, canFlip = true, showGregorian = true,
                prompt = "דפדפו לחודש שבט המלא (30 יום) וסמנו את היום הראשון של ראש חודש אדר (ל׳ בשבט)",
                hintText = "אחרי חודש מלא בן 30 יום יש ראש חודש של יומיים: ל׳ בשבט וא׳ באדר",
                targets = setOf(CalendarTarget(fullMonthIdx, 30)),
            )

            // 4) Gregorian -> Hebrew conversion across months (flip to find the matching civil date)
            val tishriIdx = 0
            val cheshvanIdx = 1
            val cheshvan = pages5786[cheshvanIdx]
            val (gy, gm, gd) = cheshvan.gregorianOf(7)
            tasks += CalendarTask(
                5786, pages5786, startPage = tishriIdx, canFlip = true, showGregorian = true,
                prompt = "דפדפו מתשרי קדימה וסמנו את התאריך העברי שחל ב־$gd ב${gregMonthNames[gm]} $gy",
                hintText = "דפדפו לחשוון וחפשו את התאריך הלועזי $gd/$gm בתחתית המשבצת",
                targets = setOf(CalendarTarget(cheshvanIdx, 7)),
            )
        }
    }
    return tasks.shuffled(random).map { HebrewCalendarRound(it) }
}

internal class HebrewCalendarRound(val task: CalendarTask) : Challenge {
    override val question = Reading("מצ|או ו|סמ|נו ב|לו|ח ה|ש|נה", "mits|ʔˈu ve|sam|nˈu be|lˈu|aχ ha|ʃa|nˈa")
    override val source = task.prompt
    override val varietyKey get() = task.prompt
    override val hint = TimedHint(4500)
    override val minimumHeight = if (task.showGregorian) 600.dp else 520.dp

    private var page by mutableIntStateOf(task.startPage)
    private var found by mutableStateOf(setOf<CalendarTarget>())
    private var wrongCell by mutableStateOf<CalendarTarget?>(null)
    private var attempt by mutableIntStateOf(0)

    internal fun currentPage(): Int = page
    internal fun setPage(next: Int) {
        if (task.canFlip && next in task.pages.indices) page = next
    }

    internal fun tapDay(monthIndex: Int, day: Int): Boolean? {
        if (monthIndex != page) return null
        val target = CalendarTarget(monthIndex, day)
        if (target in found) return null
        hint.dismiss()
        if (target !in task.targets) {
            wrongCell = target
            attempt++
            return false
        }
        val next = found + target
        found = next
        wrongCell = null
        return if (next == task.targets) true else null
    }

    @Composable
    override fun Play(solved: Boolean, reader: BoardReader<Reading>, answer: (Boolean) -> Unit) {
        LaunchedEffect(attempt) {
            if (wrongCell != null) {
                delay(850)
                wrongCell = null
            }
        }
        val hintTarget = task.targets.firstOrNull { it !in found }
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                if (solved) "כל הכבוד! מצאתם בלוח השנה"
                else if (hint.visible) task.hintText
                else task.prompt,
                color = Teal,
                fontFamily = Body,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            )
            FlipBook(
                pageCount = task.pages.size,
                currentPage = page,
                onPageChange = ::setPage,
                modifier = Modifier.weight(1f).widthIn(max = 560.dp).fillMaxWidth(),
                canFlip = task.canFlip && !solved,
                topBound = true,
                pageLabel = { idx -> "${task.pages[idx].name} ${task.pages[idx].yearLabel}" },
            ) { pageIndex ->
                CalendarMonthSheet(
                    month = task.pages[pageIndex],
                    pageIndex = pageIndex,
                    leap = task.pages.size == 13,
                    showGregorian = task.showGregorian,
                    found = found,
                    wrong = wrongCell,
                    hintTarget = if (hint.visible && !solved) hintTarget else null,
                    solved = solved,
                    onTap = { day -> tapDay(pageIndex, day)?.let(answer) },
                )
            }
        }
    }
}

@Composable
private fun CalendarMonthSheet(
    month: HebrewMonthPage,
    pageIndex: Int,
    leap: Boolean,
    showGregorian: Boolean,
    found: Set<CalendarTarget>,
    wrong: CalendarTarget?,
    hintTarget: CalendarTarget?,
    solved: Boolean,
    onTap: (Int) -> Unit,
) {
    val firstGreg = month.gregorianOf(1)
    val lastGreg = month.gregorianOf(month.daysCount)
    val gregHeader = if (firstGreg.second == lastGreg.second) {
        "${gregMonthNames[firstGreg.second]} ${firstGreg.first}"
    } else {
        "${gregMonthNames[firstGreg.second]}–${gregMonthNames[lastGreg.second]} ${lastGreg.first}"
    }
    val totalSlots = month.firstWeekday + month.daysCount
    val weeks = (totalSlots + 6) / 7

    Column(
        Modifier.fillMaxSize().background(Color(0xFFFFFCF5)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Month banner
        Row(
            Modifier.fillMaxWidth()
                .background(Teal, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${month.name} ${month.yearLabel}",
                color = Color.White,
                fontFamily = Heading,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
            )
            Text(
                if (showGregorian) "$gregHeader · ${month.daysCount} ימים" else "${month.daysCount} ימים",
                color = Color(0xFFFFF2C6),
                fontFamily = Body,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
            )
        }

        // Weekday headers (RTL: Sunday on the right, Shabbat on the left)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (wd in 0..6) {
                Text(
                    weekdayShort[wd],
                    Modifier.weight(1f)
                        .background(if (wd == 6) Color(0xFFFFEDC1) else Color(0xFFE7F2EE), RoundedCornerShape(6.dp))
                        .padding(vertical = 3.dp),
                    color = Ink,
                    fontFamily = Body,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Weeks grid
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (w in 0 until weeks) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (wd in 0..6) {
                        val day = w * 7 + wd - month.firstWeekday + 1
                        if (day !in 1..month.daysCount) {
                            Spacer(Modifier.weight(1f).fillMaxHeight())
                        } else {
                            val cellKey = CalendarTarget(pageIndex, day)
                            val isFound = cellKey in found
                            val isWrong = wrong == cellKey
                            val isHint = hintTarget == cellKey
                            val badge = month.badge(day, leap)
                            val shabbat = wd == 6
                            val bg = when {
                                isFound -> Color(0xFFCCF1DF)
                                isWrong -> Color(0xFFFFD7CD)
                                isHint -> Color(0xFFFFE599)
                                shabbat -> Color(0xFFFFF6DD)
                                badge != null -> Color(0xFFF0F7FF)
                                else -> Color.White
                            }
                            val edge = when {
                                isFound -> Color(0xFF1F9D55)
                                isWrong -> Color(0xFFB52F1E)
                                isHint -> Color(0xFFD8943A)
                                else -> Color(0xFFD4DDD9)
                            }
                            val greg = if (showGregorian) month.gregorianOf(day) else null
                            Column(
                                Modifier.weight(1f).fillMaxHeight()
                                    .background(bg, RoundedCornerShape(8.dp))
                                    .border(if (isFound || isHint || isWrong) 2.dp else 1.dp, edge, RoundedCornerShape(8.dp))
                                    .clickable(enabled = !solved) { onTap(day) }
                                    .padding(2.dp)
                                    .testTag("cal-day-$pageIndex-$day")
                                    .semantics { contentDescription = "${hebrewDayLetters[day]} ב${month.name}" },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                Text(
                                    hebrewDayLetters[day],
                                    color = Ink,
                                    fontFamily = Body,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                )
                                if (badge != null) {
                                    Text(
                                        badge,
                                        color = Teal,
                                        fontFamily = Body,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        maxLines = 1,
                                    )
                                }
                                if (greg != null) {
                                    Text(
                                        "${greg.third}/${greg.second}",
                                        color = Color(0xFF5D7673),
                                        fontFamily = Body,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
