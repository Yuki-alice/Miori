# Plugin Development & Repository Guide

Miori source plugins are plain JavaScript bundles authored against the TypeScript contract [index.d.ts](../plugin/plugin-sdk-ts/src/index.d.ts) (`@miori/plugin-sdk`) and executed inside an isolated single-threaded **QuickJS** runtime (`quickjs-kt`).

> **Reference example**: [demo_comic_source.js](../plugin/plugin-sdk-ts/examples/demo_comic_source.js) (offline smoke test plugin) and `OfflineDemoPluginScript` ([OfflineDemoPluginScript.kt](../plugin/engine/src/commonMain/kotlin/com/miori/plugin/engine/OfflineDemoPluginScript.kt)).

---

## 1. Plugin Skeleton & Manifest

Every bundle registers one plugin object via `definePlugin(...)`:

```js
definePlugin({
  manifest: {
    id: "com.example.source",
    name: "Example Source",
    version: "1.0.0",
    apiVersion: 1,
    minAppVersion: "0.1.0",
    lang: "zh-CN",
    mediaTypes: ["comic"], // "comic" | "novel"
    nsfw: false,
    baseUrls: ["https://example.invalid"],
    capabilities: ["popular", "latest", "search", "feeds", "comments", "lazy_page_resolve", "auth"],
    rateLimit: { permits: 5, periodMs: 1000 }
  },
  async getDetail(ctx, mediaId, mediaType) { /* ... */ }
});
```

---

## 2. Host Bridge Capabilities (`HostContext`)

QuickJS passes `ctx` as the first argument to async/sync plugin methods **except** pure routing helpers `resolveTagSearch(namespace, tag)` and `resolveDeepLink(urlOrText)`, which are invoked without `ctx`.

- **`ctx.http`**:
  - `request({ url, method, headers, body, timeoutMs, cachePolicy, cacheTtlSeconds })`: `cachePolicy` supports `"default"` (60s GET cache), `"no_cache"`, `"prefer_cache"`. Mutating requests (`POST`, `PUT`, `DELETE`, `PATCH`) never cache.
  - `getCookies(url)`, `setCookies(url, cookies)`, `clearCookies(domain?)`.
- **`ctx.html`** (Ksoup native DOM parser): `parse(html, baseUrl?)` -> `.select()`, `.selectFirst()`, `.text()`, `.attr()`, `.absUrl()`.
- **`ctx.crypto`** (`cryptography-kotlin`): `md5Hex`, `sha256Hex`, `sha256Base64Url`, `hmacHex`, `aesEncrypt`, `aesDecrypt`, `base64Encode`, `base64Decode`, `randomBytesHex`.
- **`ctx.storage`** (SQLDelight `plugin_kv`): `get/set/remove`, `getSecret/setSecret/removeSecret`, and synchronous `getSetting(key)`.
- **`ctx.errors`**: Typed error factories (`challengeRequired(url, msg)`, `authExpired(msg)`, `rateLimited(ms)`, `networkError(msg)`). Throwing `challengeRequired` automatically invokes the host `WebViewBroker`, imports cookies, and replays the call.

---

## 3. Declarative UI Contracts

- **Pagination**: `PageRequest { page, cursor }` and `PagedResult<T> { items, hasNext, nextCursor, totalPages }` support both numbered pages and opaque cursors uniformly.
- **Mihon-Grade Filters (`getSearchFilters`)**: Supports `header`, `separator`, `text`, `checkbox`, `tristate` (`0=ignore`, `1=include`, `2=exclude`), `select`, `multiselect`, `sort` (`{ value, ascending }`), and collapsible `group` containers.
- **Discovery Feeds (`getFeeds` / `loadFeed`)**: Declare custom tabs rendered alongside Popular/Latest inside `SourceBrowseScreen`.
- **Two-Step Lazy Images & Failover (`resolveComicPage`)**: Return `{ index, pageRef, meta }` from `getComicPages`; the reader & download manager lazily resolve pages and increment `attempt` on retry.
- **Native Image Transforms (`ImageRequest.transforms`)**: Zero-JS image decoding transforms executed in `:core:image` (`aes_decrypt`, `xor_decrypt`, `vertical_tile_reverse`, `grid_blit`, `crop`).
- **Auth Schemes (`getAuthSchemes`)**: Supports `credentials`, `cookie_input`, `webview_cookie` (interactive login via Android WebView or Desktop Rust `wry`), and `oauth2_pkce` (callback URL prefix interception).
- **Settings (`getSettings` / `onSettingAction`)**: Supports `select`, `switch`, `input` (optional regex), and `action` buttons.

---

## 4. Validating with `:plugin:cli`

Test any standalone `.js` bundle on the JVM without launching the GUI app:

```powershell
# Validate manifest & load bundle
./gradlew :plugin:cli:run --args="validate path/to/plugin.js"

# Run init -> popular -> search -> detail -> pages -> comments smoke suite
./gradlew :plugin:cli:run --args="test path/to/plugin.js"
```

---

## 5. External Plugin Repositories

Third-party plugins are distributed externally via a repository index JSON URL conforming to [PluginRepoModels.kt](../core/model/src/commonMain/kotlin/com/miori/core/model/PluginRepoModels.kt):

```json
{
  "name": "Example Source Repo",
  "description": "Optional repository description",
  "plugins": [
    {
      "id": "com.example.source",
      "name": "Example Source",
      "version": "1.0.0",
      "apiVersion": 1,
      "lang": "zh-CN",
      "mediaTypes": ["comic"],
      "nsfw": false,
      "description": "Short summary",
      "scriptUrl": "https://example.invalid/plugins/example_source.js"
    }
  ]
}
```

Users can subscribe to repository index URLs, install direct `.js` URLs, pick local `.js` files, or paste scripts in **Browse -> Repos & Install**.
