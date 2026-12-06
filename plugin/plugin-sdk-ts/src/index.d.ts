/**
 * Miori Plugin SDK v1.0 (Contract Specification)
 *
 * Single Source of Truth for Miori KMP + QuickJS-kt plugins (Comics & Novels).
 * Designed to be strictly typed, zero-ambiguity, and AI-friendly.
 */

// ============================================================================
// 1. Manifest & Capabilities
// ============================================================================

export type MediaType = "comic" | "novel";

export type PluginCapability =
  | "popular"           // Supports popular/hot listing
  | "latest"            // Supports latest updates listing
  | "search"            // Supports keyword and/or filter search
  | "feeds"             // Supports source-specific feeds (e.g. Rankings, Random)
  | "lazy_page_resolve" // Supports two-step lazy page URL resolution & retry (e.g. E-Hentai)
  | "auth"              // Supports account / cookie / OAuth2 login
  | "comments"          // Supports work and/or chapter comments
  | "deep_link";        // Supports opening URLs or IDs directly

export interface RateLimitConfig {
  /** Maximum requests allowed per window (token bucket enforced by Host) */
  permits: number;
  /** Window duration in milliseconds */
  periodMs: number;
}

export interface PluginManifest {
  /** Stable unique plugin ID (e.g. "org.miori.copymanga"). Never change after release. */
  id: string;
  name: string;
  /** SemVer version string, e.g. "1.0.0" */
  version: string;
  /** Plugin contract major version */
  apiVersion: 1;
  /** Minimum compatible Miori app version, e.g. "0.1.0" */
  minAppVersion: string;
  /** BCP-47 language tag, e.g. "zh-CN", "en", "ja", "multi" */
  lang: string;
  /** Supported media types */
  mediaTypes: MediaType[];
  nsfw: boolean;
  /** Primary site domains (used for deep-link matching & status display) */
  baseUrls: string[];
  iconUrl?: string;
  description?: string;
  capabilities: PluginCapability[];
  rateLimit?: RateLimitConfig;
}

// ============================================================================
// 2. Unified Media, Chapter, Pagination & Comment Models
// ============================================================================

export type MediaStatus =
  | "unknown"
  | "ongoing"
  | "completed"
  | "hiatus"
  | "cancelled";

export interface PageRequest {
  /** 1-based page number for offset/page pagination */
  page: number;
  /** Opaque cursor returned by the previous page (null/undefined on first page) */
  cursor?: string | null;
}

export interface PagedResult<T> {
  items: T[];
  hasNext: boolean;
  nextCursor?: string | null;
  totalPages?: number;
}

/** Card item returned by popular, latest, search, feeds, and recommendations */
export interface MediaItem {
  /** Stable site-scoped ID (must NOT contain expiring signatures or tokens) */
  id: string;
  mediaType: MediaType;
  title: string;
  subtitle?: string;
  cover?: ImageRequest;
  authors?: string[];
  /** Concise preview tags for list cards */
  tags?: string[];
  status?: MediaStatus;
  latestChapter?: string;
  /** Short badge text, e.g. "120P", "CN", "Full Color" */
  badge?: string;
  /** Normalized rating in range 0..5 */
  rating?: number;
}

/** Full media metadata returned by getDetail() */
export interface MediaDetail extends MediaItem {
  /** Canonical web URL for "Open in Browser / WebView" */
  url?: string;
  description?: string;
  artists?: string[];
  /**
   * Namespaced tags for rich metadata rendering & tag click routing.
   * Recommended keys: "genre" | "author" | "artist" | "parody" | "character" |
   * "language" | "female" | "male" | "misc"
   */
  tagGroups: Record<string, string[]>;
  /** Unix epoch milliseconds */
  updatedAt?: number;
  /** Unix epoch milliseconds */
  publishedAt?: number;
  /**
   * Ordered reading sequence from oldest to newest.
   * For single-chapter/oneshot works, return a single default Chapter item.
   */
  chapters: Chapter[];
  recommendations?: MediaItem[];
  /** Optional gallery preview thumbnails (e.g. E-Hentai) */
  thumbnails?: ImageRequest[];
  extra?: Record<string, string>;
}

/** Strongly typed ordered chapter (eliminates JS integer object-key reordering bugs) */
export interface Chapter {
  /** Stable unique chapter ID within the work */
  id: string;
  title: string;
  /** Optional chapter group / volume tab (e.g. "默认", "单行本", "番外") */
  group?: string;
  /** Numeric chapter number for sorting & tracker sync */
  number?: number;
  /** Unix epoch milliseconds */
  publishedAt?: number;
  scanlator?: string;
  pageCount?: number;
  locked?: boolean;
  extra?: Record<string, string>;
}

