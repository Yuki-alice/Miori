package com.miori.shared.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.AccentPalette
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.BottomNavLabelMode
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.NovelPreferences
import com.miori.core.database.repository.NovelReadingMode
import com.miori.core.database.repository.NovelTheme
import com.miori.core.database.repository.ReaderBackground
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.database.repository.ReadingMode
import com.miori.core.database.repository.TapZoneMode
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.layout.WindowBreakpoints
import com.miori.core.ui.layout.rememberBreakpointReached
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.ui.theme.MotionTokens
import com.miori.core.ui.theme.localizedLabel
import com.miori.shared.resources.Res
import com.miori.shared.resources.settings_about_data
import com.miori.shared.resources.settings_about_data_summary
import com.miori.shared.resources.settings_about_information
import com.miori.shared.resources.settings_about_platform
import com.miori.shared.resources.settings_about_stack
import com.miori.shared.resources.settings_about_stack_summary
import com.miori.shared.resources.settings_about_tagline
import com.miori.shared.resources.settings_about_title
import com.miori.shared.resources.settings_adult_content
import com.miori.shared.resources.settings_adult_content_description
import com.miori.shared.resources.settings_amoled_description
import com.miori.shared.resources.settings_amoled_mode
import com.miori.shared.resources.settings_appearance_title
import com.miori.shared.resources.settings_auto_cache
import com.miori.shared.resources.settings_auto_cache_description
import com.miori.shared.resources.settings_auto_cache_group
import com.miori.shared.resources.settings_cache_enable_auto_first
import com.miori.shared.resources.settings_cache_mobile_paused
import com.miori.shared.resources.settings_cache_wifi_only
import com.miori.shared.resources.settings_cached_chapters_summary
import com.miori.shared.resources.settings_comic_background
import com.miori.shared.resources.settings_comic_crop
import com.miori.shared.resources.settings_comic_crop_summary
import com.miori.shared.resources.settings_comic_default_mode
import com.miori.shared.resources.settings_comic_double_page
import com.miori.shared.resources.settings_comic_double_page_summary
import com.miori.shared.resources.settings_comic_reader_title
import com.miori.shared.resources.settings_comic_tap_zones
import com.miori.shared.resources.settings_content_rating_group
import com.miori.shared.resources.settings_floating_icons_only
import com.miori.shared.resources.settings_follow_system
import com.miori.shared.resources.settings_incognito
import com.miori.shared.resources.settings_incognito_description
import com.miori.shared.resources.settings_navigation_group
import com.miori.shared.resources.settings_navigation_labels
import com.miori.shared.resources.settings_navigation_labels_summary
import com.miori.shared.resources.settings_navigation_style
import com.miori.shared.resources.settings_navigation_style_summary
import com.miori.shared.resources.settings_novel_default_mode
import com.miori.shared.resources.settings_novel_font_size
import com.miori.shared.resources.settings_novel_font_size_summary
import com.miori.shared.resources.settings_novel_indent
import com.miori.shared.resources.settings_novel_indent_summary
import com.miori.shared.resources.settings_novel_reader_title
import com.miori.shared.resources.settings_novel_reading_theme_group
import com.miori.shared.resources.settings_novel_theme
import com.miori.shared.resources.settings_novel_typography_group
import com.miori.shared.resources.settings_picture_layout_group
import com.miori.shared.resources.settings_privacy_title
import com.miori.shared.resources.settings_reading_mode_group
import com.miori.shared.resources.settings_reading_privacy_group
import com.miori.shared.resources.settings_space_management_group
import com.miori.shared.resources.settings_storage_management_summary
import com.miori.shared.resources.settings_storage_title
import com.miori.shared.resources.settings_top_bar_blur
import com.miori.shared.resources.settings_top_bar_blur_summary
import com.miori.shared.resources.settings_updates_cache_title
import com.miori.shared.resources.settings_visual_style_group
import com.miori.shared.updates.formatBytes
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

@Serializable
enum class SettingsCategory {
    APPEARANCE,
    COMIC_READER,
    NOVEL_READER,
    UPDATES_CACHE,
    PRIVACY,
    ABOUT,
}

