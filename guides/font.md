# The Al HaPerek font

Ulpan uses Al HaPerek, the font of [Bible On Site](https://github.com/bible-on-site/bible-on-site), on every platform. The font is developed in the private repository `bible-on-site/al-heperek-font`, and Ulpan bundles the compiled files of its releases without changing them.

| Platform | Files | Where the lettering is defined |
| --- | --- | --- |
| Android and iOS | [res/font](../android/app/src/main/res/font) | `Body` in [Style.kt](../android/app/src/main/java/com/doradsoft/ulpan/Style.kt), `Font.perek` in [Theme.swift](../ios/Ulpan/Theme.swift) |
| Website | [web/src/app/fonts](../web/src/app/fonts) | [fonts.ts](../web/src/app/fonts.ts) |

The font has regular, semibold and bold weights. A heavier weight uses bold. [heperek_font.json](../tools/heperek_font.json) records the installed release and the hash of each file, and the tests fail if a file differs from it.

## New versions

The [Al HaPerek font workflow](../.github/workflows/font.yml) checks every day which release Bible On Site uses. When it is newer than Ulpan's, the workflow checks every font file against the hashes in Bible On Site's manifest and opens a pull request for the apps and the website together.

The font repository is private, so the files come from Bible On Site's public one. A new release therefore reaches Ulpan after it has been reviewed and merged there. This needs no secrets.

The pull request needs two things from a maintainer:

- **Once:** under [Settings › Actions › General](https://github.com/doradsoft/Ulpan/settings/actions), **Allow GitHub Actions to create and approve pull requests** must be on.
- **Each time:** choose **Approve workflows to run** in the pull request to start its checks, then look over the lettering and any license change before merging.

To install a release by hand, run `python tools/heperek_font.py update`.
