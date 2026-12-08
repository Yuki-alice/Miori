package com.miori.shared.settings

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.AccentPalette
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.BottomNavLabelMode
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.NovelPreferences
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.layout.WindowBreakpoints
import com.miori.core.ui.layout.rememberBreakpointReached
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppSpacing
import com.miori.shared.resources.Res
import com.miori.shared.resources.settings_about_description
import com.miori.shared.resources.settings_about_title
import com.miori.shared.resources.settings_appearance_description
import com.miori.shared.resources.settings_appearance_title
import com.miori.shared.resources.settings_comic_reader_description
import com.miori.shared.resources.settings_comic_reader_title
import com.miori.shared.resources.settings_library_data_group
import com.miori.shared.resources.settings_novel_reader_description
import com.miori.shared.resources.settings_novel_reader_title
import com.miori.shared.resources.settings_other_group
import com.miori.shared.resources.settings_personalization_group
import com.miori.shared.resources.settings_privacy_description
import com.miori.shared.resources.settings_privacy_title
import com.miori.shared.resources.settings_reading_group
import com.miori.shared.resources.settings_storage_description
import com.miori.shared.resources.settings_storage_title
import com.miori.shared.resources.settings_updates_cache_description
import com.miori.shared.resources.settings_updates_cache_title
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.preference.ArrowPreference

@Composable
fun SettingsScreen(
    appSettings: AppSettings,
    globalPrefs: ReaderPreferences,
    globalNovelPrefs: NovelPreferences = NovelPreferences(),
    downloadCacheSummary: DownloadCacheSummary = DownloadCacheSummary(),
    platformName: String = "Desktop",
    contentPadding: PaddingValues,
    initialCategory: SettingsCategory = SettingsCategory.APPEARANCE,
    onOpenCategory: (SettingsCategory) -> Unit = {},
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
    var selectedCategory by rememberSaveable { mutableStateOf(initialCategory) }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isTwoPane = rememberBreakpointReached(maxWidth, WindowBreakpoints.TwoPane)
        if (isTwoPane) {
            val leftWidth = if (rememberBreakpointReached(maxWidth, WindowBreakpoints.WideSettingsDirectory)) 360.dp else 320.dp
            Row(
                modifier = Modifier
                    .widthIn(max = AppContentWidth.wideSettings)
                    .fillMaxSize(),
            ) {
                SettingsDirectoryPane(
                    contentPadding = contentPadding,
                    twoPane = true,
                    selectedCategory = selectedCategory,
                    onSelectCategory = { selectedCategory = it },
                    onOpenStorage = onOpenStorage,
                    scrollBehavior = null,
                    modifier = Modifier
                        .width(leftWidth)
                        .fillMaxHeight(),
                )
                VerticalDivider()
                Crossfade(
                    targetState = selectedCategory,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    label = "settings-detail-pane",
                ) { activeCategory ->
                    SettingsSubPageScreen(
                        category = activeCategory,
                        appSettings = appSettings,
                        globalPrefs = globalPrefs,
                        globalNovelPrefs = globalNovelPrefs,
                        downloadCacheSummary = downloadCacheSummary,
                        platformName = platformName,
                        contentPadding = contentPadding,
                        showPaneTitle = true,
                        onSelectThemeMode = onSelectThemeMode,
                        onSelectAccentPalette = onSelectAccentPalette,
                        onSelectTopBarBlurStyle = onSelectTopBarBlurStyle,
                        onSelectBottomNavStyle = onSelectBottomNavStyle,
                        onSelectBottomNavLabelMode = onSelectBottomNavLabelMode,
                        onUpdateGlobalPrefs = onUpdateGlobalPrefs,
                        onUpdateGlobalNovelPrefs = onUpdateGlobalNovelPrefs,
                        onUpdateAutoDownload = onUpdateAutoDownload,
                        onToggleIncognito = onToggleIncognito,
                        onToggleShowNsfw = onToggleShowNsfw,
                        onOpenStorage = onOpenStorage,
                        scrollBehavior = scrollBehavior,
                    )
                }
            }
        } else {
            SettingsDirectoryPane(
                contentPadding = contentPadding,
                twoPane = false,
                selectedCategory = null,
                onSelectCategory = onOpenCategory,
                onOpenStorage = onOpenStorage,
                scrollBehavior = scrollBehavior,
                modifier = Modifier
                    .widthIn(max = AppContentWidth.settings)
                    .fillMaxSize(),
            )
        }
    }
}

