# Building and testing Ulpan

Open [android/](../android/) in Android Studio or use the Gradle wrapper. Use JDK 21, Android SDK Platform 37.1 and Build Tools 36.1.0. Set `ANDROID_HOME` to the SDK directory. Use Python 3.11 or later, available as `python` on Windows and `python3` elsewhere.

## Page turns

The calendar and weekday Amidah use [DoradSoft Flip Book 0.1.6](https://github.com/doradsoft/flip-book/tree/v0.1.6). Android resolves the Kotlin library through Maven Central. XcodeGen pins the Swift revision in [ios/project.yml](../ios/project.yml). The website uses `html-flip-book-vanilla`. All three platforms bundle the reader for offline use.

Kotlin’s `FlipBook.rightBound` uses `PAGE_CURL`. For the [top-bound calendar](https://doradsoft.github.io/flip-book/?example=vertical-calendar), Android rotates the reader a quarter turn counterclockwise and each sheet clockwise so the grid stays upright. Swift uses `.pageCurl` with a vertical axis for months and a horizontal axis for the Hebrew siddur. The website uses the library's vertical and horizontal bindings. With animations enabled, pause halfway through a drag in each game and check that the sheet folds over, with its reverse visible and the next page stationary underneath.

Compare all three platforms against [spec.md](../spec.md). In the calendar, swipe up or press ↑ to advance, then swipe down or press ↓ to return. On Android and the web, scroll the wheel down over the month to advance. Check the first and last months, cancelled drags, the labeled buttons and a tap on a date after a swipe. The beginner calendar stays locked and accepts dates. In the compact Amidah, place a prayer slip, drag right to advance and left to return, then check the placement. The left arrow advances and the right arrow returns. On wide screens, switch from the initial spread to דפדוף and back with שני עמודים. Check that the slips stay in place.

The booklet in ברכה אחרונה groups completed answers on a single drop target. The other siddur activities order cards or pack a book. Keep those interactions and the Home carousels independent of the page reader.

### Weekday siddur

Open סידור in any BIG or TEEN prayer round. Change נוסח, jump to a prayer, turn a sheet, scroll a long note, and return to the same board. Check a placed slip and the next selected slip. Reopen the reader and check the selected rite. The reading aid opens at Shacharit for BIG and at the first blessing of the weekday Amidah for TEEN.

The three platforms share [siddur.tsv](../android/app/src/main/assets/siddur.tsv) and its [credits](../android/app/src/main/assets/licenses/Siddur.txt). Each line contains the rite ID, rite name, service ID, service name, section heading and one page of text. A literal `\n` separates paragraphs. Square brackets distinguish small print, including directions and seasonal alternatives. The collection covers weekday Shacharit, Mincha, Arvit, bedtime Shema and Birkat Hamazon. It keeps the order and variants of each edition, including directions for different locations. Exercise scoring still follows the specified custom and location in [the lesson](../spec.md).

The Hebrew editions come from [Sefaria-Export](https://github.com/Sefaria/Sefaria-Export). [Ashkenaz](https://www.sefaria.org/Siddur_Ashkenaz?tab=versions) and [Sefard](https://www.sefaria.org/Siddur_Sefard?tab=versions) use The Metsudah siddur, 1981 (CC BY). [Edot HaMizrach](https://www.sefaria.org/Siddur_Edot_HaMizrach?tab=versions) uses the Shaliehsaboo Edition (CC0). To reproduce the resource run `python tools/build_siddur.py <cache-directory>` and `python -m unittest discover -s tools -p test_siddur.py`. A regular build uses the checked-in text offline. Before accepting an updated edition, check its license and paragraph boundaries against all nineteen blessings and the exercise inserts. The importer verifies source hashes and refuses a changed or merged edition.

## Shared version

Run `python tools/app_version.py` at the repository root in a full Git checkout. The output gives the display version and the numeric build shared by Google Play, TestFlight and [the website](https://ulpan.games/version.json). The website's `release.txt` tracks deployment attempts separately.

Ordinary merges advance the patch automatically. The [VERSION](../VERSION) file sets the starting version for a new series. Change it only to jump ahead, for example to `1.0.0`. Each later main commit adds one to the build, including merges with several topic commits. A rebuild of the same commit keeps both numbers. The build is `major × 10000 + minor × 100 + patch`, so `0.14.99` (1499) rolls over to `0.15.0` (1500). Keep main history intact. For a shallow checkout, run `git fetch --unshallow` before building.

## Build a debug APK

From `android/`, run `./gradlew assembleDebug` on macOS or Linux, or `.\gradlew.bat assembleDebug` on Windows. For a device running Android 8.0 or later with USB debugging enabled, install the universal APK from the same directory.

```sh
adb install -r app/build/outputs/apk/debug/app-universal-debug.apk
```

To run lint and build the app, instrumentation APK and release bundle together, use `./gradlew lint assembleDebug assembleDebugAndroidTest bundleRelease`. See [Google Play internal testing](google-play.md) for signing and delivery.

To merge without uploading a new build while a release is under review, include `[skip distribution]` in the squash commit message on main. The Android and iOS checks still run. This skips only that push’s Google Play internal and TestFlight uploads. Manual runs and subsequent pushes keep their usual behavior.

## Offline speech

Android and iOS use [CPU runtimes tailored to the bundled voice](../tools/voice/README.md). When changing models, check the combined operator list, rebuild the matching libraries and compare audio, read-along timing and synthesis performance on each supported architecture.

### Offline speech on 32-bit ARM

The T10 takes about 18 seconds to open Noa and another five to synthesize a question. For 32-bit ARM processes, Ulpan loads common prompts from [noa-prompts.zip](../android/app/src/main/noa-prompts.zip) before joining the live voice queue. Matching uses the exact IPA and punctuation. The app applies each reading's syllable boundaries to the saved phoneme timings. Missing or unreadable recordings fall back to Noa. Other architectures continue to synthesize directly.

After changing the model, pronunciation or prompt selection, regenerate the archive with `uv run tools/prepare_prompts.py` from the repository root. This step needs FFmpeg with libvorbis. Gradle unpacks the checked-in archive for Android builds. Run `RecordedPromptsTest` and verify both fractions and shelf counting on an armeabi-v7a device, including the spoken target, replay, highlighting and mute. Compare tap to first speech with a fast 64-bit device.

## Run tests

Run these commands from the repository root. Replace the example device IDs with entries from `adb devices`.

```sh
python tools/dirty_tests.py --plan
python tools/dirty_tests.py
python tools/dirty_tests.py --device emulator-5584 --device localhost:6520
```

With no arguments the runner executes affected JVM and Python tests. `--plan` lists the counts and writes the selection and reasons in `android/app/build/impact/selection-*.json` without executing tests. Each optional `--device` adds an Android 8.0+ device from `adb devices`. When device tests are selected, this installs the coverage-enabled debug app and test APK and interrupts any active game. Each device has its own coverage history.

## How test selection works

The [runner](../tools/dirty_tests.py) uses the per-test coverage approach from [Bible On Site](https://github.com/bible-on-site/bible-on-site/blob/d41f6a9847032d68933e022bb360ecbbb4f360ce/docs/devops/e2e-test-selection.md). JaCoCo records executed app classes for each JUnit method and the compiler's source metadata maps those classes to Kotlin files. Python records calls to project modules during each unittest case. Coverage collection is opt-in for test builds. The Play bundle contains no collector.

* A first run measures the whole suite. Subsequent runs compare the current working files, including uncommitted changes, with the last successful snapshot in `android/build/coverage-trees/`. Use `--full` to rebuild the coverage from scratch.
* A product file change selects the methods which executed that file. Changing a test file selects its cases. New cases and previously unsuccessful cases also run. Successful partial runs retain evidence for untouched cases. If inputs match, the suite runs zero tests.
* The [selector](../tools/impact.py) falls back to the entire affected suite for unknown product files, shared inputs, resources or missing, invalid or unrelated coverage. It checks actual outcomes against the selected IDs. Coverage is file-level. Formatting changes count, and a past execution cannot predict every possible branch of a randomized game.
* [GitHub Actions](https://github.com/doradsoft/Ulpan/actions/workflows/android.yml) restores coverage data from successful builds of `main` and runs affected JVM and Python tests. Only `main` saves new coverage data. CI also runs lint and builds the app bundle and test APK. Installers stay out of GitHub Releases and Actions artifacts.

## Parallel Android tests

The [Android workflow](../.github/workflows/android.yml) plans affected device tests before starting an emulator. Run `python tools/ci_shards.py plan` to preview the counts. A checkout without the CI coverage cache plans the full suite. Local `--device` runs still check each selected device independently.

* Following [Bible On Site](https://github.com/bible-on-site/bible-on-site/blob/master/devops/github/ci/e2e-impact/shard-plan.ts), the [planner](../tools/shard_plan.py) assigns the longest tests first to the least busy runner. It targets three minutes of test time per emulator, with up to six runners. New tests start with a twelve-second estimate. Short runs share a runner and an empty selection starts no emulator.
* JVM and Python tests, Android device tests, and lint and packaging run in parallel. Each Android worker builds its test APKs while setting up the emulator. GitHub keeps test results, timings and coverage evidence for one day.
* The host job also shares its new Gradle cache entries for debug app and unit test Kotlin compilation for one day. The final job uses the host artifact ID from the same run. If the transfer fails or the inputs differ, Gradle can compile locally. The class map, probe checks and combined line report still run.
* The final job restores the exact baseline used for planning. It checks the commit, emulator profile and assigned tests, then verifies every affected test passed exactly once. Only a successful build on `main` can update coverage and the running time averages. Each new result contributes at least one twentieth of its test's estimate.

## Performance tests

The Performance job runs on top of the unit and device tests. [HomeBenchmark](../android/benchmark/src/main/java/com/doradsoft/ulpan/benchmark/HomeBenchmark.kt) uses [Macrobenchmark](https://developer.android.com/topic/performance/benchmarking/macrobenchmark-overview) to open the app, return Home from a game and scroll the library. It measures the release code, compiled ahead of time so the numbers don't depend on the JIT.

The touch test swipes up five times. A separate test rotates a portrait emulator to landscape for the wide library (at least 820 dp) and restores portrait afterward. It sends mouse wheel events down the list and back up. Each iteration checks that the Play button leaves the screen and returns to its original position. Both scrolling tests use the median of the longest CPU frame in each iteration. CI runs the same benchmark APK against both app builds.

As in Bible On Site, each change is compared with its base and also has absolute limits. Hosted runners differ in speed, so [perf_check.py](../tools/perf_check.py) builds both commits and measures them one after the other on the same emulator. The job fails if a measurement is over its limit, or is over 35% and 25 ms slower than the base. The table is in the run's summary. The raw measurements and Perfetto traces are in its `ulpan-performance` artifact for 14 days. Open a trace in [Perfetto](https://ui.perfetto.dev) to see what a slow frame was doing.

To measure on your own x86-64 emulator, run these commands from the repository root. They replace the installed app and its data.

```sh
python tools/perf_check.py assemble --base origin/main
python tools/perf_check.py run --device emulator-5554
```

A limit is for the CI emulator, which draws in software, so a real device is faster. When you add a measurement, add its method to `HomeBenchmark` and its limit to `CHECKS`. Raise a limit only for a slowdown you accept, and say why in the pull request.

## Line coverage

The runner combines JVM and API 36 device JaCoCo results and reuses coverage from unchanged tests. After running the tests locally, compare your working tree with `origin/main` from the repository root.

```sh
python tools/coverage_report.py --base origin/main
```

Open `android/app/build/impact/report/README.md` for the per-file totals and uncovered changes. PR summaries compare against the exact base commit. The first successful coverage run on `main` publishes the [line report and badge](https://github.com/doradsoft/Ulpan/blob/codex/coverage/README.md) alongside `lcov.info` on the [coverage branch](https://github.com/doradsoft/Ulpan/tree/codex/coverage).

iOS and the website publish the same report from their own workflows, in the `ios` and `web` folders of that branch. The [report](../tools/coverage_report.py) reads each tool's output.

* **iOS** Xcode records the lines that the unit and interface tests run. A line counts if it ran on any of the three simulators.
* **Website** With `COVERAGE=1`, the build's source maps define the executable lines. The report counts each line hit by Playwright or Bun once. Published files hold no source maps. CI uses Bun 1.4.4 with `bun install --frozen-lockfile`. When upgrading Bun, compare both unit LCOV files against the same browser LCOV from `ulpan-web-lines`. Bun versions can attribute hits to different lines in callbacks.

The [publisher](../tools/publish_reports.py) also writes the figures behind the README badges, including the combined one. The combined figure divides all covered lines by all executable lines. The [store badges](../tools/store_badges.py) show the versions and ratings in the public listings. If a listing can't be read, its badge keeps the last value and the workflow fails.

## Google Play Games on PC

The same Android build supports x86-64 and ARM, adjusts to the window size and uses no required touch hardware. With the [PC developer emulator](https://developer.android.com/games/playgames/pg-emulator) running, use the debug build from the Android project directory. Pass `-PdevAbi=x86_64` to package only the x86-64 APK during local iteration.

```sh
adb connect localhost:6520
adb -s localhost:6520 install -r app/build/outputs/apk/debug/app-x86_64-debug.apk
adb -s localhost:6520 shell am start -n com.doradsoft.ulpan/.MainActivity
```

To review particular minigames, build with only those on Home. List their `Game` names, separated by commas. Without the property the app offers every game. Don't set it for a release.

```sh
./gradlew assembleDebug -PdevAbi=x86_64 -PreviewGames=CURSIVE_MATCH
```

Check both mouse modes, number keys, Enter and resizing. Google Play distribution requires signing, enabling the PC form factor in Play Console and following [Google’s playability process](https://developer.android.com/games/playgames/checklist).

## Project layout

[Ulpan.kt](../android/app/src/main/java/com/doradsoft/ulpan/Ulpan.kt) handles navigation. [Home.kt](../android/app/src/main/java/com/doradsoft/ulpan/Home.kt) displays the game rows and handles random play. [Game.kt](../android/app/src/main/java/com/doradsoft/ulpan/Game.kt) defines the catalog, difficulty levels and calendar filters.

The matching engine works with different kinds of content.

* [MatchingGame&lt;T&gt;](../android/app/src/main/java/com/doradsoft/ulpan/matching/MatchingGame.kt) handles shuffled boards, pair identity, retries and progress in plain Kotlin.
* [LineMatchingGame&lt;T&gt;](../android/app/src/main/java/com/doradsoft/ulpan/matching/LineMatchingGame.kt) extends it with a two-sided Compose board and draggable lines. Subclasses render the two representations of each item.
* [JerusalemGatesGame](../android/app/src/main/java/com/doradsoft/ulpan/gates/GatesScreen.kt) extends the line game with one photo and one Hebrew name for each gate.
* [Tour](../android/app/src/main/java/com/doradsoft/ulpan/tour/Tour.kt) models the sequence of stops and choices. [TourMap](../android/app/src/main/java/com/doradsoft/ulpan/tour/TourMap.kt) draws the wall and progress along its perimeter.
