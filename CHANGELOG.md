# Changelog

All notable changes to Health will be documented in this file.

The format is based on Keep a Changelog.

## [Unreleased]

## [0.0.5] - 2027-01-01

### Added

- CI 流水线与覆盖率门禁：`.cnb.yml` 新增 `main.pull_request` 流水线 `pull-request-check`，PR 创建、重新打开或源分支推送时运行 `:app:testDebugUnitTest`、`:app:assembleDebug`、`:app:ktlintCheck`、`:app:koverXmlReportDebug`、`:app:koverVerifyDebug`，不引用密钥、不同步 GitHub；`main.push` 的 `build-and-test` 同步补齐 Kover 报告与门槛校验任务，`sync-to-github` 仍只在 `main.push` 执行。
- Kover 行覆盖率门槛：`app/build.gradle.kts` 为 debug 变体配置验证规则 `minBound(13)`，行覆盖率不得低于 13%（当前基线 17.53%，695 / 3965 行），低于门槛时 `:app:koverVerifyDebug` 失败。

### Changed

- README 新增「CI 与覆盖率」章节，同步更新 `docs/ENGINEERING.md` 的 CI 命令、覆盖率门槛与基线数据（15 个测试类 / 122 项单测）；不改变业务功能，不新增运行时依赖或权限。
- 版本号步进到 `0.0.5`（`VERSION_NAME=0.0.5`，`VERSION_CODE=5`）。

## [0.0.4] - 2027-01-01

### Added

- Configurable home screen step widget: each widget can follow the app's daily target or override it with a validated 1,000–100,000 step target without changing app settings, choose a background (`跟随系统` / `浅色` / `深色`) and a font size (`小` / `标准` / `大`). `WidgetConfig` / `WidgetConfigCodec` / `WidgetConfigStore` persist the configuration per widget ID under `health_widget_prefs` (corrupt records fall back to defaults, `onDeleted` removes the record), and the new `WidgetConfigActivity` + `WidgetConfigScreen` launch from `android:configure` (also reconfigurable via long-press on launchers supporting `widgetFeatures="reconfigurable"`), save, refresh only that widget and return `RESULT_OK`; cancelling keeps the existing/default configuration.
- Widget distance / calorie summary and appearance resources: `WidgetFormatter.summary` reuses `HealthMetrics` / `HealthUnits` to format the current day's estimated distance (metric km or imperial miles) and calories using the app's height, weight and unit settings; `HealthWidgetProvider` renders per-widget configuration with dedicated system / fixed-light / fixed-dark widget layouts (updated 3×2 default sizing and resizable bounds) and applies font sizes via `RemoteViews`; `HealthApp` now refreshes widgets whenever any setting changes (target, body metrics, unit system), in addition to step changes and the 30-minute system period. `KeyValueStore` gained `remove` for per-widget cleanup, and 11 new unit tests cover config codec / store / target resolution / font presets / metric and imperial summaries.

## [0.0.3] - 2026-12-31

### Added

- Weekly catch-up suggestion on the Stats week card: `StepStatistics.compareWeeks` now also returns `remainingSteps`, `remainingDays` (including today, Monday = 7 … Sunday = 1) and `requiredDailySteps` (ceiling of remaining steps divided by remaining days, overflow-safe), and `WeekCompareCard` shows either the remaining steps / days / required daily steps or a goal-reached message; covered by unit tests for weekday boundaries, rounding, reached goals and extreme targets.
- Achievement badges on the Stats screen: `StepStatistics.achievements` aggregates stored records into six `AchievementProgress` milestones (first goal reached, 3-day streak, 7-day streak, 10,000 steps in one day, 100,000 total steps, 30 tracked days) with capped progress, displayed in a new「成就徽章」card with unlocked count and per-badge progress; covered by unit tests for unlock thresholds, future-record filtering, target changes, empty input and extreme values.
- Smart daily target recommendation in Settings: `StepStatistics.recommendTarget` averages steps over tracked days in the last 14 days (at least 3 tracked days required), rounds to the nearest 500 steps and clamps to 1,000–100,000; `SettingsScreen` shows the sample days / average and a one-tap「采用推荐目标」button calling the existing target save path when the recommendation differs from the current target; covered by unit tests for the 14-day window, rounding boundaries, insufficient / duplicate days and clamping.

## [0.0.2] - 2026-12-31

### Added

