/**
 * nhentai real source plugin for Miori.
 * Uses nhentai REST API v2 endpoints with Cloudflare challenge detection (`challengeRequired`),
 * media_id CDN node fanout (`t3`/`i3` + `i5`/`i7` fallbacks), and namespaced tag search.
 */
const NH_ORIGIN = "https://nhentai.net";
const BROWSER_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

function extForType(t) {
  if (t === "p") return "png";
  if (t === "g") return "gif";
  if (t === "w") return "webp";
  return "jpg";
}

function buildPageImage(mediaId, index1Based, imgObj) {
  const ext = extForType(imgObj && imgObj.t);
  return {
    url: "https://i3.nhentai.net/galleries/" + mediaId + "/" + index1Based + "." + ext,
    fallbackUrls: [
      "https://i5.nhentai.net/galleries/" + mediaId + "/" + index1Based + "." + ext,
      "https://i7.nhentai.net/galleries/" + mediaId + "/" + index1Based + "." + ext,
      "https://i.nhentai.net/galleries/" + mediaId + "/" + index1Based + "." + ext
    ],
    headers: { Referer: NH_ORIGIN + "/", "User-Agent": BROWSER_UA }
  };
}

function buildCoverImage(g) {
  const thumb = g.images && g.images.cover ? g.images.cover : (g.images && g.images.thumbnail);
  const ext = extForType(thumb && thumb.t);
  return {
    url: "https://t3.nhentai.net/galleries/" + g.media_id + "/cover." + ext,
    fallbackUrls: [
      "https://t5.nhentai.net/galleries/" + g.media_id + "/cover." + ext,
      "https://t7.nhentai.net/galleries/" + g.media_id + "/cover." + ext
    ],
    headers: { Referer: NH_ORIGIN + "/", "User-Agent": BROWSER_UA }
  };
}

async function nhGetJson(ctx, path, cachePolicy) {
  const res = await ctx.http.request({
    url: NH_ORIGIN + path,
    method: "GET",
    headers: {
      "User-Agent": BROWSER_UA,
      "Referer": NH_ORIGIN + "/",
      "Accept": "application/json, text/html"
    },
    cachePolicy: cachePolicy || "default"
  });
  const body = res.text || "";
  if (
    res.status === 403 ||
    res.status === 503 ||
    body.includes("Just a moment") ||
    body.includes("challenge-platform") ||
    body.includes("cf-mitigated")
  ) {
    throw ctx.errors.challengeRequired(
      NH_ORIGIN + "/",
      "nhentai 触发了 Cloudflare 人机验证，请在 WebView 中完成后自动继续"
    );
  }
  if (res.status === 429) {
    throw ctx.errors.rateLimited(20000);
  }
  if (res.status < 200 || res.status >= 300) {
    throw ctx.errors.networkError("nhentai HTTP " + res.status);
  }
  return JSON.parse(body);
}

function mapGalleryItem(g) {
  const titleObj = g.title || {};
  const title = titleObj.japanese || titleObj.pretty || titleObj.english || ("#" + g.id);
  return {
    id: String(g.id),
    mediaType: "comic",
    title,
    subtitle: titleObj.pretty && titleObj.pretty !== title ? titleObj.pretty : undefined,
    cover: buildCoverImage(g),
    status: "completed",
    badge: (g.num_pages || "?") + "P"
  };
}

