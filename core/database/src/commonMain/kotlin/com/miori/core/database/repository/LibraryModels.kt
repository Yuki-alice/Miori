package com.miori.core.database.repository

import com.miori.core.model.ImageRequest
import com.miori.core.model.MediaStatus
import com.miori.core.model.MediaType
import com.miori.core.model.SourceFailure
import com.miori.core.model.PluginManifest
import kotlinx.serialization.json.JsonElement

enum class ReadingMode(val label: String) {
    LTR("从左到右"),
    RTL("从右到左 (日漫)"),
    VERTICAL_PAGER("垂直翻页"),
    WEBTOON("条漫连续"),
}

enum class ReaderScaleType(val label: String) {
    FIT_SCREEN("适应屏幕"),
    FIT_WIDTH("适应宽度"),
    FIT_HEIGHT("适应高度"),
    ORIGINAL("原始尺寸"),
}

enum class ReaderBackground(val label: String) {
    BLACK("纯黑"),
    DARK_GRAY("深灰"),
    WHITE("纯白"),
    SYSTEM("跟随系统"),
}

enum class TapZoneMode(val label: String) {
    EDGE("边缘热区"),
    L_SHAPED("L形热区"),
    KINDLISH("Kindle模式"),
    DISABLED("仅中心菜单"),
}

enum class ChapterStorageType {
    REMOTE,
    DIRECTORY,
    ZIP_ARCHIVE,
    EPUB,
    TXT,
}

data class ReaderPreferences(
    val readingMode: ReadingMode = ReadingMode.LTR,
    val scaleType: ReaderScaleType = ReaderScaleType.FIT_SCREEN,
    val background: ReaderBackground = ReaderBackground.BLACK,
    val tapZoneMode: TapZoneMode = TapZoneMode.EDGE,
    val showPageNumber: Boolean = true,
    val webtoonPaddingDp: Int = 0,
    val preloadPages: Int = 3,
    val keepScreenOn: Boolean = true,
    val doublePageMode: Boolean = false,
    val autoCropBorders: Boolean = false,
    val volumeKeyPaging: Boolean = false,
    val brightnessDim: Float = 0f,
) {
    companion object {
        const val GLOBAL_SCOPE_ID = "__global__"
    }
}

enum class NovelReadingMode(val label: String) {
    SCROLL("上下滚动"),
    PAGED("左右分页"),
}

enum class NovelTheme(val label: String) {
    PAPER("宣纸"),
    SEPIA("护眼"),
    DARK("暗黑"),
    AMOLED("纯黑"),
}

data class NovelPreferences(
    val readingMode: NovelReadingMode = NovelReadingMode.SCROLL,
    val fontSizeSp: Int = 18,
    val lineHeightMultiplier: Float = 1.6f,
    val paragraphSpacingDp: Int = 12,
    val paddingHorizontalDp: Int = 20,
    val firstLineIndent: Boolean = true,
    val theme: NovelTheme = NovelTheme.PAPER,
) {
    companion object {
        const val GLOBAL_SCOPE_ID = "__global__"
    }
}

data class LocalRootRecord(
    val id: String,
    val uri: String,
    val displayName: String,
    val addedAt: Long,
    val lastScannedAt: Long?,
)

data class LibraryMediaRecord(
    val id: String,
    val sourceId: String,
    val externalId: String,
    val mediaType: MediaType,
    val title: String,
    val subtitle: String?,
    val coverUri: String?,
    val coverRequest: ImageRequest? = null,
    val authors: List<String>,
    val tags: List<String>,
    val tagGroups: Map<String, List<String>>,
    val description: String?,
    val status: MediaStatus,
    val inLibrary: Boolean,
    val addedAt: Long,
    val updatedAt: Long,
    val lastReadAt: Long?,
    val localPath: String?,
    val localRootId: String?,
    val totalChapters: Long = 0,
    val unreadChapters: Long = 0,
)

data class ChapterRecord(
    val id: String,
    val mediaId: String,
    val externalId: String,
    val title: String,
    val groupName: String?,
    val chapterNumber: Double?,
    val publishedAt: Long?,
    val scanlator: String?,
    val pageCount: Int,
    val sortIndex: Int,
    val lastPageRead: Int,
    val isRead: Boolean,
    val readAt: Long?,
    val localPath: String?,
    val storageType: ChapterStorageType,
    val discoveredAt: Long = 0L,
)

data class HistoryRecord(
    val mediaId: String,
    val chapterId: String,
    val mediaTitle: String,
    val mediaCoverUri: String?,
    val mediaCoverRequest: ImageRequest? = null,
    val mediaType: MediaType,
    val sourceId: String,
    val chapterTitle: String,
    val chapterGroup: String?,
    val lastPage: Int,
    val totalPages: Int,
    val readAt: Long,
)

data class PluginRepoRecord(
    val id: String,
    val url: String,
    val name: String,
    val addedAt: Long,
    val lastSyncedAt: Long?,
)

data class InstalledPluginRecord(
    val manifest: PluginManifest,
    val repoUrl: String?,
    val scriptUrl: String?,
    val scriptCode: String,
    val settingsJson: Map<String, JsonElement> = emptyMap(),
    val enabled: Boolean = true,
    val installedAt: Long,
    val updatedAt: Long,
)

data class CategoryRecord(
    val id: String,
    val name: String,
    val sortOrder: Int,
    val mediaCount: Long = 0L,
)

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    COMPLETED,
    FAILED,
    PAUSED,
}

data class ChapterDownloadRecord(
    val chapterId: String,
    val mediaId: String,
    val status: DownloadStatus,
    val totalPages: Int,
    val downloadedPages: Int,
    val localDir: String?,
    val sizeBytes: Long,
    val errorMessage: String?,
    val updatedAt: Long,
    val mediaTitle: String = "",
    val chapterTitle: String = "",
    val sourceId: String = "",
    val mediaType: MediaType = MediaType.COMIC,
    val failure: SourceFailure? = null,
)

data class DownloadCacheSummary(
    val completedChapters: Long = 0L,
    val totalSizeBytes: Long = 0L,
)

data class UpdateTimelineRecord(
    val mediaId: String,
    val sourceId: String,
    val mediaType: MediaType = MediaType.COMIC,
    val mediaTitle: String,
    val mediaCoverUri: String?,
    val mediaCoverRequest: ImageRequest? = null,
    val chapterId: String,
    val chapterTitle: String,
    val chapterGroup: String?,
    val isRead: Boolean,
    val lastPageRead: Int,
    val pageCount: Int,
    val discoveredAt: Long,
    val publishedAt: Long?,
    val downloadStatus: DownloadStatus? = null,
    val downloadedPages: Int = 0,
    val totalDownloadPages: Int = 0,
)

data class RemoteSyncResult(
    val media: LibraryMediaRecord,
    val newChapters: List<ChapterRecord>,
)

data class LocalComicUpsertPayload(
    val externalId: String,
    val mediaType: MediaType = MediaType.COMIC,
    val title: String,
    val subtitle: String? = null,
    val coverUri: String? = null,
    val authors: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val tagGroups: Map<String, List<String>> = emptyMap(),
    val description: String? = null,
    val status: MediaStatus = MediaStatus.UNKNOWN,
    val localPath: String,
    val chapters: List<LocalChapterUpsertPayload>,
)

data class LocalChapterUpsertPayload(
    val externalId: String,
    val title: String,
    val groupName: String? = null,
    val chapterNumber: Double? = null,
    val pageCount: Int = 0,
    val sortIndex: Int,
    val localPath: String,
    val storageType: ChapterStorageType,
)
