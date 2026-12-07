# Development & Build Guide

This runbook documents the verified toolchain versions, environment setup, build/test commands, and platform implementation notes for working in this repository.

---

## 1. Verified Toolchain & Dependency Matrix

Sources of truth: [gradle/libs.versions.toml](../gradle/libs.versions.toml) and [native/webview-helper/Cargo.toml](../native/webview-helper/Cargo.toml).

| Component | Version | Notes |
| :--- | :--- | :--- |
| **JDK** | **21 LTS** | `jvmToolchain(21)` across all Kotlin/Android modules |
| **Gradle** | **9.4.1** | Wrapper configured in `gradle/wrapper/gradle-wrapper.properties` |
| **AGP** | **9.2.1** | Built-in Kotlin in `:androidApp`; `com.android.kotlin.multiplatform.library` in KMP libs |
| **Kotlin / CMP** | **2.5.0 / 1.13.0** | K2 compiler; Compose Compiler plugin `2.5.0` |
| **Android SDK** | `compileSdk 37.2`, `targetSdk 36`, `minSdk 26` | `buildToolsVersion "37.0.0"`; `android.suppressUnsupportedCompileSdk=37.2` in `gradle.properties` |
| **Miuix KMP** | **0.9.5-rc05** | `miuix-ui`, `miuix-preference`, `miuix-icons-symbol`, `miuix-material`, `miuix-glass`, `miuix-nav` |
| **Image & Zoom** | **Coil `3.5.0`** + **`zoomimage-compose-coil3 1.7.0`** | Unified local/archive/remote loader + subsampling zoom |
| **Database** | **SQLDelight `2.4.1`** | SQLite 3.18 dialect (`minSdk 26`) |
| **Network / DI** | **Ktor `3.6.2`** / **Koin `4.2.2`** | `ktor-client-okhttp` (Android), `ktor-client-cio` (JVM), `ktor-client-mock` (tests) |
| **Plugin Runtime** | **`quickjs-kt 1.1.0`**, **`ksoup 0.2.6`**, **`cryptography-kotlin 0.6.0`** | JS sandbox, HTML/XML parser, cross-platform crypto |
| **Files & Misc** | **`filekit 0.17.1`**, **`okio 3.18.2`**, **`kotlinx-datetime 0.8.0`**, **`kermit 2.2.0`** | SAF/Desktop file pickers, zip & atomic IO, time, logging |
| **Rust Sidecar** | **Rust (`edition = 2021`)**, **`tao 0.34`**, **`wry 0.53`** | Lightweight Desktop WebView helper binary |

---

## 2. Environment Setup (Windows)

Ensure **JDK 21** is active on `PATH` in your shell before invoking `./gradlew`:

```powershell
$env:JAVA_HOME = "D:\DevCache\jdk\jdk-21.0.12.1+1"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
java -version
```

> Local machine paths belong in git-ignored `local.properties` (for example `sdk.dir=...`). Never commit `local.properties`.

---

## 3. Daily Commands

### Unit Tests Across All Modules

```powershell
./gradlew :core:model:jvmTest :core:database:jvmTest :core:network:jvmTest :core:image:jvmTest :core:webview:jvmTest :plugin:engine:jvmTest :feature:comic:jvmTest :feature:browse:jvmTest :shared:desktopTest
```

### Desktop App (Run & Build)

```powershell
./gradlew :desktopApp:compileKotlinDesktop
./gradlew :desktopApp:run
```

If you need WebView challenge/OAuth2 flows on Desktop during development, build the Rust sidecar in release mode first so `WrySidecarWebViewBroker` locates `native/webview-helper/target/release/webview-helper.exe`:

```powershell
cargo test --manifest-path native/webview-helper/Cargo.toml
cargo build --manifest-path native/webview-helper/Cargo.toml --release
```

### Android Debug APK

```powershell
./gradlew :androidApp:assembleDebug
```

Output APK is written under `androidApp/build/outputs/apk/debug/`.

### Plugin CLI

```powershell
./gradlew :plugin:cli:run --args="validate plugin/plugin-sdk-ts/examples/demo_comic_source.js"
./gradlew :plugin:cli:run --args="test plugin/plugin-sdk-ts/examples/demo_comic_source.js"
```

---

## 4. Verified Implementation Notes & Library Pitfalls

Keep these project-verified behaviors in mind when modifying or extending modules:

1. **AGP 9 KMP Library DSL**: Module `build.gradle.kts` files use `android { ... }` directly inside `kotlin { ... }` (not deprecated `androidLibrary`), and `:androidApp` omits `kotlin-android`.
2. **SQLDelight SQLite 3.18 Dialect**: `ON CONFLICT (...) DO UPDATE` fails SQLDelight compilation. Use grouped `INSERT OR IGNORE ...; UPDATE ...;` (so primary keys and cascading foreign keys are preserved) or `INSERT OR REPLACE` strictly on child/leaf tables (`reading_history`, `reader_preference`, `plugin_kv`, `chapter_download`).
3. **QuickJS Async Bridge**: Evaluating a function that returns a JS `Promise` in `quickjs-kt` yields a Promise handle string in script mode; all async plugin calls must go through `__host_invoke_to_host` + `CompletableDeferred` (`onInvokeSuccess` / `onInvokeError`). Structured errors thrown from `HostHttpBridge` (`PLUGIN_ERR::<CODE>::...`) are decoded back into `PluginException` in `QuickJsPluginSession.mapPluginThrowable`.
4. **`FileKit 0.17.1`**: `rememberFilePickerLauncher` takes `type = FileKitType.File(extensions = listOf("js"))` and picked `PlatformFile` instances provide `suspend fun readString()`. `rememberDirectoryPickerLauncher` takes no `title` string argument directly.
5. **Miuix `0.9.5-rc05`**: Native `Checkbox(state: ToggleableState, ...)` directly supports tri-state checkboxes (`On` / `Off` / `Indeterminate`) used by `FilterSheetOverlay`. Icons use `miuix-icons-symbol` (`MiuixIcons.Symbol.*`) and Glass chrome uses `miuix-glass`.
6. **Rust `tao 0.34`**: Uses `tao::platform::run_return::EventLoopExtRunReturn::run_return` instead of `EventLoop::run` (`-> !`) so `webview-helper` exits cleanly and prints JSON to `stdout`.
7. **`kotlinx-datetime 0.8.0`**: Convert epoch milliseconds via `kotlin.time.Instant.fromEpochMilliseconds(ts).toLocalDateTime(TimeZone.currentSystemDefault()).date`, and format ISO dates with `date.toString()`.
8. **Dispatchers in Tests**: `LibraryRepository`, `PluginRepository`, and `DownloadRepository` accept `ioDispatcher: CoroutineDispatcher = Dispatchers.IO`. Pass `testDispatcher` in ViewModel unit tests that rely on `advanceUntilIdle()`.
