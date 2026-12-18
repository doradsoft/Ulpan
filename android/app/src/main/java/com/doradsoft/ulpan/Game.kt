package com.doradsoft.ulpan

import android.icu.util.Calendar
import android.icu.util.HebrewCalendar
import java.io.Serializable

enum class Difficulty(val label: String) {
    BABY("פעוטות"), LITTLE("קטנים"), BIG("גדולים"), TEEN("נוער"),
}

enum class Category(val label: String) {
    JERUSALEM("ירושלים"), MISHNA("משנה"), MATH("חשבון"), READING("קריאה"),
}

enum class Shelf(val title: String) {
    MATCH("מחברים זוגות"), EXPLORE("מסיירים ומזהים"),
}

// Use ICU month constants rather than counting months from Tishrei. Adar I
// has its own slot even when the year has only one Adar.
data class HebrewDay(val month: Int, val day: Int) {
    companion object {
        fun today(): HebrewDay {
            val calendar = HebrewCalendar()
            return HebrewDay(calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH))
        }
    }
}

/** Author-maintained dates. A game can be marked for several occasions. */
enum class Occasion(val label: String, private val matches: (HebrewDay) -> Boolean) {
    TEVET("עשרה בטבת", { it == HebrewDay(HebrewCalendar.TEVET, 10) }),
    JERUSALEM_DAY("יום ירושלים", { it == HebrewDay(HebrewCalendar.IYAR, 28) }),
    SHAVUOT("שבועות", { it == HebrewDay(HebrewCalendar.SIVAN, 6) }),
    THREE_WEEKS("שלושת השבועות", {
        (it.month == HebrewCalendar.TAMUZ && it.day >= 17) ||
            (it.month == HebrewCalendar.AV && it.day <= 9)
    });

    operator fun contains(date: HebrewDay) = matches(date)
}

private val templeDates = setOf(Occasion.TEVET, Occasion.THREE_WEEKS)
private val jerusalemDates = templeDates + Occasion.JERUSALEM_DAY

enum class Game(
    val title: String,
    val description: String,
    val progressLabel: String,
    val shelf: Shelf,
    val levels: Set<Difficulty>,
    val categories: Set<Category>,
    val dates: Set<Occasion>,
) {
    GATES("התאמה בקווים", "חברו בקו כל שער לשמו", "לוח", Shelf.MATCH,
        setOf(Difficulty.BABY, Difficulty.LITTLE, Difficulty.BIG),
        setOf(Category.JERUSALEM, Category.READING), jerusalemDates),
    TOUR("סיבוב שערים", "צאו לסיור סביב החומות וזהו את השערים", "שער", Shelf.EXPLORE,
        setOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN),
        setOf(Category.JERUSALEM), jerusalemDates),
    TEMPLE("שערי המקדש", "זהו את שערי העזרה לפי המשנה", "שער", Shelf.EXPLORE,
        setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Category.JERUSALEM, Category.MISHNA),
        templeDates),
    FRACTIONS("שברים", "חברו כל עוגה לשבר המתאים", "לוח", Shelf.MATCH,
        setOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN),
        setOf(Category.MATH), setOf(Occasion.SHAVUOT)),
}

internal data class GameFilter(
    val seasonal: Boolean = false,
    val selected: Boolean = false,
    val categories: Set<Category> = emptySet(),
    val ages: Set<Difficulty> = emptySet(),
) : Serializable {
    fun levelsFor(game: Game): Set<Difficulty> =
        if (!selected || ages.isEmpty()) game.levels else game.levels.intersect(ages)

    fun games(today: HebrewDay): List<Game> = Game.entries.filter { game ->
        (!seasonal || game.dates.any { today in it }) &&
            (!selected || categories.isEmpty() || game.categories.any { it in categories }) &&
            levelsFor(game).isNotEmpty()
    }
}
