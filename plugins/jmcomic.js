/**
 * JMComic (禁漫天堂) real source plugin for Miori.
 * Uses mobile API token signing, AES-ECB-PKCS7 payload decryption, and native vertical_tile_reverse unscrambling.
 */
const APP_TOKEN_SECRET = "185Hcomic3PAPP7R";
const APP_TOKEN_SECRET_2 = "18comicAPPContent";
const APP_VERSION = "2.1.14";

const API_MIRRORS = [
  "https://www.cdnutc.club",
  "https://www.cdnutc.cc",
  "https://www.cdngwc.net",
  "https://www.cdngwc.club"
];

const IMG_MIRRORS = [
  "https://cdn-msp.jmdanjonproxy.vip",
  "https://cdn-msp2.jmdanjonproxy.vip",
  "https://cdn-msp.jmdanjonproxy.xyz",
  "https://cdn-msp.jmapiproxy3.cc"
];

function getImgHost(ctx) {
  return ctx.storage.getSetting("image_host") || IMG_MIRRORS[0];
}

function getApiMirrors(ctx) {
  const preferred = ctx.storage.getSetting("api_domain");
  const out = [];
  if (preferred) out.push(preferred);
  API_MIRRORS.forEach((m) => {
    if (!out.includes(m)) out.push(m);
  });
  return out;
}

function getScrambleSlices(ctx, scrambleId, chapterId, fileNameNoExt) {
  const sid = Number(scrambleId || 220980);
  const aid = Number(chapterId);
  if (!Number.isFinite(aid) || aid < sid) return 0;
  if (aid < 268850) return 10;
  const x = aid < 421926 ? 10 : 8;
  const hash = ctx.crypto.md5Hex(String(aid) + fileNameNoExt);
  const lastCode = hash.charCodeAt(hash.length - 1);
  return (lastCode % x) * 2 + 2;
}

async function jmRequest(ctx, path, isChapterEndpoint) {
  const mirrors = getApiMirrors(ctx);
  let lastErr = "JMComic request failed";

  for (const base of mirrors) {
    const ts = String(Math.floor(Date.now() / 1000));
    const secret = isChapterEndpoint ? APP_TOKEN_SECRET_2 : APP_TOKEN_SECRET;
    const token = ctx.crypto.md5Hex(ts + secret);
    let res;
    try {
      res = await ctx.http.request({
        url: base + path,
        method: "GET",
        headers: {
          "token": token,
          "tokenparam": ts + "," + APP_VERSION,
          "User-Agent": "Mozilla/5.0 (Linux; Android 11; Pixel 5) AppleWebKit/537.36 Chrome/120.0.0.0 Mobile Safari/537.36",
          "Accept": "application/json"
        },
        cachePolicy: "default"
      });
    } catch (e) {
      lastErr = base + " -> " + e;
      continue;
    }

    if (res.status < 200 || res.status >= 300) {
      lastErr = base + " -> HTTP " + res.status;
      continue;
    }

    let envelope;
    try {
      envelope = JSON.parse(res.text);
    } catch (_) {
      lastErr = base + " -> non-JSON body";
      continue;
    }
    if (envelope.code !== 200 || !envelope.data) {
      lastErr = base + " -> code " + envelope.code;
      continue;
    }
    if (typeof envelope.data !== "string") {
      return envelope.data;
    }

    const aesKey = ctx.crypto.md5Hex(ts + APP_TOKEN_SECRET);
    const decrypted = ctx.crypto.aesDecrypt({
      mode: "ECB",
      padding: "PKCS7",
      data: envelope.data,
      dataEncoding: "base64",
      key: aesKey,
      keyEncoding: "utf8",
      outputEncoding: "utf8"
    });
    return JSON.parse(decrypted);
  }
  throw ctx.errors.networkError(lastErr);
}

function mapListItem(ctx, raw) {
  const id = String(raw.id || "");
  const imgHost = getImgHost(ctx);
  const category = raw.category && raw.category.title ? raw.category.title : "";
  return {
    id,
    mediaType: "comic",
    title: raw.name || ("JM" + id),
    subtitle: raw.author ? String(raw.author) : undefined,
    cover: {
      url: imgHost + "/media/albums/" + id + "_3x4.jpg",
      fallbackUrls: IMG_MIRRORS.slice(1).map((h) => h + "/media/albums/" + id + "_3x4.jpg"),
      headers: { Referer: getApiMirrors(ctx)[0] + "/" }
    },
    authors: raw.author ? [String(raw.author)] : [],
    status: "unknown",
    badge: category || ("JM" + id)
  };
}

