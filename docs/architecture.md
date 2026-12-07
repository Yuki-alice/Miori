# Architecture Overview

Miori follows an **official AGP 9 + Kotlin Multiplatform** architecture: thin platform application entry points (`:androidApp`, `:desktopApp`, reserved `iosApp`) depend on `:shared`, which orchestrates feature modules, domain use cases, SQLDelight persistence, Ktor networking, Coil 3 image pipelines, and an isolated QuickJS plugin runtime.

---

## 1. Module Dependency Graph

```mermaid
flowchart TD
    AndroidApp[":androidApp"] --> Shared[":shared"]
    DesktopApp[":desktopApp"] --> Shared

    Shared --> FeatureBrowse[":feature:browse"]
    Shared --> FeatureComic[":feature:comic"]
    Shared --> FeatureNovel[":feature:novel"]
    Shared --> CoreStorage[":core:storage"]
    Shared --> PluginEngine[":plugin:engine"]
    Shared --> CoreWebView[":core:webview"]

    FeatureBrowse --> PluginEngine
    FeatureBrowse --> FeatureComic
    FeatureComic --> CoreImage[":core:image"]
    FeatureComic --> CoreDatabase[":core:database"]
    FeatureComic --> CoreNetwork[":core:network"]
    FeatureComic --> CoreStorage
    FeatureNovel --> CoreStorage
    FeatureComic --> CoreUI[":core:ui"]
    FeatureNovel --> CoreUI
    FeatureNovel --> CoreDatabase
    FeatureNovel --> PluginEngine

    PluginEngine --> CoreDatabase
    PluginEngine --> CoreNetwork
    PluginEngine --> CoreWebView
    PluginEngine --> CoreModel[":core:model"]

    PluginCli[":plugin:cli"] --> PluginEngine
    CoreDatabase --> CoreModel
    CoreNetwork --> CoreModel
    CoreImage --> CoreNetwork
    CoreImage --> CoreModel
    CoreWebView --> CoreModel

    CoreWebView -. JSON-RPC stdio .-> RustSidecar["native/webview-helper (Rust + wry)"]
    PluginEngine -. QuickJS eval .-> PluginSdk["plugin/plugin-sdk-ts (index.d.ts)"]
```

### Module Boundaries

- **`:core:model`** (Pure KMP): Immutable `@Serializable` contract DTOs (`MediaItem`, `MediaDetail`, `Chapter`, `Comment`, `FilterDef`, `FeedDef`, `ImageRequest`, `ImageTransform`, `AuthScheme`, `PluginRepoModels`, `PluginException`). Zero Android/UI/network dependencies.
- **`:core:database`** (KMP Android + JVM): SQLDelight `AppDatabase` (`11` tables), `LibraryRepository`, `PluginRepository`, `DownloadRepository`.
- **`:core:storage`** (KMP Android + JVM) provides file and ZIP reads for local paths and Android SAF URIs. It also supplies the platform download cache directory.
- **`:core:ui`** provides the Compose design system and shared reader support, including viewport observation, volume-key events, and the keep-screen-on effect.
- **`:core:network`** (KMP Android + JVM): Ktor Client wrapped by `ManagedNetworkClient` (`PersistentCookieStore`, `TokenBucketRateLimiter`, `HttpResponseCache`, `CloudflareDetector`, `downloadBytesWithFallback`).
- **`:core:image`** (KMP Android + JVM): Declarative `ImageTransformPipeline` (pre-decode `AesDecrypt`/`XorDecrypt` followed by `VerticalTileReverse`, `GridBlit`, `Crop`) integrated into Coil 3 via `RemoteImageRequestFetcher`.
- **`:core:webview`** + **`native/webview-helper`**: Platform `WebViewBroker` (`AndroidWebViewBroker` + `WrySidecarWebViewBroker` spawning the Rust `tao` + `wry` process).
- **`:plugin:engine`** & **`:plugin:cli`** (UI-free KMP + JVM CLI): `QuickJsPluginSession` (single-threaded `limitedParallelism(1)`), `HostHttpBridge`, `HostHtmlBridge` (Ksoup), `HostCryptoBridge` (`cryptography-kotlin`), `DatabaseHostStorageBridge`, `PluginManager`, `ExecutePluginWithRecoveryUseCase`.
- **`:feature:comic`** owns comic discovery on disk (`ComicFileAccessor`, `ComicMetadataParser`, `NaturalOrderComparator`), the comic image loader, and reading modes for local and remote pages.
- **`:feature:novel`** owns EPUB and TXT import, plugin novel content loading, scrolling, and text pagination. Both readers use the `ChapterCommentsProvider` contract from `:core:model`.
- **`:feature:browse`** (KMP Compose + Miuix): `BrowseHubScreen`/`BrowseHubViewModel` (Installed sources, concurrent global search, external repo subscriptions & `.js` install), `SourceBrowseScreen`/`SourceBrowseViewModel` (`FeedDef` + dual cursor/page pagination), `FilterSheetOverlay`, `PluginSettingsDialog`, `PluginAuthDialog`.
- **`:shared`** assembles Koin dependencies, navigation, and cross-feature workflows. `App.kt` owns the root composition and back stack. `ShellLayout.kt` owns the adaptive layout, and `ShellDestinationContent.kt` connects routes to screens.

---

## 2. Presentation & Domain Architecture

