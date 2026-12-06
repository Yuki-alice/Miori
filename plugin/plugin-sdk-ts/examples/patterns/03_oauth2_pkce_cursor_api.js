/**
 * Protocol Pattern Template 03: OAuth2 PKCE Auth, Feeds & Cursor Pagination
 *
 * Demonstrates:
 * - `oauth2_pkce` scheme with `buildOAuthUrl`, `ctx.crypto.randomBytesHex`, and `ctx.crypto.sha256Base64Url`
 * - Encrypted refresh token persistence via `ctx.storage.getSecret` / `setSecret`
 * - Multi-tab `getFeeds` / `loadFeed` discovery alongside `nextCursor` opaque pagination
 *
 * Note: Uses fictional `.invalid` endpoints with offline sample fixtures for `:plugin:cli` verification.
 */
const OAUTH_ORIGIN = "https://auth.example.invalid";
const API_ORIGIN = "https://api.example.invalid";
const CALLBACK_PREFIX = "miori://oauth/callback";
const TOKEN_SECRET_KEY = "oauth_refresh_token";
const VERIFIER_KEY = "oauth_pkce_verifier";

definePlugin({
  manifest: {
    id: "org.example.pattern.oauth2_cursor",
    name: "Pattern 03 · OAuth2 PKCE & Cursor API",
    version: "1.0.0",
    apiVersion: 1,
    minAppVersion: "0.1.0",
    lang: "ja-JP",
    mediaTypes: ["comic", "novel"],
    nsfw: false,
    baseUrls: [API_ORIGIN, OAUTH_ORIGIN],
    description: "Template for OAuth2 PKCE login, custom feeds, and cursor-based API pagination.",
    capabilities: ["popular", "search", "feeds", "auth", "deep_link"],
    rateLimit: { permits: 5, periodMs: 1000 }
  },

  async init(ctx) {
    ctx.log.info("OAuth2 PKCE & Cursor API pattern ready");
  },

  getAuthSchemes() {
    return [
      {
        type: "oauth2_pkce",
        callbackUrlPrefix: CALLBACK_PREFIX
      }
    ];
  },

  async buildOAuthUrl(ctx) {
    const verifier = ctx.crypto.randomBytesHex(32);
    const challenge = ctx.crypto.sha256Base64Url(verifier);
    await ctx.storage.set(VERIFIER_KEY, verifier);
    return (
      OAUTH_ORIGIN +
      "/authorize?client_id=miori_demo_client&code_challenge_method=S256" +
      "&code_challenge=" + encodeURIComponent(challenge) +
      "&redirect_uri=" + encodeURIComponent(CALLBACK_PREFIX)
    );
  },

  async login(ctx, payload) {
    const code = (payload && (payload.code || payload.callbackUrl)) || "demo-auth-code";
    const verifier = (await ctx.storage.get(VERIFIER_KEY)) || "fallback-verifier";
    const refreshToken = API_ORIGIN.endsWith(".invalid")
      ? "rt_" + ctx.crypto.sha256Hex(code + ":" + verifier).slice(0, 24)
      : code;
    await ctx.storage.setSecret(TOKEN_SECRET_KEY, refreshToken);
    return {
      loggedIn: true,
      displayName: "DemoIllustrator",
      expiresAt: Date.now() + 3600 * 1000
    };
  },

  async getAuthState(ctx) {
    const token = await ctx.storage.getSecret(TOKEN_SECRET_KEY);
    return {
      loggedIn: Boolean(token),
      displayName: token ? "DemoIllustrator" : undefined
    };
  },

  async logout(ctx) {
    await ctx.storage.removeSecret(TOKEN_SECRET_KEY);
  },

  async getFeeds() {
    return [
      { id: "ranking_daily", title: "今日排行", mediaType: "comic" },
      { id: "following_works", title: "关注画师", mediaType: "comic" },
      { id: "novel_ranking", title: "轻小说榜", mediaType: "novel" }
    ];
  },

  async loadFeed(ctx, feedId, filters, req) {
    const cursor = req.cursor || "";
    const data = await fetchCursorPage(ctx, feedId, cursor);
    return {
      items: data.works,
      hasNext: Boolean(data.nextCursor),
      nextCursor: data.nextCursor || undefined
    };
  },

  async getPopular(ctx, req) {
    return this.loadFeed(ctx, "ranking_daily", {}, req);
  },

  async getSearchFilters() {
    return [
      {
        type: "select",
        id: "target",
        label: "匹配模式",
        options: [
          { value: "partial_match_for_tags", label: "标签部分匹配" },
          { value: "exact_match_for_tags", label: "标签完全匹配" },
          { value: "title_and_caption", label: "标题与简介" }
        ],
        default: "partial_match_for_tags"
      }
    ];
  },

  async search(ctx, query, filters, req) {
    const res = await this.loadFeed(ctx, "ranking_daily", filters, req);
    return {
      items: res.items.map((item) => Object.assign({}, item, { subtitle: "Tag search: " + query })),
      hasNext: res.hasNext,
      nextCursor: res.nextCursor
    };
  },

  resolveDeepLink(urlOrText) {
    const match = (urlOrText || "").match(/artworks\/(\d+)/i);
    if (match) return { mediaType: "comic", mediaId: match[1] };
    const novelMatch = (urlOrText || "").match(/novel\/show\.php\?id=(\d+)/i);
    if (novelMatch) return { mediaType: "novel", mediaId: novelMatch[1] };
    return null;
  },

  async getDetail(ctx, mediaId, mediaType) {
    return {
      id: mediaId,
      mediaType,
      title: "插画合集 #" + mediaId,
      url: API_ORIGIN + "/artworks/" + mediaId,
      cover: { url: "https://cdn.example.invalid/artworks/" + mediaId + "/p0.webp" },
      description: "演示 OAuth2 PKCE 授权流程、游标分页 (nextCursor) 与多 Feed 频道切换。",
      authors: ["Artist Atelier"],
      tagGroups: { artist: ["Artist Atelier"], subject: ["原画集", "赛博都市"] },
      status: "completed",
      chapters: [
        { id: mediaId + ":set", title: "作品集 (3P)", group: "Illust Set", number: 1, pageCount: 3 }
      ]
    };
  },

  async getComicPages(ctx, mediaId) {
    return [0, 1, 2].map((index) => ({
      index,
      image: {
        url: "https://cdn.example.invalid/artworks/" + mediaId + "/p" + index + ".webp",
        headers: { Referer: API_ORIGIN + "/" }
      }
    }));
  },

  async getNovelChapter(ctx, mediaId, chapterId) {
    return {
      format: "blocks",
      blocks: [
        { type: "heading", level: 1, text: "夜空下的观测塔 (" + chapterId + ")" },
        { type: "paragraph", text: "OAuth2 PKCE 小说正文示例段落，支持插画混排与离线缓存。" }
      ]
    };
  }
});

async function fetchCursorPage(ctx, feedId, cursor) {
  if (API_ORIGIN.endsWith(".invalid")) {
    const pageTag = cursor || "batch_0";
    const isNovel = feedId === "novel_ranking";
    return {
      works: [
        {
          id: isNovel ? "90101" : "12004501",
          mediaType: isNovel ? "novel" : "comic",
          title: (isNovel ? "光年之外的信件" : "苍穹水色画集") + " [" + feedId + "]",
          authors: ["Artist Atelier"],
          cover: { url: "https://cdn.example.invalid/feeds/" + feedId + ".webp" },
          status: "completed",
          badge: pageTag
        }
      ],
      nextCursor: cursor === "cursor_page_2" ? null : "cursor_page_2"
    };
  }
  const token = await ctx.storage.getSecret(TOKEN_SECRET_KEY);
  const res = await ctx.http.request({
    url: API_ORIGIN + "/v1/feed/" + encodeURIComponent(feedId) + (cursor ? "?cursor=" + encodeURIComponent(cursor) : ""),
    headers: token ? { Authorization: "Bearer " + token } : {},
    cachePolicy: "default"
  });
  return JSON.parse(res.text);
}
