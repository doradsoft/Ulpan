# Ulpan · אולפן

This is the shared product specification for the native Android and iOS apps. The initial baseline is Android 0.11.0, build 23. The game guide explains the controls to players. This file defines what both implementations have to do.

## Keeping the platforms together

1. Start with the relevant behavior and acceptance cases here. A correction discovered on either platform also starts here.
2. Implement the change in Kotlin and Swift and test both. A game identifier describes a lesson. Reuse interactions behind distinct cards. Never add a lesson without a request from the owner.
3. Use the same subject hierarchy, Hebrew copy, illustrations, source references, level ranges, dates, weekly portions, feedback, answer rules and round counts. Generate platform resources from the common catalog and content. Keep the Hebrew text in logical reading order.
4. A platform-specific adaptation must preserve the learning goal. Document the reason and evidence for a divergence here. Prefer equivalent algorithms and appearance. Investigate any performance or package-size regression over 15% on comparable hardware and inputs. Treat lost answers, crashes and inaccurate scoring as defects even below that threshold.
5. Validate the catalog and routes, run affected tests and exercise both device classes. A successful build on one platform cannot stand in for checks on the other.

## Shared experience

- Run offline without accounts, tracking, ads or network permission. Ship local speech, audio, fonts, illustrations, credits and the Hebrew privacy policy and terms of use (including educational-purpose and non-advisory disclaimers for halacha, health, road safety, emergency, finance/consumer topics and local Israeli regulations). A player can open מקורות וקריינות or מדיניות פרטיות ותנאי שימוש from home, read scrollable selectable text and close the dialog.
- Credits include the font and runtime licenses and a source for unrestricted copies of the licensed assets. Preserve attribution and share-alike terms on adapted maps. Bundle runtime notices for the version actually used on each platform.
- Use warm paper, deep teal text, pastel cards, high contrast success and retry states, the אולפן mark, Frank Ruhl Libre headings and Assistant body. Honor safe areas and right-to-left reading order. Keep numbers, fractions, clock dials, geographic directions, photos and plans in physical orientation.
- Start at home. Show the landscape, logo and large משחקים action. Below it, show מעגל השנה, קטגוריות נבחרות and a single-choice radio group with הכל (unrestricted) and פעוטות, קטנים, גדולים and נוער. The category dialog supports expandable topics, tri-state parent selection, counts, unavailable topics and cancellation. לשינוי edits an active selection.
- Apply age, topic and calendar filters together. Within one filter, any match qualifies. Selecting a different age replaces the previous one. הכל or an empty topic selection leaves that filter unrestricted. Calendar eligibility is date OR weekly portion. Hide empty rows and groups. A game may occur in several rows. Draw uniformly from unique eligible games for random play. Offer a clear-filters action when empty.
- Use the topic table order for both the home rows and category picker. Under חשבון show פעולות חשבון, שברים, הנדסה and אלגברה in that order. Filtering retains the relative order of the visible topics. Under **לימוד שפות** expose the four planned topics (קריאה, כתיבה, אוצר מילים, דקדוק) and display a dedicated language selector at the top of the category (in both the category filter picker and when filtering to לימוד שפות on Home) with hardcoded native language **עברית**, a selectable primary learning language (default אנגלית), and an optional secondary learning language distinct from the primary so future lessons can present up to three languages together.
- Each subject has its own heading. Each populated topic owns a full-width horizontal carousel with two or more card slots. Calculate slots from usable width plus a gap divided by minimum card width plus gap, rounded down with a minimum of two. Use 156 and 10 logical units on narrow devices, 210 and 16 from 820 units wide. Cap card width at 270. Show only card art, a subject-specific title and activity subtitle.
- Group related lessons defined in the Series table into an ordered Series card in their Home carousel row with a stacked-card silhouette and a visible game-count badge. Apply all three filter states per row after age, calendar and category filtering: if 0 games in a series match, omit it; if exactly 1 game matches, render that game as a regular single card rather than a series; if 2 or more games match, render one Series card opening a dedicated Series view with only the matching games in recommended order. Keep every game in a series unlocked, mark games played during the session, offer a quick action to open the next unplayed game, and return smoothly between a series game, its Series view and Home while preserving Home scroll and page state. Random play still draws uniformly from unique eligible games.
- Show one page button per distinct starting card only when cards overflow. Keep their 40-unit tap targets. When the title and buttons do not fit together, wrap the buttons below the complete heading and balance extra lines. Selecting the last button shows the last cards. Advance by one every 8.5 seconds while active and idle, respecting accessibility timeouts. Pause on drag, focus or hover. Restore the chosen page and vertical scroll on return.
- The four difficulty bands are suggested ages, not an age gate. The home radio filter and in-game controller show פעוטות (1½ to under 3½), קטנים (3½ to under 6½), גדולים (6½ to under 10½), נוער (10½ and above). A boundary belongs to the older band. Never request a birth date. Keep the unrestricted הכל option on Home. A game only advertises a level with a playable variation for that group. Disable unsupported stops and exclude those games from filtered play and the carousels.
- At BABY prefer immediate visual and spoken matching with very few options, without requiring reading, written arithmetic or general knowledge. At LITTLE support pre-readers with spoken or illustrated prompts, simple quantities and a single operation in a story. At BIG allow multi-step problems and short independent reading. At TEEN allow abstraction, closer distinctions and complex computation. Keep age ranges consistent between both clients.
- For BABY show a matching thumbnail on the name side in GATES, and countable dots with the numerals on the answer side of ADDITION and NUMBERS. Keep spoken labels. Begin handwriting and classifying animals in the ark at LITTLE. Multi-clause reading comprehension and text-only sentence completion begin at BIG.
- At LITTLE use direct comparisons of quantities from 1 to 9 in INEQUALITIES, and count by 1 or 2 up to 10 in ARITHMETIC_SERIES. Reserve multi-term diagram rules, substitution and place-value riddles for BIG and TEEN.
- For WORD_PROBLEMS at LITTLE show one starting quantity and exactly one addition or subtraction, with positive counts up to ten, three distinct choices up to ten, small spoken numbers with correct Hebrew agreement and a hint for that operation. Retain five different objects per game. At BIG and TEEN retain the more complex problems.
- An open game has the home logo, title, progress, difficulty and sound. Add a hint only if the activity provides one. Expose disabled difficulty stops visually and to accessibility. Never allow them by tap or drag. Use a supported starting level within the home age selection. A new level deals an appropriate board unless a game below explicitly preserves progress. Preserve mute state across games within a session. Skip new speech preparation for a muted prompt.
- Support touch, accessible taps and where applicable mouse, keyboard and drop gestures. Home cards have no shortcut badges. Pressing a letter, number or function key at home never opens a particular lesson. Keep keyboard controls inside games. Enter starts a random eligible game or advances a completed stage. Back or Escape returns home. A focused writing field owns its keyboard input.
- Keep a session's random deal, date, position and correct placements stable across rotation and in-app hints. Returning home and reopening starts a new deal, using an in-memory per-game recent-deal history to avoid repeating recent opening boards or consecutive random-play picks when alternatives exist. Vary question subsets, distractors, visual styles, orientations and layouts when the lesson allows it, while keeping scaffolding gentle at BABY and LITTLE. Do not shuffle fixed geography, spelling order, clock geometry or Torah facts. No duplicate correct targets or accidentally ambiguous alternatives.
- Read the question on stage load and allow replay. Reserve space for feedback below the playing area so enlarged syllables never shift the board. Reject a wrong answer without losing earned progress. A picture hint must show the corresponding crop and label for the detail being sought. On completion, lock the stage, show success and offer the next stage or another round after the final one. The progress label counts grouped stages and starts at one. Preserve completed markers when visiting tour stations out of order.

- Keep dark lettering free of shadows. Depth on a library card belongs to its rounded shape only. White play text can stay over a dark raised button.
- After completing any non-final board, a translucent fill grows from the right across the next button over 1.8 seconds by default. Respect extended accessibility timeouts. Advance once when full. Tapping or pressing Enter advances immediately and cancels the timer. Pause when the app loses focus or a modal covers play. Never replay a finished game automatically. Abandoning a board cancels its timer.

## Places, sanctity and the journey

These three games share illustrations and placement controls. The diagrams teach relationships. They are schematic, with neither a scale nor present-day entrance instructions. Keep the source and current interpretation visible on every board. Shuffle the prompts, guide the eye with a gold highlight, allow replay of names, and include a timed hint.

