/**
 * Offline fictional demo plugin for validating Miori Plugin SDK v1.0 end-to-end.
 * Contains zero references to real copyrighted or third-party sites.
 */
definePlugin({
  manifest: {
    id: "org.miori.demo.offline",
    name: "Miori Offline Demo",
    version: "1.0.0",
    apiVersion: 1,
    minAppVersion: "0.1.0",
    lang: "zh-CN",
    mediaTypes: ["comic", "novel"],
    nsfw: false,
    baseUrls: ["https://example.invalid"],
    description: "Fictional offline contract probe plugin for SDK verification.",
    capabilities: ["popular", "search", "feeds", "comments", "lazy_page_resolve"],
    rateLimit: { permits: 5, periodMs: 1000 }
  },

  async init(ctx) {
    ctx.log.info("Demo plugin initialized on platform=" + ctx.app.platform + ", locale=" + ctx.app.locale);
  },

  async getPopular(ctx, req) {
    const sampleHtml = `
      <div class="list">
        <div class="item" data-id="demo-001">
          <a href="/series/demo-001">星海漫游记 (Demo)</a>
          <span class="author">Miori Studio</span>
        </div>
        <div class="item" data-id="demo-002">
          <a href="/series/demo-002">霓虹书屋 (Demo)</a>
          <span class="author">Compose Lab</span>
        </div>
      </div>
    `;
    const doc = ctx.html.parse(sampleHtml, "https://example.invalid");
    const items = doc.select("div.item").map((el) => {
      const a = el.selectFirst("a");
      const author = el.selectFirst("span.author");
      return {
        id: el.attr("data-id"),
        mediaType: "comic",
        title: a ? a.text : "Untitled",
        authors: author ? [author.text] : [],
        cover: { url: "https://example.invalid/covers/" + el.attr("data-id") + ".webp" },
        status: "ongoing",
        badge: "Page " + req.page
      };
    });
    return { items, hasNext: false, totalPages: 1 };
  },

  async getSearchFilters() {
    return [
      { type: "header", id: "h_main", label: "筛选条件" },
      {
        type: "sort",
        id: "sort",
        label: "排序方式",
        options: [
          { value: "popular", label: "热门" },
          { value: "latest", label: "最新" }
        ],
        default: { value: "popular", ascending: false }
      },
      { type: "tristate", id: "tag_scifi", label: "科幻", default: 1 }
    ];
  },

  async search(ctx, query, filters, req) {
    const popular = await this.getPopular(ctx, req);
    const sig = ctx.crypto.hmacHex("SHA256", "demo-secret", query);
    ctx.log.debug("Search query='" + query + "', hmac=" + sig.slice(0, 12));
    return {
      items: popular.items.map((item) => Object.assign({}, item, { subtitle: "Query: " + query })),
      hasNext: false
    };
  },

  async getDetail(ctx, mediaId, mediaType) {
    const token = ctx.crypto.sha256Base64Url(mediaId);
    return {
      id: mediaId,
      mediaType,
      title: "星海漫游记 (Demo)",
      url: "https://example.invalid/series/" + mediaId,
      description: "离线契约测试作品，验证多章节分组、命名空间标签、原生切图管线与懒解析。",
      authors: ["Miori Studio"],
      tagGroups: {
        genre: ["科幻", "冒险"],
        language: ["中文"]
      },
      status: "ongoing",
      updatedAt: 1764921600000,
      chapters: [
        { id: "ch-1", title: "第 1 话 启程", group: "正篇", number: 1, publishedAt: 1764835200000 },
        { id: "ch-2", title: "第 2 话 轨道站", group: "正篇", number: 2, publishedAt: 1764921600000 },
        { id: "ex-1", title: "设定集", group: "番外", number: 0.5 }
      ],
      extra: { pkceProbe: token.slice(0, 10) }
    };
  },

  async getComicPages(ctx, mediaId, chapterId) {
    return [
      {
        index: 0,
        image: {
          url: "https://example.invalid/pages/" + mediaId + "/" + chapterId + "/001.webp",
          headers: { Referer: "https://example.invalid/" },
          transforms: [
            { type: "vertical_tile_reverse", slices: 10, remainderMode: "bottom_to_first" }
          ]
        }
      },
      {
        index: 1,
        pageRef: mediaId + ":" + chapterId + ":p2",
        meta: { nl: "node-a" }
      }
    ];
  },

  async resolveComicPage(ctx, page, attempt) {
    return {
      url: "https://example.invalid/resolved/" + page.pageRef + "?attempt=" + attempt,
      headers: { Referer: "https://example.invalid/" }
    };
  },

  async getComments(ctx, mediaId) {
    return {
      items: [
        {
          id: "c-1",
          author: "TestReader",
          content: "Offline contract verification comment.",
          createdAt: 1764921600000,
          likeCount: 42
        }
      ],
      hasNext: false
    };
  }
});
