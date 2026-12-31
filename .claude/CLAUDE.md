<!-- Copied from AGENTS.md by tools/agent_rules.py. Edit AGENTS.md instead. -->

# Working on Ulpan

These instructions apply throughout the repository, including minigames, shared
components, curriculum, artwork, prompts, narration, tests and documentation.

Every coding agent gets the same rules. Edit only `AGENTS.md`, then run
`python tools/agent_rules.py` to refresh the copies for Claude, Gemini, Cursor
and Copilot. CI fails when a copy differs.

## Torah and rabbinic accuracy

- Follow Orthodox Judaism and the rabbinic tradition of Torah shebikhtav and
  Torah shebe'al peh. Exclude Reform, Progressive and other non-Orthodox
  interpretations, practices and educational framing from Ulpan's content.
- Express the spirit of ישראל סבא and ארץ ישראל לעם ישראל על פי תורת ישראל
  through the choice of material and its presentation. Keep slogans out of the UI.
- Verify each teaching against the relevant sources. Start with the precise
  passage in Tanakh, Chazal, the classical commentaries or the halachic codes.
  For practice, check the applicable Orthodox rulings and customs. Record
  the source and location in the lesson or its accompanying guide.
- Preserve distinctions among periods, roles, circumstances and accepted
  Orthodox opinions. Name the opinion or custom when it changes the answer.
  For single-answer questions, use an unambiguous case. If a material detail
  remains uncertain, use a verified example and flag the uncertainty for review.
- Apply the same care to illustrations, gestures, maps, dates, Hebrew spelling,
  pronunciation and examples used to teach general subjects. Check generated
  assets against the source at their actual display size. A prompt alone
  cannot establish that the resulting image is correct.
- Every modern map of ארץ ישראל includes עזה, as well as יהודה ושומרון and the Golan.
  Where a source gives no division there, stretch the neighboring regions over it
  by a sensible rule, and say in the guide that this part is the game's own.
