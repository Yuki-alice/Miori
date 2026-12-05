# Workspace Agent Guidelines (`agent.md`)

This document defines mandatory engineering, naming, architecture, and version-control rules for every contributor and AI agent working in this repository.

---

## 1. Naming & De-Branding Conventions

1. **No brand prefixes in filenames or code symbols**:
   - Do **not** prefix Kotlin/SQLDelight/TypeScript filenames, classes, interfaces, functions, composables, ViewModels, themes, or database schemas with the brand name (`Miori`).
   - Prefer clear, domain-neutral engineering names:
     - `App` (not `MioriApp`), `AppDatabase` (not `MioriDatabase`), `ContractJson` (not `MioriJson`), `PluginException` (not `MioriPluginException`), `SourcePlugin` (not `MioriPlugin`), `AppShellViewModel`, `LocalComicImageLoader`, `Theme.App`.
2. **Permitted brand boundaries**:
   - Package & Maven namespaces (`com.miori.*`), Android `applicationId` (`com.miori.app`), Gradle `rootProject.name`, user-facing product title (`Miori`), user data directory/database filename (`~/.miori/miori.db`), and TypeScript SDK npm package scope (`@miori/plugin-sdk`).
3. **No internal planning/milestone labels in code or Git history**:
   - Never embed roadmap or phase tags (`Step 0`, `Phase 1`, `Phase 1A`, `Phase 2`, `Spike`, `WIP`) into source code comments, UI strings, app version names, or Git commit messages.

---

## 2. Architecture & Build Guardrails

1. **Official AGP 9 + KMP module layout**:
   - Keep runnable platform entry points (`androidApp`, `desktopApp`, reserved `iosApp`) strictly decoupled from the shared KMP library (`shared`, applying `com.android.kotlin.multiplatform.library`) and domain/feature modules (`core/*`, `plugin/*`, `feature/*`).
   - Do not reintroduce deprecated `composeApp` monolithic setups or `kotlin-android` inside `androidApp` (AGP 9 has built-in Kotlin support).
2. **Toolchain & KMP purity**:
   - Target **JDK 21** (`jvmToolchain(21)`), **Miuix `0.9.4`**, `compileSdk 37.1`, `minSdk 26`.
   - Keep `commonMain` free of JVM-only APIs (`java.io.*`, `java.util.zip.*`, `okhttp3.*`) so iOS support can be enabled without architectural rewrites.
3. **UI & State Management**:
   - Follow UDF / lightweight MVI: single `@Immutable` `StateFlow` per screen, `sealed interface Action`, `Channel<Effect>`, Koin DI, and SQLDelight offline-first SSOT.
   - Keep `:plugin:engine` strictly UI-free so `:plugin:cli` runs the exact same runtime on JVM.
4. **Compliance boundary**:
   - Never commit copyrighted or NSFW site scrapers, source URLs, or credentials into this repository. Third-party sources belong in external repositories loaded via index JSON.

---

## 3. Git Workflow & Commit Standards

1. **Logical grouping**:
   - Group each commit around a single cohesive concern (repository setup, Gradle build, specification/SDK, model, database, plugin runtime/CLI, feature module, app shells).
   - Never bundle unrelated refactors, formatting sweeps, and new features into one monolithic commit.
2. **Conventional Commits format**:
   - Format: `<type>(<scope>): <concise imperative summary>`
   - Allowed types: `feat`, `fix`, `refactor`, `docs`, `test`, `build`, `chore`, `perf`, `style`.
   - **Prohibited**: Phase/milestone names (`Phase 1A`, `Step 0`, etc.) and vague messages (`update`, `misc`, `changes`).
3. **Verification gate**:
   - Run relevant unit tests (`:core:model:jvmTest`, `:core:database:jvmTest`, `:feature:comic:jvmTest`, `:plugin:engine:jvmTest`), multiplatform builds (`:desktopApp:compileKotlinDesktop`, `:androidApp:assembleDebug`), and CLI checks before committing.
