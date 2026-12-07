# Miori 开发与验证交接文档

本文档记录 Miuix `0.9.4` UI 架构重构、Android 模拟器实机视觉测试审计结果、已应用的修复方案，以及下一会话恢复测试与交付所需的完整指引。

---

## 1. 当前重构完成状态

### 1.1 设计系统与公共组件（`:core:ui`）
- 新增 KMP 共享设计系统模块 `:core:ui`（已接入 [settings.gradle.kts](../settings.gradle.kts)），与平台入口彻底解耦：
  - **主题与语义色**（[AppTheme.kt](../core/ui/src/commonMain/kotlin/com/miori/core/ui/theme/AppTheme.kt)）：提供浅色 / 深色 / 跟随系统 / AMOLED 纯黑模式及 6 套强调色方案（晴空蓝、松石青、暮山紫、琥珀橙、绯樱粉、壁纸动态取色）。
  - **响应式自适应顶栏**（[AdaptiveTopBar.kt](../core/ui/src/commonMain/kotlin/com/miori/core/ui/components/AdaptiveTopBar.kt)）：手机竖屏采用可折叠大标题 `TopAppBar`，宽屏/平板/桌面端自动切换为紧凑居中的 `SmallTopAppBar`。
  - **顶底栏模糊效果**（[BlurBars.kt](../core/ui/src/commonMain/kotlin/com/miori/core/ui/effect/BlurBars.kt)）：支持高斯模糊、渐进模糊与关闭三种模式，并在全宽连续底栏中提供可调节透明度与半透明表面着色。
  - **液态玻璃悬浮胶囊导航栏**（[LiquidGlassNavigationBar.kt](../core/ui/src/commonMain/kotlin/com/miori/core/ui/effect/liquid/LiquidGlassNavigationBar.kt)）：基于 Miuix `drawBackdrop`、`vibrancy`、`lens` 与 `DampedDragAnimation` 实现可拖拽阻尼胶囊与高光效果。
  - **公共卡片与辅助组件**：
    - [MediaCards.kt](../core/ui/src/commonMain/kotlin/com/miori/core/ui/components/MediaCards.kt)：无框 2 行居中/左对齐标题封面卡片（`9.dp` 圆角、左上未读计数、右上图源徽标、左下小说/缓存标记，支持书架按需开关作者与阅读进度条）。
    - [AdaptiveTabRow.kt](../core/ui/src/commonMain/kotlin/com/miori/core/ui/effect/tabrow/AdaptiveTabRow.kt)：频道与统计周期切换标签栏。
    - [ShelfHorizontalScrollBar.kt](../core/ui/src/commonMain/kotlin/com/miori/core/ui/components/ShelfHorizontalScrollBar.kt)：探索页横滑书架底部交互式滚动条。
    - [SourceIconBadge.kt](../core/ui/src/commonMain/kotlin/com/miori/core/ui/components/SourceIconBadge.kt) 与 [AppIcons.kt](../core/ui/src/commonMain/kotlin/com/miori/core/ui/components/AppIcons.kt)（包含自定义 `LibraryBookshelf` 书架图标）。

### 1.2 三标签页主干与二级全屏架构（`:shared`, `:feature:*`, `:androidApp`）
- **一级页面（L1）**：收敛为 `书架`、`探索`、`我的` 三个主目的地（[App.kt](../shared/src/commonMain/kotlin/com/miori/shared/App.kt)）：
  - **移动端**：支持底部导航样式三选一（经典贴底 / Miuix 悬浮胶囊 / 液态玻璃胶囊）及标签文字模式（图标与文字 / 仅选中显示文字 / 仅图标）。
  - **平板 / 桌面宽屏**：自动切换为左侧紧凑 `NavigationRail`，并在底部保留直达 `设置` 的快捷入口。
