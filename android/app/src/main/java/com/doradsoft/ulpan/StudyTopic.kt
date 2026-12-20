package com.doradsoft.ulpan

import android.icu.util.HebrewCalendar
import com.doradsoft.ulpan.Parasha.*

/** One source for both games. The counted item is plural and its picture represents one unit. */
internal data class StudyTopic(val source: String, val words: List<String>, val item: String, val symbol: String)

/** Festivals can replace the weekly reading, or coincide with one or both parts of a double portion. */
internal fun studyTopics(today: HebrewDay): List<StudyTopic> = buildList {
    for (occasion in Occasion.entries) if (today in occasion) add(occasion.topic(today))
    for (portion in today.parashot) add(portion.topic())
    if (isEmpty()) {
        // A date supplied without its weekly reading can still use the seven species (Deut 8:8).
        add(topic("שבעת המינים", "🍇", "אשכולות ענבים", "עץ זית גפן דבש חיטה שעורה ענבים תאנים רימונים תמרים"))
    }
}

// Everyday unpointed spelling, with five short and five longer words to choose from at each source.
private fun topic(source: String, symbol: String, item: String, vocabulary: String) =
    StudyTopic(source, vocabulary.split(' '), item, symbol)

private fun Occasion.topic(today: HebrewDay): StudyTopic = when (this) {
    Occasion.HIGH_HOLIDAYS -> if (today.month == HebrewCalendar.TISHRI && today.day > 2) {
        topic("עשרת ימי תשובה", "📖", "מחזורים", "לב טוב צום חסד יום תשובה סליחה תפילה כיפורים מחזורים")
    } else {
        topic(label, "🍎", "תפוחים", "לב שנה דבש מלך שופר תפוחים רימונים תשובה סליחות תרועה")
    }
    Occasion.SUKKOT -> topic(label, "🌴", "דקלים", "חג צל הדס סכך סוכה לולבים אתרוג ערבות דקלים אורחים")
    Occasion.SIMCHAT_TORAH -> topic(label, "📜", "ספרי תורה", "חג עם ספר שמחה תורה הקפות דגלים ריקודים קריאה בראשית")
    Occasion.HANUKKAH -> topic(label, "🕯️", "נרות", "נס נר אור שמן פך חנוכייה סביבון לביבות מכבים סופגניות")
    Occasion.TEVET -> topic(label, "🏠", "בתים", "צום יום עיר בית טבת ירושלים חומות תפילה זיכרון שערים")
    Occasion.ADAR -> topic("פורים", "🎁", "מתנות", "חג נס מלך כתר אסתר פורים מגילה מתנות תחפושות מרדכי")
    Occasion.PESACH -> topic(label, "🥤", "כוסות", "חג בן מצה סדר מרור כוסות קושיות מצרים חירות אפיקומן")
    Occasion.JERUSALEM_DAY -> topic(label, "🦁", "אריות", "הר עיר שער דגל כותל ירושלים חומות אריות רחובות שבילים")
    Occasion.SHAVUOT -> topic(label, "🌾", "שיבולים", "הר סל רות חלב תורה שיבולים ביכורים מגילה דיברות חיטים")
    Occasion.THREE_WEEKS -> topic(label, "🏠", "בתים", "הר בית עיר צום מקדש זיכרון ירושלים תפילות בניין חומות")
}

