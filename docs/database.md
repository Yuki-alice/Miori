# Database Schema & Migrations

Persistence uses **SQLDelight `2.4.1`** with SQLite 3.18 dialect (`minSdk 26`).

- **Desktop database path**: `~/.miori/miori.db`
- **Android database name**: `miori.db` (via `AndroidSqliteDriver`)
- **Foreign keys**: `PRAGMA foreign_keys = ON;` enforced on both platforms.
- **Schema files**:
  - Current schema & queries: [AppDatabase.sq](../core/database/src/commonMain/sqldelight/com/miori/core/database/AppDatabase.sq)
  - Incremental migrations: [1.sqm](../core/database/src/commonMain/sqldelight/com/miori/core/database/1.sqm), [2.sqm](../core/database/src/commonMain/sqldelight/com/miori/core/database/2.sqm), [3.sqm](../core/database/src/commonMain/sqldelight/com/miori/core/database/3.sqm), [4.sqm](../core/database/src/commonMain/sqldelight/com/miori/core/database/4.sqm)

---

## 1. Entity Relationship Diagram

```mermaid
erDiagram
    local_root ||--o{ media : "local_root_id"
    media ||--o{ media_category : "media_id"
    category ||--o{ media_category : "category_id"
    media ||--o{ chapter : "media_id"
    media ||--o| reading_history : "media_id"
    media ||--o{ reading_session : "media_id"
    chapter ||--o{ reading_history : "chapter_id"
    media ||--o{ chapter_download : "media_id"
    chapter ||--o| chapter_download : "chapter_id"
    installed_plugin ||--o{ plugin_kv : "plugin_id"

    local_root {
        TEXT id PK
        TEXT uri UK
        TEXT display_name
        BLOB bookmark_data
        INTEGER added_at
        INTEGER last_scanned_at
    }

    media {
        TEXT id PK
        TEXT source_id
        TEXT external_id
        TEXT media_type
        TEXT title
        TEXT cover_uri
        TEXT cover_request_json
        INTEGER in_library
        INTEGER updated_at
        INTEGER last_read_at
        TEXT local_root_id FK
    }

    category {
        TEXT id PK
        TEXT name UK
        INTEGER sort_order
    }

    media_category {
        TEXT media_id PK,FK
        TEXT category_id PK,FK
    }

    chapter {
        TEXT id PK
        TEXT media_id FK
        TEXT external_id
        TEXT title
        TEXT group_name
        INTEGER page_count
        INTEGER sort_index
        INTEGER last_page_read
        INTEGER is_read
        INTEGER discovered_at
        TEXT storage_type
    }

    chapter_download {
        TEXT chapter_id PK,FK
        TEXT media_id FK
        TEXT status
        INTEGER total_pages
        INTEGER downloaded_pages
        TEXT local_dir
        INTEGER size_bytes
        INTEGER updated_at
    }

    reading_history {
        TEXT media_id PK,FK
        TEXT chapter_id FK
        INTEGER last_page
        INTEGER total_pages
        INTEGER read_at
    }

    reading_session {
        TEXT media_id PK,FK
        TEXT date_key PK
        INTEGER duration_seconds
        INTEGER updated_at
    }

    reader_preference {
        TEXT scope_id PK
        TEXT reading_mode
        TEXT scale_type
        TEXT background_theme
        TEXT tap_zone_mode
        INTEGER preload_pages
        INTEGER double_page_mode
        INTEGER auto_crop_borders
        INTEGER volume_key_paging
        REAL brightness_dim
    }

    novel_preference {
        TEXT scope_id PK
        TEXT reading_mode
        INTEGER font_size_sp
        REAL line_height_mult
        INTEGER paragraph_spacing_dp
        INTEGER padding_horizontal_dp
        INTEGER first_line_indent
        TEXT theme
    }

    app_setting {
        TEXT key PK
        TEXT value
    }

    plugin_repo {
        TEXT id PK
        TEXT url UK
        TEXT name
        INTEGER added_at
        INTEGER last_synced_at
    }

    installed_plugin {
        TEXT id PK
        TEXT name
        TEXT version
        INTEGER enabled
        TEXT settings_json
        TEXT script_code
    }

    plugin_kv {
        TEXT plugin_id PK,FK
        TEXT key PK
        TEXT value
        INTEGER is_secret PK
    }
```

---

## 2. Schema Version History

