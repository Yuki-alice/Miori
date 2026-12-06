# Miori 核心架构蓝图 & 插件引擎 V1 契约规范 (RFC-001)

> **文档状态**：**v1.2 定稿冻结 (Frozen)**  
> **目标平台**：Android & Desktop (JVM) 一等公民；iOS 架构级预留（`commonMain` 零 JVM 泄漏）  
> **技术栈**：Kotlin Multiplatform (KMP) + Compose Multiplatform (CMP) + Miuix + `quickjs-kt` + Rust `wry` Sidecar (Desktop WebView)  
> **权威 SDK 定义**：`../plugin/plugin-sdk-ts/src/index.d.ts`

---

## 1. 痛点清算与核心设计原则

在综合研读 Mihon (`source-api` / `FilterList`)、Venera-Next JS API、JMComicX 与 LNReader 后，Miori V1 确立以下 **9 项架构铁律**：

| 痛点领域 | Venera-Next 历史包袱 | **Miori V1 定稿方案** |
| :--- | :--- | :--- |
| **发现与浏览流** | `explore` 存在 4 套历史形态且由插件向全局顶栏塞 Tab；`category` 与 `ranking` 割裂 | **宿主掌控全局骨架 + 单源内声明式 Feed 插槽**：顶层收敛为书架/更新/浏览/历史/设置；单源内统一热门/最新/榜单 Feed + FilterSheet |
| **筛选器系统** | `search.optionList` 用 `"value-label"` 字符串拼接，不支持三态排除/分组/升降序 | **完整对标 Mihon `Filter` 体系**（`Header`/`Separator`/`Text`/`CheckBox`/`TriState`/`Select`/`MultiSelect`/`Sort`/`Group`），宿主用 Miuix 抽屉原生渲染 |
| **章节数据结构** | JS 对象 `{ ep_1: "第1章" }`，整数键自动乱序被迫加假前缀 | **严格有序数组 `Chapter[]`**，原生携带 `group`（多章节分组）、`number`、`publishedAt`（毫秒时间戳）、`scanlator` |
| **分页协议** | `load(page)` 与 `loadNext(cursor)` 拆成两套不兼容回调 | **统一 `PageRequest` + `PagedResult<T>`**，同时平滑支持页码与不透明游标（Cursor） |
| **HTTP 缓存控制** | 仅靠 `headers["cache-time"] = "no"` 魔法头控制 | **显式强类型 `cachePolicy`（`default` / `no_cache` / `prefer_cache`）+ `cacheTtlSeconds`**（POST 等写请求永不缓存） |
| **图片加载与反混淆** | `onThumbnailLoad` 同步、`onImageLoad` 异步；`modifyImage` 传 JS 代码字符串；雪碧图靠 `url@x=` 拼接 | **声明式原生 `ImageTransform` 管线**（原生竖向切片倒序/网格重排/裁剪/AES解密）+ **支持 `Page` 懒解析与换线重试** |
| **跨端过盾与认证** | 缺少 OAuth2 PKCE 回调拦截；桌面端嵌入式 WebView 体积臃肿 | **统一声明式 `AuthScheme`**；Android 用原生 `WebView`，Desktop 用 **Rust `wry` 独立进程 Sidecar（~3MB，调用系统 WebView2/WKWebView/WebKitGTK，通过 JSON-RPC IPC 交互）** |
| **收藏与互动范围** | 云端多收藏夹同步维护成本极高且易出脏数据 | **V1 坚决砍掉站点云端收藏**（全走统一本地书架 + Phase 2 WebDAV 备份）；**V1 纳入评论契约**（作品评论 + 章节评论，富文本安全降级渲染） |
| **AI 友好与可测性** | 无 TypeScript 类型定义，无脱离 App 的测试工具 | **官方 `@miori/plugin-sdk` `.d.ts` + 纯 JVM `miori-cli` 契约测试器**，AI 写完一键跑通端到端验收 |

---

## 2. 系统总体架构与官方推荐 KMP 目录规范（AGP 9 标准）

遵循 **Google AGP 9 + JetBrains Kotlin Multiplatform 最新官方推荐规范**：淘汰旧版 AGP 8 混用 `com.android.application` 的 `composeApp` 反模式，将**可运行平台应用壳**（`androidApp` / `desktopApp` / 预留 `iosApp`）与**共享 KMP 聚合库**（`shared`，使用 `com.android.kotlin.multiplatform.library`）彻底解耦；`androidApp` 使用 AGP 9 内置 Kotlin 支持，无需额外引入 `kotlin-android` 插件。

### 2.1 应用架构模式（UDF + 轻量 MVI 风格 MVVM + 按需 UseCase + Offline-First）