val SettingsCategory.localizedTitle: String
    @Composable get() = stringResource(
        when (this) {
            SettingsCategory.APPEARANCE -> Res.string.settings_appearance_title
            SettingsCategory.COMIC_READER -> Res.string.settings_comic_reader_title
            SettingsCategory.NOVEL_READER -> Res.string.settings_novel_reader_title
            SettingsCategory.UPDATES_CACHE -> Res.string.settings_updates_cache_title
            SettingsCategory.PRIVACY -> Res.string.settings_privacy_title
            SettingsCategory.ABOUT -> Res.string.settings_about_title
        },
    )

@Composable
fun SettingsSubPageScreen(
    category: SettingsCategory,
    appSettings: AppSettings,
    globalPrefs: ReaderPreferences,
    globalNovelPrefs: NovelPreferences = NovelPreferences(),
    downloadCacheSummary: DownloadCacheSummary = DownloadCacheSummary(),
    platformName: String = "Desktop",
    contentPadding: PaddingValues,
    showPaneTitle: Boolean = false,
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onSelectAccentPalette: (AccentPalette) -> Unit = {},
    onSelectTopBarBlurStyle: (TopBarBlurStyle) -> Unit = {},
    onSelectBottomNavStyle: (BottomNavStyle) -> Unit = {},
    onSelectBottomNavLabelMode: (BottomNavLabelMode) -> Unit = {},
    onUpdateGlobalPrefs: (ReaderPreferences) -> Unit = {},
    onUpdateGlobalNovelPrefs: (NovelPreferences) -> Unit = {},
    onUpdateAutoDownload: (enabled: Boolean, wifiOnly: Boolean) -> Unit = { _, _ -> },
    onToggleIncognito: (Boolean) -> Unit = {},
    onToggleShowNsfw: (Boolean) -> Unit = {},
    onOpenStorage: (() -> Unit)? = null,
    scrollBehavior: ScrollBehavior? = null,
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val wide = rememberBreakpointReached(maxWidth, WindowBreakpoints.MediumTier)
        val paneTitle = if (showPaneTitle) category.localizedTitle else null
        val listModifier = Modifier
            .widthIn(max = AppContentWidth.settings)
            .fillMaxSize()
            .appVerticalScroll(scrollBehavior)
        val listContentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + AppSpacing.s,
            bottom = contentPadding.calculateBottomPadding() + AppSpacing.section,
        )

        when (category) {
            SettingsCategory.APPEARANCE -> {
                AppearanceSettingsPage(
                    appSettings = appSettings,
                    wide = wide,
                    paneTitle = paneTitle,
                    modifier = listModifier,
                    contentPadding = listContentPadding,
                    onSelectThemeMode = onSelectThemeMode,
                    onSelectAccentPalette = onSelectAccentPalette,
                    onSelectTopBarBlurStyle = onSelectTopBarBlurStyle,
                    onSelectBottomNavStyle = onSelectBottomNavStyle,
                    onSelectBottomNavLabelMode = onSelectBottomNavLabelMode,
                )
            }

            SettingsCategory.COMIC_READER -> {
                ComicReaderSettingsPage(
                    globalPrefs = globalPrefs,
                    paneTitle = paneTitle,
                    modifier = listModifier,
                    contentPadding = listContentPadding,
                    onUpdateGlobalPrefs = onUpdateGlobalPrefs,
                )
            }

            SettingsCategory.NOVEL_READER -> {
                NovelReaderSettingsPage(
                    globalNovelPrefs = globalNovelPrefs,
                    paneTitle = paneTitle,
                    modifier = listModifier,
                    contentPadding = listContentPadding,
                    onUpdateGlobalNovelPrefs = onUpdateGlobalNovelPrefs,
                )
            }

            SettingsCategory.UPDATES_CACHE -> {
                UpdatesCacheSettingsPage(
                    appSettings = appSettings,
                    cacheSummary = downloadCacheSummary,
                    paneTitle = paneTitle,
                    modifier = listModifier,
                    contentPadding = listContentPadding,
                    onUpdateAutoDownload = onUpdateAutoDownload,
                    onOpenStorage = onOpenStorage,
                )
            }

            SettingsCategory.PRIVACY -> {
                PrivacySettingsPage(
                    appSettings = appSettings,
                    paneTitle = paneTitle,
                    modifier = listModifier,
                    contentPadding = listContentPadding,
                    onToggleIncognito = onToggleIncognito,
                    onToggleShowNsfw = onToggleShowNsfw,
                )
            }

            SettingsCategory.ABOUT -> {
                AboutSettingsPage(
                    platformName = platformName,
                    paneTitle = paneTitle,
                    modifier = listModifier,
                    contentPadding = listContentPadding,
                )
            }
        }
    }
}

