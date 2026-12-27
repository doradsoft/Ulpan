# The Al HaPerek font

Ulpan uses Al HaPerek, the font of [Bible On Site](https://github.com/bible-on-site/bible-on-site), on every platform. The font is developed in the private repository `bible-on-site/al-heperek-font`, and Ulpan bundles the compiled files of its releases without changing them.

| Platform | Files | Where the lettering is defined |
| --- | --- | --- |
| Android and iOS | [res/font](../android/app/src/main/res/font) | `Body` in [Style.kt](../android/app/src/main/java/com/doradsoft/ulpan/Style.kt), `Font.perek` in [Theme.swift](../ios/Ulpan/Theme.swift) |
| Website | `web/src/app/fonts` on the `web-platform` branch | `fonts.ts` in `web/src/app` |

The font has regular, semibold and bold weights. A heavier weight uses bold. [heperek_font.json](../tools/heperek_font.json) records the installed release and the hash of each file, and the tests fail if a file differs from it.

## New versions

The [Al HaPerek font workflow](../.github/workflows/font.yml) looks for a newer stable release every day, once for `main` and once for `web-platform`. It checks the archive against its GitHub digest and every file against the release manifest, then opens a pull request on each branch. Compare the lettering and any license change before merging, as in Bible On Site.

The workflow reads the private font repository through the same GitHub App as Bible On Site. It does nothing until these are set under **Settings › Secrets and variables › Actions**:

| Name | Kind | Value |
| --- | --- | --- |
| `FONT_RELEASE_READER_CLIENT_ID` | Variable | The client ID of the font reader app |
| `FONT_RELEASE_READER_PRIVATE_KEY` | Secret | A private key of that app |
| `BOT_PAT` | Secret | A token that may write contents and pull requests in this repository. Pull requests opened with it start the usual checks |

The app stays installed on `bible-on-site/al-heperek-font` alone, with read access to its contents. It does not need to be installed on this repository.

To install a release by hand, sign in to `gh` with an account that can read the font repository and run `python tools/heperek_font.py update`.
