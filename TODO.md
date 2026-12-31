# TODO

## MVP 完成情况

- [x] 领域模型、计步归零 / 跨天状态机、统计聚合与健康估算（含单测）
- [x] Room 每日步数存储、偏好设置与基线编解码（含单测）
- [x] `TYPE_STEP_COUNTER` 传感器封装与运行时权限、降级提示
- [x] 今日 / 统计 / 历史 / 设置四页界面、浅色深色主题与动效（含 ViewModel 单测）
- [x] 界面按 ZenKit v2（ColorOS 风格）标准升级：语义色板与冷启动窗口底色、圆角 / 字号层级、按压回弹与错峰入场动效、四页与导航 / 骨架屏视觉重做（纯代码，不改功能边界）
- [x] 接入 ZenKit 应用图标 v2.1 `health` 正式图标（自适应图标 + 各密度兜底图 + 深色启动窗口主题）
- [x] 单元测试（44 个）与 debug 构建验证，`aapt2` 校验包名、中文应用名、正式图标与权限（无 INTERNET）
- [x] 补齐纯代码功能缺口：体重 BMI 参考、每周对比上周与周目标进度、公制 / 英制单位切换、本地备份导出 / 导入（系统文件选择器，离线）、减弱动画无障碍适配、Android 12+ 系统启动页
- [x] 启动页接入 `androidx.core:core-splashscreen`：Android 12+ 系统启动页 + Android 8–11 兼容启动页，图标、背景与深浅色适配（纯代码，需真机验收，见 [docs/manual-verification.md](docs/manual-verification.md) 第 5 节）
- [x] 备份与恢复包含计步基线：备份格式升级到 v2，新增可选 `ANCHOR=1|epochDay|lastRawSteps` 行，兼容读取 v1 旧备份；导入成功后恢复基线，写库失败时设置、步数与基线均保持不变（纯代码，需真机验收，见 [docs/manual-verification.md](docs/manual-verification.md) 第 6 节）
- [x] 每日目标达成通知：新增 `GoalNotifier` / `AndroidGoalNotifier`（应用首个通知渠道 `health_daily_goal`、单色小图标、点击打开今日页），ViewModel 在 `addSteps` 成功后检测步数跨过目标并按「日期 + 目标」去重提醒，调高目标再次达成可重新提醒，备份导入后清空去重；声明 `POST_NOTIFICATIONS` 并在授予计步权限后于 Android 13+ 顺带请求（纯代码，需真机验收，见 [docs/manual-verification.md](docs/manual-verification.md) 第 8 节）
- [x] 计步连续性修复：跨天且累计值变小（可能跨越多天重启）只重建基线、不再把多日累计值整笔记入新一天；计步基线改为在 `addSteps` 写库成功后于 `NonCancellable` 中同步 `commit()` 落盘，写库失败保留旧基线由下次会话补记一次（含追踪器与 ViewModel 单测）
- [x] 桌面步数小组件：「今日步数」AppWidget（今日步数、完成百分比、目标进度条、达标文案），点击打开今日页，系统 30 分钟周期刷新 + 应用内步数 / 目标变化主动刷新，无新增依赖与权限（含格式器单测，需真机桌面验收，见 [docs/manual-verification.md](docs/manual-verification.md) 第 9 节）
- [x] 小组件配置与摘要升级：每个小组件可通过配置页（添加时启动，支持长按重新配置）单独设置目标（跟随应用 / 6,000·8,000·10,000 预设 / 1,000–100,000 自定义，自定义不改应用目标）、背景（跟随系统 / 浅色 / 深色）与字号（小 / 标准 / 大）；小组件新增距离 / 热量摘要行，复用步幅热量公式与单位制；按小组件 ID 持久化配置并在删除时清理，应用内任何设置变化（目标、身高体重、单位制）或配置保存后定向刷新；无新增依赖与权限（新增 11 个配置编解码 / 存储 / 目标解析 / 字号 / 摘要单测，需真机桌面验收，见 [docs/manual-verification.md](docs/manual-verification.md) 第 9 节）
- [x] 连续达标洞察：统计页新增「达标洞察」卡片，基于已存记录聚合当前连续达标天数、历史最长连续、达标率与达标 / 记录天数（含边界单测，需真机 / 有数据界面验收，见 [docs/manual-verification.md](docs/manual-verification.md) 第 3、9 节）
- [x] 补齐小缺口：设置页备份说明文案补充「计步基线」，与 v2 备份格式一致
- [x] 周追赶建议：统计页周对比卡片新增距本周目标剩余步数、含今天的剩余天数与每天至少还需走的步数（向上取整），已达成时显示达成提示（含边界与极端值单测，需真机 / 有数据界面验收，见 [docs/manual-verification.md](docs/manual-verification.md) 第 3 节）
- [x] 成就徽章：统计页新增「成就徽章」卡片，基于已存记录与当前目标聚合首次达标、连续 3 / 7 天、单日万步、累计十万步与坚持 30 天 6 个里程碑的解锁状态与进度（含目标变化与极端值单测，需真机 / 有数据界面验收，见 [docs/manual-verification.md](docs/manual-verification.md) 第 3 节）
- [x] 每日目标智能推荐：设置页按最近 14 天至少 3 个记录日的日均步数推算目标（四舍五入到 500 步、限制 1,000–100,000 步），与当前目标不同时可一键采用（含窗口、取整、去重与钳制单测，需真机 / 有数据界面验收，见 [docs/manual-verification.md](docs/manual-verification.md) 第 3 节）
- [ ] 模拟器无计步传感器降级界面实测（步骤见 [docs/manual-verification.md](docs/manual-verification.md) 第 2 节）
- [ ] 有计步传感器真机上的实时计步、开机归零、跨天与权限流程实测（步骤见 [docs/manual-verification.md](docs/manual-verification.md) 第 1 节）