private fun LazyListScope.detailPaneHeader(paneTitle: String?) {
    if (paneTitle != null) {
        item(key = "detail-pane-header") {
            Text(
                text = paneTitle,
                style = MiuixTheme.textStyles.title3,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = AppSpacing.l, vertical = AppSpacing.s),
            )
        }
    }
}

@Composable
private fun AppearanceSettingsPage(
    appSettings: AppSettings,
    wide: Boolean,
    paneTitle: String?,
    modifier: Modifier,
    contentPadding: PaddingValues,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectAccentPalette: (AccentPalette) -> Unit,
    onSelectTopBarBlurStyle: (TopBarBlurStyle) -> Unit,
    onSelectBottomNavStyle: (BottomNavStyle) -> Unit,
    onSelectBottomNavLabelMode: (BottomNavLabelMode) -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val darkVisible = appSettings.themeMode == AppThemeMode.DARK ||
        appSettings.themeMode == AppThemeMode.AMOLED_DARK ||
        (appSettings.themeMode == AppThemeMode.SYSTEM && systemDark)
    val navLabelSupported = appSettings.bottomNavStyle != BottomNavStyle.FLOATING_MIUIX

    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        overscrollEffect = null,
    ) {
        detailPaneHeader(paneTitle)
        item(key = "theme-selector") {
            ThemeModeSelector(
                themeMode = appSettings.themeMode,
                systemDark = systemDark,
                wide = wide,
                onThemeModeChange = onSelectThemeMode,
                modifier = Modifier.padding(horizontal = AppSpacing.m, vertical = AppSpacing.m),
            )
        }
        item(key = "theme-follow-system") {
            SettingsCard {
                SwitchPreference(
                    title = stringResource(Res.string.settings_follow_system),
                    checked = appSettings.themeMode == AppThemeMode.SYSTEM,
                    onCheckedChange = { checked ->
                        onSelectThemeMode(themeModeFollowingSystem(checked, systemDark))
                    },
                )
                AnimatedVisibility(
                    visible = darkVisible,
                    enter = fadeIn(MotionTokens.tween()) + expandVertically(MotionTokens.tween(MotionTokens.durationLong)),
                    exit = fadeOut(MotionTokens.tween(MotionTokens.durationShort)) + shrinkVertically(MotionTokens.tween()),
                ) {
                    SwitchPreference(
                        title = stringResource(Res.string.settings_amoled_mode),
                        summary = stringResource(Res.string.settings_amoled_description),
                        checked = appSettings.themeMode == AppThemeMode.AMOLED_DARK,
                        onCheckedChange = { checked ->
                            onSelectThemeMode(if (checked) AppThemeMode.AMOLED_DARK else AppThemeMode.DARK)
                        },
                    )
                }
            }
        }
        item(key = "appearance-title") {
            SmallTitle(text = stringResource(Res.string.settings_visual_style_group))
        }
        item(key = "appearance-card") {
            SettingsCard {
                AccentPalettePreferenceRow(
                    selected = appSettings.accentPalette,
                    onSelect = onSelectAccentPalette,
                )
                OverlayDropdownPreference(
                    items = TopBarBlurStyle.entries.map { it.localizedLabel },
                    selectedIndex = TopBarBlurStyle.entries.indexOf(appSettings.topBarBlurStyle).coerceAtLeast(0),
                    title = stringResource(Res.string.settings_top_bar_blur),
                    summary = stringResource(Res.string.settings_top_bar_blur_summary),
                    onSelectedIndexChange = { idx ->
                        TopBarBlurStyle.entries.getOrNull(idx)?.let(onSelectTopBarBlurStyle)
                    },
                )
            }
        }
        item(key = "navigation-title") {
            SmallTitle(text = stringResource(Res.string.settings_navigation_group))
        }
        item(key = "navigation-card") {
            SettingsCard {
                OverlayDropdownPreference(
                    items = BottomNavStyle.entries.map { it.localizedLabel },
                    selectedIndex = BottomNavStyle.entries.indexOf(appSettings.bottomNavStyle).coerceAtLeast(0),
                    title = stringResource(Res.string.settings_navigation_style),
                    summary = stringResource(Res.string.settings_navigation_style_summary),
                    onSelectedIndexChange = { idx ->
                        BottomNavStyle.entries.getOrNull(idx)?.let(onSelectBottomNavStyle)
                    },
                )
                OverlayDropdownPreference(
                    items = BottomNavLabelMode.entries.map { it.localizedLabel },
                    selectedIndex = BottomNavLabelMode.entries.indexOf(appSettings.bottomNavLabelMode).coerceAtLeast(0),
                    title = stringResource(Res.string.settings_navigation_labels),
                    summary = if (navLabelSupported) {
                        stringResource(Res.string.settings_navigation_labels_summary)
                    } else {
                        stringResource(Res.string.settings_floating_icons_only)
                    },
                    enabled = navLabelSupported,
                    onSelectedIndexChange = { idx ->
                        BottomNavLabelMode.entries.getOrNull(idx)?.let(onSelectBottomNavLabelMode)
                    },
                )
            }
        }
    }
}

