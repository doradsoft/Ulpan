"""Compile the shared, original question banks. Native clients sample groups, rows and choices."""
import json
import re
import sys
from collections import defaultdict
from pathlib import Path

ASSETS = Path(__file__).resolve().parents[1] / 'android/app/src/main/assets'
PHONES = json.loads((ASSETS / 'noa.json').read_text(encoding='utf-8'))['phoneme_id_map']
banks = defaultdict(list)
# One vowel-free timing span per blank. Short pauses keep Noa from
# attaching the nasal sound to the previous or following Hebrew word.
# With Noa at the learning rate, 26 nasal phones produce about 0.75 s of sound.
HUM = 'm' * 26


def ipa(words):
    """Compact notes for the voice. Uppercase vowels mark stress."""
    out = re.sub('[AEIOU]', lambda m: 'ˈ' + m[0].lower(), words)
    out = out.translate(str.maketrans({'S': 'ʃ', 'x': 'χ', 'r': 'ʁ', 'g': 'ɡ', 'y': 'j', "'": 'ʔ', 'c': 'ts', 'Z': 'ʒ'}))
    assert set(out) <= PHONES.keys(), out
    assert all(w.strip('.') == HUM or (re.search('[aeiou]', w) and w.count('ˈ') <= 1)
               for w in out.split()), out
    return out


def add(game, levels, group, question, text, sound, clue, answer, others, extra='-'):
    need = max(min(3, int(ch) + 1) for ch in levels)
    assert len(set(others)) == len(others) and answer not in others and len(others) >= need, (text, answer)
    if sound:
        assert len(text.split()) == len(sound.split()), (text, sound)
    banks[game].append('\t'.join([levels, group, question, text.replace('\n', '~'), ipa(sound) or '-', clue, answer, '|'.join(others), extra]))


# Country, capital, pin longitude and latitude, then the Natural Earth country key.
regions = {
    'אסיה/Asya': """
ישראל/yisra'El ירושלים/yeruSalAyim 35.2 31.8 isr
יפן/yapAn טוקיו/tOkyo 139.7 35.7 jpn
הודו/hOdu ניו_דלהי/nyU_dElhi 77.2 28.6 ind
סין/sIn בייג׳ינג/bEyZiŋg 116.4 39.9 chn
ירדן/yardEn עמאן/amAn 35.9 32 jor
תאילנד/tAyland בנגקוק/baŋkOk 100.5 13.8 tha
נפאל/nepAl קטמנדו/katmandU 85.3 27.7 npl
קוריאה_הדרומית/korE'a_hadromIt סיאול/se'Ul 127 37.6 kor
""",
    'אירופה/erOpa': """
איטליה/itAlya רומא/rOma 12.5 41.9 ita
צרפת/carfAt פריז/parIz 2.4 48.9 fra
גרמניה/germAnya ברלין/berlIn 13.4 52.5 deu
ספרד/sfarAd מדריד/madrId -3.7 40.4 esp
פורטוגל/portugAl ליסבון/lisbOn -9.14 38.72 prt
פולין/pOlin ורשה/vArSa 21 52.2 pol
יוון/yavAn אתונה/atUna 23.7 38 grc
אוסטריה/Ostrya וינה/vIna 16.4 48.2 aut
נורווגיה/norvEgya אוסלו/Oslo 10.8 59.9 nor
""",
    'אפריקה/afrIka': """
מרוקו/marOko רבאט/rabAt -6.8 34 mar
קניה/kEnya ניירובי/nayrObi 36.8 -1.3 ken
אתיופיה/etyOpya אדיס_אבבה/adIs_abAba 38.8 9 eth
גאנה/gAna אקרה/akra -0.2 5.6 gha
סנגל/senegAl דקר/dakAr -17.444 14.694 sen
ניגריה/nigErya אבוג׳ה/abUdZa 7.5 9.1 nga
תוניסיה/tunIsya תוניס/tUnis 10.2 36.8 tun
""",
    'אמריקה_הצפונית/amErika_hacfonIt': """
קנדה/kAnada אוטווה/Otava -75.7 45.4 can
ארצות_הברית/arcOt_habrIt וושינגטון/vASiŋton -77 38.9 usa
מקסיקו/mEksiko מקסיקו_סיטי/mEksiko_sIti -99.1 19.4 mex
קובה/kUba הוואנה/havAna -82.4 23.1 cub
ג׳מייקה/dZamEyka קינגסטון/kIŋston -76.8 18 jam
""",
    'אמריקה_הדרומית/amErika_hadromIt': """
ברזיל/brazIl ברזיליה/brazIlya -47.9 -15.8 bra
ארגנטינה/argentIna בואנוס_איירס/bwEnos_Ayres -58.4 -34.6 arg
פרו/perU לימה/lIma -77 -12 per
צ׳ילה/tSIle סנטיאגו/santyAgo -70.7 -33.5 chl
קולומביה/kolUmbya בוגוטה/bogotA -74.1 4.7 col
אורוגוואי/urugwAy מונטווידאו/montevide'o -56.2 -34.9 ury
""",
    'אוקיאניה/okeyAnya': """
אוסטרליה/ostrAlya קנברה/kAnbera 149.1 -35.3 aus
ניו_זילנד/nyU_zIland ולינגטון/vEliŋton 174.8 -41.3 nzl
פיג׳י/fIdZi סובה/sUva 178.4 -18.1 fji
סמואה/samO'a אפיה/apI'a -171.767 -13.833 wsm
"""
}


def term(raw):
    return raw.replace('_', " ").split('/')


def world(previews):
    nations = []
    for region, rows in regions.items():
        for line in rows.strip().splitlines():
            country, city, lon, lat, iso = line.split()
            nations.append((term(country), term(city), term(region), ','.join((lon, lat, iso))))
    countries, cities, _, _ = zip(*nations)
    for column in [countries, cities]:
        assert len(column) == len(set(name for name, _ in column))
        previews.update(column)
    for country, city, region, point in nations:
        name, capital, place = country[0], city[0], region[0]
        stem = 'world_' + point.split(',')[2]
        banks['continents'].append('\t'.join([name, ipa(country[1]), place, ipa(region[1]), stem]))
        add('capitals', '123', name, 'city', *country,
            'הבירה נמצאת ב' + place + ' ושמה מתחיל באות ' + capital[0],
            capital, [c[0] for c in cities if c != city], point)
        add('capitals', '23', name, 'country', *city, 'המדינה נמצאת ב' + place, name,
            [c[0] for c in countries if c != country], point)


pairs = [
    ('מה מכסה את גופו של בעל החיים?', "דוב/dOv פרווה/parvA נחש/naxAS קשקשים/kaskasIm צב/cAv שריון/SiryOn קיפוד/kipOd קוצים/kocIm יונה/yonA נוצות/nocOt"),
    ('מי הגור של בעל החיים?', "כבשה/kivsA טלה/talE פרה/parA עגל/Egel סוסה/susA סייח/sAyax תרנגולת/tarnegOlet אפרוח/efrOax אתון/atOn עַיִר/Ayir"),
    ('איזה קול משמיע בעל החיים?', "כלב/kElev נביחה/nevixA חתול/xatUl יללה/yelalA אריה/aryE שאגה/Se'agA סוס/sUs צהלה/cahalA חמור/xamOr נעירה/ne'irA"),
    ('מה הפעולה המקובלת בכלי?', "מספריים/misparAyim גזירה/gzirA מחט/mAxat תפירה/tfirA עיפרון/iparOn כתיבה/ktivA מסור/masOr ניסור/nisUr מטאטא/matatE טאטוא/titU"),
    ('מה חלק מן השלם?', "ספר/sEfer עמוד/amUd עץ/Ec ענף/anAf בית/bAyit גג/gAg אופניים/ofanAyim דוושה/davSa חולצה/xulcA שרוול/SarvUl"),
    ('איך קוראים לקבוצה?', "דגים/dagIm להקה/lahakA כבשים/kvasIm עדר/Eder דבורים/dvorIm נחיל/naxIl גמלים/gmalIm שיירה/SayarA ענבים/anavIm אשכול/eSkOl"),
    ('חפשו את התכונה ההפוכה', "רחב/raxAv צר/cAr ריק/rEk מלא/malE רך/rAx קשה/kaSE עמוק/amOk רדוד/radUd מהיר/mahIr איטי/itI גבוה/gavOa נמוך/namUx"),
    ('מה המילה הקרובה במשמעות?', "ירח/yarEax לבנה/levanA שמש/SEmeS חמה/xamA מתנה/matanA שי/SAy עץ/Ec אילן/ilAn שביל/SvIl נתיב/natIv"),
    ('מה הפעולה מבטלת?', "לחמם/lexamEm קור/kOr להאיר/leha'Ir חושך/xOSex לייבש/leyabES רטיבות/retivUt להרגיע/lehargI'a מתח/mEtax לנקות/lenakOt לכלוך/lixlUx"),
    ('באילו יחידות מודדים?', "זמן/zmAn שניות/SniyOt אורך/Orex מטרים/metrIm מסה/masA גרמים/gramIm נפח/nEfax ליטרים/litrIm טמפרטורה/temperatUra מעלות/ma'alOt")
]


def relations(previews):
    families = []
    for clue, words in pairs:
        entries = [term(w) for w in words.split()]
        families.append((clue, list(zip(entries[::2], entries[1::2]))))
    for clue, group in families:
        for a, b in group:
            pair = a[0] + ' ← ' + b[0]
            sound = a[1] + ' mul ' + b[1]
            previews[pair] = sound
            previews[b[0]] = b[1]
            for c, d in group:
                if a == c:
                    continue
                add('word_relations', '123', clue, 'word', pair + '\n' + c[0] + ' ← ?', sound + ' ' + c[1] + ' mul mA',
                    clue, d[0], [v[0] for _, v in group if v not in (b, d)])
                add('word_relations', '23', clue, 'pair', pair, sound, clue, c[0] + ' ← ' + d[0],
                    [x[0] + ' ← ' + y[0] for other, g in families if other != clue for x, y in g])


# Each line holds a complete sentence, its pronunciation with blanks, the competing words,
# and a clue. Derive the correct choice from the same positions used for the display.
completions = """
[ירד] גשם ולכן פתחנו [מטרייה]./_ gESem velaxEn patAxnu _/נעצר, מטרייה|ירד, תנור|נעצר, תנור/מה פותחים כשיורד גשם?
הכוס הייתה [ריקה] עד שאבא [מילא] אותה./hakOs hayta _ ad Se'Aba _ otA/מלאה, מילא|ריקה, רוקן|מלאה, שבר/מה משתנה כשמוזגים מים לכוס?
בחדר היה [חשוך] ולכן הדלקתי את [האור]./baxEder hayA _ velaxEn hidlAkti et _/מואר, האור|חשוך, הברז|מואר, הברז/מה עוזר לנו לראות?
החלה הייתה [חמה] ולכן חיכינו עד [שתתקרר]./haxalA hayta _ velaxEn xikInu ad _/קרה, שתתקרר|חמה, שתתחמם|קטנה, שתתקרר/מה קורה לחלה אחרי שמוציאים אותה מהתנור?
הדלת הייתה [נעולה] ולכן חיפשתי את [המפתח]./hadElet hayta _ velaxEn xipAsti et _/פתוחה, המפתח|נעולה, הכרית|פתוחה, הכרית/מה עוזר לפתוח דלת?
העיפרון [נשבר] ולכן חידדתי אותו [במחדד]./ha'iparOn _ velaxEn xidAdti otO _/נשבר, במחק|נעלם, במחדד|נעלם, במחק/באיזה כלי מחדדים עיפרון?
רצינו [לשמוע] את השיר טוב יותר ולכן [הגברנו] את הקול./racInu _ et haSIr tov yotEr velaxEn _ et hakOl/לשמוע, כיבינו|לצייר, הגברנו|לצייר, כיבינו/המילה ולכן מצביעה על תוצאה
הדרך הייתה [ארוכה] ולכן בחרנו בקיצור כדי [לחסוך] זמן./hadErex hayta _ velaxEn baxArnu bekicUr kedEy _ zmAn/ארוכה, לבזבז|חסומה, לבזבז|קצרה, להכפיל/לשם מה מחפשים קיצור דרך?
למרות שדני [מיהר] לתחנה הוא [החמיץ] את האוטובוס./lamrOt SedAni _ lataxanA hu _ et ha'Otobus/מיהר, הספיק לתפוס|איחר, החמיץ|מיהר, מיהר/אחרי המילה למרות מצפים לתוצאה מפתיעה
הספר היה [מעניין] כל כך עד שלא [הפסקתי] לקרוא בו./hasEfer hayA _ kol kAx ad SelO _ likrO bo/מעניין, התחלתי|משעמם, הפסקתי|ארוך, הצלחתי/חפשו מה גורם לרצות להמשיך לקרוא
הילדים [רצו] לבנות סוכה יחד, אבל [חסרו] להם קרשים ולכן [ביקשו] עזרה./hayeladIm _ livnOt sukA yAxad avAl _ lahEm kraSIm velaxEn _ ezrA/רצו, נשארו, דחו|סירבו, חסרו, דחו|רצו, הספיקו, ביקשו/איזה קושי מצדיק בקשת עזרה?
אף שהשביל היה [תלול], עלינו [בזהירות] והגענו לפסגה [בשלום]./af SehaSvIl hayA _ alInu _ vehigAnu lapisgA _/תלול, בזהירות, בירידה|תלול, למטה, בשלום|מישורי, בירידה, למטה/באיזה כיוון נמצאת הפסגה?
רחל [שכחה] את הכריך בבית ולכן נשארה [רעבה] עד שחברתה [כיבדה] אותה בפירות./raxEl _ et hakarIx babAyit velaxEn niS'arA _ ad SexavertA _ otA beferOt/אכלה, שבעה, מנעה|שכחה, שבעה, מנעה|אכלה, רעבה, מנעה/מה חסר לרחל ומה עשתה החברה?
מכיוון שהספרייה [נסגרה], נאלצנו [לדחות] את הביקור ולבוא [למחרת]./mikevAn SehasifriyA _ ne'elAcnu _ et habikUr velavO _/נסגרה, להקדים, אתמול|נפתחה, לדחות, אתמול|נסגרה, לבטל, אתמול/בדקו מה קרה קודם ומה יקרה אחר כך
ככל שהתרחקנו מן העיר, הבתים נראו [קטנים] יותר, אף שגודלם [האמיתי] לא [השתנה]./kexOl SehitraxAknu min ha'Ir habatIm nir'U _ yotEr af SegodlAm _ lo _/גדולים, האמיתי, השתנה|קטנים, האמיתי, נשאר|גבוהים, החדש, נשאר/חשבו על ההבדל בין מראה מרחוק לגודל במציאות
הרוח הייתה [חזקה] ולכן [סגרנו] את החלון./harUax hayta _ velaxEn _ et haxalOn/חלשה, סגרנו|חזקה, פתחנו|חלשה, פתחנו/מה עושים כשהרוח נושבת בחוזקה?
השעון [עצר] ולכן החלפנו בו את [הסוללה]./haSa'On _ velaxEn hexlAfnu bo et _/עצר, הכיסא|צילצל, הסוללה|עצר, הכפית/מה מפעיל שעון קיר?
הספר היה [כבד] מדי ולכן [הנחתי] אותו על השולחן./hasEfer hayA _ midAy velaxEn _ otO al haSulxAn/קל, הנחתי|כבד, הרמתי|קל, זרקתי/מה עושים כשחפץ כבד מדי ביד?
החלב עמד בחוץ זמן [רב] ולכן [החמיץ]./haxalAv amAd baxUc zmAn _ velaxEn _/קצר, החמיץ|רב, קפא|קצר, התחמם/מה קורה לחלב שנשאר בחום?
אף שהבוקר היה [קריר], לקראת הצהריים [התחמם] האוויר והסרנו את [הסוודרים]./af SehabOker hayA _ likrAt hacohorAyim _ ha'avIr vehesArnu et _/חם, התחמם, הסוודרים|קריר, התקרר, הסוודרים|קריר, התחמם, הכובעים/מתי מורידים סוודר?
מכיוון שהגשר היה [חסום], הנהג [עקף] את הנחל ונסע בדרך [חלופית]./mikevAn SehagESer hayA _ hanahAg _ et hanAxal venasA badErex _/פתוח, עקף, חלופית|חסום, חצה, חלופית|חסום, עקף, חסומה/איך מגיעים כשהדרך הרגילה סגורה?
נועה [שמרה] על השקט בחדר כדי לא [להעיר] את אחיה [הישן]./nO'a _ al haSEket baxEder kedEy lo _ et axIha _/שמרה, להעיר, הער|הרעישה, להעיר, הישן|שמרה, להצחיק, הישן/מדוע שומרים על שקט?
למרות שההסבר היה [קצר], כל התלמידים [הבינו] אותו ופתרו את התרגיל [בקלות]./lamrOt SehahesbEr hayA _ kol hatalmidIm _ otO ufatrU et hatargIl _/ארוך, שכחו, בקלות|קצר, הבינו, בקושי|קצר, שכחו, בקושי/בדקו את הקשר בין ההבנה לפתרון
כאשר הנר [כבה], החדר נעשה [אפל] והדלקנו [גפרור] חדש./ka'aSEr hanEr _ haxEder na'asA _ vehidlAknu _ xadAS/דלק, אפל, גפרור|כבה, בהיר, גפרור|כבה, אפל, מים/מה קורה כשהאור נעלם?
הגנן [השקה] את הערוגה מדי בוקר עד שהשתילים [צמחו] וכיסו את [האדמה]./haganAn _ et ha'arugA midEy bOker ad SehaStilIm _ vexisU et _/השקה, נבלו, האדמה|עקר, צמחו, האדמה|השקה, צמחו, הגג/מה עוזר לצמחים לגדול?
""".strip().splitlines()


def blanks():
    for row in completions:
        original, spoken, choices, clue = row.split('/')
        parts = re.findall(r'\[([^]]+)\]', original)
        text = re.sub(r'\[[^]]+\]', '___', original)
        # Keep a space in multiword options distinct from the blank separator.
        assert len(parts) == spoken.count('_')
        add('complete_sentence', '123' if len(parts) == 2 else '23', text, 'fill', text,
            spoken.replace('_', f'...{HUM}...').strip('.'), clue, ', '.join(parts), choices.split('|'))


# Original story openings with one consequence and three incompatible continuations.
stories = """
יעל ניצחה בתחרות הריצה./ya'El nicxA betaxarUt haricA/היא חצתה את הקו לפני כולם|כל הרצים הקדימו אותה|היא לא השתתפה בריצה|היא סיימה במקום האחרון/מי מקדים את מי?
הגשם נמשך כל הטיול ולא היה לנו מחסה./hagESem nimSAx kol hatiyUl velo hayA lAnu maxasE/חזרנו רטובים הביתה|הגשם פסק לפני שיצאנו|נשארנו יבשים מתחת לגג|כל היום היה יבש/מחסה מגן מפני הגשם
לכל ילד חילקו בדיוק שני תמרים./lexOl yEled xilkU bediyUk SnEy tmarIm/גם משה קיבל זוג תמרים|אף ילד לא קיבל תמר|רק ילד אחד קיבל תמר|משה קיבל שלושה תמרים/זוג פירושו שניים
האור בחדר כבה ולא היה חלון./ha'Or baxEder kavA velo hayA xalOn/הדלקנו פנס כדי לראות|אור נכנס מבעד לחלון|פתחנו את החלון הגדול|האור נשאר דולק ברצף/מאין יכול להגיע אור לחדר?
לא נותר אפילו כיסא פנוי באולם./lo notAr afIlu kisE panUy ba'ulAm/חיפשנו מקום לעמוד בו|כל הכיסאות היו ריקים|ישבנו על הכיסאות הפנויים|איש לא ישב באולם/מה פירוש המילה פנוי?
אורי החזיר לספרייה את כל הספרים ששאל./Uri hexzIr lasifriyA et kOl hasfarIm SeSa'Al/לא נשאר אצלו ספר מושאל|ספר אחד נשאר אצלו|הוא שמר אצלו את כולם|הוא החזיר רק חלק מהם/שימו לב למילה כל
נגה התאמנה בחליל מדי יום עד שניגנה בלי לטעות./nOga hit'amnA baxalIl midEy yOm ad SenignA bli lit'Ot/לבסוף הצליחה לנגן במדויק|היא מעולם לא ניגנה|גם בסוף טעתה בכל צליל|היא התאמנה רק פעם אחת/מה השתנה בעקבות האימון?
השיעור התחיל לפני שהגענו לכיתה./haSi'Ur hitxIl lifnEy SehigAnu lakitA/פספסנו את תחילת השיעור|ישבנו בכיתה מתחילתו|הגענו לפני תחילת השיעור|לא התקיים שיעור כלל/סדרו את שני האירועים בזמן
אף אחד מהילדים לא הצליח לפתור את החידה לבדו./af exAd mehayeladIm lo hiclIax liftOr et haxidA levadO/הם החליטו לנסות יחד|כל אחד פתר אותה בעצמו|רק ילד אחד פתר לבד|לכולם היה קל לפתור לבד/מה טרם ניסו כקבוצה?
אבא יצא לחנות רק אחרי שהבדיל על היין./Aba yacA laxanUt rak axarEy SehevdIl al hayAyin/ההבדלה קדמה ליציאה|היציאה קדמה להבדלה|אבא לא יצא מהבית|אבא לא הבדיל כלל/מה משמעות המילים רק אחרי?
החנות הייתה סגורה בכל פעם שהגענו אליה./haxanUt hayta sgurA bexOl pA'am SehigAnu elEha/אף פעם לא מצאנו אותה פתוחה|בביקור האחרון הייתה פתוחה|תמיד נכנסנו וקנינו|היא אף פעם לא נסגרה/חפשו ניסוח אחר לביטוי בכל פעם
רק מי שהביא אישור נכנס לבריכה, ויוסף נכנס./rak mi SehevI iSUr nixnAs labrexA veyosEf nixnAs/יוסף הביא אישור|יוסף נכנס בלי אישור|איש לא הביא אישור|יוסף נשאר בחוץ/מה היה התנאי לכניסה?
לא כל הילדים סיימו את המשימה, אך איש מהם לא ויתר./lo kol hayeladIm siyemU et hamesimA ax iS mehEm lo vitEr/לפחות ילד אחד עדיין עבד|כולם סיימו את המשימה|אחד הילדים ויתר|כולם ויתרו מיד/מה נובע מהמילים לא כל?
כל מי שעל הבמה לובש לבן. דן לובש כחול בלבד./kol mi Se'al habamA lovES lavAn dAn lovES kaxOl bilvAd/דן אינו על הבמה|דן עומד על הבמה|דן לבוש גם בלבן|על הבמה לובשים רק כחול/האם דן עומד בתנאי?
רועי גבוה מעידו, ועידו גבוה מיונתן./ro'I gavOa me'Ido ve'Ido gavOa miyonatAn/רועי גבוה מיונתן|יונתן גבוה מרועי|עידו גבוה מרועי|שלושתם באותו גובה/השוו בין שלושת הגבהים לפי הסדר
בסל יש רק תפוחים ואגסים. מיכל הוציאה פרי שאינו תפוח./basAl yES rak tapuxIm ve'agasIm mixAl hocI'a prI Se'eynO tapUax/מיכל הוציאה אגס|מיכל הוציאה בננה|מיכל הוציאה תפוח|הסל היה ריק/מה עוד נשאר באפשרויות?
הרכבת יוצאת בשמונה בדיוק, ותמר הגיעה לתחנה בשמונה ועשרה./harakEvet yocEt biSmonE bediyUk vetamAr higI'a lataxanA biSmonE va'asarA/תמר איחרה לרכבת|תמר הקדימה לרכבת|הרכבת חיכתה לתמר|תמר עלתה בשמונה/השוו בין שעת היציאה לשעת ההגעה
אף תלמיד בכיתה אינו נמוך ממטר ועשרים./af talmId bakitA eynO namUx mimEter ve'esrIm/גובה כל תלמיד לפחות מטר ועשרים|יש תלמיד נמוך ממטר|כל התלמידים נמוכים ממטר|רק תלמיד אחד גבוה ממטר/מה משמעות המילים אף תלמיד אינו?
אילו ירד גשם, היינו נשארים בבית. יצאנו לטייל בחוץ./Ilu yarAd gESem hayInu niS'arIm babAyit yacAnu letayEl baxUc/לא ירד גשם|ירד גשם חזק|נשארנו כל היום בבית|לא יצאנו לטיול/מה קרה בפועל?
בקופסה יש יותר גולות ירוקות מכחולות, ויש שלוש כחולות./bakufsA yES yotEr gulOt yerukOt mikxulOt veyES SalOS kxulOt/יש לפחות ארבע גולות ירוקות|יש שתי גולות ירוקות|יש בדיוק שלוש ירוקות|אין גולות ירוקות כלל/מה פירוש יותר משלוש?
או שאורי שכח את המעיל בבית, או שהוא השאיר אותו בכיתה. המעיל אינו בבית./o Se'Uri SaxAx et hame'Il babAyit o SehU hiS'Ir otO bakitA hame'Il eynO babAyit/המעיל נשאר בכיתה|המעיל נמצא בבית|אורי לובש את המעיל|המעיל אבד בדרך/כשאפשרות אחת נפסלת, מה נשאר?
כל הכלים במדף העליון עשויים זכוכית. הכוס הזאת עשויה פלסטיק./kol hakelIm bamadAf ha'elyOn asuyIm zxuxIt hakOs hazOt asuyA plAstik/הכוס אינה במדף העליון|הכוס נמצאת במדף העליון|הכוס עשויה זכוכית|במדף העליון יש רק פלסטיק/האם הכוס מתאימה לתנאי של המדף העליון?
דוד סיים את הספר לפני יעל, ויעל סיימה אותו לפני שירה./davId siyEm et hasEfer lifnEy ya'El veya'El siymA otO lifnEy SIra/דוד סיים ראשון מבין השלושה|שירה סיימה לפני דוד|יעל סיימה ראשונה|שלושתם סיימו יחד/סדרו את שלושתם מן הראשון אל האחרון
רק בימי שלישי פתוח חוג הציור, והיום יום רביעי./rak bimEy SliSI patUax xUg haciyUr vehayOm yOm revi'I/היום אין חוג ציור|היום מתקיים חוג ציור|חוג הציור פתוח כל יום|אתמול היה יום חמישי/בדקו איזה יום היום
""".strip().splitlines()


