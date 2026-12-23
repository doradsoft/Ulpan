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


def shabbat_and_prayer(previews):
    choice_ipa = {
        # PRAYER_ORDER (#75)
        'בבוקר כשקמים': 'babOker kSekamIm',
        'בלילה לפני השינה': 'balAyla lifnEy haSenA',
        'בבוקר': 'babOker',
        'בצהריים ואחר הצהריים': 'bacohorAyim ve' + "'" + 'axAr hacohorAyim',
        'בערב ובלילה': 'ba' + "'" + 'Erev uvalAyla',
        'תפילת שחרית': 'tfilAt SaxarIt',
        'תפילת מנחה': 'tfilAt minxA',
        'תפילת ערבית': 'tfilAt arvIt',
        'מודה אני': 'modE anI',
        'קריאת שמע על המיטה': 'kri' + "'" + 'At SmA al hamitA',
        'נטילת ידיים': 'netilAt yadAyim',
        'ברכות השחר': 'birkOt haSAxar',
        'פסוקי דזמרה': 'psukEy dezimrA',
        'ברכות קריאת שמע וקריאת שמע': 'birkOt kri' + "'" + 'At SmA ukri' + "'" + 'At SmA',
        'תפילת העמידה': 'tfilAt ha' + "'" + 'amidA',
        'עלינו לשבח': 'alEynu leSabE' + "'" + 'ax',
        'ברכת המזון': 'birkAt hamazOn',
        'אשר יצר': 'aSEr yacAr',
        'תפילת הדרך': 'tfilAt hadErex',
        'בראש חודש ובחגים': 'berOS xOdeS uvaxagIm',
        'בשבת, בראש חודש וביום טוב': 'beSabAt, berOS xOdeS uveyOm tOv',
        'במוצאי שבת': 'bemoca' + "'" + 'Ey SabAt',
        'ביום הכיפורים': 'beyOm hakipurIm',
        'בפורים': 'bepurIm',
        'בימי שני וחמישי': 'bimEy SenI vaxamiSI',
        'רק בליל שבת': 'rAk belEyl SabAt',
        'רק ביום ראשון': 'rAk beyOm riSOn',
        'בברכת גבורות': 'bevirkAt gvurOt',
        'בברכת השנים': 'bevirkAt haSanIm',
        'בברכת רצה': 'bevirkAt recE',
        'בברכת מודים': 'bevirkAt modIm',
        'בברכת שומע תפילה': 'bevirkAt SomE' + "'" + 'a tfilA',
        'בברכת חונן הדעת': 'bevirkAt xonEn hadA' + "'" + 'at',
        'ברכה בפני עצמה בין גואל ישראל לרפאנו': 'braxA bifnEy acmA bEyn go' + "'" + 'El yisra' + "'" + 'El lerfa' + "'" + 'Enu',
        'במנחה בלבד': 'beminxa bilvAd',
        'בשחרית ובמנחה': 'beSaxarIt uveminxa',
        'מזין בחשוון עד פסח': 'mizAyin bexeSvAn Ad pEsax',
        'מראש השנה עד סוכות': 'merOS haSanA Ad sukOt',
        'שבע ברכות': 'SEva braxOt',
        'תשע עשרה ברכות': 'tSA esrE braxOt',
        'שלוש ברכות בלבד': 'SalOS braxOt bilvAd',
        'עשר ברכות': 'Eser braxOt',
        'כי נוספה ברכת המינים ביבנה': 'kI nosfA birkAt haminIm beyAvne',
        'כי הוסיפו את ההלל באמצע': 'kI hosIfu Et hahalEl be' + "'" + 'Emca',
        'כי קוראים פעמיים קריאת שמע': 'kI kor' + "'" + 'Im pa' + "'" + 'amAyim kri' + "'" + 'At SmA',
        # SHABBAT_HAVDALAH (#78)
        'לפני כניסת שבת ביום שישי': 'lifnEy knisAt SabAt beyOm SiSI',
        'במוצאי שבת אחרי צאת הכוכבים': 'bemoca' + "'" + 'Ey SabAt axarEy cEt hakoxavIm',
        'שתי חלות שלמות': 'StEy xalOt SlemOt',
        'חלה אחת חתוכה': 'xalA axAt xatuxA',
        'גביע יין': 'gavI' + "'" + 'a yAyin',
        'מפה לבנה': 'mapA levanA',
        'בשמים': 'bsamIm',
        'נר הבדלה קלוע': 'nEr havdalA kalU' + "'" + 'a',
        'שלום עליכם': 'SalOm aleyxEm',
        'שבת שלום': 'SabAt SalOm',
        'שבוע טוב': 'SavU' + "'" + 'a tOv',
        'הדלקת נרות, קידוש והמוציא': 'hadlakAt nerOt, kidUS vehamocI',
        'הבדלה, קידוש והדלקת נרות': 'havdalA, kidUS vehadlakAt nerOt',
        'המוציא לפני קידוש': 'hamocI lifnEy kidUS',
        'כנגד המן הכפול במדבר': 'kenEged hamAn hakafUl bamidbAr',
        'כי חלה אחת קטנה מדי': 'kI xalA axAt ktanA midAy',
        'כדי להשאיר לחם ליום ראשון': 'kedEy lehaS' + "'" + 'Ir lExem leyOm riSOn',
        'יין, בשמים, נר והבדלה': 'yAyin, bsamIm, nEr vehavdalA',
        'נר, בשמים, יין והבדלה': 'nEr, bsamIm, yAyin vehavdalA',
        'בשמים, יין, הבדלה ונר': 'bsamIm, yAyin, havdalA venEr',
        'יין, הבדלה, בשמים ונר': 'yAyin, havdalA, bsamIm venEr',
        'בורא מאורי האש': 'borE me' + "'" + 'orEy ha' + "'" + 'ES',
        'להדליק נר של שבת': 'lehadlIk nEr Sel SabAt',
        'בורא פרי הגפן': 'borE prI hagEfen',
        'בורא מיני בשמים': 'borE minEy bsamIm',
        'שלא תראה הפת בושתה שמקדימים היין': 'SelO tir' + "'" + 'E hapAt buStA SemakdimIm hayAyin',
        'כדי שהחלות לא יתקררו': 'kedEy SehaxalOt lO yitkarerU',
        'כי אסור לראות חלה בשבת': 'kI asUr lir' + "'" + 'Ot xalA beSabAt',
        'כדי לסמן את מקום המלח': 'kedEy lesamEn Et mekOm hamElax',
        'שלוש סעודות': 'SalOS se' + "'" + 'udOt',
        'סעודה אחת בלבד': 'se' + "'" + 'udA axAt bilvAd',
        'שתי סעודות בלבד': 'StEy se' + "'" + 'udOt bilvAd',
        'שבע סעודות': 'SEva se' + "'" + 'udOt',
        'להשיב את הנפש בצאת הנשמה היתרה': 'lehaSIv Et hanEfeS becEt haneSamA hayeterA',
        'כדי לבדוק שהבשמים טריים': 'kedEy livdOk SehabsamIm triyIm',
        'במקום אכילת סעודה רביעית': 'bimkOm axilAt se' + "'" + 'udA revi' + "'" + 'It',
        'כדי לכבות את נר ההבדלה': 'kedEy lexabOt Et nEr hahavdalA',
        'מברכת קודם ואחר כך מדליקה': 'mevarExet kOdem ve' + "'" + 'axAr kAx madlikA',
        'מדליקה, מכסה עיניים ומברכת': 'madlikA, mexasA eynAyim umevarExet',
        'מדליקה רק אחרי הקידוש': 'madlikA rAk axarEy hakidUS',
        'אינה מברכת כלל על הנרות': 'eynA mevarExet klAl al hanerOt',
        'עצי, עשבי או מיני בשמים לפי הצמח': 'acEy, isvEy O minEy bsamIm lefI hacEmax',
        'בורא מיני בשמים על כל סוגי הבשמים': 'borE minEy bsamIm al kOl sugEy habsamIm',
        'בורא פרי העץ על כל הבשמים': 'borE prI ha' + "'" + 'Ec al kOl habsamIm',
        'לא מברכים על בשמים כלל': 'lO mevarxIm al bsamIm klAl',
        'יין, קידוש, נר, הבדלה וזמן בלי בשמים': 'yAyin, kidUS, nEr, havdalA uzmAn blI bsamIm',
        'יין, בשמים, נר והבדלה בלבד': 'yAyin, bsamIm, nEr vehavdalA bilvAd',
        'לא עושים הבדלה כלל': 'lO osIm havdalA klAl',
        'קידוש בלבד בלי נר': 'kidUS bilvAd blI nEr',
        'אינו חוזר על העמידה כי מבדיל על הכוס': 'eynO xozEr al ha' + "'" + 'amidA kI mavdIl al hakOs',
        'חייב לחזור מראש שמונה עשרה': 'xayAv laxzOr merOS SmonE esrE',
        'אסור לו להבדיל על הכוס': 'asUr lO lehavdIl al hakOs',
        'מתפלל ערבית פעמיים': 'mitpalEl arvIt pa' + "'" + 'amAyim',
        'מים בלבד': 'mAyim bilvAd',
        'כל מאכל שירצה': 'kOl ma' + "'" + 'axAl SeyircE',
        'יין ועוגה לפני הבדלה': 'yAyin ve' + "'" + 'ugA lifnEy havdalA',
        'אפילו מים אסורים': 'afIlu mAyim asurIm',
        'נשים חייבות בקידוש מדאורייתא': 'naSIm xayavOt bekidUS mide' + "'" + 'orAyta',
        'נשים פטורות מקידוש לחלוטין': 'naSIm pturOt mikidUS laxalutIn',
        'רק ילדים חייבים בקידוש': 'rAk yeladIm xayavIm bekidUS',
        'קידוש נוהג רק ביום טוב': 'kidUS nohEg rAk beyOm tOv',
        # SHABBAT_MELACHOT (#84)
        'מותר בשבת': 'mutAr beSabAt',
        'אסור בשבת': 'asUr beSabAt',
        'מותר רק בחג': 'mutAr rAk bexAg',
        'קוצר': 'kocEr',
        'תופר': 'tofEr',
        'כותב': 'kotEv',
        'מלבן': 'melabEn',
        'מבשל': 'mevaSEl',
        'קושר': 'koSEr',
        'מכבה': 'mexabE',
        'אוכל מתוך פסולת, ביד ולאלתר': 'Oxel mitOx psOlet, beyAd ule' + "'" + 'altAr',
        'פסולת מתוך אוכל במסננת': 'psOlet mitOx Oxel bemasanEnet',
        'בוררים בבוקר עבור הערב': 'borerIm babOker avUr ha' + "'" + 'Erev',
        'מותר לברור בכל כלי': 'mutAr livrOr bexOl klI',
        'מוקצה ואסור בטלטול': 'mukcE ve' + "'" + 'asUr betiltUl',
        'מותר בטלטול בשבת': 'mutAr betiltUl beSabAt',
        'מלאכות בניית המשכן': 'melaxOt bniyAt hamiSkAn',
        'מלאכות המטבח המודרני': 'melaxOt hamitbAx hamodErni',
        'מלאכות החגים בלבד': 'melaxOt haxagIm bilvAd',
        'מלאכות חול המועד': 'melaxOt xOl hamo' + "'" + 'Ed',
        'סידור הפת': 'sidUr hapAt',
        'סידור הבגד': 'sidUr habEged',
        'עורות וכתיבה': 'orOt uxtivA',
        'בניין, אש והוצאה': 'binyAn, ES vehoca' + "'" + 'A',
        'כלי שמלאכתו לאיסור': 'klI SemelaxtO le' + "'" + 'isUr',
        'מוקצה מחמת גופו': 'mukcE maxmAt gufO',
        'מוקצה מחמת חסרון כיס': 'mukcE maxmAt xesrOn kIs',
        'בסיס לדבר האסור': 'basIs ladavAr ha' + "'" + 'asUr',
        'כלי ראשון שהיד סולדת בו': 'klI riSOn SehayAd solEdet bO',
        'כלי שני שאינו מבשל ברוב המאכלים': 'klI SenI Se' + "'" + 'eynO mevaSEl berOv hama' + "'" + 'axalIm',
        'כלי שלישי קר': 'klI SliSI kAr',
        'כוס מים קרים': 'kOs mAyim karIm',
        'שתיהן אסורות מדאורייתא': 'SteyhEn asurOt mide' + "'" + 'orAyta',
        'תולדה מותרת לכתחילה': 'toladA mutEret lexatxilA',
        'רק אב מלאכה אסור': 'rAk Av melaxA asUr',
        'אין הבדל בין שבת ליום חול': 'Eyn hevdEl bEyn SabAt leyOm xOl',
    }
    choice_ipa['במנחה בלבד'] = 'beminxA bilvAd'
    choice_ipa['בשחרית ובמנחה'] = 'beSaxarIt uveminxA'

    def register(ans, others):
        for c in (ans, *others):
            assert c in choice_ipa, f'Missing IPA for choice: {c}'
            previews[c] = choice_ipa[c]

    # 1. PRAYER_ORDER (#75)
    po_baby = [
        ('b_modeh', 'מתי אומרים מודה אני?', 'matAy omrIm modE anI?', 'מיד כשמתעוררים בבוקר מודים להשם בברכת מודה אני.',
         'בבוקר כשקמים', ['בלילה לפני השינה']),
        ('b_netilat', 'מתי נוטלים ידיים של בוקר?', 'matAy notlIm yadAyim Sel bOker?', 'מיד כשקמים מהמיטה נוטלים ידיים.',
         'בבוקר כשקמים', ['בלילה לפני השינה']),
        ('b_shema_bed', 'מתי אומרים קריאת שמע על המיטה?', 'matAy omrIm kri' + "'" + 'At SmA al hamitA?', 'קריאת שמע על המיטה אומרים בלילה לפני שהולכים לישון.',
         'בלילה לפני השינה', ['בבוקר כשקמים']),
        ('b_shacharit', 'מתי מתפללים תפילת שחרית?', 'matAy mitpalelIm tfilAt SaxarIt?', 'שחרית היא תפילת הבוקר.',
         'בבוקר', ['בערב ובלילה']),
        ('b_maariv', 'מתי מתפללים תפילת ערבית?', 'matAy mitpalelIm tfilAt arvIt?', 'ערבית היא תפילת הערב והלילה.',
         'בערב ובלילה', ['בבוקר']),
        ('b_birkot', 'מתי אומרים ברכות השחר?', 'matAy omrIm birkOt haSAxar?', 'ברכות השחר נאמרות בבוקר.',
         'בבוקר', ['בלילה לפני השינה']),
        ('b_sunrise', 'השמש זורחת בבוקר, איזו תפילה מתפללים?', 'haSEmeS zorAxat babOker, Eyzo tfilA mitpalelIm?', 'בבוקר מתפללים תפילת שחרית.',
         'תפילת שחרית', ['תפילת ערבית']),
        ('b_stars', 'הכוכבים מופיעים בערב, איזו תפילה מתפללים?', 'hakoxavIm mofi' + "'" + 'Im ba' + "'" + 'Erev, Eyzo tfilA mitpalelIm?', 'בערב מתפללים תפילת ערבית.',
         'תפילת ערבית', ['תפילת שחרית']),
        ('b_afternoon', 'בצהריים ואחר הצהריים, איזו תפילה מתפללים?', 'bacohorAyim ve' + "'" + 'axAr hacohorAyim, Eyzo tfilA mitpalelIm?', 'אחר הצהריים מתפללים תפילת מנחה.',
         'תפילת מנחה', ['תפילת שחרית']),
        ('b_wake_thanks', 'איזו אמירה קצרה אומרים מיד כשמתעוררים?', 'Eyzo amirA kcarA omrIm miyAd kSemit' + "'" + 'orerIm?', 'מיד כשפוקחים עיניים אומרים מודה אני.',
         'מודה אני', ['קריאת שמע על המיטה']),
    ]
    for grp, text, sound, clue, ans, others in po_baby:
        register(ans, others)
        add('prayer_order', '0', grp, 'prayer_order', text, sound, clue, ans, others)

    po_little = [
        ('l_first_morning', 'מה הדבר הראשון שאומרים מיד כשמתעוררים בבוקר?', 'mA hadavAr hariSOn Se' + "'" + 'omrIm miyAd kSemit' + "'" + 'orerIm babOker?', 'קיצור שו״ע א׳: מיד כשקמים אומרים מודה אני לפניך.',
         'מודה אני', ['קריאת שמע על המיטה', 'תפילת ערבית']),
        ('l_after_modeh', 'מה עושים מיד אחרי מודה אני כשקמים מהמיטה?', 'mA osIm miyAd axarEy modE anI kSekamIm mehamitA?', 'נוטלים ידיים לסירוגין ומברכים על נטילת ידיים.',
         'נטילת ידיים', ['תפילת מנחה', 'ברכת המזון']),
        ('l_shacharit_time', 'מתי מתפללים תפילת שחרית?', 'matAy mitpalelIm tfilAt SaxarIt?', 'שחרית מתפללים בבוקר.',
         'בבוקר', ['בצהריים ואחר הצהריים', 'בערב ובלילה']),
        ('l_mincha_time', 'מתי מתפללים תפילת מנחה?', 'matAy mitpalelIm tfilAt minxA?', 'מנחה מתפללים בצהריים ואחר הצהריים.',
         'בצהריים ואחר הצהריים', ['בבוקר', 'בערב ובלילה']),
        ('l_maariv_time', 'מתי מתפללים תפילת ערבית?', 'matAy mitpalelIm tfilAt arvIt?', 'ערבית מתפללים בערב ובלילה.',
         'בערב ובלילה', ['בבוקר', 'בצהריים ואחר הצהריים']),
        ('l_before_sleep', 'מה אומרים בלילה לפני שהולכים לישון?', 'mA omrIm balAyla lifnEy SeholxIm liSOn?', 'בלילה אומרים קריאת שמע על המיטה.',
         'קריאת שמע על המיטה', ['מודה אני', 'ברכות השחר']),
        ('l_after_bread', 'מה מברכים אחרי שאוכלים סעודת לחם?', 'mA mevarxIm axarEy Se' + "'" + 'oxlIm se' + "'" + 'udAt lExem?', 'אחרי סעודת לחם מברכים ברכת המזון.',
         'ברכת המזון', ['תפילת הדרך', 'קריאת שמע על המיטה']),
        ('l_asher_yatzar', 'איזו ברכה מברכים אחרי שיוצאים מהשירותים ונוטלים ידיים?', 'Eyzo braxA mevarxIm axarEy Seyoc' + "'" + 'Im mehaSerutIm venotlIm yadAyim?', 'או״ח ו׳ א׳: מברכים ברכת אשר יצר להודות על בריאות הגוף.',
         'אשר יצר', ['ברכת המזון', 'תפילת הדרך']),
        ('l_way', 'איזו תפילה אומרים כשיוצאים לנסיעה ארוכה מחוץ לעיר?', 'Eyzo tfilA omrIm kSeyoc' + "'" + 'Im lenesi' + "'" + 'A arukA mixUc la' + "'" + 'Ir?', 'או״ח ק״י: בדרך בין עירונית אומרים תפילת הדרך.',
         'תפילת הדרך', ['אשר יצר', 'קריאת שמע על המיטה']),
        ('l_birkot_before', 'מה אומרים בבוקר לפני שמתחילים את תפילת שחרית?', 'mA omrIm babOker lifnEy SematxilIm Et tfilAt SaxarIt?', 'בבוקר מברכים ברכות השחר וברכות התורה לפני שחרית.',
         'ברכות השחר', ['תפילת ערבית', 'קריאת שמע על המיטה']),
    ]
    for grp, text, sound, clue, ans, others in po_little:
        register(ans, others)
        add('prayer_order', '1', grp, 'prayer_order', text, sound, clue, ans, others)

    po_big = [
        ('g_after_birkot', 'מהו החלק הגדול בתפילת שחרית שבא אחרי ברכות השחר ולפני קריאת שמע?', 'mAhu haxElek hagadOl bitfilAt SaxarIt SebA axarEy birkOt haSAxar velifnEy kri' + "'" + 'At SmA?', 'בכל העדות סדר שחרית: ברכות השחר ← פסוקי דזמרה ← ברכות קריאת שמע וקריאת שמע ← העמידה ← עלינו.',
         'פסוקי דזמרה', ['תפילת העמידה', 'עלינו לשבח', 'ברכת המזון']),
        ('g_after_pesukei', 'מהו החלק בתפילת שחרית שבא מיד אחרי פסוקי דזמרה?', 'mAhu haxElek bitfilAt SaxarIt SebA miyAd axarEy psukEy dezimrA?', 'אחרי ישתבח שבסוף פסוקי דזמרה מגיעים לברכו, ברכות קריאת שמע וקריאת שמע.',
         'ברכות קריאת שמע וקריאת שמע', ['ברכות השחר', 'עלינו לשבח', 'אשר יצר']),
        ('g_after_shema', 'מהי התפילה המרכזית שבאה מיד אחרי ברכת גאל ישראל שבקריאת שמע?', 'mahI hatfilA hamerkazIt Seba' + "'" + 'A miyAd axarEy birkAt ga' + "'" + 'Al yisra' + "'" + 'El Sebikri' + "'" + 'At SmA?', 'סומכים גאולה לתפילה ונכנסים מיד לתפילת העמידה (שמונה עשרה).',
         'תפילת העמידה', ['פסוקי דזמרה', 'ברכות השחר', 'עלינו לשבח']),
        ('g_end_prayer', 'איזו תפילה חותמת בדרך כלל את שלוש התפילות בכל יום?', 'Eyzo tfilA xotEmet bedErex klAl Et SalOS hatfilOt bexOl yOm?', 'בסיום שחרית, מנחה וערבית אומרים עלינו לשבח.',
         'עלינו לשבח', ['ברכות השחר', 'פסוקי דזמרה', 'תפילת הדרך']),
        ('g_hallel', 'מתי אומרים הלל בתפילת שחרית?', 'matAy omrIm halEl bitfilAt SaxarIt?', 'הלל אומרים בראש חודש, בשלוש הרגלים ובחנוכה (וביום העצמאות ויום ירושלים בקהילות רבות).',
         'בראש חודש ובחגים', ['במוצאי שבת', 'רק בליל שבת', 'רק ביום ראשון']),
        ('g_musaf', 'מתי מתפללים תפילת מוסף בנוסף לשחרית?', 'matAy mitpalelIm tfilAt musAf benosAf leSaxarIt?', 'תפילת מוסף כנגד קרבן מוסף נאמרת בשבת, בראש חודש וביום טוב (ובחול המועד).',
         'בשבת, בראש חודש וביום טוב', ['במוצאי שבת', 'בימי שני וחמישי', 'רק ביום ראשון']),
        ('g_havdalah_when', 'מתי אומרים הבדלה?', 'matAy omrIm havdalA?', 'מבדילים בין קודש לחול במוצאי שבת (ובמוצאי יום טוב).',
         'במוצאי שבת', ['בראש חודש ובחגים', 'בימי שני וחמישי', 'רק בליל שבת']),
        ('g_neilah', 'מתי מתפללים את תפילת נעילה המיוחדת?', 'matAy mitpalelIm Et tfilAt ne' + "'" + 'ilA hameyuxEdet?', 'תפילת נעילה היא התפילה החמישית ונאמרת אך ורק ביום הכיפורים.',
         'ביום הכיפורים', ['בפורים', 'במוצאי שבת', 'בימי שני וחמישי']),
        ('g_megillah', 'מתי קוראים בבית הכנסת את מגילת אסתר?', 'matAy kor' + "'" + 'Im bevEyt haknEset Et megilAt estEr?', 'מגילת אסתר נקראת בפורים בלילה וביום.',
         'בפורים', ['ביום הכיפורים', 'במוצאי שבת', 'בימי שני וחמישי']),
        ('g_torah_weekdays', 'באילו ימי חול רגילים קוראים בתורה בתפילת שחרית?', 'be' + "'" + 'Eylu yemEy xOl regilIm kor' + "'" + 'Im batorA bitfilAt SaxarIt?', 'תקנת עזרא (בבא קמא פ״ב ע״א): קוראים בתורה בימי שני וחמישי כדי שלא יעברו שלושה ימים בלא תורה.',
         'בימי שני וחמישי', ['רק בליל שבת', 'רק ביום ראשון', 'במוצאי שבת']),
    ]
    for grp, text, sound, clue, ans, others in po_big:
        register(ans, others)
        add('prayer_order', '2', grp, 'prayer_order', text, sound, clue, ans, others)

    po_teen = [
        ('t_mashiv', 'באיזו ברכה בשמונה עשרה אומרים משיב הרוח ומוריד הגשם בחורף?', 'be' + "'" + 'Eyzo braxA biSmonE esrE omrIm maSIv harUax umorId hagESem baxOref?', 'או״ח קי״ד א׳: בברכה השנייה — גבורות (אתה גיבור), משמיני עצרת עד פסח.',
         'בברכת גבורות', ['בברכת השנים', 'בברכת רצה', 'בברכת מודים']),
        ('t_tal_matar_where', 'באיזו ברכה בשמונה עשרה שואלים ותן טל ומטר לברכה?', 'be' + "'" + 'Eyzo braxA biSmonE esrE So' + "'" + 'alIm vetEn tAl umatAr livraxA?', 'או״ח קי״ז א׳: בברכה התשיעית — ברכת השנים (ברך עלינו).',
         'בברכת השנים', ['בברכת גבורות', 'בברכת רצה', 'בברכת שומע תפילה']),
        ('t_tal_matar_israel', 'מתי אומרים ותן טל ומטר לברכה בארץ ישראל?', 'matAy omrIm vetEn tAl umatAr livraxA be' + "'" + 'Erec yisra' + "'" + 'El?', 'שו״ע או״ח קי״ז א׳: בארץ ישראל מתחילים בליל ז׳ בחשוון (חמישה עשר יום אחרי סוכות) עד פסח.',
         'מזין בחשוון עד פסח', ['מראש השנה עד סוכות', 'בפורים', 'רק ביום ראשון']),
        ('t_yaaleh', 'באיזו ברכה בשמונה עשרה מוסיפים יעלה ויבוא בראש חודש ובחול המועד?', 'be' + "'" + 'Eyzo braxA biSmonE esrE mosifIm ya' + "'" + 'alE veyavO berOS xOdeS uvexOl hamo' + "'" + 'Ed?', 'או״ח תכ״ב א׳: בברכה ה־17 — ברכת העבודה (רצה).',
         'בברכת רצה', ['בברכת מודים', 'בברכת השנים', 'בברכת שומע תפילה']),
        ('t_al_hanissim', 'באיזו ברכה בשמונה עשרה מוסיפים על הניסים בחנוכה ובפורים?', 'be' + "'" + 'Eyzo braxA biSmonE esrE mosifIm al hanisIm baxanukA uvepurIm?', 'או״ח תרפ״ב א׳: בברכה ה־18 — ברכת ההודאה (מודים).',
         'בברכת מודים', ['בברכת רצה', 'בברכת גבורות', 'בברכת חונן הדעת']),
        ('t_aneinu_yachid', 'היכן מוסיף היחיד עננו בתפילת העמידה בתענית ציבור?', 'heyxAn mosIf hayaxId anEnu bitfilAt ha' + "'" + 'amidA beta' + "'" + 'anIt cibUr?', 'שו״ע או״ח תקס״ה א׳: היחיד מוסיף עננו בברכה ה־16 — שומע תפילה.',
         'בברכת שומע תפילה', ['בברכת רצה', 'בברכת מודים', 'בברכת גבורות']),
        ('t_aneinu_shatz', 'היכן אומר שליח הציבור עננו בחזרת הש״ץ בתענית ציבור?', 'heyxAn omEr SalI' + "'" + 'ax hacibUr anEnu bexazarAt haSAc beta' + "'" + 'anIt cibUr?', 'שו״ע או״ח תקס״ה ג׳: שליח הציבור אומר עננו כברכה בפני עצמה בין גואל ישראל לרפאנו.',
         'ברכה בפני עצמה בין גואל ישראל לרפאנו', ['בברכת שומע תפילה', 'בברכת רצה', 'בברכת מודים']),
        ('t_aneinu_ashkenaz', 'באילו תפילות אומר יחיד עננו בתענית ציבור לפי מנהג אשכנז?', 'be' + "'" + 'Eylu tfilOt omEr yaxId anEnu beta' + "'" + 'anIt cibUr lefI minhAg aSkenAz?', 'רמ״א או״ח תקס״ה ג׳: במנהג אשכנז היחיד אומר עננו במנחה בלבד (ואילו במנהג ספרד גם בשחרית ובמנחה).',
         'במנחה בלבד', ['בשחרית ובמנחה', 'רק בליל שבת', 'בפורים']),
        ('t_atah_chonantanu', 'באיזו ברכה בערבית של מוצאי שבת אומרים אתה חוננתנו?', 'be' + "'" + 'Eyzo braxA be' + "'" + 'arvIt Sel moca' + "'" + 'Ey SabAt omrIm atA xonantAnu?', 'או״ח רצ״ד א׳: בברכה הרביעית — חונן הדעת (שאם אין דעה הבדלה מניין).',
         'בברכת חונן הדעת', ['בברכת שומע תפילה', 'בברכת גבורות', 'בברכת רצה']),
        ('t_19_blessings', 'מדוע בתפילת שמונה עשרה של ימי חול יש היום תשע עשרה ברכות?', 'madU' + "'" + 'a bitfilAt SmonE esrE Sel yemEy xOl yES hayOm tSA esrE braxOt?', 'ברכות כ״ח ע״ב: שמואל הקטן תיקן את ברכת המינים ביבנה לפני רבן גמליאל.',
         'כי נוספה ברכת המינים ביבנה', ['כי הוסיפו את ההלל באמצע', 'כי קוראים פעמיים קריאת שמע', 'שבע ברכות']),
    ]
    for grp, text, sound, clue, ans, others in po_teen:
        register(ans, others)
        add('prayer_order', '3', grp, 'prayer_order', text, sound, clue, ans, others)

    # 2. SHABBAT_HAVDALAH (#78)
    sh_baby = [
        ('b_candles', 'מתי מדליקים נרות שבת?', 'matAy madlikIm nerOt SabAt?', 'נרות שבת מדליקים ביום שישי לפני שקיעת השמש.',
         'לפני כניסת שבת ביום שישי', ['במוצאי שבת אחרי צאת הכוכבים']),
        ('b_havdalah_when', 'מתי עושים הבדלה?', 'matAy osIm havdalA?', 'עושים הבדלה במוצאי שבת אחרי צאת הכוכבים.',
         'במוצאי שבת אחרי צאת הכוכבים', ['לפני כניסת שבת ביום שישי']),
        ('b_challot', 'מה מניחים מתחת לכיסוי החלות בשולחן שבת?', 'mA menixIm mitAxat lexisUy haxalOt beSulxAn SabAt?', 'מניחים שתי חלות שלמות ללחם משנה.',
         'שתי חלות שלמות', ['חלה אחת חתוכה']),
        ('b_kiddush_cup', 'במה מוזגים יין או מיץ ענבים לקידוש?', 'bamE mozgIm yAyin O mIc anavIm lekidUS?', 'מוזגים את היין לגביע הקידוש.',
         'גביע יין', ['בשמים']),
        ('b_tablecloth', 'איזו מפה פורסים לכבוד שולחן שבת?', 'Eyzo mapA porsIm lixvOd SulxAn SabAt?', 'פורסים מפה לבנה וחגיגית לכבוד שבת.',
         'מפה לבנה', ['נר הבדלה קלוע']),
        ('b_spices', 'מה מריחים בהבדלה במוצאי שבת?', 'mA merixIm bahavdalA bemoca' + "'" + 'Ey SabAt?', 'בהבדלה מברכים ומריחים בשמים.',
         'בשמים', ['גביע יין']),
        ('b_havdalah_candle', 'איזה נר מיוחד מדליקים להבדלה במוצאי שבת?', 'Eyze nEr meyuxAd madlikIm lahavdalA bemoca' + "'" + 'Ey SabAt?', 'בהבדלה מדליקים נר הבדלה קלוע בעל כמה פתילות.',
         'נר הבדלה קלוע', ['מפה לבנה']),
        ('b_song', 'איזה שיר מפורסם שרים לכבוד מלאכי השרת בליל שבת?', 'Eyze SIr mefursAm SarIm lixvOd mal' + "'" + 'axEy haSarEt belEyl SabAt?', 'בליל שבת שרים שלום עליכם לפני הקידוש.',
         'שלום עליכם', ['שבוע טוב']),
        ('b_greeting_shabbat', 'איך מברכים זה את זה בשבת?', 'Eyx mevarxIm zE Et zE beSabAt?', 'בשבת מברכים זה את זה שבת שלום.',
         'שבת שלום', ['שבוע טוב']),
        ('b_greeting_motzash', 'איך מברכים זה את זה במוצאי שבת?', 'Eyx mevarxIm zE Et zE bemoca' + "'" + 'Ey SabAt?', 'בצאת השבת מברכים שבוע טוב.',
         'שבוע טוב', ['שבת שלום']),
    ]
    for grp, text, sound, clue, ans, others in sh_baby:
        register(ans, others)
        add('shabbat_havdalah', '0', grp, 'shabbat_havdalah', text, sound, clue, ans, others)

    sh_little = [
        ('l_friday_order', 'מה הסדר הנכון בליל שבת?', 'mA hasEder hanaxOn belEyl SabAt?', 'מדליקים נרות לפני השבת, מקדשים על היין ואז נוטלים ידיים ומברכים המוציא.',
         'הדלקת נרות, קידוש והמוציא', ['הבדלה, קידוש והדלקת נרות', 'המוציא לפני קידוש']),
        ('l_two_challot', 'למה מניחים שתי חלות שלמות על שולחן שבת?', 'lAma menixIm StEy xalOt SlemOt al SulxAn SabAt?', 'שבת קי״ז ע״ב, או״ח רע״ד: זכר ללחם המשנה (המן הכפול שירד במדבר ביום שישי).',
         'כנגד המן הכפול במדבר', ['כי חלה אחת קטנה מדי', 'כדי להשאיר לחם ליום ראשון']),
        ('l_havdalah_order', 'מה סדר הברכות בהבדלה במוצאי שבת?', 'mA sEder habraxOt bahavdalA bemoca' + "'" + 'Ey SabAt?', 'סימן יבנ״ה (או״ח רצ״ו): יין, בשמים, נר והבדלה.',
         'יין, בשמים, נר והבדלה', ['נר, בשמים, יין והבדלה', 'בשמים, יין, הבדלה ונר']),
        ('l_flame_blessing', 'איזו ברכה מברכים על נר ההבדלה?', 'Eyzo braxA mevarxIm al nEr hahavdalA?', 'או״ח רצ״ח א׳: מברכים בורא מאורי האש.',
         'בורא מאורי האש', ['להדליק נר של שבת', 'בורא פרי הגפן']),
        ('l_wine_blessing', 'איזו ברכה מברכים על היין בקידוש ובהבדלה?', 'Eyzo braxA mevarxIm al hayAyin bakidUS uvahavdalA?', 'על היין או מיץ הענבים מברכים בורא פרי הגפן.',
         'בורא פרי הגפן', ['בורא מאורי האש', 'בורא מיני בשמים']),
        ('l_three_meals', 'כמה סעודות מצווה לאכול בשבת?', 'kAma se' + "'" + 'udOt micvA le' + "'" + 'exOl beSabAt?', 'או״ח רצ״א א׳: שלוש סעודות — בליל שבת, בשבת בבוקר וסעודה שלישית.',
         'שלוש סעודות', ['סעודה אחת בלבד', 'שתי סעודות בלבד']),
        ('l_candle_when', 'מתי מדליקים נרות שבת?', 'matAy madlikIm nerOt SabAt?', 'מדליקים נרות ביום שישי לפני כניסת השבת.',
         'לפני כניסת שבת ביום שישי', ['במוצאי שבת אחרי צאת הכוכבים', 'רק בליל שבת']),
        ('l_havdalah_candle', 'איזה נר עדיף להדליק להבדלה?', 'Eyze nEr adIf lehadlIk lahavdalA?', 'או״ח רצ״ח ב׳: עדיף אבוקה — נר קלוע שיש בו לפחות שתי פתילות.',
         'נר הבדלה קלוע', ['גביע יין', 'מפה לבנה']),
        ('l_spices_item', 'מה מריחים בהבדלה אחרי הברכה על היין?', 'mA merixIm bahavdalA axarEy habraxA al hayAyin?', 'לפי סדר יבנ״ה, אחרי היין מברכים ומריחים בשמים.',
         'בשמים', ['נר הבדלה קלוע', 'שתי חלות שלמות']),
        ('l_motzash_end', 'מתי מסתיימת השבת ומבדילים?', 'matAy mistayEmet haSabAt umavdilIm?', 'השבת יוצאת במוצאי שבת לאחר צאת שלושה כוכבים.',
         'במוצאי שבת אחרי צאת הכוכבים', ['לפני כניסת שבת ביום שישי', 'בבוקר']),
    ]
    for grp, text, sound, clue, ans, others in sh_little:
        register(ans, others)
        add('shabbat_havdalah', '1', grp, 'shabbat_havdalah', text, sound, clue, ans, others)

    sh_big = [
        ('g_yavneh', 'מה מסמלים ראשי התיבות יבנה בסדר ההבדלה?', 'mA mesamlIm raSEy hateyvOt yAvne besEder hahavdalA?', 'או״ח רצ״ו: יין, בשמים, נר, הבדלה.',
         'יין, בשמים, נר והבדלה', ['נר, בשמים, יין והבדלה', 'בשמים, יין, הבדלה ונר', 'יין, הבדלה, בשמים ונר']),
        ('g_cover_challah', 'מדוע מכסים את שתי החלות במפית בזמן הקידוש?', 'madU' + "'" + 'a mexasIm Et StEy haxalOt bemapIt bizmAn hakidUS?', 'או״ח רע״א ט׳: כדי שלא תראה הפת בושתה שמקדימים את ברכת היין לפניה (וגם זכר לטל שכיסה את המן).',
         'שלא תראה הפת בושתה שמקדימים היין', ['כדי שהחלות לא יתקררו', 'כי אסור לראות חלה בשבת', 'כדי לסמן את מקום המלח']),
        ('g_spices_reason', 'מדוע מריחים בשמים במוצאי שבת לפי חז״ל?', 'madU' + "'" + 'a merixIm bsamIm bemoca' + "'" + 'Ey SabAt lefI xazAl?', 'ביצה ל״ג ע״ב, או״ח רצ״ז א׳: כדי להשיב את הנפש המצטערת בצאת הנשמה היתרה של שבת.',
         'להשיב את הנפש בצאת הנשמה היתרה', ['כדי לבדוק שהבשמים טריים', 'במקום אכילת סעודה רביעית', 'כדי לכבות את נר ההבדלה']),
        ('g_three_meals_big', 'כמה סעודות חייב אדם לאכול בשבת על פי השולחן ערוך?', 'kAma se' + "'" + 'udOt xayAv adAm le' + "'" + 'exOl beSabAt al pI haSulxAn arUx?', 'או״ח רצ״א א׳: שלוש סעודות (נלמד משלוש הפעמים שכתוב היום בפרשת המן).',
         'שלוש סעודות', ['סעודה אחת בלבד', 'שתי סעודות בלבד', 'שבע סעודות']),
        ('g_flame_big', 'מה נוסח הברכה על נר ההבדלה?', 'mA nOsax habraxA al nEr hahavdalA?', 'או״ח רצ״ח א׳: בורא מאורי האש (בלשון רבים כי באש גוונים שונים).',
         'בורא מאורי האש', ['להדליק נר של שבת', 'בורא פרי הגפן', 'בורא מיני בשמים']),
        ('g_lechem_mishneh', 'מהו הטעם המרכזי להנחת שתי חלות שלמות בכל סעודת שבת?', 'mAhu hatA' + "'" + 'am hamerkazI lehanaxAt StEy xalOt SlemOt bexOl se' + "'" + 'udAt SabAt?', 'או״ח רע״ד א׳: זכר ללחם המשנה — המן הכפול שירד ביום השישי במדבר.',
         'כנגד המן הכפול במדבר', ['כי חלה אחת קטנה מדי', 'כדי להשאיר לחם ליום ראשון', 'כדי לסמן את מקום המלח']),
        ('g_before_havdalah', 'מה מותר לשתות במוצאי שבת לפני ששמעו הבדלה?', 'mA mutAr liStOt bemoca' + "'" + 'Ey SabAt lifnEy SeSam' + "'" + 'U havdalA?', 'או״ח רצ״ט א׳: מים בלבד מותרים לפני הבדלה, ואסור לאכול או לשתות משקאות אחרים.',
         'מים בלבד', ['כל מאכל שירצה', 'יין ועוגה לפני הבדלה', 'אפילו מים אסורים']),
        ('g_women_kiddush', 'מה דין חיוב נשים בקידוש של שבת לפי ההלכה?', 'mA dIn xiyUv naSIm bekidUS Sel SabAt lefI hahalaxA?', 'ברכות כ׳ ע״ב, או״ח רע״א ב׳: זכור ושמור בדיבור אחד נאמרו — נשים חייבות בקידוש מדאורייתא.',
         'נשים חייבות בקידוש מדאורייתא', ['נשים פטורות מקידוש לחלוטין', 'רק ילדים חייבים בקידוש', 'קידוש נוהג רק ביום טוב']),
        ('g_kiddush_order', 'מהו סדר המצוות בכניסת ליל שבת?', 'mAhu sEder hamicvOt bixnisAt lEyl SabAt?', 'מדליקים נרות לפני השבת, מקדשים על הכוס ואז נוטלים ידיים ללחם משנה.',
         'הדלקת נרות, קידוש והמוציא', ['הבדלה, קידוש והדלקת נרות', 'המוציא לפני קידוש', 'יין, בשמים, נר והבדלה']),
        ('g_motzash_when', 'מתי מותר להדליק אש ולעשות הבדלה במוצאי שבת?', 'matAy mutAr lehadlIk ES vela' + "'" + 'asOt havdalA bemoca' + "'" + 'Ey SabAt?', 'רק במוצאי שבת לאחר צאת הכוכבים וזמן יציאת השבת.',
         'במוצאי שבת אחרי צאת הכוכבים', ['לפני כניסת שבת ביום שישי', 'בצהריים ואחר הצהריים', 'בבוקר']),
    ]
    for grp, text, sound, clue, ans, others in sh_big:
        register(ans, others)
        add('shabbat_havdalah', '2', grp, 'shabbat_havdalah', text, sound, clue, ans, others)

    sh_teen = [
        ('t_candles_sephardi', 'מהו סדר הדלקת נרות שבת והברכה לפי מנהג ספרד?', 'mAhu sEder hadlakAt nerOt SabAt vehabraxA lefI minhAg sfarAd?', 'שו״ע או״ח רס״ג ה׳: במנהג ספרד מברכת קודם ואחר כך מדליקה (עובר לעשייתן).',
         'מברכת קודם ואחר כך מדליקה', ['מדליקה, מכסה עיניים ומברכת', 'מדליקה רק אחרי הקידוש', 'אינה מברכת כלל על הנרות']),
        ('t_candles_ashkenaz', 'מהו סדר הדלקת נרות שבת והברכה לפי מנהג אשכנז?', 'mAhu sEder hadlakAt nerOt SabAt vehabraxA lefI minhAg aSkenAz?', 'רמ״א או״ח רס״ג ה׳: במנהג אשכנז מדליקה, מכסה את העיניים כדי שלא ליהנות לפני הברכה, מברכת ומסירה את הידיים.',
         'מדליקה, מכסה עיניים ומברכת', ['מברכת קודם ואחר כך מדליקה', 'מדליקה רק אחרי הקידוש', 'אינה מברכת כלל על הנרות']),
        ('t_spices_sephardi', 'כיצד מברכים על הבשמים בהבדלה לפי מנהג ספרד?', 'keycAd mevarxIm al habsamIm bahavdalA lefI minhAg sfarAd?', 'שו״ע או״ח רצ״ז ד׳: במנהג ספרד מדייקים בין עצי בשמים, עשבי בשמים או מיני בשמים לפי סוג הצמח.',
         'עצי, עשבי או מיני בשמים לפי הצמח', ['בורא מיני בשמים על כל סוגי הבשמים', 'בורא פרי העץ על כל הבשמים', 'לא מברכים על בשמים כלל']),
        ('t_spices_ashkenaz', 'כיצד נוהגים רבים לברך על הבשמים בהבדלה לפי מנהג אשכנז?', 'keycAd nohagIm rabIm levarEx al habsamIm bahavdalA lefI minhAg aSkenAz?', 'רמ״א או״ח רצ״ז ד׳: במנהג אשכנז רבים מברכים בורא מיני בשמים על הכול כדי שלא לטעות.',
         'בורא מיני בשמים על כל סוגי הבשמים', ['עצי, עשבי או מיני בשמים לפי הצמח', 'בורא פרי העץ על כל הבשמים', 'לא מברכים על בשמים כלל']),
        ('t_yaknehaz', 'מהו סדר הברכות יקנהז כאשר יום טוב חל במוצאי שבת?', 'mAhu sEder habraxOt yaknehAz ka' + "'" + 'aSEr yOm tOv xAl bemoca' + "'" + 'Ey SabAt?', 'פסחים ק״ג ע״א, או״ח תע״ג א׳: יין, קידוש, נר, הבדלה, זמן (שהחיינו) — ובלי בשמים כי שמחת יום טוב משיבה הנפש.',
         'יין, קידוש, נר, הבדלה וזמן בלי בשמים', ['יין, בשמים, נר והבדלה בלבד', 'לא עושים הבדלה כלל', 'קידוש בלבד בלי נר']),
        ('t_forgot_atah', 'מי ששכח לומר אתה חוננתנו בתפילת ערבית של מוצאי שבת, מה דינו?', 'mI SeSaxAx lomAr atA xonantAnu bitfilAt arvIt Sel moca' + "'" + 'Ey SabAt, mA dinO?', 'שו״ע או״ח רצ״ד א׳: אינו חוזר על העמידה מפני שעתיד להבדיל על הכוס (אם לא אכל או עשה מלאכה קודם).',
         'אינו חוזר על העמידה כי מבדיל על הכוס', ['חייב לחזור מראש שמונה עשרה', 'אסור לו להבדיל על הכוס', 'מתפלל ערבית פעמיים']),
        ('t_before_havdalah_teen', 'מה מותר לאכול או לשתות במוצאי שבת לפני ההבדלה על הכוס?', 'mA mutAr le' + "'" + 'exOl O liStOt bemoca' + "'" + 'Ey SabAt lifnEy hahavdalA al hakOs?', 'או״ח רצ״ט א׳: מים בלבד מותרים לפני הבדלה.',
         'מים בלבד', ['כל מאכל שירצה', 'יין ועוגה לפני הבדלה', 'אפילו מים אסורים']),
        ('t_women_kiddush_teen', 'מהו מקור חיוב הנשים בקידוש ליל שבת?', 'mAhu mekOr xiyUv hanaSIm bekidUS lEyl SabAt?', 'ברכות כ׳ ע״ב, או״ח רע״א ב׳: כל שישנו בשמירה ישנו בזכירה — נשים חייבות בקידוש מדאורייתא.',
         'נשים חייבות בקידוש מדאורייתא', ['נשים פטורות מקידוש לחלוטין', 'רק ילדים חייבים בקידוש', 'קידוש נוהג רק ביום טוב']),
        ('t_cover_reason_teen', 'מדוע נוהגים לכסות את החלות במפה בשעת הקידוש?', 'madU' + "'" + 'a nohagIm lexasOt Et haxalOt bemapA biS' + "'" + 'At hakidUS?', 'או״ח רע״א ט׳: שלא תראה הפת בושתה שמקדימים לה את ברכת היין.',
         'שלא תראה הפת בושתה שמקדימים היין', ['כדי שהחלות לא יתקררו', 'כי אסור לראות חלה בשבת', 'כדי לסמן את מקום המלח']),
        ('t_spices_reason_teen', 'מה הטעם העמוק לברכת הבשמים בהבדלה על פי הגמרא במסכת ביצה?', 'mA hatA' + "'" + 'am ha' + "'" + 'amOk levirkAt habsamIm bahavdalA al pI hagmarA bemasExet beycA?', 'ביצה ל״ג ע״ב: להשיב את הנפש בצאת הנשמה היתרה שבאה בשבת.',
         'להשיב את הנפש בצאת הנשמה היתרה', ['כדי לבדוק שהבשמים טריים', 'במקום אכילת סעודה רביעית', 'כדי לכבות את נר ההבדלה']),
    ]
    for grp, text, sound, clue, ans, others in sh_teen:
        register(ans, others)
        add('shabbat_havdalah', '3', grp, 'shabbat_havdalah', text, sound, clue, ans, others)

    # 3. SHABBAT_MELACHOT (#84) — משנה שבת ז' ב', שו"ע או"ח ש"א–שמ"ט
    sm_little = [
        ('l_book', 'קריאת ספר סיפורים בשבת', 'kri' + "'" + 'At sEfer sipurIm beSabAt', 'קריאת ספרים ולימוד תורה מותרים ומענגים את השבת.',
         'מותר בשבת', ['אסור בשבת', 'מותר רק בחג']),
        ('l_puzzle', 'משחק פאזל או קלפים בבית בשבת', 'misxAk pAzel O klafIm babAyit beSabAt', 'משחקי שולחן שאינם כרוכים בכתיבה או חשמל מותרים לילדים בשבת.',
         'מותר בשבת', ['אסור בשבת', 'מותר רק בחג']),
        ('l_songs', 'שירת זמירות שבת ליד השולחן', 'SirAt zmirOt SabAt leyAd haSulxAn', 'שירת זמירות היא חלק מעונג שבת ומותרת בשבת.',
         'מותר בשבת', ['אסור בשבת', 'מותר רק בחג']),
        ('l_bow_tie', 'קשירת שרוכי נעליים בקשר פרפר רגיל', 'kSirAt sroxEy na' + "'" + 'alAyim bekESer parpAr ragIl', 'עניבה רגילה שאינה קשר של קיימא מותרת בשבת (או״ח שי״ז).',
         'מותר בשבת', ['אסור בשבת', 'מותר רק בחג']),
        ('l_walk', 'טיול רגלי בגינה בתוך עירוב בשבת', 'tiyUl raglI baginA betOx erUv beSabAt', 'הליכה נעימה בגינה בשבת מותרת.',
         'מותר בשבת', ['אסור בשבת', 'מותר רק בחג']),
        ('l_draw', 'ציור בצבעים וכתיבה בעיפרון בשבת', 'ciyUr bicva' + "'" + 'Im uxtivA be' + "'" + 'iparOn beSabAt', 'ציור וכתיבה אסורים בשבת משום מלאכת כותב (או״ח ש״מ).',
         'אסור בשבת', ['מותר בשבת', 'מותר רק בחג']),
        ('l_scissors', 'גזירת נייר במספריים בשבת', 'gzirAt neyAr bemisparAyim beSabAt', 'גזירת נייר במספריים אסורה בשבת (מלאכת מחתך וקורע).',
         'אסור בשבת', ['מותר בשבת', 'מותר רק בחג']),
        ('l_pick_flower', 'קטיפת פרח או פרי מהעץ בשבת', 'ktifAt pErax O prI meha' + "'" + 'Ec beSabAt', 'קטיפת צמחים ופרחים אסורה בשבת משום מלאכת קוצר (או״ח של״ו).',
         'אסור בשבת', ['מותר בשבת', 'מותר רק בחג']),
        ('l_light_switch', 'הדלקת אור או אש בשבת', 'hadlakAt Or O ES beSabAt', 'הדלקת אש וחשמל אסורות בשבת (מלאכת מבעיר).',
         'אסור בשבת', ['מותר בשבת', 'מותר רק בחג']),
        ('l_car', 'נסיעה ברכב בשבת', 'nesi' + "'" + 'A berExev beSabAt', 'נסיעה ברכב כרוכה בהבערה ובמלאכות רבות ואסורה בשבת.',
         'אסור בשבת', ['מותר בשבת', 'מותר רק בחג']),
        ('l_cook', 'בישול סיר על הכיריים בשבת', 'biSUl sIr al hakirAyim beSabAt', 'בישול על האש אסור בשבת משום מלאכת מבשל (או״ח שי״ח).',
         'אסור בשבת', ['מותר בשבת', 'מותר רק בחג']),
    ]
    for grp, text, sound, clue, ans, others in sm_little:
        register(ans, others)
        add('shabbat_melachot', '1', grp, 'shabbat_melachot', text, sound, clue, ans, others)

    sm_big = [
        ('g_kotzer', 'קטיפת פרח או פרי מהעץ בשבת קשורה לאיזו אב מלאכה?', 'ktifAt pErax O prI meha' + "'" + 'Ec beSabAt kSurA le' + "'" + 'Eyzo Av melaxA?', 'ניתוק צמח ממקום גידולו היא מלאכת קוצר (או״ח של״ו).',
         'קוצר', ['תופר', 'כותב', 'מבשל']),
        ('g_tofer', 'הדבקת שני דפי נייר זה לזה בדבק בשבת קשורה לאיזו מלאכה?', 'hadbakAt SnEy dapEy neyAr zE lazE bedEvek beSabAt kSurA le' + "'" + 'Eyzo melaxA?', 'חיבור קבוע של שני חומרים הוא תולדת מלאכת תופר (או״ח ש״מ י״ד).',
         'תופר', ['קוצר', 'מלבן', 'מכבה']),
        ('g_kotev', 'כתיבת אותיות או ציור בעט בשבת קשורים לאיזו מלאכה?', 'ktivAt otiyOt O ciyUr be' + "'" + 'Et beSabAt kSurIm le' + "'" + 'Eyzo melaxA?', 'כתיבה וציור הם מלאכת כותב (או״ח ש״מ).',
         'כותב', ['קושר', 'מלבן', 'קוצר']),
        ('g_melaben', 'סחיטת מטלית בד ספוגה במים בשבת קשורה לאיזו מלאכה?', 'sxitAt matlIt bAd sfugA bemAyim beSabAt kSurA le' + "'" + 'Eyzo melaxA?', 'סחיטת בד רטוב היא תולדת מלאכת מלבן — כיבוס (או״ח ש״ב).',
         'מלבן', ['תופר', 'כותב', 'מבשל']),
        ('g_mevashel', 'בישול אוכל בסיר על האש בשבת הוא איזו מלאכה?', 'biSUl Oxel besIr al ha' + "'" + 'ES beSabAt hU Eyzo melaxA?', 'חימום אוכל חי עד בישול הוא מלאכת מבשל (אופה) (או״ח שי״ח).',
         'מבשל', ['קוצר', 'תופר', 'מכבה']),
        ('g_mechabeh', 'כיבוי נר דולק בשבת הוא איזו מלאכה?', 'kibUy nEr dolEk beSabAt hU Eyzo melaxA?', 'כיבוי אש הוא מלאכת מכבה (ובפיקוח נפש כמובן מצילים חיים).',
         'מכבה', ['מבשל', 'קושר', 'כותב']),
        ('g_borer', 'מהם שלושת התנאים המוסכמים להתרת ברירת מאכל בשבת?', 'mahEm SlOSet hatna' + "'" + 'Im hamuskamIm lehatarAt brirAt ma' + "'" + 'axAl beSabAt?', 'שו״ע או״ח שי״ט א׳: בוררים אוכל מתוך פסולת, ביד (ולא בכלי מיוחד), ולאלתר סמוך לסעודה.',
         'אוכל מתוך פסולת, ביד ולאלתר', ['פסולת מתוך אוכל במסננת', 'בוררים בבוקר עבור הערב', 'מותר לברור בכל כלי']),
        ('g_muktzeh_stone', 'אבן, מטבע כסף או טלפון סלולרי, מה דינם בטלטול בשבת?', 'Even, matbE' + "'" + 'a kEsef O tElefon selulAri, mA dinAm betiltUl beSabAt?', 'או״ח ש״ח: אבנים, כסף וטלפון הם מוקצה ואסורים בטלטול בשבת.',
         'מוקצה ואסור בטלטול', ['מותר בטלטול בשבת', 'קוצר', 'מבשל']),
        ('g_muktzeh_book', 'ספר קריאה, צלחת אוכל ומשחק ילדים, מה דינם בטלטול בשבת?', 'sEfer kri' + "'" + 'A, calAxat Oxel umisxAk yeladIm, mA dinAm betiltUl beSabAt?', 'כלים שמלאכתם להיתר בשבת מותרים בטלטול.',
         'מותר בטלטול בשבת', ['מוקצה ואסור בטלטול', 'אסור בשבת', 'מותר רק בחג']),
        ('g_mishkan_source', 'מהיכן נלמדות שלושים ותשע אבות מלאכה של שבת?', 'meheyxAn nilmadOt SloSIm vetESa avOt melaxA Sel SabAt?', 'שבת מ״ט ע״ב: כל שלושים ותשע המלאכות נלמדות מהמלאכות שנעשו בבניית המשכן.',
         'מלאכות בניית המשכן', ['מלאכות המטבח המודרני', 'מלאכות החגים בלבד', 'מלאכות חול המועד']),
    ]
    for grp, text, sound, clue, ans, others in sm_big:
        register(ans, others)
        add('shabbat_melachot', '2', grp, 'shabbat_melachot', text, sound, clue, ans, others)

    sm_teen = [
        ('t_fam_bread', 'זורע, חורש, קוצר, דש, טוחן, לש ואופה שייכים לאיזו מארבע משפחות המשכן?', 'zorE' + "'" + 'a, xorES, kocEr, dAS, toxEn, lAS ve' + "'" + 'ofE SayaxIm le' + "'" + 'Eyzo me' + "'" + 'arbA miSpaxOt hamiSkAn?', 'משנה שבת ז׳ ב׳: אחת עשרה המלאכות הראשונות הן סידור הפת (לצביעת יריעות המשכן ולחם הפנים).',
         'סידור הפת', ['סידור הבגד', 'עורות וכתיבה', 'בניין, אש והוצאה']),
        ('t_fam_cloth', 'גוזז, מלבן, טווה, אורג, קושר, תופר וקורע שייכים לאיזו משפחת מלאכות?', 'gozEz, melabEn, tovE, orEg, koSEr, tofEr vekorE' + "'" + 'a SayaxIm le' + "'" + 'Eyzo miSpAxat melaxOt?', 'משנה שבת ז׳ ב׳: שלוש עשרה מלאכות סידור הבגד (הכנת יריעות המשכן).',
         'סידור הבגד', ['סידור הפת', 'עורות וכתיבה', 'בניין, אש והוצאה']),
        ('t_fam_leather', 'צד, שוחט, מעבד, משרטט, כותב ומוחק שייכים לאיזו משפחת מלאכות?', 'cAd, SoxEt, me' + "'" + 'abEd, mesartEt, kotEv umoxEk SayaxIm le' + "'" + 'Eyzo miSpAxat melaxOt?', 'משנה שבת ז׳ ב׳: תשע מלאכות עורות וכתיבה (הכנת עורות התחש וסימון קרשי המשכן).',
         'עורות וכתיבה', ['סידור הפת', 'סידור הבגד', 'בניין, אש והוצאה']),
        ('t_fam_build', 'בונה, סותר, מכבה, מבעיר, מכה בפטיש והוצאה מרשות לרשות שייכים לאיזו משפחה?', 'bonE, sotEr, mexabE, mav' + "'" + 'Ir, makE bapatIS vehoca' + "'" + 'A mireSUt lireSUt SayaxIm le' + "'" + 'Eyzo miSpaxA?', 'משנה שבת ז׳ ב׳: שש המלאכות האחרונות הן בניין, אש והוצאה.',
         'בניין, אש והוצאה', ['סידור הפת', 'סידור הבגד', 'עורות וכתיבה']),
        ('t_muktzeh_kli', 'פטיש או מספריים שמיועדים למלאכה אסורה, אך מותר להזיזם לצורך גופם ומקומם, איזה סוג מוקצה הם?', 'patIS O misparAyim Semeyu' + "'" + 'adIm limlaxA asurA, Ax mutAr lehazizAm lecOrex gufAm umkomAm, Eyze sUg mukcE hEm?', 'או״ח ש״ח ג׳: כלי שמלאכתו לאיסור מותר בטלטול לצורך גופו (למשל פיצוח אגוזים) או לצורך מקומו.',
         'כלי שמלאכתו לאיסור', ['מוקצה מחמת גופו', 'מוקצה מחמת חסרון כיס', 'בסיס לדבר האסור']),
        ('t_muktzeh_gufo', 'אבן, ענף עץ או חול שאינם כלי ואינם ראויים לשום שימוש בשבת, איזה סוג מוקצה הם?', 'Even, anAf Ec O xOl Se' + "'" + 'eynAm klI ve' + "'" + 'eynAm re' + "'" + 'uyIm leSUm SimUS beSabAt, Eyze sUg mukcE hEm?', 'או״ח ש״ח: דברים שאינם כלי ואינם מאכל הם מוקצה מחמת גופו.',
         'מוקצה מחמת גופו', ['כלי שמלאכתו לאיסור', 'מוקצה מחמת חסרון כיס', 'בסיס לדבר האסור']),
        ('t_muktzeh_kis', 'כלי מקצועי יקר ועדין שבעליו מקפיד שלא ישתמשו בו לשום שימוש אחר, איזה סוג מוקצה הוא?', 'klI mikco' + "'" + 'I yakAr ve' + "'" + 'adIn Sebe' + "'" + 'alAv makpId SelO yiStamSU bO leSUm SimUS axEr, Eyze sUg mukcE hU?', 'או״ח ש״ח א׳: כלי שמקפידים עליו משום יוקרו הוא מוקצה מחמת חסרון כיס ואסור אפילו לצורך גופו.',
         'מוקצה מחמת חסרון כיס', ['כלי שמלאכתו לאיסור', 'מוקצה מחמת גופו', 'בסיס לדבר האסור']),
        ('t_muktzeh_basis', 'מגש שעליו הונחו נרות השבת בכניסת השבת מתוך כוונה שיישארו עליו, כיצד הוא מוגדר?', 'magAS Se' + "'" + 'alAv hunxU nerOt haSabAt bixnisAt haSabAt mitOx kavanA SeyiSa' + "'" + 'arU alAv, keycAd hU mugdAr?', 'או״ח ש״ט ד׳: מגש שנעשה מעמד למוקצה בבין השמשות נעשה בסיס לדבר האסור.',
         'בסיס לדבר האסור', ['כלי שמלאכתו לאיסור', 'מוקצה מחמת גופו', 'מוקצה מחמת חסרון כיס']),
        ('t_kli_rishon', 'איזה כלי מבשל מאכלים בשבת כל עוד חומו בדרגת יד סולדת בו?', 'Eyze klI mevaSEl ma' + "'" + 'axalIm beSabAt kOl Od xumO bedargAt yAd solEdet bO?', 'או״ח שי״ח ט׳: כלי ראשון (הסיר שעמד על האש) מבשל כל עוד היד סולדת בו, אפילו כשהוסר מהאש.',
         'כלי ראשון שהיד סולדת בו', ['כלי שני שאינו מבשל ברוב המאכלים', 'כלי שלישי קר', 'כוס מים קרים']),
        ('t_av_toladah', 'מהו ההבדל ההלכתי ברמת האיסור בין אב מלאכה לבין תולדה שלה בשבת?', 'mAhu hahevdEl hahilxatI beramAt ha' + "'" + 'isUr bEyn Av melaxA levEyn toladA SelA beSabAt?', 'שבת צ״ו ע״ב: הן אב מלאכה והן תולדה שלה אסורות בשבת מן התורה (מדאורייתא).',
         'שתיהן אסורות מדאורייתא', ['תולדה מותרת לכתחילה', 'רק אב מלאכה אסור', 'אין הבדל בין שבת ליום חול']),
    ]
    for grp, text, sound, clue, ans, others in sm_teen:
        register(ans, others)
        add('shabbat_melachot', '3', grp, 'shabbat_melachot', text, sound, clue, ans, others)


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
    shabbat_and_prayer(previews)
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
