# Reading, early reasoning and world geography

## What informed the activities

The [Ministry of Education grade 2 sample](https://meyda.education.gov.il/files/gifted/sinun_b-c_example_heb.pdf) includes a passage, missing operands, stories and repeated digits. The [second stage overview](https://meyda.education.gov.il/files/gifted/test-shlav2-description.pdf) describes possible verbal, numerical and visual tasks. [Mamri's reading guide](https://mamri.co.il/mehunanim-bet/sugei-sheelot/havanat-hanikra) distinguishes finding a detail, making an inference and recognizing missing information. Its [comparison exercises](https://mamri.co.il/mehunanim-bet/sugei-sheelot/hashvaa-bli-lechashev) suggest looking at the shared part of two expressions.

The primary examples in [Riverside's CogAT overview](https://riversideinsights.com/hubfs/CogAT/CogAT%20Overview%20Brochure.pdf) also suggest folding and unfolding paper and reasoning about collections of objects before reading fluently. These are international practice ideas. Ulpan makes no prediction about which items a child will see on an Israeli test. All exercises and drawings are original.

## Play

Except for the continent sorting game, both clients sample five different groups, then a problem within each and distractors without replacement. Shuffle all positions. Play the question automatically and repeat it on demand. The hint explains what to look for. Use two choices for toddlers, three for Little and four for Big and Teen. Keep the correct choice marked through feedback.

* **יחסי מילים** asks for the missing word in a second relationship or, at higher levels, the whole analogous pair. Keep the direction of the relationship. One example is fur on a bear and scales on a snake.
* **משלימים משפטים**, **המשך הסיפור** and **קוראים ומבינים** require reading the alternatives independently and start at Big.
* **משלימים משפטים** offers ordered groups of words. Use the blanks in Hebrew reading order. The voice hums for about three quarters of a second at each highlighted blank. Both platforms raise the volume of the hum without changing the neighboring words. Start with two, then mix in three. Reveal the filled sentence on success.
* **המשך הסיפור** asks for a continuation consistent with the event. Look for cause, contrast or a necessary consequence.
* **קוראים ומבינים** shows a short original passage and a question together. Choose one question per text in a deal. Progress from locating details to combining clues and identifying what a text leaves out.
* **כמה חסר?** shows a whole and two parts in counters. Supply the missing collection. Vary which part is missing, the visible quantities and the total. Use totals up to 5, 9 and 12 at the first three levels respectively. Reveal the missing dots after a correct answer.
* **יבשות ומדינות** uses a queue. Three cards are visible. Match one by dragging or tapping and a fresh card arrives in that slot. The last cards empty the queue. Three rounds use 6, 8 or 10 countries each, with 3, 4 or 6 fixed destinations. Treat North and South America separately and group Australia and the Pacific islands as Oceania.
* **ערי בירה** draws five different countries. Teen also reverses the question. The spoken prompt includes the country or city. A regional map highlights the country from the start, with a pin at the capital. Switch to a world view to locate the capital on the globe. See [regional map generation and sources](world-art.md).

Country, capital and continent pairs were checked against the [GeoNames country index](https://www.geonames.org/countries/) and [world capitals reference](https://america.edu/geography/capitals/?classroom=1). The map uses the [Natural Earth 1:110m land polygons](https://www.naturalearthdata.com/downloads/110m-physical-vectors/110m-land/) under its [public domain terms](https://www.naturalearthdata.com/about/terms-of-use/). The world is shown west to east, from 86° north to 58° south, with no political boundaries.

Regenerate the shared offline tables with `python tools/quiz_bank.py`. Each row has levels, group, prompt key, displayed text, pronunciation, hint, correct choice, distractor pool and optional capital coordinates or counters. Run `node tools/quiz-art.mjs path/to/ne_110m_land.geojson` for the map and card art.