definePlugin({
  manifest: {
    id: "org.miori.source.nhentai",
    name: "nhentai",
    version: "1.0.0",
    apiVersion: 1,
    minAppVersion: "0.1.0",
    lang: "en",
    mediaTypes: ["comic"],
    nsfw: true,
    baseUrls: [NH_ORIGIN],
    description: "nhentai 官方 JSON API 源（支持 WebView cf_clearance 挑战拉起、多图床 CDN 回退与六位码深链直达）。",
    capabilities: ["popular", "latest", "search", "auth", "comments", "deep_link"],
    rateLimit: { permits: 3, periodMs: 1000 }
  },

  async init(ctx) {
    ctx.log.info("nhentai plugin initialized");
  },

  getAuthSchemes() {
    return [
      {
        type: "webview_cookie",
        loginUrl: NH_ORIGIN + "/",
        targetDomain: "nhentai.net",
        requiredCookies: ["cf_clearance"]
      },
      {
        type: "cookie_input",
        fields: [{ key: "cf_clearance", label: "cf_clearance Cookie", secret: true }]
      }
    ];
  },

  async login(ctx, payload) {
    const cf = payload && payload.cf_clearance ? String(payload.cf_clearance).trim() : "";
    if (cf) {
      await ctx.http.setCookies(NH_ORIGIN, [{ name: "cf_clearance", value: cf, path: "/" }]);
      return { loggedIn: true, displayName: "Cloudflare Clearance" };
    }
    return { loggedIn: false };
  },

  async getAuthState(ctx) {
    const cookies = await ctx.http.getCookies(NH_ORIGIN);
    const hasCf = cookies.some((c) => c.name === "cf_clearance" && c.value);
    return {
      loggedIn: hasCf,
      displayName: hasCf ? "cf_clearance Ready" : undefined
    };
  },

  async logout(ctx) {
    await ctx.http.clearCookies("nhentai.net");
  },

  async getPopular(ctx, req) {
    const json = await nhGetJson(ctx, "/api/galleries/search?query=*&sort=popular&page=" + req.page);
    const list = Array.isArray(json.result) ? json.result : [];
    const numPages = Number(json.num_pages || 1);
    return { items: list.map(mapGalleryItem), hasNext: req.page < numPages };
  },

  async getLatest(ctx, req) {
    const json = await nhGetJson(ctx, "/api/galleries/all?page=" + req.page);
    const list = Array.isArray(json.result) ? json.result : [];
    const numPages = Number(json.num_pages || 1);
    return { items: list.map(mapGalleryItem), hasNext: req.page < numPages };
  },

  async getSearchFilters() {
    return [
      {
        type: "sort",
        id: "sort",
        label: "排序",
        options: [
          { value: "popular", label: "热门排行" },
          { value: "popular-week", label: "本周热门" },
          { value: "popular-today", label: "今日热门" },
          { value: "date", label: "最新上传" }
        ],
        default: { value: "popular", ascending: false }
      },
      {
        type: "select",
        id: "lang",
        label: "语言",
        options: [
          { value: "", label: "全部语言" },
          { value: "chinese", label: "Chinese" },
          { value: "japanese", label: "Japanese" },
          { value: "english", label: "English" }
        ],
        default: ""
      }
    ];
  },

  async search(ctx, query, filters, req) {
    const qRaw = (query || "").trim();
    const numOnly = qRaw.match(/^#?(\d{4,7})$/);
    if (numOnly && req.page === 1) {
      const g = await nhGetJson(ctx, "/api/gallery/" + numOnly[1]);
      return { items: [mapGalleryItem(g)], hasNext: false };
    }
    const lang = filters && filters.lang ? " language:" + filters.lang : "";
    const fullQuery = (qRaw || "*") + lang;
    const sort = (filters && filters.sort && filters.sort.value) || "popular";
    const json = await nhGetJson(
      ctx,
      "/api/galleries/search?query=" + encodeURIComponent(fullQuery.trim()) +
        "&sort=" + encodeURIComponent(sort) +
        "&page=" + req.page
    );
    const list = Array.isArray(json.result) ? json.result : [];
    const numPages = Number(json.num_pages || 1);
    return { items: list.map(mapGalleryItem), hasNext: req.page < numPages };
  },

  resolveTagSearch(namespace, tag) {
    if (!tag) return null;
    const ns = namespace ? namespace + ':"' + tag + '"' : '"' + tag + '"';
    return { query: ns, filters: {} };
  },

  resolveDeepLink(urlOrText) {
    const urlM = (urlOrText || "").match(/nhentai\.net\/g\/(\d+)/i);
    if (urlM) return { mediaType: "comic", mediaId: urlM[1] };
    const codeM = (urlOrText || "").trim().match(/^#?(\d{5,7})$/);
    return codeM ? { mediaType: "comic", mediaId: codeM[1] } : null;
  },

  async getDetail(ctx, mediaId, mediaType) {
    const g = await nhGetJson(ctx, "/api/gallery/" + encodeURIComponent(mediaId));
    const titleObj = g.title || {};
    const tagGroups = {};
    (Array.isArray(g.tags) ? g.tags : []).forEach((t) => {
      const ns = t.type || "tag";
      if (!tagGroups[ns]) tagGroups[ns] = [];
      tagGroups[ns].push(t.name);
    });
    const pageCount = Number(g.num_pages || (g.images && g.images.pages ? g.images.pages.length : 0));
    return {
      id: String(g.id),
      mediaType,
      title: titleObj.japanese || titleObj.english || titleObj.pretty || ("#" + g.id),
      subtitle: titleObj.english || undefined,
      url: NH_ORIGIN + "/g/" + g.id + "/",
      cover: buildCoverImage(g),
      description: "ID: #" + g.id + " · Pages: " + pageCount,
      authors: tagGroups.artist || [],
      tagGroups,
      status: "completed",
      updatedAt: g.upload_date ? Number(g.upload_date) * 1000 : undefined,
      chapters: [
        {
          id: String(g.id),
          title: "全一册 (" + pageCount + "P)",
          group: "Gallery",
          number: 1,
          pageCount
        }
      ]
    };
  },

  async getComicPages(ctx, mediaId) {
    const g = await nhGetJson(ctx, "/api/gallery/" + encodeURIComponent(mediaId));
    const pages = g.images && Array.isArray(g.images.pages) ? g.images.pages : [];
    return pages.map((imgObj, index) => ({
      index,
      image: buildPageImage(g.media_id, index + 1, imgObj)
    }));
  },

  async getComments(ctx, mediaId) {
    const list = await nhGetJson(ctx, "/api/gallery/" + encodeURIComponent(mediaId) + "/comments");
    const items = Array.isArray(list) ? list : [];
    return {
      items: items.map((c) => ({
        id: String(c.id),
        author: (c.poster && c.poster.username) || "Reader",
        content: c.body || "",
        createdAt: c.post_date ? Number(c.post_date) * 1000 : undefined
      })),
      hasNext: false
    };
  }
});
