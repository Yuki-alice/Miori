/**
 * PicaComic (哔咔漫画) real source plugin for Miori.
 * Uses PicaComic HMAC-SHA256 request signing, credentials authentication (`ctx.storage.setSecret`),
 * multi-channel routing, advanced search, comments & likes.
 */
const DEFAULT_API_BASE = "https://picaapi.picacomic.com";
const PICA_API_KEY = "C69BAF41DA5ABD1FFEDC6D2FEA56B";
const PICA_HMAC_KEY = "~d}$Q7$eIni=V)9\\RK/P.RM4;9[7|@/CA}b~OW!3?EV`:<>M7pddUBL5n|0/*Cn";
const TOKEN_SECRET_KEY = "pica_auth_token";

function getApiBase(ctx) {
  return (ctx.storage.getSetting("base_url") || DEFAULT_API_BASE).replace(/\/$/, "");
}

function buildPicaHeaders(ctx, method, pathWithQuery, token) {
  const cleanPath = pathWithQuery.replace(/^\//, "");
  const ts = String(Math.floor(Date.now() / 1000));
  const nonce = ctx.crypto.randomBytesHex(16);
  const raw = (cleanPath + ts + nonce + method + PICA_API_KEY).toLowerCase();
  const signature = ctx.crypto.hmacHex("SHA256", PICA_HMAC_KEY, raw);

  return {
    "api-key": PICA_API_KEY,
    "accept": "application/vnd.picacomic.com.v1+json",
    "app-channel": String(ctx.storage.getSetting("app_channel") || "3"),
    "authorization": token || "",
    "time": ts,
    "nonce": nonce,
    "app-version": "2.2.1.3.3.4",
    "app-uuid": "defaultUuid",
    "image-quality": String(ctx.storage.getSetting("image_quality") || "original"),
    "app-platform": "android",
    "app-build-version": "45",
    "Content-Type": "application/json; charset=UTF-8",
    "user-agent": "okhttp/3.8.1",
    "version": "v1.5.4",
    "signature": signature
  };
}

function buildPicaMediaUrl(media) {
  if (!media || !media.path) return null;
  if (media.path.startsWith("http://") || media.path.startsWith("https://")) return media.path;
  const fs = (media.fileServer || "https://storage1.picacomic.com").replace(/\/$/, "");
  const cleanPath = media.path.replace(/^\/+/, "");
  if (cleanPath.startsWith("static/")) return fs + "/" + cleanPath;
  return fs + "/static/" + cleanPath;
}

async function picaRequest(ctx, method, pathWithQuery, bodyObj, cachePolicy) {
  const token = await ctx.storage.getSecret(TOKEN_SECRET_KEY);
  if (!token && pathWithQuery !== "auth/sign-in") {
    throw ctx.errors.authExpired("请先在 PicaComic 图源设置中登录账号");
  }
  const res = await ctx.http.request({
    url: getApiBase(ctx) + "/" + pathWithQuery.replace(/^\//, ""),
    method,
    headers: buildPicaHeaders(ctx, method, pathWithQuery, token || ""),
    body: bodyObj ? JSON.stringify(bodyObj) : undefined,
    cachePolicy: cachePolicy || (method === "GET" ? "default" : "no_cache")
  });
  if (res.status === 401) {
    throw ctx.errors.authExpired("PicaComic 登录令牌已失效，请重新登录");
  }
  if (res.status === 429) {
    throw ctx.errors.rateLimited(15000);
  }
  if (res.status < 200 || res.status >= 300) {
    throw ctx.errors.networkError("PicaComic HTTP " + res.status);
  }
  const parsed = JSON.parse(res.text);
  if (parsed.code && parsed.code !== 200) {
    throw ctx.errors.networkError("PicaComic API " + parsed.code + ": " + (parsed.message || ""));
  }
  return parsed.data || {};
}

function mapComicItem(raw) {
  const coverUrl = buildPicaMediaUrl(raw.thumb);
  return {
    id: String(raw._id || raw.id),
    mediaType: "comic",
    title: raw.title || "Untitled",
    subtitle: raw.author || undefined,
    cover: coverUrl ? { url: coverUrl } : undefined,
    authors: raw.author ? [raw.author] : [],
    status: raw.finished ? "completed" : "ongoing",
    badge: Array.isArray(raw.categories) && raw.categories.length > 0 ? raw.categories[0] : undefined
  };
}

definePlugin({
  manifest: {
    id: "org.miori.source.picacomic",
    name: "PicaComic (哔咔漫画)",
    version: "1.0.0",
    apiVersion: 1,
    minAppVersion: "0.1.0",
    lang: "zh-CN",
    mediaTypes: ["comic"],
    nsfw: true,
    baseUrls: [DEFAULT_API_BASE],
    description: "PicaComic 官方协议源（HMAC-SHA256 签名、多榜单 Feed、进阶搜索、加密账密登录与评论点赞）。",
    capabilities: ["popular", "latest", "search", "feeds", "auth", "comments"],
    rateLimit: { permits: 4, periodMs: 1000 }
  },

  async init(ctx) {
    ctx.log.info("PicaComic plugin initialized");
  },

  getSettings() {
    return [
      {
        type: "input",
        key: "base_url",
        title: "API 域名",
        default: DEFAULT_API_BASE
      },
      {
        type: "select",
        key: "app_channel",
        title: "分流通道",
        options: [
          { value: "1", label: "分流 1" },
          { value: "2", label: "分流 2" },
          { value: "3", label: "分流 3 (默认)" }
        ],
        default: "3"
      },
      {
        type: "select",
        key: "image_quality",
        title: "图片画质",
        options: [
          { value: "original", label: "原图 (original)" },
          { value: "high", label: "高清 (high)" },
          { value: "medium", label: "标准 (medium)" },
          { value: "low", label: "流畅 (low)" }
        ],
        default: "original"
      }
    ];
  },

  getAuthSchemes() {
    return [
      {
        type: "credentials",
        usernameLabel: "哔咔账号 / 邮箱",
        passwordLabel: "密码",
        passwordIsSecret: true
      }
    ];
  },

  async login(ctx, payload) {
    const account = (payload && payload.username ? String(payload.username) : "").trim();
    const password = (payload && payload.password ? String(payload.password) : "").trim();
    if (!account || !password) {
      throw ctx.errors.authExpired("请填写哔咔账号和密码");
    }
    const data = await picaRequest(ctx, "POST", "auth/sign-in", { email: account, password }, "no_cache");
    if (!data.token) {
      throw ctx.errors.authExpired("登录未返回有效 Token");
    }
    await ctx.storage.setSecret(TOKEN_SECRET_KEY, data.token);
    await ctx.storage.set("pica_username", account);
    return { loggedIn: true, displayName: account };
  },

  async getAuthState(ctx) {
    const token = await ctx.storage.getSecret(TOKEN_SECRET_KEY);
    const username = await ctx.storage.get("pica_username");
    return {
      loggedIn: Boolean(token),
      displayName: token ? (username || "PicaComic Member") : undefined
    };
  },

  async logout(ctx) {
    await ctx.storage.removeSecret(TOKEN_SECRET_KEY);
    await ctx.storage.remove("pica_username");
  },

  async getFeeds() {
    return [
      { id: "H24", title: "24小时榜", mediaType: "comic" },
      { id: "D7", title: "7日榜", mediaType: "comic" },
      { id: "D30", title: "30日榜", mediaType: "comic" }
    ];
  },

  async loadFeed(ctx, feedId) {
    const tt = ["H24", "D7", "D30"].includes(feedId) ? feedId : "H24";
    const data = await picaRequest(ctx, "GET", "comics/leaderboard?tt=" + tt + "&ct=VC");
    const list = Array.isArray(data.comics) ? data.comics : [];
    return { items: list.map(mapComicItem), hasNext: false };
  },

  async getPopular(ctx, req) {
    return this.loadFeed(ctx, "H24", {}, req);
  },

  async getLatest(ctx, req) {
    const data = await picaRequest(ctx, "GET", "comics?page=" + req.page + "&s=dd");
    const comics = data.comics || {};
    const docs = Array.isArray(comics.docs) ? comics.docs : [];
    return {
      items: docs.map(mapComicItem),
      hasNext: Number(comics.page || req.page) < Number(comics.pages || 1)
    };
  },

  async getSearchFilters() {
    return [
      {
        type: "sort",
        id: "sort",
        label: "排序方式",
        options: [
          { value: "dd", label: "最新更新" },
          { value: "da", label: "最早发布" },
          { value: "ld", label: "最多爱心" },
          { value: "vd", label: "最多指名" }
        ],
        default: { value: "dd", ascending: false }
      }
    ];
  },

  async search(ctx, query, filters, req) {
    const q = (query || "").trim();
    const sortVal = (filters && filters.sort && filters.sort.value) || "dd";
    const data = await picaRequest(
      ctx,
      "POST",
      "comics/advanced-search?page=" + req.page,
      { keyword: q || "汉化", sort: sortVal },
      "no_cache"
    );
    const comics = data.comics || {};
    const docs = Array.isArray(comics.docs) ? comics.docs : [];
    return {
      items: docs.map(mapComicItem),
      hasNext: Number(comics.page || req.page) < Number(comics.pages || 1)
    };
  },

  async getDetail(ctx, mediaId, mediaType) {
    const detailData = await picaRequest(ctx, "GET", "comics/" + encodeURIComponent(mediaId));
    const comic = detailData.comic || {};
    const chapters = [];
    let epPage = 1;
    let totalEpPages = 1;
    while (epPage <= totalEpPages && epPage <= 25) {
      const epRes = await picaRequest(ctx, "GET", "comics/" + encodeURIComponent(mediaId) + "/eps?page=" + epPage);
      const eps = epRes.eps || {};
      totalEpPages = Number(eps.pages || 1);
      (Array.isArray(eps.docs) ? eps.docs : []).forEach((ep) => {
        chapters.push({
          id: String(ep.order),
          title: ep.title || ("第 " + ep.order + " 话"),
          group: "正篇",
          number: Number(ep.order || chapters.length + 1)
        });
      });
      epPage++;
    }

    const coverUrl = buildPicaMediaUrl(comic.thumb);
    const tagGroups = {};
    if (Array.isArray(comic.categories) && comic.categories.length > 0) tagGroups.categories = comic.categories;
    if (Array.isArray(comic.tags) && comic.tags.length > 0) tagGroups.tags = comic.tags;
    if (comic.chineseTeam) tagGroups.translator = [comic.chineseTeam];

    return {
      id: String(comic._id || mediaId),
      mediaType,
      title: comic.title || mediaId,
      cover: coverUrl ? { url: coverUrl } : undefined,
      description: comic.description || "",
      authors: comic.author ? [comic.author] : [],
      tagGroups,
      status: comic.finished ? "completed" : "ongoing",
      chapters
    };
  },

  async getComicPages(ctx, mediaId, chapterId) {
    const pages = [];
    let page = 1;
    let totalPages = 1;
    while (page <= totalPages && page <= 50) {
      const data = await picaRequest(
        ctx,
        "GET",
        "comics/" + encodeURIComponent(mediaId) + "/order/" + encodeURIComponent(chapterId) + "/pages?page=" + page
      );
      const pg = data.pages || {};
      totalPages = Number(pg.pages || 1);
      (Array.isArray(pg.docs) ? pg.docs : []).forEach((doc) => {
        const url = buildPicaMediaUrl(doc.media);
        if (url) {
          pages.push({ index: pages.length, image: { url } });
        }
      });
      page++;
    }
    return pages;
  },

  async getComments(ctx, mediaId, mediaType, req) {
    const data = await picaRequest(ctx, "GET", "comics/" + encodeURIComponent(mediaId) + "/comments?page=" + req.page);
    const cm = data.comments || {};
    const docs = Array.isArray(cm.docs) ? cm.docs : [];
    return {
      items: docs.map((c) => ({
        id: String(c._id),
        author: (c._user && c._user.name) || "Pica用户",
        content: c.content || "",
        likeCount: Number(c.likesCount || 0),
        isLiked: Boolean(c.isLiked),
        replyCount: Number(c.commentsCount || 0)
      })),
      hasNext: Number(cm.page || req.page) < Number(cm.pages || 1)
    };
  },

  async postComment(ctx, req) {
    await picaRequest(ctx, "POST", "comics/" + encodeURIComponent(req.mediaId) + "/comments", {
      content: req.content
    });
  },

  async likeComment(ctx, commentId) {
    await picaRequest(ctx, "POST", "comments/" + encodeURIComponent(commentId) + "/like", {});
  }
});
