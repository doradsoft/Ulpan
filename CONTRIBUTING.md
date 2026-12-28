# Contributing to Ulpan

Anyone can [report a bug or suggest a correction](https://github.com/doradsoft/Ulpan/issues/new/choose) or open a pull request from a fork.

## Reporting an issue

- **Game bugs** — Include the game, difficulty, input method and steps that led to the problem. For calendar filters, include the device date and the selected filters.
- **Learning content** — Quote the exact Hebrew text or identify the picture or spoken word. Include the proposed correction and a source when available.
- **Security** — Use the [private reporting channel](SECURITY.md). Public issues and attachments are visible to everyone. Omit personal details and identifying images of children.

## Sorting issues

Both issue forms apply `triage`. Remove it after review. Choose an area such as `gameplay`, `content` or `audio` from the [label list](https://github.com/doradsoft/Ulpan/labels). Set priority and difficulty independently when you can estimate them.

| Dimension | 1 | 2 | 3 |
| --- | --- | --- | --- |
| Priority | `P1` Address soon | `P2` Schedule as time allows | `P3` Nice to have |
| Difficulty | `D1` Local fix | `D2` Several related changes | `D3` Complex design or implementation |

For example, an incorrect answer that blocks a game may be both `P1` and `D1` if the fix is a single value.

## Preparing a pull request

Open your pull request against `main`. GitHub waits for [maintainer approval](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/approve-runs-from-forks) before running CI for external contributors, including returning contributors. If you push more commits, the new run also needs approval.

1. Follow the [build and test guide](guides/development.md). Include a regression test for a bug when possible.
2. For game changes, try the affected difficulty and input method. Check Hebrew layout and narration offline. Update the [game guide](guides/games.md) if the controls or rules changed.
3. Describe the change and what you tested. Link any related issue and mention any device checks you could not run. Keep local builds, signing files and test reports out of the commit.

Write the README in English as an overview of the whole project, and update it when a platform, subject or guide is added. Put detailed instructions in `guides/`. The apps bundle `docs/` as assets, and the website builds its [privacy page](https://ulpan.games/privacy/) from the same text. GitHub Pages still serves `docs/` at the old address, `https://doradsoft.github.io/Ulpan/`, which forwards to the website.
