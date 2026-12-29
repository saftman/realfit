# REALFIT

[![Android](https://github.com/saftman/realfit/actions/workflows/android.yml/badge.svg)](https://github.com/saftman/realfit/actions/workflows/android.yml)
[![License](https://img.shields.io/badge/license-GPL--3.0--only-86e5cd)](LICENSE)

An offline fitness journal for Android 14 and newer. Track your day, record a session and see how time spent on strength, cardio and focus adds up. No account, ads, subscription, analytics or Internet permission. The current interface is in German.

**Development build · 0.1.0-dev.2** — Physical device acceptance is pending. Do not rely on this build for medical decisions. See [project status](PROJECT_STATUS.md), [hardware checks](docs/HARDWARE.md) and [release gates](ROADMAP.md).

## Inside the app

<p align="center">
  <img src="docs/screenshots/today.png" width="262" alt="Dashboard with three level rings and Focus selected">
  <img src="docs/screenshots/training.png" width="262" alt="Active cardio session with a save button">
</p>

<details>
<summary>Explore profile, goals and device setup</summary>

<p align="center">
  <img src="docs/screenshots/profile.png" width="262" alt="Height, age and optional training days">
  <img src="docs/screenshots/setup.png" width="262" alt="Weekly targets and optional baseline inputs">
  <img src="docs/screenshots/devices.png" width="262" alt="Disconnected heart monitor and experimental S200 controls">
</p>

</details>

Android 16 emulator, dark mode. Captured from a local documentation build with screen capture enabled. No personal data or simulated sensor readings. Distributed builds protect the main screen against capture.

## Try it

Download **REALFIT-debug** from a successful [Android workflow](https://github.com/saftman/realfit/actions/workflows/android.yml), unzip and install the APK on a test phone. GitHub may require sign-in for artifacts. Debug signatures differ between build machines. Android can reject an update from another signer. Uninstalling or clearing storage **erases local history**.

1. Enter your height in centimeters and age in whole years. Optionally select how many days per week you want to train. Continue to your editable plan. You can log a fresh weight, enter a reference speed or set a daily step target. Revisit **Einstellungen** anytime. Open **Heute → Schritte freigeben** to allow step reading. Health Connect must have a step source, such as supported on-device tracking or a connected app.
2. Open **Geräte → BLE-Geräte suchen** with the belt awake. Pick the advertised name. A live reading requires a standard Heart Rate Service. The app retries lost connections until disconnected or the service ends. Use **Brustgurt trennen** when done, including after a workout.
3. Choose **Kraft**, **Cardio** or **Fokus** under **Heute**. Optionally enable precise GPS before starting. Use **Beenden & speichern** to finish. Open **Verlauf** to review daily counts, confirmed weights, workout summaries and available offline traces.
4. For the experimental scale, read [the S200 prerequisites](docs/HARDWARE.md#xiaomi-smart-scale-s200) first. Only the authenticated final record is saved during an active weighing session.

## How readings work

| Signal | Method | Limits |
| --- | --- | --- |
| Steps | One [Health Connect aggregate](https://developer.android.com/health-and-fitness/health-connect/features/steps) per local day across sources. Refresh the last seven days on resume and today every minute while visible. | No direct sensor totals added. A missing aggregate stays blank. Source priority and ingestion latency belong to Health Connect. Time shown is the query time. |
| Heart rate | BLE 0x180D / 0x2A37 notifications, with contact, optional energy and RR flags. Receipt time is local. | Requires compatible firmware. No RR inferred from BPM. Mean is a sample average. |
| HRV | RMSSD from 30–60 consecutive RR values, converted from 1/1024 s. | A heuristic rejects values outside 300–2000 ms and changes over 20%. Missing intervals, contact loss or gaps reset the window. This is a derived metric. |
| Route | Android GPS fixes during an opted-in foreground workout. Local trace, no map tiles. | Distance is estimated. Rejects stale fixes, accuracy worse than 25 m and implausible jumps. Gaps over 30 s are excluded. Indoor drift remains possible. |
| Weight | S200 device timestamp, local receipt time and hundredths of kg. | Experimental. No body composition estimates. No automatic attribution among household members. |

GPS speed is estimated from recorded distance divided by full session duration, including stops. The summary divides total recorded distance by total time across completed sessions with usable distance. A manually entered baseline is shown separately. Manual weigh-ins are labeled and never attributed to the scale.

## Goals that change with your week

Your local profile stores height, age and the date the age was entered. Update your age after your birthday. A reminder appears after one year. No birth date is collected. These fields do not change sensor readings or estimate body composition. The optional training-day goal counts each local day with a completed, positive-duration session once, independently of levels.

Pick Balance, Sixpack, Endurance, Strength or Focus and adjust the example minutes for each discipline. Every completed workout counts on its local start date. Today and the preceding six calendar days count toward levels. Older workouts remain in history. Levels can fall when a workout leaves the window or when you raise your targets.

Each discipline advances at **0%, 10%, 40% and 100%** of its target. The ring shows progress within that level. The overall level is the lowest of the three. Level 4 means all training goals are met. Daily steps are tracked separately. The Sixpack preset describes a training schedule only. The app cannot determine muscle visibility or body composition.

## Build from source

Use JDK 17, Android SDK Platform 36 and Build Tools 35.0.0. Set ANDROID_HOME or configure the SDK in Android Studio. Run from the repository root.

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On Windows use `gradlew.bat`. The first build downloads dependencies. The app runs offline. CI uploads a debug APK and verification reports. No production signing material is required.

## Join development

Start with [first contributions](https://github.com/saftman/realfit/issues?q=is%3Aissue+is%3Aopen+no%3Aassignee+label%3A%22good+first+issue%22), [hardware testing](https://github.com/saftman/realfit/issues?q=is%3Aopen+label%3A%22hardware+test%22) or the [v0.1.0 milestone](https://github.com/saftman/realfit/milestone/1). See [how nightly checks work](docs/NIGHTLY.md).

## Contributors

Thank you to everyone improving REALFIT. See [all contributors and credit rules](CONTRIBUTORS.md).

<!-- contributors:start -->
_Generated automatically from merged pull requests through 2026-12-29. "Issues patched" counts unique issues linked with closing references such as `Fixes #12`._

| Contributor | Merged PRs | Issues patched | Recent merged PRs |
| --- | ---: | ---: | --- |
| <img src="https://avatars.githubusercontent.com/u/162955781?u=6cca8bd5497bc611c63c8eba874ac72f319e40c9&amp;v=4" width="32" height="32" alt=""> <a href="https://github.com/shi1720">@shi1720</a> | 1 | 1<br><sub><a href="https://github.com/saftman/realfit/issues/20">#20</a></sub> | <a href="https://github.com/saftman/realfit/pull/23">#23</a> |
| <img src="https://avatars.githubusercontent.com/u/110221789?u=0113515d2a2ef07da3132ba60bc8a03a9f338481&amp;v=4" width="32" height="32" alt=""> <a href="https://github.com/Song-d-s">@Song-d-s</a> | 1 | 1<br><sub><a href="https://github.com/saftman/realfit/issues/16">#16</a></sub> | <a href="https://github.com/saftman/realfit/pull/18">#18</a> |
<!-- contributors:end -->

## Code map

In [the Kotlin package](app/src/main/java/dev/saftman/realfit), MainActivity, Panels and Charts hold the Compose UI. Sources handles Health Connect and bounded BLE discovery. Recorder owns the foreground session, GPS and heart stream. Ble serializes GATT operations. Scale handles authenticated weighing. Metrics contains signal and level logic. Store defines the local Room journal. [Unit tests](app/src/test/java/dev/saftman/realfit) use synthetic fixtures only.

## Privacy and contributing

Location, sensor labels and measurements stay in the app sandbox. Cloud backup and device transfer exclude the journal. The scale token is entered per session, never written to the database. Debug builds are inspectable by an authorized debugging host. See [security](SECURITY.md), [contributing](CONTRIBUTING.md) and [community rules](CODE_OF_CONDUCT.md).

## License and references

REALFIT is licensed under [GPL-3.0-only](LICENSE). Original interface and implementation. No game assets or reference screenshots are distributed.

- [Scuner's protocol notes](https://github.com/Scuner/xiaomiS200_reversing_connection/blob/64c481d/docs/PROTOCOL.md) informed an independent S200 implementation. No upstream firmware, scripts or keys are bundled.
- [xiaomi-ble discussion #263](https://github.com/Bluetooth-Devices/xiaomi-ble/issues/263) provides device discovery context. [openScale](https://github.com/oliexdev/openScale) (GPL-3.0) and [Open BLE Heart Rate Logger](https://github.com/MellishRat/Open-BLE-Heart-Rate-Logger) (MIT) are related projects. No source was vendored from them.
- [Bouncy Castle](https://www.bouncycastle.org/about/license/) supplies HKDF and AES-CCM. AndroidX and Kotlin use Apache 2.0. [Notices](app/src/main/assets) ship with the APK.
