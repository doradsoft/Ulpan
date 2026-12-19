# אולפן · Ulpan

[![Android line coverage](https://raw.githubusercontent.com/doradsoft/Ulpan/refs/heads/codex/coverage/coverage.svg)](https://github.com/doradsoft/Ulpan/blob/codex/coverage/README.md)

אולפן הוא יישומון ללמידה לכל גיל ברוח ישראל סבא. כותבים אותיות ומילים, מתרגלים חיבור ושברים, מרכיבים איורים של סיפורי התורה, מגלים בהם פרטים ומכירים את שערי ירושלים והמקדש.

Ulpan is a native Hebrew learning app built with Kotlin and Jetpack Compose. All 30 games work offline on Android and Google Play Games on PC. Each board or stop reads its question aloud automatically. Tap the question to hear it again.

Each completed stage earns a short burst of applause. The last stage gets the full applause. A stage is a whole round, a matching board or a newly identified gate. Revisiting a solved gate or replaying a name only reads it aloud. Muting the game silences both speech and applause.

## Find a game

Press **משחקים** or **Enter** on the home screen to play a random game from the current selection. Swipe the illustrated rows or use their dots to browse. Each card shows its keyboard shortcut.

* **מעגל השנה** shows games for the current Hebrew date or this week's Torah portion in Israel. The app uses the device's local calendar day and needs no location permission.
* **פעוטות, קטנים, גדולים, נוער** on the home screen filter by supported difficulty. Select several ages for siblings or clear all four to see all ages. For example, choosing only נוער hides עולם הצבעים.
* **קטגוריות נבחרות** opens subject choices. **לשינוי** edits the selection. Games must match every enabled filter. Within a group, one matching topic or age is enough. Age and calendar filters stay active when categories are off. The same restrictions apply to random play, carousels and keyboard shortcuts.
* Check a subject to include all of its subcategories. Tap its name to select individual topics. A dash in the checkbox means some topics are selected. Topics marked **ללא משחקים** have no games yet.
* Each subject groups its subcategories into full-width rows. A phone fits two cards side by side. Larger screens fit more. A row scrolls automatically only when the games overflow. Returning home restores your place.
* The catalog in [Game.kt](android/app/src/main/java/com/doradsoft/ulpan/Game.kt) assigns subcategories, occasions, Torah portions and supported levels to each game. Games appear under every matching subcategory. Empty rows and subjects are hidden. Random play counts each game once, even when it appears in several rows.

| Subject | Subcategories |
| --- | --- |
| חשבון | פעולות חשבון, אלגברה, הנדסה, שברים |
| עברית | קריאה, כתיבה |
| תורה | פרשת שבוע, תנ״ך, משנה, ירושלים |
| לוגיקה | תפיסה חזותית, פאזלים, זכרון |
| מדעים | ביולוגיה, כימיה, פיזיקה |

Tap the age icon in any game to change difficulty. Tap a stop or drag the slider. Grey levels are unavailable. Matching deals a fresh round when the number of pairs changes. Tours retain completed stops. The sound button mutes narration, the mistake cue and applause across games for the current session.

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
| Animal heights | taller, to scale | taller or shorter, to scale | 2 equal cards | 3 equal cards |
| Bread and plates | 2 sizes | 3 sizes | 4 sizes | 4 closer sizes |
| Noah's ark | 2 animals | 4 animals | 6 animals | 8 animals |
| Counting | 2 pairs | 3 pairs | 4 pairs | 4 pairs, more examples |
| Colors | 4 colors | 6 colors | 8 colors | — |
| Food blessings | picture hints | tree or ground | 4 blessings | all 6 |
| Counting and cookie shapes | picture clues and small counts | close alternatives | rotated shapes and larger counts | similar polygons and larger counts |
| Fruit colors | color clue | spoken and written color | more alternatives | — |
| Addition on the shelf | — | sums up to 8 | sums up to 12 | missing addend |
| Subtraction and multiplication on the shelf | — | — | small differences and products | borrowing and missing factors |
| Powers on the shelf | — | — | — | missing base |
| Triangles | — | upright | tilted | freely rotated |
| Angles | — | names and corners | degrees and pairs | more measures and rotations |
| Mark angles | — | — | parallel lines | rotated lines |

## מעגל השנה

The [weekly reading](android/app/src/main/java/com/doradsoft/ulpan/Parasha.kt) follows the Israeli schedule for the upcoming Shabbat, including Shabbat itself. Either half of a double portion matches. A festival reading replaces the regular portion. Simchat Torah includes וזאת הברכה even on a weekday. The calculation runs offline and was checked against [Hebcal’s Israel calendar](https://www.hebcal.com/home/195/jewish-calendar-rest-api).

| Game | Inclusive calendar window | Independent Torah portion |
| --- | --- | --- |
| שערי ירושלים, סיבוב שערים | ג׳–י׳ בטבת, כ״ח באייר, י״ז בתמוז עד ט׳ באב | [שופטים](https://www.hebcal.com/sedrot/shoftim) |
| שערי המקדש | ג׳–י׳ בטבת, י״ז בתמוז עד ט׳ באב | [תרומה](https://www.hebcal.com/sedrot/terumah) |
| שברים, פרוסות של עוגה | ו׳ בסיוון | [וירא](https://www.hebcal.com/sedrot/vayera) |
| סל הרימונים | ל׳ בשבט עד סוף אדר, כולל שני האדרים בשנה מעוברת | [עקב](https://www.hebcal.com/sedrot/eikev) |
| מאזני שברים | ל׳ באב עד י׳ בתשרי | [קדושים](https://www.hebcal.com/sedrot/kedoshim) |
| מילות השבוע, אותיות ומילים, חיבור | All ten occasions | All 54 portions |
| מראות התורה, אוצרות הפרשה, סיפורי התורה, זוגות מהתורה | סוכות, פסח, שבועות | כל פרשות ספר בראשית, יתרו, במדבר, ואתחנן, עקב, כי תבוא |
| גבוהים ונמוכים | — | בראשית, נח |
| לחם על השולחן | — | וירא |
| תיבת נח | — | נח, שמיני, ראה |
| מספרים של מצווה | חנוכה | שלח, כי תצא, תרומה, בהעלותך |
| ברכות הנהנין | — | עקב |

The [word and item bank](android/app/src/main/java/com/doradsoft/ulpan/StudyTopic.kt) includes the six occasions above plus Sukkot (11–21 Tishri), Simchat Torah (22 Tishri), Hanukkah (eight days from 25 Kislev) and Pesach (9–21 Nisan). The Sukkot and Pesach windows include preparation days. Words use everyday Hebrew spelling. Each topic identifies a source for its counting item.

## How to play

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

Both games have five randomized challenges. Changing level deals a fresh set. The current question and selections survive rotation.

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

All three picture games draw three scenes per play from fifteen illustrations. Twelve come from [תנ״ך על הפרק](https://תנך.co.il/), one per Torah portion in Genesis. The other three show Noah’s ark, the camp at Mount Sinai and the first fruits. Scenes related to the upcoming reading or holiday come first. Rotation preserves your progress.

Tap the caption under a Genesis illustration to read the full text from תנ״ך על הפרק. Its vowel marks, cantillation and commentary are available offline. The **רמז** button next to the difficulty control shows a hint for the current picture. Tap it again to hide the hint early.

### M · זוגות מהתורה

Open **לוגיקה → זכרון** or press **M**. Turn over two cards to find matching paintings. A pair stays face up. Different pictures turn back over after a moment. Each attempt counts as one move. Tap a matched picture to enlarge it and read its caption. Complete three shuffled boards to finish. Each board favors pictures related to the weekly reading and the season.

Use the player button to play solo or pass one device between two to four players. A match scores a point and keeps the turn. A miss passes the turn after the cards flip back. Scores carry across the three boards, the starting player rotates and ties share the win. Only Memory supports group play. The [turn model](android/app/src/main/java/com/doradsoft/ulpan/multiplayer/) separates moves and validation from the local UI. No account or network is involved.

### S · פרוסות של עוגה

Drag slices from the pile into the divided cake mold. The denominator tells you how many slots there are. Fill as many as the numerator, then press **בדיקה**. Tap a filled slot to return its slice or use the minus button to undo. You can also tap the pile to add the next slice or tap an empty slot to fill it.

### L · עולם הצבעים

Find this under **לוגיקה → תפיסה חזותית**. Four shuffled boards alternate between matching a paint splash with its Hebrew name and matching it with the main color of an illustrated object. Tap either side to hear the word. Younger players start with pictures. For the artwork and prompts see [New game artwork](artwork.md#new-game-artwork).

### C · גבוהים ונמוכים

Choose the taller or shorter animal. The first two levels show the relative sizes. Older children judge the animals from equally sized cards. The comparison uses [rounded reference heights](heights.md) and avoids close calls.

### P · לחם על השולחן and B · תיבת נח

Drag a loaf onto the matching plate, or select the loaf and then the plate. A plate accepts one loaf. In the ark, each group accepts several animals. A correct drop spreads the illustration into a group of seven or a pair, illustrating שִׁבְעָה שִׁבְעָה and שְׁנַיִם in [בראשית ז׳, ב׳](https://he.wikisource.org/wiki/בראשית_ז_ב).

### N · מספרים של מצווה

Connect each illustration to a number. Count the eight [tzitzit ends](https://he.wikisource.org/wiki/שולחן_ערוך_אורח_חיים_יא_יב) at one corner, four [corners](https://he.wikisource.org/wiki/דברים_כב_יב), six [side branches](https://he.wikisource.org/wiki/שמות_כה_לב) of the menorah or eight [Hanukkah lights](https://he.wikisource.org/wiki/שולחן_ערוך_אורח_חיים_תרעא_ב) excluding the shamash. Equal answers appear on different boards.

### T · משולשים, A · זוויות and V · זוויות בין ישרים

Under **חשבון → הנדסה**, classify triangles first by sides and then by largest angle. Match angles to names, highlighted triangle corners, degrees or pair relationships. In the last game, mark the requested angle directly on a diagram of two parallel lines and a transversal. Practice corresponding, vertical, alternate interior and same-side interior angles. Use the hint for help.

### F · ברכות הנהנין

Open **תורה → משנה**. Match each food to the first blessing for that item eaten on its own. Tap a food to hear its name. Tap a blessing card to hear the distinguishing words. The first level gives a small matching picture. The second shows only produce and pictures of a tree and soil. Older players match written blessings, with all six המג״ע א״ש choices on each teen board.

The examples use [plain wheat bread, tree fruit and vegetables](https://he.wikisource.org/wiki/משנה_ברכות_ו_א), [cooked wheat noodles](https://he.wikisource.org/wiki/שולחן_ערוך_אורח_חיים_רח_ב), [pure grape juice](https://ph.yhb.org.il/10-07-06/) and [milk or a hard-boiled egg](https://he.wikisource.org/wiki/שולחן_ערוך_אורח_חיים_רד_א). The game leaves out mixtures, meal context and disputed cases.

### Games with moving shelves

Pick a card on the home screen. Each game has three phases with four requests per phase. The thought bubble shows what to find. Select **every** match. The counter advances once per correct item, and the round ends when you have found them all.

| Row | Card | What to find |
| --- | --- | --- |
| תפיסה חזותית | **O** · פירות בצבעים | Fruit of the requested color |
| הנדסה | **G** · עוגיות בצורות | A cookie of the requested shape, even when it has been turned |
| פעולות חשבון | **R** · כמה על המדף? | A group with the requested number of items |
| פעולות חשבון | **I** · חיבור על המדף | The sum or a missing addend |
| פעולות חשבון | **U** · חיסור על המדף | The difference |
| פעולות חשבון | **X** · כפל על המדף | The product or a missing factor |
| אלגברה | **E** · חזקות על המדף | The missing number in a power |

The counting and arithmetic games mix bananas, joined yogurt cups and partly filled egg cartons. For example, if the answer is six, find every group of six, whether it contains bananas, eggs or yogurt cups. Count only the eggs that remain. From the second level, neighboring amounts compete on the same shelves.

Tap or click a group, or press the key on its badge. Each shelf carries items out of view and back again. Pause to take a closer look and tap the request to hear it again.

## Build and test

Open [android](android/) in Android Studio, or use JDK 21, Python 3.11+ and the Android SDK with platform 36 and Build Tools 36.1.0. Set `ANDROID_HOME` and run the affected tests from the repository root.

```sh
python tools/dirty_tests.py
python tools/dirty_tests.py --plan
python tools/dirty_tests.py --device emulator-5584 --device localhost:6520
python tools/coverage_report.py --base origin/main
```

The default command runs affected JVM and Python tests. `--plan` lists the counts and writes the selection and reasons in `android/app/build/impact/selection-*.json` without executing tests. Each optional `--device` adds an Android 8.0+ device from `adb devices`. When device tests are selected, this installs the coverage-enabled debug app and test APK and interrupts any active game. Each device has its own coverage history. To build the uninstrumented app, run `./gradlew lint assembleDebug assembleDebugAndroidTest bundleRelease` from `android/` (use `.\gradlew.bat` on Windows).

### How test selection works

The [runner](tools/dirty_tests.py) uses the per-test coverage approach from [Bible On Site](https://github.com/bible-on-site/bible-on-site/blob/d41f6a9847032d68933e022bb360ecbbb4f360ce/docs/devops/e2e-test-selection.md). JaCoCo records executed app classes for each JUnit method and the compiler's source metadata maps those classes to Kotlin files. Python records calls to project modules during each unittest case. Coverage collection is opt-in for test builds. The Play bundle contains no collector.

* A first run measures the whole suite. Subsequent runs compare the current working files, including uncommitted changes, with the last successful snapshot in `android/build/coverage-trees/`. Use `--full` to rebuild the coverage from scratch.
* A product file change selects the methods which executed that file. Changing a test file selects its cases. New cases and previously unsuccessful cases also run. Successful partial runs retain evidence for untouched cases. If inputs match, the suite runs zero tests.
* The [selector](tools/impact.py) falls back to the entire affected suite for unknown product files, shared inputs, resources or missing, invalid or unrelated coverage. It checks actual outcomes against the selected IDs. Coverage is file-level. Formatting changes count, and a past execution cannot predict every possible branch of a randomized game.
* [GitHub Actions](https://github.com/doradsoft/Ulpan/actions/workflows/android.yml) restores the JVM, Python and Android coverage trees from main and runs affected tests, including on an API 36 emulator. Only main saves new trees. CI also runs lint and packaging. Installers stay out of GitHub Releases and Actions artifacts.

### Line coverage

The runner merges JaCoCo probes from the selected JVM and device suites, including retained evidence for unchanged cases. The [report](https://github.com/doradsoft/Ulpan/blob/codex/coverage/README.md) shows executable Kotlin lines hit, per-file totals and uncovered changes. PR summaries compare against the exact PR base. The badge, report and [LCOV data](https://github.com/doradsoft/Ulpan/blob/codex/coverage/lcov.info) follow main. The local report lives in `android/app/build/impact/report/`.

## Internal testing on Google Play

The [Hebrew privacy policy](https://doradsoft.github.io/Ulpan/) is also available offline from **מדיניות פרטיות** on the main menu. The website and app use [the same source](docs/index.html).

After tests, lint and builds pass on `main`, [Android](.github/workflows/android.yml) signs one app bundle for all supported architectures and submits it to the internal testing track for `com.doradsoft.ulpan`. Distribution stays in Google Play. The workflow does not change testers or promote releases to production. The first upload (code 5) was made in Play Console.

* Delivery uses the first-parent commit count on `main` as the Play version code. Keep that history intact. Set `versionName` separately in [app/build.gradle.kts](android/app/build.gradle.kts). Local builds default to code 5.
* Use **Run workflow** on `main` for a retry. The [uploader](tools/play_internal.py) checks assigned codes, verifies the uploaded hash, and stops on review conflicts. The summary distinguishes a committed edit from a published release. Check Play Console if processing or review is pending.
* The repository variable `PLAY_WORKLOAD_IDENTITY_PROVIDER` enables deployment. Restrict Google Cloud federation to the repository and owner IDs, the Android workflow on `main`, push and manual runs, and the `google-play-internal` environment. Grant its service account only app information and testing releases for Ulpan.
* Restrict the GitHub environment to `main`. Its variables are `PLAY_SERVICE_ACCOUNT` and `PLAY_UPLOAD_SHA256` (certificate SHA-256 in hex without separators). Its secrets are `PLAY_UPLOAD_KEY_BASE64` (PKCS12, alias `ulpan`) and `PLAY_UPLOAD_PASSWORD`. The [signing script](tools/sign_aab.sh) checks the certificate before signing and verifies the signed bundle. Google Play holds the app signing key.

Run the uploader tests without credentials using `python -m unittest discover -s tools -p 'test_*.py'` from the repository root with Python 3.11 or later.

## Google Play Games on PC

The same Android build supports x86-64 and ARM, adjusts to the window size and uses no required touch hardware. With the [PC developer emulator](https://developer.android.com/games/playgames/pg-emulator) running, use the debug build from the Android project directory.

```sh
adb connect localhost:6520
adb -s localhost:6520 install -r app/build/outputs/apk/debug/app-x86_64-debug.apk
adb -s localhost:6520 shell am start -n com.doradsoft.ulpan/.MainActivity
```

Check both mouse modes, number keys, Enter and resizing. Google Play distribution requires signing, enabling the PC form factor in Play Console and following [Google’s playability process](https://developer.android.com/games/playgames/checklist).

## Project layout

[Ulpan.kt](android/app/src/main/java/com/doradsoft/ulpan/Ulpan.kt) owns the home screen, navigation and keyboard shortcuts. The matching code is independent of the Jerusalem content.

* [MatchingGame&lt;T&gt;](android/app/src/main/java/com/doradsoft/ulpan/matching/MatchingGame.kt) handles shuffled boards, pair identity, retries and progress in plain Kotlin.
* [LineMatchingGame&lt;T&gt;](android/app/src/main/java/com/doradsoft/ulpan/matching/LineMatchingGame.kt) extends it with a two-sided Compose board and draggable lines. Subclasses render the two representations of each item.
* [JerusalemGatesGame](android/app/src/main/java/com/doradsoft/ulpan/gates/GatesScreen.kt) extends the line game with one photo and one Hebrew name for each gate.
* [Tour](android/app/src/main/java/com/doradsoft/ulpan/tour/Tour.kt) models the sequence of stops and choices. [TourMap](android/app/src/main/java/com/doradsoft/ulpan/tour/TourMap.kt) draws the wall and progress along its perimeter.

## Offline Hebrew speech

[BoardReader](android/app/src/main/java/com/doradsoft/ulpan/speech/BoardReader.kt) synthesizes the questions, names and Hebrew retry prompt for the current game in the background, prioritizing a tapped card. Each pair shares one in-memory clip. The inference session closes after preparation. No network connection or system voice installation is needed.

Both bundled effects use 22,050 Hz mono signed 16-bit little-endian samples. [uh_oh.pcm](android/app/src/main/assets/uh_oh.pcm) was created offline with Noa's English speaker and edited for pitch, timing and volume. The app offsets the first Hebrew highlight by the length of the cue. [applause.pcm](android/app/src/main/assets/applause.pcm) is a 2.35-second edit of [Small applause by Breviceps](https://freesound.org/people/Breviceps/sounds/462362/) ([CC0](https://creativecommons.org/publicdomain/zero/1.0/)).

The short stage cue uses the first 760 ms of the same recording at 80% volume, fading out over the final 160 ms.

[Gate.kt](android/app/src/main/java/com/doradsoft/ulpan/gates/Gate.kt) pairs each spelling with stressed IPA. A vertical bar separates syllables in both forms. The voice speaks the whole phrase. The model returns cumulative frame positions for the phonemes, which the app compares with the Android audio playback position to style each syllable.

The [Noa Hebrew voice and configuration by thewh1teagle](https://huggingface.co/thewh1teagle/piper-he-noa/tree/23f8e06909e9a1e562a50f99df63e3785451379a) are licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). [The conversion script](tools/prepare_voice.py) stores large weights at 8-bit precision and exposes the duration output. To reproduce the bundled model, run `uv run tools/prepare_voice.py` from the repository root. Normal builds use the checked-in model. Inference uses Microsoft ONNX Runtime ([MIT license](android/app/src/main/assets/licenses/onnxruntime-LICENSE), [third-party notices](android/app/src/main/assets/licenses/onnxruntime-ThirdPartyNotices.txt)).

## Credits

The game includes [photo, map and voice credits](android/app/src/main/assets/gates.txt), also available on the home screen under מקורות וקריינות. The minimap uses [Avraham Graicer’s aerial photo of the Old City](https://commons.wikimedia.org/wiki/File:JERUSALEM_THE_OLD_CITY_%26_THE_TEMPLE_MOUNT.JPG). The photo was resized and converted to WebP. The image and the version with the route drawn on it are available under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). The [Temple Mount photograph](https://commons.wikimedia.org/wiki/File:ISR-2013-Aerial-Jerusalem-Temple_Mount_02.jpg) by Andrew Shiva / Wikipedia was resized and converted to WebP under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). The verse is from [Psalms 122:2](https://he.wikisource.org/wiki/תהלים_קכב_ב).

The [illustration](android/app/src/main/res/drawable-nodpi/landscape.webp) was created for Ulpan using [this prompt](artwork.md). Assistant and Frank Ruhl Libre are bundled with their [SIL Open Font Licenses](android/app/src/main/assets/licenses/).
