# Ulpan

<img src="docs/ulpan.webp" alt="" width="96" align="right">

**אולפן · Ulpan** brings together 140 learning games with Hebrew instructions for toddlers through teens. Play in the browser at [ulpan.games](https://ulpan.games) or in the native apps for Android, Google Play Games on PC, iPhone and iPad. Learn English with pictures and conversation, trace a word, build a fraction from cake slices, set the hands of a clock or place the cities of refuge on a map. In Memory, up to four players can take turns on one device.

**[Play on the website](https://ulpan.games)** · [Google Play in Israel](https://play.google.com/store/apps/details?id=com.doradsoft.ulpan&gl=IL&hl=iw) · [Watch 30 seconds of gameplay](https://www.youtube.com/watch?v=J5MiG59QeIs) · [Game guide](guides/games.md) · [Privacy policy and terms in Hebrew](https://doradsoft.github.io/Ulpan/)

## Project status

| Platform | Development | Where to play |
| --- | --- | --- |
| Android and Google Play Games on PC | [![Android build and tests](https://github.com/doradsoft/Ulpan/actions/workflows/android.yml/badge.svg?branch=main&event=push)](https://github.com/doradsoft/Ulpan/actions/workflows/android.yml?query=branch%3Amain+event%3Apush)<br>[![Android line coverage](https://raw.githubusercontent.com/doradsoft/Ulpan/refs/heads/codex/coverage/coverage.svg)](https://github.com/doradsoft/Ulpan/blob/codex/coverage/README.md) | [![Google Play](https://img.shields.io/badge/Google%20Play-Get%20the%20app-126558?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=com.doradsoft.ulpan&gl=IL&hl=iw) |
| iPhone and iPad | [![iOS build and tests](https://github.com/doradsoft/Ulpan/actions/workflows/ios.yml/badge.svg?branch=main&event=push)](https://github.com/doradsoft/Ulpan/actions/workflows/ios.yml?query=branch%3Amain+event%3Apush) | [TestFlight](guides/ios.md#ci-and-testflight), by invitation |
| Website | [`web-platform` branch](https://github.com/doradsoft/Ulpan/tree/web-platform/web) | [![ulpan.games](https://img.shields.io/website?url=https%3A%2F%2Fulpan.games&label=ulpan.games)](https://ulpan.games) |

## What children can learn

| Subject | Topics |
| --- | --- |
| חשבון | Arithmetic, fractions, geometry and algebra |
| יום־יום | Telling time, safety, the environment, money, measuring and emotions |
| עברית | Reading, writing, vowel points and pronunciation |
| תורה | The weekly portion, Tanakh, Mishnah, halacha and Jerusalem |
| הסטוריה | The renewed Jewish settlement in the Land of Israel |
| לוגיקה | Visual perception, puzzles, memory, quantities and digital systems |
| מדעים | Physics, weather and the moon |
| גאוגרפיה | Directions, the Land of Israel and the world |
| ביולוגיה | Anatomy and physiology |
| כימיה | Matter and atoms |
| טקסונומיה | Classifying living things |
| אלקטרוניקה | Low-voltage circuits |

The [lesson catalog](spec.md#lesson-catalog) lists every game with its topics, levels and calendar dates.

- **Four levels** Games are grouped for פעוטות (1½ to 3½), קטנים (3½ to 6½), גדולים (6½ to 10½) and נוער (10½ and up). The ages are suggestions, and the app never asks for a birth date.
- **The Jewish year** **מעגל השנה** finds games for the Hebrew date and the weekly Torah portion in Israel.
- **Spoken Hebrew** A voice that runs on the device reads the questions aloud. Tap a question to hear it again.
- **Illustrated lessons** Every game has a **לימוד** section with pictures, explanations and sources.
- **Offline and private** The apps need no connection, account or ads. Store builds send [anonymous play counts](spec.md#play-counts) when a connection is available.

> Ulpan is intended for general educational enrichment only and does not provide legal, financial, consumer, medical, safety or binding halachic advice. See [the Hebrew privacy policy and terms of use](https://doradsoft.github.io/Ulpan/) for full disclaimers.

## Architecture

The two native apps and the website are separate implementations of one specification, [spec.md](spec.md). Its tables define the games, topics, levels and series, and [a checker](tools/spec_sync.py) compares them with the Android and iOS code on every pull request.

| Platform | Built with | Requires |
| --- | --- | --- |
| [Android](android/) | Kotlin and Jetpack Compose | Android 8.0 or later |
| [iOS](ios/) | Swift and SwiftUI | iOS 17 or later |
| [Website](https://github.com/doradsoft/Ulpan/tree/web-platform/web) | TypeScript, React and Next.js, exported as static pages | A current browser |

All three speak with the same [Noa Hebrew voice](guides/credits.md#offline-hebrew-speech) through ONNX Runtime. Pictures, sounds and lesson content live in the Android project, and the iOS and website builds copy them from there.

## Repository structure

```text
Ulpan/
├── android/    Android app, tests and the shared pictures, sounds and lessons
├── ios/        iOS app, tests and scripts that prepare the shared resources
├── docs/       Privacy policy and terms, bundled in the apps and on GitHub Pages
├── guides/     Guides for players and developers, and sources for the lessons
├── tools/      Test selection, coverage, artwork, voice and release scripts
├── .github/    Continuous integration workflows and issue forms
├── spec.md     Shared specification and lesson catalog
└── artwork.md  Prompts used for the illustrations
```

The website lives in `web/` on the [`web-platform` branch](https://github.com/doradsoft/Ulpan/tree/web-platform).

## Build and test

**Android** Open [android/](android/) in Android Studio with JDK 21, or build from the command line.

```sh
cd android
./gradlew assembleDebug
```

From the repository root, run the tests affected by your change.

```sh
python tools/dirty_tests.py
```

**iOS** On a Mac with Xcode, prepare the workspace and open it. The [iOS guide](guides/ios.md#build-locally) lists the other tools you need.

```sh
bash ios/setup.sh
open ios/Ulpan.xcworkspace
```

**Website** Check out the `web-platform` branch and use [Bun](https://bun.sh/). The site opens at `http://localhost:3040`.

```sh
git switch web-platform
cd web
bun install
bun run dev
```

## Continuous integration and delivery

- [Android](.github/workflows/android.yml) runs lint, unit tests and device tests on emulators. It selects the tests that a change affects and splits them among up to six runners.
- [iOS](.github/workflows/ios.yml) checks the specification and tests on iPhone, iPhone Duo and iPad simulators.
- [Web](https://github.com/doradsoft/Ulpan/blob/web-platform/.github/workflows/web.yml) runs unit tests and Playwright browser tests on pull requests to the website.

A push to `main` that passes its checks goes to Google Play internal testing and TestFlight, unless its commit message includes `[skip distribution]`.

## Documentation

| Guide | What it covers |
| --- | --- |
| [Playing Ulpan](guides/games.md) | Finding games, difficulty, the calendar filter and controls |
| [Specification](spec.md) | Required behavior on every platform and the lesson catalog |
| [Building and testing](guides/development.md) | Prerequisites, test selection, coverage and the PC emulator |
| [iOS](guides/ios.md) | Local builds, keeping the platforms in sync and TestFlight |
| [Google Play](guides/google-play.md) | Signing, internal testing and store declarations |
| [Credits](guides/credits.md) | Licenses and sources for pictures, fonts, sounds and the voice |
| [Working on Ulpan](AGENTS.md) | Rules for Torah accuracy, game cards and platform parity |

## Contribute

Anyone can [open a pull request](CONTRIBUTING.md#preparing-a-pull-request). CI for external contributors waits for approval.

[Report a bug or content error](https://github.com/doradsoft/Ulpan/issues/new/choose) or [report a security issue privately](SECURITY.md).