definePlugin({
  manifest: {
    id: "org.miori.source.jmcomic",
    name: "禁漫天堂 (JMComic)",
    version: "1.0.0",
    apiVersion: 1,
    minAppVersion: "0.1.0",
    lang: "zh-CN",
    mediaTypes: ["comic"],
    nsfw: true,
    baseUrls: API_MIRRORS,
    description: "JMComic 移动端 API 协议源（MD5 令牌签名、AES-ECB 接口解密与原生切片反混淆）。",
    capabilities: ["popular", "latest", "search", "comments", "deep_link"],
    rateLimit: { permits: 4, periodMs: 1000 }
  },

  async init(ctx) {
    ctx.log.info("JMComic initialized, primary=" + getApiMirrors(ctx)[0]);
  },

  getSettings() {
    return [
      {
        type: "select",
        key: "api_domain",
        title: "API 分流节点",
        options: API_MIRRORS.map((u) => ({ value: u, label: u.replace("https://", "") })),
        default: API_MIRRORS[0]
      },
      {
        type: "select",
        key: "image_host",
        title: "图片 CDN 节点",
        options: IMG_MIRRORS.map((u) => ({ value: u, label: u.replace("https://", "") })),
        default: IMG_MIRRORS[0]
      },
      {
        type: "action",
        key: "probe_setting",
        title: "探测 API 与加密连通性",
        actionText: "立即测速"
      }
    ];
  },

  async onSettingAction(ctx, key) {
    if (key !== "probe_setting") return;
    const data = await jmRequest(ctx, "/setting", false);
    const appVer = data.version || "ok";
    return "连通正常，服务端版本：" + appVer;
  },

  async getPopular(ctx, req) {
    const data = await jmRequest(ctx, "/categories/filter?page=" + req.page + "&o=mv&c=0", false);
    const list = Array.isArray(data.content) ? data.content : [];
    const total = Number(data.total || 0);
    return {
      items: list.map((it) => mapListItem(ctx, it)),
      hasNext: list.length >= 20 && (total === 0 || req.page * 80 < total)
    };
  },

  async getLatest(ctx, req) {
    const data = await jmRequest(ctx, "/categories/filter?page=" + req.page + "&o=mr&c=0", false);
    const list = Array.isArray(data.content) ? data.content : [];
    return {
      items: list.map((it) => mapListItem(ctx, it)),
      hasNext: list.length >= 20
    };
  },

  async getSearchFilters() {
    return [
      {
        type: "sort",
        id: "o",
        label: "排序",
        options: [
          { value: "mv", label: "总排行" },
          { value: "mr", label: "最新" },
          { value: "mp", label: "图片数" },
          { value: "tf", label: "最多爱心" }
        ],
        default: { value: "mv", ascending: false }
      },
      {
        type: "select",
        id: "c",
        label: "分类",
        options: [
          { value: "0", label: "全部" },
          { value: "doujin", label: "同人" },
          { value: "single", label: "单本" },
          { value: "short", label: "短篇" },
          { value: "hanman", label: "韩漫" },
          { value: "meiman", label: "美漫" }
        ],
        default: "0"
      }
    ];
  },

  async search(ctx, query, filters, req) {
    const q = (query || "").trim();
    const sortVal = (filters && filters.o && filters.o.value) || "mv";
    const catVal = (filters && filters.c) || "0";

    const jmDirect = q.match(/^(?:jm)?(\d{5,8})$/i);
    if (jmDirect && req.page === 1) {
      const aid = jmDirect[1];
      const album = await jmRequest(ctx, "/album?id=" + aid, false);
      if (album && album.name) {
        return {
          items: [mapListItem(ctx, album)],
          hasNext: false
        };
      }
    }

    const path = q
      ? "/search?search_query=" + encodeURIComponent(q) + "&page=" + req.page + "&o=" + encodeURIComponent(sortVal)
      : "/categories/filter?page=" + req.page + "&o=" + encodeURIComponent(sortVal) + "&c=" + encodeURIComponent(catVal);
    const data = await jmRequest(ctx, path, false);
    const list = Array.isArray(data.content) ? data.content : [];
    return {
      items: list.map((it) => mapListItem(ctx, it)),
      hasNext: list.length >= 20
    };
  },

  resolveDeepLink(urlOrText) {
    const m = (urlOrText || "").trim().match(/(?:^JM(\d{5,8})$|\/album\/(\d+))/i);
    const id = m && (m[1] || m[2]);
    return id ? { mediaType: "comic", mediaId: id } : null;
  },

  async getDetail(ctx, mediaId, mediaType) {
    const album = await jmRequest(ctx, "/album?id=" + encodeURIComponent(mediaId), false);
    const imgHost = getImgHost(ctx);
    const series = Array.isArray(album.series) ? album.series : [];
    const chapters = series.length > 0
      ? series.map((s, idx) => ({
          id: String(s.id),
          title: s.name || ("第 " + (s.sort || idx + 1) + " 话"),
          group: "正篇",
          number: Number(s.sort || idx + 1)
        }))
      : [{
          id: String(album.id || mediaId),
          title: "全一话",
          group: "正篇",
          number: 1
        }];

    const authors = Array.isArray(album.author)
      ? album.author.filter(Boolean)
      : (album.author ? [String(album.author)] : []);
    const tags = Array.isArray(album.tags) ? album.tags.filter(Boolean) : [];
    const actors = Array.isArray(album.actors) ? album.actors.filter(Boolean) : [];
    const tagGroups = {};
    if (tags.length > 0) tagGroups.tags = tags;
    if (actors.length > 0) tagGroups.characters = actors;

    return {
      id: String(album.id || mediaId),
      mediaType,
      title: album.name || ("JM" + mediaId),
      url: getApiMirrors(ctx)[0] + "/album/" + mediaId,
      cover: {
        url: imgHost + "/media/albums/" + mediaId + "_3x4.jpg",
        fallbackUrls: IMG_MIRRORS.slice(1).map((h) => h + "/media/albums/" + mediaId + "_3x4.jpg")
      },
      description: album.description || "",
      authors,
      tagGroups,
      status: series.length > 1 ? "ongoing" : "completed",
      chapters
    };
  },

  async getComicPages(ctx, mediaId, chapterId) {
    const ch = await jmRequest(ctx, "/chapter?id=" + encodeURIComponent(chapterId), true);
    const images = Array.isArray(ch.images) ? ch.images : [];
    const scrambleId = Number(ch.scramble_id || 220980);
    const imgHost = getImgHost(ctx);
    const refHeaders = { Referer: getApiMirrors(ctx)[0] + "/" };

    return images.map((fileName, index) => {
      const cleanName = String(fileName);
      const dotIdx = cleanName.lastIndexOf(".");
      const baseName = dotIdx > 0 ? cleanName.slice(0, dotIdx) : cleanName;
      const slices = getScrambleSlices(ctx, scrambleId, chapterId, baseName);
      return {
        index,
        image: {
          url: imgHost + "/media/photos/" + chapterId + "/" + cleanName,
          fallbackUrls: IMG_MIRRORS.filter((h) => h !== imgHost).map((h) => h + "/media/photos/" + chapterId + "/" + cleanName),
          headers: refHeaders,
          transforms: slices > 0
            ? [{ type: "vertical_tile_reverse", slices, remainderMode: "bottom_to_first" }]
            : []
        }
      };
    });
  },

  async getComments(ctx, mediaId, mediaType, req) {
    const data = await jmRequest(ctx, "/forum?page=" + req.page + "&mode=manhua&aid=" + encodeURIComponent(mediaId), false);
    const list = Array.isArray(data.list) ? data.list : [];
    return {
      items: list.map((c) => ({
        id: String(c.CID || c.id || Math.random()),
        author: c.username || c.nickname || "JM用户",
        content: c.content || "",
        likeCount: Number(c.likes || 0)
      })),
      hasNext: list.length >= 10
    };
  }
});