- **UDF / Lightweight MVI**:
  - Every screen exposes a single `StateFlow<XxxUiState>` (`@Immutable`), accepts `onAction: (XxxAction) -> Unit`, and emits one-shot side effects (`ShowMessage`, `OpenTagSearch`, navigation) through `Channel<XxxEffect>(Channel.BUFFERED)`.
  - ViewModels use `state.update { ... }` or `combine(...)` streams directly backed by SQLDelight `Flow` queries.
- **Pragmatic Domain Layer**:
  - Simple reads/writes go directly from ViewModels to Repositories.
  - Cross-cutting multi-step workflows live in dedicated use cases / managers:
    - `ScanLocalLibraryUseCase`: Walks directories & ZIP/CBZ archives and updates SQLDelight atomically.
    - `ExecutePluginWithRecoveryUseCase`: Intercepts `CHALLENGE_REQUIRED`, triggers `WebViewBroker`, imports cookies, and replays once.
    - `CheckLibraryUpdatesUseCase`: Concurrently queries remote in-library media (`Semaphore(3)`), diffs chapters, and preserves `discovered_at`.
    - `ChapterDownloadManager`: Sequentially caches chapters in the background, pre-applies native `ImageTransformPipeline`, and atomically writes page files via `.tmp -> atomicMove`.

---

## 3. Core End-to-End Flows

### 3.1 Plugin Request with Transparent Challenge Recovery

```mermaid
sequenceDiagram
    participant UI as SourceBrowse / Detail
    participant UC as ExecutePluginWithRecoveryUseCase
    participant JS as QuickJsPluginSession
    participant Net as ManagedNetworkClient
    participant WB as WebViewBroker

    UI->>UC: invoke { session.getDetail(...) }
    UC->>JS: invokeRaw("getDetail", args)
    JS->>Net: httpRequest(options)
    Net-->>JS: Challenge detected -> CHALLENGE_REQUIRED(url)
    JS-->>UC: PluginException(CHALLENGE_REQUIRED, url)
    UC->>WB: execute(SolveChallenge(url))
    WB-->>UC: WebViewTaskResult(cookies)
    UC->>Net: cookieStore.importFromWebView(url, cookies)
    UC->>JS: replay session.getDetail(...)
    JS-->>UI: MediaDetail
```

### 3.2 Offline Chapter Download & Reading Resolution

```mermaid
sequenceDiagram
    participant DL as ChapterDownloadManager
    participant JS as QuickJsPluginSession
    participant Net as ManagedNetworkClient
    participant Img as ImageTransformPipeline
    participant FS as Okio FileSystem
    participant DB as DownloadRepository
    participant Loader as CompositeChapterPageLoader

    DL->>JS: getComicPages / resolveComicPage
    DL->>Net: downloadBytesWithFallback(urls, headers)
    Net-->>DL: rawBytes
    DL->>Img: process(rawBytes, transforms)
    Img-->>DL: cleanBytes
    DL->>FS: write(.tmp) + atomicMove(0000.ext)
    DL->>DB: markCompleted(localDir, sizeBytes)

    Note over Loader,FS: Later when user opens chapter
    Loader->>DB: getDownload(chapterId)
    alt status == COMPLETED
        Loader->>FS: list & natural-sort cached images
        Loader-->>UI: ReaderPageItem.Local(...)
    else not downloaded
        Loader->>JS: getComicPages(...) (online stream)
    end
```

Both comic and novel loaders check the completed download before requesting the source. The queue preserves completed files when paused. It validates what is already on disk before resuming, and a missing or invalid cache returns the chapter to a retryable state.

### 3.3 Reading Position

Comic chapters store a page index and novel chapters store a character offset. Both readers enqueue a SQLDelight transaction after a chapter loads and when the settled reading position changes. The transaction updates the chapter and reading history together. A chapter read waits for pending progress writes before restoring its saved position.

Mode switches and viewport changes rebuild the reader layout around the current position. A chapter change discards late position events from the previous chapter. Android and Desktop share the regression cases in [ReaderResumeTest.kt](../shared/src/commonTest/kotlin/com/miori/shared/reader/ReaderResumeTest.kt) and [ReaderViewportResumeTest.kt](../shared/src/commonTest/kotlin/com/miori/shared/reader/ReaderViewportResumeTest.kt).

### 3.4 Source Failures

Discovery, detail, and download screens use the same failure categories for expired sign-in, rate limits, network failures, and source service errors. The download queue also records cache invalidation. When sign-in succeeds, the screen resumes the failed operation, including the submitted query and cursor for discovery pagination.

---

## 4. Non-Negotiable Architectural Invariants

1. **Zero JVM APIs in `commonMain`**: Never import `java.io.*`, `java.net.*`, `java.util.zip.*`, or `okhttp3.*` in `commonMain`. Use `okio`, `ktor-client-core`, `cryptography-kotlin`, `ksoup`, and `kotlinx-datetime`.
2. **Single-Threaded QuickJS**: All QuickJS calls in `QuickJsPluginSession` must run on its dedicated `Dispatchers.Default.limitedParallelism(1)` dispatcher to guarantee C-level memory safety.
3. **UI-Free `:plugin:engine`**: `:plugin:engine` must never depend on Compose or Android UI frameworks so `:plugin:cli` runs the exact production bridge on headless JVM.
4. **Offline-First Truth**: Favorites (`in_library`), categories, reading history, per-comic reader preferences, and update discovery timestamps live exclusively in SQLDelight (`AppDatabase`).
