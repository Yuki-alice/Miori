package com.miori.core.ui.theme

import androidx.compose.runtime.Composable
import com.miori.core.database.repository.AccentPalette
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.BottomNavLabelMode
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.LibraryCardStyle
import com.miori.core.database.repository.LibraryMediaTypeFilter
import com.miori.core.database.repository.LibrarySortBy
import com.miori.core.database.repository.NovelReadingMode
import com.miori.core.database.repository.NovelTheme
import com.miori.core.database.repository.ReaderBackground
import com.miori.core.database.repository.ReaderScaleType
import com.miori.core.database.repository.ReadingMode
import com.miori.core.database.repository.TapZoneMode
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.resources.Res
import com.miori.core.ui.resources.accent_palette_amber
import com.miori.core.ui.resources.accent_palette_monet
import com.miori.core.ui.resources.accent_palette_rose
import com.miori.core.ui.resources.accent_palette_sky
import com.miori.core.ui.resources.accent_palette_teal
import com.miori.core.ui.resources.accent_palette_violet
import com.miori.core.ui.resources.comic_background_black
import com.miori.core.ui.resources.comic_background_dark_gray
import com.miori.core.ui.resources.comic_background_system
import com.miori.core.ui.resources.comic_background_white
import com.miori.core.ui.resources.comic_reading_mode_ltr
import com.miori.core.ui.resources.comic_reading_mode_rtl
import com.miori.core.ui.resources.comic_reading_mode_vertical_pager
import com.miori.core.ui.resources.comic_reading_mode_webtoon
import com.miori.core.ui.resources.comic_scale_fit_height
import com.miori.core.ui.resources.comic_scale_fit_screen
import com.miori.core.ui.resources.comic_scale_fit_width
import com.miori.core.ui.resources.comic_scale_original
import com.miori.core.ui.resources.comic_tap_zone_disabled
import com.miori.core.ui.resources.comic_tap_zone_edge
import com.miori.core.ui.resources.comic_tap_zone_kindlish
import com.miori.core.ui.resources.comic_tap_zone_l_shaped
import com.miori.core.ui.resources.library_card_style_compact_list
import com.miori.core.ui.resources.library_card_style_outside_title
import com.miori.core.ui.resources.library_card_style_overlay_title
import com.miori.core.ui.resources.library_media_all
import com.miori.core.ui.resources.library_media_comic
import com.miori.core.ui.resources.library_media_novel
import com.miori.core.ui.resources.library_sort_added_at
import com.miori.core.ui.resources.library_sort_last_read
import com.miori.core.ui.resources.library_sort_title
import com.miori.core.ui.resources.library_sort_unread_count
import com.miori.core.ui.resources.library_sort_updated_at
import com.miori.core.ui.resources.navigation_labels_icon_and_text
import com.miori.core.ui.resources.navigation_labels_icon_only
import com.miori.core.ui.resources.navigation_labels_selected_only
import com.miori.core.ui.resources.navigation_style_docked
import com.miori.core.ui.resources.navigation_style_floating_liquid_glass
import com.miori.core.ui.resources.navigation_style_floating_miuix
import com.miori.core.ui.resources.novel_reading_mode_paged
import com.miori.core.ui.resources.novel_reading_mode_scroll
import com.miori.core.ui.resources.novel_theme_amoled
import com.miori.core.ui.resources.novel_theme_dark
import com.miori.core.ui.resources.novel_theme_paper
import com.miori.core.ui.resources.novel_theme_sepia
import com.miori.core.ui.resources.theme_mode_amoled_dark
import com.miori.core.ui.resources.theme_mode_dark
import com.miori.core.ui.resources.theme_mode_light
import com.miori.core.ui.resources.theme_mode_system
import com.miori.core.ui.resources.top_bar_blur_gaussian
import com.miori.core.ui.resources.top_bar_blur_off
import com.miori.core.ui.resources.top_bar_blur_progressive
import org.jetbrains.compose.resources.stringResource

val AppThemeMode.localizedLabel: String
    @Composable get() = stringResource(
        when (this) {
            AppThemeMode.SYSTEM -> Res.string.theme_mode_system
            AppThemeMode.LIGHT -> Res.string.theme_mode_light
            AppThemeMode.DARK -> Res.string.theme_mode_dark
            AppThemeMode.AMOLED_DARK -> Res.string.theme_mode_amoled_dark
        },
    )

val AccentPalette.localizedLabel: String
    @Composable get() = stringResource(
        when (this) {
            AccentPalette.SKY -> Res.string.accent_palette_sky
            AccentPalette.TEAL -> Res.string.accent_palette_teal
            AccentPalette.VIOLET -> Res.string.accent_palette_violet
            AccentPalette.AMBER -> Res.string.accent_palette_amber
            AccentPalette.ROSE -> Res.string.accent_palette_rose
            AccentPalette.MONET -> Res.string.accent_palette_monet
        },
    )

