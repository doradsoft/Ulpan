# Credits and offline speech

The home screen links to [the in-app credits](../android/app/src/main/assets/gates.txt) under **מקורות וקריינות**. They include each gate photo and its license.

## Maps and photographs

The [cities of refuge map](games.md#ערי-מקלט) is an original schematic illustration drawn on the device. It shows approximate locations on both sides of the Jordan.

The [photographs](../android/app/src/main/res/drawable-nodpi/) and [bundled voice, effects and licenses](../android/app/src/main/assets/) are also available as individual files without a store account or copy protection. Each work retains its listed license. The route and markers superimposed on the aerial are available with that photo under CC BY-SA 4.0.

The minimap uses [Avraham Graicer’s aerial photo of the Old City](https://commons.wikimedia.org/wiki/File:JERUSALEM_THE_OLD_CITY_%26_THE_TEMPLE_MOUNT.JPG). The photo was resized and converted to WebP. The image and the version with the route drawn on it are available under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). The [Temple Mount photograph](https://commons.wikimedia.org/wiki/File:ISR-2013-Aerial-Jerusalem-Temple_Mount_02.jpg) by Andrew Shiva / Wikipedia was resized and converted to WebP under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). The verse is from [Psalms 122:2](https://he.wikisource.org/wiki/תהלים_קכב_ב).

## Illustrations and fonts

The [side view of the mouth and throat](articulation.svg) and [game card](../android/app/src/main/res/drawable/logo_articulation.xml) for מוצאות האותיות are original Ulpan illustrations. Both apps use the same [WebP export](../android/app/src/main/res/drawable-nodpi/articulation_profile.webp) and draw the numbered points separately.

The [shared pictures of everyday objects](../android/app/src/main/assets/objects) come from [Noto Emoji](https://github.com/googlefonts/noto-emoji) by Google, resized and converted to WebP under [its license](../android/app/src/main/assets/licenses/NotoEmoji.txt). The diaper, the bins, the geniza, and the packages, books and leftovers of פחי המיחזור, and the signs, streets, cars from above and walkers of זהירות בדרכים, and the boy, the clothes, the trees and the pot of מזג אוויר ומדחום, and the people, rooms and troubles of חירום והצלה, and the packages of צרכנות נבונה, and the postcards, the suitcase and the camera of מט״ח, and the dates, figs and pomegranate of ברכה אחרונה, and the boy in bed, the washing cup and the synagogue of סדר התפילה והיום, and the dishes, cutlery, pots, skewer, grate and boy of המטבח הכשר, and the candles, cups, loaves, cover, spices and woman of שבת והבדלה, and the people, the city, the coin, the knife and the bag of תרומות ומעשרות, and the mezuzah, the scroll and the sukkah of קביעת מזוזה, and the hanukkiah of הדלקת חנוכייה, the garments of ציצית, and the boy, the תפילין and their bag, and the pots, bowl, sieve, dough, cloth, glue and stone of מלאכות שבת, and the family, chairs, wallet and charity box of בין אדם לחברו, and the close-ups, fish, hyrax, eggs and unknown bird of סימני כשרות, and the door, glass, thermometer, pencil, scale, gauge, clothesline, patches and barbell of הפכים, and the table, wardrobe, street, word, calendars and seasons of יחיד, זוגי ורבים, and the shadows of the moon in מופעי הירח, and the animal homes and their lands, and the pieces of שחמט were drawn for Ulpan. The butterfly of השלמת סימטריה was straightened and made the same on both sides.

The teaching pictures of the לימוד units are drawn for Ulpan by [a script](../tools/study-art.mjs). Some of them include the shared objects above.

See [the illustration prompts](../artwork.md#new-game-artwork) for the game covers, animals, foods and illustrated Torah clues created for Ulpan.

The twelve Genesis paintings and their captions come from [Bible On Site](https://תנך.co.il/). For the scene at the Nile, the caption quotes the end of [Genesis 41:3](https://he.wikisource.org/wiki/קטגוריה:בראשית_מא_ג) to match the cows standing together in the painting. The [landscape illustration](../android/app/src/main/res/drawable-nodpi/landscape.webp) was created for Ulpan using [this prompt](../artwork.md). Assistant, Frank Ruhl Libre and [Gveret Levin](https://github.com/AlefAlefAlef/gveret-levin), the handwriting font in דפוס וכתב יד, are bundled with their [SIL Open Font Licenses](../android/app/src/main/assets/licenses/).

## Offline Hebrew speech

[BoardReader](../android/app/src/main/java/com/doradsoft/ulpan/speech/BoardReader.kt) synthesizes the questions, names and Hebrew retry prompt for the current game in the background, prioritizing a tapped card. Each pair shares one in-memory clip. The inference session closes after preparation. No network connection or system voice installation is needed.

Both bundled effects use 22,050 Hz mono signed 16-bit little-endian samples. [uh_oh.pcm](../android/app/src/main/assets/uh_oh.pcm) was created offline with Noa's English speaker and edited for pitch, timing and volume. The app offsets the first Hebrew highlight by the length of the cue. [applause.pcm](../android/app/src/main/assets/applause.pcm) is a 2.35-second edit of [Small applause by Breviceps](https://freesound.org/people/Breviceps/sounds/462362/) ([CC0](https://creativecommons.org/publicdomain/zero/1.0/)).

The [Shabbat song](../android/app/src/main/assets/shabbat_song.m4a) of מעשה בראשית is an instrumental of י־ה ריבון, words by Rabbi Israel Najara, in the widespread Ashkenazi folk tune. [The script](../tools/shabbat_song.py) renders it for Ulpan from the notes printed in 1935 and 1937, which [Zemereshet](https://www.zemereshet.co.il/song.asp?id=568) shows. No existing recording was used.

The short stage cue uses the first 760 ms of the same recording at 80% volume, fading out over the final 160 ms.

[Gate.kt](../android/app/src/main/java/com/doradsoft/ulpan/gates/Gate.kt) pairs each spelling with stressed IPA. A vertical bar separates syllables in both forms. The voice speaks the whole phrase. Both clients prepend a word boundary in the model input so the first consonant of קמץ sounds like the ק in חטף קמץ. The boundary and its blank add two token positions to each syllable timestamp. The model returns cumulative frame positions for the phonemes, which the app compares with the Android audio playback position to style each syllable.

Use the [Noa model's convention](https://huggingface.co/thewh1teagle/piper-he-noa) with ˈ immediately before the stressed vowel. For example, פתח is `pa|tˈaχ` as a vowel and `pˈe|taχ` as a doorway. Choose b/v, k/χ and p/f for the intended word. Preserve different readings in different lessons. The voice data has no effect on the spelling displayed or accepted from the keyboard. Check שכם against [Joshua 20:7](https://he.wikisource.org/wiki/קטגוריה:יהושע_כ_ז), תורן against [Isaiah 30:17](https://he.wikisource.org/wiki/קטגוריה:ישעיהו_ל_יז) and אחד עשר against [Deuteronomy 1:2](https://he.wikisource.org/wiki/קטגוריה:דברים_א_ב).

The [Noa Hebrew voice and configuration by thewh1teagle](https://huggingface.co/thewh1teagle/piper-he-noa/tree/23f8e06909e9a1e562a50f99df63e3785451379a) are licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). [The conversion script](../tools/prepare_voice.py) stores large weights at 8-bit precision and exposes the duration output. To reproduce the bundled model, run `uv run tools/prepare_voice.py` from the repository root. Normal builds use the checked-in model. Inference uses Microsoft ONNX Runtime ([MIT license](../android/app/src/main/assets/licenses/onnxruntime-LICENSE), [third-party notices](../android/app/src/main/assets/licenses/onnxruntime-ThirdPartyNotices.txt)).