## 已知限制与降级项

- 只在应用处于前台时监听 `TYPE_STEP_COUNTER`：退到后台会注销监听以省电，回到前台后由累计值差值补齐同日增量；不提供后台常驻计步、前台服务或通知栏常驻。
- 零点前后跨天的步数无法从开机累计值中精确拆分：跨天后的第一帧只把当前累计值作为新一天基线，不记入前一天或新一天；跨天时若累计值反而变小（通常意味着期间重启过），因无法判断重启是在零点前还是后，同样只重建基线、不补记步数，避免把重启后跨多天的累计值夸大计入当天。
- 同日累计值变小判定为设备重启归零，把当前原始值计入当天；如果厂商 ROM 在未重启时重置了累计值，会被误判为一次重启（同样把当前值计入当天，不会产生负步数）。
- 系统日期被手动往回调时按新日期重建基线，这一天此前的记录保持不变，之后的步数记到新日期。
- 累计原始值先转 `Long`，单次增量截断在 `Int` 范围内（`0..Int.MAX_VALUE`），极端情况下单日步数封顶于 `Int.MAX_VALUE`。
- 距离与热量为估算值：步幅 ≈ 身高 × 0.415 米，热量 = 体重 × 公里 × 0.708，未考虑步频、坡度与个体差异，仅供参考，不能替代医疗或运动建议。
- 默认公制（公里 / 千卡 / cm / kg），可在设置切换为英制（英里 / 千卡 / 英寸 / 磅）；数据内部始终按公制保存，切换只影响展示与输入，换算按四舍五入取整。
- 启动页由 `androidx.core:core-splashscreen` 1.2.0 统一处理：Android 12+ 使用系统 SplashScreen，Android 8–11 由库回填兼容启动页（`Theme.SplashScreen.IconBackground`，静态图标 + 圆形底色）；`values/themes.xml` 的 `Theme.ZenKitHealth.Starting` 配置启动背景 `@color/health_window_background`、图标 `@mipmap/ic_launcher_foreground` 与图标底色 `@color/health_splash_icon_background`，其中背景与图标底色在 `values-night/colors.xml` 均有深色值，原 `values-v31/themes.xml` 已移除，避免与库主题重复定义。冷启动深浅色跟随系统，应用内手动主题设置进入主界面后生效；启动页图标选择、12+ 与 8–11 的缩放 / 裁切观感尚未真机验收。
- 减弱动画通过系统「动画时长比例 = 0」（无障碍移除动画 / 开发者选项）触发，自绘动效退化为静态；其余 Compose 动画由系统自动跟随该比例。该适配只经 JVM 单测与代码审查覆盖，未在真机 / 模拟器上做视觉验收；更大字号（字体缩放）下的布局检查同样需要真机 / 模拟器，尚未进行。
- 本地备份为纯文本格式（`ZENKIT-HEALTH-BACKUP` v2：`SETTINGS=...` 一行 + 可选 `ANCHOR=1|epochDay|lastRawSteps` 基线行 + 每天一行 `DAY=epochDay,steps,updatedAt`），导入时整体校验、任一行不合法即拒绝且不改动现有数据；仍兼容读取 v1 旧备份（无 `ANCHOR` 行，导入时保留当前基线）。计步基线是设备开机累计原始值，与硬件相关：同设备同日导入后按基线差值继续累计；跨天导入会在下一次读数按跨天规则重建基线；换机当天导入时若新设备累计值大于旧基线会被当作同日增量、小于旧基线则按重启重置处理，历史每日步数记录不受影响，但当天基线需真机验证。备份文件通过系统文件选择器保存或读取，未在真机上验证不同文件提供器的兼容性。
- 目标达成通知只在前台计步过程中、步数实际跨过目标时发送：应用退到后台不采集步数，后台期间达成目标要等回到前台补齐增量后才提醒；通知权限（Android 13+ `POST_NOTIFICATIONS`）未授予或系统关闭通知渠道时不发送，仅影响通知、不影响计步；去重集合保存在 ViewModel 内存中（同一天同一目标只提醒一次），进程重启后因已存步数不低于目标不会再跨过、不会重复提醒，调高目标后再次达成会按新目标重新提醒；导入备份后清空去重集合。应用此前没有任何通知渠道，本轮新建了首个渠道 `health_daily_goal`（默认重要级别），通知栏实际展示、渠道设置与权限弹窗均未经真机验收。
- 桌面小组件由系统按 `updatePeriodMillis`（约 30 分钟，部分厂商桌面可能更慢）周期刷新，应用内步数 / 目标 / 身高体重 / 单位制变化时主动请求刷新；应用退到后台不新增步数，小组件展示最后一次入库的数据。小组件配置（目标 / 背景 / 字号）按小组件 ID 保存在本机 `health_widget_prefs`，不随本地备份导出或导入，删除小组件时清理；自定义目标只覆盖该小组件的进度与达标文案，不修改应用每日目标。「跟随系统」背景随系统深浅色变化，固定浅色 / 深色布局不随系统变化；默认约 3×2 格，可长按调整大小，最小 140×100dp（大字号在最小尺寸下可能截断说明文字）。未在真机桌面实测添加、配置页保存 / 取消、重新配置、刷新、点击跳转、外观与字号切换及尺寸调整。
- 「达标洞察」只统计已存记录（步数 > 0 且日期不晚于今天），今天未达标时当前连续从昨天起算；跨天基线重建当天若未产生步数则不算记录天数。仅由 JVM 单测覆盖聚合逻辑，带数据的实际界面展示未上机验收。
- 成就徽章基于已存记录与当前每日目标计算：首次达标、连续 3 / 7 天会随当前目标变化（调高目标后可能回到未解锁），单日万步、累计十万步与坚持 30 天与目标无关；异常日期（超出 `LocalDate` 范围）与未来日期记录不计入。仅由 JVM 单测覆盖聚合逻辑，带数据的实际界面展示未上机验收。
- 目标推荐只参考最近 14 天（含今天）内有步数的记录日，同一日期去重后不足 3 天不给出推荐；日均步数四舍五入到 500 步的倍数并限制在 1,000–100,000 步，推荐值与当前目标相同或首次加载未完成时不展示；仅基于步数记录，不构成运动或健康建议；未上机验收。
- 周追赶建议中剩余天数含今天（周一 7 天、周日 1 天），每天所需步数向上取整；极端大目标下周目标先按 7 的倍数上限截断、每日所需步数封顶于 `Int.MAX_VALUE`，不会溢出为负数；未上机验收。
- 模拟器（`sdk_gphone64_x86_64` API 36）经 `adb shell pm list features` 确认没有 `android.hardware.sensor.stepcounter` 特性，无法在模拟器上产生真实计步数据；无传感器时进入降级演示模式，步数保持为 0。
- 本次未能在模拟器上实测界面：共享模拟器 `emulator-5554` 的锁（`F:/code/h1s97x/.locks/emulator`）自 00:23 起被其他 ZenKit 应用的验证任务持续占用（期间前台在 `com.zenkit.video` → `com.zenkit.keyboard` → `com.zenkit.manager` 间切换），到 01:25 仍未释放；按锁协议未绕过占用，也未新建 AVD。降级提示页、四页界面、主题切换与输入校验的界面表现仅经编译与 JVM 单测覆盖，需在空闲模拟器或真机上补验。
- 统计与历史的有数据界面（柱状图、历史列表、达标徽标）无法由无传感器模拟器自然产生，也未做本地数据注入验证；真机实时计步与传感器事件路径仅由 JVM 单测与代码审查覆盖，尚未在带计步传感器的真机上实测。
- 本次 ColorOS 风格视觉升级只做了 JVM 单元测试与 `assembleDebug` 构建；按要求全程未启动模拟器 / AVD、未做上机实测，深浅色观感、按压回弹 / 错峰入场、首次加载骨架屏与页面过渡的视觉效果尚未经真机或模拟器验收，留待统一安排。

