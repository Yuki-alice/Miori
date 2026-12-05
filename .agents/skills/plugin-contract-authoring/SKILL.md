---
name: plugin-contract-authoring
description: >-
  Runbook for extending the @miori/plugin-sdk TypeScript contract, QuickJsPluginSession
  HostContext bindings, native ImageTransform pipelines, or authoring/validating JS source
  plugins with :plugin:cli. Use when modifying plugin/plugin-sdk-ts, core/model contracts,
  plugin/engine, or offline example plugins.
---

# Plugin Contract & Engine Authoring Workflow

Follow this workflow when adding new capabilities to the plugin contract or building/testing source plugins.

## 1. Respect the Compliance Boundary

- Main repository code, examples, and tests must **never** include copyrighted/NSFW site scrapers, third-party site URLs, or credentials. Use fictional domains such as `https://example.invalid` in demos and tests.

## 2. Synchronize Contract Layers in Order

When adding or updating a plugin method or DTO:

1. **TypeScript SDK**: Update [index.d.ts](../../../plugin/plugin-sdk-ts/src/index.d.ts) first (`SourcePlugin`, `HostContext`, DTOs).
2. **Kotlin Model DTOs**: Mirror the schema accurately in `core/model/src/commonMain/kotlin/com/miori/core/model/` using `ContractJson` (`ignoreUnknownKeys = true`, `@SerialName`, `@JsonClassDiscriminator("type")`) and verify in `ContractSerializationTest`.
3. **QuickJS Runtime Bridge**: Update [QuickJsPluginSession.kt](../../../plugin/engine/src/commonMain/kotlin/com/miori/plugin/engine/QuickJsPluginSession.kt):
   - Always check whether the JS method receives `ctx` as first parameter (`passCtx = true` for async data/auth/page methods; `passCtx = false` for pure routing helpers like `resolveTagSearch` and `resolveDeepLink`).
   - Route async calls through `__host_invoke_to_host` + `CompletableDeferred` — never rely on direct `quickJs.evaluate<String>` for functions returning Promises.
   - Keep `:plugin:engine` strictly free of Compose and Android UI dependencies.

## 3. Authoring & Validating JS Plugins

1. Register plugins via `definePlugin({ manifest: { ... }, ... })`. Declare `capabilities` accurately (`popular`, `latest`, `search`, `feeds`, `comments`, `lazy_page_resolve`, `auth`, `deep_link`).
2. Use `ctx.errors.challengeRequired(url, msg)` to trigger transparent `WebViewBroker` recovery and request replay.
3. Prefer declarative `ImageTransform` arrays (`vertical_tile_reverse`, `grid_blit`, `crop`, `aes_decrypt`, `xor_decrypt`) over JS pixel manipulation.
4. Keep [demo_comic_source.js](../../../plugin/plugin-sdk-ts/examples/demo_comic_source.js) and [OfflineDemoPluginScript.kt](../../../plugin/engine/src/commonMain/kotlin/com/miori/plugin/engine/OfflineDemoPluginScript.kt) aligned with contract changes.

## 4. Verify Contract & Engine Tests

```powershell
$env:JAVA_HOME = "D:\DevCache\jdk\jdk-21.0.12.1+1"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
./gradlew :core:model:jvmTest :plugin:engine:jvmTest
./gradlew :plugin:cli:run --args="test plugin/plugin-sdk-ts/examples/demo_comic_source.js"
```
