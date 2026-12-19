# Playing Ulpan

[Find a game](#find-a-game) · [Difficulty](#difficulty) · [Calendar filter](#calendar-filter) · [How to play](#how-to-play)

## Find a game

Press **משחקים** or **Enter** on the home screen to play a random game from the current selection. Swipe the illustrated rows or use their dots to browse. Each card shows its keyboard shortcut. Tap the question in a game to hear it again.

* **מעגל השנה** shows games for the current Hebrew date or this week's Torah portion in Israel. The app uses the device's local calendar day and needs no location permission.
* **קטגוריות נבחרות** opens subject and age choices. A game must match each enabled filter, including the calendar when checked. Within a group, one matching topic or age is enough. Leave a group empty to allow every option in that group. **לשינוי** edits the selection. The same restrictions apply to random play, carousels and number shortcuts.
* Check a subject to include all of its subcategories. Tap its name to select individual topics. A dash in the checkbox means some topics are selected. Topics marked **ללא משחקים** have no games yet.
* Each subject groups its subcategories into full-width rows. A phone fits two cards side by side. Larger screens fit more. A row scrolls automatically only when the games overflow. Returning home restores your place.
* The catalog in [Game.kt](../android/app/src/main/java/com/doradsoft/ulpan/Game.kt) assigns subcategories, occasions, Torah portions and supported levels to each game. Games appear under every matching subcategory. Empty rows and subjects are hidden. Random play counts each game once, even when it appears in several rows.

| Subject | Subcategories |
| --- | --- |
| חשבון | פעולות חשבון, אלגברה, גאומטריה, שברים |
| עברית | קריאה, כתיבה |
| תורה | פרשת שבוע, תנ״ך, משנה, ירושלים |
| לוגיקה | תפיסה חזותית, פאזלים, זכרון |
| מדעים | ביולוגיה, כימיה, פיזיקה |

## Difficulty

Tap the age icon in any game to change difficulty. Tap a stop or drag the slider. Grey levels are unavailable. Matching deals a fresh round when the number of pairs changes. Tours retain completed stops. The sound button mutes narration, the mistake cue and applause across games for the current session.

A short round of applause marks each completed stage, such as a board or a newly identified gate. The last stage gets the full applause. Revisiting a solved gate only replays its name.

| Game | פעוטות | קטנים | גדולים | נוער |
| --- | --- | --- | --- | --- |
| Jerusalem matching | 2 pairs | 3 pairs | 4 pairs | — |
| City tour | — | 2 choices | 4 choices | 6 choices |
| Temple gates | — | — | 4 choices | 6 choices |
| Cake fractions | — | 2 pairs | 3 pairs | 4 pairs |
| Pomegranate basket | — | 3–8 fruits | 6–12 fruits | 10–16 fruits |
| Fraction scales | — | denominators up to 4 | up to 6 | up to 10, close values |
| Copy a word | — | 2–4 letters | mixed lengths | 5+ letters |
| Write a letter | dense dashes | fewer dashes | sparse dashes and final forms | no dashes, includes final forms |
| Handwrite a word | dense dashes, shortest words first | fewer dashes, 2–4 letters | sparse dashes, mixed lengths | no dashes, 5+ letters |
| Addition with items | sums 2–5 | 4–10 | 11–18 | 19–30 |
| Addition with numbers | sums 2–5 | 4–10 | 20–99 | 200–999 |
| Differences and hidden details | 2 targets | 3 targets | 4 targets | 5 targets |
| Jigsaw | 4 pieces | 6 pieces | 12 pieces | 20 pieces |
| Memory | 2 pairs | 4 pairs | 6 pairs | 10 pairs |
| Build a cake | — | 2–4 slots | 3–6 slots | 5–10 slots |

## Calendar filter

Enable **מעגל השנה** to show games that match either the date or the weekly reading. The [weekly reading](../android/app/src/main/java/com/doradsoft/ulpan/Parasha.kt) follows the Israeli schedule for the upcoming Shabbat, including Shabbat itself. Either half of a double portion matches. A festival reading replaces the regular portion. Simchat Torah includes וזאת הברכה even on a weekday. The calculation runs offline and was checked against [Hebcal’s Israel calendar](https://www.hebcal.com/home/195/jewish-calendar-rest-api).

| Game | Inclusive calendar window | Independent Torah portion |
| --- | --- | --- |
| שערי ירושלים, סיבוב שערים | ג׳–י׳ בטבת, כ״ח באייר, י״ז בתמוז עד ט׳ באב | [שופטים](https://www.hebcal.com/sedrot/shoftim) |
| שערי המקדש | ג׳–י׳ בטבת, י״ז בתמוז עד ט׳ באב | [תרומה](https://www.hebcal.com/sedrot/terumah) |
| שברים, פרוסות של עוגה | ו׳ בסיוון | [וירא](https://www.hebcal.com/sedrot/vayera) |
| סל הרימונים | ל׳ בשבט עד סוף אדר, כולל שני האדרים בשנה מעוברת | [עקב](https://www.hebcal.com/sedrot/eikev) |
| מאזני שברים | ל׳ באב עד י׳ בתשרי | [קדושים](https://www.hebcal.com/sedrot/kedoshim) |
| מילות השבוע, אותיות ומילים, חיבור | All ten occasions | All 54 portions |
| מראות התורה, אוצרות הפרשה, סיפורי התורה, זוגות מהתורה | סוכות, פסח, שבועות | כל פרשות ספר בראשית, יתרו, במדבר, ואתחנן, עקב, כי תבוא |

The [word and item bank](../android/app/src/main/java/com/doradsoft/ulpan/StudyTopic.kt) includes the six occasions above plus Sukkot (11–21 Tishri), Simchat Torah (22 Tishri), Hanukkah (eight days from 25 Kislev) and Pesach (9–21 Nisan). The Sukkot and Pesach windows include preparation days. Words use everyday Hebrew spelling. Each topic identifies a source for its counting item.

## How to play

The number or letter before each game is its keyboard shortcut on the home screen.

### 1 · שערי ירושלים

Choose **שערי ירושלים** or press **1** to match photos of [the eight gates of Jerusalem’s Old City](https://meyda.education.gov.il/files/Pop/0files/magal_hashana/shaarey-jerusalem.pdf) to their names. The header counts boards, starting at **לוח 1 מתוך 2** on the default level. Replay changes the groups and shuffles the cards. Rotating the screen keeps the current board and lines.

* Drag a line from a photo to its name or from a name to its photo.
* You can also tap or click both cards, or press **1–4** for photos and **א–ד** for names (**A–D** with an English keyboard).
* Select a card to hear the gate name and follow the emphasized syllables. On a photo card the name appears just below the image. Tap either card again after a match to hear it again.
* Correct lines stay on the board. A wrong line fades. A short “uh-oh” sound plays, followed by **נסו שוב** below the board. Select another card at any time to interrupt the prompt.
* Press **Enter** after completing a board to continue or play again. The house with the Ulpan logo returns to the main menu, as do **Escape** and Android Back.

### 2 · סיבוב שערים

Choose **סיבוב שערים** or press **2** for a virtual circuit of the walls. A walking animation leads to a real photograph at each stop. Drag the correct name onto the gate, tap the name or press its number. Press **Enter** after a correct answer to continue. Replay changes the route. The starting gate, travel direction and answer choices are randomized.

Tap a circle on the aerial map or a numbered step to visit a gate. The tip of the red marker shows where you are looking. It turns with the view as the gate photograph appears. The same photograph faces the same way on either circuit. A green line traces the sections walked. Zoom into the full photo with the camera button. Photo angles and gate positions are approximate, particularly at New Gate and Flowers Gate, which are partly obscured.

### 3 · שערי המקדש

Choose **שערי המקדש** or press **3** to identify the highlighted opening on a diagram of the Temple courtyard. The choices change with each question. Tap a gate on the plan to visit it. Tap the explanation below the answers to study the names by wall. The photo shows the modern Temple Mount from the south. The diagram illustrates the order in the Mishnah.

The seven gates counted by the Sages appear without parentheses. The six additional openings in Abba Yose ben Hanan’s count of thirteen appear in parentheses. Two northern gates have alternative names. The western openings have descriptive location labels because the Mishnah gives them no names. See [Middot 1:4](https://he.wikisource.org/wiki/משנה_מידות_א_ד), [1:5](https://he.wikisource.org/wiki/משנה_מידות_א_ה), [2:6 with Tiferet Yisrael](https://he.wikisource.org/wiki/משנה_מידות_ב_ו) and [Shekalim 6:3](https://he.wikisource.org/wiki/משנה_שקלים_ו_ג).

In the tour and Temple game, tap **רמז** in the toolbar to see every gate’s name on the map or plan. On the aerial map, lines connect each label outside the image to its gate. Close the hint to return to the same question. A checkmark records each correct answer. Jumping to a step leaves the skipped questions open. **לשער הבא** returns to the next unanswered question, wrapping around if needed.

### 4 · שברים

Choose **שברים** or press **4**. Match the part of each cake that remains to the written fraction. Count the shaded slices for the numerator and all the equal slices for the denominator. The two boards use the same matching engine, keyboard shortcuts and speech controls as the gates game. Examples draw on [Genesis 18:6](https://he.wikisource.org/wiki/בראשית_יח_ו) and [Bava Metzia 1:1](https://he.wikisource.org/wiki/משנה_בבא_מציעא_א_א).

### 5 · סל הרימונים

Choose **סל הרימונים** or press **5**. Tap the requested fraction of the pomegranates for משלוח מנות and press **בדיקה**. For instance, one third of six means two fruits. Tap again to remove a fruit from the selection. The game draws on [Deuteronomy 8:8](https://he.wikisource.org/wiki/דברים_ח_ח).

### 6 · מאזני שברים

Choose **מאזני שברים** or press **6**. Tap a pan to hear its fraction. Choose the larger side or **שווים**. The balance tips toward the greater value or stays level for equivalent fractions. The scales draw on [Leviticus 19:36](https://he.wikisource.org/wiki/ויקרא_יט_לו) and the image of weighing deeds in [Hilchot Teshuvah 3](https://www.daat.ac.il/he-il/toshba/rambam/mada/tshuva/tshuva3.htm?printview=true).

The basket and scales games each have five randomized challenges. Changing level deals a fresh set. The current question and selections survive rotation.

### 7 · מילות השבוע

Copy five words with the device’s Hebrew keyboard. Listen to the whole word and then its spelling. Tap the speaker to replay both or a letter to hear its name. Each correct letter locks with a green check. A wrong letter stays marked in red until you press Backspace. The text field requests Hebrew from the keyboard. Tap **שפה** to open the Android keyboard picker. Available languages depend on the keyboard and its settings. Press **בדיקה**, the keyboard’s Done action or **Enter** to check your work. Niqqud and cantillation are optional. Final letters count. Words come from the upcoming reading and seasonal topics, including both parts of a double reading.

### 8 · אותיות ומילים

Choose **מילים** to handwrite five words from the current Torah portion or holiday. Tap the speaker to hear the word and its spelling, or touch a letter to hear its name. Write from right to left. The word above the page fills in with your own handwriting as you draw.

With **אותיות סמוכות** checked, the writing area shows the current letter between your previous letter and a pale model of the next one. Clear the checkbox to enlarge just the current letter. Switch views at any time without losing your strokes. **אותיות** opens a separate set of five individual letters. Switching back restores the word in progress.

Use a finger, stylus or mouse. Follow the start dot and arrow. Tap **הדגמה** to see the next stroke. The game checks direction and shape and keeps accepted strokes during a retry. **ביטול קו** undoes the last stroke, even if it belongs to the previous letter. Each completed word or standalone letter earns applause.

### 9 · חיבור

Choose **פריטים** to count two groups of objects or **מספרים** for a numerical equation. Tap a group to reveal its value and tap again to see its objects. Tap an answer or use its number key. Changing the mode starts a new set of five exercises.

### D · מראות התורה

Compare the original artwork with a version that changes a few small details, such as the color of a sail or a ribbon. Tap a difference on either side. Hold to magnify both pictures together. Tap **רמז** for a brief hint.

### H · אוצרות הפרשה

Find each close-up in the original painting. Tap a clue to hear its name. Press and hold to magnify the painting. Replaying changes which details you look for.

### J · סיפורי התורה

Drag the interlocking pieces from the tray onto the board or tap a piece and then its place. Tap **רמז** to see the painting and where the selected piece goes. Higher levels have more pieces and a fainter guide. Every replay shuffles the tray and varies the cuts.

Spot the differences, hidden details and jigsaw draw three scenes per play from fifteen illustrations. Twelve come from [תנ״ך על הפרק](https://תנך.co.il/), one per Torah portion in Genesis. The other three show Noah’s ark, the camp at Mount Sinai and the first fruits. Scenes related to the upcoming reading or holiday come first. Rotation preserves your progress.

Tap the caption under a Genesis illustration to read the full caption from תנ״ך על הפרק. Its vowel marks, cantillation and commentary are available offline. The **רמז** button next to the difficulty control shows a hint for the current picture. Tap it again to hide the hint early.

### M · זוגות מהתורה

Open **לוגיקה → זכרון** or press **M**. Turn over two cards to find matching paintings. A pair stays face up. Different pictures turn back over after a moment. Each attempt counts as one move. Tap a matched picture to enlarge it and read its caption. Complete three shuffled boards to finish. Each board favors pictures related to the weekly reading and the season.

### S · פרוסות של עוגה

Drag slices from the pile into the divided cake mold. The denominator tells you how many slots there are. Fill as many as the numerator, then press **בדיקה**. Tap a filled slot to return its slice or use the minus button to undo. You can also tap the pile to add the next slice or tap an empty slot to fill it.