- Home screen step widget (`widget/HealthWidgetProvider` + `WidgetFormatter` and `res/layout/widget_health_steps.xml`): shows today's steps, completion percentage and a goal progress bar (or 「今日目标已达成」 once reached), styled with dedicated light / dark widget colors; tapping opens `MainActivity` on the Today tab through an `openTodaySignal` passed from the widget intent. Refreshes via `updatePeriodMillis` (30 minutes) and whenever today's steps or the daily target change in-app (`HealthWidgetProvider.requestUpdate`), with no extra dependency or permission; `WidgetFormatter` percent / progress clamping is covered by unit tests.
- Daily goal insights on the Stats screen: `StepStatistics.insights` aggregates stored records into `GoalInsights` (current streak — counted from yesterday when today is not yet reached — best streak, on-target days, tracked days and rounded goal rate) and a new「达标洞察」card renders 当前连续 / 最长连续 / 达标率 with a progress bar and summary. Out-of-range future records are ignored and the target is clamped to at least 1; covered by new unit tests.
- Device / emulator acceptance checklist in `docs/manual-verification.md` covering real step sensor and permission flows, sensor-less fallback, light / dark visuals, reduce-motion and large-font accessibility, splash screen, backup pickers and process recreation.
- BMI reference on the Settings body-metrics card (Chinese adult categories: underweight < 18.5, normal 18.5–23.9, overweight 24.0–27.9, obese ≥ 28.0), computed by `HealthMetrics.bmi` / `bmiCategory` with range-clamped inputs and covered by unit tests.
- Weekly comparison card on the Stats screen when the Week range is selected: current week vs previous week totals, delta percentage (green when up, red when down, muted when flat or no previous data) and progress against the weekly goal (daily target × 7), backed by `StepStatistics.compareWeeks` with unit tests.
- Metric / imperial switch in Settings: `HealthSettings.unitSystem` stored as settings codec v2 while v1 records still decode as metric; height / weight inputs switch to inches / pounds with translated validation errors, distance is shown in miles on Today and History, body preview shows feet and miles, and `HealthUnits` provides the conversion helpers covered by unit tests.
- Local backup export and import: `HealthBackupCodec` defines a plain-text `ZENKIT-HEALTH-BACKUP` v1 format (settings line reusing `HealthStateCodec` plus one row per day); Settings screen buttons open the system file picker (`CreateDocument` / `OpenDocument`) so no storage permission or network is needed; imports validate the whole file before replacing settings and daily records (`RoomStepRepository.replaceAll`) and report exported / imported / invalid messages.
- Reduce-motion support: `rememberReduceMotion` reads the system animator duration scale (refreshed on resume) and `LocalReduceMotion` makes press bounce, staggered list entrance, shimmer placeholders, the sensor status breathing dot and empty-state reveal fall back to static states; regular Compose animations already follow the system scale.
- Backup format v2 now carries the step-counter baseline: `HealthBackupCodec` writes `VERSION=2` plus an optional `ANCHOR=1|epochDay|lastRawSteps` line between `SETTINGS=` and `DAY=` rows (reusing `HealthStateCodec`'s anchor format), strictly validates anchor version, field count, non-negative values and epoch-day range, and still decodes legacy `VERSION=1` backups with a `null` anchor. `HealthViewModel.exportBackup()` exports the live tracker anchor, and a successful import restores it into `HealthStore` and `StepCounterTracker` only after `StepRepository.replaceAll` succeeds; failed imports keep settings, days and baseline untouched, while legacy or anchor-less backups preserve the current baseline. Covered by new codec and ViewModel unit tests.
- Daily goal reached notification: `GoalNotifier` abstraction with an `AndroidGoalNotifier` implementation that creates the app's first notification channel (`health_daily_goal`, default importance) and posts a notification (with a new monochrome vector small icon, title / text strings and a tap action opening `MainActivity`) when today's steps cross the daily target. `HealthViewModel` detects the crossing after a successful `StepRepository.addSteps`, deduplicates per day and target in memory (raising the target allows a new notification, and a successful backup import clears the dedupe state), and swallows notifier failures; an already-reached or failed write never notifies. `POST_NOTIFICATIONS` is declared for Android 13+ and requested once after the user grants step permission, and `AndroidGoalNotifier` skips posting when the permission is missing or notifications are disabled. Covered by new ViewModel unit tests with a fake notifier.
- Splash screen migration to `androidx.core:core-splashscreen` 1.2.0: `Theme.ZenKitHealth.Starting` (`Theme.SplashScreen.IconBackground`) configures the splash background, launcher foreground icon and circular icon background, and `MainActivity.installSplashScreen()` hands over to the regular theme; Android 12+ uses the system SplashScreen API while Android 8–11 get the same branded splash through the library backport, and the obsolete `values-v31/themes.xml` override was removed. `values-night/colors.xml` now also overrides `health_splash_icon_background` (`#B93259`) alongside the dark window background so both day and night cold starts are adapted.

### Fixed

- Cross-day baseline reset no longer over-credits multi-day reboot steps: when the day changes and the cumulative `TYPE_STEP_COUNTER` reading is lower than the persisted anchor (typically a reboot while the app was closed), the tracker now treats the reading only as the new day's baseline (delta 0, `REBOOT_RESET`) instead of dumping the entire raw value — which may span several days since boot — into the new day. Same-day reboot still credits `raw` to today; updated and added tracker unit tests cover consecutive-day and multi-day gaps.
- Step increments are no longer lost or duplicated when persistence is interrupted: `HealthViewModel` now persists the anchor only after `StepRepository.addSteps` succeeds, inside `withContext(NonCancellable)`, and `SharedPreferencesKeyValueStore.putString` uses synchronous `commit()` so the anchor is on disk before the coroutine completes. A failed write keeps the old anchor so the next session recovers the delta once; baseline-only updates (first reading, day change, same-day reboot) are still saved immediately. Covered by a new ViewModel unit test.
- Backup import no longer leaves a half-applied state: settings are replaced only after `RoomStepRepository.replaceAll` succeeds, and a failed write keeps existing settings and days untouched while reporting the invalid-backup message; export / import buttons stay disabled until the initial load finishes.
- Backup decoding now tolerates a leading UTF-8 BOM and rejects negative epoch day values or rows with extra fields as a whole.
- History no longer lists future-dated records (for example those introduced by an imported backup), matching the statistics calculation.
- Expanded JVM unit coverage from 63 to 84 tests across backup / state codecs, preferences store, metrics, step tracker, statistics, UI formatting and UI state mapping (boundaries, malformed input, clamping and defaults).
- Saving body metrics in imperial mode no longer drifts the stored height by one centimetre when the height field was left untouched (for example 200 cm displayed as 79 in used to be written back as 201 cm); unchanged inputs keep the stored metric value, covered by `HealthUnits.heightCmFromInput` / `weightKgFromInput` unit tests.
- Weekly goal calculation clamps extreme daily targets before multiplying by 7 so the goal and progress never overflow to a negative value.
- A persisted sensor anchor with a negative epoch day is now treated as corrupt and rejected, rebuilding the baseline from the next reading.
- Additional unit tests for imperial input parsing, weekly goal overflow clamping and negative anchor epoch days (85 tests in total).
- Backup import rejects day rows whose epoch day is outside the range `LocalDate` can represent (previously such a file was accepted and later crashed the History and Stats screens when formatting dates), and `StepStatistics.summarize` / `compareWeeks` / `history` defensively ignore out-of-range epoch days (86 tests in total).
- `StepDao.replaceAll` runs the clear and bulk insert inside a single `@Transaction`, so a failed import write can no longer leave the daily-steps table empty.

### Changed

- Settings backup description now mentions that the step baseline (`计步基线`) is included in the exported / restored backup, matching the v2 backup format.
- Code-only interface refresh following the ZenKit v2 (ColorOS-style) visual standard, with no change to feature scope:
  - Semantic palettes for light / dark: neutral gray background `#E3E4E6` with pure white cards and dark `#1E1E20` with `#2A2A2D` cards, layered surface tints, hairline borders instead of shadows, plus accent / warning / danger / placeholder tokens; cold-start window background aligned through `values/colors.xml` and `values-night/colors.xml` (the separate night theme override in `values-night/themes.xml` is no longer needed).
  - Shape and type scale: pill, 24dp card, 28dp large, 20dp row, 16dp small and 10dp tile radii; 30sp–11sp typography hierarchy with tabular numerals for step counts and metrics.
- Motion toolkit (`HealthMotion`): shared duration, easing and spring tokens; press-bounce spring feedback on goal chips, buttons, segmented control, notice actions and nav items; light haptics on selection / confirmation; 28ms staggered list entrance; animated tab switching and stats range transitions; shimmer skeleton placeholders on first load, driven by the new `HealthUiState.loaded` flag set on the repository's first emission (covered by one new ViewModel unit test); ring and bar-chart easing aligned to the same tokens.
- Redesigned Today, Stats, History and Settings screens, floating capsule navigation and pill snackbar: restyled cards, goal chips, notice cards, sensor status pill (breathing dot while tracking), metric tiles, info rows and empty states; all interactions, validation rules, copy and data paths are unchanged.

## [0.0.1] - 2026-12-29

### 变更

- 套件统一发布：版本号统一为 `0.0.1`（`VERSION_NAME=0.0.1`，`VERSION_CODE=1`），与 ZenKit 其余 App 对齐。
- 包名 / `applicationId` 未改动，功能与代码逻辑无变更。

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
