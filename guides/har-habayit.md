# The Temple Mount model

[עשר קדושות](games.md#עשר-קדושות) uses ten stops in a Second Temple teaching model. The numbered strip follows **sanctity**, not distance. The opening view is number 3, הר הבית. Stops 1 and 2 show a separate walled town and a view across Jerusalem. The inner spaces are views of the model. The game gives no visitor directions or permission to enter.

## What the model teaches

The order within ארץ ישראל follows [Rambam, Beit HaBechirah 7:12–22](https://he.wikisource.org/wiki/רמב%22ם_הלכות_בית_הבחירה_ז) and [Kelim 1:6–9](https://he.wikisource.org/wiki/משנה_כלים_א). Each stop also carries a short source in Hebrew.

| Stop | Landmark or distinction | Source |
| --- | --- | --- |
| עיירות מוקפות חומה | Towns walled in the days of Yehoshua | [Bartenura on Kelim 1:7](https://he.wikisource.org/wiki/משנה_כלים_א_ז) |
| ירושלים | The city within whose wall maaser sheni was eaten | Beit HaBechirah 7:14 |
| הר הבית | A square of 500 by 500 amot with most open space to the south | [Middot 2:1](https://he.wikisource.org/wiki/משנה_מידות_ב) |
| החיל | Beyond the low soreg, twelve steps lead up to the women's court | Middot 2:3 and [Beit HaBechirah 6:1](https://he.wikisource.org/wiki/רמב%22ם_הלכות_בית_הבחירה_ו) |
| עזרת נשים | Four open corner chambers, a gallery and fifteen semicircular steps | Middot 2:5 and [Beit HaBechirah 5:7–9](https://he.wikisource.org/wiki/רמב%22ם_הלכות_בית_הבחירה_ה) |
| עזרת ישראל | Immediately inside the eastern gate, Nicanor. The change in elevation follows R. Eliezer ben Yaakov as codified by Rambam | [Middot 1:4](https://he.wikisource.org/wiki/משנה_מידות_א), 2:6 and Beit HaBechirah 6:2–3 |
| עזרת כהנים | Eleven amot between the preceding strip and the altar. The ramp is to the south | [Middot 5:1](https://he.wikisource.org/wiki/משנה_מידות_ה) and [3:1–3](https://he.wikisource.org/wiki/משנה_מידות_ג) |
| בין האולם ולמזבח | The laver stands south of the central approach. Twelve outlets follow Ben Katin's improvement | Middot 3:6–7 and [Yoma 3:10](https://he.wikisource.org/wiki/משנה_יומא_ג_י) |
| ההיכל | Facing west, the menorah is on the left and the table on the right. The incense altar stands closer to the entrance | [Beit HaBechirah 1:6–7](https://he.wikisource.org/wiki/רמב%22ם_הלכות_בית_הבחירה_א) and [chapter 3](https://he.wikisource.org/wiki/רמב%22ם_הלכות_בית_הבחירה_ג) |
| קודש הקודשים | The Second Temple view shows the exposed stone without the ark. Two curtains follow the first opinion in the Mishnah | [Yoma 5:1–2](https://he.wikisource.org/wiki/משנה_יומא_ה) and [Beit HaBechirah 4:1–4](https://he.wikisource.org/wiki/רמב%22ם_הלכות_בית_הבחירה_ד) |

This is a selective reconstruction. The framing, city blocks, distant landscape, ornament, materials, vessel details, lighting and stone outline are illustrative. The model omits many chambers and secondary openings. Use the separate שערי המקדש lesson for the count and positions of the gates. The plans show local areas at different scales, including a roofless cutaway of the sanctuary.

## Reusing the views

[har_habayit.json](../android/app/src/main/assets/har_habayit.json) is ordered like `degrees` in [SacredRounds.kt](../android/app/src/main/java/com/doradsoft/ulpan/sanctity/SacredRounds.kt). Reference places by stable `id` in another activity. Keep prompts, scoring, wrong answers and progress in the game. Android reads the file directly. [The shared exporter](../ios/tools/sacred.py) puts the same records in `sacred.json` under `mount` for iOS and web.

* `scene`, `walk` and `plan` are WebP stems in Android's `drawable-nodpi`. All are 16∶9. Fit the entire plan. The pin uses fractions `x` and `y` measured from its physical top left, including on RTL screens.
* The approach is a four-by-four sheet of sixteen consecutive 384 × 216 frames, left to right, top to bottom. The camera moves in model space and settles on the full-resolution scene. No 3D engine or network connection is required in the native apps.
* Reuse [MountView on Android](../android/app/src/main/java/com/doradsoft/ulpan/temple/MountView.kt), [MountViewer on iOS](../ios/Ulpan/Sacred/MountViewer.swift) or [MountView on the web](../web/src/games/engines/MountView.tsx).

## Rendering

The [Blender source](../tools/mount/) uses amot. Positive X is east and positive Y is north. X = 0 is the eastern edge of עזרת ישראל. The height datum is the Mount's pavement. The separate town is offset for rendering only. The camera table lists its start, end, target and lens. Eye heights are relative to each floor and targets use absolute coordinates. Map pins are projected from the same model by the plan camera.

With uv and FFmpeg on PATH, run from the repository root. Use `--cpu` on machines without OptiX. Rendering is optional for app builds.

```sh
uv run tools/mount/render.py --draft --output preview --only women courts_plan
uv run tools/mount/render.py --only women courts_plan
```

Omit `--only` to render everything. The production command also updates the coordinates for affected plans. Inspect the approach, the final view and the pin at phone size. Check neighboring viewpoints after changing shared geometry.
