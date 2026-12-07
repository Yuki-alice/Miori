# Miori

A cross-platform comic and novel reader built with **Kotlin Multiplatform (KMP)**, **Compose Multiplatform (CMP)**, **Miuix `0.9.5-rc05`**, an embedded **QuickJS (`quickjs-kt`)** TypeScript plugin sandbox, a native image-transform pipeline, and a lightweight **Rust + `wry`** Desktop WebView sidecar.

---

## Highlights

- **Android & Desktop First-Class (iOS Architecture-Reserved)**: Clean AGP 9 + KMP module layout with `commonMain` kept free of JVM-only APIs (`okio`, `ktor`, `coil3`, `sqldelight`, `cryptography-kotlin`, `ksoup`, `filekit`).
- **Miuix HyperOS-Inspired UI**: Responsive `NavigationBar` on compact screens and `NavigationRail` on wide/desktop viewports, declarative theming (`System` / `Light` / `Dark`), and native adaptive grids.
- **Mihon-Grade Discovery & Reader**:
  - 4 comic reading modes (`LTR`, `RTL`, `VERTICAL_PAGER`, `WEBTOON`) powered by `panpf/zoomimage` (`CoilZoomAsyncImage`) with double-page spreads, lookahead preloading, configurable tap zones, keyboard navigation, and per-comic setting overrides.
  - EPUB, TXT, and plugin novels share a reader with continuous scroll, horizontal pagination, text settings, and an illustration lightbox.
  - Declarative multi-type filters (`Header`, `Separator`, `Text`, `CheckBox`, `TriState`, `Select`, `MultiSelect`, `Sort`, `Group`), feeds, global multi-source search, namespaced clickable tags, comments (`Text`/`Link`/`Spoiler`/`Image`), and recommendations.
- **Offline-First SQLDelight SSOT**:
  - Local library scanner (directories + `.cbz`/`.zip`, `ComicInfo.xml` & `details.json`, natural sort, Android SAF & Desktop filesystem).
  - Custom categories, unified reading history, update timeline tracking (`discovered_at`), and atomic resumable offline chapter download caching (`ImageTransformPipeline` pre-applied on disk).
- **Isolated Plugin Runtime + Tooling**:
  - TypeScript contract (`@miori/plugin-sdk`) with native Ksoup HTML parsing, token-bucket rate limiting, HTTP cache policies, cryptography, persistent `plugin_kv`, Cloudflare recovery via platform `WebViewBroker`, and standalone JVM `:plugin:cli` validation.

---

## Capability Status

| Domain | Implemented | Planned |
| :--- | :--- | :--- |
| **Local Library** | Directory & `.cbz`/`.zip` scanner, natural order sort, `ComicInfo.xml` / `details.json`, Android SAF + Desktop paths, custom categories | Smart auto-collections |
| **Comic Reader** | `LTR` / `RTL` / `VERTICAL_PAGER` / `WEBTOON`, double-page spreads, `zoomimage` subsampling zoom, tap zones, keyboard nav, global & per-comic settings, two-step lazy resolution & retry | Custom keymap editor |
| **Browse & Plugins** | Repo index JSON subscription, URL / local `.js` / paste install, global concurrent search, all 9 `FilterDef` types, settings & auth dialogs (`Credentials`, `CookieInput`, `WebViewCookie`, `OAuth2Pkce`), Desktop Rust `wry` + Android WebView sidecar | Plugin background update checker |
| **Updates & Cache** | Concurrent library chapter diff checker, date-grouped timeline, background chapter download queue (pause/resume/cancel/delete), instant offline reading from cache, storage stats & clear | WebDAV backup & restore |
| **Novel Reader** | EPUB/TXT import, plugin chapter loading, offline chapter cache, vertical scrolling and horizontal pagination, font and spacing controls, illustration lightbox | |
| **Reading Activity** | Cross-media history, reading progress, daily and per-title reading time, incognito mode | |

---

## Repository Layout

