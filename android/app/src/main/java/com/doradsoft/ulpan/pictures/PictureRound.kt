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
    val caption: String? = null,
    val description: String = story,
) {
    EDEN(R.drawable.bereshit_2, "ארבעת הנהרות · בראשית ב׳, י׳–י״ד",
        emptySet(), setOf(Parasha.BERESHIT), chapter2,
        caption = "וְנָהָר֙ יֹצֵ֣א מֵעֵ֔דֶן לְהַשְׁק֖וֹת אֶת־הַגָּ֑ן וּמִשָּׁם֙ יִפָּרֵ֔ד וְהָיָ֖ה לְאַרְבָּעָ֥ה רָאשִֽׁים׃",
        description = "נהר יוצא מעדן להשקות את הגן ונפרד לארבעה ראשים"),
    RAINBOW(R.drawable.bereshit_9, "הקשת בענן · בראשית ט׳, י״ג",
        emptySet(), setOf(Parasha.NOACH), chapter9,
        caption = "אֶת־קַשְׁתִּ֕י נָתַ֖תִּי בֶּֽעָנָ֑ן",
        description = "קשת בענן מעל הרים, נהר ועמק ירוק באור השמש"),
    SHEPHERDS(R.drawable.bereshit_13, "רועי אברם ורועי לוט · בראשית י״ג, ז׳",
        emptySet(), setOf(Parasha.LECH_LECHA), chapter13,
        caption = "וַֽיְהִי־רִ֗יב בֵּ֚ין רֹעֵ֣י מִקְנֵֽה־אַבְרָ֔ם וּבֵ֖ין רֹעֵ֣י מִקְנֵה־ל֑וֹט",
        description = "רועי אברם ורועי לוט מתווכחים בין טרסות אבן, לצד עדרי צאן"),
    WELL(R.drawable.bereshit_21, "שבע הכבשות בבאר שבע · בראשית כ״א, כ״ח–ל׳",
        emptySet(), setOf(Parasha.VAYERA), chapter21,
        caption = "וַיַּצֵּ֣ב אַבְרָהָ֗ם אֶת־שֶׁ֛בַע כִּבְשֹׂ֥ת הַצֹּ֖אן... בַּעֲבוּר֙ תִּֽהְיֶה־לִּ֣י לְעֵדָ֔ה כִּ֥י חָפַ֖רְתִּי אֶת־הַבְּאֵ֥ר",
        description = "שבע כבשות עומדות ליד באר בנוף מדברי"),
    CAMELS(R.drawable.bereshit_24, "עשרת הגמלים של עבד אברהם · בראשית כ״ד, י׳",
        emptySet(), setOf(Parasha.CHAYEI_SARA), chapter24,
        caption = "כָּל טוּב אֲדוֹנָיו בְּיָדוֹ מַשָּׂא עֲשָׂרָה גְּמַלִּים (רמב\"ן)",
        description = "עשרה גמלים נושאים מטען בשיירה בנוף מדברי"),
    STEW(R.drawable.bereshit_25, "לחם ונזיד עדשים · בראשית כ״ה, ל״ד",
        emptySet(), setOf(Parasha.TOLDOT), chapter25,
        caption = "לֶ֚חֶם וּנְזִ֣יד עֲדָשִׁ֔ים",
        description = "קערת נזיד עדשים ולחם שטוח על שולחן בתוך אוהל"),
    FLOCKS(R.drawable.bereshit_29, "שלושה עדרי צאן על הבאר · בראשית כ״ט, ב׳",
        emptySet(), setOf(Parasha.VAYETZEI), chapter29,
        caption = "שְׁלֹשָׁ֤ה עֶדְרֵי־צֹאן֙ רֹבְצִ֣ים... מִן־הַבְּאֵ֣ר הַהִ֔וא יַשְׁק֖וּ הָעֲדָרִ֑ים וְהָאֶ֥בֶן גְּדֹלָ֖ה עַל־פִּ֥י הַבְּאֵֽר׃",
        description = "שלושה עדרי צאן סביב באר, רועים מזיזים אבן גדולה ומשקים את הצאן"),
    SHELTERS(R.drawable.bereshit_33, "יעקב בונה סוכות למקנה · בראשית ל״ג, י״ז",
        emptySet(), setOf(Parasha.VAYISHLACH), chapter33,
        caption = "וּלְמִקְנֵ֙הוּ֙ עָשָׂ֣ה סֻכֹּ֔ת",
        description = "סוכות מעץ וענפים לבקר ולצאן בחצר משק בעמק"),
    SHEAVES(R.drawable.bereshit_37, "חלום האלומות של יוסף · בראשית ל״ז, ז׳",
        emptySet(), setOf(Parasha.VAYESHEV), chapter37,
        caption = "וְ֠הִנֵּה אֲנַ֜חְנוּ מְאַלְּמִ֤ים אֲלֻמִּים֙ בְּת֣וֹךְ הַשָּׂדֶ֔ה וְהִנֵּ֛ה קָ֥מָה אֲלֻמָּתִ֖י וְגַם־נִצָּ֑בָה וְהִנֵּ֤ה תְסֻבֶּ֙ינָה֙ אֲלֻמֹּ֣תֵיכֶ֔ם וַתִּֽשְׁתַּחֲוֶ֖יןָ לַאֲלֻמָּתִֽי׃",
        description = "אלומת שיבולים זקופה בשדה, וסביבה אלומות כפופות"),
    COWS(R.drawable.bereshit_41, "חלום פרעה על היאור · בראשית מ״א, ג׳",
        emptySet(), setOf(Parasha.MIKETZ), chapter41,
        caption = "וַֽתַּעֲמֹ֛דְנָה אֵ֥צֶל הַפָּר֖וֹת עַל־שְׂפַ֥ת הַיְאֹֽר׃",
        description = "פרות בריאות ופרות רזות על גדת הנילוס, וברקע מבנים מצריים"),
    GIFTS(R.drawable.bereshit_45, "יוסף שולח לאביו מטוב מצרים · בראשית מ״ה, כ״ג",
        emptySet(), setOf(Parasha.VAYIGASH), chapter45,
        caption = "עֲשָׂרָ֣ה חֲמֹרִ֔ים נֹשְׂאִ֖ים מִטּ֣וּב מִצְרָ֑יִם וְעֶ֣שֶׂר אֲתֹנֹ֡ת נֹֽ֠שְׂאֹת בָּ֣ר וָלֶ֧חֶם וּמָז֛וֹן",
        description = "שתי שורות חמורים עמוסים במזון ובכלים לצד הנילוס"),
    DOE(R.drawable.bereshit_49, "נפתלי אילה שלוחה · בראשית מ״ט, כ״א",
        emptySet(), setOf(Parasha.VAYECHI), chapter49,
        caption = "נַפְתָּלִ֖י אַיָּלָ֣ה שְׁלֻחָ֑ה הַנֹּתֵ֖ן אִמְרֵי־שָֽׁפֶר׃ רמב\"ן: כִּי הָאַיָּלוֹת שֶׁנּוֹלְדוּ בְּאֶרֶץ... הַצָּפוֹן יְגַדְּלוּ אוֹתָן בְּהֵיכְלֵי... הַנֶּגֶב, וְיִקְשְׁרוּ כְּתַב הַבְּשׂוֹרָה בְּקַרְנֶיהָ וְ...תָּרוּץ מַהֵר וְתָשׁוּב לִמְעוֹנָהּ",
        description = "איילה רצה עם מגילה קשורה לראשה, וברקע הרים וארמונות"),
    SIX_BABIES(R.drawable.shemot_1, "ריבוי בני ישראל במצרים · שמות א׳, ז׳",
        emptySet(), setOf(Parasha.SHEMOT), shemot1Details,
        caption = "וּבְנֵ֣י יִשְׂרָאֵ֗ל פָּר֧וּ וַֽיִּשְׁרְצ֛וּ - שהיו יולדות ששה בכרס אחד (רש\"י)",
        description = "אם עברייה מחזיקה שישה תינוקות מחייכים בזרועותיה, וברקע משפחות ודקלים במצרים"),
    MOSES_BASKET(R.drawable.shemot_2, "תיבת משה בין קני הסוף · שמות ב׳, ה׳",
        emptySet(), setOf(Parasha.SHEMOT), shemot2Details,
        caption = "וַתֵּ֤רֶא אֶת־הַתֵּבָה֙ בְּת֣וֹךְ הַסּ֔וּף וַתִּשְׁלַ֥ח אֶת־אֲמָתָ֖הּ וַתִּקָּחֶֽהָ. רש\"י: \"את ידה, שנשתרבבה אמתה אמות הרבה\".",
        description = "זרועה של בת פרעה מתארכת מעל מי היאור ומגיעה אל תיבת משה בין קני הסוף"),
    BURNING_BUSH(R.drawable.shemot_3, "הסנה הבוער · שמות ג׳, ב׳",
        emptySet(), setOf(Parasha.SHEMOT), shemot3Details,
        caption = "וְהִנֵּ֤ה הַסְּנֶה֙ בֹּעֵ֣ר בָּאֵ֔שׁ וְהַסְּנֶ֖ה אֵינֶ֥נּוּ אֻכָּֽל. \"האש של מַעְלָה... ושורפת ואינה אוכלת והיא שחורה\" (שמות רבה ב ה)",
        description = "להבות שחורות ששוליהן מוארים עולות מבין הענפים הקדמיים ומתוך לב הסנה במדבר סיני. העלים נשארים ירוקים ושלמים."),
    STAFF_SNAKE(R.drawable.shemot_4, "מטה משה נהפך לנחש · שמות ד׳, ג׳",
        emptySet(), setOf(Parasha.SHEMOT), shemot4Details,
        caption = "וַיַּשְׁלִיכֵ֥הוּ אַ֖רְצָה וַיְהִ֣י לְנָחָ֑שׁ",
        description = "מטה משה מוטל על חול המדבר, ומרקם העץ שלו מתחלף בקשקשי נחש המרים את ראשו"),
    STRAW(R.drawable.shemot_5, "מקוששים קש לתבן · שמות ה׳, י״ב",
        setOf(Occasion.PESACH), setOf(Parasha.SHEMOT), shemot5Details,
        caption = "וַיָּ֥פֶץ הָעָ֖ם בְּכָל־אֶ֣רֶץ מִצְרָ֑יִם לְקֹשֵׁ֥שׁ קַ֖שׁ לַתֶּֽבֶן.",
        description = "בני ישראל מקוששים קש בשדות מצרים, וברקע עבדים ממלאים תבניות עץ בבוץ ומניחים את הלבנים לייבוש בשמש"),
    BRICKMAKERS(R.drawable.shemot_6, "קוצר רוח ועבודה קשה · שמות ו׳, ט׳",
        setOf(Occasion.PESACH), setOf(Parasha.VAERA), shemot6Details,
        caption = "מִקֹּ֣צֶר ר֔וּחַ וּמֵעֲבֹדָ֖ה קָשָֽׁה.",
        description = "בני ישראל מותשים מעבודת הפרך במצרים. אחד יושב וראשו בידו, אחר כורע בטיט ליד תבנית לבנים, ומאחוריהם פועל כפוף תחת סל כבד."),
    WATER_SEARCH(R.drawable.shemot_7, "חיפוש מים במכת דם · שמות ז׳, כ״ד",
        setOf(Occasion.PESACH), setOf(Parasha.VAERA), shemot7Details,
        caption = "וַיַּחְפְּר֧וּ כָל־מִצְרַ֛יִם סְבִיבֹ֥ת הַיְאֹ֖ר מַ֣יִם לִשְׁתּ֑וֹת",
        description = "מצרים חופרים בורות בידיים ובמעדר לאורך גדת היאור האדום בחיפוש אחר מי שתייה. כד חרס ריק מוטל לצד הבור הקרוב."),
    WILD_BEASTS(R.drawable.shemot_8, "מכת ערוב בבית פרעה · שמות ח׳, כ׳",
        setOf(Occasion.PESACH), setOf(Parasha.VAERA), shemot8Details,
        caption = "וַיָּבֹא֙ עָרֹ֣ב כָּבֵ֔ד בֵּ֥יתָה פַרְעֹ֖ה. רש\"י: כל מיני חיות רעות ונחשים ועקרבים בערבוביא",
        description = "אריה ונמר פורצים לארמון פרעה ובעקבותיהם דוב ולביאות. נחש ועקרב זוחלים על הרצפה לצד סל פירות שנשפך."),
    HAIL(R.drawable.shemot_9, "אש בתוך הברד · שמות ט׳, כ״ד–כ״ה",
        setOf(Occasion.PESACH), setOf(Parasha.VAERA), shemot9Details,
        caption = "וַיְהִ֣י בָרָ֔ד וְאֵ֕שׁ מִתְלַקַּ֖חַת בְּת֣וֹךְ הַבָּרָ֑ד... וְאֶת־כָּל־עֵ֥ץ הַשָּׂדֶ֖ה שִׁבֵּֽר.",
        description = "אבני ברד גדולות ובתוכן להבות אש נופלות על שדות מצרים. אחת מהן פוגעת בענף עבה ושוברת אותו, וברקע עץ שבור על גדת היאור."),
    LOCUSTS(R.drawable.shemot_10, "מכת ארבה · שמות י׳, ט״ו",
        setOf(Occasion.PESACH), setOf(Parasha.BO), shemot10Details,
        caption = "וַתֶּחְשַׁ֣ךְ הָאָרֶץ֒ וַיֹּ֜אכַל אֶת־כָּל־עֵ֣שֶׂב הָאָ֗רֶץ וְאֵת֙ כָּל־פְּרִ֣י הָעֵ֔ץ",
        description = "נחיל ארבה מסתיר את השמש מעל שדות מצרים. בחזית חגבים מכרסמים תאנה על הענף ואוכלים את העשב שנותר אחרי הברד."),
    VESSELS(R.drawable.shemot_11, "כלי כסף וכלי זהב · שמות י״א, ב׳",
        setOf(Occasion.PESACH), setOf(Parasha.BO), shemot11Details,
        caption = "וְיִשְׁאֲל֞וּ אִ֣ישׁ ׀ מֵאֵ֣ת רֵעֵ֗הוּ וְאִשָּׁה֙ מֵאֵ֣ת רְעוּתָ֔הּ כְּלֵי־כֶ֖סֶף וּכְלֵ֥י זָהָֽב.",
        description = "בפתח בית במצרים, מצרי מוסר קערת כסף לאיש מבני ישראל ומצרייה מגישה כד זהב לאישה מבנות ישראל."),
    MATZOT(R.drawable.shemot_12, "אפיית המצות ביציאת מצרים · שמות י״ב, ל״ט",
        setOf(Occasion.PESACH), setOf(Parasha.BO), shemot12Details,
        caption = "וַיֹּאפ֨וּ אֶת־הַבָּצֵ֜ק... עֻגֹ֥ת מַצּ֖וֹת",
        description = "בחנייה בסוכות ידיים משטחות בצק לעיגול דק על לוח עץ. לצד הלוח יד מרימה ברחת עץ מצה שנאפתה על גחלים."),
    PILLARS(R.drawable.shemot_13, "עמוד הענן ועמוד האש · שמות י״ג, כ״א–כ״ב",
        setOf(Occasion.PESACH), setOf(Parasha.BESHALACH), shemot13Details,
        caption = "לֹֽא־יָמִ֞ישׁ עַמּ֤וּד הֶֽעָנָן֙ יוֹמָ֔ם וְעַמּ֥וּד הָאֵ֖שׁ לָ֑יְלָה לִפְנֵ֖י הָעָֽם. רש\"י: שעד שלא ישקע זה עולה זה",
        description = "משפחות מבני ישראל צועדות במדבר עם הצאן והחמורים. לפניהן עמוד הענן עדיין מורה את הדרך ועמוד האש כבר עולה ומאיר אותה עם רדת הלילה."),
    SEA_CROSSING(R.drawable.shemot_14, "חומות המים בים סוף · שמות י״ד, כ״ב",
        setOf(Occasion.PESACH), setOf(Parasha.BESHALACH), shemot14Details,
        caption = "וְהַמַּ֤יִם לָהֶם֙ חוֹמָ֔ה מִֽימִינָ֖ם וּמִשְּׂמֹאלָֽם. פרקי דרבי אליעזר: ועשו חומות מים בין שביל לשביל והיו רואין אלו את אלו",
        description = "בני ישראל צועדים בלילה ביבשה בתוך ים סוף לאור עמוד האש. מבעד לחומות המים השקופות מימין ומשמאל נראים בני השבטים ההולכים בשבילים הסמוכים."),
    ELIM(R.drawable.shemot_15, "המעיינות והתמרים באילים · שמות ט״ו, כ״ז",
        emptySet(), setOf(Parasha.BESHALACH), shemot15Details,
        caption = "וַיָּבֹ֣אוּ אֵילִ֔מָה וְשָׁ֗ם שְׁתֵּ֥ים עֶשְׂרֵ֛ה עֵינֹ֥ת מַ֖יִם וְשִׁבְעִ֣ים תְּמָרִ֑ים וַיַּחֲנוּ־שָׁ֖ם עַל־הַמָּֽיִם. רמב\"ן: כל שבט על מבועו והזקנים ישבו בצלם",
        description = "מחנה בני ישראל באילים במבט מלמעלה. ליד כל אחד משנים עשר המעיינות שבבקעה חונה קבוצת אוהלים. שבעים דקלי תמר מצילים על היושבים לרגליהם, והרי המדבר מקיפים את המחנה."),
    QUAIL(R.drawable.shemot_16, "השליו במחנה · שמות ט״ז, י״ג",
        emptySet(), setOf(Parasha.BESHALACH), shemot16Details,
        caption = "וַיְהִ֣י בָעֶ֔רֶב וַתַּ֣עַל הַשְּׂלָ֔ו וַתְּכַ֖ס אֶת־הַֽמַּחֲנֶ֑ה. מכילתא: שתי אמות היתה גבוהה מן הארץ כדי שיהא אדם עומד כנגד לבו ונוטל",
        description = "בשעת ערב שלווים חומים ומנוקדים עפים בין אוהלי המחנה. איש עומד ומושיט את ידו אל שליו החולף בגובה חזהו."),
    HOREB(R.drawable.shemot_17, "מים מן הצור בחורב · שמות י״ז, ו׳",
        emptySet(), setOf(Parasha.BESHALACH), shemot17Details,
        caption = "וְהִכִּ֣יתָ בַצּ֗וּר וְיָצְא֥וּ מִמֶּ֛נּוּ מַ֖יִם. רש\"י: על הצור לא נאמר אלא בצור, מכאן שהמטה היה של מין דבר חזק ושמו סנפרינון והצור נבקע מפניו",
        description = "מטה כחול מאבן סנפרינון חודר אל תוך הצור בחורב. מים פורצים מן הבקע שליד קצה המטה וזורמים בין סלעי המדבר לעבר מחנה האוהלים הנראה מרחוק."),
    MOSES_TENT(R.drawable.shemot_18, "העם בפתח אוהל משה · שמות י״ח, י״ג",
        emptySet(), setOf(Parasha.YITRO), shemot18Details,
        caption = "וַיַּעֲמֹ֤ד הָעָם֙ עַל־מֹשֶׁ֔ה",
        description = "בני ישראל נראים מאחור, עומדים בצפיפות מול פתח אוהלו של משה. משני צידי האוהל נפרשים אוהלי המחנה ולמרגלות ההרים מאיר אור הבוקר."),
    EAGLE(R.drawable.shemot_19, "על כנפי נשרים · שמות י״ט, ד׳ וי״ד, י״ט–כ׳",
        setOf(Occasion.SHAVUOT, Occasion.PESACH), setOf(Parasha.YITRO, Parasha.BESHALACH), shemot19Details,
        caption = "וָאֶשָּׂ֤א אֶתְכֶם֙ עַל־כַּנְפֵ֣י נְשָׁרִ֔ים. רש\"י: כנשר הנושא גוזליו על כנפיו... מוטב יכנס החץ בי ולא בבני... והיו מצרים זורקים חצים ואבני בליסטראות והענן מקבלם",
        description = "למעלה נשר נושא שני גוזלים על כנפיו הפרושות וחוצץ בינם לבין חץ שנורה מלמטה. למטה עמוד הענן עוצר את חצי המצרים ואת אבני הבליסטראות. בני ישראל יושבים וסועדים על שפת הים לאור עמוד האש."),
    SINAI(R.drawable.shemot_20, "רואים את הקולות בהר סיני · שמות כ׳, ט״ו",
        setOf(Occasion.SHAVUOT), setOf(Parasha.YITRO), shemot20Details,
        caption = "וְכָל־הָעָם֩ רֹאִ֨ים אֶת־הַקּוֹלֹ֜ת וְאֶת־הַלַּפִּידִ֗ם... וְאֶת־הָהָ֖ר עָשֵׁ֑ן וַיַּ֤רְא הָעָם֙ וַיָּנֻ֔עוּ וַיַּֽעַמְד֖וּ מֵרָחֹֽק. מכילתא: רואין דבר של אש יוצא מפי הגבורה",
        description = "בני ישראל מביטים מרחוק בהר סיני העטוף עשן. אב חובק ילד ולצידם המון הנרתע לאחור. לשון אש זהובה מתפצלת לניצוצות מעל ההר וברקים לבנים מאירים משני עבריו."),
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

internal abstract class IllustratedRound(val scene: PictureScene, hintMillis: Long) : Challenge {
    override val hint = TimedHint(hintMillis)
    override val caption: @Composable () -> Unit = { IllustrationCaption(scene) }
    override val source = scene.story
}

internal class PictureRound(
    scene: PictureScene, val comparing: Boolean, level: Difficulty, random: Random,
) : IllustratedRound(scene, hintMillis = 1700) {
    // One panel always shows the untouched original. Either panel accepts every correct tap.
    val alteredSide = if (comparing) random.nextInt(2) else null
    private val candidates = scene.details.filter { !comparing || it.change != null }
    // Easier levels use the first, most recognisable details. All levels vary on replay.
    private val pool = if (level == Difficulty.TEEN) candidates else candidates.take(4 + 2 * level.ordinal)
    val targets = pool.shuffled(random).take(2 + level.ordinal)
    override val question = if (comparing) compare else seek
    override val boardWidth = if (comparing) 1400.dp else 1040.dp
    override val readings = if (comparing) emptyList() else targets.map { it.name }
    override val varietyKey get() = "${scene.name}:${alteredSide}:${targets.map { it.name.text }.sorted().joinToString(",")}"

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
