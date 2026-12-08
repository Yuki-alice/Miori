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
import com.miori.core.database.repository.CategoryRecord
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.layout.ResponsiveGridMatrix
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppSpacing
import com.miori.shared.library.LibraryAction
import com.miori.shared.library.LibraryUiState
import com.miori.shared.resources.Res
import com.miori.shared.resources.categories_empty
import com.miori.shared.resources.categories_empty_summary
import com.miori.shared.resources.categories_item_count
import com.miori.shared.resources.library_cancel
import com.miori.shared.resources.library_category_name
import com.miori.shared.resources.library_delete_category
import com.miori.shared.resources.library_new_category
import com.miori.shared.resources.library_new_category_name
import com.miori.shared.resources.library_rename_category
import com.miori.shared.resources.library_save_category
import org.jetbrains.compose.resources.stringResource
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
            item(span = { GridItemSpan(maxLineSpan) }, key = "create-bar") {
                Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(AppSpacing.inset)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextField(
                            value = newCategoryName,
                            onValueChange = { newCategoryName = it },
                            label = stringResource(Res.string.library_new_category_name),
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = stringResource(Res.string.library_new_category),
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
                        title = stringResource(Res.string.categories_empty),
                        description = stringResource(Res.string.categories_empty_summary),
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
    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(AppSpacing.inset)) {
        if (isEditing) {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.s)) {
                TextField(
                    value = editingDraft,
                    onValueChange = onDraftChanged,
                    label = stringResource(Res.string.library_category_name),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.s, Alignment.End),
                ) {
                    TextButton(text = stringResource(Res.string.library_cancel), onClick = onCancelEdit)
                    TextButton(
                        text = stringResource(Res.string.library_save_category),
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
                        text = stringResource(Res.string.categories_item_count, itemCount),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                    TextButton(text = stringResource(Res.string.library_rename_category), onClick = onStartEdit)
                    TextButton(text = stringResource(Res.string.library_delete_category), onClick = onDelete)
                }
            }
        }
    }
}
