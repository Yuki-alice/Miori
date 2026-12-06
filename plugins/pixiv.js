/**
 * Pixiv real source plugin for Miori.
 * Works out-of-the-box via public web AJAX endpoints (with Referer: https://www.pixiv.net/)
 * and supports OAuth2 PKCE / PHPSESSID authentication.
 */
const PIXIV_WEB = "https://www.pixiv.net";
const PIXIV_OAUTH_AUTH = "https://app-api.pixiv.net/web/v1/login";
const PIXIV_OAUTH_TOKEN = "https://oauth.secure.pixiv.net/auth/token";
const PIXIV_CLIENT_ID = "MOBrBDS8blbauoSck0ZfDbtuzpyT";

const BROWSER_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

function pixivHeaders(extra) {
  return Object.assign({
    "User-Agent": BROWSER_UA,
    "Referer": PIXIV_WEB + "/",
    "Origin": PIXIV_WEB,
    "Accept": "application/json, text/plain, */*"
  }, extra || {});
}

function stripHtml(html) {
  return (html || "")
    .replace(/<br\s*\/?>/gi, "\n")
    .replace(/<\/p>/gi, "\n")
    .replace(/<[^>]+>/g, "")
    .replace(/&amp;/g, "&")
    .replace(/&lt;/g, "<")
    .replace(/&gt;/g, ">")
    .replace(/&quot;/g, '"')
    .trim();
}

async function pixivGetJson(ctx, url, cachePolicy) {
  const res = await ctx.http.request({
    url,
    method: "GET",
    headers: pixivHeaders(),
    cachePolicy: cachePolicy || "default"
  });
  if (res.status === 429) {
    throw ctx.errors.rateLimited(20000);
  }
  if (res.status === 401 || res.status === 403) {
    throw ctx.errors.authExpired("Pixiv 需要登录或刷新会话后访问此内容");
  }
  if (res.status < 200 || res.status >= 300) {
    throw ctx.errors.networkError("Pixiv HTTP " + res.status);
  }
  return JSON.parse(res.text);
}

function mapRankingItem(row) {
  const id = String(row.illust_id || "");
  const pageCount = Number(row.illust_page_count || 1);
  return {
    id,
    mediaType: "comic",
    title: row.title || ("Pixiv #" + id),
    subtitle: row.user_name || undefined,
    cover: row.url ? { url: row.url, headers: { Referer: PIXIV_WEB + "/" } } : undefined,
    authors: row.user_name ? [row.user_name] : [],
    status: "completed",
    badge: pageCount > 1 ? pageCount + "P" : "Illust"
  };
}

function mapSearchItem(row) {
  const id = String(row.id || "");
  const pageCount = Number(row.pageCount || 1);
  return {
    id,
    mediaType: "comic",
    title: row.title || ("Pixiv #" + id),
    subtitle: row.userName || undefined,
    cover: row.url ? { url: row.url, headers: { Referer: PIXIV_WEB + "/" } } : undefined,
    authors: row.userName ? [row.userName] : [],
    status: "completed",
    badge: pageCount > 1 ? pageCount + "P" : undefined
  };
}