- **עשר קדושות** follows Rambam, Hilchot Beit HaBechirah 7:12–22 and Mishnah Kelim 1:6–9. Eretz Yisrael is the setting. The ten levels within it are עיירות מוקפות חומה, ירושלים, הר הבית, החיל, עזרת נשים, עזרת ישראל, עזרת כהנים, בין האולם ולמזבח, ההיכל, קודש הקודשים. Present three stages: (1) a single unified 10-ring concentric placement board placing all ten levels from the outside inward with non-overlapping responsive layouts on both phones and wide screens (giving rank clues on LITTLE and omitting them on BIG and TEEN), (2) an interactive schematic map stage highlighting sanctity zones from outer walls to the Holy of Holies and asking which sanctity level is marked, and (3) an interactive step-by-step sanctity tour stage progressing along the ten levels with walked-leg progress and directional questions (next inward on LITTLE, mixing inward and outward steps on BIG and TEEN). Keep all diagrams schematic with no present-day entrance instructions.
- **שלושת המחנות** uses three concentric regions. Match מחנה ישראל, מחנה לויה and מחנה שכינה to their boundaries in the wilderness and then in Jerusalem. Distinguish the encampment of the four banners, the Levites surrounding the Tabernacle and the courtyard inward. Their permanent counterparts run from the gates of Jerusalem to the Temple Mount, from the entrance of the Mount to the courtyard gate and from that gate inward. Follow Rambam 7:11. עזרת כהנים is a specific sanctity level.
- **דגלי השבטים** places one representative of each banner at a time. East יהודה יששכר זבולון, south ראובן שמעון גד, west אפרים מנשה בנימין, north דן אשר נפתלי. Distinguish encampment from travel. Show both travel interpretations with explicit captions, כתיבה retaining relative compass positions and כקורה in successive groups led by יהודה, ראובן, אפרים and דן. Display the four tribal groups only. For the lead banners use sky blue, red, black and sapphire respectively, following [Bamidbar Rabbah 2:7](https://he.wikisource.org/wiki/במדבר_רבה_ב_ז). Do not imply exact positions within a group or count Levi among the twelve. Use Numbers 2, 10:14–28, Yerushalmi Eruvin 5:1 and Rashi to Numbers 10:25.

Use three stages for עשר קדושות: the unified 10-ring placement board followed by the interactive schematic map stage (4/5/6 stations by level) and the interactive sanctity tour stage (4/5/6 steps by level). שלושת המחנות has two boards, shuffled on BIG and TEEN. For דגלי השבטים play one, two or three distinct waves per formation by level, shuffling formation order and applying quarter-turn compass rotations to the encampment/box diagrams on BIG and TEEN while preserving clockwise compass order and accurate direction labels. Add rank or direction clues on LITTLE. Keep the interpretation and the destination visible after placement.

### לימוד · illustrated sources and study units

For every game that provides a study unit in `study.json` (currently 48 lessons spanning Torah, Mishnah, Jerusalem, Hebrew, Math, Geometry, Science, Anatomy, and Geography), place an open book labeled לימוד beside רמז in the game toolbar. Open a scrollable, untimed study unit with a close control that stays reachable. Present the Hebrew sources and explanation on the right and the labeled diagram or reference cards on the left when there is space for two columns. On a narrow screen the diagram or cards follow the text. Keep the same question, selected pieces, score, map orientation and answered steps on return. A study unit never selects an answer or reveals the current board's solution. It remains distinct from the temporary hint.

Both apps read the same offline units in `study.json` and draw from the game's complete subject material, independent of difficulty and shuffled subsets.

* For [עשר קדושות](https://he.wikisource.org/wiki/רמב%22ם_הלכות_בית_הבחירה_ז) show all ten levels of the Rambam in order, with the land of Israel as their setting. For שלושת המחנות compare each of the three regions in the wilderness with its counterpart in Jerusalem. Use schematic diagrams and omit present-day entrance instructions.
* For ערי מקלט show [Joshua 20:7](https://he.wikisource.org/wiki/יהושע_כ_ז) and [20:8](https://he.wikisource.org/wiki/יהושע_כ_ח) as read, with all six names at their approximate positions on the north-up map.
* For שערי המקדש show the counts in [Middot 1:4](https://he.wikisource.org/wiki/משנה_מידות_א_ד) and [2:6](https://he.wikisource.org/wiki/משנה_מידות_ב_ו), including the six additions in parentheses, both northern aliases according to Tiferet Yisrael and the two unnamed western openings. Link each of the thirteen openings to its label by a stable number grouped by wall.

## Hebrew calendar and lesson selection

Use the local civil date, converted to the Hebrew calendar offline. Recheck when Home resumes and every 30 seconds while visible. Freeze the date on game entry through replay and changes of difficulty. With מעגל השנה enabled, a game qualifies if any of its occasions or either of the upcoming Israeli portions matches. Intersect that result with active subject and age choices.

Within games that draw randomly from pools containing items tied to an occasion or to the upcoming Israeli weekly portion (in addition to writing/addition topics and Torah paintings: NUMBERS, COLORS, BLESSINGS, ANIMAL_SILHOUETTES, ARK, SIZE_COMPARE, ROLES and PLATES), prefer matching items first in shuffled order while preserving all difficulty constraints, distinctness and balance rules, and backfill any remaining slots randomly from the regular pool.

| Occasion | Inclusive dates |
| --- | --- |
| סוכות | 11–21 Tishri |
| שמחת תורה | 22 Tishri |
| חנוכה | Eight days from 25 Kislev through 2 Tevet, or 3 Tevet after a short Kislev |
| פסח | 9–21 Nisan |
| עשרה בטבת | 3–10 Tevet |
| אדר | 30 Shevat through the last day of Adar, including both Adars |
| יום ירושלים | 28 Iyar |
| שבועות | 6 Sivan |
| שלושת השבועות | 17 Tammuz through 9 Av |
| ימים נוראים | 30 Av through 10 Tishri |

Show the Hebrew date, first matching occasion above and weekly reading in order, separated by a centered dot. Prefix the preholiday periods for סוכות, פסח and עשרה בטבת with לקראת. Omit a redundant אדר label except ראש חודש אדר on day 30. Join double readings with a maqaf following פרשת. Retain **all** matches in lesson selection, including simultaneous חנוכה and עשרה בטבת on 3 Tevet after a short Kislev.

Use the upcoming Shabbat including today. Reject impossible dates including Adar I in a common year. Account for late Elul crossing into the next year. In Tishri, days 1–2, 10 and 15–21 have festival readings, 5–6 have וילך and remaining Shabbatot before 22 have האזינו. Assign וזאת הברכה to 22 Tishri even on a weekday and to the week leading up to it when it falls on Shabbat. Begin בראשית on the next Shabbat. Skip the Shabbat within 15–21 Nisan. Use the Israeli pairings below in Torah order, keeping חוקת and בלק separate.

* In common years pair ויקהל־פקודי except when Rosh Hashanah is Thursday and Pesach starts Sunday. Pair תזריע־מצורע and אחרי מות־קדושים. Pair בהר־בחוקותי unless Pesach starts on Shabbat.
* Pair מטות־מסעי in common years or when Rosh Hashanah is Shabbat or Pesach starts Thursday. Pair ניצבים־וילך when the next Rosh Hashanah is Thursday or Shabbat.

Follow [the calendar rules](https://eclipse.gsfc.nasa.gov/SEhelp/calendars.html) and [Israeli pairings](https://www.shoresh.org.il/spages/articles/parashathibur.htm). Cross-check against the [Israeli yearly calendar](https://www.hebcal.com/sedrot/5786?i=on) and the Android ParashaTest vectors, including 25 Adar 5786 yielding ויקהל־פקודי, 27 Adar I 5787 yielding ויקהל, and 29 Elul 5786 yielding no weekly portion.

## Recitation and feedback

* Follow one narration rule across all games: a single tap on an item, card or labelled destination reads it aloud immediately whenever that tap is not a final choice that could count as an error (for example selecting the first side of a matching pair, re-tapping a matched item, or tapping a labelled target bin or diagram slot while no piece is selected). Whenever a single tap on a displayed answer submits it immediately and could count as an error, a long press reads that choice aloud; a long press may always read an item aloud unless it serves another interaction or would spoil a concealed card or unlabeled picture whose name gives away the answer. In BLESSINGS, both food cards and blessing cards (including the tree and soil icons at BABY and LITTLE) read on single tap when not submitting a match and on long press when the opposite side is selected. Speak only visible or non-spoiling content, including numbers and symbols with their intended meaning. Keep ordinary taps, keyboard selection and intentional drags working. A hold and its release never select, submit, penalize, score, advance or reveal the solution, even with sound off. Honor the session sound toggle, interruption and board lifetime. Expose the preview to accessibility services. Do not identify concealed cards or supply an answer for an unlabeled picture.

Reserve the maximum highlighted text bounds before playback, including multiline questions, stories, choices and their hints. A change in speech position must leave neighbouring controls, formulas and answer rows fixed. At BIG and TEEN, group active syllables by the whole spoken word. At BABY and LITTLE, keep the aligned syllable spans. A spelling exercise or tapping an individual letter can still point at that letter. Validate both word boundaries and layout before, during and after speech.

Both platforms bundle `noa.onnx`, `noa.json`, `applause.pcm`, `uh_oh.pcm` and the associated licenses from [assets](android/app/src/main/assets) for offline use.

* Sound starts enabled. One session-wide toolbar toggle silences voice, error cue and clapping together. Keep visual feedback and controls usable when muted. Stop playback and clear highlights on mute, navigation, pause or replacement. Preserve prepared readings across a sound toggle. Audio failures leave play available, displaying ההקראה אינה זמינה where feedback permits.
* Read each new playable question once when foregrounded, followed by any lesson readings. Rotation, redisplay of the same prompt and revisiting solved boards must not restart it. Never interrupt an active player request with automatic speech. Tapping a question or speaker explicitly replays it. A new requested reading interrupts earlier playback.
* All activities supply pronunciation separately from displayed text. Use stressed phonemes for the intended meaning, including hard and soft ב, כ, פ. Keep distinct readings of identical spellings in different contexts. Read the sign פתח with stress on the last syllable, including חטף פתח, and the doorway פתח on the first. Distinguish the sound of סגול in vowel lessons from its sound as a color. Preserve text, keyboard answers, highlighting and the same reading on replay.
* Align nonempty written syllables to stressed IPA segments one to one. Strip vertical bars, preserve spaces and skip them when highlighting. Synthesize the continuous utterance locally. Prepare unique clips per board off the UI thread, prioritize taps, and release model resources after preparation. The reference uses Noa with speaker 0, scales 0.45, 1.5, 0.35 and phoneme frame ends. Supply one leading space to Noa before each utterance to give the initial consonant a word boundary, including ק in קמץ. Keep this boundary out of the displayed text, lexical IPA and answer. Shift both syllable endpoints by the space and its interleaved blank. Follow the playback clock with silence and cue offsets. Highlight the current syllable in extra bold at 1.3× on amber without moving controls. Word spelling advances by whole letter names.
* A failed answer plays the embedded uh-oh cue then נסו שוב. Reserve feedback space beneath the board, announce changes politely and keep correct work. Standard challenge feedback lasts 3.5 seconds or until replaced. A newly completed stage plays the first 760 ms of applause at 80% gain with a 160 ms fade before any answer narration. The last stage plays the full recording after answer narration. Never reward a solved stage twice. Use the shared 22,050 Hz mono signed 16-bit little-endian recordings and retain [credits and licenses](guides/credits.md).

## Hebrew writing

**Shared word selection.** Use the 54 Torah portions, ten occasions and five verified countable objects per topic in [StudyTopic](android/app/src/main/java/com/doradsoft/ulpan/StudyTopic.kt). Each topic provides seven short (up to four letters) and seven longer (five or more letters) words plus five distinct Torah-sourced countable objects. Count cups of juice among Pesach items. Include גפן for נשא (Numbers 6:4) and אתון for בלק (Numbers 22:21). Include matching occasions first and then the portions in order. אדר uses פורים, and ימים נוראים uses עשרת ימי תשובה on 3–10 Tishri. If no topic applies use שבעת המינים (Deuteronomy 8:8). Shuffle each source and take turns drawing one previously unused word from each until five distinct words have been chosen. Show each source. קטנים uses words up to four letters. גדולים uses all lengths, נוער five letters or more. A replay gets a new deal. A level change starts fresh.

Read the prompt, then the complete word, then spell it letter by letter including the full names of final forms. Use the contextual pronunciations in [WordReadings](android/app/src/main/java/com/doradsoft/ulpan/writing/WordReadings.kt). The word speaker replays both readings. Each letter separately reads its name, highlighting only that occurrence even for repeated letters. Keep the original RTL positions, focus and progress.

### TYPING · מילות השבוע

Available from קטנים. Show מילה i מתוך 5, הקלידו את המילה and a focused single-line native RTL field with autocorrection off. Request Hebrew where supported, leaving the system keyboard choice with the player. Provide שפה where the system picker is available. Ignore niqqud, cantillation, LRM/RLM and outside whitespace for scoring. Preserve exact spelling, final forms and internal separators.

* Lock the longest correct prefix against deletion and replacement. Mark its cells with green checks. Retain only the first wrong Unicode scalar after that prefix, underline the error in red, mark its cell with a cross and block further input until the player deletes the mistake. Even deleting a selection preserves locked letters. Process composition, pasted text and suggestions against the current draft, ignoring proposals over 48 UTF-16 units. Keep the insertion point at the end. Lock a completed word pending explicit submission.
* Expose letter names and נכון, שגוי or טרם הוקלד. Report המילה שונה מהדוגמה on error. Preserve the draft and rejection state through rotation. בדיקה, keyboard Done or a single Enter submit nonempty text. Empty submissions do nothing. Reject incomplete words without clearing them. Success locks the field, disables the card, and enables advancement. Keep shortcuts out of the field.

### TRACE · אותיות ומילים

Start in מילים with אותיות סמוכות checked. Each of מילים and אותיות keeps a separate five-round notebook, including ink, through mode switches and rotation. Standalone practice shuffles five distinct letters from the alphabet, adding ךםןףץ at גדולים and נוער. All word decks retain correct final letters at every level.

* Prompt כתבו את המילה or כתבו את האות followed by the letter name. In word mode render an RTL strip with live and accepted ink over pale remaining models. Show previous handwriting on the right and the next model on the left, keeping empty margins at the ends. Turning off neighbors enlarges the focused letter without losing work. Expose בכתיבה, הושלם and טרם נכתב per occurrence. Announce the next letter after completing one. Show the player's complete handwritten word when solved.
* Use the ordered paths for all 27 forms in [TraceLetters](android/app/src/main/java/com/doradsoft/ulpan/writing/TraceLetters.kt) for rendering and grading. Use a 100-unit square, guides at 5, 20, 50, 80 and 95 with emphasis on 20 and 80. Show an amber start dot, a direction arrow and קו i מתוך N. Dash spacing is 10, 16 or no dashes in ascending level order. הדגמה names the letter and animates the next stroke for 1.5 seconds with a 350 ms hold.
* Consume drawing gestures without scrolling the page. Stop narration and demonstration on pen-down. Record at most 512 points, ignoring motion of 0.65 units or less. On release accept lengths 55–170% of the model, endpoints within 12 units, and 65 matched samples equally spaced along each path with mean error at most 9 and maximum error at most 17. Reject taps, reversals, shortcuts and scribbles. Fade rejected ink in red over 600 ms. Keep accepted strokes in notebook coordinates and let ביטול קו undo one across letter boundaries until solved. Reward only the completed word or standalone letter.

## Matching and line controls

Use one matching model for both a single shuffled deck paginated by capacity and an ordered set of nonempty boards that can differ in size. Each pair has a unique identity on its board and separate presentations, accessible labels and readings on its two sides. Save the deal seed, page, solved first-side slots and pending endpoints. Restore the same deal and selections on recreation. Count solved pairs across pages, display לוח i מתוך N by page and require every pair before advancing.

Line matching deals the right column first (1–4), then an independent permutation on the left (א–ד, keyboard A–D). Allow both permutations with two pairs. With more pairs exclude the identity and avoid repeating a consecutive pattern. Tap either side, then its partner, or drag between the two in either direction. A tap on the same side changes the pending selection. Ignore invalid drops and preserve locked pairs. Keep lines anchored through resizing. A pending line is gold. Correct pairs lock with two checks and a persistent colored line. A mismatch shows a red line for 350 ms then fades it over 650 ms, with the retry cue below the board. The next attempt clears the mismatch.

Speak the page instruction on entry. A tapped card reads its own content, including locked cards. Use the remaining side's prompt for a pending pair. Celebrate each completed board and the full game separately. The primary action or Enter advances, then משחק נוסף redeals from the first page with a fresh seed. Avoid the previous opening and final layout when alternatives exist.

## Mathematics and colors

Levels here follow BABY, LITTLE, BIG, TEEN in that order. Each game uses its own subject card. Preserve Hebrew readings for labels, prompts and hints, and keep arithmetic and degree expressions left to right.

### Fractions

Use LITTLE through TEEN. Display stacked numerator, bar and denominator. Read each fraction as written. Use integer arithmetic for scoring. The three decks in level order are

- LITTLE — 1/2, 1/3, 1/4, 3/4
- BIG — 2/3, 1/5, 2/5, 4/5, 1/6, 5/6
- TEEN — 3/5, 3/7, 5/7, 3/8, 7/8, 4/9, 8/9, 7/10

| Card | Session and success condition |
| --- | --- |
| שברים | Match cakes showing n remaining pieces out of d equal slots to n/d on two boards of 2, 3 or 4 pairs, sampling distinct reduced values through denominator 4, 6 or 10 with varied cake flavors, start angles and occasional non-contiguous slices at BIG and TEEN. Both sides read the fraction. |
| פרוסות של עוגה | Five distinct shuffled targets sampled from proper fractions through denominator 4 (LITTLE, adding 2/4), 6 (BIG) or 10 (TEEN) with varied cake flavors and start angles. Drag pieces from the pile to any empty slot of a divided cake. Ignore occupied or outside drops. Tapping the pile fills the next slot. Tapping a slot toggles it. Undo removes the last placed slice, preserving order on restoration. Enable בדיקה with any selection and accept exactly n filled slots out of d. |
| סל הרימונים | Five shuffled משלוח מנות rounds sampled procedurally from valid whole-fruit `(total, fraction)` pairs within totals 3–8 (LITTLE, denominators 2–4), 6–12 (BIG, denominators 3–6) and 10–16 (TEEN, denominators 4–10), with varied pomegranate tilts and orientations. Toggle individual pomegranates and show the selected count and target. Enable בדיקה with any selection. Accept when selected × d = total × n. Preserve the selection on retry. |
| מאזני שברים | Five shuffled comparisons sampled from all proper fractions through denominator 4, 6 or 10. Include one equal pair on LITTLE and one or two equal pairs on BIG and TEEN (each pairing a reduced and an equivalent expanded fraction in random order), with the remaining unequal pairs covering both sides. Prefer previously unused written fractions. For TEEN use different denominators and gaps up to 1/6. Vary the values, not only the order. Tap either pan to hear it. Compare cross products and lower the heavier pan or balance the scale. |

Basket rounds are sampled procedurally per level without repeating a `(total, fraction)` pair in a game.

Lesson references include בראשית י״ח ו׳ for cakes, משנה בבא מציעא א׳ א׳ for shares, דברים ח׳ ח׳ for pomegranates and ויקרא י״ט ל״ו for scales.

### Arithmetic and visual matching

- **חיבור** starts in פריטים. Switching to מספרים or back starts five new rounds. Keep the mode on level change. Items draw five distinct countable objects from the current holiday or parasha topics and sources used by the writing game (varying operand card accents across rounds). Tap groups to toggle counts and tap numbers for speech. Tap one shuffled answer or use its number key. Offer 2/3/4/4 distinct choices. Distractors use offsets ±1, 2, 3 up to 30 and ±1, 2, 9, 10, 11, 20, 30, 100 above 30, within the allowed positive range. BABY samples five of 1+1, 1+2, 1+3, 2+2, 1+4 and 2+3 with random order of operands. Other levels use five distinct totals. LITTLE totals 4–10 with operands 1–7. BIG item totals 11–18 with operands 1–10 and numeral totals 20–99 with operands 10–89. TEEN item totals 19–30 with operands 4–15 and numeral totals 200–999 with operands 100–899.
- **מספרים של מצווה** matches a countable illustration and its spoken Hebrew clue to a spoken numeral. Sample from the 33-clue bank described below. Preserve distinctions such as the central shaft versus side branches and the shamash versus the mitzvah lights. See [the game guide](guides/games.md) for sources.
- **עולם הצבעים** uses the first 4, 6 or 8 colors through BIG. Ordered associations are red pomegranate, blue jug, yellow lemon, green apple, purple grapes, orange orange fruit, white feather and pink rose. Each half of the palette appears on two consecutive boards, once with objects and once with Hebrew names, matched to outlined paint splashes. Show objects first at BABY and LITTLE, names first at BIG. Speak the subject or word on the right and the color on the left.

### Geometry

Draw diagrams with uniform scaling, explicit right-angle squares and accurate equality marks. LITTLE diagrams are upright, BIG rotates up to 30° either way and TEEN permits full rotation.

- **משולשים** has two three-pair boards from LITTLE. First classify by sides as שווה צלעות, שווה שוקיים with כאן רק שתיים שוות, and שונה צלעות. Then classify by angles as חד זווית, ישר זווית or קהה זווית using 68–77°, 90° and 112–136° (74–83°, 90° and 98–109° at TEEN). On this second board show and read חברו את המשולש לסוג שלו לפי הזווית המסומנת at LITTLE and חברו את המשולש לסוג שלו at BIG and TEEN. Keep the orange corner cue through BIG. At TEEN omit it, retaining the geometric right-angle square as a thin unfilled outline. Keep the dedicated זוויות game unchanged.
- **זוויות** starts at LITTLE. Match חדה, ישרה and קהה to rays, then to the orange marked corner of a triangle. Use 36–66°, 90° and 112–136° (74–83°, 90° and 98–109° at TEEN). BIG and TEEN add a measured-angle board with three or four distinct angles respectively, drawn from 30°, 60°, 90°, 120° and 150°, then a four-pair board of angle relationships.
- **זוויות בין ישרים** at BIG and TEEN asks players to mark one of the four relationships per shuffled round. Permute the displayed sector numbers 1–8 per round and map keyboard keys 1–8 to the matching displayed badge. Tap a sector or use keys 1–8. Ignore the orange reference. Indicate a mistake in red for 850 ms and show a requested hint for 2.2 s.

For both relationship activities draw two parallel lines and a transversal at 62°, 72°, 108° or 118°. BIG allows mild tilts (±14°, ±22° or 0°) and TEEN rotates the diagram by ±16°, ±74° or ±90°. Index sectors 0–3 then 4–7 clockwise from each parallel's positive direction. Pick interior reference 0, 1, 6 or 7 for מתחלפות and חד צדדיות, and any sector 0–7 for מתאימות and קודקודיות. The partner index equals the reference XOR 6 for מתחלפות, 4 for מתאימות, 2 for קודקודיות and 7 for חד צדדיות.

### Moving shelves

Each of the seven subjects is a separate card. Use three phases of four distinct requests with no immediate repeat across phases. Show the instructor with a replayable thought bubble. The two fridge shelves scroll in opposite directions, wrap after intervening objects and carry a mixture of items with stable identifiers and key badges 1–9 then A–C. Use two visible columns or three when the lane is at least 510 logical units wide with five or more objects. Advance one slot per 2.6 s or 3 s by lane. Fade clipped objects and disable substantially clipped targets. Pause on contact. Provide pause and alignment controls and independent step arrows.

Put at least one correct object on each shelf. Find all 2/3/4 targets by phase, always two for colors. Mark each only once and show the count. Preserve found objects on retry and restoration. Total objects by phase are 8/8/10 at BABY, 8/10/12 at LITTLE, 10/10/12 at BIG and 10/12/12 at TEEN. Quantities use grouped bananas, connected yogurts and partly filled egg cartons. Mix packages and distract with adjacent quantities and common calculation errors. Read counts with the correct Hebrew gender. BABY also sees a visual shape or color cue.

| Card | Requests by level |
| --- | --- |
| כמה על המדף? | Match quantities 1–5, 3–8, 4–12 or 7–12. |
| פירות בצבעים | Through BIG. Find both fruits of the requested hue among pomegranate and strawberry, lemon and banana, apple and pear, grapes and plum, orange and apricot, grapefruit and guava. |
| עוגיות בצורות | BABY uses circle, triangle, square, star and heart. LITTLE adds oval and rectangle. BIG adds rhombus, pentagon and hexagon. TEEN uses the five added shapes. Rotate up to 7°, 20°, 55° or 179°. Include two fruit distractors. Never reject a square as a rectangle or rhombus. |
| חיבור על המדף | LITTLE sums 3–8, BIG sums 6–12, TEEN missing addend (either position) 3–12 excluding 10 with carry. |
| חיסור על המדף | BIG differences 2–10 with minuend up to 14. TEEN uses borrowing with direct differences and missing subtrahends 3–12 excluding 10. |
| כפל על המדף | BIG products 4, 6, 8, 9, 10 and 12 (including both 3×4 and 2×6). TEEN missing factor (either position) 5–12. |
| חזקות על המדף | TEEN finds a missing base 2–12 in squares or up to 9 in cubes. |

### יום-יום · מדידת זמן

**מה השעה?** cycles four times through reading, setting and building an analog clock (shuffling the four groups and read/set order within groups on BIG and TEEN). Use distinct hours for read and set. LITTLE uses whole hours. BIG uses all four quarters once per mode. TEEN mixes five-minute marks with up to two quarter/o'clock times and hides the 1–12 hour numerals on the reading, setting and hand-placement clock faces, keeping the 60 tick marks with emphasized hour and quarter ticks (temporarily restoring numerals during a hint). Read the Hebrew time naturally including half past, quarter to and remaining minutes. Hints for reading and setting last 4.2 s.

- Read by choosing one of three times at LITTLE or four at higher levels. Vary hour and minute distractor patterns so the target is not consistently the middle minute option.
- Set from a different initial time by dragging hands or using hour and minute step controls. Carry through twelve in both directions and verify the result modulo 720 minutes. Clockwise from twelve, the short green hand moves 0.5° per elapsed minute and the long orange hand 6° per minute.
- In round 3 place missing hours with 12 at the top. In round 9 place minutes 00–55 in steps of five with 00 at the top, or hours again at LITTLE. Leave 3/6/12 blanks by level. In rounds 6 and 12 place both hands with distinct destinations separated by at least two clockwise marks. Accept the correct hour numeral or the true fractional hour tip within 12°. Use puzzle placement by drag or by selecting a piece and then its destination.

## Matter, atoms and paint

Use the same offline `matter.json` examples and Hebrew readings on both platforms. Keep chemical symbols, signed values in °C, equations and physical group numbers left to right. The hint may reveal an answer temporarily, but cannot change a selection or solve a stage.

- **STATES** and **MAGNETS** use the classification boards with `materials.json`. Teach the states of pure substances at 20 °C and one atmosphere. For pure metals at 20 °C distinguish strong attraction to an ordinary magnet (iron, cobalt or nickel in this set) from no strong attraction. Include at least one strongly attracted metal and one other in every round. Do not equate a weak response with zero magnetic susceptibility.
- **TEMPERATURE** displays a fluid column with gas at top, liquid in the middle and solid below. Begin each substance with randomized, unnumbered initial handle positions separated from the exact targets and from each other. Move the lower divider to the melting point and the upper to the boiling point in either order. Give each divider its own drag grip, single-degree adjustment controls and an accessible name. Reveal the value on movement. An incorrect placement is red and adjustable. Snap a close release to the exact integer target and lock it green with a check. A locked boundary cannot move. Solve only after both are locked. Vary the scale without reversing it or crossing the dividers. State that values are approximate, in degrees Celsius at one atmosphere. Test water at 0 and 100, negative values and a swapped attempt. Big children get water and two other substances in random order. Teens get five different substances from the 12-substance bank.
- **ELEMENTS** uses the shared puzzle input on compact excerpts of the periodic table. Keep IUPAC group headings in ascending physical order and periods increasing downwards. Each session shuffles four different blocks drawn from the eight-block bank. Leave some elements fixed as context and shuffle the tray. Big children fill three vacancies marked with atomic numbers. Teens fill five vacancies without numbered clues. Tap a piece to hear its name, then tap its destination, or drag it. A misplaced tile cannot replace a correct tile. Check the placement of symbols, names and atomic numbers against the group and period.
- **MIX_COLORS** uses the simplified traditional paint palette, not light. Explain that actual shades depend on pigments. LITTLE starts with four simple recipes and two answer swatches. BIG uses six recipes with four choices drawn from the expanded recipe bank, shuffling which three rounds ask for a missing input. Shuffle the two paints and vary the recipes each session. Show the two paints in an equation and ask for the result. At the oldest supported level also ask for a missing input. Support spoken names and a non-color cue. One correct answer per question. In particular blue and yellow give green, red and green give brown, and black and white give grey in either order.

Reference data come from [OpenStax Physics](https://openstax.org/books/physics/pages/a-reference-tables), the [Royal Society of Chemistry](https://periodic-table.rsc.org/), [IUPAC](https://iupac.org/what-we-do/periodic-table-of-elements/), [Illinois Physics](https://van.physics.illinois.edu/ask/listing/400), [KIT](https://publikationen.bibliothek.kit.edu/10062003/1976#page=21) and [Questacon](https://www.questacon.edu.au/sites/default/files/assets/discover/questacon-at-home/%5BQLAB%5D%20Questacon%20at%20Home%20-%20Colour%20mixing%20-%203-6.pdf).

## Gates, blessings and sorting

The [game guide](guides/games.md) records the teachings and sources for these cards. Level sequences run from BABY to TEEN, with a dash for an unavailable level.

### שערי ירושלים · GATES

Shuffle eight photographs and names into boards of 2 / 3 / 4 / — pairs. Include every gate exactly once, keeping a shorter final board. Use the shared line matching rules. Pictures on the right have numbers. Names on the left have letters. Keep the spoken name and syllable emphasis below the photograph so the gate stays visible. Preserve the source תהלים קכ״ב, ב׳. Replay changes grouping.

### סיבוב שערים · TOUR and שערי המקדש · TEMPLE

Auto-read each unanswered question on entry and allow replay. Offer distinct shuffled answers stable for the session, step and difficulty. Tap an answer or use its number. Show mistakes in red and allow retries. Mark each correct step once on both the progress strip and map. Tapping any step or marker jumps to it. Returning to solved steps shows the answer and allows speech without scoring again. Preserve order and completed gates through difficulty changes. Clear wrong selections when changing step or level. Advance only after solving, wrapping to the next unanswered step. Show N of N once every gate is solved, even when answered out of order. Start a different itinerary on replay.

The toolbar hint shows all answers linked to their positions with readable labels clear of the openings. Dismissing hints and enlarged views leaves the current step intact. Render photos, plans and coordinates in physical orientation throughout, independent of text direction.

* **TOUR** starts at a random gate in either direction. The clockwise perimeter is שער יפו, השער החדש, שער שכם, שער הפרחים, שער האריות, שער הרחמים, שער האשפות, שער ציון. Offer — / 2 / 4 / 6 choices for איזה שער לפנינו? and allow dragging a name onto the photograph. Animate a first-person approach into the gate photo. Keep the offline aerial, route view, enlargement and interactive markers. Use the 1180 × 724 reference path and positions in `TourMap`, without quarter labels. A single red pointed circle shows the viewer’s sightline. Blend from the moving camera into the photograph heading by the shortest turn. At rest the respective headings are 12, 78, 35, 38, 175, −176, 60 and −110 degrees clockwise from physical right, independent of travel direction. Color only actually walked consecutive legs green. Jumps and wraparound add no leg.
* **TEMPLE** shuffles all thirteen courtyard openings and offers — / — / 4 / 6 answers to איזה שער מסומן? Distinguish the schematic עזרה from the zoomable modern Temple Mount photograph viewed from the south. Explain each wall and its order. Mark only the six additions in the count of אבא יוסי בן חנן with parentheses. Seven ordinary names follow the Sages. Northern aliases describe the same openings. Western labels give positions because the Mishnah leaves them unnamed. Follow מידות א׳ ד׳–ה׳, ב׳ ו׳ with תפארת ישראל and שקלים ו׳ ג׳.

| Wall | Physical order | Labels |
| --- | --- | --- |
| North | West to east | שער הניצוץ also שער יכניה, שער הקרבן, (שער הנשים), שער בית המוקד also שער השיר |
| South | West to east | (שער העליון), שער הדלק, שער הבכורות, שער המים |
| East | North to south | (פשפש צפוני), שער ניקנור, (פשפש דרומי) |
| West | North to south | (פתח מערבי צפוני), (פתח מערבי דרומי) |

### ברכות הנהנין · BLESSINGS

Play four line boards with one distinct food per first blessing. Treat each plain food separately and speak the distinguishing blessing words. Draw one each from the tree and ground pools without replacement across boards. Change the produce set on replay. BABY includes a small matching clue. LITTLE pairs produce with a tree or soil illustration alone. Tapping the illustration speaks the blessing. BIG uses text, randomly pairing the four extra blessings (bread, מזונות, הגפן, שהכל) across the four boards and shuffling board order. TEEN uses all six every board. Follow ברכות ו׳ א׳ and the rulings linked in the guide.

| Examples | Spoken answer |
| --- | --- |
| Apple, grapes, pomegranate, orange, pear, plum, apricot | בורא פרי העץ |
| Cucumber, tomato, watermelon, pepper, strawberry | בורא פרי האדמה |
| Wheat bread | המוציא לחם מן הארץ |
| Cooked wheat noodles | בורא מיני מזונות |
| Pure grape juice | בורא פרי הגפן |
| Milk, hard-boiled egg | שהכל נהיה בדברו |

### Drop boards

Play five boards each. Shuffle pieces and targets. Arrange pieces from the right, in two rows above four pieces. Tap a piece and its destination or drag into a highlighted lane. Accelerate downward for 400 ms, blocking additional choices. A wrong drop returns in 280 ms and can be retried. Consume a correct piece once. A shared target remains available for its other pieces. Preserve accepted drops across rotation.

* **PLATES · מאכלים וכלים** pairs each food with exactly one vessel. Shuffle the bread and plate board (בראשית י״ח ה׳) with four different settings drawn from apple and basket, orange and bowl, cake and baking pan, cookie and tin, chocolate and box, egg and egg cup. Use 2 / 3 / 4 / 4 sizes with varied gaps, closer together at higher levels. Draw each piece at the same scale as its vessel's inner space. Speak the board-specific question and identify each item and its size rank for accessibility.
* **ARK · תיבת נח** uses 4 / 6 / 8 animals per board from LITTLE (2+2 on LITTLE, mixing equal and asymmetric 4+2 / 2+4 splits on BIG and 5+3 / 3+5 splits on TEEN). Cycle reshuffled decks before reusing species, minimizing overlap between successive boards. טהורות · שביעיות includes cow, sheep, goat, deer, gazelle, ibex and domestic water buffalo. טמאות · זוגות includes camel, donkey, rabbit, pig, lion, zebra and elephant. Spread each match into seven or two over 540 ms in the ark. See בראשית ז׳ ב׳ and דברים י״ד.
* **ROLES · כהן, לוי וישראל** deals — / 3 / 4 / 6 spoken clues, one per role plus a rotating fourth on BIG, two per role on TEEN. Cycle five clues per role, avoiding successive repeats. Reveal the specific source on every match. In the usual reading order all three groups are present. כהן takes the first aliyah, blesses, serves at the altar, offers incense and sounds the trumpets over offerings. Preserve the five finger openings and raised right hand in the approved blessing illustration per אורח חיים קכ״ח י״ב and משנה ברורה מ״ג. לוי takes the second aliyah, sings, guards Temple gates, carries the covered Ark in the wilderness as a son of Kehat or receives the tithe. ישראל clues cover the third aliyah, the original territorial allotment, David of Judah, **האב** redeeming his firstborn son whose mother is a בת ישראל and **בעל האתון** obligated in פטר חמור.

## Visual recognition and placement

### גבוהים ונמוכים · SIZE_COMPARE

Play five distinct comparisons with balanced tallest/shortest prompts from LITTLE upward and low animal repetition across rounds. Tap or use a number and reveal heights on success. Use [rounded adult shoulder heights](heights.md) in cm across all fourteen animals (from ארנב 15 up to פיל 300). Keep adjacent ratios at least 1.55. The first two levels scale two images proportionally with a maximum ratio of 5.3. BABY asks for taller only with a minimum ratio of 2. LITTLE can ask either direction. BIG shows two equally sized images, TEEN three. Ask גבוהה יותר or נמוכה יותר for two and הכי גבוהה or הכי נמוכה for three.

### Paintings

Use fifteen offline scenes. Keep the full תנ״ך על הפרק captions, vocalization, cantillation, commentary and image descriptions for בראשית chapters 2, 9, 13, 21, 24, 25, 29, 33, 37, 41, 45 and 49, one per portion, on 800 × 450 coordinates. For the cows in chapter 41 use the closing words of verse 3 that describe the animals standing on the riverbank, with vowel marks and cantillation. Tapping the caption opens the full text. The three 750 × 500 scenes show Noah's ark for נח, Sinai camp for פסח, שבועות, יתרו, במדבר or ואתחנן and first fruits for שבועות, סוכות, כי תבוא or עקב. Shuffle then prioritize the current reading or season. Deal three different scenes per play for DIFFERENCE, HIDDEN and JIGSAW.

* **DIFFERENCE · מראות התורה** and **HIDDEN · אוצרות הפרשה** sample 2 / 3 / 4 / 5 details per scene from the first 4 / 6 / 8 / all eligible details in recognition order. For differences place the unchanged painting beside a variant on a random side. Change only authored regions using texture-preserving copies, scale, reflection or tint, blended by polygon masks or feathered ellipses. Accept each difference on either painting. For hidden details show and read tappable crops from the painting. Use physical top-left coordinates and nearest bounds with center distance as a tiebreaker. Allow 14 logical units of touch tolerance converted to 10–45 painting units. Ignore repeat finds. Hold for 2.25× synchronized zoom. Hint marks the first missing detail for 1.7 seconds or until found.
* **MEMORY · זוגות מהתורה** uses three boards with 2 / 4 / 6 / 10 pairs. Prioritize relevant scenes on the opening board and rotate unused scenes and distinct detail crops derived from each painting across boards. Show one recognizable detail from each painting with its short Hebrew name. Speak the name on every new flip, including a final pair, without revealing face-down identities. Keep the full painting accessible after matching. Reserve a pair for other scenes even on two-pair boards. Shuffle exactly two of each. Tap two distinct face-down cards for one move. A match stays visible and awards a point and another turn. Tap a matched picture for the enlarged caption. A miss locks the board for 1.25 seconds before concealment and the next turn. Allow solo or 2–4 local players here only. Carry points across boards. The first player opens a fresh game. Highlight the cumulative leader at the end of a board and let that player open the next board. For tied high scores, scan forward cyclically from the usual rotating seat (zero-based board index modulo player count) to the first tied leader. Share tied wins at the end. Replay and difficulty or roster size changes reset scores. Preserve roster when changing difficulty.
* In local multiplayer, tap any player on the scoreboard to edit a short display name. Show it in the score, turn and result labels, including accessibility. Trim whitespace and keep one line of up to 12 characters. Cancel leaves the old name. Clearing restores שחקן and the seat number. Names belong to stable seats for the current game session across boards, replay and difficulty changes. Keep them on the device, out of accounts, network, analytics and permanent storage. Renaming never changes cards, points, turns or pending moves. Validate board, player and revision in the turn model, advance revision on accepted moves and ignore stale moves and timers.

### Shared placement boards

Drag or tap a piece then its destination. Preserve selection and placements on rotation. Lock correct placements, count them and mark wrong spots for 650 ms. Support accessible piece and target names. For shadow-based boards prefer the actual hit slot, then accept a nearby intended slot within 18% tolerance. Hint reveals answers for 4.2 seconds.

* **JIGSAW · סיפורי התורה** cuts a painting into 2×2 / 3×2 / 4×3 / 5×4 pieces with randomized complementary tabs and flat outer edges. Shuffle the tray away from solved order. Guide opacity is 50 / 32 / 15 / 0 percent. Allow 24% placement tolerance. A 3.2-second hint shows the image and selected destination. Finish with the whole picture.
* **ANIMAL_SILHOUETTES · חיות ובהמות** asks למי שייך הצל? across five boards of 2 / 4 / 6 / — drawn from reshuffled decks of the fourteen animals without consecutive-board overlap. BIG rotates dark silhouettes across ±25°–±150° and 180° at 73% scale. Show color on match or hint.
* **REFUGE · ערי מקלט** uses an approximate north-up 1000 × 1200 map. In north-to-south order the west bank has קדש in הגליל (523,196), שכם in הר אפרים (425,621), חברון in הר יהודה (350,932). The east has גולן in הבשן (715,243), ראמות in הגלעד (730,577), בצר in המישור (691,900). LITTLE places three on each bank separately then two complementary mixed triples. BIG places all six with region labels, TEEN all six without them. Give accessible bank and area cues. See יהושע כ׳ ז׳–ח׳ and מכות ט׳ ע״ב.
* **COMPASS · רוחות השמים** uses a red north point and physical clockwise 45° increments. East is always a quarter turn clockwise from north. LITTLE starts north-up with two opposing directions, the other pair, three, then four. BIG places four cardinal, four intermediate with cardinals supplied, six (leaving two random directions out of all eight as givens), then all eight at a random cardinal orientation. TEEN uses four distinct random rotations from all eight orientations (at least three nonzero) with all eight missing. See בראשית י״ג י״ד and כ״ח י״ד.

### Anatomy · אנטומיה

Use five separate physical-orientation illustrated puzzles. The surrounding structures and the supplied parts stay in place. A piece is a cutout of the actual structure, with no jigsaw tabs. Select a labeled cutout to hear its name, then tap its outline or drag to it. Only the cutout follows the finger or mouse. Its frame, label and tile background stay in the tray. An error colors only the attempted outline. The 4.2-second hint temporarily restores the full diagram. Preserve placements and the deal through rotation. Hide 2 / 3 / 4 of five structures at LITTLE / BIG / TEEN. Leave at least one in place. Each board in a session must have a different diagram. Sample the missing set independently on replay. See the [anatomy guide](guides/anatomy.md) for the illustrated boards. Align the tray below or alongside the drawing without mirroring left and right. Each diagram is schematic.

* **CIRCULATION** includes four distinct views. Connect the heart, liver and kidneys via the systemic circulation, including major vessels and capillaries. Distinguish parallel organ blood supply from a sequential route. Then trace the pulmonary circulation, and complete the four chambers and aortic arch in the heart section. Blue indicates blood with less oxygen and red indicates oxygen-rich blood. See [NHLBI on blood flow](https://www.nhlbi.nih.gov/health/heart/blood-flow).
* **DIGESTION** places the mouth, esophagus, liver, stomach and small intestine with the colon surrounding the small intestine. See [NIDDK on digestion](https://www.niddk.nih.gov/health-information/digestive-diseases/digestive-system-how-it-works).
* **NERVES** shows the cerebrum, cerebellum, spinal cord and the nerves to the arms in a posterior view. See [NICHD on the central and peripheral systems](https://www.nichd.nih.gov/health/topics/neuro/conditioninfo/parts) and [NINDS on brain structures](https://www.ninds.nih.gov/health-information/public-education/brain-basics/brain-basics-know-your-brain).
* **RESPIRATION** places the nasal cavity, trachea, right and left lungs and diaphragm. The right lung has three lobes, the left two. See [NHLBI on the respiratory system](https://www.nhlbi.nih.gov/health/lungs/respiratory-system).

* Include close-ups of the digestive and nervous systems. For **RESPIRATION**, trace the branches through the bronchi and bronchioles, then explore the air sacs with the surrounding capillaries. Use the [respiratory illustrations](guides/respiration.md). Keep these diagrams at organ and tissue scale.
* **SKELETON** covers the whole skeleton, upper limb and lower limb on three distinct [cutout boards](guides/skeleton.md).

## Hebrew vowel points · עברית / ניקוד

From קטנים through נוער use three separate subjects. The sign sets are cumulative. Start with פתח, קמץ, חיריק, צירי, סגול, חולם. Add שווא, קיבוץ and שורוק at גדולים. Add חטף פתח, חטף סגול and חטף קמץ at נוער. Keep visually similar signs distinct, including the above-left dot of חולם and the dot beside ו of שורוק. Put the two dots of the שווא on the right in composite signs. Use the [Hebrew Academy's names and signs](https://hebrew-academy.org.il/wp-content/uploads/2024/11/meeting227.pdf#page=14). On both drawing and word boards a temporary hint shows the model for four seconds without changing progress.

* **NIQQUD_NAMES · שמות סימני הניקוד** uses the shared line matching game. Shuffle the full set, deal three boards of 2, 3 or 4 pairs per board by level, and connect each mark to its exact name. Either card speaks the name. Use a neutral letter placeholder for locating marks and show ו for שורוק.
* **NIQQUD_DRAW · כותבים ניקוד** asks for five distinct signs by spoken and written name. Draw the missing mark freely beside the supplied carrier. Center the name, listen and drawing controls over their full touch surfaces. On the writing board use a quiet solid outline for the letter placeholder. Show dashed paths along the exact target strokes and small hollow rings centered on the target dots at LITTLE and BIG, lighter at BIG. TEEN draws without guides. Use the same physical coordinates as scoring, including חולם above the left and שורוק beside ו. Paint guides behind the ink, replace them with the solid gold model during a hint, restore them after the hint, and hide them on success. Only the child's ink counts. Accept taps for dots and strokes in either direction. בדיקה checks position, shape, number and relative arrangement without requiring a particular stroke order. Reject extra marks and scribbles. Keep ink after a failed check, allow undo and clear until solved, and preserve ink through resize.
* **NIQQUD_WORDS · מנקדים מילים** plays five different examples from [בראשית א](https://mechon-mamre.org/i/t/t0101.htm). Show the verse reference and pronounce the example on load and on request. Use single words at the first two levels and short phrases at the third. Hide 1, 2 or 3 vowel points among the eligible letters and offer 2, 3 or 4 distinct reusable mark cards by level. Preserve the verse's spelling, dagesh and shin or sin dots. Drag a card to a marked letter or tap the card and then the letter. Speak sign names on selection. Accept each correct placement immediately, including identical marks used several times. Lock correct letters, ignore drops outside open targets and retry a wrong placement without losing work. Reward the complete example only. Expose each open letter and its position without revealing the missing sign.

## Articulation · עברית / הגייה

**ARTICULATION · מוצאות האותיות** is available only at נוער. Use the traditional five places of articulation, from [ספר יצירה, נוסח הגר״א ב׳ ג׳](https://mikraot.com/read/HaGra%20on%20Sefer%20Yetzirah%20Gra%20Version%202%3A3). The mnemonic זשרס״ץ follows [רבנו בחיי בשם רבנו חננאל על שמות ד׳ י׳](https://he.wikisource.org/wiki/מ%22ג_שמות_ד_י#רבינו_בחיי_בן_אשר). The game scores group membership. The ordering of letters within a mnemonic varies across sources.

| Pin | Letters | Answer | X | Y |
| --- | --- | --- | --- | --- |
| 1 | אהח״ע | גרון | .240 | .700 |
| 2 | גיכ״ק | חיך | .495 | .320 |
| 3 | דטלנ״ת | לשון | .535 | .660 |
| 4 | זשרס״ץ | שיניים | .735 | .444 |
| 5 | בומ״ף | פה (שפתיים) | .902 | .556 |

Deal five stages in shuffled order, one per group. For each, ask ״מהיכן הוגים את האותיות?״ and vary the prompt among the full mnemonic, a single letter from the group, or a 2–3 letter subset from the group, revealing the full canonical mnemonic and explanation on success. Read the question and spell the prompted letters with their ordinary letter names (including for final forms at the end of a mnemonic). Replay the group on tap. Fit the shared 4:3 side view (`articulation_profile.webp`) without cropping or mirroring. X and Y are fractions from the image's physical top left. The throat is at the left, the lips at the right. Center numbered answer pins 1–5 on the anatomy, and offer the same five numbered names as touch targets in shuffled button order beside the picture on wide screens or below it on narrow screens. In short landscape windows, group the mnemonic and answer rows together beside the full-height diagram so all five targets can stay visible. Support number keys 1–5 mapped to pins 1–5. Give each target a spoken accessibility label. Highlight the matching pin and name together on hint and on success. A mistake keeps the question open with normal retry feedback. Show a short explanation connecting the letters to the body part on success. Use the standard round, sound, progress and replay controls. Retain the order through stage changes and redraw it on replay.

Verify the five groups cover the 22 letters exactly once after normalizing final forms. Test teen-only filtering, correct and incorrect targets, hint, stage completion, and physical placement in RTL.

### Replay variety

Redraw the lesson content on a fresh game and on משחק נוסף. Preserve the same draw across board changes and recreation. Retain board counts, controls, labels and scoring. These rules replace fixed lists of group memberships and example angles above.

- **מספרים של מצווה** draws distinct illustrations without replacement from a bank of 33. Use 4 boards of 2 at BABY, 2 of 3 at LITTLE, 2 of 4 at BIG and 3 of 4 at TEEN. Each board must have distinct numeric answers. The younger two levels count up to 8. The older two reach 12 and TEEN includes one double-digit answer per board. On replay change the opening group and the overall selection. The bank includes the original twelve clues plus etrog and lulav, silver trumpets, Shavuot loaves, ephod stones, Seder matzot according to the Shulchan Aruch, stones in a breastplate row, breastplate rows, Ark rings, altar horns, bars on one side, entrance pillars, princes' wagons, loaves in one stack, Omer weeks, shofars at Jericho, western boards including corners, inner curtains, goat-hair curtains, all showbread loaves and stones brought from the Jordan to Gilgal. Use the quantities and qualifications in [the game guide](guides/games.md). Draw each quantity visibly and narrate the same clue. Distinguish the last night of Hanukkah, the extra light, the prescribed lulav bundle without added branches and the customary set of three matzot.
- **עולם הצבעים** randomly splits the age-appropriate palette into two equal groups. Use each group for both cue types and change the opening group on replay.
- **משולשים** varies the isosceles height, scalene apex and marked angles while preserving exact equality ticks and ensuring the marked angle really is largest. **זוויות** varies acute and obtuse angles independently for rays and corners. Keep right angles at 90°. Use more nearly right examples for TEEN. Select three distinct 30° increments from 30°–150° for BIG and four for TEEN. Regenerate diagram orientations and crossing examples on replay.

## Classification games

Use a common sorting board for hormones, materials, metals and four independent biological ranks. Reuse the drop board. The four biological ranks use a small offline illustration of each actual organism above its Hebrew name, including when dragged. Never substitute a Latin label, a generic symbol or a missing image for an organism. Exclude any specimen without usable artwork before dealing. Keep real hormone abbreviations and chemical symbols in their own lessons. Match by tap or drag. Deal three shuffled boards, rotating reshuffled decks within each group without adjacent-board repeats, with every offered destination represented and at least one strong magnetic metal on every metals board. Keep all decisions stable during rotation. A wrong answer leaves the card in play. A hint highlights a remaining card and its destination. Correctly sorted names stay visible inside each group. LITTLE starts with one card per group, BIG adds one extra per board across shuffled groups and TEEN mixes equal two-per-group boards with asymmetric splits (such as 3/2/1 or 3/1) when pools allow.

- Hormones use a specific secreting gland, avoiding ambiguous sources. Room-temperature sorting specifies 20 °C at one atmosphere. Magnetic attraction means strong ferromagnetism of a pure metal at room temperature.
- Use the three-domain model. For kingdoms use examples from plants, animals and fungi. For phyla use arthropods, mollusks and chordates. Pick distinct classes within Chordata. Keep the Torah classification in תיבת נח distinct from these biological ranks.
- מספרים של מצווה belongs to תפיסה כמותית. Geography has כיוונים and ארץ ישראל. List both Jerusalem gate activities, the refuge cities and the ten degrees of sanctity in the latter while retaining their original topics. Do not double-weight cross-listed lessons in random play.

## Reasoning, early reading and the world

The following guides are part of the native contract. Both clients draw five distinct problems each play, shuffle the choices, keep a problem after mistakes and allow the player to replay the spoken prompt. Sample new underlying values, rules or scenarios, not just answer positions. Interactive boards work without network access.

* [Visual reasoning](guides/patterns.md) covers the exception, motion, matrices, analogies, missing patches and folded paper.
* [Number logic](guides/number-logic.md) covers numerical figures, simultaneous pictures, hidden digits and inequalities.
* [Story problems](guides/word-problems.md) includes editable scratch tables independent of scoring in travel and electricity, and mixes classic package stories with gross/net/tare weight problems (grams, kilograms, multi-container) and Israeli bottle-deposit problems (30 agorot regular, 1.20 ILS reusable glass) on BIG and TEEN.
* In יבשות ומדינות show three country cards at once, each with its name and a regional map. Drag a card to its continent below, or tap the card and its destination. Keep the continent tiles fixed for the entire round. Replace only the successful card in its own slot, draining the last three without duplicates. Preserve every card on a miss. Three rounds of 6, 8 or 10 unique countries each for Little, Big or Teen, with 3, 4 or 6 continent targets respectively. Offer spoken names and a temporary hint for the selected card. Shuffle the country decks on replay.
* In ערי בירה show the full spoken and written question with its place name, e.g. מהי עיר הבירה של קוריאה הדרומית? Mix both directions (country to capital and capital to country) on BIG and TEEN. Show a regional map with the country circled and its capital marked from the start on LITTLE and BIG, and vary whether TEEN opens on the regional or world view. Let learners switch between regional and world views. Preserve map orientation.
* [Early learning and world geography](guides/reasoning.md) covers four Hebrew reading cards, visual quantities, countries and capitals, with a source map for the practice formats.
* In משלימים משפטים keep each visible `___` and speak it as one clear, sustained closed-mouth “mmm” in the sentence. Aim for about 0.75 seconds of audible humming, apart from the pauses. Boost only the hum, with a peak limit and smooth edges. Preserve the surrounding words, replay, highlights and any actual words such as חסר.

Check feedback and advancing with both direct selection and keyboard input. Test uniqueness, variety, level boundaries, one correct answer, chart orientation and narration. The Hebrew reading activities are year-round. PHYSICS and LOW_VOLTAGE share a single ELECTRIC_POWER entry in random play.

## Rabbinic appointments

The two chronological placement games in הסטוריה / היישוב היהודי המתחדש use the same SacredRound as עשר קדושות. Each card gets its own illustration. Draw three rounds of three appointments from the offline timelines without reusing an appointment during play. Place names from the earliest year at the top down to the latest. LITTLE shows the matching Hebrew years on the pieces. BIG mixes the timeline. TEEN uses closer groups. Reserve three labelled targets, keep the tray order shuffled and never score a correct pair as two placements. Tap to hear the names. The hint shows all three placements temporarily. The study book opens the full source list in chronological order, independently of the deal.

* [ראשונים לציון](guides/first-zion.md) covers documented appointments before the Chief Rabbinate was founded. The selection omits uncertain successions. It does not imply that selected terms followed each other without a gap.
* [הרבנים הראשיים](guides/chief-rabbis.md) uses the start of each joint tenure, listing the Rishon LeZion first and his Ashkenazi colleague second. The same person can serve with successive colleagues.
* Show a [documented portrait](guides/portraits.md) beside each corresponding name when available. Leave space for the full name without guessing faces.

Test chronological ordering and disjoint rows across many deals, names and pronunciation for both members, date cutoffs, lookup of image resources, study view, drag and tap.

## Review builds

Platform exception (Android) An Android build made with `-PreviewGames` offers only the listed games on Home, in series and in random play, so the owner can review them in Google Play Games on PC. The default build offers every game, and iOS has no review build.

## Native catalog

These tables are build inputs. Levels run from 0 (פעוטות) through 3 (נוער). A dash means no calendar match, * means any nonempty match of this kind, and @pictures selects the union of the painting metadata. Use the RGB fill and edge with the shared artwork stem. The final column selects the SwiftUI game family.

### Age guidance

| Level | Label | Range | Spoken guidance |
| --- | --- | --- | --- |
| BABY | פעוטות | 1½–3½ | מגיל שנה וחצי עד גיל שלוש וחצי |
| LITTLE | קטנים | 3½–6½ | מגיל שלוש וחצי עד גיל שש וחצי |
| BIG | גדולים | 6½–10½ | מגיל שש וחצי עד גיל עשר וחצי |
| TEEN | נוער | 10½+ | מגיל עשר וחצי ומעלה |

### Topics

| id | category | name |
| --- | --- | --- |
| ARITHMETIC | חשבון | פעולות חשבון |
| FRACTIONS | חשבון | שברים |
| GEOMETRY | חשבון | הנדסה |
| ALGEBRA | חשבון | אלגברה |
| TIME | יום-יום | מדידת זמן |
| SAFETY | יום-יום | בטיחות וסביבה |
| ECONOMICS | יום-יום | כלכלה וצרכנות |
| MEASUREMENTS | יום-יום | מדידות |
| EMOTIONS | יום-יום | רגשות וחברה |
| WRITING | עברית | כתיבה |
| READING | עברית | קריאה |
| NIQQUD | עברית | ניקוד |
| ARTICULATION | עברית | הגייה |
| PARASHA | תורה | פרשת שבוע |
| TANAKH | תורה | תנ״ך |
| MISHNA | תורה | משנה |
| HALACHA | תורה | הלכה |
| JERUSALEM | תורה | ירושלים |
| YISHUV | הסטוריה | היישוב היהודי המתחדש |
| VISUAL_PERCEPTION | לוגיקה | תפיסה חזותית |
| PUZZLES | לוגיקה | פאזלים |
| MEMORY | לוגיקה | זכרון |
| QUANTITY | לוגיקה | תפיסה כמותית |
| DIGITAL_SYSTEMS | לוגיקה | מערכות ספרתיות |
| PHYSICS | מדעים | פיזיקה |
| DIRECTIONS | גאוגרפיה | כיוונים |
| GEOGRAPHY | גאוגרפיה | ארץ ישראל |
| WORLD | גאוגרפיה | העולם |
| ANATOMY | ביולוגיה | אנטומיה |
| PHYSIOLOGY | ביולוגיה | פיזיולוגיה |
| MATTER | כימיה | חומר |
| ATOM | כימיה | אטום |
| TAXONOMY | טקסונומיה | מיון יצורים חיים |
| LOW_VOLTAGE | אלקטרוניקה | מתח נמוך |
| LANG_READING | לימוד שפות | קריאה |
| LANG_WRITING | לימוד שפות | כתיבה |
| LANG_VOCABULARY | לימוד שפות | אוצר מילים |
| LANG_GRAMMAR | לימוד שפות | דקדוק |

### Lesson catalog

| id | title | subtitle | progress | levels | topics | dates | portions | art | fill | edge | screen |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| GATES | שערי ירושלים | חברו בקו כל שער לשמו | לוח | 012 | JERUSALEM,READING,GEOGRAPHY | TEVET,THREE_WEEKS,JERUSALEM_DAY | SHOFTIM | logo_gates | FFEDC1 | D8A751 | Visual |
| TOUR | סיבוב שערים | צאו לסיור סביב החומות וזהו את השערים | שער | 123 | JERUSALEM,GEOGRAPHY | TEVET,THREE_WEEKS,JERUSALEM_DAY | SHOFTIM | logo_tour | D7F0E7 | 82B4A5 | Visual |
| TEMPLE | שערי המקדש | זהו את שערי העזרה לפי המשנה | שער | 23 | JERUSALEM,MISHNA | TEVET,THREE_WEEKS | TERUMAH | logo_temple | DFEBFF | 8CAAD9 | Visual |
| FRACTIONS | שברים | חברו כל עוגה לשבר המתאים | לוח | 123 | FRACTIONS | SHAVUOT | VAYERA | logo_fractions | FFE2D5 | DA9379 | Math |
| BASKET | סל הרימונים | בחרו חלק מהרימונים למשלוח מנות | סבב | 123 | FRACTIONS | ADAR | EIKEV | logo_basket | FFE1E7 | D6828C | Math |
| SCALES | מאזני שברים | השוו בין השברים שעל כפות המאזניים | סבב | 123 | FRACTIONS | HIGH_HOLIDAYS | KEDOSHIM | logo_scales | E7E1FF | AB98DE | Math |
| TYPING | מילות השבוע | הקלידו מילים מהפרשה ומהחגים | מילה | 123 | WRITING,PARASHA | * | * | logo_typing | DDF3F7 | 77B4C4 | Hebrew |
| TRACE | אותיות ומילים | כתבו ביד מילים מהפרשה ומהחגים | סבב | 123 | WRITING,PARASHA | * | * | logo_trace | FFEDC1 | D8A751 | Hebrew |
| ADDITION | חיבור | חברו מספרים או ספרו פריטים | תרגיל | 0123 | ARITHMETIC | * | * | logo_addition | D7F0E7 | 82B4A5 | Math |
| DIFFERENCE | מראות התורה | מצאו את ההבדלים בין האיורים | תמונה | 0123 | VISUAL_PERCEPTION | @pictures | @pictures | logo_difference | E1F2D4 | 8ABB7E | Visual |
| HIDDEN | אוצרות הפרשה | חפשו את הפרטים החבויים באיור | תמונה | 0123 | VISUAL_PERCEPTION | @pictures | @pictures | logo_hidden | FFE2D5 | DA9379 | Visual |
| SLICES | פרוסות של עוגה | גררו פרוסות לפי השבר המבוקש | סבב | 123 | FRACTIONS | SHAVUOT | VAYERA | logo_slices | FFEDC1 | D8A751 | Math |
| JIGSAW | סיפורי התורה | הרכיבו פאזל מחלקי האיור | תמונה | 0123 | PUZZLES | @pictures | @pictures | logo_jigsaw | DCEEFF | 86AEDD | Visual |
| MEMORY | זוגות מהתורה | משחק זכרון ליחיד או לכמה שחקנים | לוח | 0123 | MEMORY | @pictures | @pictures | logo_memory | FFE7DA | E39C75 | Visual |
| SIZE_COMPARE | גבוהים ונמוכים | השוו בין בעלי החיים | סבב | 0123 | VISUAL_PERCEPTION | - | BERESHIT,NOACH | animal_camel | E0F1FE | 82B2DD | Visual |
| PLATES | מאכלים וכלים | התאימו לכל מאכל כלי לפי הגודל | סבב | 0123 | VISUAL_PERCEPTION | - | VAYERA | logo_plates | D7F0E7 | 82B6A7 | Visual |
| ARK | תיבת נח | מיינו את בעלי החיים שבתיבה | סבב | 123 | VISUAL_PERCEPTION,TAXONOMY | - | NOACH,SHEMINI,REEH | logo_ark | FFEDC1 | D8A751 | Visual |
| NUMBERS | מספרים של מצווה | חברו כל איור למספר המתאים | לוח | 0123 | QUANTITY | HANUKKAH | SHLACH,KI_TETZE,TERUMAH,BEHAALOTCHA | logo_numbers | E8E4FF | A99BDC | Math |
| TRIANGLES | משולשים | התאימו לפי צלעות ולפי זוויות | לוח | 123 | GEOMETRY | - | - | logo_triangles | DCEEFF | 86AEDD | Math |
| ANGLES | זוויות | התאימו בין שרטוטים לשמות ולמעלות | לוח | 123 | GEOMETRY | - | - | logo_angles | FFE2D5 | DA9379 | Math |
| MARK_ANGLES | זוויות בין ישרים | סמנו בשרטוט את הזווית המתאימה | סבב | 23 | GEOMETRY | - | - | logo_mark_angles | D7F0E7 | 82B6A7 | Math |
| COLORS | עולם הצבעים | חברו כתמי צבע לשמות ולחפצים | לוח | 012 | VISUAL_PERCEPTION | - | - | logo_palette | FFE2D5 | DA9379 | Math |
| BLESSINGS | ברכות הנהנין | חברו כל מאכל לברכה המתאימה | לוח | 0123 | MISHNA | - | EIKEV | logo_blessings | FFEDC1 | D8A751 | Visual |
| SHELF_NUMBERS | כמה על המדף? | מצאו את כל הקבוצות בכמות המבוקשת | שלב | 0123 | ARITHMETIC | - | - | logo_shelf_numbers | DDF3F7 | 77B4C4 | Math |
| SHELF_COLORS | פירות בצבעים | מצאו את כל הפירות בצבע המבוקש | שלב | 012 | VISUAL_PERCEPTION | - | - | logo_shelf_colors | FFE1E7 | D6828C | Math |
| SHELF_SHAPES | עוגיות בצורות | מצאו את כל העוגיות בצורה המבוקשת | שלב | 0123 | GEOMETRY | - | - | logo_shelf_shapes | FFEDC1 | D8A751 | Math |
| SHELF_ADD | חיבור על המדף | פתרו את תרגיל החיבור ובחרו את הכמות | שלב | 123 | ARITHMETIC | - | - | logo_shelf_add | FFEDC1 | D8A751 | Math |
| SHELF_SUBTRACT | חיסור על המדף | חשבו כמה נשאר ובחרו את הכמות | שלב | 23 | ARITHMETIC | - | - | logo_shelf_subtract | FFE2D5 | DA9379 | Math |
| SHELF_MULTIPLY | כפל על המדף | פתרו את תרגיל הכפל ובחרו את הכמות | שלב | 23 | ARITHMETIC | - | - | logo_shelf_multiply | E1F2D4 | 8ABB7E | Math |
| SHELF_POWER | חזקות על המדף | מצאו את הבסיס החסר בחזקה | שלב | 3 | ALGEBRA | - | - | logo_shelf_power | E7E1FF | AB98DE | Math |
| ROLES | כהן, לוי וישראל | מיינו מצוות ותפקידים לפי הקבוצות | סבב | 123 | HALACHA | - | BAMIDBAR,NASO,BEHAALOTCHA,KORACH | logo_roles | FFEDC1 | D8A751 | Visual |
| REFUGE | ערי מקלט | מקמו את הערים משני עברי הירדן | מפה | 123 | TANAKH,GEOGRAPHY | - | MASEI,VAETCHANAN,SHOFTIM | logo_refuge | D7F0E7 | 82B6A7 | Visual |
| CLOCK | מה השעה? | קראו את השעה וכוונו את המחוגים | סבב | 123 | TIME | - | - | logo_clock | FFE2D5 | DA9379 | Math |
| ANIMAL_SILHOUETTES | חיות ובהמות | התאימו כל בעל חיים לצללית שלו | לוח | 012 | VISUAL_PERCEPTION | - | BERESHIT,NOACH | logo_animals | DCEEFF | 86AEDD | Visual |
| COMPASS | רוחות השמים | מקמו את הכיוונים על המצפן | מצפן | 123 | DIRECTIONS | - | LECH_LECHA,VAYETZEI | logo_compass | D0EEE5 | 72B2A3 | Visual |
| SANCTITY | עשר קדושות | גלו מה קדוש יותר בדרך אל הקודש | שלב | 123 | MISHNA,GEOGRAPHY | TEVET,THREE_WEEKS | TERUMAH | logo_sanctity | FFEDC1 | D8A751 | Sacred |
| CAMPS | שלושת המחנות | הציבו את המחנות במדבר ובירושלים | שלב | 123 | HALACHA | - | BAMIDBAR,NASO | logo_camps | D7F0E7 | 82B6A7 | Sacred |
| TRIBES | דגלי השבטים | סדרו את השבטים בחניה ובמסע | שלב | 123 | TANAKH | - | BAMIDBAR,BEHAALOTCHA,MASEI | logo_tribes | DFEBFF | 8CAAD9 | Sacred |
| NIQQUD_NAMES | שמות סימני הניקוד | חברו כל סימן לשמו | לוח | 123 | NIQQUD | - | - | logo_niqqud_names | FFE1E7 | D6828C | Hebrew |
| NIQQUD_DRAW | כותבים ניקוד | ציירו את הסימן ששמעתם | סימן | 123 | NIQQUD | - | - | logo_niqqud_draw | DDF3F7 | 77B4C4 | Hebrew |
| NIQQUD_WORDS | מנקדים מילים | השלימו את הניקוד מפסוקי בראשית | קטע | 123 | NIQQUD | - | BERESHIT | logo_niqqud_words | E7E1FF | AB98DE | Hebrew |
| ARTICULATION | מוצאות האותיות | גלו היכן הוגים כל קבוצת אותיות | קבוצה | 3 | ARTICULATION | - | - | logo_articulation | DDF3F1 | 71B7B0 | Hebrew |
| MIX_COLORS | מערבבים צבעים | איזה גוון נקבל משני הצבעים? | סבב | 12 | VISUAL_PERCEPTION | - | - | logo_mix_colors | FFE1E7 | DA8594 | Science |
| CIRCULATION | מערכת הדם | גלו את מסלול הדם בלב, בריאות ובגוף | לוח | 123 | ANATOMY | - | - | logo_circulation | FFE1E7 | DB8394 | Visual |
| DIGESTION | מערכת העיכול | הרכיבו את מסלול המזון בגוף | לוח | 123 | ANATOMY | - | - | logo_digestion | FFE2D5 | DA9379 | Visual |
| NERVES | מערכת העצבים | מקמו את המוח ואת העצבים | לוח | 123 | ANATOMY | - | - | logo_nerves | E7E1FF | AB98DE | Visual |
| RESPIRATION | מערכת הנשימה | גלו את דרכו של האוויר לריאות | לוח | 123 | ANATOMY | - | - | logo_respiration | DCEEFF | 86AEDD | Visual |
| SKELETON | מערכת השלד | הרכיבו את עצמות הגוף והגפיים | לוח | 123 | ANATOMY | - | - | logo_skeleton | DDEAFF | 96ACD3 | Visual |
| HORMONES | הורמונים ובלוטות | התאימו כל הורמון לבלוטה שמפרישה אותו | סבב | 3 | PHYSIOLOGY | - | - | logo_hormones | E7E1FF | AB98DE | Science |
| STATES | מצבי צבירה | מיינו חומרים בטמפרטורת החדר | סבב | 123 | MATTER | - | - | logo_states | DCEEFF | 86AEDD | Science |
| TEMPERATURE | התכה ורתיחה | כוונו את גבולות מצבי הצבירה | סבב | 23 | MATTER | - | - | logo_temperature | FFE2D5 | DA9379 | Science |
| MAGNETS | מתכות ומגנטים | אילו מתכות נמשכות בחוזקה למגנט? | סבב | 23 | MATTER | - | - | logo_magnets | FFE1E7 | DA8594 | Science |
| ELEMENTS | הטבלה המחזורית | מקמו את היסודות במקומם בטבלה | סבב | 23 | ATOM | - | - | logo_elements | D7F0E7 | 82B4A5 | Science |
| DOMAINS | על־ממלכות | שייכו כל יצור לעל־ממלכה שלו | סבב | 3 | TAXONOMY | - | - | logo_domains | DDF3F7 | 77B4C4 | Science |
| KINGDOMS | ממלכות החיים | מי שייך לצמחים, לפטריות ולבעלי החיים? | סבב | 123 | TAXONOMY | - | - | logo_kingdoms | E1F2D4 | 8ABB7E | Science |
| PHYLA | מערכות בעלי החיים | מיינו בעלי חיים לפי המערכה | סבב | 23 | TAXONOMY | - | - | logo_phyla | FFEDC1 | D8A751 | Science |
| CLASSES | מחלקות המיתרניים | מיינו בעלי חוליות לפי המחלקה | סבב | 123 | TAXONOMY | - | - | logo_classes | DCEEFF | 86AEDD | Science |
| CIRCUIT | מעגל חשמלי | חברו את החוטים והדליקו את הנורה | סבב | 123 | LOW_VOLTAGE | - | - | logo_circuit | FFF0C8 | D6A948 | Science |
| LOGIC_GATES | שערים לוגיים | שנו את הכניסות כדי להגיע לפלט המבוקש | סבב | 23 | DIGITAL_SYSTEMS | - | - | logo_logic_gates | E7E1FF | AB98DE | Science |
| SYMBOL_SERIES | מה הסמל הבא? | גלו את הדגם והשלימו את הסדרה | סבב | 0123 | VISUAL_PERCEPTION | - | - | logo_symbol_series | D8F1ED | 7DB8B0 | Math |
| ARITHMETIC_SERIES | סדרות חשבוניות | גלו את ההפרש והשלימו את המספר החסר | סבב | 123 | ALGEBRA | - | - | logo_arithmetic_series | FFDFD2 | D49077 | Math |
| ODD_ONE | מה יוצא דופן? | מצאו מי שונה משאר הקבוצה | סבב | 123 | VISUAL_PERCEPTION | - | - | logo_odd_one | FFE4DB | D59278 | Visual |
| MOTION_PATTERNS | צורות בתנועה | עקבו אחרי השינוי ובחרו מה יבוא אחריו | סבב | 123 | VISUAL_PERCEPTION | - | - | logo_motion_patterns | DAF1E7 | 85BBA5 | Visual |
| VISUAL_MATRIX | לוחות של צורות | גלו את החוק בשורות ובטורים | סבב | 23 | VISUAL_PERCEPTION | - | - | logo_visual_matrix | E5E3FF | A99BDC | Visual |
| SHAPE_ANALOGY | יחסים בין צורות | גלו מה השתנה וחזרו על הפעולה | סבב | 23 | VISUAL_PERCEPTION | - | - | logo_shape_analogy | FFEDC1 | D8A751 | Visual |
| PATTERN_PATCH | החלק החסר | המשיכו את הדגם בתוך החלון | סבב | 123 | VISUAL_PERCEPTION | - | - | logo_pattern_patch | D9ECFF | 89ABD1 | Visual |
| PAPER_FOLDING | קיפולי נייר | היכן יהיו החורים כשנפתח את הדף? | סבב | 123 | VISUAL_PERCEPTION | - | - | logo_paper_folding | FFE4DB | D59278 | Visual |
| NUMBER_FIGURES | חוקיות במספרים | גלו איזה מספר חסר בציור | סבב | 23 | QUANTITY | - | - | logo_number_figures | DAF1E7 | 85BBA5 | Math |
| PICTURE_EQUATIONS | חשבון בציורים | מצאו את הערך של כל ציור | סבב | 23 | ALGEBRA | - | - | logo_picture_equations | E5E3FF | A99BDC | Math |
| HIDDEN_DIGIT | הספרה המסתתרת | גלו איזו ספרה מסתתרת מאחורי הסמל | סבב | 23 | ALGEBRA | - | - | logo_hidden_digit | FFEDC1 | D8A751 | Math |
| INEQUALITIES | אי־שוויונים | השוו בין ביטויים ומצאו את הנעלם | סבב | 123 | ALGEBRA | - | - | logo_inequalities | D9ECFF | 89ABD1 | Math |
| WORD_PROBLEMS | בעיות מילוליות | גלו איך לפתור את הסיפור בחשבון | סבב | 123 | ARITHMETIC | - | - | logo_word_problems | FFE4DB | D59278 | Math |
| TRAVEL | דרך, מהירות וזמן | מי יגיע קודם ובכמה זמן? | סבב | 23 | PHYSICS | - | - | logo_travel | DAF1E7 | 85BBA5 | Math |
| ELECTRIC_POWER | זרם, מתח והספק | חשבו והשוו בין מכשירי חשמל | סבב | 23 | PHYSICS,LOW_VOLTAGE | - | - | logo_electric_power | E5E3FF | A99BDC | Math |
| WORD_RELATIONS | יחסי מילים | מצאו זוג מילים עם קשר דומה | סבב | 123 | READING | - | - | logo_word_relations | FFEDC1 | D8A751 | Quiz |
| COMPLETE_SENTENCE | משלימים משפטים | אילו מילים מתאימות לרווחים? | סבב | 23 | READING | - | - | logo_complete_sentence | D9ECFF | 89ABD1 | Quiz |
| NEXT_SENTENCE | המשך הסיפור | בחרו את ההמשך המתאים | סבב | 23 | READING | - | - | logo_next_sentence | FFE4DB | D59278 | Quiz |
| PASSAGES | קוראים ומבינים | מצאו בקטע רמזים לתשובה | סבב | 23 | READING | - | - | logo_passages | DAF1E7 | 85BBA5 | Quiz |
| DOT_PUZZLES | כמה חסר? | השלימו את הכמות בעזרת הנקודות | סבב | 012 | QUANTITY | - | - | logo_dot_puzzles | E5E3FF | A99BDC | Quiz |
| CONTINENTS | יבשות ומדינות | גררו כל מדינה ליבשת שלה | סבב | 123 | WORLD | - | - | logo_continents | FFEDC1 | D8A751 | Continents |
| CAPITALS | ערי בירה | התאימו בין מדינה לעיר הבירה שלה | סבב | 123 | WORLD | - | - | logo_capitals | D9ECFF | 89ABD1 | Quiz |
| FIRST_ZION | ראשונים לציון | סדרו את המינויים שקדמו לייסוד הרבנות הראשית | שלב | 123 | YISHUV | - | - | logo_first_zion | FFEDC1 | D8A751 | Sacred |
| CHIEF_RABBIS | הרבנים הראשיים | סדרו את הזוגות לפי תחילת הכהונה המשותפת | שלב | 123 | YISHUV | - | - | logo_chief_rabbis | D9ECFF | 89ABD1 | Sacred |
| OPPOSITES | הפכים | מוצאים את ההפך של כל מילה | סבב | 0123 | READING | - | - | logo_opposites | FFE7D1 | D89452 | Quiz |
| SYNONYMS | מילים נרדפות | מוצאים מילים שונות בעלות משמעות דומה | סבב | 123 | READING | - | - | logo_synonyms | D9F2EA | 6FB3A0 | Quiz |
| PLURALS | יחיד, זוגי ורבים | הופכים מילים מיחיד לזוגי ולרבים | סבב | 012 | READING | - | - | logo_plurals | ECE5FF | 9E8BD6 | Quiz |
| MEZUZAH | קביעת מזוזה | קובעים את המזוזה במקום הנכון במשקוף | סבב | 123 | HALACHA | - | VAETCHANAN,EIKEV | logo_mezuzah | FFEDC1 | D8A751 | Quiz |
| TZITZIT | ציצית | מכירים את הכנפות, החוטים והקשרים שבציצית | סבב | 123 | HALACHA | - | SHLACH,KI_TETZE | logo_tzitzit | DFEBFF | 8CAAD9 | Quiz |
| TEFILLIN | הנחת תפילין | לומדים היכן מניחים את התפילין ומה יש בתוכן | סבב | 23 | HALACHA | - | BO,VAETCHANAN,EIKEV | logo_tefillin | E7E1FF | AB98DE | Quiz |
| AFTER_BLESSING | ברכה אחרונה | מה מברכים אחרי שאוכלים ושותים? | סבב | 123 | MISHNA | - | EIKEV | logo_after_blessing | FFE7D1 | D89452 | Quiz |
| KOSHER_KITCHEN | המטבח הכשר | מפרידים בין בשר, חלב ופרווה ושומרים על הכלים | סבב | 0123 | HALACHA | - | MISHPATIM,KI_TISA,REEH | logo_kosher_kitchen | E1F2D4 | 8ABB7E | Quiz |
| KOSHER_SIGNS | סימני כשרות | בודקים פרסות, קשקשים וסימני כשרות בבעלי חיים | סבב | 123 | TANAKH,HALACHA | - | SHEMINI,REEH | logo_kosher_signs | DCEEFF | 86AEDD | Quiz |
| CREATION | מעשה בראשית | בונים את העולם יום אחר יום | יום | 012 | TANAKH | - | BERESHIT | logo_creation | DFEBFF | 8CAAD9 | Visual |
| ANIMAL_DIET | תזונת בעלי חיים | מושיבים כל חיה ליד השולחן שמגיש את האוכל שלה | סבב | 12 | TAXONOMY | - | - | logo_animal_diet | E1F2D4 | 8ABB7E | Visual |
| ANIMAL_HOMES | החיה וביתה | מחזירים כל בעל חיים אל ביתו ובית גידולו | סבב | 012 | TAXONOMY | - | - | logo_animal_homes | FFE7D1 | D89452 | Quiz |
| RECYCLING | פחי המיחזור | ממיינים פסולת, גזם וגניזה לפי הכללים בישראל | סבב | 0123 | SAFETY | - | - | logo_recycling | E1F2D4 | 8ABB7E | Visual |
| ROAD_SAFETY | זהירות בדרכים | מזהים תמרורי ישראל וחוצים את הכביש בבטחה | סבב | 0123 | SAFETY | - | - | logo_road_safety | FFE2D5 | DA9379 | Visual |
| EMERGENCY | חירום והצלה | יודעים למי מתקשרים ואיך פועלים בבטחה בחירום | סבב | 123 | SAFETY | - | - | logo_emergency | DDF3F7 | 77B4C4 | Quiz |
| PRAYER_ORDER | סדר התפילה והיום | מתמצאים בסדר היום היהודי ובדפי הסידור | סבב | 0123 | HALACHA | - | - | logo_prayer_order | DFEBFF | 8CAAD9 | Quiz |
| SHABBAT_HAVDALAH | שבת והבדלה | עורכים את שולחן השבת ולומדים קידוש והבדלה | סבב | 0123 | HALACHA | - | YITRO,VAETCHANAN | logo_shabbat_havdalah | FFEDC1 | D8A751 | Quiz |
| SHABBAT_MELACHOT | מלאכות שבת | מזהים את ל״ט המלאכות ולומדים איך שומרים שבת | סבב | 123 | HALACHA | - | VAYAKHEL,KI_TISA | logo_shabbat_melachot | E7E1FF | AB98DE | Quiz |
| TERUMOT | תרומות ומעשרות | מפרישים תרומות ומעשרות מפירות ארץ ישראל | סבב | 123 | HALACHA | - | KORACH,REEH,KI_TAVO | logo_terumot | E1F2D4 | 8ABB7E | Quiz |
| HANUKKIAH | הדלקת חנוכייה | מניחים ומדליקים את נרות החנוכה לפי ההלכה | סבב | 0123 | HALACHA | HANUKKAH | MIKETZ | logo_hanukkiah | FFEDC1 | D8A751 | Quiz |
| BEIN_ADAM | בין אדם לחברו | מצוות של חסד, כבוד ודרך ארץ בחיי היום־יום | סבב | 0123 | HALACHA | - | KEDOSHIM,KI_TETZE | logo_bein_adam | FFE1E7 | D6828C | Quiz |
| GENDER_NUMBERS | זכר, נקבה ושם המספר | מתאימים תארים ומספרים בעברית תקנית | סבב | 123 | READING | - | - | logo_gender_numbers | DFEBFF | 8CAAD9 | Quiz |
| WORD_ROOTS | שורשים ומשפחות מילים | מגלים את השורש המשותף, גזרות ושבעת הבניינים | סבב | 23 | READING | - | - | logo_word_roots | E1F2D4 | 8ABB7E | Quiz |
| PHONEMES | צליל פותח וסוגר | מעלים תמונות לרכבת לפי הצליל הראשון והאחרון | סבב | 012 | READING | - | - | logo_phonemes | FFE2D5 | DA9379 | Hebrew |
| WEEKDAYS | ימי השבוע | מסדרים את השבוע ויודעים מה בא קודם ואחרי | סבב | 01 | TIME | - | - | logo_weekdays | FFE7D1 | D89452 | Visual |
| WEATHER | מזג אוויר ומדחום | מתלבשים לפי מזג האוויר ומשנים אותו במדחום | סבב | 0123 | PHYSICS | - | - | logo_weather | DDF3F7 | 77B4C4 | Visual |
| MOON_PHASES | מופעי הירח | עוקבים אחרי הירח לאורך החודש העברי | סבב | 0123 | PHYSICS | - | BO | logo_moon_phases | E5E3FF | A99BDC | Quiz |
| SHEKELS | שקלים ואגורות | משלמים, פורטים ומחזירים עודף | סבב | 0123 | ECONOMICS | - | - | logo_shekels | FFEDC1 | D8A751 | Math |
| SMART_SHOPPING | צרכנות נבונה | משווים מחירים, מבצעים ותקציב כמו מקצוענים | סבב | 23 | ECONOMICS | - | - | logo_smart_shopping | D7F0E7 | 82B4A5 | Quiz |
| CURRENCY | מט״ח | מזהים מטבעות, קוראים שער חליפין וממירים סכומים | סבב | 23 | ECONOMICS | - | - | logo_currency | DFEBFF | 8CAAD9 | Quiz |
| DIGITAL_CLOCK | שעון דיגיטלי | קוראים ומכוונים שעון ספרתי של 12 ו־24 שעות | סבב | 123 | TIME | - | - | logo_digital_clock | DDF3F7 | 77B4C4 | Math |
| DIGITAL_DURATION | משך זמן · דיגיטלי | מחשבים מתי מתחילים, מתי מסיימים וכמה זמן עבר | סבב | 123 | TIME | - | - | logo_digital_duration | FFE2D5 | DA9379 | Math |
| ANALOG_DURATION | משך זמן · מחוגים | רואים על השעון כמה זמן עבר ומתי מסיימים | סבב | 123 | TIME | - | - | logo_analog_duration | E7E1FF | AB98DE | Math |
| LENGTH_MEASURE | מדידת אורך | מודדים בסרגל וגוזרים סרטים בדיוק באורך | סבב | 0123 | MEASUREMENTS | - | - | logo_length_measure | FFEDC1 | D8A751 | Math |
| KITCHEN_MEASURE | מדידה במטבח | מודדים נוזלים ומצרכים למתכון בכוס ובמשקל | סבב | 0123 | MEASUREMENTS | - | - | logo_kitchen_measure | D7F0E7 | 82B4A5 | Math |
| EMOTIONS | זיהוי רגשות | מזהים רגשות לפי הבעת הפנים, שפת הגוף והמצב | סבב | 012 | EMOTIONS | - | - | logo_emotions | FFE1E7 | D6828C | Visual |
| RIVER_CROSSING | חציית הנהר | מעבירים את כולם לגדה השנייה בשלום | סבב | 123 | PUZZLES | - | - | logo_river_crossing | D7F0E7 | 82B4A5 | Quiz |
| TOWER_OF_HANOI | מגדלי האנוי | מעבירים את הטבעות לעמוד היעד בלי להניח גדולה על קטנה | סבב | 0123 | PUZZLES | - | - | logo_tower_of_hanoi | FFE7D1 | D89452 | Quiz |
| MAGIC_SQUARES | ריבועי קסם | משלימים את הלוח כך שכל שורה, טור ואלכסון שווים | סבב | 123 | PUZZLES | - | - | logo_magic_squares | E5E3FF | A99BDC | Quiz |
| MATCHSTICKS | חידות מקלות | מזיזים או מסירים מקלות כדי לתקן תרגיל או לבנות צורה | סבב | 123 | PUZZLES | - | - | logo_matchsticks | FFE2D5 | DA9379 | Quiz |
| SYMMETRY | השלמת סימטריה | משלימים את הצד החסר ומזהים צירי סימטריה | סבב | 0123 | VISUAL_PERCEPTION | - | - | logo_symmetry | DDF3F7 | 77B4C4 | Quiz |
| RHYMES | חרוזים | משחילים על חוט מילים שמתחרזות | סבב | 012 | READING | - | - | logo_rhymes | FFF0C8 | D6A948 | Hebrew |
| FACE_PARTS | איברי הפנים | מצביעים על כל איבר בפנים לפי השם שנשמע | סבב | 01 | ANATOMY | - | - | logo_face_parts | FFE7D1 | D89452 | Visual |
| DIRECTION_ODD | כיוון שונה | מוצאים מי פונה לכיוון אחר מהשאר | סבב | 01 | VISUAL_PERCEPTION | - | - | logo_direction_odd | E1F2D4 | 8ABB7E | Visual |
| CIPHER | כתב סתרים | מפענחים אמרות מפרקי אבות שכתובות בחיות | סבב | 23 | READING,PUZZLES | - | - | logo_cipher | E7E1FF | AB98DE | Hebrew |
| CURSIVE_MATCH | דפוס וכתב יד | מחברים בקו כל אות בדפוס לצורתה בכתב יד | לוח | 1 | READING | - | - | logo_cursive_match | FFF0C8 | D6A948 | Hebrew |
| MAZE | מבוך | מוצאים את הדרך מההתחלה אל היציאה בלי לחצות קירות | לוח | 0123 | PUZZLES | - | - | logo_maze | D7F0E7 | 82B4A5 | Visual |
| GYRO_MAZE | מבוך בג׳ירוסקופ | מטים את המכשיר כדי לגלגל את הכדור דרך המבוך ליעד | לוח | 123 | PUZZLES | - | - | logo_gyro_maze | DFEBFF | 8CAAD9 | Visual |
| CHESS | שחמט | מתרגלים תנועת כלים, הכאות ומט במהלך אחד ללא צלבים | לוח | 123 | PUZZLES | - | - | logo_chess | FFEDC1 | D8A751 | Visual |
| CHECKERS | דמקה | קופצים באלכסון, מבצעים הכאות כפולות ומכתירים מלכה | לוח | 123 | PUZZLES | - | - | logo_checkers | FFE2D5 | DA9379 | Visual |
| PEG_SOLITAIRE | מחשבת | קופצים מעל גולות עד שתישאר גולה אחת בלבד | לוח | 123 | PUZZLES | - | - | logo_peg_solitaire | E1F2D4 | 8ABB7E | Visual |
| SUDOKU | סודוקו | משלימים את לוח המספרים בלי חזרות בשורה, בטור ובריבוע | לוח | 123 | PUZZLES | - | - | logo_sudoku | DFEBFF | 8CAAD9 | Visual |
| HEBREW_CALENDAR | לוח השנה | מתמצאים בימים, בחודשים, במועדים ובלוח הלועזי | סבב | 123 | TIME | - | - | logo_calendar | FFEDC1 | D8A751 | Visual |

### Series

| id | title | subtitle | art | fill | edge | games |
| --- | --- | --- | --- | --- | --- | --- |
| SHELF_MATH | חשבון על המדף | מכמויות ומספרים ועד חיבור, חיסור וכפל | logo_shelf_add | FFEDC1 | D8A751 | SHELF_NUMBERS,SHELF_ADD,SHELF_SUBTRACT,SHELF_MULTIPLY |
| FRACTIONS_JOURNEY | עולם השברים | היכרות, פרוסות, סל רימונים והשוואה | logo_fractions | FFE2D5 | DA9379 | FRACTIONS,SLICES,BASKET,SCALES |
| ANGLES_SERIES | עולם הזוויות | זיהוי זוויות, מעלות וזוויות בין ישרים | logo_angles | FFE2D5 | DA9379 | ANGLES,MARK_ANGLES |
| NIQQUD_SERIES | מסלול הניקוד | שמות הסימנים, כתיבה וניקוד מילים | logo_niqqud_names | FFE1E7 | D6828C | NIQQUD_NAMES,NIQQUD_DRAW,NIQQUD_WORDS |
| READING_PATH | הבנת הנקרא | מיחסי מילים והשלמת משפטים ועד קטעי קריאה | logo_passages | DAF1E7 | 85BBA5 | WORD_RELATIONS,COMPLETE_SENTENCE,NEXT_SENTENCE,PASSAGES |
| VOCABULARY_SERIES | אוצר מילים ולשון | הפכים, מילים נרדפות ויחיד, זוגי ורבים | logo_synonyms | D9F2EA | 6FB3A0 | OPPOSITES,SYNONYMS,PLURALS |
| TORAH_SCENES | תמונות מהתורה | מציאת הבדלים ופרטים חבויים באיורים | logo_difference | E1F2D4 | 8ABB7E | DIFFERENCE,HIDDEN |
| MITZVAH_OBJECTS | חפצי מצווה | מזוזה, ציצית ותפילין בהלכה ובמעשה | logo_mezuzah | FFEDC1 | D8A751 | MEZUZAH,TZITZIT,TEFILLIN |
| COLORS_SERIES | צבעים וגוונים | זיהוי צבעים, מיון פירות וערבוב גוונים | logo_palette | FFE2D5 | DA9379 | COLORS,SHELF_COLORS,MIX_COLORS |
| LOGIC_SHAPES | חשיבה חזותית | דגמים, תנועה, יחסים, לוחות, קיפולי נייר, סימטריה וכיוון שונה | logo_visual_matrix | E5E3FF | A99BDC | ODD_ONE,SYMBOL_SERIES,MOTION_PATTERNS,PATTERN_PATCH,SHAPE_ANALOGY,VISUAL_MATRIX,PAPER_FOLDING,SYMMETRY,DIRECTION_ODD |
| BODY_SYSTEMS | מערכות הגוף | שלד, דם, נשימה, עיכול ועצבים | logo_skeleton | DDEAFF | 96ACD3 | SKELETON,CIRCULATION,RESPIRATION,DIGESTION,NERVES |
| MATTER_SERIES | חומר ומצבי צבירה | מצבי צבירה, התכה ורתיחה ומגנטיות | logo_states | DCEEFF | 86AEDD | STATES,TEMPERATURE,MAGNETS |
| LIVING_TAXONOMY | מיון עולם החי | על־ממלכות, ממלכות, מערכות ומחלקות | logo_kingdoms | E1F2D4 | 8ABB7E | DOMAINS,KINGDOMS,PHYLA,CLASSES |
| BLESSINGS_SERIES | ברכות הנהנין ואחרונה | מברכים לפני ואחרי האכילה והשתייה | logo_after_blessing | FFE7D1 | D89452 | BLESSINGS,AFTER_BLESSING |
| KASHRUT_SERIES | כשרות והמטבח הכשר | סימני כשרות בבעלי חיים והפרדת בשר וחלב | logo_kosher_kitchen | E1F2D4 | 8ABB7E | KOSHER_SIGNS,KOSHER_KITCHEN |
| ANIMAL_WORLD | עולם בעלי החיים | בתי החיות, בתי גידול ותזונה בטבע | logo_animal_homes | FFE7D1 | D89452 | ANIMAL_HOMES,ANIMAL_DIET |
| DAILY_SAFETY | בטיחות וסביבה בישראל | פחי המיחזור, זהירות בדרכים וחירום והצלה | logo_road_safety | FFE2D5 | DA9379 | RECYCLING,ROAD_SAFETY,EMERGENCY |
| SHABBAT_PRAYER | שבת ותפילה | סדר התפילה והיום, שבת והבדלה ול״ט מלאכות | logo_shabbat_havdalah | FFEDC1 | D8A751 | PRAYER_ORDER,SHABBAT_HAVDALAH,SHABBAT_MELACHOT |
| MITZVOT_LIFE | מצוות ודרך ארץ | תרומות ומעשרות, הדלקת חנוכייה ובין אדם לחברו | logo_bein_adam | FFE1E7 | D6828C | TERUMOT,HANUKKIAH,BEIN_ADAM |
| HEBREW_GRAMMAR | לשון וצלילי העברית | צליל פותח וסוגר, חרוזים, זכר ונקבה ושורשים | logo_word_roots | E1F2D4 | 8ABB7E | PHONEMES,RHYMES,GENDER_NUMBERS,WORD_ROOTS |
| SKY_AND_WEATHER | שמים ומזג אוויר | מזג אוויר ומדחום ומופעי הירח לאורך החודש | logo_moon_phases | E5E3FF | A99BDC | WEATHER,MOON_PHASES |
| ECONOMY_SERIES | כלכלה וצרכנות | שקלים ואגורות, צרכנות נבונה ומטבע חוץ | logo_shekels | FFEDC1 | D8A751 | SHEKELS,SMART_SHOPPING,CURRENCY |
| ANALOG_CLOCK_SERIES | שעון מחוגים | קריאת השעה, כיוון מחוגים וחישוב משך זמן | logo_clock | FFE2D5 | DA9379 | CLOCK,ANALOG_DURATION |
| DIGITAL_CLOCK_SERIES | שעון דיגיטלי | קריאה, פורמט 24 שעות וחישוב משך זמן | logo_digital_clock | DDF3F7 | 77B4C4 | DIGITAL_CLOCK,DIGITAL_DURATION |
| MEASUREMENTS_SERIES | מדידות ביום־יום | מדידת אורך בסרגל ומדידת נפח ומשקל במטבח | logo_length_measure | FFEDC1 | D8A751 | LENGTH_MEASURE,KITCHEN_MEASURE |
| CLASSIC_PUZZLES | חידות חשיבה קלאסיות | מגדלי האנוי, חציית הנהר, ריבועי קסם וחידות מקלות | logo_tower_of_hanoi | FFE7D1 | D89452 | TOWER_OF_HANOI,RIVER_CROSSING,MAGIC_SQUARES,MATCHSTICKS |
| MAZE_SERIES | עולם המבוכים | מבוך קלאסי ומבוך בגלגול כדור בהטיה | logo_maze | D7F0E7 | 82B4A5 | MAZE,GYRO_MAZE |
| BOARD_GAMES | משחקי לוח | שחמט, דמקה, מחשבת וסודוקו | logo_chess | FFEDC1 | D8A751 | CHESS,CHECKERS,PEG_SOLITAIRE,SUDOKU |

## Native launch checks

Platform exception (Android) On 32-bit ARM, play common opening instructions and counting targets from bundled Noa recordings with the original phoneme timings. Verify that the fractions and shelf counting prompts start before live synthesis finishes, replay with highlighting and respect mute. Generate other readings locally as usual. Keep the existing live voice path on 64-bit devices and on PC.

Platform exception (Android) ONNX Runtime 1.23.2 can crash while loading Noa on 32-bit ARM. Skip common subexpression elimination on that architecture. On an armeabi-v7a device, open two games in succession with sound enabled and verify that both speak offline with timed highlighting.

Platform exception (iOS) Swift reads both the displayed range and the VoiceOver description from the catalog generated from this table. Android mirrors the entries in Game.kt. Verify that פעוטות starts at 18 months on both the home filter and the in-game selector, with 1½ on the left and 3½ on the right.

Platform exception (iOS) Build device archives with the iOS 27 SDK or later for [App Store Connect](https://developer.apple.com/news/?id=k1mtkt1k). Verify the archived app still supports iOS 17.0. Exercise the same catalog on iPhone, iPhone Duo and iPad.

Platform exception (iOS) On iOS 27, SwiftUI can draw a separate shadow under each Hebrew glyph in the library. In the native home captures, verify the play button and card shadows follow the rounded backgrounds and the text has a single clear outline. On iPhone Duo, capture the active display.

Each of the 136 cards must render its first board with a nonempty question on both phone and tablet, including on a muted first launch with no saved deal. Opening a game must never require another tap to initialize. Verify the bundled speech dictionary and the brief and complete sound effects independently.

Platform exception (iOS) SwiftUI needs a persistent container for the initial deal in the typing and vowel-point boards. An empty conditional Group can skip the initializer until content already exists. Check all three screens in the hosted launch suite.

Platform exception (iOS) Treat the landscape as decorative even where SwiftUI scales its image beyond the clipped frame. A single tap anywhere inside the enabled משחקים button must start a game. Verify on iPad and iPhone after changing the calendar and age filters. The game must expose the home and sound controls and preserve the selected age on return.

## Logic gates · שערים לוגיים

**LOGIC_GATES** uses an unmirrored, left-to-right circuit. Toggle a labeled input to change its bit. The wires and numbered lamps immediately show the new signals. A separate target by each lamp states the required bit. A lit lamp means 1. Allow exploration without penalizing intermediate states. Complete a board exactly when all displayed targets match. Tap a gate symbol to hear its Hebrew explanation. The timed hint marks one switch that shortens the route to a solution from the current state and clears on a move.

* BIG shuffles six single-gate boards. NOT inverts one input. AND requires both inputs, OR at least one and XOR exactly one. NAND inverts AND and NOR inverts OR. Use the conventional symbols with a small output circle for negation.
* TEEN shuffles five two-gate boards. Switches A and B feed the first gate. Its output and switch C feed the second. Match both the intermediate and the final target. Use every binary gate once in each position, with different gates on each board. Select solvable targets for which the third input matters and start at least two toggles from any solution.
* Randomize switches and goals on replay, preserve the deal during rotation and never start solved. See [MIT's gate symbols and truth tables, p. 13](https://web.mit.edu/6.111/volume2/www/f2018/handouts/TheDigitalWorld.pdf#page=13).

## Low-voltage circuits

**CIRCUIT · מעגל חשמלי** is a simulation of an isolated battery, insulated leads and nonpolar lamps. Deal four shuffled boards with balanced battery polarity (two positive-first, two negative-first) and mixed horizontal (0°/180°) and vertical (90°/270°) orientations. Little children connect the battery to one lamp, starting with one lead fitted (straight or diagonal) on two boards. Big children add a switch. Teens also connect a second lamp in series. Vary the component positions, layout flips, switch direction, wire colors and battery orientation. Start the switch open and allow it to be toggled at any point before completion.

Drag between two terminals or select both in turn. Joining a terminal to itself cancels selection. Each terminal holds one lead. Tapping an occupied terminal removes that lead. Reject a connection within a component or one that closes a partial loop. Accept every order and orientation that makes one complete path through all components. Crossed leads remain electrically separate. An open switch keeps all lamps dark. Light the lamps and finish the stage when the circuit is complete and the switch, if present, is closed.

Provide named accessible terminals, a spoken Hebrew question, a connection counter and a hint highlighting one valid next connection or the switch. Preserve existing connections on a mistake or hint. Keep all examples on the simulated board. See [The Physics Classroom, Electric Circuits Review, question 14](https://www.physicsclassroom.com/reviews/Electric-Circuits/Electric-Circuits-Review-Answers).

## Finding the next term

Use a common sequence board for two independent cards. Deal five different rounds with shuffled choices. Read the Hebrew question on entry. Tapping a visible term reads it aloud. An arrow points along the sequence. Leave the last slot open on BABY and LITTLE, and mix end blanks with interior blanks on BIG and TEEN until the player selects the answer by touch, mouse or number key. Show a retry on a miss, keep the puzzle intact and use the shared stage completion control on success. The hint teaches the rule without completing the board.

* **SYMBOL_SERIES · מה הסמל הבא?** belongs to visual perception. Read each row from right to left and continue on the next row. Vary the six distinct shapes, repeating pattern and stopping point, preferring distractors from shapes present in the motif. Show at least two full repeats. Use periods 2, 3, 4 and 5 with 2, 3, 4 and 4 choices respectively from BABY through TEEN. A hint highlights other occurrences of the missing position modulo the period.
* **ARITHMETIC_SERIES · סדרות חשבוניות** belongs to algebra. Read five terms (or five to six terms on BIG and TEEN) from left to right, with one blank. Use a constant nonzero difference. LITTLE adds 1 or 2 within 10 and has three choices. BIG can also subtract and stays positive. TEEN uses signed integers, crossing zero or staying negative. BIG and TEEN have four choices. Show the signed step as a hint. Verify one valid option per round, correct physical order in Hebrew, reading of negative numbers, and independence of successive deals.

## Interactive visual and cipher lessons

- **FACE_PARTS · איברי הפנים** (`BABY`, `LITTLE`, under `ANATOMY`) presents an illustrated face with all seven target parts: אף, אוזניים, עיניים, פה, ריסים, גבות and לחיים. Speak the requested part on stage entry (`היכן ה...`), accept a tap on either side for bilateral features, highlight the solved feature in green with its name, pulse a gold outline on hint and gently indicate wrong taps without penalizing stray background taps. Deal 5 shuffled parts at BABY (starting with a core feature) and all 7 at LITTLE.
- **DIRECTION_ODD · כיוון שונה** (`BABY`, `LITTLE`, under `VISUAL_PERCEPTION`) is a rescue game. A flock of identical animals hovers in formation in a moving scene, and exactly one stray faces another way. Each of four missions deals a different animal: doves in the sky, bees over a meadow, or dolphins, sharks or whales in the sea. Share the illustrated organisms of the classification games. The player finds the stray and gets it back on course. At BABY and in the first two LITTLE missions the stray turns by itself when tapped. In the last two LITTLE missions a steering ring opens, and the player drags the animal around or uses the two turn buttons in 15° steps until it matches the others. A dragged animal rejoins only when released. The whole flock then spins to a new heading, with a full extra turn so the motion does not reveal the next stray. After the last wave the flock flies out of the scene along its heading and returns from the other side. A wrong tap shakes that animal and keeps the progress. BABY flocks have 3 animals and one wave, with the stray 180° off. LITTLE flocks have two waves, first with 5 animals (90° or 180° off) and in the steering missions with 8 (45° off). Spotting a direction is a beginner's skill, so the game is not offered from BIG. The hint draws speed lines behind every animal, or marks the flock heading on the steering ring. Animals roll upright when they head left. A stray less than 80° off course rolls with its flock, so only its direction sets it apart. Steering missions never head straight up or down. The lap ends before the next mission starts.
- **CREATION · מעשה בראשית** (`BABY` through `BIG`, under `TANAKH`) builds one living world over seven rounds, one for each day of Genesis 1:1–2:3. The scene starts as dark water. Every completed day adds its layer and keeps the earlier ones: light with a night side, the sky between the upper and lower waters, land and plants, sun, moon and stars, fish and birds, animals and Adam. The player throws the right pictures from the tray into the world, by dragging or tapping. Something from another day shakes and goes back. BABY picks 1 of 2, LITTLE up to 2 of 4 and BIG up to 3 of 6, and a tray never repeats what is already in the world. BIG always meets a lookalike from a later day, such as the sun on the day of light, and then counts and stamps, after a spoken question, how many times the Torah says "כי טוב" that day: 1, 0, 2, 1, 1, 1. The sixth day also shows "טוב מאד". The seventh day has nothing to place or to do: the light of two candles spreads over the finished world by itself for five seconds, and a quiet instrumental of the zemer י־ה ריבון loops below the voice until the player leaves or starts again. It follows the sound switch and pauses with the app. Do not show the name of the song on the board. Each day ends with a short verse and its reference. Name only what the plain text places on each day, write the name of God as אלקים, and draw Adam from behind. Commentary questions are out of scope, so the game is not offered at TEEN.
- **PHONEMES · צליל פותח וסוגר** (`BABY` through `BIG`, under `READING`) loads a train by sound. The engine stands on the right, where Hebrew words start. Pictures wait on a platform and are dragged onto the train, or tapped. Every picture says its name. BABY has three trains for the first sound and one for the last. A sample picture looks out of the engine, and its two wagons take the two of four pictures that share its sound. No letters appear. LITTLE has two trains for the first letter and two for the last, with four lettered wagons each, including final letters. BIG has two trains whose wagons show a letter with its vowel, two vowels for each of two letters. Its other two trains are chains of four wagons: every word starts with the sound that ended the one before it, one picture fits each wagon, and a fifth fits none. A wrong picture shakes and stays on the platform. A full train drives off through moving scenery, with every name above its wagon and the sounds in color. Sounds follow the spoken word. Words that open with א or ע never set a sound of their own, and two wagons of one train never share a sound.
- **EMOTIONS · זיהוי רגשות** (`BABY` through `BIG`, under `EMOTIONS`) is about living faces. A boy with a kippah tells in a bubble what happened to him, and the player shapes his face until it shows the asked emotion. His brows, eyes and mouth are pushed up or down, or tapped, and each part has four or five shapes. The parts spring from shape to shape. The round ends by itself once the face shows the emotion, and every combination that reads as this emotion counts. The face starts with at least two wrong parts. At BABY one tap changes the whole face among happy, sad, angry and surprised, and names what it shows. LITTLE adds afraid and tired. BIG has worried, disappointed, proud, frustrated, calm and afraid. From LITTLE two of the five rounds show a friend in trouble, and the player hands him the one thing that helps, out of 3 at LITTLE and 5 at BIG. His face then turns happy. Leave out of the tray anything else that could help. A wrong thing shakes and goes back. The hint frames the parts that are still wrong, or the thing that helps. The game is not offered at TEEN.
- **WEEKDAYS · ימי השבוע** (`BABY`, `LITTLE`, under `TIME`) turns the week into a Ferris wheel with seven cabins. Each cabin has the name of its day and a picture of what was created on it, with two candles for Shabbat. The next day hangs on the left, as Hebrew reads, and after Shabbat the wheel comes back to Sunday. In the first round the cabins wait in a mixed tray. The player hangs them in order, by dragging or tapping, and the wheel turns by one day each time. The whole week then spins once. In the other rounds today is the cabin at the bottom, and a boy waits at the gate for the day that the question asks for. The player picks its cabin, and it comes down to him while the sky turns dark and bright again for every day that passes. BABY asks four times for the day after, once from Shabbat to Sunday. LITTLE asks five times for a day 1 to 4 days after or before, and two of these pass from one week to the next. In its last two rounds only today and tomorrow have a name, so the player counts cabins. A wrong cabin shakes and tells its name. The hint numbers the cabins on the way.
- **DIGITAL_CLOCK · שעון דיגיטלי** (`LITTLE` through `TEEN`, under `TIME`) is an alarm clock beside a window. A boy sleeps under the window until the clock is right. Then it rings, he wakes up, and the round ends by itself. A card gives the time in words. In setting rounds the player turns the hours and the minutes, with arrows above and below them or by dragging the digits, and the sun or the moon moves with the time. The minutes never change the hours. In repair rounds some digits are dark, and the player lights their seven segments one by one. A tap turns a segment on or off, and 6, 7 and 9 also count in the other common shape. LITTLE has whole and half hours, and one or two dark digits. BIG has steps of 5 minutes and up to three dark digits. TEEN has a clock of 24 hours with the part of the day, always once after midnight, and up to four dark digits. In one of its rounds the card is a station board of 24 hours, and the player sets a clock of 12 hours. The hint lights the arrow of the short way, or the missing segments of one digit.
- **DIGITAL_DURATION · משך זמן** (`LITTLE` through `TEEN`, under `TIME`) is a road whose marks are times, from left to right. A card tells the deal in order: when something starts, how long it takes and when it ends, with a red question mark for the missing line. A picture, such as a train, stands on the road with a small digital clock above it, and the sky changes with the time. To find an end, the player drags the picture forward and lets go at the right mark. To find a start, the player drags it back. A colored band shows the time that passed. To find a length, the player lays pieces of time on the road until the picture reaches the flag, and the round ends by itself. Too much is a miss, and a tap on a piece takes it back. LITTLE has whole and half hours. BIG has quarters, passes the hour, and goes back once from candle lighting. TEEN has steps of 5 minutes on a clock of 24 hours, a train that arrives after midnight, a wait for a train, and one story with two lengths. The hint draws the band of the right length, or lights the next piece.
- **ANALOG_DURATION · משך זמן, מחוגים** (`LITTLE` through `TEEN`, under `TIME`) plays the same kind of stories on a clock with hands, where time is a slice of the dial. The card tells the times in words only. To find an end, the player turns the minute hand forward, from anywhere on the dial, and a colored slice grows behind it while the hour hand follows. To find a start, the player turns it back. Letting go too early is not a miss, so a long turn can be made in parts, and going too far is. The round ends by itself when the hand is let go at the right time. A second hour lies in a smaller ring, so one turn and a bit shows as such. To find a length, the player adds slices of an hour, half an hour, a quarter and less, and the hands go with them; `חזרה` takes the last one back. LITTLE has whole and half hours. BIG has quarters, passes the hour, and goes back once from candle lighting. TEEN has steps of 5 minutes on a dial without numerals, lengths over an hour and two lengths in one story, and the hint shows the numerals.
- **RECYCLING · פחי המיחזור** (all levels, under `SAFETY`) is a yard to clean, four times. The bins stand in their Israeli colors in front of a fence, and the things wait on a tray. The player drags each thing to its place, or taps the thing and then the place, and a cover opens when something is held above it. After a mistake the thing shakes, and the rule of the wrong place is shown and read, so the right place stays a riddle. Things with a pair of scissors have to be taken apart first, by a tap: a jar and its lid, a greasy pizza box and its clean cover, a cereal box and its bag, a parcel and its foam. When the tray is empty the round ends by itself, and a truck drives by. `BABY` has two bins and three things. `LITTLE` has the orange, blue, green and purple bins, and later the pile of prunings. `BIG` adds the deposit machine, the geniza and one thing to take apart. `TEEN` adds big cartons, batteries and electric devices, broken glass and mirrors, and up to two things to take apart. The geniza is a cabinet beside the tray and not in the yard, because worn holy books are not waste, and the truck does not come for it. The sorting follows the instructions of [Tel Aviv](https://www.tel-aviv.gov.il/Residents/Environment/Pages/WasteSeparation.aspx), [Herzliya](https://www.herzliya.muni.il/מיחזור/) and [Shoham](https://www.shoham.muni.il/_2026/uploads/n/1636545116.6729.pdf).
- **ROAD_SAFETY · זהירות בדרכים** (all levels, under `SAFETY`) happens on living streets. In crossing rounds cars drive by, and the player chooses where to cross, waits, and sends the walkers with `חוצים`. Parked cars and a bus hide them, so these places are a miss. At a light the player waits for the green man. Without a light the sides of the road are dark until the player looks left, right and left again, and goes when no car comes. A mistake never shows an accident: the walkers stay on the sidewalk, and the rule is shown and read. Small children cross with their father. From `BIG` a boy alone gets off his bicycle first. In street rounds the player puts Israeli signs on the posts of the places that need them. In factory rounds the player presses a shape and a symbol into the ordered sign, so the shape carries the meaning: a triangle warns, a red circle forbids, a blue circle orders and a blue square informs. In junction rounds the player looks from above and sends everybody through in the right order: a stop or yield sign, the right-hand rule, a left turn, a siren, a crosswalk and a roundabout. `BABY` has four crossings with a light. `LITTLE` has three crossings and two streets with three signs. `BIG` has three signs to press, a crossing with a bicycle and a street with four signs. `TEEN` has four junctions and a street with six signs. The signs are drawn for Ulpan after the [Israeli sign table](https://meyda.education.gov.il/files/zahav/ALYesodi/luach-tamrurim-2021.pdf), and the game is educational and does not replace supervision by an adult.
- **WEATHER · מזג אוויר ומדחום** (all levels, under `PHYSICS`) has three kinds of rounds. In dressing rounds a boy stands at the open door, with rain, snow, wind or sun outside. The player drags clothes onto him or taps them, and they appear on him. What does not suit the weather is a miss, and he says why (`חם לי!`, `קר לי!`, `אני נרטב!`). When he has everything he goes out by himself. In thermometer rounds the player drags the liquid, or uses `קר יותר` and `חם יותר`, and the street follows: a puddle freezes at zero, snow falls, a snowman melts, trees and flowers change, and the boy changes his clothes. A round ends by itself on the right degree. Anywhere else is not a miss, and the temperature is read. In week rounds the player reads a forecast from Sunday to Thursday and puts every plan on the day that suits it. `BABY` has four dressing rounds with one or two items. `LITTLE` has three dressing rounds and two rounds with a scale of three colors and no numbers. `BIG` sets a given degree, adds and subtracts a change during the day, boils water at 100° or brings a fever down to 37°, and plans three days with pictures. `TEEN` crosses zero in both directions, sets degrees Fahrenheit on a double scale, and plans five days from numbers only: maximum, minimum, chance of rain and wind.
- **KITCHEN_MEASURE · מדידה במטבח** (all levels, under `MEASUREMENTS`) follows a recipe card with a see-through measuring cup and a kitchen scale. Liquid runs while the jug is held and settles on the nearest mark when it is let go; a tap pours one mark, and שפכו pours out. Scoops of 50 and 100 grams move the needle. Every round ends by itself on the right amount, and only too much is a miss. `BABY` fills, empties and pours up to a line. `LITTLE` measures quarters of a cup. `BIG` reads milliliters and grams, and completes a bowl that already holds something. `TEEN` converts parts of a liter and of a kilogram, sets the scale to zero under a bowl, and doubles or halves a recipe.
- **LENGTH_MEASURE · מדידת אורך** (all levels, under `MEASUREMENTS`) is a workshop. At `BABY` an animal waits at a stream, and the player lays the one plank that reaches the other side. From `LITTLE` the player measures a drawn thing with the upper ruler and cuts a ribbon of that length on the lower one, by dragging the scissors or with the − and + buttons. Some rounds order a length instead. `LITTLE` works in whole centimeters. `BIG` adds halves, a ruler that has to be dragged to the thing, and the difference between two things. `TEEN` works in millimeters, orders in `מ״מ`, and gets a broken ruler that does not start at zero; a measured cut may miss by one millimeter. A wrong ribbon is laid beside the thing, so the player sees whether it is too short or too long.
- **SHEKELS · שקלים ואגורות** (all levels, under `ECONOMICS`) plays with drawn Israeli coins and notes. At `BABY` a surprise machine shows a number, and only the coin with that number drops a toy. From `LITTLE` the player runs a shop: a tap or an upward drag moves money from the till to the tray, a tap on the tray returns it, and the round ends by itself as soon as the sum is right. Every correct combination is accepted. A bill tells the deal in order: what each thing costs, what the customer paid and what to give back. The tasks are paying a price, breaking a coin or note, and giving change; `BIG` adds half shekels and notes, and `TEEN` adds agorot, several items and paying with the fewest pieces. A running sum shows at `LITTLE` and `BIG`, and at `TEEN` only when the tray holds too much.
- **ANIMAL_DIET · תזונת בעלי חיים** (`LITTLE` and `BIG`, under `TAXONOMY`) is a restaurant in a meadow. Three tables serve plants, meat, or both, from right to left. The guests wait in a line, and the player drags each one to its table, or taps it and then the table. A seated guest eats, and the dishes on its table change to three or fewer things that it eats in nature. At the wrong table it shakes its head and goes back. LITTLE has four sittings of 4 or 5 guests and BIG starts with two sittings of 6. In the last two sittings of BIG the guests come in disguise, and only a drawing of their teeth shows: wide flat ones and a gap, long curved fangs with blades, or short fangs with flat grinders. Do not name a guest in disguise before it sits down. Every table gets at least one guest and the split changes, so counting does not help. Use only species that belong to one group without doubt, and teeth only of land mammals that show them clearly.
- **RHYMES · חרוזים** (`BABY` through `BIG`, under `READING`) plays on the Hebrew word for both a rhyme and a bead. Every word is a picture bead in a jeweller's tray, and each rhyme found is threaded on the cord above it. The player stretches a thread from bead to bead, or taps them. Every bead says its name when it is picked up, joined, tapped again or missed. At BABY two pairs and at LITTLE four pairs stand on two sides, without written names. At BIG nine beads lie around a ring, with their names, and one thread has to pass through three that rhyme. Another bead of the same side replaces the first pick. A bead that does not rhyme snaps the thread, and finished strings stay. A solved round lays each string out with the names and colors the shared ending. All words of a family rhyme from the stressed vowel on, no board holds two families with the same rhyme, and every picture has one obvious name. The pictures are shared with the other games.
- **CIPHER · כתב סתרים** (`BIG`, `TEEN`, under `READING` and `PUZZLES`) is a code-breaking game. A dove brings a parchment on which every letter is an illustrated animal, shared with the classification games. Word spaces are kept, the same letter is always the same animal within one key, and a final form shares its letter's animal and is spelled correctly at the end of a word. The levels are different challenges, four letters each. **BIG** has a cipher wheel: 22 animals on the outer ring and the alphabet on the inner ring. Dragging the ring, or its two buttons, changes every letter of the message live, until the gibberish turns into Hebrew. The player then presses the red wax seal. In the last two letters the key changes halfway, so the wheel is used twice, and each half has at least 5 letters. The hint marks an animal and the letter to bring under it. **TEEN** has no wheel. Every letter has a random animal and only 4, 3, 3 and then 2 letters are given. The player picks an animal and a letter, which fills in every copy at once. Wrong guesses stay and can be changed, a letter belongs to one animal, and the message is judged only when it is full. The hint marks the key of the chosen animal. Opening a message shows its source, and the dove flies off. Every message is an exact saying from Pirkei Avot, shown with its chapter and mishna. Decoding needs fluent reading, so the game is not offered below BIG.
- **CURSIVE_MATCH · דפוס וכתב יד** (`LITTLE`, under `READING`) uses the shared line-matching board to pair printed Hebrew letters on the right with the same letters in Israeli handwriting (`כתב יד`) on the left. Draw every handwritten letter from the bundled Gveret Levin font (`gveretlevin.ttf`, SIL OFL). Never hand-draw letterforms. All cards share one scale, a baseline and a line at the height of a regular letter, so ל rises above the lines and ן, ך and ק drop below them. Center each letter on its ink. Each game deals 12 of the 20 regular letters other than ו and י, with 3 pairs per board. Matching letterforms is a beginner's skill, so the game is not offered from BIG. Each letter appears once per side on a board and speaks its letter name. Acceptance: the font contains all 27 forms, their outlines are distinct and each fits inside the card frame.
- **MAZE · מבוך** (`BABY` through `TEEN`, under `PUZZLES`) generates three connected spanning-tree mazes (4×4, 6×6, 8×8, 11×11) with randomized opposite-corner start and star exit, supporting drag-through-corridors, tap-to-slide along open straight corridors, and physical directional pad controls without crossing walls. Hint highlights the next steps along the shortest BFS route.
- **GYRO_MAZE · מבוך בג׳ירוסקופ** (`LITTLE` through `TEEN`, under `PUZZLES`, paired with `MAZE` in `MAZE_SERIES`) runs continuous circle-vs-wall ball physics over three spanning-tree mazes (5×5, 7×7, 9×9), reading live device gravity/tilt (`SensorManager` on Android, `CMMotionManager` on iOS) while offering drag-tilt and directional nudge controls when hardware tilt is unavailable.
- **BOARD_GAMES · משחקי לוח** (`LITTLE` through `TEEN`, under `PUZZLES`) groups four standalone cards in one series:
  - **CHESS · שחמט**: 8×8 physical LTR chessboard with custom vector pieces strictly free of crosses everywhere (including the King's three-point pearl crown and the card logo). Deals five horizontally mirrorable rounds covering legal piece movement (`LITTLE`), tactical captures (`BIG`), and mate-in-one puzzles (`TEEN`).
  - **CHECKERS · דמקה**: 8×8 checkers board dealing five rounds of single captures (`LITTLE`), double captures (`BIG`), and triple/king multi-captures (`TEEN`), automatically crowning pieces reaching the far rank.
  - **PEG_SOLITAIRE · מחשבת**: classic 33-hole 7×7 board generating three reverse-jump guaranteed-solvable puzzles (4, 7, and 10 pegs by level) with undo, reset and timed jump hints.
  - **SUDOKU · סודוקו**: procedurally permuted 4×4 (`LITTLE`), 6×6 (`BIG`) and 9×9 (`TEEN`) boards with bold sub-box dividers, fixed clues, digit keypad and hint guidance.
- **FlipBook · רכיב דפדוף משותף** (`FlipBook.kt` in Jetpack Compose and `FlipBook.swift` in SwiftUI) provides a reusable 3D page-turning book/calendar component with full Hebrew RTL right-spine flipping, live horizontal drag scrubbing, dynamic mid-flip crease shadow, accessible previous/next controls (`flip-prev`, `flip-next`) and a single-page locked mode (`canFlip = false`).
- **HEBREW_CALENDAR · לוח השנה** (`LITTLE` through `TEEN`, under `TIME`) renders an offline astronomical Hebrew calendar powered by `FlipBook`, highlighting Shabbat, 1-day and 2-day Rosh Chodesh, Jewish festivals and accurate Gregorian parallels (`1 Tishri 5786 = 23 Sep 2025`, `1 Tishri 5787 = 12 Sep 2026`). At `LITTLE` (`canFlip = false`) players select weekday columns, first/last weekdays and dates on a single month; at `BIG` (`canFlip = true`) players flip across months, jump forward in days/weeks and compare Gregorian dates; at `TEEN` players cross month boundaries (29-day Iyar to Sivan), identify 30-day full-month two-day Rosh Chodesh and navigate leap year `תשפ״ז` (`אדר א׳` and `אדר ב׳`, Purim in `אדר ב׳`).