@Composable
private fun SettingsDirectoryPane(
    contentPadding: PaddingValues,
    twoPane: Boolean,
    selectedCategory: SettingsCategory?,
    onSelectCategory: (SettingsCategory) -> Unit,
    onOpenStorage: (() -> Unit)?,
    scrollBehavior: ScrollBehavior?,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.appVerticalScroll(scrollBehavior),
        overscrollEffect = null,
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + AppSpacing.s,
            bottom = contentPadding.calculateBottomPadding() + AppSpacing.section,
        ),
    ) {
        item(key = "personalization-title") {
            SmallTitle(text = stringResource(Res.string.settings_personalization_group))
        }
        item(key = "personalization-card") {
            SettingsDirectoryGroup(twoPane = twoPane) {
                SettingsDirectoryItem(
                    title = stringResource(Res.string.settings_appearance_title),
                    summary = stringResource(Res.string.settings_appearance_description),
                    twoPane = twoPane,
                    selected = selectedCategory == SettingsCategory.APPEARANCE,
                    onClick = { onSelectCategory(SettingsCategory.APPEARANCE) },
                )
            }
        }

        item(key = "reading-title") {
            SmallTitle(text = stringResource(Res.string.settings_reading_group))
        }
        item(key = "reading-card") {
            SettingsDirectoryGroup(twoPane = twoPane) {
                SettingsDirectoryItem(
                    title = stringResource(Res.string.settings_comic_reader_title),
                    summary = stringResource(Res.string.settings_comic_reader_description),
                    twoPane = twoPane,
                    selected = selectedCategory == SettingsCategory.COMIC_READER,
                    onClick = { onSelectCategory(SettingsCategory.COMIC_READER) },
                )
                SettingsDirectoryItem(
                    title = stringResource(Res.string.settings_novel_reader_title),
                    summary = stringResource(Res.string.settings_novel_reader_description),
                    twoPane = twoPane,
                    selected = selectedCategory == SettingsCategory.NOVEL_READER,
                    onClick = { onSelectCategory(SettingsCategory.NOVEL_READER) },
                )
            }
        }

        item(key = "library-data-title") {
            SmallTitle(text = stringResource(Res.string.settings_library_data_group))
        }
        item(key = "library-data-card") {
            SettingsDirectoryGroup(twoPane = twoPane) {
                SettingsDirectoryItem(
                    title = stringResource(Res.string.settings_updates_cache_title),
                    summary = stringResource(Res.string.settings_updates_cache_description),
                    twoPane = twoPane,
                    selected = selectedCategory == SettingsCategory.UPDATES_CACHE,
                    onClick = { onSelectCategory(SettingsCategory.UPDATES_CACHE) },
                )
                if (onOpenStorage != null) {
                    if (twoPane) {
                        SettingsActionRow(
                            title = stringResource(Res.string.settings_storage_title),
                            summary = stringResource(Res.string.settings_storage_description),
                            onClick = onOpenStorage,
                        )
                    } else {
                        ArrowPreference(
                            title = stringResource(Res.string.settings_storage_title),
                            summary = stringResource(Res.string.settings_storage_description),
                            onClick = onOpenStorage,
                        )
                    }
                }
                SettingsDirectoryItem(
                    title = stringResource(Res.string.settings_privacy_title),
                    summary = stringResource(Res.string.settings_privacy_description),
                    twoPane = twoPane,
                    selected = selectedCategory == SettingsCategory.PRIVACY,
                    onClick = { onSelectCategory(SettingsCategory.PRIVACY) },
                )
            }
        }

        item(key = "other-title") {
            SmallTitle(text = stringResource(Res.string.settings_other_group))
        }
        item(key = "other-card") {
            SettingsDirectoryGroup(twoPane = twoPane) {
                SettingsDirectoryItem(
                    title = stringResource(Res.string.settings_about_title),
                    summary = stringResource(Res.string.settings_about_description),
                    twoPane = twoPane,
                    selected = selectedCategory == SettingsCategory.ABOUT,
                    onClick = { onSelectCategory(SettingsCategory.ABOUT) },
                )
            }
        }
    }
}

@Composable
private fun SettingsDirectoryGroup(
    twoPane: Boolean,
    content: @Composable () -> Unit,
) {
    if (twoPane) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.m)
                .padding(bottom = AppSpacing.s),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xxs),
        ) {
            content()
        }
    } else {
        SettingsCard {
            content()
        }
    }
}

@Composable
private fun SettingsDirectoryItem(
    title: String,
    summary: String,
    twoPane: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    if (twoPane) {
        SettingsSelectableRow(
            title = title,
            summary = summary,
            selected = selected,
            onClick = onClick,
        )
    } else {
        ArrowPreference(
            title = title,
            summary = summary,
            onClick = onClick,
        )
    }
}
