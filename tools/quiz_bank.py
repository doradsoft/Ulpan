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


def mitzvot_chesed_banks(previews):
    choice_ipa = {
        # TERUMOT (#79)
        'לכהן': 'lakohEn',
        'ללוי': 'lalEvI',
        'לעני': 'la' + "'" + 'anI',
        'נאכל בטהרה בירושלים': 'ne' + "'" + 'exAl betohorA birusalAyim',
        'תרומה גדולה, מעשר ראשון, תרומת מעשר, מעשר שני או עני': 'trumA gdolA, ma' + "'" + 'asEr riSOn, trumAt ma' + "'" + 'asEr, ma' + "'" + 'asEr SenI O anI',
        'מעשר עני קודם לתרומה גדולה': 'ma' + "'" + 'asEr anI kOdem litrumA gdolA',
        'תרומת מעשר לפני מעשר ראשון': 'trumAt ma' + "'" + 'asEr lifnEy ma' + "'" + 'asEr riSOn',
        'טבל': 'tEvel',
        'חולין מתוקנים': 'xulIn metukanIm',
        'הפקר': 'hefkEr',
        'פירות וירקות שגדלו בארץ ישראל': 'perOt virakOt SegadlU be' + "'" + 'Erec yisra' + "'" + 'El',
        'פירות שגדלו בחוץ לארץ': 'perOt SegadlU bexUc la' + "'" + 'Arec',
        'רק אבנים מהשדה': 'rAk avanIm mehasadE',
        'מעשר שני': 'ma' + "'" + 'asEr SenI',
        'מעשר עני': 'ma' + "'" + 'asEr anI',
        'פטורים מתרומות ומעשרות כי הם הפקר': 'pturIm mitrumOt uma' + "'" + 'asrOt kI hEm hefkEr',
        'תרומה גדולה בלבד': 'trumA gdolA bilvAd',
        'חתיכה שהיא קצת יותר מאחד ממאה ועוטפים בכבוד': 'xatixA SehI kcAt yotEr me' + "'" + 'exAd meme' + "'" + 'A ve' + "'" + 'otfIm bexavOd',
        'מחצית מהסלסילה ואוכלים אותה': 'maxacIt mehasalsilA ve' + "'" + 'oxlIm otA',
        'זורקים את כל הפירות לפח': 'zorkIm Et kOl haperOt lapAx',
        'אין צורך להפריש דבר היום': 'Eyn cOrex lehafriS davAr hayOm',
        'עשירית, אחד מעשרה': 'asirIt, exAd me' + "'" + 'asarA',
        'חצי, אחד משניים': 'xacI, exAd miSnAyim',
        'רבע, אחד מארבעה': 'rEva, exAd me' + "'" + 'arba' + "'" + 'A',
        'שליש, אחד משלושה': 'SlIS, exAd miSloSA',
        'תרומת מעשר, עשירית מן המעשר': 'trumAt ma' + "'" + 'asEr, asirIt min hama' + "'" + 'asEr',
        'מעשר שני לירושלים': 'ma' + "'" + 'asEr SenI lirusalAyim',
        'אסור לאכול עד שמפרישים': 'asUr le' + "'" + 'exOl Ad SemafrisIm',
        'מותר לאכול מיד בלי הפרשה': 'mutAr le' + "'" + 'exOl miyAd blI hafraSA',
        'בברכה על טבל ודאי ובלי ברכה על ספק דמאי': 'bivraxA al tEvel vada' + "'" + 'I uvlI braxA al safEk demAy',
        'בברכה גם על דמאי וגם על ספק': 'bivraxA gAm al demAy vegAm al safEk',
        'לעולם אין מברכים על ההפרשה': 'le' + "'" + 'olAm Eyn mevarxIm al hahafraSA',
        'מברכים רק בחוץ לארץ': 'mevarxIm rAk bexUc la' + "'" + 'Arec',
        'פודים אותו על מטבע שווה פרוטה': 'podIm otO al matbE' + "'" + 'a SavE prutA',
        'נותנים אותו ללוי': 'notnIm otO lalevI',
        'זורקים אותו לים': 'zorkIm otO layAm',
        'אוכלים אותו בלי פדיון': 'oxlIm otO blI pidyOn',
        'עין יפה אחד מארבעים, בינונית חמישים, רעה שישים': 'Ayin yafA exAd me' + "'" + 'arba' + "'" + 'Im, beynonIt xamiSIm, ra' + "'" + 'A SiSIm',
        'עשירית מן התבואה': 'asirIt min hatvu' + "'" + 'A',
        'חצי מן היבול': 'xacI min hayevUl',
        'רבע מן התבואה': 'rEva min hatvu' + "'" + 'A',
        'חיטה אחת פוטרת את כל הכרי': 'xitA axAt potEret Et kOl hakrI',
        'חייבים בדיוק חמישים אחוז': 'xayavIm bediyUk xamiSIm axUz',
        'עשרים קילוגרם לפחות': 'esrIm kilogrAm lefaxOt',
        'רק יבול של שנת שמיטה': 'rAk yevUl Sel SnAt SmitA',
        'כי בזמננו כולנו טמאי מתים ותרומה נאכלת בטהרה': 'kI bizmanEnu kulAnu tme' + "'" + 'Ey metIm utrumA ne' + "'" + 'exElet betohorA',
        'כי התרומה אינה ראויה למאכל אדם': 'kI hatrumA eynA re' + "'" + 'uyA lema' + "'" + 'axAl adAm',
        'כי אין כהנים בזמננו': 'kI Eyn kohanIm bizmanEnu',
        'רק בגלל עלות המשלוח': 'rAk biglAl alUt hamiSlOax',
        # HANUKKIAH (#81)
        'נר אחד ושמש': 'nEr exAd veSamAS',
        'שני נרות ושמש': 'SnEy nerOt veSamAS',
        'שלושה נרות ושמש': 'SloSA nerOt veSamAS',
        'ארבעה נרות ושמש': 'arba' + "'" + 'A nerOt veSamAS',
        'חמישה נרות ושמש': 'xamiSA nerOt veSamAS',
        'שישה נרות ושמש': 'SiSA nerOt veSamAS',
        'שבעה נרות ושמש': 'Siv' + "'" + 'A nerOt veSamAS',
        'שמונה נרות ושמש': 'SmonA nerOt veSamAS',
        'השמש': 'haSamAS',
        'הנר הראשון': 'hanEr hariSOn',
        'שמונה ימים': 'SmonA yamIm',
        'חמישה ימים': 'xamiSA yamIm',
        'נס פך השמן': 'nEs pAx haSEmen',
        'יציאת מצרים': 'yeci' + "'" + 'At micrAyim',
        'מימין לשמאל': 'miyamIn lismOl',
        'משמאל לימין': 'mismOl leyamIn',
        'מהאמצע החוצה': 'meha' + "'" + 'Emca haxUca',
        'מוסיף והולך כבית הלל': 'mosIf veholEx kevEyt hilEl',
        'פוחת והולך כבית שמאי': 'poxEt veholEx kevEyt SamAy',
        'נר אחד קבוע כל השבוע': 'nEr exAd kavU' + "'" + 'a kOl haSavU' + "'" + 'a',
        'כדי שלא נשתמש באור נרות המצווה': 'kedEy SelO niStamES be' + "'" + 'Or nerOt hamicvA',
        'כדי שהחנוכייה תהיה כבדה יותר': 'kedEy SehaxanukiyA tihyE kvedA yotEr',
        'במקום הנר השמיני': 'bimkOm hanEr haSminI',
        'בלילה הראשון בלבד': 'balAyla hariSOn bilvAd',
        'בכל שמונת הלילות': 'bexOl SmonAt haleylOt',
        'רק בלילה השמיני': 'rAk balAyla haSminI',
        'שמונה קנים בשורה ישרה ובגובה שווה ושמש נפרד': 'SmonA kanIm beSurA yeSarA uvagOva SavE veSamAS nifrAd',
        'נרות מסודרים בעיגול צפוף כמו מדורה': 'nerOt mesudarIm be' + "'" + 'igUl cafUf kmO medurA',
        'נרות בגבהים שונים כמו מדרגות': 'nerOt bigvahIm SonIm kmO madregOt',
        'חנוכייה בת חמישה קנים בלבד': 'xanukiyA bAt xamiSA kanIm bilvAd',
        'שמן זית': 'SEmen zAyit',
        'נרות צבעוניים מבושמים': 'nerOt civ' + "'" + 'oniyIm mevuSamIm',
        'פנס חשמלי': 'panAs xaSmalI',
        'גפרור ארוך': 'gafrUr arOx',
        'לפחות חצי שעה': 'lefaxOt xacI Sa' + "'" + 'A',
        'דקה אחת בלבד': 'dakA axAt bilvAd',
        'עשר שעות לפחות': 'Eser Sa' + "'" + 'Ot lefaxOt',
        'חמש דקות בלבד': 'xamES dakOt bilvAd',
        'בפתח הבית או בחלון הפונה לרשות הרבים': 'befEtax habAyit O baxalOn haponE lireSUt harabIm',
        'בתוך ארון סגור': 'betOx arOn sagUr',
        'בחדר פנימי סגור ללא חלון': 'bexEder pnimI sagUr lelO xalOn',
        'מעל עשרים אמה מהקרקע': 'me' + "'" + 'Al esrIm amA mehakarkA',
        'קודם נרות חנוכה ואחר כך נרות שבת': 'kOdem nerOt xanukA ve' + "'" + 'axAr kAx nerOt SabAt',
        'קודם נרות שבת ואחר כך נרות חנוכה': 'kOdem nerOt SabAt ve' + "'" + 'axAr kAx nerOt xanukA',
        'מדליקים חנוכייה באמצע שבת': 'madlikIm xanukiyA be' + "'" + 'Emca SabAt',
        'לא מדליקים חנוכייה בערב שבת': 'lO madlikIm xanukiyA be' + "'" + 'Erev SabAt',
        'הבדלה קודם ואחר כך הדלקת חנוכייה': 'havdalA kOdem ve' + "'" + 'axAr kAx hadlakAt xanukiyA',
        'מדליקים חנוכייה לפני צאת השבת': 'madlikIm xanukiyA lifnEy cEt haSabAt',
        'אין עושים הבדלה בחנוכה': 'Eyn osIm havdalA baxanukA',
        'מדליקים בלי ברכות': 'madlikIm blI braxOt',
        'בצד שמאל של הפתח מול המזוזה שבימין': 'becAd smOl Sel hapEtax mUl hamezuzA SebayamIn',
        'בצד ימין מעל המזוזה': 'becAd yamIn me' + "'" + 'Al hamezuzA',
        'באמצע הרצפה בחצר': 'be' + "'" + 'Emca haricpA baxacEr',
        'על גג הבניין': 'al gAg habinyAn',
        'נר אחד לבית, מוסיף והולך לכל המשפחה': 'nEr exAd labAyit, mosIf veholEx lexOl hamiSpaxA',
        'כל אחד מבני הבית מדליק חנוכייה משלו': 'kOl exAd mibnEy habAyit madlIk xanukiyA miSelO',
        'רק הילדים מדליקים': 'rAk hayeladIm madlikIm',
        'מדליקים רק בלילה השמיני': 'madlikIm rAk balAyla haSminI',
        'כבתה אין זקוק לה כי הדלקה עושה מצווה': 'kavtA Eyn zakUk lA kI hadlakA osA micvA',
        'חייב לברך מחדש כל חמש דקות': 'xayAv levarEx mexadAS kOl xamES dakOt',
        'הפסיד את מצוות כל ימי החנוכה': 'hifsId Et micvOt kOl yemEy haxanukA',
        'חייב להדליק שבע חנוכיות נוספות': 'xayAv lehadlIk SEva xanukiyOt nosafOt',
        'פסולה כי אין העין שולטת בה': 'psulA kI Eyn ha' + "'" + 'Ayin SolEtet bA',
        'מהודרת ביותר': 'mehuderEt beyotEr',
        'כשרה רק ביום שישי': 'kSerA rAk beyOm SiSI',
        'פטורה מברכה': 'pturA mivraxA',
        'מעלין בקודש ולא מורידין': 'ma' + "'" + 'alIn bakOdeS velO moridIm',
        'לפי סדר האלף בית': 'lefI sEder ha' + "'" + 'Alef bEt',
        'כדי לחסוך בשמן': 'kedEy laxsOx baSEmen',
        'כי היום הראשון ארוך יותר': 'kI hayOm hariSOn arOx yotEr',
        # BEIN_ADAM (#85)
        'קמים ומפנים לו מקום': 'kamIm umefanIm lO makOm',
        'מתעלמים וממשיכים לשבת': 'mit' + "'" + 'almIm umamSixIm laSEvet',
        'מחזירים לו מיד בשמחה': 'maxzirIm lO miyAd besimxA',
        'לוקחים לעצמנו': 'loxIm le' + "'" + 'acmEnu',
        'מקבלים אותם בסבר פנים יפות': 'mekablIm otAm besEver panIm yafOt',
        'סוגרים בפניהם את הדלת': 'sogrIm bifneyhEm Et hadElet',
        'נותנים צדקה בשמחה': 'notnIm cdakA besimxA',
        'משחיתים מזון וציוד': 'maSxitIm mazOn veciyUd',
        'עוזרים להורים בכבוד ובשמחה': 'ozrIm lahorIm bexavOd uvesimxA',
        'מתווכחים וצועקים עליהם': 'mitvakxIm veco' + "'" + 'akIm aleyhEm',
        'לא יושבים במקומם הקבוע': 'lO yoSvIm bimkomAm hakavU' + "'" + 'a',
        'קוטעים את דבריהם בקול': 'kot' + "'" + 'Im Et divreyhEm bekOl',
        'מדברים בכבוד ולא מעליבים': 'medabrIm bexavOd velO ma' + "'" + 'alivIm',
        'נותנים כינוי גנאי לחבר': 'notnIm kinUy gnAy lexavEr',
        'דנים אותו לכף זכות': 'danIm otO lexAf zxUt',
        'ממהרים לכעוס ולהאשים': 'memaharIm lix' + "'" + 'Os uleha' + "'" + 'aSIm',
        'שומרים על רכוש וטבע ולא משחיתים': 'SomrIm al rexUS vetEva velO maSxitIm',
        'זורקים אוכל טוב בלי סיבה': 'zorkIm Oxel tOv blI sibA',
        'הכנסת אורחים': 'haxnasAt orxIm',
        'השבת אבידה': 'haSavAt avedA',
        'בל תשחית': 'bAl taSxIt',
        'חייב להכריז ולהחזיר לבעליו': 'xayAv lehaxrIz ulehaxzIr live' + "'" + 'alAv',
        'הרי אלו שלו': 'harEy Elu SelO',
        'זורק את החפץ לפח': 'zorEk Et haxEfec lapAx',
        'מוכר אותו מיד': 'moxEr otO miyAd',
        'לשון הרע': 'leSOn harA',
        'רכילות': 'rexilUt',
        'אונאת דברים': 'ona' + "'" + 'At dvarIm',
        'לשון הרע לתועלת': 'leSOn harA leto' + "'" + 'Elet',
        'כיבוד הורים': 'kibUd horIm',
        'מורא הורים': 'morA horIm',
        'לא תיקום ולא תיטור': 'lO tikOm velO titOr',
        'העמדת עני על רגליו בהלוואה או שותפות': 'ha' + "'" + 'amadAt anI al raglAv behalva' + "'" + 'A O SutfUt',
        'מתן בסתר ששניהם אינם מכירים זה את זה': 'matAn basEter SeSneyhEm eynAm makirIm zE Et zE',
        'נותן בעצב ובפנים זועפות': 'notEn be' + "'" + 'Ecev uvafanIm zo' + "'" + 'afOt',
        'מתפאר בקול בפני כולם שתרם': 'mitpa' + "'" + 'Er bekOl bifnEy kulAm SatarAm',
        'מותר ואף חובה לספר כדי להציל מסכנה או נזק': 'mutAr ve' + "'" + 'Af xovA lesapEr kedEy lehacIl misakanA O nEzek',
        'אסור לדווח גם כשחבר בסכנה': 'asUr ledavE' + "'" + 'ax gAm kSexavEr besakanA',
        'מותר לרכל סתם לשם בידור': 'mutAr leraxEl stAm leSEm bidUr',
        'מותר להעליב אם הדבר נכון': 'mutAr leha' + "'" + 'alIv Im hadavAr naxOn',
        'זקן ואינה לפי כבודו': 'zakEn ve' + "'" + 'eynA lefI kvodO',
        'אבידה מדעת': 'avedA midA' + "'" + 'at',
        'ואהבת לרעך כמוך': 've' + "'" + 'ahavtA lere' + "'" + 'axA kamOxa',
    }
    choice_ipa['ללוי'] = 'lalevI'

    def register(ans, others):
        for c in (ans, *others):
            assert c in choice_ipa, f'Missing IPA for choice: {c}'
            previews[c] = choice_ipa[c]

    # 1. TERUMOT (#79) — משנה תרומות, רמב"ם, שו"ע יו"ד של"א
    tr_little = [
        ('l_terumah_kohen', 'למי נותנים את התרומה הגדולה?', 'lemI notnIm Et hatrumA hagdolA?', 'במדבר י״ח: תרומה גדולה ניתנת לכהן.',
         'לכהן', ['ללוי', 'לעני']),
        ('l_maaser1_levi', 'למי נותנים את המעשר הראשון?', 'lemI notnIm Et hama' + "'" + 'asEr hariSOn?', 'במדבר י״ח כ״א: מעשר ראשון ניתן ללוי.',
         'ללוי', ['לכהן', 'לעני']),
        ('l_terumat_maaser', 'למי נותן הלוי את תרומת המעשר?', 'lemI notEn halevI Et trumAt hama' + "'" + 'asEr?', 'במדבר י״ח כ״ו: הלוי מפריש עשירית ממעשרו ונותן לכהן.',
         'לכהן', ['לעני', 'נאכל בטהרה בירושלים']),
        ('l_maaser_ani', 'למי נותנים את מעשר העני?', 'lemI notnIm Et ma' + "'" + 'asEr ha' + "'" + 'anI?', 'דברים י״ד כ״ט: מעשר עני ניתן לעניים.',
         'לעני', ['לכהן', 'ללוי']),
        ('l_maaser_sheni', 'מה עשו עם מעשר שני בזמן בית המקדש?', 'mA asU Im ma' + "'" + 'asEr SenI bizmAn bEyt hamikdAS?', 'דברים י״ד כ״ג: העלו אותו ואכלו אותו בטהרה בירושלים.',
         'נאכל בטהרה בירושלים', ['לכהן', 'ללוי']),
        ('l_order', 'מהו סדר ההפרשה הנכון של תרומות ומעשרות?', 'mAhu sEder hahafraSA hanaxOn Sel trumOt uma' + "'" + 'asrOt?', 'רמב״ם תרומות ג׳ כ״ג: תרומה גדולה ← מעשר ראשון ← תרומת מעשר ← מעשר שני או עני.',
         'תרומה גדולה, מעשר ראשון, תרומת מעשר, מעשר שני או עני', ['מעשר עני קודם לתרומה גדולה', 'תרומת מעשר לפני מעשר ראשון']),
        ('l_tevel', 'איך נקראים פירות ארץ ישראל לפני שהפרישו מהם תרומות ומעשרות?', 'Eyx nikra' + "'" + 'Im perOt Erec yisra' + "'" + 'El lifnEy SehifrISu mehEm trumOt uma' + "'" + 'asrOt?', 'פירות החייבים בתרומות ומעשרות שטרם הופרשו נקראים טבל.',
         'טבל', ['חולין מתוקנים', 'הפקר']),
        ('l_israel', 'אילו פירות חייבים בתרומות ומעשרות?', 'Eylu perOt xayavIm bitrumOt uma' + "'" + 'asrOt?', 'תרומות ומעשרות הן ממצוות התלויות בארץ — בפירות וירקות שגדלו בארץ ישראל.',
         'פירות וירקות שגדלו בארץ ישראל', ['פירות שגדלו בחוץ לארץ', 'רק אבנים מהשדה']),
        ('l_tevel_rule', 'האם מותר לאכול פירות טבל לפני ההפרשה?', 'ha' + "'" + 'Im mutAr le' + "'" + 'exOl perOt tEvel lifnEy hahafraSA?', 'אסור לאכול פירות טבל עד שמפרישים מהם תרומות ומעשרות כדת.',
         'אסור לאכול עד שמפרישים', ['מותר לאכול מיד בלי הפרשה', 'הפקר']),
        ('l_tenth', 'איזה חלק מן הפירות הוא מעשר ראשון?', 'Eyze xElek min haperOt hU ma' + "'" + 'asEr riSOn?', 'מעשר פירושו עשירית — אחד מעשרה.',
         'עשירית, אחד מעשרה', ['חצי, אחד משניים', 'רבע, אחד מארבעה']),
    ]
    for grp, text, sound, clue, ans, others in tr_little:
        register(ans, others)
        add('terumot', '1', grp, 'terumot', text, sound, clue, ans, others)

    tr_big = [
        ('g_years_1245', 'איזה מעשר נוהג בשנים הראשונה, השנייה, הרביעית והחמישית למחזור השמיטה?', 'Eyze ma' + "'" + 'asEr nohEg baSanIm hariSonA, haSniyA, harevi' + "'" + 'It vehaxamiSIt lemaxzOr haSmitA?', 'רמב״ם מתנות עניים ו׳ ד׳: בשנים א׳, ב׳, ד׳, ה׳ מפרישים מעשר שני.',
         'מעשר שני', ['מעשר עני', 'פטורים מתרומות ומעשרות כי הם הפקר', 'תרומה גדולה בלבד']),
        ('g_years_36', 'איזה מעשר נוהג בשנה השלישית ובשנה השישית למחזור השמיטה?', 'Eyze ma' + "'" + 'asEr nohEg baSanA haSliSIt uvaSanA haSiSIt lemaxzOr haSmitA?', 'דברים י״ד כ״ח: בשנים ג׳ ו־ו׳ מפרישים מעשר עני.',
         'מעשר עני', ['מעשר שני', 'פטורים מתרומות ומעשרות כי הם הפקר', 'תרומה גדולה בלבד']),
        ('g_year_7', 'מה דין פירות שגדלו בשנה השביעית לעניין תרומות ומעשרות?', 'mA dIn perOt SegadlU baSanA haSvi' + "'" + 'It le' + "'" + 'inyAn trumOt uma' + "'" + 'asrOt?', 'רמב״ם שמיטה ד׳ כ״ד: פירות שביעית הם הפקר ולכן פטורים מתרומות ומעשרות.',
         'פטורים מתרומות ומעשרות כי הם הפקר', ['מעשר שני', 'מעשר עני', 'תרומה גדולה בלבד']),
        ('g_kitchen_piece', 'מה מפרישים בפועל במטבח היום עבור תרומה גדולה ותרומת מעשר?', 'mA mafriSIm befo' + "'" + 'Al bamitbAx hayOm avUr trumA gdolA utrumAt ma' + "'" + 'asEr?', 'יו״ד של״א: מפרישים חתיכה אחת שהיא קצת יותר מאחד ממאה (1%+) ועוטפים בכבוד בלי לאוכלה.',
         'חתיכה שהיא קצת יותר מאחד ממאה ועוטפים בכבוד', ['מחצית מהסלסילה ואוכלים אותה', 'זורקים את כל הפירות לפח', 'אין צורך להפריש דבר היום']),
        ('g_maaser_calc', 'מאה תפוזים מחייבים הפרשת מעשר ראשון, מה שיעור המעשר?', 'me' + "'" + 'A tapuzIm mexayvIm hafraSAt ma' + "'" + 'asEr riSOn, mA Si' + "'" + 'Ur hama' + "'" + 'asEr?', 'מעשר הוא עשירית — אחד מעשרה (כלומר עשרה תפוזים מתוך מאה).',
         'עשירית, אחד מעשרה', ['חצי, אחד משניים', 'רבע, אחד מארבעה', 'שליש, אחד משלושה']),
        ('g_levi_gives', 'מה נותן הלוי לכהן מתוך המעשר הראשון שקיבל?', 'mA notEn halevI lakohEn mitOx hama' + "'" + 'asEr hariSOn SekibEl?', 'במדבר י״ח כ״ו: תרומת מעשר — עשירית מן המעשר הראשון (אחד ממאה מהכול).',
         'תרומת מעשר, עשירית מן המעשר', ['מעשר שני לירושלים', 'מעשר עני', 'תרומה גדולה בלבד']),
        ('g_order_big', 'מהו סדר ההפרשה המדויק בפירות ארץ ישראל?', 'mAhu sEder hahafraSA hameduyAk beferOt Erec yisra' + "'" + 'El?', 'תרומה גדולה ← מעשר ראשון ← תרומת מעשר ← מעשר שני או עני.',
         'תרומה גדולה, מעשר ראשון, תרומת מעשר, מעשר שני או עני', ['מעשר עני קודם לתרומה גדולה', 'תרומת מעשר לפני מעשר ראשון', 'אין צורך להפריש דבר היום']),
        ('g_tevel_big', 'איך נקרא יבול מארץ ישראל לפני שהופרשו ממנו תרומות ומעשרות?', 'Eyx nikrA yevUl me' + "'" + 'Erec yisra' + "'" + 'El lifnEy SehufreSU mimEnu trumOt uma' + "'" + 'asrOt?', 'יבול שטרם הופרשו ממנו תרומות ומעשרות נקרא טבל.',
         'טבל', ['חולין מתוקנים', 'הפקר', 'מעשר שני']),
        ('g_maaser_sheni_place', 'היכן נאכל מעשר שני בזמן שבית המקדש היה קיים?', 'heyxAn ne' + "'" + 'exAl ma' + "'" + 'asEr SenI bizmAn SebEyt hamikdAS hayA kayAm?', 'מעשר שני הועלה לירושלים ונאכל בה בטהרה (דברים י״ד).',
         'נאכל בטהרה בירושלים', ['לכהן', 'ללוי', 'לעני']),
        ('g_israel_big', 'על אילו גידולים חלה חובת הפרשת תרומות ומעשרות?', 'al Eylu gidulIm xalA xovAt hafraSAt trumOt uma' + "'" + 'asrOt?', 'רק על גידולים שגדלו בארץ ישראל (גידולי חוץ לארץ פטורים).',
         'פירות וירקות שגדלו בארץ ישראל', ['פירות שגדלו בחוץ לארץ', 'רק אבנים מהשדה', 'אין צורך להפריש דבר היום']),
    ]
    for grp, text, sound, clue, ans, others in tr_big:
        register(ans, others)
        add('terumot', '2', grp, 'terumot', text, sound, clue, ans, others)

    tr_teen = [
        ('t_tevel_demai', 'מהו ההבדל בברכה בין הפרשה מטבל ודאי לבין הפרשה מדמאי או ספק?', 'mAhu hahevdEl babraxA bEyn hafraSA mitEvel vada' + "'" + 'I levEyn hafraSA midemAy O safEk?', 'שו״ע יו״ד של״א: על טבל ודאי מברכים להפריש תרומות ומעשרות, ועל דמאי או ספק מפרישים בלי ברכה.',
         'בברכה על טבל ודאי ובלי ברכה על ספק דמאי', ['בברכה גם על דמאי וגם על ספק', 'לעולם אין מברכים על ההפרשה', 'מברכים רק בחוץ לארץ']),
        ('t_pidyon', 'כיצד מתקנים היום את קדושת מעשר שני בשנות המעשר השני?', 'keycAd metaknIm hayOm Et kduSAt ma' + "'" + 'asEr SenI biSnOt hama' + "'" + 'asEr haSenI?', 'יו״ד של״א קל״ה: מחללים ופודים את מעשר שני על מטבע מיוחד בשווה פרוטה.',
         'פודים אותו על מטבע שווה פרוטה', ['נותנים אותו ללוי', 'זורקים אותו לים', 'אוכלים אותו בלי פדיון']),
        ('t_measures', 'מהם שלושת השיעורים שנתנו חכמים לתרומה גדולה בזמן המקדש?', 'mahEm SlOSet haSi' + "'" + 'urIm SenatnU xaxamIm litrumA gdolA bizmAn hamikdAS?', 'משנה תרומות ד׳ ג׳: עין יפה אחד מארבעים, בינונית אחד מחמישים, עין רעה אחד משישים.',
         'עין יפה אחד מארבעים, בינונית חמישים, רעה שישים', ['עשירית מן התבואה', 'חצי מן היבול', 'רבע מן התבואה']),
        ('t_torah_min', 'מהו שיעור תרומה גדולה מן התורה לפי חז״ל?', 'mAhu Si' + "'" + 'Ur trumA gdolA min hatorA lefI xazAl?', 'קידושין נ״ח ע״ב: מן התורה אין לה שיעור — חיטה אחת פוטרת את כל הכרי.',
         'חיטה אחת פוטרת את כל הכרי', ['חייבים בדיוק חמישים אחוז', 'עשרים קילוגרם לפחות', 'רק יבול של שנת שמיטה']),
        ('t_why_not_eat', 'מדוע בזמננו אין אוכלים את התרומה הגדולה אלא עוטפים אותה בכבוד?', 'madU' + "'" + 'a bizmanEnu Eyn oxlIm Et hatrumA hagdolA Ela otfIm otA bexavOd?', 'יו״ד של״א י״ט: תרומה נאכלת רק לכהנים טהורים, ובזמננו כולנו טמאי מתים.',
         'כי בזמננו כולנו טמאי מתים ותרומה נאכלת בטהרה', ['כי התרומה אינה ראויה למאכל אדם', 'כי אין כהנים בזמננו', 'רק בגלל עלות המשלוח']),
        ('t_shmita_exempt', 'מדוע פירות שביעית שגדלו בהיתר פטורים מתרומות ומעשרות?', 'madU' + "'" + 'a perOt Svi' + "'" + 'It SegadlU behetEr pturIm mitrumOt uma' + "'" + 'asrOt?', 'פירות שביעית הם הפקר מן התורה, והפקר פטור מתרומות ומעשרות.',
         'פטורים מתרומות ומעשרות כי הם הפקר', ['בברכה גם על דמאי וגם על ספק', 'פודים אותו על מטבע שווה פרוטה', 'עשירית מן התבואה']),
        ('t_terumat_maaser_frac', 'מהו חלק תרומת המעשר שמופרש מתוך המעשר הראשון?', 'mAhu xElek trumAt hama' + "'" + 'asEr SemufrAS mitOx hama' + "'" + 'asEr hariSOn?', 'תרומת מעשר היא עשירית מן המעשר (כלומר אחד ממאה מהיבול הכולל) וניתנת לכהן.',
         'תרומת מעשר, עשירית מן המעשר', ['חצי מן היבול', 'רבע מן התבואה', 'חיטה אחת פוטרת את כל הכרי']),
        ('t_years_36_teen', 'איזה מעשר מפרישים לאחר מעשר ראשון בשנים השלישית והשישית לשמיטה?', 'Eyze ma' + "'" + 'asEr mafriSIm le' + "'" + 'axAr ma' + "'" + 'asEr riSOn baSanIm haSliSIt vehaSiSIt laSmitA?', 'בשנים ג׳ ו־ו׳ למחזור השמיטה מפרישים מעשר עני.',
         'מעשר עני', ['מעשר שני', 'תרומה גדולה בלבד', 'פטורים מתרומות ומעשרות כי הם הפקר']),
        ('t_years_1245_teen', 'איזה מעשר מפרישים ופודים על מטבע בשנים הראשונה, השנייה, הרביעית והחמישית?', 'Eyze ma' + "'" + 'asEr mafriSIm ufodIm al matbE' + "'" + 'a baSanIm hariSonA, haSniyA, harevi' + "'" + 'It vehaxamiSIt?', 'בשנים א׳, ב׳, ד׳, ה׳ מפרישים מעשר שני ופודים אותו על מטבע.',
         'מעשר שני', ['מעשר עני', 'תרומה גדולה בלבד', 'פטורים מתרומות ומעשרות כי הם הפקר']),
        ('t_kitchen_teen', 'איזו כמות מפרישים בפועל במטבח עבור התרומות היום?', 'Eyzo kamUt mafriSIm befo' + "'" + 'Al bamitbAx avUr hatrumOt hayOm?', 'קצת יותר מאחד ממאה (מעל 1% עבור תרומה גדולה + תרומת מעשר) ועוטפים בכבוד.',
         'חתיכה שהיא קצת יותר מאחד ממאה ועוטפים בכבוד', ['מחצית מהסלסילה ואוכלים אותה', 'זורקים את כל הפירות לפח', 'אין צורך להפריש דבר היום']),
    ]
    for grp, text, sound, clue, ans, others in tr_teen:
        register(ans, others)
        add('terumot', '3', grp, 'terumot', text, sound, clue, ans, others)

    # 2. HANUKKIAH (#81) — שו"ע או"ח תרע"א–תרפ"א
    hn_baby = [
        ('b_n1', 'כמה נרות מדליקים בלילה הראשון של חנוכה?', 'kAma nerOt madlikIm balAyla hariSOn Sel xanukA?', 'בלילה הראשון מדליקים נר אחד ועוד שמש.',
         'נר אחד ושמש', ['שמונה נרות ושמש']),
        ('b_n2', 'כמה נרות מדליקים בלילה השני של חנוכה?', 'kAma nerOt madlikIm balAyla haSenI Sel xanukA?', 'בלילה השני מדליקים שני נרות ושמש.',
         'שני נרות ושמש', ['חמישה נרות ושמש']),
        ('b_n3', 'כמה נרות מדליקים בלילה השלישי של חנוכה?', 'kAma nerOt madlikIm balAyla haSliSI Sel xanukA?', 'בלילה השלישי מדליקים שלושה נרות ושמש.',
         'שלושה נרות ושמש', ['שבעה נרות ושמש']),
        ('b_n4', 'כמה נרות מדליקים בלילה הרביעי של חנוכה?', 'kAma nerOt madlikIm balAyla harevi' + "'" + 'I Sel xanukA?', 'בלילה הרביעי מדליקים ארבעה נרות ושמש.',
         'ארבעה נרות ושמש', ['שני נרות ושמש']),
        ('b_n5', 'כמה נרות מדליקים בלילה החמישי של חנוכה?', 'kAma nerOt madlikIm balAyla haxamiSI Sel xanukA?', 'בלילה החמישי מדליקים חמישה נרות ושמש.',
         'חמישה נרות ושמש', ['נר אחד ושמש']),
        ('b_n6', 'כמה נרות מדליקים בלילה השישי של חנוכה?', 'kAma nerOt madlikIm balAyla haSiSI Sel xanukA?', 'בלילה השישי מדליקים שישה נרות ושמש.',
         'שישה נרות ושמש', ['שלושה נרות ושמש']),
        ('b_n7', 'כמה נרות מדליקים בלילה השביעי של חנוכה?', 'kAma nerOt madlikIm balAyla haSvi' + "'" + 'I Sel xanukA?', 'בלילה השביעי מדליקים שבעה נרות ושמש.',
         'שבעה נרות ושמש', ['ארבעה נרות ושמש']),
        ('b_n8', 'כמה נרות מדליקים בלילה השמיני של חנוכה?', 'kAma nerOt madlikIm balAyla haSminI Sel xanukA?', 'בלילה השמיני כל החנוכייה דולקת — שמונה נרות ושמש.',
         'שמונה נרות ושמש', ['שני נרות ושמש']),
        ('b_shamash', 'איך קוראים לנר הגבוה שמדליקים איתו את שאר הנרות?', 'Eyx kor' + "'" + 'Im lanEr hagavO' + "'" + 'a SemadlikIm itO Et Se' + "'" + 'Ar hanerOt?', 'הנר הנוסף שמשמש להדלקה ולאור נקרא השמש.',
         'השמש', ['הנר הראשון']),
        ('b_days', 'כמה ימים חוגגים את חג החנוכה?', 'kAma yamIm xogegIm Et xAg haxanukA?', 'חג החנוכה נמשך שמונה ימים לזכר נס פך השמן.',
         'שמונה ימים', ['חמישה ימים']),
    ]
    for grp, text, sound, clue, ans, others in hn_baby:
        register(ans, others)
        add('hanukkiah', '0', grp, 'hanukkiah', text, sound, clue, ans, others)

    hn_little = [
        ('l_place_dir', 'באיזה כיוון מניחים את הנרות בחנוכייה?', 'be' + "'" + 'Eyze kivUn menixIm Et hanerOt baxanukiyA?', 'או״ח תרע״ו ה׳: מסדרים ומניחים את הנרות מימין לשמאל.',
         'מימין לשמאל', ['משמאל לימין', 'מהאמצע החוצה']),
        ('l_light_dir', 'באיזה כיוון מדליקים את הנרות בחנוכייה בעזרת השמש?', 'be' + "'" + 'Eyze kivUn madlikIm Et hanerOt baxanukiyA be' + "'" + 'ezrAt haSamAS?', 'או״ח תרע״ו ה׳: מתחילים מהנר החדש ביותר שנוסף הערב ומדליקים משמאל לימין.',
         'משמאל לימין', ['מימין לשמאל', 'מהאמצע החוצה']),
        ('l_beit_hillel', 'כיצד מוסיפים נרות בכל ערב של חנוכה לפי ההלכה?', 'keycAd mosifIm nerOt bexOl Erev Sel xanukA lefI hahalaxA?', 'שבת כ״א ע״ב, או״ח תרע״א ב׳: הלכה כבית הלל — מוסיף והולך בכל לילה.',
         'מוסיף והולך כבית הלל', ['פוחת והולך כבית שמאי', 'נר אחד קבוע כל השבוע']),
        ('l_shamash_why', 'למה מדליקים בחנוכייה נר נוסף הנקרא שמש?', 'lAma madlikIm baxanukiyA nEr nosAf hanikrA SamAS?', 'או״ח תרע״ג א׳: כדי שאם נצטרך אור לא נשתמש באור נרות המצווה.',
         'כדי שלא נשתמש באור נרות המצווה', ['כדי שהחנוכייה תהיה כבדה יותר', 'במקום הנר השמיני']),
        ('l_shehecheyanu', 'מתי מברכים ברכת שהחיינו בהדלקת נרות חנוכה?', 'matAy mevarxIm birkAt SehexeyAnu behadlakAt nerOt xanukA?', 'או״ח תרע״ו א׳: מברכים שהחיינו בלילה הראשון בלבד (או בפעם הראשונה שמדליק).',
         'בלילה הראשון בלבד', ['בכל שמונת הלילות', 'רק בלילה השמיני']),
        ('l_miracle', 'לזכר איזה נס אנו מדליקים את החנוכייה שמונה ימים?', 'lezExer Eyze nEs Anu madlikIm Et haxanukiyA SmonA yamIm?', 'לזכר נס פך השמן הטהור שהספיק לשמונה ימים בבית המקדש (שבת כ״א ע״ב).',
         'נס פך השמן', ['יציאת מצרים', 'חמישה ימים']),
        ('l_n5_little', 'בלילה החמישי של חנוכה, כמה נרות דולקים בחנוכייה יחד עם השמש?', 'balAyla haxamiSI Sel xanukA, kAma nerOt dolkIm baxanukiyA yAxad Im haSamAS?', 'חמישה נרות מצווה ועוד השמש.',
         'חמישה נרות ושמש', ['ארבעה נרות ושמש', 'שישה נרות ושמש']),
        ('l_n8_little', 'בלילה השמיני של חנוכה, כמה נרות דולקים בחנוכייה?', 'balAyla haSminI Sel xanukA, kAma nerOt dolkIm baxanukiyA?', 'שמונה נרות מצווה ושמש.',
         'שמונה נרות ושמש', ['שבעה נרות ושמש', 'שישה נרות ושמש']),
        ('l_oil', 'מהו החומר המהודר ביותר להדלקת נר חנוכה?', 'mAhu haxOmer hamehudAr beyotEr lehadlakAt nEr xanukA?', 'או״ח תרע״ג א׳: שמן זית הוא המצווה מן המובחר לזכר נס פך השמן.',
         'שמן זית', ['נרות צבעוניים מבושמים', 'פנס חשמלי']),
        ('l_window', 'היכן מניחים את החנוכייה כדי לפרסם את הנס?', 'heyxAn menixIm Et haxanukiyA kedEy lefarsEm Et hanEs?', 'או״ח תרע״א: בפתח הבית או בחלון הפונה לרשות הרבים.',
         'בפתח הבית או בחלון הפונה לרשות הרבים', ['בתוך ארון סגור', 'בחדר פנימי סגור ללא חלון']),
    ]
    for grp, text, sound, clue, ans, others in hn_little:
        register(ans, others)
        add('hanukkiah', '1', grp, 'hanukkiah', text, sound, clue, ans, others)

    hn_big = [
        ('g_kosher_shape', 'מהם סימני חנוכייה כשרה על פי השולחן ערוך?', 'mahEm simanEy xanukiyA kSerA al pI haSulxAn arUx?', 'או״ח תרע״א ד׳: שמונה נרות בשורה ישרה ובגובה שווה, והשמש גבוה או נפרד שניכר.',
         'שמונה קנים בשורה ישרה ובגובה שווה ושמש נפרד', ['נרות מסודרים בעיגול צפוף כמו מדורה', 'נרות בגבהים שונים כמו מדרגות', 'חנוכייה בת חמישה קנים בלבד']),
        ('g_duration', 'כמה זמן לפחות צריכים נרות החנוכה לדלוק לאחר זמן ההדלקה?', 'kAma zmAn lefaxOt crixIm nerOt haxanukA lidlOk le' + "'" + 'axAr zmAn hahadlakA?', 'או״ח תרע״ב ב׳: צריך לתת שמן או נרות שיספיקו לפחות לחצי שעה.',
         'לפחות חצי שעה', ['דקה אחת בלבד', 'עשר שעות לפחות', 'חמש דקות בלבד']),
        ('g_place_vs_light', 'באיזה כיוון מניחים את הנרות לפני ההדלקה?', 'be' + "'" + 'Eyze kivUn menixIm Et hanerOt lifnEy hahadlakA?', 'או״ח תרע״ו ה׳: מניחים את הנרות מימין לשמאל, ומדליקים אותם משמאל לימין.',
         'מימין לשמאל', ['משמאל לימין', 'מהאמצע החוצה', 'נר אחד קבוע כל השבוע']),
        ('g_light_from_new', 'מאיזה צד מתחילים להדליק את נרות החנוכה בכל ערב?', 'me' + "'" + 'Eyze cAd matxilIm lehadlIk Et nerOt haxanukA bexOl Erev?', 'או״ח תרע״ו ה׳: מדליקים משמאל לימין — קודם את הנר החדש שנוסף באותו לילה.',
         'משמאל לימין', ['מימין לשמאל', 'מהאמצע החוצה', 'נר אחד קבוע כל השבוע']),
        ('g_oil_big', 'איזה שמן הוא המובחר ביותר למצוות נר חנוכה?', 'Eyze SEmen hU hamuvxAr beyotEr lemicvAt nEr xanukA?', 'או״ח תרע״ג א׳: שמן זית, שצלילות אורו יפה ודומה לנס המקדש.',
         'שמן זית', ['נרות צבעוניים מבושמים', 'פנס חשמלי', 'גפרור ארוך']),
        ('g_pirsumei', 'היכן ממקמים את החנוכייה משום פרסומי ניסא?', 'heyxAn memakmIm Et haxanukiyA miSUm pirsUmey nisA?', 'או״ח תרע״א ה׳: בפתח הבית או בחלון הפונה לרשות הרבים.',
         'בפתח הבית או בחלון הפונה לרשות הרבים', ['בתוך ארון סגור', 'בחדר פנימי סגור ללא חלון', 'מעל עשרים אמה מהקרקע']),
        ('g_shamash_big', 'מהו התפקיד ההלכתי המרכזי של השמש בחנוכייה?', 'mAhu hatafkId hahilxatI hamerkazI Sel haSamAS baxanukiyA?', 'או״ח תרע״ג א׳: אם נצטרך אור ליד החנוכייה נשתמש בשמש ולא בנרות המצווה.',
         'כדי שלא נשתמש באור נרות המצווה', ['כדי שהחנוכייה תהיה כבדה יותר', 'במקום הנר השמיני', 'כדי לחסוך בשמן']),
        ('g_shehecheyanu_big', 'באילו לילות מברכים שהחיינו בהדלקת נר חנוכה?', 'be' + "'" + 'Eylu leylOt mevarxIm SehexeyAnu behadlakAt nEr xanukA?', 'או״ח תרע״ו א׳: בלילה הראשון בלבד.',
         'בלילה הראשון בלבד', ['בכל שמונת הלילות', 'רק בלילה השמיני', 'ביום הראשון']),
        ('g_beit_hillel_big', 'כדברי מי פסקנו בהלכה לגבי מספר הנרות בכל לילה?', 'kedivrEy mI pasAknu bahalaxA legabEy mispAr hanerOt bexOl lAyla?', 'שבת כ״א ע״ב: הלכה כבית הלל — מוסיף והולך.',
         'מוסיף והולך כבית הלל', ['פוחת והולך כבית שמאי', 'נר אחד קבוע כל השבוע', 'מדליקים רק בלילה השמיני']),
        ('g_erev_shabbat_big', 'בערב שבת של חנוכה, איזה נרות מדליקים קודם?', 'be' + "'" + 'Erev SabAt Sel xanukA, Eyze nerOt madlikIm kOdem?', 'או״ח תרע״ט א׳: מדליקים קודם נרות חנוכה (ועם נרות גדולים) ואחר כך נרות שבת.',
         'קודם נרות חנוכה ואחר כך נרות שבת', ['קודם נרות שבת ואחר כך נרות חנוכה', 'מדליקים חנוכייה באמצע שבת', 'לא מדליקים חנוכייה בערב שבת']),
    ]
    # Remove unused choice 'ביום הראשון' from g_shehecheyanu_big before adding.
    hn_big[7] = ('g_shehecheyanu_big', 'באילו לילות מברכים שהחיינו בהדלקת נר חנוכה?', 'be' + "'" + 'Eylu leylOt mevarxIm SehexeyAnu behadlakAt nEr xanukA?', 'או״ח תרע״ו א׳: בלילה הראשון בלבד.',
                 'בלילה הראשון בלבד', ['בכל שמונת הלילות', 'רק בלילה השמיני', 'מדליקים רק בלילה השמיני'])
    for grp, text, sound, clue, ans, others in hn_big:
        register(ans, others)
        add('hanukkiah', '2', grp, 'hanukkiah', text, sound, clue, ans, others)

    hn_teen = [
        ('t_erev_shabbat', 'מהו סדר ההדלקה בערב שבת של חנוכה?', 'mAhu sEder hahadlakA be' + "'" + 'Erev SabAt Sel xanukA?', 'או״ח תרע״ט א׳: קודם מדליקים נרות חנוכה (שידלקו לפחות חצי שעה אחרי צאת הכוכבים) ואחר כך נרות שבת.',
         'קודם נרות חנוכה ואחר כך נרות שבת', ['קודם נרות שבת ואחר כך נרות חנוכה', 'מדליקים חנוכייה באמצע שבת', 'לא מדליקים חנוכייה בערב שבת']),
        ('t_motzash_home', 'במוצאי שבת של חנוכה בבית, מה הסדר הרווח לפי השולחן ערוך ורוב הפוסקים?', 'bemoca' + "'" + 'Ey SabAt Sel xanukA babAyit, mA hasEder haravEx lefI haSulxAn arUx verOv haposkIm?', 'או״ח תרפ״א ב׳: בבית מבדילים קודם ואחר כך מדליקים חנוכייה משום תדיר קודם (ובבית הכנסת מדליקים קודם; ויש קהילות שגם בבית מדליקות קודם).',
         'הבדלה קודם ואחר כך הדלקת חנוכייה', ['מדליקים חנוכייה לפני צאת השבת', 'אין עושים הבדלה בחנוכה', 'מדליקים בלי ברכות']),
        ('t_left_door', 'היכן קובעים את החנוכייה בפתח הבית כדי להיות מוקף במצוות?', 'heyxAn kov' + "'" + 'Im Et haxanukiyA befEtax habAyit kedEy lihyOt mukAf bemicvOt?', 'או״ח תרע״א ז׳: מזוזה בימין ונר חנוכה משמאל, כך שהנכנס מוקף במצוות.',
         'בצד שמאל של הפתח מול המזוזה שבימין', ['בצד ימין מעל המזוזה', 'באמצע הרצפה בחצר', 'על גג הבניין']),
        ('t_sephardi_house', 'כמה חנוכיות מדליקים בבית לפי מנהג ספרד?', 'kAma xanukiyOt madlikIm babAyit lefI minhAg sfarAd?', 'שו״ע או״ח תרע״א ב׳: במנהג ספרד מדליקים חנוכייה אחת מרכזית לבית, מוסיף והולך לכל המשפחה.',
         'נר אחד לבית, מוסיף והולך לכל המשפחה', ['כל אחד מבני הבית מדליק חנוכייה משלו', 'רק הילדים מדליקים', 'מדליקים רק בלילה השמיני']),
        ('t_ashkenazi_house', 'כמה חנוכיות מדליקים בבית לפי מנהג אשכנז?', 'kAma xanukiyOt madlikIm babAyit lefI minhAg aSkenAz?', 'רמ״א או״ח תרע״א ב׳: במנהג אשכנז כל אחד מבני הבית מדליק חנוכייה משלו (מהדרין מן המהדרין).',
         'כל אחד מבני הבית מדליק חנוכייה משלו', ['נר אחד לבית, מוסיף והולך לכל המשפחה', 'רק הילדים מדליקים', 'מדליקים רק בלילה השמיני']),
        ('t_kavta', 'אם הדליק כראוי עם שמן לחצי שעה והנר כבה במקרה לאחר דקות ספורות, מה הדין?', 'Im hidlIk kara' + "'" + 'Uy Im SEmen laxacI Sa' + "'" + 'A vehanEr kavA bemikrE le' + "'" + 'axAr dakOt sfurOt, mA hadIn?', 'שבת כ״א ע״ב, או״ח תרע״ג ב׳: כבתה אין זקוק לה כי ההדלקה עצמה עושה את המצווה.',
         'כבתה אין זקוק לה כי הדלקה עושה מצווה', ['חייב לברך מחדש כל חמש דקות', 'הפסיד את מצוות כל ימי החנוכה', 'חייב להדליק שבע חנוכיות נוספות']),
        ('t_height_20', 'מה דין חנוכייה שהונחה בגובה של יותר מעשרים אמה מעל פני הקרקע?', 'mA dIn xanukiyA SehunxA begOva Sel yotEr me' + "'" + 'esrIm amA me' + "'" + 'Al pnEy hakarkA?', 'שבת כ״ב ע״א, או״ח תרע״א ו׳: למעלה מעשרים אמה פסולה כי אין העין שולטת בה ואין פרסומי ניסא.',
         'פסולה כי אין העין שולטת בה', ['מהודרת ביותר', 'כשרה רק ביום שישי', 'פטורה מברכה']),
        ('t_reason_hillel', 'מהו הנימוק של בית הלל לכך שמוסיפים נר בכל לילה?', 'mAhu hanimUk Sel bEyt hilEl lexAx SemosifIm nEr bexOl lAyla?', 'שבת כ״א ע״ב: מעלין בקודש ואין מורידין.',
         'מעלין בקודש ולא מורידין', ['לפי סדר האלף בית', 'כדי לחסוך בשמן', 'כי היום הראשון ארוך יותר']),
        ('t_duration_teen', 'מהו משך הבעירה המינימלי הנדרש מנר חנוכה?', 'mAhu mESex hab' + "'" + 'erA haminimAli hanidrAS minEr xanukA?', 'או״ח תרע״ב ב׳: לפחות חצי שעה לאחר צאת הכוכבים.',
         'לפחות חצי שעה', ['דקה אחת בלבד', 'עשר שעות לפחות', 'חמש דקות בלבד']),
        ('t_kosher_teen', 'איזו צורת חנוכייה כשרה לכתחילה על פי ההלכה?', 'Eyzo curAt xanukiyA kSerA lexatxilA al pI hahalaxA?', 'או״ח תרע״א ד׳: שמונה קנים בשורה ישרה ובגובה שווה, והשמש ניכר בנפרד.',
         'שמונה קנים בשורה ישרה ובגובה שווה ושמש נפרד', ['נרות מסודרים בעיגול צפוף כמו מדורה', 'נרות בגבהים שונים כמו מדרגות', 'חנוכייה בת חמישה קנים בלבד']),
    ]
    for grp, text, sound, clue, ans, others in hn_teen:
        register(ans, others)
        add('hanukkiah', '3', grp, 'hanukkiah', text, sound, clue, ans, others)

    # 3. BEIN_ADAM (#85) — שו"ע, רמב"ם, חפץ חיים
    ba_baby = [
        ('b_elder', 'אדם זקן עולה לאוטובוס ואין לו מקום לשבת, מה עושים?', 'adAm zakEn olE la' + "'" + 'otobUs ve' + "'" + 'Eyn lO makOm laSEvet, mA osIm?', 'ויקרא י״ט ל״ב: מפני שיבה תקום והדרת פני זקן.',
         'קמים ומפנים לו מקום', ['מתעלמים וממשיכים לשבת']),
        ('b_lost_friend', 'לחבר נפל הכדור או הקלמר לידנו, מה עושים?', 'lexavEr nafAl hakadUr O hakalmAr leyadEnu, mA osIm?', 'מצוות השבת אבידה — מחזירים לחבר מיד בשמחה.',
         'מחזירים לו מיד בשמחה', ['לוקחים לעצמנו']),
        ('b_guests', 'אורחים מגיעים לבקר בביתנו, איך מקבלים אותם?', 'orxIm magi' + "'" + 'Im levakEr beveytEnu, Eyx mekablIm otAm?', 'משנה אבות א׳ ט״ו: הווי מקבל את כל האדם בסבר פנים יפות.',
         'מקבלים אותם בסבר פנים יפות', ['סוגרים בפניהם את הדלת']),
        ('b_tzedakah', 'אוספים תרומה למשפחה שצריכה עזרה, מה עושים?', 'osfIm trumA lemiSpaxA SecrixA ezrA, mA osIm?', 'מצוות צדקה — נותנים בשמחה ובלב טוב.',
         'נותנים צדקה בשמחה', ['משחיתים מזון וציוד']),
        ('b_help_parents', 'אבא ואמא מבקשים עזרה בסידור הבית, מה עושים?', 'Aba ve' + "'" + 'Ima mevakSIm ezrA besidUr habAyit, mA osIm?', 'מצוות כיבוד אב ואם — עוזרים להורים בכבוד ובשמחה.',
         'עוזרים להורים בכבוד ובשמחה', ['מתווכחים וצועקים עליהם']),
        ('b_parent_seat', 'כיצד מכבדים את המקום הקבוע של אבא או אמא ליד השולחן?', 'keycAd mexabdIm Et hamakOm hakavU' + "'" + 'a Sel Aba O Ima leyAd haSulxAn?', 'יו״ד ר״מ ב׳: ממורא הורים שלא יושבים במקומם הקבוע.',
         'לא יושבים במקומם הקבוע', ['קוטעים את דבריהם בקול']),
        ('b_polite_talk', 'איך מדברים אל חברים בכיתה ובגינה?', 'Eyx medabrIm El xaverIm bakitA uvaginA?', 'דרך ארץ ושמירת הלשון — מדברים בכבוד ולא מעליבים.',
         'מדברים בכבוד ולא מעליבים', ['נותנים כינוי גנאי לחבר']),
        ('b_judge_favor', 'חבר איחר למפגש ואנו לא יודעים למה, מה עושים?', 'xavEr ixEr lamifgAS ve' + "'" + 'Anu lO yod' + "'" + 'Im lAma, mA osIm?', 'אבות א׳ ו׳: הווי דן את כל האדם לכף זכות.',
         'דנים אותו לכף זכות', ['ממהרים לכעוס ולהאשים']),
        ('b_bal_tashchit', 'כיצד מתייחסים לאוכל, לצעצועים ולעצים שבגינה?', 'keycAd mityaxasIm le' + "'" + 'Oxel, leca' + "'" + 'acu' + "'" + 'Im vela' + "'" + 'ecIm SebaginA?', 'מצוות בל תשחית — שומרים על רכוש וטבע ולא משחיתים.',
         'שומרים על רכוש וטבע ולא משחיתים', ['זורקים אוכל טוב בלי סיבה']),
        ('b_listen_parents', 'אמא מדברת ומספרת משהו חשוב, איך נוהגים?', 'Ima medabEret umesapEret mASehu xaSUv, Eyx nohagIm?', 'מקשיבים להורים בכבוד ולא קוטעים את דבריהם.',
         'עוזרים להורים בכבוד ובשמחה', ['קוטעים את דבריהם בקול']),
    ]
    for grp, text, sound, clue, ans, others in ba_baby:
        register(ans, others)
        add('bein_adam', '0', grp, 'bein_adam', text, sound, clue, ans, others)

    ba_little = [
        ('l_elder', 'עולה לאוטובוס סבא מבוגר שאין לו מקום ישיבה, מה המצווה לעשות?', 'olE la' + "'" + 'otobUs sAba mevugAr Se' + "'" + 'Eyn lO makOm yeSivA, mA hamicvA la' + "'" + 'asOt?', 'ויקרא י״ט ל״ב: מפני שיבה תקום והדרת פני זקן.',
         'קמים ומפנים לו מקום', ['מתעלמים וממשיכים לשבת', 'לוקחים לעצמנו']),
        ('l_named_item', 'מצאתם בגינה בקבוק מים שכתוב עליו שם של חבר, מה עושים?', 'mecatEm baginA bakbUk mAyim SekatUv alAv SEm Sel xavEr, mA osIm?', 'דברים כ״ב א׳: מצוות השבת אבידה — מחזירים לבעלים.',
         'מחזירים לו מיד בשמחה', ['לוקחים לעצמנו', 'מתעלמים וממשיכים לשבת']),
        ('l_avraham', 'איזו מצווה גדולה התפרסם בה אברהם אבינו כשישב בפתח האוהל?', 'Eyzo micvA gdolA hitparsEm bA avrahAm avInu kSeyaSAv befEtax ha' + "'" + 'Ohel?', 'בראשית י״ח: אברהם אבינו רץ לקבל אורחים — מצוות הכנסת אורחים.',
         'הכנסת אורחים', ['השבת אבידה', 'בל תשחית']),
        ('l_return_name', 'איך נקראת המצווה להחזיר חפץ שאבד לבעליו?', 'Eyx nikrEt hamicvA lehaxzIr xEfec Se' + "'" + 'avAd live' + "'" + 'alAv?', 'דברים כ״ב א׳–ג׳: השבת אבידה.',
         'השבת אבידה', ['הכנסת אורחים', 'בל תשחית']),
        ('l_no_waste', 'איך נקרא האיסור להרוס ולהשחית אוכל, עצים או רכוש ללא צורך?', 'Eyx nikrA ha' + "'" + 'isUr laharOs ulehaSxIt Oxel, ecIm O rexUS lelO cOrex?', 'דברים כ׳ י״ט: בל תשחית.',
         'בל תשחית', ['הכנסת אורחים', 'השבת אבידה']),
        ('l_parent_seat_lit', 'מה ממורא הורים לגבי הכיסא הקבוע של אבא או אמא?', 'mA mimorA horIm legabEy hakisE hakavU' + "'" + 'a Sel Aba O Ima?', 'יו״ד ר״מ ב׳: לא יושבים במקומו הקבוע של אביו או אמו.',
         'לא יושבים במקומם הקבוע', ['מתווכחים וצועקים עליהם', 'קוטעים את דבריהם בקול']),
        ('l_judge', 'חבר לא ענה לנו כשקראנו לו מרחוק, מה ראוי לחשוב?', 'xavEr lO anA lAnu kSekarAnu lO meraxOk, mA ra' + "'" + 'Uy laxSOv?', 'אבות א׳ ו׳: דנים לכף זכות — אולי לא שמע אותנו.',
         'דנים אותו לכף זכות', ['ממהרים לכעוס ולהאשים', 'נותנים כינוי גנאי לחבר']),
        ('l_tzedakah_lit', 'מהי הדרך הנכונה לקיים מצוות צדקה?', 'mahI hadErex hanexonA lekayEm micvAt cdakA?', 'נותנים בשמחה ובסבר פנים יפות (רמב״ם מתנות עניים י׳).',
         'נותנים צדקה בשמחה', ['נותן בעצב ובפנים זועפות', 'משחיתים מזון וציוד']),
        ('l_no_insult', 'מה חובה להקפיד בדיבור עם חברים?', 'mA xovA lehakpId badibUr Im xaverIm?', 'מדברים בכבוד ומתרחקים מהעלבות ומכינויי גנאי.',
         'מדברים בכבוד ולא מעליבים', ['נותנים כינוי גנאי לחבר', 'ממהרים לכעוס ולהאשים']),
        ('l_guests_lit', 'כיצד מקבלים אורחים שנכנסים הביתה?', 'keycAd mekablIm orxIm SenixnasIm habAyta?', 'מקבלים אותם בסבר פנים יפות ובשמחה.',
         'מקבלים אותם בסבר פנים יפות', ['סוגרים בפניהם את הדלת', 'מתעלמים וממשיכים לשבת']),
    ]
    for grp, text, sound, clue, ans, others in ba_little:
        register(ans, others)
        add('bein_adam', '1', grp, 'bein_adam', text, sound, clue, ans, others)

    ba_big = [
        ('g_siman', 'מצאתם ברחוב ארנק או שעון עם סימן זיהוי ברור, מה הדין לפי השולחן ערוך?', 'mecatEm barexOv arnAk O Sa' + "'" + 'On Im simAn zihUy barUr, mA hadIn lefI haSulxAn arUx?', 'בבא מציעא ב׳, חו״מ רנ״ט–רס״ב: חפץ שיש בו סימן חייבים להכריז ולהחזיר לבעליו.',
         'חייב להכריז ולהחזיר לבעליו', ['הרי אלו שלו', 'זורק את החפץ לפח', 'מוכר אותו מיד']),
        ('g_no_siman', 'מצאתם מטבע בודד בלי שום סימן זיהוי באמצע רחוב הומה אדם, מה הדין במשנה?', 'mecatEm matbE' + "'" + 'a bodEd blI SUm simAn zihUy be' + "'" + 'Emca rexOv homE adAm, mA hadIn bamiSnA?', 'משנה בבא מציעא ב׳ א׳, חו״מ רס״ב: מעות מפוזרות בלי סימן ברשות הרבים — הרי אלו שלו (כי הבעלים התייאשו).',
         'הרי אלו שלו', ['חייב להכריז ולהחזיר לבעליו', 'זורק את החפץ לפח', 'מוכר אותו מיד']),
        ('g_lashon_hara', 'איך נקרא דיבור של גנאי על אדם אחר, אפילו כשהדברים הם אמת?', 'Eyx nikrA dibUr Sel gnAy al adAm axEr, afIlu kSehadvarIm hEm emEt?', 'רמב״ם דעות ז׳ ב׳, חפץ חיים: גנאי על חבר גם כשהוא אמת הוא איסור לשון הרע.',
         'לשון הרע', ['רכילות', 'אונאת דברים', 'לשון הרע לתועלת']),
        ('g_rechilut', 'איך נקרא סיפור לחבר שפלוני דיבר עליו רעה וגורם לשנאה ביניהם?', 'Eyx nikrA sipUr lexavEr SeplonI dibEr alAv ra' + "'" + 'A vegorEm lesin' + "'" + 'A beyneyhEm?', 'ויקרא י״ט ט״ז, רמב״ם דעות ז׳ א׳: לא תלך רכיל בעמך — זוהי רכילות.',
         'רכילות', ['לשון הרע', 'אונאת דברים', 'בל תשחית']),
        ('g_onaat_devarim', 'איך נקרא איסור העלבת אדם בדיבור או קריאה לו בכינוי גנאי?', 'Eyx nikrA isUr ha' + "'" + 'alavAt adAm bedibUr O kri' + "'" + 'A lO bexinUy gnAy?', 'בבא מציעא נ״ח ע״ב, חו״מ רכ״ח: פגיעה ברגשות הזולת בדיבור היא אונאת דברים.',
         'אונאת דברים', ['רכילות', 'בל תשחית', 'השבת אבידה']),
        ('g_kibud', 'מאכיל, משקה, מלביש ומסייע להורים, איזו משתי המצוות זו?', 'ma' + "'" + 'axIl, maSkE, malbIS umesayE' + "'" + 'a lahorIm, Eyzo miStEy hamicvOt zO?', 'קידושין ל״א ע״ב, יו״ד ר״מ ד׳: סיוע ושירות להורים הוא כיבוד הורים.',
         'כיבוד הורים', ['מורא הורים', 'הכנסת אורחים', 'השבת אבידה']),
        ('g_mora', 'לא יושב במקומם הקבוע ולא סותר את דבריהם, איזו משתי המצוות זו?', 'lO yoSEv bimkomAm hakavU' + "'" + 'a velO sotEr Et divreyhEm, Eyzo miStEy hamicvOt zO?', 'קידושין ל״א ע״ב, יו״ד ר״מ ב׳: כבוד והימנעות מפגיעה במעמד ההורים הוא מורא הורים.',
         'מורא הורים', ['כיבוד הורים', 'אונאת דברים', 'בל תשחית']),
        ('g_revenge', 'חבר לא השאיל לך מחק אתמול, ולכן היום אתה מסרב להשאיל לו, על איזה איסור עוברים?', 'xavEr lO hiS' + "'" + 'Il lexA maxAk etmOl, velaxEn hayOm atA mesarEv lehaS' + "'" + 'Il lO, al Eyze isUr ovrIm?', 'ויקרא י״ט י״ח, רמב״ם דעות ז׳ ז׳: לא תיקום ולא תיטור.',
         'לא תיקום ולא תיטור', ['בל תשחית', 'רכילות', 'השבת אבידה']),
        ('g_veahavta', 'איזה פסוק מפרשת קדושים קרא לו רבי עקיבא כלל גדול בתורה?', 'Eyze pasUk miparSAt kdoSIm karA lO rabI akIva klAl gadOl batorA?', 'ויקרא י״ט י״ח, ירושלמי נדרים ט׳ ד׳: ואהבת לרעך כמוך.',
         'ואהבת לרעך כמוך', ['לא תיקום ולא תיטור', 'בל תשחית', 'השבת אבידה']),
        ('g_bal_big', 'איזו מצווה אוסרת להשחית עץ פרי, בגד או אוכל טוב ללא תועלת?', 'Eyzo micvA osEret lehaSxIt Ec prI, bEged O Oxel tOv lelO to' + "'" + 'Elet?', 'דברים כ׳ י״ט, רמב״ם מלכים ו׳ י׳: בל תשחית.',
         'בל תשחית', ['אונאת דברים', 'מורא הורים', 'רכילות']),
    ]
    for grp, text, sound, clue, ans, others in ba_big:
        register(ans, others)
        add('bein_adam', '2', grp, 'bein_adam', text, sound, clue, ans, others)

    ba_teen = [
        ('t_rambam_top', 'מהי המעלה העליונה ביותר בשמונה מעלות הצדקה של הרמב״ם?', 'mahI hama' + "'" + 'alA ha' + "'" + 'elyonA beyotEr biSmonE ma' + "'" + 'alOt hacdakA Sel harambAm?', 'רמב״ם הלכות מתנות עניים י׳ ז׳: המחזיק ביד ישראל שמך — נותן לו הלוואה, שותפות או עבודה עד שלא יצטרך לבריות.',
         'העמדת עני על רגליו בהלוואה או שותפות', ['מתן בסתר ששניהם אינם מכירים זה את זה', 'נותן בעצב ובפנים זועפות', 'מתפאר בקול בפני כולם שתרם']),
        ('t_rambam_second', 'מהי המעלה השנייה בשמונה מעלות הצדקה של הרמב״ם?', 'mahI hama' + "'" + 'alA haSniyA biSmonE ma' + "'" + 'alOt hacdakA Sel harambAm?', 'רמב״ם מתנות עניים י׳ ח׳: מתן בסתר — הנותן אינו יודע למי נתן, והעני אינו יודע ממי קיבל.',
         'מתן בסתר ששניהם אינם מכירים זה את זה', ['העמדת עני על רגליו בהלוואה או שותפות', 'נותן בעצב ובפנים זועפות', 'מתפאר בקול בפני כולם שתרם']),
        ('t_rambam_lowest', 'מהי המעלה הנמוכה ביותר בשמונה מעלות הצדקה של הרמב״ם?', 'mahI hama' + "'" + 'alA hanemuxA beyotEr biSmonE ma' + "'" + 'alOt hacdakA Sel harambAm?', 'רמב״ם מתנות עניים י׳ י״ד: הנותן בעצב ובפנים זועפות מאבד את יופייה של המצווה.',
         'נותן בעצב ובפנים זועפות', ['העמדת עני על רגליו בהלוואה או שותפות', 'מתן בסתר ששניהם אינם מכירים זה את זה', 'מתפאר בקול בפני כולם שתרם']),
        ('t_toeles', 'מה דין דיבור שלילי על אדם אחר כאשר הדבר נדרש להציל תלמיד מבריונות או מסכנה לפי החפץ חיים?', 'mA dIn dibUr SlilI al adAm axEr ka' + "'" + 'aSEr hadavAr nidrAS lehacIl talmId mibiryOnut O misakanA lefI haxafEc xayIm?', 'חפץ חיים כללי לשון הרע י׳ ורכילות ט׳: לשון הרע לתועלת מותר ואף חובה בתנאיו כדי להציל מנזק או סכנה.',
         'מותר ואף חובה לספר כדי להציל מסכנה או נזק', ['אסור לדווח גם כשחבר בסכנה', 'מותר לרכל סתם לשם בידור', 'מותר להעליב אם הדבר נכון']),
        ('t_zaken', 'תלמיד חכם מבוגר מצא שקית כבדה שאילו הייתה שלו לא היה נוטלה ברחוב מפני כבודו, כיצד נקרא פטור זה?', 'talmId xaxAm mevugAr macA sakIt kvedA Se' + "'" + 'Ilu haytA SelO lO hayA notlA barexOv mipnEy kvodO, keycAd nikrA ptUr zE?', 'בבא מציעא ל׳ ע״א, חו״מ רס״ג א׳: זקן ואינה לפי כבודו פטור (וטוב שינהג לפנים משורת הדין).',
         'זקן ואינה לפי כבודו', ['אבידה מדעת', 'אונאת דברים', 'בל תשחית']),
        ('t_aveda_midaat', 'אדם שהניח חפץ במקום לא שמור בכוונה תחילה בלי לדאוג לו, כיצד מגדיר השולחן ערוך חפץ זה?', 'adAm SehenI' + "'" + 'ax xEfec bemakOm lO SamUr bexavanA txilA blI lid' + "'" + 'Og lO, keycAd magdIr haSulxAn arUx xEfec zE?', 'חו״מ רס״א ד׳: אבידה מדעת — אין חיוב לטרוח בהשבתה (אך אסור ליטול אותה לעצמו).',
         'אבידה מדעת', ['זקן ואינה לפי כבודו', 'אונאת דברים', 'לשון הרע לתועלת']),
        ('t_kibud_vs_mora', 'איזו מצווה כוללת איסור לסתור את דברי ההורים או לשבת במקומם?', 'Eyzo micvA kolElet isUr listOr Et divrEy hahorIm O laSEvet bimkomAm?', 'יו״ד ר״מ ב׳: מורא הורים.',
         'מורא הורים', ['כיבוד הורים', 'אונאת דברים', 'הכנסת אורחים']),
        ('t_lashon_true', 'אם סיפור הגנאי על חבר הוא אמת לאמיתה ואין בו תועלת, האם מותר לספרו?', 'Im sipUr hagnAy al xavEr hU emEt la' + "'" + 'amitA ve' + "'" + 'Eyn bO to' + "'" + 'Elet, ha' + "'" + 'Im mutAr lesaprO?', 'חפץ חיים א׳ א׳: זהו בדיוק איסור לשון הרע (שקר הוא מוציא שם רע החמור עוד יותר).',
         'לשון הרע', ['לשון הרע לתועלת', 'מותר להעליב אם הדבר נכון', 'מותר לרכל סתם לשם בידור']),
        ('t_onaat_teen', 'המזכיר לבעל תשובה את מעשיו הראשונים כדי לצער אותו עובר על איזה איסור?', 'hamazkIr levA' + "'" + 'al tSuvA Et ma' + "'" + 'asAv hariSonIm kedEy leca' + "'" + 'Er otO ovEr al Eyze isUr?', 'משנה בבא מציעא ד׳ י׳, חו״מ רכ״ח ד׳: אונאת דברים — וחמורה מאונאת ממון.',
         'אונאת דברים', ['רכילות', 'אבידה מדעת', 'בל תשחית']),
        ('t_veahavta_teen', 'מהו הפסוק המוגדר בדברי רבי עקיבא ככלל גדול בתורה?', 'mAhu hapasUk hamugdAr bedivrEy rabI akIva kixlAl gadOl batorA?', 'ירושלמי נדרים ט׳ ד׳: ואהבת לרעך כמוך (ויקרא י״ט י״ח).',
         'ואהבת לרעך כמוך', ['לא תיקום ולא תיטור', 'בל תשחית', 'אבידה מדעת']),
    ]
    for grp, text, sound, clue, ans, others in ba_teen:
        register(ans, others)
        add('bein_adam', '3', grp, 'bein_adam', text, sound, clue, ans, others)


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
    mitzvot_chesed_banks(previews)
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
