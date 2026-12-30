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

## Who belongs where

The short clues describe one activity that distinguishes a unit on a board. The more advanced
boards use one child per parent. They show selected branches rather than a complete hierarchy.

- **צה״ל** — [Introduction to the IDF, slide 4](https://www.idf.il/media/dnpnai4y/היכרות-עם-הצבא-מצגת.pdf#page=4)
  places the Armored Corps in the ground forces and the Medical Corps in the Technology
  and Logistics Directorate. Education and Youth and [Human Resources](https://m.www.idf.il/אתרי-יחידות/חיל-משאבי-האנוש/אודות/)
  both belong to the Personnel Directorate. Only one of those two appears on a parent board.
- **משטרה** — [The national police structure](https://www.police.gov.il/site/organizational-structure)
  identifies the volunteers department and its division. The formal orders for
  [traffic police](https://www.police.gov.il/menifa/01.02.12.04_4.pdf#page=1) and
  [forensics](https://www.police.gov.il/menifa/01.02.04.03_2.pdf#page=1) specify their parent divisions.
- **מד״א** has no chart. Its card is the map below.
- **כיבוי אש** — Stations provide the same kind of help in different cities.
  The geographic clues distinguish the cities. See the regional station lists for
  [חוף](https://www.gov.il/he/departments/units/shore_disctrict),
  [צפון](https://www.gov.il/he/departments/Units/north_district),
  [דן](https://www.gov.il/he/departments/Units/dan_district) and
  [מרכז](https://www.gov.il/he/departments/Units/center_district).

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
- **כבאות והצלה** — The areas of the drawn districts are near the published ones, such as 4,294 of 4,449 km² in צפון and
  14,459 of 14,534 km² in דרום. דן is drawn too large, 291 instead of 191 km². The [boundary layers](https://data.gov.il/dataset/aa664f7b-4cdc-4ff9-91b5-93dd3fcee69a)
  of the service could replace the approximation.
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
