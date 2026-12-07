# Workspace Agent Guidelines (`AGENTS.md`)

This document defines mandatory engineering, naming, architecture, documentation, and version-control rules for every contributor and AI agent working in this repository.

---

## 1. Naming & De-Branding Conventions

1. **No brand prefixes in filenames or code symbols**:
   - Do **not** prefix Kotlin, SQLDelight, TypeScript, or Rust filenames, classes, interfaces, functions, composables, ViewModels, themes, or database schemas with the brand name (`Miori`).
   - Prefer clear, domain-neutral engineering names:
     - `App` (not `MioriApp`), `AppDatabase` (not `MioriDatabase`), `ContractJson` (not `MioriJson`), `PluginException` (not `MioriPluginException`), `SourcePlugin` (not `MioriPlugin`), `AppShellViewModel`, `LocalComicImageLoader`, `Theme.App`.
2. **Permitted brand boundaries**:
   - Package & Maven namespaces (`com.miori.*`), Android `applicationId` (`com.miori.app`), Gradle `rootProject.name`, user-facing product title (`Miori`), user data directory/database paths (`~/.miori/miori.db`, `~/.miori/downloads`), and TypeScript SDK npm package scope (`@miori/plugin-sdk`).
3. **No internal planning/milestone labels in code or Git history**:
   - Never embed roadmap or phase tags (`Step 0`, `Phase 1`, `Phase 1A`, `Phase 2`, `Spike`, `WIP`) into source code comments, UI copy, app version names, documentation headings, or Git commit messages.

---

## 2. Architecture & Build Guardrails

1. **Official AGP 9 + KMP module layout**:
   - Keep runnable platform entry points (`androidApp`, `desktopApp`, reserved `iosApp`) strictly decoupled from the shared KMP library (`shared`, applying `com.android.kotlin.multiplatform.library`) and domain/feature modules (`core/*`, `plugin/*`, `feature/*`).
   - Do not reintroduce deprecated `composeApp` monolithic setups or `kotlin-android` inside `androidApp` (AGP 9 has built-in Kotlin support).
2. **Toolchain & KMP purity**:
   - Target **JDK 21** (`jvmToolchain(21)`), **Gradle 9.4.1**, **AGP 9.2.1**, **Kotlin 2.5.0**, **CMP 1.13.0**, **Miuix `0.9.5-rc05`**, `compileSdk 37.2`, `minSdk 26`.
   - Keep `commonMain` free of JVM-only APIs (`java.io.*`, `java.util.zip.*`, `okhttp3.*`) so iOS support remains clean (`okio`, `kotlinx-datetime`, `cryptography-kotlin`, `ksoup`, `ktor`, `coil3`, `sqldelight`).
3. **UI & State Management**:
   - Follow UDF / lightweight MVI: single `@Immutable` `StateFlow` per screen, `sealed interface Action`, `Channel<Effect>`, Koin DI, and SQLDelight offline-first SSOT.
   - Keep `:plugin:engine` strictly UI-free so `:plugin:cli` runs the exact same runtime on JVM.
   - Remember SQLDelight uses SQLite 3.18 dialect (`minSdk 26`): never write `ON CONFLICT (...) DO UPDATE`; use grouped `INSERT OR IGNORE ...; UPDATE ...;` or `INSERT OR REPLACE` on leaf tables.
4. **Credential hygiene**:
   - Never commit personal account credentials, passwords, or private session cookies/tokens into Git. Real third-party source plugins live under `plugins/` (indexed by `plugins/repo.json`) and use runtime `AuthScheme` / `WebView` flows for user authentication.

---

## 3. Git Workflow & Verification Gate

1. **Logical grouping & Conventional Commits**:
   - Group each commit around a single cohesive concern (`<type>(<scope>): <concise imperative summary>`).
   - Allowed types: `feat`, `fix`, `refactor`, `docs`, `test`, `build`, `chore`, `perf`, `style`.
