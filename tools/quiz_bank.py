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


def halacha_banks(previews):
    # Choice readings used across AFTER_BLESSING, KOSHER_KITCHEN and KOSHER_SIGNS.
    choice_ipa = {
        # AFTER_BLESSING (#74)
        'ברכת המזון': 'birkAt hamazOn',
        'מעין שלוש': 'me' + "'" + 'Eyn SalOS',
        'בורא נפשות': 'borE nefaSOt',
        'על המחיה': 'al hamixyA',
        'על הגפן': 'al hagEfen',
        'על העץ': "al ha'Ec",
        'לא מברכים ברכה אחרונה': 'lO mevarxIm braxA axaronA',
        'כזית': 'kezAyit',
        'רביעית': 'revi' + "'" + 'It',
        'כביצה': 'kebeycA',
        'שיעור לוג': 'Si' + "'" + 'Ur lOg',
        'כדי אכילת פרס': 'kedEy axilAt prAs',
        'כדי שתיית רביעית': 'kedEy StiyAt revi' + "'" + 'It',
        'על העץ ובורא נפשות': "al ha'Ec uvorE nefaSOt",
        'על המחיה ועל הגפן': 'al hamixyA ve' + "'" + 'al hagEfen',
        'עשר דקות קבועות': 'Eser dakOt kvu' + "'" + 'Ot',
        'שעה שלמה': 'Sa' + "'" + 'A SlemA',
        # KOSHER_KITCHEN (#76)
        'בשרי': 'besarI',
        'חלבי': 'xalavI',
        'פרווה': 'pArve',
        'כף בשרית': 'kAf besarIt',
        'כף חלבית': 'kAf xalavIt',
        'כף לפסח בלבד': 'kAf lepEsax bilvAd',
        'כף חד פעמית בלבד': 'kAf xAd pe' + "'" + 'amIt bilvAd',
        'צלחת חלבית': 'calAxat xalavIt',
        'צלחת בשרית': 'calAxat besarIt',
        'צלחת של בשר וגבינה': 'calAxat Sel basAr ugvinA',
        'קערת בשר חמה': 'ke' + "'" + 'arAt basAr xamA',
        'מותר לאכול יחד': 'mutAr le' + "'" + 'exOl yAxad',
        'אסור לערבב בשר וחלב': 'asUr le' + "'" + 'arbEv basAr vexalAv',
        'מותר בצלחת בשרית או חלבית': 'mutAr becalAxat besarIt O xalavIt',
        'שש שעות לפי מנהג רוב ישראל': 'SES Sa' + "'" + 'Ot lefI minhAg rOv yisra' + "'" + 'El',
        'חמש דקות בלבד': 'xamES dakOt bilvAd',
        'יממה שלמה': 'yemamA SlemA',
        'אין צורך להמתין כלל': 'Eyn cOrex lehamtIn klAl',
        'אחרי קינוח והדחת הפה': 'axarEy kinUax vahadaxAt hapE',
        'אחרי עשרים וארבע שעות': 'axarEy esrIm ve' + "'" + 'arbA Sa' + "'" + 'Ot',
        'אסור לאכול בשר באותו יום': 'asUr le' + "'" + 'exOl basAr be' + "'" + 'otO yOm',
        'רק למחרת בבוקר': 'rAk lamoxorAt babOker',
        'ממתינים כמו אחרי בשר': 'mamtinIm kmO axarEy basAr',
        'אוכלים מיד בלי קינוח': 'oxlIm miyAd blI kinUax',
        'היא נחשבת פרווה': 'hI nexSEvet pArve',
        'אסור לאכול אותה כלל': 'asUr le' + "'" + 'exOl otA klAl',
        'פרווה שיוצר בקו חלבי נקי': 'pArve SeyucAr bekAv xalavI nakI',
        'מכיל בשר וחלב יחד': 'mexIl basAr vexalAv yAxad',
        'מכיל חלב ממש': 'mexIl xalAv mamAS',
        'מותר לאוכלו יחד עם בשר': 'mutAr le' + "'" + 'oxlO yAxad Im basAr',
        'כשר פרווה': 'kaSEr pArve',
        'כשר חלבי': 'kaSEr xalavI',
        'כשר בשרי': 'kaSEr besarI',
        'בחזקת חלבי': 'bexezkAt xalavI',
        'מותר לאוכלו עם חלב': 'mutAr le' + "'" + 'oxlO Im xalAv',
        'אין אוכלים לכתחילה עם חלב': 'Eyn oxlIm lexatxilA Im xalAv',
        'התבשיל אסור בהנאה': 'hatavSIl asUr behana' + "'" + 'A',
        'הסיר נפסל לעולם': 'hasIr nifsAl le' + "'" + 'olAm',
        'הגעלה במים רותחים': 'hag' + "'" + 'alA bemAyim rotxIm',
        'ליבון באש': 'libUn ba' + "'" + 'ES',
        'אין לו תקנה בהגעלה': 'Eyn lO takanA behag' + "'" + 'alA',
        'שטיפה במים קרים בלבד': 'StifA bemAyim karIm bilvAd',
        'כבולעו כך פולטו': 'kevol' + "'" + 'O kAx poltO',
        'נותן טעם לפגם': 'notEn tA' + "'" + 'am lifgAm',
        'איסור מדרבנן': 'isUr miderabanAn',
        'איסור מדאורייתא': 'isUr mide' + "'" + 'orAyta',
        'מותר לכתחילה': 'mutAr lexatxilA',
        'בטל בשישים': 'batEl beSiSIm',
        'בטל בשניים': 'batEl biSnAyim',
        'בטל בעשרה': 'batEl be' + "'" + 'asarA',
        'אינו בטל לעולם': 'eynO batEl le' + "'" + 'olAm',
        'אכילה, בישול והנאה': 'axilA, biSUl vahana' + "'" + 'A',
        'אכילה בלבד': 'axilA bilvAd',
        'בישול בלבד': 'biSUl bilvAd',
        'הנאה בלבד': 'hana' + "'" + 'A bilvAd',
        # KOSHER_SIGNS (#86)
        'כשר': 'kaSEr',
        'לא כשר': 'lO kaSEr',
        'טמא מפורש בתורה': 'tamE meforAS batorA',
        'כשר במסורת': 'kaSEr bamasOret',
        'מפריסת פרסה ומעלת גרה': 'mafrisAt parsA uma' + "'" + 'alAt gerA',
        'סנפיר וקשקשת': 'snapIr vekaskEset',
        'קרניים וזנב ארוך': 'karnAyim vezanAv arOx',
        'כנפיים ומקור חד': 'knafAyim umakOr xAd',
        'רגליים ארוכות ופרווה': 'raglAyim arukOt uparvA',
        'מפריס פרסה ואינו מעלה גרה': 'mafrIs parsA ve' + "'" + 'eynO ma' + "'" + 'alE gerA',
        'מעלה גרה ואינו מפריס פרסה': 'ma' + "'" + 'alE gerA ve' + "'" + 'eynO mafrIs parsA',
        'יש לו שני סימני כשרות': 'yES lO SnEy simanEy kaSrUt',
        'אין לו אף סימן כשרות': 'Eyn lO Af simAn kaSrUt',
        'כל שיש לו קשקשת יש לו סנפיר': 'kOl SeyES lO kaskEset yES lO snapIr',
        'כל שיש לו סנפיר יש לו קשקשת': 'kOl SeyES lO snapIr yES lO kaskEset',
        'די בסנפיר בלבד ללא קשקשת': 'dAy besnapIr bilvAd lelO kaskEset',
        'כל יצורי הים כשרים': 'kOl yecurEy hayAm kSerIm',
        'אוכלים עוף רק לפי מסורת': 'oxlIm Of rAk lefI masOret',
        'די בסימן אחד בלבד בעוף': 'dAy besimAn exAd bilvAd ba' + "'" + 'Of',
        'כל העופות כשרים מן התורה': 'kOl ha' + "'" + 'ofOt kSerIm min hatorA',
        'אין עופות כשרים כלל': 'Eyn ofOt kSerIm klAl',
        'אינו דורס, אצבע יתרה, זפק וקורקבן נקלף': 'eynO dorEs, ecbA yeterA, zEfek vekorkevAn niklAf',
        'מקור ארוך ונוצות לבנות': 'makOr arOx venocOt levanOt',
        'יכולת שחייה וצלילה': 'yexOlet sxiyA veclilA',
        'שירה נעימה בבוקר': 'SirA ne' + "'" + 'imA babOker',
        'אינו מיוצר מגוף הדבורה אלא מצוף': 'eynO meyucAr migUf hadvorA Ela micUf',
        'כי הדבורה היא בעל חיים טהור': 'kI hadvorA hI bA' + "'" + 'al xayIm tahOr',
        'כי הוא מבושל בשמש': 'kI hU mevuSAl baSEmeS',
        'כי אין לו טעם מתוק': 'kI Eyn lO tA' + "'" + 'am matOk',
        'היוצא מן הטמא טמא': 'hayocE min hatamE tamE',
        'היוצא מן הטהור טהור': 'hayocE min hatahor tahOr',
        'קצה אחד חד ואחד עגול': 'kacE exAd xAd ve' + "'" + 'exAd agOl',
        'שני קצוות חדים מאוד': 'SnEy kcAvot xadIm me' + "'" + 'Od',
        'שני קצוות עגולים שווים': 'SnEy kcAvot agulIm SavIm',
        'קליפה ירוקה ועבה': 'klipA yerukA ve' + "'" + 'avA',
        'חלבון מבחוץ וחלמון מבפנים': 'xelbOn mibaxUc vexelmOn mibifnIm',
        'חלמון מבחוץ וחלבון מבפנים': 'xelmOn mibaxUc vexelbOn mibifnIm',
        'שני חלמונים בכל ביצה': 'SnEy xelmonIm bexOl beycA',
        'בלי חלבון כלל': 'blI xelbOn klAl',
        'שנקלפים בלי לקרוע את העור': 'SeniklafIm blI likrO' + "'" + 'a Et ha' + "'" + 'Or',
        'שצבעם כסוף ומבריק': 'Seciv' + "'" + 'Am kasUf umavrIk',
        'שגודלם גדול ממטבע': 'SegodlAm gadOl mimatbE' + "'" + 'a',
        'שגדלים רק על הזנב': 'SegdelIm rAk al hazanAv',
        'כי הטמאים מועטים ונוח למנותם': 'kI hatme' + "'" + 'Im mu' + "'" + 'atIm venOax limnotAm',
        'כי התורה לא הזכירה עופות': 'kI hatorA lO hizkIra ofOt',
        'כי כל העופות טמאים': 'kI kOl ha' + "'" + 'ofOt tme' + "'" + 'Im',
        'כי אין סימנים לעופות כלל': 'kI Eyn simanIm la' + "'" + 'ofOt klAl',
    }
    # Fix typo in tahOr stress above before using.
    choice_ipa['היוצא מן הטהור טהור'] = 'hayocE min hatahOr tahOr'

    def register(ans, others):
        for c in (ans, *others):
            assert c in choice_ipa, f'Missing IPA for choice: {c}'
            previews[c] = choice_ipa[c]

    # 1. AFTER_BLESSING (#74) — שו"ע או"ח קפ"ד, ר"ב, ר"ח, ר"י
    ab_little = [
        ('bread', 'פרוסת לחם כזית', 'prusAt lExem kezAyit', 'על לחם בכמות כזית מברכים ברכת המזון (דברים ח׳ י׳, או״ח קפ״ד).',
         'ברכת המזון', ['מעין שלוש', 'בורא נפשות'], 'art:food_bread'),
        ('challah', 'פרוסת חלה כזית', 'prusAt xalA kezAyit', 'חלה היא פת גמורה וברכתה האחרונה ברכת המזון (או״ח קפ״ד).',
         'ברכת המזון', ['מעין שלוש', 'בורא נפשות'], 'art:food_bread'),
        ('pita', 'חצי פיתה כזית', 'xacI pIta kezAyit', 'על פיתה בכמות כזית מברכים ברכת המזון (או״ח קפ״ד).',
         'ברכת המזון', ['מעין שלוש', 'בורא נפשות'], '-'),
        ('cake', 'פרוסת עוגת חיטה כזית', 'prusAt ugAt xitA kezAyit', 'על מאפה מחמשת מיני דגן מברכים מעין שלוש (או״ח ר״ח).',
         'מעין שלוש', ['ברכת המזון', 'בורא נפשות'], '-'),
        ('pasta', 'קערית אטריות חיטה כזית', 'ke' + "'" + 'arIt itriyOt xitA kezAyit', 'אטריות מחיטה הן ממיני דגן וברכתן האחרונה מעין שלוש (או״ח ר״ח).',
         'מעין שלוש', ['ברכת המזון', 'בורא נפשות'], 'art:food_noodles'),
        ('grape_juice', 'כוס מיץ ענבים רביעית', 'kOs mIc anavIm revi' + "'" + 'It', 'על יין ומיץ ענבים בכמות רביעית מברכים מעין שלוש (או״ח ר״ח).',
         'מעין שלוש', ['ברכת המזון', 'בורא נפשות'], 'art:food_juice'),
        ('grapes', 'אשכול ענבים כזית', 'eSkOl anavIm kezAyit', 'ענבים הם משבעת המינים וברכתם האחרונה מעין שלוש (או״ח ר״ח).',
         'מעין שלוש', ['ברכת המזון', 'בורא נפשות'], 'art:color_purple'),
        ('pomegranate', 'גרעיני רימון כזית', 'gar' + "'" + 'inEy rimOn kezAyit', 'רימון הוא מפירות שבעת המינים וברכתו האחרונה מעין שלוש (או״ח ר״ח).',
         'מעין שלוש', ['ברכת המזון', 'בורא נפשות'], 'art:color_red'),
        ('dates', 'שני תמרים כזית', 'SnEy tmarIm kezAyit', 'תמרים הם מפירות שבעת המינים וברכתם האחרונה מעין שלוש (או״ח ר״ח).',
         'מעין שלוש', ['ברכת המזון', 'בורא נפשות'], '-'),
        ('apple', 'תפוח עץ כזית', 'tapUax Ec kezAyit', 'תפוח אינו משבעת המינים ולכן מברכים אחריו בורא נפשות (או״ח ר״ז).',
         'בורא נפשות', ['ברכת המזון', 'מעין שלוש'], 'art:color_green'),
        ('banana', 'בננה שלמה כזית', 'banAna SlemA kezAyit', 'אחרי בננה מברכים בורא נפשות (או״ח ר״ז).',
         'בורא נפשות', ['ברכת המזון', 'מעין שלוש'], 'art:fruit_banana'),
        ('cucumber', 'מלפפון טרי כזית', 'melafefOn tarI kezAyit', 'אחרי ירקות בכמות כזית מברכים בורא נפשות (או״ח ר״ז).',
         'בורא נפשות', ['ברכת המזון', 'מעין שלוש'], 'art:food_cucumber'),
        ('water', 'כוס מים קרים רביעית', 'kOs mAyim karIm revi' + "'" + 'It', 'אחרי שתיית רביעית מים מברכים בורא נפשות (או״ח ר״ז).',
         'בורא נפשות', ['ברכת המזון', 'מעין שלוש'], 'art:color_blue'),
        ('milk', 'כוס חלב קר רביעית', 'kOs xalAv kAr revi' + "'" + 'It', 'אחרי שתיית רביעית חלב מברכים בורא נפשות (או״ח ר״ז).',
         'בורא נפשות', ['ברכת המזון', 'מעין שלוש'], 'art:food_milk'),
    ]
    for grp, text, sound, clue, ans, others, extra in ab_little:
        register(ans, others)
        add('after_blessing', '1', grp, 'after_blessing', text, sound, clue, ans, others, extra)

    ab_big = [
        ('big_cake', 'כזית עוגת חיטה בפני עצמה', 'kezAyit ugAt xitA bifnEy acmA', 'על חמשת מיני דגן מברכים מעין שלוש בנוסח על המחיה (או״ח ר״ח).',
         'על המחיה', ['על הגפן', 'על העץ', 'בורא נפשות'], '-'),
        ('big_pasta', 'כזית אטריות חיטה בפני עצמן', 'kezAyit itriyOt xitA bifnEy acmAn', 'אטריות מבושלות מחיטה: מעין שלוש בנוסח על המחיה (או״ח ר״ח).',
         'על המחיה', ['על הגפן', 'על העץ', 'בורא נפשות'], 'art:food_noodles'),
        ('big_wine', 'רביעית מיץ ענבים ברצף', 'revi' + "'" + 'It mIc anavIm berEcef', 'על יין ומיץ ענבים מברכים מעין שלוש בנוסח על הגפן (או״ח ר״ח).',
         'על הגפן', ['על המחיה', 'על העץ', 'בורא נפשות'], 'art:food_juice'),
        ('big_grapes', 'כזית ענבים בפני עצמם', 'kezAyit anavIm bifnEy acmAm', 'ענבים הם מפירות שבעת המינים: על העץ (או״ח ר״ח י׳).',
         'על העץ', ['על הגפן', 'על המחיה', 'בורא נפשות'], 'art:color_purple'),
        ('big_pomegranate', 'כזית רימון בפני עצמו', 'kezAyit rimOn bifnEy acmO', 'רימון הוא מחמשת פירות שבעת המינים: על העץ (או״ח ר״ח י׳).',
         'על העץ', ['על המחיה', 'על הגפן', 'בורא נפשות'], 'art:color_red'),
        ('big_fig', 'כזית תאנה בפני עצמה', 'kezAyit te' + "'" + 'enA bifnEy acmA', 'תאנה היא מפירות שבעת המינים וברכתה האחרונה על העץ (או״ח ר״ח י׳).',
         'על העץ', ['על המחיה', 'על הגפן', 'בורא נפשות'], '-'),
        ('big_olive', 'כזית זיתים בפני עצמם', 'kezAyit zeytIm bifnEy acmAm', 'זית הוא מפירות שבעת המינים וברכתו האחרונה על העץ (או״ח ר״ח י׳).',
         'על העץ', ['על המחיה', 'על הגפן', 'בורא נפשות'], '-'),
        ('big_apple', 'כזית תפוח עץ בפני עצמו', 'kezAyit tapUax Ec bifnEy acmO', 'תפוח גדל על העץ אך אינו משבעת המינים ולכן ברכתו בורא נפשות (או״ח ר״ז).',
         'בורא נפשות', ['על העץ', 'על המחיה', 'לא מברכים ברכה אחרונה'], 'art:color_green'),
        ('big_pear', 'כזית אגס בפני עצמו', 'kezAyit agAs bifnEy acmO', 'אגס אינו משבעת המינים ולכן מברכים אחריו בורא נפשות (או״ח ר״ז).',
         'בורא נפשות', ['על העץ', 'על המחיה', 'לא מברכים ברכה אחרונה'], 'art:fruit_pear'),
        ('big_bread', 'כזית לחם בפני עצמו', 'kezAyit lExem bifnEy acmO', 'על אכילת כזית לחם מברכים ברכת המזון (או״ח קפ״ד).',
         'ברכת המזון', ['על המחיה', 'בורא נפשות', 'לא מברכים ברכה אחרונה'], 'art:food_bread'),
        ('big_solid_shiur', 'מהו השיעור המחייב ברכה אחרונה במאכל מוצק?', 'mAhu haSi' + "'" + 'Ur hamexayEv braxA axaronA bema' + "'" + 'axAl mucAk?', 'במאכלים מוצקים השיעור לברכה אחרונה הוא כזית (שו״ע או״ח ר״י א׳).',
         'כזית', ['רביעית', 'כביצה', 'שיעור לוג'], '-'),
        ('big_drink_shiur', 'מהו השיעור המחייב ברכה אחרונה במשקה?', 'mAhu haSi' + "'" + 'Ur hamexayEv braxA axaronA bemaSkE?', 'במשקאות השיעור לברכה אחרונה הוא רביעית (שו״ע או״ח ר״י א׳).',
         'רביעית', ['כזית', 'כביצה', 'שיעור לוג'], 'art:color_blue'),
        ('big_less_solid', 'אכל פחות מכזית עוגה בפני עצמה', 'axAl paxOt mikezAyit ugA bifnEy acmA', 'פחות מכזית מאכל אינו מחייב ברכה אחרונה (שו״ע או״ח ר״י א׳).',
         'לא מברכים ברכה אחרונה', ['על המחיה', 'בורא נפשות', 'ברכת המזון'], '-'),
        ('big_less_drink', 'שתה פחות מרביעית מים קרים', 'SatA paxOt mirevi' + "'" + 'It mAyim karIm', 'פחות מרביעית משקה אינו מחייב ברכה אחרונה (שו״ע או״ח ר״י א׳).',
         'לא מברכים ברכה אחרונה', ['בורא נפשות', 'על הגפן', 'על המחיה'], 'art:color_blue'),
    ]
    for grp, text, sound, clue, ans, others, extra in ab_big:
        register(ans, others)
        add('after_blessing', '2', grp, 'after_blessing', text, sound, clue, ans, others, extra)

    ab_teen = [
        ('teen_rice', 'אכל כזית אורז מבושל בפני עצמו', 'axAl kezAyit Orez mevuSAl bifnEy acmO', 'יוצא דופן מוסכם (שו״ע או״ח ר״ח ז׳): על אורז מברכים מזונות ולבסוף בורא נפשות.',
         'בורא נפשות', ['על המחיה', 'ברכת המזון', 'לא מברכים ברכה אחרונה'], '-'),
        ('teen_meal_apple', 'אכל כזית לחם ובתוך הסעודה אכל תפוח', 'axAl kezAyit lExem uvetOx hase' + "'" + 'udA axAl tapUax', 'ברכת המזון פוטרת את כל המאכלים והמשקאות שבתוך סעודת הלחם (או״ח קע״ז א׳).',
         'ברכת המזון', ['על העץ ובורא נפשות', 'בורא נפשות', 'על המחיה'], 'art:food_bread'),
        ('teen_date_apple', 'אכל כזית תמר וכזית תפוח שלא בסעודת לחם', 'axAl kezAyit tamAr uxezAyit tapUax SelO bise' + "'" + 'udAt lExem', 'תמר טעון על העץ ותפוח טעון בורא נפשות, ואין אחת פוטרת את חברתה (או״ח ר״ח י״ג).',
         'על העץ ובורא נפשות', ['על העץ', 'בורא נפשות', 'ברכת המזון'], 'art:color_green'),
        ('teen_cake_wine', 'אכל כזית עוגת חיטה ושתה רביעית יין ברצף', 'axAl kezAyit ugAt xitA veSatA revi' + "'" + 'It yAyin berEcef', 'משלבים בברכת מעין שלוש אחת את על המחיה ועל הגפן (שו״ע או״ח ר״ח י״ג).',
         'על המחיה ועל הגפן', ['ברכת המזון', 'בורא נפשות', 'על העץ ובורא נפשות'], 'art:food_juice'),
        ('teen_slow_solid', 'אכל כזית תפוח באיטיות במשך שעה שלמה', 'axAl kezAyit tapUax be' + "'" + 'itiyUt bemESex Sa' + "'" + 'A SlemA', 'כאשר אכילת הכזית נמשכת מעבר לזמן כדי אכילת פרס, לא מברכים ברכה אחרונה (או״ח ר״י א׳).',
         'לא מברכים ברכה אחרונה', ['בורא נפשות', 'על העץ', 'על המחיה'], 'art:color_green'),
        ('teen_slow_drink', 'שתה רביעית מים קרים בהפסקות ארוכות מאוד', 'SatA revi' + "'" + 'It mAyim karIm behafsakOt arukOt me' + "'" + 'Od', 'שתייה מעבר לזמן כדי שתיית רביעית אינה מחייבת ברכה אחרונה (או״ח ר״י א׳).',
         'לא מברכים ברכה אחרונה', ['בורא נפשות', 'על הגפן', 'ברכת המזון'], 'art:color_blue'),
        ('teen_solid_time', 'מהו זמן השיעור לאכילת כזית לברכה אחרונה?', 'mAhu zmAn haSi' + "'" + 'Ur la' + "'" + 'axilAt kezAyit livraxA axaronA?', 'זמן אכילת כזית לברכה אחרונה נקרא כדי אכילת פרס (שו״ע או״ח ר״י א׳).',
         'כדי אכילת פרס', ['כדי שתיית רביעית', 'עשר דקות קבועות', 'שעה שלמה'], '-'),
        ('teen_drink_time', 'מהו זמן השיעור לשתיית רביעית לברכה אחרונה?', 'mAhu zmAn haSi' + "'" + 'Ur liStiyAt revi' + "'" + 'It livraxA axaronA?', 'זמן שתיית רביעית לברכה אחרונה נקרא כדי שתיית רביעית (שו״ע או״ח ר״י א׳).',
         'כדי שתיית רביעית', ['כדי אכילת פרס', 'עשר דקות קבועות', 'שעה שלמה'], '-'),
        ('teen_olive_fig', 'אכל כזית זיתים וכזית תאנים בפני עצמם', 'axAl kezAyit zeytIm uxezAyit te' + "'" + 'enIm bifnEy acmAm', 'שניהם מפירות שבעת המינים ולכן ברכה אחת של על העץ פוטרת את שניהם (או״ח ר״ח י׳).',
         'על העץ', ['על העץ ובורא נפשות', 'בורא נפשות', 'על המחיה'], '-'),
        ('teen_cold_water', 'שתה רביעית מים קרים ברצף מחוץ לסעודה', 'SatA revi' + "'" + 'It mAyim karIm berEcef mixUc lase' + "'" + 'udA', 'רביעית מים קרים הנשתית ברצף מחייבת בורא נפשות (או״ח ר״ז, ר״י).',
         'בורא נפשות', ['לא מברכים ברכה אחרונה', 'על הגפן', 'על המחיה'], 'art:color_blue'),
        ('teen_matza', 'אכל כזית מצה בפני עצמה', 'axAl kezAyit macA bifnEy acmA', 'מצה היא פת גמורה ממיני דגן וברכתה האחרונה ברכת המזון (או״ח קס״ח).',
         'ברכת המזון', ['על המחיה', 'בורא נפשות', 'לא מברכים ברכה אחרונה'], '-'),
    ]
    for grp, text, sound, clue, ans, others, extra in ab_teen:
        register(ans, others)
        add('after_blessing', '3', grp, 'after_blessing', text, sound, clue, ans, others, extra)

    # 2. KOSHER_KITCHEN (#76) — שו"ע יו"ד פ"ז–צ"ז, רמ"א ופוסקים
    kk_baby = [
        ('baby_milk', 'כוס חלב', 'kOs xalAv', 'חלב שייך לחלק החלבי במטבח (יו״ד פ״ז).', 'חלבי', ['בשרי'], 'art:food_milk'),
        ('baby_yogurt', 'גביע יוגורט', 'gavI' + "'" + 'a yOgurt', 'יוגורט עשוי מחלב ולכן הוא חלבי (יו״ד פ״ז).', 'חלבי', ['בשרי'], 'art:shelf_yogurt'),
        ('baby_white_cheese', 'גבינה לבנה', 'gvinA levanA', 'גבינה לבנה עשויה מחלב ולכן היא חלבית.', 'חלבי', ['בשרי'], '-'),
        ('baby_yellow_cheese', 'גבינה צהובה', 'gvinA cehubA', 'גבינה צהובה היא מאכל חלבי.', 'חלבי', ['בשרי'], '-'),
        ('baby_butter', 'חמאה', 'xem' + "'" + 'A', 'חמאה עשויה משמנת חלב ולכן היא חלבית.', 'חלבי', ['בשרי'], '-'),
        ('baby_chicken', 'עוף צלוי', 'Of calUy', 'עוף שייך לחלק הבשרי במטבח (יו״ד פ״ז ג׳).', 'בשרי', ['חלבי'], '-'),
        ('baby_schnitzel', 'שניצל עוף', 'SnIcel Of', 'שניצל עוף הוא מאכל בשרי.', 'בשרי', ['חלבי'], '-'),
        ('baby_meatball', 'קציצת בשר', 'kcicAt basAr', 'קציצת בשר היא מאכל בשרי.', 'בשרי', ['חלבי'], '-'),
        ('baby_soup', 'מרק עוף', 'marAk Of', 'מרק שבושל עם עוף הוא בשרי.', 'בשרי', ['חלבי'], '-'),
        ('baby_beef', 'תבשיל בקר', 'tavSIl bakAr', 'בשר בקר הוא מאכל בשרי.', 'בשרי', ['חלבי'], '-'),
    ]
    for grp, text, sound, clue, ans, others, extra in kk_baby:
        register(ans, others)
        add('kosher_kitchen', '0', grp, 'kosher_kitchen', text, sound, clue, ans, others, extra)

    kk_little = [
        ('lit_apple', 'תפוח ירוק', 'tapUax yarOk', 'פירות הם פרווה ואינם בשריים ואינם חלביים.', 'פרווה', ['בשרי', 'חלבי'], 'art:color_green'),
        ('lit_cucumber', 'מלפפון טרי', 'melafefOn tarI', 'ירקות טריים הם פרווה.', 'פרווה', ['בשרי', 'חלבי'], 'art:food_cucumber'),
        ('lit_tomato', 'עגבנייה אדומה', 'agvaniyA adumA', 'ירקות הם פרווה ומותרים עם בשר או עם חלב.', 'פרווה', ['בשרי', 'חלבי'], 'art:food_tomato'),
        ('lit_egg', 'ביצה קשה', 'beycA kaSA', 'ביצה של תרנגולת היא פרווה (יו״ד פ״ז ה׳).', 'פרווה', ['בשרי', 'חלבי'], 'art:food_egg'),
        ('lit_bread', 'לחם רגיל', 'lExem ragIl', 'לחם רגיל מקמח ומים הוא פרווה (יו״ד צ״ז א׳).', 'פרווה', ['בשרי', 'חלבי'], 'art:food_bread'),
        ('lit_banana', 'בננה צהובה', 'banAna cehubA', 'פירות טבעיים הם פרווה.', 'פרווה', ['בשרי', 'חלבי'], 'art:fruit_banana'),
        ('lit_water', 'כוס מים', 'kOs mAyim', 'מים הם פרווה.', 'פרווה', ['בשרי', 'חלבי'], 'art:color_blue'),
        ('lit_fish', 'דג אמנון אפוי', 'dAg amnOn afUy', 'דג הוא פרווה (יו״ד פ״ז ג׳).', 'פרווה', ['בשרי', 'חלבי'], '-'),
        ('lit_milk', 'כוס חלב', 'kOs xalAv', 'חלב הוא מאכל חלבי ואסור לערבבו עם בשר.', 'חלבי', ['בשרי', 'פרווה'], 'art:food_milk'),
        ('lit_yogurt', 'גביע יוגורט', 'gavI' + "'" + 'a yOgurt', 'יוגורט עשוי מחלב ולכן הוא חלבי.', 'חלבי', ['בשרי', 'פרווה'], 'art:shelf_yogurt'),
        ('lit_chicken', 'שניצל עוף', 'SnIcel Of', 'עוף הוא בשרי ואינו מתערבב עם חלב.', 'בשרי', ['חלבי', 'פרווה'], '-'),
        ('lit_meatball', 'קציצת בקר', 'kcicAt bakAr', 'בשר בקר הוא בשרי.', 'בשרי', ['חלבי', 'פרווה'], '-'),
        ('lit_combo_bad', 'עוף צלוי יחד עם גבינה צהובה בצלחת אחת', 'Of calUy yAxad Im gvinA cehubA becalAxat axAt', 'מפרידים בין בשר ועוף לבין מאכלי חלב (שו״ע יו״ד פ״ז).',
         'אסור לערבב בשר וחלב', ['מותר לאכול יחד', 'מותר בצלחת בשרית או חלבית'], '-'),
    ]
    for grp, text, sound, clue, ans, others, extra in kk_little:
        register(ans, others)
        add('kosher_kitchen', '1', grp, 'kosher_kitchen', text, sound, clue, ans, others, extra)

    kk_big = [
        ('big_meat_spoon', 'באיזו כף בוחשים סיר חם של מרק עוף?', 'be' + "'" + 'Eyzo kAf boxaSIm sIr xAm Sel marAk Of?', 'משתמשים בכלי בשרי לסיר בשרי כדי שלא לערבב טעמים (יו״ד צ״ג).',
         'כף בשרית', ['כף חלבית', 'כף לפסח בלבד', 'כף חד פעמית בלבד'], '-'),
        ('big_dairy_plate', 'באיזו צלחת מגישים פיצה חמה עם גבינה?', 'be' + "'" + 'Eyzo calAxat magiSIm pIca xamA Im gvinA?', 'מאכל חלבי חם מגישים בצלחת חלבית.',
         'צלחת חלבית', ['צלחת בשרית', 'צלחת של בשר וגבינה', 'קערת בשר חמה'], '-'),
        ('big_pareve_plate', 'היכן מותר להגיש סלט ירקות פרווה?', 'heyxAn mutAr lehagIS salAt yerakOt pArve?', 'מאכל פרווה מותר לצרף לארוחה בשרית או לארוחה חלבית.',
         'מותר בצלחת בשרית או חלבית', ['אסור לערבב בשר וחלב', 'צלחת חלבית', 'צלחת בשרית'], 'art:food_tomato'),
        ('big_wait_meat', 'כמה זמן ממתינים אחרי בשר או עוף לפני חלב לפי מנהג רוב ישראל?', 'kAma zmAn mamtinIm axarEy basAr O Of lifnEy xalAv lefI minhAg rOv yisra' + "'" + 'El?', 'שו״ע יו״ד פ״ט א׳: שש שעות לפי מנהג רוב ישראל (וקיימים גם מנהגים של 3 שעות ושעה).',
         'שש שעות לפי מנהג רוב ישראל', ['חמש דקות בלבד', 'יממה שלמה', 'אין צורך להמתין כלל'], '-'),
        ('big_wait_milk', 'אחרי שתיית חלב רגיל, מתי מותר לאכול בשר?', 'axarEy StiyAt xalAv ragIl, matAy mutAr le' + "'" + 'exOl basAr?', 'אחרי חלב רגיל שאינו גבינה קשה די בקינוח והדחת הפה (שו״ע יו״ד פ״ט ב׳).',
         'אחרי קינוח והדחת הפה', ['אחרי עשרים וארבע שעות', 'אסור לאכול בשר באותו יום', 'רק למחרת בבוקר'], 'art:food_milk'),
        ('big_hard_cheese', 'מה דין אכילת בשר אחרי גבינה קשה מיושנת לפי הרמ״א?', 'mA dIn axilAt basAr axarEy gvinA kaSA meyuSEnet lefI haramA?', 'הרמ״א (יו״ד פ״ט ב׳) ורבים מהפוסקים מחמירים להמתין אחרי גבינה קשה מיושנת כמו אחרי בשר.',
         'ממתינים כמו אחרי בשר', ['אוכלים מיד בלי קינוח', 'היא נחשבת פרווה', 'אסור לאכול אותה כלל'], '-'),
        ('big_chezkat', 'מה פירוש הסימון בחזקת חלבי על אריזת מזון?', 'mA perUS hasimUn bexezkAt xalavI al arizAt mazOn?', 'בחזקת חלבי: מוצר פרווה שיוצר בכלים חלביים נקיים; אין לאוכלו יחד עם בשר.',
         'פרווה שיוצר בקו חלבי נקי', ['מכיל בשר וחלב יחד', 'מכיל חלב ממש', 'מותר לאוכלו יחד עם בשר'], '-'),
        ('big_label_pareve', 'איזו תווית מתאימה לריבת תותים ללא חלב וללא בשר?', 'Eyzo tavIt mat' + "'" + 'imA leribAt tutIm lelO xalAv ulelO basAr?', 'מוצר שאינו מכיל חלב או בשר ויוצר בקו פרווה מסומן כשר פרווה.',
         'כשר פרווה', ['כשר חלבי', 'כשר בשרי', 'בחזקת חלבי'], 'art:fruit_strawberry'),
        ('big_label_dairy', 'איזו תווית מתאימה לשוקולד המכיל אבקת חלב?', 'Eyzo tavIt mat' + "'" + 'imA leSokolAd hamexIl avkAt xalAv?', 'אבקת חלב הופכת את המוצר לחלבי ממש.',
         'כשר חלבי', ['כשר פרווה', 'כשר בשרי', 'בחזקת חלבי'], '-'),
        ('big_label_meat', 'איזו תווית מתאימה לאבקת מרק עם תמצית עוף?', 'Eyzo tavIt mat' + "'" + 'imA le' + "'" + 'avkAt marAk Im tamcIt Of?', 'תמצית עוף הופכת את המוצר לבשרי.',
         'כשר בשרי', ['כשר פרווה', 'כשר חלבי', 'בחזקת חלבי'], '-'),
    ]
    for grp, text, sound, clue, ans, others, extra in kk_big:
        register(ans, others)
        add('kosher_kitchen', '2', grp, 'kosher_kitchen', text, sound, clue, ans, others, extra)

    kk_teen = [
        ('teen_nat_sa', 'תבשיל פרווה בושל בסיר בשרי נקי בן יומו, מה דינו לפי השולחן ערוך?', 'tavSIl pArve buSAl besIr besarI nakI bEn yomO, mA dinO lefI haSulxAn arUx?', 'שו״ע יו״ד צ״ה א׳: נ״ט בר נ״ט דהיתרא מותר לאוכלו אפילו עם חלב.',
         'מותר לאוכלו עם חלב', ['אין אוכלים לכתחילה עם חלב', 'התבשיל אסור בהנאה', 'הסיר נפסל לעולם'], '-'),
        ('teen_nat_rema', 'תבשיל פרווה בושל בסיר בשרי נקי בן יומו, מה דינו לכתחילה לפי הרמ״א?', 'tavSIl pArve buSAl besIr besarI nakI bEn yomO, mA dinO lexatxilA lefI haramA?', 'רמ״א יו״ד צ״ה ב׳: לכתחילה אין אוכלים אותו עם חלב, ובדיעבד אם התערב מותר.',
         'אין אוכלים לכתחילה עם חלב', ['מותר לאוכלו עם חלב', 'התבשיל אסור בהנאה', 'הסיר נפסל לעולם'], '-'),
        ('teen_hagalah', 'כיצד מכשירים סיר מתכת שבישלו בו מאכל בנוזל?', 'keycAd maxSirIm sIr matExet SebiSlU bO ma' + "'" + 'axAl benozEl?', 'כבולעו כך פולטו: כלי שבלע בבישול בנוזל מוכשר בהגעלה במים רותחים (או״ח תנ״א).',
         'הגעלה במים רותחים', ['ליבון באש', 'אין לו תקנה בהגעלה', 'שטיפה במים קרים בלבד'], '-'),
        ('teen_libun', 'כיצד מכשירים רשת צלייה או שיפוד מתכת שצלו בהם ישירות על האש?', 'keycAd maxSirIm rESet cliyA O SipUd matExet SecalU bahEm yeSirOt al ha' + "'" + 'ES?', 'כלי שבלע ישירות על האש ללא נוזל דורש ליבון באש (או״ח תנ״א ד׳).',
         'ליבון באש', ['הגעלה במים רותחים', 'אין לו תקנה בהגעלה', 'שטיפה במים קרים בלבד'], '-'),
        ('teen_earthenware', 'מה דין הכשרת כלי חרס שבלע בשר וחלב בבישול?', 'mA dIn haxSarAt klI xEres SebalA basAr vexalAv beviSUl?', 'ויקרא ו׳ כ״א, יו״ד קכ״א ה׳: לכלי חרס אין תקנה בהגעלה כי הבליעה אינה יוצאת ממנו.',
         'אין לו תקנה בהגעלה', ['הגעלה במים רותחים', 'שטיפה במים קרים בלבד', 'מותר לכתחילה'], '-'),
        ('teen_rule', 'מהו הכלל היסודי בהכשרת כלים בהלכה?', 'mAhu haklAl hayesodI behaxSarAt kelIm bahalaxA?', 'פסחים ל׳ ע״ב, או״ח תנ״א: כבולעו כך פולטו — דרך ההכשרה כדרך השימוש.',
         'כבולעו כך פולטו', ['נותן טעם לפגם', 'בטל בשישים', 'אכילה בלבד'], '-'),
        ('teen_not_ben_yomo', 'כלי בשרי נקי שלא בישלו בו עשרים וארבע שעות, כיצד נקרא הטעם הבלוע בו?', 'klI besarI nakI SelO biSlU bO esrIm ve' + "'" + 'arbA Sa' + "'" + 'Ot, keycAd nikrA hatA' + "'" + 'am habalU' + "'" + 'a bO?', 'יו״ד ק״ג ה׳: כלי שאינו בן יומו טעמו פגום ונקרא נותן טעם לפגם.',
         'נותן טעם לפגם', ['כבולעו כך פולטו', 'איסור מדאורייתא', 'בטל בשניים'], '-'),
        ('teen_poultry_dairy', 'מהו תוקף האיסור לאכול עוף בחלב?', 'mAhu tOkef ha' + "'" + 'isUr le' + "'" + 'exOl Of bexalAv?', 'חולין קי״ג ע״א, שו״ע יו״ד פ״ז ג׳: עוף בחלב אסור מדרבנן, לעומת בשר בהמה טהורה בחלב שאסור מדאורייתא.',
         'איסור מדרבנן', ['איסור מדאורייתא', 'מותר לכתחילה', 'אין לו תקנה בהגעלה'], '-'),
        ('teen_behema_dairy', 'אילו שלושה איסורים חלים מדאורייתא בבשר בהמה טהורה שנתבשל בחלב?', 'Eylu SloSA isurIm xalIm mide' + "'" + 'orAyta bivasAr behemA tehorA SenitbaSEl bexalAv?', 'שו״ע יו״ד פ״ז א׳: שלוש פעמים נאמר לא תבשל גדי בחלב אמו — לאכילה, לבישול ולהנאה.',
         'אכילה, בישול והנאה', ['אכילה בלבד', 'בישול בלבד', 'הנאה בלבד'], '-'),
        ('teen_shishim', 'טיפת חלב שנפלה בשוגג לסיר מרק בשרי גדול, באיזה יחס היא בטלה בדרך כלל?', 'tipAt xalAv SenaflA beSogEg lesIr marAk besarI gadOl, be' + "'" + 'Eyze yAxas hI betelA bedErex klAl?', 'שו״ע יו״ד צ״ח א׳: תערובת מין בשאינו מינו בטלה בשישים (ובמקרים מעשיים שואלים רב).',
         'בטל בשישים', ['בטל בשניים', 'בטל בעשרה', 'אינו בטל לעולם'], '-'),
    ]
    for grp, text, sound, clue, ans, others, extra in kk_teen:
        register(ans, others)
        add('kosher_kitchen', '3', grp, 'kosher_kitchen', text, sound, clue, ans, others, extra)

    # 3. KOSHER_SIGNS (#86) — ויקרא י"א, דברים י"ד, חולין ג' ו', נידה ו' ט', בכורות ז' ע"ב, יו"ד ע"ט–פ"ו
    ks_little = [
        ('lit_animal_rule', 'מהם שני סימני הכשרות בבהמות ובחיות?', 'mahEm SnEy simanEy hakaSrUt bivhemOt uvexayOt?', 'ויקרא י״א ג׳: מפריסת פרסה (ושוסעת שסע) ומעלת גרה.',
         'מפריסת פרסה ומעלת גרה', ['סנפיר וקשקשת', 'קרניים וזנב ארוך'], 'art:animal_cow'),
        ('lit_fish_rule', 'מהם שני סימני הכשרות בדגים?', 'mahEm SnEy simanEy hakaSrUt badagIm?', 'ויקרא י״א ט׳: כל אשר לו סנפיר וקשקשת במים.',
         'סנפיר וקשקשת', ['מפריסת פרסה ומעלת גרה', 'כנפיים ומקור חד'], '-'),
        ('lit_cow', 'פרה, מפריסת פרסה ומעלת גרה', 'parA, mafrisAt parsA uma' + "'" + 'alAt gerA', 'פרה היא בהמה טהורה בעלת שני הסימנים (דברים י״ד ד׳).',
         'כשר', ['לא כשר', 'טמא מפורש בתורה'], 'art:animal_cow'),
        ('lit_sheep', 'כבשה, מפריסת פרסה ומעלת גרה', 'kivsA, mafrisAt parsA uma' + "'" + 'alAt gerA', 'כבשה היא בהמה כשרה בעלת שני הסימנים (דברים י״ד ד׳).',
         'כשר', ['לא כשר', 'טמא מפורש בתורה'], 'art:animal_sheep'),
        ('lit_goat', 'עז, מפריסת פרסה ומעלת גרה', 'Ez, mafrisAt parsA uma' + "'" + 'alAt gerA', 'עז היא בהמה כשרה בעלת שני הסימנים (דברים י״ד ד׳).',
         'כשר', ['לא כשר', 'טמא מפורש בתורה'], 'art:animal_goat'),
        ('lit_gazelle', 'צבי, מפריס פרסה ומעלה גרה', 'cvI, mafrIs parsA uma' + "'" + 'alE gerA', 'צבי הוא מחיות הבר הכשרות המפורשות בתורה (דברים י״ד ה׳).',
         'כשר', ['לא כשר', 'טמא מפורש בתורה'], 'art:animal_gazelle'),
        ('lit_lion', 'אריה, אין לו פרסה שסועה ואינו מעלה גרה', 'aryE, Eyn lO parsA Sesu' + "'" + 'A ve' + "'" + 'eynO ma' + "'" + 'alE gerA', 'אריה הוא חיית טרף ללא סימני כשרות.',
         'לא כשר', ['כשר', 'כשר במסורת'], 'art:animal_lion'),
        ('lit_elephant', 'פיל, אינו מפריס פרסה ואינו מעלה גרה', 'pIl, eynO mafrIs parsA ve' + "'" + 'eynO ma' + "'" + 'alE gerA', 'לפיל אין שני סימני הכשרות של בהמה טהורה.',
         'לא כשר', ['כשר', 'כשר במסורת'], 'art:animal_elephant'),
        ('lit_zebra', 'זברה, פרסתה אינה שסועה ואינה מעלת גרה', 'zEbra, parsatA eynA Sesu' + "'" + 'A ve' + "'" + 'eynA ma' + "'" + 'alAt gerA', 'הזברה היא ממשפחת הסוסים ואינה כשרה.',
         'לא כשר', ['כשר', 'כשר במסורת'], 'art:animal_zebra'),
        ('lit_donkey', 'חמור, פרסתו אינה שסועה ואינו מעלה גרה', 'xamOr, parsatO eynA Sesu' + "'" + 'A ve' + "'" + 'eynO ma' + "'" + 'alE gerA', 'חמור אינו מפריס פרסה שסועה ואינו מעלה גרה.',
         'לא כשר', ['כשר', 'כשר במסורת'], 'art:animal_donkey'),
        ('lit_carp', 'דג קרפיון, בעל סנפיר וקשקשת', 'dAg karpiyOn, bA' + "'" + 'al snapIr vekaskEset', 'דג קרפיון הוא דג כשר בעל סנפיר וקשקשת (ויקרא י״א ט׳).',
         'כשר', ['לא כשר', 'טמא מפורש בתורה'], '-'),
        ('lit_salmon', 'דג סלמון, בעל סנפיר וקשקשת', 'dAg salmOn, bA' + "'" + 'al snapIr vekaskEset', 'לסלמון יש סנפיר וקשקשים כשרים (ויקרא י״א ט׳).',
         'כשר', ['לא כשר', 'טמא מפורש בתורה'], '-'),
        ('lit_shark', 'כריש, ללא קשקשים כשרים', 'karIS, lelO kaskaSIm kSerIm', 'לכריש אין קשקשת כשרה ולכן אינו כשר (יו״ד פ״ג).',
         'לא כשר', ['כשר', 'כשר במסורת'], '-'),
        ('lit_octopus', 'תמנון, ללא סנפיר וללא קשקשת', 'tamnUn, lelO snapIr ulelO kaskEset', 'לתמנון אין סנפיר ואין קשקשת ולכן הוא אסור באכילה.',
         'לא כשר', ['כשר', 'כשר במסורת'], '-'),
    ]
    for grp, text, sound, clue, ans, others, extra in ks_little:
        register(ans, others)
        add('kosher_signs', '1', grp, 'kosher_signs', text, sound, clue, ans, others, extra)

    ks_big = [
        ('big_pig', 'מה סימן הכשרות היחיד שיש לחזיר?', 'mA simAn hakaSrUt hayaxId SeyES laxazIr?', 'ויקרא י״א ז׳: החזיר מפריס פרסה ושוסע שסע, והוא גרה לא יגר — טמא הוא.',
         'מפריס פרסה ואינו מעלה גרה', ['מעלה גרה ואינו מפריס פרסה', 'יש לו שני סימני כשרות', 'אין לו אף סימן כשרות'], 'art:animal_pig'),
        ('big_camel', 'מה סימן הכשרות היחיד שיש לגמל?', 'mA simAn hakaSrUt hayaxId SeyES lagamAl?', 'ויקרא י״א ד׳: הגמל מעלה גרה ופרסה איננו מפריס — טמא הוא.',
         'מעלה גרה ואינו מפריס פרסה', ['מפריס פרסה ואינו מעלה גרה', 'יש לו שני סימני כשרות', 'אין לו אף סימן כשרות'], 'art:animal_camel'),
        ('big_hare', 'מה סימן הכשרות היחיד שיש לארנבת לפי התורה?', 'mA simAn hakaSrUt hayaxId SeyES la' + "'" + 'arnEvet lefI hatorA?', 'ויקרא י״א ו׳: הארנבת מעלת גרה היא ופרסה לא הפריסה — טמאה היא.',
         'מעלה גרה ואינו מפריס פרסה', ['מפריס פרסה ואינו מעלה גרה', 'יש לו שני סימני כשרות', 'אין לו אף סימן כשרות'], 'art:animal_rabbit'),
        ('big_hyrax', 'מה סימן הכשרות היחיד שיש לשפן לפי התורה?', 'mA simAn hakaSrUt hayaxId SeyES laSafAn lefI hatorA?', 'ויקרא י״א ה׳: השפן מעלה גרה הוא ופרסה לא יפריס — טמא הוא.',
         'מעלה גרה ואינו מפריס פרסה', ['מפריס פרסה ואינו מעלה גרה', 'יש לו שני סימני כשרות', 'אין לו אף סימן כשרות'], '-'),
        ('big_deer', 'אייל, מה סימני הכשרות שלו?', 'ayAl, mA simanEy hakaSrUt SelO?', 'דברים י״ד ה׳: אייל וצבי ויחמור — יש להם שני סימני כשרות.',
         'יש לו שני סימני כשרות', ['מפריס פרסה ואינו מעלה גרה', 'מעלה גרה ואינו מפריס פרסה', 'אין לו אף סימן כשרות'], 'art:animal_deer'),
        ('big_ibex', 'יעל, מה סימני הכשרות שלו?', 'ya' + "'" + 'El, mA simanEy hakaSrUt SelO?', 'יעל הוא חיה כשרה בעלת פרסה שסועה והעלאת גרה (דברים י״ד ה׳).',
         'יש לו שני סימני כשרות', ['מפריס פרסה ואינו מעלה גרה', 'מעלה גרה ואינו מפריס פרסה', 'אין לו אף סימן כשרות'], 'art:animal_ibex'),
        ('big_niddah_rule', 'מהו כלל חז״ל במשנה נידה על סימני הדגים?', 'mAhu klAl xazAl bamiSnA nidA al simanEy hadagIm?', 'משנה נידה ו׳ ט׳: כל שיש לו קשקשת — בידוע שיש לו סנפיר (ואין להפך).',
         'כל שיש לו קשקשת יש לו סנפיר', ['כל שיש לו סנפיר יש לו קשקשת', 'די בסנפיר בלבד ללא קשקשת', 'כל יצורי הים כשרים'], '-'),
        ('big_chicken_bird', 'תרנגול ויונה, מה דינם בכשרות העופות?', 'tarnegOl veyonA, mA dinAm bexaSrUt ha' + "'" + 'ofOt?', 'תרנגול ויונה הם עופות כשרים הידועים במסורת מדור לדור (יו״ד פ״ב).',
         'כשר במסורת', ['טמא מפורש בתורה', 'אין לו אף סימן כשרות', 'לא כשר'], '-'),
        ('big_eagle', 'נשר ועורב, מה דינם בכשרות העופות?', 'nESer ve' + "'" + 'orEv, mA dinAm bexaSrUt ha' + "'" + 'ofOt?', 'ויקרא י״א י״ג–ט״ו: הנשר והעורב מנויים במפורש בין העופות הטמאים.',
         'טמא מפורש בתורה', ['כשר במסורת', 'יש לו שני סימני כשרות', 'כשר'], '-'),
        ('big_owl', 'ינשוף וחסידה, מה דינם בכשרות העופות?', 'yanSUf vexasidA, mA dinAm bexaSrUt ha' + "'" + 'ofOt?', 'ויקרא י״א י״ז–י״ט: הינשוף והחסידה הם עופות טמאים המפורשים בתורה.',
         'טמא מפורש בתורה', ['כשר במסורת', 'יש לו שני סימני כשרות', 'כשר'], '-'),
        ('big_goose', 'אווז, מה דינו בכשרות העופות?', 'avAz, mA dinO bexaSrUt ha' + "'" + 'ofOt?', 'אווז הוא עוף טהור שנאכל במסורת ישראל (יו״ד פ״ב).',
         'כשר במסורת', ['טמא מפורש בתורה', 'לא כשר', 'אין לו אף סימן כשרות'], '-'),
        ('big_donkey_none', 'חמור, מה מצב סימני הכשרות שלו?', 'xamOr, mA macAv simanEy hakaSrUt SelO?', 'לחמור אין פרסה שסועה ואינו מעלה גרה — אין לו אף סימן כשרות.',
         'אין לו אף סימן כשרות', ['מפריס פרסה ואינו מעלה גרה', 'מעלה גרה ואינו מפריס פרסה', 'יש לו שני סימני כשרות'], 'art:animal_donkey'),
    ]
    for grp, text, sound, clue, ans, others, extra in ks_big:
        register(ans, others)
        add('kosher_signs', '2', grp, 'kosher_signs', text, sound, clue, ans, others, extra)

    ks_teen = [
        ('teen_bird_signs', 'מהם ארבעת סימני עוף טהור במשנה חולין?', 'mahEm arba' + "'" + 'At simanEy Of tahOr bamiSnA xulIn?', 'משנה חולין ג׳ ו׳, שו״ע יו״ד פ״ב ב׳: אינו דורס, אצבע יתרה, זפק וקורקבן נקלף.',
         'אינו דורס, אצבע יתרה, זפק וקורקבן נקלף', ['מקור ארוך ונוצות לבנות', 'יכולת שחייה וצלילה', 'שירה נעימה בבוקר'], '-'),
        ('teen_bird_mesorah', 'כיצד נוהגים למעשה באכילת עופות לפי הרמ״א?', 'keycAd nohagIm lema' + "'" + 'asE ba' + "'" + 'axilAt ofOt lefI haramA?', 'רמ״א יו״ד פ״ב ב׳: אין אוכלים שום עוף אלא במסורת, כי איננו בקיאים בזיהוי הדורס.',
         'אוכלים עוף רק לפי מסורת', ['די בסימן אחד בלבד בעוף', 'כל העופות כשרים מן התורה', 'אין עופות כשרים כלל'], '-'),
        ('teen_honey', 'מדוע דבש דבורים כשר אף שהדבורה טמאה?', 'madU' + "'" + 'a dvAS dvorIm kaSEr Af SehadvorA tme' + "'" + 'A?', 'בכורות ז׳ ע״ב, שו״ע יו״ד פ״א ח׳: הדבורה מכניסה צוף פרחים ואינה ממצא מגופה.',
         'אינו מיוצר מגוף הדבורה אלא מצוף', ['כי הדבורה היא בעל חיים טהור', 'כי הוא מבושל בשמש', 'כי אין לו טעם מתוק'], '-'),
        ('teen_camel_milk', 'מדוע חלב גמל אסור באכילה על פי חז״ל?', 'madU' + "'" + 'a xalAv gamAl asUr ba' + "'" + 'axilA al pI xazAl?', 'בכורות ה׳ ע״ב, שו״ע יו״ד פ״א א׳: כל היוצא מן הטמא — טמא.',
         'היוצא מן הטמא טמא', ['היוצא מן הטהור טהור', 'אינו מיוצר מגוף הדבורה אלא מצוף', 'אוכלים עוף רק לפי מסורת'], 'art:animal_camel'),
        ('teen_cow_milk', 'על איזה כלל מבוססת כשרות חלב פרה ועז?', 'al Eyze klAl mevusEset kaSrUt xalAv parA ve' + "'" + 'Ez?', 'בכורות ה׳ ע״ב, יו״ד פ״א א׳: היוצא מן הטהור — טהור.',
         'היוצא מן הטהור טהור', ['היוצא מן הטמא טמא', 'אינו מיוצר מגוף הדבורה אלא מצוף', 'כל שיש לו קשקשת יש לו סנפיר'], 'art:animal_cow'),
        ('teen_egg_shape', 'מהו סימן הצורה החיצוני של ביצת עוף טהור?', 'mAhu simAn hacurA haxiconI Sel beycAt Of tahOr?', 'חולין ס״ד ע״א, שו״ע יו״ד פ״ו א׳: לביצת עוף טהור קצה אחד חד ואחד עגול (כד).',
         'קצה אחד חד ואחד עגול', ['שני קצוות חדים מאוד', 'שני קצוות עגולים שווים', 'קליפה ירוקה ועבה'], 'art:food_egg'),
        ('teen_egg_inside', 'מהו הסימן הפנימי של ביצת עוף טהור?', 'mAhu hasimAn hapnimI Sel beycAt Of tahOr?', 'חולין ס״ד ע״א, שו״ע יו״ד פ״ו א׳: החלבון מבחוץ והחלמון מבפנים.',
         'חלבון מבחוץ וחלמון מבפנים', ['חלמון מבחוץ וחלבון מבפנים', 'שני חלמונים בכל ביצה', 'בלי חלבון כלל'], 'art:food_egg'),
        ('teen_scales_peel', 'איזה תנאי נדרש בקשקשי הדג כדי שייחשבו קשקשת כשרה?', 'Eyze tnAy nidrAS bekaskasEy hadAg kedEy SeyexaSvU kaskEset kSerA?', 'שו״ע יו״ד פ״ג א׳: קשקשים הנקלפים ביד או בכלי בלי לקרוע את עור הדג.',
         'שנקלפים בלי לקרוע את העור', ['שצבעם כסוף ומבריק', 'שגודלם גדול ממטבע', 'שגדלים רק על הזנב'], '-'),
        ('teen_why_impure_birds', 'מדוע מנתה התורה את העופות הטמאים ולא את העופות הטהורים?', 'madU' + "'" + 'a mantA hatorA Et ha' + "'" + 'ofOt hatme' + "'" + 'Im velO Et ha' + "'" + 'ofOt hatehorIm?', 'חולין ס״ג ע״ב: העופות הטמאים הם עשרים וארבעה מינים בלבד, ולכן קיצרה התורה ומנתה אותם.',
         'כי הטמאים מועטים ונוח למנותם', ['כי התורה לא הזכירה עופות', 'כי כל העופות טמאים', 'כי אין סימנים לעופות כלל'], '-'),
        ('teen_fish_rule_again', 'דג שנמצאה בו חתיכה עם קשקשים כשרים בלבד, מה ניתן להסיק על פי המשנה?', 'dAg Senimce' + "'" + 'A bO xatixA Im kaskaSIm kSerIm bilvAd, mA nitAn lehasIk al pI hamiSnA?', 'משנה נידה ו׳ ט׳, יו״ד פ״ג ג׳: כל שיש לו קשקשת — בידוע שיש לו סנפיר.',
         'כל שיש לו קשקשת יש לו סנפיר', ['כל שיש לו סנפיר יש לו קשקשת', 'די בסנפיר בלבד ללא קשקשת', 'כל יצורי הים כשרים'], '-'),
    ]
    for grp, text, sound, clue, ans, others, extra in ks_teen:
        register(ans, others)
        add('kosher_signs', '3', grp, 'kosher_signs', text, sound, clue, ans, others, extra)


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


def main():
    previews = {}
    world(previews)
    relations(previews)
    blanks()
    endings()
    reading()
    counters()
    halacha_banks(previews)
    opposites(previews)
    synonyms(previews)
    plurals(previews)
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
