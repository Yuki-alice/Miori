# Agent Skills Catalog

Workspace skills live under `.agents/skills/<name>/SKILL.md` using the open Agent Skills format, compatible with **Antigravity**, **Claude Code**, **Codex CLI**, **Cursor**, and **JetBrains AI Agent (ACP)**.

Root instructions are loaded from [AGENTS.md](../AGENTS.md).

---

## 1. Installed Upstream Official & Community Skills

All upstream skills are pinned to explicit 2026 commit revisions from official vendor or widely adopted Apache-2.0 / MIT repositories:

| Skill | Directory | Upstream Repo | Pinned Commit | License | Purpose |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `jetpack-compose-performance` | [SKILL.md](../.agents/skills/jetpack-compose-performance/SKILL.md) | `android/skills` (Google) | `34c494c` | Apache-2.0 | Compose stability, recomposition minimization, lazy list/grid tuning |
| `adaptive` | [SKILL.md](../.agents/skills/adaptive/SKILL.md) | `android/skills` (Google) | `34c494c` | Apache-2.0 | Responsive phone/tablet/desktop layout & keyboard/mouse adaptation |
| `agp-9-upgrade` | [SKILL.md](../.agents/skills/agp-9-upgrade/SKILL.md) | `android/skills` (Google) | `34c494c` | Apache-2.0 | AGP 9 DSL, built-in Kotlin, and plugin compatibility rules |
| `kotlin-tooling-agp9-migration` | [SKILL.md](../.agents/skills/kotlin-tooling-agp9-migration/SKILL.md) | `Kotlin/kotlin-agent-skills` (JetBrains) | `087f568` | Apache-2.0 | Official JetBrains AGP 9 + KMP library/app split practices |
| `systematic-debugging` | [SKILL.md](../.agents/skills/systematic-debugging/SKILL.md) | `obra/superpowers` | `22f0b46` | MIT | Root-cause tracing and reproduction discipline before patching |
| `test-driven-development` | [SKILL.md](../.agents/skills/test-driven-development/SKILL.md) | `obra/superpowers` | `22f0b46` | MIT | Red-green-refactor cycle and clean test design |
| `verification-before-completion` | [SKILL.md](../.agents/skills/verification-before-completion/SKILL.md) | `obra/superpowers` | `22f0b46` | MIT | Fresh test/build evidence check before reporting completion |
| `doc-coauthoring` | [SKILL.md](../.agents/skills/doc-coauthoring/SKILL.md) | `anthropics/skills` (Anthropic) | `c82f95b` | Apache-2.0 | Structured technical spec and documentation drafting workflow |
| `coding-guidelines` | [SKILL.md](../.agents/skills/coding-guidelines/SKILL.md) | `actionbook/rust-skills` | `5c40d3a` | MIT | Idiomatic Rust style, error handling, ownership, and safety |
| `miuix-components` | [SKILL.md](../.agents/skills/miuix-components/SKILL.md) | `limczhh/miuix-skill` | `9098b23` | MIT | Miuix `0.9.5-rc05` component catalog, `miuix-glass`, `miuix-icons-symbol`, `miuix-nav`, and migration rules |
| `miuix-guidelines` | [SKILL.md](../.agents/skills/miuix-guidelines/SKILL.md) | `limczhh/miuix-skill` | `9098b23` | MIT | HyperOS-style Miuix page shell, `HorizontalPager`, overlays, and Glass adoption rules |

---

## 2. Project-Specific Workflow Skills

| Skill | Directory | Scope |
| :--- | :--- | :--- |
| `kmp-miuix-feature` | [SKILL.md](../.agents/skills/kmp-miuix-feature/SKILL.md) | AGP 9 KMP feature module setup, UDF/MVI conventions, Miuix `0.9.5-rc05`, Koin DI wiring, de-branding checks |
| `sqldelight-schema-evolution` | [SKILL.md](../.agents/skills/sqldelight-schema-evolution/SKILL.md) | SQLite 3.18 dialect rules, `N.sqm` authoring, data preservation invariants, Desktop/Android migrations |
| `plugin-contract-authoring` | [SKILL.md](../.agents/skills/plugin-contract-authoring/SKILL.md) | `@miori/plugin-sdk` `.d.ts` <-> `core/model` <-> `QuickJsPluginSession` sync and `:plugin:cli` testing |

---

## 3. Updating Upstream Skills

To refresh an upstream skill to a newer commit, inspect its contents via `gh api` (verify license compatibility and frontmatter `name` parity), re-download its `SKILL.md` and `references/`, and update the pinned short SHA in this table.
