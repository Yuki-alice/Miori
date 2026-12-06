/**
 * Protocol Pattern Template 01: HTML DOM Gallery Scraping, Namespaced Tags & Deep Links
 *
 * Demonstrates:
 * - Ksoup-backed `ctx.html.parse(html, baseUrl)` DOM parsing (cards, titles, cover `absUrl`, pagination)
 * - Namespaced `tagGroups` (`artist`, `language`, `category`, `parody`)
 * - Pure routing hooks without `ctx`: `resolveTagSearch(namespace, tag)` & `resolveDeepLink(urlOrText)`
 * - Native border-trimming pipeline via `{ type: "auto_crop_borders" }`
 *
 * Note: Uses fictional `.invalid` endpoints with offline sample fixtures for `:plugin:cli` verification.
 */
definePlugin({
  manifest: {
    id: "org.example.pattern.html_gallery",
    name: "Pattern 01 · HTML Tag Gallery",
    version: "1.0.0",
    apiVersion: 1,
    minAppVersion: "0.1.0",
    lang: "zh-CN",
    mediaTypes: ["comic"],
    nsfw: false,
    baseUrls: ["https://api.example.invalid"],
    description: "Template for HTML list/detail parsing, namespaced tags, and deep-link ID resolution.",
    capabilities: ["popular", "latest", "search", "deep_link"],
    rateLimit: { permits: 4, periodMs: 1000 }
  },

  async init(ctx) {
    ctx.log.info("Initialized HTML Tag Gallery pattern on " + ctx.app.platform);
  },

  async getPopular(ctx, req) {
    const html = await fetchGalleryHtml(ctx, "/popular?page=" + req.page);
    return parseGalleryList(ctx, html, req.page);
  },

  async getLatest(ctx, req) {
    const html = await fetchGalleryHtml(ctx, "/latest?page=" + req.page);
    return parseGalleryList(ctx, html, req.page);
  },

  async getSearchFilters() {
    return [
      {
        type: "select",
        id: "language",
        label: "语言",
        options: [
          { value: "all", label: "全部" },
          { value: "chinese", label: "中文" },
          { value: "japanese", label: "日文" },
          { value: "english", label: "英文" }
        ],
        default: "all"
      },
      { type: "text", id: "namespace_expr", label: "标签表达式", placeholder: '例如 artist:"Studio Alpha"' }
    ];
  },

  async search(ctx, query, filters, req) {
    const lang = filters && filters.language && filters.language !== "all" ? filters.language : "";
    const expr = filters && filters.namespace_expr ? String(filters.namespace_expr) : "";
    const qs = [query, lang ? "language:" + lang : "", expr].filter(Boolean).join(" ").trim();
    const html = await fetchGalleryHtml(ctx, "/search?q=" + encodeURIComponent(qs) + "&page=" + req.page);
    const result = parseGalleryList(ctx, html, req.page);
    return {
      items: result.items.map((item) =>
        qs ? Object.assign({}, item, { subtitle: "Query: " + qs }) : item
      ),
      hasNext: result.hasNext,
      totalPages: result.totalPages
    };
  },

  resolveTagSearch(namespace, tag) {
    if (!tag) return null;
    const ns = (namespace || "").trim();
    const expr = ns ? ns + ':"' + tag + '"' : tag;
    return {
      query: expr,
      filters: ns === "language" ? { language: tag } : {}
    };
  },

  resolveDeepLink(urlOrText) {
    const raw = (urlOrText || "").trim();
    const urlMatch = raw.match(/(?:https?:\/\/[^/]+)?\/g\/(\d+)/i);
    if (urlMatch) {
      return { mediaType: "comic", mediaId: urlMatch[1] };
    }
    const codeMatch = raw.match(/^#?(\d{4,8})$/);
    if (codeMatch) {
      return { mediaType: "comic", mediaId: codeMatch[1] };
    }
    return null;
  },

  async getDetail(ctx, mediaId, mediaType) {
    const html = await fetchDetailHtml(ctx, mediaId);
    const doc = ctx.html.parse(html, "https://api.example.invalid");
    const titleEl = doc.selectFirst("h1.gallery-title");
    const descEl = doc.selectFirst("p.gallery-summary");
    const coverEl = doc.selectFirst("img.gallery-cover");

    const tagGroups = {};
    doc.select("div.tag-row").forEach((row) => {
      const ns = row.attr("data-namespace") || "misc";
      const tags = row.select("a.tag-chip").map((el) => el.text.trim()).filter(Boolean);
      if (tags.length > 0) tagGroups[ns] = tags;
    });

    const pagesCount = Number(doc.selectFirst(".page-count")?.attr("data-count") || "3");
    return {
      id: mediaId,
      mediaType,
      title: titleEl ? titleEl.text.trim() : "Gallery #" + mediaId,
      url: "https://api.example.invalid/g/" + mediaId + "/",
      cover: {
        url: coverEl?.absUrl("src") || "https://cdn.example.invalid/g/" + mediaId + "/cover.webp"
      },
      description: descEl ? descEl.text.trim() : "",
      authors: tagGroups.artist || [],
      tagGroups,
      status: "completed",
      updatedAt: 1764921600000,
      chapters: [
        {
          id: mediaId + ":full",
          title: "全一册 (" + pagesCount + "P)",
          group: "Gallery",
          number: 1,
          pageCount: pagesCount
        }
      ]
    };
  },

  async getComicPages(ctx, mediaId, chapterId) {
    const html = await fetchReaderHtml(ctx, mediaId, chapterId);
    const doc = ctx.html.parse(html, "https://cdn.example.invalid");
    return doc.select("div.reader-thumbs img[data-full]").map((img, index) => ({
      index,
      image: {
        url: img.absUrl("data-full") || ("https://cdn.example.invalid/g/" + mediaId + "/" + (index + 1) + ".webp"),
        headers: { Referer: "https://api.example.invalid/g/" + mediaId + "/" },
        transforms: [{ type: "auto_crop_borders", tolerance: 18, minRetainRatio: 0.55 }]
      }
    }));
  }
});

async function fetchGalleryHtml(ctx, path) {
  const baseUrl = "https://api.example.invalid";
  if (baseUrl.endsWith(".invalid")) {
    return `
      <section class="gallery-grid" data-next="true" data-total-pages="4">
        <article class="gallery-card" data-id="510421" data-lang="中文">
          <a class="title-link" href="/g/510421/">星穹测绘手册 [汉化版]</a>
          <img class="thumb" src="/covers/510421.webp" />
          <span class="badge">64P · 中文</span>
        </article>
        <article class="gallery-card" data-id="510398" data-lang="日文">
          <a class="title-link" href="/g/510398/">深空铁道设定图录</a>
          <img class="thumb" src="/covers/510398.webp" />
          <span class="badge">42P · 日文</span>
        </article>
      </section>
    `;
  }
  const res = await ctx.http.request({ url: baseUrl + path, cachePolicy: "default" });
  return res.text;
}

function parseGalleryList(ctx, html, page) {
  const doc = ctx.html.parse(html, "https://cdn.example.invalid");
  const grid = doc.selectFirst("section.gallery-grid");
  const items = doc.select("article.gallery-card").map((card) => {
    const id = card.attr("data-id") || "";
    const link = card.selectFirst("a.title-link");
    const img = card.selectFirst("img.thumb");
    const badge = card.selectFirst("span.badge");
    return {
      id,
      mediaType: "comic",
      title: link ? link.text.trim() : "Gallery #" + id,
      subtitle: card.attr("data-lang") || undefined,
      cover: { url: img?.absUrl("src") || ("https://cdn.example.invalid/covers/" + id + ".webp") },
      status: "completed",
      badge: badge ? badge.text.trim() : "Page " + page
    };
  });
  const hasNext = grid?.attr("data-next") === "true" && page < 4;
  const totalPages = Number(grid?.attr("data-total-pages") || "1");
  return { items, hasNext, totalPages };
}

async function fetchDetailHtml(ctx, mediaId) {
  return `
    <main>
      <h1 class="gallery-title">星穹测绘手册 #${mediaId}</h1>
      <img class="gallery-cover" src="https://cdn.example.invalid/g/${mediaId}/cover.webp" />
      <p class="gallery-summary">示例画廊详情：演示 Ksoup DOM 解析、多命名空间标签与白边自动裁剪管线。</p>
      <span class="page-count" data-count="3">3</span>
      <div class="tag-row" data-namespace="artist"><a class="tag-chip">Studio Alpha</a></div>
      <div class="tag-row" data-namespace="language"><a class="tag-chip">chinese</a><a class="tag-chip">translated</a></div>
      <div class="tag-row" data-namespace="category"><a class="tag-chip">artbook</a><a class="tag-chip">sci-fi</a></div>
      <div class="tag-row" data-namespace="parody"><a class="tag-chip">original</a></div>
    </main>
  `;
}

async function fetchReaderHtml(ctx, mediaId) {
  return `
    <div class="reader-thumbs">
      <img data-full="https://cdn.example.invalid/g/${mediaId}/001.webp" />
      <img data-full="https://cdn.example.invalid/g/${mediaId}/002.webp" />
      <img data-full="https://cdn.example.invalid/g/${mediaId}/003.webp" />
    </div>
  `;
}
