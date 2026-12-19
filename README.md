# Ulpan

[![Android build and tests](https://github.com/doradsoft/Ulpan/actions/workflows/android.yml/badge.svg?branch=main&event=push)](https://github.com/doradsoft/Ulpan/actions/workflows/android.yml?query=branch%3Amain+event%3Apush)
[![Android line coverage](https://raw.githubusercontent.com/doradsoft/Ulpan/refs/heads/codex/coverage/coverage.svg)](https://github.com/doradsoft/Ulpan/blob/codex/coverage/README.md)

Ulpan offers offline learning games in Hebrew for Android and Google Play Games on PC. Trace Hebrew letters, compare fractions, explore the gates of Jerusalem or solve puzzles based on Torah illustrations.

Filter games by subject or age, or use the Hebrew calendar to find games for the season and the weekly Torah portion. Tap a prompt to hear it read aloud on the device.

[Game guide](guides/games.md) · [Privacy policy in Hebrew](https://doradsoft.github.io/Ulpan/) · [Credits and audio sources](guides/credits.md)

## Build and test

Open [android/](android/) in Android Studio and run the Kotlin and Jetpack Compose app on Android 8.0 or later. From the repository root, run `python tools/dirty_tests.py` to test affected code.

The [development guide](guides/development.md) covers prerequisites, builds, tests and the PC emulator. See [Google Play internal testing](guides/google-play.md) for signing and delivery.

## Contribute

Anyone can [open a pull request](CONTRIBUTING.md#preparing-a-pull-request). CI for external contributors waits for approval.

[Report a bug or content error](https://github.com/doradsoft/Ulpan/issues/new/choose) or [report a security issue privately](SECURITY.md).
