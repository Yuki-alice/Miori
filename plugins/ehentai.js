/**
 * E-Hentai / ExHentai real source plugin for Miori.
 * Uses Ksoup DOM parsing, dual Cookie/WebView auth, namespaced tagGroups,
 * RemoteLazy page resolution, and nl CDN failover on retries.
 */
const BROWSER_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";
const nlTokenCache = {};

function getOrigin(ctx) {
  return ctx.storage.getSetting("use_exhentai") ? "https://exhentai.org" : "https://e-hentai.org";
}

function buildHeaders(origin) {
  return {
    "User-Agent": BROWSER_UA,
    "Accept": "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
    "Accept-Language": "en-US,en;q=0.9,zh-CN;q=0.8",
    "Referer": origin + "/"
  };
}

async function ehGetHtml(ctx, url, cachePolicy) {
  const origin = getOrigin(ctx);
  await ctx.http.setCookies(origin, [{ name: "nw", value: "1", path: "/" }]);
  const res = await ctx.http.request({
    url,
    method: "GET",
    headers: buildHeaders(origin),
    cachePolicy: cachePolicy || "default"
  });
  if (res.status === 403 || res.status === 503 || res.text.includes("Just a moment")) {
    throw ctx.errors.challengeRequired(origin + "/", "E-Hentai 访问受限或触发验证，请在 WebView 中打开完成检查");
  }
  if (res.status < 200 || res.status >= 300) {
    throw ctx.errors.networkError("E-Hentai HTTP " + res.status);
  }
  if (res.text.includes("Your IP address has been temporarily banned")) {
    throw ctx.errors.rateLimited(60000);
  }
  return res.text;
}

function parseGalleryIdFromUrl(href) {
  const m = (href || "").match(/\/g\/(\d+)\/([a-f0-9]+)/i);
  return m ? m[1] + "_" + m[2] : null;
}

function splitMediaId(mediaId) {
  const idx = mediaId.indexOf("_");
  if (idx <= 0) return { gid: mediaId, token: "" };
  return { gid: mediaId.slice(0, idx), token: mediaId.slice(idx + 1) };
}

function parseGalleryListHtml(ctx, html, origin) {
  const doc = ctx.html.parse(html, origin);
  const items = [];

  // Compact / Extended table rows (default)
  const rows = doc.select("table.itg.gltc tr, table.itg.glte tr");
  for (const row of rows) {
    const linkEl = row.selectFirst("td.gl3c.glname a, td.glname a, td.gl2c a[href*='/g/'], td.gl2e a[href*='/g/']");
    if (!linkEl) continue;
    const href = linkEl.absUrl("href") || linkEl.attr("href") || "";
    const id = parseGalleryIdFromUrl(href);
    if (!id) continue;

    const titleEl = row.selectFirst(".glink") || linkEl;
    const title = titleEl.text.trim();
    const imgEl = row.selectFirst(".glthumb img, td.gl2e img");
    const coverUrl = imgEl ? (imgEl.attr("data-src") || imgEl.absUrl("src") || imgEl.attr("src")) : null;
    const catEl = row.selectFirst(".cn, .cs");

    items.push({
      id,
      mediaType: "comic",
      title: title || id,
      cover: coverUrl && !coverUrl.startsWith("data:") ? { url: coverUrl, headers: { Referer: origin + "/" } } : undefined,
      status: "completed",
      badge: catEl ? catEl.text.trim() : undefined
    });
  }

  // Thumbnail grid fallback
  if (items.length === 0) {
    for (const card of doc.select("div.itg.gld > div.gl1t")) {
      const linkEl = card.selectFirst("a[href*='/g/']");
      if (!linkEl) continue;
      const id = parseGalleryIdFromUrl(linkEl.absUrl("href") || linkEl.attr("href") || "");
      if (!id) continue;
      const titleEl = card.selectFirst(".gl4t .glink, .glink") || linkEl;
      const imgEl = card.selectFirst(".gl3t img, img");
      const coverUrl = imgEl ? (imgEl.attr("data-src") || imgEl.absUrl("src") || imgEl.attr("src")) : null;
      const catEl = card.selectFirst(".cs");
      items.push({
        id,
        mediaType: "comic",
        title: titleEl.text.trim() || id,
        cover: coverUrl && !coverUrl.startsWith("data:") ? { url: coverUrl, headers: { Referer: origin + "/" } } : undefined,
        status: "completed",
        badge: catEl ? catEl.text.trim() : undefined
      });
    }
  }

  let nextCursor = null;
  const nextEl = doc.selectFirst("a#dnext, a#unext");
  if (nextEl) {
    const nextHref = nextEl.attr("href") || "";
    const nm = nextHref.match(/[?&]next=([^&]+)/);
    if (nm) nextCursor = decodeURIComponent(nm[1]);
  }

  return { items, hasNext: Boolean(nextCursor), nextCursor: nextCursor || undefined };
}