1. **表现层（Presentation / UI）**：
   * 采用官方 KMP `androidx.lifecycle.ViewModel` (`2.11.0`) + **Koin (`4.2.2`)** 注入，**不引入重型三方 MVI 框架**（如 Orbit / MVIKotlin）。
   * **单向数据流（UDF）**：每个界面仅暴露单一不可变 `@Immutable data class XxxUiState`（`StateFlow<XxxUiState>`），UI 仅通过 `sealed interface XxxAction` 上报交互，ViewModel 使用 `state.update { ... }` 原子变更，保证 120Hz 下 Compose 精准跳过重组且无状态撕裂。
   * **一次性副作用隔离**：Toast/Snackbar、拉起过盾 WebView、页面导航走 `Channel<XxxEffect>(Channel.BUFFERED)`，避免配置变更或重组重复触发。
   * **纯无状态 Screen 约定**：`XxxScreen(state, onAction)` 与 `ViewModel` 分离，便于 Preview 与自动化 UI 测试。
2. **领域层（Domain — 务实按需，拒绝空壳 UseCase 爆炸）**：
   * 简单 CRUD / 读配置：ViewModel 直接调用 `Repository`。
   * **仅对跨模块重编排业务抽 `UseCase / Interactor`**，如：`ExecutePluginWithRecoveryUseCase`（插件执行 + 自动 CF 过盾重放）、`SyncLibraryUpdatesUseCase`（并发追更 + 章节 Diff 落库）、`ScanLocalLibraryUseCase`（异步目录/CBZ 索引）。
3. **数据与插件层（Data & Plugin Isolation）**：
   * **Offline-First 单一真相源（SSOT）**：书架、阅读进度、历史、本地索引以 **SQLDelight** 为唯一真相源，UI 订阅 DB `Flow` 自动刷新。
   * **插件引擎零 UI 依赖**：`:plugin:engine` 严格不依赖 Compose / Android UI，保证 `:plugin:cli` 可在纯 JVM 下复用完全一致的运行时进行 AI 自动化验收。

### 2.2 官方推荐工程目录规划

```text
Miori/
├── docs/
│   └── RFC-001-architecture-and-plugin-contract.md   # 本定稿规范
├── gradle/
│   └── libs.versions.toml   # 统一版本目录（对齐官方兼容矩阵与本地缓存）
├── androidApp/              # Android 应用壳 (com.android.application, AGP 9 内置 Kotlin: MainActivity / Manifest)
├── desktopApp/              # Desktop 应用壳 (compose.desktop + miuix-window: main.kt / 桌面打包入口)
├── iosApp/                  # Phase 3 iOS Xcode 应用壳预留目录
├── shared/                  # 官方标准共享 KMP 聚合库 (com.android.kotlin.multiplatform.library + CMP + Miuix 响应式壳 + Koin 装配)
├── core/
│   ├── model/               # 纯 KMP: MediaItem, MediaDetail, Chapter, Comment, Filter, ImageTransform 等 DTO
│   ├── database/            # KMP (SQLDelight): 统一本地书架、分类、章节、阅读进度、本地漫画索引
│   ├── network/             # KMP (Ktor): 共享 CookieJar、RateLimiter、TTL 响应缓存、ChallengeHandler
│   ├── image/               # KMP (Coil 3 + panpf/zoomimage) + 原生 ImageTransform 解码器（切片重组/裁剪/字节解密）
│   └── webview/             # expect/actual: Android WebView + Desktop WrySidecarWebViewBroker
├── native/
│   └── webview-helper/      # Rust + wry 独立轻量级桌面 WebView Sidecar（~3MB，支持 CF 过盾、Cookie 提取、OAuth2 回调拦截）
├── plugin/
│   ├── engine/              # KMP (quickjs-kt): 单线程 JS 沙箱、Host Bridge 注入、Schema 校验（零 UI 依赖）
│   ├── cli/                 # Desktop JVM 命令行工具: `miori-cli validate / test / call`
│   └── plugin-sdk-ts/       # TypeScript SDK (@miori/plugin-sdk): `src/index.d.ts`、构建模板、AI 迁移指南
└── feature/
    ├── library/             # 统一本地书架、分类、更新检测、历史记录
    ├── browse/              # 源管理、聚合搜索、单源浏览流、Miuix FilterSheet、源设置页
    ├── detail/              # 详情页（多分组章节、命名空间标签跳转、评论区、推荐）
    ├── comic/               # 漫画阅读器 + 本地文件夹/CBZ 扫描器
    └── novel/               # Phase 2: Compose 纵向流式图文阅读器
```

### 2.3 技术栈版本选型矩阵（对齐官方兼容要求 + `terrakok/kmp-awesome` 优选 + 本地缓存）

