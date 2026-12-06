/**
 * Protocol Pattern Template 02: Dynamic Mirror Settings, AES-CBC Decryption & Tile Unscramble
 *
 * Demonstrates:
 * - Source settings (`getSettings`) with mirror domain switcher + action health check (`onSettingAction`)
 * - Native AES-CBC PKCS7 encryption/decryption via `ctx.crypto.aesEncrypt` / `ctx.crypto.aesDecrypt`
 * - Native tile-descrambling image transform via `{ type: "vertical_tile_reverse" }`
 *
 * Note: Uses fictional `.invalid` endpoints with offline sample fixtures for `:plugin:cli` verification.
 */
const DEFAULT_MIRROR = "https://api.example.invalid";
const DEMO_AES_KEY = "1234567890abcdef";
const DEMO_AES_IV = "fedcba0987654321";

function getActiveMirror(ctx) {
  return ctx.storage.getSetting("mirror_domain") || DEFAULT_MIRROR;
}

function getSliceCount(albumId, scrambleFromId) {
  const numericId = Number(albumId);
  if (!Number.isFinite(numericId) || numericId < scrambleFromId) return 0;
  // Deterministic even slice count pattern (e.g. 2, 4, 6, 8, 10)
  return ((numericId % 5) + 1) * 2;
}

definePlugin({
  manifest: {
    id: "org.example.pattern.aes_tile_api",
    name: "Pattern 02 · AES API & Tile Unscramble",
    version: "1.0.0",
    apiVersion: 1,
    minAppVersion: "0.1.0",
    lang: "zh-CN",
    mediaTypes: ["comic"],
    nsfw: false,
    baseUrls: ["https://api.example.invalid", "https://mirror.example.invalid"],
    description: "Template for mirror settings, AES-CBC JSON envelope decryption, and vertical tile reversal.",
    capabilities: ["popular", "latest", "search"],
    rateLimit: { permits: 4, periodMs: 1000 }
  },

  async init(ctx) {
    ctx.log.info("AES Tile API initialized with mirror=" + getActiveMirror(ctx));
  },

  getSettings() {
    return [
      {
        type: "select",
        key: "mirror_domain",
        title: "API 镜像节点",
        summary: "主站不可达时切换备用线路",
        options: [
          { value: "https://api.example.invalid", label: "主线路 (.invalid)" },
          { value: "https://mirror.example.invalid", label: "备用镜像 (.invalid)" }
        ],
        default: DEFAULT_MIRROR
      },
      {
        type: "input",
        key: "scramble_threshold",
        title: "切图还原起始 ID",
        summary: "大于等于该 ID 的章节执行垂直分片还原",
        default: "220980",
        regex: "^[0-9]{1,9}$"
      },
      {
        type: "action",
        key: "probe_mirror",
        title: "测试当前节点连通性",
        summary: "生成动态请求密钥并探测延迟",
        actionText: "立即探测"
      }
    ];
  },

  async onSettingAction(ctx, key) {
    if (key !== "probe_mirror") return;
    const mirror = getActiveMirror(ctx);
    if (mirror.endsWith(".invalid")) {
      return "Offline mock OK: " + mirror + " (HMAC/AES ready)";
    }
    const res = await ctx.http.request({ url: mirror + "/health", cachePolicy: "no_cache" });
    return "HTTP " + res.status + " from " + mirror;
  },

  async getPopular(ctx, req) {
    const envelope = await fetchEncryptedCatalog(ctx, "/catalog?page=" + req.page);
    const items = envelope.list.map((row) => ({
      id: String(row.id),
      mediaType: "comic",
      title: row.title,
      authors: row.authors,
      cover: { url: "https://cdn.example.invalid/albums/" + row.id + ".webp" },
      status: "ongoing",
      badge: "Slices: " + (getSliceCount(row.id, 220980) || "Raw")
    }));
    return { items, hasNext: req.page < 2, totalPages: 2 };
  },

  async getLatest(ctx, req) {
    return this.getPopular(ctx, req);
  },

  async getSearchFilters() {
    return [
      {
        type: "sort",
        id: "order",
        label: "排序",
        options: [
          { value: "views", label: "热门" },
          { value: "newest", label: "最新" }
        ],
        default: { value: "views", ascending: false }
      }
    ];
  },

  async search(ctx, query, filters, req) {
    const pop = await this.getPopular(ctx, req);
    const q = (query || "").trim().toLowerCase();
    const filtered = q
      ? pop.items.filter((it) => it.title.toLowerCase().includes(q) || it.id.includes(q))
      : pop.items;
    return {
      items: filtered.length > 0 ? filtered : pop.items,
      hasNext: false
    };
  },

  async getDetail(ctx, mediaId, mediaType) {
    const envelope = await fetchEncryptedCatalog(ctx, "/album/" + mediaId);
    const matched = envelope.list.find((it) => String(it.id) === mediaId) || envelope.list[0];
    return {
      id: mediaId,
      mediaType,
      title: matched.title,
      url: getActiveMirror(ctx) + "/album/" + mediaId,
      cover: { url: "https://cdn.example.invalid/albums/" + mediaId + ".webp" },
      description: "演示 AES-CBC-PKCS7 原生加解密与 vertical_tile_reverse 切图还原管道。",
      authors: matched.authors,
      tagGroups: { genre: ["动作", "科幻"], format: ["分片混淆"] },
      status: "ongoing",
      updatedAt: 1764921600000,
      chapters: [
        { id: mediaId + ":ch-1", title: "第 1 话 AES + 切图还原", group: "连载", number: 1, pageCount: 3 },
        { id: mediaId + ":ch-2", title: "第 2 话 多分片测试", group: "连载", number: 2, pageCount: 2 }
      ]
    };
  },

  async getComicPages(ctx, mediaId) {
    const threshold = Number(ctx.storage.getSetting("scramble_threshold") || "220980");
    const slices = getSliceCount(mediaId, threshold) || 10;
    const mirror = getActiveMirror(ctx);
    return [0, 1, 2].map((index) => ({
      index,
      image: {
        url: "https://cdn.example.invalid/media/" + mediaId + "/00" + (index + 1) + ".webp",
        headers: { Referer: mirror + "/" },
        transforms: [
          {
            type: "vertical_tile_reverse",
            slices,
            remainderMode: "bottom_to_first"
          }
        ]
      }
    }));
  }
});

