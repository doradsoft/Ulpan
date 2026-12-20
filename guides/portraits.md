# Portraits in the rabbinic history games

The portraits accompany names in [ראשונים לציון](first-zion.md) and
[הרבנים הראשיים](chief-rabbis.md). The illustrations are original, small
identification aids. A likeness may show the rabbi later in life than the
year in the question. Colors in illustrations based on monochrome sources
are artistic choices. The underlying photographs remain with their respective
archives and photographers. No source photographs are bundled, traced,
recolored or required at build time.

Match the full printed name including הרב, after removing syllable separators,
against the first column in the [index](../android/app/src/main/assets/rabbi_portraits.tsv).
The second column names the WebP in `assets/portraits/` without its extension.
Keep the full name visible and available to speech and accessibility tools.
If the index lacks an entry, show the name alone. Do not substitute another
person's portrait. The first 17 names in the older series have no confirmed
photographic reference here.

## Reference photographs

The links identify the likeness used to check headwear, facial hair,
spectacles and clothing. Sources for dates and appointments are in the
two lesson guides.

| Subject and reference | Source or identifying detail |
| --- | --- |
| [הרב רפאל מאיר פאניז׳ל](https://commons.wikimedia.org/wiki/File:Raphael_Meir_Panigel.jpg) | נתן אפרתי, משפחת אלישר בתוככי ירושלים, p. 71. Patterned band under the folded wrap. |
| [הרב יעקב שאול אלישר](https://commons.wikimedia.org/wiki/File:Jacob_Saul_Elyashar.jpg) | Early portrait with light head covering, dark band and long white beard. |
| [הרב אליהו משה פאניז׳ל](https://commons.wikimedia.org/wiki/File:הרב_אליהו_משה_פאניז%27יל.jpg) | מ׳ אגסי, הראשונים לציון, p. 243. Embroidered robe and forked beard. |
| [הרב חיים משה אלישר](https://he.wikipedia.org/wiki/קובץ:חיים_משה_אלישר.jpg) | אנציקלופדיה של הציונות הדתית, vol. 1, מוסד הרב קוק, תשי״ח. Dark cylindrical cap. |
| [הרב יעקב מאיר](https://commons.wikimedia.org/wiki/File:Rabbi_Yaakov_Meir.jpg) | Central Zionist Archives. Light turban, sash and medals. |
| [הרב אברהם יצחק הכהן קוק](https://commons.wikimedia.org/wiki/File:ירושלים_-_הרב_הכהן_קוק-JNF035679.jpeg) | Jewish National Fund, JNF035679. Broad fur hat and silver streaks in beard. |
| [הרב יצחק אייזיק הלוי הרצוג](https://commons.wikimedia.org/wiki/File:Yitzhak_HaLevi_Herzog_1945_portrait.jpg) | David B. Keidan Collection, Central Zionist Archives. Round spectacles and dark kippah. |
| [הרב בן ציון מאיר חי עוזיאל](https://commons.wikimedia.org/wiki/File:Rabbi_Ben-Zion_Meir_Hai_Uziel.jpg) | הגלגל. Narrow diagonal band, round spectacles and divided beard. |
| [הרב יצחק נסים](https://commons.wikimedia.org/wiki/File:Yitzhak_Nissim1958.jpg) | Israel National Photo Collection, D608-078. Broad headdress and heavy upper rims. |
| [הרב איסר יהודה אונטרמן](https://commons.wikimedia.org/wiki/File:Isser_Yehuda_Unterman_portrait_1964.jpg) | Israel National Photo Collection, D432-026. High hat and angular frames. |
| [הרב עובדיה יוסף](https://commons.wikimedia.org/wiki/File:Harav_Ovadia_Yosef.JPG) | Alloni. Tinted glasses, dark blue headdress with curved white trim, gold embroidery. |
| [הרב שלמה גורן](https://commons.wikimedia.org/wiki/File:הרב_שלמה_גורן.jpg) | Ephraim Rosenfeld, Mercaz Harav. Metal spectacles and long pale beard. |
| [הרב מרדכי אליהו](https://commons.wikimedia.org/wiki/File:Mordechai_eliyahu.jpg) | דוד בלחסן, harav.org. Blue headdress and silver embroidery. |
| [הרב אברהם שפירא](https://commons.wikimedia.org/wiki/File:ישיבת_מרכז_הרב_2009_6_9_16_51_40_%28cropped%29.jpg) | Ephraim Rosenfeld, Mercaz Harav. Rounded crown and fine wire spectacles. |
| [הרב אליהו בקשי דורון](https://commons.wikimedia.org/wiki/File:הראשון_לציון_הרב_אליהו_בקשי_דורון_זצ%22ל.jpg) | בפוקוס יחסי ציבור. Graying beard and pale embroidery. |
| [הרב ישראל מאיר לאו](https://commons.wikimedia.org/wiki/File:הרב_לאו.JPG) | Wini. High crown, white beard and striped tie. |
| [הרב שלמה משה עמאר](https://commons.wikimedia.org/wiki/File:Shlomo_Amar.JPG) | Eli Segal. Pale double band, thin spectacles and white beard. |
| [הרב יונה מצגר](https://commons.wikimedia.org/wiki/File:Rabbi_Yona_Metzger_%286%29.JPG) | Lior Golgher. Dark moustache above a pale beard, cream tie. |
| [הרב יצחק יוסף](https://commons.wikimedia.org/wiki/File:Rabbi_Yitzhak_Yosef.jpg) | שי בארי. Broad blue headdress, prominent brows and silver embroidery. |
| [הרב דוד לאו](https://commons.wikimedia.org/wiki/File:David_Lau_1.JPG) | ידידיה לאו. Short darker beard, glasses and brown tie. |
| [הרב דוד יוסף](https://commons.wikimedia.org/wiki/File:דוד_יוסף_עם_גלימה_%28cropped%29.jpg) | מנדי טויטו. High dark blue headdress, long white beard and gold embroidery. |
| [הרב קלמן מאיר בר](https://commons.wikimedia.org/wiki/File:הרב_קלמן_מאיר_בר_%28cropped%29.jpg) | Michaeliarieli. Broad brim, rectangular glasses, short white beard and striped tie. |

## Rebuilding

Run `node tools/rabbi-art.mjs` from the repository root with the Sharp
installation used by the iOS resource builder. The [drawing script](../tools/rabbi-art.mjs)
checks each name against the lessons and renders the index, 192 px portraits
and two 384 px card illustrations. Inspect at 45 px as well as full size.
When adding a person, verify the identity in the source caption and add a
reference here. Reuse the same portrait across years.
