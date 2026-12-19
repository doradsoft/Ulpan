# Ulpan illustration

The [landscape](android/app/src/main/res/drawable-nodpi/landscape.webp) was created with the built-in OpenAI image generation tool and encoded as WebP for Android.

## Generation prompt

```text
Use case: illustration-story
Asset type: wide landscape banner illustration for the home screen of an all-ages Hebrew educational game.
Create a luminous, beautifully designed hand-painted gouache picture-book panorama of the ancient Land of Israel on a peaceful, bright morning. Wide 2:1 landscape. A large open, richly bound, cream-paged book with a deep teal binding, golden corner decorations and a crimson bookmark lies on a stone ledge across the lower center-left. Visible blank leaves with delicate gold margins, no lettering. A branch of ripe red pomegranates and silvery olive leaves frames the left. Beyond, a winding sandy path and terraced olive groves lead to honey limestone houses with a few pale blue domed roofs and a city gate on the right hill, tall cypresses, hazy blue hills, small soaring white doves, soft clouds in a luminous clear turquoise sky. Small gold ears of wheat in the foreground. Charming, inviting, dignified for adults as well as children, rich tactile drybrush textures and confident graphic shapes, opulent warm sunlight, glowing cream, golden ochre, deep peacock teal and sage, joyful coral accents. High readability at mobile size. Keep the book and city within the central 60 percent vertically so a shallow wide crop works. Edge-to-edge full bleed painting without borders. No people, no lettering, no text, no religious symbols on buildings, no interface elements, no watermark.
```

## Game carousel illustrations

The built-in OpenAI image generation tool created fourteen transparent emblems. The app uses WebP files with a maximum dimension of 400 pixels. Each generation combined this shared prompt with one subject below.

```text
Use case: illustration-story. One original polished minigame emblem for a Hebrew children's educational game. A transparent square canvas. A single richly colored object in a charming hand-painted gouache storybook style, dimensional forms, warm sunlit golden edges, deep teal outlines and shadow planes, vermilion accents, two tiny golden glints. Strong simple silhouette and legible even at small size. Center the isolated object, filling about 88% of the square with clear space on all sides. No background, no tile, no enclosing circle, no sticker border, no scenery, no ground, no people, no writing beyond any explicitly requested letter. Subject:
```

* [gates](android/app/src/main/res/drawable-nodpi/logo_gates.webp) — Two offset thick matching cards with teal and saffron rims, one printed with a tiny sunlit limestone crenellated arched gate of Jerusalem, one with a single bold deep teal Hebrew letter א. A curved red cord links two golden pegs on their corners.
* [tour](android/app/src/main/res/drawable-nodpi/logo_tour.webp) — A small folded parchment city map with green paths, one bold red location pin and a tiny three-dimensional golden limestone crenellated Jerusalem gate standing on the map. A dotted teal route curls up to the pin.
* [temple](android/app/src/main/res/drawable-nodpi/logo_temple.webp) — A monumental white dressed-stone courtyard entrance of the ancient Jewish Temple in Jerusalem, two square stone pillars, flat broad gold lintel, two majestic gold paneled doors slightly ajar revealing a deep blue gap. Three white stone steps and a small olive branch at the base. No arches, domes, pediment, stars or symbols.
* [fractions](android/app/src/main/res/drawable-nodpi/logo_fractions.webp) — A small round chocolate layer cake viewed from slightly above with a distinct quarter wedge pulled slightly out, showing the cut honey sponge and raspberry cream layers, thick glossy chocolate icing, and a few red strawberries on top. Simple teal plate.
* [basket](android/app/src/main/res/drawable-nodpi/logo_basket.webp) — A little honey-gold woven basket with a single arched handle and a deep teal ribbon tied around the side, filled with three gleaming crimson pomegranates with unmistakable crown calyxes and a pair of green leaves. One pomegranate is cut open revealing glistening ruby seeds.
* [scales](android/app/src/main/res/drawable-nodpi/logo_scales.webp) — A handsome old-fashioned tabletop balance scale, straight on, its level golden crossbeam pivoting on a deep teal pedestal with a red jewel and golden foot. Two equal round shallow gold pans dangling from delicate golden chains, one to each side. A warm glint of sunlight on the rim of each pan. No letters or numbers.

