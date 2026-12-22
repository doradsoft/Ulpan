# Visual reasoning

Six cards in תפיסה חזותית share an offline four-choice board. Every deal
draws five stages, varying the rule families before repeating one, then picks
a fresh example and shuffles its alternatives. A repeated family in a deal
must have a different question. Little players have three choices except
when comparing four objects. The two relation cards start at BIG.
Quarter turns introduce rotation. BIG also sees eighth turns in motion
sequences. TEEN handles eighth and three-eighth turns in both rotation tasks.

| Card | What the player infers |
| --- | --- |
| ODD_ONE | A picture outside a named group (animals or foods), intersections, side count, fill style, dot count, open vs closed contour, dashed vs solid stroke, rosette symmetry, chirality or nested-shape match across 10 rule families (no family repeats within a 5-stage deal). |
| MOTION_PATTERNS | The next spot on a winding path (2×3 or 3×2), orbital marker motion, rotation of a pointer or an open frame, a growing flower or a changing size across multiple shapes. |
| VISUAL_MATRIX | Signed counts or sides above and inside a box, superimposed grids, cancellation of repeated strokes, paired star and line growth, or a row and column permutation of shape and color. |
| SHAPE_ANALOGY | Apply the example's turn, partial overlap, corner cutouts, fill inversion, reflection or inner-mark transform to another figure across 6 families. |
| PATTERN_PATCH | Restore a square cut from one of 6 continuous tilings across 4 color palettes by matching its border on all sides. |
| PAPER_FOLDING | Follow one, two or three pictured folds and a hole punch. Reflect the hole across the creases in reverse order to find the unfolded sheet. |

Read ordered examples from right to left and rows from top to bottom. A
continuous picture always preserves its physical edges. The missing piece
remains hidden during hints. The hint describes the construction. Success
restores the illustration and keeps the explanation visible. Tap or press
the numbered answer key. An error only marks that alternative temporarily.
The standard controls handle Hebrew narration, retry, stage advance and replay.

Run `node tools/pattern-art.mjs` from the repository root with Sharp installed
in `ios/.build` to regenerate both platforms' shared illustrations, cards and
decks. The generator owns the mathematical construction and checks the answer
and artwork constraints. Native deals own sampling and scoring. Each deck
section records the family, difficulty digits, column count, instruction and
hint. Rows list tile numbers in reading order with a question mark before the
answer tile, then a slash and the distractor pool. For ODD_ONE the answer
belongs among the choices and there is no example grid.
