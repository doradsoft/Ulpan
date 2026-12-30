package com.doradsoft.ulpan

import android.icu.util.Calendar
import android.icu.util.HebrewCalendar
import com.doradsoft.ulpan.moving.ShelfMode
import com.doradsoft.ulpan.pictures.PictureScene
import java.io.Serializable

enum class Difficulty(val label: String, val ageRange: String, val ageDescription: String) {
    BABY("פעוטות", "1½–3½", "מגיל שנה וחצי עד גיל שלוש וחצי"),
    LITTLE("קטנים", "3½–6½", "מגיל שלוש וחצי עד גיל שש וחצי"),
    BIG("גדולים", "6½–10½", "מגיל שש וחצי עד גיל עשר וחצי"),
    TEEN("נוער", "10½+", "מגיל עשר וחצי ומעלה"),
}

enum class Category(val label: String) {
    MATH("חשבון"), DAILY_LIFE("יום-יום"), HEBREW("עברית"), TORAH("תורה"), HISTORY("הסטוריה"), LOGIC("לוגיקה"), SCIENCE("מדעים"),
    GEOGRAPHY("גאוגרפיה"), BIOLOGY("ביולוגיה"), CHEMISTRY("כימיה"), TAXONOMY("טקסונומיה"),
    ELECTRONICS("אלקטרוניקה"), LANGUAGES("לימוד שפות");

    val subcategories: Set<Subcategory> by lazy {
        Subcategory.entries.filterTo(linkedSetOf()) { it.category == this }
    }
}

enum class Subcategory(val category: Category, val label: String) {
    ARITHMETIC(Category.MATH, "פעולות חשבון"),
    FRACTIONS(Category.MATH, "שברים"),
    GEOMETRY(Category.MATH, "הנדסה"),
    ALGEBRA(Category.MATH, "אלגברה"),
    TIME(Category.DAILY_LIFE, "מדידת זמן"),
    SAFETY(Category.DAILY_LIFE, "בטיחות"),
    IDF(Category.DAILY_LIFE, "צה״ל"),
    POLICE(Category.DAILY_LIFE, "משטרה"),
    MDA(Category.DAILY_LIFE, "מד״א"),
    FIRE_RESCUE(Category.DAILY_LIFE, "כיבוי אש"),
    ENVIRONMENT(Category.DAILY_LIFE, "איכות הסביבה"),
    ECONOMICS(Category.DAILY_LIFE, "כלכלה וצרכנות"),
    MEASUREMENTS(Category.DAILY_LIFE, "מדידות"),
    EMOTIONS(Category.DAILY_LIFE, "רגשות וחברה"),
    WRITING(Category.HEBREW, "כתיבה"),
    READING(Category.HEBREW, "קריאה"),
    NIQQUD(Category.HEBREW, "ניקוד"),
    ARTICULATION(Category.HEBREW, "הגייה"),
    PARASHA(Category.TORAH, "פרשת שבוע"),
    TANAKH(Category.TORAH, "תנ״ך"),
    MISHNA(Category.TORAH, "משנה"),
    HALACHA(Category.TORAH, "הלכה"),
    JERUSALEM(Category.TORAH, "ירושלים"),
    YISHUV(Category.HISTORY, "היישוב היהודי המתחדש"),
    VISUAL_PERCEPTION(Category.LOGIC, "תפיסה חזותית"),
    PUZZLES(Category.LOGIC, "פאזלים"),
    MEMORY(Category.LOGIC, "זכרון"),
    QUANTITY(Category.LOGIC, "תפיסה כמותית"),
    DIGITAL_SYSTEMS(Category.LOGIC, "מערכות ספרתיות"),
    PHYSICS(Category.SCIENCE, "פיזיקה"),
    DIRECTIONS(Category.GEOGRAPHY, "כיוונים"),
    GEOGRAPHY(Category.GEOGRAPHY, "ארץ ישראל"),
    WORLD(Category.GEOGRAPHY, "העולם"),
    ANATOMY(Category.BIOLOGY, "אנטומיה"),
    PHYSIOLOGY(Category.BIOLOGY, "פיזיולוגיה"),
    MATTER(Category.CHEMISTRY, "חומר"),
    ATOM(Category.CHEMISTRY, "אטום"),
    TAXONOMY(Category.TAXONOMY, "מיון יצורים חיים"),
    LOW_VOLTAGE(Category.ELECTRONICS, "מתח נמוך"),
    LANG_READING(Category.LANGUAGES, "קריאה"),
    LANG_WRITING(Category.LANGUAGES, "כתיבה"),
    LANG_VOCABULARY(Category.LANGUAGES, "אוצר מילים"),
    LANG_GRAMMAR(Category.LANGUAGES, "דקדוק"),
}

/** Languages offered under Category.LANGUAGES (native language is always Hebrew). */
enum class StudyLanguage(val label: String) {
    ENGLISH("אנגלית"),
    ARABIC("ערבית"),
    FRENCH("צרפתית"),
    SPANISH("ספרדית"),
    RUSSIAN("רוסית"),
    GERMAN("גרמנית"),
    YIDDISH("יידיש"),
}

internal val availableStudyLanguages by lazy { Game.entries.mapNotNull { it.studyLanguage }.distinct() }

internal data class LanguageSelection(
    val primary: StudyLanguage = StudyLanguage.ENGLISH,
    val secondary: StudyLanguage? = null,
) : Serializable {
    val nativeLabel: String get() = "עברית"
    val activeLanguages: List<String> get() = listOfNotNull(nativeLabel, primary.label, secondary?.label)

    val hasAvailablePack: Boolean get() = availableStudyLanguages.any { it in this }

    operator fun contains(language: StudyLanguage): Boolean = language == primary || language == secondary

    fun withPrimary(language: StudyLanguage): LanguageSelection =
        copy(primary = language, secondary = secondary?.takeIf { it != language })

    fun withSecondary(language: StudyLanguage?): LanguageSelection =
        copy(secondary = language?.takeIf { it != primary })
}

// Use ICU month constants rather than counting months from Tishrei. Adar I
// has its own slot even when the year has only one Adar.
data class HebrewDay(
    val month: Int, val day: Int, val parashot: Set<Parasha> = emptySet(),
    val shortKislev: Boolean = false,
) : Serializable {
    companion object {
        fun today(): HebrewDay {
            val calendar = HebrewCalendar()
            return inYear(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH))
        }

        fun inYear(year: Int, month: Int, day: Int) =
            HebrewDay(month, day, IsraelParasha.forWeek(year, month, day), IsraelParasha.shortKislev(year))
    }
}

