# REALFIT status

**0.1.0-dev.2 · release pending physical validation**

- Implemented Kotlin/Compose dashboard, Room journal, daily Health Connect aggregates, BLE heart rate and RR processing, experimental S200 client, foreground workouts, GPS and local history with levels and traces.
- Local verification passed with JDK 17 and Android SDK 36. Debug APK assembled and signature verified. Fifteen JVM tests passed. Android Lint reported zero errors and ten dependency version notices.
- Android 16 AOSP x86_64 emulator passed installation, cold launch, step permission request, empty aggregate display, timed Cardio save and history persistence across APK update. The devices screen opened. No live measurements were injected.
- Pending Pixel 9a real steps, GPS accuracy, locked-screen endurance, H6M notifications/reconnect, S200 authentication and final records, traces from actual sensors, battery review and production signing.
- See [hardware plan](docs/HARDWARE.md), [roadmap](ROADMAP.md) and [CI](https://github.com/saftman/realfit/actions). Do not tag v0.1.0 until the acceptance gates pass.
- GitHub Actions verified the previous build and uploaded the APK and reports on run 51986133487. Emulator checks also covered denied location/Bluetooth access, a background timer and foreground service shutdown. Five emulator screenshots are in docs/screenshots.
- Room schema 2 adds an optional local profile, adjustable goal presets, manual weight source and comparison speed. Verified upgrade from schema 1 with test history intact, selection of Sixpack and persistence on cold launch. Level regression uses a sliding seven-day window. GPS averages include stops.
- Room schema 3 adds required height and age with a local entry date, plus optional training days. Verified migration from schema 2 with history and targets retained, validation, decimal comma entry, restart and editing. Three completed disciplines reached overall level 4, raising targets lowered it again.
- Nightly policy covers small documentation edits only. Preview run 51986132917 passed. Actual scheduled merging requires an eligible pull request and has not been demonstrated.
- Contributor recognition uses the StreamKit table format. First PRs receive a label and welcome. The dedicated updater checks linked issues, runs Android CI on generated documentation PRs and excludes its own table updates from the counts.
