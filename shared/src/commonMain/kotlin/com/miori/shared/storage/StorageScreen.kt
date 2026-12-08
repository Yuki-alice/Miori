package com.miori.shared.storage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.LocalRootRecord
import com.miori.core.ui.components.AppDialogActionRow
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppFilterChip
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.AppModalDialog
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.layout.ResponsiveGridMatrix
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppSpacing
import com.miori.shared.library.LibraryAction
import com.miori.shared.resources.Res
import com.miori.shared.resources.library_cancel
import com.miori.shared.resources.library_import_confirm
import com.miori.shared.resources.library_import_manual
import com.miori.shared.resources.library_path_example
import com.miori.shared.resources.library_path_summary
import com.miori.shared.resources.storage_auto_delete
import com.miori.shared.resources.storage_auto_delete_summary
import com.miori.shared.resources.storage_cache_count
import com.miori.shared.resources.storage_cache_size
import com.miori.shared.resources.storage_clear
import com.miori.shared.resources.storage_comic_directory
import com.miori.shared.resources.storage_empty
import com.miori.shared.resources.storage_empty_summary
import com.miori.shared.resources.storage_limit
import com.miori.shared.resources.storage_manual_path
import com.miori.shared.resources.storage_novel_file
import com.miori.shared.resources.storage_remove
import com.miori.shared.resources.storage_root_count
import com.miori.shared.resources.storage_unlimited
import com.miori.shared.updates.formatBytes
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberDirectoryPickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.path
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StorageScreen(
    appSettings: AppSettings,
    roots: List<LocalRootRecord>,
    cacheSummary: DownloadCacheSummary,
    contentPadding: PaddingValues,
    onLibraryAction: (LibraryAction) -> Unit,
    onToggleAutoDeleteReadCache: (Boolean) -> Unit,
    onSelectCacheLimitMb: (Int) -> Unit,
    onClearCache: () -> Unit,
    scrollBehavior: ScrollBehavior? = null,
) {
    var showPathModal by remember { mutableStateOf(false) }
    var pathDraft by remember { mutableStateOf("") }

    val directoryLauncher = rememberDirectoryPickerLauncher { directory ->
        if (directory != null) {
            onLibraryAction(LibraryAction.AddAndScanRoot(directory.path, directory.name))
        }
    }
    val novelFileLauncher = rememberFilePickerLauncher(
        type = FileKitType.File(extensions = listOf("epub", "txt")),
    ) { file ->
        if (file != null) {
            onLibraryAction(LibraryAction.ImportLocalNovel(file.path, file.name))
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val listColumns = ResponsiveGridMatrix.rememberListColumns(maxWidth)

        LazyVerticalGrid(
            columns = GridCells.Fixed(listColumns),
            modifier = Modifier
                .widthIn(max = AppContentWidth.list)
                .fillMaxSize()
                .appVerticalScroll(scrollBehavior),
            overscrollEffect = null,
            contentPadding = PaddingValues(
                start = AppSpacing.l,
                end = AppSpacing.l,
                top = contentPadding.calculateTopPadding() + AppSpacing.tight,
                bottom = contentPadding.calculateBottomPadding() + AppSpacing.xxl,
            ),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.m),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.m),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "cache-card") {
                Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(AppSpacing.l)) {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.tight)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(Res.string.storage_cache_size, formatBytes(cacheSummary.totalSizeBytes)),
                                    style = MiuixTheme.textStyles.headline2,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = stringResource(Res.string.storage_cache_count, cacheSummary.completedChapters),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            TextButton(
                                text = stringResource(Res.string.storage_clear),
                                enabled = cacheSummary.completedChapters > 0 || cacheSummary.totalSizeBytes > 0L,
                                onClick = onClearCache,
                            )
                        }

                        Text(
                            text = stringResource(Res.string.storage_limit),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
                        ) {
                            listOf(512 to "512 MB", 1024 to "1 GB", 2048 to "2 GB", 5120 to "5 GB", 0 to stringResource(Res.string.storage_unlimited)).forEach { (mb, label) ->
                                AppFilterChip(
                                    label = label,
                                    selected = appSettings.cacheLimitMb == mb,
                                    onClick = { onSelectCacheLimitMb(mb) },
                                )
                            }
                        }
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }, key = "cache-switch") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    SwitchPreference(
                        checked = appSettings.autoDeleteReadCache,
                        onCheckedChange = onToggleAutoDeleteReadCache,
                        title = stringResource(Res.string.storage_auto_delete),
                        summary = stringResource(Res.string.storage_auto_delete_summary),
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }, key = "roots-header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SmallTitle(text = stringResource(Res.string.storage_root_count, roots.size))
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.compact)) {
                        TextButton(text = stringResource(Res.string.storage_comic_directory), onClick = { directoryLauncher.launch() })
                        TextButton(text = stringResource(Res.string.storage_novel_file), onClick = { novelFileLauncher.launch() })
                        TextButton(
                            text = stringResource(Res.string.storage_manual_path),
                            onClick = {
                                pathDraft = ""
                                showPathModal = true
                            },
                        )
                    }
                }
            }

            if (roots.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "roots-empty") {
                    AppEmptyState(
                        title = stringResource(Res.string.storage_empty),
                        description = stringResource(Res.string.storage_empty_summary),
                        icon = AppIcons.Storage,
                    )
                }
            } else {
                items(items = roots, key = { it.id }) { root ->
                    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(AppSpacing.inset)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.xxs),
                            ) {
                                Text(
                                    text = root.displayName,
                                    style = MiuixTheme.textStyles.body1,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = root.uri,
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            TextButton(
                                text = stringResource(Res.string.storage_remove),
                                onClick = { onLibraryAction(LibraryAction.DeleteRoot(root.id)) },
                            )
                        }
                    }
                }
            }
        }
    }

    AppModalDialog(
        show = showPathModal,
        title = stringResource(Res.string.library_import_manual),
        summary = stringResource(Res.string.library_path_summary),
        onDismissRequest = { showPathModal = false },
        onDismissFinished = { pathDraft = "" },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.m)) {
            TextField(
                value = pathDraft,
                onValueChange = { pathDraft = it },
                label = stringResource(Res.string.library_path_example),
                modifier = Modifier.fillMaxWidth(),
            )
            AppDialogActionRow(
                cancelText = stringResource(Res.string.library_cancel),
                confirmText = stringResource(Res.string.library_import_confirm),
                onCancel = { showPathModal = false },
                onConfirm = {
                    val path = pathDraft.trim()
                    if (path.isNotEmpty()) {
                        val lower = path.lowercase()
                        val name = path.trimEnd('/', '\\').substringAfterLast('/').substringAfterLast('\\')
                            .ifBlank { path }
                        if (lower.endsWith(".epub") || lower.endsWith(".txt")) {
                            onLibraryAction(LibraryAction.ImportLocalNovel(path, name))
                        } else {
                            onLibraryAction(LibraryAction.AddAndScanRoot(path, name))
                        }
                        showPathModal = false
                    }
                },
                confirmEnabled = pathDraft.isNotBlank(),
            )
        }
    }
}