/** Author-maintained dates. A game can be marked for several occasions. */
enum class Occasion(val label: String, private val matches: (HebrewDay) -> Boolean) {
    SUKKOT("סוכות", { it.month == HebrewCalendar.TISHRI && it.day in 11..21 }),
    SIMCHAT_TORAH("שמחת תורה", { it.month == HebrewCalendar.TISHRI && it.day == 22 }),
    HANUKKAH("חנוכה", {
        it.month == HebrewCalendar.KISLEV && it.day >= 25 ||
            it.month == HebrewCalendar.TEVET && it.day <= (if (it.shortKislev) 3 else 2)
    }),
    PESACH("פסח", { it.month == HebrewCalendar.NISAN && it.day in 9..21 }),
    TEVET("עשרה בטבת", { it.month == HebrewCalendar.TEVET && it.day in 3..10 }),
    // Include the first day of a two-day Rosh Chodesh and both Adars in a leap year.
    ADAR("אדר", {
        (it.month == HebrewCalendar.SHEVAT && it.day == 30) ||
            it.month == HebrewCalendar.ADAR_1 || it.month == HebrewCalendar.ADAR
    }),
    JERUSALEM_DAY("יום ירושלים", { it.month == HebrewCalendar.IYAR && it.day == 28 }),
    SHAVUOT("שבועות", { it.month == HebrewCalendar.SIVAN && it.day == 6 }),
    THREE_WEEKS("שלושת השבועות", {
        (it.month == HebrewCalendar.TAMUZ && it.day >= 17) ||
            (it.month == HebrewCalendar.AV && it.day <= 9)
    }),
    HIGH_HOLIDAYS("ימים נוראים", {
        (it.month == HebrewCalendar.AV && it.day == 30) || it.month == HebrewCalendar.ELUL ||
            (it.month == HebrewCalendar.TISHRI && it.day <= 10)
    });

    operator fun contains(date: HebrewDay) = matches(date)
}

internal fun <T> Iterable<T>.preferMatching(
    today: HebrewDay?,
    random: kotlin.random.Random,
    matches: (T, HebrewDay) -> Boolean,
): List<T> {
    val mixed = shuffled(random)
    if (today == null) return mixed
    val (preferred, regular) = mixed.partition { matches(it, today) }
    return preferred + regular
}

private val templeDates = setOf(Occasion.TEVET, Occasion.THREE_WEEKS)
private val jerusalemDates = templeDates + Occasion.JERUSALEM_DAY
private val fractionLevels = setOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN)
private val allLevels = Difficulty.entries.toSet()
private val studyDates = Occasion.entries.toSet()
private val studyReadings = Parasha.entries.toSet()
private val pictureDates = PictureScene.entries.flatMap { it.dates }.toSet()
private val pictureReadings = PictureScene.entries.flatMap { it.readings }.toSet()

