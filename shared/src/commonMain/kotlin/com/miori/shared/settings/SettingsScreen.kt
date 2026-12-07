package com.miori.shared.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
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
import com.miori.core.ui.theme.MiuixSpacing
import top.yukonga.miuix.kmp.basic.ScrollBehavior

@Composable
fun SettingsScreen(
    appSettings: AppSettings,
    globalPrefs: ReaderPreferences,
    globalNovelPrefs: NovelPreferences = NovelPreferences(),
    downloadCacheSummary: DownloadCacheSummary = DownloadCacheSummary(),
    platformName: String = "Desktop",
    contentPadding: PaddingValues,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleIncognito: (Boolean) -> Unit,
    onToggleShowNsfw: (Boolean) -> Unit,
    onUpdateAutoDownload: (enabled: Boolean, wifiOnly: Boolean) -> Unit,
    onUpdateGlobalPrefs: (ReaderPreferences) -> Unit,
    onUpdateGlobalNovelPrefs: (NovelPreferences) -> Unit = {},
    onSelectAccentPalette: (AccentPalette) -> Unit = {},
    onSelectTopBarBlurStyle: (TopBarBlurStyle) -> Unit = {},
    onSelectBottomNavStyle: (BottomNavStyle) -> Unit = {},
    onSelectBottomNavLabelMode: (BottomNavLabelMode) -> Unit = {},
    onOpenStorage: (() -> Unit)? = null,
    scrollBehavior: ScrollBehavior? = null,
) {
    var showAboutDialog by rememberSaveable { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .appVerticalScroll(scrollBehavior),
            overscrollEffect = null,
            contentPadding = PaddingValues(
                start = MiuixSpacing.CardOuterHorizontal,
                end = MiuixSpacing.CardOuterHorizontal,
                top = contentPadding.calculateTopPadding() + 10.dp,
                bottom = contentPadding.calculateBottomPadding() + MiuixSpacing.PageBottomExtra,
            ),
            verticalArrangement = Arrangement.spacedBy(MiuixSpacing.CardOuterBottom),
        ) {
            item(key = "appearance-group") {
                AppearanceSettingsSection(
                    appSettings = appSettings,
                    onSelectThemeMode = onSelectThemeMode,
                    onSelectAccentPalette = onSelectAccentPalette,
                    onSelectTopBarBlurStyle = onSelectTopBarBlurStyle,
                )
            }

            item(key = "navigation-group") {
                NavigationSettingsSection(
                    appSettings = appSettings,
                    onSelectBottomNavStyle = onSelectBottomNavStyle,
                    onSelectBottomNavLabelMode = onSelectBottomNavLabelMode,
                )
            }

            item(key = "comic-reader-defaults") {
                ComicDefaultsSettingsSection(
                    globalPrefs = globalPrefs,
                    onUpdateGlobalPrefs = onUpdateGlobalPrefs,
                )
            }

            item(key = "novel-reader-defaults") {
                NovelDefaultsSettingsSection(
                    globalNovelPrefs = globalNovelPrefs,
                    onUpdateGlobalNovelPrefs = onUpdateGlobalNovelPrefs,
                )
            }

            item(key = "updates-policy-group") {
                UpdatesPolicySettingsSection(
                    appSettings = appSettings,
                    cacheSummary = downloadCacheSummary,
                    onUpdateAutoDownload = onUpdateAutoDownload,
                    onOpenStorage = onOpenStorage,
                )
            }

            item(key = "privacy-group") {
                PrivacySettingsSection(
                    appSettings = appSettings,
                    onToggleIncognito = onToggleIncognito,
                    onToggleShowNsfw = onToggleShowNsfw,
                )
            }

            item(key = "about-group") {
                AboutSettingsSection(
                    platformName = platformName,
                    onOpenAbout = { showAboutDialog = true },
                )
            }
        }

        AboutAppDialog(
            show = showAboutDialog,
            platformName = platformName,
            onDismiss = { showAboutDialog = false },
        )
    }
}
