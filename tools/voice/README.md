# Noa runtime builds

Ulpan bundles one ONNX Runtime CPU engine per native target. The model, recorded prompts, player, normalization and highlighting live outside these libraries. No network access is needed to play. The XZ files in `native/voice` are build inputs only. The app never stores an archive or decompresses an engine.

## Build inputs

* Android uses Microsoft's 1.23.2 AAR, including its Java classes and JNI bridge. `android/package_voice.py` verifies the upstream AAR and replaces exactly the four engine files. Keep the NNAPI registration symbol required by JNI even though Noa uses the CPU. The ARMv7 workaround in `NoaVoice.kt` must stay enabled. The build uses NDK r28 for ARM and r27d for Intel. Recheck paired synthesis times when changing compilers.
* The iOS installer combines the 1.30.0 device and simulator libraries with Microsoft's matching Objective-C binding. The simulator includes both Intel and Apple silicon. The device deployment target is iOS 17. Keep the two versions independent and their respective notices up to date.
* `noa.config` retains Noa's ONNX operators and CPU graph fusions. Keep the standard ONNX loader, constant folding and runtime optimizations. Noa needs these to unpack its weights.

## Updating the runtime

1. Check the operator list, versions, compiler flags, pinned commits and checksums against the new model or SDK. Use a clean checkout. Run the manual [Build Noa runtimes](../../.github/workflows/voice.yml) workflow on the revision under test.
2. Download the four `android-<abi>` artifacts to `native/voice/android/<abi>` and three `apple-<slice>` artifacts to `native/voice/apple/<slice>`. Verify each archive against the SHA-256 printed by its build job. In each platform directory run `shasum -a 256 */*.xz > SHA256SUMS`. Review the archive changes alongside the build recipe.
3. Run `./gradlew :app:testVoicePackaging bundleRelease` in `android`, then run `bash ios/setup.sh` on macOS and test the normal iOS archive. Keep the Android ABI split behavior and iOS device coverage intact. Compare actual per-device packages with the same source and build configuration. A static library's archive size is not the size downloaded by a user.
4. Run the manual [Compare Noa runtimes](../../.github/workflows/voice-compare.yml) workflow against the proposed archives and review its raw measurements before shipping. Run the device checks below as well.

## Adding a second model

Keep one CPU runtime per target. A recognition model can need older versions of operations already used by Noa, plus operations inside control-flow branches. With Python and ONNX installed, check the bundled models or generate a proposal with additional raw and optimized graphs.

```sh
python tools/voice/operators.py
python tools/voice/operators.py encoder.onnx decoder.onnx optimized/*.onnx --output combined.config
```

The tool reads graphs without loading external weights. It preserves the existing configuration and adds operator names grouped by domain and opset. Review the diff against `noa.config` and both pinned SDKs. Some version ranges share a kernel. A configuration entry alone cannot enable a missing provider, a custom operator or an excluded feature such as `ai.onnx.ml`. Validate every relevant branch against the full runtime on each ABI and rerun Noa comparisons before adopting the new configuration.

## Checking narration

Use Python 3.12+ with `pip install onnx==1.20.1` for the comparison scripts. No ONNX Python dependency is needed to build the app. Each fresh process uses the same inputs and the same thread settings for both libraries. The harness alternates which library runs first.

* `fixtures.py` supplies two Hebrew readings and three English readings. A test-only copy fixes the seeds of the two random operators. Require byte-identical normalized PCM and every frame end per architecture, including the time base for slow replay. Validation fails on invalid samples, inconsistent frame counts, missing results or a mismatched runtime version.
* The second pass uses the unmodified shipping model. Random variation in the audio is expected. Compare time to first speech, peak resident memory and warm synthesis time per second of generated audio. Repeat a noisy result alongside a control using the same engine twice. Investigate any reproducible regression before merging.
* The native Linux jobs load the actual Android libraries with the corresponding Android 14 Bionic runtime on matching CPUs. A host without AArch32 support cannot measure native ARMv7 speed. Do not count instruction translation as a native speed measurement.
* `bash tools/voice/apple_compare.sh /absolute/path/to/fresh-folder ios-arm64 sim-arm64` links both iOS device binaries and runs both simulator engines. Use `sim-x86_64` on an Intel Mac with a compatible iOS simulator. Linking a device binary does not measure an iPhone's speed.

For Android hardware use JDK 21, Android SDK 36, build tools 36.0.0, NDK 27.3.13750724, `ANDROID_HOME` and `adb` on PATH. Use a fresh output path per run.

```sh
python tools/voice/android_compare.py SERIAL arm64-v8a /path/to/onnxruntime-android-1.23.2.aar /path/to/output
```

The probe uses a separate temporary test package, refuses to replace an existing installation and removes its own package at the end. Set the ABI to one reported by `adb -s SERIAL shell getprop ro.product.cpu.abilist`. Normal debug builds use the reduced engine. For a comparison build, `-PstockVoiceRuntime=true` selects the original dependency in debug and benchmark variants only.

Check the player in the actual apps too. Replay Hebrew and English prompts, follow word highlighting, slow playback and interrupted readings, and exercise the offline fallback. The native comparison measures synthesis and checks sample positions. It does not measure speaker latency.