enum class Game(
    val title: String,
    val description: String,
    val progressLabel: String,
    val levels: Set<Difficulty>,
    val subcategories: Set<Subcategory>,
    val dates: Set<Occasion> = emptySet(),
    val parashot: Set<Parasha> = emptySet(),
    internal val shelfMode: ShelfMode? = null,
    val studyLanguage: StudyLanguage? = null,
) {
    GATES("שערי ירושלים", "חברו בקו כל שער לשמו", "לוח",
        setOf(Difficulty.BABY, Difficulty.LITTLE, Difficulty.BIG),
        setOf(Subcategory.JERUSALEM, Subcategory.READING, Subcategory.GEOGRAPHY), jerusalemDates, setOf(Parasha.SHOFTIM)),
    TOUR("סיבוב שערים", "צאו לסיור סביב החומות וזהו את השערים", "שער",
        setOf(Difficulty.LITTLE, Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.JERUSALEM, Subcategory.GEOGRAPHY), jerusalemDates, setOf(Parasha.SHOFTIM)),
    TEMPLE("שערי המקדש", "זהו את שערי העזרה לפי המשנה", "שער",
        setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.JERUSALEM, Subcategory.MISHNA),
        templeDates, setOf(Parasha.TERUMAH)),
    FRACTIONS("שברים", "חברו כל עוגה לשבר המתאים", "לוח", fractionLevels,
        setOf(Subcategory.FRACTIONS), setOf(Occasion.SHAVUOT), setOf(Parasha.VAYERA)),
    BASKET("סל הרימונים", "בחרו חלק מהרימונים למשלוח מנות", "סבב", fractionLevels,
        setOf(Subcategory.FRACTIONS), setOf(Occasion.ADAR), setOf(Parasha.EIKEV)),
    SCALES("מאזני שברים", "השוו בין השברים שעל כפות המאזניים", "סבב", fractionLevels,
        setOf(Subcategory.FRACTIONS), setOf(Occasion.HIGH_HOLIDAYS), setOf(Parasha.KEDOSHIM)),
    TYPING("מילות השבוע", "הקלידו מילים מהפרשה ומהחגים", "מילה", allLevels - Difficulty.BABY,
        setOf(Subcategory.WRITING, Subcategory.PARASHA), studyDates, studyReadings),
    TRACE("אותיות ומילים", "כתבו ביד מילים מהפרשה ומהחגים", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.WRITING, Subcategory.PARASHA), studyDates, studyReadings),
    ADDITION("חיבור", "חברו מספרים או ספרו פריטים", "תרגיל", allLevels,
        setOf(Subcategory.ARITHMETIC), studyDates, studyReadings),
    DIFFERENCE("מראות התורה", "מצאו את ההבדלים בין האיורים", "תמונה", allLevels,
        setOf(Subcategory.VISUAL_PERCEPTION), pictureDates, pictureReadings),
    HIDDEN("אוצרות הפרשה", "חפשו את הפרטים החבויים באיור", "תמונה", allLevels,
        setOf(Subcategory.VISUAL_PERCEPTION), pictureDates, pictureReadings),
    SLICES("פרוסות של עוגה", "גררו פרוסות לפי השבר המבוקש", "סבב", fractionLevels,
        setOf(Subcategory.FRACTIONS), setOf(Occasion.SHAVUOT), setOf(Parasha.VAYERA)),
    JIGSAW("סיפורי התורה", "הרכיבו פאזל מחלקי האיור", "תמונה", allLevels,
        setOf(Subcategory.PUZZLES), pictureDates, pictureReadings),
    MEMORY("זוגות מהתורה", "משחק זכרון ליחיד או לכמה שחקנים", "לוח", allLevels,
        setOf(Subcategory.MEMORY), pictureDates, pictureReadings),
    SIZE_COMPARE("גבוהים ונמוכים", "השוו בין בעלי החיים", "סבב", allLevels,
        setOf(Subcategory.VISUAL_PERCEPTION), parashot = setOf(Parasha.BERESHIT, Parasha.NOACH)),
    PLATES("מאכלים וכלים", "התאימו לכל מאכל כלי לפי הגודל", "סבב", allLevels,
        setOf(Subcategory.VISUAL_PERCEPTION), parashot = setOf(Parasha.VAYERA)),
    ARK("תיבת נח", "מיינו את בעלי החיים שבתיבה", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.VISUAL_PERCEPTION, Subcategory.TAXONOMY), parashot = setOf(Parasha.NOACH, Parasha.SHEMINI, Parasha.REEH)),
    NUMBERS("מספרים של מצווה", "חברו כל איור למספר המתאים", "לוח", allLevels,
        setOf(Subcategory.QUANTITY), setOf(Occasion.HANUKKAH),
        setOf(Parasha.SHLACH, Parasha.KI_TETZE, Parasha.TERUMAH, Parasha.BEHAALOTCHA)),
    TRIANGLES("משולשים", "התאימו לפי צלעות ולפי זוויות", "לוח", allLevels - Difficulty.BABY,
        setOf(Subcategory.GEOMETRY)),
    ANGLES("זוויות", "התאימו בין שרטוטים לשמות ולמעלות", "לוח", allLevels - Difficulty.BABY,
        setOf(Subcategory.GEOMETRY)),
    MARK_ANGLES("זוויות בין ישרים", "סמנו בשרטוט את הזווית המתאימה", "סבב",
        setOf(Difficulty.BIG, Difficulty.TEEN), setOf(Subcategory.GEOMETRY)),
    COLORS("עולם הצבעים", "חברו כתמי צבע לשמות ולחפצים", "לוח", allLevels - Difficulty.TEEN,
        setOf(Subcategory.VISUAL_PERCEPTION)),
    BLESSINGS("ברכות הנהנין", "חברו כל מאכל לברכה המתאימה", "לוח", allLevels,
        setOf(Subcategory.MISHNA), parashot = setOf(Parasha.EIKEV)),
    FRAGRANCE("ברכות הריח", "חברו כל ריח לברכה המתאימה", "לוח", allLevels - Difficulty.BABY,
        setOf(Subcategory.MISHNA)),
    SHELF_NUMBERS("כמה על המדף?", "מצאו את כל הקבוצות בכמות המבוקשת", ShelfMode.NUMBER, Subcategory.ARITHMETIC),
    SHELF_COLORS("פירות בצבעים", "מצאו את כל הפירות בצבע המבוקש", ShelfMode.COLOR, Subcategory.VISUAL_PERCEPTION),
    SHELF_SHAPES("עוגיות בצורות", "מצאו את כל העוגיות בצורה המבוקשת", ShelfMode.GEOMETRY, Subcategory.GEOMETRY),
    SHELF_ADD("חיבור על המדף", "פתרו את תרגיל החיבור ובחרו את הכמות", ShelfMode.ADD, Subcategory.ARITHMETIC),
    SHELF_SUBTRACT("חיסור על המדף", "חשבו כמה נשאר ובחרו את הכמות", ShelfMode.SUBTRACT, Subcategory.ARITHMETIC),
    SHELF_MULTIPLY("כפל על המדף", "פתרו את תרגיל הכפל ובחרו את הכמות", ShelfMode.MULTIPLY, Subcategory.ARITHMETIC),
    SHELF_POWER("חזקות על המדף", "מצאו את הבסיס החסר בחזקה", ShelfMode.POWER, Subcategory.ALGEBRA),
    ROLES("כהן, לוי וישראל", "מיינו מצוות ותפקידים לפי הקבוצות", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.HALACHA), parashot = setOf(Parasha.BAMIDBAR, Parasha.NASO, Parasha.BEHAALOTCHA, Parasha.KORACH)),
    REFUGE("ערי מקלט", "מקמו את הערים משני עברי הירדן", "מפה", allLevels - Difficulty.BABY,
        setOf(Subcategory.TANAKH, Subcategory.GEOGRAPHY), parashot = setOf(Parasha.MASEI, Parasha.VAETCHANAN, Parasha.SHOFTIM)),
    CLOCK("מה השעה?", "קראו את השעה וכוונו את המחוגים", "סבב", allLevels - Difficulty.BABY, setOf(Subcategory.TIME)),
    ANIMAL_SILHOUETTES("חיות ובהמות", "התאימו כל בעל חיים לצללית שלו", "לוח", allLevels - Difficulty.TEEN,
        setOf(Subcategory.VISUAL_PERCEPTION), parashot = setOf(Parasha.BERESHIT, Parasha.NOACH)),
    COMPASS("רוחות השמים", "מקמו את הכיוונים על המצפן", "מצפן", allLevels - Difficulty.BABY,
        setOf(Subcategory.DIRECTIONS), parashot = setOf(Parasha.LECH_LECHA, Parasha.VAYETZEI)),
    SANCTITY("עשר קדושות", "סיירו בהר הבית וזהו את דרגות הקדושה", "שלב", allLevels - Difficulty.BABY,
        setOf(Subcategory.MISHNA, Subcategory.GEOGRAPHY), templeDates, setOf(Parasha.TERUMAH)),
    JUDEA_SAMARIA_MAP("יהודה ושומרון", "הרכיבו את מפת המועצות האזוריות ומקמו בה יישובים", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.GEOGRAPHY)),
    CAMPS("שלושת המחנות", "הציבו את המחנות במדבר ובירושלים", "שלב", allLevels - Difficulty.BABY,
        setOf(Subcategory.HALACHA), parashot = setOf(Parasha.BAMIDBAR, Parasha.NASO)),
    TRIBES("דגלי השבטים", "סדרו את השבטים בחניה ובמסע", "שלב", allLevels - Difficulty.BABY,
        setOf(Subcategory.TANAKH), parashot = setOf(Parasha.BAMIDBAR, Parasha.BEHAALOTCHA, Parasha.MASEI)),
    NIQQUD_NAMES("שמות סימני הניקוד", "חברו כל סימן לשמו", "לוח", allLevels - Difficulty.BABY,
        setOf(Subcategory.NIQQUD)),
    NIQQUD_DRAW("כותבים ניקוד", "ציירו את הסימן ששמעתם", "סימן", allLevels - Difficulty.BABY,
        setOf(Subcategory.NIQQUD)),
    NIQQUD_WORDS("מנקדים מילים", "השלימו את הניקוד מפסוקי בראשית", "קטע", allLevels - Difficulty.BABY,
        setOf(Subcategory.NIQQUD), parashot = setOf(Parasha.BERESHIT)),
    ARTICULATION("מוצאות האותיות", "גלו היכן הוגים כל קבוצת אותיות", "קבוצה", setOf(Difficulty.TEEN),
        setOf(Subcategory.ARTICULATION)),
    MIX_COLORS("מערבבים צבעים", "איזה גוון נקבל משני הצבעים?", "סבב", setOf(Difficulty.LITTLE, Difficulty.BIG),
        setOf(Subcategory.VISUAL_PERCEPTION)),
    CIRCULATION("מערכת הדם", "גלו את מסלול הדם בלב, בריאות ובגוף", "לוח", allLevels - Difficulty.BABY,
        setOf(Subcategory.ANATOMY)),
    DIGESTION("מערכת העיכול", "הרכיבו את מסלול המזון בגוף", "לוח", allLevels - Difficulty.BABY,
        setOf(Subcategory.ANATOMY)),
    NERVES("מערכת העצבים", "מקמו את המוח ואת העצבים", "לוח", allLevels - Difficulty.BABY,
        setOf(Subcategory.ANATOMY)),
    RESPIRATION("מערכת הנשימה", "גלו את דרכו של האוויר לריאות", "לוח", allLevels - Difficulty.BABY,
        setOf(Subcategory.ANATOMY)),
    SKELETON("מערכת השלד", "הרכיבו את עצמות הגוף והגפיים", "לוח", allLevels - Difficulty.BABY,
        setOf(Subcategory.ANATOMY)),
    HORMONES("הורמונים ובלוטות", "התאימו כל הורמון לבלוטה שמפרישה אותו", "סבב", setOf(Difficulty.TEEN),
        setOf(Subcategory.PHYSIOLOGY)),
    STATES("מצבי צבירה", "מיינו חומרים בטמפרטורת החדר", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.MATTER)),
    TEMPERATURE("התכה ורתיחה", "כוונו את גבולות מצבי הצבירה", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.MATTER)),
    MAGNETS("מתכות ומגנטים", "אילו מתכות נמשכות בחוזקה למגנט?", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.MATTER)),
    ELEMENTS("הטבלה המחזורית", "מקמו את היסודות במקומם בטבלה", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.ATOM)),
    DOMAINS("על־ממלכות", "שייכו כל יצור לעל־ממלכה שלו", "סבב", setOf(Difficulty.TEEN),
        setOf(Subcategory.TAXONOMY)),
    KINGDOMS("ממלכות החיים", "מי שייך לצמחים, לפטריות ולבעלי החיים?", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.TAXONOMY)),
    PHYLA("מערכות בעלי החיים", "מיינו בעלי חיים לפי המערכה", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.TAXONOMY)),
    CLASSES("מחלקות המיתרניים", "מיינו בעלי חוליות לפי המחלקה", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.TAXONOMY)),
    CIRCUIT("מעגל חשמלי", "חברו את החוטים והדליקו את הנורה", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.LOW_VOLTAGE)),
    LOGIC_GATES("שערים לוגיים", "שנו את הכניסות כדי להגיע לפלט המבוקש", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.DIGITAL_SYSTEMS)),
    SYMBOL_SERIES("מה הסמל הבא?", "גלו את הדגם והשלימו את הסדרה", "סבב", allLevels,
        setOf(Subcategory.VISUAL_PERCEPTION)),
    ARITHMETIC_SERIES("סדרות חשבוניות", "גלו את ההפרש והשלימו את המספר החסר", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.ALGEBRA)),
    ODD_ONE("מה יוצא דופן?", "מצאו מי שונה משאר הקבוצה", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.VISUAL_PERCEPTION)),
    MOTION_PATTERNS("צורות בתנועה", "עקבו אחרי השינוי ובחרו מה יבוא אחריו", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.VISUAL_PERCEPTION)),
    VISUAL_MATRIX("לוחות של צורות", "גלו את החוק בשורות ובטורים", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.VISUAL_PERCEPTION)),
    SHAPE_ANALOGY("יחסים בין צורות", "גלו מה השתנה וחזרו על הפעולה", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.VISUAL_PERCEPTION)),
    PATTERN_PATCH("החלק החסר", "המשיכו את הדגם בתוך החלון", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.VISUAL_PERCEPTION)),
    PAPER_FOLDING("קיפולי נייר", "היכן יהיו החורים כשנפתח את הדף?", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.VISUAL_PERCEPTION)),
    NUMBER_FIGURES("חוקיות במספרים", "גלו איזה מספר חסר בציור", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.QUANTITY)),
    PICTURE_EQUATIONS("חשבון בציורים", "מצאו את הערך של כל ציור", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.ALGEBRA)),
    HIDDEN_DIGIT("הספרה המסתתרת", "גלו איזו ספרה מסתתרת מאחורי הסמל", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.ALGEBRA)),
    INEQUALITIES("אי־שוויונים", "השוו בין ביטויים ומצאו את הנעלם", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.ALGEBRA)),
    WORD_PROBLEMS("בעיות מילוליות", "גלו איך לפתור את הסיפור בחשבון", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.ARITHMETIC)),
    TRAVEL("דרך, מהירות וזמן", "מי יגיע קודם ובכמה זמן?", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.PHYSICS)),
    ELECTRIC_POWER("זרם, מתח והספק", "חשבו והשוו בין מכשירי חשמל", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.PHYSICS, Subcategory.LOW_VOLTAGE)),
    WORD_RELATIONS("יחסי מילים", "מצאו זוג מילים עם קשר דומה", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.READING)),
    COMPLETE_SENTENCE("משלימים משפטים", "אילו מילים מתאימות לרווחים?", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.READING)),
    NEXT_SENTENCE("המשך הסיפור", "בחרו את ההמשך המתאים", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.READING)),
    PASSAGES("קוראים ומבינים", "מצאו בקטע רמזים לתשובה", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.READING)),
    DOT_PUZZLES("כמה חסר?", "השלימו את הכמות בעזרת הנקודות", "סבב", allLevels - Difficulty.TEEN,
        setOf(Subcategory.QUANTITY)),
    CONTINENTS("יבשות ומדינות", "הרכיבו את מפת היבשות ומקמו בה מדינות", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.WORLD)),
    CAPITALS("ערי בירה", "התאימו בין מדינה לעיר הבירה שלה", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.WORLD)),
    FIRST_ZION("ראשונים לציון", "סדרו את המינויים שקדמו לייסוד הרבנות הראשית", "שלב", allLevels - Difficulty.BABY,
        setOf(Subcategory.YISHUV)),
    CHIEF_RABBIS("הרבנים הראשיים", "סדרו את הזוגות לפי תחילת הכהונה המשותפת", "שלב", allLevels - Difficulty.BABY,
        setOf(Subcategory.YISHUV)),
    OPPOSITES("הפכים", "מוצאים את ההפך של כל מילה", "סבב", allLevels,
        setOf(Subcategory.READING)),
    SYNONYMS("מילים נרדפות", "מוצאים מילים שונות בעלות משמעות דומה", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.READING)),
    PLURALS("יחיד, זוגי ורבים", "הופכים מילים מיחיד לזוגי ולרבים", "סבב", allLevels - Difficulty.TEEN,
        setOf(Subcategory.READING)),
    MEZUZAH("קביעת מזוזה", "קובעים את המזוזה במקום הנכון במשקוף", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.HALACHA), parashot = setOf(Parasha.VAETCHANAN, Parasha.EIKEV)),
    TZITZIT("ציצית", "מכירים את הכנפות, החוטים והקשרים שבציצית", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.HALACHA), parashot = setOf(Parasha.SHLACH, Parasha.KI_TETZE)),
    TEFILLIN("הנחת תפילין", "לומדים היכן מניחים את התפילין ומה יש בתוכן", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.HALACHA), parashot = setOf(Parasha.BO, Parasha.VAETCHANAN, Parasha.EIKEV)),
    AFTER_BLESSING("ברכה אחרונה", "מה מברכים אחרי שאוכלים ושותים?", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.MISHNA), parashot = setOf(Parasha.EIKEV)),
    KOSHER_KITCHEN("המטבח הכשר", "מפרידים בין בשר, חלב ופרווה ושומרים על הכלים", "סבב", allLevels,
        setOf(Subcategory.HALACHA), parashot = setOf(Parasha.MISHPATIM, Parasha.KI_TISA, Parasha.REEH)),
    KOSHER_SIGNS("סימני כשרות", "בודקים פרסות, קשקשים וסימני כשרות בבעלי חיים", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.TANAKH, Subcategory.HALACHA), parashot = setOf(Parasha.SHEMINI, Parasha.REEH)),
    CREATION("מעשה בראשית", "בונים את העולם יום אחר יום", "יום", allLevels - Difficulty.TEEN,
        setOf(Subcategory.TANAKH), parashot = setOf(Parasha.BERESHIT)),
    ANIMAL_DIET("תזונת בעלי חיים", "מושיבים כל חיה ליד השולחן שמגיש את האוכל שלה", "סבב", setOf(Difficulty.LITTLE, Difficulty.BIG),
        setOf(Subcategory.TAXONOMY)),
    ANIMAL_HOMES("החיה וביתה", "מחזירים כל בעל חיים אל ביתו ובית גידולו", "סבב", allLevels - Difficulty.TEEN,
        setOf(Subcategory.TAXONOMY)),
    RECYCLING("פחי המיחזור", "ממיינים פסולת, גזם וגניזה לפי הכללים בישראל", "סבב", allLevels,
        setOf(Subcategory.ENVIRONMENT)),
    ROAD_SAFETY("זהירות בדרכים", "מזהים תמרורי ישראל וחוצים את הכביש בבטחה", "סבב", allLevels,
        setOf(Subcategory.SAFETY)),
    EMERGENCY("חירום והצלה", "יודעים למי מתקשרים ואיך פועלים בבטחה בחירום", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.SAFETY, Subcategory.IDF, Subcategory.POLICE, Subcategory.MDA, Subcategory.FIRE_RESCUE)),
    IDF_RANKS("דרגות בצה״ל", "זהו וסדרו את הדרגות מרב טוראי עד רב אלוף", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.IDF)),
    IDF_UNITS("יחידות בצה״ל", "חברו בין החילות, התפקידים והמסגרות", "תרשים", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.IDF)),
    IDF_DEPOT("מחסן צה״ל", "דחפו את ציוד המחנה למדפים המתאימים", "מחסן", allLevels - Difficulty.BABY,
        setOf(Subcategory.IDF)),
    POLICE_RANKS("דרגות במשטרה", "זהו וסדרו את הדרגות מרב שוטר עד רב ניצב", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.POLICE)),
    POLICE_UNITS("יחידות במשטרה", "שייכו את יחידות המשטרה לאגפים", "תרשים", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.POLICE)),
    POLICE_MAP("מחוזות המשטרה", "הרכיבו את מפת המחוזות והמרחבים ושבצו תחנות", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.POLICE)),
    POLICE_DEPOT("מחסן המשטרה", "הובילו את ציוד המשטרה למדף הנכון", "מחסן", allLevels - Difficulty.BABY,
        setOf(Subcategory.POLICE)),
    MDA_RANKS("דרגות במד״א", "זהו וסדרו את הדרגות במסלולי מתן, מזר ומגן", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.MDA)),
    MDA_MAP("מרחבי מד״א", "הרכיבו את מפת המרחבים ומקמו בה תחנות", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.MDA)),
    MDA_DEPOT("מחסן מד״א", "מיינו ציוד רפואי בדחיפת ארגזים", "מחסן", allLevels - Difficulty.BABY,
        setOf(Subcategory.MDA)),
    FIRE_RESCUE_RANKS("דרגות בכבאות והצלה", "זהו וסדרו את הדרגות מכבאי ראשון עד רב טפסר", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.FIRE_RESCUE)),
    FIRE_RESCUE_UNITS("יחידות בכבאות והצלה", "שייכו את תחנות הכיבוי למחוזות", "תרשים", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.FIRE_RESCUE)),
    FIRE_RESCUE_MAP("מחוזות כבאות והצלה", "הרכיבו את מפת המחוזות ומקמו בה תחנות כיבוי", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.FIRE_RESCUE)),
    FIRE_RESCUE_DEPOT("מחסן כיבוי אש", "דחפו את ציוד הכבאים למדף המתאים", "מחסן", allLevels - Difficulty.BABY,
        setOf(Subcategory.FIRE_RESCUE)),
    PRAYER_ORDER("סדר התפילה והיום", "מתמצאים בסדר היום היהודי ובדפי הסידור", "סבב", allLevels,
        setOf(Subcategory.HALACHA)),
    OSEH_SHALOM("עושה שלום", "פוסעים וקדים כמו בסוף תפילת העמידה", "סבב", setOf(Difficulty.LITTLE, Difficulty.BIG),
        setOf(Subcategory.HALACHA)),
    HAND_WASHING("נטילת ידיים", "שופכים מים על יד ימין ועל יד שמאל לסירוגין", "סבב", setOf(Difficulty.BABY),
        setOf(Subcategory.HALACHA)),
    SHABBAT_HAVDALAH("שבת והבדלה", "עורכים את שולחן השבת ולומדים קידוש והבדלה", "סבב", allLevels,
        setOf(Subcategory.HALACHA), parashot = setOf(Parasha.YITRO, Parasha.VAETCHANAN)),
    SHABBAT_MELACHOT("מלאכות שבת", "מזהים את ל״ט המלאכות ולומדים איך שומרים שבת", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.HALACHA), parashot = setOf(Parasha.VAYAKHEL, Parasha.KI_TISA)),
    TERUMOT("תרומות ומעשרות", "מפרישים תרומות ומעשרות מפירות ארץ ישראל", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.HALACHA), parashot = setOf(Parasha.KORACH, Parasha.REEH, Parasha.KI_TAVO)),
    LULAV("נענוע ארבעת המינים", "מנענעים לשש הרוחות במנהג אשכנז ובמנהג ספרד", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.HALACHA), setOf(Occasion.SUKKOT), setOf(Parasha.EMOR)),
    HANUKKIAH("הדלקת חנוכייה", "מניחים ומדליקים את נרות החנוכה לפי ההלכה", "סבב", allLevels,
        setOf(Subcategory.HALACHA), setOf(Occasion.HANUKKAH), setOf(Parasha.MIKETZ)),
    SHOFAR("קול השופר", "תוקעים תשר״ת, תש״ת ותר״ת בנשימות ארוכות וקצרות", "סבב", allLevels,
        setOf(Subcategory.HALACHA), setOf(Occasion.HIGH_HOLIDAYS), setOf(Parasha.EMOR, Parasha.PINCHAS)),
    BEIN_ADAM("בין אדם לחברו", "מצוות של חסד, כבוד ודרך ארץ בחיי היום־יום", "סבב", allLevels,
        setOf(Subcategory.HALACHA), parashot = setOf(Parasha.KEDOSHIM, Parasha.KI_TETZE)),
    GENDER_NUMBERS("זכר, נקבה ושם המספר", "מתאימים תארים ומספרים בעברית תקנית", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.READING)),
    WORD_ROOTS("שורשים ומשפחות מילים", "מגלים את השורש המשותף, גזרות ושבעת הבניינים", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.READING)),
    PHONEMES("צליל פותח וסוגר", "מעלים תמונות לרכבת לפי הצליל הראשון והאחרון", "סבב", allLevels - Difficulty.TEEN,
        setOf(Subcategory.READING)),
    WEEKDAYS("ימי השבוע", "מסדרים את השבוע ויודעים מה בא קודם ואחרי", "סבב", setOf(Difficulty.BABY, Difficulty.LITTLE),
        setOf(Subcategory.TIME)),
    WEATHER("מזג אוויר ומדחום", "מתלבשים לפי מזג האוויר ומשנים אותו במדחום", "סבב", allLevels,
        setOf(Subcategory.PHYSICS)),
    MOON_PHASES("מופעי הירח", "עוקבים אחרי הירח לאורך החודש העברי", "סבב", allLevels,
        setOf(Subcategory.PHYSICS), parashot = setOf(Parasha.BO)),
    SHEKELS("שקלים ואגורות", "משלמים, פורטים ומחזירים עודף", "סבב", allLevels,
        setOf(Subcategory.ECONOMICS)),
    SMART_SHOPPING("צרכנות נבונה", "משווים מחירים, מבצעים ותקציב כמו מקצוענים", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.ECONOMICS)),
    CURRENCY("מט״ח", "מזהים מטבעות, קוראים שער חליפין וממירים סכומים", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.ECONOMICS)),
    DIGITAL_CLOCK("שעון דיגיטלי", "קוראים ומכוונים שעון ספרתי של 12 ו־24 שעות", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.TIME)),
    DIGITAL_DURATION("משך זמן · דיגיטלי", "מחשבים מתי מתחילים, מתי מסיימים וכמה זמן עבר", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.TIME)),
    ANALOG_DURATION("משך זמן · מחוגים", "רואים על השעון כמה זמן עבר ומתי מסיימים", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.TIME)),
    LENGTH_MEASURE("מדידת אורך", "מודדים בסרגל וגוזרים סרטים בדיוק באורך", "סבב", allLevels,
        setOf(Subcategory.MEASUREMENTS)),
    KITCHEN_MEASURE("מדידה במטבח", "מודדים נוזלים ומצרכים למתכון בכוס ובמשקל", "סבב", allLevels,
        setOf(Subcategory.MEASUREMENTS)),
    EMOTIONS("זיהוי רגשות", "מזהים רגשות לפי הבעת הפנים, שפת הגוף והמצב", "סבב", allLevels - Difficulty.TEEN,
        setOf(Subcategory.EMOTIONS)),
    RIVER_CROSSING("חציית הנהר", "מעבירים את כולם לגדה השנייה בשלום", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.PUZZLES)),
    TOWER_OF_HANOI("מגדלי האנוי", "מעבירים את הטבעות לעמוד היעד בלי להניח גדולה על קטנה", "סבב", allLevels,
        setOf(Subcategory.PUZZLES)),
    MAGIC_SQUARES("ריבועי קסם", "משלימים את הלוח כך שכל שורה, טור ואלכסון שווים", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.PUZZLES)),
    MATCHSTICKS("חידות מקלות", "מזיזים או מסירים מקלות כדי לתקן תרגיל או לבנות צורה", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.PUZZLES)),
    SYMMETRY("השלמת סימטריה", "משלימים את הצד החסר ומזהים צירי סימטריה", "סבב", allLevels,
        setOf(Subcategory.VISUAL_PERCEPTION)),
    RHYMES("חרוזים", "משחילים על חוט מילים שמתחרזות", "סבב", allLevels - Difficulty.TEEN,
        setOf(Subcategory.READING)),
    FACE_PARTS("איברי הפנים", "מצביעים על כל איבר בפנים לפי השם שנשמע", "סבב", setOf(Difficulty.BABY),
        setOf(Subcategory.ANATOMY)),
    DIRECTION_ODD("כיוון שונה", "מוצאים מי פונה לכיוון אחר מהשאר", "סבב", setOf(Difficulty.BABY, Difficulty.LITTLE),
        setOf(Subcategory.VISUAL_PERCEPTION)),
    CIPHER("כתב סתרים", "מפענחים אמרות מפרקי אבות שכתובות בחיות", "סבב", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.READING, Subcategory.PUZZLES)),
    CURSIVE_MATCH("דפוס וכתב יד", "מחברים בקו כל אות בדפוס לצורתה בכתב יד", "לוח", setOf(Difficulty.LITTLE),
        setOf(Subcategory.READING)),
    MAZE("מבוך", "מוצאים את הדרך מההתחלה אל היציאה בלי לחצות קירות", "לוח", allLevels,
        setOf(Subcategory.PUZZLES)),
    GYRO_MAZE("מבוך בג׳ירוסקופ", "מטים את המכשיר כדי לגלגל את הכדור דרך המבוך ליעד", "לוח", allLevels - Difficulty.BABY,
        setOf(Subcategory.PUZZLES)),
    CHESS("שחמט", "אוספים כוכבים, נותנים מט ומשחקים נגד המחשב", "לוח", allLevels - Difficulty.BABY,
        setOf(Subcategory.PUZZLES)),
    CHECKERS("דמקה", "אוכלים בשרשרת, מכתירים מלכה ומשחקים נגד המחשב", "לוח", allLevels - Difficulty.BABY,
        setOf(Subcategory.PUZZLES)),
    PEG_SOLITAIRE("מחשבת", "קופצים מעל גולות עד שתישאר גולה אחת בלבד", "לוח", allLevels - Difficulty.BABY,
        setOf(Subcategory.PUZZLES)),
    SUDOKU("סודוקו", "כל מספר פעם אחת בכל שורה, בכל טור ובכל ריבוע", "לוח", allLevels - Difficulty.BABY,
        setOf(Subcategory.PUZZLES)),
    LIGHT_SEQUENCE("אורות וצלילים", "זכרו את סדר ההבהובים ונגנו אותו בחזרה", "משחק", allLevels - Difficulty.BABY,
        setOf(Subcategory.MEMORY)),
    BLOCK_MODELS("בונים לפי דגם", "הרכיבו את הצורות בעזרת בלוקים צבעוניים", "דגם", allLevels - Difficulty.BABY,
        setOf(Subcategory.PUZZLES)),
    TANGRAM("טנגרם", "מלאו כל צללית בשבעת החלקים", "צללית", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.PUZZLES)),
    SLIDING_PICTURE("תמונות בתנועה", "החליקו את החלקים עד שהתמונה תושלם", "תמונה", allLevels - Difficulty.BABY,
        setOf(Subcategory.PUZZLES), pictureDates, pictureReadings),
    PARKING("יוצאים מהחניון", "פנו דרך למכונית האדומה", "לוח", allLevels - Difficulty.BABY,
        setOf(Subcategory.PUZZLES)),
    WAREHOUSE("ארגזים במחסן", "דחפו את הארגזים למקומות המסומנים", "מחסן", allLevels - Difficulty.BABY,
        setOf(Subcategory.PUZZLES)),
    COLOR_PATHS("שבילי צבע", "חברו את הזוגות ומלאו את הלוח", "לוח", allLevels - Difficulty.BABY,
        setOf(Subcategory.PUZZLES)),
    WORD_SEARCH("תפזורת", "מצאו את המילים המסתתרות בלוח", "לוח", allLevels - Difficulty.BABY,
        setOf(Subcategory.READING)),
    ARROW_CROSSWORD("תשחץ", "פתרו את ההגדרות ומלאו את המילים בכיוון החצים", "לוח", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.READING)),
    SUM_PYRAMID("פירמידת קסם", "השלימו מספרים בפירמידה בחיבור ובחיסור", "פירמידה", allLevels - Difficulty.BABY,
        setOf(Subcategory.ARITHMETIC)),
    MAGIC_TRIANGLE("משולש קסם", "סדרו מספרים כך שסכומי הצלעות יהיו שווים", "משולש", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.ARITHMETIC)),
    HAMAN("רעשן במגילה", "הקשיבו לקריאה והרעישו רק בהמן", "פסוק", allLevels,
        setOf(Subcategory.TANAKH, Subcategory.HALACHA), setOf(Occasion.ADAR)),
    SEA_LAND("ים יבשה", "הקשיבו וקפצו לצד הנכון", "סבב", allLevels,
        setOf(Subcategory.WORLD), parashot = setOf(Parasha.BERESHIT)),
    HEBREW_CALENDAR("לוח השנה", "מתמצאים בימים, בחודשים, במועדים ובלוח הלועזי", "סבב", allLevels - Difficulty.BABY,
        setOf(Subcategory.TIME)),
    LANG_DAILY("אנגלית בבית", "הקשיבו, מצאו את התמונה ואייתו את המילה", "תרגיל", allLevels - Difficulty.BABY,
        setOf(Subcategory.LANG_VOCABULARY, Subcategory.LANG_WRITING), studyLanguage = StudyLanguage.ENGLISH),
    LANG_TALK("שיחה באנגלית", "הרכיבו משפטים קצרים משיחות יום־יום", "משפט", setOf(Difficulty.BIG, Difficulty.TEEN),
        setOf(Subcategory.LANG_GRAMMAR, Subcategory.LANG_READING), studyLanguage = StudyLanguage.ENGLISH),
    LANG_TORAH("הפרשה באנגלית", "גלו מילים באנגלית באיורי הפרשה", "תרגיל", allLevels - Difficulty.BABY,
        setOf(Subcategory.LANG_VOCABULARY, Subcategory.LANG_READING), studyLanguage = StudyLanguage.ENGLISH),
    LANG_ROOM("החדר שלי באנגלית", "הקשיבו והניחו כל חפץ במקומו", "משימה", allLevels - Difficulty.BABY,
        setOf(Subcategory.LANG_VOCABULARY, Subcategory.LANG_GRAMMAR), studyLanguage = StudyLanguage.ENGLISH),
    LANG_STORY("סיפור באנגלית", "הקשיבו לסיפור וסדרו את התמונות", "פרק", allLevels - Difficulty.BABY,
        setOf(Subcategory.LANG_READING, Subcategory.LANG_VOCABULARY), studyLanguage = StudyLanguage.ENGLISH),
    LANG_SHOP("החנות שלי באנגלית", "הקשיבו ללקוחות והכינו את הסל", "לקוח", allLevels - Difficulty.BABY,
        setOf(Subcategory.LANG_VOCABULARY, Subcategory.LANG_GRAMMAR), studyLanguage = StudyLanguage.ENGLISH);

    private constructor(title: String, description: String, mode: ShelfMode, topic: Subcategory) :
        this(title, description, "שלב", mode.levels, setOf(topic), shelfMode = mode)

    val categories: Set<Category> = subcategories.map { it.category }.toSet()
    val series: GameSeries? get() = gameSeriesByGame[this]
}

