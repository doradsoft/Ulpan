# Native iOS development

Ulpan supports iPhone and iPad on iOS 17 and later. Both apps implement [spec.md](../spec.md). Android 0.11.0 was the baseline for this first translation. The implementation uses SwiftUI with native touch, keyboard, accessibility and audio support.

## Build locally

Use a Mac with Xcode 27.2, the iOS simulator, Git, CocoaPods, XcodeGen, Python 3.10 or later with `tarfile.data_filter` support and Node 22 with npm. From the repository root run

```sh
bash ios/setup.sh
open ios/Ulpan.xcworkspace
```

Select the Ulpan scheme, pick an iPhone or iPad simulator and run the app or its tests. The first setup requires internet access for build dependencies. It copies the shared illustrations, fonts, voice, applause, privacy policy & legal disclaimers (`docs/index.html`) and notices, rasterizes the Android vectors and writes a catalog and lesson data to the ignored Resources directory. Link the hosted [privacy policy and terms of use](https://doradsoft.github.io/Ulpan/) in App Store Connect as well. Run setup again after changing source material. The installed game works offline.

Setup runs [the shared version script](../tools/app_version.py) and passes its display version and build number to XcodeGen. The script needs full Git history. In a shallow clone, run `git fetch --unshallow` before setup. Run setup again after switching commits or changing [VERSION](../VERSION) so simulator builds and archives use the same [product version](../spec.md#product-version) as Android and the website.

Setup verifies the three [Noa runtime](../tools/voice/README.md) archives, combines both simulator architectures and creates an XCFramework with the device library. It fetches the Objective-C bindings and notices from the matching Microsoft release commit and checks the podspec hashes in `ios/tools/onnx.py`.

## Keep a change in sync

1. Write the behavior and how to test it in [spec.md](../spec.md). Update the metadata tables for a catalog change. Each card belongs to a specific subject.
2. Implement and test both versions. Use one source for shared data, such as the Torah examples and syllable boundaries exported by `ios/tools`. Keep reference correctness, right-to-left reading order, physical map directions and accessibility in the acceptance checks.
3. Run `python tools/spec_sync.py`, the [affected Android tests](development.md) and the Ulpan scheme's tests. After committing use `python tools/spec_sync.py --base origin/main` to exercise the pull request check.
4. For a native implementation change that leaves the other app unchanged, explain it on a new line in spec.md starting with `Platform exception (Android) ` or `Platform exception (iOS) `. Include the reason and a verifiable acceptance case. Shared changes still require both platforms.

The checker compares the lesson catalog to Android source and builds the Swift catalog from the Markdown tables. It also checks that both sides of a product change are present. Human review and device tests verify gameplay. Compare launch time, frame pacing, memory and compressed download size on comparable devices and identify regressions over 15%. Compare equivalent store variants. A simulator build includes overhead that a customer download would omit.

## CI and TestFlight

The iOS workflow runs independently of the Android shards. The specification check runs on Linux. GitHub’s [xcode-27 runner](https://github.blog/changelog/2026-10-15-xcode-27-runner-image-generally-available/) uses the same pinned Xcode for the iPhone, iPhone Duo and iPad tests, the unsigned pull request archive and the signed TestFlight archive. When updating `DEVELOPER_DIR`, check the [installed toolchains and simulator runtimes](https://github.com/actions/runner-images/blob/main/images/macos/xcode-27-arm64-Readme.md).

[Apple requires SDK 27 or later from April 2027](https://developer.apple.com/news/?id=k1mtkt1k). Both archive paths run `python3 ios/tools/verify_sdk.py /path/to/Ulpan.app` to check the SDK recorded in the app and preserve the iOS 17.0 minimum. Use the manual screenshot run to prepare the [required iPhone Duo screenshots](https://developer.apple.com/help/app-store-connect/reference/app-information/screenshot-specifications/). Review the images before adding them in App Store Connect.

On main, successful simulator and specification checks allow a signed upload to TestFlight. Include `[skip distribution]` in the squash commit message to run checks without uploading. The upload checks both version fields in the signed archive against the shared script. Rebuilding a commit preserves both numbers, so use a new commit for a build already uploaded to Apple.

Internal testers can receive builds automatically. External distribution uses an invite-only group and a separate beta review in App Store Connect. The branch restriction on the GitHub environment `testflight` protects signing secrets. Apple processing and tester eligibility must be checked separately in App Store Connect. The workflow does not submit builds to the [App Store](https://apps.apple.com/il/app/id6849685047) or publish a binary artifact.

The app sends the anonymous events described in [spec.md](../spec.md#play-counts). The TestFlight job reads the variable `GA_ID` and the secret `GA_SECRET` of the iOS stream from the GitHub environment `testflight`, as on [Google Play](google-play.md#play-counts-and-declarations). In App Store Connect, under App Privacy, declare Usage Data, Product Interaction, for Analytics, not linked to the user and not used for tracking. This matches [PrivacyInfo.xcprivacy](../ios/Ulpan/PrivacyInfo.xcprivacy). [Guideline 1.3](https://developer.apple.com/app-store/review/guidelines/#kids-category) allows outside analytics in the Kids Category only in limited cases, when nothing identifies a child or device. Explain this in the review notes.

For certificate renewal, generate a fresh App Store Connect provisioning profile named **Ulpan AppStore** for **com.doradsoft.ulpan** with the matching Apple Distribution certificate. Replace all three environment secrets together, `IOS_CERTIFICATE_BASE64`, `IOS_CERTIFICATE_PASSWORD` and `IOS_PROVISIONING_PROFILE_BASE64`. Upload credentials use `APP_STORE_CONNECT_API_KEY_BASE64`, `APP_STORE_CONNECT_API_KEY_ID` and `APP_STORE_CONNECT_API_ISSUER_ID`. Keep private material outside the repository. Limit access to the deployment environment and review workflow changes carefully.
