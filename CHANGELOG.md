# Changelog

All notable changes to ZenKit Health will be documented in this file.

The format is based on Keep a Changelog.

## [Unreleased]

## [0.1.0] - 2026-12-29

### Added

- Repository scaffold for Android-native ZenKit Health (Kotlin 2.4.21, Compose, Material 3, Room 2.8.5, AGP 9.4.1, Gradle 9.8.2).
- Pure Kotlin domain: `ThemeMode`, `HealthSettings` / `HealthRules` (target 1,000–100,000, height 100–250 cm, weight 30–300 kg), `HealthMetrics` (stride ≈ height × 0.415 m, distance, calories = weight × km × 0.708), `DailySteps`, `StepCounterTracker` (first-reading baseline, same-day delta, reboot reset, day change, clock rollback, invalid-value ignore), and `StepStatistics` (day / week / month summaries and history) with unit tests.
- Data layer: Room `health.db` with `step_days` table, `StepDao`, `HealthDatabase`, `RoomStepRepository` (Mutex-serialized upsert), plus `HealthStore` / `PreferencesHealthStore` with versioned, corruption-tolerant `HealthStateCodec` for settings and sensor anchor; unit tests for codec, preferences store and repository logic.
- Hardware layer: `StepSensor` abstraction and `AndroidStepSensor` wrapping `SensorManager` with `TYPE_STEP_COUNTER`.
- App shell: `HealthApplication`, `AppContainer`, `MainActivity` with `ACTIVITY_RECOGNITION` runtime permission request (Android 10+), foreground/background lifecycle hooks, and system app-settings fallback when permission is denied. Manifest declares no `INTERNET` permission.
- UI layer: ZenKit-style Compose theme (light / dark palettes, gradient background, rounded cards, Canvas-drawn icons), home screen (animated step ring with goal glow, goal presets 6000 / 8000 / 10000 and custom, distance / calorie tiles, sensor status pill and degraded notice for unsupported / permission / start-failure states), stats screen (day / week / month segmented control, summary card, animated bar chart, empty state), history screen (reverse-chronological day cards with badge and mini progress bar, empty state), settings screen (goal, body metrics with preview, theme mode, guide, about and privacy), floating capsule navigation, snackbar one-off messages, haptics and transitions, full Simplified Chinese string resources.
- `HealthViewModel` state machine (sensor status transitions, permission results, start failure and retry, baseline / delta / reboot / day-change handling with persisted anchor restoration, settings validation and persistence, message lifecycle) with 17 unit tests using fake sensor / repository / store.
- ZenKit v2.1 official `health` launcher icon (heart with ECG pulse): adaptive icon layers copied from `zenkit-app-icons-v2` (`ic_launcher_background.png` / `ic_launcher_foreground.png` in `mipmap-xxxhdpi`), density fallbacks (mdpi–xxxhdpi `ic_launcher.png` / `ic_launcher_round.png`) scaled from the 1024px master, and a dark launch-window theme in `values-night`.
- README (features, tech stack, build/test commands, permissions and privacy, open-source research and license boundary, limitations), CHANGELOG, TODO and Apache-2.0 LICENSE.
