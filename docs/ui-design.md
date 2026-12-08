# Miori UI / UX 设计规范

本文档定义 **Miori** 跨平台界面视觉语言、L1–L4 页面层级、响应式布局、Miuix `0.9.5-rc05` 组件使用标准以及桌面键鼠交互约定。所有 UI 开发统一基于 `:core:ui` 沉淀的设计系统，保持纯正 **Miuix `0.9.5-rc05` / HyperOS 美学一致性**。

---

## 1. 设计原则与 Miuix `0.9.5-rc05` 约定

1. **克制与内容优先**：封面网格与探索横滑流不套厚重边框卡片，靠明度阶梯、标准圆角封面（`9.dp`）与大方留白建立视觉秩序；偏好设置与分组列表使用 `SmallTitle` + `Card` + `miuix-preference` 标准行。
2. **纯 Miuix 原生交互**：
   - 使用 `top.yukonga.miuix.kmp.basic.*`（`Scaffold`、`TopAppBar`、`SmallTopAppBar`、`NavigationBar`、`FloatingNavigationBar`、`NavigationRail`、`Card`、`SearchBar`、`InputField`、`PullToRefresh`、`HorizontalScrollBar`、`VerticalScrollBar`、`FloatingToolbar`、`FloatingActionButton`、`SnackbarHost`）。
   - 使用 `top.yukonga.miuix.kmp.glass.*`（`GlassNavigationBar`、`GlassTopAppBar`、`GlassBottomSheet`、`GlassDialog`、`GlassCard`）与 `top.yukonga.miuix.kmp.icon.symbol.*`（`miuix-icons-symbol` 可变符号图标）。
   - 使用 `top.yukonga.miuix.kmp.preference.*`（`SwitchPreference`、`OverlayDropdownPreference`、`ArrowPreference`、`CheckboxPreference`、`RadioButtonPreference`、`SliderPreference`）与 `OverlayIconDropdownMenu` / `OverlayDialog` / `OverlayBottomSheet` / `OverlayListPopup`。
   - 所有垂直列表/网格严格遵循物理手感链：`Modifier.scrollEndHaptic().overScrollVertical().nestedScroll(scrollBehavior.nestedScrollConnection)` 并设 `overscrollEffect = null`。
3. **跨端视觉降级与安全区**：
   - `miuix-blur` / `miuix-glass`（`LayerBackdrop` / `textureBlur` / `progressiveTextureBlur`）统一由 `top.yukonga.miuix.kmp.material.isRuntimeShaderSupported()` 守卫，Desktop 与 Android 13+ 全量启用，旧版 Android 自动平滑降级为半透明/纯色表面。
   - 推荐使用 `rememberLayerBackdrop(backgroundColor = surfaceColor)` 单通道不透明底层记录，且内容容器保持不透明底色。
4. **设计令牌先行**：用 `AppSpacing` 取间距，用 `AppSize` 取图标和触达尺寸，用 `AppRadius` 取圆角，用 `AppContentWidth` 取页面及各类容器的宽度上限。`MiuixSpacing` 将卡片、弹窗和标签的语义名称映射到同一套值。分组列表行使用 16dp 圆角，原有紧凑行和内联提示条沿用 14dp，媒体封面沿用 9dp。`./gradlew uiLint` 会提示内联尺寸和圆角字面量。遇到有明确理由的单处例外，可在最小声明范围使用 `@Suppress("LiteralUiDimensions")` 并说明理由。

---

## 2. 色彩主题与语义视觉系统

