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


def daily_safety(previews):
    choice_ipa = {
        # RECYCLING (#64)
        'פח ירוק': 'pAx yarOk',
        'פח כחול': 'pAx kaxOl',
        'פח כתום': 'pAx katOm',
        'פח סגול': 'pAx sagOl',
        'ערימת גזם': 'aremAt gEzem',
        'תיבת גניזה': 'teyvAt gnizA',
        'החזרה לפיקדון או מיחזורית': 'haxzarA lepikadOn O mixzurIt',
        'פח ירוק ולא סגול': 'pAx yarOk velO sagOl',
        'מתקן איסוף סוללות ופסולת אלקטרונית': 'mitkAn isUf solelOt ufsOlet elektrOnit',
        'קרטוניה': 'kartoniyA',
        'מתקן איסוף תרופות בבית מרקחת': 'mitkAn isUf trufOt bevEyt mirkAxat',
        'בקבוק סגור לפח הירוק ולא לכיור': 'bakbUk sagUr lapAx hayarOk velO lakiyOr',
        'פח ירוק ולא לאסלה': 'pAx yarOk velO la' + "'" + 'aslA',
        'לשפוך ישר לכיור': 'liSpOx yaSAr lakiyOr',
        'לזרוק לאסלה': 'lizrOk la' + "'" + 'aslA',
        # ROAD_SAFETY (#66)
        'עוצרים ומחכים': 'ocrIm umexakIm',
        'חוצים בזהירות': 'xocIm bizhirUt',
        'על המדרכה': 'al hamidraxA',
        'על הכביש': 'al hakvIS',
        'במעבר חציה': 'bema' + "'" + 'avAr xacayA',
        'בין מכוניות חונות': 'bEyn mexoniyOt xonOt',
        'עוצרים לגמרי': 'ocrIm legamrEy',
        'ממשיכים לרוץ': 'mamSixIm larUc',
        'חוגרים חגורת בטיחות': 'xogrIm xagorAt betixUt',
        'עומדים במושב האחורי': 'omdIm bamoSAv ha' + "'" + 'axorI',
        'חובשים קסדה': 'xovSIm kasdA',
        'רוכבים בלי ידיים': 'roxvIm blI yadAyim',
        'בגינה ולא בכביש': 'baginA velO bakvIS',
        'באמצע הכביש': 'be' + "'" + 'Emca hakvIS',
        'שומרים מרחק בטוח': 'SomrIm merxAk batUax',
        'רצים מאחורי האוטובוס': 'racIm me' + "'" + 'axorEy ha' + "'" + 'otobUs',
        'נותנים יד למבוגר': 'notnIm yAd lamevugAr',
        'רצים לבד קדימה': 'racIm levAd kadIma',
        'עצור ותן זכות קדימה': 'acOr vetEn zxUt kdimA',
        'מעבר חציה להולכי רגל': 'ma' + "'" + 'avAr xacayA leholxEy rEgel',
        'זהירות, ילדים חוצים': 'zehirUt, yeladIm xocIm',
        'שביל לאופניים בלבד': 'SvIl le' + "'" + 'ofanAyim bilvAd',
        'אין כניסה': 'Eyn knisA',
        'עוצרים, מסתכלים שמאלה ימינה ושמאלה וחוצים': 'ocrIm, mistaklIm smOla yemIna usmOla vexocIm',
        'אזהרה על רמזור קרוב': 'azharA al ramzOr karOv',
        'בודקים שהמכוניות עצרו ואז חוצים': 'bodkIm SehamexoniyOt acrU ve' + "'" + 'Az xocIm',
        'חוצים מיד בלי להסתכל': 'xocIm miyAd blI lehistakEl',
        'תמיד חגורים כל הנסיעה': 'tamId xagurIm kOl hanesi' + "'" + 'A',
        'חוגרים רק בנסיעה ארוכה': 'xogrIm rAk binesi' + "'" + 'A arukA',
        'ממתינים שהאוטובוס ייסע לפני שחוצים': 'mamtinIm Seha' + "'" + 'otobUs yisA lifnEy SexocIm',
        'חוצים מיד לפני האוטובוס': 'xocIm miyAd lifnEy ha' + "'" + 'otobUs',
        'לובשים בגד בהיר או מחזיר אור': 'lovSIm bEged bahIr O maxzIr Or',
        'לובשים רק בגדים כהים': 'lovSIm rAk bgadIm kehIm',
        'תמרור אזהרה': 'tamrUr azharA',
        'תמרור איסור או הגבלה': 'tamrUr isUr O hagbalA',
        'תמרור הוריה וחובה': 'tamrUr horayA vexovA',
        'תמרור מודיעין והדרכה': 'tamrUr modi' + "'" + 'In vehadraxA',
        'תן זכות קדימה': 'tEn zxUt kdimA',
        'יורדים מהאופניים ומוליכים אותם ביד': 'yordIm meha' + "'" + 'ofanAyim umolixIm otAm beyAd',
        'רוכבים מהר במעבר החציה': 'roxvIm mahEr bema' + "'" + 'avAr haxacayA',
        'פנסים ומחזירי אור תקינים': 'panasIm umaxzirEy Or tkinIm',
        'מוסיקה חזקה באוזניות': 'mUzika xazakA ba' + "'" + 'ozniyOt',
        'עצירה מוחלטת גם אם הדרך פנויה': 'acirA muxlEtet gAm Im hadErex pnuyA',
        'אין חניה': 'Eyn xanayA',
        'אין עצירה ואין חניה': 'Eyn acirA ve' + "'" + 'Eyn xanayA',
        'דרך ללא מוצא': 'dErex lelO mocA',
        'תן זכות קדימה לרכב שכבר במעגל': 'tEn zxUt kdimA lerExev SekvAr bama' + "'" + 'agAl',
        'חובה להאט ולאפשר להולך הרגל לחצות': 'xovA leha' + "'" + 'Et ule' + "'" + 'afSEr leholEx harEgel laxcOt',
        'נגד כיוון השעון': 'nEged kivUn haSa' + "'" + 'On',
        'עם כיוון השעון': 'Im kivUn haSa' + "'" + 'On',
        'הולכים בשול השמאלי מול התנועה': 'holxIm baSUl hasmalI mUl hatnu' + "'" + 'A',
        'הולכים בשול הימני עם גב לתנועה': 'holxIm baSUl hayemanI Im gAv latnu' + "'" + 'A',
        'אסור ומסוכן כי פוגע בערנות': 'asUr umesukAn kI pogE' + "'" + 'a ba' + "'" + 'eranUt',
        'מותר אם הולכים לאט': 'mutAr Im holxIm le' + "'" + 'At',
        'אסור לעצור ואסור לחנות': 'asUr la' + "'" + 'acOr ve' + "'" + 'asUr laxnOt',
        'חניה חופשית לכולם': 'xanayA xofSIt lexulAm',
        'גיל תשע': 'gIl tESa',
        'גיל ארבע': 'gIl arbA',
        'גיל חמש': 'gIl xamES',
        'גיל שלוש': 'gIl SalOS',
        # EMERGENCY (#69)
        'משטרה 100': 'miStarA me' + "'" + 'A',
        'מגן דוד אדום 101': 'magEn davId adOm me' + "'" + 'ave' + "'" + 'axAt',
        'כבאות והצלה 102': 'kaba' + "'" + 'Ut vehacalA me' + "'" + 'auStAyim',
        'חברת החשמל 103': 'xevrAt haxaSmAl me' + "'" + 'aveSalOS',
        'פיקוד העורף 104': 'pikUd ha' + "'" + 'Oref me' + "'" + 'ave' + "'" + 'arbA',
        'מוקד עירוני 106': 'mokEd ironI me' + "'" + 'aveSES',
        'איחוד הצלה 1221': 'ixUd hacalA axatStayimStayimaxAt',
        'מספר החירום הבינלאומי 112': 'mispAr haxerUm habeynle' + "'" + 'umI axataxatStAyim',
        'רק במקרה חירום אמיתי': 'rAk bemikrE xerUm amitI',
        'כשמשעמם בבית': 'kSemeSa' + "'" + 'amEm babAyit',
        'כדי לבדוק שהטלפון עובד': 'kedEy livdOk SehatElefon ovEd',
        'הולכים ברוגע למרחב המוגן': 'holxIm berOga lamerxAv hamugAn',
        'עולים מהר במעלית': 'olIm mahEr bama' + "'" + 'alIt',
        'רצים החוצה להסתכל בשמים': 'racIm haxUca lehistakEl baSamAyim',
        'לא עולים במעלית': 'lO olIm bama' + "'" + 'alIt',
        'מתרחקים ומזעיקים מבוגר או משטרה': 'mitraxakIm umaz' + "'" + 'ikIm mevugAr O miStarA',
        'מרימים אותו לשמור למזכרת': 'merimIm otO liSmOr lemazkEret',
        'מצטלמים קרוב אליו': 'mictalmIm karOv elAv',
        'כתובת מדויקת, מה קרה ונשארים על הקו': 'ktOvet meduyEket, mA karA veniS' + "'" + 'arIm al hakAv',
        'מנתקים מיד אחרי המילה הראשונה': 'menatkIm miyAd axarEy hamilA hariSonA',
        'לא אומרים היכן נמצאים': 'lO omrIm heyxAn nimca' + "'" + 'Im',
        'פונים להורה או למורה': 'ponIm lehorE O lamorE',
        'ממד או מקלט, אחר כך חדר מדרגות פנימי': 'mamAd O miklAt, axAr kAx xEder madregOt pnimI',
        'מעלית הבניין': 'ma' + "'" + 'alIt habinyAn',
        'מרפסת פתוחה': 'mirpEset ptuxA',
        'עשר דקות': 'Eser dakOt',
        'שנייה אחת': 'SniyA axAt',
        'שלוש שעות': 'SalOS Sa' + "'" + 'Ot',
        'דקה אחת בלבד': 'dakA axAt bilvAd',
        'שוכבים על הקרקע ומגנים על הראש בידיים': 'SoxvIm al hakarkA umeginIm al harOS bayadAyim',
        'עומדים ליד קיר זכוכית': 'omdIm leyAd kIr zxuxIt',
        'רצים אל מתחת לעץ גבוה': 'racIm El mitAxat le' + "'" + 'Ec gavO' + "'" + 'a',
        'יוצאים לשטח פתוח או נכנסים לממד עם דלת פתוחה': 'yoc' + "'" + 'Im leSEtax patUax O nixnasIm lemamAd Im dElet ptuxA',
        'נועלים את דלת הממד': 'no' + "'" + 'alIm Et dElet hamamAd',
        'נכנסים למעלית': 'nixnasIm lama' + "'" + 'alIt',
        'עומדים מתחת למדפים כבדים': 'omdIm mitAxat lemadefIm kvedIm',
        'ברעידת אדמה עדיף שטח פתוח ובממד דלת פתוחה': 'bir' + "'" + 'idAt adamA adIf SEtax patUax uvemamAd dElet ptuxA',
        'בטילים ובאדמה ההנחיות זהות לחלוטין': 'betilIm uva' + "'" + 'adamA hahanxayOt zehOt laxalutIn',
        'ברעידת אדמה נועלים את דלת הממד': 'bir' + "'" + 'idAt adamA no' + "'" + 'alIm Et dElet hamamAd',
        'בטילים יוצאים תמיד לשטח פתוח': 'betilIm yoc' + "'" + 'Im tamId leSEtax patUax',
        'סוגרים גז, פותחים חלונות ויוצאים בלי להדליק חשמל': 'sogrIm gAz, potxIm xalonOt veyoc' + "'" + 'Im blI lehadlIk xaSmAl',
        'מדליקים את האור לבדוק מאיפה הריח': 'madlikIm Et ha' + "'" + 'Or livdOk me' + "'" + 'eyfO harE' + "'" + 'ax',
        'סוגרים את כל החלונות ונשארים בחדר': 'sogrIm Et kOl haxalonOt veniS' + "'" + 'arIm baxEder',
        'מדליקים גפרור לבדיקה': 'madlikIm gafrUr livdikA',
        'יוצאים מיד למקום בטוח ומחייגים 102': 'yoc' + "'" + 'Im miyAd lemakOm batUax umexaygIm me' + "'" + 'auStAyim',
        'מתחבאים בארון בתוך הבית': 'mitxab' + "'" + 'Im ba' + "'" + 'arOn betOx habAyit',
        'אוספים קודם את כל הצעצועים': 'osfIm kOdem Et kOl haca' + "'" + 'acu' + "'" + 'Im',
        'יורדים במעלית הבניין': 'yordIm bema' + "'" + 'alIt habinyAn',
    }

    def register(ans, others):
        for c in (ans, *others):
            assert c in choice_ipa, f'Missing IPA for choice: {c}'
            previews[c] = choice_ipa[c]

    # 1. RECYCLING (#64) — הנחיות המשרד להגנת הסביבה / תמיר בישראל + כבוד הגניזה
    rc_baby = [
        ('b_banana', 'קליפת בננה', 'klipAt banAna', 'שאריות אוכל וקליפות נזרקות לפח הירוק.', 'פח ירוק', ['פח כחול']),
        ('b_leftovers', 'שאריות אוכל', 'Se' + "'" + 'eriyOt Oxel', 'שאריות מזון שייכות לפח הירוק.', 'פח ירוק', ['פח כתום']),
        ('b_wipe', 'מגבון משומש', 'magvOn meSumAS', 'מגבונים נזרקים תמיד לפח הירוק.', 'פח ירוק', ['פח כחול']),
        ('b_egg', 'קליפת ביצה', 'klipAt beycA', 'קליפות ביצים הולכות לפח הירוק.', 'פח ירוק', ['פח כתום']),
        ('b_drawing', 'דף ציור ישן', 'dAf ciyUr yaSAn', 'דפי נייר נקיים נזרקים לפח הכחול.', 'פח כחול', ['פח ירוק']),
        ('b_newspaper', 'עיתון יומי', 'itOn yomI', 'עיתונים הולכים למיחזור נייר בפח הכחול.', 'פח כחול', ['פח ירוק']),
        ('b_notebook', 'מחברת ישנה', 'maxbEret yeSanA', 'מחברות נייר שייכות לפח הכחול.', 'פח כחול', ['פח ירוק']),
        ('b_yogurt', 'גביע יוגורט ריק', 'gavI' + "'" + 'a yOgurt rEk', 'אריזות פלסטיק כמו גביע יוגורט הולכות לפח הכתום.', 'פח כתום', ['פח ירוק']),
        ('b_snack', 'שקית חטיף ריקה', 'sakIt xatIf rekA', 'שקיות חטיפים הן אריזות והולכות לפח הכתום.', 'פח כתום', ['פח כחול']),
        ('b_cucumber', 'קליפת מלפפון', 'klipAt melafefOn', 'קליפות ירקות הולכות לפח הירוק.', 'פח ירוק', ['פח כחול']),
    ]
    for grp, text, sound, clue, ans, others in rc_baby:
        register(ans, others)
        add('recycling', '0', grp, 'recycling', text, sound, clue, ans, others)

    rc_little = [
        ('l_yogurt', 'גביע יוגורט ריק', 'gavI' + "'" + 'a yOgurt rEk', 'הפח הכתום מיועד לאריזות פלסטיק, מתכת וקרטוני משקה.', 'פח כתום', ['פח כחול', 'פח סגול']),
        ('l_snack', 'שקית חטיף ריקה', 'sakIt xatIf rekA', 'שקיות ניילון וחטיפים הולכות לפח הכתום (אריזות).', 'פח כתום', ['פח כחול', 'פח ירוק']),
        ('l_can', 'קופסת שימורים ריקה', 'kufsAt SimurIm rekA', 'אריזות מתכת כמו קופסאות שימורים הולכות לפח הכתום.', 'פח כתום', ['פח סגול', 'פח כחול']),
        ('l_milk', 'קרטון חלב ריק', 'kartOn xalAv rEk', 'קרטוני משקה מרובדים (חלב ומיץ) הולכים לפח הכתום.', 'פח כתום', ['פח כחול', 'פח סגול']),
        ('l_news', 'עיתון יומי נקי', 'itOn yomI nakI', 'הפח הכחול מיועד לנייר וקרטון דק ונקי.', 'פח כחול', ['פח כתום', 'פח סגול']),
        ('l_cereal', 'קרטון דגני בוקר נקי', 'kartOn dganEy bOker nakI', 'אריזות קרטון דק ונקי הולכות לפח הכחול.', 'פח כחול', ['פח סגול', 'פח ירוק']),
        ('l_jam', 'צנצנת ריבה מזכוכית', 'cincEnet ribA mizxuxIt', 'הפח הסגול מיועד לאריזות זכוכית כמו צנצנות.', 'פח סגול', ['פח כתום', 'פח כחול']),
        ('l_oil_bottle', 'בקבוק שמן זית מזכוכית', 'bakbUk SEmen zAyit mizxuxIt', 'בקבוקי זכוכית ללא פיקדון הולכים לפח הסגול.', 'פח סגול', ['פח כחול', 'פח ירוק']),
        ('l_watermelon', 'קליפת אבטיח ושאריות אוכל', 'klipAt avatI' + "'" + 'ax uSe' + "'" + 'eriyOt Oxel', 'שאריות מזון נזרקות לפח הירוק (פסולת כללית).', 'פח ירוק', ['פח כתום', 'פח כחול']),
        ('l_wipe', 'מגבון לח משומש', 'magvOn lAx meSumAS', 'מגבונים נזרקים לפח הירוק בלבד.', 'פח ירוק', ['פח כחול', 'פח כתום']),
        ('l_branches', 'ענפים ועלים גזומים מהגינה', 'anafIm ve' + "'" + 'alIm gzumIm mehaginA', 'ענפים ועלים מהגינה מניחים בערימת גזם בימי האיסוף.', 'ערימת גזם', ['פח כתום', 'פח סגול']),
        ('l_notebook', 'מחברת נייר ישנה', 'maxbEret neyAr yeSanA', 'מחברות וניירות רגילים נזרקים לפח הכחול.', 'פח כחול', ['פח ירוק', 'ערימת גזם']),
    ]
    for grp, text, sound, clue, ans, others in rc_little:
        register(ans, others)
        add('recycling', '1', grp, 'recycling', text, sound, clue, ans, others)

    rc_big = [
        ('g_milk_carton', 'לאיזה פח נזרק קרטון חלב או מיץ ריק בישראל?', 'le' + "'" + 'Eyze pAx nizrak kartOn xalAv O mIc rEk beyisra' + "'" + 'El?', 'קרטון משקה מצופה פלסטיק ואלומיניום ולכן הולך לפח הכתום ולא לכחול (תמיר).',
         'פח כתום', ['פח כחול', 'פח סגול', 'פח ירוק']),
        ('g_pizza_box', 'לאיזה פח נזרקת קופסת פיצה משומנת ומפית משומשת?', 'le' + "'" + 'Eyze pAx nizreket kufsAt pIca meSumEnet umapIt meSumESet?', 'נייר או קרטון ספוג בשומן אינו ניתן למיחזור בכחול ולכן נזרק לפח הירוק.',
         'פח ירוק', ['פח כחול', 'פח כתום', 'פח סגול']),
        ('g_deposit', 'לאן לוקחים בקבוק או פחית משקה עם תו פיקדון?', 'le' + "'" + 'An loxIm bakbUk O paxIt maSkE Im tAv pikadOn?', 'בקבוקים ופחיות עם תו פיקדון מחזירים למרכול לפיקדון או למיחזורית.',
         'החזרה לפיקדון או מיחזורית', ['פח סגול', 'פח כחול', 'ערימת גזם']),
        ('g_genizah_sheet', 'היכן מניחים דף עם פסוקים ודברי תורה שהתבלה?', 'heyxAn menixIm dAf Im psukIm vedivrEy torA SehitbalA?', 'דברי תורה ושמות קודש מניחים בכבוד בתיבת גניזה נפרדת — ולא בפח אשפה או נייר.',
         'תיבת גניזה', ['פח כחול', 'פח ירוק', 'פח כתום']),
        ('g_genizah_siddur', 'היכן מניחים סידור ישן ונקרע שאין אפשרות לתקן?', 'heyxAn menixIm sidUr yaSAn venikrA Se' + "'" + 'Eyn efSarUt letakEn?', 'ספרי קודש וסידורים בלויים נמסרים בכבוד לתיבת גניזה.',
         'תיבת גניזה', ['פח כחול', 'פח כתום', 'פח ירוק']),
        ('g_genizah_parasha', 'היכן מניחים עלון שבת המכיל פסוקים ודברי תורה?', 'heyxAn menixIm alOn SabAt hamexIl psukIm vedivrEy torA?', 'עלונים המכילים דברי תורה מניחים בתיבת גניזה ייעודית.',
         'תיבת גניזה', ['פח כחול', 'פח ירוק', 'ערימת גזם']),
        ('g_branches', 'היכן מרכזים ענפים גזומים ועלי שלכת מהחצר?', 'heyxAn merakzIm anafIm gzumIm va' + "'" + 'alEy SalExet mehaxacEr?', 'גזם מהגינה מניחים בערימת גזם לפינוי מיוחד.',
         'ערימת גזם', ['פח כתום', 'פח כחול', 'תיבת גניזה']),
        ('g_jar_glass', 'לאיזה פח נזרקת צנצנת זכוכית ריקה ללא המכסה?', 'le' + "'" + 'Eyze pAx nizreket cincEnet zxuxIt rekA lelO hamixsE?', 'אריזות זכוכית (צנצנות ובקבוקי שמן) הולכות לפח הסגול, והמכסה לכתום.',
         'פח סגול', ['פח כתום', 'פח כחול', 'פח ירוק']),
        ('g_cottage', 'לאיזה פח נזרק גביע קוטג׳ ריק ושקית לחם?', 'le' + "'" + 'Eyze pAx nizrak gavI' + "'" + 'a kOtedZ rEk vesakIt lExem?', 'אריזות פלסטיק מרוקנות משאריות הולכות לפח הכתום.',
         'פח כתום', ['פח כחול', 'פח ירוק', 'פח סגול']),
        ('g_clean_paper', 'לאיזה פח נזרקים עיתון נקי ומעטפת נייר יבשה?', 'le' + "'" + 'Eyze pAx nizrakIm itOn nakI uma' + "'" + 'atEfet neyAr yeveSA?', 'נייר נקי ויבש שאינו דברי תורה הולך לפח הכחול.',
         'פח כחול', ['פח כתום', 'פח ירוק', 'תיבת גניזה']),
    ]
    for grp, text, sound, clue, ans, others in rc_big:
        register(ans, others)
        add('recycling', '2', grp, 'recycling', text, sound, clue, ans, others)

    rc_teen = [
        ('t_broken_glass', 'לאיזה פח משליכים כוס זכוכית שבורה או מראה עטופה היטב?', 'le' + "'" + 'Eyze pAx maSlixIm kOs zxuxIt SvurA O mar' + "'" + 'A atufA heytEv?', 'הפח הסגול מיועד לאריזות זכוכית בלבד; כוסות, מראות ונורות משליכים לפח הירוק (ולא לסגול).',
         'פח ירוק ולא סגול', ['פח סגול', 'פח כתום', 'פח כחול']),
        ('t_batteries', 'לאן מפנים סוללות משומשות ומכשיר אלקטרוני מקולקל?', 'le' + "'" + 'An mefanIm solelOt meSumaSOt umaxSIr elektrOni mekalkAl?', 'סוללות ופסולת אלקטרונית מכילות מתכות כבדות ונאספות במתקני איסוף ייעודיים.',
         'מתקן איסוף סוללות ופסולת אלקטרונית', ['פח כתום', 'פח סגול', 'פח כחול']),
        ('t_cardboard', 'לאן מפנים ארגז קרטון משלוח גדול ומקופל?', 'le' + "'" + 'An mefanIm argAz kartOn miSlOax gadOl umekupAl?', 'קרטונים גדולים ועבים מקפלים ומניחים בקרטוניה הייעודית.',
         'קרטוניה', ['פח כתום', 'פח סגול', 'ערימת גזם']),
        ('t_genizah_teen', 'היכן מניחים חומש ישן או דף תורה עם שמות קודש?', 'heyxAn menixIm xumAS yaSAn O dAf torA Im SmOt kOdeS?', 'כתבי קודש מניחים בכבוד בתיבת גניזה נפרדת מפחי האשפה.',
         'תיבת גניזה', ['פח כחול', 'קרטוניה', 'פח ירוק']),
        ('t_medicine', 'לאן מחזירים תרופות שפג תוקפן?', 'le' + "'" + 'An maxzirIm trufOt SepAg tokpAn?', 'תרופות ישנות מחזירים למתקן איסוף תרופות בבית מרקחת כדי שלא לזהם מים וקרקע.',
         'מתקן איסוף תרופות בבית מרקחת', ['לשפוך ישר לכיור', 'לזרוק לאסלה', 'פח כתום']),
        ('t_cooking_oil', 'כיצד נפטרים משמן בישול משומש שהתקרר?', 'keycAd niftarIm miSEmen biSUl meSumAS SehitkarEr?', 'שמן בישול סותם צנרת ומזהם מים; אוספים בבקבוק סגור לפח הירוק ולא שופכים לכיור.',
         'בקבוק סגור לפח הירוק ולא לכיור', ['לשפוך ישר לכיור', 'לזרוק לאסלה', 'פח סגול']),
        ('t_jar_lid', 'הפרדתם צנצנת זכוכית מהמכסה המתכתי שלה, לאן הולך המכסה?', 'hifradtEm cincEnet zxuxIt mehamixsE hamataxtI SelA, le' + "'" + 'An holEx hamixsE?', 'הצנצנת לפח הסגול, והמכסה (מתכת או פלסטיק) לפח הכתום.',
         'פח כתום', ['פח סגול', 'פח כחול', 'קרטוניה']),
        ('t_wet_wipes', 'לאן משליכים מגבונים לחים משומשים?', 'le' + "'" + 'An maSlixIm magvonIm laxIm meSumaSIm?', 'מגבונים אינם מתפרקים במים ויוצרים סתימות ביוב קשות — תמיד לפח הירוק ולא לאסלה.',
         'פח ירוק ולא לאסלה', ['לזרוק לאסלה', 'פח כחול', 'פח כתום']),
        ('t_garden_waste', 'לאן מפנים גזם עצים ושיחים גדולים מהגינה?', 'le' + "'" + 'An mefanIm gEzem ecIm veSixIm gdolIm mehaginA?', 'גזם צמחי מרכזים בערימת גזם לריסוק וקומפוסט.',
         'ערימת גזם', ['קרטוניה', 'פח כתום', 'מתקן איסוף סוללות ופסולת אלקטרונית']),
        ('t_beverage_carton', 'אריזת קרטון של מיץ תפוזים ריקה, לאיזה פח בישראל היא שייכת?', 'arizAt kartOn Sel mIc tapuzIm rekA, le' + "'" + 'Eyze pAx beyisra' + "'" + 'El hI SayExet?', 'קרטוני משקה הולכים לפח הכתום של האריזות (ולא לפח הכחול).',
         'פח כתום', ['פח כחול', 'קרטוניה', 'פח סגול']),
    ]
    for grp, text, sound, clue, ans, others in rc_teen:
        register(ans, others)
        add('recycling', '3', grp, 'recycling', text, sound, clue, ans, others)

    # 2. ROAD_SAFETY (#66) — לוח התמרורים של משרד התחבורה בישראל ובטיחות בדרכים
    rs_baby = [
        ('b_red_man', 'ברמזור הולכי הרגל מופיע איש אדום, מה עושים?', 'beramzOr holxEy harEgel mofI' + "'" + 'a IS adOm, mA osIm?', 'איש אדום אומר עצור — ממתינים בסבלנות על המדרכה.',
         'עוצרים ומחכים', ['חוצים בזהירות']),
        ('b_green_man', 'ברמזור הולכי הרגל מופיע איש ירוק והכביש פנוי, מה עושים?', 'beramzOr holxEy harEgel mofI' + "'" + 'a IS yarOk vehakvIS panUy, mA osIm?', 'באיש ירוק בודקים שהרכבים עצרו וחוצים בזהירות.',
         'חוצים בזהירות', ['עוצרים ומחכים']),
        ('b_sidewalk', 'היכן הולכים ברגל ברחוב?', 'heyxAn holxIm barEgel barexOv?', 'הולכי רגל הולכים תמיד על המדרכה ולא על הכביש.',
         'על המדרכה', ['על הכביש']),
        ('b_crosswalk', 'היכן חוצים את הכביש?', 'heyxAn xocIm Et hakvIS?', 'חוצים את הכביש רק במעבר חציה ובמקום בטוח.',
         'במעבר חציה', ['בין מכוניות חונות']),
        ('b_stop', 'רואים תמרור עצור אדום עם כף יד לבנה, מה עושים?', 'ro' + "'" + 'Im tamrUr acOr adOm Im kAf yAd levanA, mA osIm?', 'כף היד בתמרור העצור מסמנת לעצור לגמרי.',
         'עוצרים לגמרי', ['ממשיכים לרוץ']),
        ('b_seatbelt', 'נכנסים לרכב לפני הנסיעה, מה עושים מיד?', 'nixnasIm larExev lifnEy hanesi' + "'" + 'A, mA osIm miyAd?', 'יושבים במושב הבטיחות וחוגרים חגורה לפני תחילת הנסיעה.',
         'חוגרים חגורת בטיחות', ['עומדים במושב האחורי']),
        ('b_helmet', 'לפני שרוכבים על אופניים, מה שמים על הראש?', 'lifnEy SeroxvIm al ofanAyim, mA samIm al harOS?', 'קסדה רכוסה היטב מגנה על הראש בכל רכיבה.',
         'חובשים קסדה', ['רוכבים בלי ידיים']),
        ('b_ball', 'היכן בטוח לשחק בכדור?', 'heyxAn batUax lesaxEk bakadUr?', 'משחקים בגינה או במגרש — לעולם לא על הכביש.',
         'בגינה ולא בכביש', ['באמצע הכביש']),
        ('b_bus', 'ליד אוטובוס גדול שנוסע או חונה, מה עושים?', 'leyAd otobUs gadOl SenosE' + "'" + 'a O xonE, mA osIm?', 'שומרים מרחק בטוח מאוטובוסים ומשאיות כדי שהנהג יראה אותנו.',
         'שומרים מרחק בטוח', ['רצים מאחורי האוטובוס']),
        ('b_hand', 'כשילד קטן חוצה את הכביש, מה הוא עושה?', 'kSeyEled katAn xocE Et hakvIS, mA hU osE?', 'ילדים צעירים חוצים כביש רק כשהם מחזיקים יד של מבוגר.',
         'נותנים יד למבוגר', ['רצים לבד קדימה']),
    ]
    for grp, text, sound, clue, ans, others in rs_baby:
        register(ans, others)
        add('road_safety', '0', grp, 'road_safety', text, sound, clue, ans, others)

    rs_little = [
        ('l_stop_302', 'מה פירוש התמרור הישראלי המתומן האדום עם כף היד הלבנה?', 'mA perUS hatamrUr hayisre' + "'" + 'elI hametumAn ha' + "'" + 'adOm Im kAf hayAd halevanA?', 'תמרור 302 בלוח התמרורים הישראלי: עצור ותן זכות קדימה.',
         'עצור ותן זכות קדימה', ['מעבר חציה להולכי רגל', 'שביל לאופניים בלבד']),
        ('l_crosswalk_306', 'מה מסמן שלט מרובע כחול עם ציור של אדם החוצה על פסים?', 'mA mesamEn SElet merubA kaxOl Im ciyUr Sel adAm haxocE al pasIm?', 'תמרור 306: מעבר חציה להולכי רגל.',
         'מעבר חציה להולכי רגל', ['אין כניסה', 'שביל לאופניים בלבד']),
        ('l_children_132', 'מה מסמן משולש אזהרה אדום עם ציור של שני ילדים צועדים?', 'mA mesamEn meSulAS azharA adOm Im ciyUr Sel SnEy yeladIm co' + "'" + 'adIm?', 'תמרור 132: זהירות, ילדים בדרך (בקרבת בית ספר או גינה).',
         'זהירות, ילדים חוצים', ['אין כניסה', 'שביל לאופניים בלבד']),
        ('l_bike_227', 'מה מסמן עיגול כחול עם ציור לבן של אופניים?', 'mA mesamEn igUl kaxOl Im ciyUr lavAn Sel ofanAyim?', 'תמרור 227: שביל המיועד לרכיבה על אופניים בלבד.',
         'שביל לאופניים בלבד', ['מעבר חציה להולכי רגל', 'אין כניסה']),
        ('l_no_entry_402', 'מה מסמן עיגול אדום מלא עם פס לבן לרוחב באמצע?', 'mA mesamEn igUl adOm malE Im pAs lavAn larOxav be' + "'" + 'Emca?', 'תמרור 402: אין כניסה לכל רכב.',
         'אין כניסה', ['מעבר חציה להולכי רגל', 'זהירות, ילדים חוצים']),
        ('l_cross_rule', 'מה סדר הפעולות הבטוח לפני חציית כביש?', 'mA sEder hape' + "'" + 'ulOt habatUax lifnEy xaciyAt kvIS?', 'עוצרים צעד לפני שפת המדרכה, מסתכלים שמאלה, ימינה ושוב שמאלה וחוצים רק כשפנוי.',
         'עוצרים, מסתכלים שמאלה ימינה ושמאלה וחוצים', ['חוצים מיד בלי להסתכל', 'רצים לבד קדימה']),
        ('l_parked_cars', 'היכן מסוכן ואסור לחצות את הכביש?', 'heyxAn mesukAn ve' + "'" + 'asUr laxcOt Et hakvIS?', 'בין מכוניות חונות שדה הראייה חסום והנהגים אינם רואים ילדים.',
         'בין מכוניות חונות', ['במעבר חציה', 'על המדרכה']),
        ('l_light_ahead', 'מה מסמן משולש אדום עם ציור של רמזור?', 'mA mesamEn meSulAS adOm Im ciyUr Sel ramzOr?', 'תמרור 120: אזהרה על התקרבות לצומת מרומזר.',
         'אזהרה על רמזור קרוב', ['אין כניסה', 'שביל לאופניים בלבד']),
        ('l_green_check', 'נדלק איש ירוק ברמזור הולכי הרגל, מה עושים לפני שיורדים לכביש?', 'nidlAk IS yarOk beramzOr holxEy harEgel, mA osIm lifnEy SeyordIm lakvIS?', 'גם באיש ירוק בודקים שהמכוניות אכן עצרו לפני שחוצים.',
         'בודקים שהמכוניות עצרו ואז חוצים', ['חוצים מיד בלי להסתכל', 'עוצרים ומחכים']),
        ('l_belt_always', 'מתי חוגרים חגורת בטיחות ברכב?', 'matAy xogrIm xagorAt betixUt barExev?', 'חוגרים בכל נסיעה — גם נסיעה קצרה מאוד בתוך השכונה.',
         'תמיד חגורים כל הנסיעה', ['חוגרים רק בנסיעה ארוכה', 'עומדים במושב האחורי']),
        ('l_after_bus', 'ירדתם מאוטובוס ורוצים לחצות את הכביש, מה עושים?', 'yeradetEm me' + "'" + 'otobUs verocIm laxcOt Et hakvIS, mA osIm?', 'ממתינים על המדרכה עד שהאוטובוס יתרחק כדי לראות את כל הכביש.',
         'ממתינים שהאוטובוס ייסע לפני שחוצים', ['חוצים מיד לפני האוטובוס', 'רצים מאחורי האוטובוס']),
        ('l_dark', 'כיצד נראים טוב יותר לנהגים בהליכה בשעות החשכה?', 'keycAd nir' + "'" + 'Im tOv yotEr lanehagIm bahalixA biS' + "'" + 'Ot haxaSexA?', 'בגדים בהירים ומחזירי אור עוזרים לנהגים להבחין בנו מרחוק.',
         'לובשים בגד בהיר או מחזיר אור', ['לובשים רק בגדים כהים', 'רצים לבד קדימה']),
    ]
    for grp, text, sound, clue, ans, others in rs_little:
        register(ans, others)
        add('road_safety', '1', grp, 'road_safety', text, sound, clue, ans, others)

    rs_big = [
        ('g_triangle', 'מה מסמנת צורת משולש עם מסגרת אדומה בלוח התמרורים בישראל?', 'mA mesamEnet curAt meSulAS Im misgEret adumA belUax hatamrurIm beyisra' + "'" + 'El?', 'משולש עם מסגרת אדומה (קבוצה 1) הוא תמרור אזהרה.',
         'תמרור אזהרה', ['תמרור איסור או הגבלה', 'תמרור הוריה וחובה', 'תמרור מודיעין והדרכה']),
        ('g_red_circle', 'מה מסמנת צורת עיגול עם מסגרת אדומה בלוח התמרורים?', 'mA mesamEnet curAt igUl Im misgEret adumA belUax hatamrurIm?', 'עיגול עם מסגרת אדומה (קבוצה 4) הוא תמרור איסור או הגבלה.',
         'תמרור איסור או הגבלה', ['תמרור אזהרה', 'תמרור הוריה וחובה', 'תמרור מודיעין והדרכה']),
        ('g_blue_circle', 'מה מסמנת צורת עיגול כחול מלא בלוח התמרורים?', 'mA mesamEnet curAt igUl kaxOl malE belUax hatamrurIm?', 'עיגול כחול מלא (קבוצה 2) הוא תמרור הוריה וחובה (למשל כיוון נסיעה או שביל אופניים).',
         'תמרור הוריה וחובה', ['תמרור אזהרה', 'תמרור איסור או הגבלה', 'תמרור מודיעין והדרכה']),
        ('g_blue_square', 'מה מסמנת צורת מרובע או מלבן כחול בלוח התמרורים?', 'mA mesamEnet curAt merubA O malbEn kaxOl belUax hatamrurIm?', 'מרובע או מלבן כחול (קבוצה 6) הוא תמרור מודיעין והדרכה.',
         'תמרור מודיעין והדרכה', ['תמרור אזהרה', 'תמרור איסור או הגבלה', 'תמרור הוריה וחובה']),
        ('g_yield_301', 'מה פירוש התמרור בצורת משולש הפוך עם מסגרת אדומה?', 'mA perUS hatamrUr becurAt meSulAS hafUx Im misgEret adumA?', 'תמרור 301: תן זכות קדימה לתנועה בדרך החוצה.',
         'תן זכות קדימה', ['עצור ותן זכות קדימה', 'אין כניסה', 'דרך ללא מוצא']),
        ('g_stop_big', 'מה צורת תמרור עצור ומה הוא מחייב בישראל?', 'mA curAt tamrUr acOr umA hU mexayEv beyisra' + "'" + 'El?', 'תמרור 302 (מתומן אדום עם כף יד): עצור ותן זכות קדימה.',
         'עצור ותן זכות קדימה', ['תן זכות קדימה', 'תמרור מודיעין והדרכה', 'אין חניה']),
        ('g_bike_cross', 'רוכבי אופניים שמגיעים למעבר חציה ורוצים לחצות, מה עליהם לעשות?', 'roxvEy ofanAyim Semagi' + "'" + 'Im lema' + "'" + 'avAr xacayA verocIm laxcOt, mA aleyhEm la' + "'" + 'asOt?', 'יורדים מהאופניים ומוליכים אותם ביד לאורך מעבר החציה.',
         'יורדים מהאופניים ומוליכים אותם ביד', ['רוכבים מהר במעבר החציה', 'חוצים מיד בלי להסתכל', 'רוכבים בלי ידיים']),
        ('g_bike_night', 'מה חייב להיות מותקן על אופניים ברכיבה בשעות החשכה?', 'mA xayAv lihyOt mutkAn al ofanAyim birxivA biS' + "'" + 'Ot haxaSexA?', 'פנס קדמי לבן, פנס אחורי אדום ומחזירי אור תקינים.',
         'פנסים ומחזירי אור תקינים', ['מוסיקה חזקה באוזניות', 'לובשים רק בגדים כהים', 'רוכבים בלי ידיים']),
        ('g_age_9', 'עד איזה גיל ממליצה הרשות לבטיחות בדרכים בישראל שילדים לא יחצו כביש לבד?', 'Ad Eyze gIl mamlicA haraSUt livtixUt badraxIm beyisra' + "'" + 'El SeyeladIm lO yexcU kvIS levAd?', 'לפי הנחיות הרלב״ד, עד גיל תשע ילדים אינם חוצים כביש לבדם.',
         'גיל תשע', ['גיל ארבע', 'גיל חמש', 'גיל שלוש']),
        ('g_helmet_big', 'מהו אמצעי המיגון החיוני לראש בכל רכיבה על אופניים?', 'mAhu emca' + "'" + 'I hamigUn haxiyunI larOS bexOl rexivA al ofanAyim?', 'קסדה תקנית ורכוסה מצמצמת משמעותית פגיעות ראש.',
         'חובשים קסדה', ['מוסיקה חזקה באוזניות', 'רוכבים בלי ידיים', 'לובשים רק בגדים כהים']),
    ]
    for grp, text, sound, clue, ans, others in rs_big:
        register(ans, others)
        add('road_safety', '2', grp, 'road_safety', text, sound, clue, ans, others)

    rs_teen = [
        ('t_302_vs_301', 'מה דורש תמרור עצור לעומת תמרור תן זכות קדימה?', 'mA dorES tamrUr acOr le' + "'" + 'umAt tamrUr tEn zxUt kdimA?', 'בתמרור 302 חובה לעצור עצירה מוחלטת בקו העצירה גם כאשר הצומת נראה פנוי.',
         'עצירה מוחלטת גם אם הדרך פנויה', ['אין חניה', 'דרך ללא מוצא', 'מותר אם הולכים לאט']),
        ('t_432', 'מה פירוש עיגול כחול עם מסגרת אדומה ופס אלכסוני אדום אחד?', 'mA perUS igUl kaxOl Im misgEret adumA ufas alaxonI adOm exAd?', 'תמרור 432: איסור חניה (אין חניה בצד זה של הדרך).',
         'אין חניה', ['אין עצירה ואין חניה', 'אין כניסה', 'דרך ללא מוצא']),
        ('t_433', 'מה פירוש עיגול כחול עם מסגרת אדומה ושני פסים אדומים מצטלבים?', 'mA perUS igUl kaxOl Im misgEret adumA uSnEy pasIm adumIm mictalvIm?', 'תמרור 433: אין עצירה ואין חניה.',
         'אין עצירה ואין חניה', ['אין חניה', 'תן זכות קדימה', 'דרך ללא מוצא']),
        ('t_dead_end', 'מה פירוש מרובע כחול עם ציור של דרך שבקצה שלה פס אדום?', 'mA perUS merubA kaxOl Im ciyUr Sel dErex SebakacE SelA pAs adOm?', 'תמרור 624: דרך ללא מוצא.',
         'דרך ללא מוצא', ['אין כניסה', 'אין חניה', 'תן זכות קדימה']),
        ('t_roundabout_yield', 'מה מחייב תמרור מעגל תנועה עגול כחול עם שלושה חיצים לבנים?', 'mA mexayEv tamrUr ma' + "'" + 'agAl tnu' + "'" + 'A agOl kaxOl Im SloSA xicIm levanIm?', 'תמרור 303: יש לתת זכות קדימה לרכב שכבר נוסע בתוך מעגל התנועה.',
         'תן זכות קדימה לרכב שכבר במעגל', ['עצירה מוחלטת גם אם הדרך פנויה', 'אין כניסה', 'אין חניה']),
        ('t_roundabout_dir', 'באיזה כיוון נעה התנועה בתוך מעגל תנועה בישראל?', 'be' + "'" + 'Eyze kivUn na' + "'" + 'A hatnu' + "'" + 'A betOx ma' + "'" + 'agAl tnu' + "'" + 'A beyisra' + "'" + 'El?', 'בישראל נכנסים ימינה ונוסעים במעגל התנועה נגד כיוון השעון.',
         'נגד כיוון השעון', ['עם כיוון השעון', 'אין עצירה ואין חניה', 'דרך ללא מוצא']),
        ('t_crosswalk_right', 'נהג מתקרב למעבר חציה לא מרומזר והולך רגל עומד לחצות, מה החוק מחייב?', 'nehAg mitkarEv lema' + "'" + 'avAr xacayA lO merumzAr veholEx rEgel omEd laxcOt, mA haxOk mexayEv?', 'תקנה 67 לתקנות התעבורה: חובה להאט ולאפשר להולך הרגל להשלים את החצייה בבטחה.',
         'חובה להאט ולאפשר להולך הרגל לחצות', ['מותר אם הולכים לאט', 'דרך ללא מוצא', 'חניה חופשית לכולם']),
        ('t_shoulder', 'הולך רגל נאלץ ללכת לצד דרך בינעירונית ללא מדרכה, באיזה צד עליו ללכת?', 'holEx rEgel ne' + "'" + 'elAc lalExet lecAd dErex beyn' + "'" + 'ironIt lelO midraxA, be' + "'" + 'Eyze cAd alAv lalExet?', 'כשאין מדרכה הולכים בשול השמאלי מול כיוון התנועה כדי לראות רכבים מתקרבים.',
         'הולכים בשול השמאלי מול התנועה', ['הולכים בשול הימני עם גב לתנועה', 'על הכביש', 'בין מכוניות חונות']),
        ('t_phone_cross', 'מה הדין הבטיחותי לגבי צפייה במסך טלפון או אוזניות בחציית כביש?', 'mA hadIn habetixutI legabEy cfiyA bemasAx tElefon O ozniyOt baxaciyAt kvIS?', 'הסחת דעת בטלפון או באוזניות מונעת ראייה ושמיעה של רכבים ומסכנת חיים.',
         'אסור ומסוכן כי פוגע בערנות', ['מותר אם הולכים לאט', 'חניה חופשית לכולם', 'תמרור מודיעין והדרכה']),
        ('t_red_white_curb', 'מה מסמנת אבן שפה הצבועה לסירוגין באדום ולבן?', 'mA mesamEnet Even safA hacvu' + "'" + 'A leserugIn be' + "'" + 'adOm velavAn?', 'תמרור 818 (אדום-לבן): אסורה כל עצירה או חניה של רכב (אלא לציות לתמרור או למניעת תאונה).',
         'אסור לעצור ואסור לחנות', ['חניה חופשית לכולם', 'אין חניה', 'דרך ללא מוצא']),
    ]
    for grp, text, sound, clue, ans, others in rs_teen:
        register(ans, others)
        add('road_safety', '3', grp, 'road_safety', text, sound, clue, ans, others)

    # 3. EMERGENCY (#69) — מוקדי חירום בישראל והנחיות פיקוד העורף
    em_little = [
        ('l_police', 'לאיזה מוקד מתקשרים במקרה חירום של ביטחון או משטרה?', 'le' + "'" + 'Eyze mokEd mitkaSrIm bemikrE xerUm Sel bitaxOn O miStarA?', 'מספר החירום של משטרת ישראל הוא 100.',
         'משטרה 100', ['מגן דוד אדום 101', 'כבאות והצלה 102']),
        ('l_mda', 'לאיזה מוקד מתקשרים כשמישהו נפצע וזקוק לאמבולנס?', 'le' + "'" + 'Eyze mokEd mitkaSrIm kSemISehu nifcA vezakUk le' + "'" + 'ambulAns?', 'מספר החירום הרפואי של מד״א בישראל הוא 101.',
         'מגן דוד אדום 101', ['משטרה 100', 'כבאות והצלה 102']),
        ('l_fire', 'לאיזה מוקד מתקשרים אם רואים אש או עשן של שריפה?', 'le' + "'" + 'Eyze mokEd mitkaSrIm Im ro' + "'" + 'Im ES O aSAn Sel srefA?', 'מספר החירום של כבאות והצלה בישראל הוא 102.',
         'כבאות והצלה 102', ['משטרה 100', 'מגן דוד אדום 101']),
        ('l_only_real', 'מתי מותר לחייג למספרי החירום?', 'matAy mutAr lexayEg lemisparEy haxerUm?', 'קווי החירום נועדו להצלת חיים — מחייגים אך ורק בחירום אמיתי.',
         'רק במקרה חירום אמיתי', ['כשמשעמם בבית', 'כדי לבדוק שהטלפון עובד']),
        ('l_siren_calm', 'נשמעת אזעקה וההורים בבית, מה עושים?', 'niSmA' + "'" + 'at az' + "'" + 'akA vehahorIm babAyit, mA osIm?', 'נכנסים יחד עם המבוגר ברוגע אל הממ״ד או המרחב המוגן.',
         'הולכים ברוגע למרחב המוגן', ['עולים מהר במעלית', 'רצים החוצה להסתכל בשמים']),
        ('l_no_elevator', 'בזמן אזעקה בבניין עם מעלית ומדרגות, מה אסור לעשות?', 'bizmAn az' + "'" + 'akA bevinyAn Im ma' + "'" + 'alIt umadregOt, mA asUr la' + "'" + 'asOt?', 'בזמן אזעקה או רעידת אדמה לא משתמשים במעלית מחשש להפסקת חשמל ותקיעה.',
         'לא עולים במעלית', ['הולכים ברוגע למרחב המוגן', 'רק במקרה חירום אמיתי']),
        ('l_suspicious', 'מוצאים ברחוב חפץ חשוד או שבר מתכת, מה עושים?', 'moc' + "'" + 'Im barexOv xEfec xaSUd O SEver matExet, mA osIm?', 'לא נוגעים, מתרחקים ומזעיקים מבוגר או משטרה (100).',
         'מתרחקים ומזעיקים מבוגר או משטרה', ['מרימים אותו לשמור למזכרת', 'מצטלמים קרוב אליו']),
        ('l_police_rev', 'איזה מוקד חירום עונה כשמחייגים מאה?', 'Eyze mokEd xerUm onE kSemexaygIm me' + "'" + 'A?', '100 הוא מוקד משטרת ישראל.',
         'משטרה 100', ['מגן דוד אדום 101', 'כבאות והצלה 102']),
        ('l_mda_rev', 'איזה מוקד חירום עונה כשמחייגים מאה ואחת?', 'Eyze mokEd xerUm onE kSemexaygIm me' + "'" + 'A ve' + "'" + 'axAt?', '101 הוא מוקד מגן דוד אדום (אמבולנס).',
         'מגן דוד אדום 101', ['משטרה 100', 'כבאות והצלה 102']),
        ('l_fire_rev', 'איזה מוקד חירום עונה כשמחייגים מאה ושתיים?', 'Eyze mokEd xerUm onE kSemexaygIm me' + "'" + 'A uStAyim?', '102 הוא מוקד כבאות והצלה.',
         'כבאות והצלה 102', ['משטרה 100', 'מגן דוד אדום 101']),
    ]
    for grp, text, sound, clue, ans, others in em_little:
        register(ans, others)
        add('emergency', '1', grp, 'emergency', text, sound, clue, ans, others)

    em_big = [
        ('g_iec', 'חוט חשמל נקרע ברחוב ויוצר סכנה, לאיזה מוקד מדווחים?', 'xUt xaSmAl nikrA barexOv veyocEr sakanA, le' + "'" + 'Eyze mokEd medavxIm?', '103 הוא מוקד חברת החשמל (ומתרחקים מהמקום).',
         'חברת החשמל 103', ['פיקוד העורף 104', 'כבאות והצלה 102', 'מגן דוד אדום 101']),
        ('g_oref', 'לאיזה מוקד פונים למידע והנחיות התגוננות בשעת חירום בישראל?', 'le' + "'" + 'Eyze mokEd ponIm lemeydA vehanxayOt hitgonenUt biS' + "'" + 'At xerUm beyisra' + "'" + 'El?', '104 הוא מרכז המידע של פיקוד העורף.',
         'פיקוד העורף 104', ['חברת החשמל 103', 'משטרה 100', 'כבאות והצלה 102']),
        ('g_united', 'איזה מספר מקוצר מפעיל את מוקד החירום הרפואי של איחוד הצלה?', 'Eyze mispAr mekucAr maf' + "'" + 'Il Et mokEd haxerUm harefu' + "'" + 'I Sel ixUd hacalA?', '1221 הוא מוקד איחוד הצלה (לצד מד״א 101).',
         'איחוד הצלה 1221', ['חברת החשמל 103', 'פיקוד העורף 104', 'מוקד עירוני 106']),
        ('g_dispatcher', 'מה חשוב למסור למוקדן החירום כשמתקשרים לבקש עזרה?', 'mA xaSUv limsOr lamokedAn haxerUm kSemitkaSrIm levakES ezrA?', 'מוסרים כתובת מדויקת, מתארים בקצרה מה קרה ונשארים על הקו עד שהמוקדן מסיים.',
         'כתובת מדויקת, מה קרה ונשארים על הקו', ['מנתקים מיד אחרי המילה הראשונה', 'לא אומרים היכן נמצאים', 'כשמשעמם בבית']),
        ('g_not_emergency', 'שכחתם מחברת חשבון בכיתה, למי פונים?', 'SaxaxtEm maxbEret xeSbOn bakitA, lemI ponIm?', 'זה אינו מקרה חירום — פונים להורה או למורה ולא למוקדי החירום.',
         'פונים להורה או למורה', ['משטרה 100', 'מגן דוד אדום 101', 'כבאות והצלה 102']),
        ('g_rocket_order', 'מהו סדר העדיפות הנכון לבחירת מרחב מוגן באזעקת טילים לפי פיקוד העורף?', 'mAhu sEder ha' + "'" + 'adifUt hanaxOn livxirAt merxAv mugAn be' + "'" + 'az' + "'" + 'akAt tilIm lefI pikUd ha' + "'" + 'Oref?', 'עדיפות ראשונה ממ״ד או מקלט; אם אין, חדר מדרגות פנימי ואחר כך חדר פנימי — לעולם לא מעלית.',
         'ממד או מקלט, אחר כך חדר מדרגות פנימי', ['מעלית הבניין', 'מרפסת פתוחה', 'רצים החוצה להסתכל בשמים']),
        ('g_rocket_10min', 'כמה זמן נשארים במרחב המוגן לאחר הישמע אזעקת טילים לפי פיקוד העורף?', 'kAma zmAn niS' + "'" + 'arIm bamerxAv hamugAn le' + "'" + 'axAr hiSamA az' + "'" + 'akAt tilIm lefI pikUd ha' + "'" + 'Oref?', 'לפי הנחיות פיקוד העורף ממתינים עשר דקות במרחב המוגן (אלא אם התקבלה הנחיה אחרת).',
         'עשר דקות', ['שנייה אחת', 'שלוש שעות', 'דקה אחת בלבד']),
        ('g_rocket_open', 'אם נשמעת אזעקת טילים בשטח פתוח ללא מבנה קרוב, מה עושים?', 'Im niSmA' + "'" + 'at az' + "'" + 'akAt tilIm beSEtax patUax lelO mivnE karOv, mA osIm?', 'לפי פיקוד העורף: שוכבים על הקרקע ומגנים על הראש בעזרת הידיים למשך עשר דקות.',
         'שוכבים על הקרקע ומגנים על הראש בידיים', ['עומדים ליד קיר זכוכית', 'רצים אל מתחת לעץ גבוה', 'מצטלמים קרוב אליו']),
        ('g_quake_home', 'מורגשת רעידת אדמה בתוך הבית, מהי ההנחיה הנכונה של פיקוד העורף?', 'murgESet re' + "'" + 'idAt adamA betOx habAyit, mahI hahanxayA hanexonA Sel pikUd ha' + "'" + 'Oref?', 'אם ניתן יוצאים לשטח פתוח תוך שניות; אחרת נכנסים לממ״ד ומשאירים את הדלת פתוחה (כדי שלא תיתקע).',
         'יוצאים לשטח פתוח או נכנסים לממד עם דלת פתוחה', ['נועלים את דלת הממד', 'נכנסים למעלית', 'עומדים מתחת למדפים כבדים']),
        ('g_debris_report', 'מצאתם שבר יירוט על המדרכה, מה עושים?', 'mecatEm SEver yirUt al hamidraxA, mA osIm?', 'מתרחקים מהמקום, מרחיקים אחרים ומדווחים למשטרה (100).',
         'מתרחקים ומזעיקים מבוגר או משטרה', ['מרימים אותו לשמור למזכרת', 'מצטלמים קרוב אליו', 'פונים להורה או למורה']),
    ]
    for grp, text, sound, clue, ans, others in em_big:
        register(ans, others)
        add('emergency', '2', grp, 'emergency', text, sound, clue, ans, others)

    em_teen = [
        ('t_112', 'איזה מספר חירום בינלאומי פועל ברוב מדינות העולם וגם מטלפון ללא קליטת מפעיל?', 'Eyze mispAr xerUm beynle' + "'" + 'umI po' + "'" + 'El berOv medinOt ha' + "'" + 'olAm vegAm mitElefon lelO klitAt maf' + "'" + 'Il?', '112 הוא מספר החירום הבינלאומי המקובל בעולם ומופנה למוקד המקומי.',
         'מספר החירום הבינלאומי 112', ['מוקד עירוני 106', 'חברת החשמל 103', 'פיקוד העורף 104']),
        ('t_106', 'פנס רחוב שבור או מפגע בטיחותי קל במדרכה שאינו סכנת חיים מיידית, למי מדווחים ברוב הערים?', 'panAs rexOv SavUr O mifgA betixutI kAl bamidraxA Se' + "'" + 'eynO sakanAt xayIm meyadIt, lemI medavxIm berOv ha' + "'" + 'arIm?', 'ברוב הרשויות בישראל מוקד 106 מטפל במפגעים עירוניים ומשאיר את 100–102 לחירום מציל חיים.',
         'מוקד עירוני 106', ['משטרה 100', 'מגן דוד אדום 101', 'כבאות והצלה 102']),
        ('t_quake_vs_rocket', 'מהו ההבדל המרכזי בין הנחיות פיקוד העורף ברעידת אדמה לעומת התרעת טילים?', 'mAhu hahevdEl hamerkazI bEyn hanxayOt pikUd ha' + "'" + 'Oref bir' + "'" + 'idAt adamA le' + "'" + 'umAt hatra' + "'" + 'At tilIm?', 'ברעידת אדמה שטח פתוח עדיף ובממ״ד משאירים דלת פתוחה; בטילים ממ״ד סגור עדיף על שטח פתוח.',
         'ברעידת אדמה עדיף שטח פתוח ובממד דלת פתוחה', ['בטילים ובאדמה ההנחיות זהות לחלוטין', 'ברעידת אדמה נועלים את דלת הממד', 'בטילים יוצאים תמיד לשטח פתוח']),
        ('t_gas_smell', 'נכנסתם למטבח ומריחים ריח חריף של דליפת גז, מה עושים מיד?', 'nixnastEm lamitbAx umerixIm rE' + "'" + 'ax xarIf Sel dlifAt gAz, mA osIm miyAd?', 'סוגרים ברז גז, פותחים חלונות ויוצאים בלי להדליק חשמל או אש (ניצוץ עלול להצית גז).',
         'סוגרים גז, פותחים חלונות ויוצאים בלי להדליק חשמל', ['מדליקים את האור לבדוק מאיפה הריח', 'סוגרים את כל החלונות ונשארים בחדר', 'מדליקים גפרור לבדיקה']),
        ('t_house_fire', 'פרצה אש בחדר ומתפשט עשן סמיך, מה הפעולה הראשונה הנכונה?', 'parcA ES baxEder umitpaSEt aSAn samIx, mA hape' + "'" + 'ulA hariSonA hanexonA?', 'מתפנים מיד מהבית במדרגות (ללא מעלית) למקום בטוח ומחייגים 102 לכבאות והצלה.',
         'יוצאים מיד למקום בטוח ומחייגים 102', ['מתחבאים בארון בתוך הבית', 'אוספים קודם את כל הצעצועים', 'יורדים במעלית הבניין']),
        ('t_power_line', 'כבל חשמל קרוע מוטל על המדרכה בגשם, לאיזה מוקד מדווחים?', 'kEvel xaSmAl karU' + "'" + 'a mutAl al hamidraxA bagESem, le' + "'" + 'Eyze mokEd medavxIm?', 'מתרחקים מיד מהכבל ומדווחים לחברת החשמל 103 (ולמשטרה 100 בעת סכנה לעוברי אורח).',
         'חברת החשמל 103', ['מוקד עירוני 106', 'פיקוד העורף 104', 'מספר החירום הבינלאומי 112']),
        ('t_unconscious', 'אדם התמוטט ברחוב ואינו מגיב, לאיזה מוקד מתקשרים ראשון?', 'adAm hitmotEt barexOv ve' + "'" + 'eynO megIv, le' + "'" + 'Eyze mokEd mitkaSrIm riSOn?', 'במצב חירום רפואי מסכן חיים מחייגים מיד למגן דוד אדום 101 ופועלים לפי הנחיות המוקדן.',
         'מגן דוד אדום 101', ['מוקד עירוני 106', 'חברת החשמל 103', 'פיקוד העורף 104']),
        ('t_rocket_wait_teen', 'לאחר סיום אזעקת טילים ללא התרעה נוספת, כמה זמן נשארים במרחב המוגן?', 'le' + "'" + 'axAr siyUm az' + "'" + 'akAt tilIm lelO hatra' + "'" + 'A nosEfet, kAma zmAn niS' + "'" + 'arIm bamerxAv hamugAn?', 'ממתינים עשר דקות מלאות כדי להתגונן משברי יירוט ונפילות מאוחרות (פיקוד העורף).',
         'עשר דקות', ['דקה אחת בלבד', 'שנייה אחת', 'שלוש שעות']),
        ('t_dispatcher_teen', 'מהו הכלל החשוב בשיחה עם מוקדן חירום?', 'mAhu haklAl haxaSUv besixA Im mokedAn xerUm?', 'מוסרים כתובת מדויקת ופרטי האירוע ונשארים על הקו עד שהמוקדן מאשר לנתק.',
         'כתובת מדויקת, מה קרה ונשארים על הקו', ['מנתקים מיד אחרי המילה הראשונה', 'לא אומרים היכן נמצאים', 'מדליקים גפרור לבדיקה']),
        ('t_rocket_open_teen', 'אם תפסה אתכם אזעקת טילים בשטח פתוח ללא מבנה או מחסה, כיצד מתגוננים?', 'Im tafsA etxEm az' + "'" + 'akAt tilIm beSEtax patUax lelO mivnE O maxasE, keycAd mitgonenIm?', 'שוכבים על הקרקע ומגנים על הראש בידיים למשך עשר דקות (פיקוד העורף).',
         'שוכבים על הקרקע ומגנים על הראש בידיים', ['עומדים ליד קיר זכוכית', 'רצים אל מתחת לעץ גבוה', 'נועלים את דלת הממד']),
    ]
    for grp, text, sound, clue, ans, others in em_teen:
        register(ans, others)
        add('emergency', '3', grp, 'emergency', text, sound, clue, ans, others)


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
    daily_safety(previews)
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
