# Google Play internal testing

The [Hebrew privacy policy](https://doradsoft.github.io/Ulpan/) is also available offline from **מדיניות פרטיות** on the main menu. The website and app use [the same source](../docs/index.html).

After tests, lint and builds pass on `main`, the [Android workflow](../.github/workflows/android.yml) signs one app bundle for all supported architectures and submits it to the internal testing track for `com.doradsoft.ulpan`. Distribution stays in Google Play. The workflow does not change testers or promote releases to production. The first upload (code 5) was made in Play Console.

* Delivery uses the first-parent commit count on `main` as the Play version code. Keep that history intact. Set `versionName` separately in [app/build.gradle.kts](../android/app/build.gradle.kts). Local builds default to code 5.
* Use **Run workflow** on `main` for a retry. The [uploader](../tools/play_internal.py) checks assigned codes, verifies the uploaded hash, and stops on review conflicts. The summary distinguishes a committed edit from a published release. Check Play Console if processing or review is pending.

## Signing and access

* The repository variable `PLAY_WORKLOAD_IDENTITY_PROVIDER` enables deployment. Restrict Google Cloud federation to the repository and owner IDs, the Android workflow on `main`, push and manual runs, and the `google-play-internal` environment. Grant its service account only app information and testing releases for Ulpan.
* Restrict the GitHub environment to `main`. Its variables are `PLAY_SERVICE_ACCOUNT` and `PLAY_UPLOAD_SHA256` (certificate SHA-256 in hex without separators). Its secrets are `PLAY_UPLOAD_KEY_BASE64` (PKCS12, alias `ulpan`) and `PLAY_UPLOAD_PASSWORD`. The [signing script](../tools/sign_aab.sh) checks the certificate before signing and verifies the signed bundle. Google Play holds the app signing key.

## Test the uploader

Run the uploader tests without credentials using `python -m unittest discover -s tools -p 'test_*.py'` from the repository root with Python 3.11 or later.
