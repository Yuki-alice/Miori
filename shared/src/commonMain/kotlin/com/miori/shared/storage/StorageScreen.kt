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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.LocalRootRecord
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.layout.ResponsiveGridMatrix
import com.miori.shared.library.LibraryAction
import com.miori.shared.updates.formatBytes
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberDirectoryPickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.path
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
        val listColumns = ResponsiveGridMatrix.calculateListColumns(maxWidth.value)

        LazyVerticalGrid(
            columns = GridCells.Fixed(listColumns),
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxSize()
                .appVerticalScroll(scrollBehavior),
            overscrollEffect = null,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 10.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "cache-card") {
                Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "离线缓存占用 ${formatBytes(cacheSummary.totalSizeBytes)}",
                                    style = MiuixTheme.textStyles.headline2,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "共缓存 ${cacheSummary.completedChapters} 话",
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            TextButton(
                                text = "清空缓存",
                                enabled = cacheSummary.completedChapters > 0 || cacheSummary.totalSizeBytes > 0L,
                                onClick = onClearCache,
                            )
                        }

                        Text(
                            text = "离线缓存容量上限",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(512 to "512 MB", 1024 to "1 GB", 2048 to "2 GB", 5120 to "5 GB", 0 to "不限制").forEach { (mb, label) ->
                                StorageChip(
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
                        title = "读完后自动清理缓存",
                        summary = "章节标记为已读后自动删除已下载文件",
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }, key = "roots-header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SmallTitle(text = "本地目录与书籍导入 (${roots.size})")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(text = "漫画目录", onClick = { directoryLauncher.launch() })
                        TextButton(text = "小说文件", onClick = { novelFileLauncher.launch() })
                        TextButton(
                            text = "手动路径",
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
                        title = "暂未添加本地目录",
                        description = "通过上方按钮添加本地漫画文件夹或导入 EPUB/TXT 小说。",
                        icon = AppIcons.Storage,
                    )
                }
            } else {
                items(items = roots, key = { it.id }) { root ->
                    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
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
                                text = "移除",
                                onClick = { onLibraryAction(LibraryAction.DeleteRoot(root.id)) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPathModal) {
        Dialog(
            onDismissRequest = { showPathModal = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable { showPathModal = false }
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    color = MiuixTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .clickable(enabled = false) {},
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(text = "输入本地漫画目录或 .epub/.txt 路径", style = MiuixTheme.textStyles.title4)
                        TextField(
                            value = pathDraft,
                            onValueChange = { pathDraft = it },
                            label = "例如 E:\\Comics 或 /sdcard/Books/demo.epub",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            TextButton(
                                text = "取消",
                                onClick = { showPathModal = false },
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = "导入",
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                onClick = {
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
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StorageChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = if (selected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface,
        )
    }
}