definePlugin({
  manifest: {
    id: "org.miori.source.pixiv",
    name: "Pixiv",
    version: "1.0.0",
    apiVersion: 1,
    minAppVersion: "0.1.0",
    lang: "ja-JP",
    mediaTypes: ["comic", "novel"],
    nsfw: false,
    baseUrls: [PIXIV_WEB, "https://app-api.pixiv.net"],
    description: "Pixiv 插画/漫画榜单与搜索源（支持公开榜单免登直连、i.pximg.net 防盗链头注入与 OAuth2 PKCE / Cookie 认证）。",
    capabilities: ["popular", "latest", "search", "feeds", "auth", "comments", "deep_link"],
    rateLimit: { permits: 4, periodMs: 1000 }
  },

  async init(ctx) {
    ctx.log.info("Pixiv plugin initialized");
  },

  getAuthSchemes() {
    return [
      {
        type: "oauth2_pkce",
        callbackUrlPrefix: "pixiv://account/login"
      },
      {
        type: "cookie_input",
        fields: [
          { key: "PHPSESSID", label: "PHPSESSID (可选)", secret: true },
          { key: "refresh_token", label: "OAuth Refresh Token (可选)", secret: true }
        ]
      }
    ];
  },

  async buildOAuthUrl(ctx) {
    const verifier = ctx.crypto.randomBytesHex(32);
    const challenge = ctx.crypto.sha256Base64Url(verifier);
    await ctx.storage.set("pixiv_pkce_verifier", verifier);
    return (
      PIXIV_OAUTH_AUTH +
      "?code_challenge=" + encodeURIComponent(challenge) +
      "&code_challenge_method=S256&client=pixiv-android"
    );
  },

  async login(ctx, payload) {
    if (payload && payload.PHPSESSID) {
      await ctx.http.setCookies(PIXIV_WEB, [{ name: "PHPSESSID", value: String(payload.PHPSESSID).trim(), path: "/" }]);
      await ctx.storage.setSecret("pixiv_phpsessid", String(payload.PHPSESSID).trim());
      return { loggedIn: true, displayName: "Pixiv Web Session" };
    }
    if (payload && payload.refresh_token) {
      await ctx.storage.setSecret("pixiv_refresh_token", String(payload.refresh_token).trim());
      return { loggedIn: true, displayName: "Pixiv OAuth Token" };
    }
    const code = payload && (payload.code || payload.callbackUrl);
    const verifier = await ctx.storage.get("pixiv_pkce_verifier");
    if (code && verifier) {
      const m = String(code).match(/[?&]code=([^&]+)/);
      const authCode = m ? decodeURIComponent(m[1]) : String(code);
      const res = await ctx.http.request({
        url: PIXIV_OAUTH_TOKEN,
        method: "POST",
        headers: {
          "User-Agent": "PixivAndroidApp/5.0.234 (Android 11; Pixel 5)",
          "Accept": "application/json"
        },
        body: {
          client_id: PIXIV_CLIENT_ID,
          code: authCode,
          code_verifier: verifier,
          grant_type: "authorization_code",
          include_policy: "true",
          redirect_uri: "https://app-api.pixiv.net/web/v1/users/auth/pixiv/callback"
        },
        cachePolicy: "no_cache"
      });
      if (res.status >= 200 && res.status < 300) {
        const json = JSON.parse(res.text);
        if (json.refresh_token) {
          await ctx.storage.setSecret("pixiv_refresh_token", json.refresh_token);
          return { loggedIn: true, displayName: json.user ? json.user.name : "Pixiv User" };
        }
      }
    }
    throw ctx.errors.authExpired("Pixiv 登录凭证无效或已取消");
  },

  async getAuthState(ctx) {
    const rt = await ctx.storage.getSecret("pixiv_refresh_token");
    const sess = await ctx.storage.getSecret("pixiv_phpsessid");
    return {
      loggedIn: Boolean(rt || sess),
      displayName: rt ? "Pixiv OAuth" : (sess ? "Pixiv Cookie" : undefined)
    };
  },

  async logout(ctx) {
    await ctx.storage.removeSecret("pixiv_refresh_token");
    await ctx.storage.removeSecret("pixiv_phpsessid");
    await ctx.http.clearCookies("pixiv.net");
  },

  async getFeeds() {
    return [
      { id: "daily_illust", title: "今日插画榜", mediaType: "comic" },
      { id: "weekly_manga", title: "每周漫画榜", mediaType: "comic" },
      { id: "daily_original", title: "原创榜", mediaType: "comic" },
      { id: "rookie", title: "新人榜", mediaType: "comic" }
    ];
  },

  async loadFeed(ctx, feedId, filters, req) {
    const page = Math.max(1, req.page || 1);
    let mode = "daily";
    let content = "illust";
    if (feedId === "weekly_manga") {
      mode = "weekly";
      content = "manga";
    } else if (feedId === "daily_original") {
      mode = "original";
      content = "all";
    } else if (feedId === "rookie") {
      mode = "rookie";
      content = "all";
    }
    const json = await pixivGetJson(
      ctx,
      PIXIV_WEB + "/ranking.php?mode=" + mode + "&content=" + content + "&p=" + page + "&format=json"
    );
    const list = Array.isArray(json.contents) ? json.contents : [];
    return {
      items: list.map(mapRankingItem),
      hasNext: Boolean(json.next) && list.length > 0
    };
  },

  async getPopular(ctx, req) {
    return this.loadFeed(ctx, "daily_illust", {}, req);
  },

  async getLatest(ctx, req) {
    return this.loadFeed(ctx, "weekly_manga", {}, req);
  },

  async getSearchFilters() {
    return [
      {
        type: "select",
        id: "s_mode",
        label: "匹配模式",
        options: [
          { value: "s_tag", label: "标签部分匹配" },
          { value: "s_tag_full", label: "标签完全匹配" },
          { value: "s_tc", label: "标题与简介" }
        ],
        default: "s_tag"
      },
      {
        type: "sort",
        id: "order",
        label: "排序",
        options: [
          { value: "date_d", label: "最新投稿" },
          { value: "popular_d", label: "热度（需会员或自动回退）" }
        ],
        default: { value: "date_d", ascending: false }
      }
    ];
  },

  async search(ctx, query, filters, req) {
    const q = (query || "").trim();
    const page = Math.max(1, req.page || 1);
    if (!q) {
      return this.getPopular(ctx, req);
    }

    const sMode = (filters && filters.s_mode) || "s_tag";
    const order = (filters && filters.order && filters.order.value) || "date_d";
    const res = await ctx.http.request({
      url: PIXIV_WEB + "/ajax/search/artworks/" + encodeURIComponent(q) +
        "?word=" + encodeURIComponent(q) +
        "&order=" + encodeURIComponent(order) +
        "&mode=safe&p=" + page +
        "&s_mode=" + encodeURIComponent(sMode) +
        "&type=all&lang=zh",
      method: "GET",
      headers: pixivHeaders(),
      cachePolicy: "default"
    });

    if (res.status === 200) {
      const parsed = JSON.parse(res.text);
      const data = parsed && parsed.body && parsed.body.illustManga && Array.isArray(parsed.body.illustManga.data)
        ? parsed.body.illustManga.data
        : [];
      const items = data.filter((it) => it && it.id && !it.isAdContainer).map(mapSearchItem);
      if (items.length > 0 || page > 1) {
        const total = Number(parsed.body?.illustManga?.total || items.length);
        return {
          items,
          hasNext: page * 60 < total && items.length > 0
        };
      }
    }

    // Fallback: filter public ranking by tag/title/author when anonymous search is rate-gated
    const ranking = await this.getPopular(ctx, { page: 1 });
    const lq = q.toLowerCase();
    const matched = ranking.items.filter(
      (it) => it.title.toLowerCase().includes(lq) || (it.subtitle && it.subtitle.toLowerCase().includes(lq))
    );
    return { items: matched.length > 0 ? matched : ranking.items.slice(0, 10), hasNext: false };
  },

  resolveDeepLink(urlOrText) {
    const im = (urlOrText || "").match(/artworks\/(\d+)/i);
    if (im) return { mediaType: "comic", mediaId: im[1] };
    const nm = (urlOrText || "").match(/novel\/show\.php\?id=(\d+)/i);
    if (nm) return { mediaType: "novel", mediaId: nm[1] };
    return null;
  },

  async getDetail(ctx, mediaId, mediaType) {
    if (mediaType === "novel") {
      const json = await pixivGetJson(ctx, PIXIV_WEB + "/ajax/novel/" + encodeURIComponent(mediaId));
      const b = json.body || {};
      const tags = b.tags && Array.isArray(b.tags.tags) ? b.tags.tags.map((t) => t.tag).filter(Boolean) : [];
      return {
        id: mediaId,
        mediaType: "novel",
        title: b.title || ("Pixiv Novel #" + mediaId),
        url: PIXIV_WEB + "/novel/show.php?id=" + mediaId,
        cover: b.coverUrl ? { url: b.coverUrl, headers: { Referer: PIXIV_WEB + "/" } } : undefined,
        description: stripHtml(b.description || ""),
        authors: b.userName ? [b.userName] : [],
        tagGroups: tags.length > 0 ? { tags } : {},
        status: "completed",
        chapters: [{ id: mediaId, title: b.title || "正文", group: "Novel", number: 1 }]
      };
    }

    const json = await pixivGetJson(ctx, PIXIV_WEB + "/ajax/illust/" + encodeURIComponent(mediaId));
    const b = json.body || {};
    const pageCount = Number(b.pageCount || 1);
    const tags = b.tags && Array.isArray(b.tags.tags) ? b.tags.tags.map((t) => t.tag).filter(Boolean) : [];
    const coverUrl = (b.urls && (b.urls.regular || b.urls.small || b.urls.original)) || undefined;

    return {
      id: String(b.illustId || mediaId),
      mediaType: "comic",
      title: b.illustTitle || b.title || ("Pixiv #" + mediaId),
      subtitle: b.userName || undefined,
      url: PIXIV_WEB + "/artworks/" + mediaId,
      cover: coverUrl ? { url: coverUrl, headers: { Referer: PIXIV_WEB + "/" } } : undefined,
      description: stripHtml(b.illustComment || b.description || ""),
      authors: b.userName ? [b.userName] : [],
      tagGroups: tags.length > 0 ? { tags } : {},
      status: "completed",
      chapters: [
        {
          id: mediaId,
          title: "全部插画页 (" + pageCount + "P)",
          group: "Illust",
          number: 1,
          pageCount
        }
      ]
    };
  },

  async getComicPages(ctx, mediaId) {
    const json = await pixivGetJson(ctx, PIXIV_WEB + "/ajax/illust/" + encodeURIComponent(mediaId) + "/pages");
    const pages = Array.isArray(json.body) ? json.body : [];
    return pages.map((p, index) => {
      const urls = p.urls || {};
      const primary = urls.regular || urls.original || urls.small;
      const fallbacks = [urls.original, urls.small].filter((u) => u && u !== primary);
      return {
        index,
        image: {
          url: primary,
          fallbackUrls: fallbacks,
          headers: { Referer: PIXIV_WEB + "/" }
        }
      };
    });
  },

  async getNovelChapter(ctx, mediaId) {
    const json = await pixivGetJson(ctx, PIXIV_WEB + "/ajax/novel/" + encodeURIComponent(mediaId));
    const b = json.body || {};
    const raw = (b.content || "").replace(/\[newpage\]/gi, "\n---\n");
    const blocks = [{ type: "heading", level: 1, text: b.title || ("Pixiv Novel #" + mediaId) }];
    raw.split(/\r?\n/).forEach((line) => {
      const t = line.trim();
      if (!t) return;
      if (t === "---") {
        blocks.push({ type: "divider" });
      } else {
        blocks.push({ type: "paragraph", text: t });
      }
    });
    return { format: "blocks", blocks };
  },

  async getComments(ctx, mediaId) {
    const json = await pixivGetJson(
      ctx,
      PIXIV_WEB + "/ajax/illusts/comments/roots?illust_id=" + encodeURIComponent(mediaId) + "&offset=0&limit=20"
    );
    const list = json.body && Array.isArray(json.body.comments) ? json.body.comments : [];
    return {
      items: list.map((c) => ({
        id: String(c.id),
        author: c.userName || "Pixiv User",
        content: c.comment || (c.stampId ? "[Stamp #" + c.stampId + "]" : ""),
        replyCount: c.hasReplies ? 1 : 0
      })),
      hasNext: Boolean(json.body && json.body.hasNext)
    };
  }
});
