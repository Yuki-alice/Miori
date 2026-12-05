package com.miori.shared.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.feature.comic.local.LocalComicPageSource
import io.github.vinceglb.filekit.dialogs.compose.rememberDirectoryPickerLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun LibraryScreen(
    state: LibraryUiState,
    effects: Flow<LibraryEffect>,
    contentPadding: PaddingValues,
    onAction: (LibraryAction) -> Unit,
    onOpenComic: (String) -> Unit,
) {
    var bannerMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(effects) {
        effects.collectLatest { eff ->
            when (eff) {
                is LibraryEffect.ShowMessage -> bannerMessage = eff.message
            }
        }
    }
    LaunchedEffect(bannerMessage) {
        if (bannerMessage != null) {
            delay(2800)
            bannerMessage = null
        }
    }

    val directoryLauncher = rememberDirectoryPickerLauncher { directory ->
        if (directory != null) {
            onAction(LibraryAction.AddAndScanRoot(directory.path, directory.name))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 148.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 20.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Toolbar: Search + Import Folder + Rescan
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextField(
                        value = state.searchQuery,
                        onValueChange = { onAction(LibraryAction.SearchQueryChanged(it)) },
                        label = "搜索书架标题或作者",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            text = "选择文件夹",
                            onClick = { directoryLauncher.launch() },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = "输入路径",
                            onClick = { onAction(LibraryAction.OpenManualPathDialog) },
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = if (state.isScanning) "扫描中..." else "刷新 (${state.roots.size})",
                            onClick = { onAction(LibraryAction.RescanAll) },
                            enabled = !state.isScanning && state.roots.isNotEmpty(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (state.isScanning) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            InfiniteProgressIndicator()
                            Text(text = "正在扫描本地目录与 CBZ 归档...", style = MiuixTheme.textStyles.body2)
                        }
                    }
                }
            }

            bannerMessage?.let { msg ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = msg,
                            style = MiuixTheme.textStyles.body2,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            if (state.items.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(text = "本地书架暂无漫画", style = MiuixTheme.textStyles.title4)
                            Text(
                                text = "支持标准本地漫画目录结构：\n• 一级子文件夹 = 一部漫画（含 cover.* 与 ComicInfo.xml/details.json 时自动识别元数据）\n• 文件夹内直接放图片 = 单话漫画\n• 文件夹内含二级子文件夹或 .cbz/.zip = 多章节漫画（自然数字排序）",
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                            TextButton(
                                text = "立即导入本地漫画目录",
                                onClick = { directoryLauncher.launch() },
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            } else {
                items(state.items, key = { it.id }) { media ->
                    ComicGridCard(
                        media = media,
                        onClick = { onOpenComic(media.id) },
                    )
                }
            }
        }

        if (state.showAddPathDialog) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable { onAction(LibraryAction.CloseManualPathDialog) },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    color = MiuixTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .clickable(enabled = false) {},
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(text = "输入本地漫画目录路径", style = MiuixTheme.textStyles.title4)
                        TextField(
                            value = state.manualPathInput,
                            onValueChange = { onAction(LibraryAction.ManualPathChanged(it)) },
                            label = "例如 E:\\Comics 或 /sdcard/Comics",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            TextButton(
                                text = "取消",
                                onClick = { onAction(LibraryAction.CloseManualPathDialog) },
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = "扫描导入",
                                onClick = { onAction(LibraryAction.ConfirmManualPath) },
                                colors = ButtonDefaults.textButtonColorsPrimary(),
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
private fun ComicGridCard(
    media: LibraryMediaRecord,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.72f)
                    .background(MiuixTheme.colorScheme.surfaceVariant),
            ) {
                val coverModel = media.coverUri?.let { LocalComicPageSource.FilePage(it) }
                if (coverModel != null) {
                    AsyncImage(
                        model = coverModel,
                        contentDescription = media.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = media.title.take(2).uppercase(),
                            style = MiuixTheme.textStyles.title2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }

                // Unread chapter count badge
                if (media.unreadChapters > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MiuixTheme.colorScheme.primary)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "${media.unreadChapters}",
                            color = MiuixTheme.colorScheme.onPrimary,
                            style = MiuixTheme.textStyles.footnote2,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                // Source badge
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.58f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = if (media.sourceId == "local") "本地" else media.sourceId,
                        color = Color.White,
                        style = MiuixTheme.textStyles.footnote2,
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = media.title,
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${media.totalChapters} 话",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}