## 模拟器核验记录

- 桌面小组件配置与摘要轮次：小组件新增按实例配置目标（跟随应用 / 6,000·8,000·10,000 预设 / 1,000–100,000 自定义）、背景（跟随系统 / 浅色 / 深色）与字号（小 / 标准 / 大）的配置页，新增距离 / 热量摘要与固定浅色 / 深色布局；配置按小组件 ID 保存在 `health_widget_prefs` 并在删除时清理，应用内设置变化与配置保存后刷新。`:app:testDebugUnitTest` 122 个单测全部通过（新增 11 个：默认配置与编码、配置往返、目标边界、损坏 / 越界 / 版本不符回退、按 ID 持久化与删除、损坏回退、目标解析与跟随应用、字号档位递增、公制摘要、英制摘要、负步数归零），`:app:assembleDebug` 构建成功（版本号在本轮修正为 0.0.4 后重建，APK 11,301,035 字节，`aapt2 dump badging` 核对 versionName=0.0.4、versionCode=4，合并清单确认 `WidgetConfigActivity` 的 `APPWIDGET_CONFIGURE` 与 `HealthWidgetProvider` 注册），`:app:ktlintCheck` 0 项告警（构建日志 0 条编译器警告），`aapt2 dump permissions` 仍为 `ACTIVITY_RECOGNITION` 与 `POST_NOTIFICATIONS`（无 `INTERNET`，无新增权限 / 依赖）；按要求未启动模拟器 / AVD，配置页、小组件目标 / 背景 / 字号切换、距离热量摘要、刷新与点击跳转均未上机实测，未运行 `gradlew --stop`；构建槽位在构建结束后已释放。
- 周追赶建议 + 成就徽章 + 目标推荐轮次：统计页周对比新增剩余步数 / 剩余天数（含今天）/ 每天所需步数建议，统计页新增 6 个成就徽章卡片，设置页新增按最近 14 天至少 3 个记录日日均步数推算一键采用的推荐目标。`:app:testDebugUnitTest` 111 个单测全部通过（新增 6 个：周追赶建议含今天与向上取整、周追赶极端目标不溢出、成就徽章解锁与进度上限、成就空数据 / 目标变化 / 极端值、目标推荐窗口与四舍五入、目标推荐最少记录日与上下限钳制），`:app:assembleDebug` 构建成功（版本号在本轮末单独提交升至 0.0.3 后重建，APK 11,272,465 字节，`aapt2 dump badging` 核对 versionName=0.0.3、versionCode=3），`:app:ktlintCheck` 0 项告警（构建日志 0 条编译器警告），`aapt2 dump permissions` 仍为 `ACTIVITY_RECOGNITION` 与 `POST_NOTIFICATIONS`（无 `INTERNET`）；按要求未启动模拟器 / AVD，周追赶建议、成就徽章、目标推荐的界面展示与点击交互均未上机实测，未运行 `gradlew --stop`；两轮构建均成功获取并释放构建槽位 `build-slot-2`。
- 计步连续性 + 桌面小组件 + 达标洞察轮次：跨天累计值回退改为只重建基线（不补记多日重启步数），计步基线改为写库成功后于 `NonCancellable` 中同步 `commit()` 落盘；新增「今日步数」桌面小组件与统计页「达标洞察」卡片，设置页备份说明补充「计步基线」。`:app:testDebugUnitTest` 105 个单测全部通过（新增 6 个：跨天回退仅重建基线、多日间隔不把累计值整笔记入今天、写库失败保留旧基线由下次会话补记一次、达标洞察聚合、达标洞察边界与空输入、小组件进度百分比与溢出截断；另改写 1 个跨天回退断言），`:app:assembleDebug` 构建成功（版本号在本轮末单独提交升至 0.0.2 后重建，APK 11,247,477 字节，`aapt2 dump badging` 核对 versionName=0.0.2、versionCode=2），`:app:ktlintCheck` 0 项告警，`aapt2 dump permissions` 仍为 `ACTIVITY_RECOGNITION` 与 `POST_NOTIFICATIONS`（无 `INTERNET`）；按要求未启动模拟器 / AVD，桌面小组件添加 / 周期刷新 / 点击跳转、达标洞察与小组件视觉、真机写库中断与跨天重启组合均未上机实测，未运行 `gradlew --stop`。
- 目标达成通知轮次：新增 `GoalNotifier` / `AndroidGoalNotifier` 与首个通知渠道 `health_daily_goal`，ViewModel 检测跨目标并去重，声明 `POST_NOTIFICATIONS` 并在 Android 13+ 授予计步权限后顺带请求。`:app:testDebugUnitTest` 99 个单测全部通过（新增 3 个：跨过目标仅提醒一次且低于目标不提醒、调高目标后再次跨过新目标再提醒一次、已高于目标或写库失败不提醒），`:app:assembleDebug` 构建成功（APK 11,857,853 字节），`:app:ktlintCheck` 0 项告警，`aapt2 dump permissions` 确认权限为 `ACTIVITY_RECOGNITION` 与 `POST_NOTIFICATIONS`（无 `INTERNET`）；按要求未启动模拟器 / AVD，通知栏展示、渠道设置、权限弹窗与 Android 版本差异均未上机实测，未运行 `gradlew --stop`。统计页周 / 月汇总与柱状图及每日目标设置持久化此前已实现并有单测覆盖，本轮未改动。
- 启动页 + 备份基线轮次：启动页接入 `androidx.core:core-splashscreen` 1.2.0（`Theme.ZenKitHealth.Starting`、`MainActivity.installSplashScreen()`、深色图标底色、移除 `values-v31/themes.xml`）；备份格式升级到 v2 并新增 `ANCHOR=` 计步基线行，导出带当前基线、导入写库成功后恢复基线、兼容 v1 旧备份并保留当前基线。`:app:testDebugUnitTest` 96 个单测全部通过（新增 4 个：备份 v2 无基线 / 带基线解码、导出无基线省略 `ANCHOR` 行、v1 旧备份导入保留基线；并扩展导出 / 导入 / 失败回滚用例覆盖基线），`:app:assembleDebug` 构建成功（APK 11,317,209 字节），`:app:ktlintCheck` 0 项告警；按要求未启动模拟器 / AVD，启动页视觉与备份基线真机路径均未上机实测，未运行 `gradlew --stop`。

