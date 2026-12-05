# Documentation Hub

Welcome to the documentation index for **Miori**. Choose the guide matching what you are working on:

## By Audience

| Role | Start Here | What You Will Find |
| :--- | :--- | :--- |
| **New Contributors** | [README.md](../README.md) & [Development Guide](./development.md) | Tech stack versions, JDK 21 / Android / Rust setup, test commands, and known library gotchas |
| **App & Feature Engineers** | [Architecture Overview](./architecture.md) & [Database Schema](./database.md) | Module dependencies, UDF/MVI patterns, SQLDelight ER schema, migrations, and download cache flow |
| **Plugin Authors** | [Plugin Development Guide](./plugin-development.md) & [index.d.ts](../plugin/plugin-sdk-ts/src/index.d.ts) | `@miori/plugin-sdk` contract, `HostContext` bridges, filters, native image transforms, auth, CLI tests |
| **AI Coding Agents** | [AGENTS.md](../AGENTS.md) & [Agent Skills Catalog](./agent-skills.md) | Mandatory guardrails, de-branding conventions, verification gate, and installed `.agents/skills/` |

---

## Document Inventory

- [Architecture Overview](./architecture.md) — Module graph, presentation/domain/data layers, challenge recovery, offline chapter cache pipeline.
- [Development Guide](./development.md) — Verified dependency matrix, build/test commands across JVM, Android, Rust, and TypeScript CLI.
- [Database Schema & Migrations](./database.md) — All 11 SQLDelight tables, ER relationships, `1.sqm` & `2.sqm` evolution history, SQLite 3.18 dialect rules.
- [Plugin Development Guide](./plugin-development.md) — Authoring QuickJS plugins with TypeScript contracts, feeds, 9 filter types, and external repositories.
- [Agent Skills Catalog](./agent-skills.md) — Provenance, pinned revisions, licenses, and activation triggers for official, community, and project skills.
- [RFC-001 Architecture & Plugin Contract](./RFC-001-architecture-and-plugin-contract.md) — Frozen baseline architecture specification and design rationale.
