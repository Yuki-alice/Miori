package com.miori.shared.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.CategoryRecord
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.layout.ResponsiveGridMatrix
import com.miori.shared.library.LibraryAction
import com.miori.shared.library.LibraryUiState
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun CategoriesScreen(
    libraryState: LibraryUiState,
    contentPadding: PaddingValues,
    onAction: (LibraryAction) -> Unit,
    scrollBehavior: ScrollBehavior? = null,
) {
    var newCategoryName by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editingDraft by remember { mutableStateOf("") }

    val countsByCategory = remember(libraryState.mediaCategoryMap) {
        buildMap {
            libraryState.mediaCategoryMap.values.forEach { catSet ->
                catSet.forEach { catId ->
                    put(catId, (get(catId) ?: 0) + 1)
                }
            }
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
            item(span = { GridItemSpan(maxLineSpan) }, key = "create-bar") {
                Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextField(
                            value = newCategoryName,
                            onValueChange = { newCategoryName = it },
                            label = "输入新分类名称",
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = "新建",
                            enabled = newCategoryName.isNotBlank(),
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            onClick = {
                                val trimmed = newCategoryName.trim()
                                if (trimmed.isNotEmpty()) {
                                    onAction(LibraryAction.CreateCategory(trimmed))
                                    newCategoryName = ""
                                }
                            },
                        )
                    }
                }
            }

            if (libraryState.categories.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
                    AppEmptyState(
                        title = "暂无自定义分类",
                        description = "在上方新建分类后，可在书架顶部横向切换，或在作品详情页分配所属分组。",
                        icon = AppIcons.Tags,
                    )
                }
            } else {
                items(items = libraryState.categories, key = { it.id }) { cat ->
                    CategoryManageCard(
                        category = cat,
                        itemCount = countsByCategory[cat.id] ?: 0,
                        isEditing = editingId == cat.id,
                        editingDraft = editingDraft,
                        onStartEdit = {
                            editingId = cat.id
                            editingDraft = cat.name
                        },
                        onDraftChanged = { editingDraft = it },
                        onSaveEdit = {
                            val trimmed = editingDraft.trim()
                            if (trimmed.isNotEmpty()) {
                                onAction(LibraryAction.RenameCategory(cat.id, trimmed))
                            }
                            editingId = null
                        },
                        onCancelEdit = { editingId = null },
                        onDelete = { onAction(LibraryAction.DeleteCategory(cat.id)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryManageCard(
    category: CategoryRecord,
    itemCount: Int,
    isEditing: Boolean,
    editingDraft: String,
    onStartEdit: () -> Unit,
    onDraftChanged: (String) -> Unit,
    onSaveEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(14.dp)) {
        if (isEditing) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextField(
                    value = editingDraft,
                    onValueChange = onDraftChanged,
                    label = "分类名称",
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(text = "取消", onClick = onCancelEdit)
                    TextButton(
                        text = "保存",
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        onClick = onSaveEdit,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.name,
                        style = MiuixTheme.textStyles.body1,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$itemCount 部作品",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(text = "重命名", onClick = onStartEdit)
                    TextButton(text = "删除", onClick = onDelete)
                }
            }
        }
    }
}