enum class GameSeries(
    val title: String,
    val subtitle: String,
    val games: List<Game>,
) {
    SHELF_MATH("חשבון על המדף", "מכמויות ומספרים ועד חיבור, חיסור וכפל", listOf(Game.SHELF_NUMBERS, Game.SHELF_ADD, Game.SHELF_SUBTRACT, Game.SHELF_MULTIPLY)),
    FRACTIONS_JOURNEY("עולם השברים", "היכרות, פרוסות, סל רימונים והשוואה", listOf(Game.FRACTIONS, Game.SLICES, Game.BASKET, Game.SCALES)),
    ANGLES_SERIES("עולם הזוויות", "זיהוי זוויות, מעלות וזוויות בין ישרים", listOf(Game.ANGLES, Game.MARK_ANGLES)),
    NIQQUD_SERIES("מסלול הניקוד", "שמות הסימנים, כתיבה וניקוד מילים", listOf(Game.NIQQUD_NAMES, Game.NIQQUD_DRAW, Game.NIQQUD_WORDS)),
    READING_PATH("הבנת הנקרא", "מיחסי מילים והשלמת משפטים ועד קטעי קריאה", listOf(Game.WORD_RELATIONS, Game.COMPLETE_SENTENCE, Game.NEXT_SENTENCE, Game.PASSAGES)),
    VOCABULARY_SERIES("אוצר מילים ולשון", "הפכים, מילים נרדפות ויחיד, זוגי ורבים", listOf(Game.OPPOSITES, Game.SYNONYMS, Game.PLURALS)),
    TORAH_SCENES("תמונות מהתורה", "מציאת הבדלים ופרטים חבויים באיורים", listOf(Game.DIFFERENCE, Game.HIDDEN)),
    MITZVAH_OBJECTS("חפצי מצווה", "מזוזה, ציצית ותפילין בהלכה ובמעשה", listOf(Game.MEZUZAH, Game.TZITZIT, Game.TEFILLIN)),
    COLORS_SERIES("צבעים וגוונים", "זיהוי צבעים, מיון פירות וערבוב גוונים", listOf(Game.COLORS, Game.SHELF_COLORS, Game.MIX_COLORS)),
    LOGIC_SHAPES("חשיבה חזותית", "דגמים, תנועה, יחסים, לוחות, קיפולי נייר, סימטריה וכיוון שונה", listOf(Game.ODD_ONE, Game.SYMBOL_SERIES, Game.MOTION_PATTERNS, Game.PATTERN_PATCH, Game.SHAPE_ANALOGY, Game.VISUAL_MATRIX, Game.PAPER_FOLDING, Game.SYMMETRY, Game.DIRECTION_ODD)),
    BODY_SYSTEMS("מערכות הגוף", "שלד, דם, נשימה, עיכול ועצבים", listOf(Game.SKELETON, Game.CIRCULATION, Game.RESPIRATION, Game.DIGESTION, Game.NERVES)),
    MATTER_SERIES("חומר ומצבי צבירה", "מצבי צבירה, התכה ורתיחה ומגנטיות", listOf(Game.STATES, Game.TEMPERATURE, Game.MAGNETS)),
    LIVING_TAXONOMY("מיון עולם החי", "על־ממלכות, ממלכות, מערכות ומחלקות", listOf(Game.DOMAINS, Game.KINGDOMS, Game.PHYLA, Game.CLASSES)),
    BLESSINGS_SERIES("ברכות הנהנין ואחרונה", "מברכים לפני ואחרי האכילה והשתייה", listOf(Game.BLESSINGS, Game.AFTER_BLESSING)),
    KASHRUT_SERIES("כשרות והמטבח הכשר", "סימני כשרות בבעלי חיים והפרדת בשר וחלב", listOf(Game.KOSHER_SIGNS, Game.KOSHER_KITCHEN)),
    ANIMAL_WORLD("עולם בעלי החיים", "בתי החיות, בתי גידול ותזונה בטבע", listOf(Game.ANIMAL_HOMES, Game.ANIMAL_DIET)),
    DAILY_SAFETY("בטיחות בישראל", "זהירות בדרכים וחירום והצלה", listOf(Game.ROAD_SAFETY, Game.EMERGENCY)),
    SHABBAT_PRAYER("שבת ותפילה", "סדר התפילה והיום, שבת והבדלה ול״ט מלאכות", listOf(Game.PRAYER_ORDER, Game.SHABBAT_HAVDALAH, Game.SHABBAT_MELACHOT)),
    MITZVOT_LIFE("מצוות ודרך ארץ", "תרומות ומעשרות, הדלקת חנוכייה ובין אדם לחברו", listOf(Game.TERUMOT, Game.HANUKKIAH, Game.BEIN_ADAM)),
    HEBREW_GRAMMAR("לשון וצלילי העברית", "צליל פותח וסוגר, חרוזים, זכר ונקבה ושורשים", listOf(Game.PHONEMES, Game.RHYMES, Game.GENDER_NUMBERS, Game.WORD_ROOTS)),
    SKY_AND_WEATHER("שמים ומזג אוויר", "מזג אוויר ומדחום ומופעי הירח לאורך החודש", listOf(Game.WEATHER, Game.MOON_PHASES)),
    ECONOMY_SERIES("כלכלה וצרכנות", "שקלים ואגורות, צרכנות נבונה ומטבע חוץ", listOf(Game.SHEKELS, Game.SMART_SHOPPING, Game.CURRENCY)),
    ANALOG_CLOCK_SERIES("שעון מחוגים", "קריאת השעה, כיוון מחוגים וחישוב משך זמן", listOf(Game.CLOCK, Game.ANALOG_DURATION)),
    DIGITAL_CLOCK_SERIES("שעון דיגיטלי", "קריאה, פורמט 24 שעות וחישוב משך זמן", listOf(Game.DIGITAL_CLOCK, Game.DIGITAL_DURATION)),
    MEASUREMENTS_SERIES("מדידות ביום־יום", "מדידת אורך בסרגל ומדידת נפח ומשקל במטבח", listOf(Game.LENGTH_MEASURE, Game.KITCHEN_MEASURE)),
    CLASSIC_PUZZLES("חידות חשיבה קלאסיות", "מגדלי האנוי, חציית הנהר, ריבועי קסם וחידות מקלות", listOf(Game.TOWER_OF_HANOI, Game.RIVER_CROSSING, Game.MAGIC_SQUARES, Game.MATCHSTICKS)),
    MAZE_SERIES("עולם המבוכים", "מבוך קלאסי ומבוך בגלגול כדור בהטיה", listOf(Game.MAZE, Game.GYRO_MAZE)),
    BOARD_GAMES("משחקי לוח", "שחמט, דמקה, מחשבת וסודוקו", listOf(Game.CHESS, Game.CHECKERS, Game.PEG_SOLITAIRE, Game.SUDOKU));
}