/** Safe structured comment segment (no arbitrary raw HTML execution) */
export type CommentSegment =
  | { type: "text"; text: string }
  | { type: "link"; text: string; url: string }
  | { type: "spoiler"; text: string }
  | { type: "image"; image: ImageRequest };

export interface Comment {
  id: string;
  author: string;
  avatar?: ImageRequest;
  /** Plain text fallback or simple comment body */
  content: string;
  /** Optional structured segments; if provided, Host renders these instead of plain content */
  segments?: CommentSegment[];
  /** Unix epoch milliseconds */
  createdAt?: number;
  likeCount?: number;
  isLiked?: boolean;
  replyCount?: number;
  /** Optional score/vote value (e.g. E-Hentai comment score) */
  score?: number;
}

// ============================================================================
// 3. Declarative Native Image Pipeline & Comic/Novel Content Models
// ============================================================================

export type ImageTransform =
  /** Vertical slice reversal (e.g. JMComic descrambling), executed natively by Host */
  | {
      type: "vertical_tile_reverse";
      slices: number;
      /** Where remainder pixels (height % slices) belong: JM uses "bottom_to_first" */
      remainderMode: "bottom_to_first" | "top_to_last";
    }
  /** Arbitrary rectangle blit remapping for general tile-scrambled comics */
  | {
      type: "grid_blit";
      targetWidth: number;
      targetHeight: number;
      ops: Array<{
        sx: number;
        sy: number;
        sw: number;
        sh: number;
        dx: number;
        dy: number;
      }>;
    }
  /** Native sub-rectangle crop (e.g. E-Hentai sprite-sheet thumbnails) */
  | {
      type: "crop";
      x: number;
      y: number;
      width: number;
      height: number;
    }
  /** Native byte-stream AES decryption before image decoding */
  | {
      type: "aes_decrypt";
      mode: "ECB" | "CBC";
      padding: "PKCS7" | "NoPadding";
      keyHex: string;
      ivHex?: string;
    }
  /** Native byte-stream XOR decryption before image decoding */
  | {
      type: "xor_decrypt";
      keyHex: string;
    }
  /** Native uniform solid border trimming before display */
  | {
      type: "auto_crop_borders";
      tolerance?: number;
      minRetainRatio?: number;
    };

export interface ImageRequest {
  url: string;
  method?: "GET" | "POST";
  headers?: Record<string, string>;
  /** Alternate CDN URLs automatically tried by Host on transport failure */
  fallbackUrls?: string[];
  /** Ordered native transform pipeline applied by Host */
  transforms?: ImageTransform[];
}

export interface ComicPage {
  /** 0-based page index */
  index: number;
  /** Mode A (Direct): final image request ready to download */
  image?: ImageRequest;
  /** Mode B (Lazy): opaque page reference resolved via resolveComicPage() */
  pageRef?: string;
  /** Optional per-page metadata (e.g. E-Hentai initial `nl` retry token) */
  meta?: Record<string, string>;
}

export type NovelBlock =
  | { type: "heading"; level: 1 | 2 | 3; text: string }
  | { type: "paragraph"; text: string }
  | { type: "image"; image: ImageRequest; caption?: string }
  | { type: "divider" };

export interface NovelContent {
  format: "blocks" | "html" | "plain_text";
  blocks?: NovelBlock[];
  /** Sanitized chapter HTML fragment parsed natively by Host into Compose blocks */
  html?: string;
  text?: string;
  notes?: string;
}

// ============================================================================
// 4. Declarative Filters (Mihon-grade), Feeds & Source Settings
// ============================================================================

export interface FilterOption {
  value: string;
  label: string;
}

export type FilterDef =
  | { type: "header"; id: string; label: string }
  | { type: "separator"; id: string }
  | { type: "text"; id: string; label: string; placeholder?: string; default?: string }
  | { type: "checkbox"; id: string; label: string; default?: boolean }
  /** 0 = ignore, 1 = include, 2 = exclude */
  | { type: "tristate"; id: string; label: string; default?: 0 | 1 | 2 }
  | { type: "select"; id: string; label: string; options: FilterOption[]; default?: string }
  | { type: "multiselect"; id: string; label: string; options: FilterOption[]; default?: string[] }
  | {
      type: "sort";
      id: string;
      label: string;
      options: FilterOption[];
      default?: { value: string; ascending: boolean };
    }
  | { type: "group"; id: string; label: string; collapsed?: boolean; children: FilterDef[] };

