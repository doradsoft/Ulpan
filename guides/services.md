# Public services

## Shoulder ranks

Each row represents one track in [services.json](../android/app/src/main/assets/services.json),
from the lowest rank to the highest. The place of a rank in its row is the number at the end of its
illustration's name. A deal draws three ranks of one track, so ranks are compared within a row only.

| Track | Illustrations | Ranks |
| --- | --- | --- |
| דרגות החוגרים בצה״ל | `rank_idf_enlisted_…` | רב טוראי, סמל, סמל ראשון |
| דרגות הנגדים בצה״ל | `rank_idf_nco_…` | רב סמל, רב סמל ראשון, רב סמל מתקדם, רב סמל בכיר, רב נגד משנה, רב נגד |
| מסלול הקצונה בצה״ל | `rank_idf_officers_…` | סגן משנה, סגן, סרן, רב סרן, סגן אלוף, אלוף משנה, תת אלוף, אלוף, רב אלוף |
| דרגות השוטרים במשטרה | `rank_police_constables_…` | רב שוטר, סמל שני, סמל ראשון, רב סמל |
| דרגות הנגדים במשטרה | `rank_police_nco_…` | רב סמל ראשון, רב סמל מתקדם, רב סמל בכיר, רב נגד |
| מסלול הקצונה במשטרה | `rank_police_officers_…` | מפקח משנה, מפקח, פקד, רב פקד, סגן ניצב, ניצב משנה, תת ניצב, ניצב, רב ניצב |
| מסלול מתן במד״א | `rank_mda_matan_…` | מתן, מתן שני, מתן מתקדם, מתן בכיר, מתן בכיר מתקדם, רב מתן, רב מתן בכיר |
| מסלול מזר במד״א | `rank_mda_mazor_…` | מזר, מזר שני, מזר מתקדם, מזר בכיר, מזר בכיר מתקדם, רב מזר |
| מסלול מגן במד״א | `rank_mda_magen_…` | מגן ראשון, סגן מגן, מגן משנה, תת מגן, מגן, רב מגן |
| דרגות לוחמי האש | `rank_fire_rescue_fighters_…` | כבאי ראשון, רב כבאי, סמל |
| דרגות הנגדים בכבאות והצלה | `rank_fire_rescue_nco_…` | רב סמל, רב סמל ראשון, רב סמל מתקדם |
| מסלול הקצונה בכבאות והצלה | `rank_fire_rescue_officers_…` | להב משנה, להב, רשף, רב רשף, סגן טפסר, טפסר משנה, תת טפסר, טפסר, רב טפסר |

Left out: טוראי, שוטר and לוחם אש, who wear no insignia, and the professional academic officers of the
IDF (קמ״א, קא״ב, קא״ם), whose ranks run beside the officers' track and not inside it. רב נגד משנה is in the
official IDF chart but is hardly used.

### Sources and drawing notes

