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
    iconUrl: "https://example.invalid/assets/source-icon.png", // 建议提供清晰的方形图标 (>= 64x64)
    capabilities: ["popular", "latest", "search", "feeds", "comments", "lazy_page_resolve", "auth"],
    rateLimit: { permits: 5, periodMs: 1000 }
  },
  async getDetail(ctx, mediaId, mediaType) { /* ... */ }
});
```

### 1.1 `manifest.iconUrl` 规范（源图标）

Miori 会在 **书架封面右上角** 与 **探索页订阅货架头部** 展示图源图标：
- 推荐提供高对比度的方形透明底 PNG/WebP（建议分辨率 `>= 64x64`，避免纯白无边框透明图标在浅色模式下不可见）。
- 若未提供 `iconUrl` 或加载失败，宿主会自动尝试拉取 `baseUrls[0]` 域名的 `/favicon.ico`，仍不可用时自动生成带图源首字的彩色圆角徽标作为兜底。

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
- **Native Image Transforms (`ImageRequest.transforms`)**: Zero-JS image decoding transforms executed in `:core:image` (`aes_decrypt`, `xor_decrypt`, `vertical_tile_reverse`, `grid_blit`, `crop`, `auto_crop_borders`).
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

---

## 6. Protocol Pattern Templates

For third-party authors building plugins against different web protocols, six offline-testable reference templates live under [plugin/plugin-sdk-ts/examples/patterns/](../plugin/plugin-sdk-ts/examples/patterns/):

| Template | Demonstrated Capabilities & Bridge APIs |
| :--- | :--- |
| [01_html_tag_gallery.js](../plugin/plugin-sdk-ts/examples/patterns/01_html_tag_gallery.js) | `ctx.html.parse` DOM scraping, pagination, namespaced `tagGroups`, `resolveTagSearch`, `resolveDeepLink`, `auto_crop_borders` |
| [02_aes_tile_unscramble.js](../plugin/plugin-sdk-ts/examples/patterns/02_aes_tile_unscramble.js) | Mirror settings (`getSettings` / `onSettingAction`), `ctx.crypto.aesEncrypt` / `aesDecrypt`, `vertical_tile_reverse` |
| [03_oauth2_pkce_cursor_api.js](../plugin/plugin-sdk-ts/examples/patterns/03_oauth2_pkce_cursor_api.js) | `oauth2_pkce` flow (`buildOAuthUrl`, `randomBytesHex`, `sha256Base64Url`), opaque `nextCursor`, `getFeeds` / `loadFeed` |
| [04_hmac_signed_api_auth.js](../plugin/plugin-sdk-ts/examples/patterns/04_hmac_signed_api_auth.js) | `credentials` login + `getSecret` / `setSecret`, `hmacHex("SHA256", ...)`, `getComments` (`segments`) & `getChapterComments` |
| [05_cookie_lazy_retry_gallery.js](../plugin/plugin-sdk-ts/examples/patterns/05_cookie_lazy_retry_gallery.js) | `cookie_input` + `webview_cookie`, `crop` thumbnail sprite transforms, lazy `resolveComicPage` CDN failover (`attempt` / `nl`) |
| [06_grouped_chapters_full_filters.js](../plugin/plugin-sdk-ts/examples/patterns/06_grouped_chapters_full_filters.js) | Multi-group chapters (`单行本` / `连载版` / `番外`), all 9 `FilterDef` types, dual comic/novel (`getNovelChapter`) |

Verify any template with:

```powershell
./gradlew :plugin:cli:run --args="test plugin/plugin-sdk-ts/examples/patterns/01_html_tag_gallery.js"
```
