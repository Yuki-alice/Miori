/**
 * Protocol Pattern Template 04: Credentials Login, HMAC-SHA256 Signing & Rich Comments
 *
 * Demonstrates:
 * - `credentials` auth scheme (`getAuthSchemes`, `login`, `logout`, `getAuthState`) with `ctx.storage.setSecret`
 * - Per-request HMAC-SHA256 signing helper via `ctx.crypto.hmacHex("SHA256", key, message)`
 * - Rich structured comments (`text`, `spoiler`, `link` segments) across both `getComments` and `getChapterComments`
 * - Interactive comment posting (`postComment`) and like toggling (`likeComment`)
 *
 * Note: Uses fictional `.invalid` endpoints with offline sample fixtures for `:plugin:cli` verification.
 */
const API_BASE = "https://api.example.invalid";
const HMAC_SECRET = "demo-app-signing-secret";
const SESSION_TOKEN_KEY = "cred_session_token";
const USERNAME_KEY = "cred_username";

function buildSignedHeaders(ctx, path, method, nonce, ts) {
  const canonical = method + "\n" + path + "\n" + ts + "\n" + nonce;
  const signature = ctx.crypto.hmacHex("SHA256", HMAC_SECRET, canonical);
  return {
    "X-Timestamp": ts,
    "X-Nonce": nonce,
    "X-Signature": signature,
    "Accept": "application/json"
  };
}