// The verse alongside each portion identifies the object used in the illustrated sums.
private fun Parasha.topic(): StudyTopic {
    fun portion(symbol: String, item: String, vocabulary: String) = topic("פרשת $label", symbol, item, vocabulary)
    return when (this) {
        // בראשית
        BERESHIT -> portion("⭐", "כוכבים", "ים יום אור עץ אדם שמיים כוכבים מאורות תנינים בראשית") // Gen 1:16
        NOACH -> portion("🕊️", "יונים", "נח זית קשת תיבה מבול יונים גשמים ציפורים עננים משפחות") // Gen 8:8
        LECH_LECHA -> portion("🐪", "גמלים", "אב הר לוט ארץ ברית גמלים מצרים הבטחה כוכבים אברהם") // Gen 12:16
        VAYERA -> portion("🐏", "אילים", "בן עץ איל מים באר אורחים מלאכים הבטחה אברהם אבימלך") // Gen 22:13
        CHAYEI_SARA -> portion("🐪", "גמלים", "כד מים באר שדה כלה גמלים צמידים מתנות תכשיטים מכפלה") // Gen 24:10
        TOLDOT -> portion("🐐", "גדיים", "אח עשו ציד באר נזיד עדשים תאומים ברכות גדיים מטעמים") // Gen 27:9
        VAYETZEI -> portion("🐑", "כבשים", "אבן רחל לאה חלום סולם מלאכים כבשים רועים משפחה עדרים") // Gen 30:40
        VAYISHLACH -> portion("🐄", "פרות", "אח עשו צאן דרך מנחה מלאכים מחנות ישראל מתנות גמלים") // Gen 32:16
        VAYESHEV -> portion("⭐", "כוכבים", "אח בור ירח שמש חלום כוכבים כתונת אלומות מצרים חלומות") // Gen 37:9
        MIKETZ -> portion("🐄", "פרות", "שק רעב פרה יוסף חלום שיבולים תבואה מצרים אוצרות חלומות") // Gen 41:2
        VAYIGASH -> portion("🐎", "סוסים", "אב אח מלך גושן יוסף בנימין עגלות סוסים מצרים משפחה") // Gen 47:17
        VAYECHI -> portion("🦁", "אריות", "בן אב דג זאב אריה אפרים שבטים ברכות בכורה אריות") // Gen 49:9

        // שמות
        SHEMOT -> portion("🐑", "כבשים", "אש מים סנה צאן תיבה מצרים עבדים מושיע תינוק מיילדות") // Ex 3:1
        VAERA -> portion("🐸", "צפרדעים", "דם ברד מים מטה מלך צפרדעים חרטומים מצרים כינים תנינים") // Ex 8:2
        BO -> portion("🐑", "כבשים", "שה חג אור מצה לילה מצרים בכורות משקוף יציאה משפחות") // Ex 12:5
        BESHALACH -> portion("🌴", "דקלים", "ים מן טל סלע שירה מעיינות תמרים עמודים מרכבות תופים") // Ex 15:27
        YITRO -> portion("🦅", "נשרים", "הר אש עשן קול שופר דיברות ברקים נשרים עננים קולות") // Ex 19:4
        MISHPATIM -> portion("🐂", "שוורים", "אש שור בור שדה כסף משפטים שוורים חמורים שומרים הלוואה") // Ex 21:28
        TERUMAH -> portion("🌸", "פרחים", "עץ בד זהב כסף עור תרומה פרחים מנורה שולחן כרובים") // Ex 25:31
        TETZAVEH -> portion("💎", "אבני חן", "נר שמן זהב בגד אפוד אבנים פעמונים רימונים כוהנים כתונת") // Ex 28:17
        KI_TISA -> portion("🌾", "שיבולים", "הר ענן עגל שקל שבת לוחות מחצית קטורת ביכורים שיבולים") // Ex 34:22
        VAYAKHEL -> portion("💍", "טבעות", "לב אש זהב כסף שבת טבעות מלאכה מתנות תרומה יריעות") // Ex 35:22
        PEKUDEI -> portion("💎", "אבני חן", "אש ענן זהב כסף עמוד חשבון אבנים מנורה פרוכת מסעות") // Ex 39:10

        // ויקרא
        VAYIKRA -> portion("🕊️", "יונים", "אש עוף שמן מלח סולת יונים כבשים מנחות קורבן בהמות") // Lev 1:14
        TZAV -> portion("🍞", "כיכרות לחם", "אש לחם מצה שמן תודה כוהנים שלמים קורבן רקיקים לחמים") // Lev 7:13
        SHEMINI -> portion("🐟", "דגים", "ים דג עוף כנף טהור סנפיר קשקשת בהמות שרצים כנפיים") // Lev 11:9
        TAZRIA -> portion("🕊️", "יונים", "בן בת עור בגד צמר יונים נגעים תינוק כוהנים סימנים") // Lev 12:6
        METZORA -> portion("🐦", "ציפורים", "עץ בית אבן ארז מים ציפורים אבנים בגדים כוהנים מעיין") // Lev 14:4
        ACHAREI_MOT -> portion("🐐", "שעירים", "יום בד ענן זהב גורל שעירים בגדים גורלות קטורת כיפורים") // Lev 16:5
        KEDOSHIM -> portion("🍇", "אשכולות ענבים", "גר רע זקן כרם לקט עניים ענבים פירות מאזניים מכשול") // Lev 19:10
        EMOR -> portion("🍞", "חלות", "נר חג שמן סוכה לולב מנורה שבועות מועדים סוכות ביכורים") // Lev 24:5
        BEHAR -> portion("🍇", "אשכולות ענבים", "הר שדה כרם שנה יובל כרמים שמיטה עבדים מנוחה חמישים") // Lev 25:5
        BECHUKOTAI -> portion("🌳", "עצים", "עץ פרי גשם שדה ארץ ברכות יבולים תבואה מצוות חוקים") // Lev 26:4

        // במדבר
        BAMIDBAR -> portion("🚩", "דגלים", "אב שם דגל צבא איש במדבר דגלים משפחות שבטים מחנות") // Num 2:2
        NASO -> portion("🐂", "שוורים", "נדר גפן שיער ברכה שלום נשיאים עגלות ענבים מתנות שוורים") // Num 7:3
        BEHAALOTCHA -> portion("🍉", "אבטיחים", "מן נר אש ענן לילה אבטיחים מנורה חצוצרות מחנות מסעות") // Num 11:5
        SHLACH -> portion("🍇", "אשכולות ענבים", "עץ פרי גפן ענק ארץ ענבים אשכול מרגלים רימונים תאנים") // Num 13:23
        KORACH -> portion("🌸", "פרחים", "אש לוי מטה שקד מלח שקדים פרחים מחתות קטורת כהונה") // Num 17:23
        CHUKAT -> portion("🐍", "נחשים", "פרה סלע מים באר נחש נחשים נחושת אדומה טמאים מחנות") // Num 21:6
        BALAK -> portion("⛺", "אוהלים", "הר מלך דרך אתון בלק ברכות אוהלים מחנות שבטים גבעות") // Num 24:5
        PINCHAS -> portion("🐑", "כבשים", "חג יום שבת כבש מפקד משפחות קורבנות מועדים נחלות כבשים") // Num 28:3
        MATOT -> portion("💍", "טבעות", "גד נדר זהב צאן מקנה טבעות צמידים הבטחה שבטים גדרות") // Num 31:50
        MASEI -> portion("🌴", "דקלים", "הר ים ארץ נחל גבול מסעות חניות מחנות תמרים מעיינות") // Num 33:9

        // דברים
        DEVARIM -> portion("⭐", "כוכבים", "עם הר ארץ דרך עיר כוכבים שופטים דברים ירושה מרגלים") // Deut 1:10
        VAETCHANAN -> portion("🏠", "בתים", "לב אש קול בית שער תפילין מזוזות דיברות לימוד לוחות") // Deut 6:11
        EIKEV -> portion("🍇", "אשכולות ענבים", "זית דבש גפן חיטה מים שעורה תאנים רימונים ענבים מעיינות") // Deut 8:8
        REEH -> portion("🦌", "צבאים", "הר חג צבי ארץ ברכה איילים צבאים מעשרות בכורות מתנות") // Deut 14:5
        SHOFTIM -> portion("🐎", "סוסים", "עץ מלך עיר שער צדק שופטים שוטרים סוסים נביאים משפטים") // Deut 17:16
        KI_TETZE -> portion("🥚", "ביצים", "קן אם גג שדה צאן ביצים אפרוחים שיבולים אבידות ענבים") // Deut 22:6
        KI_TAVO -> portion("🍇", "אשכולות ענבים", "סל פרי טנא חלב דבש ביכורים פירות ברכות אבנים מעשרות") // Deut 26:2, Bikkurim 3:1
        NITZAVIM -> portion("🌳", "עצים", "לב ים עם מים ברית ניצבים שמיים תשובה בחירה חוטבים") // Deut 29:10
        VAYELECH -> portion("📜", "ספרי תורה", "טף עם חג ספר קול כוהנים סוכות זקנים מצוות ילדים") // Deut 31:24
        HAAZINU -> portion("🦅", "נשרים", "טל צור גשם דבש שמן שמיים נשרים כנפיים גוזלים ענבים") // Deut 32:11
        VEZOT_HABERACHA -> portion("🦁", "אריות", "דן הר ארץ שמש ברכה שבטים מורשה יריחו נפתלי יהודה") // Deut 33:22
    }
}
