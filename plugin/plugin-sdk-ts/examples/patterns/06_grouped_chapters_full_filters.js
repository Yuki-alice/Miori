/**
 * Protocol Pattern Template 06: Grouped Chapters, Full 9 FilterDef Types & Dual-Media Novel Support
 *
 * Demonstrates:
 * - Multi-group chapter structure (`group`: "单行本", "连载版", "番外")
 * - Complete declarative filter suite using all 9 `FilterDef` variants (`header`, `separator`,
 *   `text`, `checkbox`, `tristate`, `select`, `multiselect`, `sort`, `group`)
 * - Dual-media support (`mediaTypes: ["comic", "novel"]`) with `getNovelChapter` (`format: "blocks"`)
 *
 * Note: Uses fictional `.invalid` endpoints with offline sample fixtures for `:plugin:cli` verification.
 */
const PORTAL_ORIGIN = "https://portal.example.invalid";

definePlugin({
  manifest: {
    id: "org.example.pattern.grouped_filters_dual",
    name: "Pattern 06 · Grouped Chapters & All 9 Filters",
    version: "1.0.0",
    apiVersion: 1,
    minAppVersion: "0.1.0",
    lang: "zh-CN",
    mediaTypes: ["comic", "novel"],
    nsfw: false,
    baseUrls: [PORTAL_ORIGIN],
    description: "Template showcasing multi-group chapters, all 9 FilterDef types, and dual comic/novel chapters.",
    capabilities: ["popular", "latest", "search", "feeds"],
    rateLimit: { permits: 5, periodMs: 1000 }
  },

  async init(ctx) {
    ctx.log.info("Grouped Chapters & Full Filters pattern initialized");
  },

  async getFeeds() {
    return [
      { id: "comic_serial", title: "漫画连载", mediaType: "comic" },
      { id: "light_novel", title: "文库轻小说", mediaType: "novel" }
    ];
  },

  async loadFeed(ctx, feedId, filters, req) {
    const mediaType = feedId === "light_novel" ? "novel" : "comic";
    return {
      items: [
        {
          id: mediaType === "novel" ? "dual-n-1" : "dual-c-1",
          mediaType,
          title: mediaType === "novel" ? "星海观测文库版 (Novel)" : "机械苍穹线稿集 (Grouped Comic)",
          authors: ["Epsilon Works"],
          cover: { url: "https://cdn.example.invalid/portal/" + feedId + ".webp" },
          status: "ongoing",
          badge: mediaType === "novel" ? "Novel · P" + req.page : "MultiGroup · P" + req.page
        }
      ],
      hasNext: false,
      totalPages: 1
    };
  },

  async getPopular(ctx, req) {
    // Return comic first so `:plugin:cli test` can verify getDetail + getComicPages end-to-end
    return {
      items: [
        {
          id: "dual-c-1",
          mediaType: "comic",
          title: "机械苍穹线稿集 (Grouped Comic)",
          authors: ["Epsilon Works"],
          cover: { url: "https://cdn.example.invalid/portal/dual-c-1.webp" },
          status: "ongoing",
          badge: "多分组 · P" + req.page
        },
        {
          id: "dual-n-1",
          mediaType: "novel",
          title: "星海观测文库版 (Dual Novel)",
          authors: ["Epsilon Works"],
          cover: { url: "https://cdn.example.invalid/portal/dual-n-1.webp" },
          status: "ongoing",
          badge: "轻小说"
        }
      ],
      hasNext: false,
      totalPages: 1
    };
  },

  async getLatest(ctx, req) {
    return this.getPopular(ctx, req);
  },

  async getSearchFilters() {
    return [
      { type: "header", id: "h_primary", label: "基础筛选" },
      { type: "text", id: "author_kw", label: "作者关键字", placeholder: "输入画师或作者名" },
      { type: "checkbox", id: "completed_only", label: "仅看已完结", default: false },
      { type: "separator", id: "sep_1" },
      {
        type: "select",
        id: "region",
        label: "地区分类",
        options: [
          { value: "all", label: "全部" },
          { value: "cn", label: "原创国漫" },
          { value: "jp", label: "日系连载" }
        ],
        default: "all"
      },
      {
        type: "sort",
        id: "sort",
        label: "排序指标",
        options: [
          { value: "popular", label: "人气热度" },
          { value: "updated", label: "更新时间" },
          { value: "rating", label: "读者评分" }
        ],
        default: { value: "popular", ascending: false }
      },
      {
        type: "group",
        id: "grp_tags",
        label: "高级题材标签（可折叠分组）",
        collapsed: false,
        children: [
          { type: "tristate", id: "tag_mecha", label: "机甲设定", default: 1 },
          { type: "tristate", id: "tag_horror", label: "惊悚", default: 2 },
          {
            type: "multiselect",
            id: "themes",
            label: "复合题材（多选）",
            options: [
              { value: "sci-fi", label: "科幻" },
              { value: "adventure", label: "冒险" },
              { value: "slice_of_life", label: "日常" }
            ],
            default: ["sci-fi"]
          }
        ]
      }
    ];
  },

  async search(ctx, query, filters, req) {
    const base = await this.getPopular(ctx, req);
    const activeKeys = filters ? Object.keys(filters).join(",") : "none";
    return {
      items: base.items.map((item) =>
        Object.assign({}, item, { subtitle: "q='" + query + "', filters=[" + activeKeys + "]" })
      ),
      hasNext: false
    };
  },

  async getDetail(ctx, mediaId, mediaType) {
    if (mediaType === "novel") {
      return {
        id: mediaId,
        mediaType: "novel",
        title: "星海观测文库版",
        url: PORTAL_ORIGIN + "/novel/" + mediaId,
        cover: { url: "https://cdn.example.invalid/portal/" + mediaId + ".webp" },
        description: "双媒体小说详情示例：包含分卷章节与富文本 Block 排版。",
        authors: ["Epsilon Works"],
        tagGroups: { genre: ["科幻", "硬核设定"], format: ["轻小说"] },
        status: "ongoing",
        chapters: [
          { id: "vol1-ch1", title: "第一章 静止轨道", group: "第一卷", number: 1 },
          { id: "vol1-ch2", title: "第二章 太阳帆展开", group: "第一卷", number: 2 }
        ]
      };
    }
    return {
      id: mediaId,
      mediaType: "comic",
      title: "机械苍穹线稿集",
      url: PORTAL_ORIGIN + "/comic/" + mediaId,
      cover: { url: "https://cdn.example.invalid/portal/" + mediaId + ".webp" },
      description: "演示多章节分组（单行本 / 连载版 / 番外）与完整 9 类筛选器声明。",
      authors: ["Epsilon Works"],
      tagGroups: { genre: ["科幻", "机甲"], audience: ["全年龄"] },
      status: "ongoing",
      updatedAt: 1764921600000,
      chapters: [
        { id: "tank-1", title: "单行本 第 1 卷", group: "单行本", number: 1, pageCount: 2 },
        { id: "ser-1", title: "第 1 话 试飞", group: "连载版", number: 1, pageCount: 2 },
        { id: "ser-2", title: "第 2 话 轨道对接", group: "连载版", number: 2, pageCount: 2 },
        { id: "ex-1", title: "机械设定草图", group: "番外", number: 0.5, pageCount: 1 }
      ]
    };
  },

  async getComicPages(ctx, mediaId, chapterId) {
    return [0, 1].map((index) => ({
      index,
      image: {
        url: "https://cdn.example.invalid/portal/" + mediaId + "/" + chapterId + "/p" + index + ".webp",
        headers: { Referer: PORTAL_ORIGIN + "/" }
      }
    }));
  },

  async getNovelChapter(ctx, mediaId, chapterId) {
    return {
      format: "blocks",
      blocks: [
        { type: "heading", level: 1, text: "章节正文 (" + chapterId + ")" },
        { type: "paragraph", text: "双媒体图源支持同一插件内同时提供多分组漫画与文库小说章节。" },
        { type: "divider" },
        {
          type: "image",
          image: {
            url: "https://cdn.example.invalid/portal/" + mediaId + "/" + chapterId + "/illus.webp",
            headers: { Referer: PORTAL_ORIGIN + "/" }
          },
          caption: "轨道观测站线稿插图"
        }
      ]
    };
  }
});