def endings():
    for i, row in enumerate(stories):
        text, sound, choices, clue = row.split('/')
        answer, *wrong = choices.split('|')
        add('next_sentence', '12' if i < 5 else '123' if i < 10 else '23',
            text, 'next', text, sound, clue, answer, wrong)


passages = """
לפני שבת אפה יוסי חלות. אחת נשארה בבית ואת השנייה נתן לשכן./lifnEy SabAt afA yOsi xalOt axAt niS'arA babAyit ve'et haSniyA natAn laSaxEn
מי קיבל חלה מיוסי?/mi kibEl xalA miyOsi/השכן|הגנן|המוכר|הנהג/חפשו את המילה נתן
איזה פרט חסר בקטע?/Eyze prat xasEr bakEta/באיזו שעה אפה יוסי|מי אפה את החלות|למי נתן חלה|מה נשאר בבית/על אילו שאלות אפשר לענות מהכתוב?

בגינה גדלו מלפפונים ירוקים ועגבניות. מיכל קטפה רק את הירקות האדומים לסלט./baginA gadlU melafefonIm yerukIm ve'agvaniyOt mixAl katfA rak et hayerakOt ha'adumIm lasalAt
למה נועדו הירקות שקטפה?/lEma no'adU hayerakOt SekatfA/לסלט|למיץ|למרק|לקישוט/חפשו את המילה האחרונה
מה נשאר בוודאות בגינה?/ma niS'Ar bevada'Ut baginA/המלפפונים הירוקים|כל העגבניות|הסלט המוכן|רק הירקות האדומים/איזה צבע לא נבחר?

בכל בוקר קרא דן פרק בספר. ביום רביעי החזיר אותו לספרייה לפני שהספיק לקרוא./bexOl bOker karA dAn pErek basEfer beyOm revi'I hexzIr otO lasifriyA lifnEy SehispIk likrO
לאן החזיר דן את הספר?/le'An hexzIr dAn et hasEfer/לספרייה|לכיתה|לחנות|לבית/מצאו את היעד במשפט השני
במה היה יום רביעי שונה?/bamE hayA yOm revi'I SonE/דן לא קרא בספר|דן קרא שני פרקים|דן קנה ספר|דן התחיל ספר חדש/מה קרה לפני שהספיק לקרוא?

רות חיפשה צל בחצר. היא ישבה מתחת לעץ עד שהשמש שקעה./rUt xipsA cEl baxacEr hi yaSvA mitAxat la'Ec ad SehaSEmeS Sak'A
היכן ישבה רות?/heyxAn yaSvA rUt/מתחת לעץ|על הגג|ליד הים|בתוך הבית/חפשו את המילה מתחת
מדוע בחרה רות בעץ?/madUa baxrA rUt ba'Ec/כדי לשבת בצל|כדי לשחות|כדי לתקן את הגג|כדי לחפש שמש/מה רות חיפשה בתחילה?

ביום ראשון קנה דוד שתיל. למחרת שתל אותו ליד השער. בכל ערב השקה אותו./beyOm riSOn kanA davId SatIl lemoxorAt SatAl otO leyAd haSA'ar bexOl Erev hiSkA otO
ליד מה נשתל השתיל?/leyAd ma niStAl haSatIl/ליד השער|ליד הבאר|ליד החלון|ליד הספסל/קראו את המשפט האמצעי
באיזה יום שתל דוד את השתיל?/be'Eyze yOm SatAl davId et haSatIl/ביום שני|ביום ראשון|ביום שלישי|ביום שישי/למחרת הוא היום שאחרי יום הקנייה

בחלון הספרייה תלו שלט. הספרייה תיפתח מחר במקום היום בגלל שיפוצים./baxalOn hasifriyA talU SElet hasifriyA tipatAx maxAr bimkOm hayOm biglAl SipucIm
מה היה בחלון הספרייה?/ma hayA bexalOn hasifriyA/שלט|שעון|ספר|סולם/מה תלו?
מה מטרת השלט?/ma matrat haSElet/להודיע על שינוי במועד הפתיחה|למכור ספרים|לגייס עובדים|לבקש ספרים בחזרה/מה כדאי למבקרים לדעת לפני שיבואו?

הילדים מילאו שתי קערות במים. קערה אחת הניחו בשמש ואת השנייה בצל. בערב בדקו כמה מים נשארו./hayeladIm mil'U StEy ke'arOt bemAyim ke'arA axAt henIxu baSEmeS ve'et haSniyA bacEl ba'Erev badkU kAma mAyim niS'arU
מתי בדקו את כמות המים?/matAy badkU et kamUt hamAyim/בערב|בלילה|בבוקר|בצהריים/חפשו את מילת הזמן
מה לא נאמר בקטע?/ma lo ne'emAr bakEta/באיזו קערה נשארו יותר מים|כמה קערות היו|היכן הניחו את הקערות|מה שמו בקערות/האם כתובות תוצאות הבדיקה?

תחילה הכינה תמר את הבצק. בזמן שתפח, ערכה את השולחן. רק אחר כך קלעה את החלות./txilA hexIna tamAr et habacEk bizmAn SetafAx arxA et haSulxAn rak Axar kAx kal'A et haxalOt
מה הכינה תמר תחילה?/ma hexIna tamAr txilA/את הבצק|את הסלט|את המרק|את המיץ/תחילה פירושו בהתחלה
מה כבר היה מוכן כשהתחילה לקלוע?/ma kvar hayA muxAn kSehitxIla liklO'a/השולחן הערוך|החלות האפויות|הלחם הפרוס|הסלט הקצוץ/מה קרה בזמן שהבצק תפח?

בדרך הביתה מצא אלי ארנק על הספסל. הוא מסר אותו לאחראי על השבת אבדה בבית הספר./badErex habAyta macA Eli arnAk al hasafsAl hu masAr otO la'axra'I al haSavAt avedA bevEyt hasEfer
היכן נמצא הארנק?/heyxAn nimcA ha'arnAk/על הספסל|בכיס|על הכביש|על השולחן/חפשו את המילה מצא
למה מתייחסת המילה אותו?/lemA mityaxEset hamilA otO/לארנק|לספסל|לבית הספר|לאלי/מה היה אפשר למסור?

שירה ארזה כריך ומים לטיול. כשהגיעה לאוטובוס גילתה שהתיק נשאר בבית. אביה הביא אותו לתחנה./SIra arzA karIx umAyim latiyUl kSehigI'a la'Otobus giltA SehatIk niS'Ar babAyit avIha hevI otO lataxanA
מי הביא את התיק לתחנה?/mi hevI et hatIk lataxanA/אבא של שירה|הנהג|אחותה|המורה/מי עזר לשירה?
מה היה קורה אילו שירה יצאה עם התיק?/ma hayA korE Ilu SIra yac'A im hatIk/אביה לא היה צריך להביאו|הכריך היה נשאר בבית|הטיול היה מתבטל|לא היו לה מים/איזו בעיה הייתה נחסכת?

בבוקר אסף נועם עשרה אגוזים בחצר. בדרך הביתה חילק ארבעה לחברו ושמר את השאר בקערה./babOker asAf nO'am asarA egozIm baxacEr badErex habAyta xilEk arba'A lexaverO veSamAr et haSe'Ar bake'arA
מה אסף נועם בחצר?/ma asAf nO'am baxacEr/אגוזים|תפוחים|שקדים|אבנים/חפשו את הפריט במשפט הראשון
כמה אגוזים נשארו בקערה?/kAma egozIm niS'arU bake'arA/שישה|ארבעה|עשרה|שמונה/הפחיתו את הכמות שחילק מן הכמות שאסף

לפני הגשם הכניסה יעל את הכביסה מן המרפסת. רק חולצה אחת נשכחה בחוץ ונרטבה./lifnEy hagESem hixnIsa ya'El et hakvisA min hamirpEset rak xulcA axAt niSkexA baxUc venirtavA
מה שכחה יעל במרפסת?/ma SaxexA ya'El bamirpEset/חולצה אחת|מעיל כבד|שתי מגבות|כובע כחול/חפשו מה נשאר בחוץ
מדוע נרטבה החולצה?/madUa nirtavA haxulcA/כי היא נשארה בחוץ בגשם|כי יעל שטפה אותה|כי המרפסת הייתה מוצפת|כי הרוח הפילה כוס מים/מה קרה אחרי שיעל הכניסה את הכביסה?

בחנות הספרים היו שלושה מדפים: עליון לסיפורים, אמצעי לשירה ותחתון למדע. אורי חיפש ספר על כוכבים./baxanUt hasfarIm hayU SloSA madafIm elyOn lesipurIm emca'I leSirA vetaxtOn lemadA Uri xipEs sEfer al koxavIm
לאיזה נושא מיועד המדף האמצעי?/le'Eyze nosE meyu'Ad hamadAf ha'emca'I/לשירה|לסיפורים|למדע|לציור/קראו את החלוקה של שלושת המדפים
באיזה מדף כדאי לאורי לחפש?/be'Eyze madAf kedAy le'Uri lexapEs/במדף התחתון|במדף העליון|במדף האמצעי|מחוץ לחנות/לאיזה תחום שייך ספר על כוכבים?

שני אחים בנו מגדל מקוביות עץ. בכל פעם שהוסיפו קובייה צרה בתחתית, המגדל נפל. לבסוף שמו את הרחבות למטה./SnEy axIm banU migdAl mikubiyOt Ec bexOl pA'am SehosIfu kubiyA carA bataxtIt hamigdAl nafAl levasOf sAmu et harxavOt lemAta
ממה בנו האחים את המגדל?/mimA banU ha'axIm et hamigdAl/מקוביות עץ|מאבני פלסטיק|מקופסאות קרטון|מספרים עבים/חפשו את החומר במשפט הראשון
מה למדו האחים מן הניסיונות שלהם?/ma lamdU ha'axIm min hanisyonOt SelahEm/שצריך בסיס רחב למגדל יציב|שעדיף קוביות צרות למטה|שאי אפשר לבנות מגדל|שקוביות עץ כבדות מדי/איזה שינוי עזר למגדל לעמוד?

בכל ערב שבת מניח אבא שתי חלות על המפה הלבנה ומכסה אותן במפית רקומה./bexOl Erev SabAt menIax Aba StEy xalOt al hamapA halvanA umexasE otAn bemapIt rekumA
במה מכסים את החלות?/bamE mexasIm et haxalOt/במפית רקומה|בצלחת כסף|במגבת כחולה|בקערת עץ/חפשו את המילים האחרונות בקטע
כמה חלות מניח אבא על השולחן?/kAma xalOt menIax Aba al haSulxAn/שתיים|אחת|שלוש|ארבע/בדקו את המספר במשפט הראשון

דנה ציירה מפה של השכונה כדי להסביר לאורחת איך להגיע מן התחנה אל הבית. היא סימנה את הגינה ואת המאפייה בדרך./dAna ciyrA mapA Sel haSxunA kedEy lehasbIr la'orAxat eyx lehagI'a min hataxanA el habAyit hi simnA et haginA ve'et hama'afiyA badErex
לשם מה ציירה דנה את המפה?/leSEm ma ciyrA dAna et hamapA/כדי לעזור לאורחת למצוא את הדרך|כדי לתלות אותה בכיתה|כדי לספור את הבתים|כדי למכור אותה בחנות/חפשו את המילה כדי
אילו נקודות ציון הופיעו במפה?/Eylu nekudOt ciyUn hofI'u bamapA/הגינה והמאפייה|הספרייה והשוק|הבריכה והגשר|הנחל והיער/קראו את המשפט השני
""".strip().split('\n\n')


def reading():
    for section in passages:
        body, first, second = section.splitlines()
        text, sound = body.split('/')
        for levels, line in [('12', first), ('23', second)]:
            q, spoken, choices, clue = line.split('/')
            answer, *wrong = choices.split('|')
            add('passages', levels, text, 'read', text + '\n' + q, sound + ' ' + spoken, clue, answer, wrong)


def counters():
    for level, limit in enumerate([5, 9, 12]):
        for total in range(2, limit + 1):
            for known in range(1, total):
                for side in (0, 1):
                    answer = total - known
                    group = f'{total}/{known}'
                    others = [str(n) for n in range(1, limit + 1) if n != answer]
                    add('dot_puzzles', str(level), group, 'count', f'{total} {known} {side}', '',
                        'ספרו כמה נקודות צריך להוסיף כדי לקבל את הכמות למעלה',
                        str(answer), others, 'dots')


# Answer vocabulary in first-use order, including distractors. Reuse a reading
# for a word only within these exercises. Hebrew spelling alone is ambiguous.
completion_words = """
ירד/yarAd מטרייה/mitriyA נעצר/ne'ecAr תנור/tanUr
ריקה/rekA מילא/milE מלאה/mele'A רוקן/rokEn שבר/SavAr
חשוך/xaSUx האור/ha'Or מואר/mu'Ar הברז/habErez
חמה/xamA שתתקרר/SetitkarEr קרה/karA שתתחמם/SetitxamEm קטנה/ktanA
נעולה/ne'ulA המפתח/hamaftEax פתוחה/ptuxA הכרית/hakarIt
נשבר/niSbAr במחדד/bamexadEd במחק/bamaxAk נעלם/ne'elAm
לשמוע/liSmO'a הגברנו/higbArnu כיבינו/kibInu לצייר/lecayEr
ארוכה/arukA לחסוך/laxsOx לבזבז/levazbEz חסומה/xasumA קצרה/kcarA להכפיל/lehaxpIl
מיהר/mihEr החמיץ/hexmIc הספיק/hispIk לתפוס/litpOs איחר/ixEr
מעניין/me'anyEn הפסקתי/hifsAkti התחלתי/hitxAlti משעמם/meSa'amEm ארוך/arOx הצלחתי/hiclAxti
רצו/racU חסרו/xasrU ביקשו/bikSU נשארו/niS'arU דחו/daxU סירבו/servU הספיקו/hispIku
תלול/talUl בזהירות/bizehirUt בשלום/beSalOm בירידה/bayeridA למטה/lemAta מישורי/miSorI
שכחה/SaxexA רעבה/re'evA כיבדה/kibdA אכלה/axlA שבעה/sav'A מנעה/man'A
נסגרה/nisgerA לדחות/lidxOt למחרת/lemoxorAt להקדים/lehakdIm אתמול/etmOl נפתחה/niftexA לבטל/levatEl
קטנים/ktanIm האמיתי/ha'amitI השתנה/hiStanA גדולים/gdolIm נשאר/niS'Ar גבוהים/gvohIm החדש/haxadAS
חזקה/xazakA סגרנו/sagArnu חלשה/xalaSA עצר/acAr הסוללה/hasolelA הכיסא/hakisE צילצל/cilcEl הכפית/hakapIt
כבד/kavEd הנחתי/henAxti הרמתי/herAmti זרקתי/zarAkti רב/rAv קצר/kacAr קפא/kafA התחמם/hitxamEm
קריר/karIr הסוודרים/hasvEderim חם/xAm התקרר/hitkarEr הכובעים/hakova'Im חסום/xasUm עקף/akAf חלופית/xalufIt פתוח/patUax חצה/xacA
שמרה/SamrA להעיר/leha'Ir הישן/hayaSEn הער/ha'Er הרעישה/hir'ISa להצחיק/lehacxIk הבינו/hevInu בקלות/bekalUt שכחו/SaxexU בקושי/bekOSi
כבה/kavA אפל/afEl גפרור/gafrUr דלק/dalAk בהיר/bahIr השקה/hiSkA צמחו/camxU האדמה/ha'adamA נבלו/navlU עקר/akAr
"""

story_words = """
היא/hI חצתה/xactA את/et הקו/hakAv לפני/lifnEy כולם/kulAm כל/kol הרצים/haracIm הקדימו/hikdImu
אותה/otA לא/lO השתתפה/hiStatfA בריצה/baricA סיימה/siyemA במקום/bimkOm האחרון/ha'axarOn
חזרנו/xazArnu רטובים/retuvIm הביתה/habAyta הגשם/hagESem פסק/pasAk שיצאנו/SeyacAnu
נשארנו/niS'Arnu יבשים/yeveSIm מתחת/mitAxat לגג/lagAg היום/hayOm היה/hayA יבש/yavES
גם/gAm משה/moSE קיבל/kibEl זוג/zUg תמרים/tmarIm אף/af ילד/yEled תמר/tamAr רק/rAk אחד/exAd שלושה/SloSA
הדלקנו/hidlAknu פנס/panAs כדי/kedEy לראות/lir'Ot אור/Or נכנס/nixnAs מבעד/mibA'ad לחלון/laxalOn
פתחנו/patAxnu החלון/haxalOn הגדול/hagadOl דולק/dolEk ברצף/berEcef
חיפשנו/xipAsnu מקום/makOm לעמוד/la'amOd בו/bO הכיסאות/hakis'Ot היו/hayU ריקים/rekIm
ישבנו/yaSAvnu על/al הפנויים/hapnuyIm איש/IS ישב/yaSAv באולם/ba'ulAm
אצלו/eclO ספר/sEfer מושאל/muS'Al הוא/hU שמר/SamAr החזיר/hexzIr חלק/xElek מהם/mehEm
לבסוף/levasOf הצליחה/hiclIxa לנגן/lenagEn במדויק/bimduyAk מעולם/me'olAm ניגנה/nignA
בסוף/basOf טעתה/ta'atA בכל/bexOl צליל/clIl התאמנה/hit'amnA פעם/pA'am אחת/axAt
פספסנו/pisfAsnu תחילת/txilAt השיעור/haSi'Ur בכיתה/bakitA מתחילתו/mitxilatO
הגענו/higAnu התקיים/hitkayEm שיעור/Si'Ur כלל/klAl
הם/hEm החליטו/hexlItu לנסות/lenasOt יחד/yAxad פתר/patAr בעצמו/be'acmO לבד/levAd לכולם/lekulAm קל/kAl לפתור/liftOr
ההבדלה/hahavdalA קדמה/kadmA ליציאה/layeci'A היציאה/hayeci'A להבדלה/lahavdalA אבא/Aba יצא/yacA מהבית/mehabAyit הבדיל/hivdIl
מצאנו/macAnu בביקור/babikUr הייתה/haytA תמיד/tamId נכנסנו/nixnAsnu וקנינו/vekanInu
יוסף/yosEf הביא/hevI אישור/iSUr בלי/blI בחוץ/baxUc
לפחות/lefaxOt עדיין/adAyin עבד/avAd סיימו/siyemU המשימה/hamesimA הילדים/hayeladIm ויתר/vitEr ויתרו/vitrU מיד/miyAd
דן/dAn אינו/eynO הבמה/habamA עומד/omEd לבוש/lavUS בלבן/belavAn לובשים/lovSIm כחול/kaxOl
רועי/ro'I גבוה/gavOa מיונתן/miyonatAn יונתן/yonatAn מרועי/mero'I עידו/Ido שלושתם/SloStAm באותו/be'otO גובה/gOva
מיכל/mixAl הוציאה/hocI'a אגס/agAs בננה/banAna תפוח/tapUax הסל/hasAl ריק/rEk
איחרה/ixarA לרכבת/larakEvet הקדימה/hikdIma הרכבת/harakEvet חיכתה/xiktA לתמר/letamAr עלתה/altA בשמונה/biSmonE
תלמיד/talmId מטר/mEter ועשרים/ve'esrIm יש/yES נמוך/namUx ממטר/mimEter התלמידים/hatalmidIm נמוכים/nemuxIm
גשם/gESem חזק/xazAk יצאנו/yacAnu לטיול/latiyUl ארבע/arbA גולות/gulOt ירוקות/yerukOt שתי/StEy בדיוק/bediyUk שלוש/SalOS אין/Eyn
המעיל/hame'Il נמצא/nimcA אורי/Uri לובש/lovES אבד/avAd בדרך/badErex
הכוס/hakOs אינה/eynA במדף/bamadAf העליון/ha'elyOn נמצאת/nimcEt עשויה/asuyA זכוכית/zxuxIt פלסטיק/plAstik
דוד/davId סיים/siyEm מבין/mibEyn השלושה/haSloSA יעל/ya'El ראשונה/riSonA
חוג/xUg ציור/ciyUr מתקיים/mitkayEm הציור/haciyUr יום/yOm חמישי/xamiSI
"""

passage_words = """
השכן/haSaxEn הגנן/haganAn המוכר/hamoxEr הנהג/hanahAg
באיזו/be'Eyzo שעה/Sa'A אפה/afA יוסי/yOsi מי/mI החלות/haxalOt למי/lemI נתן/natAn חלה/xalA מה/mA בבית/babAyit
לסלט/lasalAt למיץ/lamIc למרק/lamarAk לקישוט/lekiSUt
המלפפונים/hamelafefonIm הירוקים/hayerukIm העגבניות/ha'agvaniyOt הסלט/hasalAt המוכן/hamuxAn הירקות/hayerakOt האדומים/ha'adumIm
לספרייה/lasifriyA לכיתה/lakitA לחנות/laxanUt לבית/labAyit
קרא/karA בספר/basEfer שני/SnEy פרקים/prakIm קנה/kanA התחיל/hitxIl חדש/xadAS
לעץ/la'Ec הגג/hagAg ליד/leyAd הים/hayAm בתוך/betOx הבית/habAyit
לשבת/laSEvet בצל/bacEl לשחות/lisxOt לתקן/letakEn לחפש/lexapEs שמש/SEmeS
השער/haSA'ar הבאר/habe'Er הספסל/hasafsAl
ביום/beyOm ראשון/riSOn שלישי/SliSI שישי/SiSI
שלט/SElet שעון/Sa'On סולם/sulAm
להודיע/lehodI'a שינוי/SinUy במועד/bemo'Ed הפתיחה/haptixA למכור/limkOr ספרים/sfarIm
לגייס/legayEs עובדים/ovdIm לבקש/levakES בחזרה/baxazarA
בערב/ba'Erev בלילה/balAyla בבוקר/babOker בצהריים/bacohorAyim
קערה/ke'arA יותר/yotEr מים/mAyim כמה/kAma קערות/ke'arOt היכן/heyxAn הניחו/henIxu הקערות/hake'arOt שמו/sAmu בקערות/bake'arOt
הבצק/habacEk המרק/hamarAk המיץ/hamIc
השולחן/haSulxAn הערוך/ha'arUx האפויות/ha'afuyOt הלחם/halExem הפרוס/haparUs הקצוץ/hakacUc
בכיס/bakIs הכביש/hakvIS
לארנק/la'arnAk לספסל/lasafsAl הספר/hasEfer לאלי/le'Eli
של/Sel שירה/SIra אחותה/axotA המורה/hamorA
אביה/avIha צריך/carIx להביאו/lehavi'O הכריך/hakarIx הטיול/hatiyUl מתבטל/mitbatEl לה/lA
אגוזים/egozIm תפוחים/tapuxIm שקדים/SkedIm אבנים/avanIm שישה/SiSA ארבעה/arba'A עשרה/asarA שמונה/SmonA
חולצה/xulcA מעיל/me'Il מגבות/magavOt כובע/kOva כי/kI נשארה/niS'arA בגשם/bagESem שטפה/SatfA המרפסת/hamirpEset מוצפת/mucEfet הרוח/harUax הפילה/hipIla כוס/kOs
לשירה/leSirA לסיפורים/lesipurIm למדע/lemadA לציור/leciyUr התחתון/hataxtOn האמצעי/ha'emca'I מחוץ/mixUc
מקוביות/mikubiyOt עץ/Ec מאבני/me'avnEy מקופסאות/mikufsa'Ot קרטון/kartOn מספרים/misfarIm עבים/avIm
שצריך/SecarIx בסיס/basIs רחב/raxAv למגדל/lamigdAl יציב/yacIv שעדיף/Se'adIf קוביות/kubiyOt צרות/carOt שאי/Se'I אפשר/efSAr לבנות/livnOt מגדל/migdAl שקוביות/SekubiyOt כבדות/kvedOt מדי/midAy
במפית/bemapIt רקומה/rekumA בצלחת/becalAxat כסף/kEsef במגבת/bemagEvet כחולה/kxulA בקערת/beke'arAt שתיים/StAyim
לעזור/la'azOr לאורחת/la'orAxat למצוא/limcO הדרך/hadErex לתלות/litlOt לספור/lispOr הבתים/habatIm בחנות/baxanUt
הגינה/haginA והמאפייה/vehama'afiyA הספרייה/hasifriyA והשוק/vehaSUk הבריכה/habrexA והגשר/vehagESer הנחל/hanAxal והיער/vehayA'ar
"""