private val gameSeriesByGame: Map<Game, GameSeries> by lazy {
    buildMap {
        for (series in GameSeries.entries) {
            for (game in series.games) put(game, series)
        }
    }
}

internal sealed class LibraryItem {
    abstract val label: String
    data class Single(val game: Game) : LibraryItem() {
        override val label get() = game.title
    }
    data class SeriesGroup(val series: GameSeries, val games: List<Game>) : LibraryItem() {
        override val label get() = series.title
    }
}

/** Collapse a row's eligible games into Series (2+), standalone Single (1), or omit (0). */
internal fun groupRowItems(games: List<Game>): List<LibraryItem> {
    val allowed = games.toSet()
    val seen = mutableSetOf<GameSeries>()
    return buildList {
        for (game in games) {
            val series = game.series
            if (series == null) {
                add(LibraryItem.Single(game))
            } else if (seen.add(series)) {
                val matching = series.games.filter { it in allowed }
                when (matching.size) {
                    0 -> Unit
                    1 -> add(LibraryItem.Single(matching.single()))
                    else -> add(LibraryItem.SeriesGroup(series, matching))
                }
            }
        }
    }
}

/** Games offered by a review build (-PreviewGames), or null to offer the whole catalog. */
internal fun parseReviewGames(names: String): Set<Game>? =
    names.split(',').map { it.trim() }.filter { it.isNotEmpty() }.map(Game::valueOf).toSet().ifEmpty { null }

