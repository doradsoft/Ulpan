# Problems in context

The Android and iOS boards each deal five stages from a fresh game seed or
shuffle. Keep the same problem until the player answers it correctly. Each
stage has distinct, shuffled choices, one correct answer, a replayable
spoken story and a hint that explains the procedure. Units and times refer
to the particular question. Answers use whole numbers. Little offers three
choices. Big and Teen offer four.

* **בעיות מילוליות** varies the objects, quantities and operations. Each
  Little story starts with one quantity in a box. Add or take away one
  quantity and ask how many are in the box now. All counts and options
  stay within 1–10. Mix both operations and five different results in each
  game. Pair each answer numeral with countable dots. The hint marks
  additions in gold or crosses out the items removed. Big counts equal packages before adding
  or taking some away, and also includes one gross/net/tare weight problem (grams or kilograms)
  and one Israeli bottle-deposit problem (explicitly stating 30 agorot for regular bottles/cans
  and 1.20 ILS for reusable glass bottles). Teen adds equal division with no remainder on
  package stories, multi-container and kg-to-gram gross/net/tare problems, and reverse
  bottle-deposit problems solving for reusable glass bottle counts. All answers remain whole numbers.
* **דרך, מהירות וזמן** compares two cyclists riding at constant speeds on
  separate routes. They start together for Big. Teen must also account for
  a later departure. In each case compute riding minutes as 60 times
  kilometres divided by kilometres per hour. Add the departure delay, then
  compare arrival times. The player chooses both the earlier cyclist and
  the time difference. No ties or fractional minutes.
* **זרם, מתח והספק** compares two independent devices drawing steady direct
  current. Big uses the voltage and current of each to find the total or
  difference in power. Teen also solves for missing voltage or current and
  compares values in the same units. The rule is P = VI, in watts, volts
  and amperes respectively, per [OpenStax College Physics §20.4](https://openstax.org/books/college-physics/pages/20-4-electric-power-and-energy).

The travel and electricity boards offer **טבלת עזר**. Show the story beside
or above the table, with a row for each traveller or device and headings
with units. The six editable numeric cells are scratch work. Accept an
answer even with a blank or incorrect table. Preserve the notes on closing
and reopening, on a wrong choice, and on rotation. Start each new stage
with empty cells. Hardware digits typed in the table must never select an
answer.

Both platforms load the same Hebrew story templates and pronunciation from
`problem_lines.tsv`. A row contains a key, a display spelling and Noa
phonemes. Slots take either a word or a numeric value. Treat each numeral
as one highlight, using the gender of its noun for the spoken form. All
eight objects take feminine forms. Use the singular noun followed by אחת
for one, e.g. בקופסה הייתה עוגייה אחת. Before a plural noun read 2 as שתי.
See the [Academy's numeral forms](https://hebrew-academy.org.il/wp-content/uploads/Intro-zihronot-54-57.pdf#page=16)
and the pronunciations of [גולה](https://en.wiktionary.org/wiki/גולה#Etymology_2)
and [בננה](https://en.wiktionary.org/wiki/בננה#Hebrew).