2. **Mandatory verification gate before committing**:
   - Always ensure JDK 21 is on `PATH` on Windows shells before running Gradle:
     ```powershell
     $env:JAVA_HOME = "D:\DevCache\jdk\jdk-21.0.12.1+1"
     $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
     ```
   - Run tests & platform builds:
     ```powershell
     ./gradlew :core:model:jvmTest :core:database:jvmTest :core:network:jvmTest :core:image:jvmTest :core:webview:jvmTest :plugin:engine:jvmTest :feature:comic:jvmTest :feature:browse:jvmTest :shared:desktopTest
     ./gradlew :desktopApp:compileKotlinDesktop :androidApp:assembleDebug
     ./gradlew :plugin:cli:run --args="test plugin/plugin-sdk-ts/examples/demo_comic_source.js"
     ```
   - When modifying `native/webview-helper`, also run:
     ```powershell
     cargo test --manifest-path native/webview-helper/Cargo.toml
     ```

---

## 4. Documentation Map

- [README.md](./README.md) — Project overview, feature matrix, module layout, quick start.
- [docs/README.md](./docs/README.md) — Documentation hub organized by contributor role.
- [docs/prd.md](./docs/prd.md) — Functional product requirements, priorities, and explicit non-goals.
- [docs/roadmap.md](./docs/roadmap.md) — Versioned delivery roadmap (`v0.1` through `v1.0` and beyond).
- [docs/ui-design.md](./docs/ui-design.md) — Miuix `0.9.5-rc05` UI/UX specification, breakpoints, matrix grid, and Desktop input rules.
- [docs/architecture.md](./docs/architecture.md) — Module graph, UDF/MVI data flow, plugin sandbox, and download pipeline diagrams.
- [docs/development.md](./docs/development.md) — Toolchain matrix, platform setup, build/test commands, and known library gotchas.
- [docs/database.md](./docs/database.md) — SQLDelight ER schema, version migrations (`1.sqm`–`2.sqm`), and migration rules.
- [docs/plugin-development.md](./docs/plugin-development.md) — `@miori/plugin-sdk` authoring guide, filters, image transforms, auth, repo index, and CLI testing.
- [docs/agent-skills.md](./docs/agent-skills.md) — Inventory and provenance of installed AI agent skills.
- [docs/RFC-001-architecture-and-plugin-contract.md](./docs/RFC-001-architecture-and-plugin-contract.md) — Frozen architecture & contract specification.

---

## 5. Installed Workspace Agent Skills (`.agents/skills/`)

| Skill | Origin | Focus |
| :--- | :--- | :--- |
| `jetpack-compose-performance` | Official (`android/skills`) | Compose stability, recomposition avoidance, lazy layout performance |
| `adaptive` | Official (`android/skills`) | Adaptive responsive UI layouts for mobile and large screens |
| `agp-9-upgrade` | Official (`android/skills`) | AGP 9 DSL, built-in Kotlin, and KMP Android library rules |
| `kotlin-tooling-agp9-migration` | Official (`Kotlin/kotlin-agent-skills`) | JetBrains Kotlin + AGP 9 & KMP build migration guidance |
| `systematic-debugging` | Community (`obra/superpowers`) | Root-cause analysis & disciplined bug reproduction before fixes |
| `test-driven-development` | Community (`obra/superpowers`) | Red-green-refactor cycle & clean unit test design |
| `verification-before-completion` | Community (`obra/superpowers`) | Evidence-first build/test verification before claiming completion |
| `doc-coauthoring` | Official (`anthropics/skills`) | Structured technical spec and documentation drafting workflow |
| `coding-guidelines` | Community (`actionbook/rust-skills`) | Idiomatic Rust error handling, ownership, and safety rules |
| `miuix-components` | Community (`limczhh/miuix-skill`) | Miuix `0.9.5-rc05` APIs, `miuix-glass`, `miuix-icons-symbol`, `miuix-nav` & migrations |
| `miuix-guidelines` | Community (`limczhh/miuix-skill`) | HyperOS-style Miuix layout rules, shell architecture, overlays & glass adoption |
| `kmp-miuix-feature` | Project-local | Adding KMP + Compose + Miuix `0.9.5-rc05` features with Koin DI & UDF |
| `sqldelight-schema-evolution` | Project-local | Evolving `AppDatabase.sq` + `*.sqm` safely under SQLite 3.18 |
| `plugin-contract-authoring` | Project-local | Updating `@miori/plugin-sdk`, QuickJS bridge, and `:plugin:cli` tests |