export type FilterValues = Record<string, unknown>;

/** Source-scoped discovery feed tab rendered inside the single-source browse screen */
export interface FeedDef {
  id: string;
  title: string;
  mediaType?: MediaType;
  filters?: FilterDef[];
}

export type SettingDef =
  | { type: "select"; key: string; title: string; summary?: string; options: FilterOption[]; default: string }
  | { type: "switch"; key: string; title: string; summary?: string; default: boolean }
  | { type: "input"; key: string; title: string; summary?: string; default: string; regex?: string }
  | { type: "action"; key: string; title: string; summary?: string; buttonText: string };

// ============================================================================
// 5. Unified Auth Schemes
// ============================================================================

export type AuthScheme =
  | {
      type: "credentials";
      usernameLabel?: string;
      passwordLabel?: string;
      registerUrl?: string;
    }
  | {
      type: "cookie_input";
      fields: Array<{ key: string; label: string; required: boolean; secret?: boolean }>;
      helpText?: string;
    }
  | {
      type: "webview_cookie";
      loginUrl: string;
      targetDomain: string;
      requiredCookies: string[];
    }
  | {
      type: "oauth2_pkce";
      /** Host intercepts navigation starting with this prefix (e.g. "pixiv://account/login") */
      callbackUrlPrefix: string;
    };

export interface AuthState {
  loggedIn: boolean;
  displayName?: string;
  avatar?: ImageRequest;
  /** Unix epoch milliseconds */
  expiresAt?: number;
}

// ============================================================================
// 6. Host Context (Native Capabilities Injected into QuickJS-kt)
// ============================================================================

export type HttpCachePolicy = "default" | "no_cache" | "prefer_cache";

export interface HttpRequestOptions {
  url: string;
  method?: "GET" | "POST" | "PUT" | "DELETE" | "PATCH";
  headers?: Record<string, string>;
  /** Raw string (JSON/text) or key-value map encoded as application/x-www-form-urlencoded */
  body?: string | Record<string, string>;
  timeoutMs?: number;
  followRedirects?: boolean;
  /** Default: GET uses short host cache (60s), mutating methods never cache */
  cachePolicy?: HttpCachePolicy;
  /** Explicit cache TTL in seconds when cachePolicy !== "no_cache" */
  cacheTtlSeconds?: number;
}

export interface HttpResponse {
  status: number;
  finalUrl: string;
  headers: Record<string, string>;
  text: string;
}

export interface CookieItem {
  name: string;
  value: string;
  domain?: string;
  path?: string;
}

export interface HtmlElement {
  readonly tagName: string;
  readonly text: string;
  readonly ownText: string;
  readonly html: string;
  attr(name: string): string | null;
  absUrl(attrName: string): string | null;
  select(cssQuery: string): HtmlElement[];
  selectFirst(cssQuery: string): HtmlElement | null;
}

export interface HtmlDoc {
  select(cssQuery: string): HtmlElement[];
  selectFirst(cssQuery: string): HtmlElement | null;
  text(): string;
}

export interface AesOptions {
  mode: "ECB" | "CBC";
  padding: "PKCS7" | "NoPadding";
  data: string;
  dataEncoding?: "utf8" | "hex" | "base64";
  key: string;
  keyEncoding?: "utf8" | "hex";
  iv?: string;
  ivEncoding?: "utf8" | "hex";
  outputEncoding?: "utf8" | "base64" | "hex";
}

export interface HostContext {
  readonly app: {
    version: string;
    platform: "android" | "desktop" | "ios";
    locale: string;
  };

  readonly http: {
    request(req: HttpRequestOptions): Promise<HttpResponse>;
    getCookies(url: string): Promise<CookieItem[]>;
    setCookies(url: string, cookies: CookieItem[]): Promise<void>;
    clearCookies(domain?: string): Promise<void>;
  };

  /** Native Ksoup-backed HTML parser; garbage-collected automatically */
  readonly html: {
    parse(html: string, baseUrl?: string): HtmlDoc;
  };

  /** Native crypto & encoding helpers (zero JS byte-array bottlenecks) */
  readonly crypto: {
    md5Hex(input: string): string;
    sha256Hex(input: string): string;
    sha256Base64Url(input: string): string;
    hmacHex(algorithm: "SHA1" | "SHA256" | "SHA512", key: string, data: string): string;
    aesEncrypt(opts: AesOptions): string;
    aesDecrypt(opts: AesOptions): string;
    base64Encode(input: string): string;
    base64Decode(input: string): string;
    randomBytesHex(length: number): string;
  };

