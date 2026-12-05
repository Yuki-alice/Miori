package com.miori.plugin.engine

/**
 * Built-in offline fictional demonstration source plugin conforming strictly to `@miori/plugin-sdk`.
 * Contains zero real site URLs or copyrighted works; used to verify browse, filter, detail,
 * comments, auth forms, settings, deep-link routing, dual-media comics & novels, and lazy page resolution.
 */
object OfflineDemoPluginScript {
    private const val COVER_1 =
        "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAJAAAADICAIAAACI+f91AAABTElEQVR42u3aMQ0AIBAEQWRQ02OBBBv4o8YVOuhx8DDJKrhpL9UxFahkAmACJmDABEzAgAmYgAETMAEDJmACBkzABAyYgAkYMAETMGACJmDArABMwAQMmIAJGDABEzBgAiZgwARMwIAJmIABEzABAyZgAgZMwAQMmIAJmIABEzABAyZgAgZMwATsMbC9ugIFDJiACRgwARMwYAImYMAETMCACZiAARMwAQMmYAIGTMAE7Fcw52ffegETMGACJmDABEzAgAmYgAETMAEDJmACBkzABAyYgAkYMAETMGBWACZgAgZMwHSD5dIUKGDABEzAgAmYgAETMAEDJmACBkzABAyYgAkYMAETMGACJmDABEzAgFkBmIAJGDABEzBgAiZgwARMwIAJmIABEzABAyZgAgZMwAQMmIAJGDABEzABAyZgAgZMwAQMmIAJ2GMd1tvjYOb1zWQAAAAASUVORK5CYII="
    private const val COVER_2 =
        "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAJAAAADICAIAAACI+f91AAABTUlEQVR42u3aQQkAIBREQUN4MoAJjGAw8WhGwwiGED8MvAQ7101lLAUqmQCYgAkYMAETMGACJmDABEzAgAmYgAETMAEDJmACBkzABAyYgAkYMCsAEzABAyZgAgZMwAQMmIAJGDABEzBgAiZgwARMwIAJmIAB0/9gu08FChgwARMwYAImYMAETMCACZiAARMwAQMmYAIGTB+C+SG5uQmYgAETMAEDJmACBkzABAyYgAkYMAETMGACJmDABEzAgAmYgAGzAjABEzBgAiZgwARMwIAJmIABEzABAyZgAgZMwAQMmIAJGDABEzBgAiZgAgZMwAQMmN6B5doUKGDABEzAgAmYgAETMAEDJmACBkzABAyYgAkYMAETMGACJmDABEzAgFkBmIAJGDABEzBgAiZgwARMwIAJmIABEzABAyZgAgZMwAQMmIAJGDABEzDdDmGoKlO7j6f8AAAAAElFTkSuQmCC"
    private const val COVER_3 =
        "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAJAAAADICAIAAACI+f91AAABTUlEQVR42u3aMQ0AIBAEQaRQUVFQowAR6EA2GhBBQT5Msgpu2kt9TAUqmQCYgAkYMAETMGACJmDABEzAgAmYgAETMAEDJmACBkzABAyYgAkYMCsAEzABAyZgAgZMwAQMmJ6A7VUVKGDABEzAgAmYgAETMAEDJmACBkzABAyYgAkYMAETMGACJmC/gjk/+9YLmIABEzABAyZgAgZMwAQMmIAJGDABEzBgAiZgwARMwIAJmIABswIwARMwYAImYMAETMCACZiAARMwAQMmYAIGTMAEDJiACRgwARMwYAImYAIGTMAEDJiACRgwARMwYAImYMAETMCACZiAARMwAQMmYAL2M1guTYECBkzABAyYgAkYMAETMGACJmDABEzAgAmYgAETMAEDJmACBkzABAyYFYAJmIABEzABAyZgAgZMwAQMmIAJGDABEzBgAqarDuXOUuF1R6wPAAAAAElFTkSuQmCC"
    private const val COVER_NOVEL =
        "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAJAAAADICAIAAACI+f91AAABaklEQVR42u3cMQ0AIBAEQSRRopcaHYhAAyUC8ADFQzLJKrjpL7VcDlpzKKQEDJiACRgwARMwYAImYMBsB0zAgAEDJmDAgAETMGDAgAkYMGDABAwYMGACBgwYMAETMGACJmDABEzAgAmYgAEDBkzAgAEDJmDAgAETMGDAgAkYMGDABAwYMGACpguw0atCAgZMwAQMmIAJGDABEzBgtgMmYMCAARMwYMCACRgwYMAEDBgwYAIGDBgwAQMGDJiACRgwARMwYAImYMAETMCAAQMmYMCA/Q3mBs9fooABAwZMwIABAyZgwIABEzBgwIAJGDBgwAQMGDBgAiZgwARMwIAJmIABsx0wAQMGDJiAAQMGTMCAAQMmYMCAARMwYMCACRgwYMAETMCACZiAARMwAQMmYAIGDBgwAQMGDJiAAQMGTMCAAQMmYMCAARMwYMCACZiAARMwAQMmYAIGTMAEDBgwYAIGDBgwAQMG7Kk2d+sBwHNS8sQAAAAASUVORK5CYII="
    private const val PAGE_BORDER =
        "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAKAAAADcCAIAAAB4TT3AAAABtElEQVR42u3RQQ0AIBADQeQggSciUIVA7IADnhfCTbMKOmXb1ysuAGyADbABNsAG2AADNsAG2AAbYANsgAEbYANsgA2wATbABhjwdX0uBQQYMGDAgAEDBizAAizAgAEDBgwYMGABFmABBgwYMGDAgAEDBizAAizAgAEDBgwYMGABFmABBgwYMGDAgAF7H7AACzBgwIABAwYMGDBgARZgAQYMGDBgwIABC7AACzBgwIABAwYMGDBgARZgwIABAwYMGDBgwAIswAIMGDBgwIABAxZgARZgwIABAwYMGDBgwAIswAIMGDBgwIAB5wOubSggwIABAwYMGDBgARZgAQYMGDBgwIABC7AACzBgwIABAwYMGDBgARZgAQYMGDBgwIABC7AACzBgwIABAwYM2PuABViAAQMGDBgwYMCAAQuwAAswYMCAAQMGDFiABViAAQMGDBgwYMCAAQuwAAMGDBgwYMCAAQMWYAEWYMCAAQMGDBiwAAuwAAMGDBgwYMCAAQMWYAEWYMCAAQMGDDgfsL0/wIANsAE2wAbYABtgwAbYABtgA2yADTBgA2yADbABNsAG2AAn2AGGCN8KWBQAcAAAAABJRU5ErkJggg=="
    private const val PAGE_WIDE =
        "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAARgAAAC0CAIAAADARaT6AAAB00lEQVR42u3TSQkAIAAAQYP49GUE7WEe45jPBIYQPGBgEixsSK0Dm4IEYCQwEhgJMBIYCYwERgKMBEYCI4GRACOBkcBIYCTASGAkMBIYCTASGAmMBEYCjARGAiMBRgIjgZHASICRwEhgJDASYCQwEhgJjAQYCYwERgIjAUYCI4GRwEiAkcBIYCQwEmAkMBIYCTASGAmMBEYCjARG+tYc9RbxjWQkIxkJIxkJI2EkIxnJSEYykpEwkpEwEkYykpGMZCQjGQkjGQkjYSQjGclIRjKSkTASRjISRjKSkYxkJCMZCSNhJCNhJCMZyUhGMpKRMBJGMhJGMpKRjISRjISRMJKRjGQkIxnJSBjJSBgJIxnJSEYykpGMhJGMhJEwkpGMZCQjGclIGMlIKhgJIxnJSEYykpGMBBgJjARGAiMBRgIjgZHASICRwEhgJDASYCQ4N1LMBdhkJDASGAmMBBgJjARGAiMBRgIjgZHASICRwEhgJDASYCQwEhgJjAQYCYwERgIjAUYCI4GRACOBkcBIYCTASGAkMBIYCTASGAmMBEYCjARGAiOBkQAjgZHASGAkwEhgJDASGAkwEhgJjAQYCYwERgIjAUYCI4GRwEiAkcBI8LoFpfwI+OTHjy8AAAAASUVORK5CYII="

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
    description: "纯本地虚构离线示例插件：展示漫画/小说双媒体、热门/最新/Feeds、完整筛选器、深链直达、分章评论与懒加载解析。",
    capabilities: ["popular", "latest", "search", "feeds", "comments", "lazy_page_resolve", "auth"],
    rateLimit: { permits: 10, periodMs: 1000 }
  },

  async init(ctx) {
    ctx.log.info("Offline Showcase plugin initialized on " + ctx.app.platform);
  },

  _catalog() {
    return [
      {
        id: "demo-001",
        mediaType: "comic",
        title: "星海漫游记 · Starlight Odyssey",
        subtitle: "示例源热门漫画",
        cover: { url: "$COVER_1" },
        authors: ["Studio Vega"],
        tags: ["科幻", "冒险", "全彩"],
        status: "ongoing",
        latestChapter: "第 2 话 轨道站",
        badge: "HOT",
        rating: 4.9
      },
      {
        id: "demo-002",
        mediaType: "comic",
        title: "霓虹书屋 · Neon Library",
        subtitle: "短篇精选集",
        cover: { url: "$COVER_2" },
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
        cover: { url: "$COVER_3" },
        authors: ["KMP Guild"],
        tags: ["科幻", "机甲"],
        status: "ongoing",
        latestChapter: "第 5 话",
        badge: "NEW",
        rating: 4.5
      },
      {
        id: "demo-novel-001",
        mediaType: "novel",
        title: "星海编年史 · Chronicle of Stars",
        subtitle: "科幻轻量长篇示例小说",
        cover: { url: "$COVER_NOVEL" },
        authors: ["Vega Press"],
        tags: ["科幻", "轻小说"],
        status: "ongoing",
        latestChapter: "第二章 轨道回响",
        badge: "NOVEL",
        rating: 4.8
      }
    ];
  },

  async getPopular(ctx, req) {
    const items = this._catalog().map(x => Object.assign({}, x, {
      badge: x.badge + " · P" + req.page
    }));
    return { items, hasNext: req.page < 2, totalPages: 2 };
  },

  async getLatest(ctx, req) {
    const res = await this.getPopular(ctx, req);
    return { items: res.items.slice().reverse(), hasNext: false, totalPages: 1 };
  },

  async getFeeds() {
    return [
      { id: "weekly_top", title: "周榜精选", mediaType: "comic" },
      { id: "completed_picks", title: "完结佳作", mediaType: "comic" },
      { id: "novel_picks", title: "小说推荐", mediaType: "novel" }
    ];
  },

  async loadFeed(ctx, feedId, filters, req) {
    const all = this._catalog();
    let items = all;
    if (feedId === "completed_picks") {
      items = all.filter(x => x.status === "completed");
    } else if (feedId === "novel_picks") {
      items = all.filter(x => x.mediaType === "novel");
    }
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
    const all = this._catalog();
    const q = (query || "").trim().toLowerCase();
    let list = all.filter(item => {
      if (q &&
          !item.id.toLowerCase().includes(q) &&
          !item.title.toLowerCase().includes(q) &&
          !item.tags.some(t => t.toLowerCase().includes(q))) {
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

  resolveDeepLink(urlOrText) {
    const raw = (urlOrText || "").trim();
    const m = raw.match(/^(?:https?:\/\/example\.invalid\/series\/)?(demo-001|demo-002|demo-003|demo-novel-001)$/i);
    if (!m) return null;
    const id = m[1].toLowerCase();
    return {
      mediaId: id,
      mediaType: id === "demo-novel-001" ? "novel" : "comic"
    };
  },

  async getDetail(ctx, mediaId) {
    const list = this._catalog();
    const matched = list.find(x => x.id === mediaId) || list[0];
    const isNovel = matched.mediaType === "novel";
    const chapters = isNovel
      ? [
          { id: "nov-1", title: "第一章 静默信标", group: "第一卷 远航", number: 1, pageCount: 1 },
          { id: "nov-2", title: "第二章 轨道回响", group: "第一卷 远航", number: 2, pageCount: 1 }
        ]
      : [
          { id: "ch-1", title: "第 1 话 启程", group: "正篇", number: 1, pageCount: 3 },
          { id: "ch-2", title: "第 2 话 轨道站", group: "正篇", number: 2, pageCount: 2 },
          { id: "ex-1", title: "设定资料集", group: "番外", number: 0.5, pageCount: 2 }
        ];
    return {
      id: matched.id,
      mediaType: matched.mediaType,
      title: matched.title,
      subtitle: matched.subtitle,
      cover: matched.cover,
      authors: matched.authors,
      tagGroups: {
        "题材": matched.tags,
        "语言": ["简体中文"]
      },
      status: matched.status,
      url: "https://example.invalid/series/" + matched.id,
      description: (isNovel
        ? "离线示例小说：演示富文本排版、插画混排、连续滚动与真分页双模式阅读。"
        : "离线契约演示漫画：支持双页拼排、自动切白边、分章分组、命名空间标签跳转筛选与离线评论验证。") +
        "\n当前 CDN 设置: " + (ctx.storage.getSetting("preferred_cdn") || "default"),
      updatedAt: 1764921600000,
      chapters,
      recommendations: list.filter(x => x.id !== matched.id)
    };
  },

  async getComicPages(ctx, mediaId, chapterId) {
    return [
      {
        index: 0,
        image: { url: "$PAGE_BORDER" }
      },
      {
        index: 1,
        pageRef: mediaId + ":" + chapterId + ":lazy-2",
        meta: { mirror: "node-alpha" }
      },
      {
        index: 2,
        image: { url: "$COVER_1" }
      }
    ];
  },

  async resolveComicPage(ctx, page, attempt, lastError) {
    return {
      url: "$PAGE_WIDE"
    };
  },

  async getNovelChapter(ctx, mediaId, chapterId) {
    const isSecond = chapterId === "nov-2";
    const heading = isSecond ? "第二章 轨道回响" : "第一章 静默信标";
    return {
      format: "blocks",
      blocks: [
        { type: "heading", level: 1, text: heading },
        {
          type: "paragraph",
          text: "深空港的弧形舷窗外，无数微小冰晶正顺着引力梯度缓慢漂流。观测台上的蓝光投影每十二秒刷新一次星图坐标，将近轨道残骸带的最新反射信号投射在半透明玻片上。"
        },
        {
          type: "paragraph",
          text: "林澈合上纸质航海日志，指尖在金属桌沿轻轻敲了两下。控制台左下角的离线缓存灯已经转绿——这意味着来自外环中继站的三百页测绘资料和插图全部完成校验。"
        },
        {
          type: "image",
          image: { url: "$PAGE_WIDE" },
          caption: "图 1 · 近轨道信标阵列示意图（点击可放大查看）"
        },
        { type: "divider" },
        {
          type: "paragraph",
          text: "“信号频率没有漂移，”副官走近屏幕前低声说，“依然锁定在十七年前那次旧纪元勘探船留下的频段上。区别在于，今天它的脉冲间隔缩短了一半。”"
        },
        {
          type: "paragraph",
          text: "舱室内的主照明随即切换为低眩光夜间模式。仪表盘上的琥珀色读数稳定跳动，整艘巡航舰在无声推进中缓缓转向未知象限的边缘。"
        },
        {
          type: "paragraph",
          text: "远方星云背后的暗红色轮廓逐渐清晰起来。无论那枚信标背后隐藏着什么，这一卷新的星海记录都已经翻开了第一页。"
        }
      ],
      notes: "示例章节注记：支持字体大小、行距、段距调节，以及宣纸/护眼/暗黑/纯黑四档背景切换。"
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

  async getChapterComments(ctx, mediaId, chapterId) {
    return {
      items: [
        {
          id: "cc-1",
          author: "ChapterWatcher",
          content: "本话 (" + chapterId + ") 的分镜与氛围感非常出色！",
          createdAt: 1764925200000,
          likeCount: 9
        },
        {
          id: "cc-2",
          author: "NightOwl",
          content: "深夜开启 AMOLED 纯黑 + 亮度遮罩看这一话很舒服。",
          createdAt: 1764928800000,
          likeCount: 5
        }
      ],
      hasNext: false
    };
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