def answer_readings(previews):
    vocabulary = (completion_words + story_words + passage_words).split()
    words = dict(term(w) for w in vocabulary)
    assert len(words) == len(vocabulary)
    # The standalone word לבית and the construct form in לבית הספר differ.
    # Likewise שני in שני פרקים is a quantity, while ביום שני names the day.
    previews.update({'לבית הספר': 'levEyt hasEfer', 'ביום שני': 'beyOm SenI'})
    choices = set()
    for game, rows in banks.items():
        if game in ('continents', 'dot_puzzles'):
            continue
        for row in rows:
            right, distractors = row.split('\t')[6:8]
            choices.update([right, *distractors.split('|')])
    for text in sorted(choices):
        if text not in previews:
            previews[text] = ' '.join(words[token.rstrip(',')] + (',' if token.endswith(',') else '')
                                      for token in text.split())
        pronunciation = ipa(previews[text])
        assert text == text.strip() and len(text.split()) == len(pronunciation.split()), text
        banks['readings'].append(text + '\t' + pronunciation)
    assert choices == previews.keys(), previews.keys() - choices


def opposites(previews):
    levels_data = [
        ('0', [
            ('גדול/gadOl', 'קטן/katAn', 'חפץ גדול מול חפץ קטן'),
            ('יום/yOm', 'לילה/lAyla', 'אור היום מול חושך הלילה'),
            ('פתוח/patUax', 'סגור/sagUr', 'דלת פתוחה מול דלת סגורה'),
            ('מלא/malE', 'ריק/rEk', 'כוס מלאה מול כוס ריקה'),
            ('חם/xAm', 'קר/kAr', 'מרק חם מול שלג קר'),
            ('שמח/samEax', 'עצוב/acUv', 'פנים שמחות מול פנים עצובות'),
            ('למעלה/lemAla', 'למטה/lemAta', 'כיוון מעלה מול כיוון מטה'),
            ('אור/Or', 'חושך/xOSex', 'כשמדליקים אור החושך נעלם'),
        ]),
        ('1', [
            ('ארוך/arOx', 'קצר/kacAr', 'חבל ארוך מול חבל קצר'),
            ('כבד/kavEd', 'קל/kAl', 'אבן כבדה מול נוצה קלה'),
            ('מהיר/mahIr', 'איטי/itI', 'ארנב מהיר מול צב איטי'),
            ('רטוב/ratUv', 'יבש/yavES', 'מגבת רטובה מול מגבת יבשה'),
            ('חדש/xadAS', 'ישן/yaSAn', 'ספר חדש מול ספר ישן'),
            ('חזק/xazAk', 'חלש/xalAS', 'רוח חזקה מול רוח חלשה'),
            ('נקי/nakI', 'מלוכלך/meluxlAx', 'חולצה נקייה מול חולצה מלוכלכת'),
            ('קרוב/karOv', 'רחוק/raxOk', 'מקום קרוב מול מקום רחוק'),
        ]),
        ('2', [
            ("נדיב/nadIv", "קמצן/kamcAn", 'מי שנותן בשמחה מול מי ששומר לעצמו'),
            ("עניו/anAv", "גאוותן/ga'avtAn", 'ענווה מול גאווה'),
            ("חרוץ/xarUc", "עצלן/aclAn", 'מי שעובד בהתמדה מול מי שמתעצל'),
            ("גלוי/galUy", "נסתר/nistAr", 'דבר שנראה לעין מול דבר חבוי'),
            ("זמני/zmanI", "קבוע/kavUa", 'דבר לזמן קצר מול דבר שנשאר תמיד'),
            ("מוקדם/mukdAm", "מאוחר/me'uxAr", 'להגיע לפני הזמן מול אחרי הזמן'),
            ("אמיץ/amIc", "פחדן/paxdAn", 'אומץ לב מול פחד'),
            ("עשיר/aSIr", "עני/anI", 'שפע גדול מול מחסור'),
        ]),
        ('3', [
            ("מופשט/mufSAt", "מוחשי/muxaSI", 'רעיון במחשבה מול דבר שאפשר לגעת בו'),
            ("יזום/yazUm", "אקראי/akra'I", 'פעולה מתוכננת מול דבר שקרה במקרה'),
            ("קבוע/kavUa", "ארעי/ara'I", 'דבר יציב מול דבר זמני וחולף'),
            ("מתון/matUn", "קיצוני/kiconI", 'דרך אמצע מאוזנת מול קצה קיצוני'),
            ("הכרחי/hexrexI", "מיותר/meyutAr", 'דבר שאי אפשר בלעדיו מול דבר שאין בו צורך'),
            ("גלוי/galUy", "סמוי/samUy", 'דבר גלוי לעין מול דבר סמוי ונסתר'),
            ("רווח/ravAx", "נדיר/nadIr", 'דבר שכיח ונפוץ מול דבר שכמעט לא נמצא'),
            ("חדשני/xadSanI", "שמרני/SamranI", 'גישה שמחדשת מול גישה שמשמרת את הקיים'),
        ]),
    ]
    for lvl, entries in levels_data:
        parsed = [(term(a), term(b), clue) for a, b, clue in entries]
        all_words = [w for pair in parsed for w in (pair[0], pair[1])]
        for w, sound in all_words:
            previews[w] = sound
        for idx, ((a, sa), (b, sb), clue) in enumerate(parsed):
            pool = [w for w, _ in all_words if w not in (a, b)]
            add('opposites', lvl, f'opp_{lvl}_{idx}', 'opposite', a, sa, clue, b, list(dict.fromkeys(pool)))
            add('opposites', lvl, f'opp_{lvl}_{idx}', 'opposite', b, sb, clue, a, list(dict.fromkeys(pool)))


def synonyms(previews):
    levels_data = [
        ('1', [
            ("גדול/gadOl", "ענק/anAk", 'שתי מילים שמתארות גודל רב'),
            ("קטן/katAn", "זעיר/za'Ir", 'שתי מילים שמתארות גודל קטן מאוד'),
            ("יפה/yafE", "נאה/na'E", 'שתי מילים שמתארות מראה יפה'),
            ("שמח/samEax", "עליז/alIz", 'שתי מילים שמתארות שמחה'),
            ("מהר/mahEr", "בזריזות/bizrizUt", 'שתי מילים שמתארות פעולה מהירה'),
            ("אהב/ahAv", "חיבב/xibEv", 'שתי מילים שמתארות אהבה וחיבה'),
            ("ביקש/bikES", "דרש/darAS", 'שתי מילים שמתארות פנייה ובקשה'),
            ("סיפר/sipEr", "הגיד/higId", 'שתי מילים שמתארות אמירה וסיפור'),
        ]),
        ('2', [
            ("ירח/yarEax", "לבנה/levanA", 'כך נקרא הירח גם במקורות'),
            ("שמש/SEmeS", "חמה/xamA", 'שם מקראי וחז״לי לשמש'),
            ("בית/bAyit", "מעון/ma'On", 'מקום מגורים ומשכן'),
            ("דרך/dErex", "נתיב/natIv", 'שביל ומסלול הליכה'),
            ("שקט/SEket", "דממה/dmamA", 'שלווה ללא רעש'),
            ("מתנה/matanA", "תשורה/tSurA", 'שי הניתן לאדם'),
            ("גשם/gESem", "מטר/matAr", 'מי גשמים היורדים מן השמים'),
            ("מלך/mElex", "שליט/SalIt", 'מי שמולך ומושל במדינה'),
        ]),
        ('3', [
            ("להתחיל/lehatxIl", "להחל/lehaxEl", 'פועל במשלב גבוה לפתיחת פעולה'),
            ("להסכים/lehaskIm", "להיאות/lehe'Ot", 'פועל במשלב גבוה להבעת הסכמה'),
            ("כמעט/kim'At", "כפסע/kefEsa", 'ביטוי ספרותי למרחק זעיר מדבר'),
            ("להסתכל/lehistakEl", "להתבונן/lehitbonEn", 'הבטה מעמיקה ותשומת לב'),
            ("להסתיר/lehastIr", "להצפין/lehacpIn", 'החבאה ושמירה במקום נסתר'),
            ("להפסיק/lehafsIk", "לחדול/laxdOl", 'פועל מקראי להפסקת פעולה'),
            ("להגדיל/lehagdIl", "להעצים/leha'acIm", 'חיזוק והגדלה של עוצמה'),
            ("לדבר/ledabEr", "לשוחח/lesoxEax", 'ניהול שיחה ודיבור'),
        ]),
    ]
    for lvl, entries in levels_data:
        parsed = [(term(a), term(b), clue) for a, b, clue in entries]
        all_words = [w for pair in parsed for w in (pair[0], pair[1])]
        for w, sound in all_words:
            previews[w] = sound
        for idx, ((a, sa), (b, sb), clue) in enumerate(parsed):
            pool = [w for w, _ in all_words if w not in (a, b)]
            add('synonyms', lvl, f'syn_{lvl}_{idx}', 'synonym', a, sa, clue, b, list(dict.fromkeys(pool)))
            add('synonyms', lvl, f'syn_{lvl}_{idx}', 'synonym', b, sb, clue, a, list(dict.fromkeys(pool)))


def plurals(previews):
    # Academy of the Hebrew Language standard singular, dual and plural forms.
    levels_data = [
        ('0', [
            ("תפוח/tapUax", 'רבים', "תפוחים/tapuxIm", ["תפוחות/tapuxOt", "תפוחיים/tapuxAyim", "תפוח/tapUax"], 'זכר רגיל מקבל סיומת ־ים'),
            ("כדור/kadUr", 'רבים', "כדורים/kadurIm", ["כדורות/kadurOt", "כדוריים/kadurAyim", "כדור/kadUr"], 'זכר רגיל מקבל סיומת ־ים'),
            ("בננה/banAna", 'רבים', "בננות/bananOt", ["בננים/bananIm", "בננתיים/bananatAyim", "בננה/banAna"], 'נקבה רגילה מקבלת סיומת ־ות'),
            ("ציפור/cipOr", 'רבים', "ציפורים/ciporIm", ["ציפורות/ciporOt", "ציפוריים/ciporAyim", "ציפור/cipOr"], 'אומרים ציפור אחת וציפורים רבות'),
            ("פרח/pErax", 'רבים', "פרחים/praxIm", ["פרחות/praxOt", "פרחיים/praxAyim", "פרח/pErax"], 'זכר רגיל מקבל סיומת ־ים'),
            ("כוכב/koxAv", 'רבים', "כוכבים/koxavIm", ["כוכבות/koxavOt", "כוכביים/koxavAyim", "כוכב/koxAv"], 'זכר רגיל מקבל סיומת ־ים'),
            ("דג/dAg", 'רבים', "דגים/dagIm", ["דגות/dagOt", "דגיים/dagAyim", "דג/dAg"], 'זכר רגיל מקבל סיומת ־ים'),
            ("עץ/Ec", 'רבים', "עצים/ecIm", ["עצות/ecOt", "עציים/ecAyim", "עץ/Ec"], 'זכר רגיל מקבל סיומת ־ים'),
        ]),
        ('1', [
            ("ספר/sEfer", 'רבים', "ספרים/sfarIm", ["ספרות/sfarOt", "ספריים/sfarAyim", "ספר/sEfer"], 'ספר אחד והרבה ספרים'),
            ("מחברת/maxbEret", 'רבים', "מחברות/maxbarOt", ["מחברים/maxbarIm", "מחברתיים/maxbartAyim", "מחברת/maxbEret"], 'נקבה מקבלת סיומת ־ות'),
            ("מכונית/mexonIt", 'רבים', "מכוניות/mexoniyOt", ["מכונים/mexonIm", "מכוניתיים/mexonitAyim", "מכונית/mexonIt"], 'שם המסתיים ב־ית מקבל ־יות'),
            ("בלון/balOn", 'רבים', "בלונים/balonIm", ["בלונות/balonOt", "בלוניים/balonAyim", "בלון/balOn"], 'בלון אחד והרבה בלונים'),
            ("יד/yAd", 'זוגי', "ידיים/yadAyim", ["ידים/yadIm", "ידות/yadOt", "יד/yAd"], 'איברי גוף בזוג מקבלים סיומת זוגי ־יים'),
            ("עין/Ayin", 'זוגי', "עיניים/enAyim", ["עינים/enIm", "עינות/enOt", "עין/Ayin"], 'איברי גוף בזוג מקבלים סיומת זוגי ־יים'),
            ("אוזן/Ozen", 'זוגי', "אוזניים/oznAyim", ["אוזנים/oznIm", "אוזנות/oznOt", "אוזן/Ozen"], 'איברי גוף בזוג מקבלים סיומת זוגי ־יים'),
            ("נעל/nA'al", 'זוגי', "נעליים/na'alAyim", ["נעלות/na'alOt", "נעלים/na'alIm", "נעל/nA'al"], 'זוג נעליים מקבל סיומת זוגי ־יים'),
            ("רגל/rEgel", 'זוגי', "רגליים/raglAyim", ["רגלים/raglIm", "רגלות/raglOt", "רגל/rEgel"], 'איברי גוף בזוג מקבלים סיומת זוגי ־יים'),
        ]),
        ('2', [
            ("שולחן/SulxAn", 'רבים', "שולחנות/SulxanOt", ["שולחנים/SulxanIm", "שולחניים/SulxanAyim", "שולחן/SulxAn"], 'שולחן הוא זכר אך צורת הרבים שלו מסתיימת ב־ות'),
            ("חלון/xalOn", 'רבים', "חלונות/xalonOt", ["חלונים/xalonIm", "חלוניים/xalonAyim", "חלון/xalOn"], 'חלון הוא זכר אך ברבים אומרים חלונות'),
            ("כיסא/kisE", 'רבים', "כיסאות/kis'Ot", ["כיסאים/kis'Im", "כיסאיים/kis'Ayim", "כיסא/kisE"], 'כיסא הוא זכר וברבים כיסאות'),
            ("ארון/arOn", 'רבים', "ארונות/aronOt", ["ארונים/aronIm", "ארוניים/aronAyim", "ארון/arOn"], 'ארון הוא זכר וברבים ארונות'),
            ("רחוב/rexOv", 'רבים', "רחובות/rexovOt", ["רחובים/rexovIm", "רחוביים/rexovAyim", "רחוב/rexOv"], 'רחוב הוא זכר וברבים רחובות'),
            ("אבן/Even", 'רבים', "אבנים/avanIm", ["אבנות/avanOt", "אבניים/avanAyim", "אבן/Even"], 'אבן היא נקבה אך ברבים אומרים אבנים'),
            ("מילה/milA", 'רבים', "מילים/milIm", ["מילות/milOt", "מיליים/milAyim", "מילה/milA"], 'מילה היא נקבה וברבים אומרים מילים'),
            ("נמלה/nemalA", 'רבים', "נמלים/nemalIm", ["נמלות/nemalOt", "נמליים/nemalAyim", "נמלה/nemalA"], 'נמלה היא נקבה וברבים אומרים נמלים'),
            ("דבורה/dvorA", 'רבים', "דבורים/dvorIm", ["דבורות/dvorOt", "דבוריים/dvorAyim", "דבורה/dvorA"], 'דבורה היא נקבה וברבים אומרים דבורים'),
            ("יום/yOm", 'זוגי', "יומיים/yomAyim", ["ימים/yamIm", "יומות/yomOt", "יום/yOm"], 'שני ימים בצורת הזוגי הם יומיים'),
            ("שבוע/SavUa", 'זוגי', "שבועיים/Svu'Ayim", ["שבועות/Savu'Ot", "שבועים/Svu'Im", "שבוע/SavUa"], 'שני שבועות בצורת הזוגי הם שבועיים'),
            ("שנה/SanA", 'זוגי', "שנתיים/SnatAyim", ["שנים/SanIm", "שנות/SanOt", "שנה/SanA"], 'שתי שנים בצורת הזוגי הן שנתיים'),
            ("איש/IS", 'רבים', "אנשים/anaSIm", ["אישים/iSIm", "אישות/iSOt", "איש/IS"], 'צורת הרבים המקובלת של איש היא אנשים'),
            ("בית/bAyit", 'רבים', "בתים/batIm", ["ביתים/baytIm", "ביתות/baytOt", "בית/bAyit"], 'צורת הרבים של בית היא בתים'),
            ("עיר/Ir", 'רבים', "ערים/arIm", ["עירות/irOt", "עירים/irIm", "עיר/Ir"], 'עיר היא נקבה וצורת הרבים שלה היא ערים'),
            ("אחות/axOt", 'רבים', "אחיות/axayOt", ["אחותות/axotOt", "אחים/axIm", "אחות/axOt"], 'צורת הרבים של אחות היא אחיות'),
        ]),
    ]
    kind_ipa = {'רבים': 'rabIm', 'זוגי': 'zugI'}
    for lvl, entries in levels_data:
        for idx, (singular_raw, kind, answer_raw, wrong_raws, clue) in enumerate(entries):
            s_word, s_sound = term(singular_raw)
            a_word, a_sound = term(answer_raw)
            previews[a_word] = a_sound
            wrongs = []
            for wr in wrong_raws:
                w_word, w_sound = term(wr)
                previews[w_word] = w_sound
                wrongs.append(w_word)
            prompt_text = f'{kind}: {s_word}'
            prompt_sound = f'{kind_ipa[kind]} {s_sound}'
            add('plurals', lvl, f'plu_{lvl}_{idx}', 'plural', prompt_text, prompt_sound, clue, a_word, wrongs)