* [typing](android/app/src/main/res/drawable-nodpi/logo_typing.webp) — A compact little peacock-teal computer keyboard viewed at a three-quarter angle from above with golden feet, ivory blank keys and a long coral space bar. A single oversized cream keycap with a large clear dark teal Hebrew letter א floats above the keyboard as if just tapped. No other lettering.
* [trace](android/app/src/main/res/drawable-nodpi/logo_trace.webp) — An ivory writing notebook at a slight angle with a teal binding on the right, tiny golden rings, pale blue horizontal ruled lines. A thick bright yellow wooden pencil with a red eraser draws a single large deep teal Hebrew letter ב on the page. No other lettering.
* [addition](android/app/src/main/res/drawable-nodpi/logo_addition.webp) — Three chunky hand-painted wooden toy blocks grouped in a little pyramid. The honey-yellow block on top bears a bold teal plus sign +, the teal block at bottom left has an ivory numeral 2, and the red block at bottom right has an ivory numeral 3. No other markings.
* [difference](android/app/src/main/res/drawable-nodpi/logo_difference.webp) — A pair of slightly overlapping little gold-rimmed picture cards. Both show the same green meadow with a cypress tree and a puffy white cloud against blue sky. The front card has a bright yellow sun and tiny red flowers. No lettering.
* [hidden](android/app/src/main/res/drawable-nodpi/logo_hidden.webp) — A large gleaming golden magnifying glass with a deep teal handle angled down to the right. Its light blue glass lens magnifies a little red pomegranate with leafy sprig peeking out behind it. No lettering.
* [slices](android/app/src/main/res/drawable-nodpi/logo_slices.webp) — Three individual triangular slices of golden sponge layer cake with glossy pink strawberry icing and cream, one small strawberry on top. Two slices sit on a small round teal platter and the third floats just above it. No writing.
* [jigsaw](android/app/src/main/res/drawable-nodpi/logo_jigsaw.webp) — A four-piece wooden jigsaw in a two-by-two arrangement. Three interlocking chunky wooden jigsaw pieces together with rounded tabs and sockets, each painted a different bright color (deep turquoise, warm gold, sky blue), the fourth piece vermilion red floating just above the upper right gap and slightly tilted as if ready to fit. Slight three-quarter view, honey-colored wood edges, instantly recognizable as a classic jigsaw.
* [memory](android/app/src/main/res/drawable-nodpi/logo_memory.webp) — A fan of exactly three chunky illustrated matching game cards with rounded corners and golden rims. The two cream face-up cards in front, tilted slightly left and right, each show the same beautiful bright red pomegranate with a crown calyx and a green leaf, both fruit illustrations clearly visible and identical. The third card is behind them, standing a little higher in the middle, showing its deep teal back with a simple repeating golden diamond pattern. Absolutely no text, letters, numbers or logos.

## New game artwork

The built-in image generator made original illustrations for the [game cards and playing pieces](android/app/src/main/res/drawable-nodpi/). The app packages the individual sprites as WebP. The camel doubles as the cover for גבוהים ונמוכים. The game draws its geometry, paint splashes, bread and plates with Compose.

### Animal cards

Use case: illustration-story. Asset type: single compact transparent game sprite atlas, landscape aspect 2:1. STRICTLY 4 equal columns by 2 equal rows on a mathematically regular invisible grid, all eight cells square. Each sprite fits entirely inside its one cell with at least 8% padding between artwork and all four edges of cell. Top row left to right: one brown and white spotted dairy cow, one fluffy cream white sheep, one tan bearded goat with small horns, one slender spotted fallow deer with antlers. Bottom row left to right: one golden single-humped dromedary camel, one gray donkey with long ears, one gray-brown rabbit sitting with its long ears up, one pink domestic pig with curly tail. Exactly eight individual full animals, side profile facing LEFT, standing naturally on four legs except rabbit. Each fits its own cell, same emphasis regardless of real size. Consistent exquisite warm children's book gouache illustrations, expressive gentle eyes and correct adult body proportions, clean silhouettes, sunlit golden edges, subtle teal and brown shadow planes. All hooves, ears, tails visible. Transparent alpha background, zero shadow on ground, no scenery or ground, no confetti, no background shapes or grid lines, absolutely no text.

### Animal transparency edit