internal val reviewGames: Set<Game>? = parseReviewGames(BuildConfig.REVIEW_GAMES)

internal data class GameFilter(
    val seasonal: Boolean = false,
    val selected: Boolean = false, // Ages and calendar stay active when categories are off.
    val subcategories: Set<Subcategory> = emptySet(),
    val age: Difficulty? = null,
    val languages: LanguageSelection = LanguageSelection(),
) : Serializable {
    fun levelsFor(game: Game): Set<Difficulty> =
        if (age == null) game.levels else setOfNotNull(age.takeIf { it in game.levels })

    fun games(today: HebrewDay, review: Set<Game>? = reviewGames): List<Game> = Game.entries.filter { game ->
        (review == null || game in review) && (!seasonal || game.dates.any { today in it } || game.parashot.any { it in today.parashot }) &&
            (!selected || subcategories.isEmpty() || game.subcategories.any { it in subcategories }) &&
            (game.studyLanguage == null || game.studyLanguage in languages) &&
            levelsFor(game).isNotEmpty()
    }

    /** Group the filtered catalog for display. Random selection uses the original list once per game. */
    fun sections(games: List<Game>): Map<Category, Map<Subcategory, List<Game>>> =
        Category.entries.associateWith { category ->
            category.subcategories
                .filter { !selected || subcategories.isEmpty() || it in subcategories }
                .associateWith { row -> games.filter { row in it.subcategories } }
                .filterValues { it.isNotEmpty() }
        }.filterValues { it.isNotEmpty() }

    /** Apply Series grouping to every populated row (0 -> omitted, 1 -> single card, 2+ -> series). */
    fun rowItems(games: List<Game>): Map<Category, Map<Subcategory, List<LibraryItem>>> =
        sections(games).mapValues { (_, rows) ->
            rows.mapValues { (_, items) -> groupRowItems(items) }
        }
}