| Version | Migration File | Summary |
| :--- | :--- | :--- |
| **v1** | *(initial)* | `local_root`, `media`, `category`, `media_category`, `chapter`, `reading_history`, `reader_preference` |
| **v2** | [1.sqm](../core/database/src/commonMain/sqldelight/com/miori/core/database/1.sqm) | Added `media.cover_request_json`, `plugin_repo`, `installed_plugin`, `plugin_kv` |
| **v3** | [2.sqm](../core/database/src/commonMain/sqldelight/com/miori/core/database/2.sqm) | Added `chapter.discovered_at` and `chapter_download` |
| **v4** | [3.sqm](../core/database/src/commonMain/sqldelight/com/miori/core/database/3.sqm) | Added `reader_preference` double-page/crop/volume/dim columns, `app_setting`, and `novel_preference` |
| **v5** | [4.sqm](../core/database/src/commonMain/sqldelight/com/miori/core/database/4.sqm) | Added `reading_session` table and `idx_reading_session_date` for daily/weekly/monthly per-book reading time statistics |

---

## 3. Repositories & Semantics

- **`LibraryRepository`** ([LibraryRepository.kt](../core/database/src/commonMain/kotlin/com/miori/core/database/repository/LibraryRepository.kt)):
  - Local rescan (`syncLocalRootComics`, `upsertLocalMedia`) runs inside transactions and preserves `last_page_read`, `is_read`, `read_at`, `in_library`, and `discovered_at`.
  - Remote sync (`syncRemoteMediaDetail`) sets `in_library = 0` for newly browsed remote media, preserves `in_library = 1` if bookmarked, preserves `discovered_at` on existing chapters, and returns newly added `newChapters` for updates tracking.
  - Supports batch chapter read toggling (`setChaptersRead`) and falls back cleanly from `scope_id = mediaId` to `scope_id = "__global__"` for both comic `reader_preference` and `novel_preference`.
- **`AppSettingsRepository`** ([AppSettingsRepository.kt](../core/database/src/commonMain/kotlin/com/miori/core/database/repository/AppSettingsRepository.kt)):
  - Mutex-guarded reactive KV store backed by `app_setting` for global app theme (`SYSTEM` / `LIGHT` / `DARK` / `AMOLED_DARK`), accent palette, top/bottom bar visual styles, explore channel subscriptions, library display preferences, incognito mode, NSFW filter, and cache/update policies.
- **`ReadingStatsRepository`** ([ReadingStatsRepository.kt](../core/database/src/commonMain/kotlin/com/miori/core/database/repository/ReadingStatsRepository.kt)):
  - Aggregates lightweight `reading_session` increments (by local `YYYY-MM-DD` date key) with library/chapter metrics for daily/weekly/monthly duration trends and per-book breakdowns.
- **`PluginRepository`** ([PluginRepository.kt](../core/database/src/commonMain/kotlin/com/miori/core/database/repository/PluginRepository.kt)):
  - Persists repo subscriptions, plugin bundles, settings (`settings_json`), and per-plugin key-value storage (`plugin_kv`, partitioned by `is_secret`), preserving `enabled` and `settings_json` across plugin upgrades.
- **`DownloadRepository`** ([DownloadRepository.kt](../core/database/src/commonMain/kotlin/com/miori/core/database/repository/DownloadRepository.kt)):
  - Tracks download queue states (`QUEUED`, `DOWNLOADING`, `COMPLETED`, `FAILED`, `PAUSED`), resets interrupted `DOWNLOADING` entries back to `QUEUED` on restart, and computes `DownloadCacheSummary`.

---

## 4. Authoring Safe Future Migrations

1. Create `N.sqm` matching the prior `Schema.version` (e.g. migrating v3 to v4 requires `3.sqm`).
2. Make `AppDatabase.sq` match the exact column list and types produced by running `1.sqm .. N.sqm`.
3. **Never** use `ON CONFLICT (...) DO UPDATE` (not supported by SQLDelight's SQLite 3.18 target). Use grouped `INSERT OR IGNORE ...; UPDATE ...;` for parent entities so `ON DELETE CASCADE` never fires on existing rows.
4. Keep Desktop driver auto-migration intact in [DatabaseDriverFactory.jvm.kt](../core/database/src/jvmMain/kotlin/com/miori/core/database/DatabaseDriverFactory.jvm.kt) (`AppDatabase.Schema.migrate` when `0 < user_version < Schema.version`).
5. Add a v1 -> latest migration unit test in `core/database/src/jvmTest/` and run `./gradlew :core:database:jvmTest`.