- **书架**：顶栏左上为导入弹窗按钮（本地漫画 / 本地小说 / 手动路径），右侧为书架内搜索与筛选/排序/展示控制；支持下拉刷新与长按/右键快捷菜单。
- **探索**（[ExploreScreen.kt](../feature/browse/src/commonMain/kotlin/com/miori/feature/browse/explore/ExploreScreen.kt)）：按「源 + 订阅频道」聚合展示横滑预览货架，允许同源订阅多个频道，点击货架标题整行进入单源发现页；顶部提供全局搜索、订阅管理与插件仓库入口。
- **我的与二级页面**（[ProfileScreen.kt](../shared/src/commonMain/kotlin/com/miori/shared/profile/ProfileScreen.kt)、[ReadingStatsScreen.kt](../shared/src/commonMain/kotlin/com/miori/shared/stats/ReadingStatsScreen.kt)）：
  - 集成阅读数据统计概览卡片（点击进入分日/周/月及单本阅读时长详情页）、观看历史、追更动态、离线下载（双标签：正在下载 / 已下载）、分类管理、插件管理、数据存储与设置；历史 / 追更 / 下载 / 分类 / 阅读统计在宽屏下均支持多栏网格。
  - 所有二级（L2）、详情（L3）及阅读器（L4）页面均为全屏显示，自动隐藏底部导航栏与侧边导轨。
- **漫画与小说阅读器 HUD**（[ComicReaderScreen.kt](../feature/comic/src/commonMain/kotlin/com/miori/feature/comic/reader/ComicReaderScreen.kt)、[NovelReaderScreen.kt](../feature/novel/src/commonMain/kotlin/com/miori/feature/novel/reader/NovelReaderScreen.kt)）：采用底部全宽连续毛玻璃控制栏（`ContinuousGlassBottomBar`）。

### 1.3 数据库 Schema v4 与阅读统计（`:core:database`）
- 新增 [4.sqm](../core/database/src/commonMain/sqldelight/com/miori/core/database/4.sqm) 迁移及 [ReadingStatsRepository.kt](../core/database/src/commonMain/kotlin/com/miori/core/database/repository/ReadingStatsRepository.kt)（严格遵守 SQLite 3.18 方言约束）。
- 阅读器处于前台且章节加载成功时，每 30 秒记录阅读时长，暂停或退出时保存剩余秒数。无痕阅读期间暂停计时。

---

## 2. 实机视觉测试与已修复问题

在 Android API 35 模拟器（`miori_verify_api35`，`x86_64`，SwiftShader 渲染）上完成了重构后的首轮真机视觉巡检，覆盖 **现代手机比例（`1080x2400 @ 420dpi`，9 张）** 与 **横屏平板比例（`2560x1600 @ 320dpi`，5 张）**，发现并已在代码中完整修复以下 8 项问题：

1. **Android 系统返回键 / 返回手势直接退出到桌面**：
   - 当前由 [App.kt](../shared/src/commonMain/kotlin/com/miori/shared/App.kt) 的 Miuix `NavDisplay` 处理系统返回。导航条目持有自己的 ViewModel 并保存路由参数。
2. **浅色模式下部分页面毛玻璃透明度过高与漫画阅读器黑底 HUD 对比度失效**：
   - 根因：`BlurBars` 中的 `Modifier.textureBlur` 缺少 `onDrawSurface` 表面遮罩，导致 SwiftShader 上完全透明；且阅读器 `layerBackdrop` 仅包在 `else` 分支内，加之底部文字与按钮图标未显式绑定前景对比色。
   - 修复：在 [BlurBars.kt](../core/ui/src/commonMain/kotlin/com/miori/core/ui/effect/BlurBars.kt) 全面改用经 `LiquidGlassNavigationBar` 验证通过的 `Modifier.drawBackdrop` + `onDrawSurface` 半透明着色；在 [ComicReaderScreen.kt](../feature/comic/src/commonMain/kotlin/com/miori/feature/comic/reader/ComicReaderScreen.kt) 与 [NovelReaderScreen.kt](../feature/novel/src/commonMain/kotlin/com/miori/feature/novel/reader/NovelReaderScreen.kt) 将 `layerBackdrop` 提升到持续存在的顶层容器，并为底部 HUD 提供 `CompositionLocalProvider(LocalContentColor provides onSurface)` 及显式文字/图标颜色。