@Composable
private fun ComicReaderSettingsPage(
    globalPrefs: ReaderPreferences,
    paneTitle: String?,
    modifier: Modifier,
    contentPadding: PaddingValues,
    onUpdateGlobalPrefs: (ReaderPreferences) -> Unit,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        overscrollEffect = null,
    ) {
        detailPaneHeader(paneTitle)
        item(key = "comic-mode-title") {
            SmallTitle(text = stringResource(Res.string.settings_reading_mode_group))
        }
        item(key = "comic-mode-card") {
            SettingsCard {
                OverlayDropdownPreference(
                    items = ReadingMode.entries.map { it.localizedLabel },
                    selectedIndex = ReadingMode.entries.indexOf(globalPrefs.readingMode).coerceAtLeast(0),
                    title = stringResource(Res.string.settings_comic_default_mode),
                    onSelectedIndexChange = { idx ->
                        ReadingMode.entries.getOrNull(idx)?.let {
                            onUpdateGlobalPrefs(globalPrefs.copy(readingMode = it))
                        }
                    },
                )
                OverlayDropdownPreference(
                    items = ReaderBackground.entries.map { it.localizedLabel },
                    selectedIndex = ReaderBackground.entries.indexOf(globalPrefs.background).coerceAtLeast(0),
                    title = stringResource(Res.string.settings_comic_background),
                    onSelectedIndexChange = { idx ->
                        ReaderBackground.entries.getOrNull(idx)?.let {
                            onUpdateGlobalPrefs(globalPrefs.copy(background = it))
                        }
                    },
                )
                OverlayDropdownPreference(
                    items = TapZoneMode.entries.map { it.localizedLabel },
                    selectedIndex = TapZoneMode.entries.indexOf(globalPrefs.tapZoneMode).coerceAtLeast(0),
                    title = stringResource(Res.string.settings_comic_tap_zones),
                    onSelectedIndexChange = { idx ->
                        TapZoneMode.entries.getOrNull(idx)?.let {
                            onUpdateGlobalPrefs(globalPrefs.copy(tapZoneMode = it))
                        }
                    },
                )
            }
        }
        item(key = "comic-display-title") {
            SmallTitle(text = stringResource(Res.string.settings_picture_layout_group))
        }
        item(key = "comic-display-card") {
            SettingsCard {
                SwitchPreference(
                    checked = globalPrefs.doublePageMode,
                    onCheckedChange = { onUpdateGlobalPrefs(globalPrefs.copy(doublePageMode = it)) },
                    title = stringResource(Res.string.settings_comic_double_page),
                    summary = stringResource(Res.string.settings_comic_double_page_summary),
                )
                SwitchPreference(
                    checked = globalPrefs.autoCropBorders,
                    onCheckedChange = { onUpdateGlobalPrefs(globalPrefs.copy(autoCropBorders = it)) },
                    title = stringResource(Res.string.settings_comic_crop),
                    summary = stringResource(Res.string.settings_comic_crop_summary),
                )
            }
        }
    }
}