async function fetchEncryptedCatalog(ctx, path) {
  const mirror = getActiveMirror(ctx);
  let cipherB64;
  if (mirror.endsWith(".invalid")) {
    const payload = JSON.stringify({
      list: [
        { id: 350412, title: "重装战线物语 (AES + Tile)", authors: ["Studio Beta"] },
        { id: 350418, title: "暗流都市档案", authors: ["Archive Lab"] }
      ]
    });
    // Exercise QuickJS native AES-CBC encrypt -> decrypt roundtrip offline
    cipherB64 = ctx.crypto.aesEncrypt({
      mode: "CBC",
      padding: "PKCS7",
      data: payload,
      key: DEMO_AES_KEY,
      iv: DEMO_AES_IV,
      outputEncoding: "base64"
    });
  } else {
    const timestamp = String(Math.floor(Date.now() / 1000));
    const token = ctx.crypto.md5Hex(timestamp + DEMO_AES_KEY);
    const res = await ctx.http.request({
      url: mirror + path,
      headers: { token, tokenparam: timestamp + ",1.0.0" },
      cachePolicy: "default"
    });
    cipherB64 = JSON.parse(res.text).data;
  }

  const decryptedJson = ctx.crypto.aesDecrypt({
    mode: "CBC",
    padding: "PKCS7",
    data: cipherB64,
    dataEncoding: "base64",
    key: DEMO_AES_KEY,
    iv: DEMO_AES_IV,
    outputEncoding: "utf8"
  });
  return JSON.parse(decryptedJson);
}