def mitzvah_objects(previews):
    choice_ipa = {
        # MEZUZAH (#80)
        'צד ימין בכניסה לחדר': 'cAd yamIn baknisA laxEder',
        'צד שמאל בכניסה לחדר': 'cAd smOl baknisA laxEder',
        'במרכז המשקוף העליון': 'bemerkAz hamaSkOf ha' + "'" + 'elyOn',
        'בתחתית המשקוף ליד הרצפה': 'betaxtIt hamaSkOf leyAd haricpA',
        'בחלק העליון של המשקוף': 'baxElek ha' + "'" + 'elyOn Sel hamaSkOf',
        'בחלק התחתון של המשקוף': 'baxElek hataxtOn Sel hamaSkOf',
        'על ידית הדלת': 'al yadIt hadElet',
        'חייב במזוזה': 'xayAv bimezuzA',
        'פטור ממזוזה': 'patUr mimezuzA',
        'חייב רק בשבת': 'xayAv rAk beSabAt',
        'לקבוע מזוזה': 'likbO' + "'" + 'a mezuzA',
        'להניח מזוזה': 'lehanI' + "'" + 'ax mezuzA',
        'לשמור מזוזה': 'liSmOr mezuzA',
        'קלף כשר כתוב ביד סופר סתם': 'klAf kaSEr katUv beyAd sofEr stAm',
        'דף נייר מודפס': 'dAf neyAr mudpAs',
        'ברכת הבית בלבד': 'birkAt habAyit bilvAd',
        'בתחילת השליש העליון בלי לגעת במשקוף העליון': 'bitxilAt haSlIS ha' + "'" + 'elyOn blI lagA' + "'" + 'at bamaSkOf ha' + "'" + 'elyOn',
        'בדיוק באמצע המשקוף': 'bediyUk be' + "'" + 'Emca hamaSkOf',
        'צמוד לחלוטין לתקרה': 'camUd laxalutIn latikrA',
        'בשליש התחתון של המשקוף': 'baSlIS hataxtOn Sel hamaSkOf',
        'שמע והיה אם שמוע': 'SmA vehayA Im SamO' + "'" + 'a',
        'בראשית ושמות': 'berESit uSmOt',
        'ארבע פרשיות כמו בתפילין': 'arbA paraSiyOt kmO batfilIn',
        'עשרת הדברות': 'asEret hadibrOt',
        'פעמיים בשבע שנים': 'pa' + "'" + 'amAyim beSEva SanIm',
        'פעם אחת בחודש': 'pA' + "'" + 'am axAt baxOdeS',
        'פעם אחת במאה שנה': 'pA' + "'" + 'am axAt beme' + "'" + 'A SanA',
        'אין צורך לבדוק לעולם': 'Eyn cOrex livdOk le' + "'" + 'olAm',
        'שתי מזוזות ומשקוף': 'StEy mezuzOt umaSkOf',
        'חלון עגול בלבד': 'xalOn agOl bilvAd',
        'קיר אחד בלבד': 'kIr exAd bilvAd',
        'גג מעץ בלבד': 'gAg me' + "'" + 'Ec bilvAd',
        'שם שדי': 'SEm SadAy',
        'שם בעל הבית': 'SEm bA' + "'" + 'al habAyit',
        'תאריך הקביעה': 'ta' + "'" + 'arIx hakvi' + "'" + 'A',
        'שם הרחוב והעיר': 'SEm harexOv veha' + "'" + 'Ir',
        'גברים ונשים כאחד': 'gvarIm venaSIm ke' + "'" + 'exAd',
        'גברים בלבד': 'gvarIm bilvAd',
        'כהנים בלבד': 'kohanIm bilvAd',
        'זקנים בלבד': 'zkenIm bilvAd',
        'באלכסון שראשה נוטה כלפי פנים הבית': 'be' + "'" + 'alaxsOn SeroSA notE klapEy pnIm habAyit',
        'זקופה ומאונכת לאורך המשקוף': 'zkufA ume' + "'" + 'unExet le' + "'" + 'Orex hamaSkOf',
        'שוכבת במאוזן לחלוטין': 'SoxEvet beme' + "'" + 'uzAn laxalutIn',
        'באלכסון שראשה נוטה כלפי החוץ': 'be' + "'" + 'alaxsOn SeroSA notE klapEy haxUc',
        'ארבע על ארבע אמות': 'arbA al arbA amOt',
        'אמה על אמה בלבד': 'amA al amA bilvAd',
        'עשרים על עשרים אמות': 'esrIm al esrIm amOt',
        'כל ארון קטן חייב': 'kOl arOn katAn xayAv',
        'הצד שאליו נפתחת הדלת': 'hacAd Se' + "'" + 'elAv niftAxat hadElet',
        'תמיד בצד צפון': 'tamId becAd cafOn',
        'משני צידי המשקוף יחד': 'miSnEy cidEy hamaSkOf yAxad',
        'אין צורך במזוזה בין חדרים': 'Eyn cOrex bimezuzA bEyn xadarIm',
        'חייבת במזוזה מיד': 'xayEvet bimezuzA miyAd',
        'חייבת רק אחרי שלושים יום': 'xayEvet rAk axarEy SloSIm yOm',
        'חייבת רק אחרי שנה': 'xayEvet rAk axarEy SanA',
        'פטורה ממזוזה לעולם': 'pturA mimezuzA le' + "'" + 'olAm',
        'משאירים את המזוזות במקומן': 'maS' + "'" + 'irIm Et hamezuzOt bimkomAn',
        'מסירים את כל המזוזות מיד': 'mesirIm Et kOl hamezuzOt miyAd',
        'שורפים את המזוזות': 'sorfIm Et hamezuzOt',
        'מחליפים לצד שמאל': 'maxlifIm lecAd smOl',
        'המזוזה פסולה עד שיתוקן': 'hamezuzA psulA Ad SeyetukAn',
        'המזוזה כשרה בדיעבד': 'hamezuzA kSerA bedi' + "'" + 'avAd',
        'כשרה רק לחדר פנימי': 'kSerA rAk lexEder pnimI',
        'כשרה לשבע שנים': 'kSerA leSEva SanIm',
        # TZITZIT (#82)
        'ארבע כנפות': 'arbA knafOt',
        'שלוש כנפות': 'SalOS knafOt',
        'שתי כנפות': 'StEy knafOt',
        'חייב בציצית': 'xayAv becicIt',
        'פטור מציצית': 'patUr micicIt',
        'חייב רק בלילה': 'xayAv rAk balAyla',
        'ארבעה חוטים הנכפלים לשמונה קצוות': 'arba' + "'" + 'A xutIm hanixpalIm liSmonA kcAvot',
        'שני חוטים הנכפלים לארבעה קצוות': 'SnEy xutIm hanixpalIm le' + "'" + 'arba' + "'" + 'A kcAvot',
        'שישה חוטים הנכפלים לשנים עשר קצוות': 'SiSA xutIm hanixpalIm liSnEym asAr kcAvot',
        'שמונה קצוות': 'SmonA kcAvot',
        'ארבעה קצוות': 'arba' + "'" + 'A kcAvot',
        'חמישה קצוות': 'xamiSA kcAvot',
        'שלושה קצוות': 'SloSA kcAvot',
        'פרשת שלח': 'parSAt SlAx',
        'פרשת בראשית': 'parSAt berESit',
        'פרשת נח': 'parSAt nOax',
        'ביום': 'bayOm',
        'בלילה בלבד': 'balAyla bilvAd',
        'רק בשבת': 'rAk beSabAt',
        'חמישה קשרים כפולים': 'xamiSA kSarIm kfulIm',
        'שלושה קשרים כפולים': 'SloSA kSarIm kfulIm',
        'שבעה קשרים כפולים': 'Siv' + "'" + 'A kSarIm kfulIm',
        'עשרה קשרים כפולים': 'asarA kSarIm kfulIm',
        'תריג מצוות': 'taryAg micvOt',
        'עשרת הדברות בלבד': 'asEret hadibrOt bilvAd',
        'שבע מצוות בני נח': 'SEva micvOt bnEy nOax',
        'שישים מצוות': 'SiSIm micvOt',
        'על מצוות ציצית': 'al micvAt cicIt',
        'להתעטף בציצית': 'lehit' + "'" + 'atEf becicIt',
        'לקשור ציצית': 'likSOr cicIt',
        'לשמור ציצית': 'liSmOr cicIt',
        'משיכיר בין תכלת ללבן': 'miSeyakIr bEyn txElet lelavAn',
        'מחצות הלילה': 'mexacOt halAyla',
        'רק בצהריים': 'rAk bacohorAyim',
        'רק בצאת הכוכבים': 'rAk becEt hakoxavIm',
        'לשמה': 'liSmA',
        'במכונה בלבד': 'bamexonA bilvAd',
        'בחול המועד בלבד': 'bexOl hamo' + "'" + 'Ed bilvAd',
        'רק מצבע כחול': 'rAk micEva kaxOl',
        'שבע, שמונה, אחת עשרה, שלוש עשרה': 'SEva, SmonE, axAt esrE, SlOS esrE',
        'עשר, חמש, שש, חמש': 'Eser, xamES, SES, xamES',
        'שלוש, שלוש, שלוש, שלוש': 'SalOS, SalOS, SalOS, SalOS',
        'חמש, עשר, חמש עשרה, עשרים': 'xamES, Eser, xamES esrE, esrIm',
        'שליש גדיל ושני שלישים ענף': 'SlIS gdIl uSnEy SliSIm anAf',
        'חצי גדיל וחצי ענף': 'xacI gdIl vaxacI anAf',
        'שני שלישים גדיל ושליש ענף': 'SnEy SliSIm gdIl uSlIS anAf',
        'הכול קשור בלי חוטים חופשיים': 'hakOl kaSUr blI xutIm xofSiyIm',
        'הציצית פסולה': 'hacicIt psulA',
        'הציצית כשרה לכתחילה': 'hacicIt kSerA lexatxilA',
        'כשרה אם נותר כדי עניבה': 'kSerA Im notAr kedEy anivA',
        'אין התכלת מעכב את הלבן': 'Eyn hatxElet me' + "'" + 'akEv Et halavAn',
        'בלי תכלת אסור ללבוש ציצית': 'blI txElet asUr lilbOS cicIt',
        'חייבים לצבוע בצבע סינתטי': 'xayavIm licbO' + "'" + 'a becEva sintEti',
        'הלבן מעכב רק ביום טוב': 'halavAn me' + "'" + 'akEv rAk beyOm tOv',
        'מצוות עשה שהזמן גרמא': 'micvAt asE SehazmAn gramA',
        'מצווה הנוהגת רק בארץ ישראל': 'micvA hanohEget rAk be' + "'" + 'Erec yisra' + "'" + 'El',
        'מצוות לא תעשה': 'micvAt lO ta' + "'" + 'asE',
        'מצווה רק לכהנים': 'micvA rAk lekohanIm',
        'פטורה מציצית עד שלושים יום': 'pturA micicIt Ad SloSIm yOm',
        'חייבת מיד מן התורה': 'xayEvet miyAd min hatorA',
        'אסור לשאול טלית מחבר': 'asUr liS' + "'" + 'Ol talIt mexavEr',
        'חייבת רק לשעה אחת': 'xayEvet rAk leSa' + "'" + 'A axAt',
        # TEFILLIN (#83)
        'של יד קודם ואחר כך של ראש': 'Sel yAd kOdem ve' + "'" + 'axAr kAx Sel rOS',
        'של ראש קודם ואחר כך של יד': 'Sel rOS kOdem ve' + "'" + 'axAr kAx Sel yAd',
        'שניהם בדיוק באותו רגע': 'SneyhEm bediyUk be' + "'" + 'otO rEga',
        'אין חשיבות לסדר ההנחה': 'Eyn xaSivUt lesEder hahanaxA',
        'על הקיבורת בזרוע מעל המרפק': 'al hakibOret bazrO' + "'" + 'a me' + "'" + 'Al hamarpEk',
        'על כף היד ליד האצבעות': 'al kAf hayAd leyAd ha' + "'" + 'ecba' + "'" + 'Ot',
        'על האמה מתחת למרפק': 'al ha' + "'" + 'amA mitAxat lamarpEk',
        'על הכתף': 'al hakatEf',
        'זרוע שמאל': 'zrO' + "'" + 'a smOl',
        'זרוע ימין': 'zrO' + "'" + 'a yamIn',
        'כל זרוע שירצה': 'kOl zrO' + "'" + 'a SeyircE',
        'על שתי הזרועות יחד': 'al StEy hazro' + "'" + 'Ot yAxad',
        'במקום שמתחיל השיער מעל המצח': 'bamakOm SematxIl hase' + "'" + 'Ar me' + "'" + 'Al hamEcax',
        'במרכז המצח מתחת לקו השיער': 'bemerkAz hamEcax mitAxat lekAv hase' + "'" + 'Ar',
        'על הצד הימני של הראש': 'al hacAd hayemanI Sel harOS',
        'על קצה העורף': 'al kcE ha' + "'" + 'Oref',
        'בגומחת העורף מאחור': 'begumxAt ha' + "'" + 'Oref me' + "'" + 'axOr',
        'מעל אוזן ימין': 'me' + "'" + 'Al Ozen yamIn',
        'במרכז הקודקוד': 'bemerkAz hakodkOd',
        'על המצח מלפנים': 'al hamEcax milfanIm',
        'בימי חול ביום בלבד': 'bimEy xOl bayOm bilvAd',
        'בשבת וביום טוב': 'beSabAt uveyOm tOv',
        'בלילה בלבד בתפילת ערבית': 'balAyla bilvAd bitfilAt arvIt',
        'רק בראש חודש': 'rAk berOS xOdeS',
        'ארבעה בתים': 'arba' + "'" + 'A batIm',
        'בית אחד': 'bAyit exAd',
        'שני בתים': 'SnEy batIm',
        'שבעה בתים': 'Siv' + "'" + 'A batIm',
        'צבע שחור': 'cEva SaxOr',
        'צבע לבן': 'cEva lavAn',
        'צבע כחול': 'cEva kaxOl',
        'צבע ירוק': 'cEva yarOk',
        'אסור לדבר בין של יד לשל ראש': 'asUr ledabEr bEyn Sel yAd leSel rOS',
        'מותר לשוחח כרגיל': 'mutAr lesoxE' + "'" + 'ax karagIl',
        'חייבים לשתות מים ביניהם': 'xayavIm liStOt mAyim beyneyhEm',
        'ממתינים שעה בין של יד לשל ראש': 'mamtinIm Sa' + "'" + 'A bEyn Sel yAd leSel rOS',
        'קדש, והיה כי יביאך, שמע, והיה אם שמוע': 'kadES, vehayA kI yevi' + "'" + 'axA, SmA, vehayA Im SamO' + "'" + 'a',
        'שמע, בראשית, שמות, ויקרא': 'SmA, berESit, SmOt, vayikrA',
        'עשרת הדברות וברכת כהנים': 'asEret hadibrOt uvirkAt kohanIm',
        'קדש והיה אם שמוע בלבד': 'kadES vehayA Im SamO' + "'" + 'a bilvAd',
        'מיקום שמע והיה אם שמוע מתחלף': 'mikUm SmA vehayA Im SamO' + "'" + 'a mitxalEf',
        'מספר הפרשיות שונה לגמרי': 'mispAr haparaSiyOt SonE legamrEy',
        'צבע הרצועות שונה': 'cEva harecu' + "'" + 'Ot SonE',
        'מניחים את של ראש קודם': 'menixIm Et Sel rOS kOdem',
        'ברכה אחת להניח תפילין על שתיהן': 'braxA axAt lehanI' + "'" + 'ax tfilIn al SteyhEn',
        'שתי ברכות: להניח תפילין ועל מצוות תפילין': 'StEy braxOt: lehanI' + "'" + 'ax tfilIn ve' + "'" + 'al micvAt tfilIn',
        'שלוש ברכות בכל יום': 'SalOS braxOt bexOl yOm',
        'לא מברכים על התפילין כלל': 'lO mevarxIm al hatfilIn klAl',
        'שין של שלושה ראשים ושין של ארבעה ראשים': 'SIn Sel SloSA raSIm veSIn Sel arba' + "'" + 'A raSIm',
        'שתי אותיות אלף זהות': 'StEy otiyOt Alef zehOt',
        'אות תו ואות מם': 'Ot tAv ve' + "'" + 'Ot mEm',
        'אין אותיות על הבית כלל': 'Eyn otiyOt al habAyit klAl',
        'כי שבת ויום טוב הם עצמם אות': 'kI SabAt veyOm tOv hEm acmAm Ot',
        'כי אסור להוציא תפילין מהתיק': 'kI asUr lehocI tfilIn mehatIk',
        'כי התפילה בשבת קצרה יותר': 'kI hatfilA beSabAt kcarA yotEr',
        'כי רק כהנים מניחים בשבת': 'kI rAk kohanIm menixIm beSabAt',
        'טלית לפני תפילין': 'talIt lifnEy tfilIn',
        'תפילין לפני טלית': 'tfilIn lifnEy talIt',
        'תמיד רק תפילין בלי טלית': 'tamId rAk tfilIn blI talIt',
        'לא משנה הסדר כלל': 'lO meSanE hasEder klAl',
        'מניחים בתפילת מנחה ולא בשחרית': 'menixIm bitfilAt minxA velO beSaxarIt',
        'מניחים רק בלילה': 'menixIm rAk balAyla',
        'לא מניחים כלל בתשעה באב': 'lO menixIm klAl betiS' + "'" + 'A be' + "'" + 'Av',
        'מניחים פעמיים בשחרית': 'menixIm pa' + "'" + 'amAyim beSaxarIt',
    }

    def register(ans, others):
        for c in (ans, *others):
            assert c in choice_ipa, f'Missing IPA for choice: {c}'
            previews[c] = choice_ipa[c]

    # 1. MEZUZAH (#80) — שו"ע יו"ד רפ"ה–רפ"ט
    mz_little = [
        ('l_side', 'באיזה צד של הפתח קובעים את המזוזה?', 'be' + "'" + 'Eyze cAd Sel hapEtax kov' + "'" + 'Im Et hamezuzA?', 'יו״ד רפ״ט ב׳: קובעים את המזוזה בצד ימין של הנכנס לחדר.',
         'צד ימין בכניסה לחדר', ['צד שמאל בכניסה לחדר', 'במרכז המשקוף העליון']),
        ('l_height', 'באיזה גובה במשקוף קובעים את המזוזה?', 'be' + "'" + 'Eyze gOva bamaSkOf kov' + "'" + 'Im Et hamezuzA?', 'קובעים את המזוזה בחלק העליון של המשקוף (יו״ד רפ״ט ב׳).',
         'בחלק העליון של המשקוף', ['בחלק התחתון של המשקוף', 'על ידית הדלת']),
        ('l_living', 'סלון הבית, האם הוא חייב במזוזה?', 'salOn habAyit, ha' + "'" + 'Im hU xayAv bimezuzA?', 'חדר מגורים רגיל כמו סלון חייב במזוזה (יו״ד רפ״ו א׳).',
         'חייב במזוזה', ['פטור ממזוזה', 'חייב רק בשבת']),
        ('l_bedroom', 'חדר שינה בבית, האם הוא חייב במזוזה?', 'xEder SenA babAyit, ha' + "'" + 'Im hU xayAv bimezuzA?', 'חדר שינה הוא בית דירה וחייב במזוזה (יו״ד רפ״ו א׳).',
         'חייב במזוזה', ['פטור ממזוזה', 'חייב רק בשבת']),
        ('l_kitchen', 'המטבח בבית, האם הוא חייב במזוזה?', 'hamitbAx babAyit, ha' + "'" + 'Im hU xayAv bimezuzA?', 'המטבח משמש למגורים ואכילה וחייב במזוזה (יו״ד רפ״ו א׳).',
         'חייב במזוזה', ['פטור ממזוזה', 'חייב רק בשבת']),
        ('l_bathroom', 'חדר שירותים ורחצה, האם הוא חייב במזוזה?', 'xEder SerutIm veraxacA, ha' + "'" + 'Im hU xayAv bimezuzA?', 'יו״ד רפ״ו ד׳: בית מרחץ ובית הכיסא פטורים ממזוזה מפני כבוד הקלף.',
         'פטור ממזוזה', ['חייב במזוזה', 'חייב רק בשבת']),
        ('l_entrance', 'דלת הכניסה הראשית לבית, האם היא חייבת במזוזה?', 'dElet haknisA haraSIt labAyit, ha' + "'" + 'Im hI xayEvet bimezuzA?', 'דלת הכניסה לבית היא המקום הראשון והעיקרי לקביעת מזוזה (דברים ו׳ ט׳).',
         'חייב במזוזה', ['פטור ממזוזה', 'חייב רק בשבת']),
        ('l_blessing', 'איזו ברכה מברכים לפני שקובעים מזוזה?', 'Eyzo braxA mevarxIm lifnEy Sekov' + "'" + 'Im mezuzA?', 'יו״ד רפ״ט א׳: מברכים אשר קידשנו במצוותיו וציוונו לקבוע מזוזה.',
         'לקבוע מזוזה', ['להניח מזוזה', 'לשמור מזוזה']),
        ('l_inside', 'מה מונח בתוך בית המזוזה שעל המשקוף?', 'mA munAx betOx bEyt hamezuzA Se' + "'" + 'Al hamaSkOf?', 'עיקר המצווה הוא קלף כשר שכתב סופר סת״ם בדיו כשרה (יו״ד רפ״ח).',
         'קלף כשר כתוב ביד סופר סתם', ['דף נייר מודפס', 'ברכת הבית בלבד']),
        ('l_front_door_side', 'כשנכנסים מהרחוב הביתה, היכן המזוזה?', 'kSenixnasIm meharexOv habAyta, heyxAn hamezuzA?', 'המזוזה תמיד בצד ימין של הנכנס (יו״ד רפ״ט ב׳).',
         'צד ימין בכניסה לחדר', ['צד שמאל בכניסה לחדר', 'בתחתית המשקוף ליד הרצפה']),
    ]
    for grp, text, sound, clue, ans, others in mz_little:
        register(ans, others)
        add('mezuzah', '1', grp, 'mezuzah', text, sound, clue, ans, others)

    mz_big = [
        ('g_third', 'היכן בדיוק לאורך המשקוף קובעים את המזוזה?', 'heyxAn bediyUk le' + "'" + 'Orex hamaSkOf kov' + "'" + 'Im Et hamezuzA?', 'יו״ד רפ״ט ב׳: בתחילת השליש העליון של המשקוף, ובלבד שתהיה רחוקה טפח מהמשקוף העליון.',
         'בתחילת השליש העליון בלי לגעת במשקוף העליון', ['בדיוק באמצע המשקוף', 'צמוד לחלוטין לתקרה', 'בשליש התחתון של המשקוף']),
        ('g_parashot', 'אילו שתי פרשיות מהתורה כתובות בקלף המזוזה?', 'Eylu StEy paraSiyOt mehatorA ktuvOt biklAf hamezuzA?', 'יו״ד רפ״ח א׳: פרשת שמע (דברים ו׳ ד׳–ט׳) ופרשת והיה אם שמוע (דברים י״א י״ג–כ״א).',
         'שמע והיה אם שמוע', ['בראשית ושמות', 'ארבע פרשיות כמו בתפילין', 'עשרת הדברות']),
        ('g_check', 'כל כמה זמן בודקים מזוזות של בית פרטי לפי ההלכה?', 'kOl kAma zmAn bodkIm mezuzOt Sel bAyit pratI lefI hahalaxA?', 'יו״ד רצ״א א׳: מזוזת יחיד נבדקת פעמיים בשבע שנים (ושל רבים פעמיים ביובל).',
         'פעמיים בשבע שנים', ['פעם אחת בחודש', 'פעם אחת במאה שנה', 'אין צורך לבדוק לעולם']),
        ('g_frame', 'מהם החלקים שצריכים להיות בפתח כדי שיתחייב במזוזה?', 'mahEm haxalakIm SecrixIm lihyOt bapEtax kedEy SeyitxayEv bimezuzA?', 'יו״ד רפ״ז א׳: פתח חייב במזוזה כשיש לו שתי מזוזות (עמודי צד) ומשקוף עליון.',
         'שתי מזוזות ומשקוף', ['חלון עגול בלבד', 'קיר אחד בלבד', 'גג מעץ בלבד']),
        ('g_shaddai', 'איזה שם קדוש כותבים מאחורי קלף המזוזה?', 'Eyze SEm kadOS kotvIm me' + "'" + 'axorEy klAf hamezuzA?', 'יו״ד רפ״ח ט״ו: כותבים שד״י מאחור, ורמז לשומר דלתות ישראל.',
         'שם שדי', ['שם בעל הבית', 'תאריך הקביעה', 'שם הרחוב והעיר']),
        ('g_who', 'מי חייב במצוות קביעת מזוזה בביתו?', 'mI xayAv bemicvAt kvi' + "'" + 'At mezuzA beveytO?', 'יו״ד רצ״א א׳: מצוות מזוזה אינה תלויה בזמן ולכן גברים ונשים חייבים בה כאחד.',
         'גברים ונשים כאחד', ['גברים בלבד', 'כהנים בלבד', 'זקנים בלבד']),
        ('g_sukkah', 'סוכה זמנית שנבנית לחג הסוכות בלבד, מה דינה במזוזה?', 'sukA zmanIt SenivnEt lexAg hasukOt bilvAd, mA dinA bimezuzA?', 'יו״ד רפ״ו י״א: סוכת החג היא דירת ארעי ולכן פטורה ממזוזה.',
         'פטור ממזוזה', ['חייב במזוזה', 'חייב רק בשבת', 'חייבת רק אחרי שנה']),
        ('g_blessing_big', 'מהו נוסח הברכה על קביעת המזוזה?', 'mAhu nOsax habraxA al kvi' + "'" + 'At hamezuzA?', 'יו״ד רפ״ט א׳: אשר קידשנו במצוותיו וציוונו לקבוע מזוזה.',
         'לקבוע מזוזה', ['להניח מזוזה', 'לשמור מזוזה', 'על מצוות ציצית']),
        ('g_right_big', 'באיזה צד של המשקוף קובעים מזוזה בכניסה לחדר?', 'be' + "'" + 'Eyze cAd Sel hamaSkOf kov' + "'" + 'Im mezuzA baknisA laxEder?', 'יו״ד רפ״ט ב׳: לעולם בצד ימין של הנכנס.',
         'צד ימין בכניסה לחדר', ['צד שמאל בכניסה לחדר', 'במרכז המשקוף העליון', 'בתחתית המשקוף ליד הרצפה']),
        ('g_sofer', 'כיצד חייב להיות כתוב קלף המזוזה?', 'keycAd xayAv lihyOt katUv klAf hamezuzA?', 'יו״ד רפ״ח: נכתב בדיו כשרה על קלף כשר ביד סופר סת״ם.',
         'קלף כשר כתוב ביד סופר סתם', ['דף נייר מודפס', 'ברכת הבית בלבד', 'עשרת הדברות']),
    ]
    for grp, text, sound, clue, ans, others in mz_big:
        register(ans, others)
        add('mezuzah', '2', grp, 'mezuzah', text, sound, clue, ans, others)

    mz_teen = [
        ('t_ashkenaz_angle', 'באיזו זווית קובעים מזוזה לפי מנהג אשכנז?', 'be' + "'" + 'Eyzo zavIt kov' + "'" + 'Im mezuzA lefI minhAg aSkenAz?', 'רמ״א יו״ד רפ״ט ו׳: לפי מנהג אשכנז קובעים באלכסון שראשה נוטה כלפי פנים הבית.',
         'באלכסון שראשה נוטה כלפי פנים הבית', ['זקופה ומאונכת לאורך המשקוף', 'שוכבת במאוזן לחלוטין', 'באלכסון שראשה נוטה כלפי החוץ']),
        ('t_sephardi_angle', 'באיזו זווית קובעים מזוזה לפי מנהג ספרד ועדות המזרח?', 'be' + "'" + 'Eyzo zavIt kov' + "'" + 'Im mezuzA lefI minhAg sfarAd va' + "'" + 'adOt hamizrAx?', 'שו״ע יו״ד רפ״ט ו׳: לפי מנהג ספרד ועדות המזרח קובעים אותה זקופה ומאונכת.',
         'זקופה ומאונכת לאורך המשקוף', ['באלכסון שראשה נוטה כלפי פנים הבית', 'שוכבת במאוזן לחלוטין', 'באלכסון שראשה נוטה כלפי החוץ']),
        ('t_min_size', 'מהו שטח החדר המינימלי המחייב מזוזה מעיקר הדין?', 'mAhu SEtax haxEder haminimAli hamexayEv mezuzA me' + "'" + 'ikAr hadIn?', 'יו״ד רפ״ו י״ג: חדר ששטחו לפחות ארבע על ארבע אמות (או שווה ערך בשטח).',
         'ארבע על ארבע אמות', ['אמה על אמה בלבד', 'עשרים על עשרים אמות', 'כל ארון קטן חייב']),
        ('t_between_rooms', 'בפתח פנימי בין שני חדרים, כיצד קובעים את צד ימין לפי כלל היכר ציר?', 'bepEtax pnimI bEyn SnEy xadarIm, keycAd kov' + "'" + 'Im Et cAd yamIn lefI klAl hekEr cIr?', 'יו״ד רפ״ט ג׳: הולכים אחר היכר ציר — כלומר צד ימין בכניסה אל החדר שאליו נפתחת הדלת.',
         'הצד שאליו נפתחת הדלת', ['תמיד בצד צפון', 'משני צידי המשקוף יחד', 'אין צורך במזוזה בין חדרים']),
        ('t_rent_israel', 'השוכר דירה בארץ ישראל, מתי היא מתחייבת במזוזה?', 'hasoxEr dirA be' + "'" + 'Erec yisra' + "'" + 'El, matAy hI mitxayEvet bimezuzA?', 'יו״ד רפ״ו כ״ב: השוכר בית בארץ ישראל חייב במזוזה מיד משום יישוב ארץ ישראל.',
         'חייבת במזוזה מיד', ['חייבת רק אחרי שלושים יום', 'חייבת רק אחרי שנה', 'פטורה ממזוזה לעולם']),
        ('t_rent_abroad', 'השוכר דירה בחוץ לארץ, מאימתי היא מתחייבת במזוזה?', 'hasoxEr dirA bexUc la' + "'" + 'Arec, me' + "'" + 'eymatAy hI mitxayEvet bimezuzA?', 'יו״ד רפ״ו כ״ב: השוכר בית בחוץ לארץ פטור שלושים יום וחייב אחרי שלושים יום.',
         'חייבת רק אחרי שלושים יום', ['חייבת במזוזה מיד', 'חייבת רק אחרי שנה', 'פטורה ממזוזה לעולם']),
        ('t_moving_out', 'העוזב דירה ויהודי אחר נכנס לגור בה, מה דין המזוזות?', 'ha' + "'" + 'ozEv dirA viyhudI axEr nixnAs lagUr bA, mA dIn hamezuzOt?', 'יו״ד רצ״א ב׳: אין מסירים את המזוזות כשיהודי אחר נכנס לגור בבית (ויכול לבקש את שוויין).',
         'משאירים את המזוזות במקומן', ['מסירים את כל המזוזות מיד', 'שורפים את המזוזות', 'מחליפים לצד שמאל']),
        ('t_missing_letter', 'אם חסרה או נמחקה אות אחת בקלף המזוזה, מה דינה?', 'Im xaserA O nimxakA Ot axAt biklAf hamezuzA, mA dinA?', 'יו״ד רפ״ח: אפילו אות אחת חסרה או פסולה פוסלת את כל המזוזה.',
         'המזוזה פסולה עד שיתוקן', ['המזוזה כשרה בדיעבד', 'כשרה רק לחדר פנימי', 'כשרה לשבע שנים']),
        ('t_check_private', 'מה תדירות בדיקת המזוזות בבית פרטי לפי השולחן ערוך?', 'mA tadirUt bdikAt hamezuzOt bevAyit pratI lefI haSulxAn arUx?', 'יו״ד רצ״א א׳: מזוזת יחיד נבדקת פעמיים בשבע שנים.',
         'פעמיים בשבע שנים', ['פעם אחת בחודש', 'פעם אחת במאה שנה', 'אין צורך לבדוק לעולם']),
        ('t_parashot_teen', 'אילו פרשיות כתובות במזוזה בניגוד לתפילין?', 'Eylu paraSiyOt ktuvOt bamezuzA benigUd latfilIn?', 'במזוזה יש שתי פרשיות בלבד — שמע והיה אם שמוע (ובתפילין ארבע).',
         'שמע והיה אם שמוע', ['ארבע פרשיות כמו בתפילין', 'בראשית ושמות', 'עשרת הדברות']),
    ]
    for grp, text, sound, clue, ans, others in mz_teen:
        register(ans, others)
        add('mezuzah', '3', grp, 'mezuzah', text, sound, clue, ans, others)

    # 2. TZITZIT (#82) — שו"ע או"ח ח'–י"ח
    tz_little = [
        ('l_corners', 'כמה כנפות צריכות להיות לבגד כדי שיתחייב בציצית?', 'kAma knafOt crixOt lihyOt labEged kedEy SeyitxayEv becicIt?', 'דברים כ״ב י״ב, או״ח י׳ א׳: גדילים תעשה לך על ארבע כנפות כסותך.',
         'ארבע כנפות', ['שלוש כנפות', 'שתי כנפות']),
        ('l_four_garment', 'בגד מרובע בעל ארבע פינות, האם הוא חייב בציצית?', 'bEged merubA bA' + "'" + 'al arbA pinOt, ha' + "'" + 'Im hU xayAv becicIt?', 'בגד בעל ארבע כנפות בגודל מתאים חייב בציצית (או״ח י׳).',
         'חייב בציצית', ['פטור מציצית', 'חייב רק בלילה']),
        ('l_round_garment', 'גלימה עגולה לגמרי בלי פינות, האם היא חייבת בציצית?', 'glimA agulA legamrEy blI pinOt, ha' + "'" + 'Im hI xayEvet becicIt?', 'בגד עגול ללא ארבע כנפות פטור מציצית (או״ח י׳ א׳).',
         'פטור מציצית', ['חייב בציצית', 'חייב רק בלילה']),
        ('l_three_garment', 'מטפחת משולשת בעלת שלוש פינות בלבד, האם היא חייבת בציצית?', 'mitpAxat meSulESet ba' + "'" + 'alAt SalOS pinOt bilvAd, ha' + "'" + 'Im hI xayEvet becicIt?', 'או״ח י׳ א׳: בגד בעל שלוש כנפות בלבד פטור מציצית.',
         'פטור מציצית', ['חייב בציצית', 'חייב רק בלילה']),
        ('l_strings', 'כמה חוטים משחילים בכל כנף של הציצית?', 'kAma xutIm maSxilIm bexOl kanAf Sel hacicIt?', 'או״ח י״א י״ב: משחילים ארבעה חוטים בכל כנף, וכופלים אותם לשמונה קצוות.',
         'ארבעה חוטים הנכפלים לשמונה קצוות', ['שני חוטים הנכפלים לארבעה קצוות', 'שישה חוטים הנכפלים לשנים עשר קצוות']),
        ('l_ends', 'כמה קצוות חוטים תלויים בכל כנף של הציצית?', 'kAma kcAvot xutIm tluyIm bexOl kanAf Sel hacicIt?', 'ארבעה חוטים כפולים יוצרים שמונה קצוות בכל כנף (או״ח י״א י״ב).',
         'שמונה קצוות', ['ארבעה קצוות', 'חמישה קצוות']),
        ('l_parasha', 'באיזו פרשה בתורה מופיעה פרשת ציצית שאנו קוראים בקריאת שמע?', 'be' + "'" + 'Eyzo paraSA batorA mofi' + "'" + 'A parSAt cicIt Se' + "'" + 'Anu kor' + "'" + 'Im bikri' + "'" + 'At SmA?', 'פרשת ציצית מופיעה בסוף פרשת שלח (במדבר ט״ו ל״ז–מ״א).',
         'פרשת שלח', ['פרשת בראשית', 'פרשת נח']),
        ('l_when', 'מתי מברכים על מצוות ציצית?', 'matAy mevarxIm al micvAt cicIt?', 'או״ח י״ח א׳: ציצית היא מצוות יום — וראיתם אותו, ולא בלילה.',
         'ביום', ['בלילה בלבד', 'רק בשבת']),
        ('l_shirt', 'חולצה רגילה בלי ארבע כנפות פתוחות, האם היא חייבת בציצית?', 'xulcA ragilA blI arbA knafOt ptuxOt, ha' + "'" + 'Im hI xayEvet becicIt?', 'חולצה רגילה שאינה בעלת ארבע כנפות פתוחות פטורה מציצית.',
         'פטור מציצית', ['חייב בציצית', 'חייב רק בלילה']),
        ('l_tallit_katan', 'טלית קטן בעלת ארבע כנפות פתוחות, האם היא חייבת בציצית?', 'talIt katAn ba' + "'" + 'alAt arbA knafOt ptuxOt, ha' + "'" + 'Im hI xayEvet becicIt?', 'טלית קטן נועדה לקיים את מצוות ארבע כנפות במשך כל היום.',
         'חייב בציצית', ['פטור מציצית', 'חייב רק בלילה']),
    ]
    for grp, text, sound, clue, ans, others in tz_little:
        register(ans, others)
        add('tzitzit', '1', grp, 'tzitzit', text, sound, clue, ans, others)

    tz_big = [
        ('g_knots', 'כמה קשרים כפולים קושרים בכל כנף של הציצית?', 'kAma kSarIm kfulIm koSrIm bexOl kanAf Sel hacicIt?', 'או״ח י״א י״ד: חמישה קשרים כפולים כנגד חמישה חומשי תורה.',
         'חמישה קשרים כפולים', ['שלושה קשרים כפולים', 'שבעה קשרים כפולים', 'עשרה קשרים כפולים']),
        ('g_613', 'מה מזכיר לנו הצירוף של גימטריה ציצית עם שמונה חוטים וחמישה קשרים לפי רש״י?', 'mA mazkIr lAnu hacerUf Sel gimatriyA cicIt Im SmonA xutIm vaxamiSA kSarIm lefI rASi?', 'רש״י במדבר ט״ו ל״ט: ציצית בגימטריה 600 + 8 חוטים + 5 קשרים = 613 (תרי״ג מצוות).',
         'תריג מצוות', ['עשרת הדברות בלבד', 'שבע מצוות בני נח', 'שישים מצוות']),
        ('g_blessing_katan', 'איזו ברכה מברכים על לבישת טלית קטן?', 'Eyzo braxA mevarxIm al leviSAt talIt katAn?', 'או״ח ח׳ ו׳: על טלית קטן מברכים על מצוות ציצית (ועל טלית גדול להתעטף בציצית).',
         'על מצוות ציצית', ['להתעטף בציצית', 'לקשור ציצית', 'לשמור ציצית']),
        ('g_blessing_gadol', 'איזו ברכה מברכים על התעטפות בטלית גדול?', 'Eyzo braxA mevarxIm al hit' + "'" + 'atfUt betalIt gadOl?', 'או״ח ח׳ ו׳: על טלית גדול שמתעטפים בה מברכים להתעטף בציצית.',
         'להתעטף בציצית', ['על מצוות ציצית', 'לקשור ציצית', 'לשמור ציצית']),
        ('g_morning_time', 'מאימתי בבוקר מגיע זמן ברכת הציצית?', 'me' + "'" + 'eymatAy babOker magI' + "'" + 'a zmAn birkAt hacicIt?', 'או״ח י״ח ג׳: משיכיר בין תכלת ללבן — כשהאור מספיק כדי להבחין בין הצבעים.',
         'משיכיר בין תכלת ללבן', ['מחצות הלילה', 'רק בצהריים', 'רק בצאת הכוכבים']),
        ('g_lishma', 'באיזו כוונה חייבים לטוות ולשזור את חוטי הציצית?', 'be' + "'" + 'Eyzo kavanA xayavIm litvOt veliSzOr Et xutEy hacicIt?', 'או״ח י״א א׳: טוויית חוטי הציצית ושזירתם צריכות להיעשות לשם מצוות ציצית (לשמה).',
         'לשמה', ['במכונה בלבד', 'בחול המועד בלבד', 'רק מצבע כחול']),
        ('g_night', 'מתי זמן החיוב והברכה של מצוות ציצית?', 'matAy zmAn haxiyUv vehabraxA Sel micvAt cicIt?', 'או״ח י״ח א׳: ביום — שנאמר וראיתם אותו, פרט לכסות לילה.',
         'ביום', ['בלילה בלבד', 'רק בשבת', 'מחצות הלילה']),
        ('g_ends_big', 'כמה קצוות חוטים יש בכל כנף לאחר הכפלת ארבעת החוטים?', 'kAma kcAvot xutIm yES bexOl kanAf le' + "'" + 'axAr haxpalAt arba' + "'" + 'At haxutIm?', 'או״ח י״א י״ב: ארבעה חוטים שנכפלים יוצרים שמונה קצוות בכל כנף.',
         'שמונה קצוות', ['ארבעה קצוות', 'חמישה קצוות', 'שלושה קצוות']),
        ('g_parasha_big', 'באיזו פרשה בתורה נאמרה מצוות ציצית המוזכרת בפרשה השלישית של שמע?', 'be' + "'" + 'Eyzo paraSA batorA ne' + "'" + 'emrA micvAt cicIt hamuzkEret baparaSA haSliSIt Sel SmA?', 'במדבר ט״ו ל״ז–מ״א, סוף פרשת שלח.',
         'פרשת שלח', ['פרשת בראשית', 'פרשת נח', 'שבע מצוות בני נח']),
        ('g_corners_big', 'בגד מרובע בעל כמה כנפות חייב בציצית מן התורה?', 'bEged merubA bA' + "'" + 'al kAma knafOt xayAv becicIt min hatorA?', 'ארבע כנפות (דברים כ״ב י״ב, או״ח י׳ א׳).',
         'ארבע כנפות', ['שלוש כנפות', 'שתי כנפות', 'חמישה קצוות']),
    ]
    for grp, text, sound, clue, ans, others in tz_big:
        register(ans, others)
        add('tzitzit', '2', grp, 'tzitzit', text, sound, clue, ans, others)

    tz_teen = [
        ('t_ashkenaz_windings', 'מהו סדר הכריכות המקובל בין חמשת הקשרים לפי מנהג אשכנז?', 'mAhu sEder hakrixOt hamekubAl bEyn xamESet hakSarIm lefI minhAg aSkenAz?', 'רמ״א או״ח י״א י״ד: 7, 8, 11, 13 (יחד 39 = ה׳ אחד בגימטריה).',
         'שבע, שמונה, אחת עשרה, שלוש עשרה', ['עשר, חמש, שש, חמש', 'שלוש, שלוש, שלוש, שלוש', 'חמש, עשר, חמש עשרה, עשרים']),
        ('t_sephardi_windings', 'מהו סדר הכריכות המקובל בין חמשת הקשרים לפי מנהג ספרד ועדות המזרח?', 'mAhu sEder hakrixOt hamekubAl bEyn xamESet hakSarIm lefI minhAg sfarAd va' + "'" + 'adOt hamizrAx?', 'מנהג ספרד ועדות המזרח (כף החיים י״א): 10, 5, 6, 5 כנגד אותיות שם הוויה (26).',
         'עשר, חמש, שש, חמש', ['שבע, שמונה, אחת עשרה, שלוש עשרה', 'שלוש, שלוש, שלוש, שלוש', 'חמש, עשר, חמש עשרה, עשרים']),
        ('t_proportion', 'מהו היחס הנדרש בין החלק הקשור לחוטים התלויים?', 'mAhu hayAxas hanidrAS bEyn haxElek hakaSUr laxutIm hatluyIm?', 'או״ח י״א י״ד: שליש גדיל (הכריכות והקשרים) ושני שלישים ענף (החוטים התלויים).',
         'שליש גדיל ושני שלישים ענף', ['חצי גדיל וחצי ענף', 'שני שלישים גדיל ושליש ענף', 'הכול קשור בלי חוטים חופשיים']),
        ('t_torn_root', 'אם נקרע חוט שלם מעיקר הקשר ולא נשאר ממנו דבר, מה דין הציצית?', 'Im nikrA xUt SalEm me' + "'" + 'ikAr hakESer velO niS' + "'" + 'Ar mimEnu davAr, mA dIn hacicIt?', 'או״ח י״ב א׳: חוט שנקרע מעיקרו ללא כדי עניבה פוסל את הציצית.',
         'הציצית פסולה', ['הציצית כשרה לכתחילה', 'כשרה אם נותר כדי עניבה', 'אין התכלת מעכב את הלבן']),
        ('t_kedei_aniva', 'אם נקרעו קצות חוטים בציצית אך נשאר מהם אורך המספיק לקשירת לולאה, מה הדין?', 'Im nikre' + "'" + 'U kcOt xutIm becicIt Ax niS' + "'" + 'Ar mehEm Orex hamaspIk likSirAt lula' + "'" + 'A, mA hadIn?', 'או״ח י״ב א׳: אם נשאר בחוט כדי עניבה, הציצית כשרה בדיעבד (ויש לברר פרטי מקרה).',
         'כשרה אם נותר כדי עניבה', ['הציצית פסולה', 'בלי תכלת אסור ללבוש ציצית', 'חייבים לצבוע בצבע סינתטי']),
        ('t_techelet', 'מה קובעת המשנה במסכת מנחות כשמשיגים חוטי לבן ללא תכלת?', 'mA kovA' + "'" + 'at hamiSnA bemasExet menaxOt kSemasigIm xutEy lavAn lelO txElet?', 'משנה מנחות ד׳ א׳: התכלת אינה מעכבת את הלבן, והלבן אינו מעכב את התכלת.',
         'אין התכלת מעכב את הלבן', ['בלי תכלת אסור ללבוש ציצית', 'חייבים לצבוע בצבע סינתטי', 'הלבן מעכב רק ביום טוב']),
        ('t_women_exempt', 'מדוע נשים פטורות ממצוות ציצית לפי השולחן ערוך?', 'madU' + "'" + 'a naSIm pturOt mimicvAt cicIt lefI haSulxAn arUx?', 'או״ח י״ז ב׳: ציצית היא מצוות עשה שהזמן גרמא (נוהגת ביום ולא בלילה).',
         'מצוות עשה שהזמן גרמא', ['מצווה הנוהגת רק בארץ ישראל', 'מצוות לא תעשה', 'מצווה רק לכהנים']),
        ('t_borrowed', 'השואל טלית מחברו ללא ציצית כדי ללובשה באופן זמני, מה דינה?', 'haSo' + "'" + 'El talIt mexaverO lelO cicIt kedEy lelovSA be' + "'" + 'Ofen zmanI, mA dinA?', 'או״ח י״ד ג׳: טלית שאולה פטורה מציצית שלושים יום (ומברכים אם שאל טלית מצויצת לתפילה).',
         'פטורה מציצית עד שלושים יום', ['חייבת מיד מן התורה', 'אסור לשאול טלית מחבר', 'חייבת רק לשעה אחת']),
        ('t_time_teen', 'מהי הגדרת תחילת זמן ציצית בשחרית?', 'mahI hagdarAt txilAt zmAn cicIt beSaxarIt?', 'או״ח י״ח ג׳: משיכיר בין תכלת ללבן.',
         'משיכיר בין תכלת ללבן', ['מחצות הלילה', 'רק בצהריים', 'רק בצאת הכוכבים']),
        ('t_lishma_teen', 'באיזה תנאי בסיסי צריכים להיטוות חוטי הציצית?', 'be' + "'" + 'Eyze tnAy bsisI crixIm lehitavOt xutEy hacicIt?', 'או״ח י״א א׳: לשמה — לשם מצוות ציצית.',
         'לשמה', ['במכונה בלבד', 'בחול המועד בלבד', 'רק מצבע כחול']),
    ]
    for grp, text, sound, clue, ans, others in tz_teen:
        register(ans, others)
        add('tzitzit', '3', grp, 'tzitzit', text, sound, clue, ans, others)

    # 3. TEFILLIN (#83) — שו"ע או"ח כ"ה–ל"ד
    tf_big = [
        ('g_put_order', 'מהו סדר הנחת התפילין בבוקר?', 'mAhu sEder hanaxAt hatfilIn babOker?', 'או״ח כ״ה ה׳: מניחים תחילה תפילין של יד ואחר כך תפילין של ראש.',
         'של יד קודם ואחר כך של ראש', ['של ראש קודם ואחר כך של יד', 'שניהם בדיוק באותו רגע', 'אין חשיבות לסדר ההנחה']),
        ('g_remove_order', 'מהו סדר חליצת התפילין בסיום התפילה?', 'mAhu sEder xalicAt hatfilIn besiyUm hatfilA?', 'או״ח כ״ח ב׳: חולצים תחילה של ראש ואחר כך של יד, כדי שלא יהיו של ראש לבדם.',
         'של ראש קודם ואחר כך של יד', ['של יד קודם ואחר כך של ראש', 'שניהם בדיוק באותו רגע', 'אין חשיבות לסדר ההנחה']),
        ('g_hand_spot', 'היכן בדיוק מניחים את תפילין של יד?', 'heyxAn bediyUk menixIm Et tfilIn Sel yAd?', 'או״ח כ״ז א׳: על הקיבורת (השריר הגבוה בזרוע מעל המרפק), נוטה מעט כלפי הלב.',
         'על הקיבורת בזרוע מעל המרפק', ['על כף היד ליד האצבעות', 'על האמה מתחת למרפק', 'על הכתף']),
        ('g_right_handed', 'על איזו זרוע מניח אדם ימני את תפילין של יד?', 'al Eyzo zrO' + "'" + 'a menI' + "'" + 'ax adAm yemanI Et tfilIn Sel yAd?', 'או״ח כ״ז א׳: על יד שמאל (יד כהה), כנגד הלב.',
         'זרוע שמאל', ['זרוע ימין', 'כל זרוע שירצה', 'על שתי הזרועות יחד']),
        ('g_left_handed', 'על איזו זרוע מניח אדם שמאלי את תפילין של יד?', 'al Eyzo zrO' + "'" + 'a menI' + "'" + 'ax adAm smolI Et tfilIn Sel yAd?', 'או״ח כ״ז ו׳: איטר יד (שמאלי) מניח על זרוע ימין, שהיא היד החלשה שלו.',
         'זרוע ימין', ['זרוע שמאל', 'כל זרוע שירצה', 'על שתי הזרועות יחד']),
        ('g_head_spot', 'היכן בדיוק מניחים את בית תפילין של ראש?', 'heyxAn bediyUk menixIm Et bEyt tfilIn Sel rOS?', 'או״ח כ״ז ט׳: במקום שמתחיל השיער מעל המצח, ממורכז בין העיניים, ולא על המצח עצמו.',
         'במקום שמתחיל השיער מעל המצח', ['במרכז המצח מתחת לקו השיער', 'על הצד הימני של הראש', 'על קצה העורף']),
        ('g_knot_spot', 'היכן צריך להיות מונח הקשר של תפילין של ראש?', 'heyxAn carIx lihyOt munAx hakESer Sel tfilIn Sel rOS?', 'או״ח כ״ז י׳: הקשר יושב מאחור בגומחת העורף, בגובה סוף הגולגולת.',
         'בגומחת העורף מאחור', ['מעל אוזן ימין', 'במרכז הקודקוד', 'על המצח מלפנים']),
        ('g_when', 'מתי מניחים תפילין על פי ההלכה?', 'matAy menixIm tfilIn al pI hahalaxA?', 'או״ח ל״א א׳, ל׳ א׳: בימי חול ביום בלבד, ואין מניחים בשבת וביום טוב.',
         'בימי חול ביום בלבד', ['בשבת וביום טוב', 'בלילה בלבד בתפילת ערבית', 'רק בראש חודש']),
        ('g_rosh_boxes', 'לכמה בתים פנימיים מחולק בית תפילין של ראש?', 'lexAma batIm pnimiyIm mexulAk bEyt tfilIn Sel rOS?', 'או״ח ל״ב מ״ד: לתפילין של ראש ארבעה בתים נפרדים לארבע הפרשיות.',
         'ארבעה בתים', ['בית אחד', 'שני בתים', 'שבעה בתים']),
        ('g_yad_boxes', 'כמה בתים פנימיים יש בתפילין של יד?', 'kAma batIm pnimiyIm yES bitfilIn Sel yAd?', 'או״ח ל״ב מ״ד: בתפילין של יד בית אחד שבו ארבע הפרשיות על קלף אחד.',
         'בית אחד', ['ארבעה בתים', 'שני בתים', 'שבעה בתים']),
        ('g_color', 'מהו הצבע ההלכתי הנדרש לבתי התפילין ולרצועות?', 'mAhu hacEva hahilxatI hanidrAS levatEy hatfilIn velarecu' + "'" + 'Ot?', 'או״ח ל״ב מ׳: הלכה למשה מסיני שהבתים והרצועות יהיו שחורים.',
         'צבע שחור', ['צבע לבן', 'צבע כחול', 'צבע ירוק']),
        ('g_no_talk', 'מה הדין לגבי דיבור בין הנחת של יד להנחת של ראש?', 'mA hadIn legabEy dibUr bEyn hanaxAt Sel yAd lehanaxAt Sel rOS?', 'או״ח כ״ה ט׳: אסור להפסיק בדיבור בין הנחת תפילין של יד להנחת של ראש.',
         'אסור לדבר בין של יד לשל ראש', ['מותר לשוחח כרגיל', 'חייבים לשתות מים ביניהם', 'ממתינים שעה בין של יד לשל ראש']),
    ]
    for grp, text, sound, clue, ans, others in tf_big:
        register(ans, others)
        add('tefillin', '2', grp, 'tefillin', text, sound, clue, ans, others)

    tf_teen = [
        ('t_four_parashot', 'מהן ארבע הפרשיות הכתובות בתפילין לפי סדר רש״י?', 'mahEn arbA haparaSiyOt haktuvOt batfilIn lefI sEder rASi?', 'או״ח ל״ד א׳: קדש לי (שמות י״ג), והיה כי יביאך (שמות י״ג), שמע (דברים ו׳), והיה אם שמוע (דברים י״א).',
         'קדש, והיה כי יביאך, שמע, והיה אם שמוע', ['שמע, בראשית, שמות, ויקרא', 'עשרת הדברות וברכת כהנים', 'קדש והיה אם שמוע בלבד']),
        ('t_rt_diff', 'מה ההבדל העיקרי בין תפילין של רש״י לתפילין של רבנו תם?', 'mA hahevdEl ha' + "'" + 'ikarI bEyn tfilIn Sel rASi litfilIn Sel rabEnu tAm?', 'או״ח ל״ד ב׳: אצל רש״י סדרן שמע ואחריה והיה אם שמוע, ואצל רבנו תם הסדר בשני הבתים האחרונים מתחלף.',
         'מיקום שמע והיה אם שמוע מתחלף', ['מספר הפרשיות שונה לגמרי', 'צבע הרצועות שונה', 'מניחים את של ראש קודם']),
        ('t_sephardi_blessing', 'כמה ברכות מברכים על הנחת תפילין לפי מנהג ספרד כשלא הפסיק?', 'kAma braxOt mevarxIm al hanaxAt tfilIn lefI minhAg sfarAd kSelO hifsIk?', 'שו״ע או״ח כ״ה ה׳: לפי מנהג ספרד מברכים ברכה אחת בלבד — להניח תפילין — על של יד ושל ראש.',
         'ברכה אחת להניח תפילין על שתיהן', ['שתי ברכות: להניח תפילין ועל מצוות תפילין', 'שלוש ברכות בכל יום', 'לא מברכים על התפילין כלל']),
        ('t_ashkenazi_blessing', 'כמה ברכות מברכים על הנחת תפילין לפי מנהג אשכנז?', 'kAma braxOt mevarxIm al hanaxAt tfilIn lefI minhAg aSkenAz?', 'רמ״א או״ח כ״ה ה׳: לפי מנהג אשכנז מברכים שתי ברכות — להניח תפילין על של יד, ועל מצוות תפילין על של ראש.',
         'שתי ברכות: להניח תפילין ועל מצוות תפילין', ['ברכה אחת להניח תפילין על שתיהן', 'שלוש ברכות בכל יום', 'לא מברכים על התפילין כלל']),
        ('t_shin', 'אילו אותיות בולטות משני צדדיו של בית תפילין של ראש?', 'Eylu otiyOt boltOt miSnEy cdadAv Sel bEyt tfilIn Sel rOS?', 'או״ח ל״ב מ״ב: מימין שין של שלושה ראשים ומשמאל שין של ארבעה ראשים.',
         'שין של שלושה ראשים ושין של ארבעה ראשים', ['שתי אותיות אלף זהות', 'אות תו ואות מם', 'אין אותיות על הבית כלל']),
        ('t_why_no_shabbat', 'מדוע אין מניחים תפילין בשבת וביום טוב לפי הגמרא?', 'madU' + "'" + 'a Eyn menixIm tfilIn beSabAt uveyOm tOv lefI hagmarA?', 'עירובין צ״ו ע״א, או״ח ל״א א׳: התפילין הן אות, ושבת ויום טוב הם עצמם אות.',
         'כי שבת ויום טוב הם עצמם אות', ['כי אסור להוציא תפילין מהתיק', 'כי התפילה בשבת קצרה יותר', 'כי רק כהנים מניחים בשבת']),
        ('t_tallit_first', 'באיזה סדר מתעטפים בטלית ומניחים תפילין לפי כלל תדיר קודם?', 'be' + "'" + 'Eyze sEder mit' + "'" + 'atfIm betalIt umenixIm tfilIn lefI klAl tadIr kOdem?', 'או״ח כ״ה א׳: טלית קודמת לתפילין כי מצוות ציצית נוהגת גם בשבת ויום טוב (תדיר).',
         'טלית לפני תפילין', ['תפילין לפני טלית', 'תמיד רק תפילין בלי טלית', 'לא משנה הסדר כלל']),
        ('t_tisha_bav', 'מתי מניחים תפילין בתשעה באב לפי המנהג הרווח?', 'matAy menixIm tfilIn betiS' + "'" + 'A be' + "'" + 'Av lefI haminhAg haravEx?', 'או״ח תקנ״ה א׳: תפילין נקראים פאר, ולכן מניחים אותם בתשעה באב בתפילת מנחה ולא בשחרית.',
         'מניחים בתפילת מנחה ולא בשחרית', ['מניחים רק בלילה', 'לא מניחים כלל בתשעה באב', 'מניחים פעמיים בשחרית']),
        ('t_left_handed_teen', 'איטר יד הכותב ועושה מלאכתו ביד שמאל, על איזו זרוע מניח של יד?', 'itEr yAd hakotEv ve' + "'" + 'osE melaxtO beyAd smOl, al Eyzo zrO' + "'" + 'a menI' + "'" + 'ax Sel yAd?', 'או״ח כ״ז ו׳: על זרוע ימין, שהיא היד החלשה שלו (יד כהה).',
         'זרוע ימין', ['זרוע שמאל', 'כל זרוע שירצה', 'על שתי הזרועות יחד']),
        ('t_remove_teen', 'מהו סדר חליצת התפילין הנלמד מהפסוק והיו לטוטפות בין עיניך?', 'mAhu sEder xalicAt hatfilIn hanilmAd mehapasUk vehayU letotafOt bEyn eynExa?', 'או״ח כ״ח ב׳: כל זמן שבין עיניך יהיו שתיים — לכן חולצים של ראש תחילה ואחר כך של יד.',
         'של ראש קודם ואחר כך של יד', ['של יד קודם ואחר כך של ראש', 'שניהם בדיוק באותו רגע', 'אין חשיבות לסדר ההנחה']),
    ]
    for grp, text, sound, clue, ans, others in tf_teen:
        register(ans, others)
        add('tefillin', '3', grp, 'tefillin', text, sound, clue, ans, others)


