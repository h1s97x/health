# ZenKit 健康计步（ZenKit Health）

面向国内使用习惯的 Android 原生计步应用，全简体中文界面，离线本地运行，不申请网络权限，是 ZenKit 中文化工具套件的一员。

当前版本：`0.1.0`（MVP）。

## 功能

- **硬件计步**：读取 `Sensor.TYPE_STEP_COUNTER` 开机累计步数，只在前台监听，离开前台即注销监听以省电
- **归零与跨天处理**：首值只建立基线；同日按差值累加；同日累计值变小判定为设备重启归零，把重启后的原始值计入当天并提示；跨天自动切换基线并提示；系统时间回拨只重建基线、绝不产生负步数；基线持久化到本地偏好，进程重启后同日可继续累加
- **降级提示**：设备没有计步传感器（如无计步传感器的模拟器）时显示「当前设备不支持硬件计步」提示与降级演示模式；未授权、拒绝授权、启动失败分别有不同的提示卡片与操作入口（授予权限 / 打开系统设置 / 重试）
- **今日页**：今日步数大环（进度弧、达标呼吸光晕、步数滚动动画）、达标/剩余步数文案、目标快捷切换（6000 / 8000 / 10000 / 自定义）、预计距离与消耗热量卡片、隐私说明
- **目标设置**：预设 6000 / 8000 / 10000 步，也可自定义 1,000–100,000 步；校验不通过时提示且不保存
- **健康估算**：按身高体重估算步幅、距离与热量
  - 步幅（米）≈ 身高（cm）× 0.415
  - 距离（公里）= 步数 × 步幅 ÷ 1000
  - 热量（千卡）= 体重（kg）× 距离（公里）× 0.708（四舍五入）
  - 默认目标 8000 步、身高 170 cm、体重 65 kg；身高范围 100–250 cm，体重范围 30–300 kg
- **统计页**：按日（近 7 天）/ 周（近 6 个自然周）/ 月（近 6 个自然月）聚合，显示总累计、均值、最高值与 Canvas 自绘柱状图；无数据时显示空状态
- **历史页**：按日期倒序列出有步数的每一天，显示相对日期、步数、达标徽标、迷你进度条、距离热量估算与目标完成度
- **设置页**：每日目标、身高体重（带每万步估算预览）、深浅色模式（跟随系统 / 浅色 / 深色）、计步说明、关于与隐私
- **主题与动效**：浅色 / 深色双调色板与渐变背景，环进度、柱状图、切换胶囊、按压与页面切换动效，触感反馈
- **自定义图标**：所有界面图标使用 Canvas 自绘，不依赖扩展图标库
- **正式应用图标**：接入 ZenKit 应用图标 v2.1 的 `health` 图标（心形 + 心电脉冲），含自适应图标前景 / 背景层与 mdpi–xxxhdpi 各密度兜底图

## 技术栈

- Kotlin 2.4.21，AGP 9.4.1（内置 Kotlin），Gradle 9.8.2，JVM 17
- Jetpack Compose + Material 3，Activity Compose 1.13.0，Lifecycle（ViewModel / `collectAsStateWithLifecycle`）2.10.0
- Room 2.8.5（KSP 2.3.12）保存每日步数；`SharedPreferences` 保存设置与传感器基线
- `minSdk 26`，`compileSdk / targetSdk 36`
- 共享 `com.zenkit:common:0.1.0`（通过 `-PzenkitCommonPath=...` 的 `includeBuild` 接入，本仓库未修改 `zenkit-common`）
- 手动依赖注入（`AppContainer`）+ 纯 JVM 可测的 `HealthViewModel` 状态机

## 工程结构

