# Google Play internal testing

Every push to `main`, including documentation changes, starts the [Android workflow](../.github/workflows/android.yml). When deployment is enabled and the build passes, the workflow signs one app bundle for all supported architectures and submits it to the internal testing track for `com.doradsoft.ulpan`. It leaves the tester list and production track unchanged.

The [Hebrew privacy policy and terms of use](https://doradsoft.github.io/Ulpan/) (including educational-only and regulated-domain disclaimers) are also available offline from **מדיניות פרטיות ותנאי שימוש** on the main menu. The website, store listing link and app use [the same source](../docs/index.html).

## Versions and retries

* Delivery uses the first-parent commit count on `main` as the Play version code. Keep that history intact. Set `versionName` separately in [app/build.gradle.kts](../android/app/build.gradle.kts). Local builds default to code 5, the first upload made in Play Console.
* Use **Run workflow** on `main` for a retry. The [uploader](../tools/play_internal.py) checks assigned codes, verifies the uploaded hash, and stops on review conflicts. The summary distinguishes a committed edit from a published release. Check Play Console if processing or review is pending.

## Signing and access

* The repository variable `PLAY_WORKLOAD_IDENTITY_PROVIDER` enables deployment. Restrict Google Cloud federation to the repository and owner IDs, the Android workflow on `main`, push and manual runs, and the `google-play-internal` environment. Grant its service account only app information and testing releases for Ulpan.
* Restrict the GitHub environment to `main`. Its variables are `PLAY_SERVICE_ACCOUNT` and `PLAY_UPLOAD_SHA256` (certificate SHA-256 in hex without separators). Its secrets are `PLAY_UPLOAD_KEY_BASE64` (PKCS12, alias `ulpan`) and `PLAY_UPLOAD_PASSWORD`. The [signing script](../tools/sign_aab.sh) checks the certificate before signing and verifies the signed bundle. Google Play holds the app signing key.

## Play counts and declarations

The app sends the anonymous events described in [spec.md](../spec.md#play-counts) to Google Analytics. The workflow reads the variable `GA_ID` (the measurement ID of the Android stream) and the secret `GA_SECRET` (a Measurement Protocol API secret of that stream) from the GitHub environment `google-play-internal`. Android, iOS and the website are separate streams of one Google Analytics property, and `source_platform` tells them apart in reports. Without both, the app sends nothing. The secret ships inside the app, so treat it as an abuse limit rather than a credential. If someone sends false events, create a new one in Google Analytics and release a build.

Keep **App content** in Play Console in step with the app.

* **Data safety** Data is collected and encrypted in transit. Under App activity, declare App interactions and Other actions (which covers gameplay), for the purpose Analytics. They are collected, not shared, not ephemeral and required. "Not shared" holds only while **Google products & services** is off under Data sharing settings in the Google Analytics account, so that Google processes the data only for DoradSoft. The device type and Android version are not identifiers and have no data type of their own in the form. There is no account, and a deletion request cannot be matched to a player.
* **Google Analytics** Keep Google signals off, ads personalization disallowed in every region and event data retention at 14 months, as the privacy policy states.
* **Advertising ID** Not used. The app has no `AD_ID` permission, and the Families policy forbids sending it for children.
* **Ads** None. **Target audience** All age groups, following the Families policy.

## Test the uploader

Run the uploader tests without credentials from the repository root with Python 3.11 or later.

```sh
python -m unittest discover -s tools -p 'test_play_internal.py'
```
