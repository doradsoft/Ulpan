# Working on Ulpan

These instructions apply throughout the repository, including minigames, shared
components, curriculum, artwork, prompts, narration, tests and documentation.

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

## Platform parity

Start product changes in [spec.md](spec.md). Keep Kotlin, Swift and the website in `web/`, their tests and the lesson catalog in sync. All of them live on `main`, which also publishes [ulpan.games](web/deploy/README.md). Run `python tools/spec_sync.py` before pushing. The [iOS guide](guides/ios.md) describes platform-specific engineering changes, shared offline resources and verification.

## Applying feedback

- Treat an example or screenshot as a starting point. Identify the underlying
  need and check related games, shared controls, content, difficulty levels
  and all three platforms for the same issue. Apply the feedback wherever
  the same need exists, respecting explicit scope and subject-specific
  exceptions. Verify representative cases beyond the reported example.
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
  runner described in [the development guide](guides/development.md). Inspect
  changed screens on a phone and on Google Play Games on PC when available.
