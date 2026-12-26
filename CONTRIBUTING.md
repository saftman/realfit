# Contributing to REALFIT

Start with [the roadmap](ROADMAP.md) and [open issues](https://github.com/saftman/realfit/issues). Check whether someone is working on the same change. A short reproduction or test is a useful first contribution.

1. Fork, clone and create a topic branch from main. Set up JDK 17 and Android SDK 36 as described in README.
2. Keep changes focused. Prefer platform APIs and short, bounded radio work. Explain why any new permission or dependency is necessary.
3. Add deterministic tests for parsing and calculations. Use invented fixtures in tests only. Never commit device captures, tokens, location traces, health records or screenshots of private data.
4. For database changes export the new Room schema and supply a migration that preserves existing records.
5. Run `./gradlew assembleDebug testDebugUnitTest lintDebug`. Describe tests, device model and firmware without identifiers. Label any unverified protocol or metric as experimental.
6. Open a pull request linking the issue. Include expected behavior for missing permissions, interruptions and missing measurements.

By submitting, you confirm you have the right to contribute under GPL-3.0-only. Preserve third-party license notices. For private reports follow [SECURITY.md](SECURITY.md).

## Contributor assignment and recognition

Check existing pull requests and issue comments before starting. Comment with your plan and wait for assignment to avoid overlapping work. If you need to step away, leave an update so someone else can help.

Use a closing reference such as `Fixes #16` in the PR description when the change resolves an issue. Use `Related to #16` for partial work. Merged PR authors appear automatically in the [README](README.md#contributors) and [contributor table](CONTRIBUTORS.md). Please leave the generated sections untouched.

First pull requests receive the `first-contribution` label. GitHub may ask a maintainer to start CI on a first-time fork. Keep fixes on the same branch. Maintainers should preserve authorship on squash merges and add agreed co-author trailers where appropriate.

## Level thresholds

Levels track **finished** workout time per discipline in seconds over the last seven local calendar days. They describe adherence to a chosen plan. Start dates determine which sessions count. Older sessions can drop out of the window, reducing the level without deleting history.

In [`level(seconds, minutes)`](app/src/main/java/dev/saftman/realfit/Metrics.kt), thresholds are 0%, 10%, 40% and 100% of the chosen minutes. The overall level is the minimum across all disciplines. This worked example uses a custom 300-minute target.

| Level | Finished seconds | Finished minutes | Next threshold |
| --- | --- | --- | --- |
| 1 | `0–1799` | `0` to under `30` min | `1800` s (`30` min) |
| 2 | `1800–7199` | `30` to under `120` min | `7200` s (`120` min) |
| 3 | `7200–17999` | `120` to under `300` min | `18000` s (`300` min) |
| 4 | `18000+` | `300+` min (max) | none (`fraction = 1f`, `remaining = 0`) |

Worked examples:

- **Partial minutes:** `level(seconds)` computes progress from exact seconds, while the UI displays whole minutes via integer division (`total / 60`). At `900` s (`15` min), it returns `Level(number=1, fraction=0.5f, remaining=900)`. At `1799` s (`29` min `59` s), the UI shows `29 min`, Level 1 stays active with `1` second remaining, and the next second (`1800` s) advances to Level 2.
- **Interrupted workout:** In [`MainActivity.kt`](app/src/main/java/dev/saftman/realfit/MainActivity.kt), `total` only sums sessions where `workout.finished` is `true` for that discipline. An unfinished or interrupted workout does not count toward the total or level.
- **Maximum level:** At `18000` s (`300` min) or higher (for example `90000` s), `level(seconds)` returns `Level(4, 1f, 0)` with no further target.

See the Kotlin unit tests in [`TestMetrics.kt`](app/src/test/java/dev/saftman/realfit/TestMetrics.kt) (`levels`, `personalGoal` and `rollingWindowDropsOldSessionsAcrossDst`).