- 00:23–01:25 期间多次轮询 `F:/code/h1s97x/polish-shots/lock.sh emu-acquire`（含每 5 秒、每 1 秒与每 0.1 秒轮询，累计约 1 小时），锁始终被占用（owner 记录为 `manager-verify-78eef617` 等），未获得锁，因此未安装 APK、未截图、未做界面实测；`adb install` 与 `am start` 均未执行，避免干扰其他任务。
- 仅做了只读探测：`adb devices` 显示 `emulator-5554 device`；`getprop ro.build.version.sdk` 为 36，型号 `sdk_gphone64_x86_64`；`pm list features` 无 `android.hardware.sensor.stepcounter`，预期进入「当前设备不支持硬件计步」降级演示模式。
- 静态与 JVM 侧已验证：`aapt2 dump badging` 包名 `com.zenkit.health`、versionName `0.1.0`、应用名「健康计步」、图标指向 `mipmap-anydpi-v26/ic_launcher.xml`；`aapt2 dump permissions` 仅 `ACTIVITY_RECOGNITION` 与 AndroidX 自动生成的应用内动态接收器权限，无 `INTERNET`；当次 `testDebugUnitTest` 43 个单测全部通过。
- ColorOS 风格视觉升级轮次：`testDebugUnitTest` 44 个单测全部通过（新增 `HealthUiState.loaded` 用例 1 个），`:app:assembleDebug` 构建成功；按本轮要求未启动模拟器 / AVD，未安装 APK、未截图、未做界面实测。
- 夜间健壮性自驱第三轮：修复三处数据健壮性问题：备份导入接受超出 `LocalDate` 范围的 epochDay 后会在历史 / 统计页格式化日期时崩溃（现备份解码整体拒绝，聚合与历史列表也统一过滤异常日期）、`StepDao.replaceAll` 清空与批量写入不在同一事务（改为 `@Transaction` 原子替换，写库失败保留原数据）；`testDebugUnitTest` 86 个单测全部通过，`:app:assembleDebug` 构建成功（APK 11,616,157 字节）；未启动模拟器 / AVD，未运行 `gradlew --stop`。
- 夜间健壮性自驱第二轮：修复设置页英制下保存体重时未改动身高被四舍五入成 1 cm 漂移（如 200 cm 显示 79 in 回写为 201 cm，新增 `HealthUnits.heightCmFromInput` / `weightKgFromInput`）、周目标计算在极端每日目标下乘 7 溢出为负、计步基线记录接受负 epochDay 三处问题；`testDebugUnitTest` 85 个单测全部通过，`:app:assembleDebug` 构建成功（APK 11,616,157 字节）；未启动模拟器 / AVD，未运行 `gradlew --stop`。
- 夜间健壮性与测试覆盖轮次：`testDebugUnitTest` 84 个单测全部通过（新增 21 个，覆盖格式换算、UI 状态映射、计步边界、备份 / 状态编解码、偏好持久化、统计边界与 ViewModel 导入失败回滚），`:app:assembleDebug` 构建成功（APK 11,616,157 字节）；新增测试揭示并修复 4 处健壮性问题：备份写库失败时不再提前改设置（且首次加载完成前禁用导出 / 导入按钮）、备份解码容忍 UTF-8 BOM 并拒绝负日期与多列行、历史页过滤未来日期。文档 `docs/manual-verification.md` 整理全部上机验收步骤。按要求未启动模拟器 / AVD、未运行 `gradlew --stop`。
- TODO 纯代码缺口补齐轮次：`testDebugUnitTest` 63 个单测全部通过（新增 BMI、周对比、单位制、备份编解码 / 仓库 / ViewModel、减弱动画等 19 个用例），`:app:assembleDebug` 构建成功（APK 约 11.6 MB）；`aapt2` 校验包名 `com.zenkit.health`、versionName `0.0.1`、中文应用名、权限仅 `ACTIVITY_RECOGNITION`（无 `INTERNET`），`values-v31` 主题含 `windowSplashScreenBackground` / `AnimatedIcon` / `IconBackgroundColor` 三项系统启动页属性。首次构建暴露并修复：基线编解码误用设置的新版本号导致旧基线无法读取、备份测试误把 v1 设置当无效输入。按要求未启动模拟器 / AVD，界面、备份文件选择器、启动页与减弱动画均未做上机实测。