```
app/src/main/kotlin/com/zenkit/health/
├── AppContainer.kt / HealthApplication.kt / MainActivity.kt
├── domain/      ThemeMode、HealthSettings / HealthRules、HealthMetrics（估算）、DailySteps、
│                StepCounterTracker（归零/跨天状态机）、StepStatistics（日/周/月聚合与历史）
├── data/        HealthStateCodec、HealthStore / PreferencesHealthStore、StepDayEntity、StepDao、
│                HealthDatabase、StepRepository / RoomStepRepository
├── hardware/    StepSensor 接口与 AndroidStepSensor（SensorManager + TYPE_STEP_COUNTER）
└── ui/          HealthApp（底部悬浮胶囊导航）、HealthViewModel、HealthUiState、HealthText（文案与格式化）、HealthMotion
    ├── theme/       HealthTheme（Light / Dark 调色板、圆角、排版）
    ├── components/  HealthIcons（Canvas 自绘图标）、HealthComponents、StepRing、StepBarChart
    └── screen/      HomeScreen、StatsScreen、HistoryScreen、SettingsScreen
app/src/test/java/com/zenkit/health/
├── domain/      StepCounterTrackerTest、HealthMetricsTest、StepStatisticsTest
├── data/        HealthStateCodecTest、PreferencesHealthStoreTest、StepRepositoryTest
└── ui/          HealthViewModelTest（Fake 传感器 / 仓库 / 存储驱动全部状态迁移）
```

本地数据：

- Room 数据库 `health.db`，表 `step_days`（`epochDay` 主键、`steps`、`updatedAt`），一天一行
- `SharedPreferences` 文件 `health_prefs`：`health_settings`（`1|目标|身高|体重|主题`）与 `sensor_anchor`（`1|epochDay|lastRaw`），均带版本号与容错解码

## 构建与测试

需要 JDK 17 与 Android SDK 36，并准备好同级的 `zenkit-common` 仓库。构建统一使用 `GRADLE_USER_HOME=F:/gradle`：

```bash
GRADLE_USER_HOME=F:/gradle ./gradlew :app:testDebugUnitTest -PzenkitCommonPath=F:/code/h1s97x/zenkit-common --offline
GRADLE_USER_HOME=F:/gradle ./gradlew :app:assembleDebug -PzenkitCommonPath=F:/code/h1s97x/zenkit-common --offline
```

Debug APK 输出在 `app/build/outputs/apk/debug/app-debug.apk`。版本号由根目录 `gradle.properties` 的 `VERSION_NAME` / `VERSION_CODE` 管理。

## 权限与隐私

- 仅声明 `android.permission.ACTIVITY_RECOGNITION`（Android 10+ 读取计步传感器所需的「身体活动」运行时权限）
- **不申请 `INTERNET` 权限**，不联网、不上传数据、不集成广告或统计 SDK
- 声明 `android.hardware.sensor.stepcounter`（`required=false`）以兼容无计步传感器的设备
- 步数、目标、身高体重与主题全部保存在本机；卸载应用即清除
- 输出 APK 经 `aapt2 dump permissions` 校验仅含 `ACTIVITY_RECOGNITION`（以及 AndroidX 自动生成的应用内动态接收器权限），不含 `INTERNET`

## 开源调研与许可证边界

动手前调研了现成的开源计步实现，只借鉴思路与公开公式，**未复制任何代码**：

- [Stepsy](https://f-droid.org/packages/com.nedu.stepsy/)（GPL-3.0）：了解基于传感器增量累加、按天归档与跨天重置的总体思路
- [Privacy Friendly Pedometer](https://f-droid.org/packages/org.secuso.privacyfriendlyactivitytracker/)（GPL-3.0）：了解首次读数设为偏移基线的做法、按日单表的数据模型，以及步行热量系数 `0.708`
- [googlesamples/android-BatchStepSensor](https://github.com/googlesamples/android-BatchStepSensor)（Apache-2.0）：Android 官方 `TYPE_STEP_COUNTER` 示例，参考其权限与传感器可用性检查方式

本项目自身代码为原创实现，采用 Apache-2.0；GPL 项目仅作为思路参考，与本项目不存在代码复制或许可证兼容问题。

## 已知限制

详见 [TODO.md](TODO.md)。要点：

- 只在前台监听计步传感器：退到后台期间不采集步数，回到前台后按累计值补齐同日增量；不提供后台常驻计步或前台服务
- 零点前后跨天的步数无法精确拆分，跨天后的第一帧只重建基线
- 距离与热量为估算值，可能有误差，不能替代医疗或运动建议
- 累计原始值按 `Long` 解析后截断到 `Int` 差值，单次增量超过 `Int.MAX_VALUE` 的极端情况会被封顶

## 许可证

本项目采用 [Apache License 2.0](LICENSE)。

Copyright 2026 H1S97X