| Path | Role |
| :--- | :--- |
| [androidApp/](./androidApp/build.gradle.kts) | Android application shell (`com.android.application`, AGP 9 built-in Kotlin) |
| [desktopApp/](./desktopApp/build.gradle.kts) | JVM Desktop Compose application shell & native packaging config |
| [iosApp/](./iosApp/README.md) | Reserved iOS shell entry documentation |
| [shared/](./shared/build.gradle.kts) | Shared KMP UI shell, DI wiring ([AppModule.kt](./shared/src/commonMain/kotlin/com/miori/shared/di/AppModule.kt)), library, updates, detail, download manager, and history |
| [core/model/](./core/model/build.gradle.kts) | Pure KMP DTOs, plugin contracts, filter/auth/transform models, and `ContractJson` |
| [core/database/](./core/database/build.gradle.kts) | SQLDelight `2.4.1` schema (`AppDatabase.sq`, `1.sqm`, `2.sqm`) and repositories |
| [core/storage/](./core/storage/build.gradle.kts) | Android SAF and Desktop file and archive access, plus the download cache directory |
| [core/network/](./core/network/build.gradle.kts) | Ktor Client stack: persistent `CookieStore`, token-bucket rate limiter, TTL cache, Cloudflare detector, CDN host failover |
| [core/image/](./core/image/build.gradle.kts) | Native `ImageTransformPipeline` (AES-ECB/CBC, XOR, JM vertical tile reversal, grid blit, crop) + Coil 3 fetcher |
| [core/webview/](./core/webview/build.gradle.kts) | Cross-platform `WebViewBroker` (`AndroidWebViewBroker` + `WrySidecarWebViewBroker`) |
| [native/webview-helper/](./native/webview-helper/Cargo.toml) | Rust `tao` + `wry` standalone Desktop WebView helper binary communicating over JSON-RPC stdio |
| [feature/comic/](./feature/comic/build.gradle.kts) | Local library scanner, natural sort comparator, unified Coil 3 loader, reader screen/ViewModel, lazy page resolution |
| [feature/novel/](./feature/novel/build.gradle.kts) | EPUB/TXT import, shared novel content pipeline, scroll and paged readers |
| [feature/browse/](./feature/browse/build.gradle.kts) | Plugin/repo hub, global search, single-source discovery UI, `FilterSheetOverlay`, plugin settings & auth dialogs |
| [plugin/engine/](./plugin/engine/build.gradle.kts) | UI-free `QuickJsPluginSession`, `PluginManager`, `DatabaseHostStorageBridge`, CF recovery use case |
| [plugin/cli/](./plugin/cli/build.gradle.kts) | JVM command-line validator & smoke tester (`validate`, `test`) |
| [plugin/plugin-sdk-ts/](./plugin/plugin-sdk-ts/package.json) | TypeScript SDK definitions (`src/index.d.ts`) and offline example plugin |
| [docs/](./docs/README.md) | Architecture, development runbook, database schema, plugin SDK guide, and agent skills catalog |
| [.agents/skills/](./docs/agent-skills.md) | Workspace AI coding agent rules & curated skill packs |

---

## Quick Start

### Prerequisites
- **JDK 21 LTS** (verified with Eclipse Temurin / OpenJDK `21.0.12`)
- **Android SDK** (`compileSdk` 37 minor 2 / `buildTools` `37.0.0`, `minSdk` 26) for Android builds
- **Rust toolchain (`cargo`)** only when building `native/webview-helper`

On Windows PowerShell, ensure JDK 21 is active in your shell:

```powershell
$env:JAVA_HOME = "D:\DevCache\jdk\jdk-21.0.12.1+1"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
```

### Run & Verify

```powershell
# Launch Desktop app
./gradlew :desktopApp:run

# Compile Desktop & build Android Debug APK
./gradlew :desktopApp:compileKotlinDesktop :androidApp:assembleDebug

# Run JVM and desktop tests
./gradlew :core:model:jvmTest :core:database:jvmTest :core:network:jvmTest :core:image:jvmTest :core:webview:jvmTest :core:ui:jvmTest :plugin:engine:jvmTest :feature:comic:jvmTest :feature:browse:jvmTest :feature:novel:jvmTest :shared:desktopTest

# Validate & smoke-test a plugin with the CLI
./gradlew :plugin:cli:run --args="test plugin/plugin-sdk-ts/examples/demo_comic_source.js"

# Build & test the Rust Desktop WebView sidecar
cargo test --manifest-path native/webview-helper/Cargo.toml
cargo build --manifest-path native/webview-helper/Cargo.toml --release
```

---

## Documentation

- [Documentation Hub](./docs/README.md)
- [Product Requirements (PRD)](./docs/prd.md)
- [Release Roadmap](./docs/roadmap.md)
- [UI / UX Design Specification](./docs/ui-design.md)
- [Architecture Overview](./docs/architecture.md)
- [Development & Build Guide](./docs/development.md)
- [Database Schema & Migrations](./docs/database.md)
- [Plugin Authoring Guide](./docs/plugin-development.md)
- [Agent Guidelines](./AGENTS.md) & [Agent Skills Catalog](./docs/agent-skills.md)
- [Architecture & Contract Spec (RFC-001)](./docs/RFC-001-architecture-and-plugin-contract.md)

---

## Plugin Ecosystem & Credential Hygiene

Third-party source plugins live under [plugins/](./plugins) (indexed by [plugins/repo.json](./plugins/repo.json)) and can be verified directly via `:plugin:cli` or installed into the app. Personal account credentials, passwords, and private session cookies/tokens must never be committed; user login is handled at runtime through `AuthScheme` and `WebView`.
