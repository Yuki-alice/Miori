package com.miori.shared.settings

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import com.miori.core.database.repository.AccentPalette
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.BottomNavLabelMode
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.NovelPreferences
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.layout.WindowBreakpoints
import com.miori.core.ui.layout.rememberBreakpointReached
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.ui.theme.AppTheme
import com.miori.shared.FullScreenSubPage
import com.miori.shared.resources.Res
import com.miori.shared.resources.settings_directory_title
import com.miori.shared.resources.shell_back
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SettingsScreen(
    appSettings: AppSettings,
    globalPrefs: ReaderPreferences,
    globalNovelPrefs: NovelPreferences = NovelPreferences(),
    downloadCacheSummary: DownloadCacheSummary = DownloadCacheSummary(),
    contentPadding: PaddingValues = PaddingValues(),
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
    onOpenLicenses: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    useCompactBar: Boolean = false,
) {
    var selectedCategory by rememberSaveable { mutableStateOf(initialCategory) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isTwoPane = rememberBreakpointReached(maxWidth, WindowBreakpoints.TwoPane)
        val directoryTitle = stringResource(Res.string.settings_directory_title)
        if (isTwoPane) {
            val detailGutter = if (rememberBreakpointReached(maxWidth, WindowBreakpoints.WideSettingsDirectory)) {
                AppSpacing.xxxl + AppSpacing.roomy
            } else {
                AppSpacing.section
            }
            // Keep a single full-width overlay host for both panes. The preference's
            // dropdown is drawn by Scaffold; putting the host inside the right column
            // would place its window-relative anchor in the wrong coordinate space.
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets(0),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
                ) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    ) {
                        SettingsPaneTopBar(
                            title = directoryTitle,
                            testTag = "settings-directory-header",
                            onBack = onBack,
                        )
                        SettingsDirectoryPane(
                            contentPadding = contentPadding,
                            twoPane = true,
                            selectedCategory = selectedCategory,
                            onSelectCategory = { selectedCategory = it },
                            scrollBehavior = null,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    VerticalDivider(color = AppTheme.semantic.dividerSubtle)
                    val detailTitle = selectedCategory.localizedTitle
                    val isAbout = selectedCategory == SettingsCategory.ABOUT
                    Column(
                        modifier = Modifier.weight(2f).fillMaxHeight().then(
                            if (isAbout) {
                                Modifier
                                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                                    .semantics { paneTitle = detailTitle }
                            } else {
                                Modifier
                            },
                        ),
                    ) {
                        if (!isAbout) {
                            SettingsPaneTopBar(
                                title = detailTitle,
                                testTag = "settings-detail-header",
                            )
                        }
                        Crossfade(
                            targetState = selectedCategory,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            label = "settings-detail-pane",
                        ) { activeCategory ->
                            SettingsSubPageScreen(
                                category = activeCategory,
                                appSettings = appSettings,
                                globalPrefs = globalPrefs,
                                globalNovelPrefs = globalNovelPrefs,
                                downloadCacheSummary = downloadCacheSummary,
                                contentPadding = contentPadding,
                                tabletDetailGutter = detailGutter,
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
                                onOpenLicenses = onOpenLicenses,
                            )
                        }
                    }
                }
            }
        } else {
            val directory: @Composable (PaddingValues, ScrollBehavior?) -> Unit = { padding, behavior ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    SettingsDirectoryPane(
                        contentPadding = padding,
                        twoPane = false,
                        selectedCategory = null,
                        onSelectCategory = onOpenCategory,
                        scrollBehavior = behavior,
                        modifier = Modifier.widthIn(max = AppContentWidth.settings).fillMaxSize(),
                    )
                }
            }
            if (onBack == null) {
                directory(contentPadding, scrollBehavior)
            } else {
                val behavior = MiuixScrollBehavior(rememberTopAppBarState())
                FullScreenSubPage(
                    title = directoryTitle,
                    useCompactBar = useCompactBar,
                    blurStyle = appSettings.topBarBlurStyle,
                    onBack = onBack,
                    scrollBehavior = behavior,
                ) { pagePadding, backdrop ->
                    Box(
                        Modifier
                            .fillMaxSize()
                            .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                            .background(MiuixTheme.colorScheme.surface),
                    ) {
                        directory(pagePadding, behavior)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsPaneTopBar(
    title: String,
    testTag: String,
    onBack: (() -> Unit)? = null,
) {
    SmallTopAppBar(
        title = title,
        modifier = Modifier
            .testTag(testTag)
            .semantics { heading() }
            .padding(vertical = AppSpacing.inset),
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(imageVector = AppIcons.Back, contentDescription = stringResource(Res.string.shell_back))
                }
            }
        },
    )
}

// Group by what the user is doing, not by the settings' original storage keys.
private val settingsDirectoryGroups = listOf(
    listOf(SettingsCategory.APPEARANCE, SettingsCategory.COMIC_READER, SettingsCategory.NOVEL_READER),
    listOf(SettingsCategory.UPDATES_CACHE, SettingsCategory.PRIVACY),
    listOf(SettingsCategory.ABOUT),
)

@Composable
private fun SettingsDirectoryPane(
    contentPadding: PaddingValues,
    twoPane: Boolean,
    selectedCategory: SettingsCategory?,
    onSelectCategory: (SettingsCategory) -> Unit,
    scrollBehavior: ScrollBehavior?,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .appVerticalScroll(scrollBehavior)
            .then(if (twoPane) Modifier.selectableGroup() else Modifier),
        overscrollEffect = null,
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + if (twoPane) AppSpacing.none else AppSpacing.s,
            bottom = contentPadding.calculateBottomPadding() + AppSpacing.section,
        ),
    ) {
        settingsDirectoryGroups.forEach { group ->
            item(key = group.first().name) {
                SettingsDirectoryGroup(twoPane = twoPane, group = group.first()) {
                    group.forEach { category ->
                        SettingsDirectoryItem(
                            category = category,
                            twoPane = twoPane,
                            selected = selectedCategory == category,
                            onClick = { onSelectCategory(category) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsDirectoryGroup(
    twoPane: Boolean,
    group: SettingsCategory,
    content: @Composable () -> Unit,
) {
    if (twoPane) {
        Card(
            modifier = Modifier.fillMaxWidth()
                .padding(horizontal = AppSpacing.roomy)
                .padding(bottom = AppSpacing.m)
                .testTag("settings-directory-group-${group.name}"),
            content = { content() },
        )
    } else {
        SettingsCard {
            content()
        }
    }
}

@Composable
private fun SettingsDirectoryItem(
    category: SettingsCategory,
    twoPane: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    if (twoPane) {
        SettingsDirectoryRow(
            category = category,
            selected = selected,
            onClick = onClick,
        )
    } else {
        ArrowPreference(
            title = category.localizedTitle,
            onClick = onClick,
        )
    }
}
