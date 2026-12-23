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


def nature_and_creation(previews):
    choice_ipa = {
        # CREATION (#56)
        'יום ראשון': 'yOm riSOn',
        'יום שני': 'yOm SenI',
        'יום שלישי': 'yOm SliSI',
        'יום רביעי': 'yOm revi' + "'" + 'I',
        'יום חמישי': 'yOm xamiSI',
        'יום שישי': 'yOm SiSI',
        'יום השבת': 'yOm haSabAt',
        'אור והבדלה בין יום ללילה': 'Or vehavdalA bEyn yOm lelAyla',
        'רקיע בין מים למים': 'rakI' + "'" + 'a bEyn mAyim lemAyim',
        'יבשה, ימים וצמחים': 'yabaSA, yamIm ucemaxIm',
        'שמש, ירח וכוכבים': 'SEmeS, yarE' + "'" + 'ax vexoxavIm',
        'דגים ועופות': 'dagIm ve' + "'" + 'ofOt',
        'בהמות, חיות ואדם': 'behemOt, xayOt ve' + "'" + 'adAm',
        'מנוחה וקידוש השבת': 'menuxA vekidUS haSabAt',
        'כי מלאכת המים לא נגמרה עד שלישי': 'kI melExet hamAyim lO nigmerA Ad SliSI',
        'כי עדיין לא נבראו בעלי חיים': 'kI adAyin lO nivre' + "'" + 'U ba' + "'" + 'alEy xayIm',
        'כי היום השני היה קצר יותר': 'kI hayOm haSenI hayA kacAr yotEr',
        'כי השמש עדיין לא שקעה': 'kI haSEmeS adAyin lO Sak' + "'" + 'A',
        'נבראו בראשון ונתלו ברקיע ברביעי': 'nivre' + "'" + 'U bariSOn venitlU barakI' + "'" + 'a barevi' + "'" + 'I',
        'נבראו רק בשבת בבוקר': 'nivre' + "'" + 'U rAk beSabAt babOker',
        'נבראו ביום חמישי עם העופות': 'nivre' + "'" + 'U beyOm xamiSI Im ha' + "'" + 'ofOt',
        'נבראו לפני בריאת האור': 'nivre' + "'" + 'U lifnEy bri' + "'" + 'At ha' + "'" + 'Or',
        'מנוחה': 'menuxA',
        'עוד יבשה': 'Od yabaSA',
        'עוד כוכבים': 'Od koxavIm',
        'עוד עצים': 'Od ecIm',
        'בערב שבת בין השמשות': 'be' + "'" + 'Erev SabAt bEyn haSmaSOt',
        'בבוקר יום ראשון': 'babOker yOm riSOn',
        'בצהרי יום רביעי': 'becohorEy yOm revi' + "'" + 'I',
        'במוצאי שבת': 'bemoca' + "'" + 'Ey SabAt',
        'פעמיים כי טוב': 'pa' + "'" + 'amAyim kI tOv',
        'טוב מאוד': 'tOv me' + "'" + 'Od',
        'לא נאמר בו כי טוב': 'lO ne' + "'" + 'emAr bO kI tOv',
        'ויברך ויקדש אותו': 'vayvarEx vaykadES otO',
        'עשרה דברים': 'asarA dvarIm',
        'שלושה דברים': 'SloSA dvarIm',
        'שני דברים': 'SnEy dvarIm',
        'דבר אחד בלבד': 'davAr exAd bilvAd',
        # ANIMAL_DIET (#44)
        'אוכל צמחים': 'oxEl cemaxIm',
        'אוכל בשר': 'oxEl basAr',
        'אוכל כול': 'oxEl kOl',
        'אוכלי צמחים': 'oxlEy cemaxIm',
        'אוכלי בשר': 'oxlEy basAr',
        'אוכלי כול': 'oxlEy kOl',
        'עשב, עלים וזרעים': 'Esev, alIm uzra' + "'" + 'Im',
        'בשר של בעלי חיים': 'basAr Sel ba' + "'" + 'alEy xayIm',
        'גם צמחים וגם בעלי חיים': 'gAm cemaxIm vegAm ba' + "'" + 'alEy xayIm',
        'אבנים וחול בלבד': 'avanIm vexOl bilvAd',
        'שיניים טוחנות שטוחות ורחבות': 'SinAyim toxanOt StuxOt urxavOt',
        'ניבים חדים ומעוקלים לקריעת בשר': 'nivIm xadIm ume' + "'" + 'ukalIm likri' + "'" + 'At basAr',
        'מערכת עיכול ארוכה לפירוק תאית': 'ma' + "'" + 'arExet ikUl arukA leferUk ta' + "'" + 'It',
        'מקור מאונקל וחד לקריעת טרף': 'makOr me' + "'" + 'unkAl vexAd likri' + "'" + 'At tEref',
        'מקור חרוטי וקצר לפיצוח זרעים': 'makOr xarutI vekacAr leficU' + "'" + 'ax zra' + "'" + 'Im',
        'צרכן ראשוני': 'carxAn riSonI',
        'טורף על': 'torEf Al',
        'מפרק שאריות בקרקע': 'mefarEk Se' + "'" + 'eriyOt bakarkA',
        'יצרן מזון באור השמש': 'yacrAn mazOn be' + "'" + 'Or haSEmeS',
        'אוכל נבלות המנקה את הטבע': 'oxEl nevelOt hamenakE Et hatEva',
        'מאביק פרחים עיקרי': 'ma' + "'" + 'avIk praxIm ikarI',
        'צמח ירוק': 'cEmax yarOk',
        'מערכת עיכול קצרה במיוחד': 'ma' + "'" + 'arExet ikUl kcarA bimyuxAd',
        'ללא שיניים כלל': 'lelO SinAyim klAl',
        'רק שיניים חותכות': 'rAk SinAyim xotxOt',
        # ANIMAL_HOMES (#100)
        'קן': 'kEn',
        'כוורת': 'kavEret',
        'מלונה': 'melunA',
        'שריון': 'SiryOn',
        'ים': 'yAm',
        'קורים': 'kurIm',
        'רפת': 'rEfet',
        'לול': 'lUl',
        'דיר': 'dIr',
        'אורווה': 'urvA',
        'שובך': 'SovAx',
        'מחילה': 'mexilA',
        'מאורה': 'me' + "'" + 'urA',
        'קונכייה': 'konxiyA',
        'קן נמלים': 'kEn nemalIm',
        'סכר ענפים בנהר': 'sExer anafIm banahAr',
        'תל טרמיטים': 'tEl termItim',
        'מערה': 'me' + "'" + 'arA',
        'קן על מצוק גבוה': 'kEn al macOk gavO' + "'" + 'a',
        'קונכייה ריקה': 'konxiyA rekA',
        'מדבר הנגב': 'midbAr hanEgev',
        'חורש ים תיכוני': 'xOreS yAm tixonI',
        'נחל וביצה': 'nAxal uvicA',
        'שונית אילת': 'SunIt eylAt',
    }

    def register(ans, others):
        for c in (ans, *others):
            assert c in choice_ipa, f'Missing IPA for choice: {c}'
            previews[c] = choice_ipa[c]

    # 1. CREATION (#56) — בראשית א'–ב' ג', רש"י וחז"ל
    cr_baby = [
        ('b_light', 'באיזה יום ברא השם את האור?', 'be' + "'" + 'Eyze yOm barA haSEm Et ha' + "'" + 'Or?', 'בראשית א׳ ג׳: ויאמר אלהים יהי אור — ביום ראשון.',
         'יום ראשון', ['יום השבת'], '-'),
        ('b_trees', 'באיזה יום נבראו העצים והצמחים?', 'be' + "'" + 'Eyze yOm nivre' + "'" + 'U ha' + "'" + 'ecIm vehacemaxIm?', 'בראשית א׳ י״א–י״ג: דשא, עשב ועצי פרי — ביום שלישי.',
         'יום שלישי', ['יום חמישי'], 'art:food_tree'),
        ('b_sun', 'באיזה יום נקבעו השמש והירח בשמים?', 'be' + "'" + 'Eyze yOm nikbe' + "'" + 'U haSEmeS vehayarE' + "'" + 'ax baSamAyim?', 'בראשית א׳ ט״ז–י״ט: המאורות והכוכבים — ביום רביעי.',
         'יום רביעי', ['יום ראשון'], '-'),
        ('b_fish', 'באיזה יום נבראו הדגים והציפורים?', 'be' + "'" + 'Eyze yOm nivre' + "'" + 'U hadagIm vehaciporIm?', 'בראשית א׳ כ׳–כ״ג: דגי הים ועוף השמים — ביום חמישי.',
         'יום חמישי', ['יום שלישי'], '-'),
        ('b_cow', 'באיזה יום נבראו הפרה והכבשה?', 'be' + "'" + 'Eyze yOm nivre' + "'" + 'U haparA vehakivsA?', 'בראשית א׳ כ״ד–ל״א: בהמות, חיות והאדם — ביום שישי.',
         'יום שישי', ['יום רביעי'], 'art:animal_cow'),
        ('b_lion', 'באיזה יום נברא האריה?', 'be' + "'" + 'Eyze yOm nivrA ha' + "'" + 'aryE?', 'בראשית א׳ כ״ד: חיות הארץ נבראו ביום שישי.',
         'יום שישי', ['יום שני'], 'art:animal_lion'),
        ('b_shabbat', 'איזה יום הוא יום המנוחה?', 'Eyze yOm hU yOm hamenuxA?', 'בראשית ב׳ ב׳–ג׳: השם שבת מכל מלאכתו ביום השביעי — שבת.',
         'יום השבת', ['יום ראשון'], '-'),
        ('b_day1_what', 'מה ברא השם ביום ראשון?', 'mA barA haSEm beyOm riSOn?', 'ביום ראשון נברא האור (בראשית א׳ ג׳–ה׳).',
         'אור והבדלה בין יום ללילה', ['דגים ועופות'], '-'),
        ('b_day5_what', 'מה ברא השם ביום חמישי?', 'mA barA haSEm beyOm xamiSI?', 'ביום חמישי נבראו הדגים והעופות (בראשית א׳ כ׳–כ״ג).',
         'דגים ועופות', ['שמש, ירח וכוכבים'], '-'),
        ('b_day6_what', 'מה ברא השם ביום שישי?', 'mA barA haSEm beyOm SiSI?', 'ביום שישי נבראו הבהמות, החיות והאדם (בראשית א׳ כ״ד–ל״א).',
         'בהמות, חיות ואדם', ['רקיע בין מים למים'], 'art:animal_sheep'),
    ]
    for grp, text, sound, clue, ans, others, extra in cr_baby:
        register(ans, others)
        add('creation', '0', grp, 'creation', text, sound, clue, ans, others, extra)

    cr_little = [
        ('l_day1', 'מה נברא ביום ראשון?', 'mA nivrA beyOm riSOn?', 'בראשית א׳ ג׳–ה׳: האור וההבדלה בין אור לחושך.',
         'אור והבדלה בין יום ללילה', ['שמש, ירח וכוכבים', 'יבשה, ימים וצמחים'], '-'),
        ('l_day2', 'מה נברא ביום שני?', 'mA nivrA beyOm SenI?', 'בראשית א׳ ו׳–ח׳: הרקיע המבדיל בין מים עליונים לתחתונים.',
         'רקיע בין מים למים', ['דגים ועופות', 'בהמות, חיות ואדם'], '-'),
        ('l_day3', 'מה נברא ביום שלישי?', 'mA nivrA beyOm SliSI?', 'בראשית א׳ ט׳–י״ג: היקוות המים, היבשה והצמחים.',
         'יבשה, ימים וצמחים', ['רקיע בין מים למים', 'שמש, ירח וכוכבים'], 'art:food_tree'),
        ('l_day4', 'מה נתלה ברקיע ביום רביעי?', 'mA nitlA barakI' + "'" + 'a beyOm revi' + "'" + 'I?', 'בראשית א׳ י״ד–י״ט: השמש, הירח והכוכבים.',
         'שמש, ירח וכוכבים', ['אור והבדלה בין יום ללילה', 'דגים ועופות'], '-'),
        ('l_day5', 'מה נברא ביום חמישי?', 'mA nivrA beyOm xamiSI?', 'בראשית א׳ כ׳–כ״ג: דגים, יצורי הים ועופות.',
         'דגים ועופות', ['בהמות, חיות ואדם', 'יבשה, ימים וצמחים'], '-'),
        ('l_day6', 'מה נברא ביום שישי?', 'mA nivrA beyOm SiSI?', 'בראשית א׳ כ״ד–ל״א: בהמות, חיות ורמשי הארץ והאדם.',
         'בהמות, חיות ואדם', ['דגים ועופות', 'מנוחה וקידוש השבת'], 'art:animal_cow'),
        ('l_day7', 'מה מיוחד ביום השבת?', 'mA meyuxAd beyOm haSabAt?', 'בראשית ב׳ א׳–ג׳: השם שבת מכל מלאכתו, בירך וקידש את השבת.',
         'מנוחה וקידוש השבת', ['אור והבדלה בין יום ללילה', 'רקיע בין מים למים'], '-'),
        ('l_when_sky', 'באיזה יום נברא הרקיע?', 'be' + "'" + 'Eyze yOm nivrA harakI' + "'" + 'a?', 'הרקיע נברא ביום שני (בראשית א׳ ו׳–ח׳).',
         'יום שני', ['יום ראשון', 'יום שלישי'], '-'),
        ('l_when_land', 'באיזה יום נראתה היבשה וצמחו העצים?', 'be' + "'" + 'Eyze yOm nir' + "'" + 'atA hayabaSA vecamxU ha' + "'" + 'ecIm?', 'היבשה והצמחים נבראו ביום שלישי (בראשית א׳ ט׳–י״ג).',
         'יום שלישי', ['יום שני', 'יום רביעי'], 'art:food_tree'),
        ('l_when_stars', 'באיזה יום נתלו השמש, הירח והכוכבים?', 'be' + "'" + 'Eyze yOm nitlU haSEmeS, hayarE' + "'" + 'ax vehakoxavIm?', 'המאורות נתלו ברקיע ביום רביעי (בראשית א׳ י״ד–י״ט).',
         'יום רביעי', ['יום ראשון', 'יום חמישי'], '-'),
        ('l_when_birds', 'באיזה יום נבראו הדגים והעופות?', 'be' + "'" + 'Eyze yOm nivre' + "'" + 'U hadagIm veha' + "'" + 'ofOt?', 'דגים ועופות נבראו ביום חמישי (בראשית א׳ כ׳–כ״ג).',
         'יום חמישי', ['יום שישי', 'יום שלישי'], '-'),
        ('l_when_adam', 'באיזה יום נברא האדם הראשון?', 'be' + "'" + 'Eyze yOm nivrA ha' + "'" + 'adAm hariSOn?', 'האדם ובעלי החיים היבשתיים נבראו ביום שישי (בראשית א׳ כ״ז).',
         'יום שישי', ['יום חמישי', 'יום השבת'], '-'),
    ]
    for grp, text, sound, clue, ans, others, extra in cr_little:
        register(ans, others)
        add('creation', '1', grp, 'creation', text, sound, clue, ans, others, extra)

    cr_big = [
        ('g_light_vs_sun', 'האור נברא ביום ראשון, ובאיזה יום נתלו השמש והירח?', 'ha' + "'" + 'Or nivrA beyOm riSOn, uve' + "'" + 'Eyze yOm nitlU haSEmeS vehayarE' + "'" + 'ax?', 'האור ביום ראשון (א׳ ג׳), והמאורות ברקיע ביום רביעי (א׳ י״ד–י״ט).',
         'יום רביעי', ['יום ראשון', 'יום שני', 'יום שלישי'], '-'),
        ('g_sky_vs_land', 'הרקיע נברא ביום שני, ובאיזה יום נראתה היבשה והצמחים?', 'harakI' + "'" + 'a nivrA beyOm SenI, uve' + "'" + 'Eyze yOm nir' + "'" + 'atA hayabaSA vehacemaxIm?', 'יום שני לרקיע, ויום שלישי להיקוות המים, היבשה והצמחים (א׳ ט׳–י״ג).',
         'יום שלישי', ['יום שני', 'יום רביעי', 'יום חמישי'], 'art:food_tree'),
        ('g_fish_vs_land', 'דגים ועופות נבראו ביום חמישי, ובאיזה יום נבראו בהמות וחיות הארץ?', 'dagIm ve' + "'" + 'ofOt nivre' + "'" + 'U beyOm xamiSI, uve' + "'" + 'Eyze yOm nivre' + "'" + 'U behemOt vexayOt ha' + "'" + 'Arec?', 'חיות היבשה, הבהמות והאדם נבראו ביום שישי (בראשית א׳ כ״ד–ל״א).',
         'יום שישי', ['יום חמישי', 'יום רביעי', 'יום שלישי'], 'art:animal_gazelle'),
        ('g_twice_good', 'באיזה יום נאמר בתורה פעמיים כי טוב?', 'be' + "'" + 'Eyze yOm ne' + "'" + 'emAr batorA pa' + "'" + 'amAyim kI tOv?', 'בראשית א׳ י׳ וי״ב, ורש״י שם: בשלישי פעמיים כי טוב — על גמר המים ועל הצמחים.',
         'יום שלישי', ['יום שני', 'יום רביעי', 'יום שישי'], '-'),
        ('g_no_good', 'באיזה יום מששת ימי הבריאה לא נאמר בו כי טוב?', 'be' + "'" + 'Eyze yOm miSESet yemEy habri' + "'" + 'A lO ne' + "'" + 'emAr bO kI tOv?', 'רש״י בראשית א׳ ז׳: ביום שני לא נאמר כי טוב כי מלאכת המים לא נגמרה עד שלישי.',
         'יום שני', ['יום ראשון', 'יום שלישי', 'יום חמישי'], '-'),
        ('g_very_good', 'איזה ביטוי מיוחד נאמר בסוף יום שישי על כל הבריאה?', 'Eyze bitUy meyuxAd ne' + "'" + 'emAr besOf yOm SiSI al kOl habri' + "'" + 'A?', 'בראשית א׳ ל״א: וירא אלהים את כל אשר עשה והנה טוב מאוד.',
         'טוב מאוד', ['פעמיים כי טוב', 'לא נאמר בו כי טוב', 'ויברך ויקדש אותו'], '-'),
        ('g_shabbat_lack', 'מה היה חסר לעולם עד שבאה שבת לפי רש״י?', 'mA hayA xasEr la' + "'" + 'olAm Ad SebA' + "'" + 'a SabAt lefI rASi?', 'רש״י בראשית ב׳ ב׳ (מבראשית רבה י׳ ט׳): באת שבת — באת מנוחה.',
         'מנוחה', ['עוד יבשה', 'עוד כוכבים', 'עוד עצים'], '-'),
        ('g_why_day2', 'מדוע לא נאמר כי טוב ביום שני לפי רש״י?', 'madU' + "'" + 'a lO ne' + "'" + 'emAr kI tOv beyOm SenI lefI rASi?', 'רש״י א׳ ז׳ ובראשית רבה ד׳ ו׳: מלאכת המים החלה בשני והסתיימה רק בשלישי.',
         'כי מלאכת המים לא נגמרה עד שלישי', ['כי עדיין לא נבראו בעלי חיים', 'כי היום השני היה קצר יותר', 'כי השמש עדיין לא שקעה'], '-'),
        ('g_verse_trees', 'תדשא הארץ דשא עשב מזריע זרע ועץ פרי, לאיזה יום שייך הפסוק?', 'tadSE ha' + "'" + 'Arec dESe Esev mazrI' + "'" + 'a zEra ve' + "'" + 'Ec prI, le' + "'" + 'Eyze yOm SayAx hapasUk?', 'בראשית א׳ י״א–י״ג: צמיחת העשב ועצי הפרי ביום שלישי.',
         'יום שלישי', ['יום שני', 'יום רביעי', 'יום שישי'], 'art:food_tree'),
        ('g_verse_sea', 'ישרצו המים שרץ נפש חיה ועוף יעופף על הארץ, לאיזה יום שייך הפסוק?', 'yiSrecU hamAyim SErec nEfeS xayA ve' + "'" + 'Of ye' + "'" + 'ofEf al ha' + "'" + 'Arec, le' + "'" + 'Eyze yOm SayAx hapasUk?', 'בראשית א׳ כ׳–כ״ג: שרצי המים והעופות ביום חמישי.',
         'יום חמישי', ['יום שלישי', 'יום רביעי', 'יום שישי'], '-'),
        ('g_shabbat_verse', 'מה נאמר על היום השביעי בפרשת בראשית?', 'mA ne' + "'" + 'emAr al hayOm haSvi' + "'" + 'I befarSAt berESit?', 'בראשית ב׳ ג׳: ויברך אלהים את יום השביעי ויקדש אותו.',
         'ויברך ויקדש אותו', ['פעמיים כי טוב', 'טוב מאוד', 'לא נאמר בו כי טוב'], '-'),
    ]
    for grp, text, sound, clue, ans, others, extra in cr_big:
        register(ans, others)
        add('creation', '2', grp, 'creation', text, sound, clue, ans, others, extra)

    cr_teen = [
        ('t_luminaries', 'כיצד מיישבים רש״י וחז״ל במסכת חגיגה בין בריאת האור ביום ראשון למאורות ברביעי?', 'keycAd meyaSvIm rASi vexazAl bemasExet xagigA bEyn bri' + "'" + 'At ha' + "'" + 'Or beyOm riSOn lame' + "'" + 'orOt barevi' + "'" + 'I?', 'רש״י בראשית א׳ י״ד וחגיגה י״ב ע״א: המאורות נבראו ביום ראשון ונתלו ברקיע ביום רביעי.',
         'נבראו בראשון ונתלו ברקיע ברביעי', ['נבראו רק בשבת בבוקר', 'נבראו ביום חמישי עם העופות', 'נבראו לפני בריאת האור'], '-'),
        ('t_avot_ten', 'מתי נבראו עשרת הדברים המיוחדים במשנה אבות?', 'matAy nivre' + "'" + 'U asEret hadvarIm hameyuxadIm bamiSnA avOt?', 'משנה אבות ה׳ ו׳: עשרה דברים נבראו בערב שבת בין השמשות.',
         'בערב שבת בין השמשות', ['בבוקר יום ראשון', 'בצהרי יום רביעי', 'במוצאי שבת'], '-'),
        ('t_chagigah_ten', 'כמה דברים נבראו ביום ראשון על פי הגמרא במסכת חגיגה?', 'kAma dvarIm nivre' + "'" + 'U beyOm riSOn al pI hagmarA bemasExet xagigA?', 'חגיגה י״ב ע״א: עשרה דברים נבראו ביום ראשון (שמים וארץ, תוהו ובוהו, אור וחושך, רוח ומים, מידת יום ומידת לילה).',
         'עשרה דברים', ['שלושה דברים', 'שני דברים', 'דבר אחד בלבד'], '-'),
        ('t_day2_rashi', 'מדוע על פי בראשית רבה ורש״י לא נאמר כי טוב ביום שני?', 'madU' + "'" + 'a al pI berESit rabA verASi lO ne' + "'" + 'emAr kI tOv beyOm SenI?', 'בראשית רבה ד׳ ו׳, רש״י א׳ ז׳: מלאכת המים לא הסתיימה ביום שני אלא ביום שלישי.',
         'כי מלאכת המים לא נגמרה עד שלישי', ['כי עדיין לא נבראו בעלי חיים', 'כי היום השני היה קצר יותר', 'כי השמש עדיין לא שקעה'], '-'),
        ('t_shabbat_rashi', 'מה חסר לעולם ביום השביעי ונוצר עם כניסת השבת לפי רש״י?', 'mA xasEr la' + "'" + 'olAm beyOm haSvi' + "'" + 'I venocAr Im knisAt haSabAt lefI rASi?', 'רש״י בראשית ב׳ ב׳, בראשית רבה י׳ ט׳: מה היה העולם חסר? מנוחה; באת שבת — באת מנוחה.',
         'מנוחה', ['עוד יבשה', 'עוד כוכבים', 'עוד עצים'], '-'),
        ('t_day3_double', 'מה מייחד את יום שלישי בסיומת הפסוקים?', 'mA meyaxEd Et yOm SliSI besiyOmet hapsukIm?', 'ביום שלישי נאמר פעמיים כי טוב — על גמר המים ועל הצמחים (בראשית א׳ י׳, י״ב).',
         'פעמיים כי טוב', ['טוב מאוד', 'לא נאמר בו כי טוב', 'ויברך ויקדש אותו'], '-'),
        ('t_verse_adam', 'נעשה אדם בצלמנו כדמותנו, לאיזה יום שייך הפסוק?', 'na' + "'" + 'asE adAm becalmEnu kidmutEnu, le' + "'" + 'Eyze yOm SayAx hapasUk?', 'בראשית א׳ כ״ו–ל״א: בריאת האדם ביום השישי.',
         'יום שישי', ['יום חמישי', 'יום רביעי', 'יום השבת'], '-'),
        ('t_verse_rakia', 'יהי רקיע בתוך המים ויהי מבדיל בין מים למים, לאיזה יום שייך הפסוק?', 'yehI rakI' + "'" + 'a betOx hamAyim viyhI mavdIl bEyn mAyim lemAyim, le' + "'" + 'Eyze yOm SayAx hapasUk?', 'בראשית א׳ ו׳–ח׳: בריאת הרקיע ביום שני.',
         'יום שני', ['יום ראשון', 'יום שלישי', 'יום רביעי'], '-'),
        ('t_verse_light', 'ויבדל אלהים בין האור ובין החושך, לאיזה יום שייך הפסוק?', 'vayavdEl elohIm bEyn ha' + "'" + 'Or uvEyn haxOSex, le' + "'" + 'Eyze yOm SayAx hapasUk?', 'בראשית א׳ ד׳–ה׳: ההבדלה בין אור לחושך ביום ראשון.',
         'יום ראשון', ['יום שני', 'יום רביעי', 'יום שלישי'], '-'),
        ('t_day6_ending', 'כיצד נחתמת כל מלאכת ששת הימים בסוף יום שישי?', 'keycAd nextEmet kOl melExet SESet hayamIm besOf yOm SiSI?', 'בראשית א׳ ל״א: וירא אלהים את כל אשר עשה והנה טוב מאוד.',
         'טוב מאוד', ['פעמיים כי טוב', 'לא נאמר בו כי טוב', 'ויברך ויקדש אותו'], '-'),
    ]
    for grp, text, sound, clue, ans, others, extra in cr_teen:
        register(ans, others)
        add('creation', '3', grp, 'creation', text, sound, clue, ans, others, extra)

    # 2. ANIMAL_DIET (#44) — אוכלי צמחים, אוכלי בשר ואוכלי כול
    ad_little = [
        ('l_cow', 'פרה', 'parA', 'פרה אוכלת עשב, חציר ועלים — היא אוכלת צמחים.', 'אוכל צמחים', ['אוכל בשר', 'אוכל כול'], 'art:animal_cow'),
        ('l_sheep', 'כבשה', 'kivsA', 'כבשה רועה עשב וצמחים — היא אוכלת צמחים.', 'אוכל צמחים', ['אוכל בשר', 'אוכל כול'], 'art:animal_sheep'),
        ('l_elephant', 'פיל', 'pIl', 'פיל אוכל עלים, ענפים, עשבים ופירות — אוכל צמחים.', 'אוכל צמחים', ['אוכל בשר', 'אוכל כול'], 'art:animal_elephant'),
        ('l_zebra', 'זברה', 'zEbra', 'זברה ניזונה מעשבים וצמחי סוואנה — אוכלת צמחים.', 'אוכל צמחים', ['אוכל בשר', 'אוכל כול'], 'art:animal_zebra'),
        ('l_camel', 'גמל', 'gamAl', 'גמל אוכל שיחי מדבר, קוצים ועלים — אוכל צמחים.', 'אוכל צמחים', ['אוכל בשר', 'אוכל כול'], 'art:animal_camel'),
        ('l_rabbit', 'ארנבת', 'arnEvet', 'ארנבת אוכלת עשבים, שורשים ועלים — אוכלת צמחים.', 'אוכל צמחים', ['אוכל בשר', 'אוכל כול'], 'art:animal_rabbit'),
        ('l_lion', 'אריה', 'aryE', 'אריה צד בעלי חיים וניזון מבשר — אוכל בשר.', 'אוכל בשר', ['אוכל צמחים', 'אוכל כול'], 'art:animal_lion'),
        ('l_leopard', 'נמר', 'namEr', 'נמר הוא טורף מובהק הניזון מבשר בלבד — אוכל בשר.', 'אוכל בשר', ['אוכל צמחים', 'אוכל כול'], '-'),
        ('l_shark', 'כריש לבן', 'karIS lavAn', 'כריש לבן טורף דגים ויונקים ימיים — אוכל בשר.', 'אוכל בשר', ['אוכל צמחים', 'אוכל כול'], '-'),
        ('l_owl', 'ינשוף', 'yanSUf', 'ינשוף הוא עוף דורס הצד עכברים ובעלי חיים קטנים — אוכל בשר.', 'אוכל בשר', ['אוכל צמחים', 'אוכל כול'], '-'),
        ('l_bear', 'דוב חום', 'dOv xUm', 'דוב חום אוכל פירות יער ושורשים וגם דגים ובשר — אוכל כול.', 'אוכל כול', ['אוכל צמחים', 'אוכל בשר'], '-'),
        ('l_boar', 'חזיר בר', 'xazIr bAr', 'חזיר בר אוכל שורשים, בלוטים ופירות וגם חרקים ובעלי חיים קטנים — אוכל כול.', 'אוכל כול', ['אוכל צמחים', 'אוכל בשר'], 'art:animal_pig'),
        ('l_crow', 'עורב אפור', 'orEv afOr', 'עורב אוכל זרעים ופירות וגם חרקים ושרידי בשר — אוכל כול.', 'אוכל כול', ['אוכל צמחים', 'אוכל בשר'], '-'),
        ('l_hedgehog', 'קיפוד מצוי', 'kipOd macUy', 'קיפוד אוכל חרקים ושבלולים וגם פירות וצמחים — אוכל כול.', 'אוכל כול', ['אוכל צמחים', 'אוכל בשר'], '-'),
    ]
    for grp, text, sound, clue, ans, others, extra in ad_little:
        register(ans, others)
        add('animal_diet', '1', grp, 'animal_diet', text, sound, clue, ans, others, extra)

    ad_big = [
        ('g_herb_food', 'מה כולל התפריט הרגיל של אוכלי צמחים בטבע?', 'mA kolEl hatafrIt haragIl Sel oxlEy cemaxIm batEva?', 'אוכלי צמחים (הרביבורים) ניזונים מעשב, עלים, פירות וזרעים.',
         'עשב, עלים וזרעים', ['בשר של בעלי חיים', 'גם צמחים וגם בעלי חיים', 'אבנים וחול בלבד'], 'art:animal_deer'),
        ('g_carn_food', 'מה כולל התפריט הרגיל של אוכלי בשר בטבע?', 'mA kolEl hatafrIt haragIl Sel oxlEy basAr batEva?', 'אוכלי בשר (קרניבורים) צדים או מוצאים בשר של בעלי חיים.',
         'בשר של בעלי חיים', ['עשב, עלים וזרעים', 'גם צמחים וגם בעלי חיים', 'אבנים וחול בלבד'], 'art:animal_lion'),
        ('g_omni_food', 'מה כולל התפריט הרגיל של אוכלי כול בטבע?', 'mA kolEl hatafrIt haragIl Sel oxlEy kOl batEva?', 'אוכלי כול (אומניבורים) ניזונים ממקורות צמחיים וממקורות מן החי.',
         'גם צמחים וגם בעלי חיים', ['עשב, עלים וזרעים', 'בשר של בעלי חיים', 'אבנים וחול בלבד'], 'art:animal_pig'),
        ('g_ibex', 'יעל נובי החי במדבר יהודה ובנגב, מה תזונתו?', 'ya' + "'" + 'El nUbi haxAy bemidbAr yehudA uvanEgev, mA tzunatO?', 'היעל ניזון מעלי שיחים ועשבי מדבר — הוא אוכל צמחים.',
         'אוכל צמחים', ['אוכל בשר', 'אוכל כול', 'אבנים וחול בלבד'], 'art:animal_ibex'),
        ('g_gazelle', 'צבי ארץ ישראלי, מה תזונתו הרגילה בטבע?', 'cvI Erec yisre' + "'" + 'elI, mA tzunatO haragilA batEva?', 'הצבי אוכל עשבים, עלים וניצנים — הוא אוכל צמחים.',
         'אוכל צמחים', ['אוכל בשר', 'אוכל כול', 'אבנים וחול בלבד'], 'art:animal_gazelle'),
        ('g_falcon', 'בז מצוי הצד מכרסמים וחרקים, לאיזו קבוצה הוא שייך?', 'bAz macUy hacAd maxresamIm vaxarakIm, le' + "'" + 'Eyzo kvucA hU SayAx?', 'הבז הוא עוף דורס הניזון מטרף מן החי — אוכל בשר.',
         'אוכל בשר', ['אוכל צמחים', 'אוכל כול', 'אבנים וחול בלבד'], '-'),
        ('g_jackal', 'תן זהוב האוכל פירות, מכרסמים וחרקים, לאיזו קבוצה הוא שייך?', 'tAn zahOv ha' + "'" + 'oxEl perOt, maxresamIm vaxarakIm, le' + "'" + 'Eyzo kvucA hU SayAx?', 'התן הזהוב ניזון מפירות וצמחים וגם מטרף וחרקים — אוכל כול.',
         'אוכל כול', ['אוכל צמחים', 'אוכל בשר', 'אבנים וחול בלבד'], '-'),
        ('g_crocodile', 'תנין הצד דגים ובעלי חיים ליד הנחל, לאיזו קבוצה הוא שייך?', 'tanIn hacAd dagIm uva' + "'" + 'alEy xayIm leyAd hanAxal, le' + "'" + 'Eyzo kvucA hU SayAx?', 'התנין הוא טורף מובהק הניזון מבשר בלבד.',
         'אוכל בשר', ['אוכל צמחים', 'אוכל כול', 'אבנים וחול בלבד'], '-'),
        ('g_goat', 'עז הרים הרועה עשב וענפים, מה תזונתה?', 'Ez harIm haro' + "'" + 'A Esev va' + "'" + 'anafIm, mA tzunatA?', 'עז היא מעלת גרה ואוכלת צמחים בלבד.',
         'אוכל צמחים', ['אוכל בשר', 'אוכל כול', 'אבנים וחול בלבד'], 'art:animal_goat'),
        ('g_donkey', 'חמור האוכל קש, עשב ושיחים, מה תזונתו?', 'xamOr ha' + "'" + 'oxEl kAS, Esev veSixIm, mA tzunatO?', 'חמור ניזון מצמחים בלבד — אוכל צמחים.',
         'אוכל צמחים', ['אוכל בשר', 'אוכל כול', 'אבנים וחול בלבד'], 'art:animal_donkey'),
        ('g_buffalo', 'תאו מים הרועה צמחי ביצה ועשב, מה תזונתו?', 'te' + "'" + 'O mAyim haro' + "'" + 'E cimxEy bicA ve' + "'" + 'Esev, mA tzunatO?', 'תאו מים הוא אוכל צמחים.',
         'אוכל צמחים', ['אוכל בשר', 'אוכל כול', 'אבנים וחול בלבד'], 'art:animal_buffalo'),
    ]
    for grp, text, sound, clue, ans, others, extra in ad_big:
        register(ans, others)
        add('animal_diet', '2', grp, 'animal_diet', text, sound, clue, ans, others, extra)

    ad_teen = [
        ('t_herb_teeth', 'איזו התאמה בשיניים מאפיינת יונקים אוכלי צמחים כמו פרה וסוס?', 'Eyzo hat' + "'" + 'amA baSinAyim me' + "'" + 'afyEnet yonkIm oxlEy cemaxIm kmO parA vesUs?', 'שיניים טוחנות רחבות ושטוחות מאפשרות שחיקה ממושכת של סיבי צמחים.',
         'שיניים טוחנות שטוחות ורחבות', ['ניבים חדים ומעוקלים לקריעת בשר', 'ללא שיניים כלל', 'רק שיניים חותכות'], 'art:animal_cow'),
        ('t_carn_teeth', 'איזו התאמה בשיניים מאפיינת יונקים טורפים כמו אריה ונמר?', 'Eyzo hat' + "'" + 'amA baSinAyim me' + "'" + 'afyEnet yonkIm torfIm kmO aryE venamEr?', 'ניבים חדים ומעוקלים מותאמים לתפיסת טרף ולקריעת בשר.',
         'ניבים חדים ומעוקלים לקריעת בשר', ['שיניים טוחנות שטוחות ורחבות', 'ללא שיניים כלל', 'רק שיניים חותכות'], 'art:animal_lion'),
        ('t_herb_gut', 'מדוע מערכת העיכול של אוכלי צמחים ארוכה יחסית לזו של אוכלי בשר?', 'madU' + "'" + 'a ma' + "'" + 'arExet ha' + "'" + 'ikUl Sel oxlEy cemaxIm arukA yaxasIt lezO Sel oxlEy basAr?', 'פירוק תאית (צלולוז) מדפנות תאי הצמח דורש זמן עיכול ממושך ותסיסה חיידקית.',
         'מערכת עיכול ארוכה לפירוק תאית', ['מערכת עיכול קצרה במיוחד', 'ניבים חדים ומעוקלים לקריעת בשר', 'מקור מאונקל וחד לקריעת טרף'], 'art:animal_elephant'),
        ('t_raptor_beak', 'איזה מבנה מקור אופייני לעופות דורסים אוכלי בשר כמו נץ ועיט?', 'Eyze mivnE makOr ofyanI le' + "'" + 'ofOt dorsIm oxlEy basAr kmO nEc ve' + "'" + 'Ayit?', 'לעופות דורסים מקור מאונקל וחד המתאים לקריעת בשר.',
         'מקור מאונקל וחד לקריעת טרף', ['מקור חרוטי וקצר לפיצוח זרעים', 'שיניים טוחנות שטוחות ורחבות', 'מערכת עיכול ארוכה לפירוק תאית'], '-'),
        ('t_seed_beak', 'איזה מבנה מקור אופייני לציפורי שיר אוכלות זרעים כמו דרור וחוחית?', 'Eyze mivnE makOr ofyanI leciporEy SIr oxlOt zra' + "'" + 'Im kmO drOr vexoxIt?', 'מקור חרוטי, קצר וחזק מותאם לפיצוח קליפות של זרעים וגרעינים.',
         'מקור חרוטי וקצר לפיצוח זרעים', ['מקור מאונקל וחד לקריעת טרף', 'ניבים חדים ומעוקלים לקריעת בשר', 'ללא שיניים כלל'], '-'),
        ('t_primary_consumer', 'מהו התפקיד האקולוגי של צבי וזברה בשרשרת המזון?', 'mAhu hatafkId ha' + "'" + 'ekologI Sel cvI vezEbra beSarSEret hamazOn?', 'אוכלי צמחים ניזונים ישירות מהיצרנים (הצמחים) ולכן הם צרכנים ראשוניים.',
         'צרכן ראשוני', ['טורף על', 'מפרק שאריות בקרקע', 'יצרן מזון באור השמש'], 'art:animal_zebra'),
        ('t_apex', 'מהו התפקיד האקולוגי של אריה בוגר בסוואנה בשרשרת המזון?', 'mAhu hatafkId ha' + "'" + 'ekologI Sel aryE bogEr basavAna beSarSEret hamazOn?', 'אריה בוגר נמצא בראש שרשרת המזון — הוא טורף על.',
         'טורף על', ['צרכן ראשוני', 'מפרק שאריות בקרקע', 'יצרן מזון באור השמש'], 'art:animal_lion'),
        ('t_vulture', 'מהו תפקידו האקולוגי החשוב של הנשר המקראי בטבע?', 'mAhu tafkidO ha' + "'" + 'ekologI haxaSUv Sel hanESer hamikra' + "'" + 'I batEva?', 'הנשר הוא אוכל נבלות המסלק פגרים ומונע התפשטות מחלות בטבע.',
         'אוכל נבלות המנקה את הטבע', ['מאביק פרחים עיקרי', 'צמח ירוק', 'צרכן ראשוני'], '-'),
        ('t_omni_group', 'לאיזו קבוצת תזונה שייכים בעלי חיים בעלי שילוב של חותכות, ניבים וטוחנות כמו דוב חום?', 'le' + "'" + 'Eyzo kvucAt tzunA SayaxIm ba' + "'" + 'alEy xayIm ba' + "'" + 'alEy SilUv Sel xotxOt, nivIm vetoxanOt kmO dOv xUm?', 'שיניים מעורבות מאפשרות לאוכלי כול לאכול גם צמחים וגם מזון מן החי.',
         'אוכלי כול', ['אוכלי צמחים', 'אוכלי בשר', 'יצרן מזון באור השמש'], '-'),
        ('t_ruminant_group', 'מעלי גרה כמו פרה, צבי ואייל שייכים תמיד לאיזו קבוצת תזונה?', 'ma' + "'" + 'alEy gerA kmO parA, cvI ve' + "'" + 'ayAl SayaxIm tamId le' + "'" + 'Eyzo kvucAt tzunA?', 'העלאת גרה היא מנגנון ייחודי לעיכול יעיל של צמחים — כולם אוכלי צמחים.',
         'אוכלי צמחים', ['אוכלי בשר', 'אוכלי כול', 'טורף על'], 'art:animal_deer'),
    ]
    for grp, text, sound, clue, ans, others, extra in ad_teen:
        register(ans, others)
        add('animal_diet', '3', grp, 'animal_diet', text, sound, clue, ans, others, extra)

    # 3. ANIMAL_HOMES (#100) — החיה וביתה (012)
    ah_baby = [
        ('b_bird', 'ציפור', 'cipOr', 'הציפור בונה קן על ענף העץ.', 'קן', ['מלונה'], '-'),
        ('b_bee', 'דבורה', 'dvorA', 'הדבורה גרה בכוורת ומכינה בה דבש.', 'כוורת', ['קן'], '-'),
        ('b_dog', 'כלב', 'kElev', 'הכלב נח במלונה שבחצר.', 'מלונה', ['כוורת'], '-'),
        ('b_turtle', 'צב', 'cAv', 'הצב נושא את ביתו על הגב — השריון.', 'שריון', ['קורים'], '-'),
        ('b_fish', 'דג', 'dAg', 'הדג שוחה וחי במים ובים.', 'ים', ['מלונה'], '-'),
        ('b_spider', 'עכביש', 'akavIS', 'העכביש טווה רשת קורים.', 'קורים', ['שריון'], '-'),
        ('b_cow', 'פרה', 'parA', 'הפרה גרה ברפת.', 'רפת', ['קן'], 'art:animal_cow'),
        ('b_hen', 'תרנגולת', 'tarnegOlet', 'התרנגולת גרה בלול.', 'לול', ['ים'], '-'),
        ('b_sheep', 'כבשה', 'kivsA', 'הכבשה גרה בדיר הצאן.', 'דיר', ['כוורת'], 'art:animal_sheep'),
        ('b_lion', 'אריה', 'aryE', 'האריה נח במאורה.', 'מאורה', ['לול'], 'art:animal_lion'),
    ]
    for grp, text, sound, clue, ans, others, extra in ah_baby:
        register(ans, others)
        add('animal_homes', '0', grp, 'animal_homes', text, sound, clue, ans, others, extra)

    ah_little = [
        ('l_hen', 'תרנגולת', 'tarnegOlet', 'ביתם של התרנגולות והעופות במשק נקרא לול.', 'לול', ['רפת', 'אורווה'], '-'),
        ('l_sheep', 'כבשה ועז', 'kivsA ve' + "'" + 'Ez', 'ביתם של הצאן (כבשים ועיזים) נקרא דיר.', 'דיר', ['לול', 'שובך'], 'art:animal_sheep'),
        ('l_donkey', 'סוס וחמור', 'sUs vexamOr', 'ביתם של הסוסים והחמורים נקרא אורווה.', 'אורווה', ['רפת', 'דיר'], 'art:animal_donkey'),
        ('l_pigeon', 'יונה', 'yonA', 'ביתן של היונים נקרא שובך.', 'שובך', ['לול', 'מלונה'], '-'),
        ('l_rabbit', 'ארנבת', 'arnEvet', 'הארנבת חופרת לעצמה מחילה באדמה.', 'מחילה', ['כוורת', 'שובך'], 'art:animal_rabbit'),
        ('l_lion', 'אריה ושועל', 'aryE veSu' + "'" + 'Al', 'האריה והשועל חיים במאורה.', 'מאורה', ['לול', 'דיר'], 'art:animal_lion'),
        ('l_snail', 'חילזון', 'xilazOn', 'החילזון מתכנס בתוך הקונכייה שלו.', 'קונכייה', ['קן', 'מחילה'], '-'),
        ('l_turtle', 'צב יבשה', 'cAv yabaSA', 'הצב מתגונן בתוך השריון הקשה שלו.', 'שריון', ['קורים', 'כוורת'], '-'),
        ('l_ant', 'נמלה', 'nemalA', 'הנמלים בונות יחד קן נמלים מתחת לאדמה.', 'קן נמלים', ['שובך', 'אורווה'], '-'),
        ('l_bee', 'דבורה', 'dvorA', 'הדבורים חיות יחד בכוורת.', 'כוורת', ['מלונה', 'מאורה'], '-'),
        ('l_cow', 'פרה ועגל', 'parA ve' + "'" + 'Egel', 'ביתו של הבקר (פרות ועגלים) נקרא רפת.', 'רפת', ['דיר', 'אורווה'], 'art:animal_cow'),
        ('l_dog', 'כלב שמירה', 'kElev SmirA', 'ביתו של הכלב בחצר נקרא מלונה.', 'מלונה', ['שובך', 'קונכייה'], '-'),
        ('l_spider', 'עכביש', 'akavIS', 'העכביש טווה רשת של קורים.', 'קורים', ['קן נמלים', 'מחילה'], '-'),
    ]
    for grp, text, sound, clue, ans, others, extra in ah_little:
        register(ans, others)
        add('animal_homes', '1', grp, 'animal_homes', text, sound, clue, ans, others, extra)

    ah_big = [
        ('g_cattle', 'מה שמו המדויק בעברית של בית הפרות והבקר?', 'mA SmO hameduyAk be' + "'" + 'ivrIt Sel bEyt haparOt vehabakAr?', 'רפת היא לבקר (פרות), דיר לצאן, ואורווה לסוסים.',
         'רפת', ['דיר', 'אורווה', 'שובך'], 'art:animal_cow'),
        ('g_flock', 'מה שמו המדויק בעברית של בית הכבשים והעיזים?', 'mA SmO hameduyAk be' + "'" + 'ivrIt Sel bEyt hakvasIm veha' + "'" + 'izIm?', 'דיר הוא ביתם של הכבשים והעיזים (הצאן).',
         'דיר', ['רפת', 'אורווה', 'לול'], 'art:animal_goat'),
        ('g_horses', 'מה שמו המדויק בעברית של בית הסוסים?', 'mA SmO hameduyAk be' + "'" + 'ivrIt Sel bEyt hasusIm?', 'אורווה היא בית הסוסים והחמורים.',
         'אורווה', ['רפת', 'דיר', 'שובך'], 'art:animal_donkey'),
        ('g_pigeons', 'מה שמו המדויק בעברית של בית היונים?', 'mA SmO hameduyAk be' + "'" + 'ivrIt Sel bEyt hayonIm?', 'שובך הוא ביתן של היונים (לול הוא לתרנגולות).',
         'שובך', ['לול', 'דיר', 'מלונה'], '-'),
        ('g_beaver', 'איזה בית ייחודי בונה הבונה בנהרות?', 'Eyze bAyit yixudI bonE habonE binharOt?', 'הבונה כורת ענפים ובונה סכר בנהר היוצר בריכה מוגנת.',
         'סכר ענפים בנהר', ['תל טרמיטים', 'קן על מצוק גבוה', 'קונכייה ריקה'], '-'),
        ('g_termite', 'איזה מבנה אדמה גבוה בונים הטרמיטים?', 'Eyze mivnE adamA gavO' + "'" + 'a bonIm hatermItim?', 'הטרמיטים בונים תל טרמיטים מאוורר מאדמה ורוק.',
         'תל טרמיטים', ['סכר ענפים בנהר', 'מערה', 'קונכייה ריקה'], '-'),
        ('g_bat', 'היכן ישנים עטלפים רבים בשעות היום?', 'heyxAn yeSenIm atalefIm rabIm biS' + "'" + 'Ot hayOm?', 'עטלפים נחים הפוכים בתקרת מערה חשוכה בשעות היום.',
         'מערה', ['שובך', 'קן על מצוק גבוה', 'נחל וביצה'], '-'),
        ('g_vulture', 'היכן מקנן הנשר המקראי בארץ ישראל?', 'heyxAn mekanEn hanESer hamikra' + "'" + 'I be' + "'" + 'Erec yisra' + "'" + 'El?', 'הנשר בונה קן על מדפי סלע במצוק גבוה (כגון בנחלי הגולן והנגב).',
         'קן על מצוק גבוה', ['סכר ענפים בנהר', 'מחילה', 'לול'], '-'),
        ('g_hermit', 'היכן מוצא סרטן הנזיר מחסה לגופו הרך?', 'heyxAn mocE sartAn hanazIr maxasE legufO harAx?', 'סרטן הנזיר נכנס לתוך קונכייה ריקה של חילזון ימי ומחליף אותה כשהוא גדל.',
         'קונכייה ריקה', ['תל טרמיטים', 'מערה', 'כוורת'], '-'),
        ('g_negev', 'מהו בית הגידול הטבעי של היעל הנובי והגמל בישראל?', 'mAhu bEyt hagidUl hativ' + "'" + 'I Sel haya' + "'" + 'El hanUbi vehagamAl beyisra' + "'" + 'El?', 'היעל והגמל מותאמים לאקלים היבש של מדבר הנגב ומדבר יהודה.',
         'מדבר הנגב', ['חורש ים תיכוני', 'נחל וביצה', 'שונית אילת'], 'art:animal_ibex'),
        ('g_mediterranean', 'מהו בית הגידול הטבעי של הצבי הארץ ישראלי והיחמור?', 'mAhu bEyt hagidUl hativ' + "'" + 'I Sel hacvI ha' + "'" + 'Erec yisre' + "'" + 'elI vehayaxmUr?', 'הצבי והיחמור חיים בחורש הים תיכוני ובגבעות הגליל והכרמל.',
         'חורש ים תיכוני', ['מדבר הנגב', 'נחל וביצה', 'שונית אילת'], 'art:animal_deer'),
        ('g_wetland', 'מהו בית הגידול הטבעי של הצפרדע והחסידה בישראל?', 'mAhu bEyt hagidUl hativ' + "'" + 'I Sel hacfardE' + "'" + 'a vehaxasidA beyisra' + "'" + 'El?', 'צפרדעים וחסידות זקוקות למקורות מים מתוקים — נחל וביצה (כגון עמק החולה).',
         'נחל וביצה', ['מדבר הנגב', 'שונית אילת', 'חורש ים תיכוני'], '-'),
        ('g_reef', 'מהו בית הגידול הטבעי של דג השושנון ואלמוגים בישראל?', 'mAhu bEyt hagidUl hativ' + "'" + 'I Sel dAg haSoSanOn ve' + "'" + 'almogIm beyisra' + "'" + 'El?', 'דג השושנון חי בין זרועות שושנת הים בשונית האלמוגים שבאילת.',
         'שונית אילת', ['מדבר הנגב', 'נחל וביצה', 'חורש ים תיכוני'], '-'),
    ]
    for grp, text, sound, clue, ans, others, extra in ah_big:
        register(ans, others)
        add('animal_homes', '2', grp, 'animal_homes', text, sound, clue, ans, others, extra)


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


def hebrew_grammar(previews):
    choice_ipa = {
        # GENDER_NUMBERS (#90)
        'ספר גדול': 'sEfer gadOl',
        'ספר גדולה': 'sEfer gdolA',
        'ספר גדולות': 'sEfer gdolOt',
        'מחברת חדשה': 'maxbEret xadaSA',
        'מחברת חדש': 'maxbEret xadAS',
        'מחברת חדשים': 'maxbEret xadaSIm',
        'כדור אדום': 'kadUr adOm',
        'כדור אדומה': 'kadUr adumA',
        'כדור אדומות': 'kadUr adumOt',
        'בננה צהובה': 'banAna cehubA',
        'בננה צהוב': 'banAna cahOv',
        'בננה צהובים': 'banAna cehubIm',
        'שלושה תפוחים': 'SloSA tapuxIm',
        'שלוש תפוחים': 'SalOS tapuxIm',
        'שלוש תפוח': 'SalOS tapUax',
        'שלוש בננות': 'SalOS bananOt',
        'שלושה בננות': 'SloSA bananOt',
        'שלושה בננה': 'SloSA banAna',
        'שני בתים': 'SnEy batIm',
        'שתי בתים': 'StEy batIm',
        'שתיים בתים': 'StAyim batIm',
        'שתי מכוניות': 'StEy mexoniyOt',
        'שני מכוניות': 'SnEy mexoniyOt',
        'שניים מכוניות': 'SnAyim mexoniyOt',
        'חמישה עפרונות': 'xamiSA efronOt',
        'חמש עפרונות': 'xamES efronOt',
        'חמש עיפרון': 'xamES iparOn',
        'ארבע מחברות': 'arbA maxbarOt',
        'ארבעה מחברות': 'arba' + "'" + 'A maxbarOt',
        'ארבעה מחברת': 'arba' + "'" + 'A maxbEret',
        'זכר': 'zaxAr',
        'נקבה': 'nekevA',
        'זכר ונקבה כאחד': 'zaxAr unkevA ke' + "'" + 'exAd',
        'צורת ריבוי בלבד': 'curAt ribUy bilvAd',
        'גרב חדש': 'gErev xadAS',
        'גרב חדשה': 'gErev xadaSA',
        'גרב חדשות': 'gErev xadaSOt',
        'גרב חדשים': 'gErev xadaSIm',
        'צומת מרכזי': 'cOmet merkazI',
        'צומת מרכזית': 'cOmet merkazIt',
        'צומת מרכזיות': 'cOmet merkiziyOt',
        'צומת מרכזיים': 'cOmet merkiziyIm',
        'כוס מלאה': 'kOs mele' + "'" + 'A',
        'כוס מלא': 'kOs malE',
        'כוס מלאים': 'kOs mele' + "'" + 'Im',
        'כוס מלאות': 'kOs mele' + "'" + 'Ot',
        'נעל נוחה': 'nA' + "'" + 'al noxA',
        'נעל נוח': 'nA' + "'" + 'al nOax',
        'נעל נוחים': 'nA' + "'" + 'al noxIm',
        'נעל נוחות': 'nA' + "'" + 'al noxOt',
        'עט כחול': 'Et kaxOl',
        'עט כחולה': 'Et kxulA',
        'עט כחולות': 'Et kxulOt',
        'עט כחולים': 'Et kxulIm',
        'שלושה גרביים': 'SloSA garbAyim',
        'שלוש גרביים': 'SalOS garbAyim',
        'שלוש גרב': 'SalOS gErev',
        'שלושה גרב': 'SloSA gErev',
        'שלוש כוסות': 'SalOS kosOt',
        'שלושה כוסות': 'SloSA kosOt',
        'שלושה כוס': 'SloSA kOs',
        'שלוש כוס': 'SalOS kOs',
        'שבעה עטים': 'Siv' + "'" + 'A etIm',
        'שבע עטים': 'SEva etIm',
        'שבע עט': 'SEva Et',
        'שבעה עט': 'Siv' + "'" + 'A Et',
        'חמש נעליים': 'xamES na' + "'" + 'alAyim',
        'חמישה נעליים': 'xamiSA na' + "'" + 'alAyim',
        'חמישה נעל': 'xamiSA nA' + "'" + 'al',
        'חמש נעל': 'xamES nA' + "'" + 'al',
        'משקפיים חדשים': 'miSkafAyim xadaSIm',
        'משקפיים חדשות': 'miSkafAyim xadaSOt',
        'משקפיים חדש': 'miSkafAyim xadAS',
        'משקפיים חדשה': 'miSkafAyim xadaSA',
        'שלושה עשר ספרים': 'SloSA asAr sfarIm',
        'שלוש עשרה ספרים': 'SlOS esrE sfarIm',
        'שלוש עשר ספרים': 'SlOS asAr sfarIm',
        'שלושה עשרה ספרים': 'SloSA esrE sfarIm',
        'שלוש עשרה מחברות': 'SlOS esrE maxbarOt',
        'שלושה עשר מחברות': 'SloSA asAr maxbarOt',
        'שלושה עשרה מחברות': 'SloSA esrE maxbarOt',
        'שלוש עשר מחברות': 'SlOS asAr maxbarOt',
        'שנים עשר תלמידים': 'SnEym asAr talmidIm',
        'שתים עשרה תלמידים': 'StEym esrE talmidIm',
        'שתי עשרה תלמידים': 'StEy esrE talmidIm',
        'שני עשר תלמידים': 'SnEy asAr talmidIm',
        'שתים עשרה כוסות': 'StEym esrE kosOt',
        'שנים עשר כוסות': 'SnEym asAr kosOt',
        'שני עשר כוסות': 'SnEy asAr kosOt',
        'שתיים עשר כוסות': 'StAyim asAr kosOt',
        'פי שלושה': 'pI SloSA',
        'פי שלוש': 'pI SalOS',
        'פי שלישית': 'pI SliSIt',
        'פי שלושת': 'pI SlOSet',
        'פי שניים': 'pI SnAyim',
        'פי שתיים': 'pI StAyim',
        'פי שתי': 'pI StEy',
        'פי שנייה': 'pI SniyA',
        'קו חמש וכיתה ארבע': 'kAv xamES vexitA arbA',
        'קו חמישה וכיתה ארבעה': 'kAv xamiSA vexitA arba' + "'" + 'A',
        'קו חמישי וכיתה רביעי': 'kAv xamiSI vexitA revi' + "'" + 'I',
        'קו חמישה וכיתה ארבע': 'kAv xamiSA vexitA arbA',
        'שלושה במרץ': 'SloSA bemErc',
        'שלוש במרץ': 'SalOS bemErc',
        'שלישי במרץ': 'SliSI bemErc',
        'שלושת במרץ': 'SlOSet bemErc',
        'עשרים ושניים באפריל': 'esrIm uSnAyim be' + "'" + 'aprIl',
        'עשרים ושתיים באפריל': 'esrIm uStAyim be' + "'" + 'aprIl',
        'עשרים ושתי באפריל': 'esrIm uStEy be' + "'" + 'aprIl',
        'עשרים ושני באפריל': 'esrIm uSnEy be' + "'" + 'aprIl',
        # WORD_ROOTS (#92)
        'כ ת ב': 'kAf tAv bEt',
        'ש מ ר': 'SIn mEm rES',
        'ל מ ד': 'lAmed mEm dAlet',
        'ק ד ש': 'kOf dAlet SIn',
        'ס פ ר': 'sAmex pEy rES',
        'ש ח ק': 'SIn xEt kOf',
        'ח ש ב': 'xEt SIn bEt',
        'ז כ ר': 'zAyin kAf rES',
        'נ ת ן': 'nUn tAv nUn',
        'י ש ב': 'yOd SIn bEt',
        'ב נ י': 'bEt nUn yOd',
        'ש ו ב': 'SIn vAv bEt',
        'נ פ ל': 'nUn pEy lAmed',
        'ת ר ג ם': 'tAv rES gImel mEm',
        'פ ר ס ם': 'pEy rES sAmex mEm',
        'כ ל כ ל': 'kAf lAmed kAf lAmed',
        'כובע': 'kOva',
        'מכתב': 'mixtAv',
        'כתובת': 'ktOvet',
        'כתיבה': 'ktivA',
        'שולחן': 'SulxAn',
        'ספרייה': 'sifriyA',
        'סיפור': 'sipUr',
        'סופר': 'sofEr',
        'מדרכה': 'midraxA',
        'שומר': 'SomEr',
        'משמרת': 'miSmEret',
        'שמירה': 'SmirA',
        'חלון': 'xalOn',
        'תלמיד': 'talmId',
        'לימוד': 'limUd',
        'תלמוד': 'talmUd',
        'בניין פעל': 'binyAn pa' + "'" + 'Al',
        'בניין נפעל': 'binyAn nif' + "'" + 'Al',
        'בניין פיעל': 'binyAn pi' + "'" + 'El',
        'בניין פועל': 'binyAn pu' + "'" + 'Al',
        'בניין הפעיל': 'binyAn hif' + "'" + 'Il',
        'בניין הופעל': 'binyAn huf' + "'" + 'Al',
        'בניין התפעל': 'binyAn hitpa' + "'" + 'El',
        # PHONEMES (#41)
        'שמש': 'SEmeS',
        'תפוח': 'tapUax',
        'רכבת': 'rakEvet',
        'כלב': 'kElev',
        'תרנגול': 'tarnegOl',
        'בלון': 'balOn',
        'בית': 'bAyit',
        'גמל': 'gamAl',
        'גינה': 'ginA',
        'נר': 'nEr',
        'מטוס': 'matOs',
        'דג': 'dAg',
        'כדור': 'kadUr',
        'אש': 'ES',
        'מים': 'mAyim',
        'חנוכייה': 'xanukiyA',
        'נמלה': 'nemalA',
        'רימון': 'rimOn',
        'נמר': 'namEr',
        'האות חית': 'ha' + "'" + 'Ot xEt',
        'האות שין': 'ha' + "'" + 'Ot SIn',
        'האות סמך': 'ha' + "'" + 'Ot sAmex',
        'האות ריש': 'ha' + "'" + 'Ot rES',
        'האות בית': 'ha' + "'" + 'Ot bEt',
        'האות גימל': 'ha' + "'" + 'Ot gImel',
        'האות דלת': 'ha' + "'" + 'Ot dAlet',
        'האות נון סופית': 'ha' + "'" + 'Ot nUn sofIt',
        'האות מם סופית': 'ha' + "'" + 'Ot mEm sofIt',
        'האות כף סופית': 'ha' + "'" + 'Ot xAf sofIt',
        'האות צדי סופית': 'ha' + "'" + 'Ot cAdi sofIt',
        'האות פא סופית': 'ha' + "'" + 'Ot pEy sofIt',
        'ההברה בא': 'hahavarA bA',
        'ההברה בו': 'hahavarA bU',
        'ההברה בה': 'hahavarA bE',
        'ההברה בי': 'hahavarA bI',
        'ההברה שו': 'hahavarA SO',
        'ההברה שה': 'hahavarA SE',
        'ההברה שו שורוק': 'hahavarA SU SurUk',
        'ההברה שי': 'hahavarA SI',
        'ההברה מה': 'hahavarA mE',
        'ההברה מא': 'hahavarA mA',
        'ההברה מי': 'hahavarA mI',
        'ההברה מו': 'hahavarA mO',
    }

    def register(ans, others):
        for c in (ans, *others):
            assert c in choice_ipa, f'Missing IPA for choice: {c}'
            previews[c] = choice_ipa[c]

    # 1. GENDER_NUMBERS (#90) — האקדמיה ללשון העברית
    gn_little = [
        ('l_book', 'בחרו את הצירוף התקני לספר', 'baxarU Et hacerUf hatiknI lesEfer', 'ספר הוא שם עצם בזכר: ספר גדול.',
         'ספר גדול', ['ספר גדולה', 'ספר גדולות']),
        ('l_notebook', 'בחרו את הצירוף התקני למחברת', 'baxarU Et hacerUf hatiknI lemaxbEret', 'מחברת היא שם עצם בנקבה: מחברת חדשה.',
         'מחברת חדשה', ['מחברת חדש', 'מחברת חדשים']),
        ('l_ball', 'בחרו את הצירוף התקני לכדור', 'baxarU Et hacerUf hatiknI lekadUr', 'כדור הוא בזכר: כדור אדום.',
         'כדור אדום', ['כדור אדומה', 'כדור אדומות']),
        ('l_banana', 'בחרו את הצירוף התקני לבננה', 'baxarU Et hacerUf hatiknI levanAna', 'בננה היא בנקבה: בננה צהובה.',
         'בננה צהובה', ['בננה צהוב', 'בננה צהובים']),
        ('l_3_apples', 'איך אומרים שלוש על תפוחים?', 'Eyx omrIm SalOS al tapuxIm?', 'תפוח אחד (זכר) ← שלושה תפוחים.',
         'שלושה תפוחים', ['שלוש תפוחים', 'שלוש תפוח']),
        ('l_3_bananas', 'איך אומרים שלוש על בננות?', 'Eyx omrIm SalOS al bananOt?', 'בננה אחת (נקבה) ← שלוש בננות.',
         'שלוש בננות', ['שלושה בננות', 'שלושה בננה']),
        ('l_2_houses', 'איך אומרים שתיים על בתים?', 'Eyx omrIm StAyim al batIm?', 'בית אחד (זכר) ← שני בתים.',
         'שני בתים', ['שתי בתים', 'שתיים בתים']),
        ('l_2_cars', 'איך אומרים שתיים על מכוניות?', 'Eyx omrIm StAyim al mexoniyOt?', 'מכונית אחת (נקבה) ← שתי מכוניות.',
         'שתי מכוניות', ['שני מכוניות', 'שניים מכוניות']),
        ('l_5_pencils', 'איך אומרים חמש על עפרונות?', 'Eyx omrIm xamES al efronOt?', 'עיפרון אחד (זכר) ← חמישה עפרונות (גם כשהריבוי ב־ות!).',
         'חמישה עפרונות', ['חמש עפרונות', 'חמש עיפרון']),
        ('l_4_notebooks', 'איך אומרים ארבע על מחברות?', 'Eyx omrIm arbA al maxbarOt?', 'מחברת אחת (נקבה) ← ארבע מחברות.',
         'ארבע מחברות', ['ארבעה מחברות', 'ארבעה מחברת']),
    ]
    for grp, text, sound, clue, ans, others in gn_little:
        register(ans, others)
        add('gender_numbers', '1', grp, 'gender_numbers', text, sound, clue, ans, others)

    gn_big = [
        ('g_sock', 'גרב הוא מילה בזכר, בחרו את הצירוף התקני', 'gErev hU milA bezaxAr, baxarU Et hacerUf hatiknI', 'גרב אחד, גרב חדש — המילה גרב היא בזכר (האקדמיה ללשון העברית).',
         'גרב חדש', ['גרב חדשה', 'גרב חדשות', 'גרב חדשים']),
        ('g_junction', 'בחרו את הצירוף התקני למילה צומת', 'baxarU Et hacerUf hatiknI lamilA cOmet', 'צומת אחד, צומת מרכזי — המילה צומת היא בזכר.',
         'צומת מרכזי', ['צומת מרכזית', 'צומת מרכזיות', 'צומת מרכזיים']),
        ('g_cup', 'בחרו את הצירוף התקני למילה כוס', 'baxarU Et hacerUf hatiknI lamilA kOs', 'כוס אחת, כוס מלאה — המילה כוס היא בנקבה.',
         'כוס מלאה', ['כוס מלא', 'כוס מלאים', 'כוס מלאות']),
        ('g_shoe', 'בחרו את הצירוף התקני למילה נעל', 'baxarU Et hacerUf hatiknI lamilA nA' + "'" + 'al', 'נעל אחת, נעל נוחה — המילה נעל היא בנקבה.',
         'נעל נוחה', ['נעל נוח', 'נעל נוחים', 'נעל נוחות']),
        ('g_pen', 'בחרו את הצירוף התקני למילה עט', 'baxarU Et hacerUf hatiknI lamilA Et', 'עט אחד, עט כחול — המילה עט היא בזכר.',
         'עט כחול', ['עט כחולה', 'עט כחולות', 'עט כחולים']),
        ('g_3_socks', 'איך סופרים שלוש על גרביים בעברית תקנית?', 'Eyx sofrIm SalOS al garbAyim be' + "'" + 'ivrIt tiknIt?', 'גרב הוא זכר ← שלושה גרביים.',
         'שלושה גרביים', ['שלוש גרביים', 'שלוש גרב', 'שלושה גרב']),
        ('g_3_cups', 'איך סופרים שלוש על כוסות בעברית תקנית?', 'Eyx sofrIm SalOS al kosOt be' + "'" + 'ivrIt tiknIt?', 'כוס היא נקבה ← שלוש כוסות.',
         'שלוש כוסות', ['שלושה כוסות', 'שלושה כוס', 'שלוש כוס']),
        ('g_7_pens', 'איך סופרים שבע על עטים בעברית תקנית?', 'Eyx sofrIm SEva al etIm be' + "'" + 'ivrIt tiknIt?', 'עט הוא זכר ← שבעה עטים.',
         'שבעה עטים', ['שבע עטים', 'שבע עט', 'שבעה עט']),
        ('g_5_shoes', 'איך סופרים חמש על נעליים בעברית תקנית?', 'Eyx sofrIm xamES al na' + "'" + 'alAyim be' + "'" + 'ivrIt tiknIt?', 'נעל היא נקבה ← חמש נעליים.',
         'חמש נעליים', ['חמישה נעליים', 'חמישה נעל', 'חמש נעל']),
        ('g_glasses', 'בחרו את הצירוף התקני למילה משקפיים', 'baxarU Et hacerUf hatiknI lamilA miSkafAyim', 'משקפיים, מכנסיים ואופניים הם זכר רבים: משקפיים חדשים.',
         'משקפיים חדשים', ['משקפיים חדשות', 'משקפיים חדש', 'משקפיים חדשה']),
        ('g_belly_gender', 'מה מינן הדקדוקי של המילים בטן, עיר, ארץ, יד, עין ואוזן?', 'mA minAn hadikdukI Sel hamilIm bEten, Ir, Erec, yAd, Ayin ve' + "'" + 'Ozen?', 'כל שש המילים הללו הן בנקבה (בטן מלאה, עיר גדולה, ארץ יפה).',
         'נקבה', ['זכר', 'זכר ונקבה כאחד', 'צורת ריבוי בלבד']),
        ('g_fork_gender', 'מה מינן הדקדוקי של המילים מזלג, גרב, צומת ועט?', 'mA minAn hadikdukI Sel hamilIm mazlEg, gErev, cOmet ve' + "'" + 'Et?', 'כל ארבע המילים הללו הן בזכר (מזלג נקי, גרב חדש, צומת מרכזי, עט כחול).',
         'זכר', ['נקבה', 'זכר ונקבה כאחד', 'צורת ריבוי בלבד']),
    ]
    for grp, text, sound, clue, ans, others in gn_big:
        register(ans, others)
        add('gender_numbers', '2', grp, 'gender_numbers', text, sound, clue, ans, others)

    gn_teen = [
        ('t_13_books', 'בחרו את הצירוף התקני עבור שלוש עשרה עם ספרים', 'baxarU Et hacerUf hatiknI avUr SlOS esrE Im sfarIm', 'ספר הוא זכר ← שלושה עשר ספרים (ביחידות ובספרת העשרות בזכר).',
         'שלושה עשר ספרים', ['שלוש עשרה ספרים', 'שלוש עשר ספרים', 'שלושה עשרה ספרים']),
        ('t_13_notebooks', 'בחרו את הצירוף התקני עבור שלוש עשרה עם מחברות', 'baxarU Et hacerUf hatiknI avUr SlOS esrE Im maxbarOt', 'מחברת היא נקבה ← שלוש עשרה מחברות.',
         'שלוש עשרה מחברות', ['שלושה עשר מחברות', 'שלושה עשרה מחברות', 'שלוש עשר מחברות']),
        ('t_12_students', 'בחרו את הצירוף התקני עבור שתים עשרה עם תלמידים', 'baxarU Et hacerUf hatiknI avUr StEym esrE Im talmidIm', 'תלמיד הוא זכר ← שנים עשר תלמידים.',
         'שנים עשר תלמידים', ['שתים עשרה תלמידים', 'שתי עשרה תלמידים', 'שני עשר תלמידים']),
        ('t_12_cups', 'בחרו את הצירוף התקני עבור שתים עשרה עם כוסות', 'baxarU Et hacerUf hatiknI avUr StEym esrE Im kosOt', 'כוס היא נקבה ← שתים עשרה כוסות.',
         'שתים עשרה כוסות', ['שנים עשר כוסות', 'שני עשר כוסות', 'שתיים עשר כוסות']),
        ('t_pi_3', 'בביטוי כפולה עם המילה פי, מהי הצורה התקנית?', 'bebitUy kfulA Im hamilA pI, mahI hacurA hatiknIt?', 'המילה פי באה תמיד עם מספר בזכר: פי שניים, פי שלושה, פי ארבעה.',
         'פי שלושה', ['פי שלוש', 'פי שלישית', 'פי שלושת']),
        ('t_pi_2', 'הגובה הוכפל במכפלת שתיים, איך אומרים עם המילה פי?', 'hagOva huxpAl bemaxpelAt StAyim, Eyx omrIm Im hamilA pI?', 'אחרי המילה פי המספר תמיד בזכר: פי שניים.',
         'פי שניים', ['פי שתיים', 'פי שתי', 'פי שנייה']),
        ('t_neutral', 'מספר סתמי של קו אוטובוס, כיתה או עמוד נאמר בנקבה, בחרו את הצירוף התקני', 'mispAr stamI Sel kAv otobUs, kitA O amUd ne' + "'" + 'emAr binkevA, baxarU Et hacerUf hatiknI', 'במספרים סתמיים (קו, כיתה, עמוד, דירה) משתמשים בנקבה: קו חמש, כיתה ארבע.',
         'קו חמש וכיתה ארבע', ['קו חמישה וכיתה ארבעה', 'קו חמישי וכיתה רביעי', 'קו חמישה וכיתה ארבע']),
        ('t_date_3', 'תאריך לועזי נאמר בעברית בזכר, בחרו את הצורה התקנית', 'ta' + "'" + 'arIx lo' + "'" + 'azI ne' + "'" + 'emAr be' + "'" + 'ivrIt bezaxAr, baxarU Et hacurA hatiknIt', 'ימי החודש הם בזכר (יום אחד, שלושה ימים) ← שלושה במרץ.',
         'שלושה במרץ', ['שלוש במרץ', 'שלישי במרץ', 'שלושת במרץ']),
        ('t_date_22', 'בחרו את הצורה התקנית לתאריך עשרים ושתיים באפריל', 'baxarU Et hacurA hatiknIt lata' + "'" + 'arIx esrIm uStAyim be' + "'" + 'aprIl', 'תאריך לועזי בזכר ← עשרים ושניים באפריל.',
         'עשרים ושניים באפריל', ['עשרים ושתיים באפריל', 'עשרים ושתי באפריל', 'עשרים ושני באפריל']),
        ('t_dual_gender', 'מה מינן הדקדוקי של המילים סכין, מטבע, דרך, רוח ושמש לפי האקדמיה?', 'mA minAn hadikdukI Sel hamilIm sakIn, matbE' + "'" + 'a, dErex, rUax veSEmeS lefI ha' + "'" + 'akadEmya?', 'מילים אלו הן דו־מיניות (זו״נ — זכר ונקבה כאחד).',
         'זכר ונקבה כאחד', ['זכר', 'נקבה', 'צורת ריבוי בלבד']),
    ]
    for grp, text, sound, clue, ans, others in gn_teen:
        register(ans, others)
        add('gender_numbers', '3', grp, 'gender_numbers', text, sound, clue, ans, others)

    # 2. WORD_ROOTS (#92) — שורשים, משפחות מילים ו-7 הבניינים
    wr_big = [
        ('g_ktv', 'מהו השורש המשותף למילים מכתב, כתיבה, מכתבה וכתובת?', 'mAhu haSOreS hameSutAf lamilIm mixtAv, ktivA, mixtavA uxtOvet?', 'השורש כ-ת-ב חוזר בכל המילים במשפחה.',
         'כ ת ב', ['ש מ ר', 'ל מ ד', 'ס פ ר']),
        ('g_smr', 'מהו השורש המשותף למילים משמרת, שומר, שמירה ונשמר?', 'mAhu haSOreS hameSutAf lamilIm miSmEret, SomEr, SmirA veniSmAr?', 'השורש ש-מ-ר משותף לכל המילים.',
         'ש מ ר', ['כ ת ב', 'ק ד ש', 'ז כ ר']),
        ('g_lmd', 'מהו השורש המשותף למילים תלמיד, לימוד, מלמד ותלמוד?', 'mAhu haSOreS hameSutAf lamilIm talmId, limUd, melamEd vetalmUd?', 'השורש ל-מ-ד משותף לכל המשפחה.',
         'ל מ ד', ['ח ש ב', 'ס פ ר', 'ש מ ר']),
        ('g_kds', 'מהו השורש המשותף למילים מקדש, קידוש, קדושה ומקודש?', 'mAhu haSOreS hameSutAf lamilIm mikdAS, kidUS, kduSA umekudAS?', 'השורש ק-ד-ש משותף לכל המילים.',
         'ק ד ש', ['ז כ ר', 'ש ח ק', 'כ ת ב']),
        ('g_spr', 'מהו השורש המשותף למילים ספר, ספרייה, סיפור וסופר?', 'mAhu haSOreS hameSutAf lamilIm sEfer, sifriyA, sipUr vesofEr?', 'השורש ס-פ-ר יוצר את כל המשפחה.',
         'ס פ ר', ['ל מ ד', 'כ ת ב', 'ח ש ב']),
        ('g_sxk', 'מהו השורש המשותף למילים משחק, שחקן, לשחק ומשחקייה?', 'mAhu haSOreS hameSutAf lamilIm misxAk, saxkAn, lesaxEk umisxakiyA?', 'השורש ש-ח-ק הוא שורש שלם המשותף לכולן.',
         'ש ח ק', ['ח ש ב', 'ש מ ר', 'ק ד ש']),
        ('g_xsb', 'מהו השורש המשותף למילים מחשב, חשבון, מחשבה וחישוב?', 'mAhu haSOreS hameSutAf lamilIm maxSEv, xeSbOn, maxSavA vexiSUv?', 'השורש ח-ש-ב משותף לכל המילים.',
         'ח ש ב', ['ש ח ק', 'ל מ ד', 'ז כ ר']),
        ('g_zkr', 'מהו השורש המשותף למילים מזכרת, זיכרון, מזכיר ולהזכיר?', 'mAhu haSOreS hameSutAf lamilIm mazkEret, zikarOn, mazkIr ulehazkIr?', 'השורש ז-כ-ר משותף לכל המילים.',
         'ז כ ר', ['ש מ ר', 'כ ת ב', 'ס פ ר']),
        ('g_odd_ktv', 'איזו מילה יוצאת דופן ואינה שייכת למשפחת השורש כ ת ב?', 'Eyzo milA yocEt dOfen ve' + "'" + 'eynA SayExet lemiSpAxat haSOreS kAf tAv bEt?', 'מכתב, כתובת וכתיבה כולן משורש כ-ת-ב; כובע אינה שייכת למשפחה.',
         'כובע', ['מכתב', 'כתובת', 'כתיבה']),
        ('g_odd_spr', 'איזו מילה יוצאת דופן ואינה שייכת למשפחת השורש ס פ ר?', 'Eyzo milA yocEt dOfen ve' + "'" + 'eynA SayExet lemiSpAxat haSOreS sAmex pEy rES?', 'ספרייה, סיפור וסופר כולן משורש ס-פ-ר; שולחן אינה שייכת.',
         'שולחן', ['ספרייה', 'סיפור', 'סופר']),
        ('g_odd_smr', 'איזו מילה יוצאת דופן ואינה שייכת למשפחת השורש ש מ ר?', 'Eyzo milA yocEt dOfen ve' + "'" + 'eynA SayExet lemiSpAxat haSOreS SIn mEm rES?', 'שומר, משמרת ושמירה הן משורש ש-מ-ר; מדרכה אינה שייכת.',
         'מדרכה', ['שומר', 'משמרת', 'שמירה']),
        ('g_odd_lmd', 'איזו מילה יוצאת דופן ואינה שייכת למשפחת השורש ל מ ד?', 'Eyzo milA yocEt dOfen ve' + "'" + 'eynA SayExet lemiSpAxat haSOreS lAmed mEm dAlet?', 'תלמיד, לימוד ותלמוד הן משורש ל-מ-ד; חלון אינה שייכת.',
         'חלון', ['תלמיד', 'לימוד', 'תלמוד']),
    ]
    for grp, text, sound, clue, ans, others in wr_big:
        register(ans, others)
        add('word_roots', '2', grp, 'word_roots', text, sound, clue, ans, others)

    wr_teen = [
        ('t_ntn', 'מהו השורש של המילים מתנה, נתן ומתן?', 'mAhu haSOreS Sel hamilIm matanA, natAn umatAn?', 'גזרת חסרי פ״נ: הנ׳ הראשונה נבלעה בדגש — השורש נ-ת-ן.',
         'נ ת ן', ['י ש ב', 'נ פ ל', 'ש ו ב']),
        ('t_ysv', 'מהו השורש של המילים מושב, תושב וישיבה?', 'mAhu haSOreS Sel hamilIm moSAv, toSAv viySivA?', 'גזרת נחי פ״י/ו: הו׳ במושב מקורה בי׳ — השורש י-ש-ב.',
         'י ש ב', ['ש ו ב', 'נ ת ן', 'ב נ י']),
        ('t_bny', 'מהו השורש של המילים בניין, מבנה ובונה?', 'mAhu haSOreS Sel hamilIm binyAn, mivnE uvonE?', 'גזרת נחי ל״י/ה — השורש ב-נ-י/ה.',
         'ב נ י', ['י ש ב', 'נ פ ל', 'ש ו ב']),
        ('t_svb', 'מהו השורש של המילים תשובה, לשוב ושיבה?', 'mAhu haSOreS Sel hamilIm tSuvA, laSUv veSivA?', 'גזרת ע״ו — השורש ש-ו-ב.',
         'ש ו ב', ['י ש ב', 'ב נ י', 'נ ת ן']),
        ('t_trgm', 'מהו השורש המרובע של המילים תרגום, מתרגם ותורגם?', 'mAhu haSOreS hamerubA Sel hamilIm tirgUm, metargEm veturgAm?', 'שורש מרובע בן ארבע אותיות: ת-ר-ג-ם.',
         'ת ר ג ם', ['פ ר ס ם', 'כ ל כ ל', 'כ ת ב']),
        ('t_prsm', 'מהו השורש המרובע של המילים פרסום, מפרסם ומפורסם?', 'mAhu haSOreS hamerubA Sel hamilIm pirsUm, mefarsEm umefursAm?', 'שורש מרובע: פ-ר-ס-ם.',
         'פ ר ס ם', ['ת ר ג ם', 'כ ל כ ל', 'ס פ ר']),
        ('t_paal', 'באיזה בניין מוטה הפועל שמר או כתב?', 'be' + "'" + 'Eyze binyAn mutE hapO' + "'" + 'al SamAr O katAv?', 'הצורה הבסיסית ללא תחיליות היא בניין פעל (קל).',
         'בניין פעל', ['בניין נפעל', 'בניין פיעל', 'בניין הפעיל']),
        ('t_nifal', 'באיזה בניין מוטה הפועל נשמר או נכתב?', 'be' + "'" + 'Eyze binyAn mutE hapO' + "'" + 'al niSmAr O nixtAv?', 'תחילית נ׳ בבניין סביל של קל — בניין נפעל.',
         'בניין נפעל', ['בניין פעל', 'בניין הופעל', 'בניין התפעל']),
        ('t_piel', 'באיזה בניין מוטה הפועל סיפר או לימד?', 'be' + "'" + 'Eyze binyAn mutE hapO' + "'" + 'al sipEr O limEd?', 'בניין פיעל (דגש בע׳ הפועל, עבר בתבנית קִטֵּל).',
         'בניין פיעל', ['בניין פועל', 'בניין פעל', 'בניין הפעיל']),
        ('t_hifil', 'באיזה בניין מוטה הפועל הכתיב או הזכיר?', 'be' + "'" + 'Eyze binyAn mutE hapO' + "'" + 'al hixtIv O hizkIr?', 'תחילית ה׳ וחיריק מלא לפני ל׳ הפועל — בניין הפעיל.',
         'בניין הפעיל', ['בניין הופעל', 'בניין נפעל', 'בניין התפעל']),
        ('t_hitpael', 'באיזה בניין מוטה הפועל התכתב או התלבש?', 'be' + "'" + 'Eyze binyAn mutE hapO' + "'" + 'al hitkatEv O hitlabES?', 'תחילית הת־ — בניין התפעל (לרוב חוזר או הדדי).',
         'בניין התפעל', ['בניין הפעיל', 'בניין נפעל', 'בניין פיעל']),
    ]
    for grp, text, sound, clue, ans, others in wr_teen:
        register(ans, others)
        add('word_roots', '3', grp, 'word_roots', text, sound, clue, ans, others)

    # 3. PHONEMES (#41) — צליל פותח וסוגר (012), בלי זוגות מבלבלים שמיעתית באותו לוח
    ph_baby = [
        ('b_open_sh', 'איזו מילה מתחילה באותו צליל כמו שופר?', 'Eyzo milA matxilA be' + "'" + 'otO clIl kmO SofAr?', 'שופר ושמש מתחילות שתיהן בצליל שׁ.',
         'שמש', ['תפוח']),
        ('b_open_r', 'איזו מילה מתחילה באותו צליל כמו רימון?', 'Eyzo milA matxilA be' + "'" + 'otO clIl kmO rimOn?', 'רימון ורכבת מתחילות שתיהן בצליל ר.',
         'רכבת', ['כלב']),
        ('b_open_t', 'איזו מילה מתחילה באותו צליל כמו תפוח?', 'Eyzo milA matxilA be' + "'" + 'otO clIl kmO tapUax?', 'תפוח ותרנגול מתחילות שתיהן בצליל ת.',
         'תרנגול', ['בלון']),
        ('b_open_b', 'איזו מילה מתחילה באותו צליל כמו בלון?', 'Eyzo milA matxilA be' + "'" + 'otO clIl kmO balOn?', 'בלון ובית מתחילות שתיהן בצליל בּ.',
         'בית', ['גמל']),
        ('b_open_g', 'איזו מילה מתחילה באותו צליל כמו גמל?', 'Eyzo milA matxilA be' + "'" + 'otO clIl kmO gamAl?', 'גמל וגינה מתחילות שתיהן בצליל ג.',
         'גינה', ['נר']),
        ('b_open_m', 'איזו מילה מתחילה באותו צליל כמו מלך?', 'Eyzo milA matxilA be' + "'" + 'otO clIl kmO mElex?', 'מלך ומטוס מתחילות שתיהן בצליל מ.',
         'מטוס', ['דג']),
        ('b_close_n', 'איזו מילה נגמרת באותו צליל כמו רימון?', 'Eyzo milA nigmEret be' + "'" + 'otO clIl kmO rimOn?', 'רימון ובלון נגמרות שתיהן בצליל ן.',
         'בלון', ['כדור']),
        ('b_close_r', 'איזו מילה נגמרת באותו צליל כמו שופר?', 'Eyzo milA nigmEret be' + "'" + 'otO clIl kmO SofAr?', 'שופר ונר נגמרות שתיהן בצליל ר.',
         'נר', ['תפוח']),
        ('b_close_sh', 'איזו מילה נגמרת באותו צליל כמו דבש?', 'Eyzo milA nigmEret be' + "'" + 'otO clIl kmO dvAS?', 'דבש ואש נגמרות שתיהן בצליל שׁ.',
         'אש', ['מים']),
        ('b_close_ch', 'איזו מילה נגמרת באותו צליל כמו מלך?', 'Eyzo milA nigmEret be' + "'" + 'otO clIl kmO mElex?', 'מלך ותפוח נגמרות שתיהן בצליל ח/ך רפה.',
         'תפוח', ['גמל']),
    ]
    for grp, text, sound, clue, ans, others in ph_baby:
        register(ans, others)
        add('phonemes', '0', grp, 'phonemes', text, sound, clue, ans, others)

    ph_little = [
        ('l_open_ch', 'באיזו אות מתחילה המילה חנוכייה?', 'be' + "'" + 'Eyzo Ot matxilA hamilA xanukiyA?', 'חנוכייה מתחילה באות חית.',
         'האות חית', ['האות שין', 'האות ריש']),
        ('l_open_sh', 'באיזו אות מתחילה המילה שופר?', 'be' + "'" + 'Eyzo Ot matxilA hamilA SofAr?', 'שופר מתחילה באות שין.',
         'האות שין', ['האות בית', 'האות גימל']),
        ('l_open_s', 'באיזו אות מתחילה המילה סביבון?', 'be' + "'" + 'Eyzo Ot matxilA hamilA svivOn?', 'סביבון מתחילה באות סמך.',
         'האות סמך', ['האות דלת', 'האות ריש']),
        ('l_open_r', 'באיזו אות מתחילה המילה רימון?', 'be' + "'" + 'Eyzo Ot matxilA hamilA rimOn?', 'רימון מתחילה באות ריש.',
         'האות ריש', ['האות בית', 'האות גימל']),
        ('l_open_b', 'באיזו אות מתחילה המילה בלון?', 'be' + "'" + 'Eyzo Ot matxilA hamilA balOn?', 'בלון מתחילה באות בית.',
         'האות בית', ['האות דלת', 'האות שין']),
        ('l_open_g', 'באיזו אות מתחילה המילה גמל?', 'be' + "'" + 'Eyzo Ot matxilA hamilA gamAl?', 'גמל מתחילה באות גימל.',
         'האות גימל', ['האות סמך', 'האות חית']),
        ('l_close_ch', 'באיזו אות נגמרת המילה תפוח?', 'be' + "'" + 'Eyzo Ot nigmEret hamilA tapUax?', 'תפוח נגמרת באות חית.',
         'האות חית', ['האות ריש', 'האות נון סופית']),
        ('l_close_r', 'באיזו אות נגמרת המילה שופר?', 'be' + "'" + 'Eyzo Ot nigmEret hamilA SofAr?', 'שופר נגמרת באות ריש.',
         'האות ריש', ['האות מם סופית', 'האות נון סופית']),
        ('l_close_n', 'באיזו אות סופית נגמרת המילה רימון?', 'be' + "'" + 'Eyzo Ot sofIt nigmEret hamilA rimOn?', 'רימון נגמרת באות נון סופית (ן).',
         'האות נון סופית', ['האות מם סופית', 'האות צדי סופית']),
        ('l_close_m', 'באיזו אות סופית נגמרת המילה לחם?', 'be' + "'" + 'Eyzo Ot sofIt nigmEret hamilA lExem?', 'לחם נגמרת באות מם סופית (ם).',
         'האות מם סופית', ['האות נון סופית', 'האות פא סופית']),
        ('l_close_k', 'באיזו אות סופית נגמרת המילה מלך?', 'be' + "'" + 'Eyzo Ot sofIt nigmEret hamilA mElex?', 'מלך נגמרת באות כף סופית (ך).',
         'האות כף סופית', ['האות נון סופית', 'האות מם סופית']),
        ('l_close_tz', 'באיזו אות סופית נגמרת המילה עץ?', 'be' + "'" + 'Eyzo Ot sofIt nigmEret hamilA Ec?', 'עץ נגמרת באות צדי סופית (ץ).',
         'האות צדי סופית', ['האות פא סופית', 'האות מם סופית']),
    ]
    for grp, text, sound, clue, ans, others in ph_little:
        register(ans, others)
        add('phonemes', '1', grp, 'phonemes', text, sound, clue, ans, others)

    ph_big = [
        ('g_syl_ba', 'באיזו הברה פותחת מתחילה המילה בלון?', 'be' + "'" + 'Eyzo havarA potAxat matxilA hamilA balOn?', 'בַּלּוֹן מתחילה בהברה בַּ.',
         'ההברה בא', ['ההברה בו', 'ההברה בה', 'ההברה בי']),
        ('g_syl_bu', 'באיזו הברה פותחת מתחילה המילה בובה?', 'be' + "'" + 'Eyzo havarA potAxat matxilA hamilA bubA?', 'בֻּבָּה / בּוּבָּה מתחילה בהברה בּוּ.',
         'ההברה בו', ['ההברה בא', 'ההברה בה', 'ההברה בי']),
        ('g_syl_be', 'באיזו הברה פותחת מתחילה המילה ביצה?', 'be' + "'" + 'Eyzo havarA potAxat matxilA hamilA beycA?', 'בֵּיצָה מתחילה בהברה בֵּ.',
         'ההברה בה', ['ההברה בא', 'ההברה בו', 'ההברה בי']),
        ('g_syl_sho', 'באיזו הברה פותחת מתחילה המילה שופר?', 'be' + "'" + 'Eyzo havarA potAxat matxilA hamilA SofAr?', 'שׁוֹפָר מתחילה בהברה שׁוֹ.',
         'ההברה שו', ['ההברה שה', 'ההברה שו שורוק', 'ההברה שי']),
        ('g_syl_she', 'באיזו הברה פותחת מתחילה המילה שמש?', 'be' + "'" + 'Eyzo havarA potAxat matxilA hamilA SEmeS?', 'שֶׁמֶשׁ מתחילה בהברה שֶׁ.',
         'ההברה שה', ['ההברה שו', 'ההברה שו שורוק', 'ההברה שי']),
        ('g_syl_me', 'באיזו הברה פותחת מתחילה המילה מלך?', 'be' + "'" + 'Eyzo havarA potAxat matxilA hamilA mElex?', 'מֶלֶךְ מתחילה בהברה מֶ.',
         'ההברה מה', ['ההברה מא', 'ההברה מי', 'ההברה מו']),
        ('g_syl_mi', 'באיזו הברה פותחת מתחילה המילה מיטה?', 'be' + "'" + 'Eyzo havarA potAxat matxilA hamilA mitA?', 'מִטָּה / מִיטָה מתחילה בהברה מִי.',
         'ההברה מי', ['ההברה מה', 'ההברה מא', 'ההברה מו']),
        ('g_chain_rimon', 'שרשרת מילים: איזו מילה מתחילה בצליל הסוגר של רימון?', 'SarSEret milIm: Eyzo milA matxilA baclIl hasogEr Sel rimOn?', 'רימון נגמרת בצליל נ ← נר מתחילה בצליל נ.',
         'נר', ['כדור', 'בית', 'תפוח']),
        ('g_chain_ner', 'שרשרת מילים: איזו מילה מתחילה בצליל הסוגר של נר?', 'SarSEret milIm: Eyzo milA matxilA baclIl hasogEr Sel nEr?', 'נר נגמרת בצליל ר ← רכבת מתחילה בצליל ר.',
         'רכבת', ['בלון', 'גמל', 'דג']),
        ('g_chain_rakevet', 'שרשרת מילים: איזו מילה מתחילה בצליל הסוגר של רכבת?', 'SarSEret milIm: Eyzo milA matxilA baclIl hasogEr Sel rakEvet?', 'רכבת נגמרת בצליל ת ← תפוח מתחילה בצליל ת.',
         'תפוח', ['שמש', 'נר', 'כלב']),
        ('g_chain_tapuach', 'שרשרת מילים: איזו מילה מתחילה בצליל הסוגר של תפוח?', 'SarSEret milIm: Eyzo milA matxilA baclIl hasogEr Sel tapUax?', 'תפוח נגמרת בצליל ח ← חנוכייה מתחילה בצליל ח.',
         'חנוכייה', ['רימון', 'בלון', 'מטוס']),
        ('g_chain_balon', 'שרשרת מילים: איזו מילה מתחילה בצליל הסוגר של בלון?', 'SarSEret milIm: Eyzo milA matxilA baclIl hasogEr Sel balOn?', 'בלון נגמרת בצליל נ ← נמלה מתחילה בצליל נ.',
         'נמלה', ['כדור', 'גמל', 'בית']),
    ]
    for grp, text, sound, clue, ans, others in ph_big:
        register(ans, others)
        add('phonemes', '2', grp, 'phonemes', text, sound, clue, ans, others)


def time_weather_moon(previews):
    choice_ipa = {
        # WEEKDAYS (#54)
        'יום ראשון': 'yOm riSOn',
        'יום שני': 'yOm SenI',
        'יום שלישי': 'yOm SliSI',
        'יום רביעי': 'yOm revi' + "'" + 'I',
        'יום חמישי': 'yOm xamiSI',
        'יום שישי': 'yOm SiSI',
        'יום שבת': 'yOm SabAt',
        'שבעה ימים': 'Siv' + "'" + 'A yamIm',
        'חמישה ימים': 'xamiSA yamIm',
        'מחרתיים': 'maxratAyim',
        'שלשום': 'SilSOm',
        'אתמול': 'etmOl',
        'מחר': 'maxAr',
        # WEATHER (#68)
        'מטרייה ומגפיים': 'mitriyA umagafAyim',
        'בגד ים וכובע שמש': 'bEged yAm vexOva SEmeS',
        'כובע שמש ובקבוק מים': 'kOva SEmeS uvakbUk mAyim',
        'מעיל חם וצעיף': 'me' + "'" + 'Il xAm veca' + "'" + 'If',
        'כפכפים וחולצה קצרה': 'kafkafIm vexulcA kcarA',
        'סוודר דק': 'svEder dAk',
        'גשם': 'gESem',
        'שמש חמה': 'SEmeS xamA',
        'שלג קר': 'SEleg kAr',
        'עננים בשמים': 'ananIm baSamAyim',
        'קר': 'kAr',
        'חם': 'xAm',
        'נעים': 'na' + "'" + 'Im',
        'חורף': 'xOref',
        'אביב': 'avIv',
        'קיץ': 'kAyic',
        'סתיו': 'stAv',
        'כחול': 'kaxOl',
        'ירוק': 'yarOk',
        'אדום': 'adOm',
        'אפס מעלות צלזיוס': 'Efes ma' + "'" + 'alOt cElzyus',
        'עשר מעלות צלזיוס': 'Eser ma' + "'" + 'alOt cElzyus',
        'עשרים ושתיים מעלות צלזיוס': 'esrIm uStAyim ma' + "'" + 'alOt cElzyus',
        'שלושים וחמש מעלות צלזיוס': 'SloSIm vexamES ma' + "'" + 'alOt cElzyus',
        'שלושים ושבע מעלות צלזיוס': 'SloSIm veSEva ma' + "'" + 'alOt cElzyus',
        'שלושים ותשע מעלות צלזיוס': 'SloSIm vetESa ma' + "'" + 'alOt cElzyus',
        'מאה מעלות צלזיוס': 'me' + "'" + 'A ma' + "'" + 'alOt cElzyus',
        'עלתה בתשע מעלות': 'altA betESa ma' + "'" + 'alOt',
        'ירדה בתשע מעלות': 'yardA betESa ma' + "'" + 'alOt',
        'עלתה בשתי מעלות': 'altA biStEy ma' + "'" + 'alOt',
        'לא השתנתה כלל': 'lO hiStantA klAl',
        'ירדה בשמונה מעלות': 'yardA biSmonE ma' + "'" + 'alOt',
        'עלתה בשמונה מעלות': 'altA biSmonE ma' + "'" + 'alOt',
        'ירדה בשלוש מעלות': 'yardA beSalOS ma' + "'" + 'alOt',
        'עשר מעלות': 'Eser ma' + "'" + 'alOt',
        'שתי מעלות': 'StEy ma' + "'" + 'alOt',
        'ארבע מעלות': 'arbA ma' + "'" + 'alOt',
        'שש מעלות': 'SES ma' + "'" + 'alOt',
        'מינוס חמש מעלות': 'mInus xamES ma' + "'" + 'alOt',
        'מינוס שתיים מעלות': 'mInus StAyim ma' + "'" + 'alOt',
        'אפס מעלות': 'Efes ma' + "'" + 'alOt',
        'פלוס שלוש מעלות': 'plUs SalOS ma' + "'" + 'alOt',
        'הטמפרטורה הגבוהה ביותר והנמוכה ביותר ביום': 'hatemperatUra hagvo' + "'" + 'A beyotEr vehanemuxA beyotEr bayOm',
        'כמות הגשם במילימטרים בלבד': 'kamUt hagESem bemilimEtrim bilvAd',
        'מהירות הרוח בלבד': 'mehirUt harUax bilvAd',
        'שעת השקיעה בלבד': 'Se' + "'" + 'At haSki' + "'" + 'A bilvAd',
        'שלושים ושתיים מעלות פרנהייט': 'SloSIm uStAyim ma' + "'" + 'alOt fArenhayt',
        'אפס מעלות פרנהייט': 'Efes ma' + "'" + 'alOt fArenhayt',
        'מאה מעלות פרנהייט': 'me' + "'" + 'A ma' + "'" + 'alOt fArenhayt',
        'עשר מעלות פרנהייט': 'Eser ma' + "'" + 'alOt fArenhayt',
        'מאתיים ושתיים עשרה מעלות פרנהייט': 'matAyim uStEym esrE ma' + "'" + 'alOt fArenhayt',
        'חמישים מעלות פרנהייט': 'xamiSIm ma' + "'" + 'alOt fArenhayt',
        'מעלות צלזיוס': 'ma' + "'" + 'alOt cElzyus',
        'מעלות פרנהייט בלבד': 'ma' + "'" + 'alOt fArenhayt bilvAd',
        'קילוגרמים': 'kilogrAmim',
        'ליטרים': 'lItrim',
        'ברד': 'barAd',
        'טל': 'tAl',
        'שרב': 'SarAv',
        'ערפל': 'arafEl',
        # MOON_PHASES (#98)
        'ירח מלא': 'yarE' + "'" + 'ax malE',
        'חצי ירח': 'xacI yarE' + "'" + 'ax',
        'חרמש דק': 'xermES dAk',
        'שמיים בלי ירח': 'SamAyim blI yarE' + "'" + 'ax',
        'בלילה': 'balAyla',
        'רק בצהריים': 'rAk bacohorAyim',
        'מחזיר את אור השמש': 'maxzIr Et Or haSEmeS',
        'בוער כמו כוכב אש': 'bo' + "'" + 'Er kmO koxAv ES',
        'באמצע החודש, טו בחודש': 'be' + "'" + 'Emca haxOdeS, tU baxOdeS',
        'בראש חודש, אלף בחודש': 'berOS xOdeS, Alef baxOdeS',
        'בסוף החודש, כף טת בחודש': 'besOf haxOdeS, kAf tEt baxOdeS',
        'ראש חודש': 'rOS xOdeS',
        'אמצע החודש': 'Emca haxOdeS',
        'סוף השנה בלבד': 'sOf haSanA bilvAd',
        'חרמש, חצי, מלא, מתמעט ומולד': 'xermES, xacI, malE, mitma' + "'" + 'Et umolAd',
        'מלא, חרמש, מולד וחצי': 'malE, xermES, molAd vaxacI',
        'הירח נשאר תמיד מלא': 'hayarE' + "'" + 'ax niS' + "'" + 'Ar tamId malE',
        'ליל הסדר, סוכות וטו בשבט': 'lEyl hasEder, sukOt vetU biSvAt',
        'ראש השנה בלבד': 'rOS haSanA bilvAd',
        'יום הכיפורים בלבד': 'yOm hakipurIm bilvAd',
        'מתמלא במחצית הראשונה של החודש': 'mitmalE bamaxacIt hariSonA Sel haxOdeS',
        'מתמעט במחצית השנייה של החודש': 'mitma' + "'" + 'Et bamaxacIt haSniyA Sel haxOdeS',
        'ירח מלא באמצע החודש': 'yarE' + "'" + 'ax malE be' + "'" + 'Emca haxOdeS',
        'מולד הלבנה': 'molAd halvanA',
        'הירח נמצא בין השמש לכדור הארץ': 'hayarE' + "'" + 'ax nimcA bEyn haSEmeS lexadUr ha' + "'" + 'Arec',
        'כדור הארץ נמצא בין השמש לירח': 'kadUr ha' + "'" + 'Arec nimcA bEyn haSEmeS layarE' + "'" + 'ax',
        'השמש נמצאת בין הארץ לירח': 'haSEmeS nimcEt bEyn ha' + "'" + 'Arec layarE' + "'" + 'ax',
        'הירח רחוק ממערכת השמש': 'hayarE' + "'" + 'ax raxOk mima' + "'" + 'arExet haSEmeS',
        'ראש השנה': 'rOS haSanA',
        'ליל הסדר': 'lEyl hasEder',
        'סוכות': 'sukOt',
        'טו באב': 'tU be' + "'" + 'Av',
        'כעשרים ותשעה ימים וחצי': 'ke' + "'" + 'esrIm vetis' + "'" + 'A yamIm vaxEci',
        'בדיוק שלושים וחמישה ימים': 'bediyUk SloSIm vexamiSA yamIm',
        'בדיוק ארבעה עשר ימים': 'bediyUk arba' + "'" + 'A asAr yamIm',
        'בדיוק שישים ימים': 'bediyUk SiSIm yamIm',
        'רק במולד הלבנה בראש חודש': 'rAk bemolAd halvanA berOS xOdeS',
        'רק בירח מלא בטו בחודש': 'rAk beyarE' + "'" + 'ax malE betU baxOdeS',
        'רק ברבע הראשון של החודש': 'rAk barEva hariSOn Sel haxOdeS',
        'בכל יום בשבוע': 'bexOl yOm baSavU' + "'" + 'a',
        'במחצית הראשונה כשהלבנה מתמלאת': 'bamaxacIt hariSonA kSehalvanA mitmalEt',
        'במחצית השנייה כשהלבנה מתמעטת': 'bamaxacIt haSniyA kSehalvanA mitma' + "'" + 'Etet',
        'ביום המולד כשאין ירח כלל': 'beyOm hamolAd kSe' + "'" + 'Eyn yarE' + "'" + 'ax klAl',
        'רק ביום הכיפורים': 'rAk beyOm hakipurIm',
        'אחרי שבעה ימים מהמולד': 'axarEy Siv' + "'" + 'A yamIm mehamolAd',
        'אחרי שלושה ימים מהמולד': 'axarEy SloSA yamIm mehamolAd',
        'מיד כשנראית הלבנה ונהנים מאורה': 'miyAd kSenir' + "'" + 'Et halvanA venahanIm me' + "'" + 'orA',
        'אחרי עשרים וחמישה ימים מהמולד': 'axarEy esrIm vexamiSA yamIm mehamolAd',
        'סיבוב סינכרוני השווה לזמן ההקפה': 'sivUv sinxrOni haSavE lizmAn hahakafA',
        'כי הירח אינו מסתובב כלל סביב צירו': 'kI hayarE' + "'" + 'ax eynO mistovEv klAl svIv cirO',
        'כי כדור הארץ אינו מסתובב': 'kI kadUr ha' + "'" + 'Arec eynO mistovEv',
        'כי השמש מאירה תמיד אותו צד': 'kI haSEmeS me' + "'" + 'irA tamId otO cAd',
    }
    choice_ipa['כעשרים ותשעה ימים וחצי'] = 'ke' + "'" + 'esrIm vetIS' + "'" + 'a yamIm vaxEci'
    choice_ipa['כעשרים ותשעה ימים וחצי'] = 'ke' + "'" + 'esrIm vetisA yamIm vaxEci'

    def register(ans, others):
        for c in (ans, *others):
            assert c in choice_ipa, f'Missing IPA for choice: {c}'
            previews[c] = choice_ipa[c]

    # 1. WEEKDAYS (#54) — ימי השבוע (01)
    wd_baby = [
        ('b_after_sun', 'איזה יום בא אחרי יום ראשון?', 'Eyze yOm bA axarEy yOm riSOn?', 'אחרי יום ראשון בא יום שני.',
         'יום שני', ['יום שישי']),
        ('b_after_mon', 'איזה יום בא אחרי יום שני?', 'Eyze yOm bA axarEy yOm SenI?', 'אחרי יום שני בא יום שלישי.',
         'יום שלישי', ['יום שבת']),
        ('b_after_tue', 'איזה יום בא אחרי יום שלישי?', 'Eyze yOm bA axarEy yOm SliSI?', 'אחרי יום שלישי בא יום רביעי.',
         'יום רביעי', ['יום ראשון']),
        ('b_after_wed', 'איזה יום בא אחרי יום רביעי?', 'Eyze yOm bA axarEy yOm revi' + "'" + 'I?', 'אחרי יום רביעי בא יום חמישי.',
         'יום חמישי', ['יום שני']),
        ('b_after_thu', 'איזה יום בא אחרי יום חמישי?', 'Eyze yOm bA axarEy yOm xamiSI?', 'אחרי יום חמישי בא יום שישי.',
         'יום שישי', ['יום שלישי']),
        ('b_after_fri', 'איזה יום בא אחרי יום שישי?', 'Eyze yOm bA axarEy yOm SiSI?', 'אחרי יום שישי מגיע יום שבת.',
         'יום שבת', ['יום רביעי']),
        ('b_after_shabbat', 'איזה יום בא אחרי יום שבת?', 'Eyze yOm bA axarEy yOm SabAt?', 'השבוע חוזר מחדש: אחרי שבת בא יום ראשון.',
         'יום ראשון', ['יום חמישי']),
        ('b_before_shabbat', 'איזה יום בא מיד לפני יום שבת?', 'Eyze yOm bA miyAd lifnEy yOm SabAt?', 'יום שישי הוא ערב שבת — מיד לפני שבת.',
         'יום שישי', ['יום ראשון']),
        ('b_rest_day', 'איזה יום הוא יום המנוחה השביעי בשבוע?', 'Eyze yOm hU yOm hamenuxA haSvi' + "'" + 'I baSavU' + "'" + 'a?', 'היום השביעי בשבוע הוא יום שבת.',
         'יום שבת', ['יום שלישי']),
        ('b_count', 'כמה ימים יש בשבוע?', 'kAma yamIm yES baSavU' + "'" + 'a?', 'בשבוע יש שבעה ימים: מראשון עד שבת.',
         'שבעה ימים', ['חמישה ימים']),
    ]
    for grp, text, sound, clue, ans, others in wd_baby:
        register(ans, others)
        add('weekdays', '0', grp, 'weekdays', text, sound, clue, ans, others)

    wd_little = [
        ('l_plus2_tue', 'איזה יום בא יומיים אחרי יום שלישי?', 'Eyze yOm bA yomAyim axarEy yOm SliSI?', 'שלישי ← רביעי (1) ← חמישי (2).',
         'יום חמישי', ['יום רביעי', 'יום שישי']),
        ('l_minus3_shab', 'איזה יום בא שלושה ימים לפני יום שבת?', 'Eyze yOm bA SloSA yamIm lifnEy yOm SabAt?', 'שבת ← שישי (1) ← חמישי (2) ← רביעי (3).',
         'יום רביעי', ['יום חמישי', 'יום שלישי']),
        ('l_plus2_fri', 'איזה יום בא יומיים אחרי יום שישי?', 'Eyze yOm bA yomAyim axarEy yOm SiSI?', 'שישי ← שבת (1) ← ראשון (2) — מעבר מחזורי לשבוע חדש!',
         'יום ראשון', ['יום שבת', 'יום שני']),
        ('l_plus3_thu', 'איזה יום בא שלושה ימים אחרי יום חמישי?', 'Eyze yOm bA SloSA yamIm axarEy yOm xamiSI?', 'חמישי ← שישי (1) ← שבת (2) ← ראשון (3).',
         'יום ראשון', ['יום שבת', 'יום שני']),
        ('l_minus2_sun', 'איזה יום בא יומיים לפני יום ראשון?', 'Eyze yOm bA yomAyim lifnEy yOm riSOn?', 'ראשון ← שבת (1) ← שישי (2).',
         'יום שישי', ['יום שבת', 'יום חמישי']),
        ('l_minus2_mon', 'איזה יום בא יומיים לפני יום שני?', 'Eyze yOm bA yomAyim lifnEy yOm SenI?', 'שני ← ראשון (1) ← שבת (2).',
         'יום שבת', ['יום ראשון', 'יום שישי']),
        ('l_plus4_mon', 'איזה יום בא ארבעה ימים אחרי יום שני?', 'Eyze yOm bA arba' + "'" + 'A yamIm axarEy yOm SenI?', 'שני ← שלישי ← רביעי ← חמישי ← שישי.',
         'יום שישי', ['יום חמישי', 'יום שבת']),
        ('l_plus3_wed', 'איזה יום בא שלושה ימים אחרי יום רביעי?', 'Eyze yOm bA SloSA yamIm axarEy yOm revi' + "'" + 'I?', 'רביעי ← חמישי (1) ← שישי (2) ← שבת (3).',
         'יום שבת', ['יום שישי', 'יום ראשון']),
        ('l_minus1_sun', 'איזה יום היה אתמול אם היום יום ראשון?', 'Eyze yOm hayA etmOl Im hayOm yOm riSOn?', 'לפני יום ראשון היה יום שבת.',
         'יום שבת', ['יום שני', 'יום שישי']),
        ('l_day_after_tom', 'איך קוראים ליום שבא בעוד יומיים, אחרי מחר?', 'Eyx kor' + "'" + 'Im layOm SebA be' + "'" + 'Od yomAyim, axarEy maxAr?', 'בעוד יום = מחר; בעוד יומיים = מחרתיים.',
         'מחרתיים', ['שלשום', 'אתמול']),
        ('l_day_before_yest', 'איך קוראים ליום שהיה לפני יומיים, לפני אתמול?', 'Eyx kor' + "'" + 'Im layOm SehayA lifnEy yomAyim, lifnEy etmOl?', 'לפני יום = אתמול; לפני יומיים = שלשום.',
         'שלשום', ['מחרתיים', 'מחר']),
    ]
    for grp, text, sound, clue, ans, others in wd_little:
        register(ans, others)
        add('weekdays', '1', grp, 'weekdays', text, sound, clue, ans, others)

    # 2. WEATHER (#68) — מזג אוויר ומדחום (0123)
    wt_baby = [
        ('b_rain_gear', 'יורד גשם בחוץ, מה לוקחים איתנו?', 'yorEd gESem baxUc, mA loxIm itAnu?', 'בגשם לוקחים מטרייה ונועלים מגפיים.',
         'מטרייה ומגפיים', ['בגד ים וכובע שמש']),
        ('b_sun_gear', 'השמש חמה מאוד בקיץ, מה לוקחים לטיול?', 'haSEmeS xamA me' + "'" + 'Od bakAyic, mA loxIm latiyUl?', 'ביום שמש חם חובשים כובע שמש ושותים הרבה מים.',
         'כובע שמש ובקבוק מים', ['מטרייה ומגפיים']),
        ('b_cold_gear', 'קר מאוד בחוץ ויורד שלג, מה לובשים?', 'kAr me' + "'" + 'Od baxUc veyorEd SEleg, mA lovSIm?', 'כשקר מאוד לובשים מעיל חם וצעיף.',
         'מעיל חם וצעיף', ['כפכפים וחולצה קצרה']),
        ('b_wind_gear', 'יש רוח קרירה בערב, מה כדאי ללבוש?', 'yES rUax krirA ba' + "'" + 'Erev, mA kedAy lilbOS?', 'ברוח קרירה לובשים סוודר דק.',
         'סוודר דק', ['בגד ים וכובע שמש']),
        ('b_ice_temp', 'קרח וגלידה, האם הם קרים או חמים?', 'kErax veglidA, ha' + "'" + 'Im hEm karIm O xamIm?', 'קרח וגלידה הם קרים.',
         'קר', ['חם']),
        ('b_soup_temp', 'מרק טרי שירד מהסיר, האם הוא חם או קר?', 'marAk tarI SeyarAd mehasIr, ha' + "'" + 'Im hU xAm O kAr?', 'מרק שבושל הוא חם.',
         'חם', ['קר']),
        ('b_puddles', 'מה יורד מהעננים ויוצר שלוליות?', 'mA yorEd meha' + "'" + 'ananIm veyocEr SluliyOt?', 'גשם יורד מהעננים ויוצר שלוליות.',
         'גשם', ['שמש חמה']),
        ('b_snow_white', 'מה יורד בחרמון בחורף וצובע את ההר בלבן?', 'mA yorEd baxermOn baxOref vecovE' + "'" + 'a Et hahAr belavAn?', 'שלג קר ולבן יורד בחרמון בחורף.',
         'שלג קר', ['שמש חמה']),
        ('b_summer_sun', 'מה מאיר ומחמם אותנו ביום קיץ בהיר?', 'mA me' + "'" + 'Ir umexamEm otAnu beyOm kAyic bahIr?', 'השמש החמה מאירה ומחממת בקיץ.',
         'שמש חמה', ['שלג קר']),
        ('b_clouds', 'מה מרחף בשמים ומביא לנו גשם?', 'mA meraxEf baSamAyim umevI lAnu gESem?', 'העננים מרחפים בשמים וממטירים גשם.',
         'עננים בשמים', ['מטרייה ומגפיים']),
    ]
    for grp, text, sound, clue, ans, others in wt_baby:
        register(ans, others)
        add('weather', '0', grp, 'weather', text, sound, clue, ans, others)

    wt_little = [
        ('l_winter', 'באיזו עונה בישראל יורדים רוב הגשמים וקר בחוץ?', 'be' + "'" + 'Eyzo onA beyisra' + "'" + 'El yordIm rOv hagSamIm vekAr baxUc?', 'החורף היא עונת הגשמים והקור בישראל.',
         'חורף', ['קיץ', 'אביב']),
        ('l_spring', 'באיזו עונה הפרחים פורחים, מזג האוויר נעים וחוגגים את פסח?', 'be' + "'" + 'Eyzo onA hapraxIm porxIm, mEzeg ha' + "'" + 'avIr na' + "'" + 'Im vexogegIm Et pEsax?', 'האביב היא עונת הפריחה ופסח (חג האביב).',
         'אביב', ['חורף', 'סתיו']),
        ('l_summer', 'באיזו עונה בישראל חם, שמשי ולא יורד גשם?', 'be' + "'" + 'Eyzo onA beyisra' + "'" + 'El xAm, SimSI velO yorEd gESem?', 'הקיץ בישראל חם ויבש ללא גשם.',
         'קיץ', ['חורף', 'סתיו']),
        ('l_autumn', 'באיזו עונה פורח החצב, העלים נושרים ומגיעים חגי תשרי?', 'be' + "'" + 'Eyzo onA porE' + "'" + 'ax haxacAv, ha' + "'" + 'alIm noSrIm umagi' + "'" + 'Im xagEy tiSrEy?', 'הסתיו הוא עונת המעבר לפני החורף, עם פריחת החצב וחגי תשרי.',
         'סתיו', ['קיץ', 'אביב']),
        ('l_blue_therm', 'איזה צבע במדחום צבעים מסמן שמזג האוויר קר?', 'Eyze cEva bemadxOm cva' + "'" + 'Im mesamEn SemEzeg ha' + "'" + 'avIr kAr?', 'כחול מסמן קור במדחום הצבעים.',
         'כחול', ['אדום', 'ירוק']),
        ('l_green_therm', 'איזה צבע במדחום צבעים מסמן שמזג האוויר נעים?', 'Eyze cEva bemadxOm cva' + "'" + 'Im mesamEn SemEzeg ha' + "'" + 'avIr na' + "'" + 'Im?', 'ירוק מסמן טמפרטורה נעימה.',
         'ירוק', ['כחול', 'אדום']),
        ('l_red_therm', 'איזה צבע במדחום צבעים מסמן שמזג האוויר חם מאוד?', 'Eyze cEva bemadxOm cva' + "'" + 'Im mesamEn SemEzeg ha' + "'" + 'avIr xAm me' + "'" + 'Od?', 'אדום מסמן חום גבוה.',
         'אדום', ['כחול', 'ירוק']),
        ('l_rain_clothes', 'מה מתאים ללבוש ביום חורף גשום וקר?', 'mA mat' + "'" + 'Im lilbOS beyOm xOref gaSUm vekAr?', 'ביום חורף גשום לובשים מעיל, מגפיים ולוקחים מטרייה.',
         'מטרייה ומגפיים', ['בגד ים וכובע שמש', 'כפכפים וחולצה קצרה']),
        ('l_hot_day', 'מה חשוב לקחת לטיול ביום קיץ חם?', 'mA xaSUv lakAxat latiyUl beyOm kAyic xAm?', 'כובע להגנה מהשמש ובקבוק מים לשתייה מרובה.',
         'כובע שמש ובקבוק מים', ['מעיל חם וצעיף', 'מטרייה ומגפיים']),
        ('l_pleasant', 'מזג האוויר באביב לא חם מדי ולא קר מדי, איך הוא מרגיש?', 'mEzeg ha' + "'" + 'avIr ba' + "'" + 'avIv lO xAm midAy velO kAr midAy, Eyx hU margIS?', 'מזג אוויר אביבי הוא נעים.',
         'נעים', ['קר', 'חם']),
    ]
    for grp, text, sound, clue, ans, others in wt_little:
        register(ans, others)
        add('weather', '1', grp, 'weather', text, sound, clue, ans, others)

    wt_big = [
        ('g_freeze', 'באיזו טמפרטורה מים טהורים קופאים והופכים לקרח?', 'be' + "'" + 'Eyzo temperatUra mAyim tehorIm kof' + "'" + 'Im vehofxIm lekErax?', 'נקודת הקיפאון של מים טהורים היא אפס מעלות צלזיוס (0°C).',
         'אפס מעלות צלזיוס', ['עשר מעלות צלזיוס', 'עשרים ושתיים מעלות צלזיוס', 'מאה מעלות צלזיוס']),
        ('g_boil', 'באיזו טמפרטורה מים טהורים רותחים בגובה פני הים?', 'be' + "'" + 'Eyzo temperatUra mAyim tehorIm rotxIm begOva pnEy hayAm?', 'נקודת הרתיחה של מים בגובה פני הים היא מאה מעלות צלזיוס (100°C).',
         'מאה מעלות צלזיוס', ['אפס מעלות צלזיוס', 'שלושים ושבע מעלות צלזיוס', 'שלושים וחמש מעלות צלזיוס']),
        ('g_body_normal', 'מהי טמפרטורת גוף תקינה ממוצעת של אדם בריא?', 'mahI temperatUrat gUf tkinA memucA' + "'" + 'at Sel adAm barI?', 'חום גוף תקין הוא סביב שלושים ושבע מעלות צלזיוס (36.5°C–37°C).',
         'שלושים ושבע מעלות צלזיוס', ['עשרים ושתיים מעלות צלזיוס', 'עשר מעלות צלזיוס', 'אפס מעלות צלזיוס']),
        ('g_body_fever', 'איזו מדידת חום גוף מעידה בבירור על חום גבוה?', 'Eyzo medidAt xOm gUf me' + "'" + 'idA beverUr al xOm gavO' + "'" + 'a?', '39 מעלות צלזיוס היא חום גבוה (לעומת ~37°C תקין).',
         'שלושים ותשע מעלות צלזיוס', ['שלושים ושבע מעלות צלזיוס', 'עשרים ושתיים מעלות צלזיוס', 'עשר מעלות צלזיוס']),
        ('g_room', 'איזו טמפרטורה נחשבת לנעימה ונוחה בתוך חדר?', 'Eyzo temperatUra nexSEvet lene' + "'" + 'imA venoxA betOx xEder?', 'טמפרטורת חדר נעימה היא סביב 22 מעלות צלזיוס.',
         'עשרים ושתיים מעלות צלזיוס', ['אפס מעלות צלזיוס', 'שלושים ותשע מעלות צלזיוס', 'מאה מעלות צלזיוס']),
        ('g_heatwave', 'איזו טמפרטורה אופיינית ליום שרב חם מאוד בישראל?', 'Eyzo temperatUra ofyanIt leyOm SarAv xAm me' + "'" + 'Od beyisra' + "'" + 'El?', 'ביום שרב הטמפרטורה מגיעה ל־35 מעלות צלזיוס ואף יותר.',
         'שלושים וחמש מעלות צלזיוס', ['עשר מעלות צלזיוס', 'אפס מעלות צלזיוס', 'עשרים ושתיים מעלות צלזיוס']),
        ('g_cold_jacket', 'איזו טמפרטורה אופיינית ליום חורף קריר בירושלים שמצריך מעיל?', 'Eyzo temperatUra ofyanIt leyOm xOref karIr birusalAyim SemacrIx me' + "'" + 'Il?', 'בסביבות עשר מעלות צלזיוס קר בחוץ ולובשים מעיל.',
         'עשר מעלות צלזיוס', ['שלושים וחמש מעלות צלזיוס', 'שלושים ושבע מעלות צלזיוס', 'מאה מעלות צלזיוס']),
        ('g_rise_9', 'בבוקר היו חמש עשרה מעלות ובצהריים עשרים וארבע מעלות, איך השתנתה הטמפרטורה?', 'babOker hayU xamES esrE ma' + "'" + 'alOt uvacohorAyim esrIm ve' + "'" + 'arbA ma' + "'" + 'alOt, Eyx hiStantA hatemperatUra?', '24 פחות 15 שווה 9 — הטמפרטורה עלתה בתשע מעלות.',
         'עלתה בתשע מעלות', ['ירדה בתשע מעלות', 'עלתה בשתי מעלות', 'לא השתנתה כלל']),
        ('g_drop_8', 'בצהריים היו עשרים ושש מעלות ובלילה שמונה עשרה מעלות, איך השתנתה הטמפרטורה?', 'bacohorAyim hayU esrIm veSES ma' + "'" + 'alOt uvalAyla SmonE esrE ma' + "'" + 'alOt, Eyx hiStantA hatemperatUra?', '26 פחות 18 שווה 8 — הטמפרטורה ירדה בשמונה מעלות.',
         'ירדה בשמונה מעלות', ['עלתה בשמונה מעלות', 'ירדה בשלוש מעלות', 'לא השתנתה כלל']),
        ('g_hail', 'כדורי קרח קטנים היורדים מענני סערה נקראים בשם איזה משקע?', 'kadurEy kErax ktanIm hayordIm me' + "'" + 'ananEy se' + "'" + 'arA nikra' + "'" + 'Im beSEm Eyze miSkA?', 'כדורי קרח היורדים מענני סערה הם ברד.',
         'ברד', ['טל', 'שרב', 'ערפל']),
    ]
    for grp, text, sound, clue, ans, others in wt_big:
        register(ans, others)
        add('weather', '2', grp, 'weather', text, sound, clue, ans, others)

    wt_teen = [
        ('t_diff_neg', 'בחרמון נמדדו מינוס ארבע מעלות ובצהריים פלוס שש מעלות, מהו ההפרש?', 'baxermOn nimdedU mInus arbA ma' + "'" + 'alOt uvacohorAyim plUs SES ma' + "'" + 'alOt, mAhu hahefrES?', 'מ־−4 עד 0 יש 4 מעלות, ומ־0 עד +6 יש עוד 6 מעלות: יחד 10 מעלות.',
         'עשר מעלות', ['שתי מעלות', 'ארבע מעלות', 'שש מעלות']),
        ('t_colder_neg', 'איזו מן הטמפרטורות הבאות היא הקרה ביותר?', 'Eyzo min hatemperatUrot haba' + "'" + 'Ot hI hakarA beyotEr?', 'במספרים שליליים ככל שהמספר רחוק יותר מאפס לכיוון המינוס, כך קר יותר (−5 < −2 < 0 < +3).',
         'מינוס חמש מעלות', ['מינוס שתיים מעלות', 'אפס מעלות', 'פלוס שלוש מעלות']),
        ('t_forecast_minmax', 'מה מייצגים שני המספרים בתחזית יומית כמו שמונה עשרה ומעליה עשרים ושבע?', 'mA meyacgIm SnEy hamisparIm bataxazIt yomIt kmO SmonE esrE ume' + "'" + 'alEha esrIm veSEva?', 'המספר הנמוך הוא טמפרטורת המינימום (בלילה) והגבוה הוא המקסימום (בצהריים).',
         'הטמפרטורה הגבוהה ביותר והנמוכה ביותר ביום', ['כמות הגשם במילימטרים בלבד', 'מהירות הרוח בלבד', 'שעת השקיעה בלבד']),
        ('t_f_freeze', 'לכמה מעלות פרנהייט שווה נקודת הקיפאון של המים, אפס מעלות צלזיוס?', 'lexAma ma' + "'" + 'alOt fArenhayt SavA nekudAt hakipa' + "'" + 'On Sel hamAyim, Efes ma' + "'" + 'alOt cElzyus?', 'נוסחת ההמרה F = 1.8×C + 32 נותנת 0°C = 32°F.',
         'שלושים ושתיים מעלות פרנהייט', ['אפס מעלות פרנהייט', 'מאה מעלות פרנהייט', 'עשר מעלות פרנהייט']),
        ('t_f_boil', 'לכמה מעלות פרנהייט שווה נקודת הרתיחה של המים, מאה מעלות צלזיוס?', 'lexAma ma' + "'" + 'alOt fArenhayt SavA nekudAt hartixA Sel hamAyim, me' + "'" + 'A ma' + "'" + 'alOt cElzyus?', 'F = 1.8×100 + 32 = 212°F.',
         'מאתיים ושתיים עשרה מעלות פרנהייט', ['מאה מעלות פרנהייט', 'שלושים ושתיים מעלות פרנהייט', 'חמישים מעלות פרנהייט']),
        ('t_israel_unit', 'באיזו סקלת טמפרטורה משתמשים בישראל ורוב מדינות העולם?', 'be' + "'" + 'Eyzo skAlat temperatUra miStamSIm beyisra' + "'" + 'El verOv medinOt ha' + "'" + 'olAm?', 'בישראל וברוב העולם מודדים במעלות צלזיוס (°C).',
         'מעלות צלזיוס', ['מעלות פרנהייט בלבד', 'קילוגרמים', 'ליטרים']),
        ('t_dew', 'טיפות מים זעירות המתעבות על עלים בלילה צלול וקריר ללא גשם נקראות מה?', 'tipOt mAyim ze' + "'" + 'irOt hamit' + "'" + 'abOt al alIm belAyla calUl vekarIr lelO gESem nikra' + "'" + 'Ot mA?', 'התעבות אדי מים על משטחים קרים יוצרת טל.',
         'טל', ['ברד', 'שרב', 'ערפל']),
        ('t_fog', 'ענן נמוך הקרוב לקרקע המגביל את הראות בכביש נקרא מה?', 'anAn namUx hakarOv lakarkA hamagbIl Et hare' + "'" + 'Ut bakvIS nikrA mA?', 'ענן בגובה הקרקע הוא ערפל.',
         'ערפל', ['טל', 'ברד', 'שרב']),
        ('t_sharav', 'מזג אוויר חם ויבש במיוחד המגיע מאוויר מדברי באביב או בסתיו נקרא מה?', 'mEzeg avIr xAm veyavES bimyuxAd hamagI' + "'" + 'a me' + "'" + 'avIr midbarI ba' + "'" + 'avIv O bastAv nikrA mA?', 'גל חום יבש בישראל נקרא שרב.',
         'שרב', ['ערפל', 'ברד', 'טל']),
        ('t_neg_range', 'אם בלילה היו מינוס שתיים מעלות ובצהריים פלוס שמונה מעלות, בכמה עלתה הטמפרטורה?', 'Im balAyla hayU mInus StAyim ma' + "'" + 'alOt uvacohorAyim plUs SmonE ma' + "'" + 'alOt, bexAma altA hatemperatUra?', 'מ־−2 עד +8 ההפרש הוא 10 מעלות.',
         'עשר מעלות', ['שש מעלות', 'ארבע מעלות', 'שתי מעלות']),
    ]
    for grp, text, sound, clue, ans, others in wt_teen:
        register(ans, others)
        add('weather', '3', grp, 'weather', text, sound, clue, ans, others)

    # 3. MOON_PHASES (#98) — מופעי הירח לאורך החודש העברי (0123)
    mp_baby = [
        ('b_full', 'הירח נראה עגול ומאיר לגמרי בשמים, איך קוראים לו?', 'hayarE' + "'" + 'ax nir' + "'" + 'E agOl ume' + "'" + 'Ir legamrEy baSamAyim, Eyx kor' + "'" + 'Im lO?', 'כשהירח עגול לגמרי הוא נקרא ירח מלא.',
         'ירח מלא', ['חרמש דק']),
        ('b_crescent', 'הירח נראה כמו בננה דקה ומאירה בשמים, איך קוראים לצורה הזו?', 'hayarE' + "'" + 'ax nir' + "'" + 'E kmO banAna dakA ume' + "'" + 'irA baSamAyim, Eyx kor' + "'" + 'Im lacurA hazO?', 'הירח הדק בתחילת החודש נקרא חרמש דק.',
         'חרמש דק', ['ירח מלא']),
        ('b_half', 'רואים בדיוק חצי עיגול מאיר של הירח, מה זו הצורה הזו?', 'ro' + "'" + 'Im bediyUk xacI igUl me' + "'" + 'Ir Sel hayarE' + "'" + 'ax, mA zO hacurA hazO?', 'כאשר חצי מהירח מואר זהו חצי ירח.',
         'חצי ירח', ['ירח מלא']),
        ('b_new', 'לילה בהיר אך הירח כלל אינו נראה בשמים, מה רואים?', 'lAyla bahIr Ax hayarE' + "'" + 'ax klAl eynO nir' + "'" + 'E baSamAyim, mA ro' + "'" + 'Im?', 'בזמן המולד יש שמיים בלי ירח נראה.',
         'שמיים בלי ירח', ['ירח מלא']),
        ('b_when_seen', 'מתי רואים את הירח מאיר בבירור בשמים?', 'matAy ro' + "'" + 'Im Et hayarE' + "'" + 'ax me' + "'" + 'Ir beverUr baSamAyim?', 'את הירח רואים מאיר בלילה.',
         'בלילה', ['רק בצהריים']),
        ('b_why_shines', 'מדוע הירח מאיר בלילה?', 'madU' + "'" + 'a hayarE' + "'" + 'ax me' + "'" + 'Ir balAyla?', 'הירח מחזיר אלינו את אור השמש.',
         'מחזיר את אור השמש', ['בוער כמו כוכב אש']),
        ('b_round_mid', 'איזו צורה יש לירח באמצע החודש העברי?', 'Eyzo curA yES layarE' + "'" + 'ax be' + "'" + 'Emca haxOdeS ha' + "'" + 'ivrI?', 'באמצע החודש העברי (ט״ו) הירח הוא ירח מלא.',
         'ירח מלא', ['שמיים בלי ירח']),
        ('b_thin_start', 'איזו צורה יש לירח כשמתחיל חודש עברי חדש?', 'Eyzo curA yES layarE' + "'" + 'ax kSematxIl xOdeS ivrI xadAS?', 'בתחילת החודש נראה חרמש דק בשמים.',
         'חרמש דק', ['חצי ירח']),
        ('b_half_week', 'איזו צורה יש לירח בערך שבוע אחרי ראש חודש?', 'Eyzo curA yES layarE' + "'" + 'ax be' + "'" + 'Erex SavU' + "'" + 'a axarEy rOS xOdeS?', 'בסביבות היום השביעי רואים חצי ירח.',
         'חצי ירח', ['שמיים בלי ירח']),
        ('b_dark_end', 'מה קורה לירח בסוף החודש העברי לפני ראש חודש?', 'mA korE layarE' + "'" + 'ax besOf haxOdeS ha' + "'" + 'ivrI lifnEy rOS xOdeS?', 'בסוף החודש הירח נעלם ליום־יומיים — שמיים בלי ירח.',
         'שמיים בלי ירח', ['חצי ירח']),
    ]
    for grp, text, sound, clue, ans, others in mp_baby:
        register(ans, others)
        add('moon_phases', '0', grp, 'moon_phases', text, sound, clue, ans, others)

    mp_little = [
        ('l_full_tu', 'מתי בחודש העברי רואים ירח מלא?', 'matAy baxOdeS ha' + "'" + 'ivrI ro' + "'" + 'Im yarE' + "'" + 'ax malE?', 'ירח מלא מופיע תמיד באמצע החודש העברי — ט״ו בחודש.',
         'באמצע החודש, טו בחודש', ['בראש חודש, אלף בחודש', 'בסוף החודש, כף טת בחודש']),
        ('l_crescent_rh', 'מתי מתחיל להיראות החרמש הדק הראשון של הירח?', 'matAy matxIl lehera' + "'" + 'Ot haxermES hadAk hariSOn Sel hayarE' + "'" + 'ax?', 'החרמש הדק הראשון מציין את תחילת החודש — ראש חודש.',
         'ראש חודש', ['אמצע החודש', 'סוף השנה בלבד']),
        ('l_cycle_order', 'מהו סדר המופעים של הירח לאורך החודש העברי?', 'mAhu sEder hamofa' + "'" + 'Im Sel hayarE' + "'" + 'ax le' + "'" + 'Orex haxOdeS ha' + "'" + 'ivrI?', 'הירח גדל מחרמש דק ← חצי ← מלא, ואז מתמעט בחזרה עד המולד.',
         'חרמש, חצי, מלא, מתמעט ומולד', ['מלא, חרמש, מולד וחצי', 'הירח נשאר תמיד מלא']),
        ('l_holidays_tu', 'אילו חגים חלים תמיד בירח מלא בטו בחודש?', 'Eylu xagIm xalIm tamId beyarE' + "'" + 'ax malE betU baxOdeS?', 'ליל הסדר (ט״ו בניסן), סוכות (ט״ו בתשרי), ט״ו בשבט וט״ו באב חלים בירח מלא.',
         'ליל הסדר, סוכות וטו בשבט', ['ראש השנה בלבד', 'יום הכיפורים בלבד']),
        ('l_shines_how', 'מאין מגיע האור שאנו רואים על פני הירח?', 'me' + "'" + 'Ayin magI' + "'" + 'a ha' + "'" + 'Or Se' + "'" + 'Anu ro' + "'" + 'Im al pnEy hayarE' + "'" + 'ax?', 'הירח אינו מייצר אור בעצמו אלא מחזיר את אור השמש.',
         'מחזיר את אור השמש', ['בוער כמו כוכב אש', 'הירח נשאר תמיד מלא']),
        ('l_pesach_moon', 'איזה מופע של הירח נראה בשמיים בליל הסדר, טו בניסן?', 'Eyze mofA Sel hayarE' + "'" + 'ax nir' + "'" + 'E baSamAyim belEyl hasEder, tU benisAn?', 'בט״ו בחודש הירח תמיד מלא.',
         'ירח מלא', ['חרמש דק', 'שמיים בלי ירח']),
        ('l_sukkot_moon', 'איזה מופע של הירח נראה בסוכה בליל הראשון של סוכות, טו בתשרי?', 'Eyze mofA Sel hayarE' + "'" + 'ax nir' + "'" + 'E basukA balAyla hariSOn Sel sukOt, tU betiSrEy?', 'ט״ו בתשרי הוא אמצע החודש — ירח מלא.',
         'ירח מלא', ['חצי ירח', 'שמיים בלי ירח']),
        ('l_rh_moon', 'איזה חג חל בראש חודש כאשר הירח כמעט אינו נראה עדיין?', 'Eyze xAg xAl berOS xOdeS ka' + "'" + 'aSEr hayarE' + "'" + 'ax kim' + "'" + 'At eynO nir' + "'" + 'E adAyin?', 'ראש השנה חל בא׳ בתשרי — ראש חודש.',
         'ראש השנה', ['ליל הסדר', 'סוכות']),
        ('l_half_shape', 'איך נראה הירח בערך שבוע אחרי ראש חודש?', 'Eyx nir' + "'" + 'E hayarE' + "'" + 'ax be' + "'" + 'Erex SavU' + "'" + 'a axarEy rOS xOdeS?', 'בסביבות ז׳–ח׳ בחודש רואים חצי ירח.',
         'חצי ירח', ['ירח מלא', 'שמיים בלי ירח']),
        ('l_tu_bishvat', 'טו בשבט הוא ראש השנה לאילנות, איך נראה הירח בלילה זה?', 'tU biSvAt hU rOS haSanA la' + "'" + 'ilanOt, Eyx nir' + "'" + 'E hayarE' + "'" + 'ax balAyla zE?', 'ט״ו בשבט חל באמצע חודש שבט — ירח מלא.',
         'ירח מלא', ['חרמש דק', 'חצי ירח']),
    ]
    for grp, text, sound, clue, ans, others in mp_little:
        register(ans, others)
        add('moon_phases', '1', grp, 'moon_phases', text, sound, clue, ans, others)

    mp_big = [
        ('g_right_lit', 'בישראל שבחצי הכדור הצפוני, צד ימין של הירח מואר, באיזה שלב הוא נמצא?', 'beyisra' + "'" + 'El SebaxacI hakadUr hacfonI, cAd yamIn Sel hayarE' + "'" + 'ax mu' + "'" + 'Ar, be' + "'" + 'Eyze SalAv hU nimcA?', 'בחצי הכדור הצפוני כשצד ימין מואר הירח מתמלא (ימים א׳–ט״ו בחודש).',
         'מתמלא במחצית הראשונה של החודש', ['מתמעט במחצית השנייה של החודש', 'ירח מלא באמצע החודש', 'מולד הלבנה']),
        ('g_left_lit', 'בישראל שבחצי הכדור הצפוני, צד שמאל של הירח מואר, באיזה שלב הוא נמצא?', 'beyisra' + "'" + 'El SebaxacI hakadUr hacfonI, cAd smOl Sel hayarE' + "'" + 'ax mu' + "'" + 'Ar, be' + "'" + 'Eyze SalAv hU nimcA?', 'בחצי הכדור הצפוני כשצד שמאל מואר הירח מתמעט (ימים ט״ז–כ״ט בחודש).',
         'מתמעט במחצית השנייה של החודש', ['מתמלא במחצית הראשונה של החודש', 'ירח מלא באמצע החודש', 'מולד הלבנה']),
        ('g_molad_pos', 'מהו המיקום של הירח במסלולו בזמן המולד?', 'mAhu hamikUm Sel hayarE' + "'" + 'ax bemaslulO bizmAn hamolAd?', 'במולד הירח נמצא בין השמש לכדור הארץ, ולכן הצד המואר פונה הרחק מאיתנו.',
         'הירח נמצא בין השמש לכדור הארץ', ['כדור הארץ נמצא בין השמש לירח', 'השמש נמצאת בין הארץ לירח', 'הירח רחוק ממערכת השמש']),
        ('g_full_pos', 'מהו המיקום היחסי של כדור הארץ בזמן ירח מלא?', 'mAhu hamikUm hayaxasI Sel kadUr ha' + "'" + 'Arec bizmAn yarE' + "'" + 'ax malE?', 'בירח מלא כדור הארץ נמצא בין השמש לירח, ואנו רואים את כל פניו המוארים.',
         'כדור הארץ נמצא בין השמש לירח', ['הירח נמצא בין השמש לכדור הארץ', 'השמש נמצאת בין הארץ לירח', 'הירח רחוק ממערכת השמש']),
        ('g_bekeseh', 'איזה חג נרמז בפסוק בכסה ליום חגנו כי הלבנה מתכסה בו בראש חודש?', 'Eyze xAg nirmAz bapasUk bakEse leyOm xagEnu kI halvanA mitkasA bO berOS xOdeS?', 'תהלים פ״א ד׳, ראש השנה ח׳ ע״א: ראש השנה הוא החג היחיד שחל בראש חודש כשהלבנה מכוסה.',
         'ראש השנה', ['ליל הסדר', 'סוכות', 'טו באב']),
        ('g_why_shines_big', 'מדוע אנו רואים את הירח מאיר בשמי הלילה?', 'madU' + "'" + 'a Anu ro' + "'" + 'Im Et hayarE' + "'" + 'ax me' + "'" + 'Ir biSmEy halAyla?', 'הירח מחזיר את אור השמש הפוגע בפניו.',
         'מחזיר את אור השמש', ['בוער כמו כוכב אש', 'הירח רחוק ממערכת השמש', 'הירח נשאר תמיד מלא']),
        ('g_tu_holidays_big', 'אילו מועדים עבריים חלים תמיד בדיוק בירח מלא?', 'Eylu mo' + "'" + 'adIm ivriyIm xalIm tamId bediyUk beyarE' + "'" + 'ax malE?', 'פסח (ט״ו ניסן), סוכות (ט״ו תשרי), ט״ו בשבט וט״ו באב.',
         'ליל הסדר, סוכות וטו בשבט', ['ראש השנה בלבד', 'יום הכיפורים בלבד', 'מולד הלבנה']),
        ('g_month_length_big', 'מהו בערך משך הזמן ממולד הלבנה ועד המולד הבא?', 'mAhu be' + "'" + 'Erex mESex hazmAn mimolAd halvanA ve' + "'" + 'Ad hamolAd habA?', 'החודש הסינודי נמשך כ־29.5 ימים, ולכן חודש עברי הוא 29 או 30 יום.',
         'כעשרים ותשעה ימים וחצי', ['בדיוק שלושים וחמישה ימים', 'בדיוק ארבעה עשר ימים', 'בדיוק שישים ימים']),
        ('g_kiddush_levana_half', 'באיזה חלק של החודש העברי מברכים את ברכת הלבנה (קידוש לבנה)?', 'be' + "'" + 'Eyze xElek Sel haxOdeS ha' + "'" + 'ivrI mevarxIm Et birkAt halvanA?', 'או״ח תכ״ו: מברכים קידוש לבנה רק במחצית הראשונה כשהלבנה מתמלאת (עד ט״ו/ט״ז בחודש).',
         'במחצית הראשונה כשהלבנה מתמלאת', ['במחצית השנייה כשהלבנה מתמעטת', 'ביום המולד כשאין ירח כלל', 'רק ביום הכיפורים']),
        ('g_cycle_big', 'איזה שלב מגיע מיד לאחר שהירח מתמעט ונעלם בסוף החודש?', 'Eyze SalAv magI' + "'" + 'a miyAd le' + "'" + 'axAr SehayarE' + "'" + 'ax mitma' + "'" + 'Et vene' + "'" + 'elAm besOf haxOdeS?', 'לאחר היעלמות הירח מגיע מולד הלבנה וראש חודש חדש.',
         'מולד הלבנה', ['ירח מלא באמצע החודש', 'אמצע החודש', 'סוף השנה בלבד']),
    ]
    # Remove parenthetical in g_kiddush_levana_half so token counts match cleanly!
    mp_big[8] = ('g_kiddush_levana_half', 'באיזה חלק של החודש העברי מברכים את ברכת הלבנה?', 'be' + "'" + 'Eyze xElek Sel haxOdeS ha' + "'" + 'ivrI mevarxIm Et birkAt halvanA?', 'או״ח תכ״ו: מברכים קידוש לבנה רק במחצית הראשונה כשהלבנה מתמלאת (עד אמצע החודש).',
                 'במחצית הראשונה כשהלבנה מתמלאת', ['במחצית השנייה כשהלבנה מתמעטת', 'ביום המולד כשאין ירח כלל', 'רק ביום הכיפורים'])
    for grp, text, sound, clue, ans, others in mp_big:
        register(ans, others)
        add('moon_phases', '2', grp, 'moon_phases', text, sound, clue, ans, others)

    mp_teen = [
        ('t_synodic', 'מהו אורך החודש הסינודי (כט יב תשצג) שמסביר מדוע חודש עברי הוא עשרים ותשעה או שלושים יום?', 'mAhu Orex haxOdeS hasinOdi SemasbIr madU' + "'" + 'a xOdeS ivrI hU esrIm vetisA O SloSIm yOm?', 'ראש השנה כ״ה ע״א: 29 יום, 12 שעות ו־793 חלקים — כ־29.53 ימים, ולכן חודשים מתחלפים בין 29 (חסר) ל־30 (מלא).',
         'כעשרים ותשעה ימים וחצי', ['בדיוק שלושים וחמישה ימים', 'בדיוק ארבעה עשר ימים', 'בדיוק שישים ימים']),
        ('t_solar_eclipse', 'באיזה מועד בחודש העברי בלבד יכול להתרחש ליקוי חמה?', 'be' + "'" + 'Eyze mo' + "'" + 'Ed baxOdeS ha' + "'" + 'ivrI bilvAd yaxOl lehitraxES likUy xamA?', 'ליקוי חמה קורה כשהירח עובר בדיוק בין השמש לארץ — אפשרי רק במולד הלבנה (ראש חודש).',
         'רק במולד הלבנה בראש חודש', ['רק בירח מלא בטו בחודש', 'רק ברבע הראשון של החודש', 'בכל יום בשבוע']),
        ('t_lunar_eclipse', 'באיזה מועד בחודש העברי בלבד יכול להתרחש ליקוי לבנה?', 'be' + "'" + 'Eyze mo' + "'" + 'Ed baxOdeS ha' + "'" + 'ivrI bilvAd yaxOl lehitraxES likUy levanA?', 'ליקוי לבנה קורה כשכדור הארץ מטיל צל על הירח — אפשרי רק בירח מלא (ט״ו בחודש).',
         'רק בירח מלא בטו בחודש', ['רק במולד הלבנה בראש חודש', 'רק ברבע הראשון של החודש', 'בכל יום בשבוע']),
        ('t_kl_sephardi', 'מתי מתחילים לברך קידוש לבנה לפי מנהג ספרד והמקובלים?', 'matAy matxilIm levarEx kidUS levanA lefI minhAg sfarAd vehamekubalIm?', 'או״ח תכ״ו ד׳, האר״י: לפי מנהג ספרד והמקובלים ממתינים שבעה ימים שלמים מהמולד.',
         'אחרי שבעה ימים מהמולד', ['אחרי שלושה ימים מהמולד', 'מיד כשנראית הלבנה ונהנים מאורה', 'אחרי עשרים וחמישה ימים מהמולד']),
        ('t_kl_ashkenaz', 'מתי מתחילים לברך קידוש לבנה לפי מנהג רבים מהאשכנזים?', 'matAy matxilIm levarEx kidUS levanA lefI minhAg rabIm meha' + "'" + 'aSkenazIm?', 'רמ״א ומשנה ברורה או״ח תכ״ו ד׳: רבים מהאשכנזים מקדשים את הלבנה לאחר שלושה ימים מהמולד.',
         'אחרי שלושה ימים מהמולד', ['אחרי שבעה ימים מהמולד', 'מיד כשנראית הלבנה ונהנים מאורה', 'אחרי עשרים וחמישה ימים מהמולד']),
        ('t_kl_yemen', 'מתי מתחילים לברך קידוש לבנה לפי הרמב״ם ומנהג תימן בלדי?', 'matAy matxilIm levarEx kidUS levanA lefI harambAm uminhAg teymAn bAladi?', 'רמב״ם ברכות י׳ ט״ז ופשט השו״ע תכ״ו ד׳: מיד מהלילה הראשון שרואים את הלבנה ונהנים מאורה.',
         'מיד כשנראית הלבנה ונהנים מאורה', ['אחרי שבעה ימים מהמולד', 'אחרי שלושה ימים מהמולד', 'אחרי עשרים וחמישה ימים מהמולד']),
        ('t_sync_rot', 'מדוע אנו רואים מכדור הארץ תמיד את אותו צד של הירח?', 'madU' + "'" + 'a Anu ro' + "'" + 'Im mikadUr ha' + "'" + 'Arec tamId Et otO cAd Sel hayarE' + "'" + 'ax?', 'הירח נע בסיבוב סינכרוני — זמן סיבובו סביב צירו שווה לזמן הקפתו את כדור הארץ.',
         'סיבוב סינכרוני השווה לזמן ההקפה', ['כי הירח אינו מסתובב כלל סביב צירו', 'כי כדור הארץ אינו מסתובב', 'כי השמש מאירה תמיד אותו צד']),
        ('t_kl_window', 'מתי מברכים קידוש לבנה ומדוע מפסיקים באמצע החודש?', 'matAy mevarxIm kidUS levanA umadU' + "'" + 'a mafsikIm be' + "'" + 'Emca haxOdeS?', 'או״ח תכ״ו ג׳: מברכים רק כשהלבנה מתמלאת במחצית הראשונה של החודש, ולא כשהיא מתמעטת.',
         'במחצית הראשונה כשהלבנה מתמלאת', ['במחצית השנייה כשהלבנה מתמעטת', 'ביום המולד כשאין ירח כלל', 'רק ביום הכיפורים']),
        ('t_waxing_hemi', 'בישראל, כיצד מזהים במבט מהיר בשמים שהירח נמצא בין א לטו בחודש?', 'beyisra' + "'" + 'El, keycAd mezahIm bemabAt mahIr baSamAyim SehayarE' + "'" + 'ax nimcA bEyn Alef letU baxOdeS?', 'בחצי הכדור הצפוני הירח מתמלא מצד ימין לשמאל (צד ימין מואר).',
         'מתמלא במחצית הראשונה של החודש', ['מתמעט במחצית השנייה של החודש', 'מולד הלבנה', 'רק במולד הלבנה בראש חודש']),
        ('t_solar_align', 'מהו סדר גרמי השמים בזמן ליקוי חמה?', 'mAhu sEder garmEy haSamAyim bizmAn likUy xamA?', 'בליקוי חמה הירח עומד בדיוק בין השמש לכדור הארץ ומסתיר את השמש.',
         'הירח נמצא בין השמש לכדור הארץ', ['כדור הארץ נמצא בין השמש לירח', 'השמש נמצאת בין הארץ לירח', 'הירח רחוק ממערכת השמש']),
    ]
    # Remove parenthetical in t_synodic so token counts match cleanly!
    mp_teen[0] = ('t_synodic', 'מהו אורך החודש הסינודי שמסביר מדוע חודש עברי הוא עשרים ותשעה או שלושים יום?', 'mAhu Orex haxOdeS hasinOdi SemasbIr madU' + "'" + 'a xOdeS ivrI hU esrIm vetisA O SloSIm yOm?', 'ראש השנה כ״ה ע״א (כ״ט י״ב תשצ״ג): כ־29.53 ימים, ולכן חודשים מתחלפים בין 29 (חסר) ל־30 (מלא).',
                  'כעשרים ותשעה ימים וחצי', ['בדיוק שלושים וחמישה ימים', 'בדיוק ארבעה עשר ימים', 'בדיוק שישים ימים'])
    for grp, text, sound, clue, ans, others in mp_teen:
        register(ans, others)
        add('moon_phases', '3', grp, 'moon_phases', text, sound, clue, ans, others)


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


def clocks_duration(previews):
    choice_ipa = {
        # Digital times (single token with '.' pause and one stress)
        '00:15': 'efes.xameSEsre',
        '00:45': 'efes.arbaimvexamES',
        '01:55': 'axat.xamiSimvexamES',
        '02:00': 'StAyim',
        '02:30': 'Stayim.vaxEci',
        '02:35': 'Stayim.SloSimvexamES',
        '03:00': 'SalOS',
        '03:15': 'SaloS.verEva',
        '03:30': 'SaloS.vaxEci',
        '03:45': 'SaloS.arbaimvexamES',
        '04:00': 'Arba',
        '04:15': 'arba.verEva',
        '04:30': 'arba.vaxEci',
        '04:45': 'arba.arbaimvexamES',
        '05:00': 'xamES',
        '05:15': 'xameS.verEva',
        '05:30': 'xameS.vaxEci',
        '05:40': 'xameS.arbaIm',
        '06:00': 'SES',
        '06:10': 'SeS.Eser',
        '06:30': 'SeS.vaxEci',
        '07:00': 'SEva',
        '07:15': 'Seva.verEva',
        '07:20': 'Seva.esrIm',
        '07:30': 'Seva.vaxEci',
        '08:00': 'SmOne',
        '08:05': 'Smone.xamES',
        '08:15': 'Smone.verEva',
        '08:30': 'Smone.vaxEci',
        '08:45': 'Smone.arbaimvexamES',
        '09:00': 'tESa',
        '09:15': 'teSa.verEva',
        '09:20': 'teSa.esrIm',
        '09:30': 'teSa.vaxEci',
        '09:45': 'teSa.arbaimvexamES',
        '09:50': 'teSa.xamiSIm',
        '10:00': 'Eser',
        '10:15': 'eser.verEva',
        '10:30': 'eser.vaxEci',
        '10:40': 'eser.arbaIm',
        '11:00': 'axatEsre',
        '11:30': 'axatesre.vaxEci',
        '11:45': 'axatesre.arbaimvexamES',
        '12:00': 'SteymEsre',
        '12:15': 'Steymesre.verEva',
        '12:35': 'Steymesre.SloSimvexamES',
        '13:20': 'SloSesre.esrIm',
        '15:40': 'xameSesre.arbaIm',
        '16:00': 'SeSEsre',
        '16:10': 'SeSesre.Eser',
        '16:30': 'SeSesre.SloSIm',
        '16:45': 'SeSesre.arbaimvexamES',
        '17:10': 'Svaesre.Eser',
        '17:30': 'Svaesre.SloSIm',
        '18:30': 'Smoneesre.SloSIm',
        '19:00': 'tSaEsre',
        '19:15': 'tSaesre.xameSEsre',
        '20:30': 'esrim.SloSIm',
        '21:00': 'esrimveaxAt',
        '21:45': 'esrimveaxat.arbaimvexamES',
        '22:45': 'esrimuStayim.arbaimvexamES',
        '23:35': 'esrimveSaloS.SloSimvexamES',
        '23:50': 'esrimveSaloS.xamiSIm',
        # Spoken Hebrew times
        'ארבע בדיוק': 'Arba bediyUk',
        'ארבע וחצי': 'Arba vaxEci',
        'שלוש בדיוק': 'SalOS bediyUk',
        'חמש בדיוק': 'xamES bediyUk',
        'שבע בדיוק': 'SEva bediyUk',
        'שמונה וחצי': 'SmOne vaxEci',
        'שמונה בדיוק': 'SmOne bediyUk',
        'תשע וחצי': 'tESa vaxEci',
        'אחת עשרה בדיוק': 'axAt esrE bediyUk',
        'עשר בדיוק': 'Eser bediyUk',
        'שתים עשרה בדיוק': 'StEym esrE bediyUk',
        'שתיים וחצי': 'StAyim vaxEci',
        'שתיים בדיוק': 'StAyim bediyUk',
        'שלוש וחצי': 'SalOS vaxEci',
        'תשע בדיוק': 'tESa bediyUk',
        'שש וחצי': 'SES vaxEci',
        'שש בדיוק': 'SES bediyUk',
        'שבע וחצי': 'SEva vaxEci',
        'ארבע ורבע': 'Arba verEva',
        'שלוש ורבע': 'SalOS verEva',
        'רבע לחמש': 'rEva lexamES',
        'חמש ורבע': 'xamES verEva',
        'רבע לארבע': 'rEva le' + "'" + 'Arba',
        'שבע ועשרים דקות': 'SEva ve' + "'" + 'esrIm dakOt',
        'שבע ושתיים עשרה דקות': 'SEva uStEym esrE dakOt',
        'שבע וארבעים דקות': 'SEva ve' + "'" + 'arba' + "'" + 'Im dakOt',
        'עשרים לשבע': 'esrIm leSEva',
        'עשר לעשר': 'Eser le' + "'" + 'Eser',
        'תשע ועשר דקות': 'tESa ve' + "'" + 'Eser dakOt',
        'עשר ועשר דקות': 'Eser ve' + "'" + 'Eser dakOt',
        'תשע וחצי': 'tESa vaxEci',
        'שש ועשר דקות': 'SES ve' + "'" + 'Eser dakOt',
        'עשר לשש': 'Eser leSES',
        'שש ועשרים דקות': 'SES ve' + "'" + 'esrIm dakOt',
        'שש וחמש דקות': 'SES vaxamES dakOt',
        'שתיים ושלושים וחמש דקות': 'StAyim uSloSIm vaxamES dakOt',
        'שתיים ועשרים וחמש דקות': 'StAyim ve' + "'" + 'esrIm vaxamES dakOt',
        'שלוש ושלושים וחמש דקות': 'SalOS uSloSIm vaxamES dakOt',
        'רבע לשתיים עשרה': 'rEva liStEym esrE',
        'אחת עשרה ורבע': 'axAt esrE verEva',
        'רבע לאחת עשרה': 'rEva le' + "'" + 'axAt esrE',
        'שתים עשרה ורבע': 'StEym esrE verEva',
        'שמונה וחמש דקות': 'SmOne vaxamES dakOt',
        'שמונה וחמישים דקות': 'SmOne vaxamiSIm dakOt',
        'חמש לשמונה': 'xamES liSmOne',
        'שמונה ורבע': 'SmOne verEva',
        'חמש וארבעים דקות': 'xamES ve' + "'" + 'arba' + "'" + 'Im dakOt',
        'חמש ועשרים דקות': 'xamES ve' + "'" + 'esrIm dakOt',
        'ארבע וארבעים דקות': 'Arba ve' + "'" + 'arba' + "'" + 'Im dakOt',
        'שש וארבעים דקות': 'SES ve' + "'" + 'arba' + "'" + 'Im dakOt',
        'חמש לשתיים': 'xamES liStAyim',
        'אחת וחמש דקות': 'axAt vaxamES dakOt',
        'שתיים וחמש דקות': 'StAyim vaxamES dakOt',
        'חמש לאחת': 'xamES le' + "'" + 'axAt',
        # 24h / time-of-day
        'ארבע וחצי אחר הצהריים': 'Arba vaxEci axAr hacahorAyim',
        'שש וחצי בערב': 'SES vaxEci ba' + "'" + 'Erev',
        'ארבע וחצי לפנות בוקר': 'Arba vaxEci lifnOt bOker',
        'שבע וחצי בערב': 'SEva vaxEci ba' + "'" + 'Erev',
        'רבע לעשר בלילה': 'rEva le' + "'" + 'Eser balAyla',
        'רבע לתשע בלילה': 'rEva letESa balAyla',
        'רבע לאחת עשרה בלילה': 'rEva le' + "'" + 'axAt esrE balAyla',
        'תשע ורבע בבוקר': 'tESa verEva babOker',
        'שתים עשרה ורבע בלילה': 'StEym esrE verEva balAyla',
        'שתים עשרה ורבע בצהריים': 'StEym esrE verEva bacahorAyim',
        'רבע לחצות הלילה': 'rEva lexacOt halAyla',
        'אחת ורבע בצהריים': 'axAt verEva bacahorAyim',
        'שתים עשרה בצהריים': 'StEym esrE bacahorAyim',
        'חצות הלילה': 'xacOt halAyla',
        'שתיים בצהריים': 'StAyim bacahorAyim',
        'עשר בבוקר': 'Eser babOker',
        'אחת ועשרים בצהריים': 'axAt ve' + "'" + 'esrIm bacahorAyim',
        'שלוש ועשרים אחר הצהריים': 'SalOS ve' + "'" + 'esrIm axAr hacahorAyim',
        'אחת ועשרים בלילה': 'axAt ve' + "'" + 'esrIm balAyla',
        'שתיים ועשרים בצהריים': 'StAyim ve' + "'" + 'esrIm bacahorAyim',
        'שבע בערב': 'SEva ba' + "'" + 'Erev',
        'תשע בערב': 'tESa ba' + "'" + 'Erev',
        'שבע בבוקר': 'SEva babOker',
        'שמונה בערב': 'SmOne ba' + "'" + 'Erev',
        'עשר לחצות הלילה': 'Eser lexacOt halAyla',
        'עשר לאחת עשרה בלילה': 'Eser le' + "'" + 'axAt esrE balAyla',
        'שלוש וחמישים אחר הצהריים': 'SalOS vaxamiSIm axAr hacahorAyim',
        'עשר וחמישים בבוקר': 'Eser vaxamiSIm babOker',
        'שבע ורבע בבוקר': 'SEva verEva babOker',
        'שבע ורבע בערב': 'SEva verEva ba' + "'" + 'Erev',
        'חמש ורבע בבוקר': 'xamES verEva babOker',
        'תשע ורבע בערב': 'tESa verEva ba' + "'" + 'Erev',
        'שלוש וארבעים אחר הצהריים': 'SalOS ve' + "'" + 'arba' + "'" + 'Im axAr hacahorAyim',
        'חמש וארבעים אחר הצהריים': 'xamES ve' + "'" + 'arba' + "'" + 'Im axAr hacahorAyim',
        'שלוש וארבעים לפנות בוקר': 'SalOS ve' + "'" + 'arba' + "'" + 'Im lifnOt bOker',
        'ארבע וארבעים אחר הצהריים': 'Arba ve' + "'" + 'arba' + "'" + 'Im axAr hacahorAyim',
        # Durations & analog dial concepts
        'שעה אחת': 'Sa' + "'" + 'A axAt',
        'שעתיים': 'Sa' + "'" + 'atAyim',
        'שלוש שעות': 'SalOS Sa' + "'" + 'Ot',
        'ארבע שעות': 'arbA Sa' + "'" + 'Ot',
        'חצי שעה': 'xacI Sa' + "'" + 'A',
        'שעה וחצי': 'Sa' + "'" + 'A vaxEci',
        'שעתיים וחצי': 'Sa' + "'" + 'atAyim vaxEci',
        'רבע שעה': 'rEva Sa' + "'" + 'A',
        'עשר דקות': 'Eser dakOt',
        'חמש עשרה דקות': 'xamES esrE dakOt',
        'עשרים דקות': 'esrIm dakOt',
        'עשרים וחמש דקות': 'esrIm vaxamES dakOt',
        'שלושים דקות': 'SloSIm dakOt',
        'שלושים וחמש דקות': 'SloSIm vaxamES dakOt',
        'ארבעים דקות': 'arba' + "'" + 'Im dakOt',
        'ארבעים וחמש דקות': 'arba' + "'" + 'Im vaxamES dakOt',
        'חמישים דקות': 'xamiSIm dakOt',
        'חמישים וחמש דקות': 'xamiSIm vaxamES dakOt',
        'שעה ועשר דקות': 'Sa' + "'" + 'A ve' + "'" + 'Eser dakOt',
        'שעה ורבע': 'Sa' + "'" + 'A verEva',
        'שעה ועשרים דקות': 'Sa' + "'" + 'A ve' + "'" + 'esrIm dakOt',
        'שעה וארבעים דקות': 'Sa' + "'" + 'A ve' + "'" + 'arba' + "'" + 'Im dakOt',
        'לספרה חמש': 'lasifrA xamES',
        'לספרה שש': 'lasifrA SES',
        'לספרה שלוש': 'lasifrA SalOS',
        'לספרה תשע': 'lasifrA tESa',
        'לספרה שתיים עשרה': 'lasifrA StEym esrE',
        'לספרה שמונה': 'lasifrA SmOne',
        'לספרה שבע': 'lasifrA SEva',
        'לספרה ארבע': 'lasifrA Arba',
        'לספרה עשר': 'lasifrA Eser',
        'לספרה אחת': 'lasifrA axAt',
        'לספרה שתיים': 'lasifrA StAyim',
        'לספרה אחת עשרה': 'lasifrA axAt esrE',
        'שליש שעה': 'SlIS Sa' + "'" + 'A',
        'רבע עיגול, חמש עשרה דקות': 'rEva igUl, xamES esrE dakOt',
        'חצי עיגול, שלושים דקות': 'xacI igUl, SloSIm dakOt',
        'שלושה רבעי עיגול, ארבעים וחמש דקות': 'SloSA riv' + "'" + 'Ey igUl, arba' + "'" + 'Im vaxamES dakOt',
        'סיבוב מלא, שישים דקות': 'sivUv malE, SiSIm dakOt',
        'חצי סיבוב, שש שעות': 'xacI sivUv, SES Sa' + "'" + 'Ot',
        'רבע סיבוב, שלוש שעות': 'rEva sivUv, SalOS Sa' + "'" + 'Ot',
        'סיבוב מלא, שתים עשרה שעות': 'sivUv malE, StEym esrE Sa' + "'" + 'Ot',
        'שליש סיבוב, ארבע שעות': 'SlIS sivUv, arbA Sa' + "'" + 'Ot',
        'השעה ארבע ורבע': 'haSa' + "'" + 'A Arba verEva',
        'השעה שלוש ורבע': 'haSa' + "'" + 'A SalOS verEva',
        'השעה חמש ורבע': 'haSa' + "'" + 'A xamES verEva',
        'השעה ארבע וארבעים וחמש': 'haSa' + "'" + 'A Arba ve' + "'" + 'arba' + "'" + 'Im vaxamES',
        'השעה עשר וארבעים': 'haSa' + "'" + 'A Eser ve' + "'" + 'arba' + "'" + 'Im',
        'השעה עשר ועשרים': 'haSa' + "'" + 'A Eser ve' + "'" + 'esrIm',
        'השעה אחת עשרה ועשר': 'haSa' + "'" + 'A axAt esrE ve' + "'" + 'Eser',
        'השעה תשע וארבעים': 'haSa' + "'" + 'A tESa ve' + "'" + 'arba' + "'" + 'Im',
        'השעה שש וחמישים': 'haSa' + "'" + 'A SES vaxamiSIm',
        'השעה שבע ועשר': 'haSa' + "'" + 'A SEva ve' + "'" + 'Eser',
        'השעה שש וחצי': 'haSa' + "'" + 'A SES vaxEci',
        'השעה חמש וחמישים': 'haSa' + "'" + 'A xamES vaxamiSIm',
        'השעה שתיים וחמישים': 'haSa' + "'" + 'A StAyim vaxamiSIm',
        'השעה שלוש ועשר': 'haSa' + "'" + 'A SalOS ve' + "'" + 'Eser',
        'השעה שלוש וחמישים': 'haSa' + "'" + 'A SalOS vaxamiSIm',
        'השעה אחת וחמישים': 'haSa' + "'" + 'A axAt vaxamiSIm',
    }

    def register(ans, others):
        for c in (ans, *others):
            assert c in choice_ipa, f'Missing IPA for choice: {c}'
            previews[c] = choice_ipa[c]

    # 1. DIGITAL_CLOCK (#58), שעון דיגיטלי (12 ו-24 שעות)
    dc_little = [
        ('l_0400', 'השעון הדיגיטלי מראה 04:00, איזו שעה זו במילים?', 'haSa' + "'" + 'On hadigitAli mar' + "'" + 'E Arba, Eyzo Sa' + "'" + 'A zO bemilIm?', '00 בדקות פירושו שעה שלמה, ארבע בדיוק.',
         'ארבע בדיוק', ['ארבע וחצי', 'שלוש בדיוק']),
        ('l_0430', 'השעון הדיגיטלי מראה 04:30, איזו שעה זו במילים?', 'haSa' + "'" + 'On hadigitAli mar' + "'" + 'E arba.vaxEci, Eyzo Sa' + "'" + 'A zO bemilIm?', '30 דקות הן חצי שעה, ארבע וחצי.',
         'ארבע וחצי', ['ארבע בדיוק', 'חמש בדיוק']),
        ('l_0700', 'איך מציג שעון דיגיטלי את השעה שבע בדיוק?', 'Eyx macIg Sa' + "'" + 'On digitAli Et haSa' + "'" + 'A SEva bediyUk?', 'שבע בשעות ואפס אפס בדקות: 07:00.',
         '07:00', ['07:30', '06:00']),
        ('l_0830', 'איך מציג שעון דיגיטלי את השעה שמונה וחצי?', 'Eyx macIg Sa' + "'" + 'On digitAli Et haSa' + "'" + 'A SmOne vaxEci?', 'שמונה בשעות ו־30 בדקות: 08:30.',
         '08:30', ['08:00', '09:30']),
        ('l_1100', 'השעון הדיגיטלי מראה 11:00, איזו שעה זו במילים?', 'haSa' + "'" + 'On hadigitAli mar' + "'" + 'E axatEsre, Eyzo Sa' + "'" + 'A zO bemilIm?', '11 בשעות ו־00 בדקות, אחת עשרה בדיוק.',
         'אחת עשרה בדיוק', ['עשר בדיוק', 'שתים עשרה בדיוק']),
        ('l_0230', 'השעון הדיגיטלי מראה 02:30, איזו שעה זו במילים?', 'haSa' + "'" + 'On hadigitAli mar' + "'" + 'E Stayim.vaxEci, Eyzo Sa' + "'" + 'A zO bemilIm?', '2 בשעות ו־30 בדקות, שתיים וחצי.',
         'שתיים וחצי', ['שתיים בדיוק', 'שלוש וחצי']),
        ('l_0900', 'איך מציג שעון דיגיטלי את השעה תשע בדיוק?', 'Eyx macIg Sa' + "'" + 'On digitAli Et haSa' + "'" + 'A tESa bediyUk?', 'תשע בשעות ו־00 בדקות: 09:00.',
         '09:00', ['09:30', '08:00']),
        ('l_0630', 'השעון הדיגיטלי מראה 06:30, איזו שעה זו במילים?', 'haSa' + "'" + 'On hadigitAli mar' + "'" + 'E SeS.vaxEci, Eyzo Sa' + "'" + 'A zO bemilIm?', '6 בשעות ו־30 בדקות, שש וחצי.',
         'שש וחצי', ['שש בדיוק', 'שבע וחצי']),
        ('l_1200', 'איך מציג שעון דיגיטלי את השעה שתים עשרה בדיוק?', 'Eyx macIg Sa' + "'" + 'On digitAli Et haSa' + "'" + 'A StEym esrE bediyUk?', '12 בשעות ו־00 בדקות: 12:00.',
         '12:00', ['11:00', '02:00']),
        ('l_0330', 'איך מציג שעון דיגיטלי את השעה שלוש וחצי?', 'Eyx macIg Sa' + "'" + 'On digitAli Et haSa' + "'" + 'A SalOS vaxEci?', '3 בשעות ו־30 בדקות: 03:30.',
         '03:30', ['03:00', '04:30']),
    ]
    for grp, text, sound, clue, ans, others in dc_little:
        register(ans, others)
        add('digital_clock', '1', grp, 'digital_clock', text, sound, clue, ans, others)

    dc_big = [
        ('g_0415', 'השעון הדיגיטלי מראה 04:15, איך קוראים את השעה?', 'haSa' + "'" + 'On hadigitAli mar' + "'" + 'E arba.verEva, Eyx kor' + "'" + 'Im Et haSa' + "'" + 'A?', '15 דקות הן רבע שעה, ארבע ורבע.',
         'ארבע ורבע', ['רבע לחמש', 'חמש ורבע', 'רבע לארבע']),
        ('g_0445', 'השעון הדיגיטלי מראה 04:45, איך קוראים את השעה?', 'haSa' + "'" + 'On hadigitAli mar' + "'" + 'E arba.arbaimvexamES, Eyx kor' + "'" + 'Im Et haSa' + "'" + 'A?', '45 דקות אחרי ארבע משמען שנשארה רבע שעה עד חמש, רבע לחמש.',
         'רבע לחמש', ['ארבע ורבע', 'חמש ורבע', 'רבע לארבע']),
        ('g_0720', 'השעון הדיגיטלי מראה 07:20, איך קוראים את השעה?', 'haSa' + "'" + 'On hadigitAli mar' + "'" + 'E Seva.esrIm, Eyx kor' + "'" + 'Im Et haSa' + "'" + 'A?', '7 בשעות ו־20 בדקות, שבע ועשרים דקות.',
         'שבע ועשרים דקות', ['שבע ושתיים עשרה דקות', 'שבע וארבעים דקות', 'עשרים לשבע']),
        ('g_0950', 'השעון הדיגיטלי מראה 09:50, איך קוראים את השעה?', 'haSa' + "'" + 'On hadigitAli mar' + "'" + 'E teSa.xamiSIm, Eyx kor' + "'" + 'Im Et haSa' + "'" + 'A?', 'חסרות 10 דקות עד עשר, עשר לעשר.',
         'עשר לעשר', ['תשע ועשר דקות', 'עשר ועשר דקות', 'תשע וחצי']),
        ('g_0610', 'איך מציג שעון דיגיטלי את השעה שש ועשר דקות?', 'Eyx macIg Sa' + "'" + 'On digitAli Et haSa' + "'" + 'A SES ve' + "'" + 'Eser dakOt?', '6 בשעות ו־10 בדקות: 06:10.',
         '06:10', ['06:30', '05:40', '07:20']),
        ('g_0235', 'השעון הדיגיטלי מראה 02:35, איך קוראים את השעה?', 'haSa' + "'" + 'On hadigitAli mar' + "'" + 'E Stayim.SloSimvexamES, Eyx kor' + "'" + 'Im Et haSa' + "'" + 'A?', '2 בשעות ו־35 בדקות, שתיים ושלושים וחמש דקות.',
         'שתיים ושלושים וחמש דקות', ['שתיים ועשרים וחמש דקות', 'שלוש ושלושים וחמש דקות', 'שתיים וחצי']),
        ('g_1145', 'השעון הדיגיטלי מראה 11:45, איך קוראים את השעה?', 'haSa' + "'" + 'On hadigitAli mar' + "'" + 'E axatesre.arbaimvexamES, Eyx kor' + "'" + 'Im Et haSa' + "'" + 'A?', 'חסרות 15 דקות לשתים עשרה, רבע לשתיים עשרה.',
         'רבע לשתיים עשרה', ['אחת עשרה ורבע', 'רבע לאחת עשרה', 'שתים עשרה ורבע']),
        ('g_0805', 'איך מציג שעון דיגיטלי את השעה שמונה וחמש דקות?', 'Eyx macIg Sa' + "'" + 'On digitAli Et haSa' + "'" + 'A SmOne vaxamES dakOt?', 'כותבים אפס לפני דקות חד־ספרתיות: 08:05.',
         '08:05', ['08:15', '08:45', '08:30']),
        ('g_0540', 'השעון הדיגיטלי מראה 05:40, איך קוראים את השעה?', 'haSa' + "'" + 'On hadigitAli mar' + "'" + 'E xameS.arbaIm, Eyx kor' + "'" + 'Im Et haSa' + "'" + 'A?', '5 בשעות ו־40 בדקות, חמש וארבעים דקות (עשרים לשש).',
         'חמש וארבעים דקות', ['חמש ועשרים דקות', 'ארבע וארבעים דקות', 'שש וארבעים דקות']),
        ('g_0155', 'השעון הדיגיטלי מראה 01:55, איך קוראים את השעה?', 'haSa' + "'" + 'On hadigitAli mar' + "'" + 'E axat.xamiSimvexamES, Eyx kor' + "'" + 'Im Et haSa' + "'" + 'A?', 'חסרות 5 דקות לשתיים, חמש לשתיים.',
         'חמש לשתיים', ['אחת וחמש דקות', 'שתיים וחמש דקות', 'חמש לאחת']),
    ]
    for grp, text, sound, clue, ans, others in dc_big:
        register(ans, others)
        add('digital_clock', '2', grp, 'digital_clock', text, sound, clue, ans, others)

    dc_teen = [
        ('t_1630', 'השעון בפורמט עשרים וארבע שעות מראה 16:30, מה השעה בשעון שתים עשרה שעות?', 'haSa' + "'" + 'On beformAt esrIm ve' + "'" + 'arbA Sa' + "'" + 'Ot mar' + "'" + 'E SeSesre.SloSIm, mA haSa' + "'" + 'A beSa' + "'" + 'On StEym esrE Sa' + "'" + 'Ot?', '16 פחות 12 = 4, ולכן 16:30 היא ארבע וחצי אחר הצהריים.',
         'ארבע וחצי אחר הצהריים', ['שש וחצי בערב', 'ארבע וחצי לפנות בוקר', 'שבע וחצי בערב']),
        ('t_2145', 'השעון מראה 21:45, מה השעה במילים כולל חלק היום?', 'haSa' + "'" + 'On mar' + "'" + 'E esrimveaxat.arbaimvexamES, mA haSa' + "'" + 'A bemilIm kolEl xElek hayOm?', '21 פחות 12 = 9 בלילה, ו־45 דקות הן רבע לעשר בלילה.',
         'רבע לעשר בלילה', ['רבע לתשע בלילה', 'רבע לאחת עשרה בלילה', 'תשע ורבע בבוקר']),
        ('t_0015', 'השעון בפורמט עשרים וארבע שעות מראה 00:15, מתי זה ביום?', 'haSa' + "'" + 'On beformAt esrIm ve' + "'" + 'arbA Sa' + "'" + 'Ot mar' + "'" + 'E efes.xameSEsre, matAy zE bayOm?', '00 מציין חצות הלילה, 00:15 היא שתים עשרה ורבע בלילה.',
         'שתים עשרה ורבע בלילה', ['שתים עשרה ורבע בצהריים', 'רבע לחצות הלילה', 'אחת ורבע בצהריים']),
        ('t_1200', 'מה מציינת השעה 12:00 בפורמט עשרים וארבע שעות?', 'mA mecayEnet haSa' + "'" + 'A SteymEsre beformAt esrIm ve' + "'" + 'arbA Sa' + "'" + 'Ot?', 'בפורמט 24 שעות, 12:00 היא צהריים ואילו 00:00 היא חצות הלילה.',
         'שתים עשרה בצהריים', ['חצות הלילה', 'שתיים בצהריים', 'עשר בבוקר']),
        ('t_1320', 'השעון מראה 13:20, מה השעה בשעון שתים עשרה שעות?', 'haSa' + "'" + 'On mar' + "'" + 'E SloSesre.esrIm, mA haSa' + "'" + 'A beSa' + "'" + 'On StEym esrE Sa' + "'" + 'Ot?', '13 פחות 12 = 1 בצהריים, אחת ועשרים בצהריים.',
         'אחת ועשרים בצהריים', ['שלוש ועשרים אחר הצהריים', 'אחת ועשרים בלילה', 'שתיים ועשרים בצהריים']),
        ('t_to_1900', 'איך כותבים את השעה שבע בערב בשעון עשרים וארבע שעות?', 'Eyx kotvIm Et haSa' + "'" + 'A SEva ba' + "'" + 'Erev beSa' + "'" + 'On esrIm ve' + "'" + 'arbA Sa' + "'" + 'Ot?', '7 ועוד 12 = 19, ולכן 19:00.',
         '19:00', ['07:00', '17:30', '21:00']),
        ('t_2350', 'השעון מראה 23:50, איזו שעה זו במילים?', 'haSa' + "'" + 'On mar' + "'" + 'E esrimveSaloS.xamiSIm, Eyzo Sa' + "'" + 'A zO bemilIm?', '23 היא אחת עשרה בלילה, חסרות 10 דקות לחצות הלילה.',
         'עשר לחצות הלילה', ['עשר לאחת עשרה בלילה', 'שלוש וחמישים אחר הצהריים', 'עשר וחמישים בבוקר']),
        ('t_0715', 'השעון בפורמט עשרים וארבע שעות מראה 07:15, מה חלק היום?', 'haSa' + "'" + 'On beformAt esrIm ve' + "'" + 'arbA Sa' + "'" + 'Ot mar' + "'" + 'E Seva.verEva, mA xElek hayOm?', 'שעות 06–11 הן שעות הבוקר, שבע ורבע בבוקר.',
         'שבע ורבע בבוקר', ['שבע ורבע בערב', 'חמש ורבע בבוקר', 'תשע ורבע בערב']),
        ('t_to_2030', 'איך כותבים את השעה שמונה וחצי בערב בשעון עשרים וארבע שעות?', 'Eyx kotvIm Et haSa' + "'" + 'A SmOne vaxEci ba' + "'" + 'Erev beSa' + "'" + 'On esrIm ve' + "'" + 'arbA Sa' + "'" + 'Ot?', '8 ועוד 12 = 20, ולכן 20:30.',
         '20:30', ['08:30', '18:30', '21:45']),
        ('t_1540', 'השעון מראה 15:40, מה השעה בשעון שתים עשרה שעות?', 'haSa' + "'" + 'On mar' + "'" + 'E xameSesre.arbaIm, mA haSa' + "'" + 'A beSa' + "'" + 'On StEym esrE Sa' + "'" + 'Ot?', '15 פחות 12 = 3 אחר הצהריים, שלוש וארבעים אחר הצהריים.',
         'שלוש וארבעים אחר הצהריים', ['חמש וארבעים אחר הצהריים', 'שלוש וארבעים לפנות בוקר', 'ארבע וארבעים אחר הצהריים']),
    ]
    for grp, text, sound, clue, ans, others in dc_teen:
        register(ans, others)
        add('digital_clock', '3', grp, 'digital_clock', text, sound, clue, ans, others)

    # 2. DIGITAL_DURATION (#59), משך זמן · דיגיטלי (טווחי זמן ולוח זמנים)
    dd_little = [
        ('l_oven_4_1h', 'עוגה נכנסה לתנור בשעה 04:00 למשך שעה אחת. מתי תהיה מוכנה?', 'ugA nixnesA latanUr baSa' + "'" + 'A Arba lemESex Sa' + "'" + 'A axAt. matAy tihyE muxanA?', '04:00 ועוד שעה אחת = 05:00.',
         '05:00', ['04:30', '06:00']),
        ('l_class_330_half', 'חוג ציור התחיל בשעה 03:30 ונמשך חצי שעה. מתי הסתיים?', 'xUg ciyUr hitxIl baSa' + "'" + 'A SaloS.vaxEci venimSAx xacI Sa' + "'" + 'A. matAy histayEm?', '03:30 ועוד 30 דקות = 04:00.',
         '04:00', ['04:30', '03:00']),
        ('l_trip_9_2h', 'יצאנו לטיול בשעה 09:00 למשך שעתיים. מתי חזרנו?', 'yacAnu letiyUl baSa' + "'" + 'A tESa lemESex Sa' + "'" + 'atAyim. matAy xazArnu?', '09:00 ועוד שעתיים = 11:00.',
         '11:00', ['10:00', '12:00']),
        ('l_span_3_5', 'שיחקנו בגינה משעה 03:00 עד שעה 05:00. כמה זמן עבר?', 'sixAknu baginA miSa' + "'" + 'A SalOS Ad Sa' + "'" + 'A xamES. kAma zmAn avAr?', 'מ־3 עד 5 עוברות שעתיים.',
         'שעתיים', ['שעה אחת', 'שלוש שעות']),
        ('l_span_6_630', 'קראנו ספר משעה 06:00 עד שעה 06:30. כמה זמן עבר?', 'karAnu sEfer miSa' + "'" + 'A SES Ad Sa' + "'" + 'A SeS.vaxEci. kAma zmAn avAr?', 'מ־06:00 עד 06:30 עוברות 30 דקות, חצי שעה.',
         'חצי שעה', ['שעה אחת', 'שעתיים']),
        ('l_end_7_half', 'שיעור שחייה התחיל בשעה 07:00 ונמשך חצי שעה. מתי הסתיים?', 'Si' + "'" + 'Ur sxiyA hitxIl baSa' + "'" + 'A SEva venimSAx xacI Sa' + "'" + 'A. matAy histayEm?', '07:00 ועוד חצי שעה = 07:30.',
         '07:30', ['08:00', '06:30']),
        ('l_span_830_10', 'למדנו בבית הספר משעה 08:30 עד שעה 10:00. כמה זמן עבר?', 'lamAdnu bevEyt hasEfer miSa' + "'" + 'A Smone.vaxEci Ad Sa' + "'" + 'A Eser. kAma zmAn avAr?', 'חצי שעה עד 09:00 ועוד שעה עד 10:00, שעה וחצי.',
         'שעה וחצי', ['שעה אחת', 'שעתיים']),
        ('l_end_530_1h', 'הכנת שיעורים התחילה בשעה 05:30 ונמשכה שעה אחת. מתי הסתיימה?', 'haxanAt Si' + "'" + 'urIm hitxIla baSa' + "'" + 'A xameS.vaxEci venimSexA Sa' + "'" + 'A axAt. matAy histaymA?', '05:30 ועוד שעה = 06:30.',
         '06:30', ['06:00', '07:30']),
        ('l_span_2_5', 'הטיול נמשך משעה 02:00 עד שעה 05:00. כמה שעות עברו?', 'hatiyUl nimSAx miSa' + "'" + 'A StAyim Ad Sa' + "'" + 'A xamES. kAma Sa' + "'" + 'Ot avrU?', '5 פחות 2 = 3 שעות.',
         'שלוש שעות', ['שעתיים', 'ארבע שעות']),
        ('l_end_10_1h30', 'האפייה התחילה בשעה 10:00 ונמשכה שעה וחצי. מתי הסתיימה?', 'ha' + "'" + 'afiyA hitxIla baSa' + "'" + 'A Eser venimSexA Sa' + "'" + 'A vaxEci. matAy histaymA?', '10:00 ועוד שעה וחצי = 11:30.',
         '11:30', ['11:00', '12:00']),
    ]
    for grp, text, sound, clue, ans, others in dd_little:
        register(ans, others)
        add('digital_duration', '1', grp, 'digital_duration', text, sound, clue, ans, others)

    dd_big = [
        ('g_345_plus_30', 'יצאנו לדרך בשעה 03:45 ונסענו חצי שעה. מתי הגענו?', 'yacAnu ladErex baSa' + "'" + 'A SaloS.arbaimvexamES venasAnu xacI Sa' + "'" + 'A. matAy higAnu?', '15 דקות עד 04:00 ועוד 15 דקות = 04:15.',
         '04:15', ['04:30', '04:00', '03:15']),
        ('g_candles_back', 'הדלקת נרות בשעה 05:30 וצריך ארבעים וחמש דקות הכנה. מתי מתחילים?', 'hadlakAt nerOt baSa' + "'" + 'A xameS.vaxEci vecarIx arba' + "'" + 'Im vaxamES dakOt haxanA. matAy matxilIm?', '30 דקות אחורה ל־05:00 ועוד 15 דקות אחורה = 04:45.',
         '04:45', ['05:00', '04:30', '04:15']),
        ('g_span_415_500', 'תרגיל החשבון נמשך משעה 04:15 עד שעה 05:00. כמה דקות עברו?', 'targIl haxeSbOn nimSAx miSa' + "'" + 'A arba.verEva Ad Sa' + "'" + 'A xamES. kAma dakOt avrU?', '60 פחות 15 = 45 דקות.',
         'ארבעים וחמש דקות', ['שלושים דקות', 'חמישים וחמש דקות', 'חמש עשרה דקות']),
        ('g_back_1015_45', 'השיעור הסתיים בשעה 10:15 ונמשך ארבעים וחמש דקות. מתי התחיל?', 'haSi' + "'" + 'Ur histayEm baSa' + "'" + 'A eser.verEva venimSAx arba' + "'" + 'Im vaxamES dakOt. matAy hitxIl?', '15 דקות אחורה ל־10:00 ועוד 30 דקות אחורה = 09:30.',
         '09:30', ['09:45', '09:15', '10:00']),
        ('g_bus_750_25', 'האוטובוס יצא בשעה 07:50 ונסע עשרים וחמש דקות. מתי הגיע?', 'ha' + "'" + 'otobUs yacA baSa' + "'" + 'A Seva.xamiSIm venasA esrIm vaxamES dakOt. matAy higI' + "'" + 'a?', '10 דקות עד 08:00 ועוד 15 דקות = 08:15.',
         '08:15', ['08:05', '08:30', '08:45']),
        ('g_span_645_730', 'האימון נמשך משעה 06:45 עד שעה 07:30. כמה דקות עברו?', 'ha' + "'" + 'imUn nimSAx miSa' + "'" + 'A SeS.arbaimvexamES Ad Sa' + "'" + 'A Seva.vaxEci. kAma dakOt avrU?', '15 דקות עד 07:00 ועוד 30 דקות = 45 דקות.',
         'ארבעים וחמש דקות', ['שלושים דקות', 'ארבעים דקות', 'שעה אחת']),
        ('g_oven_815_1h15', 'הלחם נכנס לתנור בשעה 08:15 למשך שעה ורבע. מתי יוצא?', 'halExem nixnAs latanUr baSa' + "'" + 'A Smone.verEva lemESex Sa' + "'" + 'A verEva. matAy yocE?', '08:15 ועוד שעה = 09:15, ועוד 15 דקות = 09:30.',
         '09:30', ['09:15', '09:45', '10:30']),
        ('g_back_900_15', 'הרכבת יוצאת בשעה 09:00 וצריך להגיע רבע שעה קודם. מתי מגיעים?', 'harakEvet yocEt baSa' + "'" + 'A tESa vecarIx lehagI' + "'" + 'a rEva Sa' + "'" + 'A kOdem. matAy magi' + "'" + 'Im?', '09:00 פחות 15 דקות = 08:45.',
         '08:45', ['08:30', '09:15', '08:15']),
        ('g_span_1030_1145', 'ההצגה נמשכה משעה 10:30 עד שעה 11:45. כמה זמן נמשכה?', 'hahacagA nimSexA miSa' + "'" + 'A eser.vaxEci Ad Sa' + "'" + 'A axatesre.arbaimvexamES. kAma zmAn nimSexA?', 'שעה אחת עד 11:30 ועוד 15 דקות = שעה ורבע.',
         'שעה ורבע', ['שעה וחצי', 'ארבעים וחמש דקות', 'שעה ועשרים דקות']),
        ('g_end_1145_30', 'הסרט התחיל בשעה 11:45 ונמשך חצי שעה. מתי הסתיים?', 'hasEret hitxIl baSa' + "'" + 'A axatesre.arbaimvexamES venimSAx xacI Sa' + "'" + 'A. matAy histayEm?', '15 דקות עד 12:00 ועוד 15 דקות = 12:15.',
         '12:15', ['12:00', '12:35', '11:30']),
    ]
    for grp, text, sound, clue, ans, others in dd_big:
        register(ans, others)
        add('digital_duration', '2', grp, 'digital_duration', text, sound, clue, ans, others)

    dd_teen = [
        ('t_midnight_cross', 'הרכבת יצאה בשעה 23:40 ונסעה שלושים וחמש דקות. מתי הגיעה?', 'harakEvet yac' + "'" + 'A baSa' + "'" + 'A esrimveSaloS.arbaIm venas' + "'" + 'A SloSIm vaxamES dakOt. matAy higI' + "'" + 'a?', '20 דקות עד חצות 00:00 ועוד 15 דקות = 00:15.',
         '00:15', ['00:45', '23:50', '12:15']),
        ('t_two_steps_1510', 'יצאנו בשעה 15:10, הלכנו עשרים וחמש דקות והיינו בחנות שלושים וחמש דקות. מתי סיימנו?', 'yacAnu baSa' + "'" + 'A xameSesre.Eser, halAxnu esrIm vaxamES dakOt vehayInu baxanUt SloSIm vaxamES dakOt. matAy siyAmnu?', '25 + 35 = 60 דקות בדיוק (שעה אחת): 15:10 + שעה = 16:10.',
         '16:10', ['16:30', '15:40', '17:10']),
        ('t_bus_wait_1620', 'לפי לוח הזמנים האוטובוס הבא יוצא בשעה 16:20, ועכשיו 15:55. כמה דקות מחכים?', 'lefI lU' + "'" + 'ax hazmanIm ha' + "'" + 'otobUs habA yocE baSa' + "'" + 'A SeSesre.esrIm, ve' + "'" + 'axSAv xameSesre.xamiSimvexamES. kAma dakOt mexakIm?', '5 דקות עד 16:00 ועוד 20 דקות = 25 דקות.',
         'עשרים וחמש דקות', ['שלושים וחמש דקות', 'חמש עשרה דקות', 'עשרים דקות']),
        ('t_noon_cross', 'הסיור התחיל בשעה 11:45 ונמשך חמישים דקות. מתי הסתיים?', 'hasiyUr hitxIl baSa' + "'" + 'A axatesre.arbaimvexamES venimSAx xamiSIm dakOt. matAy histayEm?', '15 דקות עד 12:00 ועוד 35 דקות = 12:35.',
         '12:35', ['12:15', '13:20', '12:00']),
        ('t_train_back_1805', 'הרכבת מגיעה בשעה 18:05 והנסיעה נמשכת שעה ועשרים דקות. מתי יצאה מהתחנה?', 'harakEvet magi' + "'" + 'A baSa' + "'" + 'A Smoneesre.xamES vehanesi' + "'" + 'A nimSExet Sa' + "'" + 'A ve' + "'" + 'esrIm dakOt. matAy yac' + "'" + 'A mehataxanA?', 'שעה אחורה ל־17:05 ועוד 20 דקות אחורה = 16:45.',
         '16:45', ['16:30', '17:10', '16:10']),
        ('t_back_midnight', 'טיסה נחתה בשעה 00:20 אחרי טיסה קצרה של ארבעים וחמש דקות. מתי המריאה?', 'tisA naxatA baSa' + "'" + 'A efes.esrIm axarEy tisA kcarA Sel arba' + "'" + 'Im vaxamES dakOt. matAy himrI' + "'" + 'a?', '20 דקות אחורה לחצות 00:00 ועוד 25 דקות אחורה = 23:35.',
         '23:35', ['23:50', '00:45', '22:45']),
        ('t_two_steps_0820', 'שיעור התחיל בשעה 08:20 ונמשך ארבעים וחמש דקות, ואחריו הפסקה של חמש עשרה דקות. מתי מתחיל השיעור הבא?', 'Si' + "'" + 'Ur hitxIl baSa' + "'" + 'A Smone.esrIm venimSAx arba' + "'" + 'Im vaxamES dakOt, ve' + "'" + 'axarAv hafsakA Sel xamES esrE dakOt. matAy matxIl haSi' + "'" + 'Ur habA?', '45 + 15 = 60 דקות: 08:20 + שעה = 09:20.',
         '09:20', ['09:30', '09:45', '09:00']),
        ('t_span_1725_1905', 'האירוע נמשך משעה 17:25 עד שעה 19:05. מהו משך האירוע?', 'ha' + "'" + 'erU' + "'" + 'a nimSAx miSa' + "'" + 'A Svaesre.esrimvexamES Ad Sa' + "'" + 'A tSaesre.xamES. mAhu mESex ha' + "'" + 'erU' + "'" + 'a?', 'שעה עד 18:25, עוד 35 דקות עד 19:00 ועוד 5 דקות = שעה ו־40 דקות.',
         'שעה וארבעים דקות', ['שעה ועשרים דקות', 'שעתיים', 'שעה וחצי']),
        ('t_timetable_gap', 'בלוח התחנה קו שתים עשרה יוצא בשעה 14:40 ובשעה 15:15. מהו המרווח בין שני האוטובוסים?', 'belU' + "'" + 'ax hataxanA kAv StEym esrE yocE baSa' + "'" + 'A arbaesre.arbaIm uvaSa' + "'" + 'A xameSesre.xameSEsre. mAhu hamirvAx bEyn SnEy ha' + "'" + 'otobusIm?', '20 דקות עד 15:00 ועוד 15 דקות = 35 דקות.',
         'שלושים וחמש דקות', ['עשרים וחמש דקות', 'ארבעים וחמש דקות', 'עשרים דקות']),
        ('t_two_steps_1810', 'התחלנו לבשל בשעה 18:10: עשרים וחמש דקות הכנה ועוד ארבעים דקות בישול. מתי האוכל מוכן?', 'hitxAlnu levaSEl baSa' + "'" + 'A Smoneesre.Eser: esrIm vaxamES dakOt haxanA ve' + "'" + 'Od arba' + "'" + 'Im dakOt biSUl. matAy ha' + "'" + 'Oxel muxAn?', '25 + 40 = 65 דקות (שעה ו־5 דקות): 18:10 + 1:05 = 19:15.',
         '19:15', ['19:00', '18:30', '20:30']),
    ]
    for grp, text, sound, clue, ans, others in dd_teen:
        register(ans, others)
        add('digital_duration', '3', grp, 'digital_duration', text, sound, clue, ans, others)

    # 3. ANALOG_DURATION (#60), משך זמן · מחוגים (אנלוגי)
    ad_little = [
        ('l_hour_4_to_5', 'מחוג השעות מצביע על ארבע ומחוג הדקות על שתים עשרה. לאן יגיע מחוג השעות בעוד שעה שלמה?', 'mexOg haSa' + "'" + 'Ot macbI' + "'" + 'a al Arba umexOg hadakOt al StEym esrE. le' + "'" + 'An yagI' + "'" + 'a mexOg haSa' + "'" + 'Ot be' + "'" + 'Od Sa' + "'" + 'A SlemA?', 'בשעה שלמה מחוג השעות מתקדם ספרה אחת קדימה, מ־4 אל 5.',
         'לספרה חמש', ['לספרה שש', 'לספרה שלוש']),
        ('l_min_12_to_6', 'מחוג הדקות עבר מהספרה שתים עשרה למעלה עד לספרה שש למטה. כמה זמן עבר?', 'mexOg hadakOt avAr mehasifrA StEym esrE lemAla Ad lasifrA SES lemAta. kAma zmAn avAr?', 'חצי סיבוב על לוח השעון הוא חצי שעה (30 דקות).',
         'חצי שעה', ['שעה אחת', 'שעתיים']),
        ('l_full_turn', 'מחוג הדקות התחיל בשתים עשרה ועשה סיבוב מלא חזרה לשתים עשרה. כמה זמן עבר?', 'mexOg hadakOt hitxIl biStEym esrE ve' + "'" + 'asA sivUv malE xazarA liStEym esrE. kAma zmAn avAr?', 'סיבוב שלם של מחוג הדקות הוא שעה אחת שלמה.',
         'שעה אחת', ['חצי שעה', 'שעתיים']),
        ('l_3_plus_2h', 'שעון המחוגים מראה שלוש בדיוק. מה יראה השעון כעבור שעתיים?', 'Sa' + "'" + 'On hamexogIm mar' + "'" + 'E SalOS bediyUk. mA yir' + "'" + 'E haSa' + "'" + 'On ka' + "'" + 'avOr Sa' + "'" + 'atAyim?', '3 ועוד 2 = חמש בדיוק.',
         'חמש בדיוק', ['ארבע בדיוק', 'שש בדיוק']),
        ('l_6_to_9', 'מחוג השעות התקדם מהספרה שש עד לספרה תשע. כמה שעות עברו?', 'mexOg haSa' + "'" + 'Ot hitkadEm mehasifrA SES Ad lasifrA tESa. kAma Sa' + "'" + 'Ot avrU?', '9 פחות 6 = 3 שעות.',
         'שלוש שעות', ['שעתיים', 'ארבע שעות']),
        ('l_half_from_6', 'מחוג הדקות נמצא על שש למטה. היכן יהיה בעוד חצי שעה?', 'mexOg hadakOt nimcA al SES lemAta. heyxAn yihyE be' + "'" + 'Od xacI Sa' + "'" + 'A?', 'עוד חצי סיבוב מביא את מחוג הדקות אל הספרה 12 למעלה.',
         'לספרה שתיים עשרה', ['לספרה שלוש', 'לספרה תשע']),
        ('l_8_plus_half', 'שעון המחוגים מראה שמונה בדיוק. מה יראה בעוד חצי שעה?', 'Sa' + "'" + 'On hamexogIm mar' + "'" + 'E SmOne bediyUk. mA yir' + "'" + 'E be' + "'" + 'Od xacI Sa' + "'" + 'A?', 'מחוג הדקות יזוז ל־6, שמונה וחצי.',
         'שמונה וחצי', ['תשע בדיוק', 'שבע וחצי']),
        ('l_11_plus_1h', 'שעון המחוגים מראה אחת עשרה בדיוק. מה יראה בעוד שעה אחת?', 'Sa' + "'" + 'On hamexogIm mar' + "'" + 'E axAt esrE bediyUk. mA yir' + "'" + 'E be' + "'" + 'Od Sa' + "'" + 'A axAt?', '11 ועוד 1 = שתים עשרה בדיוק.',
         'שתים עשרה בדיוק', ['עשר בדיוק', 'שתיים בדיוק']),
        ('l_2_to_4', 'שעון ראשון מראה שתיים בדיוק ושעון שני מראה ארבע בדיוק. כמה שעות עברו?', 'Sa' + "'" + 'On riSOn mar' + "'" + 'E StAyim bediyUk veSa' + "'" + 'On SenI mar' + "'" + 'E Arba bediyUk. kAma Sa' + "'" + 'Ot avrU?', 'מ־2 עד 4 עוברות שעתיים.',
         'שעתיים', ['שעה אחת', 'שלוש שעות']),
        ('l_7_plus_1h', 'שעון המחוגים מראה שבע בדיוק. לאיזו ספרה יגיע מחוג השעות בעוד שעה?', 'Sa' + "'" + 'On hamexogIm mar' + "'" + 'E SEva bediyUk. le' + "'" + 'Eyzo sifrA yagI' + "'" + 'a mexOg haSa' + "'" + 'Ot be' + "'" + 'Od Sa' + "'" + 'A?', '7 ועוד 1 = הספרה שמונה.',
         'לספרה שמונה', ['לספרה שש', 'לספרה תשע']),
    ]
    for grp, text, sound, clue, ans, others in ad_little:
        register(ans, others)
        add('analog_duration', '1', grp, 'analog_duration', text, sound, clue, ans, others)

    ad_big = [
        ('g_quarter_slice', 'על לוח השעון נצבעה פרוסת זמן מהספרה שתים עשרה עד לספרה שלוש. איזה חלק זה וכמה דקות?', 'al lU' + "'" + 'ax haSa' + "'" + 'On nicbe' + "'" + 'A prusAt zmAn mehasifrA StEym esrE Ad lasifrA SalOS. Eyze xElek zE vexAma dakOt?', 'מ־12 עד 3 זה רבע עיגול, 15 דקות (רבע שעה).',
         'רבע עיגול, חמש עשרה דקות', ['חצי עיגול, שלושים דקות', 'שלושה רבעי עיגול, ארבעים וחמש דקות', 'סיבוב מלא, שישים דקות']),
        ('g_three_quarter_slice', 'מחוג הדקות הסתובב מהספרה שתים עשרה עד לספרה תשע. איזו פרוסת זמן זו?', 'mexOg hadakOt histovEv mehasifrA StEym esrE Ad lasifrA tESa. Eyzo prusAt zmAn zO?', 'מ־12 עד 9 הם שלושה רבעי עיגול, 45 דקות.',
         'שלושה רבעי עיגול, ארבעים וחמש דקות', ['רבע עיגול, חמש עשרה דקות', 'חצי עיגול, שלושים דקות', 'סיבוב מלא, שישים דקות']),
        ('g_min_3_to_9', 'מחוג הדקות זז מהספרה שלוש עד לספרה תשע. כמה דקות עברו?', 'mexOg hadakOt zAz mehasifrA SalOS Ad lasifrA tESa. kAma dakOt avrU?', 'מ־3 עד 9 זה חצי עיגול בדיוק (6 קפיצות של 5 דקות) = 30 דקות.',
         'שלושים דקות', ['חמש עשרה דקות', 'ארבעים וחמש דקות', 'עשרים דקות']),
        ('g_min_12_to_4', 'מחוג הדקות זז מהספרה שתים עשרה עד לספרה ארבע. כמה דקות עברו?', 'mexOg hadakOt zAz mehasifrA StEym esrE Ad lasifrA Arba. kAma dakOt avrU?', '4 קפיצות של 5 דקות = 20 דקות.',
         'עשרים דקות', ['חמש עשרה דקות', 'עשרים וחמש דקות', 'שלושים דקות']),
        ('g_analog_345_30', 'שעון המחוגים מראה רבע לארבע, ומחוג הדקות משלים חצי סיבוב קדימה. איזו שעה יראה?', 'Sa' + "'" + 'On hamexogIm mar' + "'" + 'E rEva le' + "'" + 'Arba, umexOg hadakOt maSlIm xacI sivUv kadIma. Eyzo Sa' + "'" + 'A yir' + "'" + 'E?', 'מרבע לארבע (3:45) + חצי סיבוב (30 דקות) → ארבע ורבע.',
         'ארבע ורבע', ['ארבע וחצי', 'רבע לחמש', 'שלוש ורבע']),
        ('g_analog_back_530', 'צריך להגיע בשעה חמש וחצי והדרך נמשכת שלושה רבעי שעה. מתי יוצאים?', 'carIx lehagI' + "'" + 'a baSa' + "'" + 'A xamES vaxEci vehadErex nimSExet SloSA riv' + "'" + 'Ey Sa' + "'" + 'A. matAy yoc' + "'" + 'Im?', '5:30 פחות 45 דקות = רבע לחמש (4:45).',
         'רבע לחמש', ['ארבע ורבע', 'חמש ורבע', 'ארבע וחצי']),
        ('g_min_2_to_8', 'מחוג הדקות זז מהספרה שתיים עד לספרה שמונה. כמה דקות עברו?', 'mexOg hadakOt zAz mehasifrA StAyim Ad lasifrA SmOne. kAma dakOt avrU?', '8 פחות 2 = 6 רווחים של 5 דקות = 30 דקות (חצי עיגול).',
         'שלושים דקות', ['עשרים וחמש דקות', 'שלושים וחמש דקות', 'עשרים דקות']),
        ('g_min_9_to_12', 'מחוג הדקות זז מהספרה תשע עד לספרה שתים עשרה. כמה דקות עברו?', 'mexOg hadakOt zAz mehasifrA tESa Ad lasifrA StEym esrE. kAma dakOt avrU?', 'מ־9 עד 12 זה רבע עיגול = 15 דקות.',
         'חמש עשרה דקות', ['שלושים דקות', 'ארבעים וחמש דקות', 'עשר דקות']),
        ('g_min_1_to_5', 'מחוג הדקות זז מהספרה אחת עד לספרה חמש. כמה דקות עברו?', 'mexOg hadakOt zAz mehasifrA axAt Ad lasifrA xamES. kAma dakOt avrU?', '5 פחות 1 = 4 קפיצות של 5 דקות = 20 דקות.',
         'עשרים דקות', ['עשרים וחמש דקות', 'חמש עשרה דקות', 'שלושים דקות']),
        ('g_hand_from_9_half', 'מחוג הדקות על הספרה תשע. לאיזו ספרה יגיע בעוד חצי שעה?', 'mexOg hadakOt al hasifrA tESa. le' + "'" + 'Eyzo sifrA yagI' + "'" + 'a be' + "'" + 'Od xacI Sa' + "'" + 'A?', 'חצי סיבוב ממול ל־9 מביא את המחוג אל הספרה 3.',
         'לספרה שלוש', ['לספרה שתיים עשרה', 'לספרה שש', 'לספרה שבע']),
    ]
    for grp, text, sound, clue, ans, others in ad_big:
        register(ans, others)
        add('analog_duration', '2', grp, 'analog_duration', text, sound, clue, ans, others)

    ad_teen = [
        ('t_235_plus_1h40', 'על שעון מחוגים ללא ספרות השעה היא שתיים ושלושים וחמש. מה תהיה השעה בעוד שעה וארבעים דקות?', 'al Sa' + "'" + 'On mexogIm lelO sfarOt haSa' + "'" + 'A hI StAyim uSloSIm vaxamES. mA tihyE haSa' + "'" + 'A be' + "'" + 'Od Sa' + "'" + 'A ve' + "'" + 'arba' + "'" + 'Im dakOt?', '2:35 + שעה = 3:35; ועוד 40 דקות (25 עד 4:00 + 15) = ארבע ורבע.',
         'השעה ארבע ורבע', ['השעה שלוש ורבע', 'השעה חמש ורבע', 'השעה ארבע וארבעים וחמש']),
        ('t_two_acts_925', 'התחלנו בתשע ועשרים וחמש: ארבעים דקות לימוד ואחריהן שלושים וחמש דקות יצירה. מה יראה שעון המחוגים?', 'hitxAlnu betESa ve' + "'" + 'esrIm vaxamES: arba' + "'" + 'Im dakOt limUd ve' + "'" + 'axareyhEn SloSIm vaxamES dakOt yecirA. mA yir' + "'" + 'E Sa' + "'" + 'On hamexogIm?', '40 + 35 = 75 דקות (שעה ורבע): 9:25 + 1:15 = עשר וארבעים.',
         'השעה עשר וארבעים', ['השעה עשר ועשרים', 'השעה אחת עשרה ועשר', 'השעה תשע וארבעים']),
        ('t_20min_fraction', 'פרוסת זמן של עשרים דקות על פני שעון המחוגים היא איזה חלק משעה שלמה?', 'prusAt zmAn Sel esrIm dakOt al pnEy Sa' + "'" + 'On hamexogIm hI Eyze xElek miSa' + "'" + 'A SlemA?', '20 מתוך 60 דקות = שליש שעה (120 מעלות על הלוח).',
         'שליש שעה', ['רבע שעה', 'חצי שעה', 'שעה אחת']),
        ('t_noon_to_6', 'בכמה מתקדם מחוג השעות על הלוח מהשעה שתים עשרה בצהריים עד שש בערב?', 'bexAma mitkadEm mexOg haSa' + "'" + 'Ot al halU' + "'" + 'ax mehaSa' + "'" + 'A StEym esrE bacahorAyim Ad SES ba' + "'" + 'Erev?', '6 שעות מתוך 12 שעות על הלוח הן בדיוק חצי סיבוב.',
         'חצי סיבוב, שש שעות', ['רבע סיבוב, שלוש שעות', 'סיבוב מלא, שתים עשרה שעות', 'שליש סיבוב, ארבע שעות']),
        ('t_min_7_to_2', 'על לוח ללא ספרות מחוג הדקות עבר משנתת שבע למטה שמאלה עד שנתת שתיים למעלה ימינה. כמה דקות עברו?', 'al lU' + "'" + 'ax lelO sfarOt mexOg hadakOt avAr miSnatAt SEva lemAta smOla Ad SnatAt StAyim lemAla yemIna. kAma dakOt avrU?', 'מ־7 עד 12 יש 25 דקות, ועוד 10 דקות עד 2 = 35 דקות.',
         'שלושים וחמש דקות', ['עשרים וחמש דקות', 'ארבעים וחמש דקות', 'שלושים דקות']),
        ('t_min_8_to_1', 'מחוג הדקות עבר מהשנתה של שמונה ועד השנתה של אחת בכיוון השעון. כמה דקות עברו?', 'mexOg hadakOt avAr mehaSnatA Sel SmOne ve' + "'" + 'Ad haSnatA Sel axAt bexivUn haSa' + "'" + 'On. kAma dakOt avrU?', 'מ־8 עד 12 יש 20 דקות ועוד 5 דקות עד 1 = 25 דקות.',
         'עשרים וחמש דקות', ['שלושים וחמש דקות', 'חמש עשרה דקות', 'עשרים דקות']),
        ('t_two_acts_520', 'השעה חמש ועשרים: חמישים דקות חזרה ועוד ארבעים דקות ארוחה. מה יראה שעון המחוגים בסיום?', 'haSa' + "'" + 'A xamES ve' + "'" + 'esrIm: xamiSIm dakOt xazarA ve' + "'" + 'Od arba' + "'" + 'Im dakOt aruxA. mA yir' + "'" + 'E Sa' + "'" + 'On hamexogIm besiyUm?', '50 + 40 = 90 דקות (שעה וחצי): 5:20 + 1:30 = שש וחמישים.',
         'השעה שש וחמישים', ['השעה שבע ועשר', 'השעה שש וחצי', 'השעה חמש וחמישים']),
        ('t_back_415_1h25', 'אירוע הסתיים בשעה ארבע ורבע ונמשך שעה ועשרים וחמש דקות. מה הראה שעון המחוגים בהתחלה?', 'erU' + "'" + 'a histayEm baSa' + "'" + 'A Arba verEva venimSAx Sa' + "'" + 'A ve' + "'" + 'esrIm vaxamES dakOt. mA her' + "'" + 'A Sa' + "'" + 'On hamexogIm bahatxalA?', '4:15 פחות שעה = 3:15; פחות 25 דקות = שתיים וחמישים (2:50).',
         'השעה שתיים וחמישים', ['השעה שלוש ועשר', 'השעה שלוש וחמישים', 'השעה אחת וחמישים']),
        ('t_min_5_to_11', 'מחוג הדקות עבר משנתת חמש עד שנתת אחת עשרה בכיוון השעון. כמה דקות עברו?', 'mexOg hadakOt avAr miSnatAt xamES Ad SnatAt axAt esrE bexivUn haSa' + "'" + 'On. kAma dakOt avrU?', '11 פחות 5 = 6 קפיצות של 5 דקות = 30 דקות (חצי עיגול).',
         'שלושים דקות', ['עשרים וחמש דקות', 'שלושים וחמש דקות', 'ארבעים דקות']),
        ('t_min_10_to_7', 'מחוג הדקות עבר משנתת עשר עד שנתת שבע בכיוון השעון. כמה דקות עברו?', 'mexOg hadakOt avAr miSnatAt Eser Ad SnatAt SEva bexivUn haSa' + "'" + 'On. kAma dakOt avrU?', 'מ־10 עד 12 יש 10 דקות ועוד 35 דקות עד 7 = 45 דקות (שלושה רבעי עיגול).',
         'ארבעים וחמש דקות', ['חמש עשרה דקות', 'שלושים וחמש דקות', 'חמישים דקות']),
    ]
    for grp, text, sound, clue, ans, others in ad_teen:
        register(ans, others)
        add('analog_duration', '3', grp, 'analog_duration', text, sound, clue, ans, others)


def measure_and_emotions(previews):
    choice_ipa = {
        # Length measure (#61)
        'אוטובוס': 'otobUs',
        'אופניים': 'ofanAyim',
        'נחש': 'naxAS',
        'נמלה': 'nemalA',
        'עיפרון חדש': 'iparOn xadAS',
        'מחק קטן': 'maxAk katAn',
        'ג׳ירפה': 'dZirAfa',
        'ארנב': 'arnAv',
        'סולם גבוה': 'sulAm gavO' + "'" + 'a',
        'שרפרף נמוך': 'Srafraf namUx',
        'חבל קפיצה': 'xEvel kficA',
        'שרוך נעל': 'srOx nA' + "'" + 'al',
        'נהר ארוך': 'nahAr arOx',
        'שלולית קטנה': 'SlulIt ktanA',
        'עץ גבוה': 'Ec gavO' + "'" + 'a',
        'פרח קטן': 'pErax katAn',
        'שלושה סנטימטרים': 'SloSA sentimEtrim',
        'ארבעה סנטימטרים': 'arba' + "'" + 'A sentimEtrim',
        'חמישה סנטימטרים': 'xamiSA sentimEtrim',
        'שישה סנטימטרים': 'SiSA sentimEtrim',
        'שבעה סנטימטרים': 'Siv' + "'" + 'A sentimEtrim',
        'שמונה סנטימטרים': 'SmonA sentimEtrim',
        'תשעה סנטימטרים': 'tiS' + "'" + 'A sentimEtrim',
        'עשרה סנטימטרים': 'asarA sentimEtrim',
        'שנים עשר סנטימטרים': 'SnEym asAr sentimEtrim',
        'חמישה עשר סנטימטרים': 'xamiSA asAr sentimEtrim',
        'ארבעה סנטימטרים וחצי': 'arba' + "'" + 'A sentimEtrim vaxEci',
        'חמישה סנטימטרים וחצי': 'xamiSA sentimEtrim vaxEci',
        'שישה סנטימטרים וחצי': 'SiSA sentimEtrim vaxEci',
        'שבעה סנטימטרים וחצי': 'Siv' + "'" + 'A sentimEtrim vaxEci',
        'שמונה סנטימטרים וחצי': 'SmonA sentimEtrim vaxEci',
        'תשעה סנטימטרים וחצי': 'tiS' + "'" + 'A sentimEtrim vaxEci',
        'שבעה סנטימטרים ושבעה מילימטרים': 'Siv' + "'" + 'A sentimEtrim veSiv' + "'" + 'A milimEtrim',
        'שמונה סנטימטרים ושבעה מילימטרים': 'SmonA sentimEtrim veSiv' + "'" + 'A milimEtrim',
        'שישה סנטימטרים ושבעה מילימטרים': 'SiSA sentimEtrim veSiv' + "'" + 'A milimEtrim',
        'אחד עשר סנטימטרים ושני מילימטרים': 'axAd asAr sentimEtrim uSnEy milimEtrim',
        'העיפרון ארוך יותר': 'ha' + "'" + 'iparOn arOx yotEr',
        'המחק ארוך יותר': 'hamaxAk arOx yotEr',
        'שניהם באותו אורך בדיוק': 'SneyhEm be' + "'" + 'otO Orex bediyUk',
        'ליישר את קצה החפץ בדיוק לספרה אפס': 'leyaSEr Et kcE haxEfec bediyUk lasifrA Efes',
        'להתחיל למדוד מהספרה אחת בלי לחסר': 'lehatxIl limdOd mehasifrA axAt blI lexasEr',
        'להניח את החפץ באמצע הסרגל בלי לבדוק': 'lehanI' + "'" + 'ax Et haxEfec be' + "'" + 'Emca hasargEl blI livdOk',
        'לקרוא את המספר הגדול ביותר על הסרגל': 'likrO Et hamispAr hagadOl beyotEr al hasargEl',
        'סרט מדידה גמיש': 'sEret medidA gamIS',
        'סרגל קצר מעץ': 'sargEl kacAr me' + "'" + 'Ec',
        'מאזני משקל': 'moznEy miSkAl',
        'כוס מדידה': 'kOs medidA',
        'עשרה מילימטרים': 'asarA milimEtrim',
        'חמישה מילימטרים': 'xamiSA milimEtrim',
        'מאה מילימטרים': 'me' + "'" + 'A milimEtrim',
        'אלף מילימטרים': 'Elef milimEtrim',
        'שבעים ושלושה מילימטרים': 'Siv' + "'" + 'Im uSloSA milimEtrim',
        'שבעה מילימטרים': 'Siv' + "'" + 'A milimEtrim',
        'שבע מאות ושלושים מילימטרים': 'SvA me' + "'" + 'Ot uSloSIm milimEtrim',
        'שלושים ושבעה מילימטרים': 'SloSIm veSiv' + "'" + 'A milimEtrim',
        'מאה סנטימטרים': 'me' + "'" + 'A sentimEtrim',
        'עשרה סנטימטרים בלבד': 'asarA sentimEtrim bilvAd',
        'אלף סנטימטרים': 'Elef sentimEtrim',
        'חמישים סנטימטרים': 'xamiSIm sentimEtrim',
        'מאתיים וחמישים סנטימטרים': 'matAyim vaxamiSIm sentimEtrim',
        'עשרים וחמישה סנטימטרים': 'esrIm vaxamiSA sentimEtrim',
        'אלפיים וחמש מאות סנטימטרים': 'alpAyim vexamES me' + "'" + 'Ot sentimEtrim',
        'מאתיים סנטימטרים': 'matAyim sentimEtrim',
        'קילומטר וחצי': 'kilomEter vaxEci',
        'חמישה עשר קילומטרים': 'xamiSA asAr kilomEtrim',
        'חצי קילומטר': 'xacI kilomEter',
        'שלושה קילומטרים': 'SloSA kilomEtrim',
        'כשני מטרים': 'kiSnEy mEtrim',
        'כשני סנטימטרים': 'kiSnEy sentimEtrim',
        'כעשרים מטרים': 'ke' + "'" + 'esrIm mEtrim',
        'כשני מילימטרים': 'kiSnEy milimEtrim',
        'כעשרים וחמישה סנטימטרים': 'ke' + "'" + 'esrIm vaxamiSA sentimEtrim',
        'כשני מטרים וחצי': 'kiSnEy mEtrim vaxEci',
        'כחמישה מילימטרים': 'kexamiSA milimEtrim',
        'כשלושה סנטימטרים': 'kiSloSA sentimEtrim',
        'מאה וחמישים סנטימטרים': 'me' + "'" + 'A vaxamiSIm sentimEtrim',
        'שני סנטימטרים': 'SnEy sentimEtrim',
        # Kitchen measure (#62)
        'כוס מלאה עד הסוף': 'kOs mle' + "'" + 'A Ad hasOf',
        'כוס ריקה לגמרי': 'kOs rekA legamrEy',
        'חצי כוס': 'xacI kOs',
        'קנקן מלא': 'kankAn malE',
        'כפית אחת': 'kapIt axAt',
        'בכוס המלאה': 'bakOs hamele' + "'" + 'A',
        'בכוס הכמעט ריקה': 'bakOs hakim' + "'" + 'At rekA',
        'כוס שלמה': 'kOs SlemA',
        'רבע כוס': 'rEva kOs',
        'שלושת רבעי כוס': 'SlOSet riv' + "'" + 'Ey kOs',
        'שתי כוסות': 'StEy kosOt',
        'שלוש כוסות': 'SalOS kosOt',
        'ארבע כוסות': 'arbA kosOt',
        'כוס אחת שלמה': 'kOs axAt SlemA',
        'שלוש כפות סוכר': 'SalOS kapOt sukAr',
        'שתי כפות סוכר': 'StEy kapOt sukAr',
        'חמש כפות סוכר': 'xamES kapOt sukAr',
        'כוס וחצי': 'kOs vaxEci',
        'מאה מיליליטר': 'me' + "'" + 'A mililIter',
        'מאתיים מיליליטר': 'matAyim mililIter',
        'מאתיים וחמישים מיליליטר': 'matAyim vaxamiSIm mililIter',
        'שלוש מאות מיליליטר': 'SlOS me' + "'" + 'Ot mililIter',
        'חמש מאות מיליליטר': 'xamES me' + "'" + 'Ot mililIter',
        'שבע מאות וחמישים מיליליטר': 'SvA me' + "'" + 'Ot vaxamiSIm mililIter',
        'ליטר אחד, אלף מיליליטר': 'lIter exAd, Elef mililIter',
        'שני ליטרים': 'SnEy lItrim',
        'מאה גרם': 'me' + "'" + 'A grAm',
        'מאה וחמישים גרם': 'me' + "'" + 'A vaxamiSIm grAm',
        'מאתיים גרם': 'matAyim grAm',
        'מאתיים וחמישים גרם': 'matAyim vaxamiSIm grAm',
        'שלוש מאות וחמישים גרם': 'SlOS me' + "'" + 'Ot vaxamiSIm grAm',
        'חמש מאות גרם': 'xamES me' + "'" + 'Ot grAm',
        'שבע מאות גרם': 'SvA me' + "'" + 'Ot grAm',
        'קילוגרם אחד, אלף גרם': 'kilogrAm exAd, Elef grAm',
        'חמש מאות ושלושים גרם': 'xamES me' + "'" + 'Ot uSloSIm grAm',
        'איפוס הקערה טרה': 'ipUs hake' + "'" + 'arA tAra',
        'כיבוי המשקל לגמרי': 'kibUy hamiSkAl legamrEy',
        'שפיכת הקמח בחוץ': 'SfixAt hakEmax baxUc',
        'הוספת קערה נוספת': 'hosafAt ke' + "'" + 'arA nosEfet',
        'שלושה רבעי ליטר': 'SloSA riv' + "'" + 'Ey lIter',
        'רבע ליטר': 'rEva lIter',
        'חצי ליטר': 'xacI lIter',
        'ליטר וחצי': 'lIter vaxEci',
        'רבע קילוגרם': 'rEva kilogrAm',
        'חצי קילוגרם': 'xacI kilogrAm',
        'שלושה רבעי קילוגרם': 'SloSA riv' + "'" + 'Ey kilogrAm',
        'שני קילוגרמים': 'SnEy kilogrAmim',
        'שש מאות גרם': 'SES me' + "'" + 'Ot grAm',
        'שבעים וחמישה גרם': 'Siv' + "'" + 'Im vaxamiSA grAm',
        'ארבע מאות וחמישים גרם': 'arbA me' + "'" + 'Ot vaxamiSIm grAm',
        'שמונה ביצים': 'SmonE beycIm',
        'שתי ביצים': 'StEy beycIm',
        'שש ביצים': 'SES beycIm',
        'ארבע ביצים': 'arbA beycIm',
        # Emotions (#102)
        'שמח': 'samE' + "'" + 'ax',
        'עצוב': 'acUv',
        'כועס': 'ko' + "'" + 'Es',
        'מופתע': 'muftA',
        'מפחד': 'mefaxEd',
        'מתבייש': 'mitbayES',
        'גאה': 'ge' + "'" + 'E',
        'מתרגש': 'mitragES',
        'עייף': 'ayEf',
        'משועמם': 'meSo' + "'" + 'amAm',
        'מאוכזב': 'me' + "'" + 'uxzAv',
        'מתוסכל': 'metuskAl',
        'אסיר תודה': 'asIr todA',
        'נבוך': 'navOx',
        'מודאג': 'mud' + "'" + 'Ag',
        'רגוע': 'ragU' + "'" + 'a',
        'מקנא': 'mekanE',
        'גבות מורמות, עיניים פקוחות לרווחה ופה פתוח בעיגול': 'gabOt muramOt, eynAyim pkuxOt lirvaxA vefE patU' + "'" + 'ax be' + "'" + 'igUl',
        'גבות מכווצות כלפי מטה ופה קפוץ בחוזקה': 'gabOt mexuvacOt klapEy mAta vefE kafUc bexozkA',
        'עיניים עצומות בחצי ופיהוק רחב': 'eynAyim acumOt bexacI ufihUk raxAv',
        'עיניים מאירות, לחיים מורמות וחיוך רחב': 'eynAyim me' + "'" + 'irOt, lexayAyim muramOt vexiyUx raxAv',
        'עיניים לחות מדמעות וזוויות פה נוטות למטה': 'eynAyim laxOt midma' + "'" + 'Ot vezaviyOt pE notOt lemAta',
        'גבות מקומטות ושיניים חשוקות': 'gabOt mekumAtot veSinAyim xaSukOt',
        'לגשת אליו, לשאול לשלומו ולקרוא לעזרה': 'lagESet elAv, liS' + "'" + 'Ol liSlomO velikrO le' + "'" + 'ezrA',
        'לצחוק עליו ולהמשיך לשחק לבד': 'licxOk alAv ulehamSIx lesaxEk levAd',
        'להתעלם ממנו ולהתרחק מיד': 'lehit' + "'" + 'alEm mimEnu ulehitrAxek miyAd',
        'לכעוס עליו כי נפל': 'lix' + "'" + 'Os alAv kI nafAl',
        'כל הכבוד, אני שמח בשבילך': 'kOl hakavOd, anI samE' + "'" + 'ax biSvilEx',
        'זה בכלל לא חשוב': 'zE bixlAl lO xaSUv',
        'אני לא רוצה לדבר איתך יותר': 'anI lO rocE ledabEr itAx yotEr',
        'בטח היה לך רק מזל': 'bEtax hayA lAx rAk mazAl',
        'להזמין אותו להצטרף למשחק יחד': 'lehazmIn otO lehictarEf lamisxAk yAxad',
        'להגיד לו שאין מקום לאף אחד': 'lehagId lO Se' + "'" + 'Eyn makOm le' + "'" + 'Af exAd',
        'להסתיר ממנו את הכדור': 'lehastIr mimEnu Et hakadUr',
        'לרוץ ממנו לצד השני של החצר': 'larUc mimEnu lacAd haSenI Sel haxacEr',
    }

    def register(ans, others):
        for c in (ans, *others):
            assert c in choice_ipa, f'Missing IPA for choice: {c}'
            previews[c] = choice_ipa[c]

    # 1. LENGTH_MEASURE (#61) — מדידת אורך בסרגל, שנתות והמרת יחידות
    lm_baby = [
        ('b_bus_bike', 'מי ארוך יותר, אוטובוס או אופניים?', 'mI arOx yotEr, otobUs O ofanAyim?', 'אוטובוס ארוך בהרבה מאופניים.',
         'אוטובוס', ['אופניים']),
        ('b_snake_ant', 'מי ארוך יותר, נחש או נמלה?', 'mI arOx yotEr, naxAS O nemalA?', 'נחש ארוך הרבה יותר מנמלה קטנטנה.',
         'נחש', ['נמלה']),
        ('b_pencil_eraser', 'מה ארוך יותר, עיפרון חדש או מחק קטן?', 'mA arOx yotEr, iparOn xadAS O maxAk katAn?', 'עיפרון חדש ארוך יותר ממחק קטן.',
         'עיפרון חדש', ['מחק קטן']),
        ('b_giraffe_rabbit', 'מי גבוהה יותר, ג׳ירפה או ארנב?', 'mI gvohA yotEr, dZirAfa O arnAv?', 'לג׳ירפה צוואר ארוך והיא גבוהה בהרבה מארנב.',
         'ג׳ירפה', ['ארנב']),
        ('b_ladder_stool', 'מה קצר ונמוך יותר, סולם גבוה או שרפרף נמוך?', 'mA kacAr venamUx yotEr, sulAm gavO' + "'" + 'a O Srafraf namUx?', 'שרפרף נמוך וקצר הרבה יותר מסולם.',
         'שרפרף נמוך', ['סולם גבוה']),
        ('b_rope_lace', 'מה ארוך יותר, חבל קפיצה או שרוך נעל?', 'mA arOx yotEr, xEvel kficA O srOx nA' + "'" + 'al?', 'חבל קפיצה ארוך יותר משרוך נעל.',
         'חבל קפיצה', ['שרוך נעל']),
        ('b_river_puddle', 'מה ארוך יותר, נהר ארוך או שלולית קטנה?', 'mA arOx yotEr, nahAr arOx O SlulIt ktanA?', 'נהר נמשך קילומטרים רבים וארוך בהרבה משלולית.',
         'נהר ארוך', ['שלולית קטנה']),
        ('b_tree_flower', 'מה קצר יותר, עץ גבוה או פרח קטן?', 'mA kacAr yotEr, Ec gavO' + "'" + 'a O pErax katAn?', 'פרח קטן קצר ונמוך הרבה יותר מעץ גבוה.',
         'פרח קטן', ['עץ גבוה']),
    ]
    for grp, text, sound, clue, ans, others in lm_baby:
        register(ans, others)
        add('length_measure', '0', grp, 'length_measure', text, sound, clue, ans, others)

    lm_little = [
        ('l_ribbon_6', 'סרט צבעוני מתחיל על הספרה אפס בסרגל ומסתיים בדיוק על הספרה שש. מה אורכו?', 'sEret civ' + "'" + 'onI matxIl al hasifrA Efes basargEl umistayEm bediyUk al hasifrA SES. mA orkO?', 'כשמתחילים ב־0, המספר בקצה הסרט הוא האורך: 6 ס״מ.',
         'שישה סנטימטרים', ['חמישה סנטימטרים', 'שבעה סנטימטרים']),
        ('l_crayon_8', 'צבע פסטל מיושר לאפס בסרגל ומגיע עד הספרה שמונה. מה אורכו?', 'cEva pastEl meyuSAr le' + "'" + 'Efes basargEl umagI' + "'" + 'a Ad hasifrA SmOne. mA orkO?', 'מ־0 עד 8 = 8 סנטימטרים.',
         'שמונה סנטימטרים', ['שבעה סנטימטרים', 'תשעה סנטימטרים']),
        ('l_eraser_4', 'מחק מונח על הסרגל מהספרה אפס ועד הספרה ארבע. מה אורכו?', 'maxAk munAx al hasargEl mehasifrA Efes ve' + "'" + 'Ad hasifrA Arba. mA orkO?', 'מ־0 עד 4 = 4 סנטימטרים.',
         'ארבעה סנטימטרים', ['שלושה סנטימטרים', 'חמישה סנטימטרים']),
        ('l_key_5', 'מפתח מונח מן האפס ועד הספרה חמש בסרגל. מה אורכו?', 'maftE' + "'" + 'ax munAx min ha' + "'" + 'Efes ve' + "'" + 'Ad hasifrA xamES basargEl. mA orkO?', 'מ־0 עד 5 = 5 סנטימטרים.',
         'חמישה סנטימטרים', ['ארבעה סנטימטרים', 'שישה סנטימטרים']),
        ('l_brush_12', 'מכחול מיושר לאפס ומגיע עד הספרה שתים עשרה בסרגל. מה אורכו?', 'mikxOl meyuSAr le' + "'" + 'Efes umagI' + "'" + 'a Ad hasifrA StEym esrE basargEl. mA orkO?', 'מ־0 עד 12 = 12 סנטימטרים.',
         'שנים עשר סנטימטרים', ['עשרה סנטימטרים', 'חמישה עשר סנטימטרים']),
        ('l_cut_10', 'רוצים לגזור סרט באורך עשרה סנטימטרים שמתחיל באפס. היכן נגזור?', 'rocIm ligzOr sEret be' + "'" + 'Orex asarA sentimEtrim SematxIl be' + "'" + 'Efes. heyxAn nigzOr?', 'מתחילים ב־0 וגוזרים בדיוק בקו של 10 סנטימטרים.',
         'עשרה סנטימטרים', ['שמונה סנטימטרים', 'שנים עשר סנטימטרים']),
        ('l_compare_8_3', 'עיפרון מודד שמונה סנטימטרים ומחק מודד שלושה סנטימטרים. מה ארוך יותר?', 'iparOn modEd SmonA sentimEtrim umaxAk modEd SloSA sentimEtrim. mA arOx yotEr?', '8 ס״מ גדול יותר מ־3 ס״מ.',
         'העיפרון ארוך יותר', ['המחק ארוך יותר', 'שניהם באותו אורך בדיוק']),
        ('l_comb_15', 'מסרק מיושר לאפס בסרגל ומגיע עד חמש עשרה. מה אורכו?', 'masrEk meyuSAr le' + "'" + 'Efes basargEl umagI' + "'" + 'a Ad xamES esrE. mA orkO?', 'מ־0 עד 15 = 15 סנטימטרים.',
         'חמישה עשר סנטימטרים', ['שנים עשר סנטימטרים', 'עשרה סנטימטרים']),
        ('l_clip_3', 'אטב משרדי מתחיל באפס ומסתיים בספרה שלוש בסרגל. מה אורכו?', 'atAv misradI matxIl be' + "'" + 'Efes umistayEm basifrA SalOS basargEl. mA orkO?', 'מ־0 עד 3 = 3 סנטימטרים.',
         'שלושה סנטימטרים', ['חמישה סנטימטרים', 'ארבעה סנטימטרים']),
        ('l_spoon_9', 'כפית מתחילה באפס ומגיעה עד תשע בסרגל. מה אורכה?', 'kapIt matxilA be' + "'" + 'Efes umagi' + "'" + 'A Ad tESa basargEl. mA orkA?', 'מ־0 עד 9 = 9 סנטימטרים.',
         'תשעה סנטימטרים', ['שמונה סנטימטרים', 'עשרה סנטימטרים']),
    ]
    for grp, text, sound, clue, ans, others in lm_little:
        register(ans, others)
        add('length_measure', '1', grp, 'length_measure', text, sound, clue, ans, others)

    lm_big = [
        ('g_align_zero', 'מה הדבר הראשון שצריך לעשות כשמודדים חפץ בעזרת סרגל?', 'mA hadavAr hariSOn SecarIx la' + "'" + 'asOt kSemodedIm xEfec be' + "'" + 'ezrAt sargEl?', 'מיישרים את קצה החפץ לקו האפס (ולא לקצה הפלסטיק או לספרה 1).',
         'ליישר את קצה החפץ בדיוק לספרה אפס', ['להתחיל למדוד מהספרה אחת בלי לחסר', 'להניח את החפץ באמצע הסרגל בלי לבדוק', 'לקרוא את המספר הגדול ביותר על הסרגל']),
        ('g_half_45', 'חפץ מתחיל באפס ומסתיים בדיוק באמצע הדרך בין ארבע לחמש בסרגל. מה אורכו?', 'xEfec matxIl be' + "'" + 'Efes umistayEm bediyUk be' + "'" + 'Emca hadErex bEyn Arba lexamES basargEl. mA orkO?', 'הקו שבאמצע בין 4 ל־5 הוא 4.5 סנטימטרים.',
         'ארבעה סנטימטרים וחצי', ['ארבעה סנטימטרים', 'חמישה סנטימטרים', 'חמישה סנטימטרים וחצי']),
        ('g_half_65', 'מחק מיושר לאפס ומסתיים בקו האמצע בין שש לשבע בסרגל. מה אורכו?', 'maxAk meyuSAr le' + "'" + 'Efes umistayEm bekAv ha' + "'" + 'Emca bEyn SES leSEva basargEl. mA orkO?', 'האמצע בין 6 ל־7 הוא 6.5 סנטימטרים.',
         'שישה סנטימטרים וחצי', ['שישה סנטימטרים', 'שבעה סנטימטרים', 'שבעה סנטימטרים וחצי']),
        ('g_diff_12_7', 'עט באורך שנים עשר סנטימטרים ועיפרון באורך שבעה סנטימטרים. בכמה ארוך העט מהעיפרון?', 'Et be' + "'" + 'Orex SnEym asAr sentimEtrim ve' + "'" + 'iparOn be' + "'" + 'Orex Siv' + "'" + 'A sentimEtrim. bexAma arOx ha' + "'" + 'Et meha' + "'" + 'iparOn?', '12 פחות 7 = 5 סנטימטרים.',
         'חמישה סנטימטרים', ['ארבעה סנטימטרים', 'שישה סנטימטרים', 'שבעה סנטימטרים']),
        ('g_diff_95_45', 'סרט אחד באורך תשעה סנטימטרים וחצי ושני באורך ארבעה סנטימטרים וחצי. מה ההפרש ביניהם?', 'sEret exAd be' + "'" + 'Orex tiS' + "'" + 'A sentimEtrim vaxEci veSenI be' + "'" + 'Orex arba' + "'" + 'A sentimEtrim vaxEci. mA hahefrES beyneyhEm?', '9.5 פחות 4.5 = 5 סנטימטרים.',
         'חמישה סנטימטרים', ['ארבעה סנטימטרים וחצי', 'שישה סנטימטרים', 'חמישה סנטימטרים וחצי']),
        ('g_start_at_1', 'ילד הניח מקל על הספרה אחת והמקל הסתיים בספרה שבע. מהו אורכו האמיתי של המקל?', 'yEled henI' + "'" + 'ax makEl al hasifrA axAt vehamakEl histayEm basifrA SEva. mAhu orkO ha' + "'" + 'amitI Sel hamakEl?', '7 פחות 1 = 6 סנטימטרים (ולא 7).',
         'שישה סנטימטרים', ['שבעה סנטימטרים', 'שמונה סנטימטרים', 'חמישה סנטימטרים']),
        ('g_half_85', 'שרוך מתחיל באפס ומגיע לקו האמצע בין שמונה לתשע. מה אורכו?', 'srOx matxIl be' + "'" + 'Efes umagI' + "'" + 'a lekAv ha' + "'" + 'Emca bEyn SmOne letESa. mA orkO?', 'האמצע בין 8 ל־9 הוא 8.5 סנטימטרים.',
         'שמונה סנטימטרים וחצי', ['שמונה סנטימטרים', 'תשעה סנטימטרים', 'שבעה סנטימטרים וחצי']),
        ('g_tool_waist', 'באיזה כלי מדידה נוח למדוד היקף של עץ עגול או היקף ראש?', 'be' + "'" + 'Eyze klI medidA nO' + "'" + 'ax limdOd hekEf Sel Ec agOl O hekEf rOS?', 'סרט מדידה גמיש מתכופף סביב צורות עגולות.',
         'סרט מדידה גמיש', ['סרגל קצר מעץ', 'מאזני משקל', 'כוס מדידה']),
        ('g_two_ribbons', 'חיברנו סרט של ארבעה סנטימטרים וחצי עם סרט של שלושה סנטימטרים. מה האורך הכולל?', 'xibArnu sEret Sel arba' + "'" + 'A sentimEtrim vaxEci Im sEret Sel SloSA sentimEtrim. mA ha' + "'" + 'Orex hakolEl?', '4.5 + 3 = 7.5 סנטימטרים.',
         'שבעה סנטימטרים וחצי', ['שישה סנטימטרים וחצי', 'שמונה סנטימטרים וחצי', 'שבעה סנטימטרים']),
        ('g_start_at_2', 'מפתח מונח על הסרגל מהספרה שתיים ועד הספרה עשר. מה אורכו?', 'maftE' + "'" + 'ax munAx al hasargEl mehasifrA StAyim ve' + "'" + 'Ad hasifrA Eser. mA orkO?', '10 פחות 2 = 8 סנטימטרים.',
         'שמונה סנטימטרים', ['עשרה סנטימטרים', 'שנים עשר סנטימטרים', 'שבעה סנטימטרים']),
    ]
    for grp, text, sound, clue, ans, others in lm_big:
        register(ans, others)
        add('length_measure', '2', grp, 'length_measure', text, sound, clue, ans, others)

    lm_teen = [
        ('t_cm_to_mm', 'כמה מילימטרים יש בדיוק בסנטימטר אחד?', 'kAma milimEtrim yES bediyUk besentimEter exAd?', '1 ס״מ = 10 מ״מ (עשר שנתות קטנות על הסרגל).',
         'עשרה מילימטרים', ['חמישה מילימטרים', 'מאה מילימטרים', 'אלף מילימטרים']),
        ('t_73mm', 'אורך חפץ הוא שבעה סנטימטרים ושלושה מילימטרים. כמה מילימטרים זה בסך הכול?', 'Orex xEfec hU Siv' + "'" + 'A sentimEtrim uSloSA milimEtrim. kAma milimEtrim zE besAx hakOl?', '7 כפול 10 ועוד 3 = 73 מילימטרים.',
         'שבעים ושלושה מילימטרים', ['שבעה מילימטרים', 'שבע מאות ושלושים מילימטרים', 'שלושים ושבעה מילימטרים']),
        ('t_m_to_cm', 'כמה סנטימטרים יש במטר אחד שלם?', 'kAma sentimEtrim yES bemEter exAd SalEm?', '1 מטר = 100 סנטימטרים.',
         'מאה סנטימטרים', ['עשרה סנטימטרים בלבד', 'אלף סנטימטרים', 'חמישים סנטימטרים']),
        ('t_25m_to_cm', 'גובה קפיצה הוא שני מטרים וחצי. כמה סנטימטרים זה?', 'gOva kficA hU SnEy mEtrim vaxEci. kAma sentimEtrim zE?', '2.5 כפול 100 = 250 סנטימטרים.',
         'מאתיים וחמישים סנטימטרים', ['עשרים וחמישה סנטימטרים', 'אלפיים וחמש מאות סנטימטרים', 'מאתיים סנטימטרים']),
        ('t_1500m_to_km', 'אורך מסלול ריצה הוא אלף וחמש מאות מטרים. כמה קילומטרים זה?', 'Orex maslUl ricA hU Elef vexamES me' + "'" + 'Ot mEtrim. kAma kilomEtrim zE?', '1,000 מטר = 1 ק״מ, ולכן 1,500 מטר = 1.5 ק״מ.',
         'קילומטר וחצי', ['חמישה עשר קילומטרים', 'חצי קילומטר', 'שלושה קילומטרים']),
        ('t_broken_35_112', 'על סרגל שבור חפץ מתחיל בשלושה סנטימטרים וחצי ומסתיים באחד עשר סנטימטרים ושני מילימטרים. מה אורכו?', 'al sargEl SavUr xEfec matxIl biSloSA sentimEtrim vaxEci umistayEm be' + "'" + 'axAd asAr sentimEtrim uSnEy milimEtrim. mA orkO?', '11.2 פחות 3.5 = 7.7 ס״מ (שבעה סנטימטרים ושבעה מילימטרים).',
         'שבעה סנטימטרים ושבעה מילימטרים', ['שמונה סנטימטרים ושבעה מילימטרים', 'שישה סנטימטרים ושבעה מילימטרים', 'אחד עשר סנטימטרים ושני מילימטרים']),
        ('t_broken_4_135', 'על סרגל שבור מקל מתחיל בארבעה סנטימטרים ומסתיים בשלושה עשר סנטימטרים וחצי. מה אורכו?', 'al sargEl SavUr makEl matxIl be' + "'" + 'arba' + "'" + 'A sentimEtrim umistayEm biSloSA asAr sentimEtrim vaxEci. mA orkO?', '13.5 פחות 4 = 9.5 סנטימטרים.',
         'תשעה סנטימטרים וחצי', ['שמונה סנטימטרים וחצי', 'עשרה סנטימטרים', 'שבעה סנטימטרים וחצי']),
        ('t_est_door', 'מהו סדר הגודל המציאותי של גובה דלת בית רגילה?', 'mAhu sEder hagOdel hameci' + "'" + 'utI Sel gOva dElet bAyit ragilA?', 'גובה דלת תקנית הוא סביב שני מטרים (כ־200 ס״מ).',
         'כשני מטרים', ['כשני סנטימטרים', 'כעשרים מטרים', 'כשני מילימטרים']),
        ('t_est_coin', 'מהו סדר הגודל המציאותי של עובי מטבע ישראלי?', 'mAhu sEder hagOdel hameci' + "'" + 'utI Sel Ovi matbE' + "'" + 'a yisre' + "'" + 'elI?', 'עובי מטבע רגיל הוא כ־2 מילימטרים.',
         'כשני מילימטרים', ['כשני סנטימטרים', 'כשני מטרים', 'כעשרים וחמישה סנטימטרים']),
        ('t_est_shoe', 'מהו סדר הגודל המציאותי של אורך נעל של נער או מבוגר?', 'mAhu sEder hagOdel hameci' + "'" + 'utI Sel Orex nA' + "'" + 'al Sel nA' + "'" + 'ar O mevugAr?', 'אורך נעל הוא סביב 25 סנטימטרים.',
         'כעשרים וחמישה סנטימטרים', ['כשני מטרים וחצי', 'כחמישה מילימטרים', 'כשלושה סנטימטרים']),
    ]
    for grp, text, sound, clue, ans, others in lm_teen:
        register(ans, others)
        add('length_measure', '3', grp, 'length_measure', text, sound, clue, ans, others)

    # 2. KITCHEN_MEASURE (#62) — מדידה במטבח (כוס מדידה, משקל, איפוס קערה והתאמת מתכונים)
    km_baby = [
        ('b_full_empty', 'מזגנו מים עד קצה הכוס. איך נראית הכוס עכשיו?', 'mazAgnu mAyim Ad kcE hakOs. Eyx nir' + "'" + 'Et hakOs axSAv?', 'כאשר המים מגיעים עד למעלה, הכוס מלאה עד הסוף.',
         'כוס מלאה עד הסוף', ['כוס ריקה לגמרי']),
        ('b_empty_cup', 'שתינו את כל המים שבכוס ולא נשארה אפילו טיפה. איך הכוס עכשיו?', 'SatInu Et kOl hamAyim SebakOs velO niS' + "'" + 'arA afIlu tipA. Eyx hakOs axSAv?', 'כשאין מים בכלל, הכוס ריקה לגמרי.',
         'כוס ריקה לגמרי', ['כוס מלאה עד הסוף']),
        ('b_half_cup', 'מילאנו מים בדיוק עד האמצע של הכוס. כמה מים יש בה?', 'milEnu mAyim bediyUk Ad ha' + "'" + 'Emca Sel hakOs. kAma mAyim yES bA?', 'עד האמצע בדיוק זו חצי כוס.',
         'חצי כוס', ['כוס מלאה עד הסוף']),
        ('b_jug_spoon', 'איפה יש יותר מים, בקנקן מלא או בכפית אחת?', 'Eyfo yES yotEr mAyim, bekankAn malE O bekapIt axAt?', 'קנקן מחזיק הרבה יותר מים מכפית אחת קטנה.',
         'קנקן מלא', ['כפית אחת']),
        ('b_more_water', 'לפנינו כוס מלאה וכוס כמעט ריקה. באיזו כוס יש יותר מים?', 'lefanEynu kOs mle' + "'" + 'A vexOs kim' + "'" + 'At rekA. be' + "'" + 'Eyzo kOs yES yotEr mAyim?', 'בכוס המלאה יש הרבה יותר מים.',
         'בכוס המלאה', ['בכוס הכמעט ריקה']),
        ('b_less_water', 'לפנינו כוס מלאה וכוס כמעט ריקה. באיזו כוס יש פחות מים?', 'lefanEynu kOs mle' + "'" + 'A vexOs kim' + "'" + 'At rekA. be' + "'" + 'Eyzo kOs yES paxOt mAyim?', 'בכוס הכמעט ריקה יש פחות מים.',
         'בכוס הכמעט ריקה', ['בכוס המלאה']),
        ('b_half_empty', 'איזו כמות גדולה יותר, חצי כוס או כוס ריקה לגמרי?', 'Eyzo kamUt gdolA yotEr, xacI kOs O kOs rekA legamrEy?', 'בחצי כוס יש מים ובכוס ריקה אין כלל.',
         'חצי כוס', ['כוס ריקה לגמרי']),
        ('b_spoon_less', 'איפה יש פחות מרק, בקנקן מלא או בכפית אחת?', 'Eyfo yES paxOt marAk, bekankAn malE O bekapIt axAt?', 'כפית אחת מחזיקה רק כמות קטנה.',
         'כפית אחת', ['קנקן מלא']),
    ]
    for grp, text, sound, clue, ans, others in km_baby:
        register(ans, others)
        add('kitchen_measure', '0', grp, 'kitchen_measure', text, sound, clue, ans, others)

    km_little = [
        ('l_two_halves', 'מזגנו לקערה חצי כוס חלב ואחר כך עוד חצי כוס חלב. כמה מזגנו יחד?', 'mazAgnu lake' + "'" + 'arA xacI kOs xalAv ve' + "'" + 'axAr kAx Od xacI kOs xalAv. kAma mazAgnu yAxad?', 'חצי ועוד חצי = כוס אחת שלמה.',
         'כוס אחת שלמה', ['חצי כוס', 'שתי כוסות']),
        ('l_four_quarters', 'כמה רבעי כוס צריך כדי למלא בדיוק כוס אחת שלמה?', 'kAma riv' + "'" + 'Ey kOs carIx kedEy lemalE bediyUk kOs axAt SlemA?', '4 רבעים יוצרים כוס אחת שלמה (1/4 × 4 = 1).',
         'ארבע כוסות', ['שתי כוסות', 'שלוש כוסות']),
        ('l_quarter_mark', 'הנוזל בכוס המדידה מגיע לקו הנמוך ביותר שמסומן רבע. כמה נוזל יש בכוס?', 'hanozEl bekOs hamedidA magI' + "'" + 'a lakAv hanamUx beyotEr SemesumAn rEva. kAma nozEl yES bakOs?', 'הקו התחתון מסמן רבע כוס (1/4).',
         'רבע כוס', ['חצי כוס', 'שלושת רבעי כוס']),
        ('l_three_quarters', 'מזגנו חצי כוס מים ועוד רבע כוס מים. כמה יש בכוס המדידה?', 'mazAgnu xacI kOs mAyim ve' + "'" + 'Od rEva kOs mAyim. kAma yES bekOs hamedidA?', '1/2 + 1/4 = 3/4 — שלושת רבעי כוס.',
         'שלושת רבעי כוס', ['חצי כוס', 'כוס שלמה']),
        ('l_three_spoons', 'במתכון לפנקייק צריך שלוש כפות סוכר. כבר שמנו כף אחת. כמה כפות עוד להוסיף?', 'bamatkOn lepAnkeyk carIx SalOS kapOt sukAr. kvAr sAmnu kAf axAt. kAma kapOt Od lehosIf?', '3 פחות 1 = 2 כפות סוכר.',
         'שתי כפות סוכר', ['שלוש כפות סוכר', 'חמש כפות סוכר']),
        ('l_cups_sum', 'במתכון לבצק שמים שתי כוסות קמח ועוד כוס אחת של מים. כמה כוסות יחד?', 'bamatkOn labacEk samIm StEy kosOt kEmax ve' + "'" + 'Od kOs axAt Sel mAyim. kAma kosOt yAxad?', '2 + 1 = 3 כוסות.',
         'שלוש כוסות', ['שתי כוסות', 'ארבע כוסות']),
        ('l_one_and_half', 'מזגנו כוס שלמה של מים ועוד חצי כוס. כמה מים יש בסיר?', 'mazAgnu kOs SlemA Sel mAyim ve' + "'" + 'Od xacI kOs. kAma mAyim yES basIr?', '1 + 1/2 = כוס וחצי.',
         'כוס וחצי', ['כוס שלמה', 'שתי כוסות']),
        ('l_pour_back', 'צריך חצי כוס שמן, אך מזגנו בטעות כוס שלמה. כמה צריך להחזיר לבקבוק?', 'carIx xacI kOs SEmen, Ax mazAgnu beta' + "'" + 'Ut kOs SlemA. kAma carIx lehaxzIr labakbUk?', '1 פחות 1/2 = חצי כוס.',
         'חצי כוס', ['רבע כוס', 'כוס שלמה']),
        ('l_two_quarters', 'שמנו רבע כוס קקאו ועוד רבע כוס קקאו. למה זה שווה?', 'sAmnu rEva kOs kakA' + "'" + 'o ve' + "'" + 'Od rEva kOs kakA' + "'" + 'o. lemA zE SavE?', 'רבע ועוד רבע = חצי כוס.',
         'חצי כוס', ['רבע כוס', 'כוס שלמה']),
        ('l_four_halves', 'מזגנו ארבע פעמים חצי כוס מים למרק. כמה כוסות שלמות אלו?', 'mazAgnu arbA pe' + "'" + 'amIm xacI kOs mAyim lamarAk. kAma kosOt SlemOt Elu?', '4 חצאים = 2 כוסות שלמות.',
         'שתי כוסות', ['שלוש כוסות', 'ארבע כוסות']),
    ]
    # Note: fix l_four_quarters wording so answer is not 'ארבע כוסות' (should be 'ארבעה רבעים' — wait let's make it crisp!)
    km_little[1] = (
        'l_full_cup_mark', 'הנוזל בכוס המדידה הגיע עד הקו העליון שמסומן אחת. כמה נוזל יש בכוס?',
        'hanozEl bekOs hamedidA higI' + "'" + 'a Ad hakAv ha' + "'" + 'elyOn SemesumAn axAt. kAma nozEl yES bakOs?',
        'הקו העליון שמסומן 1 הוא כוס שלמה.',
        'כוס שלמה', ['חצי כוס', 'שלושת רבעי כוס'],
    )
    for grp, text, sound, clue, ans, others in km_little:
        register(ans, others)
        add('kitchen_measure', '1', grp, 'kitchen_measure', text, sound, clue, ans, others)

    km_big = [
        ('g_flour_350_200', 'במתכון לעוגה צריך שלוש מאות וחמישים גרם קמח, ועל המשקל כבר יש מאתיים גרם. כמה עוד להוסיף?', 'bamatkOn le' + "'" + 'ugA carIx SlOS me' + "'" + 'Ot vaxamiSIm grAm kEmax, ve' + "'" + 'al hamiSkAl kvAr yES matAyim grAm. kAma Od lehosIf?', '350 פחות 200 = 150 גרם קמח.',
         'מאה וחמישים גרם', ['מאתיים גרם', 'מאה גרם', 'מאתיים וחמישים גרם']),
        ('g_milk_500_300', 'צריך חמש מאות מיליליטר חלב, וכבר מזגנו שלוש מאות מיליליטר לכוס המדידה. כמה עוד חסר?', 'carIx xamES me' + "'" + 'Ot mililIter xalAv, uxvAr mazAgnu SlOS me' + "'" + 'Ot mililIter lexOs hamedidA. kAma Od xasEr?', '500 פחות 300 = 200 מיליליטר.',
         'מאתיים מיליליטר', ['מאה מיליליטר', 'שלוש מאות מיליליטר', 'מאתיים וחמישים מיליליטר']),
        ('g_half_liter', 'בליטר אחד יש אלף מיליליטר. כמה מיליליטר יש בחצי ליטר?', 'belIter exAd yES Elef mililIter. kAma mililIter yES bexacI lIter?', 'חצי של 1,000 מ״ל = 500 מיליליטר.',
         'חמש מאות מיליליטר', ['מאתיים וחמישים מיליליטר', 'מאה מיליליטר', 'שבע מאות וחמישים מיליליטר']),
        ('g_quarter_liter', 'במתכון מסומן רבע ליטר מים בכוס מדידה במיליליטר. כמה מיליליטר מוזגים?', 'bamatkOn mesumAn rEva lIter mAyim bekOs medidA bemililIter. kAma mililIter mozgIm?', 'רבע של 1,000 מ״ל = 250 מיליליטר.',
         'מאתיים וחמישים מיליליטר', ['חמש מאות מיליליטר', 'מאה מיליליטר', 'שבע מאות וחמישים מיליליטר']),
        ('g_two_packs_250', 'שמנו על משקל המטבח שתי חבילות חמאה של מאתיים וחמישים גרם כל אחת. מה המשקל יחד?', 'sAmnu al miSkAl hamitbAx StEy xavilOt xem' + "'" + 'A Sel matAyim vaxamiSIm grAm kOl axAt. mA hamiSkAl yAxad?', '250 + 250 = 500 גרם.',
         'חמש מאות גרם', ['מאתיים וחמישים גרם', 'שבע מאות גרם', 'קילוגרם אחד, אלף גרם']),
        ('g_sugar_excess', 'צריך מאתיים גרם סוכר, אך המשקל מראה שלוש מאות וחמישים גרם. כמה סוכר יש להוציא?', 'carIx matAyim grAm sukAr, Ax hamiSkAl mar' + "'" + 'E SlOS me' + "'" + 'Ot vaxamiSIm grAm. kAma sukAr yES lehocI?', '350 פחות 200 = 150 גרם מיותרים.',
         'מאה וחמישים גרם', ['מאה גרם', 'מאתיים גרם', 'מאתיים וחמישים גרם']),
        ('g_soup_300_200', 'מזגנו לסיר שלוש מאות מיליליטר מים ואחר כך עוד מאתיים מיליליטר. כמה מיליליטר יש בסיר?', 'mazAgnu lasIr SlOS me' + "'" + 'Ot mililIter mAyim ve' + "'" + 'axAr kAx Od matAyim mililIter. kAma mililIter yES basIr?', '300 + 200 = 500 מיליליטר.',
         'חמש מאות מיליליטר', ['שלוש מאות מיליליטר', 'מאתיים וחמישים מיליליטר', 'שבע מאות וחמישים מיליליטר']),
        ('g_apples_700', 'שמנו על המשקל ארבע מאות וחמישים גרם תפוחים ועוד מאתיים וחמישים גרם אגסים. מה המשקל הכולל?', 'sAmnu al hamiSkAl arbA me' + "'" + 'Ot vaxamiSIm grAm tapuxIm ve' + "'" + 'Od matAyim vaxamiSIm grAm agasIm. mA hamiSkAl hakolEl?', '450 + 250 = 700 גרם.',
         'שבע מאות גרם', ['חמש מאות גרם', 'שש מאות גרם', 'קילוגרם אחד, אלף גרם']),
        ('g_cup_250_twice', 'בכוס מדידה המסומנת במאתיים וחמישים מיליליטר מילאנו שתי כוסות. כמה מיליליטר אלו?', 'bekOs medidA hamesumEnet bematAyim vaxamiSIm mililIter milEnu StEy kosOt. kAma mililIter Elu?', '250 × 2 = 500 מיליליטר.',
         'חמש מאות מיליליטר', ['מאתיים וחמישים מיליליטר', 'שבע מאות וחמישים מיליליטר', 'ליטר אחד, אלף מיליליטר']),
        ('g_kg_1000', 'כמה גרם יש בקילוגרם אחד שלם של קמח?', 'kAma grAm yES bekilogrAm exAd SalEm Sel kEmax?', '1 ק״ג = 1,000 גרם.',
         'קילוגרם אחד, אלף גרם', ['חמש מאות גרם', 'מאה גרם', 'מאתיים וחמישים גרם']),
    ]
    # Note: clarify g_kg_1000 question so answer isn't repeating 'קילוגרם אחד' — ask for 500g + 500g!
    km_big[9] = (
        'g_two_500_kg', 'שמנו על משקל המטבח חמש מאות גרם קמח ועוד חמש מאות גרם סוכר. מה המשקל הכולל?',
        'sAmnu al miSkAl hamitbAx xamES me' + "'" + 'Ot grAm kEmax ve' + "'" + 'Od xamES me' + "'" + 'Ot grAm sukAr. mA hamiSkAl hakolEl?',
        '500 + 500 = 1,000 גרם = קילוגרם אחד.',
        'קילוגרם אחד, אלף גרם', ['חמש מאות גרם', 'שבע מאות גרם', 'שש מאות גרם'],
    )
    for grp, text, sound, clue, ans, others in km_big:
        register(ans, others)
        add('kitchen_measure', '2', grp, 'kitchen_measure', text, sound, clue, ans, others)

    km_teen = [
        ('t_tare_button', 'הנחתם קערה ריקה על משקל מטבח דיגיטלי לפני ששוקלים קמח. על איזה כפתור לוחצים כדי למדוד רק את הקמח?', 'henaxtEm ke' + "'" + 'arA rekA al miSkAl mitbAx digitAli lifnEy SeSoklIm kEmax. al Eyze kaftOr loxacIm kedEy limdOd rAk Et hakEmax?', 'לחיצה על איפוס (Tare) מאפסת את משקל הקערה כך שהמשקל מציג רק את משקל הנטו של המצרך.',
         'איפוס הקערה טרה', ['כיבוי המשקל לגמרי', 'שפיכת הקמח בחוץ', 'הוספת קערה נוספת']),
        ('t_tare_math', 'קערה ריקה שוקלת מאה ושמונים גרם. אחרי שהוספנו סוכר המשקל מראה חמש מאות ושלושים גרם. כמה סוכר יש נטו?', 'ke' + "'" + 'arA rekA SokElet me' + "'" + 'A uSmonIm grAm. axarEy SehosAfnu sukAr hamiSkAl mar' + "'" + 'E xamES me' + "'" + 'Ot uSloSIm grAm. kAma sukAr yES nEto?', '530 (ברוטו) פחות 180 (טרה) = 350 גרם סוכר נטו.',
         'שלוש מאות וחמישים גרם', ['חמש מאות ושלושים גרם', 'מאתיים וחמישים גרם', 'ארבע מאות וחמישים גרם']),
        ('t_double_challah', 'מתכון לשתי חלות דורש חמש מאות מיליליטר מים. כמה מים צריך כדי להכין ארבע חלות?', 'matkOn liStEy xalOt dorES xamES me' + "'" + 'Ot mililIter mAyim. kAma mAyim carIx kedEy lehaxIn arbA xalOt?', 'מכפילים ב־2: 500 × 2 = 1,000 מ״ל = ליטר אחד.',
         'ליטר אחד, אלף מיליליטר', ['מאתיים וחמישים מיליליטר', 'שבע מאות וחמישים מיליליטר', 'שני ליטרים']),
        ('t_half_challah', 'מתכון לשתי חלות דורש חמש מאות מיליליטר מים. כמה מים צריך לחלה אחת בלבד?', 'matkOn liStEy xalOt dorES xamES me' + "'" + 'Ot mililIter mAyim. kAma mAyim carIx lexalA axAt bilvAd?', 'מחלקים ב־2: 500 ÷ 2 = 250 מיליליטר.',
         'מאתיים וחמישים מיליליטר', ['חמש מאות מיליליטר', 'מאה מיליליטר', 'שבע מאות וחמישים מיליליטר']),
        ('t_750ml_liter', 'שבע מאות וחמישים מיליליטר הם איזה שבר של ליטר אחד?', 'SvA me' + "'" + 'Ot vaxamiSIm mililIter hEm Eyze SEver Sel lIter exAd?', '750 מתוך 1,000 = 3/4 — שלושה רבעי ליטר.',
         'שלושה רבעי ליטר', ['חצי ליטר', 'רבע ליטר', 'ליטר וחצי']),
        ('t_250g_kg', 'מאתיים וחמישים גרם חמאה הם איזה שבר של קילוגרם אחד?', 'matAyim vaxamiSIm grAm xem' + "'" + 'A hEm Eyze SEver Sel kilogrAm exAd?', '250 מתוך 1,000 = 1/4 — רבע קילוגרם.',
         'רבע קילוגרם', ['חצי קילוגרם', 'שלושה רבעי קילוגרם', 'שני קילוגרמים']),
        ('t_half_pancake', 'מתכון לשישה פנקייקים דורש שלוש מאות גרם קמח. כמה קמח צריך לשלושה פנקייקים?', 'matkOn leSiSA pAnkeykim dorES SlOS me' + "'" + 'Ot grAm kEmax. kAma kEmax carIx liSloSA pAnkeykim?', 'חצי מהכמות: 300 ÷ 2 = 150 גרם קמח.',
         'מאה וחמישים גרם', ['שש מאות גרם', 'מאה גרם', 'שבעים וחמישה גרם']),
        ('t_double_eggs', 'מתכון לעוגה אחת דורש ארבע ביצים. כמה ביצים צריך לשתי עוגות זהות?', 'matkOn le' + "'" + 'ugA axAt dorES arbA beycIm. kAma beycIm carIx liStEy ugOt zehOt?', '4 × 2 = 8 ביצים.',
         'שמונה ביצים', ['שש ביצים', 'שתי ביצים', 'ארבע ביצים']),
        ('t_scale_15x', 'מתכון לעוגיות דורש שלוש מאות גרם קמח. אם מגדילים את המתכון פי אחד וחצי, כמה קמח צריך?', 'matkOn le' + "'" + 'ugiyOt dorES SlOS me' + "'" + 'Ot grAm kEmax. Im magdilIm Et hamatkOn pI exAd vaxEci, kAma kEmax carIx?', '300 ועוד חצי של 300 (150) = 450 גרם.',
         'ארבע מאות וחמישים גרם', ['שש מאות גרם', 'מאה וחמישים גרם', 'שלוש מאות וחמישים גרם']),
        ('t_tare_oil', 'בקבוק ריק שוקל מאתיים גרם, ואחרי מזיגת שמן המשקל מראה שבע מאות גרם. כמה שמן יש נטו?', 'bakbUk rEk SokEl matAyim grAm, ve' + "'" + 'axarEy mezigAt SEmen hamiSkAl mar' + "'" + 'E SvA me' + "'" + 'Ot grAm. kAma SEmen yES nEto?', '700 פחות 200 = 500 גרם נטו.',
         'חמש מאות גרם', ['שבע מאות גרם', 'מאתיים גרם', 'שש מאות גרם']),
    ]
    for grp, text, sound, clue, ans, others in km_teen:
        register(ans, others)
        add('kitchen_measure', '3', grp, 'kitchen_measure', text, sound, clue, ans, others)

    # 3. EMOTIONS (#102) — זיהוי רגשות (הבעות פנים, שפת גוף ואמפתיה)
    em_baby = [
        ('b_smile', 'הילד מחייך חיוך גדול והעיניים שלו מאירות. איך הוא מרגיש?', 'hayEled mexayEx xiyUx gadOl veha' + "'" + 'eynAyim SelO me' + "'" + 'irOt. Eyx hU margIS?', 'חיוך רחב ועיניים שמחות מראים שהילד שמח.',
         'שמח', ['עצוב']),
        ('b_tears', 'לילדה יורדות דמעות והפה שלה נוטה למטה. איך היא מרגישה?', 'layaldA yordOt dma' + "'" + 'Ot vehapE SelA notE lemAta. Eyx hI margiSA?', 'דמעות ופה נוטה למטה מראים עצב.',
         'עצוב', ['שמח']),
        ('b_angry_brows', 'הגבות מכווצות חזק כלפי מטה והידיים קפוצות לאגרופים. איזה רגש זה?', 'hagabOt mexuvacOt xazAk klapEy mAta vehayadAyim kfucOt le' + "'" + 'egrofIm. Eyze rEgeS zE?', 'גבות מכווצות ואגרופים קפוצים מראים כעס.',
         'כועס', ['שמח']),
        ('b_surprise_face', 'העיניים פקוחות לרווחה, הגבות למעלה והפה פתוח בעיגול גדול. איזה רגש זה?', 'ha' + "'" + 'eynAyim pkuxOt lirvaxA, hagabOt lemAla vehapE patU' + "'" + 'ax be' + "'" + 'igUl gadOl. Eyze rEgeS zE?', 'עיניים פקוחות ופה בצורת עיגול מראים הפתעה.',
         'מופתע', ['כועס']),
        ('b_birthday', 'הילד קיבל בלון צבעוני ליום ההולדת שלו. איך הוא מרגיש?', 'hayEled kibEl balOn civ' + "'" + 'onI leyOm hahulEdet SelO. Eyx hU margIS?', 'מתנה ובלון משמחים מאוד.',
         'שמח', ['כועס']),
        ('b_icecream_drop', 'הגלידה של הילד נפלה על הרצפה. איך הוא מרגיש?', 'haglIda Sel hayEled naflA al haricpA. Eyx hU margIS?', 'כשגלידה נופלת על הרצפה מרגישים עצב.',
         'עצוב', ['מופתע']),
        ('b_broken_tower', 'מישהו חטף לילד את הקובייה והרס לו את המגדל שבנה. מה הוא מרגיש?', 'mISehu xatAf layEled Et hakubiyA veharAs lO Et hamigdAl SebanA. mA hU margIS?', 'כשחוטפים צעצוע והורסים מגדל, טבעי להרגיש כעס.',
         'כועס', ['מופתע']),
        ('b_peekaboo', 'קופסת מתנה נפתחה ופתאום קפץ ממנה דובי חמוד. מה הילד מרגיש?', 'kufsAt matanA niftexA ufit' + "'" + 'Om kafAc mimEna dUbi xamUd. mA hayEled margIS?', 'משהו בלתי צפוי שקופץ פתאום גורם להפתעה.',
         'מופתע', ['עצוב']),
    ]
    for grp, text, sound, clue, ans, others in em_baby:
        register(ans, others)
        add('emotions', '0', grp, 'emotions', text, sound, clue, ans, others)

    em_little = [
        ('l_build_surprised', 'רוצים להרכיב פנים מופתעות. אילו גבות, עיניים ופה בוחרים?', 'rocIm leharkIv panIm mufta' + "'" + 'Ot. Eylu gabOt, eynAyim vefE boxarIm?', 'בהפתעה הגבות עולות, העיניים נפקחות והפה נפתח בעיגול.',
         'גבות מורמות, עיניים פקוחות לרווחה ופה פתוח בעיגול', ['גבות מכווצות כלפי מטה ופה קפוץ בחוזקה', 'עיניים עצומות בחצי ופיהוק רחב']),
        ('l_build_happy', 'רוצים להרכיב פנים שמחות. איזו הבעה מתאימה?', 'rocIm leharkIv panIm smexOt. Eyzo haba' + "'" + 'A mat' + "'" + 'imA?', 'פנים שמחות מתאפיינות בחיוך רחב, לחיים מורמות ועיניים מאירות.',
         'עיניים מאירות, לחיים מורמות וחיוך רחב', ['עיניים לחות מדמעות וזוויות פה נוטות למטה', 'גבות מקומטות ושיניים חשוקות']),
        ('l_proud_bike', 'הילד הצליח לרכוב לבד על אופניים בפעם הראשונה אחרי שהתאמן הרבה. מה הוא מרגיש?', 'hayEled hiclI' + "'" + 'ax lirkOv levAd al ofanAyim bapA' + "'" + 'am hariSonA axarEy Sehit' + "'" + 'amEn harbE. mA hU margIS?', 'הצלחה אחרי מאמץ מעוררת תחושת גאווה.',
         'גאה', ['מפחד', 'עייף']),
        ('l_afraid_thunder', 'בחוץ חושך ורעם חזק הרעיד את החלונות, והילד נצמד לשמיכה. מה הוא מרגיש?', 'baxUc xOSex verA' + "'" + 'am xazAk hir' + "'" + 'Id Et haxalonOt, vehayEled nicmAd laSmixA. mA hU margIS?', 'רעש חזק וחושך גורמים לפחד.',
         'מפחד', ['גאה', 'משועמם']),
        ('l_shy_hide', 'אורחים חדשים הגיעו, והילד מסתתר מאחורי אמא ומסמיק. מה הוא מרגיש?', 'orxIm xadaSIm higI' + "'" + 'u, vehayEled mistatEr me' + "'" + 'axorEy Ima umasmIk. mA hU margIS?', 'הסמקה והסתתרות ליד זרים הן סימן לביישנות.',
         'מתבייש', ['כועס', 'עייף']),
        ('l_excited_trip', 'מחר נוסעים לטיול משפחתי גדול והילד קופץ ולא מפסיק לדבר על זה. מה הוא מרגיש?', 'maxAr nos' + "'" + 'Im letiyUl miSpaxtI gadOl vehayEled kofEc velO mafsIk ledabEr al zE. mA hU margIS?', 'ציפייה גדולה לדבר משמח יוצרת התרגשות.',
         'מתרגש', ['משועמם', 'עצוב']),
        ('l_tired_yawn', 'הילד מפהק פיהוק ארוך, משפשף את העיניים והראש שלו נשמט. מה הוא מרגיש?', 'hayEled mefahEk pihUk arOx, meSafSEf Et ha' + "'" + 'eynAyim veharOS SelO niSmAt. mA hU margIS?', 'פיהוק ושפשוף עיניים הם סימנים מובהקים לעייפות.',
         'עייף', ['מתרגש', 'גאה']),
        ('l_bored_wait', 'מחכים כבר הרבה זמן בתור בלי משחק ובלי ספר, והילד נאנח ומביט בתקרה. מה הוא מרגיש?', 'mexakIm kvAr harbE zmAn batOr blI misxAk uvlI sEfer, vehayEled ne' + "'" + 'enAx umabIt batikrA. mA hU margIS?', 'חוסר תעסוקה בהמתנה ארוכה יוצר שעמום.',
         'משועמם', ['מתרגש', 'מפחד']),
        ('l_build_angry', 'רוצים להרכיב פנים כועסות. איזו הבעת פנים בוחרים?', 'rocIm leharkIv panIm ko' + "'" + 'asOt. Eyzo haba' + "'" + 'At panIm boxarIm?', 'בכעס הגבות מתכווצות כלפי מטה והפה קפוץ.',
         'גבות מכווצות כלפי מטה ופה קפוץ בחוזקה', ['עיניים מאירות, לחיים מורמות וחיוך רחב', 'עיניים עצומות בחצי ופיהוק רחב']),
        ('l_sad_friend_moved', 'החבר הכי טוב עבר לגור בעיר רחוקה והילד מתגעגע אליו. מה הוא מרגיש?', 'haxavEr haxI tOv avAr lagUr be' + "'" + 'Ir rexokA vehayEled mitga' + "'" + 'agE' + "'" + 'a elAv. mA hU margIS?', 'געגוע ופרידה מחבר קרוב מעוררים עצב.',
         'עצוב', ['שמח', 'משועמם']),
    ]
    for grp, text, sound, clue, ans, others in em_little:
        register(ans, others)
        add('emotions', '1', grp, 'emotions', text, sound, clue, ans, others)

    em_big = [
        ('g_disappointed', 'הילד תכנן כל השבוע פיקניק בחוץ, ובבוקר ירד גשם חזק והטיול התבטל. מה הוא מרגיש?', 'hayEled tixnEn kOl haSavU' + "'" + 'a pIknik baxUc, uvabOker yarAd gESem xazAk vehatiyUl hitbatEl. mA hU margIS?', 'כשתוכנית שחיכינו לה מאוד מתבטלת, מרגישים אכזבה.',
         'מאוכזב', ['גאה', 'אסיר תודה', 'רגוע']),
        ('g_frustrated', 'הילד ניסה חמש פעמים להרכיב חלק קשה בדגם והוא שוב מתפרק. מה הוא מרגיש?', 'hayEled nisA xamES pe' + "'" + 'amIm leharkIv xElek kaSE badEgem vehU SUv mitparEk. mA hU margIS?', 'ניסיונות חוזרים שלא מצליחים מעוררים תסכול.',
         'מתוסכל', ['אסיר תודה', 'רגוע', 'גאה']),
        ('g_grateful', 'חבר השקיע זמן, עזר לך להתכונן למבחן ושמר לך מחברת מסודרת. מה מרגישים כלפיו?', 'xavEr hiSkI' + "'" + 'a zmAn, azAr lexA lehitkonEn lamivxAn veSamAr lexA maxbEret mesudEret. mA margiSIm klapAv?', 'הכרת הטוב על עזרה של חבר היא תחושת אסירות תודה.',
         'אסיר תודה', ['מקנא', 'נבוך', 'מודאג']),
        ('g_embarrassed', 'הילד טעה בקריאה בקול מול כל הכיתה, הסמיק והשפיל מבט לרצפה. מה הוא מרגיש?', 'hayEled ta' + "'" + 'A bikri' + "'" + 'A bekOl mUl kOl hakitA, hismIk vehiSpIl mabAt laricpA. mA hU margIS?', 'הסמקה והשפלת מבט אחרי טעות מול קהל הן סימן למבוכה.',
         'נבוך', ['גאה', 'אסיר תודה', 'רגוע']),
        ('g_worried', 'לפני תחרות חשובה הילד כוסס ציפורניים, הולך הלוך ושוב וחושב מה יהיה. מה הוא מרגיש?', 'lifnEy taxarUt xaSuvA hayEled kosEs cipornAyim, holEx halOx vaSOv vexoSEv mA yihyE. mA hU margIS?', 'אי שקט וכסיסת ציפורניים לפני אירוע לא ודאי מראים דאגה.',
         'מודאג', ['רגוע', 'אסיר תודה', 'משועמם']),
        ('g_calm', 'הילדה יושבת עם כתפיים רפויות, חיוך עדין ונשימה עמוקה ואיטית מול הים. מה היא מרגישה?', 'hayaldA yoSEvet Im ktefAyim rfuyOt, xiyUx adIn uneSimA amukA ve' + "'" + 'itIt mUl hayAm. mA hI margiSA?', 'כתפיים רפויות ונשימה איטית ועמוקה הן שפת גוף של רוגע.',
         'רגוע', ['מודאג', 'מתוסכל', 'כועס']),
        ('g_jealous', 'ילד רואה שלחבר יש בדיוק את המשחק החדש שהוא חלם עליו ומרגיש צביטה בלב. איזה רגש זה?', 'yEled ro' + "'" + 'E SelaxavEr yES bediyUk Et hamisxAk haxadAS SehU xalAm alAv umargIS cvitA balEv. Eyze rEgeS zE?', 'רצון במה שיש לאחר יחד עם צביטה בלב הוא קנאה.',
         'מקנא', ['אסיר תודה', 'רגוע', 'נבוך']),
        ('g_empathy_fall', 'חבר נפל בחצר, נפצע בברך ונראה עצוב וכואב. מהי התגובה האמפתית והטובה?', 'xavEr nafAl baxacEr, nifcA babErex venir' + "'" + 'E acUv vexo' + "'" + 'Ev. mahI hatguvA ha' + "'" + 'empAtit vehatovA?', 'אמפתיה פירושה להרגיש את כאב החבר, לגשת אליו ולעזור.',
         'לגשת אליו, לשאול לשלומו ולקרוא לעזרה', ['לצחוק עליו ולהמשיך לשחק לבד', 'להתעלם ממנו ולהתרחק מיד', 'לכעוס עליו כי נפל']),
        ('g_empathy_success', 'חברה התאמנה קשה והצליחה מאוד במבחן בחשבון. מהי תגובה מפרגנת וחברית?', 'xaverA hit' + "'" + 'amnA kaSE vehiclIxa me' + "'" + 'Od bamivxAn baxeSbOn. mahI tguvA mefargEnet vexaverIt?', 'פירגון ושמחה בהצלחת הזולת מחזקים חברות.',
         'כל הכבוד, אני שמח בשבילך', ['זה בכלל לא חשוב', 'אני לא רוצה לדבר איתך יותר', 'בטח היה לך רק מזל']),
        ('g_empathy_lonely', 'תלמיד חדש עומד לבדו בצד החצר בהפסקה ונראה נבוך ובודד. מה יעזור לו?', 'talmId xadAS omEd levadO becAd haxacEr bahafsakA venir' + "'" + 'E navOx uvodEd. mA ya' + "'" + 'azOr lO?', 'הזמנה חמה למשחק משותף גורמת לילד חדש להרגיש שייך.',
         'להזמין אותו להצטרף למשחק יחד', ['להגיד לו שאין מקום לאף אחד', 'להסתיר ממנו את הכדור', 'לרוץ ממנו לצד השני של החצר']),
    ]
    for grp, text, sound, clue, ans, others in em_big:
        register(ans, others)
        add('emotions', '2', grp, 'emotions', text, sound, clue, ans, others)


def classic_puzzles(previews):
    choice_ipa = {
        # River crossing (#103)
        'הכבשה': 'hakivsA',
        'הזאב': 'haze' + "'" + 'Ev',
        'הכרוב': 'hakrUv',
        'הזאב יאכל את הכבשה': 'haze' + "'" + 'Ev yoxAl Et hakivsA',
        'הכרוב יאכל את הזאב': 'hakrUv yoxAl Et haze' + "'" + 'Ev',
        'לא יקרה שום דבר': 'lO yikrE SUm davAr',
        'הכבשה תאכל את הכרוב': 'hakivsA toxAl Et hakrUv',
        'הזאב יאכל את הכרוב': 'haze' + "'" + 'Ev yoxAl Et hakrUv',
        'הכרוב ישיט את הסירה': 'hakrUv yasIt Et hasirA',
        'מחזיר איתו את הכבשה לגדה הראשונה': 'maxzIr itO Et hakivsA lagadA hariSonA',
        'חוזר עם הזאב בחזרה': 'xozEr Im haze' + "'" + 'Ev baxazarA',
        'משאיר את הזאב והכבשה יחד': 'maS' + "'" + 'Ir Et haze' + "'" + 'Ev vehakivsA yAxad',
        'כן, יחד הם חמישים וחמישה קילוגרמים': 'kEn, yAxad hEm xamiSIm vaxamiSA kilogrAmim',
        'לא, הסירה תשקע מיד': 'lO, hasirA tiSkA miyAd',
        'רק ילד אחד יכול לשוט': 'rAk yEled exAd yaxOl laSUt',
        'לא, יחד הם מאה ועשרה קילוגרמים': 'lO, yAxad hEm me' + "'" + 'A va' + "'" + 'asarA kilogrAmim',
        'כן, המשקל נמוך ממאה קילוגרמים': 'kEn, hamiSkAl namUx mime' + "'" + 'A kilogrAmim',
        'אפשר להעלות גם עוד ילד': 'efSAr leha' + "'" + 'alOt gAm Od yEled',
        'שלוש חציות: הלוך, חזור והלוך': 'SalOS xaciyOt: halOx, xazOr vehalOx',
        'חצייה אחת בלבד': 'xaciyA axAt bilvAd',
        'חמש חציות': 'xamES xaciyOt',
        'שבע חציות': 'SEva xaciyOt',
        'תשע חציות': 'tESa xaciyOt',
        'אחת עשרה חציות': 'axAt esrE xaciyOt',
        'שלוש עשרה חציות': 'SlOS esrE xaciyOt',
        'ארבע חציות': 'arbA xaciyOt',
        'שש חציות': 'SES xaciyOt',
        'עשר חציות': 'Eser xaciyOt',
        'החתול': 'haxatUl',
        'הכלב': 'hakElev',
        'העכבר': 'ha' + "'" + 'axbAr',
        'שני הילדים עוברים קודם יחד': 'SnEy hayeladIm ovrIm kOdem yAxad',
        'מבוגר וילד עוברים קודם יחד': 'mevugAr veyEled ovrIm kOdem yAxad',
        'שני המבוגרים עוברים יחד': 'SnEy hamevugarIm ovrIm yAxad',
        'מבוגר אחד עובר ואין מי שיחזיר את הסירה': 'mevugAr exAd ovEr ve' + "'" + 'Eyn mI SeyaxzIr Et hasirA',
        'הילד השני מחזיר את הסירה לגדה הראשונה': 'hayEled haSenI maxzIr Et hasirA lagadA hariSonA',
        'המבוגר חוזר מיד לגדה הראשונה': 'hamevugAr xozEr miyAd lagadA hariSonA',
        'הסירה שטה חזרה ריקה מעצמה': 'hasirA SatA xazarA rekA me' + "'" + 'acmA',
        'אף אחד לא חוזר יותר': 'Af exAd lO xozEr yotEr',
        'מאפשר להוריד פריט זמנית ולמנוע קונפליקט': 'me' + "'" + 'afSEr lehorId parIt zmanIt velimnO' + "'" + 'a konflIkt',
        'מקטין את מספר המקומות בסירה': 'maktIn Et mispAr hamekomOt basirA',
        'אסור להשאיר עליו אף פריט': 'asUr lehaS' + "'" + 'Ir alAv Af parIt',
        'מכפיל את משקל הנוסעים': 'maxpIl Et miSkAl hanos' + "'" + 'Im',
        'חבילה של ארבעים וחבילה של חמישים קילוגרמים': 'xavilA Sel arba' + "'" + 'Im vexavilA Sel xamiSIm kilogrAmim',
        'חבילה של שבעים וחבילה של ארבעים קילוגרמים': 'xavilA Sel Siv' + "'" + 'Im vexavilA Sel arba' + "'" + 'Im kilogrAmim',
        'שלוש חבילות יחד בסירה': 'SalOS xavilOt yAxad basirA',
        'חבילה של שבעים וחבילה של חמישים קילוגרמים': 'xavilA Sel Siv' + "'" + 'Im vexavilA Sel xamiSIm kilogrAmim',
        'רועה אחד שומר על הקבוצה שלא ייווצר רוב לזאבים': 'ro' + "'" + 'E exAd SomEr al hakvucA SelO yivacEr rOv laze' + "'" + 'evIm',
        'שני זאבים או רועה אחד וזאב אחד': 'SnEy ze' + "'" + 'evIm O ro' + "'" + 'E exAd veze' + "'" + 'Ev exAd',
        'שני רועים יחד': 'SnEy ro' + "'" + 'Im yAxad',
        'רועה אחד לבדו': 'ro' + "'" + 'E exAd levadO',
        'שלושה זאבים יחד': 'SloSA ze' + "'" + 'evIm yAxad',
        'בלתי אפשרי ללא אי ביניים או סירה לשלושה': 'biltI efSarI lelO I beynAyim O sirA liSloSA',
        'אפשרי בשבע חציות בלבד': 'efSarI beSEva xaciyOt bilvAd',
        'אפשרי בתשע חציות': 'efSarI betESa xaciyOt',
        'אפשרי באחת עשרה חציות': 'efSarI be' + "'" + 'axAt esrE xaciyOt',
        'שבע עשרה דקות': 'SvA esrE dakOt',
        'תשע עשרה דקות': 'tSA esrE dakOt',
        'עשרים ואחת דקות': 'esrIm ve' + "'" + 'axAt dakOt',
        'חמש עשרה דקות': 'xamES esrE dakOt',
        'שמונה עשרה דקות': 'SmonE esrE dakOt',
        'שש עשרה דקות': 'SES esrE dakOt',
        'עשרים דקות': 'esrIm dakOt',
        'עשרים וארבע דקות': 'esrIm ve' + "'" + 'arbA dakOt',
        'כך זמן האיטי השני נבלע בזמן האיטי ביותר': 'kAx zmAn ha' + "'" + 'itI haSenI nivlA bizmAn ha' + "'" + 'itI beyotEr',
        'כי שני האיטיים רצים מהר יותר יחד': 'kI SnEy ha' + "'" + 'itiyIm racIm mahEr yotEr yAxad',
        'כי אין צורך בפנס כשהם הולכים יחד': 'kI Eyn cOrex bapanAs kSehEm holxIm yAxad',
        'כי המהיר ביותר אינו יכול לחצות פעמיים': 'kI hamahIr beyotEr eynO yaxOl laxacOt pa' + "'" + 'amAyim',
        'השניים האיטיים ביותר, חמש ועשר דקות': 'haSnAyim ha' + "'" + 'itiyIm beyotEr, xamES ve' + "'" + 'Eser dakOt',
        'המהיר ביותר והאיטי ביותר': 'hamahIr beyotEr veha' + "'" + 'itI beyotEr',
        'שלושה אנשים יחד עם הפנס': 'SloSA anaSIm yAxad Im hapanAs',
        'רק אדם אחד עם הפנס': 'rAk adAm exAd Im hapanAs',
        # Tower of Hanoi (#104)
        'הטבעת הגדולה ביותר': 'hatabA' + "'" + 'at hagdolA beyotEr',
        'הטבעת הקטנה ביותר': 'hatabA' + "'" + 'at haktanA beyotEr',
        'אסור, תמיד קטנה מעל גדולה': 'asUr, tamId ktanA me' + "'" + 'Al gdolA',
        'מותר להניח בכל סדר שרוצים': 'mutAr lehanI' + "'" + 'ax bexOl sEder SerocIm',
        'טבעת אחת בלבד': 'tabA' + "'" + 'at axAt bilvAd',
        'שתי טבעות יחד': 'StEy taba' + "'" + 'Ot yAxad',
        'רק את הטבעת העליונה': 'rAk Et hatabA' + "'" + 'at ha' + "'" + 'elyonA',
        'את הטבעת התחתונה': 'Et hatabA' + "'" + 'at hataxtonA',
        'לכל עמוד ריק או מעל טבעת גדולה יותר': 'lexOl amUd rEk O me' + "'" + 'Al tabA' + "'" + 'at gdolA yotEr',
        'רק אל עמוד מלא לגמרי': 'rAk El amUd malE legamrEy',
        'הטבעת הבינונית': 'hatabA' + "'" + 'at habeynonIt',
        'צעד אחד': 'cA' + "'" + 'ad exAd',
        'שני צעדים': 'SnEy ce' + "'" + 'adIm',
        'שלושה צעדים': 'SloSA ce' + "'" + 'adIm',
        'ארבעה צעדים': 'arba' + "'" + 'A ce' + "'" + 'adIm',
        'חמישה צעדים': 'xamiSA ce' + "'" + 'adIm',
        'שישה צעדים': 'SiSA ce' + "'" + 'adIm',
        'שבעה צעדים': 'Siv' + "'" + 'A ce' + "'" + 'adIm',
        'שמונה צעדים': 'SmonA ce' + "'" + 'adIm',
        'תשעה צעדים': 'tiS' + "'" + 'A ce' + "'" + 'adIm',
        'עשרה צעדים': 'asarA ce' + "'" + 'adIm',
        'חמישה עשר צעדים': 'xamiSA asAr ce' + "'" + 'adIm',
        'שישה עשר צעדים': 'SiSA asAr ce' + "'" + 'adIm',
        'שנים עשר צעדים': 'SnEym asAr ce' + "'" + 'adIm',
        'ארבעה עשר צעדים': 'arba' + "'" + 'A asAr ce' + "'" + 'adIm',
        'עשרים ושישה צעדים': 'esrIm veSiSA ce' + "'" + 'adIm',
        'שלושים ואחד צעדים': 'SloSIm ve' + "'" + 'exAd ce' + "'" + 'adIm',
        'שלושים ושניים צעדים': 'SloSIm uSnAyim ce' + "'" + 'adIm',
        'עשרים ותשעה צעדים': 'esrIm vetiS' + "'" + 'A ce' + "'" + 'adIm',
        'שישים ושלושה צעדים': 'SiSIm uSloSA ce' + "'" + 'adIm',
        'שישים וארבעה צעדים': 'SiSIm ve' + "'" + 'arba' + "'" + 'A ce' + "'" + 'adIm',
        'ארבעים ושמונה צעדים': 'arba' + "'" + 'Im uSmonA ce' + "'" + 'adIm',
        'שמונה עשר צעדים': 'SmonA asAr ce' + "'" + 'adIm',
        'עשרים ושבעה צעדים': 'esrIm veSiv' + "'" + 'A ce' + "'" + 'adIm',
        'להעביר את הטבעת הקטנה ישר לעמוד היעד': 'leha' + "'" + 'avIr Et hatabA' + "'" + 'at haktanA yaSAr le' + "'" + 'amUd hayA' + "'" + 'ad',
        'להעביר את הטבעת הגדולה קודם': 'leha' + "'" + 'avIr Et hatabA' + "'" + 'at hagdolA kOdem',
        'להעביר את הטבעת הקטנה לעמוד העזר האמצעי': 'leha' + "'" + 'avIr Et hatabA' + "'" + 'at haktanA le' + "'" + 'amUd ha' + "'" + 'Ezer ha' + "'" + 'emca' + "'" + 'I',
        'להעביר שתי טבעות יחד': 'leha' + "'" + 'avIr StEy taba' + "'" + 'Ot yAxad',
        'להעביר קודם את שלוש הטבעות העליונות לעמוד העזר': 'leha' + "'" + 'avIr kOdem Et SlOS hataba' + "'" + 'Ot ha' + "'" + 'elyonOt le' + "'" + 'amUd ha' + "'" + 'Ezer',
        'להזיז את הטבעת התחתונה לפני כולן': 'lehazIz Et hatabA' + "'" + 'at hataxtonA lifnEy kulAn',
        'להפוך את כל העמוד': 'lahafOx Et kOl ha' + "'" + 'amUd',
        'להוציא שתי טבעות מהלוח': 'lehocI StEy taba' + "'" + 'Ot mehalU' + "'" + 'ax',
        'מותר, כי הטבעת הקטנה מונחת מעל הגדולה': 'mutAr, kI hatabA' + "'" + 'at haktanA munAxat me' + "'" + 'Al hagdolA',
        'אסור, כי שתי טבעות על אותו עמוד אסורות': 'asUr, kI StEy taba' + "'" + 'Ot al otO amUd asurOt',
        'אסור להעביר לעמוד האמצעי': 'asUr leha' + "'" + 'avIr le' + "'" + 'amUd ha' + "'" + 'emca' + "'" + 'I',
        'מכפילים בשתיים ומוסיפים אחת': 'maxpilIm biStAyim umosifIm axAt',
        'מוסיפים שתיים בלבד': 'mosifIm StAyim bilvAd',
        'מחלקים בשתיים': 'mexalkIm biStAyim',
        'מוסיפים חמש תמיד': 'mosifIm xamES tamId',
        'שתיים בחזקת מספר הטבעות פחות אחת': 'StAyim bexezkAt mispAr hataba' + "'" + 'Ot paxOt axAt',
        'מספר הטבעות כפול שלוש': 'mispAr hataba' + "'" + 'Ot kafUl SalOS',
        'מספר הטבעות בריבוע': 'mispAr hataba' + "'" + 'Ot beribU' + "'" + 'a',
        'שלוש בחזקת מספר הטבעות פחות אחת': 'SalOS bexezkAt mispAr hataba' + "'" + 'Ot paxOt axAt',
        'רק אל עמוד שכן, בלי לדלג מקצה לקצה': 'rAk El amUd SaxEn, blI ledalEg mikacE lekacE',
        'רק מקצה לקצה בלי לגעת באמצע': 'rAk mikacE lekacE blI lagA' + "'" + 'at ba' + "'" + 'Emca',
        'מותר להניח גדולה על קטנה': 'mutAr lehanI' + "'" + 'ax gdolA al ktanA',
        'מזיזים שלוש טבעות בכל צעד': 'mezizIm SalOS taba' + "'" + 'Ot bexOl cA' + "'" + 'ad',
        'עובר דרך העמוד האמצעי: אמצע ואז יעד': 'ovEr dErex ha' + "'" + 'amUd ha' + "'" + 'emca' + "'" + 'I: Emca ve' + "'" + 'Az yA' + "'" + 'ad',
        'קופץ ישירות מעמוד א לעמוד ג': 'kofEc yeSirOt me' + "'" + 'amUd Alef le' + "'" + 'amUd gImel',
        'בלתי אפשרי להגיע לעמוד היעד': 'biltI efSarI lehagI' + "'" + 'a le' + "'" + 'amUd hayA' + "'" + 'ad',
        # Magic squares (#106)
        'המספר אפס': 'hamispAr Efes',
        'המספר אחת': 'hamispAr axAt',
        'המספר שתיים': 'hamispAr StAyim',
        'המספר שלוש': 'hamispAr SalOS',
        'המספר ארבע': 'hamispAr Arba',
        'המספר חמש': 'hamispAr xamES',
        'המספר שש': 'hamispAr SES',
        'המספר שבע': 'hamispAr SEva',
        'המספר שמונה': 'hamispAr SmOne',
        'המספר תשע': 'hamispAr tESa',
        'המספר עשר': 'hamispAr Eser',
        'המספר אחת עשרה': 'hamispAr axAt esrE',
        'המספר שתים עשרה': 'hamispAr StEym esrE',
        'המספר שלוש עשרה': 'hamispAr SlOS esrE',
        'המספר ארבע עשרה': 'hamispAr arbA esrE',
        'המספר חמש עשרה': 'hamispAr xamES esrE',
        'המספר שש עשרה': 'hamispAr SES esrE',
        'המספר שמונה עשרה': 'hamispAr SmonE esrE',
        'המספר עשרים ואחת': 'hamispAr esrIm ve' + "'" + 'axAt',
        'המספר עשרים ושבע': 'hamispAr esrIm veSEva',
        'המספר שלושים': 'hamispAr SloSIm',
        'המספר שלושים וארבע': 'hamispAr SloSIm ve' + "'" + 'Arba',
        'המספר שלושים ושמונה': 'hamispAr SloSIm uSmOne',
        'המספר ארבעים ושתיים': 'hamispAr arba' + "'" + 'Im uStAyim',
        'המספר מינוס אחת': 'hamispAr mInus axAt',
        'המספר מינוס שתיים': 'hamispAr mInus StAyim',
        'המספר מינוס שלוש': 'hamispAr mInus SalOS',
        'המספר מינוס ארבע': 'hamispAr mInus Arba',
        'המספר עשרים וארבע': 'hamispAr esrIm ve' + "'" + 'Arba',
        'המספר שלושים ושש': 'hamispAr SloSIm veSES',
        'המספר עשרים ושמונה': 'hamispAr esrIm uSmOne',
        'המספר שלושים ושתיים': 'hamispAr SloSIm uStAyim',
        'שליש מסכום הקסם': 'SlIS misxUm hakEsem',
        'חצי מסכום הקסם': 'xacI misxUm hakEsem',
        'כפול מסכום הקסם': 'kafUl misxUm hakEsem',
        'תמיד הספרה אחת': 'tamId hasifrA axAt',
    }

    def register(ans, others):
        for c in (ans, *others):
            assert c in choice_ipa, f'Missing IPA for choice: {c}'
            previews[c] = choice_ipa[c]

    # 1. RIVER_CROSSING (#103) — חציית הנהר (קונפליקטים, משקל, אי ביניים וגשר ופנס)
    rc_little = [
        ('l_wgc_first', 'חקלאי צריך להעביר זאב, כבשה וכרוב בסירה שיש בה מקום לו ולעוד אחד. את מי חייבים להעביר ראשון?', 'xakla' + "'" + 'I carIx leha' + "'" + 'avIr ze' + "'" + 'Ev, kivsA vexrUv besirA SeyES bA makOm lO vele' + "'" + 'Od exAd. Et mI xayavIm leha' + "'" + 'avIr riSOn?', 'אם משאירים את הזאב עם הכבשה או את הכבשה עם הכרוב תהיה בעיה — לכן מעבירים קודם את הכבשה.',
         'הכבשה', ['הזאב', 'הכרוב']),
        ('l_wgc_conflict1', 'מדוע אסור להשאיר את הזאב והכבשה לבד על הגדה?', 'madU' + "'" + 'a asUr lehaS' + "'" + 'Ir Et haze' + "'" + 'Ev vehakivsA levAd al hagadA?', 'בלי השגחה של החקלאי, הזאב יאכל את הכבשה.',
         'הזאב יאכל את הכבשה', ['הכרוב יאכל את הזאב', 'לא יקרה שום דבר']),
        ('l_wgc_conflict2', 'מדוע אסור להשאיר את הכבשה והכרוב לבד על הגדה?', 'madU' + "'" + 'a asUr lehaS' + "'" + 'Ir Et hakivsA vehakrUv levAd al hagadA?', 'בלי השגחה, הכבשה תאכל את הכרוב.',
         'הכבשה תאכל את הכרוב', ['הזאב יאכל את הכרוב', 'הכרוב ישיט את הסירה']),
        ('l_wgc_bring_back', 'אחרי שהכבשה כבר בצד השני והחקלאי מביא לשם את הזאב, מה עליו לעשות לפני שחוזר?', 'axarEy SehakivsA kvAr bacAd haSenI vehaxakla' + "'" + 'I mevI leSAm Et haze' + "'" + 'Ev, mA alAv la' + "'" + 'asOt lifnEy SexozEr?', 'אי אפשר להשאיר את הזאב עם הכבשה, ולכן מחזירים את הכבשה לגדה הראשונה.',
         'מחזיר איתו את הכבשה לגדה הראשונה', ['חוזר עם הזאב בחזרה', 'משאיר את הזאב והכבשה יחד']),
        ('l_wgc_last', 'בסיום החידה הזאב והכרוב כבר בצד השני בבטחה. את מי החקלאי מעביר אחרון?', 'besiyUm haxidA haze' + "'" + 'Ev vehakrUv kvAr bacAd haSenI bevitxA. Et mI haxakla' + "'" + 'I ma' + "'" + 'avIr axarOn?', 'הזאב לא אוכל כרוב, אז החקלאי חוזר ריק ומעביר את הכבשה אחרונה.',
         'הכבשה', ['הזאב', 'הכרוב']),
        ('l_weight_ok', 'סירה נושאת עד שישים קילוגרמים. ילד שוקל שלושים וילדה שוקלת עשרים וחמישה. האם מותר לשוט יחד?', 'sirA nosEt Ad SiSIm kilogrAmim. yEled SokEl SloSIm veyaldA SokElet esrIm vaxamiSA. ha' + "'" + 'Im mutAr laSUt yAxad?', '30 + 25 = 55 ק״ג, וזה נמוך מ־60 ק״ג — מותר לשוט יחד.',
         'כן, יחד הם חמישים וחמישה קילוגרמים', ['לא, הסירה תשקע מיד', 'רק ילד אחד יכול לשוט']),
        ('l_weight_over', 'סירה נושאת עד מאה קילוגרמים. אבא שוקל שמונים וילד שוקל שלושים. האם יכולים לשוט יחד?', 'sirA nosEt Ad me' + "'" + 'A kilogrAmim. Aba SokEl SmonIm veyEled SokEl SloSIm. ha' + "'" + 'Im yexolIm laSUt yAxad?', '80 + 30 = 110 ק״ג — חורג ממגבלת 100 ק״ג.',
         'לא, יחד הם מאה ועשרה קילוגרמים', ['כן, המשקל נמוך ממאה קילוגרמים', 'אפשר להעלות גם עוד ילד']),
        ('l_three_friends', 'משיט ושני חברים חוצים בסירה לשניים. כמה חציות של הנהר דרושות כדי שכולם יעברו?', 'masIt uSnEy xaverIm xocIm besirA liSnAyim. kAma xaciyOt Sel hanahAr druSOt kedEy SexulAm ya' + "'" + 'avrU?', '1. משיט + חבר א׳ הלוך, 2. משיט חוזר, 3. משיט + חבר ב׳ הלוך — 3 חציות.',
         'שלוש חציות: הלוך, חזור והלוך', ['חצייה אחת בלבד', 'חמש חציות']),
        ('l_dog_cat_mouse', 'כלב רודף אחרי חתול, וחתול רודף אחרי עכבר, אך כלב ועכבר מסתדרים. את מי מעבירים ראשון?', 'kElev rodEf axarEy xatUl, vexatUl rodEf axarEy axbAr, Ax kElev ve' + "'" + 'axbAr mistadrIm. Et mI ma' + "'" + 'avirIm riSOn?', 'החתול נמצא במרכז שני הקונפליקטים, ולכן מעבירים קודם את החתול.',
         'החתול', ['הכלב', 'העכבר']),
        ('l_wgc_safe_pair', 'אילו שניים מותר להשאיר יחד על הגדה בלי החקלאי: הזאב והכרוב, הזאב והכבשה, או הכבשה והכרוב?', 'Eylu SnAyim mutAr lehaS' + "'" + 'Ir yAxad al hagadA blI haxakla' + "'" + 'I: haze' + "'" + 'Ev vehakrUv, haze' + "'" + 'Ev vehakivsA, O hakivsA vehakrUv?', 'זאב אינו אוכל כרוב, ולכן מותר להשאירם יחד.',
         'הזאב', ['הכבשה', 'הכרוב']),
    ]
    # Make l_wgc_safe_pair clean and unambiguous: ask which one is safe to leave with the cabbage when farmer crosses!
    rc_little[9] = (
        'l_wgc_safe_with_cabbage', 'איזה בעל חיים מותר להשאיר לבדו על הגדה יחד עם הכרוב בלי השגחה?',
        'Eyze bA' + "'" + 'al xayIm mutAr lehaS' + "'" + 'Ir levadO al hagadA yAxad Im hakrUv blI haSgaxA?',
        'זאב אינו אוכל כרוב, לכן מותר להשאיר את הזאב עם הכרוב.',
        'הזאב', ['הכבשה', 'העכבר'],
    )
    for grp, text, sound, clue, ans, others in rc_little:
        register(ans, others)
        add('river_crossing', '1', grp, 'river_crossing', text, sound, clue, ans, others)

    rc_big = [
        ('g_wgc_7_moves', 'כמה חציות נהר בדיוק נדרשות במינימום בחידת הזאב, הכבשה והכרוב?', 'kAma xaciyOt nahAr bediyUk nidraSOt baminImum bexidAt haze' + "'" + 'Ev, hakivsA vehakrUv?', '1.כבשה←, 2.ריק→, 3.זאב←, 4.כבשה→, 5.כרוב←, 6.ריק→, 7.כבשה← — 7 חציות.',
         'שבע חציות', ['חמש חציות', 'תשע חציות', 'שלוש חציות: הלוך, חזור והלוך']),
        ('g_2a_2k_first', 'שני מבוגרים שוקלים שמונים קילוגרם כל אחד ושני ילדים ארבעים כל אחד. הסירה נושאת מאה קילוגרם. מי עובר ראשון?', 'SnEy mevugarIm SoklIm SmonIm kilogrAm kOl exAd uSnEy yeladIm arba' + "'" + 'Im kOl exAd. hasirA nosEt me' + "'" + 'A kilogrAm. mI ovEr riSOn?', 'רק שני ילדים יחד (80 ק״ג) יכולים לעבור כך שילד אחד יחזיר את הסירה.',
         'שני הילדים עוברים קודם יחד', ['מבוגר וילד עוברים קודם יחד', 'שני המבוגרים עוברים יחד', 'מבוגר אחד עובר ואין מי שיחזיר את הסירה']),
        ('g_2a_2k_return', 'אחרי ששני הילדים עברו, ילד אחד חזר והמבוגר הראשון עבר לבדו. מי מחזיר כעת את הסירה?', 'axarEy SeSnEy hayeladIm avrU, yEled exAd xazAr vehamevugAr hariSOn avAr levadO. mI maxzIr ka' + "'" + 'Et Et hasirA?', 'הילד השני שחיכה בגדה השנייה מחזיר את הסירה כדי לאסוף את הילד הראשון.',
         'הילד השני מחזיר את הסירה לגדה הראשונה', ['המבוגר חוזר מיד לגדה הראשונה', 'הסירה שטה חזרה ריקה מעצמה', 'אף אחד לא חוזר יותר']),
        ('g_2a_2k_total', 'כמה חציות נהר במינימום צריך כדי להעביר שני מבוגרים ושני ילדים בסירה של מאה קילוגרם?', 'kAma xaciyOt nahAr baminImum carIx kedEy leha' + "'" + 'avIr SnEy mevugarIm uSnEy yeladIm besirA Sel me' + "'" + 'A kilogrAm?', '4 חציות לכל מבוגר + חצייה אחרונה לשני הילדים: 4 + 4 + 1 = 9 חציות.',
         'תשע חציות', ['שבע חציות', 'אחת עשרה חציות', 'חמש חציות']),
        ('g_island_help', 'כיצד עוזר אי ביניים במרכז הנהר בחידות חצייה עם קונפליקטים מרובים?', 'keycAd ozEr I beynAyim bemerkAz hanahAr bexidOt xaciyA Im konflIktim merubIm?', 'אי ביניים משמש תחנת מעבר שלישית שבה אפשר להניח פריט בלי להשאירו עם אויבו.',
         'מאפשר להוריד פריט זמנית ולמנוע קונפליקט', ['מקטין את מספר המקומות בסירה', 'אסור להשאיר עליו אף פריט', 'מכפיל את משקל הנוסעים']),
        ('g_cargo_100', 'סירה נושאת עד מאה קילוגרם מטען. יש חבילות של שבעים, חמישים וארבעים קילוגרם. אילו שתיים נכנסות יחד?', 'sirA nosEt Ad me' + "'" + 'A kilogrAm mit' + "'" + 'An. yES xavilOt Sel Siv' + "'" + 'Im, xamiSIm ve' + "'" + 'arba' + "'" + 'Im kilogrAm. Eylu StAyim nixnasOt yAxad?', '40 + 50 = 90 ק״ג ≤ 100 ק״ג; כל זוג אחר עובר את 100 ק״ג.',
         'חבילה של ארבעים וחבילה של חמישים קילוגרמים', ['חבילה של שבעים וחבילה של ארבעים קילוגרמים', 'שלוש חבילות יחד בסירה', 'חבילה של שבעים וחבילה של חמישים קילוגרמים']),
        ('g_4_friends_boat2', 'משיט ושלושה נוסעים חוצים בסירה לשניים. כמה חציות נדרשות?', 'masIt uSloSA nos' + "'" + 'Im xocIm besirA liSnAyim. kAma xaciyOt nidraSOt?', 'הלוך, חזור, הלוך, חזור, הלוך — 5 חציות.',
         'חמש חציות', ['שלוש חציות: הלוך, חזור והלוך', 'שבע חציות', 'ארבע חציות']),
        ('g_1a_2k_total', 'כמה חציות במינימום צריך להעברת מבוגר אחד ושני ילדים בסירה של מאה קילוגרם?', 'kAma xaciyOt baminImum carIx leha' + "'" + 'avarAt mevugAr exAd uSnEy yeladIm besirA Sel me' + "'" + 'A kilogrAm?', '1.שני ילדים←, 2.ילד→, 3.מבוגר←, 4.ילד→, 5.שני ילדים← — 5 חציות.',
         'חמש חציות', ['שבע חציות', 'תשע חציות', 'ארבע חציות']),
        ('g_3a_2k_total', 'כמה חציות במינימום צריך להעברת שלושה מבוגרים ושני ילדים בסירה של מאה קילוגרם?', 'kAma xaciyOt baminImum carIx leha' + "'" + 'avarAt SloSA mevugarIm uSnEy yeladIm besirA Sel me' + "'" + 'A kilogrAm?', '4 חציות לכל מבוגר (3 × 4 = 12) ועוד חצייה אחרונה לשני הילדים = 13 חציות.',
         'שלוש עשרה חציות', ['תשע חציות', 'אחת עשרה חציות', 'שבע חציות']),
        ('g_guard_rule', 'בחידת רועים וזאבים, מדוע חשוב שרועה לא יישאר במיעוט מול הזאבים באף גדה?', 'bexidAt ro' + "'" + 'Im uze' + "'" + 'evIm, madU' + "'" + 'a xaSUv Sero' + "'" + 'E lO yiSa' + "'" + 'Er bemi' + "'" + 'Ut mUl haze' + "'" + 'evIm be' + "'" + 'Af gadA?', 'כל עוד יש לפחות מספר שווה של רועים וזאבים, הרועים שומרים על השקט ומונעים תקיפה.',
         'רועה אחד שומר על הקבוצה שלא ייווצר רוב לזאבים', ['שני המבוגרים עוברים יחד', 'הסירה שטה חזרה ריקה מעצמה', 'אף אחד לא חוזר יותר']),
    ]
    for grp, text, sound, clue, ans, others in rc_big:
        register(ans, others)
        add('river_crossing', '2', grp, 'river_crossing', text, sound, clue, ans, others)

    rc_teen = [
        ('t_3s_3w_moves', 'בחידת שלושה רועים ושלושה זאבים בסירה לשניים, מהו מספר החציות המינימלי?', 'bexidAt SloSA ro' + "'" + 'Im uSloSA ze' + "'" + 'evIm besirA liSnAyim, mAhu mispAr haxaciyOt haminimAli?', 'לפי חיפוש רוחב מלא (BFS), הפתרון המינימלי ל־3 רועים ו־3 זאבים הוא בדיוק 11 חציות.',
         'אחת עשרה חציות', ['שבע חציות', 'תשע חציות', 'שלוש עשרה חציות']),
        ('t_3s_3w_open', 'בפתיחת חידת שלושה רועים ושלושה זאבים בסירה לשניים, אילו נוסעים חוקי להעביר ראשונים?', 'biftixAt xidAt SloSA ro' + "'" + 'Im uSloSA ze' + "'" + 'evIm besirA liSnAyim, Eylu nos' + "'" + 'Im xukI leha' + "'" + 'avIr riSonIm?', 'שני רועים אסור (יישאר רועה 1 מול 3 זאבים) — מותר שני זאבים או רועה אחד וזאב אחד.',
         'שני זאבים או רועה אחד וזאב אחד', ['שני רועים יחד', 'רועה אחד לבדו', 'שלושה זאבים יחד']),
        ('t_4s_4w_impossible', 'האם ניתן לפתור חידת ארבעה רועים וארבעה זאבים בסירה לשניים בלי אי ביניים?', 'ha' + "'" + 'Im nitAn liftOr xidAt arba' + "'" + 'A ro' + "'" + 'Im ve' + "'" + 'arba' + "'" + 'A ze' + "'" + 'evIm besirA liSnAyim blI I beynAyim?', '4 זוגות בסירה ל־2 ללא אי ביניים היא חידה בלתי פתירה מתמטית; נדרשת סירה ל־3 או אי ביניים.',
         'בלתי אפשרי ללא אי ביניים או סירה לשלושה', ['אפשרי בשבע חציות בלבד', 'אפשרי בתשע חציות', 'אפשרי באחת עשרה חציות']),
        ('t_bridge_1_2_5_10', 'ארבעה מטיילים חוצים גשר בלילה עם פנס אחד, שניים בכל פעם. זמניהם דקה, שתיים, חמש ועשר דקות. מהו הזמן המינימלי?', 'arba' + "'" + 'A metaylIm xocIm gESer balAyla Im panAs exAd, SnAyim bexOl pA' + "'" + 'am. zmaneyhEm dakA, StAyim, xamES ve' + "'" + 'Eser dakOt. mAhu hazmAn haminimAli?', '1+2 עוברים (2), 1 חוזר (1), 5+10 עוברים (10), 2 חוזר (2), 1+2 עוברים (2): 2+1+10+2+2 = 17 דקות.',
         'שבע עשרה דקות', ['תשע עשרה דקות', 'עשרים ואחת דקות', 'חמש עשרה דקות']),
        ('t_bridge_why_pair', 'מדוע בחידת הגשר והפנס עדיף להעביר יחד את שני האיטיים ביותר במקום שילוו אותם המהיר?', 'madU' + "'" + 'a bexidAt hagESer vehapanAs adIf leha' + "'" + 'avIr yAxad Et SnEy ha' + "'" + 'itiyIm beyotEr bimkOm SeyelavU otAm hamahIr?', 'כש־5 ו־10 הולכים יחד משלמים 10 דקות בלבד במקום 10 + 5 בנפרד.',
         'כך זמן האיטי השני נבלע בזמן האיטי ביותר', ['כי שני האיטיים רצים מהר יותר יחד', 'כי אין צורך בפנס כשהם הולכים יחד', 'כי המהיר ביותר אינו יכול לחצות פעמיים']),
        ('t_bridge_1_2_5_8', 'ארבעה מטיילים חוצים גשר עם פנס בזמנים של דקה, שתיים, חמש ושמונה דקות. מהו הזמן המינימלי?', 'arba' + "'" + 'A metaylIm xocIm gESer Im panAs bizmanIm Sel dakA, StAyim, xamES uSmonE dakOt. mAhu hazmAn haminimAli?', '1+2 (2), 1 חוזר (1), 5+8 (8), 2 חוזר (2), 1+2 (2) = 15 דקות (מהיר יותר מ־17).',
         'חמש עשרה דקות', ['שבע עשרה דקות', 'שמונה עשרה דקות', 'שש עשרה דקות']),
        ('t_bridge_1_3_6_8', 'ארבעה מטיילים חוצים גשר עם פנס בזמנים של דקה, שלוש, שש ושמונה דקות. מהו הזמן המינימלי?', 'arba' + "'" + 'A metaylIm xocIm gESer Im panAs bizmanIm Sel dakA, SalOS, SES uSmonE dakOt. mAhu hazmAn haminimAli?', '1+3 (3), 1 חוזר (1), 6+8 (8), 3 חוזר (3), 1+3 (3) = 18 דקות (ולא 19).',
         'שמונה עשרה דקות', ['תשע עשרה דקות', 'שבע עשרה דקות', 'עשרים דקות']),
        ('t_bridge_2_3_7_10', 'ארבעה מטיילים חוצים גשר עם פנס בזמנים של שתיים, שלוש, שבע ועשר דקות. מהו הזמן המינימלי?', 'arba' + "'" + 'A metaylIm xocIm gESer Im panAs bizmanIm Sel StAyim, SalOS, SEva ve' + "'" + 'Eser dakOt. mAhu hazmAn haminimAli?', '2+3 (3), 2 חוזר (2), 7+10 (10), 3 חוזר (3), 2+3 (3) = 21 דקות (ולא 24).',
         'עשרים ואחת דקות', ['עשרים וארבע דקות', 'תשע עשרה דקות', 'עשרים דקות']),
        ('t_bridge_step3', 'בחידת הגשר בזמנים דקה, שתיים, חמש ועשר: אחרי שדקה ושתיים עברו ודקה חזר, מי עוברים כעת יחד?', 'bexidAt hagESer bizmanIm dakA, StAyim, xamES ve' + "'" + 'Eser: axarEy SedakA uStAyim avrU vedakA xazAr, mI ovrIm ka' + "'" + 'Et yAxad?', 'בשלב השלישי חוצים יחד שני האיטיים (5 ו־10), ואז 2 שכבר מחכה בצד השני מחזיר את הפנס.',
         'השניים האיטיים ביותר, חמש ועשר דקות', ['המהיר ביותר והאיטי ביותר', 'שלושה אנשים יחד עם הפנס', 'רק אדם אחד עם הפנס']),
        ('t_bridge_1_2_4_8', 'ארבעה מטיילים חוצים גשר עם פנס בזמנים של דקה, שתיים, ארבע ושמונה דקות. מהו הזמן המינימלי?', 'arba' + "'" + 'A metaylIm xocIm gESer Im panAs bizmanIm Sel dakA, StAyim, Arba uSmonE dakOt. mAhu hazmAn haminimAli?', '1+2 (2), 1 חוזר (1), 4+8 (8), 2 חוזר (2), 1+2 (2) = 15 דקות (מהיר מ־16).',
         'חמש עשרה דקות', ['שש עשרה דקות', 'שבע עשרה דקות', 'שמונה עשרה דקות']),
    ]
    for grp, text, sound, clue, ans, others in rc_teen:
        register(ans, others)
        add('river_crossing', '3', grp, 'river_crossing', text, sound, clue, ans, others)

    # 2. TOWER_OF_HANOI (#104) — מגדלי האנוי (טבעות, מצבי התחלה מפוזרים והאנוי קווי)
    th_baby = [
        ('b_bottom_ring', 'כשבונים מגדל מסודר של טבעות, איזו טבעת יושבת למטה בתחתית?', 'kSevonIm migdAl mesudAr Sel taba' + "'" + 'Ot, Eyzo tabA' + "'" + 'at yoSEvet lemAta bataxtIt?', 'הטבעת הגדולה ביותר תמיד בתחתית המגדל.',
         'הטבעת הגדולה ביותר', ['הטבעת הקטנה ביותר']),
        ('b_top_ring', 'כשבונים מגדל מסודר של טבעות, איזו טבעת יושבת למעלה בראש המגדל?', 'kSevonIm migdAl mesudAr Sel taba' + "'" + 'Ot, Eyzo tabA' + "'" + 'at yoSEvet lemAla berOS hamigdAl?', 'הטבעת הקטנה ביותר תמיד בראש המגדל.',
         'הטבעת הקטנה ביותר', ['הטבעת הגדולה ביותר']),
        ('b_no_big_on_small', 'האם מותר להניח טבעת גדולה מעל טבעת קטנה?', 'ha' + "'" + 'Im mutAr lehanI' + "'" + 'ax tabA' + "'" + 'at gdolA me' + "'" + 'Al tabA' + "'" + 'at ktanA?', 'במגדלי האנוי לעולם לא מניחים גדולה על קטנה.',
         'אסור, תמיד קטנה מעל גדולה', ['מותר להניח בכל סדר שרוצים']),
        ('b_one_at_a_time', 'כמה טבעות מותר להרים ולהזיז בצעד אחד?', 'kAma taba' + "'" + 'Ot mutAr leharIm ulehazIz becA' + "'" + 'ad exAd?', 'בכל צעד מזיזים טבעת אחת בלבד.',
         'טבעת אחת בלבד', ['שתי טבעות יחד']),
        ('b_lift_top', 'איזו טבעת מותר להרים מעמוד שיש עליו שתי טבעות?', 'Eyzo tabA' + "'" + 'at mutAr leharIm me' + "'" + 'amUd SeyES alAv StEy taba' + "'" + 'Ot?', 'מותר להרים רק את הטבעת העליונה שנמצאת בראש העמוד.',
         'רק את הטבעת העליונה', ['את הטבעת התחתונה']),
        ('b_where_put', 'לאן מותר להניח טבעת שהרמנו?', 'le' + "'" + 'An mutAr lehanI' + "'" + 'ax tabA' + "'" + 'at SeherAmnu?', 'אפשר להניח על עמוד ריק או מעל טבעת גדולה ממנה.',
         'לכל עמוד ריק או מעל טבעת גדולה יותר', ['רק אל עמוד מלא לגמרי']),
        ('b_two_rings_order', 'יש טבעת גדולה על עמוד היעד וטבעת קטנה לידה על עמוד אחר. כמה צעדים נשארו לסיום?', 'yES tabA' + "'" + 'at gdolA al amUd hayA' + "'" + 'ad vetabA' + "'" + 'at ktanA leyadA al amUd axEr. kAma ce' + "'" + 'adIm niS' + "'" + 'arU lasiyUm?', 'צעד אחד בלבד: מעבירים את הקטנה מעל הגדולה.',
         'צעד אחד', ['שלושה צעדים']),
        ('b_three_middle', 'במגדל של שלוש טבעות, איזו טבעת יושבת באמצע בין הגדולה לקטנה?', 'bemigdAl Sel SalOS taba' + "'" + 'Ot, Eyzo tabA' + "'" + 'at yoSEvet ba' + "'" + 'Emca bEyn hagdolA laktanA?', 'במגדל מסודר הסדר מלמטה למעלה הוא גדולה, בינונית וקטנה.',
         'הטבעת הבינונית', ['הטבעת הגדולה ביותר']),
    ]
    for grp, text, sound, clue, ans, others in th_baby:
        register(ans, others)
        add('tower_of_hanoi', '0', grp, 'tower_of_hanoi', text, sound, clue, ans, others)

    th_little = [
        ('l_2_rings_moves', 'כמה צעדים במינימום צריך כדי להעביר מגדל של שתי טבעות מעמוד א לעמוד ג?', 'kAma ce' + "'" + 'adIm baminImum carIx kedEy leha' + "'" + 'avIr migdAl Sel StEy taba' + "'" + 'Ot me' + "'" + 'amUd Alef le' + "'" + 'amUd gImel?', '1.קטנה לאמצע, 2.גדולה ליעד, 3.קטנה ליעד — 3 צעדים.',
         'שלושה צעדים', ['שני צעדים', 'ארבעה צעדים']),
        ('l_3_rings_moves', 'כמה צעדים במינימום צריך כדי להעביר מגדל קלאסי של שלוש טבעות מעמוד א לעמוד ג?', 'kAma ce' + "'" + 'adIm baminImum carIx kedEy leha' + "'" + 'avIr migdAl klAsi Sel SalOS taba' + "'" + 'Ot me' + "'" + 'amUd Alef le' + "'" + 'amUd gImel?', '2 בחזקת 3 פחות 1 = 7 צעדים.',
         'שבעה צעדים', ['חמישה צעדים', 'תשעה צעדים']),
        ('l_3_rings_first', 'במגדל של שלוש טבעות על עמוד א שצריך להעביר לעמוד ג, מהו הצעד האופטימלי הראשון?', 'bemigdAl Sel SalOS taba' + "'" + 'Ot al amUd Alef SecarIx leha' + "'" + 'avIr le' + "'" + 'amUd gImel, mAhu hacA' + "'" + 'ad ha' + "'" + 'optimAli hariSOn?', 'למספר אי־זוגי של טבעות (3), מעבירים את הקטנה תחילה ישירות לעמוד היעד.',
         'להעביר את הטבעת הקטנה ישר לעמוד היעד', ['להעביר את הטבעת הגדולה קודם', 'להעביר את הטבעת הקטנה לעמוד העזר האמצעי']),
        ('l_2_rings_first', 'במגדל של שתי טבעות על עמוד א שצריך להעביר לעמוד ג, לאן מעבירים קודם את הקטנה?', 'bemigdAl Sel StEy taba' + "'" + 'Ot al amUd Alef SecarIx leha' + "'" + 'avIr le' + "'" + 'amUd gImel, le' + "'" + 'An ma' + "'" + 'avirIm kOdem Et haktanA?', 'מעבירים את הקטנה לעמוד האמצעי כדי לפנות את הגדולה לעמוד היעד.',
         'להעביר את הטבעת הקטנה לעמוד העזר האמצעי', ['להעביר את הטבעת הקטנה ישר לעמוד היעד', 'להעביר שתי טבעות יחד']),
        ('l_scattered_1', 'הטבעת הגדולה והבינונית כבר על עמוד היעד, והקטנה על עמוד א. כמה צעדים לסיום?', 'hatabA' + "'" + 'at hagdolA vehabeynonIt kvAr al amUd hayA' + "'" + 'ad, vehaktanA al amUd Alef. kAma ce' + "'" + 'adIm lasiyUm?', 'רק להניח את הקטנה מעל הבינונית — צעד אחד.',
         'צעד אחד', ['שני צעדים', 'שלושה צעדים']),
        ('l_scattered_2', 'הטבעת הגדולה כבר על עמוד ג, הבינונית על עמוד א והקטנה על עמוד ב. כמה צעדים לסיום?', 'hatabA' + "'" + 'at hagdolA kvAr al amUd gImel, habeynonIt al amUd Alef vehaktanA al amUd bEt. kAma ce' + "'" + 'adIm lasiyUm?', '1.בינונית ל־ג׳, 2.קטנה ל־ג׳ — שני צעדים בלבד.',
         'שני צעדים', ['צעד אחד', 'ארבעה צעדים']),
        ('l_scattered_3', 'הטבעת הגדולה כבר על עמוד ג, והקטנה מונחת מעל הבינונית על עמוד א. כמה צעדים לסיום?', 'hatabA' + "'" + 'at hagdolA kvAr al amUd gImel, vehaktanA munAxat me' + "'" + 'Al habeynonIt al amUd Alef. kAma ce' + "'" + 'adIm lasiyUm?', '1.קטנה ל־ב׳, 2.בינונית ל־ג׳, 3.קטנה ל־ג׳ — 3 צעדים.',
         'שלושה צעדים', ['שני צעדים', 'חמישה צעדים']),
        ('l_legal_check', 'על עמוד ב מונחת טבעת גדולה, ורוצים להעביר אליו טבעת קטנה. האם הצעד חוקי?', 'al amUd bEt munAxat tabA' + "'" + 'at gdolA, verocIm leha' + "'" + 'avIr elAv tabA' + "'" + 'at ktanA. ha' + "'" + 'Im hacA' + "'" + 'ad xukI?', 'מותר להניח טבעת קטנה מעל טבעת גדולה.',
         'מותר, כי הטבעת הקטנה מונחת מעל הגדולה', ['אסור, כי שתי טבעות על אותו עמוד אסורות', 'אסור להעביר לעמוד האמצעי']),
        ('l_1_ring_moves', 'כמה צעדים צריך כדי להעביר טבעת אחת בלבד מעמוד א לעמוד ג?', 'kAma ce' + "'" + 'adIm carIx kedEy leha' + "'" + 'avIr tabA' + "'" + 'at axAt bilvAd me' + "'" + 'amUd Alef le' + "'" + 'amUd gImel?', 'טבעת אחת עוברת בצעד אחד בלבד.',
         'צעד אחד', ['שני צעדים', 'שלושה צעדים']),
        ('l_3_rings_mid', 'במגדל של שלוש טבעות, הטבעת הגדולה עברה לעמוד היעד והשתיים הקטנות מונחות בערימה על עמוד העזר. כמה צעדים נשארו?', 'bemigdAl Sel SalOS taba' + "'" + 'Ot, hatabA' + "'" + 'at hagdolA avrA le' + "'" + 'amUd hayA' + "'" + 'ad vehaStAyim haktanOt munaxOt ba' + "'" + 'aremA al amUd ha' + "'" + 'Ezer. kAma ce' + "'" + 'adIm niS' + "'" + 'arU?', 'נשאר להעביר מגדל של שתי טבעות — 3 צעדים.',
         'שלושה צעדים', ['צעד אחד', 'שבעה צעדים']),
    ]
    for grp, text, sound, clue, ans, others in th_little:
        register(ans, others)
        add('tower_of_hanoi', '1', grp, 'tower_of_hanoi', text, sound, clue, ans, others)

    th_big = [
        ('g_4_rings_moves', 'כמה צעדים במינימום צריך כדי להעביר מגדל קלאסי של ארבע טבעות מעמוד א לעמוד ג?', 'kAma ce' + "'" + 'adIm baminImum carIx kedEy leha' + "'" + 'avIr migdAl klAsi Sel arbA taba' + "'" + 'Ot me' + "'" + 'amUd Alef le' + "'" + 'amUd gImel?', '7 צעדים ל־3 עליונות + 1 לגדולה + 7 חזרה = 15 צעדים.',
         'חמישה עשר צעדים', ['שנים עשר צעדים', 'שישה עשר צעדים', 'שבעה צעדים']),
        ('g_4_rings_plan', 'כדי לפנות את הטבעת הרביעית הגדולה ביותר לעמוד היעד, מהו השלב הראשון ההכרחי?', 'kedEy lefanOt Et hatabA' + "'" + 'at harevi' + "'" + 'It hagdolA beyotEr le' + "'" + 'amUd hayA' + "'" + 'ad, mAhu haSalAv hariSOn hahexrexI?', 'חייבים לפנות קודם את שלוש הטבעות העליונות אל עמוד העזר.',
         'להעביר קודם את שלוש הטבעות העליונות לעמוד העזר', ['להזיז את הטבעת התחתונה לפני כולן', 'להפוך את כל העמוד', 'להוציא שתי טבעות מהלוח']),
        ('g_4_rings_first', 'במגדל של ארבע טבעות על עמוד א שיעדו עמוד ג, לאן מעבירים בצעד הראשון את הטבעת הקטנה?', 'bemigdAl Sel arbA taba' + "'" + 'Ot al amUd Alef Seya' + "'" + 'adO amUd gImel, le' + "'" + 'An ma' + "'" + 'avirIm bacA' + "'" + 'ad hariSOn Et hatabA' + "'" + 'at haktanA?', 'למספר זוגי של טבעות (4), הצעד האופטימלי הראשון הוא אל עמוד העזר האמצעי.',
         'להעביר את הטבעת הקטנה לעמוד העזר האמצעי', ['להעביר את הטבעת הקטנה ישר לעמוד היעד', 'להעביר את הטבעת הגדולה קודם', 'להעביר שתי טבעות יחד']),
        ('g_doubling_rule', 'אם העברת שלוש טבעות לוקחת שבעה צעדים, איך מחשבים את מספר הצעדים לארבע טבעות?', 'Im ha' + "'" + 'avarAt SalOS taba' + "'" + 'Ot lokAxat Siv' + "'" + 'A ce' + "'" + 'adIm, Eyx mexaSvIm Et mispAr hace' + "'" + 'adIm le' + "'" + 'arbA taba' + "'" + 'Ot?', 'מעבירים 3 טבעות לעזר (7), מזיזים את הגדולה (1), ומחזירים 3 טבעות (7): כפול 2 ועוד 1.',
         'מכפילים בשתיים ומוסיפים אחת', ['מוסיפים שתיים בלבד', 'מחלקים בשתיים', 'מוסיפים חמש תמיד']),
        ('g_4_after_big', 'במגדל ארבע טבעות, הטבעת הגדולה כבר הגיעה לעמוד היעד ושלוש הטבעות האחרות עומדות בערימה על עמוד העזר. כמה צעדים נשארו?', 'bemigdAl arbA taba' + "'" + 'Ot, hatabA' + "'" + 'at hagdolA kvAr higI' + "'" + 'a le' + "'" + 'amUd hayA' + "'" + 'ad veSlOS hataba' + "'" + 'Ot ha' + "'" + 'axerOt omdOt ba' + "'" + 'aremA al amUd ha' + "'" + 'Ezer. kAma ce' + "'" + 'adIm niS' + "'" + 'arU?', 'נשאר להעביר מגדל של 3 טבעות = 7 צעדים.',
         'שבעה צעדים', ['שלושה צעדים', 'חמישה עשר צעדים', 'שמונה צעדים']),
        ('g_4_before_big', 'במגדל ארבע טבעות, העברתם כבר שלוש טבעות לעמוד העזר והגדולה עדיין על עמוד א. כמה צעדים נשארו עד הסיום?', 'bemigdAl arbA taba' + "'" + 'Ot, he' + "'" + 'evartEm kvAr SalOS taba' + "'" + 'Ot le' + "'" + 'amUd ha' + "'" + 'Ezer vehagdolA adAyin al amUd Alef. kAma ce' + "'" + 'adIm niS' + "'" + 'arU Ad hasiyUm?', 'צעד 1 לגדולה ועוד 7 צעדים ל־3 העליונות = 8 צעדים.',
         'שמונה צעדים', ['שבעה צעדים', 'תשעה צעדים', 'עשרה צעדים']),
        ('g_scattered_4_two_done', 'במגדל ארבע טבעות, שתי הטבעות הגדולות כבר מסודרות על עמוד ג ושתי הקטנות בערימה על עמוד א. כמה צעדים נשארו?', 'bemigdAl arbA taba' + "'" + 'Ot, StEy hataba' + "'" + 'Ot hagdolOt kvAr mesudarOt al amUd gImel uStEy haktanOt ba' + "'" + 'aremA al amUd Alef. kAma ce' + "'" + 'adIm niS' + "'" + 'arU?', 'נשאר להעביר מגדל של 2 טבעות = 3 צעדים.',
         'שלושה צעדים', ['שני צעדים', 'חמישה צעדים', 'שבעה צעדים']),
        ('g_big_move_count', 'בפתרון אופטימלי של מגדלי האנוי עם ארבע טבעות, כמה פעמים זזה הטבעת הגדולה ביותר?', 'befitrOn optimAli Sel migdelEy hanOy Im arbA taba' + "'" + 'Ot, kAma pe' + "'" + 'amIm zAza hatabA' + "'" + 'at hagdolA beyotEr?', 'בפתרון האופטימלי הטבעת הגדולה ביותר עוברת ישירות אל היעד פעם אחת בלבד.',
         'צעד אחד', ['שני צעדים', 'ארבעה צעדים', 'שמונה צעדים']),
        ('g_second_big_moves', 'בפתרון אופטימלי של שלוש טבעות, כמה פעמים זזה הטבעת הבינונית?', 'befitrOn optimAli Sel SalOS taba' + "'" + 'Ot, kAma pe' + "'" + 'amIm zAza hatabA' + "'" + 'at habeynonIt?', 'הבינונית זזה פעמיים: פעם לעמוד העזר ופעם לעמוד היעד.',
         'שני צעדים', ['צעד אחד', 'ארבעה צעדים', 'שלושה צעדים']),
        ('g_smallest_moves_3', 'בפתרון אופטימלי של שלוש טבעות, כמה פעמים זזה הטבעת הקטנה ביותר?', 'befitrOn optimAli Sel SalOS taba' + "'" + 'Ot, kAma pe' + "'" + 'amIm zAza hatabA' + "'" + 'at haktanA beyotEr?', 'במגדל של 3 טבעות, הקטנה זזה בכל צעד אי־זוגי (1, 3, 5, 7) — 4 פעמים.',
         'ארבעה צעדים', ['שלושה צעדים', 'שני צעדים', 'שבעה צעדים']),
    ]
    for grp, text, sound, clue, ans, others in th_big:
        register(ans, others)
        add('tower_of_hanoi', '2', grp, 'tower_of_hanoi', text, sound, clue, ans, others)

    th_teen = [
        ('t_5_rings_moves', 'כמה צעדים במינימום צריך להעברת מגדל קלאסי של חמש טבעות?', 'kAma ce' + "'" + 'adIm baminImum carIx leha' + "'" + 'avarAt migdAl klAsi Sel xamES taba' + "'" + 'Ot?', '2 בחזקת 5 פחות 1 = 31 צעדים (15 + 1 + 15).',
         'שלושים ואחד צעדים', ['שלושים ושניים צעדים', 'עשרים ותשעה צעדים', 'חמישה עשר צעדים']),
        ('t_6_rings_moves', 'כמה צעדים במינימום צריך להעברת מגדל קלאסי של שש טבעות?', 'kAma ce' + "'" + 'adIm baminImum carIx leha' + "'" + 'avarAt migdAl klAsi Sel SES taba' + "'" + 'Ot?', '2 בחזקת 6 פחות 1 = 63 צעדים (31 + 1 + 31).',
         'שישים ושלושה צעדים', ['שישים וארבעה צעדים', 'ארבעים ושמונה צעדים', 'שלושים ואחד צעדים']),
        ('t_classic_formula', 'מהי הנוסחה הכללית למספר הצעדים המינימלי במגדלי האנוי הקלאסיים?', 'mahI hanusxA haklalIt lemispAr hace' + "'" + 'adIm haminimAli bemigdelEy hanOy haklasiyIm?', 'לכל n טבעות נדרשים בדיוק 2 בחזקת n פחות 1 צעדים.',
         'שתיים בחזקת מספר הטבעות פחות אחת', ['מספר הטבעות כפול שלוש', 'מספר הטבעות בריבוע', 'שלוש בחזקת מספר הטבעות פחות אחת']),
        ('t_linear_rule', 'מהו החוק המיוחד בגרסת האנוי קווי (שכנים בלבד)?', 'mAhu haxOk hameyuxAd begirsAt hanOy kavI SxenIm bilvAd?', 'בהאנוי קווי מותר להזיז טבעת רק לעמוד סמוך (א׳↔ב׳↔ג׳) ולא לדלג מקצה לקצה.',
         'רק אל עמוד שכן, בלי לדלג מקצה לקצה', ['רק מקצה לקצה בלי לגעת באמצע', 'מותר להניח גדולה על קטנה', 'מזיזים שלוש טבעות בכל צעד']),
        ('t_linear_1_ring', 'בהאנוי קווי (שכנים בלבד), כמה צעדים צריך כדי להעביר טבעת אחת מעמוד א לעמוד ג?', 'behanOy kavI SxenIm bilvAd, kAma ce' + "'" + 'adIm carIx kedEy leha' + "'" + 'avIr tabA' + "'" + 'at axAt me' + "'" + 'amUd Alef le' + "'" + 'amUd gImel?', 'חייבים לעבור דרך האמצע: א׳ → ב׳ → ג׳ = 2 צעדים (3 בחזקת 1 פחות 1).',
         'שני צעדים', ['צעד אחד', 'שלושה צעדים', 'ארבעה צעדים']),
        ('t_linear_2_rings', 'בהאנוי קווי (שכנים בלבד), כמה צעדים במינימום צריך להעברת שתי טבעות מעמוד א לעמוד ג?', 'behanOy kavI SxenIm bilvAd, kAma ce' + "'" + 'adIm baminImum carIx leha' + "'" + 'avarAt StEy taba' + "'" + 'Ot me' + "'" + 'amUd Alef le' + "'" + 'amUd gImel?', '3 בחזקת 2 פחות 1 = 8 צעדים (לעומת 3 בגרסה הקלאסית).',
         'שמונה צעדים', ['שלושה צעדים', 'שישה צעדים', 'תשעה צעדים']),
        ('t_linear_3_rings', 'בהאנוי קווי (שכנים בלבד), כמה צעדים במינימום צריך להעברת שלוש טבעות מעמוד א לעמוד ג?', 'behanOy kavI SxenIm bilvAd, kAma ce' + "'" + 'adIm baminImum carIx leha' + "'" + 'avarAt SalOS taba' + "'" + 'Ot me' + "'" + 'amUd Alef le' + "'" + 'amUd gImel?', '3 בחזקת 3 פחות 1 = 26 צעדים (הפתרון מבקר בכל 27 המצבים החוקיים!).',
         'עשרים ושישה צעדים', ['שבעה צעדים', 'עשרים ושבעה צעדים', 'שמונה עשר צעדים']),
        ('t_linear_formula', 'מהי הנוסחה למספר הצעדים המינימלי בהאנוי קווי (שכנים בלבד) מקצה לקצה?', 'mahI hanusxA lemispAr hace' + "'" + 'adIm haminimAli behanOy kavI SxenIm bilvAd mikacE lekacE?', 'בהאנוי קווי הפתרון האופטימלי עובר בכל 3 בחזקת n המצבים ולכן דורש 3 בחזקת n פחות 1 צעדים.',
         'שלוש בחזקת מספר הטבעות פחות אחת', ['שתיים בחזקת מספר הטבעות פחות אחת', 'מספר הטבעות כפול שלוש', 'מספר הטבעות בריבוע']),
        ('t_linear_route', 'בהאנוי קווי, כיצד עוברת הטבעת הגדולה ביותר מעמוד א לעמוד ג?', 'behanOy kavI, keycAd ovEret hatabA' + "'" + 'at hagdolA beyotEr me' + "'" + 'amUd Alef le' + "'" + 'amUd gImel?', 'אי אפשר לדלג, לכן הגדולה עוברת קודם לאמצע (אחרי ששאר הטבעות ב־ג׳) ואז ל־ג׳ (אחרי ששאר הטבעות ב־א׳).',
         'עובר דרך העמוד האמצעי: אמצע ואז יעד', ['קופץ ישירות מעמוד א לעמוד ג', 'בלתי אפשרי להגיע לעמוד היעד', 'מזיזים שלוש טבעות בכל צעד']),
        ('t_5_rings_first', 'במגדל קלאסי של חמש טבעות על עמוד א שיעדו עמוד ג, לאן מעבירים בצעד הראשון את הטבעת הקטנה?', 'bemigdAl klAsi Sel xamES taba' + "'" + 'Ot al amUd Alef Seya' + "'" + 'adO amUd gImel, le' + "'" + 'An ma' + "'" + 'avirIm bacA' + "'" + 'ad hariSOn Et hatabA' + "'" + 'at haktanA?', '5 הוא מספר אי־זוגי, לכן הצעד האופטימלי הראשון הוא להעביר את הקטנה ישירות לעמוד היעד.',
         'להעביר את הטבעת הקטנה ישר לעמוד היעד', ['להעביר את הטבעת הקטנה לעמוד העזר האמצעי', 'להעביר את הטבעת הגדולה קודם', 'להעביר שתי טבעות יחד']),
    ]
    # Remove parentheses from text in th_teen!
    for i in range(len(th_teen)):
        grp, text, sound, clue, ans, others = th_teen[i]
        text = text.replace('(שכנים בלבד)', 'שכנים בלבד')
        th_teen[i] = (grp, text, sound, clue, ans, others)
    for grp, text, sound, clue, ans, others in th_teen:
        register(ans, others)
        add('tower_of_hanoi', '3', grp, 'tower_of_hanoi', text, sound, clue, ans, others)

    # 3. MAGIC_SQUARES (#106) — ריבועי קסם (3x3, 4x4, מספרים שליליים וטרנספורמציות)
    ms_little = [
        ('l_15_row1', 'בריבוע קסם שסכום הקסם שלו חמש עשרה, בשורה מופיעים שמונה ואחת. מה המספר החסר?', 'beribU' + "'" + 'a kEsem SesxUm hakEsem SelO xamES esrE, baSurA mofi' + "'" + 'Im SmOne ve' + "'" + 'axAt. mA hamispAr haxasEr?', '8 + 1 = 9; 15 פחות 9 = 6.',
         'המספר שש', ['המספר חמש', 'המספר שבע']),
        ('l_15_row2', 'בריבוע קסם שסכום הקסם שלו חמש עשרה, בשורה מופיעים ארבע ותשע. מה המספר החסר?', 'beribU' + "'" + 'a kEsem SesxUm hakEsem SelO xamES esrE, baSurA mofi' + "'" + 'Im Arba vetESa. mA hamispAr haxasEr?', '4 + 9 = 13; 15 פחות 13 = 2.',
         'המספר שתיים', ['המספר שלוש', 'המספר ארבע']),
        ('l_15_row3', 'בריבוע קסם שסכום הקסם שלו חמש עשרה, בשורה מופיעים שלוש וחמש. מה המספר החסר?', 'beribU' + "'" + 'a kEsem SesxUm hakEsem SelO xamES esrE, baSurA mofi' + "'" + 'Im SalOS vexamES. mA hamispAr haxasEr?', '3 + 5 = 8; 15 פחות 8 = 7.',
         'המספר שבע', ['המספר שש', 'המספר שמונה']),
        ('l_15_diag', 'בריבוע קסם שסכום הקסם שלו חמש עשרה, באלכסון מופיעים שמונה וחמש. מה המספר החסר?', 'beribU' + "'" + 'a kEsem SesxUm hakEsem SelO xamES esrE, ba' + "'" + 'alaxsOn mofi' + "'" + 'Im SmOne vexamES. mA hamispAr haxasEr?', '8 + 5 = 13; 15 פחות 13 = 2.',
         'המספר שתיים', ['המספר אחת', 'המספר שלוש']),
        ('l_15_col', 'בריבוע קסם שסכום הקסם שלו חמש עשרה, בטור מופיעים שמונה ושלוש. מה המספר החסר?', 'beribU' + "'" + 'a kEsem SesxUm hakEsem SelO xamES esrE, batUr mofi' + "'" + 'Im SmOne veSalOS. mA hamispAr haxasEr?', '8 + 3 = 11; 15 פחות 11 = 4.',
         'המספר ארבע', ['המספר חמש', 'המספר שלוש']),
        ('l_12_row', 'בריבוע קסם שסכום הקסם שלו שתים עשרה, בשורה מופיעים שבע ואפס. מה המספר החסר?', 'beribU' + "'" + 'a kEsem SesxUm hakEsem SelO StEym esrE, baSurA mofi' + "'" + 'Im SEva ve' + "'" + 'Efes. mA hamispAr haxasEr?', '7 + 0 = 7; 12 פחות 7 = 5.',
         'המספר חמש', ['המספר ארבע', 'המספר שש']),
        ('l_18_row', 'בריבוע קסם שסכום הקסם שלו שמונה עשרה, בשורה מופיעים תשע ושתיים. מה המספר החסר?', 'beribU' + "'" + 'a kEsem SesxUm hakEsem SelO SmonE esrE, baSurA mofi' + "'" + 'Im tESa uStAyim. mA hamispAr haxasEr?', '9 + 2 = 11; 18 פחות 11 = 7.',
         'המספר שבע', ['המספר שש', 'המספר שמונה']),
        ('l_15_center', 'בריבוע קסם של המספרים אחת עד תשע שסכומו חמש עשרה, איזה מספר יושב בדיוק במרכז?', 'beribU' + "'" + 'a kEsem Sel hamisparIm axAt Ad tESa SesxumO xamES esrE, Eyze mispAr yoSEv bediyUk bamerkAz?', 'במרכז ריבוע קסם 1–9 תמיד יושב המספר 5 (שליש מ־15).',
         'המספר חמש', ['המספר ארבע', 'המספר שש']),
        ('l_12_col', 'בריבוע קסם שסכום הקסם שלו שתים עשרה, בטור מופיעים שלוש ושמונה. מה המספר החסר?', 'beribU' + "'" + 'a kEsem SesxUm hakEsem SelO StEym esrE, batUr mofi' + "'" + 'Im SalOS uSmOne. mA hamispAr haxasEr?', '3 + 8 = 11; 12 פחות 11 = 1.',
         'המספר אחת', ['המספר שתיים', 'המספר אפס']),
        ('l_18_col', 'בריבוע קסם שסכום הקסם שלו שמונה עשרה, בטור מופיעים עשר וחמש. מה המספר החסר?', 'beribU' + "'" + 'a kEsem SesxUm hakEsem SelO SmonE esrE, batUr mofi' + "'" + 'Im Eser vexamES. mA hamispAr haxasEr?', '10 + 5 = 15; 18 פחות 15 = 3.',
         'המספר שלוש', ['המספר שתיים', 'המספר ארבע']),
    ]
    for grp, text, sound, clue, ans, others in ms_little:
        register(ans, others)
        add('magic_squares', '1', grp, 'magic_squares', text, sound, clue, ans, others)

    ms_big = [
        ('g_infer_21', 'בריבוע קסם שלוש על שלוש, שורה שלמה מכילה עשר, שלוש ושמונה. מהו סכום הקסם של הלוח?', 'beribU' + "'" + 'a kEsem SalOS al SalOS, SurA SlemA mexilA Eser, SalOS uSmOne. mAhu sxUm hakEsem Sel halU' + "'" + 'ax?', '10 + 3 + 8 = 21 (זהו ריבוע הקסם של 3–11).',
         'המספר עשרים ואחת', ['המספר חמש עשרה', 'המספר שמונה עשרה', 'המספר עשרים וארבע']),
        ('g_solve_21', 'בריבוע קסם שבו סכום השורה השלמה הוא עשרים ואחת, בטור מופיעים עשר וחמש. מה המספר החסר בטור?', 'beribU' + "'" + 'a kEsem SebO sxUm haSurA haSlemA hU esrIm ve' + "'" + 'axAt, batUr mofi' + "'" + 'Im Eser vexamES. mA hamispAr haxasEr batUr?', '10 + 5 = 15; 21 פחות 15 = 6.',
         'המספר שש', ['המספר שבע', 'המספר חמש', 'המספר שמונה']),
        ('g_infer_30_evens', 'בריבוע קסם של המספרים הזוגיים שתיים עד שמונה עשרה, האלכסון מכיל שש עשרה, עשר וארבע. מהו סכום הקסם?', 'beribU' + "'" + 'a kEsem Sel hamisparIm hazugiyIm StAyim Ad SmonE esrE, ha' + "'" + 'alaxsOn mexIl SES esrE, Eser ve' + "'" + 'Arba. mAhu sxUm hakEsem?', '16 + 10 + 4 = 30.',
         'המספר שלושים', ['המספר עשרים וארבע', 'המספר שלושים ושש', 'המספר עשרים ושמונה']),
        ('g_solve_30', 'בריבוע קסם שסכומו שלושים, שורה מכילה שמונה עשרה ושמונה. מה המספר החסר?', 'beribU' + "'" + 'a kEsem SesxumO SloSIm, SurA mexilA SmonE esrE uSmOne. mA hamispAr haxasEr?', '18 + 8 = 26; 30 פחות 26 = 4.',
         'המספר ארבע', ['המספר שש', 'המספר שתיים', 'המספר שמונה']),
        ('g_center_rule', 'בכל ריבוע קסם שלוש על שלוש, מה הקשר הקבוע בין המספר במרכז לבין סכום הקסם?', 'bexOl ribU' + "'" + 'a kEsem SalOS al SalOS, mA hakESer hakavU' + "'" + 'a bEyn hamispAr bamerkAz levEyn sxUm hakEsem?', 'תמיד המספר האמצעי שווה לשליש מסכום הקסם (למשל 5 מתוך 15, 7 מתוך 21, 10 מתוך 30).',
         'שליש מסכום הקסם', ['חצי מסכום הקסם', 'כפול מסכום הקסם', 'תמיד הספרה אחת']),
        ('g_center_21', 'מהו המספר במרכז ריבוע קסם שלוש על שלוש שסכום הקסם שלו עשרים ואחת?', 'mAhu hamispAr bemerkAz ribU' + "'" + 'a kEsem SalOS al SalOS SesxUm hakEsem SelO esrIm ve' + "'" + 'axAt?', '21 לחלק ל־3 = 7.',
         'המספר שבע', ['המספר שש', 'המספר שמונה', 'המספר תשע']),
        ('g_infer_42', 'בריבוע קסם של המספרים עשר עד שמונה עשרה, שורה אחת היא שבע עשרה, עשר וחמש עשרה. מהו סכום הקסם?', 'beribU' + "'" + 'a kEsem Sel hamisparIm Eser Ad SmonE esrE, SurA axAt hI SvA esrE, Eser vexamES esrE. mAhu sxUm hakEsem?', '17 + 10 + 15 = 42 (והמרכז הוא 14).',
         'המספר ארבעים ושתיים', ['המספר שלושים ושש', 'המספר שלושים ושמונה', 'המספר שלושים']),
        ('g_solve_42', 'בריבוע קסם שסכומו ארבעים ושתיים, בטור מופיעים שמונה עשרה וארבע עשרה. מה המספר החסר?', 'beribU' + "'" + 'a kEsem SesxumO arba' + "'" + 'Im uStAyim, batUr mofi' + "'" + 'Im SmonE esrE ve' + "'" + 'arbA esrE. mA hamispAr haxasEr?', '18 + 14 = 32; 42 פחות 32 = 10.',
         'המספר עשר', ['המספר אחת עשרה', 'המספר שתים עשרה', 'המספר תשע']),
        ('g_two_step_21', 'בריבוע קסם שורה ראשונה היא עשר, חמש ושש. בשורה השנייה מופיעים שלוש ושבע. מה המספר החסר בשורה השנייה?', 'beribU' + "'" + 'a kEsem SurA riSonA hI Eser, xamES veSES. baSurA haSniyA mofi' + "'" + 'Im SalOS veSEva. mA hamispAr haxasEr baSurA haSniyA?', 'סכום הקסם מהשורה הראשונה הוא 10+5+6 = 21; 21 פחות (3+7) = 11.',
         'המספר אחת עשרה', ['המספר עשר', 'המספר שתים עשרה', 'המספר תשע']),
        ('g_center_from_diag', 'באלכסון של ריבוע קסם שלוש על שלוש מופיעים שמונה, חמש ושתיים. מהו סכום הקסם?', 'ba' + "'" + 'alaxsOn Sel ribU' + "'" + 'a kEsem SalOS al SalOS mofi' + "'" + 'Im SmOne, xamES uStAyim. mAhu sxUm hakEsem?', '8 + 5 + 2 = 15.',
         'המספר חמש עשרה', ['המספר שתים עשרה', 'המספר שמונה עשרה', 'המספר עשרים ואחת']),
    ]
    for grp, text, sound, clue, ans, others in ms_big:
        register(ans, others)
        add('magic_squares', '2', grp, 'magic_squares', text, sound, clue, ans, others)

    ms_teen = [
        ('t_4x4_sum', 'בריבוע קסם ארבע על ארבע של המספרים אחת עד שש עשרה, מהו סכום הקסם של כל שורה?', 'beribU' + "'" + 'a kEsem Arba al Arba Sel hamisparIm axAt Ad SES esrE, mAhu sxUm hakEsem Sel kOl SurA?', 'סכום 1 עד 16 הוא 136; מחלקים ל־4 שורות שוות: 136 ÷ 4 = 34.',
         'המספר שלושים וארבע', ['המספר שלושים ושתיים', 'המספר שלושים ושש', 'המספר שלושים ושמונה']),
        ('t_4x4_row1', 'בריבוע קסם ארבע על ארבע שסכומו שלושים וארבע, בשורה מופיעים שש עשרה, שלוש ושתיים. מה המספר החסר?', 'beribU' + "'" + 'a kEsem Arba al Arba SesxumO SloSIm ve' + "'" + 'Arba, baSurA mofi' + "'" + 'Im SES esrE, SalOS uStAyim. mA hamispAr haxasEr?', '16 + 3 + 2 = 21; 34 פחות 21 = 13.',
         'המספר שלוש עשרה', ['המספר שתים עשרה', 'המספר ארבע עשרה', 'המספר אחת עשרה']),
        ('t_4x4_row2', 'בריבוע קסם ארבע על ארבע שסכומו שלושים וארבע, בשורה מופיעים חמש, עשר ואחת עשרה. מה המספר החסר?', 'beribU' + "'" + 'a kEsem Arba al Arba SesxumO SloSIm ve' + "'" + 'Arba, baSurA mofi' + "'" + 'Im xamES, Eser ve' + "'" + 'axAt esrE. mA hamispAr haxasEr?', '5 + 10 + 11 = 26; 34 פחות 26 = 8.',
         'המספר שמונה', ['המספר שבע', 'המספר תשע', 'המספר שש']),
        ('t_4x4_shift', 'בריבוע קסם ארבע על ארבע של המספרים שתיים עד שבע עשרה, מהו סכום הקסם החדש?', 'beribU' + "'" + 'a kEsem Arba al Arba Sel hamisparIm StAyim Ad SvA esrE, mAhu sxUm hakEsem haxadAS?', 'הוסיפו 1 לכל משבצת, ולכן לכל שורה של 4 תאים נוספו 4: 34 + 4 = 38.',
         'המספר שלושים ושמונה', ['המספר שלושים וארבע', 'המספר שלושים ושש', 'המספר ארבעים ושתיים']),
        ('t_neg_sum', 'בריבוע קסם שלוש על שלוש המשתמש במספרים ממינוס ארבע עד פלוס ארבע, מהו סכום הקסם?', 'beribU' + "'" + 'a kEsem SalOS al SalOS hamiStamES bemisparIm mimInus Arba Ad plUs Arba, mAhu sxUm hakEsem?', 'המספרים מתאזנים בזוגות נגדיים סביב 0, ולכן סכום הקסם הוא 0.',
         'המספר אפס', ['המספר אחת', 'המספר מינוס אחת', 'המספר שלוש']),
        ('t_neg_row1', 'בריבוע קסם עם שליליים שסכומו אפס, בשורה מופיעים שלוש ומינוס ארבע. מה המספר החסר?', 'beribU' + "'" + 'a kEsem Im SliliyIm SesxumO Efes, baSurA mofi' + "'" + 'Im SalOS umInus Arba. mA hamispAr haxasEr?', '3 + (−4) = −1; כדי להגיע ל־0 חסר +1.',
         'המספר אחת', ['המספר מינוס אחת', 'המספר אפס', 'המספר שתיים']),
        ('t_neg_row2', 'בריבוע קסם עם שליליים שסכומו אפס, בשורה מופיעים מינוס שלוש וארבע. מה המספר החסר?', 'beribU' + "'" + 'a kEsem Im SliliyIm SesxumO Efes, baSurA mofi' + "'" + 'Im mInus SalOS ve' + "'" + 'Arba. mA hamispAr haxasEr?', '(−3) + 4 = +1; כדי להגיע ל־0 חסר −1.',
         'המספר מינוס אחת', ['המספר אחת', 'המספר מינוס שתיים', 'המספר אפס']),
        ('t_shift_3x3', 'בריבוע קסם שלוש על שלוש שסכומו חמש עשרה, הוסיפו ארבע לכל משבצת. מהו סכום הקסם החדש?', 'beribU' + "'" + 'a kEsem SalOS al SalOS SesxumO xamES esrE, hosIfu Arba lexOl miSbEcet. mAhu sxUm hakEsem haxadAS?', 'בכל שורה יש 3 משבצות, ולכן הסכום גדל ב־3 × 4 = 12: 15 + 12 = 27.',
         'המספר עשרים ושבע', ['המספר עשרים ואחת', 'המספר שלושים', 'המספר עשרים וארבע']),
        ('t_scale_3x3', 'בריבוע קסם שלוש על שלוש שסכומו חמש עשרה, הכפילו כל משבצת בשתיים. מהו סכום הקסם החדש?', 'beribU' + "'" + 'a kEsem SalOS al SalOS SesxumO xamES esrE, hixpIlu kOl miSbEcet biStAyim. mAhu sxUm hakEsem haxadAS?', 'הכפלת כל המספרים ב־2 מכפילה את סכום כל שורה ב־2: 15 × 2 = 30.',
         'המספר שלושים', ['המספר עשרים ושבע', 'המספר שלושים וארבע', 'המספר עשרים וארבע']),
        ('t_center_27', 'מהו המספר במרכז ריבוע קסם שלוש על שלוש שסכום הקסם שלו עשרים ושבע?', 'mAhu hamispAr bemerkAz ribU' + "'" + 'a kEsem SalOS al SalOS SesxUm hakEsem SelO esrIm veSEva?', 'המרכז שווה תמיד לשליש מסכום הקסם: 27 ÷ 3 = 9.',
         'המספר תשע', ['המספר שמונה', 'המספר שבע', 'המספר עשר']),
    ]
    for grp, text, sound, clue, ans, others in ms_teen:
        register(ans, others)
        add('magic_squares', '3', grp, 'magic_squares', text, sound, clue, ans, others)


def puzzles_symmetry_rhymes(previews):
    choice_ipa = {
        # Matchsticks (#107)
        'שלושה מקלות': 'SloSA maklOt',
        'ארבעה מקלות': 'arba' + "'" + 'A maklOt',
        'חמישה מקלות': 'xamiSA maklOt',
        'שישה מקלות': 'SiSA maklOt',
        'שבעה מקלות': 'Siv' + "'" + 'A maklOt',
        'שמונה מקלות': 'SmonA maklOt',
        'שנים עשר מקלות': 'SnEym asAr maklOt',
        'ששה עשר מקלות': 'SiSA asAr maklOt',
        'עשרה מקלות': 'asarA maklOt',
        'שני מקלות': 'SnEy maklOt',
        'הספרה שמונה': 'hasifrA SmOne',
        'הספרה תשע': 'hasifrA tESa',
        'הספרה שש': 'hasifrA SES',
        'הספרה חמש': 'hasifrA xamES',
        'הספרה אפס': 'hasifrA Efes',
        'הספרה אחת': 'hasifrA axAt',
        'הספרה שלוש': 'hasifrA SalOS',
        'הספרה שבע': 'hasifrA SEva',
        'שש פחות שלוש שווה שלוש': 'SES paxOt SalOS SavE SalOS',
        'תשע ועוד שלוש שווה שלוש': 'tESa ve' + "'" + 'Od SalOS SavE SalOS',
        'חמש פחות שלוש שווה שלוש': 'xamES paxOt SalOS SavE SalOS',
        'שלוש ועוד שלוש שווה שש': 'SalOS ve' + "'" + 'Od SalOS SavE SES',
        'שלוש ועוד שתיים שווה חמש': 'SalOS ve' + "'" + 'Od StAyim SavE xamES',
        'שתיים ועוד שתיים שווה שש': 'StAyim ve' + "'" + 'Od StAyim SavE SES',
        'חמש ועוד שלוש שווה שמונה': 'xamES ve' + "'" + 'Od SalOS SavE SmOne',
        'שלוש ועוד שלוש שווה שש': 'SalOS ve' + "'" + 'Od SalOS SavE SES',
        'שלוש ועוד שתיים שווה שמונה': 'SalOS ve' + "'" + 'Od StAyim SavE SmOne',
        'שמונה פחות ארבע שווה ארבע': 'SmOne paxOt Arba SavE Arba',
        'שש ועוד ארבע שווה עשר': 'SES ve' + "'" + 'Od Arba SavE Eser',
        'תשע פחות ארבע שווה ארבע': 'tESa paxOt Arba SavE Arba',
        'חמש ועוד ארבע שווה ארבע': 'xamES ve' + "'" + 'Od Arba SavE Arba',
        'תשע פחות שבע שווה שתיים': 'tESa paxOt SEva SavE StAyim',
        'חמש ועוד שבע שווה שתיים': 'xamES ve' + "'" + 'Od SEva SavE StAyim',
        'שש פחות שבע שווה שתיים': 'SES paxOt SEva SavE StAyim',
        'שמונה פחות שבע שווה שתיים': 'SmOne paxOt SEva SavE StAyim',
        'שמונה פחות שלוש שווה חמש': 'SmOne paxOt SalOS SavE xamES',
        'תשע פחות שלוש שווה חמש': 'tESa paxOt SalOS SavE xamES',
        'שש ועוד שלוש שווה חמש': 'SES ve' + "'" + 'Od SalOS SavE xamES',
        'אפס ועוד שלוש שווה חמש': 'Efes ve' + "'" + 'Od SalOS SavE xamES',
        'תשע פחות שלוש שווה שש': 'tESa paxOt SalOS SavE SES',
        'חמש פחות שלוש שווה שש': 'xamES paxOt SalOS SavE SES',
        'שמונה פחות שלוש שווה שש': 'SmOne paxOt SalOS SavE SES',
        'שש ועוד שלוש שווה שש': 'SES ve' + "'" + 'Od SalOS SavE SES',
        'שמונה עשרה פחות תשע שווה תשע': 'SmonE esrE paxOt tESa SavE tESa',
        'שמונה עשרה פחות שש שווה שש': 'SmonE esrE paxOt SES SavE SES',
        'שמונה עשרה פחות שמונה שווה שש': 'SmonE esrE paxOt SmOne SavE SES',
        'שש עשרה פחות תשע שווה שש': 'SES esrE paxOt tESa SavE SES',
        'שש פחות אחת שווה חמש': 'SES paxOt axAt SavE xamES',
        'תשע פחות אחת שווה חמש': 'tESa paxOt axAt SavE xamES',
        'אפס פחות אחת שווה חמש': 'Efes paxOt axAt SavE xamES',
        'שמונה פחות שבע שווה חמש': 'SmOne paxOt SEva SavE xamES',
        'שני הפתרונות נכונים: שמונה פחות ארבע או אפס ועוד ארבע': 'SnEy hapitronOt nexonIm: SmOne paxOt Arba O Efes ve' + "'" + 'Od Arba',
        'רק שמונה פחות ארבע שווה ארבע נכון': 'rAk SmOne paxOt Arba SavE Arba naxOn',
        'רק אפס ועוד ארבע שווה ארבע נכון': 'rAk Efes ve' + "'" + 'Od Arba SavE Arba naxOn',
        'אי אפשר לתקן במקל אחד': 'I efSAr letakEn bemakEl exAd',
        'תשע פחות ארבע שווה חמש': 'tESa paxOt Arba SavE xamES',
        'שמונה פחות ארבע שווה שלוש': 'SmOne paxOt Arba SavE SalOS',
        'חמש ועוד ארבע שווה שלוש': 'xamES ve' + "'" + 'Od Arba SavE SalOS',
        'שש פחות ארבע שווה חמש': 'SES paxOt Arba SavE xamES',
        'שבע ועוד שתיים שווה תשע': 'SEva ve' + "'" + 'Od StAyim SavE tESa',
        'אחת ועוד שמונה שווה תשע': 'axAt ve' + "'" + 'Od SmOne SavE tESa',
        'שבע ועוד שש שווה תשע': 'SEva ve' + "'" + 'Od SES SavE tESa',
        'אחת ועוד חמש שווה תשע': 'axAt ve' + "'" + 'Od xamES SavE tESa',
        'שלוש עשרה פחות חמש שווה שמונה': 'SlOS esrE paxOt xamES SavE SmOne',
        'שלוש עשרה ועוד ארבע שווה שמונה': 'SlOS esrE ve' + "'" + 'Od Arba SavE SmOne',
        'שתיים עשרה פחות חמש שווה שמונה': 'StEym esrE paxOt xamES SavE SmOne',
        'חמש עשרה פחות ארבע שווה שמונה': 'xamES esrE paxOt Arba SavE SmOne',
        'אפס ועוד תשע שווה תשע': 'Efes ve' + "'" + 'Od tESa SavE tESa',
        'שש ועוד תשע שווה תשע': 'SES ve' + "'" + 'Od tESa SavE tESa',
        'שמונה ועוד אפס שווה תשע': 'SmOne ve' + "'" + 'Od Efes SavE tESa',
        'תשע ועוד תשע שווה תשע': 'tESa ve' + "'" + 'Od tESa SavE tESa',
        'בונים פירמידה תלת ממדית של ארבעה משולשים': 'bonIm piramIda tlAt meymadIt Sel arba' + "'" + 'A meSulaSIm',
        'אי אפשר ליצור יותר משני משולשים': 'I efSAr licOr yotEr miSnEy meSulaSIm',
        'שוברים כל מקל לשניים': 'SovrIm kOl makEl liSnAyim',
        'מניחים את כל המקלות בשורה ישרה': 'menixIm Et kOl hamaklOt beSurA yeSarA',
        'מסירים שני מקלות פנימיים סמוכים ומקבלים ריבוע גדול וריבוע קטן': 'mesirIm SnEy maklOt pnimiyIm smuxIm umekablIm ribU' + "'" + 'a gadOl veribU' + "'" + 'a katAn',
        'מסירים את כל ארבעת המקלות הפנימיים': 'mesirIm Et kOl arba' + "'" + 'At hamaklOt hapnimiyIm',
        'מסירים שני מקלות חיצוניים מאותה פינה': 'mesirIm SnEy maklOt xiconiyIm me' + "'" + 'otA pinA',
        'מוסיפים עוד ארבעה מקלות': 'mosifIm Od arba' + "'" + 'A maklOt',
        'חוסכים צלע משותפת בין שתי צורות סמוכות': 'xosxIm cEla meSutEfet bEyn StEy curOt smuxOt',
        'כל מקל מתארך כפליים': 'kOl makEl mit' + "'" + 'arEx kiflAyim',
        'אפשר לוותר על פינות הצורה': 'efSAr levatEr al pinOt hacurA',
        'המקלות הופכים לעיגולים': 'hamaklOt hofxIm le' + "'" + 'igulIm',
        'פלוס מאבד את המקל האנכי והופך למינוס': 'plUs me' + "'" + 'abEd Et hamakEl ha' + "'" + 'anaxI vehofEx lemInus',
        'פלוס הופך לסימן כפל': 'plUs hofEx lesimAn kEfel',
        'פלוס הופך לספרה אחת': 'plUs hofEx lasifrA axAt',
        'אי אפשר לשנות סימן פעולה': 'I efSAr leSanOt simAn pe' + "'" + 'ulA',
        'שלושה ריבועים נפרדים של שנים עשר מקלות בסך הכול': 'SloSA ribu' + "'" + 'Im nifradIm Sel SnEym asAr maklOt besAx hakOl',
        'חמישה ריבועים': 'xamiSA ribu' + "'" + 'Im',
        'ריבוע אחד בלבד': 'ribU' + "'" + 'a exAd bilvAd',
        'שני משולשים בלבד': 'SnEy meSulaSIm bilvAd',
        # Symmetry (#95)
        'פרפר עם שתי כנפיים זהות': 'parpAr Im StEy knafAyim zehOt',
        'נעל אחת במבט מהצד': 'nA' + "'" + 'al axAt bemabAt mehacAd',
        'לב שלם ומאוזן': 'lEv SalEm ume' + "'" + 'uzAn',
        'דגל מתנופף לצד אחד': 'dEgel mitnofEf lecAd exAd',
        'הכנף הימנית תמונת מראה של השמאלית': 'hakanAf hayemanIt tmunAt mar' + "'" + 'A Sel hasmalIt',
        'הכנף הימנית זהה בלי היפוך': 'hakanAf hayemanIt zehA blI hipUx',
        'שתי כנפיים בגדלים שונים לגמרי': 'StEy knafAyim bigdalIm SonIm legamrEy',
        'חץ שפונה שמאלה': 'xEc SeponE smOla',
        'חץ שפונה ימינה': 'xEc SeponE yemIna',
        'חץ שפונה למעלה': 'xEc SeponE lemAla',
        'חץ שפונה למטה': 'xEc SeponE lemAta',
        'משבצת צמודה לקו המראה בצד השני באותו צבע': 'miSbEcet cmudA lekAv hamar' + "'" + 'A bacAd haSenI be' + "'" + 'otO cEva',
        'משבצת רחוקה בקצה הלוח': 'miSbEcet rexokA bikcE halU' + "'" + 'ax',
        'משבצת בצבע אחר לגמרי': 'miSbEcet becEva axEr legamrEy',
        'במרחק זהה מקו המראה בצד הנגדי': 'bemerxAk zehE mikAv hamar' + "'" + 'A bacAd hanegdI',
        'צמודה לקו המראה': 'cmudA lekAv hamar' + "'" + 'A',
        'שורה אחת גבוה יותר': 'SurA axAt gavO' + "'" + 'a yotEr',
        'עץ האשוח משתקף הפוך כלפי מטה במים': 'Ec ha' + "'" + 'aSU' + "'" + 'ax miStakEf hafUx klapEy mAta bamAyim',
        'עץ האשוח עומד ישר כלפי מעלה גם במים': 'Ec ha' + "'" + 'aSU' + "'" + 'ax omEd yaSAr klapEy mAla gAm bamAyim',
        'עץ האשוח נעלם לגמרי': 'Ec ha' + "'" + 'aSU' + "'" + 'ax ne' + "'" + 'elAm legamrEy',
        'ימין ושמאל מתחלפים, למעלה ולמטה נשארים': 'yamIn usmOl mitxalfIm, lemAla ulemAta niS' + "'" + 'arIm',
        'למעלה ולמטה מתחלפים, ימין ושמאל נשארים': 'lemAla ulemAta mitxalfIm, yamIn usmOl niS' + "'" + 'arIm',
        'כלום לא משתנה בכלל': 'klUm lO miStanE bixlAl',
        'הצורה מסתובבת רבע סיבוב': 'hacurA mistovEvet rEva sivUv',
        'ציר סימטריה אחד': 'cIr simEtrya exAd',
        'שני צירי סימטריה': 'SnEy cirEy simEtrya',
        'שלושה צירי סימטריה': 'SloSA cirEy simEtrya',
        'ארבעה צירי סימטריה': 'arba' + "'" + 'A cirEy simEtrya',
        'חמישה צירי סימטריה': 'xamiSA cirEy simEtrya',
        'שישה צירי סימטריה': 'SiSA cirEy simEtrya',
        'אינסוף צירי סימטריה': 'eynsOf cirEy simEtrya',
        'אפס צירי סימטריה': 'Efes cirEy simEtrya',
        'משולש שונה צלעות': 'meSulAS SonE cla' + "'" + 'Ot',
        'ריבוע': 'ribU' + "'" + 'a',
        'מלבן': 'malbEn',
        'עיגול': 'igUl',
        'רק האלכסון שמחבר בין הקודקודים הנגדיים': 'rAk ha' + "'" + 'alaxsOn SemexabEr bEyn hakodkodIm hanegdiyIm',
        'קו אלכסוני במלבן שאינו ריבוע': 'kAv alaxsonI bemalbEn Se' + "'" + 'eynO ribU' + "'" + 'a',
        'אין קו קיפול חופף': 'Eyn kAv kipUl xofEf',
        'ארבעה רבעים סימטריים סביב שני צירים': 'arba' + "'" + 'A reva' + "'" + 'Im simEtriyim svIv SnEy cirIm',
        'שני חצאים בלבד': 'SnEy xaca' + "'" + 'Im bilvAd',
        'שלושה חלקים בלבד': 'SloSA xalakIm bilvAd',
        'רבע אחד שאינו משתקף': 'rEva exAd Se' + "'" + 'eynO miStakEf',
        'סימטריה סיבובית בלי ציר מראה': 'simEtrya sivuvIt blI cIr mar' + "'" + 'A',
        'ארבעה צירי מראה בלי סיבוב': 'arba' + "'" + 'A cirEy mar' + "'" + 'A blI sivUv',
        'אין לה שום סימטריה כלל': 'Eyn lA SUm simEtrya klAl',
        'ציר מראה אנכי אחד בלבד': 'cIr mar' + "'" + 'A anaxI exAd bilvAd',
        'תשעים מעלות, רבע סיבוב': 'tiS' + "'" + 'Im ma' + "'" + 'alOt, rEva sivUv',
        'מאה ושמונים מעלות בלבד': 'me' + "'" + 'A uSmonIm ma' + "'" + 'alOt bilvAd',
        'שישים מעלות': 'SiSIm ma' + "'" + 'alOt',
        'ארבעים וחמש מעלות': 'arba' + "'" + 'Im vexamES ma' + "'" + 'alOt',
        'אפס צירי מראה וסימטריה סיבובית של מאה ושמונים מעלות': 'Efes cirEy mar' + "'" + 'A vesimEtrya sivuvIt Sel me' + "'" + 'A uSmonIm ma' + "'" + 'alOt',
        'שני צירי מראה אלכסוניים': 'SnEy cirEy mar' + "'" + 'A alaxsoniyIm',
        'ארבעה צירי מראה': 'arba' + "'" + 'A cirEy mar' + "'" + 'A',
        'ציר מראה אופקי אחד': 'cIr mar' + "'" + 'A ofkI exAd',
        'מינוס שלוש, פסיק שתיים': 'mInus SalOS, psIk StAyim',
        'שלוש, פסיק מינוס שתיים': 'SalOS, psIk mInus StAyim',
        'מינוס שלוש, פסיק מינוס שתיים': 'mInus SalOS, psIk mInus StAyim',
        'שתיים, פסיק שלוש': 'StAyim, psIk SalOS',
        'הזווית שווה למאה ושמונים מעלות, חצי סיבוב': 'hazavIt SavA leme' + "'" + 'A uSmonIm ma' + "'" + 'alOt, xacI sivUv',
        'רבע סיבוב בלבד': 'rEva sivUv bilvAd',
        'סיבוב מלא של שלוש מאות ושישים בלבד': 'sivUv malE Sel SlOS me' + "'" + 'Ot veSiSIm bilvAd',
        'עשר מעלות': 'Eser ma' + "'" + 'alOt',
        # Rhymes (#35)
        'חיתול': 'xitUl',
        'כלב': 'kElev',
        'דג': 'dAg',
        'ספר': 'sEfer',
        'זר': 'zEr',
        'כובע': 'kOva',
        'סוס': 'sUs',
        'תוף': 'tOf',
        'ענן': 'anAn',
        'חץ': 'xEc',
        'פרח': 'pErax',
        'חלון': 'xalOn',
        'דלת': 'dElet',
        'זית': 'zAyit',
        'שמש': 'SEmeS',
        'חוט': 'xUt',
        'כדור': 'kadUr',
        'קרח': 'kErax',
        'עץ': 'Ec',
        'רוח': 'rU' + "'" + 'ax',
        'אגס': 'agAs',
        'זהב': 'zahAv',
        'ירק': 'yErek',
        'תפוז': 'tapUz',
        'בננה': 'banAna',
        'גנן': 'ganAn',
        'ציפור': 'cipOr',
        'זנב': 'zanAv',
        'שפן': 'SafAn',
        'תנור': 'tanUr',
        'שולחן': 'SulxAn',
        'מגבת': 'magEvet',
        'אוטובוס': 'otobUs',
        'סנדל': 'sandAl',
        'נעל': 'nA' + "'" + 'al',
        'נמל': 'namAl',
        'מדבר': 'midbAr',
        'מנורה': 'menorA',
        'חצר': 'xacEr',
        'סדין': 'sadIn',
        'בריכה': 'brexA',
        'מונית': 'monIt',
        'אופניים': 'ofanAyim',
        'טירה': 'tirA',
        'גלים': 'galIm',
        'כפר': 'kfAr',
        'גינה': 'ginA',
        'רימון': 'rimOn',
        'תפוח': 'tapU' + "'" + 'ax',
        'קנקן': 'kankAn',
        'כיסא': 'kisE',
        'צלחת': 'calAxat',
        'סבון': 'sabOn',
        'מידה': 'midA',
        'כפית': 'kapIt',
        'גלגל': 'galgAl',
        'עיפרון': 'iparOn',
        'משקפיים': 'miSkafAyim',
        'כוס': 'kOs',
        'בלון': 'balOn',
        'בית': 'bAyit',
    }

    def register(ans, others):
        for c in (ans, *others):
            assert c in choice_ipa, f'Missing IPA for choice: {c}'
            previews[c] = choice_ipa[c]

    # 1. MATCHSTICKS (#107) — חידות מקלות (גפרורים) ב-7-segment ובצורות
    ms_little = [
        ('l_square_sticks', 'כמה מקלות שווים צריך כדי לבנות ריבוע אחד?', 'kAma maklOt SavIm carIx kedEy livnOt ribU' + "'" + 'a exAd?', 'לריבוע 4 צלעות שוות, ולכן 4 מקלות.',
         'ארבעה מקלות', ['שלושה מקלות', 'חמישה מקלות']),
        ('l_triangle_sticks', 'כמה מקלות שווים צריך כדי לבנות משולש אחד?', 'kAma maklOt SavIm carIx kedEy livnOt meSulAS exAd?', 'למשולש 3 צלעות, ולכן 3 מקלות.',
         'שלושה מקלות', ['ארבעה מקלות', 'שני מקלות']),
        ('l_two_triangles', 'כמה מקלות צריך כדי לבנות שני משולשים צמודים שחולקים צלע אחת משותפת?', 'kAma maklOt carIx kedEy livnOt SnEy meSulaSIm cmudIm SexolkIm cEla axAt meSutEfet?', '3 מקלות למשולש הראשון ועוד 2 בלבד לשני = 5 מקלות.',
         'חמישה מקלות', ['שישה מקלות', 'ארבעה מקלות']),
        ('l_two_squares', 'כמה מקלות צריך כדי לבנות שני ריבועים צמודים שחולקים צלע משותפת?', 'kAma maklOt carIx kedEy livnOt SnEy ribu' + "'" + 'Im cmudIm SexolkIm cEla meSutEfet?', '4 מקלות לריבוע הראשון ועוד 3 בלבד לשני = 7 מקלות.',
         'שבעה מקלות', ['שמונה מקלות', 'שישה מקלות']),
        ('l_0_plus_mid', 'הספרה אפס בנויה משישה מקלות. אם מוסיפים לה מקל אחד באמצע, איזו ספרה מתקבלת?', 'hasifrA Efes bnuyA miSiSA maklOt. Im mosifIm lA makEl exAd ba' + "'" + 'Emca, Eyzo sifrA mitkabElet?', '0 ועוד קו אמצעי = 8 (שבעה מקלות).',
         'הספרה שמונה', ['הספרה תשע', 'הספרה שש']),
        ('l_7_minus_top', 'הספרה שבע בנויה משלושה מקלות. אם מסירים ממנה את המקל העליון, איזו ספרה מתקבלת?', 'hasifrA SEva bnuyA miSloSA maklOt. Im mesirIm mimEna Et hamakEl ha' + "'" + 'elyOn, Eyzo sifrA mitkabElet?', '7 בלי המקל העליון היא הספרה 1.',
         'הספרה אחת', ['הספרה שלוש', 'הספרה חמש']),
        ('l_8_minus_mid', 'מהספרה שמונה מסירים את המקל האמצעי בלבד. איזו ספרה מתקבלת?', 'mehasifrA SmOne mesirIm Et hamakEl ha' + "'" + 'emca' + "'" + 'I bilvAd. Eyzo sifrA mitkabElet?', '8 בלי הקו האמצעי היא הספרה 0.',
         'הספרה אפס', ['הספרה תשע', 'הספרה שש']),
        ('l_fix_9_3_3', 'בתרגיל ממקלות כתוב תשע פחות שלוש שווה שלוש. מזיזים מקל אחד כדי לתקן. מהו התרגיל הנכון?', 'batargIl mimaklOt katUv tESa paxOt SalOS SavE SalOS. mezizIm makEl exAd kedEy letakEn. mAhu hatargIl hanaxOn?', 'מזיזים את המקל הימני־עליון של 9 לצד שמאל למטה ומקבלים 6: 6 − 3 = 3.',
         'שש פחות שלוש שווה שלוש', ['תשע ועוד שלוש שווה שלוש', 'חמש פחות שלוש שווה שלוש']),
        ('l_fix_3_2_6', 'בתרגיל ממקלות כתוב שלוש ועוד שתיים שווה שש. מזיזים מקל אחד כדי לתקן. מהו התרגיל הנכון?', 'batargIl mimaklOt katUv SalOS ve' + "'" + 'Od StAyim SavE SES. mezizIm makEl exAd kedEy letakEn. mAhu hatargIl hanaxOn?', 'מזיזים את המקל השמאלי־תחתון של 2 לימין ומקבלים 3: 3 + 3 = 6.',
         'שלוש ועוד שלוש שווה שש', ['שלוש ועוד שתיים שווה חמש', 'שתיים ועוד שתיים שווה שש']),
        ('l_fix_3_3_8', 'בתרגיל ממקלות כתוב שלוש ועוד שלוש שווה שמונה. מזיזים מקל אחד כדי לתקן. מהו התרגיל הנכון?', 'batargIl mimaklOt katUv SalOS ve' + "'" + 'Od SalOS SavE SmOne. mezizIm makEl exAd kedEy letakEn. mAhu hatargIl hanaxOn?', 'מזיזים את המקל הימני־עליון של 3 הראשון לצד שמאל ומקבלים 5: 5 + 3 = 8.',
         'חמש ועוד שלוש שווה שמונה', ['שלוש ועוד שלוש שווה שש', 'שלוש ועוד שתיים שווה שמונה']),
    ]
    for grp, text, sound, clue, ans, others in ms_little:
        register(ans, others)
        add('matchsticks', '1', grp, 'matchsticks', text, sound, clue, ans, others)

    ms_big = [
        ('g_fix_6_4_4', 'בתרגיל ממקלות כתוב שש ועוד ארבע שווה ארבע. מעבירים את המקל האנכי של הפלוס אל הספרה שש. איזה תרגיל נכון מתקבל?', 'batargIl mimaklOt katUv SES ve' + "'" + 'Od Arba SavE Arba. ma' + "'" + 'avirIm Et hamakEl ha' + "'" + 'anaxI Sel haplus El hasifrA SES. Eyze targIl naxOn mitkabEl?', 'הפלוס הופך למינוס ו־6 הופך ל־8: 8 − 4 = 4 (וגם 0 + 4 = 4 פתרון תקין!).',
         'שמונה פחות ארבע שווה ארבע', ['שש ועוד ארבע שווה עשר', 'תשע פחות ארבע שווה ארבע', 'חמש ועוד ארבע שווה ארבע']),
        ('g_fix_5_7_2', 'בתרגיל ממקלות כתוב חמש ועוד שבע שווה שתיים. מזיזים מקל אחד מהפלוס כדי לתקן. מהו התרגיל הנכון?', 'batargIl mimaklOt katUv xamES ve' + "'" + 'Od SEva SavE StAyim. mezizIm makEl exAd mehaplus kedEy letakEn. mAhu hatargIl hanaxOn?', 'מעבירים את המקל האנכי של הפלוס אל 5 (הופך ל־9): 9 − 7 = 2.',
         'תשע פחות שבע שווה שתיים', ['חמש ועוד שבע שווה שתיים', 'שש פחות שבע שווה שתיים', 'שמונה פחות שבע שווה שתיים']),
        ('g_fix_9_3_5', 'בתרגיל ממקלות כתוב תשע ועוד שלוש שווה חמש. מזיזים מקל אחד מהפלוס כדי לתקן. מה מתקבל?', 'batargIl mimaklOt katUv tESa ve' + "'" + 'Od SalOS SavE xamES. mezizIm makEl exAd mehaplus kedEy letakEn. mA mitkabEl?', 'הפלוס הופך למינוס ו־9 הופך ל־8: 8 − 3 = 5.',
         'שמונה פחות שלוש שווה חמש', ['תשע פחות שלוש שווה חמש', 'שש ועוד שלוש שווה חמש', 'אפס ועוד שלוש שווה חמש']),
        ('g_fix_5_3_6', 'בתרגיל ממקלות כתוב חמש ועוד שלוש שווה שש. מזיזים מקל אחד כדי לתקן. מהו התרגיל הנכון?', 'batargIl mimaklOt katUv xamES ve' + "'" + 'Od SalOS SavE SES. mezizIm makEl exAd kedEy letakEn. mAhu hatargIl hanaxOn?', 'המקל האנכי של הפלוס עובר לספרה 5 (הופך ל־9): 9 − 3 = 6.',
         'תשע פחות שלוש שווה שש', ['חמש פחות שלוש שווה שש', 'שמונה פחות שלוש שווה שש', 'שש ועוד שלוש שווה שש']),
        ('g_fix_18_9_6', 'בתרגיל דו־ספרתי כתוב שמונה עשרה פחות תשע שווה שש. מזיזים מקל אחד בלבד. מהו התרגיל הנכון?', 'betargIl du-sifratI katUv SmonE esrE paxOt tESa SavE SES. mezizIm makEl exAd bilvAd. mAhu hatargIl hanaxOn?', 'מזיזים מקל אחד בתוך הספרה 6 כדי להפוך אותה ל־9: 18 − 9 = 9.',
         'שמונה עשרה פחות תשע שווה תשע', ['שמונה עשרה פחות שש שווה שש', 'שמונה עשרה פחות שמונה שווה שש', 'שש עשרה פחות תשע שווה שש']),
        ('g_remove_8_1_5', 'בתרגיל ממקלות כתוב שמונה פחות אחת שווה חמש. מסירים מקל אחד בלבד כדי לתקן. מה מתקבל?', 'batargIl mimaklOt katUv SmOne paxOt axAt SavE xamES. mesirIm makEl exAd bilvAd kedEy letakEn. mA mitkabEl?', 'מסירים את המקל הימני־עליון מ־8 ומקבלים 6: 6 − 1 = 5.',
         'שש פחות אחת שווה חמש', ['תשע פחות אחת שווה חמש', 'אפס פחות אחת שווה חמש', 'שמונה פחות שבע שווה חמש']),
        ('g_grid_2x2_count', 'כמה מקלות בונים רשת ריבועית של שתיים על שתיים המכילה ארבעה ריבועים קטנים?', 'kAma maklOt bonIm rESet ribu' + "'" + 'It Sel StAyim al StAyim hamexilA arba' + "'" + 'A ribu' + "'" + 'Im ktanIm?', '8 מקלות במסגרת החיצונית + 4 מקלות בצלב הפנימי = 12 מקלות.',
         'שנים עשר מקלות', ['ששה עשר מקלות', 'שמונה מקלות', 'עשרה מקלות']),
        ('g_3_triangles_row', 'כמה מקלות צריך לשורה של שלושה משולשים צמודים שחולקים שתי צלעות פנימיות?', 'kAma maklOt carIx leSurA Sel SloSA meSulaSIm cmudIm SexolkIm StEy cla' + "'" + 'Ot pnimiyOt?', '3 + 2 + 2 = 7 מקלות בלבד.',
         'שבעה מקלות', ['שמונה מקלות', 'שישה מקלות', 'עשרה מקלות']),
        ('g_plus_to_minus', 'איך משחררים מקל פנוי אחד משלט התרגיל בלי לשנות ספרות?', 'Eyx meSaxrerIm makEl panUy exAd miSElet hatargIl blI leSanOt sfarOt?', 'סימן הפלוס (+) בנוי מ־2 מקלות; הסרת המקל האנכי הופכת אותו למינוס (−) ומשחררת מקל.',
         'פלוס מאבד את המקל האנכי והופך למינוס', ['פלוס הופך לסימן כפל', 'פלוס הופך לספרה אחת', 'אי אפשר לשנות סימן פעולה']),
        ('g_shared_edge_why', 'מדוע בניית צורות צמודות דורשת פחות מקלות מבניית צורות נפרדות?', 'madU' + "'" + 'a bniyAt curOt cmudOt dorESet paxOt maklOt mibniyAt curOt nifradOt?', 'כל צלע משותפת משמשת בו־זמנית שתי צורות סמוכות.',
         'חוסכים צלע משותפת בין שתי צורות סמוכות', ['כל מקל מתארך כפליים', 'אפשר לוותר על פינות הצורה', 'המקלות הופכים לעיגולים']),
    ]
    for grp, text, sound, clue, ans, others in ms_big:
        register(ans, others)
        add('matchsticks', '2', grp, 'matchsticks', text, sound, clue, ans, others)

    ms_teen = [
        ('t_multi_sol_6_4_4', 'בתרגיל שש ועוד ארבע שווה ארבע בהזזת מקל אחד, מהו הפתרון התקין?', 'batargIl SES ve' + "'" + 'Od Arba SavE Arba behazazAt makEl exAd, mAhu hapitrOn hatakIn?', 'בחידות מקלות ייתכנו כמה פתרונות נכונים: גם 8 − 4 = 4 וגם 0 + 4 = 4 מדויקים לחלוטין.',
         'שני הפתרונות נכונים: שמונה פחות ארבע או אפס ועוד ארבע', ['רק שמונה פחות ארבע שווה ארבע נכון', 'רק אפס ועוד ארבע שווה ארבע נכון', 'אי אפשר לתקן במקל אחד']),
        ('t_2move_5_4_3', 'בתרגיל ממקלות כתוב חמש ועוד ארבע שווה שלוש. מזיזים שני מקלות כדי לתקן. מהו התרגיל הנכון?', 'batargIl mimaklOt katUv xamES ve' + "'" + 'Od Arba SavE SalOS. mezizIm SnEy maklOt kedEy letakEn. mAhu hatargIl hanaxOn?', 'מקל מהפלוס עובר ל־5 (9−) ומקל אחד ב־3 זז מפינה ימנית לשמאלית (5): 9 − 4 = 5.',
         'תשע פחות ארבע שווה חמש', ['שמונה פחות ארבע שווה שלוש', 'חמש ועוד ארבע שווה שלוש', 'שש פחות ארבע שווה חמש']),
        ('t_2move_1_6_9', 'בתרגיל ממקלות כתוב אחת ועוד שש שווה תשע. מזיזים שני מקלות כדי לתקן. מהו התרגיל הנכון?', 'batargIl mimaklOt katUv axAt ve' + "'" + 'Od SES SavE tESa. mezizIm SnEy maklOt kedEy letakEn. mAhu hatargIl hanaxOn?', 'מ־6 מעבירים מקל אחד אל 1 (הופך ל־7) ומקל אחד משנה את הנותר ל־2: 7 + 2 = 9.',
         'שבע ועוד שתיים שווה תשע', ['אחת ועוד שמונה שווה תשע', 'שבע ועוד שש שווה תשע', 'אחת ועוד חמש שווה תשע']),
        ('t_2move_13_4_8', 'בתרגיל דו־ספרתי כתוב שלוש עשרה ועוד ארבע שווה שמונה. מזיזים שני מקלות כדי לתקן. מהו התרגיל הנכון?', 'betargIl du-sifratI katUv SlOS esrE ve' + "'" + 'Od Arba SavE SmOne. mezizIm SnEy maklOt kedEy letakEn. mAhu hatargIl hanaxOn?', 'מקל מהפלוס (הופך למינוס) ועוד תזוזה של מקל ב־4 יוצרים 5: 13 − 5 = 8.',
         'שלוש עשרה פחות חמש שווה שמונה', ['שלוש עשרה ועוד ארבע שווה שמונה', 'שתיים עשרה פחות חמש שווה שמונה', 'חמש עשרה פחות ארבע שווה שמונה']),
        ('t_2remove_8_8_9', 'בתרגיל ממקלות כתוב שמונה ועוד שמונה שווה תשע. מסירים שני מקלות כדי לתקן. מה מתקבל?', 'batargIl mimaklOt katUv SmOne ve' + "'" + 'Od SmOne SavE tESa. mesirIm SnEy maklOt kedEy letakEn. mA mitkabEl?', 'מסירים את המקל האמצעי מ־8 הראשון (0) ואת השמאלי־תחתון מ־8 השני (9): 0 + 9 = 9.',
         'אפס ועוד תשע שווה תשע', ['שש ועוד תשע שווה תשע', 'שמונה ועוד אפס שווה תשע', 'תשע ועוד תשע שווה תשע']),
        ('t_6sticks_4tri', 'איך אפשר ליצור ארבעה משולשים שווי צלעות משישה מקלות שווים בלבד?', 'Eyx efSAr licOr arba' + "'" + 'A meSulaSIm SvEy cla' + "'" + 'Ot miSiSA maklOt SavIm bilvAd?', 'במישור אי אפשר, אבל במרחב התלת־ממדי 6 מקלות יוצרים ארבעון (פירמידה משולשת) בעל 4 פאות משולשות!',
         'בונים פירמידה תלת ממדית של ארבעה משולשים', ['אי אפשר ליצור יותר משני משולשים', 'שוברים כל מקל לשניים', 'מניחים את כל המקלות בשורה ישרה']),
        ('t_grid_2x2_remove2', 'ברשת שתיים על שתיים משנים עשר מקלות, איך מסירים שני מקלות בלבד ומשאירים בדיוק שני ריבועים בלי שאריות?', 'berESet StAyim al StAyim miSnEym asAr maklOt, Eyx mesirIm SnEy maklOt bilvAd umaS' + "'" + 'irIm bediyUk SnEy ribu' + "'" + 'Im blI Se' + "'" + 'eriyOt?', 'הסרת שני מקלות פנימיים סמוכים יוצרת ריבוע חיצוני גדול (2×2) וריבוע פנימי אחד (1×1) בלי שאריות.',
         'מסירים שני מקלות פנימיים סמוכים ומקבלים ריבוע גדול וריבוע קטן', ['מסירים את כל ארבעת המקלות הפנימיים', 'מסירים שני מקלות חיצוניים מאותה פינה', 'מוסיפים עוד ארבעה מקלות']),
        ('t_12sticks_3sq', 'משנים עשר מקלות בונים שלושה ריבועים נפרדים בלי צלעות משותפות. כמה מקלות יש בכל ריבוע?', 'miSnEym asAr maklOt bonIm SloSA ribu' + "'" + 'Im nifradIm blI cla' + "'" + 'Ot meSutafOt. kAma maklOt yES bexOl ribU' + "'" + 'a?', '12 לחלק ל־3 ריבועים נפרדים = 4 מקלות לכל ריבוע.',
         'ארבעה מקלות', ['שלושה מקלות', 'חמישה מקלות', 'שישה מקלות']),
        ('t_grid_to_3sq', 'כמה ריבועים זהים לכל היותר ניתן לבנות משנים עשר מקלות בלי צלעות משותפות ובלי שאריות?', 'kAma ribu' + "'" + 'Im zehIm lexOl hayotEr nitAn livnOt miSnEym asAr maklOt blI cla' + "'" + 'Ot meSutafOt uvlI Se' + "'" + 'eriyOt?', 'בלי צלעות משותפות כל ריבוע צורך 4 מקלות, ולכן 12 ÷ 4 = 3 ריבועים נפרדים.',
         'שלושה ריבועים נפרדים של שנים עשר מקלות בסך הכול', ['חמישה ריבועים', 'ריבוע אחד בלבד', 'שני משולשים בלבד']),
        ('t_digit_max_sticks', 'איזו ספרה בודדת בתצוגת שבעה מקלות משתמשת במספר המקלות הגדול ביותר?', 'Eyzo sifrA bodEdet bitcugAt Siv' + "'" + 'A maklOt miStamESet bemispAr hamaklOt hagadOl beyotEr?', 'הספרה 8 מדליקה את כל 7 המקלות.',
         'הספרה שמונה', ['הספרה תשע', 'הספרה אפס', 'הספרה שש']),
    ]
    for grp, text, sound, clue, ans, others in ms_teen:
        register(ans, others)
        add('matchsticks', '3', grp, 'matchsticks', text, sound, clue, ans, others)

    # 2. SYMMETRY (#95) — השלמת סימטריה, שיקוף במראה, צירי סימטריה וסימטריה סיבובית
    sym_baby = [
        ('b_butterfly_shoe', 'איזו תמונה סימטרית עם שני צדדים תואמים כמו במראה?', 'Eyzo tmunA simEtrit Im SnEy cdadIm to' + "'" + 'amIm kmO bamar' + "'" + 'A?', 'לפרפר שתי כנפיים סימטריות זו מול זו.',
         'פרפר עם שתי כנפיים זהות', ['נעל אחת במבט מהצד']),
        ('b_heart_flag', 'איזו צורה אפשר לקפל לשני חצאים שווים בדיוק?', 'Eyzo curA efSAr lekapEl liSnEy xaca' + "'" + 'Im SavIm bediyUk?', 'לב שלם מתקפל בדיוק לחצי סימטרי.',
         'לב שלם ומאוזן', ['דגל מתנופף לצד אחד']),
        ('b_wing_mirror', 'ציירנו את הכנף השמאלית של פרפר ליד קו המראה. איך צריכה להיראות הכנף הימנית?', 'ciyArnu Et hakanAf hasmalIt Sel parpAr leyAd kAv hamar' + "'" + 'A. Eyx crixA lehera' + "'" + 'Ot hakanAf hayemanIt?', 'במראה הצד השני הוא השתקפות הפוכה של הצד הראשון.',
         'הכנף הימנית תמונת מראה של השמאלית', ['הכנף הימנית זהה בלי היפוך']),
        ('b_square_sym', 'איזו צורה סימטרית לחלוטין מכל צדדיה, ריבוע או נעל אחת במבט מהצד?', 'Eyzo curA simEtrit laxalutIn mikOl cdadEha, ribU' + "'" + 'a O nA' + "'" + 'al axAt bemabAt mehacAd?', 'ריבוע סימטרי מכל צדדיו.',
         'ריבוע', ['נעל אחת במבט מהצד']),
        ('b_circle_sym', 'איזו צורה סימטרית בכל קיפול דרך המרכז, עיגול או דגל מתנופף לצד אחד?', 'Eyzo curA simEtrit bexOl kipUl dErex hamerkAz, igUl O dEgel mitnofEf lecAd exAd?', 'עיגול סימטרי בכל כיוון.',
         'עיגול', ['דגל מתנופף לצד אחד']),
        ('b_arrow_mirror', 'חץ פונה ימינה מול מראה אנכית. לאן יפנה החץ שבתוך המראה?', 'xEc ponE yemIna mUl mar' + "'" + 'A anaxIt. le' + "'" + 'An yifnE haxEc SebetOx hamar' + "'" + 'A?', 'מראה אנכית הופכת ימין לשמאל.',
         'חץ שפונה שמאלה', ['חץ שפונה ימינה']),
        ('b_arrow_left_mirror', 'חץ פונה שמאלה מול מראה אנכית. לאן יפנה החץ שבתוך המראה?', 'xEc ponE smOla mUl mar' + "'" + 'A anaxIt. le' + "'" + 'An yifnE haxEc SebetOx hamar' + "'" + 'A?', 'מראה אנכית הופכת שמאל לימין.',
         'חץ שפונה ימינה', ['חץ שפונה שמאלה']),
        ('b_near_mirror', 'צבענו משבצת צמודה לקו המראה בצד אחד. איזו משבצת נצבע בצד השני?', 'cavAnu miSbEcet cmudA lekAv hamar' + "'" + 'A becAd exAd. Eyzo miSbEcet nicbA bacAd haSenI?', 'המשבצת המשתקפת תמיד צמודה לקו המראה בצד השני באותו צבע.',
         'משבצת צמודה לקו המראה בצד השני באותו צבע', ['משבצת רחוקה בקצה הלוח']),
    ]
    for grp, text, sound, clue, ans, others in sym_baby:
        register(ans, others)
        add('symmetry', '0', grp, 'symmetry', text, sound, clue, ans, others)

    sym_little = [
        ('l_vertical_right', 'חץ אדום מצביע ימינה ליד ציר מראה אנכי. לאן מצביעה ההשתקפות שלו?', 'xEc adOm macbI' + "'" + 'a yemIna leyAd cIr mar' + "'" + 'A anaxI. le' + "'" + 'An macbi' + "'" + 'A hahiStakfUt SelO?', 'שיקוף בציר אנכי הופך ימין לשמאל.',
         'חץ שפונה שמאלה', ['חץ שפונה ימינה', 'חץ שפונה למעלה']),
        ('l_vertical_up', 'חץ ירוק מצביע ישר למעלה ליד ציר מראה אנכי. לאן מצביעה ההשתקפות שלו?', 'xEc yarOk macbI' + "'" + 'a yaSAr lemAla leyAd cIr mar' + "'" + 'A anaxI. le' + "'" + 'An macbi' + "'" + 'A hahiStakfUt SelO?', 'ציר אנכי אינו הופך למעלה ולמטה — החץ ממשיך להצביע למעלה.',
         'חץ שפונה למעלה', ['חץ שפונה למטה', 'חץ שפונה שמאלה']),
        ('l_grid_distance', 'ברשת משבצות צבענו משבצת במרחק שתי משבצות מקו המראה. היכן נצבע את ההשתקפות?', 'berESet miSbacOt cavAnu miSbEcet bemerxAk StEy miSbacOt mikAv hamar' + "'" + 'A. heyxAn nicbA Et hahiStakfUt?', 'המרחק מקו המראה תמיד נשמר זהה בדיוק בצד הנגדי.',
         'במרחק זהה מקו המראה בצד הנגדי', ['צמודה לקו המראה', 'שורה אחת גבוה יותר']),
        ('l_grid_adjacent', 'צבענו משבצת כחולה צמודה ממש לקו המראה האנכי. מה נצבע בצד השני?', 'cavAnu miSbEcet kxulA cmudA mamAS lekAv hamar' + "'" + 'A ha' + "'" + 'anaxI. mA nicbA bacAd haSenI?', 'משבצת צמודה לקו המראה בצד השני באותו צבע כחול.',
         'משבצת צמודה לקו המראה בצד השני באותו צבע', ['משבצת רחוקה בקצה הלוח', 'משבצת בצבע אחר לגמרי']),
        ('l_vertical_rule', 'מה קורה לצורה כשמשקפים אותה במראה אנכית שעומדת במרכז?', 'mA korE lacurA kSemeSakfIm otA bemar' + "'" + 'A anaxIt Se' + "'" + 'omEdet bamerkAz?', 'מראה אנכית מחליפה בין ימין לשמאל ומשאירה למעלה ולמטה.',
         'ימין ושמאל מתחלפים, למעלה ולמטה נשארים', ['למעלה ולמטה מתחלפים, ימין ושמאל נשארים', 'כלום לא משתנה בכלל']),
        ('l_butterfly_mirror', 'משלימים חצי פרפר על לוח פסיפס עם קו מראה במרכז. איך מסדרים את הצד השני?', 'maSlimIm xacI parpAr al lU' + "'" + 'ax pesifAs Im kAv mar' + "'" + 'A bamerkAz. Eyx mesadrIm Et hacAd haSenI?', 'כל נקודה בצד השני היא תמונת מראה הפוכה של הצד הראשון.',
         'הכנף הימנית תמונת מראה של השמאלית', ['הכנף הימנית זהה בלי היפוך', 'שתי כנפיים בגדלים שונים לגמרי']),
        ('l_vertical_down', 'חץ כחול מצביע ישר למטה ליד ציר מראה אנכי. לאן תצביע ההשתקפות שלו?', 'xEc kaxOl macbI' + "'" + 'a yaSAr lemAta leyAd cIr mar' + "'" + 'A anaxI. le' + "'" + 'An tacbI' + "'" + 'a hahiStakfUt SelO?', 'ציר אנכי שומר על למעלה ולמטה — החץ ממשיך למטה.',
         'חץ שפונה למטה', ['חץ שפונה למעלה', 'חץ שפונה ימינה']),
        ('l_no_sym_pick', 'לאיזו צורה מהבאות אין ציר סימטריה בכלל?', 'le' + "'" + 'Eyzo curA mehaba' + "'" + 'Ot Eyn cIr simEtrya bixlAl?', 'לנעל אחת במבט מהצד אין קו קיפול לשני חצאים שווים.',
         'נעל אחת במבט מהצד', ['לב שלם ומאוזן', 'ריבוע']),
        ('l_heart_axes', 'כמה צירי סימטריה יש ללב שלם ומאוזן?', 'kAma cirEy simEtrya yES lelEv SalEm ume' + "'" + 'uzAn?', 'ללב יש ציר סימטריה אנכי אחד בלבד.',
         'ציר סימטריה אחד', ['ארבעה צירי סימטריה', 'אפס צירי סימטריה']),
        ('l_square_pick', 'איזו צורה סימטרית גם בקיפול אנכי וגם בקיפול אופקי?', 'Eyzo curA simEtrit gAm bekipUl anaxI vegAm bekipUl ofkI?', 'ריבוע (ומלבן) סימטרי גם לאורך וגם לרוחב.',
         'ריבוע', ['נעל אחת במבט מהצד', 'דגל מתנופף לצד אחד']),
    ]
    for grp, text, sound, clue, ans, others in sym_little:
        register(ans, others)
        add('symmetry', '1', grp, 'symmetry', text, sound, clue, ans, others)

    sym_big = [
        ('g_water_reflection', 'עץ אשוח עומד על שפת אגם שקט שמשמש כמראה אופקית. איך נראה העץ במים?', 'Ec aSU' + "'" + 'ax omEd al sfAt agAm SakEt SemeSamES kemar' + "'" + 'A ofkIt. Eyx nir' + "'" + 'E ha' + "'" + 'Ec bamAyim?', 'מראה אופקית הופכת למעלה ולמטה — הצמרת פונה כלפי מטה במים.',
         'עץ האשוח משתקף הפוך כלפי מטה במים', ['עץ האשוח עומד ישר כלפי מעלה גם במים', 'עץ האשוח נעלם לגמרי', 'הצורה מסתובבת רבע סיבוב']),
        ('g_horiz_rule', 'מה קורה לצורה כשמשקפים אותה סביב ציר מראה אופקי?', 'mA korE lacurA kSemeSakfIm otA svIv cIr mar' + "'" + 'A ofkI?', 'ציר אופקי מחליף בין למעלה למטה ומשאיר ימין ושמאל במקומם.',
         'למעלה ולמטה מתחלפים, ימין ושמאל נשארים', ['ימין ושמאל מתחלפים, למעלה ולמטה נשארים', 'כלום לא משתנה בכלל', 'הצורה מסתובבת רבע סיבוב']),
        ('g_rect_axes', 'כמה צירי סימטריה יש למלבן שאינו ריבוע?', 'kAma cirEy simEtrya yES lemalbEn Se' + "'" + 'eynO ribU' + "'" + 'a?', 'למלבן 2 צירי סימטריה (אנכי ואופקי) — האלכסון אינו ציר סימטריה במלבן לא־ריבועי!',
         'שני צירי סימטריה', ['ארבעה צירי סימטריה', 'ציר סימטריה אחד', 'שלושה צירי סימטריה']),
        ('g_square_axes', 'כמה צירי סימטריה יש לריבוע?', 'kAma cirEy simEtrya yES leribU' + "'" + 'a?', 'לריבוע 4 צירי סימטריה: אנכי, אופקי ושני אלכסונים.',
         'ארבעה צירי סימטריה', ['שני צירי סימטריה', 'שלושה צירי סימטריה', 'אינסוף צירי סימטריה']),
        ('g_equilateral_axes', 'כמה צירי סימטריה יש למשולש שווה צלעות?', 'kAma cirEy simEtrya yES limeSulAS SvE cla' + "'" + 'Ot?', 'למשולש שווה צלעות 3 צירי סימטריה — אחד מכל קודקוד לאמצע הצלע הנגדית.',
         'שלושה צירי סימטריה', ['ציר סימטריה אחד', 'שני צירי סימטריה', 'שישה צירי סימטריה']),
        ('g_isosceles_axes', 'כמה צירי סימטריה יש למשולש שווה שוקיים שאינו שווה צלעות?', 'kAma cirEy simEtrya yES limeSulAS SvE SokAyim Se' + "'" + 'eynO SvE cla' + "'" + 'Ot?', 'ציר אחד בלבד — מקודקוד הראש לאמצע הבסיס.',
         'ציר סימטריה אחד', ['שלושה צירי סימטריה', 'שני צירי סימטריה', 'אפס צירי סימטריה']),
        ('g_scalene_no_sym', 'לאיזו מן הצורות הבאות אין אף ציר סימטריה?', 'le' + "'" + 'Eyzo min hacurOt haba' + "'" + 'Ot Eyn Af cIr simEtrya?', 'משולש שונה צלעות (שכל צלעותיו שונות) חסר סימטריה שיקופית.',
         'משולש שונה צלעות', ['ריבוע', 'מלבן', 'עיגול']),
        ('g_circle_axes', 'כמה צירי סימטריה עוברים דרך מרכזו של עיגול?', 'kAma cirEy simEtrya ovrIm dErex merkazO Sel igUl?', 'כל קוטר העובר במרכז העיגול הוא ציר סימטריה — אינסוף צירים.',
         'אינסוף צירי סימטריה', ['ארבעה צירי סימטריה', 'שישה צירי סימטריה', 'שני צירי סימטריה']),
        ('g_horiz_up_arrow', 'חץ מצביע ישר למעלה מעל ציר מראה אופקי. לאן יצביע החץ שבהשתקפות?', 'xEc macbI' + "'" + 'a yaSAr lemAla me' + "'" + 'Al cIr mar' + "'" + 'A ofkI. le' + "'" + 'An yacbI' + "'" + 'a haxEc SebahiStakfUt?', 'ציר אופקי הופך למעלה למטה.',
         'חץ שפונה למטה', ['חץ שפונה למעלה', 'חץ שפונה שמאלה', 'חץ שפונה ימינה']),
        ('g_horiz_right_arrow', 'חץ מצביע ימינה מעל ציר מראה אופקי. לאן יצביע החץ שבהשתקפות?', 'xEc macbI' + "'" + 'a yemIna me' + "'" + 'Al cIr mar' + "'" + 'A ofkI. le' + "'" + 'An yacbI' + "'" + 'a haxEc SebahiStakfUt?', 'ציר אופקי שומר על ימין ושמאל — החץ ממשיך להצביע ימינה.',
         'חץ שפונה ימינה', ['חץ שפונה שמאלה', 'חץ שפונה למעלה', 'חץ שפונה למטה']),
    ]
    for grp, text, sound, clue, ans, others in sym_big:
        register(ans, others)
        add('symmetry', '2', grp, 'symmetry', text, sound, clue, ans, others)

    sym_teen = [
        ('t_double_symmetry', 'בדגם רוזטה עם שני צירי מראה מאונכים במרכז, כמה רבעים נוצרים מהשלמת רבע אחד?', 'bedEgem rozEta Im SnEy cirEy mar' + "'" + 'A me' + "'" + 'unaxIm bamerkAz, kAma reva' + "'" + 'Im nocarIm mehaSlamAt rEva exAd?', 'שני צירי מראה (אנכי ואופקי) משכפלים רבע אחד ל־4 רבעים סימטריים (ומעניקים גם סיבוב 180°).',
         'ארבעה רבעים סימטריים סביב שני צירים', ['שני חצאים בלבד', 'שלושה חלקים בלבד', 'רבע אחד שאינו משתקף']),
        ('t_pinwheel_type', 'איזה סוג סימטריה יש לשבשבת רוח בעלת ארבע כנפיים זהות המתעקלות כולן לאותו כיוון?', 'Eyze sUg simEtrya yES leSavSEvet rU' + "'" + 'ax ba' + "'" + 'alAt arbA knafAyim zehOt hamit' + "'" + 'aklOt kulAn le' + "'" + 'otO kivUn?', 'לשבשבת אין ציר מראה (שיקוף הופך את כיוון הכנפיים), אך יש לה סימטריה סיבובית של 90°.',
         'סימטריה סיבובית בלי ציר מראה', ['ארבעה צירי מראה בלי סיבוב', 'אין לה שום סימטריה כלל', 'ציר מראה אנכי אחד בלבד']),
        ('t_pinwheel_angle', 'מהי זווית הסיבוב הקטנה ביותר שבה שבשבת בעלת ארבע כנפיים זהות חופפת לעצמה?', 'mahI zavIt hasivUv haktanA beyotEr SebA SavSEvet ba' + "'" + 'alAt arbA knafAyim zehOt xofEfet le' + "'" + 'acmA?', '360° לחלק ל־4 כנפיים = 90° (רבע סיבוב).',
         'תשעים מעלות, רבע סיבוב', ['מאה ושמונים מעלות בלבד', 'שישים מעלות', 'ארבעים וחמש מעלות']),
        ('t_parallelogram', 'מהן תכונות הסימטריה של מקבילית רגילה שאינה מלבן ואינה מעוין?', 'mahEn txunOt hasimEtrya Sel makbilIt ragilA Se' + "'" + 'eynA malbEn ve' + "'" + 'eynA me' + "'" + 'uyAn?', 'למקבילית כללית אין אף ציר מראה, אך יש לה סימטריה סיבובית של 180° סביב מרכזה.',
         'אפס צירי מראה וסימטריה סיבובית של מאה ושמונים מעלות', ['שני צירי מראה אלכסוניים', 'ארבעה צירי מראה', 'ציר מראה אופקי אחד']),
        ('t_pentagon_axes', 'כמה צירי סימטריה יש למחומש משוכלל?', 'kAma cirEy simEtrya yES limxumAS meSuxlAl?', 'לכל מצולע משוכלל בעל n צלעות יש בדיוק n צירי סימטריה — למחומש 5.',
         'חמישה צירי סימטריה', ['ארבעה צירי סימטריה', 'שישה צירי סימטריה', 'ציר סימטריה אחד']),
        ('t_hexagon_axes', 'כמה צירי סימטריה יש למשושה משוכלל?', 'kAma cirEy simEtrya yES limSuSE meSuxlAl?', 'למשושה משוכלל 6 צירי סימטריה (3 דרך קודקודים נגדיים ו־3 דרך אמצעי צלעות).',
         'שישה צירי סימטריה', ['שלושה צירי סימטריה', 'ארבעה צירי סימטריה', 'חמישה צירי סימטריה']),
        ('t_coord_y_axis', 'מהי תמונת המראה של הנקודה שלוש פסיק שתיים בשיקוף סביב הציר האנכי?', 'mahI tmunAt hamar' + "'" + 'A Sel hanekudA SalOS psIk StAyim beSikUf svIv hacIr ha' + "'" + 'anaxI?', 'שיקוף סביב הציר האנכי (ציר y) הופך את סימן x ושומר על y: (−3, 2).',
         'מינוס שלוש, פסיק שתיים', ['שלוש, פסיק מינוס שתיים', 'מינוס שלוש, פסיק מינוס שתיים', 'שתיים, פסיק שלוש']),
        ('t_coord_x_axis', 'מהי תמונת המראה של הנקודה שלוש פסיק שתיים בשיקוף סביב הציר האופקי?', 'mahI tmunAt hamar' + "'" + 'A Sel hanekudA SalOS psIk StAyim beSikUf svIv hacIr ha' + "'" + 'ofkI?', 'שיקוף סביב הציר האופקי (ציר x) שומר על x והופך את סימן y: (3, −2).',
         'שלוש, פסיק מינוס שתיים', ['מינוס שלוש, פסיק שתיים', 'מינוס שלוש, פסיק מינוס שתיים', 'שתיים, פסיק שלוש']),
        ('t_coord_rot180', 'לאן עוברת הנקודה שלוש פסיק שתיים בסיבוב של מאה ושמונים מעלות סביב הראשית?', 'le' + "'" + 'An ovEret hanekudA SalOS psIk StAyim besivUv Sel me' + "'" + 'A uSmonIm ma' + "'" + 'alOt svIv hareSIt?', 'סיבוב 180° סביב (0,0) הופך את סימני שתי הקואורדינטות: (−3, −2).',
         'מינוס שלוש, פסיק מינוס שתיים', ['מינוס שלוש, פסיק שתיים', 'שלוש, פסיק מינוס שתיים', 'שתיים, פסיק שלוש']),
        ('t_rot_180_def', 'שני שיקופים עוקבים בשני צירי מראה מאונכים שקולים לאיזה סיבוב סביב נקודת החיתוך?', 'SnEy SikufIm okvIm biSnEy cirEy mar' + "'" + 'A me' + "'" + 'unaxIm SkulIm le' + "'" + 'Eyze sivUv svIv nekudAt haxitUx?', 'שיקוף בציר x ואחריו בציר y שווה לסיבוב של 180° (פעמיים הזווית שבין הצירים = 2 × 90°).',
         'הזווית שווה למאה ושמונים מעלות, חצי סיבוב', ['רבע סיבוב בלבד', 'סיבוב מלא של שלוש מאות ושישים בלבד', 'עשר מעלות']),
    ]
    for grp, text, sound, clue, ans, others in sym_teen:
        register(ans, others)
        add('symmetry', '3', grp, 'symmetry', text, sound, clue, ans, others)

    # 3. RHYMES (#35) — התאמת חרוזים בעברית
    rh_baby = [
        ('b_cat', 'איזו מילה מתחרזת עם חתול?', 'Eyzo milA mitxarEzet Im xatUl?', 'חתול וחיתול מסתיימות באותו צליל ־תול.',
         'חיתול', ['כלב']),
        ('b_roof', 'איזו מילה מתחרזת עם גג?', 'Eyzo milA mitxarEzet Im gAg?', 'גג ודג מתחרזות בצליל ־אג.',
         'דג', ['ספר']),
        ('b_candle', 'איזו מילה מתחרזת עם נר?', 'Eyzo milA mitxarEzet Im nEr?', 'נר וזר מתחרזות בצליל ־אר.',
         'זר', ['כובע']),
        ('b_monkey', 'איזו מילה מתחרזת עם קוף?', 'Eyzo milA mitxarEzet Im kOf?', 'קוף ותוף מתחרזות בצליל ־וף.',
         'תוף', ['ענן']),
        ('b_tree', 'איזו מילה מתחרזת עם עץ?', 'Eyzo milA mitxarEzet Im Ec?', 'עץ וחץ מתחרזות בצליל ־אץ.',
         'חץ', ['פרח']),
        ('b_balloon', 'איזו מילה מתחרזת עם בלון?', 'Eyzo milA mitxarEzet Im balOn?', 'בלון וחלון מסתיימות בצליל ־לון.',
         'חלון', ['דלת']),
        ('b_house', 'איזו מילה מתחרזת עם בית?', 'Eyzo milA mitxarEzet Im bAyit?', 'בית וזית מתחרזות בצליל ־יית.',
         'זית', ['שמש']),
        ('b_strawberry', 'איזו מילה מתחרזת עם תות?', 'Eyzo milA mitxarEzet Im tUt?', 'תות וחוט מתחרזות בצליל ־ות/־וט.',
         'חוט', ['כדור']),
    ]
    for grp, text, sound, clue, ans, others in rh_baby:
        register(ans, others)
        add('rhymes', '0', grp, 'rhymes', text, sound, clue, ans, others)

    rh_little = [
        ('l_flower', 'איזו מילה מתחרזת עם פרח?', 'Eyzo milA mitxarEzet Im pErax?', 'פרח וקרח מסתיימות בצליל ־רח.',
         'קרח', ['עץ', 'דלת']),
        ('l_apple', 'איזו מילה מתחרזת עם תפוח?', 'Eyzo milA mitxarEzet Im tapU' + "'" + 'ax?', 'תפוח ורוח מסתיימות בצליל ־וח.',
         'רוח', ['אגס', 'כובע']),
        ('l_star', 'איזו מילה מתחרזת עם כוכב?', 'Eyzo milA mitxarEzet Im koxAv?', 'כוכב וזהב מסתיימות בצליל ־ב.',
         'זהב', ['ירק', 'שמש']),
        ('l_rhyme_orange', 'איזו מילה מתחרזת עם חרוז?', 'Eyzo milA mitxarEzet Im xarUz?', 'חרוז ותפוז מסתיימות בצליל ־וז.',
         'תפוז', ['בננה', 'ספר']),
        ('l_cloud', 'איזו מילה מתחרזת עם ענן?', 'Eyzo milA mitxarEzet Im anAn?', 'ענן וגנן מסתיימות בצליל ־נן.',
         'גנן', ['ציפור', 'שמש']),
        ('l_rabbit', 'איזו מילה מתחרזת עם ארנב?', 'Eyzo milA mitxarEzet Im arnAv?', 'ארנב וזנב מסתיימות בצליל ־נב.',
         'זנב', ['שפן', 'כלב']),
        ('l_ball', 'איזו מילה מתחרזת עם כדור?', 'Eyzo milA mitxarEzet Im kadUr?', 'כדור ותנור מסתיימות בצליל ־ור.',
         'תנור', ['שולחן', 'דלת']),
        ('l_train', 'איזו מילה מתחרזת עם רכבת?', 'Eyzo milA mitxarEzet Im rakEvet?', 'רכבת ומגבת מסתיימות בצליל ־בת.',
         'מגבת', ['אוטובוס', 'חלון']),
        ('l_tower', 'איזו מילה מתחרזת עם מגדל?', 'Eyzo milA mitxarEzet Im migdAl?', 'מגדל וסנדל מסתיימות בצליל ־דל.',
         'סנדל', ['נעל', 'ספר']),
        ('l_camel', 'איזו מילה מתחרזת עם גמל?', 'Eyzo milA mitxarEzet Im gamAl?', 'גמל ונמל מסתיימות בצליל ־מל.',
         'נמל', ['מדבר', 'סוס']),
    ]
    for grp, text, sound, clue, ans, others in rh_little:
        register(ans, others)
        add('rhymes', '1', grp, 'rhymes', text, sound, clue, ans, others)

    rh_big = [
        ('g_bee', 'איזו מילה מתחרזת עם דבורה?', 'Eyzo milA mitxarEzet Im dvorA?', 'דבורה ומנורה מסתיימות בצליל ־ורה.',
         'מנורה', ['חצר', 'גינה', 'ציפור']),
        ('g_croc', 'איזו מילה מתחרזת עם תנין?', 'Eyzo milA mitxarEzet Im tanIn?', 'תנין וסדין מסתיימות בצליל ־ין.',
         'סדין', ['בריכה', 'גלים', 'שפן']),
        ('g_car', 'איזו מילה מתחרזת עם מכונית?', 'Eyzo milA mitxarEzet Im mexonIt?', 'מכונית ומונית מסתיימות בצליל ־ונית.',
         'מונית', ['אוטובוס', 'אופניים', 'גלגל']),
        ('g_boat', 'איזו מילה מתחרזת עם סירה?', 'Eyzo milA mitxarEzet Im sirA?', 'סירה וטירה מסתיימות בצליל ־ירה.',
         'טירה', ['גלים', 'נמל', 'חלון']),
        ('g_butterfly', 'איזו מילה מתחרזת עם פרפר?', 'Eyzo milA mitxarEzet Im parpAr?', 'פרפר וכפר מסתיימות בצליל ־פר.',
         'כפר', ['גינה', 'פרח', 'ענן']),
        ('g_bell', 'איזו מילה מתחרזת עם פעמון?', 'Eyzo milA mitxarEzet Im pa' + "'" + 'amOn?', 'פעמון ורימון מסתיימות בצליל ־מון.',
         'רימון', ['תפוח', 'בלון', 'שולחן']),
        ('g_table', 'איזו מילה מתחרזת עם שולחן?', 'Eyzo milA mitxarEzet Im SulxAn?', 'שולחן וקנקן מסתיימות בצליל ־ן מוטעם ב־a.',
         'קנקן', ['כיסא', 'סבון', 'עיפרון']),
        ('g_shower', 'איזו מילה מתחרזת עם מקלחת?', 'Eyzo milA mitxarEzet Im miklAxat?', 'מקלחת וצלחת מסתיימות בצליל ־חת.',
         'צלחת', ['סבון', 'מגבת', 'כפית']),
        ('g_riddle', 'איזו מילה מתחרזת עם חידה?', 'Eyzo milA mitxarEzet Im xidA?', 'חידה ומידה מסתיימות בצליל ־ידה.',
         'מידה', ['כפית', 'תפוח', 'בננה']),
        ('g_glasses', 'איזו מילה מתחרזת עם משקפיים?', 'Eyzo milA mitxarEzet Im miSkafAyim?', 'משקפיים ואופניים מסתיימות בצליל ־יים.',
         'אופניים', ['עיפרון', 'גלגל', 'סנדל']),
    ]
    # Note: in g_bell, 'בלון' also ends in -on! Replace 'בלון' distractor with 'בית' so ONLY 'רימון' rhymes with 'פעמון'!
    rh_big[5] = (
        'g_bell', 'איזו מילה מתחרזת עם פעמון?', 'Eyzo milA mitxarEzet Im pa' + "'" + 'amOn?',
        'פעמון ורימון מסתיימות בצליל ־מון.',
        'רימון', ['תפוח', 'בית', 'שולחן'],
    )
    # Also check g_shower: 'צלחת' ends in -axat, none of ['סבון', 'מגבת', 'כפית'] ends in -axat! Clean!
    # Also check g_table: 'קנקן' ends in -an, none of ['כיסא', 'סבון', 'עיפרון'] ends in -an! Clean!
    for grp, text, sound, clue, ans, others in rh_big:
        register(ans, others)
        add('rhymes', '2', grp, 'rhymes', text, sound, clue, ans, others)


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
    halacha_banks(previews)
    nature_and_creation(previews)
    daily_safety(previews)
    shabbat_and_prayer(previews)
    mitzvot_chesed_banks(previews)
    hebrew_grammar(previews)
    time_weather_moon(previews)
    economy(previews)
    clocks_duration(previews)
    measure_and_emotions(previews)
    classic_puzzles(previews)
    puzzles_symmetry_rhymes(previews)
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