  /** Plugin-isolated storage; secrets are stored encrypted by platform keychain/keystore */
  readonly storage: {
    get(key: string): Promise<string | null>;
    set(key: string, value: string): Promise<void>;
    remove(key: string): Promise<void>;
    getSecret(key: string): Promise<string | null>;
    setSecret(key: string, value: string): Promise<void>;
    removeSecret(key: string): Promise<void>;
    getSetting<T = unknown>(key: string): T;
  };

  readonly log: {
    debug(msg: string): void;
    info(msg: string): void;
    warn(msg: string): void;
    error(msg: string): void;
  };

  /** Standard typed error factories recognized by Host UI & interceptors */
  readonly errors: {
    challengeRequired(url: string, message?: string): Error;
    authExpired(message?: string): Error;
    rateLimited(retryAfterMs?: number): Error;
    networkError(message: string): Error;
  };
}

// ============================================================================
// 7. Primary Plugin Entrypoint Contract
// ============================================================================

export interface PostCommentRequest {
  mediaId: string;
  mediaType: MediaType;
  chapterId?: string;
  parentId?: string;
  content: string;
}

export interface SourcePlugin {
  readonly manifest: PluginManifest;

  init?(ctx: HostContext): Promise<void>;

  // ---- Browse & Search ----
  getPopular?(ctx: HostContext, req: PageRequest): Promise<PagedResult<MediaItem>>;
  getLatest?(ctx: HostContext, req: PageRequest): Promise<PagedResult<MediaItem>>;
  getFeeds?(ctx: HostContext): Promise<FeedDef[]>;
  loadFeed?(
    ctx: HostContext,
    feedId: string,
    filters: FilterValues,
    req: PageRequest
  ): Promise<PagedResult<MediaItem>>;

  getSearchFilters?(ctx: HostContext): Promise<FilterDef[]>;
  search?(
    ctx: HostContext,
    query: string,
    filters: FilterValues,
    req: PageRequest
  ): Promise<PagedResult<MediaItem>>;

  resolveTagSearch?(
    namespace: string,
    tag: string
  ): { query: string; filters?: FilterValues } | null;

  resolveDeepLink?(urlOrText: string): { mediaType: MediaType; mediaId: string } | null;

  // ---- Details & Content ----
  getDetail(ctx: HostContext, mediaId: string, mediaType: MediaType): Promise<MediaDetail>;

  getComicPages?(ctx: HostContext, mediaId: string, chapterId: string): Promise<ComicPage[]>;

  /**
   * Two-step lazy resolution and/or retry hook (e.g. E-Hentai `nl` failover).
   * `attempt` starts at 0 and increments on download failure retries.
   */
  resolveComicPage?(
    ctx: HostContext,
    page: ComicPage,
    attempt: number,
    lastError?: string
  ): Promise<ImageRequest>;

  /** Novel chapter content */
  getNovelChapter?(
    ctx: HostContext,
    mediaId: string,
    chapterId: string
  ): Promise<NovelContent>;

  // ---- Comments (V1 Optional Capability) ----
  getComments?(
    ctx: HostContext,
    mediaId: string,
    mediaType: MediaType,
    req: PageRequest,
    parentId?: string
  ): Promise<PagedResult<Comment>>;

  getChapterComments?(
    ctx: HostContext,
    mediaId: string,
    chapterId: string,
    req: PageRequest,
    parentId?: string
  ): Promise<PagedResult<Comment>>;

  postComment?(ctx: HostContext, req: PostCommentRequest): Promise<Comment | void>;
  likeComment?(ctx: HostContext, commentId: string, liked: boolean): Promise<void>;

  // ---- Settings & Auth ----
  getSettings?(ctx: HostContext): SettingDef[];
  onSettingAction?(ctx: HostContext, key: string): Promise<string | void>;

  getAuthSchemes?(ctx: HostContext): AuthScheme[];
  getAuthState?(ctx: HostContext): Promise<AuthState>;
  buildOAuthUrl?(ctx: HostContext): Promise<string>;
  login?(ctx: HostContext, payload: Record<string, string>): Promise<AuthState>;
  logout?(ctx: HostContext): Promise<void>;
}

/** Convenience type helper for AI & human plugin authors */
export declare function definePlugin(plugin: SourcePlugin): SourcePlugin;