definePlugin({
  manifest: {
    id: "org.miori.source.ehentai",
    name: "E-Hentai",
    version: "1.0.0",
    apiVersion: 1,
    minAppVersion: "0.1.0",
    lang: "en",
    mediaTypes: ["comic"],
    nsfw: true,
    baseUrls: ["https://e-hentai.org", "https://exhentai.org"],
    description: "E-Hentai / ExHentai 原生 HTML 解析源（支持命名空间标签、Cookie 鉴权与懒解析 nl 节点故障转移）。",
    capabilities: ["popular", "latest", "search", "auth", "lazy_page_resolve", "comments", "deep_link"],
    rateLimit: { permits: 2, periodMs: 1000 }
  },

  async init(ctx) {
    ctx.log.info("E-Hentai plugin initialized, origin=" + getOrigin(ctx));
  },

  getSettings() {
    return [
      {
        type: "switch",
        key: "use_exhentai",
        title: "使用 ExHentai (里站)",
        summary: "需先在认证中填入有效的 ipb_member_id、ipb_pass_hash 与 igneous Cookie",
        default: false
      }
    ];
  },

  getAuthSchemes() {
    return [
      {
        type: "cookie_input",
        fields: [
          { key: "ipb_member_id", label: "ipb_member_id", secret: false },
          { key: "ipb_pass_hash", label: "ipb_pass_hash", secret: true },
          { key: "igneous", label: "igneous (ExHentai 需要)", secret: true }
        ]
      },
      {
        type: "webview_cookie",
        loginUrl: "https://forums.e-hentai.org/index.php?act=Login",
        targetDomain: "e-hentai.org",
        requiredCookies: ["ipb_member_id", "ipb_pass_hash"]
      }
    ];
  },

  async login(ctx, payload) {
    const memberId = (payload && payload.ipb_member_id ? String(payload.ipb_member_id) : "").trim();
    const passHash = (payload && payload.ipb_pass_hash ? String(payload.ipb_pass_hash) : "").trim();
    const igneous = (payload && payload.igneous ? String(payload.igneous) : "").trim();
    const list = [];
    if (memberId) list.push({ name: "ipb_member_id", value: memberId, path: "/" });
    if (passHash) list.push({ name: "ipb_pass_hash", value: passHash, path: "/" });
    if (igneous) list.push({ name: "igneous", value: igneous, path: "/" });
    if (list.length > 0) {
      await ctx.http.setCookies("https://e-hentai.org", list);
      await ctx.http.setCookies("https://exhentai.org", list);
    }
    return {
      loggedIn: Boolean(memberId && passHash),
      displayName: memberId ? "EH #" + memberId : undefined
    };
  },

  async getAuthState(ctx) {
    const cookies = await ctx.http.getCookies(getOrigin(ctx));
    const member = cookies.find((c) => c.name === "ipb_member_id");
    return {
      loggedIn: Boolean(member && member.value),
      displayName: member ? "EH #" + member.value : undefined
    };
  },

  async logout(ctx) {
    await ctx.http.clearCookies("e-hentai.org");
    await ctx.http.clearCookies("exhentai.org");
  },

  async getPopular(ctx) {
    const origin = getOrigin(ctx);
    const html = await ehGetHtml(ctx, origin + "/popular?nw=session");
    return parseGalleryListHtml(ctx, html, origin);
  },

  async getLatest(ctx, req) {
    const origin = getOrigin(ctx);
    const url = req.cursor
      ? origin + "/?next=" + encodeURIComponent(req.cursor) + "&nw=session"
      : origin + "/?nw=session";
    const html = await ehGetHtml(ctx, url);
    return parseGalleryListHtml(ctx, html, origin);
  },

  async getSearchFilters() {
    return [
      {
        type: "select",
        id: "min_rating",
        label: "最低评分",
        options: [
          { value: "0", label: "不限" },
          { value: "2", label: "2 星及以上" },
          { value: "3", label: "3 星及以上" },
          { value: "4", label: "4 星及以上" }
        ],
        default: "0"
      },
      { type: "checkbox", id: "non_h", label: "仅 Non-H 全年龄类别", default: false }
    ];
  },

  async search(ctx, query, filters, req) {
    const origin = getOrigin(ctx);
    const parts = [];
    if (query) parts.push("f_search=" + encodeURIComponent(query));
    if (filters && filters.non_h) {
      parts.push("f_cats=767");
    }
    if (filters && filters.min_rating && filters.min_rating !== "0") {
      parts.push("f_sr=on&f_srdd=" + encodeURIComponent(filters.min_rating));
    }
    if (req.cursor) {
      parts.push("next=" + encodeURIComponent(req.cursor));
    }
    parts.push("nw=session");
    const html = await ehGetHtml(ctx, origin + "/?" + parts.join("&"));
    return parseGalleryListHtml(ctx, html, origin);
  },

  resolveTagSearch(namespace, tag) {
    if (!tag) return null;
    const q = namespace ? namespace + ':"' + tag + '$"' : '"' + tag + '"';
    return { query: q, filters: {} };
  },

  resolveDeepLink(urlOrText) {
    const m = (urlOrText || "").match(/(?:e-hentai|exhentai)\.org\/g\/(\d+)\/([a-f0-9]+)/i);
    return m ? { mediaType: "comic", mediaId: m[1] + "_" + m[2] } : null;
  },

  async getDetail(ctx, mediaId, mediaType) {
    const origin = getOrigin(ctx);
    const parts = splitMediaId(mediaId);
    const galleryUrl = origin + "/g/" + parts.gid + "/" + parts.token + "/?p=0&nw=session";
    const html = await ehGetHtml(ctx, galleryUrl);
    const doc = ctx.html.parse(html, origin);

    const titleEn = doc.selectFirst("#gn")?.text.trim() || "";
    const titleJp = doc.selectFirst("#gj")?.text.trim() || "";
    const uploader = doc.selectFirst("#gdn a")?.text.trim() || "";
    const category = doc.selectFirst("#gdc")?.text.trim() || "";

    let coverUrl;
    const gd1Div = doc.selectFirst("#gd1 div");
    if (gd1Div) {
      const style = gd1Div.attr("style") || "";
      const cm = style.match(/url\(["']?([^"')]+)["']?\)/i);
      if (cm) coverUrl = cm[1];
    }

    const tagGroups = {};
    for (const tr of doc.select("#taglist tr")) {
      const tc = tr.selectFirst("td.tc");
      if (!tc) continue;
      const ns = tc.text.replace(":", "").trim();
      const values = tr.select("td a").map((a) => a.text.trim()).filter(Boolean);
      if (ns && values.length > 0) {
        tagGroups[ns] = values;
      }
    }

    let pageCount = 1;
    for (const td of doc.select("#gdd td.gdt2")) {
      const pm = td.text.match(/(\d+)\s*pages/i);
      if (pm) {
        pageCount = Number(pm[1]);
        break;
      }
    }

    const descParts = [];
    if (category) descParts.push("Category: " + category);
    if (titleEn && titleJp && titleJp !== titleEn) descParts.push("Alt: " + titleEn);
    descParts.push("Pages: " + pageCount);

    return {
      id: mediaId,
      mediaType,
      title: titleJp || titleEn || mediaId,
      subtitle: uploader ? "Uploader: " + uploader : undefined,
      url: origin + "/g/" + parts.gid + "/" + parts.token + "/",
      cover: coverUrl ? { url: coverUrl, headers: { Referer: origin + "/" } } : undefined,
      description: descParts.join(" · "),
      authors: tagGroups.artist || (uploader ? [uploader] : []),
      tagGroups,
      status: "completed",
      chapters: [
        {
          id: mediaId,
          title: "Full Gallery (" + pageCount + "P)",
          group: "Gallery",
          number: 1,
          pageCount
        }
      ]
    };
  },

  async getComicPages(ctx, mediaId) {
    const origin = getOrigin(ctx);
    const parts = splitMediaId(mediaId);
    const pageLinks = [];
    const seen = {};

    // Fetch gallery page 0 first, plus page 1..N if multi-page gallery (capped sensibly or up to total)
    let pageIdx = 0;
    let totalGalleryPages = 1;
    while (pageIdx < totalGalleryPages && pageIdx < 20) {
      const url = origin + "/g/" + parts.gid + "/" + parts.token + "/?p=" + pageIdx + "&nw=session";
      const html = await ehGetHtml(ctx, url);
      const doc = ctx.html.parse(html, origin);

      if (pageIdx === 0) {
        const navNums = doc.select("table.ptt td a")
          .map((a) => Number(a.text.trim()))
          .filter((n) => Number.isFinite(n) && n > 0);
        if (navNums.length > 0) {
          totalGalleryPages = Math.max.apply(null, navNums);
        }
      }

      let addedOnPage = 0;
      for (const a of doc.select("#gdt a[href*='/s/']")) {
        const href = a.absUrl("href") || a.attr("href");
        if (href && !seen[href]) {
          seen[href] = true;
          pageLinks.push({
            index: pageLinks.length,
            pageRef: href,
            meta: {}
          });
          addedOnPage++;
        }
      }
      if (addedOnPage === 0) break;
      pageIdx++;
    }

    return pageLinks;
  },

  async resolveComicPage(ctx, page, attempt) {
    const origin = getOrigin(ctx);
    let viewerUrl = page.pageRef;
    const cachedNl = nlTokenCache[page.pageRef];
    if (attempt > 0 && cachedNl) {
      const sep = viewerUrl.includes("?") ? "&" : "?";
      viewerUrl = viewerUrl + sep + "nl=" + encodeURIComponent(cachedNl);
    }

    const html = await ehGetHtml(ctx, viewerUrl, attempt > 0 ? "no_cache" : "default");
    const doc = ctx.html.parse(html, origin);
    const imgEl = doc.selectFirst("img#img");
    const imgUrl = imgEl && (imgEl.absUrl("src") || imgEl.attr("src"));
    if (!imgUrl) {
      throw ctx.errors.networkError("E-Hentai 图像页解析失败");
    }

    const loadFail = doc.selectFirst("#loadfail");
    const onClick = loadFail ? loadFail.attr("onclick") || "" : "";
    const nlMatch = onClick.match(/nl\(['"]([^'"]+)['"]\)/);
    if (nlMatch) {
      nlTokenCache[page.pageRef] = nlMatch[1];
    }

    return {
      url: imgUrl,
      headers: { Referer: viewerUrl }
    };
  },

  async getComments(ctx, mediaId) {
    const origin = getOrigin(ctx);
    const parts = splitMediaId(mediaId);
    const html = await ehGetHtml(ctx, origin + "/g/" + parts.gid + "/" + parts.token + "/?p=0&nw=session");
    const doc = ctx.html.parse(html, origin);
    const comments = doc.select("#cdiv .c1").map((block, idx) => {
      const author = block.selectFirst(".c3 a")?.text.trim() || "EH User";
      const body = block.selectFirst(".c6")?.text.trim() || "";
      const scoreText = block.selectFirst("[id^='comment_score_']")?.text.trim() || "0";
      const score = Number(scoreText.replace(/[^\d-]/g, "")) || 0;
      return {
        id: "eh-c-" + idx,
        author,
        content: body,
        score
      };
    });
    return { items: comments, hasNext: false };
  }
});