### 2.1 四档外观与六套强调色
- **外观模式 (`AppThemeMode`)**：跟随系统 (`SYSTEM`)、浅色 (`LIGHT`)、深色 (`DARK`)、AMOLED 纯黑 (`AMOLED_DARK`，画布 `#000000`，卡片 `#101216`）。
- **强调色与动态取色 (`AccentPalette`)**：晴空蓝 (`SKY`)、松石青 (`TEAL`)、暮山紫 (`VIOLET`)、琥珀橙 (`AMBER`)、绯樱粉 (`ROSE`)、壁纸动态取色 (`MONET`)，统一通过 Miuix `ThemeController` 驱动全套色调。

### 2.2 顶栏与底栏可配置视觉风格
- **顶栏模糊风格 (`TopBarBlurStyle`)**：高斯模糊 (`GAUSSIAN`)、渐进模糊 (`PROGRESSIVE`，含对比度遮罩)、关闭模糊 (`OFF`)。
- **移动端底部导航风格 (`BottomNavStyle`)**：
  - **经典贴底 (`DOCKED`)**：毛玻璃 `NavigationBar`，支持 `BottomNavLabelMode`（图标与文字 / 仅选中显示文字 / 仅图标）。
  - **Miuix 悬浮胶囊 (`FLOATING_MIUIX`)**：原生磨砂 `FloatingNavigationBar`。
  - **液态玻璃胶囊 (`FLOATING_LIQUID_GLASS`)**：支持折射透镜与跟手阻尼拖拽切换 Tab，同样支持标签显示模式切换。

---

## 3. 全局页面层级与响应式布局

### 3.1 L1–L4 四级页面层级

```text
L1 主壳层（仅 L1 显示导航栏；Compact 显示底部导航，Wide 显示左侧极简 NavigationRail）
 ├── 书架（Library）
 ├── 探索（Explore）
 └── 我的（Profile）   [窄屏顶栏提供快捷入口菜单，宽屏在侧栏显示相同入口]

── 以下 L2 / L3 / L4 全部为全屏独立页面，隐藏底部导航栏与侧边栏 ──

L2 专注子页（miuix-nav 弹簧推入，支持预测性返回与侧滑返回）
 ├── 单源发现页（顶栏 `< 返回` + `[当前源名]`，点击源名原地弹窗切源）
 ├── 全局聚合搜索页（跨源分组检索 + 深链直达）
 ├── 图源与插件仓库管理页
 ├── 详细阅读统计页（日 / 周 / 月切页 + 每部作品阅读时长明细）
 ├── 观看历史页 · 追更动态页 · 离线下载队列页（正在下载 | 已下载）
 ├── 书架分类管理页 · 数据存储管理页
 └── 设置页（外观与导航 · 漫画默认 · 小说默认 · 追更策略 · 隐私安全 · 关于）

L3 作品详情页（所有封面点击的唯一汇聚点）
L4 全屏沉浸阅读层（漫画阅读器 / 小说阅读器）
```

### 3.2 断点与自适应规则
- **宽屏判定 (`WindowBreakpoints`)**：首次布局时，宽度达到 840dp 或宽度达到 600dp 且高宽比小于 1.20 时采用导航侧栏。缩放期间，无条件侧栏的进入和退出宽度分别为 840dp 和低于 816dp。横屏侧栏在宽度至少 600dp 且高宽比低于 1.15 时进入，在宽度低于 576dp 或高宽比达到 1.25 时退出。
  - 宽屏（平板/桌面）自动采用紧凑 `SmallTopAppBar` 以留出更多内容视野，不搞复杂多级侧边栏分组，将桌面端作为平板的自然延伸。
  - 窄屏（手机竖屏）采用大标题 `TopAppBar`：展开态标题左对齐、上方放置紧凑功能图标，滚动后标题平滑折叠居中。
  - 可展开侧栏在初始宽度达到 1200dp 时默认展开。拖动窗口时，扩至 1280dp 自动展开，缩至低于 1160dp 自动收起。手动展开或收起才会更新用户偏好。
- **响应式封面网格（`CoverGridDefaults`）**：列数随实际内容宽度变化。默认网格的最小封面宽度为 112／132／152dp，沉浸封面为 100／116／136dp。默认横向和纵向间距分别为 12dp 与 16dp，封面比例为 0.72。
- **紧凑网格**：在书架「筛选、排序与展示」选择。书架和单源发现的最小封面宽度为 128dp，横向间距为 4dp，纵向为 6dp，封面比例为 2∶3。探索横滑货架也跟随该偏好。书架扫描时若未显示作品则显示封面骨架。
- **内容宽度约束（`AppContentWidth`）**：滚动内容居中。书架、探索和单源发现封顶 1200dp，历史、追更和下载封顶 1080dp，统计、分类和存储封顶 960dp。设置与我的页面按栏数采用各自的宽度令牌。顶栏和导航沿用窗口宽度。
- **断点内边距 (`paneHorizontalPadding` / `cardHorizontalPadding`)**：页面水平内边距随宽度档位变化（Compact `16.dp` / 其余 `24.dp`），卡片行内边距为 `16.dp` / `20.dp`。宽度档位通过 `LocalWindowSizeTier` 在应用根部提供一次，页面与共享组件直接读取，不再逐层传递 `maxWidth`。
- **宽屏多栏列表**：阅读历史、追更动态、离线下载、分类管理与存储管理共用 `ResponsiveGridMatrix`。宽度达到 640dp 时使用两列，达到 1080dp 时使用三列。缩窄时，分别在低于 616dp 和 1056dp 时退出对应档位。其他按宽度切换的页面布局也在进入阈值下方保留 24dp 的范围，避免拖窗时反复切换。

---

## 4. 核心页面规范

### 4.1 书架（L1）
- **顶栏**：上排最左为 **导入图标**（点击弹出菜单：导入本地漫画目录 / 导入 EPUB·TXT 小说 / 手动输入路径），最右为 **搜索图标**（仅搜索书架内作品）与 **筛选/排序/展示图标**（不展示红点）；下排大标题左对齐，滚动折叠居中（宽屏直接呈现紧凑居中标题）。
- **分类条**：仅当用户已创建自定义分类时显示。
- **封面卡片**：
  - 默认「无框标题网格」：封面采用标准圆角 `9.dp`，**左上角**显示未读章数胶囊，**右上角**显示源图标（优先加载插件 `iconUrl`，缺省兜底站点 Favicon 或首字徽标，本地作品显示本地图标）；封面下方无框 2 行对齐标题，**默认不展示副标**。
  - 展示菜单支持独立勾选：**未读角标、源图标、作者、阅读进度条、离线缓存角标、图源文字、媒体类型标签**。
  - 支持下拉刷新（`PullToRefresh`）、长按及桌面鼠标右键快捷菜单。

### 4.2 探索（L1）
- **顶栏**：同书架一致的折叠居中大标题形态；上方右侧配置「订阅管理」与「插件管理」图标按钮。
- **顶部聚合搜索入口**：常驻轻量全局搜索条（支持关键词、作品号与深链直达），点击推入 L2 全局聚合搜索页。
- **多源订阅横滑块**：
  - 无外框容器，按用户订阅的「图源 + 频道」纵向陈列（支持同一图源订阅多个频道，例如同时订阅热门与最新；冷启动自动订阅前 3 个已启用图源）。
  - 每块顶部为源图标 + 源名 + 频道标签 + 右侧箭头（点击直达该源 L2 单源发现页）；下方横向陈列封面流，并在**每个横滑块下方附加原生 `HorizontalScrollBar`** 方便桌面端鼠标拖拽。
  - 不渲染页面底部跳转入口；各源独立异步加载并各自维护错误重试态。

### 4.3 我的（L1）
- **顶栏**：折叠居中大标题形态，右上角保留「应用设置」按钮。窄屏可从相邻的快捷入口菜单打开五项功能，宽屏三种侧栏均按相同顺序显示：阅读历史、追更动态、离线下载、插件管理、应用设置。
- **主体内容**：
  1. **应用图标头区**：简洁产品徽标与名称。
  2. **阅读统计概览卡片**：展示累计阅读时长、本周阅读书数与完读统计，整卡可点击进入 L2「详细阅读统计页」（支持 **日 / 周 / 月** 维度切换、趋势分布及每本书对应阅读时长明细）。
  3. **功能与管理分组列表（`miuix-preference`）**：依次提供 **观看历史、追更动态、离线下载、分类、插件管理、数据存储、设置**。
- **零重叠存储与设置边界**：
  - **数据存储**：本地书源目录管理、离线缓存占用明细与清空、容量预警上限、读完自动清理缓存、图片缓存清理。
  - **设置**：外观与导航、漫画阅读默认设置、小说阅读默认设置、追更自动下载策略、隐私安全（无痕/NSFW）、关于。

### 4.4 L2 · 单源发现页 & 下载队列页
- **单源发现页（全屏无导航栏）**：
  - 顶栏左侧为 `< 返回` + `[当前源名]`（不加 `▾` 下拉箭头，点击源名直接弹出源切换列表原地切换图源）；右侧为 **源内搜索图标**、**筛选图标（带激活数量角标）**、**更多菜单（登录 / 源设置 / 订阅至探索 / 刷新）**。
  - 频道 Tab 使用连续跟手 `AdaptiveTabRow`，下方统一封面网格并支持触底自动分页。
- **离线下载页（全屏无导航栏）**：
  - 拆分为 **`正在下载` | `已下载`** 两个标签页，大屏采用 2–3 栏卡片布局。

### 4.5 L3 作品详情页 & L4 阅读器 HUD
- **作品详情页**：顶部封面模糊渐变 Backdrop、4 联图标操作栏（加入书架 / 分类 / 缓存 / 多选）、可折叠简介、命名空间 Tag；章节列表收进分组 `Card`，每话右侧仅保留单枚圆形下载状态/进度环图标；长按多选弹出底部 `FloatingToolbar`；主阅读操作使用扩展 `FloatingActionButton`；宽屏自动切换为左右固定分栏。
- **漫画与小说阅读器 HUD**：
  - 顶栏与底栏均采用 **全宽连续毛玻璃栏**（`ContinuousGlassBottomBar`，不做悬浮居中胶囊），与屏幕底边自然衔接。
  - 漫画阅读器采用 Miuix `Slider` 乐观页码更新、`180ms` 延迟加载指示器与长按/条漫拉动跨话卡片（Pull-to-Flip）；设置面板在移动端为 `OverlayBottomSheet`，在平板/桌面端为右侧悬浮毛玻璃抽屉。

---

## 5. 动效与触达尺寸

`MotionTokens` 使用统一的 `EaseInOut` 缓动。150ms 用于短淡入和淡出，200ms 用于选中指示器、HUD 和工具栏入场，300ms 用于双页滑动和设置子区展开。扫描骨架屏使用独立的 900ms 往返过渡。

L1 点击切换后的内容短暂淡入，滑动手势继续由分页器处理。书架在视图样式、扫描或空态发生切换时淡入新内容。详情页仅为切换的区块和多选工具栏应用淡入淡出。阅读器保留 HUD 已有的位移方向。

动画读取 Compose 的系统动画时长比例。平台将比例设为零时直接呈现最终状态。常用图标和文字按钮的触达区域至少为 48dp，图标沿用各自的尺寸令牌。

---

## 6. 界面文案

在所属模块的 `src/commonMain/composeResources/values/strings.xml` 中定义简体中文默认资源。资源键使用小写蛇形写法，按功能开头，例如 `settings_appearance_summary`。Compose 页面用 `stringResource` 解析，协程中需要直接生成文案时用 `getString`。枚举和路由保留稳定标识，界面解析映射后的文案。拼接动态字段时在资源里使用带编号的占位符。

Compose 资源随桌面应用的 JAR 打包，也随 Android APK 进入 assets。Android KMP 库通过 `androidResources { enable = true }` 打开资源打包。`./gradlew uiLint` 会提示常见组件及无障碍语义中的硬编码文案。

---

## 7. Desktop 键鼠交互规范

| 输入方式 | 作用页面 | 交互行为 |
| :--- | :--- | :--- |
| `DirectionLeft` / `DirectionRight` | 漫画/分页小说阅读器 | 按阅读方向（LTR/RTL）切换上一页 / 下一页 |
| `Space` / `PageDown` / `DirectionDown` | 阅读器 | 下一页 / 向下平滑翻屏 |
| `PageUp` / `DirectionUp` | 阅读器 | 上一页 / 向上翻屏 |
| `M` | 阅读器 | 切换显示 / 隐藏顶底毛玻璃 HUD |
| `F11` | Desktop 窗口 / 阅读器 | 切换全屏沉浸模式 |
| `Esc` | 全局 & 阅读器 | 优先关闭弹窗 / 抽屉 / HUD，再返回上一路由 |
| `鼠标滚轮` / `Ctrl + 滚轮` | 阅读器 | 翻页或滚动；横滑货架配有水平滚动条直接拖拽 |
| `鼠标侧键（Back / Forward）` | 全局 & 阅读器 | 触发页面返回 / 章节快切 |
| `右键上下文菜单` | 封面卡片 & 阅读画布 | 卡片菜单：打开详情 / 标已读 / 分类 / 缓存；画布菜单：保存当前页 / 双页 / 切白边 |
