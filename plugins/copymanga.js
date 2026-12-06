/**
 * CopyManga (拷贝漫画) real source plugin for Miori.
 * Uses official app v3.0.6 HMAC-SHA256 request signing and group chapter APIs.
 */
const COPY_SECRET_B64 = "M2FmMDg1OTAzMTEwMzJlZmUwNjYwNTUwYTA1NjNhNTM=";
const DEFAULT_API = "https://api.copy2000.online";
const detailUuidCache = {};

function pad2(n) {
  return n < 10 ? "0" + n : String(n);
}

async function ensureIds(ctx) {
  let deviceInfo = await ctx.storage.get("copy_deviceinfo");
  if (!deviceInfo) {
    deviceInfo = "android-" + ctx.crypto.randomBytesHex(8);
    await ctx.storage.set("copy_deviceinfo", deviceInfo);
  }
  let device = await ctx.storage.get("copy_device");
  if (!device) {
    device = "SM-" + ctx.crypto.randomBytesHex(4).toUpperCase();
    await ctx.storage.set("copy_device", device);
  }
  let pseudoid = await ctx.storage.get("copy_pseudoid");
  if (!pseudoid) {
    pseudoid = ctx.crypto.randomBytesHex(8);
    await ctx.storage.set("copy_pseudoid", pseudoid);
  }
  return { deviceInfo, device, pseudoid };
}

async function copyHeaders(ctx) {
  const now = new Date();
  const dt = now.getFullYear() + "." + pad2(now.getMonth() + 1) + "." + pad2(now.getDate());
  const ts = String(Math.floor(now.getTime() / 1000));
  const key = ctx.crypto.base64Decode(COPY_SECRET_B64);
  const sig = ctx.crypto.hmacHex("SHA256", key, ts);
  const token = await ctx.storage.getSecret("copy_token");
  const ids = await ensureIds(ctx);
  const region = ctx.storage.getSetting("region") || "0";

  return {
    "User-Agent": "COPY/3.0.6",
    "source": "copyApp",
    "deviceinfo": ids.deviceInfo,
    "dt": dt,
    "platform": "3",
    "referer": "com.copymanga.app-3.0.6",
    "version": "3.0.6",
    "device": ids.device,
    "pseudoid": ids.pseudoid,
    "Accept": "application/json",
    "webp": "1",
    "region": String(region),
    "authorization": token ? "Token " + token : "Token",
    "umstring": "b4c89ca4104ea9a97750314d791520ac",
    "x-auth-timestamp": ts,
    "x-auth-signature": sig
  };
}

function getApiBase(ctx) {
  return ctx.storage.getSetting("api_domain") || DEFAULT_API;
}

async function copyGetJson(ctx, path, cachePolicy) {
  const base = getApiBase(ctx);
  const headers = await copyHeaders(ctx);
  const res = await ctx.http.request({
    url: base + path,
    method: "GET",
    headers,
    cachePolicy: cachePolicy || "default"
  });
  if (res.status === 210 || res.status === 429) {
    throw ctx.errors.rateLimited(15000);
  }
  if (res.status === 401) {
    throw ctx.errors.authExpired("CopyManga 登录态已过期");
  }
  if (res.status < 200 || res.status >= 300) {
    throw ctx.errors.networkError("CopyManga HTTP " + res.status);
  }
  let parsed;
  try {
    parsed = JSON.parse(res.text);
  } catch (e) {
    throw ctx.errors.networkError("CopyManga returned non-JSON payload (" + e + ")");
  }
  if (parsed.code === 210) {
    throw ctx.errors.rateLimited(15000);
  }
  if (parsed.code !== 200 || !parsed.results) {
    throw ctx.errors.networkError("CopyManga API error " + parsed.code + ": " + (parsed.message || ""));
  }
  return parsed.results;
}

function mapComicCard(raw) {
  const item = raw.comic ? raw.comic : raw;
  const authors = Array.isArray(item.author) ? item.author.map((a) => a.name).filter(Boolean) : [];
  return {
    id: item.path_word,
    mediaType: "comic",
    title: item.name || item.path_word,
    subtitle: authors.join(" / ") || undefined,
    cover: item.cover ? { url: item.cover, headers: { Referer: "https://www.copy20.com/" } } : undefined,
    authors,
    status: "unknown",
    badge: item.datetime_updated || (item.popular ? String(item.popular) : undefined)
  };
}