definePlugin({
  manifest: {
    id: "org.example.pattern.hmac_credentials",
    name: "Pattern 04 · HMAC Signed API & Comments",
    version: "1.0.0",
    apiVersion: 1,
    minAppVersion: "0.1.0",
    lang: "zh-CN",
    mediaTypes: ["comic"],
    nsfw: false,
    baseUrls: [API_BASE],
    description: "Template for credentials login, HMAC-SHA256 signed requests, and work/chapter rich comments.",
    capabilities: ["popular", "search", "auth", "comments"],
    rateLimit: { permits: 5, periodMs: 1000 }
  },

  async init(ctx) {
    ctx.log.info("HMAC Signed API pattern initialized");
  },

  getAuthSchemes() {
    return [
      {
        type: "credentials",
        usernameLabel: "账号邮箱",
        passwordLabel: "密码",
        passwordIsSecret: true
      }
    ];
  },

  async login(ctx, payload) {
    const username = (payload && payload.username ? String(payload.username) : "").trim() || "reader@example.invalid";
    const password = (payload && payload.password ? String(payload.password) : "").trim();
    if (!API_BASE.endsWith(".invalid") && !password) {
      throw ctx.errors.authExpired("请输入有效密码");
    }
    const token = "sess_" + ctx.crypto.sha256Hex(username + ":" + Date.now()).slice(0, 24);
    await ctx.storage.setSecret(SESSION_TOKEN_KEY, token);
    await ctx.storage.set(USERNAME_KEY, username);
    return { loggedIn: true, displayName: username };
  },

  async getAuthState(ctx) {
    const token = await ctx.storage.getSecret(SESSION_TOKEN_KEY);
    const username = await ctx.storage.get(USERNAME_KEY);
    return {
      loggedIn: Boolean(token),
      displayName: token ? (username || "Logged Reader") : undefined
    };
  },

  async logout(ctx) {
    await ctx.storage.removeSecret(SESSION_TOKEN_KEY);
    await ctx.storage.remove(USERNAME_KEY);
  },

  async getPopular(ctx, req) {
    const data = await signedGet(ctx, "/v2/popular?page=" + req.page);
    return { items: data.items, hasNext: req.page < 2, totalPages: 2 };
  },

  async search(ctx, query, filters, req) {
    const data = await signedGet(ctx, "/v2/search?q=" + encodeURIComponent(query || "") + "&page=" + req.page);
    return {
      items: data.items.map((item) => Object.assign({}, item, { subtitle: "Signed Query: " + query })),
      hasNext: false
    };
  },

  async getDetail(ctx, mediaId, mediaType) {
    const headers = buildSignedHeaders(ctx, "/v2/comic/" + mediaId, "GET", "demo-nonce", "1764921600");
    return {
      id: mediaId,
      mediaType,
      title: "轨道哨站纪事 (" + mediaId + ")",
      url: API_BASE + "/comics/" + mediaId,
      cover: { url: "https://cdn.example.invalid/hmac/" + mediaId + "/cover.webp" },
      description: "演示 Credentials 登录、加密凭据持久化、HMAC-SHA256 请求签名以及结构化评论交互。",
      authors: ["Gamma Guild"],
      tagGroups: { genre: ["科幻", "悬疑"], rank: ["签约热榜"] },
      status: "ongoing",
      updatedAt: 1764921600000,
      chapters: [
        { id: mediaId + ":ch-1", title: "第 1 话 签名握手", group: "连载", number: 1, pageCount: 2 },
        { id: mediaId + ":ch-2", title: "第 2 话 加密信道", group: "连载", number: 2, pageCount: 2 }
      ],
      extra: { signedWithHeader: headers["X-Signature"].slice(0, 12) }
    };
  },

  async getComicPages(ctx, mediaId, chapterId) {
    return [0, 1].map((index) => ({
      index,
      image: {
        url: "https://cdn.example.invalid/hmac/" + mediaId + "/" + encodeURIComponent(chapterId) + "/" + index + ".webp",
        headers: { Referer: API_BASE + "/" }
      }
    }));
  },

  async getComments(ctx, mediaId, mediaType, req, parentId) {
    return {
      items: [
        {
          id: "work-c-1",
          author: "星海评论员",
          content: "第 1 话伏笔极深，附参考设定与剧透提示。",
          segments: [
            { type: "text", text: "第 1 话伏笔极深，详情可参考 " },
            { type: "link", text: "设定档案", url: API_BASE + "/comics/" + mediaId + "/notes" },
            { type: "text", text: "。剧透警告：" },
            { type: "spoiler", text: "舰长其实保存着上一纪元的签名密钥。" }
          ],
          createdAt: 1764921000000,
          likeCount: 18,
          isLiked: false,
          replyCount: parentId ? 0 : 1
        }
      ],
      hasNext: false
    };
  },

  async getChapterComments(ctx, mediaId, chapterId) {
    return {
      items: [
        {
          id: "ch-c-1",
          author: "分镜观察者",
          content: "这一话对白节奏很紧凑（" + chapterId + "）。",
          createdAt: 1764921500000,
          likeCount: 7,
          isLiked: false
        }
      ],
      hasNext: false
    };
  },

  async postComment(ctx, req) {
    const auth = await this.getAuthState(ctx);
    return {
      id: "new-" + Date.now(),
      author: auth.displayName || "GuestReader",
      content: req.content,
      createdAt: Date.now(),
      likeCount: 0,
      isLiked: false
    };
  },

  async likeComment(ctx, commentId, liked) {
    ctx.log.debug("likeComment id=" + commentId + ", liked=" + liked);
  }
});

async function signedGet(ctx, path) {
  const ts = String(Math.floor(Date.now() / 1000));
  const nonce = ctx.crypto.randomBytesHex(8);
  const headers = buildSignedHeaders(ctx, path, "GET", nonce, ts);
  const token = await ctx.storage.getSecret(SESSION_TOKEN_KEY);
  if (token) headers.Authorization = token;

  if (API_BASE.endsWith(".invalid")) {
    return {
      items: [
        {
          id: "hm-101",
          mediaType: "comic",
          title: "轨道哨站纪事 (Signed API)",
          authors: ["Gamma Guild"],
          cover: { url: "https://cdn.example.invalid/hmac/hm-101/cover.webp" },
          status: "ongoing",
          badge: "Sig:" + headers["X-Signature"].slice(0, 6)
        }
      ]
    };
  }
  const res = await ctx.http.request({ url: API_BASE + path, headers, cachePolicy: "default" });
  return JSON.parse(res.text);
}