| 能力域 | 选定库 / 组件 | 版本 | 省掉的轮子 & 选型依据 |
| :--- | :--- | :--- | :--- |
| **构建底座** | JDK / Gradle / AGP / Kotlin | **21 / 9.4.1 / 9.2.1 / 2.5.0** | 官方 AGP 9 兼容组合，本地缓存全命中 |
| **UI & 导航** | Compose Multiplatform + **Miuix KMP** (`miuix-ui`/`preference`/`icons`/`nav`/`blur`/`window`) | **1.13.0** / **0.9.4** (Stable) | 原生 HyperOS 美学 + 导航 + 桌面窗口（适配本地 `android-37.1`），**不额外引入 Voyager/Decompose** 防动画冲突 |
| **漫画大图缩放 & 分片** | **`panpf/zoomimage`** (`zoomimage-compose-coil3`) | **1.7.0** | `kmp-awesome` 顶流！原生支持 Android/Desktop/iOS 超大图子采样（Subsampling 防 OOM）+ 捏合/双击/惯性手势 + Coil 3 无缝集成，省下 2 个月手写阅读器手势与瓦片解码 |
| **图片加载** | **Coil 3** (`coil-compose` + `coil-network-ktor3`) | **3.5.0** | 纯 KMP 图片管线，挂载原生 `ImageTransform` 拦截器（本地已缓存） |
| **JS 插件运行时** | **`dokar3/quickjs-kt`** | **1.1.0** | KMP 原生 QuickJS（Android/JVM/iOS），支持协程 `asyncFunction` 与 ES Modules |
| **全平台密码学** | **`whyoleg/cryptography-kotlin`** (`cryptography-core` + `provider-optimal`) | **0.6.0** | 统一包装 JCA / Apple CryptoKit / OpenSSL，一行 `expect/actual` 都不用写直接覆写 MD5 / SHA-256 / HMAC / AES-ECB / AES-CBC |
| **HTML & XML 解析** | **`fleeksoft/ksoup`** (`com.fleeksoft.ksoup:ksoup`) | **0.2.6** | Jsoup 纯 KMP 移植，同时承接 `HostContext.html` 网页爬虫与本地 `ComicInfo.xml` 解析 |
| **文件/目录选择 & 压缩包** | **`vinceglb/FileKit`** (`0.17.1`) + **Okio** (`3.18.2`) | **0.17.1** / **3.18.2** | FileKit 原生封装 Android SAF 目录选择 + Desktop 原生文件框；Okio 内置 `FileSystem.openZip()` 直读 `.cbz`/`.zip`（Okio 本地已缓存） |
| **网络通信** | **Ktor Client** (`ktor-client-core` + `okhttp`/`cio`) | **3.6.2** | 纯 KMP 网络栈，统一拦截器挂载 CookieJar、令牌桶限流与 TTL 缓存（本地已缓存） |
| **依赖注入 (DI)** | **Koin** (`koin-core` + `koin-compose-viewmodel`) | **4.2.2** | KMP + Compose ViewModel 最成熟 DI，无 KSP 编译负担（本地已缓存） |
| **本地数据库** | **SQLDelight** (`2.4.1`) | **2.4.1** | 强类型 SQL、全端零 KSP 痛点，适合书架/章节/本地库索引（本地已缓存） |
| **配置与时间与日志** | **DataStore KMP** (`1.3.0`) + **`kotlinx-datetime`** (`0.8.0`) + **Kermit** (`2.2.0`) | 见左 | 响应式配置存储 + 统一时间戳 + 跨端日志（直接透传给 `HostContext.log` 与 `miori-cli`） |
| **协程 / 序列化 / Lifecycle** | Coroutines **1.11.0** / Serialization **1.13.0** / Lifecycle **2.11.0** | 见左 | 全套本地已缓存 |
| **Desktop WebView** | **Rust `wry`** Sidecar (`native/webview-helper`) | Cargo 1.99+ | 独立 ~3MB 子进程调用系统 WebView2/WKWebView，彻底替代 100MB JCEF |

> **刻意排除清单（防依赖膨胀与框架冲突）**：
> * 不引 Voyager / Decompose / PreCompose：统一使用 Miuix 原生 `miuix-nav` + 官方 `lifecycle-viewmodel-compose`。
> * 不引 Paging 3 (`androidx.paging`)：采用轻量自定义 `PagedListState` + `StateFlow`，更契合插件引擎“页码 + 游标 + 动态筛选重刷”模型。
> * 不引 Room KMP：采用本地已缓存且无 KSP 构建痛点的 SQLDelight `2.4.1`。
> * 不引重型 MVI 框架（Orbit / MVIKotlin）：纯 Kotlin `StateFlow` + `Channel` 实现轻量 UDF。
>
> **安全与凭据边界**：插件运行期所需账号密码、Cookie、PKCE 令牌等个人凭据严禁硬编码在插件脚本或源码中，一律通过宿主的 `AuthScheme` / `WebView` 交互注入并存入加密密钥库；真实站点插件存放于 `plugins/`（通过 `plugins/repo.json` 索引分发）。