function mapStatus(display) {
  if (!display) return "unknown";
  if (display.includes("连载") || display.includes("連載")) return "ongoing";
  if (display.includes("完结") || display.includes("完結") || display.includes("短篇")) return "completed";
  return "unknown";
}

function applyImageQuality(url, quality) {
  if (!url) return url;
  return url.replace(/\.c\d+x\./, ".c" + quality + "x.");
}

definePlugin({
  manifest: {
    id: "org.miori.source.copymanga",
    name: "拷贝漫画 (CopyManga)",
    version: "1.0.0",
    apiVersion: 1,
    minAppVersion: "0.1.0",
    lang: "zh-CN",
    mediaTypes: ["comic"],
    nsfw: false,
    baseUrls: ["https://api.copy2000.online", "https://api.copy202601.com", "https://api.mangacopy.com"],
    description: "拷贝漫画官方 App 接口源（HMAC-SHA256 签名、多分组章节、Web 回退与评论）。",
    capabilities: ["popular", "latest", "search", "auth", "comments", "deep_link"],
    rateLimit: { permits: 3, periodMs: 1000 }
  },

  async init(ctx) {
    ctx.log.info("CopyManga plugin initialized, api=" + getApiBase(ctx));
  },

  getSettings() {
    return [
      {
        type: "select",
        key: "api_domain",
        title: "API 域名",
        options: [
          { value: "https://api.copy2000.online", label: "api.copy2000.online (推荐)" },
          { value: "https://api.copy202601.com", label: "api.copy202601.com" },
          { value: "https://api.mangacopy.com", label: "api.mangacopy.com" }
        ],
        default: DEFAULT_API
      },
      {
        type: "select",
        key: "region",
        title: "CDN 线路区域",
        options: [
          { value: "0", label: "海外 / 国际 CDN" },
          { value: "1", label: "大陆优化线路" }
        ],
        default: "0"
      },
      {
        type: "select",
        key: "image_quality",
        title: "漫画图质",
        options: [
          { value: "1500", label: "原画高清 (1500px)" },
          { value: "1200", label: "均衡 (1200px)" },
          { value: "800", label: "省流 (800px)" }
        ],
        default: "1500"
      }
    ];
  },

  getAuthSchemes() {
    return [
      {
        type: "credentials",
        usernameLabel: "拷贝漫画账号",
        passwordLabel: "密码",
        passwordIsSecret: true
      }
    ];
  },

  async login(ctx, payload) {
    const account = (payload && payload.username ? String(payload.username) : "").trim();
    const password = (payload && payload.password ? String(payload.password) : "").trim();
    if (!account || !password) {
      throw ctx.errors.authExpired("请填写账号和密码");
    }
    const salt = Math.floor(1000 + Math.random() * 9000);
    const pwdB64 = ctx.crypto.base64Encode(password + "-" + salt);
    const base = getApiBase(ctx);
    const headers = await copyHeaders(ctx);
    headers["Content-Type"] = "application/x-www-form-urlencoded;charset=utf-8";
    const res = await ctx.http.request({
      url: base + "/api/v3/login",
      method: "POST",
      headers,
      body: { username: account, password: pwdB64, salt: String(salt), authorization: "Token+" },
      cachePolicy: "no_cache"
    });
    if (res.status !== 200) {
      throw ctx.errors.authExpired("CopyManga 登录失败 (HTTP " + res.status + ")");
    }
    const json = JSON.parse(res.text);
    const token = json.results && json.results.token;
    if (!token) {
      throw ctx.errors.authExpired(json.message || "未返回登录 Token");
    }
    await ctx.storage.setSecret("copy_token", token);
    await ctx.storage.set("copy_username", account);
    return { loggedIn: true, displayName: account };
  },

  async getAuthState(ctx) {
    const token = await ctx.storage.getSecret("copy_token");
    const username = await ctx.storage.get("copy_username");
    return { loggedIn: Boolean(token), displayName: token ? (username || "CopyManga Member") : undefined };
  },

  async logout(ctx) {
    await ctx.storage.removeSecret("copy_token");
    await ctx.storage.remove("copy_username");
  },

  async getPopular(ctx, req) {
    const offset = (req.page - 1) * 24;
    const res = await copyGetJson(ctx, "/api/v3/comics?limit=24&offset=" + offset + "&ordering=-popular");
    const list = Array.isArray(res.list) ? res.list : [];
    const total = Number(res.total || list.length);
    return {
      items: list.map(mapComicCard),
      hasNext: offset + list.length < total
    };
  },

  async getLatest(ctx, req) {
    const offset = (req.page - 1) * 24;
    const res = await copyGetJson(ctx, "/api/v3/comics?limit=24&offset=" + offset + "&ordering=-datetime_updated");
    const list = Array.isArray(res.list) ? res.list : [];
    const total = Number(res.total || list.length);
    return {
      items: list.map(mapComicCard),
      hasNext: offset + list.length < total
    };
  },

  async getSearchFilters() {
    return [
      {
        type: "sort",
        id: "ordering",
        label: "排序方式（无关键字时生效）",
        options: [
          { value: "-popular", label: "人气最高" },
          { value: "-datetime_updated", label: "最近更新" }
        ],
        default: { value: "-popular", ascending: false }
      },
      {
        type: "select",
        id: "theme",
        label: "题材分类",
        options: [
          { value: "", label: "全部题材" },
          { value: "rexue", label: "热血" },
          { value: "maoxian", label: "冒险" },
          { value: "kehuan", label: "科幻" },
          { value: "qihuan", label: "奇幻" },
          { value: "gaoxiao", label: "搞笑" },
          { value: "aiqing", label: "恋爱" },
          { value: "xuanyi", label: "悬疑" },
          { value: "shenghuo", label: "生活" }
        ],
        default: ""
      }
    ];
  },

  async search(ctx, query, filters, req) {
    const offset = (req.page - 1) * 24;
    const q = (query || "").trim();
    if (q) {
      const res = await copyGetJson(
        ctx,
        "/api/v3/search/comic?limit=24&offset=" + offset + "&q=" + encodeURIComponent(q) + "&q_type="
      );
      const list = Array.isArray(res.list) ? res.list : [];
      const total = Number(res.total || list.length);
      return {
        items: list.map(mapComicCard),
        hasNext: offset + list.length < total
      };
    }

    const ordering = (filters && filters.ordering && filters.ordering.value) || "-popular";
    const theme = (filters && filters.theme) || "";
    const themeParam = theme ? "&theme=" + encodeURIComponent(theme) : "";
    const res = await copyGetJson(
      ctx,
      "/api/v3/comics?limit=24&offset=" + offset + "&ordering=" + encodeURIComponent(ordering) + themeParam
    );
    const list = Array.isArray(res.list) ? res.list : [];
    const total = Number(res.total || list.length);
    return {
      items: list.map(mapComicCard),
      hasNext: offset + list.length < total
    };
  },

  resolveDeepLink(urlOrText) {
    const m = (urlOrText || "").match(/\/comic\/([a-zA-Z0-9_-]+)/);
    return m ? { mediaType: "comic", mediaId: m[1] } : null;
  },

  async getDetail(ctx, mediaId, mediaType) {
    const inMainland = ctx.storage.getSetting("region") === "1" ? "true" : "false";
    try {
      const detail = await copyGetJson(
        ctx,
        "/api/v3/comic2/" + encodeURIComponent(mediaId) + "?in_mainland=" + inMainland + "&platform=3"
      );
      const comic = detail.comic;
      if (comic.uuid) {
        detailUuidCache[mediaId] = comic.uuid;
      }

      const groupsObj = detail.groups || { default: { path_word: "default", name: "默认" } };
      const chapters = [];
      for (const gKey of Object.keys(groupsObj)) {
        const grp = groupsObj[gKey] || { path_word: gKey, name: gKey };
        const groupPath = grp.path_word || gKey;
        const groupTitle = grp.name || groupPath;
        let chOffset = 0;
        let chTotal = 1;
        while (chOffset < chTotal && chOffset < 1000) {
          const pageRes = await copyGetJson(
            ctx,
            "/api/v3/comic/" + encodeURIComponent(mediaId) + "/group/" + encodeURIComponent(groupPath) + "/chapters?limit=100&offset=" + chOffset
          );
          const list = Array.isArray(pageRes.list) ? pageRes.list : [];
          chTotal = Number(pageRes.total || list.length);
          list.forEach((ch, idx) => {
            chapters.push({
              id: ch.uuid,
              title: ch.name || ("第 " + (chOffset + idx + 1) + " 话"),
              group: groupTitle,
              number: typeof ch.index === "number" ? ch.index + 1 : chOffset + idx + 1
            });
          });
          if (list.length === 0) break;
          chOffset += list.length;
        }
      }

      const authors = Array.isArray(comic.author) ? comic.author.map((a) => a.name).filter(Boolean) : [];
      const themes = Array.isArray(comic.theme) ? comic.theme.map((t) => t.name).filter(Boolean) : [];

      return {
        id: comic.path_word || mediaId,
        mediaType,
        title: comic.name || mediaId,
        url: "https://www.copy20.com/comic/" + (comic.path_word || mediaId),
        cover: comic.cover ? { url: comic.cover, headers: { Referer: "https://www.copy20.com/" } } : undefined,
        description: comic.brief || "",
        authors,
        tagGroups: themes.length > 0 ? { theme: themes } : {},
        status: mapStatus(comic.status && comic.status.display),
        chapters,
        extra: comic.uuid ? { uuid: comic.uuid } : {}
      };
    } catch (err) {
      return await fetchCopyWebDetail(ctx, mediaId, mediaType, err);
    }
  },

  async getComicPages(ctx, mediaId, chapterId) {
    const inMainland = ctx.storage.getSetting("region") === "1" ? "true" : "false";
    const quality = ctx.storage.getSetting("image_quality") || "1500";
    try {
      const data = await copyGetJson(
        ctx,
        "/api/v3/comic/" + encodeURIComponent(mediaId) + "/chapter2/" + encodeURIComponent(chapterId) + "?in_mainland=" + inMainland + "&platform=3"
      );
      const ch = data.chapter || {};
      const contents = Array.isArray(ch.contents) ? ch.contents : [];
      const words = Array.isArray(ch.words) ? ch.words : [];

      const ordered = new Array(contents.length);
      if (words.length === contents.length) {
        for (let i = 0; i < contents.length; i++) {
          const targetPos = words[i];
          if (targetPos >= 0 && targetPos < ordered.length && !ordered[targetPos]) {
            ordered[targetPos] = contents[i];
          }
        }
      }
      const finalList = ordered.every(Boolean) ? ordered : contents;

      return finalList.map((entry, index) => ({
        index,
        image: {
          url: applyImageQuality(entry.url, quality),
          headers: { Referer: "https://www.copy20.com/" }
        }
      }));
    } catch (_) {
      return await fetchCopyWebPages(ctx, mediaId, chapterId, quality);
    }
  },

  async getComments(ctx, mediaId, mediaType, req) {
    let comicUuid = detailUuidCache[mediaId];
    if (!comicUuid) {
      try {
        const detail = await copyGetJson(ctx, "/api/v3/comic2/" + encodeURIComponent(mediaId) + "?platform=3");
        comicUuid = detail.comic && detail.comic.uuid;
        if (comicUuid) detailUuidCache[mediaId] = comicUuid;
      } catch (_) {
        return { items: [], hasNext: false };
      }
    }
    if (!comicUuid) return { items: [], hasNext: false };

    const offset = (req.page - 1) * 20;
    const res = await copyGetJson(
      ctx,
      "/api/v3/comments?comic_id=" + encodeURIComponent(comicUuid) + "&limit=20&offset=" + offset
    );
    const list = Array.isArray(res.list) ? res.list : [];
    const total = Number(res.total || list.length);
    return {
      items: list.map((c) => ({
        id: String(c.id),
        author: c.user_name || "匿名漫友",
        content: c.comment || "",
        replyCount: Number(c.count || 0)
      })),
      hasNext: offset + list.length < total
    };
  }
});

