---
name: kmp-miuix-feature
description: >-
  Guides adding or modifying Kotlin Multiplatform, Compose Multiplatform, and Miuix 0.9.4
  features in this repository with proper AGP 9 module boundaries, UDF state management,
  Koin DI wiring, de-branding compliance, and JDK 21 Gradle verification. Use when building
  new screens, ViewModels, or KMP feature modules.
---

# KMP + Compose + Miuix Feature Workflow

Follow this project runbook whenever adding or modifying UI screens, ViewModels, or KMP feature modules.

## 1. Enforce Module & Platform Guardrails

1. Keep **brand prefixes out of symbols and filenames**: never name new files/classes/composables/ViewModels `Miori*` (see [AGENTS.md](../../../AGENTS.md)).
2. Keep `commonMain` free of JVM-only APIs (`java.io.*`, `java.util.zip.*`, `okhttp3.*`). Use `okio`, `kotlinx-datetime`, `ktor-client-core`, `ksoup`, and `cryptography-kotlin`.
3. Configure any new `:feature:<name>` module `build.gradle.kts` like [feature/browse/build.gradle.kts](../../../feature/browse/build.gradle.kts):
   - Apply `com.android.kotlin.multiplatform.library` with `android { namespace = "com.miori.feature.<name>"; buildToolsVersion = ...; compileSdk { ... }; minSdk = ... }` inside `kotlin { ... }`.
   - Use `jvmToolchain(21)`.

## 2. Implement Presentation Using Project UDF Conventions

1. Separate pure UI composables (`<Feature>Screen`) from state holders (`<Feature>ViewModel`).
2. Expose:
   - `@Immutable data class <Feature>UiState(...)` via `StateFlow`.
   - `sealed interface <Feature>Action` for user intents.
   - `sealed interface <Feature>Effect` via `Channel(Channel.BUFFERED)` for one-off toasts or navigation.
3. Combine SQLDelight repository `Flow`s directly in ViewModels (`stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ...)`).
4. Stick to verified Miuix `0.9.4` APIs already used in [shared/src/commonMain/kotlin/com/miori/shared/App.kt](../../../shared/src/commonMain/kotlin/com/miori/shared/App.kt) and [feature/browse](../../../feature/browse/src/commonMain/kotlin/com/miori/feature/browse/filter/FilterSheet.kt):
   - Use `MiuixTheme.colorScheme` / `MiuixTheme.textStyles`.
   - For tri-state checkboxes, use Miuix native `Checkbox(state = ToggleableState.On | Off | Indeterminate, ...)`.
   - For remote and local covers alike, pass `LibraryMediaRecord.toCoilCoverModel()` / `HistoryRecord.toCoilCoverModel()` (from [MediaCoverModel.kt](../../../feature/comic/src/commonMain/kotlin/com/miori/feature/comic/local/MediaCoverModel.kt)) to Coil `AsyncImage`.

## 3. Register Dependencies & Routes

1. Bind new repositories, use cases, and ViewModels inside [AppModule.kt](../../../shared/src/commonMain/kotlin/com/miori/shared/di/AppModule.kt). Wrap nullable route arguments in non-null route parameter data classes for Koin `parametersOf(...)`.
2. Add any new routes to `ShellRoute` and `AppShellAction` in [AppShellViewModel.kt](../../../shared/src/commonMain/kotlin/com/miori/shared/shell/AppShellViewModel.kt) and render them in [App.kt](../../../shared/src/commonMain/kotlin/com/miori/shared/App.kt).
3. In unit tests constructing repositories with `advanceUntilIdle()`, pass `testDispatcher` as the repository's `ioDispatcher`.

## 4. Verify Before Finishing

Always ensure JDK 21 is active before running Gradle:

```powershell
$env:JAVA_HOME = "D:\DevCache\jdk\jdk-21.0.12.1+1"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
./gradlew :feature:<name>:jvmTest :shared:desktopTest :desktopApp:compileKotlinDesktop :androidApp:assembleDebug
```
