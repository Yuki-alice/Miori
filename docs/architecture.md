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
    Shared --> PluginEngine[":plugin:engine"]
    Shared --> CoreWebView[":core:webview"]

    FeatureBrowse --> PluginEngine
    FeatureBrowse --> FeatureComic
    FeatureComic --> CoreImage[":core:image"]
    FeatureComic --> CoreDatabase[":core:database"]
    FeatureComic --> CoreNetwork[":core:network"]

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
- **`:core:network`** (KMP Android + JVM): Ktor Client wrapped by `ManagedNetworkClient` (`PersistentCookieStore`, `TokenBucketRateLimiter`, `HttpResponseCache`, `CloudflareDetector`, `downloadBytesWithFallback`).
- **`:core:image`** (KMP Android + JVM): Declarative `ImageTransformPipeline` (pre-decode `AesDecrypt`/`XorDecrypt` followed by `VerticalTileReverse`, `GridBlit`, `Crop`) integrated into Coil 3 via `RemoteImageRequestFetcher`.
- **`:core:webview`** + **`native/webview-helper`**: Platform `WebViewBroker` (`AndroidWebViewBroker` + `WrySidecarWebViewBroker` spawning the Rust `tao` + `wry` process).
- **`:plugin:engine`** & **`:plugin:cli`** (UI-free KMP + JVM CLI): `QuickJsPluginSession` (single-threaded `limitedParallelism(1)`), `HostHttpBridge`, `HostHtmlBridge` (Ksoup), `HostCryptoBridge` (`cryptography-kotlin`), `DatabaseHostStorageBridge`, `PluginManager`, `ExecutePluginWithRecoveryUseCase`.
- **`:feature:comic`** (KMP Compose + Miuix): Local library scanner (`LocalFileAccessor`, `ComicMetadataParser`, `NaturalOrderComparator`), `LocalComicImageLoader`, `TapZoneResolver`, and unified `ComicReaderScreen`/`ComicReaderViewModel` supporting local, direct remote, and lazy-resolved pages.
- **`:feature:browse`** (KMP Compose + Miuix): `BrowseHubScreen`/`BrowseHubViewModel` (Installed sources, concurrent global search, external repo subscriptions & `.js` install), `SourceBrowseScreen`/`SourceBrowseViewModel` (`FeedDef` + dual cursor/page pagination), `FilterSheetOverlay`, `PluginSettingsDialog`, `PluginAuthDialog`.
- **`:shared`** (KMP Library): Koin DI assembly ([AppModule.kt](../shared/src/commonMain/kotlin/com/miori/shared/di/AppModule.kt)), adaptive navigation shell ([App.kt](../shared/src/commonMain/kotlin/com/miori/shared/App.kt)), `LibraryScreen`, `UpdatesScreen`, `ComicDetailScreen`, `HistoryScreen`, `SettingsScreen`, `CheckLibraryUpdatesUseCase`, `ChapterDownloadManager`, and `CompositeChapterPageLoader`.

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

---

## 4. Non-Negotiable Architectural Invariants

1. **Zero JVM APIs in `commonMain`**: Never import `java.io.*`, `java.net.*`, `java.util.zip.*`, or `okhttp3.*` in `commonMain`. Use `okio`, `ktor-client-core`, `cryptography-kotlin`, `ksoup`, and `kotlinx-datetime`.
2. **Single-Threaded QuickJS**: All QuickJS calls in `QuickJsPluginSession` must run on its dedicated `Dispatchers.Default.limitedParallelism(1)` dispatcher to guarantee C-level memory safety.
3. **UI-Free `:plugin:engine`**: `:plugin:engine` must never depend on Compose or Android UI frameworks so `:plugin:cli` runs the exact production bridge on headless JVM.
4. **Offline-First Truth**: Favorites (`in_library`), categories, reading history, per-comic reader preferences, and update discovery timestamps live exclusively in SQLDelight (`AppDatabase`).