Use case: background-extraction. Remove the white background and any white haze in the supplied game sprite atlas. Output a transparent-background PNG with fully transparent alpha zero in every space outside animal silhouettes, no semiopaque background pixels. Keep this grid of eight animal sprites exactly as is. Four equal width columns, two rows. Maintain the positions, colors and side view of the animals. Ensure all 8 distinct animals are fully isolated and fit within their cell, preserving cow, sheep, goat, fallow deer in row one, one-humped camel, donkey, rabbit, pig in row two. No ground.

### Carousel covers

Use case: illustration-story. One transparent sprite atlas for a Hebrew learning game. Landscape 3:2 composition. Exactly three equal columns, two equal rows, invisible square cells, one illustration per cell. All six emblems must be entirely separated and centered at the centers of their grid cells, each using 80 percent of the cell with plentiful blank space around every illustration. Charming hand-painted gouache children's picture book style, richly colored dimensional forms, warm sunlit golden edges, deep teal outlines and shadow planes, vermilion accents and two tiny glints. Strong simple silhouettes. Top left: a braided golden challah bread on a round turquoise plate. Top center: Noah's wooden ark with a cabin roof, a white dove with olive twig, a small wave and a little rainbow over it. Top right: a white tallit with deep blue stripes draped around two small gilt wooden dice with ruby pips. Bottom left: two overlapping triangular school set squares, one turquoise the other honey yellow. Bottom center: a big gold semicircular school protractor with radial tick marks and a red pencil along a diagonal radius. Bottom right: two parallel, short, bright turquoise wooden rulers crossed by one diagonal orange pencil, a gold wedge highlights the crossing angle, small star at intersection. No scenery. Absolutely no lettering, no numbers, no border, no grid lines, no opaque tiles. Transparent background.

### Color objects

Use case: illustration-story. One transparent game sprite atlas for teaching colors in a Hebrew children's picture book. Exact landscape aspect 2:1 and an invisible regular grid with four equal columns by two equal rows. Each of the eight square cells holds one isolated fruit or object centered in its square, entirely inside with about ten percent clear margins on each side. ROW ONE LEFT TO RIGHT: a brilliant RED ripe pomegranate with a red crown calyx, a bright YELLOW lemon, a bright GREEN apple, a deep BLUE rounded pottery pitcher with handle. ROW TWO LEFT TO RIGHT: a PURPLE bunch of grapes, an ORANGE orange fruit, one fluffy pure WHITE feather, one PINK rose in bloom. Each object's main color must be unmistakable, saturated, no other color dominating it. Clean cutout silhouettes, warm hand-painted gouache illustrations with delicate light, luminous highlights, dimensional colors and subtle brush texture. No people. No text or numerals. Alpha-zero transparent background. No shadows outside the objects. No panels, no containers or grid lines.

### Color cover

Use case: illustration-story. A single rich, polished hand-painted gouache emblem for a Hebrew educational game, isolated on transparent alpha background. One round kidney-shaped honey-colored wooden artist's palette with perfectly distinct thick blobs of vivid red, golden yellow, green, blue, violet and pink, a slender turquoise brush with shining brass ferrule and bright red paint resting diagonally across the palette, two tiny glints. Charming dimensional storybook style, subtle wood grain, golden edges and deep teal shadows. Centered, compact, strong silhouette filling 86% of a square canvas. Legible when small. No people, no scenery, no lettering, no stickers, no border, no shadow on ground.

### Food blessings

Use case: illustration-story. Create one transparent PNG sprite sheet for a children's matching game, aspect ratio 4:3 landscape. EXACT 4 COLUMNS, 3 ROWS, all 12 equal square cells on a strict invisible grid. Each cell has one isolated item, centered on both axes, with a generous empty transparent margin on ALL sides. All 12 images have the same visual weight. Warm professional children's book gouache illustrations with clean bright vivid color, dimensional golden highlights, soft teal shadow planes, instantly recognizable silhouettes. Readable at tiny sizes. TOP ROW from left to right: (1) a single fresh dark green cucumber, (2) a single shiny ripe red beefsteak tomato, (3) one juicy red watermelon wedge with black seeds and green rind, (4) one bright yellow bell pepper. MIDDLE ROW from left to right: (1) one rustic plain round unsweetened loaf of brown wheat bread scored with three slashes, (2) one small teal bowl full of plain cooked golden spaghetti without sauce, (3) one elegant engraved silver kiddush goblet seen from slightly above, filled to rim with purple grape juice with a tiny bunch of purple grapes beside the base, (4) one clear tumbler full of white milk. BOTTOM ROW from left to right: (1) a hard-boiled egg cut in two showing yolk, (2) a whole large leafy green tree, round crown and strong brown trunk, no fruit, (3) a low mound of rich brown soil with two tiny seedlings poking up from it and a little grass, (4) an abundant festive woven basket holding a bread loaf, grapes and a red pomegranate, turquoise ribbon, gold glints. No writing, no grid lines or boxes, no numbers, no background or ground shadow, perfectly transparent between objects, no people. Do not let objects touch each other or cross cell boundaries.