3. **浅色模式 Android 状态栏时间与图标呈白色（白底白字）**：
   - 修复：在 `AppRootTheme` -> `MainActivity` 的 `onDarkThemeChanged` 中，通过 `WindowCompat.getInsetsController(window, window.decorView)` 同步设置 `isAppearanceLightStatusBars = !isDark` 与 `isAppearanceLightNavigationBars = !isDark`。
4. **单源发现页（`SourceBrowseScreen`）窄屏下源标题与右侧操作按钮重叠**：
   - 修复：在 [SourceBrowseScreen.kt](../feature/browse/src/commonMain/kotlin/com/miori/feature/browse/source/SourceBrowseScreen.kt) 将顶栏替换为带 `weight(1f)` 标题槽位的受限 `Row`，超长源名自动省略号截断，不再侵占搜索/筛选/更多按钮区域。
5. **探索页货架标题提前截断与平板右箭头 `>` 未贴右对齐**：
   - 根因：同级 `Text(weight(1f, fill = false))` 与 `Spacer(weight(1f))` 平分了 50% 宽度预算。
   - 修复：在 [ExploreScreen.kt](../feature/browse/src/commonMain/kotlin/com/miori/feature/browse/explore/ExploreScreen.kt) 将源图标 + 标题 + 频道胶囊收拢到一个 `Row(Modifier.weight(1f))` 内，右侧紧跟 `ChevronForward`。
6. **统计 KPI 指标因中英文混排高度差异导致的基线不齐**：
   - 修复：在 [ProfileScreen.kt](../shared/src/commonMain/kotlin/com/miori/shared/profile/ProfileScreen.kt) 与 [ReadingStatsScreen.kt](../shared/src/commonMain/kotlin/com/miori/shared/stats/ReadingStatsScreen.kt) 将指标数值统一包裹在固定 `height(26.dp)` 居中容器中。
7. **书架 Tab 图标与「我的」个人图标过于相似**：
   - 修复：新增 [AppIcons.kt](../core/ui/src/commonMain/kotlin/com/miori/core/ui/components/AppIcons.kt) (`LibraryBookshelf`)，并在 `AppDestination.LIBRARY` 与品牌头图处替换原 `ContactsBook` 图标。
8. **设置页选中强调色胶囊对比度偏弱、阅读统计零数据时柱状图过暗**：
   - 修复：在 [SettingsScreen.kt](../shared/src/commonMain/kotlin/com/miori/shared/settings/SettingsScreen.kt) 将选中态改用 `surfaceContainerHigh` 底色 + `1.5.dp` `primary` 描边 + `onSurface` 文本；在 [ReadingStatsScreen.kt](../shared/src/commonMain/kotlin/com/miori/shared/stats/ReadingStatsScreen.kt) 为零时长柱条提供 `4.dp` 高可视基线并居中提示「该周期暂无阅读时长」。

---

## 3. 验证清单与待完成事项

### 上次交接的验证记录
- 全量单元测试与平台构建（JDK 21）：
  - `:core:model:jvmTest`、`:core:database:jvmTest`、`:core:network:jvmTest`、`:core:image:jvmTest`、`:core:webview:jvmTest`、`:core:ui:jvmTest`
  - `:plugin:engine:jvmTest`、`:feature:comic:jvmTest`、`:feature:browse:jvmTest`、`:shared:desktopTest`
  - `:desktopApp:compileKotlinDesktop`、`:androidApp:assembleDebug`
  - `:plugin:cli:run --args="test plugin/plugin-sdk-ts/examples/demo_comic_source.js"`

### macOS 与 Compose 预览复核

- 在 macOS 渲染了 360 dp 窄屏和 1120 dp 宽屏预览。窄屏复核了书架图标、「我的」底栏、晴空蓝选中状态和漫画阅读器控制栏。探索货架和单源发现页的窄屏长标题按空间省略，宽屏货架保留完整源名，箭头靠右。
- 阅读统计和「我的」的指标在窄屏分行显示。阅读统计的日期与柱条共列，近 30 天无数据时保留零值基线及空状态提示。
- macOS 桌面窗口使用隔离数据复核了侧边导航、探索页纵向滚轮、滚动条往返定位、统计页返回「我的」，以及三页本地漫画的左右方向键和浅色控制栏。滚动条拖动由 JVM Compose 回归覆盖。
- JDK 21 下 11 个模块共 56 项 JVM/Desktop 测试通过，Desktop 编译和离线示例插件 CLI 验证通过。