const WEB_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

function decryptCopyAesHex(ctx, cipherWithIv, keyUtf8) {
  if (!cipherWithIv || cipherWithIv.length <= 16 || !keyUtf8) return null;
  const iv = cipherWithIv.slice(0, 16);
  const hexData = cipherWithIv.slice(16);
  const plain = ctx.crypto.aesDecrypt({
    mode: "CBC",
    padding: "PKCS7",
    data: hexData,
    dataEncoding: "hex",
    key: keyUtf8,
    keyEncoding: "utf8",
    iv,
    ivEncoding: "utf8",
    outputEncoding: "utf8"
  });
  return JSON.parse(plain);
}

async function fetchCopyWebDetail(ctx, mediaId, mediaType, appErr) {
  const pageUrl = "https://www.copy20.com/comic/" + encodeURIComponent(mediaId);
  const htmlRes = await ctx.http.request({
    url: pageUrl,
    method: "GET",
    headers: { "User-Agent": WEB_UA, "Referer": "https://www.copy20.com/" },
    cachePolicy: "default"
  });
  if (htmlRes.status < 200 || htmlRes.status >= 300) {
    throw appErr;
  }
  const html = htmlRes.text || "";
  const doc = ctx.html.parse(html, "https://www.copy20.com");
  const titleEl = doc.selectFirst(".comicParticulars-title-right h6, h6");
  const coverEl = doc.selectFirst(".comicParticulars-left-img img");
  const introEl = doc.selectFirst("p.intro");
  const authors = doc.select("a[href*='/author/']").map((a) => a.text.trim()).filter(Boolean);
  const themes = doc.select("a[href*='/comics?theme=']").map((a) => a.text.replace(/^#/, "").trim()).filter(Boolean);

  const chapters = [];
  const cczMatch = html.match(/var\s+ccz\s*=\s*['"]([^'"]+)['"]/);
  const dntMatch = html.match(/id=["']dnt["'][^>]*value=["']([^"']+)["']/);
  if (cczMatch) {
    try {
      const chRes = await ctx.http.request({
        url: "https://www.copy20.com/comicdetail/" + encodeURIComponent(mediaId) + "/chapters",
        method: "GET",
        headers: {
          "User-Agent": WEB_UA,
          "Referer": pageUrl,
          "dnts": dntMatch ? dntMatch[1] : "9",
          "X-Requested-With": "XMLHttpRequest"
        },
        cachePolicy: "default"
      });
      if (chRes.status === 200) {
        const enc = JSON.parse(chRes.text);
        if (enc && typeof enc.results === "string") {
          const decoded = decryptCopyAesHex(ctx, enc.results, cczMatch[1]);
          const groups = (decoded && decoded.groups) || {};
          for (const gKey of Object.keys(groups)) {
            const grp = groups[gKey];
            const gName = grp.name || gKey;
            (grp.chapters || []).forEach((ch, idx) => {
              chapters.push({
                id: ch.id,
                title: ch.name || ("第 " + (idx + 1) + " 话"),
                group: gName,
                number: idx + 1
              });
            });
          }
        }
      }
    } catch (_) {
      // Non-fatal: Web chapter endpoint may return empty on regional blocks
    }
  }

  return {
    id: mediaId,
    mediaType,
    title: (titleEl && titleEl.text.trim()) || mediaId,
    url: pageUrl,
    cover: coverEl ? { url: coverEl.attr("data-src") || coverEl.absUrl("src") || "", headers: { Referer: "https://www.copy20.com/" } } : undefined,
    description: (introEl && introEl.text.trim()) || "",
    authors,
    tagGroups: themes.length > 0 ? { theme: themes } : {},
    status: "ongoing",
    chapters
  };
}

async function fetchCopyWebPages(ctx, mediaId, chapterId, quality) {
  const chUrl = "https://www.copy20.com/comic/" + encodeURIComponent(mediaId) + "/chapter/" + encodeURIComponent(chapterId);
  const res = await ctx.http.request({
    url: chUrl,
    method: "GET",
    headers: { "User-Agent": WEB_UA, "Referer": "https://www.copy20.com/comic/" + encodeURIComponent(mediaId) },
    cachePolicy: "default"
  });
  if (res.status < 200 || res.status >= 300) {
    throw ctx.errors.networkError("CopyManga chapter HTTP " + res.status);
  }
  const html = res.text || "";
  const ck = html.match(/contentKey=["']([^"']+)["']/);
  const keyMatch = html.match(/var\s+(?:ccy|dio|ccz)\s*=\s*['"]([^'"]+)['"]/);
  if (!ck || !keyMatch) {
    throw ctx.errors.rateLimited(15000);
  }
  const list = decryptCopyAesHex(ctx, ck[1], keyMatch[1]) || [];
  return list.map((entry, index) => ({
    index,
    image: {
      url: applyImageQuality(entry.url || entry, quality),
      headers: { Referer: "https://www.copy20.com/" }
    }
  }));
}
