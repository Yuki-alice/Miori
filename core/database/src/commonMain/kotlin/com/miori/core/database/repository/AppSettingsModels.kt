package com.miori.core.database.repository

import kotlinx.serialization.Serializable

enum class AppThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色"),
    AMOLED_DARK("纯黑"),
}

enum class AccentPalette(val label: String) {
    SKY("晴空蓝"),
    TEAL("松石青"),
    VIOLET("暮山紫"),
    AMBER("琥珀橙"),
    ROSE("绯樱粉"),
    MONET("动态取色"),
}

enum class TopBarBlurStyle(val label: String) {
    GAUSSIAN("高斯模糊"),
    PROGRESSIVE("渐进模糊"),
    OFF("关闭"),
}

enum class BottomNavStyle(val label: String) {
    DOCKED("经典贴底"),
    FLOATING_MIUIX("悬浮胶囊"),
    FLOATING_LIQUID_GLASS("液态玻璃"),
}

enum class BottomNavLabelMode(val label: String) {
    ICON_AND_TEXT("图标与文字"),
    SELECTED_ONLY("仅选中显示"),
    ICON_ONLY("仅图标"),
}

enum class LibraryCardStyle(val label: String) {
    OUTSIDE_TITLE("标准网格"),
    OVERLAY_TITLE("沉浸封面"),
    COMPACT_LIST("简洁列表"),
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
data class ExploreChannelSubscription(
    val sourceId: String,
    val channelKey: String,
    val channelTitle: String,
)

@Serializable
data class LibraryBadgeFlags(
    val showUnread: Boolean = true,
    val showSourceIcon: Boolean = true,
    val showAuthor: Boolean = false,
    val showReadProgress: Boolean = false,
    val showCached: Boolean = false,
    val showSource: Boolean = false,
    val showMediaType: Boolean = false,
)

@Serializable
data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val accentPalette: AccentPalette = AccentPalette.SKY,
    val topBarBlurStyle: TopBarBlurStyle = TopBarBlurStyle.GAUSSIAN,
    val bottomNavStyle: BottomNavStyle = BottomNavStyle.DOCKED,
    val bottomNavLabelMode: BottomNavLabelMode = BottomNavLabelMode.ICON_AND_TEXT,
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
    val exploreSubscriptions: List<ExploreChannelSubscription> = emptyList(),
    val exploreSubscriptionsConfigured: Boolean = false,
    val autoDownloadOnUpdate: Boolean = false,
    val autoDownloadWifiOnly: Boolean = true,
    val autoDeleteReadCache: Boolean = false,
    val cacheLimitMb: Int = 1024,
    val coverGridDensity: CoverGridDensity = CoverGridDensity.STANDARD,
)

enum class CoverGridDensity {
    STANDARD,
    COMPACT,
}
