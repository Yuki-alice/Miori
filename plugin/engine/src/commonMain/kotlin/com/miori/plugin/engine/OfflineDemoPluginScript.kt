package com.miori.plugin.engine

/**
 * Built-in offline fictional demonstration source plugin conforming strictly to `@miori/plugin-sdk`.
 * Contains zero real site URLs or copyrighted works; used to verify browse, filter, detail,
 * comments, auth forms, settings, and lazy page resolution inside the host app.
 */
object OfflineDemoPluginScript {
    val code: String = """
definePlugin({
  manifest: {
    id: "org.sample.offline.showcase",
    name: "离线示例源 (Offline Showcase)",
    version: "1.0.0",
    apiVersion: 1,
    minAppVersion: "0.1.0",
    lang: "zh-CN",
    mediaTypes: ["comic", "novel"],
    nsfw: false,
    baseUrls: ["https://example.invalid"],
    description: "纯本地虚构离线示例插件：展示热门/最新/Feeds、完整筛选器、命名空间标签跳转、富文本评论、设置与账号表单。",
    capabilities: ["popular", "latest", "search", "feeds", "comments", "lazy_page_resolve", "auth"],
    rateLimit: { permits: 10, periodMs: 1000 }
  },

  async init(ctx) {
    ctx.log.info("Offline Showcase plugin initialized on " + ctx.app.platform);
  },

  async getPopular(ctx, req) {
    const items = [
      {
        id: "demo-001",
        mediaType: "comic",
        title: "星海漫游记 · Starlight Odyssey",
        subtitle: "示例源热门作品",
        authors: ["Studio Vega"],
        tags: ["科幻", "冒险", "全彩"],
        status: "ongoing",
        latestChapter: "第 2 话 轨道站",
        badge: "HOT · P" + req.page,
        rating: 4.9
      },
      {
        id: "demo-002",
        mediaType: "comic",
        title: "霓虹书屋 · Neon Library",
        subtitle: "短篇精选集",
        authors: ["Compose Lab"],
        tags: ["都市", "悬疑"],
        status: "completed",
        latestChapter: "完结篇",
        badge: "FIN",
        rating: 4.7
      },
      {
        id: "demo-003",
        mediaType: "comic",
        title: "苍穹造船厂 · Orbital Yard",
        subtitle: "机械设定集",
        authors: ["KMP Guild"],
        tags: ["科幻", "机甲"],
        status: "ongoing",
        latestChapter: "第 5 话",
        badge: "NEW",
        rating: 4.5
      }
    ];
    return { items, hasNext: req.page < 2, totalPages: 2 };
  },

  async getLatest(ctx, req) {
    const res = await this.getPopular(ctx, req);
    return { items: res.items.slice().reverse(), hasNext: false, totalPages: 1 };
  },

  async getFeeds() {
    return [
      { id: "weekly_top", title: "周榜精选", mediaType: "comic" },
      { id: "completed_picks", title: "完结佳作", mediaType: "comic" }
    ];
  },

  async loadFeed(ctx, feedId, filters, req) {
    const all = await this.getPopular(ctx, req);
    const items = feedId === "completed_picks"
      ? all.items.filter(x => x.status === "completed")
      : all.items;
    return { items, hasNext: false, totalPages: 1 };
  },

  async getSearchFilters() {
    return [
      { type: "header", id: "h_basic", label: "基础排序与过滤" },
      {
        type: "sort",
        id: "sort",
        label: "排序方式",
        options: [
          { value: "popular", label: "按人气" },
          { value: "latest", label: "按更新" },
          { value: "rating", label: "按评分" }
        ],
        default: { value: "popular", ascending: false }
      },
      {
        type: "select",
        id: "status",
        label: "连载状态",
        options: [
          { value: "all", label: "全部" },
          { value: "ongoing", label: "连载中" },
          { value: "completed", label: "已完结" }
        ],
        default: "all"
      },
      { type: "checkbox", id: "has_color", label: "仅看包含全彩标签", default: false },
      { type: "separator", id: "sep_tags" },
      {
        type: "group",
        id: "g_tags",
        label: "题材三态筛选 (点击切换 包含/排除)",
        collapsed: false,
        children: [
          { type: "tristate", id: "tag_scifi", label: "科幻", default: 0 },
          { type: "tristate", id: "tag_mystery", label: "悬疑", default: 0 },
          { type: "tristate", id: "tag_mecha", label: "机甲", default: 0 }
        ]
      }
    ];
  },

  async search(ctx, query, filters, req) {
    const all = (await this.getPopular(ctx, req)).items;
    const q = (query || "").trim().toLowerCase();
    let list = all.filter(item => {
      if (q && !item.title.toLowerCase().includes(q) && !item.tags.some(t => t.toLowerCase().includes(q))) {
        return false;
      }
      if (filters && filters.status && filters.status !== "all" && item.status !== filters.status) {
        return false;
      }
      if (filters && filters.has_color === true && !item.tags.includes("全彩")) {
        return false;
      }
      if (filters && filters.tag_scifi === 1 && !item.tags.includes("科幻")) return false;
      if (filters && filters.tag_scifi === 2 && item.tags.includes("科幻")) return false;
      if (filters && filters.tag_mystery === 1 && !item.tags.includes("悬疑")) return false;
      if (filters && filters.tag_mystery === 2 && item.tags.includes("悬疑")) return false;
      if (filters && filters.tag_mecha === 1 && !item.tags.includes("机甲")) return false;
      if (filters && filters.tag_mecha === 2 && item.tags.includes("机甲")) return false;
      return true;
    });
    if (filters && filters.sort && filters.sort.value === "rating") {
      list = list.slice().sort((a, b) => (b.rating || 0) - (a.rating || 0));
      if (filters.sort.ascending) list.reverse();
    }
    return { items: list, hasNext: false, totalPages: 1 };
  },

  resolveTagSearch(namespace, tag) {
    return { query: tag, filters: {} };
  },

  async getDetail(ctx, mediaId) {
    const list = (await this.getPopular(ctx, { page: 1 })).items;
    const matched = list.find(x => x.id === mediaId) || list[0];
    return {
      id: mediaId,
      mediaType: "comic",
      title: matched.title,
      subtitle: matched.subtitle,
      authors: matched.authors,
      tagGroups: {
        "题材": matched.tags,
        "语言": ["简体中文"]
      },
      status: matched.status,
      url: "https://example.invalid/series/" + mediaId,
      description: "离线契约演示详情页，支持分章分组、命名空间标签跳转筛选与离线评论验证。\n当前 CDN 设置: " + (ctx.storage.getSetting("preferred_cdn") || "default"),
      updatedAt: 1764921600000,
      chapters: [
        { id: "ch-1", title: "第 1 话 启程", group: "正篇", number: 1, pageCount: 2 },
        { id: "ch-2", title: "第 2 话 轨道站", group: "正篇", number: 2, pageCount: 2 },
        { id: "ex-1", title: "设定资料集", group: "番外", number: 0.5, pageCount: 1 }
      ],
      recommendations: list.filter(x => x.id !== matched.id)
    };
  },

  async getComicPages(ctx, mediaId, chapterId) {
    return [
      {
        index: 0,
        image: {
          url: "https://example.invalid/pages/" + mediaId + "/" + chapterId + "/001.webp",
          headers: { Referer: "https://example.invalid/" }
        }
      },
      {
        index: 1,
        pageRef: mediaId + ":" + chapterId + ":lazy-2",
        meta: { mirror: "node-alpha" }
      }
    ];
  },

  async resolveComicPage(ctx, page, attempt, lastError) {
    return {
      url: "https://example.invalid/resolved/" + page.pageRef + "?attempt=" + attempt,
      headers: { Referer: "https://example.invalid/" }
    };
  },

  async getComments(ctx, mediaId) {
    const saved = await ctx.storage.get("user_comment:" + mediaId);
    const base = [
      {
        id: "c-1",
        author: "ReaderAlpha",
        content: "World-building feels clean and pacing is great!",
        segments: [
          { type: "text", text: "设定很工整！第 1 话最后有伏笔：" },
          { type: "spoiler", text: "空间站其实是休眠舱阵列（剧透折叠示例，点击展开）" }
        ],
        createdAt: 1764921600000,
        likeCount: 18
      }
    ];
    if (saved) {
      base.unshift({
        id: "c-local",
        author: (await ctx.storage.get("auth_user")) || "Guest",
        content: saved,
        createdAt: Date.now(),
        likeCount: 1
      });
    }
    return { items: base, hasNext: false };
  },

  async postComment(ctx, req) {
    await ctx.storage.set("user_comment:" + req.mediaId, req.content);
    const user = (await ctx.storage.get("auth_user")) || "Guest";
    return {
      id: "c-" + Date.now(),
      author: user,
      content: req.content,
      createdAt: Date.now(),
      likeCount: 0
    };
  },

  getSettings() {
    return [
      {
        type: "select",
        key: "preferred_cdn",
        title: "图片节点选择",
        summary: "演示持久化配置读取 (ctx.storage.getSetting)",
        options: [
          { value: "default", label: "默认节点" },
          { value: "mirror-jp", label: "东京镜像" },
          { value: "mirror-us", label: "北美镜像" }
        ],
        default: "default"
      },
      {
        type: "switch",
        key: "high_res",
        title: "优先高清原图",
        summary: "开关配置项示例",
        default: true
      },
      {
        type: "action",
        key: "ping_test",
        title: "运行配置动作",
        summary: "测试 onSettingAction 回调",
        buttonText: "执行自检"
      }
    ];
  },

  async onSettingAction(ctx, key) {
    if (key === "ping_test") {
      const cdn = ctx.storage.getSetting("preferred_cdn") || "default";
      return "自检通过 · 当前节点=" + cdn;
    }
    return "Done";
  },

  getAuthSchemes() {
    return [
      { type: "credentials", usernameLabel: "测试用户名", passwordLabel: "密码" }
    ];
  },

  async getAuthState(ctx) {
    const user = await ctx.storage.get("auth_user");
    return { loggedIn: Boolean(user), displayName: user || null };
  },

  async login(ctx, payload) {
    const user = payload.username || "DemoUser";
    await ctx.storage.set("auth_user", user);
    await ctx.storage.setSecret("auth_token", "demo-token-" + ctx.crypto.md5Hex(user).slice(0, 8));
    return { loggedIn: true, displayName: user };
  },

  async logout(ctx) {
    await ctx.storage.remove("auth_user");
    await ctx.storage.removeSecret("auth_token");
  }
});
""".trimIndent()
}
