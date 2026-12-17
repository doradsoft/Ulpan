# אולפן · Ulpan

אולפן מציע משחקי למידה לכל גיל ברוח ישראל סבא. במשחק שערי ירושלים מתאימים בין תצלומי השערים בחומת העיר העתיקה לשמותיהם. במשחק הטריוויה מתרגלים קריאה, כתיב וחשבון בעזרת פסוקים ומשניות.

Ulpan is a native Hebrew learning app built with Kotlin and Jetpack Compose. Both games work offline with touch, mouse or keyboard.

* **1 · שערי ירושלים** — Match [the eight gates of Jerusalem’s Old City](https://meyda.education.gov.il/files/Pop/0files/magal_hashana/shaarey-jerusalem.pdf) to their names across two boards. Drag a line between a photo and its name, tap both cards, or use **1–4** for photos and **5–8** for names. Either direction works. Correct lines stay on the board. Try missed pairs again.
* **2 · טריוויה** — Read an excerpt from Mikra or Mishnah and answer one of six short questions. Choose with **1–4** to see the explanation.

Press **Enter** to continue after solving a board or question, or to play again at the end. **Escape**, Android Back and the משחקים button return to the menu.

## Build and test

Open [android](android/) in Android Studio, or use JDK 21 and the Android SDK with platform 36 and Build Tools 36.1.0. Set `ANDROID_HOME` or use Android Studio’s local SDK configuration. From `android/`, run the following commands with `./gradlew` on macOS or Linux or `.\gradlew.bat` on Windows.

```sh
./gradlew test lint assembleDebug bundleRelease
./gradlew connectedDebugAndroidTest
```

The second command needs a connected device or emulator running Android 8.0 or later. The UI tests cover mouse, touch, keyboard, activity recreation and a complete round. [GitHub Actions](https://github.com/doradsoft/Ulpan/actions/workflows/android.yml) runs the JVM tests and lint, builds the app and instrumented tests, and retains a debug APK on successful pushes to main. The release bundle is unsigned.

## Google Play Games on PC

The same Android build supports x86-64 and ARM, adjusts to the window size and uses no required touch hardware. With the [PC developer emulator](https://developer.android.com/games/playgames/pg-emulator) running, use the debug build from the Android project directory.

```sh
adb connect localhost:6520
adb -s localhost:6520 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s localhost:6520 shell am start -n com.doradsoft.ulpan/.MainActivity
```

Check both mouse modes, number keys, Enter and resizing. Google Play distribution requires signing, enabling the PC form factor in Play Console and following [Google’s playability process](https://developer.android.com/games/playgames/checklist).

## Project layout

[Ulpan.kt](android/app/src/main/java/com/doradsoft/ulpan/Ulpan.kt) owns the menu, navigation and keyboard shortcuts. Each game has its own package.

* [MatchingGame&lt;T&gt;](android/app/src/main/java/com/doradsoft/ulpan/matching/MatchingGame.kt) handles shuffled boards, pair identity, retries and progress in plain Kotlin.
* [LineMatchingGame&lt;T&gt;](android/app/src/main/java/com/doradsoft/ulpan/matching/LineMatchingGame.kt) extends it with a two-sided Compose board and draggable lines. Subclasses render the two representations of each item.
* [JerusalemGatesGame](android/app/src/main/java/com/doradsoft/ulpan/gates/GatesScreen.kt) extends the line game with one photo and one Hebrew name for each gate.
* [Trivia](android/app/src/main/java/com/doradsoft/ulpan/quiz/) uses its own round rules. Add questions in `Questions.kt`.

The game includes [photo credits and licenses](android/app/src/main/assets/gates.txt), also available in the menu under מקורות התצלומים. The verse is from [Psalms 122:2](https://he.wikisource.org/wiki/תהלים_קכב_ב).

The [illustration](android/app/src/main/res/drawable-nodpi/landscape.webp) was created for Ulpan using [this prompt](artwork.md). Assistant and Frank Ruhl Libre are bundled with their [SIL Open Font Licenses](android/app/src/main/assets/licenses/).