### Refrigerator guide

Use case: illustration-story. A game sprite for an educational Hebrew game, a single original character. Square transparent background PNG with fully transparent empty margins. A delightful Israeli schoolboy aged 8 from the middle of his chest up wearing a small knitted navy-blue kippah on his short dark-brown wavy hair. Friendly gentle smile and large warm eyes, his hand under his chin, his eyes looking thoughtfully up toward the LEFT of the frame. Mustard yellow collared shirt with a teal strap of a school satchel across. Three-quarter view turned toward the LEFT. Clean bright colors, dimensional warm polished storybook gouache, subtle brown outlines and painterly texture, silhouette readable at tiny icon size. The hair and kippah and fingers must be cleanly visible. A small amount of transparent border on all sides. Isolate just the child on transparent background. NO thought bubble, no text or lettering or marks or icons, no scenery, no shadows, no other people.

### Individual shelf items

Use case: illustration-story. One wide landscape transparent PNG with 3 separate game sprites, 3:1 aspect ratio. STRICTLY ONE ROW, THREE EQUAL CELLS. Centered within each of the three invisible cells, subject fills about 80 percent of its cell, with margins on all four sides. Left cell: exactly ONE single ripe yellow banana in its skin with a short brown-tipped stalk going straight up, positioned vertically, standing on its tip, slight curve to the right. Middle cell: ONE single white yogurt cup with a turquoise wrapper with a single red strawberry illustration and a wide red foil lid, simple tapered shape and rim at top, viewed from the front and very slightly from above to show lid. Right cell: ONE single pale golden tan eggshell egg perfectly intact, standing upright with narrower end up, no floor. Warm, friendly, neat, professional hand painted children's picture book gouache illustrations, shiny golden highlights, vibrant saturated colors, fine warm darker outlines. Each object recognizable and clear at tiny icon size. All objects separate. No cropping, objects fully visible. Entire background including all spaces between objects transparent. No shadows on ground, no scenery, no labels or lettering, no pattern or grid. Exactly three objects.

## Picture games

### Bible On Site