### Android 平台复验状态

- 状态栏系统图标颜色和系统返回手势仍需 Android 设备验证。以下为原 Android 截图清单。

- **模拟器复测确认截图**（基于上述 8 项修复重新安装的 APK 尚未重新截图验收）：
  - `phone_fix_01_library`：确认状态栏深色图标与新 `LibraryBookshelf` 书架图标。
  - `phone_fix_02_explore` 与 `tablet_fix_02_explore`：确认完整源名称不再提前截断，且平板端右箭头 `>` 贴右对齐。
  - `phone_fix_03_profile`：确认 Docked 毛玻璃底栏在滑动到「系统」上方时不再透出锐利文字，且 4 个 KPI 指标基线齐平。
  - `phone_fix_04_settings`：确认「晴空蓝」选中胶囊对比度清晰。
  - `phone_fix_06_source_browse`：确认单源发现页源标题与右侧操作按钮零重叠。
  - `phone_fix_07_reading_stats`：确认零数据柱状图基线/提示显示效果，且按下 `adb shell input keyevent 4` 后正常返回「我的」而不退出到系统桌面。
  - `phone_fix_08_reader_hud`：确认漫画阅读器打开顶部/底部连续毛玻璃 HUD 时标题、图标、进度滑块与 `1/3` 页码均高对比可见。

---

## 4. 下一会话恢复测试命令速查

### 4.1 环境与编译检查（Windows PowerShell）
```powershell
$env:JAVA_HOME = "D:\DevCache\jdk\jdk-21.0.12.1+1"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
./gradlew :androidApp:assembleDebug
```

### 4.2 启动与复测 Android 模拟器（`miori_verify_api35`）
```powershell
$env:ANDROID_HOME = "D:\DevCache\Android\Sdk"
$env:ANDROID_SDK_ROOT = "D:\DevCache\Android\Sdk"
$env:ANDROID_USER_HOME = "D:\DevCache\.android"
$env:ANDROID_AVD_HOME = "D:\DevCache\.android\avd"

# 1. 启动无头模拟器（注意任务结束后执行 adb emu kill 清理）
& "$env:ANDROID_HOME\emulator\emulator.exe" -avd miori_verify_api35 -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect -no-snapshot-save

# 2. 等待启动完成后安装并启动应用
$adb = "$env:ANDROID_HOME\platform-tools\adb.exe"
& $adb wait-for-device
& $adb install -r "E:\Miori\androidApp\build\outputs\apk\debug\androidApp-debug.apk"
& $adb shell am start -n "com.miori.app/com.miori.android.MainActivity"

# 3. 验证状态栏/返回键与截图（手机比例 1080x2400 @ 420dpi）
& $adb shell screencap -p /sdcard/shot.png
& $adb pull /sdcard/shot.png phone_fix.png

# 4. 切换平板横屏比例复测后务必重置
& $adb shell wm size 2560x1600
& $adb shell wm density 320
# ...完成平板截图后：
& $adb shell wm size reset
& $adb shell wm density reset
& $adb emu kill
```

### 4.3 已知开发注意事项
- **SwiftShader 模糊兼容性**：在 `miori_verify_api35` 上，`Modifier.drawBackdrop` + `onDrawSurface` 可正确渲染毛玻璃着色；单纯使用无表面填充的 `textureBlur` 容易呈现完全透明。
- **Compose `Row` 权重分配**：同一 `Row` 中避免同时存在多个 `weight(1f)`（如同时给标题和 `Spacer` 加 `weight`），应将前置集群合并到单个 `Row(Modifier.weight(1f))`。
- **SQLDelight 方言**：项目兼容 SQLite 3.18，修改 `.sq` / `.sqm` 时避免 `ON CONFLICT (...) DO UPDATE` 语法，沿用 `INSERT OR IGNORE ...; UPDATE ...;`。
