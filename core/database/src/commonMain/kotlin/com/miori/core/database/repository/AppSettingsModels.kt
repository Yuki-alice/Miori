package com.miori.core.database.repository

import kotlinx.serialization.Serializable

enum class AppThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色模式"),
    DARK("深色模式"),
    AMOLED_DARK("AMOLED 纯黑"),
}

enum class LibraryCardStyle(val label: String) {
    OUTSIDE_TITLE("外置标题网格"),
    OVERLAY_TITLE("叠底渐变网格"),
    COMPACT_LIST("紧凑列表"),
}

enum class LibrarySortBy(val label: String) {
    LAST_READ("最近阅读"),
    UPDATED_AT("最近更新"),
    UNREAD_COUNT("未读章数"),
    TITLE("作品标题"),
    ADDED_AT("添加时间"),
}

enum class LibraryMediaTypeFilter(val label: String) {
    ALL("全部"),
    COMIC("漫画"),
    NOVEL("小说"),
}

@Serializable
data class LibraryBadgeFlags(
    val showUnread: Boolean = true,
    val showCached: Boolean = true,
    val showSource: Boolean = false,
    val showMediaType: Boolean = true,
)

@Serializable
data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val showNsfw: Boolean = false,
    val incognitoMode: Boolean = false,
    val libraryCardStyle: LibraryCardStyle = LibraryCardStyle.OUTSIDE_TITLE,
    val librarySortBy: LibrarySortBy = LibrarySortBy.LAST_READ,
    val librarySortAscending: Boolean = false,
    val libraryBadgeFlags: LibraryBadgeFlags = LibraryBadgeFlags(),
    val libraryUnreadOnly: Boolean = false,
    val libraryDownloadedOnly: Boolean = false,
    val libraryMediaTypeFilter: LibraryMediaTypeFilter = LibraryMediaTypeFilter.ALL,
    val libraryStatusFilter: String? = null,
    val librarySourceFilter: String? = null,
    val autoDownloadOnUpdate: Boolean = false,
    val autoDownloadWifiOnly: Boolean = true,
    val autoDeleteReadCache: Boolean = false,
    val cacheLimitMb: Int = 1024,
)
