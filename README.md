# Ulpan

[![Android build and tests](https://github.com/doradsoft/Ulpan/actions/workflows/android.yml/badge.svg?branch=main&event=push)](https://github.com/doradsoft/Ulpan/actions/workflows/android.yml?query=branch%3Amain+event%3Apush)
[![Android line coverage](https://raw.githubusercontent.com/doradsoft/Ulpan/refs/heads/codex/coverage/coverage.svg)](https://github.com/doradsoft/Ulpan/blob/codex/coverage/README.md)

[![iOS build and tests](https://github.com/doradsoft/Ulpan/actions/workflows/ios.yml/badge.svg?branch=main&event=push)](https://github.com/doradsoft/Ulpan/actions/workflows/ios.yml)

**אולפן · Ulpan** brings together 140 offline learning games with Hebrew instructions. The native apps run on Android, Google Play Games on PC, iPhone and iPad. Learn English with pictures and conversation, trace a word, build a fraction from cake slices, set the hands of a clock or place the cities of refuge on a map. In Memory, up to four players can take turns on one device.

[Watch 30 seconds of gameplay](https://www.youtube.com/watch?v=J5MiG59QeIs) · [Google Play in Israel](https://play.google.com/store/apps/details?id=com.doradsoft.ulpan&gl=IL&hl=iw)

Android 0.13.0 adds illustrated study units and games on science, electronics, patterns and Hebrew pronunciation. Common spoken instructions start faster on 32-bit ARM tablets.

Choose a subject and age group, or use **מעגל השנה** to find games for the Hebrew date and the weekly Torah portion in Israel. Tap a question to hear it again. Games and Hebrew narration work offline, with no ads or sign-in.

[Game guide](guides/games.md) · [Privacy policy & terms in Hebrew](https://doradsoft.github.io/Ulpan/) · [Credits and audio sources](guides/credits.md)

> Ulpan is intended for general educational enrichment only and does not provide legal, financial, consumer, medical, safety or binding halachic advice. See [the Hebrew privacy policy and terms of use](https://doradsoft.github.io/Ulpan/) for full disclaimers.

## Build and test

Open [android/](android/) in Android Studio and run the Kotlin and Jetpack Compose app on Android 8.0 or later. From the repository root, run `python tools/dirty_tests.py` to test affected code.

For iPhone and iPad, see [iOS builds and TestFlight](guides/ios.md). Both apps implement [spec.md](spec.md).

The [development guide](guides/development.md) covers prerequisites, builds, tests and the PC emulator. See [Google Play internal testing](guides/google-play.md) for signing and delivery.

## Contribute

Anyone can [open a pull request](CONTRIBUTING.md#preparing-a-pull-request). CI for external contributors waits for approval.

[Report a bug or content error](https://github.com/doradsoft/Ulpan/issues/new/choose) or [report a security issue privately](SECURITY.md).
