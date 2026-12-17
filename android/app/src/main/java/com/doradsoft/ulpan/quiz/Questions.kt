package com.doradsoft.ulpan.quiz

data class Question(
    val quote: String,
    val source: String,
    val prompt: String,
    val answer: String,
    val alternatives: List<String>,
    val explanation: String,
)

val questions = listOf(
    Question(
        quote = "וַתָּבֹא אֵלָיו הַיּוֹנָה לְעֵת עֶרֶב וְהִנֵּה עֲלֵה זַיִת טָרָף בְּפִיהָ",
        source = "בראשית ח׳, י״א",
        prompt = "מה הביאה היונה לנח בפיה?",
        answer = "עלה זית",
        alternatives = listOf("גרגר חיטה", "ענף דקל", "פרי תאנה"),
        explanation = "היונה חזרה עם עלה זית. כך ידע נח שהמים ירדו.",
    ),
    Question(
        quote = "אֵיזֶהוּ חָכָם? הַלּוֹמֵד מִכָּל אָדָם",
        source = "משנה, אבות ד׳, א׳",
        prompt = "ממי לומד החכם לפי בן זומא?",
        answer = "מכל אדם",
        alternatives = listOf("רק מרבו", "רק מחבריו", "רק מזקנים"),
        explanation = "המילה ״מכל״ מלמדת שגם מפי ילד אפשר ללמוד דבר חדש.",
    ),
    Question(
        quote = "וַיַּעֲבֹד יַעֲקֹב בְּרָחֵל שֶׁבַע שָׁנִים",
        source = "בראשית כ״ט, כ׳",
        prompt = "אחרי שלוש שנות עבודה, כמה שנים נותרו ליעקב מתוך השבע?",
        answer = "4",
        alternatives = listOf("3", "5", "10"),
        explanation = "משבע השנים מחסרים את שלוש השנים שעברו. נותרו ארבע שנים.",
    ),
    Question(
        quote = "אִם אֵין קֶמַח, אֵין תּוֹרָה",
        source = "משנה, אבות ג׳, י״ז",
        prompt = "באיזו אות מסתיימת המילה קֶמַח?",
        answer = "ח",
        alternatives = listOf("כ", "ך", "ה"),
        explanation = "במילה קֶמַח שומעים בסוף צליל כמו במילה מֶלַח. שתיהן מסתיימות בחי״ת.",
    ),
    Question(
        quote = "כִּי אִם יִפֹּלוּ הָאֶחָד יָקִים אֶת חֲבֵרוֹ",
        source = "קהלת ד׳, י׳",
        prompt = "מה היתרון של הליכה בשניים לפי הפסוק?",
        answer = "עזרה הדדית",
        alternatives = listOf("דרך קצרה", "הליכה מהירה", "מניעת נפילות"),
        explanation = "גם כשצועדים יחד אפשר ליפול, אבל אז יש מי שיושיט יד.",
    ),
    Question(
        quote = "וְלֹא יִפְחֲתוּ לוֹ מֵאַרְבַּע כּוֹסוֹת שֶׁל יַיִן",
        source = "משנה, פסחים י׳, א׳",
        prompt = "בליל הסדר מוזגים ארבע כוסות לכל סועד. כמה כוסות מוזגים לחמישה סועדים?",
        answer = "20",
        alternatives = listOf("9", "16", "25"),
        explanation = "סופרים ארבע כוסות חמש פעמים ומגיעים לעשרים כוסות.",
    ),
)