---

## 3. 核心契约增补细则（v1.0 定稿决议）

完整的 TypeScript 接口定义见 `plugin/plugin-sdk-ts/src/index.d.ts`，此处明确 v1.0 定稿锁定的 4 项核心契约：

### 3.1 HTTP 缓存策略契约

宿主 HTTP 层采用 **“默认安全短期缓存 + 插件按需覆写”** 模型：
* **默认行为（未传参时）**：`GET` 请求启用宿主短期内存/磁盘缓存（默认 TTL 60 秒，仅缓存 `200 OK`）；`POST/PUT/DELETE/PATCH` **永不缓存**。
* **`cachePolicy`**：
  * `"default"`：遵循默认缓存策略（或使用 `cacheTtlSeconds`）。
  * `"no_cache"`：强制绕过缓存直接请求源站（适用于登录、随机推荐、评论提交、实时 Token 刷新）。
  * `"prefer_cache"`：缓存未过期时优先命中缓存，有效规避频控封 IP（如拷贝漫画分类配置、JM 动态域名列表）。
* **`cacheTtlSeconds?: number`**：当 `cachePolicy !== "no_cache"` 时显式指定缓存秒数（宿主设最大上限，如 86400 秒）。

### 3.2 评论契约（V1 正式纳入；云端收藏已裁剪）

* **能力位**：`PluginCapability` 纳入 `"comments"`，移除 `"cloud_favorites"`（所有收藏均由本地书架统一管理，Phase 2 提供 WebDAV 同步/备份）。
* **接口范围**：`getComments`、`getChapterComments`（可选）、`postComment`（可选）、`likeComment`（可选）。
* **富文本安全模型**：评论内容采用受限的 `CommentSegment[]`（文本 / 链接 / 折叠剧透 / 附带图片）或纯文本，**严禁透传任意完整 HTML 页面**。

### 3.3 Desktop Rust `wry` 独立 WebView Sidecar 协议

Desktop 端由 `:core-webview` 按需拉起轻量级 Rust `wry` 子进程（`miori-webview-helper`，调用系统原生 WebView2 / WKWebView / WebKitGTK）：
* **JSON-RPC over stdin/stdout 三种任务模式**：
  1. `solve_challenge`：打开 `url` + 透传 `userAgent` -> 捕获 `cf_clearance`（或目标 Cookie 集合 / 用户确认）-> 返回 `{ cookies, userAgent, finalUrl }`。
  2. `login_cookies`：打开 `loginUrl` -> 监测 `targetDomain` 下 `requiredCookies` 全部就绪 -> 返回 `{ cookies }`。
  3. `oauth2_pkce`：打开 `authUrl` -> 拦截导航 URL 匹配 `callbackUrlPrefix`（如 `pixiv://account/login`）-> 直接回传完整回调 URL 给宿主。

### 3.4 本地漫画目录识别规范

1. **目录层级**：本地库根目录 -> **一级子目录 = 漫画作品**；内部直接是图片 = 单话漫画；内部含二级子目录或 `.cbz` / `.zip` = 多章节漫画。
2. **Sidecar 元数据**：优先识别 `cover.{jpg,jpeg,png,webp}` 与 `ComicInfo.xml` / `details.json`。
3. **排序与过滤**：自然数字排序（Natural Sort）；自动忽略 `.` 开头隐藏文件、`__MACOSX`、`Thumbs.db`、`.DS_Store`。
4. **性能**：异步后台索引扫描 + 数据库元数据持久化缓存；Android 端支持 SAF 及可选全盘存储权限极速模式。

---

## 4. 6 大标杆源分批验收路线图

* **Step 0 (Spike 探针 — 精简 6 模块起步)**：仅初始化 `:androidApp`、`:desktopApp`、`:shared`、`:core:model`、`:plugin:engine`、`:plugin:cli` 六个核心模块（Android + Windows Desktop 启动 Miuix 壳 + `quickjs-kt` 跑通 `HostContext` + `miori-cli` 跑通 Demo 插件）。
* **Phase 1A**：本地文件夹/CBZ + 漫画阅读器 + 外部源仓跑通 **禁漫天堂 (JM)、拷贝漫画、nHentai** + Desktop Rust `wry` Helper。
* **Phase 1B**：外部源仓跑通 **E-Hentai/ExHentai、PicaComic、Pixiv** + 评论区 + 完整筛选抽屉。
* **Phase 2**：网络小说源 + Compose 纵向流式图文阅读器 + WebDAV 备份 + Tracker。
* **Phase 3**：本地 EPUB/TXT + 自研分页排版引擎 + iOS 适配。
