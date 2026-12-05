package com.miori.shared.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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
import com.miori.core.database.repository.CategoryRecord
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.feature.comic.local.toCoilCoverModel
import io.github.vinceglb.filekit.dialogs.compose.rememberDirectoryPickerLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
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

                    // Category filter bar
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        item {
                            CategoryFilterChip(
                                label = "全部 (${state.totalLibraryCount})",
                                selected = state.selectedCategoryFilter == CategoryFilter.All,
                                onClick = { onAction(LibraryAction.SelectCategoryFilter(CategoryFilter.All)) },
                            )
                        }
                        if (state.categories.isNotEmpty()) {
                            item {
                                CategoryFilterChip(
                                    label = "未分类 (${state.uncategorizedCount})",
                                    selected = state.selectedCategoryFilter == CategoryFilter.Uncategorized,
                                    onClick = {
                                        onAction(LibraryAction.SelectCategoryFilter(CategoryFilter.Uncategorized))
                                    },
                                )
                            }
                        }
                        items(state.categories, key = { it.id }) { cat ->
                            CategoryFilterChip(
                                label = "${cat.name} (${cat.mediaCount})",
                                selected = state.selectedCategoryFilter == CategoryFilter.ById(cat.id),
                                onClick = {
                                    onAction(LibraryAction.SelectCategoryFilter(CategoryFilter.ById(cat.id)))
                                },
                            )
                        }
                        item {
                            CategoryFilterChip(
                                label = "+ 管理分类",
                                selected = false,
                                onClick = { onAction(LibraryAction.OpenCategoryManager) },
                            )
                        }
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
                            Text(
                                text = if (state.totalLibraryCount == 0) "书架暂无收藏" else "当前分类/搜索条件下无作品",
                                style = MiuixTheme.textStyles.title4,
                            )
                            Text(
                                text = if (state.totalLibraryCount == 0) {
                                    "支持标准本地漫画目录结构（一级子文件夹 = 一部漫画，内含图片或 .cbz/.zip），也可从「浏览」页将远端漫画加入书架。"
                                } else {
                                    "可在作品详情页的「分类」按钮中为作品勾选所属分类。"
                                },
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                            if (state.totalLibraryCount == 0) {
                                TextButton(
                                    text = "立即导入本地漫画目录",
                                    onClick = { directoryLauncher.launch() },
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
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

        if (state.showCategoryManager) {
            CategoryManagerModal(
                categories = state.categories,
                onCreate = { name -> onAction(LibraryAction.CreateCategory(name)) },
                onRename = { id, newName -> onAction(LibraryAction.RenameCategory(id, newName)) },
                onDelete = { id -> onAction(LibraryAction.DeleteCategory(id)) },
                onDismiss = { onAction(LibraryAction.CloseCategoryManager) },
            )
        }
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) {
        MiuixTheme.colorScheme.primary
    } else {
        MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    }
    val fg = if (selected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            color = fg,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun CategoryManagerModal(
    categories: List<CategoryRecord>,
    onCreate: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editingDraft by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = MiuixTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 480.dp)
                .heightIn(max = 580.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {},
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = "书架分类管理", style = MiuixTheme.textStyles.title4)
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = MiuixIcons.Close, contentDescription = "关闭")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = "输入新分类名称",
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = "新建",
                        enabled = newName.isNotBlank(),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        onClick = {
                            onCreate(newName)
                            newName = ""
                        },
                    )
                }

                if (categories.isEmpty()) {
                    Text(
                        text = "暂无自定义分类，可在上方输入名称新建。",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(categories, key = { it.id }) { cat ->
                            if (editingId == cat.id) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TextField(
                                        value = editingDraft,
                                        onValueChange = { editingDraft = it },
                                        label = "新名称",
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        text = "保存",
                                        enabled = editingDraft.isNotBlank(),
                                        colors = ButtonDefaults.textButtonColorsPrimary(),
                                        onClick = {
                                            onRename(cat.id, editingDraft)
                                            editingId = null
                                        },
                                    )
                                    TextButton(
                                        text = "取消",
                                        onClick = { editingId = null },
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cat.name,
                                            style = MiuixTheme.textStyles.body1,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Text(
                                            text = "${cat.mediaCount} 部作品",
                                            style = MiuixTheme.textStyles.footnote2,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TextButton(
                                            text = "重命名",
                                            onClick = {
                                                editingId = cat.id
                                                editingDraft = cat.name
                                            },
                                        )
                                        TextButton(
                                            text = "删除",
                                            onClick = { onDelete(cat.id) },
                                        )
                                    }
                                }
                            }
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
                val coverModel = media.toCoilCoverModel()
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