@Composable
private fun NovelReaderSettingsPage(
    globalNovelPrefs: NovelPreferences,
    paneTitle: String?,
    modifier: Modifier,
    contentPadding: PaddingValues,
    onUpdateGlobalNovelPrefs: (NovelPreferences) -> Unit,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        overscrollEffect = null,
    ) {
        detailPaneHeader(paneTitle)
        item(key = "novel-mode-title") {
            SmallTitle(text = stringResource(Res.string.settings_novel_reading_theme_group))
        }
        item(key = "novel-mode-card") {
            SettingsCard {
                OverlayDropdownPreference(
                    items = NovelReadingMode.entries.map { it.localizedLabel },
                    selectedIndex = NovelReadingMode.entries.indexOf(globalNovelPrefs.readingMode).coerceAtLeast(0),
                    title = stringResource(Res.string.settings_novel_default_mode),
                    onSelectedIndexChange = { idx ->
                        NovelReadingMode.entries.getOrNull(idx)?.let {
                            onUpdateGlobalNovelPrefs(globalNovelPrefs.copy(readingMode = it))
                        }
                    },
                )
                OverlayDropdownPreference(
                    items = NovelTheme.entries.map { it.localizedLabel },
                    selectedIndex = NovelTheme.entries.indexOf(globalNovelPrefs.theme).coerceAtLeast(0),
                    title = stringResource(Res.string.settings_novel_theme),
                    onSelectedIndexChange = { idx ->
                        NovelTheme.entries.getOrNull(idx)?.let {
                            onUpdateGlobalNovelPrefs(globalNovelPrefs.copy(theme = it))
                        }
                    },
                )
            }
        }
        item(key = "novel-typography-title") {
            SmallTitle(text = stringResource(Res.string.settings_novel_typography_group))
        }
        item(key = "novel-typography-card") {
            SettingsCard {
                SliderPreference(
                    value = globalNovelPrefs.fontSizeSp.toFloat(),
                    onValueChange = { raw ->
                        onUpdateGlobalNovelPrefs(
                            globalNovelPrefs.copy(fontSizeSp = raw.roundToInt().coerceIn(12, 32)),
                        )
                    },
                    title = stringResource(Res.string.settings_novel_font_size),
                    summary = stringResource(Res.string.settings_novel_font_size_summary),
                    valueText = "${globalNovelPrefs.fontSizeSp} sp",
                    valueRange = 12f..32f,
                    steps = 19,
                )
                SwitchPreference(
                    checked = globalNovelPrefs.firstLineIndent,
                    onCheckedChange = {
                        onUpdateGlobalNovelPrefs(globalNovelPrefs.copy(firstLineIndent = it))
                    },
                    title = stringResource(Res.string.settings_novel_indent),
                    summary = stringResource(Res.string.settings_novel_indent_summary),
                )
            }
        }
    }
}