- **צה״ל** — [Order 3.0228, §8](https://www.idf.il/media/lz1dxih4/30228.pdf#page=2)
  lists the officer ranks in ascending order. The [IDF account of the insignia](https://www.idf.il/אתרי-יחידות/76-שנים-לצה-ל/כל-הכתבות/סיפור-מאחורי-דרגות-דרגה-טוראי-ראשון-פלאפל-סמל-רבט/)
  explains the olive branch motif. The drawings use the general field uniform with dark green
  markings on khaki, following [dress instruction 33-05-01, §12(a)–(b), printed page 24](https://m.www.idf.il/media/iplph5si/מענה-לבקשה-בנושא-דיגום-בצהל.pdf#page=26).
  The [illustrated rank table](https://www.aiterra.co.il/tools/idf-ranks-chart)
  provides a secondary check on the number of branches. The marks of the other ranks follow the
  [chart of work uniform insignia](https://commons.wikimedia.org/wiki/File:IDF_Field_ranks.png): chevrons and a
  Star of David for נגדים, a vine leaf from רב סרן, and a crossed sword and olive branch from תת אלוף. חוגרים wear
  [stripes on the sleeve](https://he.wikipedia.org/wiki/דרגות_צה%22ל#דרגות_החוגרים). טוראי ראשון was abolished in 1999.
- **משטרה** — [National Headquarters order 05.02.01, §§1–4 and appendix, pp. 2–5](https://www.police.gov.il/menifa/02.05.02.01_3.pdf#page=2)
  pairs each rank with its stars. [Page 5](https://www.police.gov.il/menifa/02.05.02.01_3.pdf#page=5)
  shows the many-rayed stars on blue shoulder straps. The illustrations use the standard police colors. The lower
  ranks were checked against the [list of police ranks](https://he.wikipedia.org/wiki/דרגות_משטרת_ישראל). שוטרים
  wear theirs on the shirt collar, and נגדים on the shoulder.
- **מד״א** — [MDA’s guide to shoulder ranks, §§2.3 and 3.1](https://www.mdais.org/about/ranks)
  distinguishes the shoulder rank from the colored sleeve stripe that identifies professional
  training. The rows of the [מתן chart](https://www.mdais.org/media/1007/%D7%9E%D7%AA%D7%9F.jpg?width=500&height=791&mode=max)
  show one red Star of David at the center of the chevrons, and grey ones on the silver bars. The
  [מזר chart](https://www.mdais.org/media/1006/%D7%9E%D7%96%D7%A8.jpg?width=500&height=744&mode=max) and the
  [מגן chart](https://www.mdais.org/media/1005/%D7%9E%D7%92%D7%9F.jpg?width=500&height=781&mode=max) are separate
  tracks. The tracks run in parallel, so never order ranks from two of them together.
- **כבאות והצלה** — [Rank procedure, §5, p. 3](https://www.gov.il/BlobFolder/policy/human_resources_procedures/he/נוהל%20דרגות.pdf#page=3)
  distinguishes ranks from assignments such as מפקד משמרת. The [uniform specifications, p. 26](https://www.gov.il/BlobFolder/rfp/tender28_2021/he/Specifications28.2021.pdf#page=26)
  show each woven insignia. [Page 11](https://www.gov.il/BlobFolder/rfp/tender28_2021/he/Specifications28.2021.pdf#page=11)
  shows the helmet in profile. Pages 25–27 show the wreath of רב רשף and the chevrons of נגדים. Page 8 of the procedure
  lists כבאי ראשון, רב כבאי, סמל, רס״ל, רס״ר and רס״מ, in this order. The collar stripes of the first three follow the
  [list of fire service ranks](https://he.wikipedia.org/wiki/דרגות_כבאות_והצלה_לישראל). The specifications also have
  a sleeve badge for סמל, with three chevrons and a helmet. According to the same list, in October 2024 the crossed
  branches and helmet of תת טפסר, טפסר and רב טפסר were replaced by silver olive branches, which the illustrations use.

The illustrations are original diagrams simplified for small screens, drawn by
[rank-art.mjs](../tools/rank-art.mjs). When reviewing the
artwork, check the symbol counts on a white card at phone size. On a home card the helmet,
cap or medical bag identifies the service and sits clear of the rank markings.

## Insignia of units

The boards use the real berets, shoulder tags, pins and badges. [insignia-art.mjs](../tools/insignia-art.mjs)
draws the people, their uniforms, the berets and the cloth of the tags, and cuts the insignia out of the files from Wikimedia Commons listed below and in
[insignia.json](../tools/insignia.json). An emblem that contains the name of its unit is cropped to a circle without it,
because the name is the answer. The small cap badges on the berets keep their ribbons.

The uniforms were drawn next to photographs, and each thing has one place on them, which `services.json` gives as parts
of the figure. The left side of the wearer is on the right of the picture.

- **Beret, worn** — As wide as the head, with a thin black band above the brows. The cloth falls to the right ear, and the badge
  stands over the left eye. Photographs: [כומתות בצה״ל](https://he.wikipedia.org/wiki/כומתות_בצה"ל). The same page says that it is
  worn at ceremonies and parades and otherwise carried under the left shoulder strap. The first stage therefore dresses for a parade.
- **Tag** — A strip of cloth that hangs from the end of the left shoulder strap over the sleeve, with the emblem at its lower end.
  See [wearing symbols](https://army.co.il/wearing-symbols/) and [the tags of the Paratroopers](https://202.org.il/paratroopers-symbols-what-you-can-wear-when-and-why/).
  The strip is dark in every picture, because the real color of most strips is not documented. זרוע היבשה and מפקדת חיל הים keep the strip of their source.
- **Pin** — On the flap of the left pocket, above the button, which stays visible. The order prefers the left pocket and moves a second pin to the right one.
  Some unofficial pages place a warrior pin on the right, so the game never offers the right pocket as a wrong answer.
- **Ranks** — Officers wear them on both shoulder straps, on a slide as wide as the strap. Enlisted ranks are on the sleeves, so the figures wear officer ranks.
  Their colors follow the table of field ranks in [order 33.0602, §16](https://www.army.co.il/231/), read in an unofficial copy: dark green on
  khaki in the ground forces, white on dark blue in the air force and yellow on dark blue in the navy.
- **Pockets** — Two patch pockets with a stitched flap, cut corners and one button in the middle.
- **Cloth** — Olive for the ground forces and beige for the navy and the air force, as in
  [IDF insignia](https://en.wikipedia.org/wiki/Israel_Defense_Forces_insignia).
- **Corps badges** — Worn on the beret and not on the chest. The set has only corps without a beret color of their own, who
  [wear the olive one](https://he.wikipedia.org/wiki/כומתות_בצה"ל).
- **Police** — Light blue shirt, ranks on dark straps, the police patch on the left sleeve, the pin on the left pocket and a metal name
  tag above the right one. משמר הגבול wears grey-green. Checked against press photographs of officers in uniform.
- **Units with several items** — A unit is dressed only in things that the sources above connect with it. Units that share a beret
  color, such as חטיבה שבע and חטיבת ברק, never stand together in the last stage.
- **Beret colors** — The colors were compared with the shop lists of [trekomania](https://trekomania.co.il) and
  [tacticalplus](https://tacticalplus.co.il). גולני, גבעתי, הנח״ל, הצנחנים and כפיר wear the badge of the Infantry Corps.
- **חטיבת הקומנדו** — The knife and the arrow form the letter ק, as [Oz Brigade](https://en.wikipedia.org/wiki/Oz_Brigade) describes.
  Its tag and the winged sword of חטיבת כפיר are easy to confuse.
- **1948** — The tags of the War of Independence have a set of their own. The old tag of גבעתי does not appear among today's tags.
- **מד״א** and **כיבוי אש** have no card, because no free pictures of distinct pins were found. Their cards are the maps below.

The adapted insignia keep the license of their source.

| Unit | File | Author | License |
| --- | --- | --- | --- |
| חטיבת גולני, חטיבת גבעתי, חטיבת הנח״ל, חטיבת הצנחנים, חטיבת כפיר | [IDF Infantry Corps Hat Badge.png](https://commons.wikimedia.org/wiki/File:IDF_Infantry_Corps_Hat_Badge.png) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| חיל השריון | [Sikat heil shiryon-2.png](https://commons.wikimedia.org/wiki/File:Sikat_heil_shiryon-2.png) | רוני ב. | Attribution |
| חיל ההנדסה הקרבית | [SemelHandasaKravit-transparent.png](https://commons.wikimedia.org/wiki/File:SemelHandasaKravit-transparent.png) | MathKnight / IDF Spokesperson's Unit | CC BY-SA 3.0 |
| חיל התותחנים | [סיכת חיל התותחנים.png](https://commons.wikimedia.org/wiki/File:%D7%A1%D7%99%D7%9B%D7%AA_%D7%97%D7%99%D7%9C_%D7%94%D7%AA%D7%95%D7%AA%D7%97%D7%A0%D7%99%D7%9D.png) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| חיל הגנת הגבולות | [IDF Border Protection Corps Hat Badge.png](https://commons.wikimedia.org/wiki/File:IDF_Border_Protection_Corps_Hat_Badge.png) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| פיקוד העורף | [Pikud haOref semel kumta.jpg](https://commons.wikimedia.org/wiki/File:Pikud_haOref_semel_kumta.jpg) | McKaby / IDF Spokesperson's Unit | CC BY-SA 3.0 |
| חיל התקשוב | [IDF C4I Corps Hat Badge .png](https://commons.wikimedia.org/wiki/File:IDF_C4I_Corps_Hat_Badge_.png) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| המשטרה הצבאית | [סמל המשטרה הצבאית.png](https://commons.wikimedia.org/wiki/File:%D7%A1%D7%9E%D7%9C_%D7%94%D7%9E%D7%A9%D7%98%D7%A8%D7%94_%D7%94%D7%A6%D7%91%D7%90%D7%99%D7%AA.png) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| חיל הים | [סמל חיל הים.png](https://commons.wikimedia.org/wiki/File:%D7%A1%D7%9E%D7%9C_%D7%97%D7%99%D7%9C_%D7%94%D7%99%D7%9D.png) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| חיל המודיעין | [Modiin.jpg](https://commons.wikimedia.org/wiki/File:Modiin.jpg) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| חיל האוויר | [Coat of arms of the Israeli Air Force.png](https://commons.wikimedia.org/wiki/File:Coat_of_arms_of_the_Israeli_Air_Force.png) | Fry1989 | Public domain |
| פיקוד הצפון | [PazanLogo.svg](https://commons.wikimedia.org/wiki/File:PazanLogo.svg) | רונאלדיניו המלך / Israel Defense Forces | CC BY-SA 3.0 |
| פיקוד המרכז | [PakmazLogo.svg](https://commons.wikimedia.org/wiki/File:PakmazLogo.svg) | רונאלדיניו המלך / Israel Defense Forces | CC BY-SA 3.0 |
| פיקוד הדרום | [PadamLogoFrom2019.svg](https://commons.wikimedia.org/wiki/File:PadamLogoFrom2019.svg) | Matankic / Israel Defense Forces | CC BY-SA 3.0 |
| פיקוד העורף | [OrefPikudLogo.svg](https://commons.wikimedia.org/wiki/File:OrefPikudLogo.svg) | רונאלדיניו המלך / Israel Defense Forces | CC BY-SA 3.0 |
| מפקדת חיל הים | [NewTagNavyHQ Tag.svg](https://commons.wikimedia.org/wiki/File:NewTagNavyHQ_Tag.svg) | Matankic / Israel Defense Forces | CC BY-SA 3.0 |
| זרוע היבשה | [Israeli Ground Forces Tag.svg](https://commons.wikimedia.org/wiki/File:Israeli_Ground_Forces_Tag.svg) | Matankic / Israel Defense Forces | CC BY-SA 3.0 |
| אגף המודיעין | [AmanLogo.svg](https://commons.wikimedia.org/wiki/File:AmanLogo.svg) | רונאלדיניו המלך / Israel Defense Forces | CC BY-SA 3.0 |
| חטיבת גולני | [Golani tree color.svg](https://commons.wikimedia.org/wiki/File:Golani_tree_color.svg) | Ynhockey / Haganah | CC BY-SA 3.0 |
| חטיבת הצנחנים | [35th Brigade IDF.svg](https://commons.wikimedia.org/wiki/File:35th_Brigade_IDF.svg) | Matankic / Israel Defense Forces | CC BY-SA 3.0 |
| חטיבת הנח״ל | [Nahal Brigade.svg](https://commons.wikimedia.org/wiki/File:Nahal_Brigade.svg) | Matankic / Israel Defense Forces | CC BY-SA 3.0 |
| חטיבת כפיר | [Logo hativa 900.png](https://commons.wikimedia.org/wiki/File:Logo_hativa_900.png) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| חטיבת הקומנדו | [Komando.png](https://commons.wikimedia.org/wiki/File:Komando.png) | Israel Defense Forces | CC BY-SA 3.0 |
| חטיבה שבע | [7thArmoredBrigade.svg](https://commons.wikimedia.org/wiki/File:7thArmoredBrigade.svg) | Haganah | CC BY-SA 3.0 |
| חטיבת ברק | [Hativa188.PNG](https://commons.wikimedia.org/wiki/File:Hativa188.PNG) | Matankic / Israel Defense Forces | CC BY-SA 3.0 |
| חטיבת ירושלים | [JerusalemBrigade.png](https://commons.wikimedia.org/wiki/File:JerusalemBrigade.png) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| חטיבת החשמונאים | [Hashmonaim Brigade idf.png](https://commons.wikimedia.org/wiki/File:Hashmonaim_Brigade_idf.png) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| חטיבת חיצי האש | [Logo hativa 551.png](https://commons.wikimedia.org/wiki/File:Logo_hativa_551.png) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| חטיבת גבעתי | [GivatiBrigade.svg](https://commons.wikimedia.org/wiki/File:GivatiBrigade.svg) | Ynhockey / Haganah | CC BY-SA 3.0 |
| חטיבת כרמלי | [Carmeli.svg](https://commons.wikimedia.org/wiki/File:Carmeli.svg) | Ynhockey / Israel Defense Forces | CC BY-SA 3.0 |
| חטיבת אלכסנדרוני | [Alexandroni.svg](https://commons.wikimedia.org/wiki/File:Alexandroni.svg) | Israel Defense Forces | CC BY-SA 3.0 |
| חטיבת עציוני | [Etzioni.svg](https://commons.wikimedia.org/wiki/File:Etzioni.svg) | Ynhockey / Haganah | CC BY-SA 3.0 |
| חטיבת קרייתי | [Kiryati.svg](https://commons.wikimedia.org/wiki/File:Kiryati.svg) | Ynhockey / Haganah | CC BY-SA 3.0 |
| חטיבת הראל | [HarelBrigade.svg](https://commons.wikimedia.org/wiki/File:HarelBrigade.svg) | Ynhockey / Palmach | CC BY-SA 3.0 |
| חטיבת הנגב | [NegevBrigade.svg](https://commons.wikimedia.org/wiki/File:NegevBrigade.svg) | Ynhockey / Palmach | CC BY-SA 3.0 |
| יחידת החילוץ שש שש תשע | [Unit669logo.png](https://commons.wikimedia.org/wiki/File:Unit669logo.png) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| יחידת עוקץ | [Oketz.png](https://commons.wikimedia.org/wiki/File:Oketz.png) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| יחידת יהלום | [YahalomPin01.png](https://commons.wikimedia.org/wiki/File:YahalomPin01.png) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| יחידת מגלן | [Magalan Unit.png](https://commons.wikimedia.org/wiki/File:Magalan_Unit.png) | ירונש / Israel Defense Forces | CC BY-SA 3.0 |
| יחידת אגוז | [Egoz Unit.png](https://commons.wikimedia.org/wiki/File:Egoz_Unit.png) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| יחידת שלדג | [Shaldag-logo.gif](https://commons.wikimedia.org/wiki/File:Shaldag-logo.gif) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| שייטת שלוש עשרה | [Shayetet-13-pin.jpg](https://commons.wikimedia.org/wiki/File:Shayetet-13-pin.jpg) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| סיירת מטכ״ל | [Sayeret Matkal.gif](https://commons.wikimedia.org/wiki/File:Sayeret_Matkal.gif) | Israel Defense Forces | CC BY-SA 3.0 |
| חטיבת גבעתי | [Givaty lohem.png](https://commons.wikimedia.org/wiki/File:Givaty_lohem.png) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| חטיבת כפיר | [Kfirpin.JPG](https://commons.wikimedia.org/wiki/File:Kfirpin.JPG) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| חטיבת גולני | [Golani sika.jpg](https://commons.wikimedia.org/wiki/File:Golani_sika.jpg) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| חיל הלוגיסטיקה | [Logistics Corps hat badge IDF.png](https://commons.wikimedia.org/wiki/File:Logistics_Corps_hat_badge_IDF.png) | McKaby / IDF Spokesperson's Unit | CC BY-SA 3.0 |
| חיל הטכנולוגיה והאחזקה | [IDF Technology and Maintenance Corps Hat badge from 2015.png](https://commons.wikimedia.org/wiki/File:IDF_Technology_and_Maintenance_Corps_Hat_badge_from_2015.png) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| חיל הרפואה | [IDF Medical corps Cap badge.jpg](https://commons.wikimedia.org/wiki/File:IDF_Medical_corps_Cap_badge.jpg) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| חיל משאבי האנוש | [IDF Adjutant Corps Hat Badge.png](https://commons.wikimedia.org/wiki/File:IDF_Adjutant_Corps_Hat_Badge.png) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| הפרקליטות הצבאית | [IDF Military Advocate General Hat Badge-since 2014.png](https://commons.wikimedia.org/wiki/File:IDF_Military_Advocate_General_Hat_Badge-since_2014.png) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| חיל החינוך והנוער | [Education and Youth Corps badge.svg](https://commons.wikimedia.org/wiki/File:Education_and_Youth_Corps_badge.svg) | IDF Spokesperson's Unit | CC BY-SA 3.0 |
| יחידת הימ״ם | [YAMAM Counter-Terror Unit.png](https://commons.wikimedia.org/wiki/File:YAMAM_Counter-Terror_Unit.png) | Yamam | CC BY-SA 4.0 |
| המערך האווירי | [המערך האווירי משטרת ישראל.png](https://commons.wikimedia.org/wiki/File:%D7%94%D7%9E%D7%A2%D7%A8%D7%9A_%D7%94%D7%90%D7%95%D7%95%D7%99%D7%A8%D7%99_%D7%9E%D7%A9%D7%98%D7%A8%D7%AA_%D7%99%D7%A9%D7%A8%D7%90%D7%9C.png) | Israel Police | CC BY-SA 3.0 |
| חטיבת השיטור | [חטיבת השיטור.png](https://commons.wikimedia.org/wiki/File:%D7%97%D7%98%D7%99%D7%91%D7%AA_%D7%94%D7%A9%D7%99%D7%98%D7%95%D7%A8.png) | Israel Police | CC BY-SA 3.0 |
| חטיבת רישוי ואבטחה | [חטיבת רישוי ואבטחה משטרת ישראל.png](https://commons.wikimedia.org/wiki/File:%D7%97%D7%98%D7%99%D7%91%D7%AA_%D7%A8%D7%99%D7%A9%D7%95%D7%99_%D7%95%D7%90%D7%91%D7%98%D7%97%D7%94_%D7%9E%D7%A9%D7%98%D7%A8%D7%AA_%D7%99%D7%A9%D7%A8%D7%90%D7%9C.png) | Israel Police | CC BY-SA 3.0 |
| מערך החבלה | [מערך החבלה משטרת ישראל.jpg](https://commons.wikimedia.org/wiki/File:%D7%9E%D7%A2%D7%A8%D7%9A_%D7%94%D7%97%D7%91%D7%9C%D7%94_%D7%9E%D7%A9%D7%98%D7%A8%D7%AA_%D7%99%D7%A9%D7%A8%D7%90%D7%9C.jpg) | Israel Police | CC BY-SA 3.0 |
| היחידה למשא ומתן | [סמל היחידה למשא ומתן במצבי משבר.png](https://commons.wikimedia.org/wiki/File:%D7%A1%D7%9E%D7%9C_%D7%94%D7%99%D7%97%D7%99%D7%93%D7%94_%D7%9C%D7%9E%D7%A9%D7%90_%D7%95%D7%9E%D7%AA%D7%9F_%D7%91%D7%9E%D7%A6%D7%91%D7%99_%D7%9E%D7%A9%D7%91%D7%A8.png) | Israel Police | CC BY-SA 3.0 |
| חטיבת התביעות | [סמל חטיבת התביעות במשטרת ישראל, 2015.jpg](https://commons.wikimedia.org/wiki/File:%D7%A1%D7%9E%D7%9C_%D7%97%D7%98%D7%99%D7%91%D7%AA_%D7%94%D7%AA%D7%91%D7%99%D7%A2%D7%95%D7%AA_%D7%91%D7%9E%D7%A9%D7%98%D7%A8%D7%AA_%D7%99%D7%A9%D7%A8%D7%90%D7%9C%2C_2015.jpg) | בני לוין / Israel Police | CC BY-SA 3.0 |
| משמר הגבול | [Emblem of Magav.svg](https://commons.wikimedia.org/wiki/File:Emblem_of_Magav.svg) | Unknown author | Public domain |
| המשמר האזרחי | [Logo of Mishmar Ezrahi.svg](https://commons.wikimedia.org/wiki/File:Logo_of_Mishmar_Ezrahi.svg) | Юкатан | CC BY-SA 4.0 |

## Where the services work

[service_regions.py](../tools/service_regions.py) draws the maps into
[service_regions.json](../android/app/src/main/assets/service_regions.json). The outline of the
land and the points of the towns come from Overture Maps. No service publishes borders that the
script could read, so every spot of the land joins its nearest listed place. The borders are
approximate, and the study cards say so. The script stops when a station falls outside of its region.
After it, `node tools/service-map-art.mjs` draws the home cards and the study pictures from the same regions.

| Service | Large division | Middle division | Source |
| --- | --- | --- | --- |
| משטרה | 7 מחוזות | מרחבים | [Settlements by station, מרחב and מחוז](https://data.gov.il/dataset/6dd02a0b-aba0-4a5d-bf0a-a84b15da290d), Israel Police |
| מד״א | 11 מרחבים | None | [Stations by מרחב, 2008](https://www.mdais.org/media/1123/2008.pdf), checked against [later reports](https://www.mdais.org/media/2175/סיכום-שנתי.pdf) and [the appointment in מרחב דן](https://www.be106.net/238/116236) |
| כבאות והצלה | 7 מחוזות | תחנות אזוריות | The unit pages of [צפון](https://www.gov.il/he/departments/Units/north_district), [חוף](https://www.gov.il/he/departments/units/shore_disctrict), [מרכז](https://www.gov.il/he/departments/Units/center_district), [דן](https://www.gov.il/he/departments/Units/dan_district) and the other districts |

- **משטרה** — The list has more than a thousand settlements, so its borders are close to the real ones.
  Cities that several stations share are divided by the neighborhoods of the stations. מחוז ירושלים
  has no puzzle of its own, because the list has no lines inside the city.
- **מד״א** — מרחב דן does not appear in some of the reports, which divide its towns between איילון and ירקון.
- **כבאות והצלה** — The areas of the drawn districts are near the published ones, such as 4,294 of 4,449 km² in צפון and,
  before עזה was added, 14,459 of 14,534 km² in דרום. דן is drawn too large, 291 instead of 191 km². The [boundary layers](https://data.gov.il/dataset/aa664f7b-4cdc-4ff9-91b5-93dd3fcee69a)
  of the service could replace the approximation.
- **עזה** — The owner asked that the maps include it. Its outline comes from Overture Maps, and its division is the game's own.
  It is not an official border of any service. The current lists above have no settlement or station there, and a search on 2026-12-31
  found no source that could be opened on how the services divided it before 2005. So the same rule applies as elsewhere, and every spot
  joins its nearest listed place outside the strip:

  | Service | The game's extension over עזה |
  | --- | --- |
  | משטרה | דרום, and in it all of the strip is in נגב מערבי, the region of שדרות, נתיבות and אופקים |
  | מד״א | The north, with the city of עזה, is in לכיש, near שדרות. The south, with חאן יונס and רפיח, is in נגב |
  | כבאות והצלה | דרום, and in it the north is in אשקלון, which has שדרות, and the south is in באר שבע, which has נתיבות and מגן |

  No station card stands there. If a reliable source is found, replace the rule in the script and this note.
- **יהודה ושומרון** — This card is under גאוגרפיה and shares the maps. Its settlements belong to their councils by the
  [government list of settlements](https://data.gov.il/dataset/citiesandsettelments), and the script checks every card against it.
  The borders of מטה בנימין, גוש עציון, הר חברון and מגילות ים המלח come from OpenStreetMap. The areas of שומרון and ערבות הירדן
  are many small parts, so there every spot joins the nearest settlement. The drawing is of regions and not of legal jurisdiction.
- Station cards leave out a station with the name of its own region. Some stations of the lists are not on cards.

## Outposts, hills and farms

`BIG` and `TEEN` of יהודה ושומרון get a round of 39 outposts, hills and farms. These lists were compared on 2026-12-30:

| Source | What it gave | Limits |
| --- | --- | --- |
| [Government list of settlements](https://data.gov.il/dataset/citiesandsettelments), 2026-12-27 | The council of every recognized settlement | Has no outposts before their approval |
| [Peace Now's list](https://docs.google.com/spreadsheets/d/1Hs_JdYPEs4oXs09zG3Hd4tWBpYo0ImkJ6WuXAEgMi0U/edit), 99 outposts, and [its approvals table](https://peacenow.org.il/outpost-legalization-data) | Name, council and year of each outpost | The list ends in 2018, and the table in 2022 |
| OpenStreetMap through Overture Maps | The point of each place, and the borders of four councils | Written by volunteers |
| Military orders on jurisdiction, by reports of [November 2025](https://www.jns.org/israel-news/jurisdiction-zone-set-for-jewish-towns-in-samaria-and-jordan-valley), [March 2026](https://www.kipa.co.il/1220661-0) and [December 2026](https://www.jns.org/news/israel-news/israel-approves-new-municipal-jurisdiction-areas-across-judea-samaria) | עדי עד, אחיה, חרשה, מגרון, חוות יאיר, מעוז צבי, מלאכי השלום and others got a jurisdiction | Read in the press and not in the orders |
| The Higher Planning Council, by reports on [מצפה דני](https://www.srugim.co.il/407180-בהובלת-בנט-אישרה-את-הרחבת-מצפה-דני) in 2020 and [נופי נחמיה](https://www.kipa.co.il/חדשות/התיישבות/1152291-0/) in 2023 | Plans of both places went forward | Read in the press and not in the plans |
| Cabinet decisions, by reports of [2024](https://www.makorrishon.co.il/news/769700/), [22 settlements](https://www.jdn.co.il/news/2416263/) and [19 settlements](https://www.ynet.co.il/news/article/bk6abvfm11g) | אביתר is in שומרון and גבעת אסף is in מטה בנימין. קידה, אש קודש and גבעת הראל were approved | The reports on the 19 name no councils |
| [MachsomWatch](https://www.machsomwatch.org/control-areas/) | Nothing for the cards. Its map shows checkpoints, areas A, B and C and the barrier | Names no councils |
| GovMap | Not compared, because the site refuses automated requests | |

The council of a card is the one in Peace Now's list, and its point on the map falls inside the same region. Exceptions:

- **בית חוגלה** — Peace Now has "מול נבו בית חגלה" under the Jordan Valley. The government list and the map have it in מגילות ים המלח, so the card does too.
- **קדם ערבה** — One [report](https://www.jdn.co.il/news/2416263/) names it under הר חברון as well. All the other lists have מגילות ים המלח.
- **אביתר, עשהאל, מבואות יריחו, גבעת סלעית, מצפה דני, נופי נחמיה, מצפה אשתמוע, נתיב האבות, חוות שדה בר** — They are not in the list of 99. Their council comes from the government list, the press or the map.
- **גבעת אסף** — Peace Now has it under the local council of בית אל. The report on the cabinet decision and the map have it in מטה בנימין.
- **גבעה 851** — Peace Now calls it "הר גדעון גבעה 851".
- **Left out** — אחיה, חרשה, מגרון, חומש and פני קדם are full settlements by now. היובל, מעוז צבי, כרמי דורון, חוות עומר, עוז וגאון and others have no reliable point on the map. רמת גלעד and אלוני שילה are under קרני שומרון in Peace Now's list, which is a local council.

Some of the 39 were recognized since, such as עדי עד, אביגיל and מבואות יריחו. The study card says so.
Status keeps changing, so the game asks about the council and never about the legal status.

## Moving supplies

The shelves and contents are invented for play. The general warehouse boards have a
verified sequence of moves that takes each indexed box to its own target. Assigning
both halves of a shuffled equipment pair to that same index preserves the solution.
