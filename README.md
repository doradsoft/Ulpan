# אולפן · Ulpan

אולפן הוא יישומון ללמידה לכל גיל ברוח ישראל סבא. במשחק הראשון, שערי ירושלים, מחברים בקו בין תצלומי שמונת השערים בחומת העיר העתיקה לשמותיהם.

Ulpan is a native Hebrew learning app built with Kotlin and Jetpack Compose. Its first game, **שערי ירושלים**, works offline on Android and Google Play Games on PC.

## How to play

Choose **מתחילים לשחק** or press **1** to start. Match photos of [the eight gates of Jerusalem’s Old City](https://meyda.education.gov.il/files/Pop/0files/magal_hashana/shaarey-jerusalem.pdf) to their names. The header counts boards, starting at **לוח 1 מתוך 2**. Replay changes the groups and shuffles the cards. Rotating the screen keeps the current board and lines.

* Drag a line from a photo to its name or from a name to its photo.
* You can also tap or click both cards, or press **1–4** for photos and **א–ד** for names (**A–D** with an English keyboard).
* Select a card to hear the gate name and follow the emphasized syllables. Tap either card again after a match to hear it again.
* Correct lines stay on the board. A wrong line fades as the voice encourages another try with **או־או! נסו שוב**. Select another card at any time to interrupt the prompt.
* Press **Enter** after completing a board to continue or play again. **Escape**, Android Back and **הביתה** return home.

## Build and test

Open [android](android/) in Android Studio, or use JDK 21 and the Android SDK with platform 36 and Build Tools 36.1.0. Set `ANDROID_HOME` or use Android Studio’s local SDK configuration. From `android/`, run the following commands with `./gradlew` on macOS or Linux or `.\gradlew.bat` on Windows.

```sh
./gradlew test lint assembleDebug bundleRelease
./gradlew connectedDebugAndroidTest
```

The second command needs a connected device or emulator running Android 8.0 or later. The device tests cover speech generation, timed emphasis, mouse, touch, keyboard, activity recreation and a complete round. [GitHub Actions](https://github.com/doradsoft/Ulpan/actions/workflows/android.yml) runs the JVM tests and lint, builds the app and instrumented tests, and retains ARM64, x86-64 and universal debug APKs on successful pushes to main. The release bundle is unsigned.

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

## Offline Hebrew speech

When a board opens, [BoardReader](android/app/src/main/java/com/doradsoft/ulpan/speech/BoardReader.kt) synthesizes its four names and the retry prompt in the background, prioritizing a tapped card. Each pair shares one in-memory clip. The inference session closes when the board is prepared. Changing boards discards those clips. No recordings, network connection or system voice installation are needed.

[Gate.kt](android/app/src/main/java/com/doradsoft/ulpan/gates/Gate.kt) pairs each spelling with stressed IPA. A vertical bar separates syllables in both forms. The voice speaks the whole phrase. The model returns cumulative frame positions for the phonemes, which the app compares with the Android audio playback position to style each syllable.

The [Noa Hebrew voice and configuration by thewh1teagle](https://huggingface.co/thewh1teagle/piper-he-noa/tree/23f8e06909e9a1e562a50f99df63e3785451379a) are licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). [The conversion script](tools/prepare_voice.py) stores large weights at 8-bit precision and exposes the duration output. To reproduce the bundled model, run `uv run tools/prepare_voice.py` from the repository root. Normal builds use the checked-in model. Inference uses Microsoft ONNX Runtime ([MIT license](android/app/src/main/assets/licenses/onnxruntime-LICENSE), [third-party notices](android/app/src/main/assets/licenses/onnxruntime-ThirdPartyNotices.txt)).

## Credits

The game includes [photo and voice credits](android/app/src/main/assets/gates.txt), also available on the home screen under מקורות וקריינות. The verse is from [Psalms 122:2](https://he.wikisource.org/wiki/תהלים_קכב_ב).

The [illustration](android/app/src/main/res/drawable-nodpi/landscape.webp) was created for Ulpan using [this prompt](artwork.md). Assistant and Frank Ruhl Libre are bundled with their [SIL Open Font Licenses](android/app/src/main/assets/licenses/).
