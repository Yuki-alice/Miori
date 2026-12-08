package com.miori.core.database.repository

import kotlinx.serialization.Serializable

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED_DARK,
}

enum class AccentPalette {
    SKY,
    TEAL,
    VIOLET,
    AMBER,
    ROSE,
    MONET,
}

enum class TopBarBlurStyle {
    GAUSSIAN,
    PROGRESSIVE,
    OFF,
}

enum class BottomNavStyle {
    DOCKED,
    FLOATING_MIUIX,
    FLOATING_LIQUID_GLASS,
}

enum class BottomNavLabelMode {
    ICON_AND_TEXT,
    SELECTED_ONLY,
    ICON_ONLY,
}

enum class LibraryCardStyle {
    OUTSIDE_TITLE,
    OVERLAY_TITLE,
    COMPACT_LIST,
}

enum class LibrarySortBy {
    LAST_READ,
    UPDATED_AT,
    UNREAD_COUNT,
    TITLE,
    ADDED_AT,
}

enum class LibraryMediaTypeFilter {
    ALL,
    COMIC,
    NOVEL,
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
