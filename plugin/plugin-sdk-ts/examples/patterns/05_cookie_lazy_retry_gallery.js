/**
 * Protocol Pattern Template 05: Multi-Scheme Cookie Auth, Sprite Crop & Lazy CDN Failover
 *
 * Demonstrates:
 * - Multiple auth schemes (`cookie_input` + `webview_cookie`) for session-gated archives
 * - Native sprite-sheet thumbnail cropping (`{ type: "crop", x, y, width, height }`) on covers
 * - `RemoteLazy` pages returning `{ index, pageRef, meta: { nl } }` with multi-attempt CDN failover in `resolveComicPage(ctx, page, attempt, lastError)`
 *
 * Note: Uses fictional `.invalid` endpoints with offline sample fixtures for `:plugin:cli` verification.
 */
const GALLERY_ORIGIN = "https://gallery.example.invalid";
const CDN_NODES = ["cdn-a.example.invalid", "cdn-b.example.invalid", "cdn-c.example.invalid"];
const COOKIE_STORE_KEY = "manual_cookie_header";

definePlugin({
  manifest: {
    id: "org.example.pattern.cookie_lazy_retry",
    name: "Pattern 05 · Cookie, Sprite Crop & Lazy Retry",
    version: "1.0.0",
    apiVersion: 1,
    minAppVersion: "0.1.0",
    lang: "en",
    mediaTypes: ["comic"],
    nsfw: false,
    baseUrls: [GALLERY_ORIGIN],
    description: "Template for dual Cookie auth, native sprite-sheet crop thumbnails, and lazy CDN failover.",
    capabilities: ["popular", "search", "auth", "lazy_page_resolve", "comments"],
    rateLimit: { permits: 3, periodMs: 1000 }
  },

  async init(ctx) {
    ctx.log.info("Cookie & Lazy Retry pattern initialized");
  },

  getAuthSchemes() {
    return [
      {
        type: "cookie_input",
        fields: [
          { key: "member_id", label: "Member ID", secret: false },
          { key: "pass_hash", label: "Pass Hash", secret: true }
        ]
      },
      {
        type: "webview_cookie",
        loginUrl: GALLERY_ORIGIN + "/login",
        targetDomain: "gallery.example.invalid",
        requiredCookies: ["member_id", "pass_hash"]
      }
    ];
  },

  async login(ctx, payload) {
    const memberId = (payload && payload.member_id) || "10001";
    const passHash = (payload && payload.pass_hash) || "demo-pass-hash";
    await ctx.http.setCookies(GALLERY_ORIGIN, [
      { name: "member_id", value: String(memberId), domain: "gallery.example.invalid", path: "/" },
      { name: "pass_hash", value: String(passHash), domain: "gallery.example.invalid", path: "/" }
    ]);
    await ctx.storage.setSecret(COOKIE_STORE_KEY, String(memberId));
    return { loggedIn: true, displayName: "Member #" + memberId };
  },

  async getAuthState(ctx) {
    const cookies = await ctx.http.getCookies(GALLERY_ORIGIN);
    const hasCookies = cookies.some((c) => c.name === "member_id");
    const saved = await ctx.storage.getSecret(COOKIE_STORE_KEY);
    return {
      loggedIn: hasCookies || Boolean(saved),
      displayName: saved ? "Member #" + saved : (hasCookies ? "Cookie Session" : undefined)
    };
  },

  async logout(ctx) {
    await ctx.http.clearCookies("gallery.example.invalid");
    await ctx.storage.removeSecret(COOKIE_STORE_KEY);
  },

  async getPopular(ctx, req) {
    return {
      items: [0, 1].map((slot) => ({
        id: "294810" + slot,
        mediaType: "comic",
        title: slot === 0 ? "Sprite Atlas Volume I" : "Orbit Sketch Collection",
        authors: ["Delta Collective"],
        cover: {
          url: "https://cdn-a.example.invalid/thumbs/sheet_01.webp",
          transforms: [{ type: "crop", x: slot * 200, y: 0, width: 200, height: 280 }]
        },
        status: "completed",
        badge: "SpriteCrop"
      })),
      hasNext: req.page < 2,
      totalPages: 2
    };
  },

  async search(ctx, query, filters, req) {
    const res = await this.getPopular(ctx, req);
    return {
      items: res.items.map((it) => Object.assign({}, it, { subtitle: "Filter: " + query })),
      hasNext: false
    };
  },

  async getDetail(ctx, mediaId, mediaType) {
    return {
      id: mediaId,
      mediaType,
      title: "Sprite Atlas #" + mediaId,
      url: GALLERY_ORIGIN + "/g/" + mediaId + "/token-abc/",
      cover: {
        url: "https://cdn-a.example.invalid/thumbs/sheet_01.webp",
        transforms: [{ type: "crop", x: 0, y: 0, width: 200, height: 280 }]
      },
      description: "演示 Cookie 鉴权、雪碧图子区域原生裁剪以及基于 attempt/nl 的懒解析换源重试。",
      authors: ["Delta Collective"],
      tagGroups: { artist: ["Delta Collective"], category: ["Doujinshi"], misc: ["Multi-CDN"] },
      status: "completed",
      chapters: [
        { id: mediaId + ":archive", title: "Full Gallery (Lazy Pages)", group: "Main", number: 1, pageCount: 3 }
      ]
    };
  },

  async getComicPages(ctx, mediaId, chapterId) {
    // Mode B (RemoteLazy): return lightweight pageRef + failover token (`nl`)
    return [1, 2, 3].map((pageNum, index) => ({
      index,
      pageRef: mediaId + "/" + encodeURIComponent(chapterId) + "/p" + pageNum,
      meta: {
        nl: "nl-node-0",
        pageNum: String(pageNum)
      }
    }));
  },

  async resolveComicPage(ctx, page, attempt, lastError) {
    const nl = (page.meta && page.meta.nl) || "nl-node-0";
    if (attempt > 0 && lastError) {
      ctx.log.warn("Retrying pageRef=" + page.pageRef + " attempt=" + attempt + " after error: " + lastError);
    }
    const primaryHost = CDN_NODES[attempt % CDN_NODES.length];
    const fallbackUrls = CDN_NODES
      .filter((h) => h !== primaryHost)
      .map((h) => "https://" + h + "/img/" + page.pageRef + ".webp?nl=" + encodeURIComponent(nl) + "&retry=" + attempt);

    return {
      url: "https://" + primaryHost + "/img/" + page.pageRef + ".webp?nl=" + encodeURIComponent(nl) + "&attempt=" + attempt,
      headers: { Referer: GALLERY_ORIGIN + "/" },
      fallbackUrls
    };
  },

  async getComments() {
    return {
      items: [
        {
          id: "score-1",
          author: "Archivist",
          content: "High-resolution lossless source verified across 3 mirror nodes.",
          score: 95,
          createdAt: 1764921600000
        }
      ],
      hasNext: false
    };
  }
});