def economy(previews):
    choice_ipa = {
        # Shekels (#53)
        'שקל אחד': 'SEkel exAd',
        'שני שקלים': 'SnEy SkalIm',
        'שלושה שקלים': 'SloSA SkalIm',
        'ארבעה שקלים': 'arba' + "'" + 'A SkalIm',
        'חמישה שקלים': 'xamiSA SkalIm',
        'שישה שקלים': 'SiSA SkalIm',
        'שבעה שקלים': 'Siv' + "'" + 'A SkalIm',
        'שמונה שקלים': 'SmonA SkalIm',
        'תשעה שקלים': 'tiS' + "'" + 'A SkalIm',
        'עשרה שקלים': 'asarA SkalIm',
        'ארבעה עשר שקלים': 'arba' + "'" + 'A asAr SkalIm',
        'שישה עשר שקלים': 'SiSA asAr SkalIm',
        'שבעה עשר שקלים': 'Siv' + "'" + 'A asAr SkalIm',
        'שמונה עשר שקלים': 'SmonA asAr SkalIm',
        'עשרים שקלים': 'esrIm SkalIm',
        'עשרים ושניים שקלים': 'esrIm uSnAyim SkalIm',
        'עשרים ושישה שקלים': 'esrIm veSiSA SkalIm',
        'חמישים שקלים': 'xamiSIm SkalIm',
        'מאה שקלים': 'me' + "'" + 'A SkalIm',
        'מאתיים שקלים': 'matAyim SkalIm',
        'שני מטבעות של שקל אחד': 'SnEy matbe' + "'" + 'Ot Sel SEkel exAd',
        'שלושה מטבעות של שקל אחד': 'SloSA matbe' + "'" + 'Ot Sel SEkel exAd',
        'חמישה מטבעות של שקל אחד': 'xamiSA matbe' + "'" + 'Ot Sel SEkel exAd',
        'שני שקלים, שני שקלים ושקל אחד': 'SnEy SkalIm, SnEy SkalIm veSEkel exAd',
        'שני שקלים ושקל אחד': 'SnEy SkalIm veSEkel exAd',
        'חמישה שקלים ושקל אחד': 'xamiSA SkalIm veSEkel exAd',
        'שני מטבעות של חמישה שקלים': 'SnEy matbe' + "'" + 'Ot Sel xamiSA SkalIm',
        'שני מטבעות של שני שקלים': 'SnEy matbe' + "'" + 'Ot Sel SnEy SkalIm',
        'שלושה מטבעות של חמישה שקלים': 'SloSA matbe' + "'" + 'Ot Sel xamiSA SkalIm',
        'חמישה שקלים ושני שקלים': 'xamiSA SkalIm uSnEy SkalIm',
        'עשרה שקלים ושני שקלים': 'asarA SkalIm uSnEy SkalIm',
        'חמישה שקלים, שני שקלים ושקל אחד': 'xamiSA SkalIm, SnEy SkalIm veSEkel exAd',
        'חמישה שקלים, שני שקלים ושני שקלים': 'xamiSA SkalIm, SnEy SkalIm uSnEy SkalIm',
        'שני מטבעות של חמישים אגורות': 'SnEy matbe' + "'" + 'Ot Sel xamiSIm agorOt',
        'ארבעה מטבעות של חמישים אגורות': 'arba' + "'" + 'A matbe' + "'" + 'Ot Sel xamiSIm agorOt',
        'עשרה מטבעות של חמישים אגורות': 'asarA matbe' + "'" + 'Ot Sel xamiSIm agorOt',
        'חמישה מטבעות של חמישים אגורות': 'xamiSA matbe' + "'" + 'Ot Sel xamiSIm agorOt',
        'שני מטבעות של עשרה שקלים': 'SnEy matbe' + "'" + 'Ot Sel asarA SkalIm',
        'שלושה מטבעות של עשרה שקלים': 'SloSA matbe' + "'" + 'Ot Sel asarA SkalIm',
        'שטר של חמישים שקלים': 'StAr Sel xamiSIm SkalIm',
        'שני שטרות של עשרים ומטבע של עשרה שקלים': 'SnEy StarOt Sel esrIm umatbE' + "'" + 'a Sel asarA SkalIm',
        'שני שטרות של עשרים שקלים': 'SnEy StarOt Sel esrIm SkalIm',
        'שלושה שטרות של עשרים שקלים': 'SloSA StarOt Sel esrIm SkalIm',
        'חמישה מטבעות של חמישה שקלים': 'xamiSA matbe' + "'" + 'Ot Sel xamiSA SkalIm',
        'שני שטרות של חמישים שקלים': 'SnEy StarOt Sel xamiSIm SkalIm',
        'שלושה שטרות של חמישים שקלים': 'SloSA StarOt Sel xamiSIm SkalIm',
        'ארבעה מטבעות של עשרה שקלים': 'arba' + "'" + 'A matbe' + "'" + 'Ot Sel asarA SkalIm',
        'עשרים, עשרה, חמישה, שני שקלים ושקל אחד': 'esrIm, asarA, xamiSA, SnEy SkalIm veSEkel exAd',
        'עשרים, עשרה וחמישה שקלים': 'esrIm, asarA vaxamiSA SkalIm',
        'חמישים שקלים ושני שקלים': 'xamiSIm SkalIm uSnEy SkalIm',
        'חמישה שקלים, שקל אחד וחמישים אגורות': 'xamiSA SkalIm, SEkel exAd vaxamiSIm agorOt',
        'חמישה שקלים וחמישים אגורות': 'xamiSA SkalIm vaxamiSIm agorOt',
        'עשרה שקלים וחמישים אגורות': 'asarA SkalIm vaxamiSIm agorOt',
        'בשטר של חמישים שקלים': 'biStAr Sel xamiSIm SkalIm',
        'בעשרים ושני מטבעות של עשרה': 'be' + "'" + 'esrIm uSnEy matbe' + "'" + 'Ot Sel asarA',
        'הסכומים שווים בדיוק': 'hasxumIm SavIm bediyUk',
        'אי אפשר לדעת': 'I efSAr ladA' + "'" + 'at',
        'אדום': 'adOm',
        'ירוק': 'yarOk',
        'כחול': 'kaxOl',
        'כתום': 'katOm',
        'עשרה מטבעות של עשר אגורות': 'asarA matbe' + "'" + 'Ot Sel Eser agorOt',
        'חמישה מטבעות של עשר אגורות': 'xamiSA matbe' + "'" + 'Ot Sel Eser agorOt',
        'שני מטבעות של עשר אגורות': 'SnEy matbe' + "'" + 'Ot Sel Eser agorOt',
        'מאה מטבעות של עשר אגורות': 'me' + "'" + 'A matbe' + "'" + 'Ot Sel Eser agorOt',
        'ארבעה פריטים: חמישים, עשרים, שניים ואחד': 'arba' + "'" + 'A pritIm: xamiSIm, esrIm, SnAyim ve' + "'" + 'exAd',
        'שלושה פריטים: חמישים, עשרים ושלושה': 'SloSA pritIm: xamiSIm, esrIm uSloSA',
        'חמישה פריטים: חמישים, עשרים ושלושה מטבעות של שקל': 'xamiSA pritIm: xamiSIm, esrIm uSloSA matbe' + "'" + 'Ot Sel SEkel',
        'שישה פריטים: שלושה של עשרים, עשרה ושלושה של שקל': 'SiSA pritIm: SloSA Sel esrIm, asarA uSloSA Sel SEkel',
        'חמישה פריטים: מאה, עשרים, עשרה, חמישה ואחד': 'xamiSA pritIm: me' + "'" + 'A, esrIm, asarA, xamiSA ve' + "'" + 'exAd',
        'ארבעה פריטים: מאה, עשרים, עשרה ושישה': 'arba' + "'" + 'A pritIm: me' + "'" + 'A, esrIm, asarA veSiSA',
        'שישה פריטים: שניים של חמישים, עשרים, עשרה, חמישה ואחד': 'SiSA pritIm: SnAyim Sel xamiSIm, esrIm, asarA, xamiSA ve' + "'" + 'exAd',
        'שלושה פריטים: מאה, שלושים ושישה': 'SloSA pritIm: me' + "'" + 'A, SloSIm veSiSA',
        'שקל אחד ושלושים אגורות': 'SEkel exAd uSloSIm agorOt',
        'שקל אחד ושבעים אגורות': 'SEkel exAd veSiv' + "'" + 'Im agorOt',
        'שני שקלים ושלושים אגורות': 'SnEy SkalIm uSloSIm agorOt',
        'שבעים אגורות': 'Siv' + "'" + 'Im agorOt',
        'שני שקלים ושבעים אגורות': 'SnEy SkalIm veSiv' + "'" + 'Im agorOt',
        'שלושה שקלים ושלושים אגורות': 'SloSA SkalIm uSloSIm agorOt',
        'שישה פריטים: חמישים, עשרים, עשרה, חמישה, שניים ואחד': 'SiSA pritIm: xamiSIm, esrIm, asarA, xamiSA, SnAyim ve' + "'" + 'exAd',
        'חמישה פריטים: חמישים, עשרים, עשרה, חמישה ושלושה': 'xamiSA pritIm: xamiSIm, esrIm, asarA, xamiSA uSloSA',
        'ארבעה פריטים: חמישים, שלושים, חמישה ושלושה': 'arba' + "'" + 'A pritIm: xamiSIm, SloSIm, xamiSA uSloSA',
        'שבעה פריטים: ארבעה של עשרים, חמישה, שניים ואחד': 'Siv' + "'" + 'A pritIm: arba' + "'" + 'A Sel esrIm, xamiSA, SnAyim ve' + "'" + 'exAd',
        'שני מטבעות של שני שקלים, חמישים אגורות ושני מטבעות של עשר אגורות': 'SnEy matbe' + "'" + 'Ot Sel SnEy SkalIm, xamiSIm agorOt uSnEy matbe' + "'" + 'Ot Sel Eser agorOt',
        'שני מטבעות של שני שקלים ושלושה מטבעות של עשר אגורות': 'SnEy matbe' + "'" + 'Ot Sel SnEy SkalIm uSloSA matbe' + "'" + 'Ot Sel Eser agorOt',
        'חמישה שקלים פחות חמישים אגורות': 'xamiSA SkalIm paxOt xamiSIm agorOt',
        'שני מטבעות של שקל אחד, חמישים אגורות ושני מטבעות של עשר אגורות': 'SnEy matbe' + "'" + 'Ot Sel SEkel exAd, xamiSIm agorOt uSnEy matbe' + "'" + 'Ot Sel Eser agorOt',
        # Smart shopping (#70)
        'אריזת הקילוגרם באחד עשר שקלים': 'arizAt hakilogrAm be' + "'" + 'axAd asAr SkalIm',
        'אריזת חמש מאות הגרם בשישה שקלים': 'arizAt xamES me' + "'" + 'Ot hagrAm beSiSA SkalIm',
        'שתיהן שוות בדיוק לקילוגרם': 'SteyhEn SavOt bediyUk lakilogrAm',
        'אי אפשר לחשב': 'I efSAr lexasEv',
        'בקבוק הליטר בשבעה שקלים': 'bakbUk halIter beSiv' + "'" + 'A SkalIm',
        'בקבוק שני הליטר בחמישה עשר שקלים': 'bakbUk SnEy halIter baxamiSA asAr SkalIm',
        'שניהם שווים בדיוק לליטר': 'SneyhEm SavIm bediyUk lalIter',
        'תמיד האריזה הגדולה יותר': 'tamId ha' + "'" + 'arizA hagdolA yotEr',
        'מארז ארבעת היוגורטים': 'ma' + "'" + 'arAz arba' + "'" + 'At hayOgurtim',
        'קניית ארבעה יוגורטים בודדים': 'kniyAt arba' + "'" + 'A yOgurtim bodedIm',
        'המחיר ליחידה זהה לגמרי': 'hamexIr layexidA zehE legamrEy',
        'תמיד עדיף לקנות בודד': 'tamId adIf liknOt bodEd',
        'משלמים עשרים שקלים על שניים, כלומר עשרה שקלים ליחידה': 'meSalmIm esrIm SkalIm al SnAyim, klomAr asarA SkalIm layexidA',
        'משלמים ארבעים שקלים על שניים': 'meSalmIm arba' + "'" + 'Im SkalIm al SnAyim',
        'משלמים שלושים שקלים על שניים': 'meSalmIm SloSIm SkalIm al SnAyim',
        'מקבלים מוצר אחד בלי לשלם כלל': 'mekablIm mocAr exAd blI leSalEm klAl',
        'כן, הסכום הוא ארבעים ושמונה שקלים ונשארים שניים': 'kEn, hasxUm hU arba' + "'" + 'Im uSmonA SkalIm veniS' + "'" + 'arIm SnAyim',
        'לא, חסרים שני שקלים': 'lO, xaserIm SnEy SkalIm',
        'כן, נשארים עשרה שקלים': 'kEn, niS' + "'" + 'arIm asarA SkalIm',
        'לא, הסכום הוא חמישים ושמונה שקלים': 'lO, hasxUm hU xamiSIm uSmonA SkalIm',
        'לקנות רק קרטון אחד שלא ייזרק': 'liknOt rAk kartOn exAd SelO yizarEk',
        'לקנות שלושה קרטונים כדי לנצל את המבצע': 'liknOt SloSA kartonIm kedEy lenacEl Et hamivcA',
        'לקנות שישה קרטונים': 'liknOt SiSA kartonIm',
        'לקנות בלי לבדוק תאריך תפוגה': 'liknOt blI livdOk ta' + "'" + 'arIx tfugA',
        'חיוב כפול על אותו פריט': 'xiyUv kafUl al otO parIt',
        'המחיר בקבלה נמוך מדי': 'hamexIr bakabalA namUx midAy',
        'שכחו לחייב על הספר': 'SaxexU lexayEv al hasEfer',
        'אין שום טעות בקבלה': 'Eyn SUm ta' + "'" + 'Ut bakabalA',
        'בדיקת המחיר למאה גרם או לליטר': 'bdikAt hamexIr leme' + "'" + 'A grAm O lalIter',
        'בחירת האריזה הצבעונית ביותר': 'bxirAt ha' + "'" + 'arizA haciv' + "'" + 'onIt beyotEr',
        'בחירת האריזה הגדולה ביותר תמיד': 'bxirAt ha' + "'" + 'arizA hagdolA beyotEr tamId',
        'בחירת המוצר שנמצא בגובה העיניים': 'bxirAt hamocAr SenimcA begOva ha' + "'" + 'eynAyim',
        'המחברת הרגילה והעט בחמישה עשר שקלים': 'hamaxbEret haragilA veha' + "'" + 'Et baxamiSA asAr SkalIm',
        'המחברת המהודרת והעט': 'hamaxbEret hamehudEret veha' + "'" + 'Et',
        'שתי האפשרויות נכנסות בתקציב': 'StEy ha' + "'" + 'efSaruyOt nixnasOt batakcIv',
        'אף אפשרות לא נכנסת בתקציב': 'Af efSarUt lO nixnEset batakcIv',
        'שני חטיפים בודדים בעשרים ושניים שקלים': 'SnEy xatifIm bodedIm be' + "'" + 'esrIm uSnAyim SkalIm',
        'מבצע שניים בעשרים וארבעה שקלים': 'mivcA SnAyim be' + "'" + 'esrIm ve' + "'" + 'arba' + "'" + 'A SkalIm',
        'המחיר זהה בשני המקרים': 'hamexIr zehE biSnEy hamikrIm',
        'מבצע תמיד זול יותר': 'mivcA tamId zOl yotEr',
        'אריזת מאתיים וחמישים הגרם בארבעה שקלים למאה גרם': 'arizAt matAyim vaxamiSIm hagrAm be' + "'" + 'arba' + "'" + 'A SkalIm leme' + "'" + 'A grAm',
        'אריזת ארבע מאות הגרם בארבעה שקלים וחצי למאה גרם': 'arizAt arbA me' + "'" + 'Ot hagrAm be' + "'" + 'arba' + "'" + 'A SkalIm vaxEci leme' + "'" + 'A grAm',
        'שתיהן שוות בדיוק למאה גרם': 'SteyhEn SavOt bediyUk leme' + "'" + 'A grAm',
        'האריזה הגדולה תמיד משתלמת יותר': 'ha' + "'" + 'arizA hagdolA tamId miStalEmet yotEr',
        'שתי ההצעות שוות בדיוק, חמישה עשר שקלים': 'StEy haha' + "'" + 'aca' + "'" + 'Ot SavOt bediyUk, xamiSA asAr SkalIm',
        'עשרים וחמישה אחוזי הנחה זולים יותר': 'esrIm vaxamiSA axuzEy hanaxA zolIm yotEr',
        'חמישה שקלים הנחה זולים יותר': 'xamiSA SkalIm hanaxA zolIm yotEr',
        'אי אפשר להשוות בין אחוזים לשקלים': 'I efSAr lehaSvOt bEyn axuzIm liSkalIm',
        'שלושים אחוזי הנחה על כל פריט': 'SloSIm axuzEy hanaxA al kOl parIt',
        'שני בחצי מחיר, כי זו הנחה של חמישים אחוז': 'SenI bexacI mexIr, kI zO hanaxA Sel xamiSIm axUz',
        'שני המבצעים שווים בדיוק': 'SnEy hamivca' + "'" + 'Im SavIm bediyUk',
        'שני בחצי מחיר תמיד עדיף': 'SenI bexacI mexIr tamId adIf',
        'שליש מהמחיר, כלומר כשלושים ושלושה אחוזים': 'SlIS mehamexIr, klomAr kiSloSIm uSloSA axuzIm',
        'חמישים אחוזים': 'xamiSIm axuzIm',
        'עשרים וחמישה אחוזים': 'esrIm vaxamiSA axuzIm',
        'שישים ושישה אחוזים': 'SiSIm veSiSA axuzIm',
        'הנחת המבצע של ארבעה שקלים לא ירדה בקופה': 'hanaxAt hamivcA Sel arba' + "'" + 'A SkalIm lO yardA bakupA',
        'חויבתם על שלושה מוצרים במקום שניים': 'xuyavtEm al SloSA mocarIm bimkOm SnAyim',
        'הקבלה נכונה לחלוטין': 'hakabalA nexonA laxalutIn',
        'חסרים שמונה שקלים בחשבון': 'xaserIm SmonA SkalIm baxeSbOn',
        'מותג ב בחמישים שקלים, עם עודף של עשרה שקלים': 'mutAg bEt baxamiSIm SkalIm, Im Odef Sel asarA SkalIm',
        'מותג א בחמישים ושמונה שקלים': 'mutAg Alef baxamiSIm uSmonA SkalIm',
        'שני המותגים עומדים בתקציב': 'SnEy hamutagIm omdIm batakcIv',
        'אף אחד מהם אינו עומד בתקציב': 'Af exAd mehEm eynO omEd batakcIv',
        'ארבעה עשר שקלים שנזרקו לפח': 'arba' + "'" + 'A asAr SkalIm SenizrekU lapAx',
        'חסכתם שני שקלים': 'xasaxtEm SnEy SkalIm',
        'לא הפסדתם דבר': 'lO hifsadtEm davAr',
        'הפסדתם רק שני שקלים': 'hifsadtEm rAk SnEy SkalIm',
        'אריזת שבע מאות וחמישים הגרם בשני שקלים ושמונים אגורות למאה גרם': 'arizAt SvA me' + "'" + 'Ot vaxamiSIm hagrAm biSnEy SkalIm uSmonIm agorOt leme' + "'" + 'A grAm',
        'אריזת חמש מאות הגרם בשלושה שקלים למאה גרם': 'arizAt xamES me' + "'" + 'Ot hagrAm biSloSA SkalIm leme' + "'" + 'A grAm',
        'ההפרש הוא שקל אחד למאה גרם': 'hahefrES hU SEkel exAd leme' + "'" + 'A grAm',
        'שנים עשר שקלים הנחה, כי עשרים אחוז הם רק עשרה שקלים': 'SnEym asAr SkalIm hanaxA, kI esrIm axUz hEm rAk asarA SkalIm',
        'עשרים אחוזי הנחה, כי זה עשרים שקלים': 'esrIm axuzEy hanaxA, kI zE esrIm SkalIm',
        'שתי ההצעות שוות בדיוק': 'StEy haha' + "'" + 'aca' + "'" + 'Ot SavOt bediyUk',
        'עשרים אחוזי הנחה תמיד עדיפים': 'esrIm axuzEy hanaxA tamId adifIm',
        'חמישה שקלים בלבד, טעות של עשרה שקלים': 'xamiSA SkalIm bilvAd, ta' + "'" + 'Ut Sel asarA SkalIm',
        'חמישה עשר שקלים, אין טעות': 'xamiSA asAr SkalIm, Eyn ta' + "'" + 'Ut',
        'עשרה שקלים בלבד': 'asarA SkalIm bilvAd',
        'שבעה שקלים וחצי': 'Siv' + "'" + 'A SkalIm vaxEci',
        # Currency (#71)
        'דולר אמריקאי': 'dOlar amerikA' + "'" + 'i',
        'אירו': 'Ero',
        'לירה שטרלינג': 'lIra StErling',
        'ין יפני': 'yEn yapanI',
        'פרנק שווייצרי': 'frAnk SveycarI',
        'ILS': 'ayelEs',
        'USD': 'yuesdI',
        'EUR': 'iyuAr',
        'GBP': 'dZibipI',
        'JPY': 'dZeypiwAy',
        'CHF': 'sieytSEf',
        'ארבעים שקלים': 'arba' + "'" + 'Im SkalIm',
        'ארבע מאות שקלים': 'arbA me' + "'" + 'Ot SkalIm',
        'עשרה אירו': 'asarA Ero',
        'ארבעה אירו': 'arba' + "'" + 'A Ero',
        'מאה ושישים אירו': 'me' + "'" + 'A veSiSIm Ero',
        'עשרים אירו': 'esrIm Ero',
        'שבעים ושניים שקלים': 'Siv' + "'" + 'Im uSnAyim SkalIm',
        'שישים ושניים שקלים': 'SiSIm uSnAyim SkalIm',
        'שמונים שקלים': 'SmonIm SkalIm',
        'שלושים ושישה שקלים': 'SloSIm veSiSA SkalIm',
        'עשרים לירות שטרלינג': 'esrIm lirOt StErling',
        'עשר לירות שטרלינג': 'Eser lirOt StErling',
        'שלושים לירות שטרלינג': 'SloSIm lirOt StErling',
        'ארבעים וחמש לירות שטרלינג': 'arba' + "'" + 'Im vexamES lirOt StErling',
        'עשרים וחמישה שקלים': 'esrIm vaxamiSA SkalIm',
        'שני שקלים וחצי': 'SnEy SkalIm vaxEci',
        'מאתיים וחמישים שקלים': 'matAyim vaxamiSIm SkalIm',
        'תשעה אירו בשלושים ושישה שקלים': 'tiS' + "'" + 'A Ero biSloSIm veSiSA SkalIm',
        'עשרה דולר בשלושים ושמונה שקלים': 'asarA dOlar biSloSIm uSmonA SkalIm',
        'שני המחירים שווים בדיוק': 'SnEy hamexirIm SavIm bediyUk',
        'אי אפשר להשוות בין מטבעות שונים': 'I efSAr lehaSvOt bEyn matbe' + "'" + 'Ot SonIm',
        'שלוש מאות ושמונים שקלים לפי שער המכירה': 'SlOS me' + "'" + 'Ot uSmonIm SkalIm lefI SA' + "'" + 'ar hamexirA',
        'שלוש מאות ושישים שקלים לפי שער הקנייה': 'SlOS me' + "'" + 'Ot veSiSIm SkalIm lefI SA' + "'" + 'ar hakniyA',
        'שלוש מאות ושבעים שקלים לפי הממוצע': 'SlOS me' + "'" + 'Ot veSiv' + "'" + 'Im SkalIm lefI hamemucA',
        'מאה שקלים בלבד': 'me' + "'" + 'A SkalIm bilvAd',
        'שלוש מאות ותשעים שקלים לפי שער הקנייה': 'SlOS me' + "'" + 'Ot vetiS' + "'" + 'Im SkalIm lefI SA' + "'" + 'ar hakniyA',
        'ארבע מאות ועשרה שקלים לפי שער המכירה': 'arbA me' + "'" + 'Ot va' + "'" + 'asarA SkalIm lefI SA' + "'" + 'ar hamexirA',
        'ארבע מאות שקלים לפי הממוצע': 'arbA me' + "'" + 'Ot SkalIm lefI hamemucA',
        'השקל התחזק והמוצר נעשה זול יותר בשקלים': 'haSEkel hitxazEk vehamocAr na' + "'" + 'asA zOl yotEr biSkalIm',
        'השקל נחלש והמוצר נעשה יקר יותר בשקלים': 'haSEkel nexlAS vehamocAr na' + "'" + 'asA yakAr yotEr biSkalIm',
        'מחיר המוצר בשקלים לא השתנה כלל': 'mexIr hamocAr biSkalIm lO hiStanA klAl',
        'הדולר התחזק והמחיר בשקלים עלה': 'hadOlar hitxazEk vehamexIr biSkalIm alA',
        'השקל נחלש והקנייה באירו נעשתה יקרה יותר בשקלים': 'haSEkel nexlAS vehakniyA be' + "'" + 'Ero na' + "'" + 'astA yekarA yotEr biSkalIm',
        'השקל התחזק והקנייה באירו נעשתה זולה יותר בשקלים': 'haSEkel hitxazEk vehakniyA be' + "'" + 'Ero na' + "'" + 'astA zolA yotEr biSkalIm',
        'המחיר בשקלים נשאר זהה בדיוק': 'hamexIr biSkalIm niS' + "'" + 'Ar zehE bediyUk',
        'האירו נחלש ולכן הקנייה הוזלה': 'ha' + "'" + 'Ero nexlAS velaxEn hakniyA huzlA',
    }

    def register(ans, others):
        for c in (ans, *others):
            assert c in choice_ipa, f'Missing IPA for choice: {c}'
            previews[c] = choice_ipa[c]

    # 1. SHEKELS (#53) — מטבעות ושטרות בישראל (בנק ישראל), פריטה, תשלום ועודף
    sh_baby = [
        ('b_one', 'איזה מטבע נושא את הספרה אחת?', 'Eyze matbE' + "'" + 'a nosE Et hasifrA axAt?', 'הספרה 1 מופיעה על מטבע של שקל אחד.',
         'שקל אחד', ['חמישה שקלים']),
        ('b_two', 'איזה מטבע נושא את הספרה שתיים?', 'Eyze matbE' + "'" + 'a nosE Et hasifrA StAyim?', 'הספרה 2 מופיעה על מטבע של שני שקלים (שניקל).',
         'שני שקלים', ['עשרה שקלים']),
        ('b_five', 'איזה מטבע נושא את הספרה חמש?', 'Eyze matbE' + "'" + 'a nosE Et hasifrA xamES?', 'הספרה 5 מופיעה על מטבע של חמישה שקלים.',
         'חמישה שקלים', ['שקל אחד']),
        ('b_ten', 'איזה מטבע נושא את הספרה עשר?', 'Eyze matbE' + "'" + 'a nosE Et hasifrA Eser?', 'הספרה 10 מופיעה על מטבע של עשרה שקלים.',
         'עשרה שקלים', ['שני שקלים']),
        ('b_bigger_5', 'איזה מטבע שווה יותר: שקל אחד או חמישה שקלים?', 'Eyze matbE' + "'" + 'a SavE yotEr: SEkel exAd O xamiSA SkalIm?', 'חמישה שקלים גדולים יותר משקל אחד.',
         'חמישה שקלים', ['שקל אחד']),
        ('b_bigger_10', 'איזה מטבע שווה יותר: שני שקלים או עשרה שקלים?', 'Eyze matbE' + "'" + 'a SavE yotEr: SnEy SkalIm O asarA SkalIm?', 'עשרה שקלים גדולים יותר משני שקלים.',
         'עשרה שקלים', ['שני שקלים']),
        ('b_bicolor', 'איזה מטבע ישראלי עשוי שני צבעים, כסף בחוץ וזהב בפנים?', 'Eyze matbE' + "'" + 'a yisre' + "'" + 'elI asUy SnEy cva' + "'" + 'Im, kEsef baxUc vezahAv bifnIm?', 'למטבע עשרה שקלים טבעת כסופה ומרכז מוזהב.',
         'עשרה שקלים', ['שקל אחד']),
        ('b_smaller_1', 'איזה מטבע שווה פחות: שקל אחד או עשרה שקלים?', 'Eyze matbE' + "'" + 'a SavE paxOt: SEkel exAd O asarA SkalIm?', 'שקל אחד קטן יותר מעשרה שקלים.',
         'שקל אחד', ['עשרה שקלים']),
    ]
    for grp, text, sound, clue, ans, others in sh_baby:
        register(ans, others)
        add('shekels', '0', grp, 'shekels', text, sound, clue, ans, others)

    sh_little = [
        ('l_break_2', 'איך פורטים מטבע של שני שקלים למטבעות של שקל אחד?', 'Eyx portIm matbE' + "'" + 'a Sel SnEy SkalIm lematbe' + "'" + 'Ot Sel SEkel exAd?', '1 + 1 = 2 שקלים.',
         'שני מטבעות של שקל אחד', ['שלושה מטבעות של שקל אחד', 'חמישה מטבעות של שקל אחד']),
        ('l_break_5', 'איזה צירוף שווה בדיוק למטבע של חמישה שקלים?', 'Eyze cerUf SavE bediyUk lematbE' + "'" + 'a Sel xamiSA SkalIm?', '2 + 2 + 1 = 5 שקלים.',
         'שני שקלים, שני שקלים ושקל אחד', ['שני שקלים ושקל אחד', 'חמישה שקלים ושקל אחד']),
        ('l_break_10', 'איזה צירוף שווה בדיוק למטבע של עשרה שקלים?', 'Eyze cerUf SavE bediyUk lematbE' + "'" + 'a Sel asarA SkalIm?', '5 + 5 = 10 שקלים.',
         'שני מטבעות של חמישה שקלים', ['שני מטבעות של שני שקלים', 'שלושה מטבעות של חמישה שקלים']),
        ('l_pay_7', 'מחיר צעצוע קטן הוא שבעה שקלים. איזה צירוף משלם בדיוק שבעה שקלים?', 'mexIr ca' + "'" + 'acU' + "'" + 'a katAn hU Siv' + "'" + 'A SkalIm. Eyze cerUf meSalEm bediyUk Siv' + "'" + 'A SkalIm?', '5 + 2 = 7 שקלים.',
         'חמישה שקלים ושני שקלים', ['חמישה שקלים ושקל אחד', 'עשרה שקלים ושני שקלים']),
        ('l_pay_8', 'מחיר מחברת הוא שמונה שקלים. איזה צירוף משלם בדיוק שמונה שקלים?', 'mexIr maxbEret hU SmonA SkalIm. Eyze cerUf meSalEm bediyUk SmonA SkalIm?', '5 + 2 + 1 = 8 שקלים.',
         'חמישה שקלים, שני שקלים ושקל אחד', ['חמישה שקלים ושני שקלים', 'שני מטבעות של חמישה שקלים']),
        ('l_pay_9', 'מחיר טוש צבעוני הוא תשעה שקלים. איזה צירוף משלם בדיוק תשעה שקלים?', 'mexIr tUS civ' + "'" + 'onI hU tiS' + "'" + 'A SkalIm. Eyze cerUf meSalEm bediyUk tiS' + "'" + 'A SkalIm?', '5 + 2 + 2 = 9 שקלים.',
         'חמישה שקלים, שני שקלים ושני שקלים', ['חמישה שקלים ושני שקלים', 'שני מטבעות של חמישה שקלים']),
        ('l_pay_4', 'מחיר מדבקה הוא ארבעה שקלים. איזה צירוף משלם בדיוק ארבעה שקלים?', 'mexIr madbekA hU arba' + "'" + 'A SkalIm. Eyze cerUf meSalEm bediyUk arba' + "'" + 'A SkalIm?', '2 + 2 = 4 שקלים.',
         'שני מטבעות של שני שקלים', ['שני מטבעות של שקל אחד', 'חמישה שקלים ושקל אחד']),
        ('l_change_10_6', 'כדור עולה שישה שקלים ושילמתם בעשרה שקלים. כמה עודף תקבלו?', 'kadUr olE SiSA SkalIm veSilamtEm ba' + "'" + 'asarA SkalIm. kAma Odef tekablU?', '10 פחות 6 שווה 4 שקלים.',
         'ארבעה שקלים', ['שלושה שקלים', 'חמישה שקלים']),
        ('l_change_10_7', 'ארטיק עולה שבעה שקלים ושילמתם בעשרה שקלים. כמה עודף תקבלו?', 'Artik olE Siv' + "'" + 'A SkalIm veSilamtEm ba' + "'" + 'asarA SkalIm. kAma Odef tekablU?', '10 פחות 7 שווה 3 שקלים.',
         'שלושה שקלים', ['ארבעה שקלים', 'שני שקלים']),
        ('l_change_5_3', 'גומייה עולה שלושה שקלים ושילמתם בחמישה שקלים. כמה עודף תקבלו?', 'gumiyA olA SloSA SkalIm veSilamtEm baxamiSA SkalIm. kAma Odef tekablU?', '5 פחות 3 שווה 2 שקלים.',
         'שני שקלים', ['שקל אחד', 'שלושה שקלים']),
    ]
    for grp, text, sound, clue, ans, others in sh_little:
        register(ans, others)
        add('shekels', '1', grp, 'shekels', text, sound, clue, ans, others)

    sh_big = [
        ('g_half_shekel', 'כמה מטבעות של חמישים אגורות שווים לשקל אחד שלם?', 'kAma matbe' + "'" + 'Ot Sel xamiSIm agorOt SavIm leSEkel exAd SalEm?', 'בשקל אחד יש 100 אגורות: 50 + 50 = 100 אגורות.',
         'שני מטבעות של חמישים אגורות', ['ארבעה מטבעות של חמישים אגורות', 'עשרה מטבעות של חמישים אגורות', 'חמישה מטבעות של חמישים אגורות']),
        ('g_break_20', 'איזה צירוף שווה בדיוק לשטר של עשרים שקלים?', 'Eyze cerUf SavE bediyUk liStAr Sel esrIm SkalIm?', '10 + 10 = 20 שקלים.',
         'שני מטבעות של עשרה שקלים', ['שני מטבעות של חמישה שקלים', 'שלושה מטבעות של עשרה שקלים', 'שטר של חמישים שקלים']),
        ('g_break_50', 'איזה צירוף שווה בדיוק לשטר של חמישים שקלים?', 'Eyze cerUf SavE bediyUk liStAr Sel xamiSIm SkalIm?', '20 + 20 + 10 = 50 שקלים.',
         'שני שטרות של עשרים ומטבע של עשרה שקלים', ['שני שטרות של עשרים שקלים', 'שלושה שטרות של עשרים שקלים', 'חמישה מטבעות של חמישה שקלים']),
        ('g_break_100', 'איזה צירוף שווה בדיוק לשטר של מאה שקלים?', 'Eyze cerUf SavE bediyUk liStAr Sel me' + "'" + 'A SkalIm?', '50 + 50 = 100 שקלים.',
         'שני שטרות של חמישים שקלים', ['שני שטרות של עשרים שקלים', 'שלושה שטרות של חמישים שקלים', 'ארבעה מטבעות של עשרה שקלים']),
        ('g_change_20_13', 'ספר עולה שלושה עשר שקלים והלקוח שילם בשטר של עשרים שקלים. כמה עודף מחזירים?', 'sEfer olE SloSA asAr SkalIm vehalakO' + "'" + 'ax SilEm biStAr Sel esrIm SkalIm. kAma Odef maxzirIm?', '20 פחות 13 שווה 7 שקלים.',
         'שבעה שקלים', ['שישה שקלים', 'שמונה שקלים', 'תשעה שקלים']),
        ('g_change_50_32', 'משחק קופסה עולה שלושים ושניים שקלים והלקוח שילם בחמישים שקלים. כמה עודף מחזירים?', 'misxAk kufsA olE SloSIm uSnAyim SkalIm vehalakO' + "'" + 'ax SilEm baxamiSIm SkalIm. kAma Odef maxzirIm?', '50 פחות 32 שווה 18 שקלים.',
         'שמונה עשר שקלים', ['שישה עשר שקלים', 'עשרים ושניים שקלים', 'שבעה עשר שקלים']),
        ('g_pay_38', 'איזה צירוף משלם בדיוק שלושים ושמונה שקלים?', 'Eyze cerUf meSalEm bediyUk SloSIm uSmonA SkalIm?', '20 + 10 + 5 + 2 + 1 = 38 שקלים.',
         'עשרים, עשרה, חמישה, שני שקלים ושקל אחד', ['עשרים, עשרה וחמישה שקלים', 'חמישים שקלים ושני שקלים', 'שני שטרות של עשרים שקלים']),
        ('g_pay_6_50', 'מחיר לחמנייה הוא שישה שקלים וחצי. איזה צירוף משלם בדיוק?', 'mexIr laxmaniyA hU SiSA SkalIm vaxEci. Eyze cerUf meSalEm bediyUk?', '5 + 1 + 0.50 = 6.50 שקלים.',
         'חמישה שקלים, שקל אחד וחמישים אגורות', ['חמישה שקלים וחמישים אגורות', 'חמישה שקלים ושני שקלים', 'עשרה שקלים וחמישים אגורות']),
        ('g_compare_bundles', 'איפה יש יותר כסף: בשטר של עשרים ושני מטבעות של עשרה, או בשטר של חמישים?', 'Eyfo yES yotEr kEsef: biStAr Sel esrIm uSnEy matbe' + "'" + 'Ot Sel asarA, O biStAr Sel xamiSIm?', '20 + 10 + 10 = 40 שקלים, וזה פחות מ־50 שקלים.',
         'בשטר של חמישים שקלים', ['בעשרים ושני מטבעות של עשרה', 'הסכומים שווים בדיוק', 'אי אפשר לדעת']),
        ('g_bill_colors', 'בסדרת השטרות הנוכחית בישראל, מהו צבעו של שטר העשרים שקלים?', 'besidrAt haStarOt hanoxexIt beyisra' + "'" + 'El, mAhu civ' + "'" + 'O Sel StAr ha' + "'" + 'esrIm SkalIm?', 'שטר 20 ₪ הוא אדום, 50 ₪ ירוק, 100 ₪ כתום ו־200 ₪ כחול.',
         'אדום', ['ירוק', 'כחול', 'כתום']),
    ]
    for grp, text, sound, clue, ans, others in sh_big:
        register(ans, others)
        add('shekels', '2', grp, 'shekels', text, sound, clue, ans, others)

    sh_teen = [
        ('t_ten_agorot', 'כמה מטבעות של עשר אגורות שווים בדיוק לשקל אחד?', 'kAma matbe' + "'" + 'Ot Sel Eser agorOt SavIm bediyUk leSEkel exAd?', 'בשקל אחד יש 100 אגורות: 10 מטבעות של 10 אגורות.',
         'עשרה מטבעות של עשר אגורות', ['חמישה מטבעות של עשר אגורות', 'שני מטבעות של עשר אגורות', 'מאה מטבעות של עשר אגורות']),
        ('t_min_73', 'מהו צירוף המינימום של מטבעות ושטרות ישראליים לתשלום של שבעים ושלושה שקלים?', 'mAhu cerUf haminImum Sel matbe' + "'" + 'Ot uStarOt yisre' + "'" + 'eliyIm letaSlUm Sel Siv' + "'" + 'Im uSloSA SkalIm?', '50 + 20 + 2 + 1 = 73 שקלים ב־4 פריטים בלבד (אין מטבע של 3 ₪).',
         'ארבעה פריטים: חמישים, עשרים, שניים ואחד', ['שלושה פריטים: חמישים, עשרים ושלושה', 'חמישה פריטים: חמישים, עשרים ושלושה מטבעות של שקל', 'שישה פריטים: שלושה של עשרים, עשרה ושלושה של שקל']),
        ('t_min_136', 'מהו צירוף המינימום לתשלום מדויק של מאה שלושים ושישה שקלים?', 'mAhu cerUf haminImum letaSlUm meduyAk Sel me' + "'" + 'A SloSIm veSiSA SkalIm?', '100 + 20 + 10 + 5 + 1 = 136 שקלים ב־5 פריטים.',
         'חמישה פריטים: מאה, עשרים, עשרה, חמישה ואחד', ['ארבעה פריטים: מאה, עשרים, עשרה ושישה', 'שישה פריטים: שניים של חמישים, עשרים, עשרה, חמישה ואחד', 'שלושה פריטים: מאה, שלושים ושישה']),
        ('t_change_200_two', 'קונים ספר בשישים וחמישה שקלים ותיק במאה ותשעה עשר שקלים ומשלמים במאתיים שקלים. כמה עודף?', 'konIm sEfer beSiSIm vaxamiSA SkalIm vetIk beme' + "'" + 'A vetiS' + "'" + 'A asAr SkalIm umeSalmIm bematAyim SkalIm. kAma Odef?', '65 + 119 = 184 שקלים; 200 פחות 184 = 16 שקלים.',
         'שישה עשר שקלים', ['ארבעה עשר שקלים', 'עשרים ושישה שקלים', 'שמונה עשר שקלים']),
        ('t_change_agorot', 'בקבוק מים עולה שלושה שקלים ושבעים אגורות ושילמתם בחמישה שקלים. כמה עודף מחזירים?', 'bakbUk mAyim olE SloSA SkalIm veSiv' + "'" + 'Im agorOt veSilamtEm baxamiSA SkalIm. kAma Odef maxzirIm?', '5.00 פחות 3.70 שווה 1.30 שקלים.',
         'שקל אחד ושלושים אגורות', ['שקל אחד ושבעים אגורות', 'שני שקלים ושלושים אגורות', 'שבעים אגורות']),
        ('t_three_items_change', 'קונים שלושה פריטים במחירים של שנים עשר, שמונה עשר וחמישה עשר שקלים ומשלמים בחמישים. כמה עודף?', 'konIm SloSA pritIm bimxirIm Sel SnEym asAr, SmonA asAr vaxamiSA asAr SkalIm umeSalmIm baxamiSIm. kAma Odef?', '12 + 18 + 15 = 45 שקלים; 50 פחות 45 = 5 שקלים.',
         'חמישה שקלים', ['עשרה שקלים', 'שבעה שקלים', 'שלושה שקלים']),
        ('t_two_items_agorot', 'קונים מחברת בשנים עשר שקלים וחצי ועט בחמישה שקלים ועשרים אגורות ומשלמים בעשרים. כמה עודף?', 'konIm maxbEret biSnEym asAr SkalIm vaxEci ve' + "'" + 'Et baxamiSA SkalIm ve' + "'" + 'esrIm agorOt umeSalmIm be' + "'" + 'esrIm. kAma Odef?', '12.50 + 5.20 = 17.70 שקלים; 20.00 פחות 17.70 = 2.30 שקלים.',
         'שני שקלים ושלושים אגורות', ['שני שקלים ושבעים אגורות', 'שלושה שקלים ושלושים אגורות', 'שקל אחד ושלושים אגורות']),
        ('t_200_bill_color', 'בסדרת השטרות הנוכחית בישראל, מהו ערכו של השטר הכחול?', 'besidrAt haStarOt hanoxexIt beyisra' + "'" + 'El, mAhu erkO Sel haStAr hakaxOl?', 'השטר הכחול בסדרה ג׳ של בנק ישראל הוא 200 שקלים.',
         'מאתיים שקלים', ['מאה שקלים', 'חמישים שקלים', 'עשרים שקלים']),
        ('t_min_88', 'מהו צירוף המינימום לתשלום של שמונים ושמונה שקלים במטבעות ושטרות ישראליים?', 'mAhu cerUf haminImum letaSlUm Sel SmonIm uSmonA SkalIm bematbe' + "'" + 'Ot uStarOt yisre' + "'" + 'eliyIm?', '50 + 20 + 10 + 5 + 2 + 1 = 88 שקלים ב־6 פריטים.',
         'שישה פריטים: חמישים, עשרים, עשרה, חמישה, שניים ואחד', ['חמישה פריטים: חמישים, עשרים, עשרה, חמישה ושלושה', 'ארבעה פריטים: חמישים, שלושים, חמישה ושלושה', 'שבעה פריטים: ארבעה של עשרים, חמישה, שניים ואחד']),
        ('t_pay_4_70', 'איזה צירוף משלם בדיוק ארבעה שקלים ושבעים אגורות?', 'Eyze cerUf meSalEm bediyUk arba' + "'" + 'A SkalIm veSiv' + "'" + 'Im agorOt?', '2 + 2 + 0.50 + 0.10 + 0.10 = 4.70 שקלים.',
         'שני מטבעות של שני שקלים, חמישים אגורות ושני מטבעות של עשר אגורות', ['שני מטבעות של שני שקלים ושלושה מטבעות של עשר אגורות', 'חמישה שקלים פחות חמישים אגורות', 'שני מטבעות של שקל אחד, חמישים אגורות ושני מטבעות של עשר אגורות']),
    ]
    for grp, text, sound, clue, ans, others in sh_teen:
        register(ans, others)
        add('shekels', '3', grp, 'shekels', text, sound, clue, ans, others)

    # 2. SMART_SHOPPING (#70) — צרכנות נבונה (תוכן חינוכי בלבד, אינו ייעוץ פיננסי או צרכני)
    ss_big = [
        ('g_pasta_unit', 'אריזת פסטה של חמש מאות גרם עולה שישה שקלים, ואריזת קילוגרם אחד עולה אחד עשר שקלים. איזו זולה יותר לקילוגרם?', 'arizAt pAsta Sel xamES me' + "'" + 'Ot grAm olA SiSA SkalIm, va' + "'" + 'arizAt kilogrAm exAd olA axAd asAr SkalIm. Eyzo zolA yotEr lakilogrAm?', 'שתי אריזות של 500 גרם עולות 12 ₪, ואריזת 1 ק״ג עולה 11 ₪ — חיסכון של שקל (תרגיל חשבוני בלבד).',
         'אריזת הקילוגרם באחד עשר שקלים', ['אריזת חמש מאות הגרם בשישה שקלים', 'שתיהן שוות בדיוק לקילוגרם', 'אי אפשר לחשב']),
        ('g_juice_trap', 'בקבוק מיץ של ליטר אחד עולה שבעה שקלים, ובקבוק של שני ליטר עולה חמישה עשר שקלים. מה משתלם יותר לליטר?', 'bakbUk mIc Sel lIter exAd olE Siv' + "'" + 'A SkalIm, uvakbUk Sel SnEy lIter olE xamiSA asAr SkalIm. mA miStalEm yotEr lalIter?', 'שני בקבוקים של ליטר עולים 14 ₪ — זול יותר מ־15 ₪ לבקבוק 2 ליטר! אריזה גדולה אינה תמיד זולה יותר.',
         'בקבוק הליטר בשבעה שקלים', ['בקבוק שני הליטר בחמישה עשר שקלים', 'שניהם שווים בדיוק לליטר', 'תמיד האריזה הגדולה יותר']),
        ('g_yogurt_pack', 'יוגורט בודד עולה ארבעה שקלים, ומארז של ארבעה יוגורטים עולה ארבעה עשר שקלים. מה זול יותר ליחידה?', 'yOgurt bodEd olE arba' + "'" + 'A SkalIm, uma' + "'" + 'arAz Sel arba' + "'" + 'A yOgurtim olE arba' + "'" + 'A asAr SkalIm. mA zOl yotEr layexidA?', '4 בודדים עולים 16 ₪ לעומת 14 ₪ במארז — חיסכון של 2 ₪.',
         'מארז ארבעת היוגורטים', ['קניית ארבעה יוגורטים בודדים', 'המחיר ליחידה זהה לגמרי', 'תמיד עדיף לקנות בודד']),
        ('g_one_plus_one', 'מה משמעות מבצע אחד ועוד אחד חינם כשקונים שני מוצרים זהים בעשרים שקלים ליחידה?', 'mA maSma' + "'" + 'Ut mivcA exAd ve' + "'" + 'Od exAd xinAm kSekonIm SnEy mocarIm zehIm be' + "'" + 'esrIm SkalIm layexidA?', 'משלמים על מוצר אחד (20 ₪) ומקבלים שניים — ממוצע של 10 ₪ ליחידה.',
         'משלמים עשרים שקלים על שניים, כלומר עשרה שקלים ליחידה', ['משלמים ארבעים שקלים על שניים', 'משלמים שלושים שקלים על שניים', 'מקבלים מוצר אחד בלי לשלם כלל']),
        ('g_budget_50', 'יש לכם תקציב של חמישים שקלים. לחם עולה שמונה, חלב שבעה, גבינה שמונה עשר וירקות חמישה עשר. האם התקציב מספיק?', 'yES laxEm takcIv Sel xamiSIm SkalIm. lExem olE SmonA, xalAv Siv' + "'" + 'A, gvinA SmonA asAr virakOt xamiSA asAr. ha' + "'" + 'Im hatakcIv maspIk?', '8 + 7 + 18 + 15 = 48 שקלים — עומד בתקציב של 50 ₪ ונשארים 2 ₪.',
         'כן, הסכום הוא ארבעים ושמונה שקלים ונשארים שניים', ['לא, חסרים שני שקלים', 'כן, נשארים עשרה שקלים', 'לא, הסכום הוא חמישים ושמונה שקלים']),
        ('g_expiry_milk', 'חלב במבצע שניים ועוד אחד חינם פג תוקף מחר, ובבית שותים רק קרטון אחד ביום. מה ההחלטה הנבונה?', 'xalAv bemivcA SnAyim ve' + "'" + 'Od exAd xinAm pAg tOkef maxAr, uvabAyit SotIm rAk kartOn exAd bayOm. mA hahaxlatA hanevonA?', 'מבצע משתלם רק על כמות שבאמת צורכים לפני תאריך התפוגה, כדי לא לזרוק מזון וכסף.',
         'לקנות רק קרטון אחד שלא ייזרק', ['לקנות שלושה קרטונים כדי לנצל את המבצע', 'לקנות שישה קרטונים', 'לקנות בלי לבדוק תאריך תפוגה']),
        ('g_receipt_double', 'קניתם רק ספר אחד בשלושים שקלים, אך בקבלה מופיע ספר שלושים פעמיים ובסך הכול שישים. מהי הטעות?', 'knitEm rAk sEfer exAd biSloSIm SkalIm, Ax bakabalA mofI' + "'" + 'a sEfer SloSIm pa' + "'" + 'amAyim uvesAx hakOl SiSIm. mahI hata' + "'" + 'Ut?', 'בדיקת קבלה בסיום הקנייה מאתרת חיובים כפולים על אותו פריט.',
         'חיוב כפול על אותו פריט', ['המחיר בקבלה נמוך מדי', 'שכחו לחייב על הספר', 'אין שום טעות בקבלה']),
        ('g_unit_label', 'מה עוזר להשוות בצורה מדויקת בין שתי אריזות בגדלים שונים על מדף הסופר?', 'mA ozEr lehaSvOt becurA meduyEket bEyn StEy arizOt bigdalIm SonIm al madAf hasUper?', 'תווית המחיר ל־100 גרם או לליטר מאפשרת השוואה הוגנת בין גדלים שונים.',
         'בדיקת המחיר למאה גרם או לליטר', ['בחירת האריזה הצבעונית ביותר', 'בחירת האריזה הגדולה ביותר תמיד', 'בחירת המוצר שנמצא בגובה העיניים']),
        ('g_budget_choose', 'יש לכם עשרים שקלים לרכישת מחברת ועט. מחברת רגילה בשמונה ועט בשבעה, או מחברת מהודרת בשמונה עשר ועט בשבעה. מה נכנס בתקציב?', 'yES laxEm esrIm SkalIm lirxiSAt maxbEret ve' + "'" + 'Et. maxbEret ragilA biSmonA ve' + "'" + 'Et beSiv' + "'" + 'A, O maxbEret mehudEret biSmonA asAr ve' + "'" + 'Et beSiv' + "'" + 'A. mA nixnAs batakcIv?', '8 + 7 = 15 ₪ נכנס בתקציב של 20 ₪; 18 + 7 = 25 ₪ חורג מהתקציב.',
         'המחברת הרגילה והעט בחמישה עשר שקלים', ['המחברת המהודרת והעט', 'שתי האפשרויות נכנסות בתקציב', 'אף אפשרות לא נכנסת בתקציב']),
        ('g_deal_2_for_24', 'שני חטיפים במבצע שניים בעשרים וארבעה שקלים, או חטיף בודד באחד עשר שקלים. מה זול יותר לשני חטיפים?', 'SnEy xatifIm bemivcA SnAyim be' + "'" + 'esrIm ve' + "'" + 'arba' + "'" + 'A SkalIm, O xatIf bodEd be' + "'" + 'axAd asAr SkalIm. mA zOl yotEr liSnEy xatifIm?', '2 כפול 11 = 22 ₪, זול יותר משלט המבצע 2 ב־24 ₪! תמיד מחשבים לפני שקונים.',
         'שני חטיפים בודדים בעשרים ושניים שקלים', ['מבצע שניים בעשרים וארבעה שקלים', 'המחיר זהה בשני המקרים', 'מבצע תמיד זול יותר']),
    ]
    for grp, text, sound, clue, ans, others in ss_big:
        register(ans, others)
        add('smart_shopping', '2', grp, 'shopping', text, sound, clue, ans, others)

    ss_teen = [
        ('t_unit_trap_250_400', 'שקדים באריזת מאתיים וחמישים גרם עולים עשרה שקלים, ואריזת ארבע מאות גרם עולה שמונה עשר שקלים. איזו זולה יותר למאה גרם?', 'SkedIm ba' + "'" + 'arizAt matAyim vaxamiSIm grAm olIm asarA SkalIm, va' + "'" + 'arizAt arbA me' + "'" + 'Ot grAm olA SmonA asAr SkalIm. Eyzo zolA yotEr leme' + "'" + 'A grAm?', '10 לחלק ל־2.5 = 4.00 ₪ ל־100 גרם; 18 לחלק ל־4 = 4.50 ₪ ל־100 גרם (דוגמה לימודית בלבד).',
         'אריזת מאתיים וחמישים הגרם בארבעה שקלים למאה גרם', ['אריזת ארבע מאות הגרם בארבעה שקלים וחצי למאה גרם', 'שתיהן שוות בדיוק למאה גרם', 'האריזה הגדולה תמיד משתלמת יותר']),
        ('t_25pct_vs_5ils', 'על מוצר שמחירו עשרים שקלים מציעים בחנות אחת עשרים וחמישה אחוזי הנחה ובחנות אחרת חמישה שקלים הנחה. איזו הצעה זולה יותר?', 'al mocAr SemexirO esrIm SkalIm maci' + "'" + 'Im bexanUt axAt esrIm vaxamiSA axuzEy hanaxA uvexanUt axEret xamiSA SkalIm hanaxA. Eyzo haca' + "'" + 'A zolA yotEr?', '25% מתוך 20 ₪ הם בדיוק 5 ₪, ולכן בשתי החנויות המחיר הוא 15 ₪.',
         'שתי ההצעות שוות בדיוק, חמישה עשר שקלים', ['עשרים וחמישה אחוזי הנחה זולים יותר', 'חמישה שקלים הנחה זולים יותר', 'אי אפשר להשוות בין אחוזים לשקלים']),
        ('t_second_half_vs_30', 'כשקונים שני פריטים זהים, מה משתלם יותר: שני בחצי מחיר או שלושים אחוזי הנחה על כל פריט?', 'kSekonIm SnEy pritIm zehIm, mA miStalEm yotEr: SenI bexacI mexIr O SloSIm axuzEy hanaxA al kOl parIt?', 'שני בחצי מחיר שווה ל־25% הנחה כוללת בלבד (חוסכים 0.5 מתוך 2), ולכן 30% על כל פריט משתלם יותר.',
         'שלושים אחוזי הנחה על כל פריט', ['שני בחצי מחיר, כי זו הנחה של חמישים אחוז', 'שני המבצעים שווים בדיוק', 'שני בחצי מחיר תמיד עדיף']),
        ('t_two_plus_one_pct', 'כשקונים שלושה מוצרים זהים במבצע שניים ועוד אחד חינם, מהו אחוז ההנחה הממוצע על כל מוצר?', 'kSekonIm SloSA mocarIm zehIm bemivcA SnAyim ve' + "'" + 'Od exAd xinAm, mAhu axUz hahanaxA hamemucA al kOl mocAr?', 'מקבלים מוצר אחד חינם מתוך שלושה, כלומר הנחה של 1/3 ≈ 33.3%.',
         'שליש מהמחיר, כלומר כשלושים ושלושה אחוזים', ['חמישים אחוזים', 'עשרים וחמישה אחוזים', 'שישים ושישה אחוזים']),
        ('t_receipt_missed', 'מוצר עולה שנים עשר שקלים במבצע שניים בעשרים שקלים, אך בקבלה חויבתם בעשרים וארבעה שקלים. מהי הטעות?', 'mocAr olE SnEym asAr SkalIm bemivcA SnAyim be' + "'" + 'esrIm SkalIm, Ax bakabalA xuyavtEm be' + "'" + 'esrIm ve' + "'" + 'arba' + "'" + 'A SkalIm. mahI hata' + "'" + 'Ut?', '2 כפול 12 = 24 ₪ במקום 20 ₪ במבצע — הנחת 4 ₪ לא ירדה בקופה.',
         'הנחת המבצע של ארבעה שקלים לא ירדה בקופה', ['חויבתם על שלושה מוצרים במקום שניים', 'הקבלה נכונה לחלוטין', 'חסרים שמונה שקלים בחשבון']),
        ('t_budget_list', 'התקציב הוא שישים שקלים לאורז, שמן ושימורים. מותג א עולה שמונה עשר, עשרים ושש ושמונה עשר; מותג ב עולה ארבעה עשר, עשרים ושניים וארבעה עשר. מה עומד בתקציב?', 'hatakcIv hU SiSIm SkalIm le' + "'" + 'Orez, SEmen veSimurIm. mutAg Alef olE SmonA asAr, esrIm veSES uSmonA asAr; mutAg bEt olE arba' + "'" + 'A asAr, esrIm uSnAyim ve' + "'" + 'arba' + "'" + 'A asAr. mA omEd batakcIv?', 'מותג א׳: 18 + 26 + 18 = 62 ₪ (חורג); מותג ב׳: 14 + 22 + 14 = 50 ₪ (נותרים 10 ₪).',
         'מותג ב בחמישים שקלים, עם עודף של עשרה שקלים', ['מותג א בחמישים ושמונה שקלים', 'שני המותגים עומדים בתקציב', 'אף אחד מהם אינו עומד בתקציב']),
        ('t_expiry_waste', 'גבינה לבנה עולה שמונה שקלים. מבצע שלושה בעשרים ושניים שקלים חוסך שני שקלים, אך התוקף פג בעוד יומיים ותספיקו לאכול רק אחת. כמה באמת הפסדתם אם תקנו שלוש?', 'gvinA levanA olA SmonA SkalIm. mivcA SloSA be' + "'" + 'esrIm uSnAyim SkalIm xosEx SnEy SkalIm, Ax hatOkef pAg be' + "'" + 'Od yomAyim vetaspIku le' + "'" + 'exOl rAk axAt. kAma be' + "'" + 'emEt hifsadtEm Im tiknU SalOS?', 'היה צורך רק באחת (8 ₪), ושילמתם 22 ₪ — 14 ₪ מיותרים שייזרקו לפח.',
         'ארבעה עשר שקלים שנזרקו לפח', ['חסכתם שני שקלים', 'לא הפסדתם דבר', 'הפסדתם רק שני שקלים']),
        ('t_unit_500_750', 'דגני בוקר של חמש מאות גרם עולים חמישה עשר שקלים, ושל שבע מאות וחמישים גרם עולים עשרים ואחד שקלים. איזו אריזה זולה יותר למאה גרם?', 'dganEy bOker Sel xamES me' + "'" + 'Ot grAm olIm xamiSA asAr SkalIm, veSEl SvA me' + "'" + 'Ot vaxamiSIm grAm olIm esrIm ve' + "'" + 'exAd SkalIm. Eyzo arizA zolA yotEr leme' + "'" + 'A grAm?', '15 לחלק ל־5 = 3.00 ₪ ל־100 גרם; 21 לחלק ל־7.5 = 2.80 ₪ ל־100 גרם.',
         'אריזת שבע מאות וחמישים הגרם בשני שקלים ושמונים אגורות למאה גרם', ['אריזת חמש מאות הגרם בשלושה שקלים למאה גרם', 'שתיהן שוות בדיוק למאה גרם', 'ההפרש הוא שקל אחד למאה גרם']),
        ('t_pct_on_50', 'מוצר עולה חמישים שקלים. מה עדיף: עשרים אחוזי הנחה או שנים עשר שקלים הנחה?', 'mocAr olE xamiSIm SkalIm. mA adIf: esrIm axuzEy hanaxA O SnEym asAr SkalIm hanaxA?', '20% מתוך 50 ₪ הם 10 ₪ בלבד, פחות מהנחה של 12 ₪.',
         'שנים עשר שקלים הנחה, כי עשרים אחוז הם רק עשרה שקלים', ['עשרים אחוזי הנחה, כי זה עשרים שקלים', 'שתי ההצעות שוות בדיוק', 'עשרים אחוזי הנחה תמיד עדיפים']),
        ('t_receipt_weight', 'קניתם חצי קילוגרם עגבניות במחיר עשרה שקלים לקילוגרם, אך בקבלה חויבתם בחמישה עשר שקלים. מהו הסכום הנכון?', 'knitEm xacI kilogrAm agvaniyOt bimxIr asarA SkalIm lakilogrAm, Ax bakabalA xuyavtEm baxamiSA asAr SkalIm. mAhu hasxUm hanaxOn?', 'חצי ק״ג כפול 10 ₪ = 5 ₪ בלבד; בקבלה נפלה טעות חיוב של 10 ₪.',
         'חמישה שקלים בלבד, טעות של עשרה שקלים', ['חמישה עשר שקלים, אין טעות', 'עשרה שקלים בלבד', 'שבעה שקלים וחצי']),
    ]
    for grp, text, sound, clue, ans, others in ss_teen:
        register(ans, others)
        add('smart_shopping', '3', grp, 'shopping', text, sound, clue, ans, others)

    # 3. CURRENCY (#71) — מט"ח (שערי תרגול אופליין בלבד, אינו מידע פיננסי עדכני או ייעוץ השקעות)
    fx_big = [
        ('g_usa', 'מהו המטבע הרשמי של ארצות הברית?', 'mAhu hamatbE' + "'" + 'a hariSmI Sel arcOt habrIt?', 'בארצות הברית משתמשים בדולר אמריקאי (סמל $, קוד USD).',
         'דולר אמריקאי', ['אירו', 'לירה שטרלינג', 'ין יפני']),
        ('g_euro', 'מהו המטבע המשותף של רוב מדינות האיחוד האירופי, כמו צרפת וגרמניה?', 'mAhu hamatbE' + "'" + 'a hameSutAf Sel rOv medinOt ha' + "'" + 'ixUd ha' + "'" + 'eropI, kmO carfAt vegermAnya?', 'בגוש האירו משתמשים באירו (סמל €, קוד EUR).',
         'אירו', ['דולר אמריקאי', 'לירה שטרלינג', 'פרנק שווייצרי']),
        ('g_uk', 'מהו המטבע הרשמי של בריטניה?', 'mAhu hamatbE' + "'" + 'a hariSmI Sel britAnya?', 'בבריטניה משתמשים בלירה שטרלינג (סמל £, קוד GBP).',
         'לירה שטרלינג', ['אירו', 'דולר אמריקאי', 'ין יפני']),
        ('g_japan', 'מהו המטבע הרשמי של יפן?', 'mAhu hamatbE' + "'" + 'a hariSmI Sel yapAn?', 'ביפן משתמשים ביין יפני (סמל ¥, קוד JPY).',
         'ין יפני', ['פרנק שווייצרי', 'אירו', 'לירה שטרלינג']),
        ('g_swiss', 'מהו המטבע הרשמי של שווייץ?', 'mAhu hamatbE' + "'" + 'a hariSmI Sel SvAyc?', 'בשווייץ משתמשים בפרנק שווייצרי (קוד CHF).',
         'פרנק שווייצרי', ['אירו', 'לירה שטרלינג', 'דולר אמריקאי']),
        ('g_iso_ils', 'מהו קוד המטבע הבינלאומי של השקל החדש הישראלי?', 'mAhu kOd hamatbE' + "'" + 'a habeynle' + "'" + 'umI Sel haSEkel haxadAS hayisre' + "'" + 'elI?', 'ILS הוא קוד ה־ISO הבינלאומי של השקל החדש (₪).',
         'ILS', ['USD', 'EUR', 'GBP']),
        ('g_iso_usd', 'מהו קוד המטבע הבינלאומי של הדולר האמריקאי?', 'mAhu kOd hamatbE' + "'" + 'a habeynle' + "'" + 'umI Sel hadOlar ha' + "'" + 'amerikA' + "'" + 'i?', 'USD הוא קוד ה־ISO של הדולר האמריקאי ($).',
         'USD', ['ILS', 'EUR', 'JPY']),
        ('g_iso_eur', 'מהו קוד המטבע הבינלאומי של האירו?', 'mAhu kOd hamatbE' + "'" + 'a habeynle' + "'" + 'umI Sel ha' + "'" + 'Ero?', 'EUR הוא קוד ה־ISO של האירו (€).',
         'EUR', ['USD', 'GBP', 'CHF']),
        ('g_convert_usd', 'בשער תרגול של ארבעה שקלים לדולר, כמה שקלים שווים עשרה דולר?', 'beSA' + "'" + 'ar tirgUl Sel arba' + "'" + 'A SkalIm ledOlar, kAma SkalIm SavIm asarA dOlar?', '10 כפול 4 = 40 שקלים (שער תרגול לימודי בלבד).',
         'ארבעים שקלים', ['ארבעה עשר שקלים', 'עשרים שקלים', 'ארבע מאות שקלים']),
        ('g_convert_eur', 'בשער תרגול של ארבעה שקלים לאירו, כמה אירו נקבל תמורת ארבעים שקלים?', 'beSA' + "'" + 'ar tirgUl Sel arba' + "'" + 'A SkalIm le' + "'" + 'Ero, kAma Ero nekabEl tmurAt arba' + "'" + 'Im SkalIm?', '40 לחלק ל־4 = 10 אירו (שער תרגול לימודי בלבד).',
         'עשרה אירו', ['ארבעה אירו', 'מאה ושישים אירו', 'עשרים אירו']),
    ]
    for grp, text, sound, clue, ans, others in fx_big:
        register(ans, others)
        add('currency', '2', grp, 'currency', text, sound, clue, ans, others)

    fx_teen = [
        ('t_iso_gbp', 'מהו קוד המטבע הבינלאומי של הלירה שטרלינג הבריטית?', 'mAhu kOd hamatbE' + "'" + 'a habeynle' + "'" + 'umI Sel halIra StErling habrItit?', 'GBP (Great British Pound) הוא קוד הלירה שטרלינג (£).',
         'GBP', ['EUR', 'CHF', 'JPY']),
        ('t_iso_jpy', 'מהו קוד המטבע הבינלאומי של הין היפני?', 'mAhu kOd hamatbE' + "'" + 'a habeynle' + "'" + 'umI Sel hayEn hayapanI?', 'JPY הוא קוד ה־ISO של הין היפני (¥).',
         'JPY', ['CHF', 'GBP', 'USD']),
        ('t_convert_360', 'בשער תרגול של שלושה שקלים ושישים אגורות לדולר, כמה שקלים עולה חולצה בעשרים דולר?', 'beSA' + "'" + 'ar tirgUl Sel SloSA SkalIm veSiSIm agorOt ledOlar, kAma SkalIm olA xulcA be' + "'" + 'esrIm dOlar?', '20 כפול 3.60 = 72 שקלים (שער תרגול בלבד).',
         'שבעים ושניים שקלים', ['שישים ושניים שקלים', 'שמונים שקלים', 'שלושים ושישה שקלים']),
        ('t_convert_gbp', 'בשער תרגול של ארבעה שקלים וחצי ללירה שטרלינג, כמה לירות שטרלינג הם תשעים שקלים?', 'beSA' + "'" + 'ar tirgUl Sel arba' + "'" + 'A SkalIm vaxEci lelIra StErling, kAma lirOt StErling hEm tiS' + "'" + 'Im SkalIm?', '90 לחלק ל־4.50 = 20 לירות שטרלינג (שער תרגול בלבד).',
         'עשרים לירות שטרלינג', ['עשר לירות שטרלינג', 'שלושים לירות שטרלינג', 'ארבעים וחמש לירות שטרלינג']),
        ('t_convert_yen', 'בשער תרגול של שני שקלים וחצי לכל מאה ין, כמה שקלים עולה צעצוע באלף ין?', 'beSA' + "'" + 'ar tirgUl Sel SnEy SkalIm vaxEci lexOl me' + "'" + 'A yEn, kAma SkalIm olE ca' + "'" + 'acU' + "'" + 'a be' + "'" + 'Elef yEn?', '1,000 ין הם 10 מאות ין: 10 כפול 2.50 = 25 שקלים (שער תרגול בלבד).',
         'עשרים וחמישה שקלים', ['שני שקלים וחצי', 'מאתיים וחמישים שקלים', 'חמישים שקלים']),
        ('t_compare_fx', 'בשער תרגול של שלוש שמונים לדולר וארבעה שקלים לאירו, מה זול יותר בשקלים: עשרה דולר או תשעה אירו?', 'beSA' + "'" + 'ar tirgUl Sel SalOS SmonIm ledOlar ve' + "'" + 'arba' + "'" + 'A SkalIm le' + "'" + 'Ero, mA zOl yotEr biSkalIm: asarA dOlar O tiS' + "'" + 'A Ero?', '10$ = 38 ₪ ואילו 9€ = 36 ₪ — 9 אירו זולים ב־2 שקלים.',
         'תשעה אירו בשלושים ושישה שקלים', ['עשרה דולר בשלושים ושמונה שקלים', 'שני המחירים שווים בדיוק', 'אי אפשר להשוות בין מטבעות שונים']),
        ('t_buy_fx_counter', 'בלוח דלפק ההמרה שער הקנייה לדולר הוא שלוש שישים ושער המכירה הוא שלוש שמונים. כמה תשלמו כשאתם קונים מאה דולר מהדלפק?', 'belU' + "'" + 'ax delpEk hahamarA SA' + "'" + 'ar hakniyA ledOlar hU SalOS SiSIm veSA' + "'" + 'ar hamexirA hU SalOS SmonIm. kAma teSalmU kSe' + "'" + 'atEm konIm me' + "'" + 'A dOlar mehadElpek?', 'כשלקוח קונה מט״ח, הדלפק מוכר לו — לכן משלמים לפי שער המכירה הגבוה יותר (3.80 × 100 = 380 ₪).',
         'שלוש מאות ושמונים שקלים לפי שער המכירה', ['שלוש מאות ושישים שקלים לפי שער הקנייה', 'שלוש מאות ושבעים שקלים לפי הממוצע', 'מאה שקלים בלבד']),
        ('t_sell_fx_counter', 'בלוח דלפק ההמרה שער הקנייה לאירו הוא שלוש תשעים ושער המכירה הוא ארבע ועשר. כמה שקלים תקבלו כשתמכרו מאה אירו לדלפק?', 'belU' + "'" + 'ax delpEk hahamarA SA' + "'" + 'ar hakniyA le' + "'" + 'Ero hU SalOS tiS' + "'" + 'Im veSA' + "'" + 'ar hamexirA hU arbA va' + "'" + 'Eser. kAma SkalIm tekablU kSetimkerU me' + "'" + 'A Ero ladElpek?', 'כשלקוח מוכר מט״ח לדלפק, הדלפק קונה ממנו — לכן מקבלים לפי שער הקנייה הנמוך יותר (3.90 × 100 = 390 ₪).',
         'שלוש מאות ותשעים שקלים לפי שער הקנייה', ['ארבע מאות ועשרה שקלים לפי שער המכירה', 'ארבע מאות שקלים לפי הממוצע', 'מאה שקלים בלבד']),
        ('t_strong_shekel', 'אם שער הדולר ירד מארבעה שקלים לשלושה שקלים וחצי, מה קרה לשקל ולמחיר בשקלים של מוצר במאה דולר?', 'Im SA' + "'" + 'ar hadOlar yarAd me' + "'" + 'arba' + "'" + 'A SkalIm liSloSA SkalIm vaxEci, mA karA laSEkel velamexIr biSkalIm Sel mocAr beme' + "'" + 'A dOlar?', 'כאשר דולר עולה פחות שקלים (מ־400 ₪ ל־350 ₪ ל־100$), השקל התחזק והמוצר הוזל בשקלים.',
         'השקל התחזק והמוצר נעשה זול יותר בשקלים', ['השקל נחלש והמוצר נעשה יקר יותר בשקלים', 'מחיר המוצר בשקלים לא השתנה כלל', 'הדולר התחזק והמחיר בשקלים עלה']),
        ('t_weak_shekel', 'אם שער האירו עלה מארבעה שקלים לארבעה שקלים וחצי, מה קרה לשקל ולמחיר קנייה באירו?', 'Im SA' + "'" + 'ar ha' + "'" + 'Ero alA me' + "'" + 'arba' + "'" + 'A SkalIm le' + "'" + 'arba' + "'" + 'A SkalIm vaxEci, mA karA laSEkel velamexIr kniyA be' + "'" + 'Ero?', 'כאשר צריך יותר שקלים לכל אירו, השקל נחלש וקניות באירו מתייקרות בשקלים.',
         'השקל נחלש והקנייה באירו נעשתה יקרה יותר בשקלים', ['השקל התחזק והקנייה באירו נעשתה זולה יותר בשקלים', 'המחיר בשקלים נשאר זהה בדיוק', 'האירו נחלש ולכן הקנייה הוזלה']),
    ]
    for grp, text, sound, clue, ans, others in fx_teen:
        register(ans, others)
        add('currency', '3', grp, 'currency', text, sound, clue, ans, others)


def main():
    previews = {}
    world(previews)
    relations(previews)
    blanks()
    endings()
    reading()
    counters()
    opposites(previews)
    synonyms(previews)
    plurals(previews)
    mitzvah_objects(previews)
    economy(previews)
    answer_readings(previews)
    for game, rows in banks.items():
        path = ASSETS / ('continents.tsv' if game == 'continents' else 'quiz_' + game + '.tsv')
        data = ('\n'.join(rows) + '\n').encode('utf-8')
        if '--check' in sys.argv:
            assert path.read_bytes().replace(b'\r\n', b'\n') == data, path
        else:
            path.write_bytes(data)
        print(game, len(rows))


if __name__ == '__main__':
    main()