## 上机验收

需要真机 / 模拟器确认的验收项已整理为逐条勾选清单：[docs/manual-verification.md](docs/manual-verification.md)（真机计步与权限、无传感器降级、浅深色视觉、减弱动画与大字号无障碍、启动页、备份与文件选择器、配置变化与进程重建、记录模板）。

本轮新增需真机验证的项：

- 周追赶建议、成就徽章与目标推荐（见验收清单第 3 节）：周视图对比卡片在真实数据下核对剩余步数、剩余天数（含今天）与每天所需步数，达标后切换为达成提示；「成就徽章」卡片 6 个徽章的解锁状态与进度与历史逐日核对一致，调整每日目标后首次达标 / 连续徽章随之重算；设置页目标推荐在至少 3 天记录时展示，点击「采用推荐目标」后目标、今日进度、小组件与通知阈值同步更新，不足 3 天或与当前目标相同时不展示。
- 计步连续性（见验收清单第 1 节补充项）：走动后立刻划掉 / 杀掉进程再打开，增量不丢不重；跨天 + 重启组合下首次打开只重建基线，不把多日累计值记入今天、无负数。
- 桌面小组件与达标洞察（见验收清单第 9 节，洞察另见第 3 节）：能添加「今日步数」小组件，步数 / 目标变化后刷新，点击打开今日页，深浅色正常，未放置时不影响使用；统计页「达标洞察」的当前连续、最长连续与达标率与历史记录逐日核对一致。
- 小组件配置与距离热量摘要（见验收清单第 9 节）：添加时弹出配置页，可设置跟随应用 / 预设 / 自定义目标、背景（跟随系统 / 浅色 / 深色）与字号（小 / 标准 / 大），保存后小组件按配置显示目标、百分比、进度条与距离 / 热量摘要；自定义目标不改变应用每日目标，跟随应用的小组件随应用目标变化刷新；修改身高体重或切换公制 / 英制后摘要同步更新；长按可重新配置并回显原值，取消保留原配置，删除后配置清理。
- 启动页（见验收清单第 5 节）：Android 12+ 与 Android 8–11 冷启动各验证一次，检查品牌图标居中无裁切、浅色 / 深色下启动背景与图标底色分别切换为 `#E3E4E6` / `#1E1E20` 与 `#DB3C67` / `#B93259`、无白闪；同时确认应用内手动深色但系统浅色时冷启动按系统浅色展示（已知限制）。
- 备份基线（见验收清单第 6 节）：真机产生基线后导出备份，确认包含 `VERSION=2` 与 `ANCHOR=1|epochDay|lastRawSteps`；同设备同日导入后继续走动按基线差值累计；无基线的 v1 旧备份导入保留当前基线；有条件时验证换机 / 重启后的基线表现并记录。
- 每日目标达成通知（见验收清单第 8 节）：Android 13+ 授权计步后弹通知权限请求，允许 / 拒绝两条路径都不影响计步；前台走动跨过目标收到一次「今日目标已达成」通知（含当前步数与目标步数），点击打开今日页；同日继续走动不重复；调高目标后再次跨过新目标再提醒一次；系统设置中可见并单独关闭「每日步数目标」通知渠道；Android 13 以下直接收通知不弹权限框。同时确认统计页周 / 月汇总与柱状图在真机真实数据下正常（原有功能，见第 3 节）。