- For example, check ברכת כהנים against [Orach Chaim 128:12 and Mishnah
  Berurah 43](https://he.wikisource.org/wiki/שולחן_ערוך_אורח_חיים_קכח_יב).
  In Ulpan’s illustration the kohen's right hand is slightly higher. On each
  hand, separate the two pairs of fingers and leave space between the index
  finger and thumb. Rest the right thumb on the left to preserve the fifth
  opening below them. Check the orientation from the kohen's perspective.

## Game cards

- Give each card a specific learning subject, its own artwork, an appropriate
  difficulty range and a short subtitle that explains the activity. Keep the
  reusable mechanic in the code and the prompt. For example, חיות ובהמות is
  the card title and למי שייך הצל? is the question inside the game.
- Keep the examples on a board relevant to that card. Use separate cards for
  requested subjects that share a mechanic. Avoid tabs that mix subjects.
  Only add a new game when the owner explicitly requests it.

## Designing games

These are the owner's standing rules for every game, new or existing. An approval of one game never exempts it from them. [spec.md](../spec.md) holds the exact behavior, timings and acceptance cases.

### A game, not a quiz

- Think like a game maker. Give each game one strong idea in which the playing itself teaches: pour, weigh, fold, sort, build, steer. Avoid a question with buttons under it. Match the creativity and polish of the best existing games.
- Make the goal and the learning value obvious within seconds. A clever mechanic that teaches nothing is not enough.
- Show what happened and let text support it. Act out a purchase on the counter instead of telling its story, and leave only the numbers, each in its place on the screen.
- These are mini games. Build one idea well, then move on rather than polishing it endlessly. Only the owner decides that a game is good enough.

### Variety and randomness

- Cover the subject. Three ranks out of dozens is a sample, not a game. Collect the full list from a reliable source, then choose what fits each level.
- Draw the items, distractors, order and layout anew in every game, at every level, so that children come back and cannot memorize answers. Check the hardest level too, where one fixed set often hides. Several stages must differ from each other.
- Avoid repeating the subject that a game draws, not only its opening or the order of its cards. When a game draws a part of its material, such as one district out of six, a part comes back only after all the others were played, across levels too. Use the shared deal history, which keeps both.
- Prefer objects from the coming holiday or weekly portion when they fit.
- Where a subject is truly closed, such as the days of the week, leave it small. Look for variety, but never pad with weak items or shuffle facts whose order is fixed.
- Keep scoring sound under every draw: one clear target, no accidental second answer, and at least one real example of each kind the question depends on.

### Touch and controls

- Support native touch. Wherever something can be moved, let the player drag and drop it directly with a finger or a mouse, on Android, iOS and the website, without tapping it first. Keep tapping, keyboard and accessibility actions as alternatives.
- Act on the object itself: tilt the jug, turn the hand of the clock, move the magnifying glass. Avoid artificial buttons such as "pour".
- Drag only the object. Its card, frame and label stay in place.
- Nothing moves by itself after a drop. The place of a used item stays empty, and the remaining items and the board stay where they are.
- When joining pairs, let the player start from either side, by dragging or by tapping both.
- Remove needless taps. Accept a correct answer by itself, without a "check" button, and move on to the next stage automatically. Keep a button only when pressing it is the answer.
- When a later stage builds on an earlier one, such as stations on the regions of a map, offer a button that skips the earlier stage once it was completed. Remember this only until the player leaves the game. Entering again resets it.
- Where it may be unclear that something moves, show a hand with a touching finger performing the gesture. Hide it at the first touch or after a few seconds. Prefer this to a spoken explanation.
- Give feedback on the action: show too high or too low, too long or too short, instead of only "wrong". A mistake keeps the correct work, unless breaking a sequence is the point of the game.

### Narration and reading

- A child who cannot read must be able to play. Read the question aloud when a stage opens, and again when it is tapped.
- A tap on an item or a target reads it when that tap does not submit an answer. When a tap does submit, a long press reads instead. A long press always works, and never selects, scores or reveals a hidden answer.
- When two items are joined, read both, one after the other.
- Say the name of a dragged item once per drag, not both on the way and at the drop. After a quick drag it may go on until the next drag starts.
- Keep narration short. Word it so that it belongs to the scene and says what to do: "מתי הרכבת תגיע?", not "מתי מסיימים?" or a bare "חצי שעה".
- Check stress, dagesh and vowels by ear, including beginnings of words. Say "ממממ" for a blank to complete, not "חסר". Read foreign words in their own language.
- Reserve room for enlarged words in advance, so nothing on the screen moves. Highlight syllables for young children and whole words for older ones.
- In language games, also read single words on tap and offer slower replay.

### Pictures

- Draw real things, such as a uniform, a tool or a building, next to photographs and not from memory. Check the shape and the place of every part, and compare the finished screen with the photographs at phone size.
- Strengthen words with accurate pictures wherever possible. Do not offer an item that needs a picture and has none.
- Objects hidden in or added to a picture must belong to its story and match its style.
- Keep memory cards to one clear, named object. Keep shadows off dark lettering, and never let a picture's label cover what matters in it.
- Keep content modest and free of symbols of other religions, such as crosses on chess pieces.

### Levels

- Offer only the levels that suit the skill: פעוטות up to 3½, קטנים up to 6½, גדולים up to 10½, and נוער above. Either adapt the game to an age or leave that age out.
- A higher level is a different challenge, not merely more items or trivia. Give toddlers few choices and no reading. Make older levels genuinely hard, with close distractors and fewer clues.

### Halacha and customs in play

- When accepted opinions differ, word the question to fit all of them, accept each valid way, or let older players choose whose custom to follow. Prefer general wording to assigning a custom to a community without a source.
- Do not score a detail that halacha leaves open. Keep the real order and logic of the act, and use full, familiar texts rather than cut ones.
- Say "חנוכה שמח", since חנוכה is not a חג.

### Reuse

- Build on the shared engine for the kind of game, on each platform: joining and dragging, the guiding hand, reading, automatic acceptance and deal history. A card that draws its own controls loses these behaviors. When a behavior is missing, add it to the shared part.
- Give every game a short, illustrated לימוד section with sources.

## Platform parity

Start product changes in [spec.md](../spec.md). Keep Kotlin, Swift and the website in `web/`, their tests and the lesson catalog in sync. All of them live on `main`, which also publishes [ulpan.games](../web/deploy/README.md). Run `python tools/spec_sync.py` before pushing. The [iOS guide](../guides/ios.md) describes platform-specific engineering changes, shared offline resources and verification.

## Applying feedback

- Treat an example or screenshot as a starting point. Identify the underlying
  need and check related games, shared controls, content, difficulty levels
  and all three platforms for the same issue. Apply the feedback wherever
  the same need exists, respecting explicit scope and subject-specific
  exceptions. Verify representative cases beyond the reported example.
- When the owner states a lasting rule, add it to this file in the same change.
- When presenting a word, consider what a child can learn from a picture,
  action or diagram alongside it. Reuse accurate artwork across lessons.
  Keep the word readable and avoid visual cues that single out a correct
  choice by accident.

## Before shipping

- Check the question, spoken prompt, visual clue, hint, accepted answers and
  distractors together. A child following the stated opinion or custom must
  receive credit for a correct answer. Preserve factual qualifications when
  simplifying the wording for younger children.
- Add regression tests for details that affect scoring. Use the affected-test
  runner described in [the development guide](../guides/development.md). Inspect
  changed screens on a phone and on Google Play Games on PC when available.

## Delivering

- Open a pull request for a requested feature or fix and merge it once its checks pass. Merging publishes the website and uploads to the stores' test tracks. Release to store production only when the owner asks for it.
- The owner reviews games by playing them in Google Play Games on PC. Follow [the review build instructions](../guides/development.md#google-play-games-on-pc) when asked for one.