@Composable
private fun UpdatesCacheSettingsPage(
    appSettings: AppSettings,
    cacheSummary: DownloadCacheSummary,
    paneTitle: String?,
    modifier: Modifier,
    contentPadding: PaddingValues,
    onUpdateAutoDownload: (enabled: Boolean, wifiOnly: Boolean) -> Unit,
    onOpenStorage: (() -> Unit)?,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        overscrollEffect = null,
    ) {
        detailPaneHeader(paneTitle)
        item(key = "updates-title") {
            SmallTitle(text = stringResource(Res.string.settings_auto_cache_group))
        }
        item(key = "updates-card") {
            SettingsCard {
                SwitchPreference(
                    checked = appSettings.autoDownloadOnUpdate,
                    onCheckedChange = { enabled ->
                        onUpdateAutoDownload(enabled, appSettings.autoDownloadWifiOnly)
                    },
                    title = stringResource(Res.string.settings_auto_cache),
                    summary = stringResource(Res.string.settings_auto_cache_description),
                )
                SwitchPreference(
                    checked = appSettings.autoDownloadWifiOnly,
                    onCheckedChange = { wifiOnly ->
                        onUpdateAutoDownload(appSettings.autoDownloadOnUpdate, wifiOnly)
                    },
                    enabled = appSettings.autoDownloadOnUpdate,
                    title = stringResource(Res.string.settings_cache_wifi_only),
                    summary = if (appSettings.autoDownloadOnUpdate) {
                        stringResource(Res.string.settings_cache_mobile_paused)
                    } else {
                        stringResource(Res.string.settings_cache_enable_auto_first)
                    },
                )
            }
        }
        if (onOpenStorage != null) {
            item(key = "storage-title") {
                SmallTitle(text = stringResource(Res.string.settings_space_management_group))
            }
            item(key = "storage-card") {
                SettingsCard {
                    ArrowPreference(
                        title = stringResource(Res.string.settings_storage_title),
                        summary = if (cacheSummary.completedChapters > 0) {
                            stringResource(Res.string.settings_cached_chapters_summary, cacheSummary.completedChapters, formatBytes(cacheSummary.totalSizeBytes))
                        } else {
                            stringResource(Res.string.settings_storage_management_summary)
                        },
                        onClick = onOpenStorage,
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivacySettingsPage(
    appSettings: AppSettings,
    paneTitle: String?,
    modifier: Modifier,
    contentPadding: PaddingValues,
    onToggleIncognito: (Boolean) -> Unit,
    onToggleShowNsfw: (Boolean) -> Unit,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        overscrollEffect = null,
    ) {
        detailPaneHeader(paneTitle)
        item(key = "privacy-title") {
            SmallTitle(text = stringResource(Res.string.settings_reading_privacy_group))
        }
        item(key = "privacy-card") {
            SettingsCard {
                SwitchPreference(
                    checked = appSettings.incognitoMode,
                    onCheckedChange = onToggleIncognito,
                    title = stringResource(Res.string.settings_incognito),
                    summary = stringResource(Res.string.settings_incognito_description),
                )
            }
        }
        item(key = "content-rating-title") {
            SmallTitle(text = stringResource(Res.string.settings_content_rating_group))
        }
        item(key = "content-rating-card") {
            SettingsCard {
                SwitchPreference(
                    checked = appSettings.showNsfw,
                    onCheckedChange = onToggleShowNsfw,
                    title = stringResource(Res.string.settings_adult_content),
                    summary = stringResource(Res.string.settings_adult_content_description),
                )
            }
        }
    }
}

@Composable
private fun AboutSettingsPage(
    platformName: String,
    paneTitle: String?,
    modifier: Modifier,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        overscrollEffect = null,
    ) {
        detailPaneHeader(paneTitle)
        item(key = "about-hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.xxl, vertical = AppSpacing.section),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .squircleClip(AppRadius.panel)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF406EFF), Color(0xFF55B9FA)),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.BookSelected,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(AppSize.smallControl),
                    )
                }
                Spacer(modifier = Modifier.height(AppSpacing.inset))
                Text(
                    text = "Miori",
                    style = MiuixTheme.textStyles.title1,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(AppSpacing.xs))
                Text(
                    text = stringResource(Res.string.settings_about_tagline),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                )
            }
        }
        item(key = "about-info-title") {
            SmallTitle(text = stringResource(Res.string.settings_about_information))
        }
        item(key = "about-info-card") {
            SettingsCard {
                BasicComponent(
                    title = stringResource(Res.string.settings_about_platform),
                    summary = platformName,
                )
                BasicComponent(
                    title = stringResource(Res.string.settings_about_stack),
                    summary = stringResource(Res.string.settings_about_stack_summary),
                )
                BasicComponent(
                    title = stringResource(Res.string.settings_about_data),
                    summary = stringResource(Res.string.settings_about_data_summary),
                )
            }
        }
    }
}