## 工程化与 CI

- [x] CNB 流水线补齐：`main.push` 的 `build-and-test` 与新增的 `main.pull_request` 的 `pull-request-check` 均运行 `:app:testDebugUnitTest`、`:app:assembleDebug`、`:app:ktlintCheck`、`:app:koverXmlReportDebug`、`:app:koverVerifyDebug`；PR 作业不引用密钥、不同步 GitHub，`sync-to-github` 仍只在 `main.push` 执行。
- [x] Kover 行覆盖率门槛：`app/build.gradle.kts` 为 debug 变体配置 `minBound(13)`（基线 17.53%，695 / 3965 行，留约 4.5 个百分点余量），`:app:koverVerifyDebug` 纳入 CI。
- [x] README 新增「CI 与覆盖率」章节，`docs/ENGINEERING.md` 同步 CI 命令、覆盖率门槛与基线数据。
- [ ] 在 CNB 服务端实际触发验证：下一次推送 `main` 的 `build-and-test`（含 Kover 报告与门槛）与 `sync-to-github`，以及向 `main` 提 PR 时的 `pull-request-check`（确认不引用密钥、不同步 GitHub，且 Docker 镜像内能正常解析并运行 Kover 0.9.11 与覆盖率门槛）。

## 后续可做

- 前台服务 / 健康数据接入（Health Connect）以支持后台计步与系统级步数同步（需要真机、运行时权限与新增依赖，无法纯代码完成）
- 更大字号（字体缩放 / 显示大小）下的四页与导航布局检查（需要真机或模拟器做视觉验收）
- 备份文件选择器在不同厂商文件管理器下的兼容性验证（需要真机或模拟器）