The twelve original 1600 × 900 WebP illustrations are from [תנ״ך על הפרק](https://תנך.co.il/), used with permission. The hidden-detail clues come directly from each illustration. The difference game draws local variations on one panel in memory. The jigsaw clips each piece from the original. The files match the SHA-256 digests in the chapter manifests. Each illustration retains its verse reference in the game.

The [scene catalog](android/app/src/main/java/com/doradsoft/ulpan/pictures/PictureRound.kt) pairs each WebP with the matching upload manifest’s `editorial.caption` and `editorial.alt_text`. The first is the Hebrew caption displayed by the site, including the Ramban excerpts for [chapter 24](https://תנך.co.il/929/24) and [chapter 49](https://תנך.co.il/929/49). The second describes the painting for screen readers. Ulpan bundles both strings with the illustration for offline play.

| Portion | Chapter illustration | Verses |
| --- | --- | --- |
| בראשית | [גן עדן](android/app/src/main/res/drawable-nodpi/bereshit_2.webp) | 2:10–14 |
| נח | [הקשת](android/app/src/main/res/drawable-nodpi/bereshit_9.webp) | 9:13 |
| לך לך | [רועי אברם ולוט](android/app/src/main/res/drawable-nodpi/bereshit_13.webp) | 13:7 |
| וירא | [שבע הכבשות](android/app/src/main/res/drawable-nodpi/bereshit_21.webp) | 21:28–30 |
| חיי שרה | [שיירת הגמלים](android/app/src/main/res/drawable-nodpi/bereshit_24.webp) | 24:10 |
| תולדות | [נזיד עדשים](android/app/src/main/res/drawable-nodpi/bereshit_25.webp) | 25:34 |
| ויצא | [הבאר](android/app/src/main/res/drawable-nodpi/bereshit_29.webp) | 29:2 |
| וישלח | [סוכות למקנה](android/app/src/main/res/drawable-nodpi/bereshit_33.webp) | 33:17 |
| וישב | [חלום האלומות](android/app/src/main/res/drawable-nodpi/bereshit_37.webp) | 37:7 |
| מקץ | [חלום פרעה](android/app/src/main/res/drawable-nodpi/bereshit_41.webp) | 41:2–4 |
| ויגש | [מטוב מצרים](android/app/src/main/res/drawable-nodpi/bereshit_45.webp) | 45:23 |
| ויחי | [אילה שלוחה](android/app/src/main/res/drawable-nodpi/bereshit_49.webp) | 49:21 |

### Storybook scenes

The same built-in tool generated three original story illustrations. Both picture games share the 1200 × 800 WebP backgrounds. Each prompt combined this opening with the subject below.

```text
Use case: illustration-story. Original biblical seek-and-find game board. A single beautiful LANDSCAPE picture, aspect ratio 3:2. A charming, luminous, highly detailed hand-painted gouache children's storybook illustration with defined shapes, golden morning light, contrasting warm and cool colors, softly rounded shapes and tactile paper brushwork. A rich lively scene that rewards looking closely. Keep the lower two-thirds in clear focus, with textured earth and scattered low broad rocks and stone walls among grass and little wildflowers, places where small items can be placed later. Full bleed. No writing, no people, no lettering, no frame, no text, no logos. Subject:
```

* [ark](android/app/src/main/res/drawable-nodpi/scene_ark.webp) — Noah's huge wooden ark with a pitched roof and little windows has come to rest against mountains under a luminous rainbow. A gangplank steps down into a lovely valley filled with pairs of all sorts of beautiful small animals. A pair of giraffes, pairs of elephants on the left, pairs of small zebras, rabbits, deer on the right among lush shimmering trees. Winding shallow stream, little pools, clouds clearing. Leave sky and rainbow visible at top.
* [camp](android/app/src/main/res/drawable-nodpi/scene_camp.webp) — The ancient Israelite camp in the desert. Early morning. In the upper center, the majestic steep peaks of Mount Sinai in the distance, wispy clouds and rays of golden sunshine. Many beautiful striped beige and umber woven ancient Israelite tents at different distances to left and right. Date palms on both sides, carpets with rich turquoise, gold and terracotta stripes, colorful woven mats and cushions, ropes and posts, a camel, a little flock of sheep under a shady canopy, sandy path, many detailed pebbles. No pyramids.
* [harvest](android/app/src/main/res/drawable-nodpi/scene_harvest.webp) — Bikkurim in an ancient hillside orchard in the land of Israel at harvest. Sunlit little stone village in the distance upper center, terraces of grapevines and wheat fields, olive trees and a few palms. In the orchard, sculptural low stone walls and steps, colorful cloth on a donkey's back by a gate, a wooden cart by the wheat, terraced pathway with flat limestone paving stones, branches framing the sides with a few little peaches and tiny olives. Flower-filled green banks. Glimpses of a blue sky.

## Ulpan logo

The built-in OpenAI image generation tool created the [transparent logo](android/app/src/main/res/drawable-nodpi/ulpan.webp). The welcome screen and adaptive launcher use the same 512 × 512 lossless WebP.

### Generation prompt

```text
Use case: logo-brand.
One original, highly legible brand symbol for Ulpan, an all-ages Hebrew educational game. Single square image with TRANSPARENT background. Create a custom Hebrew letter א (aleph) in rich peacock teal, drawn like a confident, slightly playful Hebrew book typeface with broad gestural strokes and chiseled calligraphic terminals. Its lower stroke grows out of an open book, like an aleph springing to life from two turning warm ivory and honey-gold pages above the book's thick dark teal curved cover. A small vermilion bookmark in the center, one golden four-point twinkle near the top left of the letter. The Aleph is dominant, large, instantly recognizable with two distinct arms and diagonal, never Latin. A clever, beautifully balanced, ownable silhouette as a single unified emblem. Friendly, bold, premium flat spot-color vector graphic style, rich deep teal outlines and minimal internal details. Must stay crisp and clear at 48 pixels. Fills the centered square composition with generous clear padding. No background badge, no surrounding tile, no shadow, no extra text, no other letters, no people, no mockup, no gradient, no watermark.
```