val TopBarBlurStyle.localizedLabel: String
    @Composable get() = stringResource(
        when (this) {
            TopBarBlurStyle.GAUSSIAN -> Res.string.top_bar_blur_gaussian
            TopBarBlurStyle.PROGRESSIVE -> Res.string.top_bar_blur_progressive
            TopBarBlurStyle.OFF -> Res.string.top_bar_blur_off
        },
    )

val BottomNavStyle.localizedLabel: String
    @Composable get() = stringResource(
        when (this) {
            BottomNavStyle.DOCKED -> Res.string.navigation_style_docked
            BottomNavStyle.FLOATING_MIUIX -> Res.string.navigation_style_floating_miuix
            BottomNavStyle.FLOATING_LIQUID_GLASS -> Res.string.navigation_style_floating_liquid_glass
        },
    )

val BottomNavLabelMode.localizedLabel: String
    @Composable get() = stringResource(
        when (this) {
            BottomNavLabelMode.ICON_AND_TEXT -> Res.string.navigation_labels_icon_and_text
            BottomNavLabelMode.SELECTED_ONLY -> Res.string.navigation_labels_selected_only
            BottomNavLabelMode.ICON_ONLY -> Res.string.navigation_labels_icon_only
        },
    )

val LibraryCardStyle.localizedLabel: String
    @Composable get() = stringResource(
        when (this) {
            LibraryCardStyle.OUTSIDE_TITLE -> Res.string.library_card_style_outside_title
            LibraryCardStyle.OVERLAY_TITLE -> Res.string.library_card_style_overlay_title
            LibraryCardStyle.COMPACT_LIST -> Res.string.library_card_style_compact_list
        },
    )

val LibrarySortBy.localizedLabel: String
    @Composable get() = stringResource(
        when (this) {
            LibrarySortBy.LAST_READ -> Res.string.library_sort_last_read
            LibrarySortBy.UPDATED_AT -> Res.string.library_sort_updated_at
            LibrarySortBy.UNREAD_COUNT -> Res.string.library_sort_unread_count
            LibrarySortBy.TITLE -> Res.string.library_sort_title
            LibrarySortBy.ADDED_AT -> Res.string.library_sort_added_at
        },
    )

val LibraryMediaTypeFilter.localizedLabel: String
    @Composable get() = stringResource(
        when (this) {
            LibraryMediaTypeFilter.ALL -> Res.string.library_media_all
            LibraryMediaTypeFilter.COMIC -> Res.string.library_media_comic
            LibraryMediaTypeFilter.NOVEL -> Res.string.library_media_novel
        },
    )

val ReadingMode.localizedLabel: String
    @Composable get() = stringResource(
        when (this) {
            ReadingMode.LTR -> Res.string.comic_reading_mode_ltr
            ReadingMode.RTL -> Res.string.comic_reading_mode_rtl
            ReadingMode.VERTICAL_PAGER -> Res.string.comic_reading_mode_vertical_pager
            ReadingMode.WEBTOON -> Res.string.comic_reading_mode_webtoon
        },
    )

val ReaderScaleType.localizedLabel: String
    @Composable get() = stringResource(
        when (this) {
            ReaderScaleType.FIT_SCREEN -> Res.string.comic_scale_fit_screen
            ReaderScaleType.FIT_WIDTH -> Res.string.comic_scale_fit_width
            ReaderScaleType.FIT_HEIGHT -> Res.string.comic_scale_fit_height
            ReaderScaleType.ORIGINAL -> Res.string.comic_scale_original
        },
    )

val ReaderBackground.localizedLabel: String
    @Composable get() = stringResource(
        when (this) {
            ReaderBackground.BLACK -> Res.string.comic_background_black
            ReaderBackground.DARK_GRAY -> Res.string.comic_background_dark_gray
            ReaderBackground.WHITE -> Res.string.comic_background_white
            ReaderBackground.SYSTEM -> Res.string.comic_background_system
        },
    )

val TapZoneMode.localizedLabel: String
    @Composable get() = stringResource(
        when (this) {
            TapZoneMode.EDGE -> Res.string.comic_tap_zone_edge
            TapZoneMode.L_SHAPED -> Res.string.comic_tap_zone_l_shaped
            TapZoneMode.KINDLISH -> Res.string.comic_tap_zone_kindlish
            TapZoneMode.DISABLED -> Res.string.comic_tap_zone_disabled
        },
    )

val NovelReadingMode.localizedLabel: String
    @Composable get() = stringResource(
        when (this) {
            NovelReadingMode.SCROLL -> Res.string.novel_reading_mode_scroll
            NovelReadingMode.PAGED -> Res.string.novel_reading_mode_paged
        },
    )

val NovelTheme.localizedLabel: String
    @Composable get() = stringResource(
        when (this) {
            NovelTheme.PAPER -> Res.string.novel_theme_paper
            NovelTheme.SEPIA -> Res.string.novel_theme_sepia
            NovelTheme.DARK -> Res.string.novel_theme_dark
            NovelTheme.AMOLED -> Res.string.novel_theme_amoled
        },
    )
