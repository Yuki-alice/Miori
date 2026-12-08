package com.miori.shared.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.effect.BlurredBar
import com.miori.core.ui.theme.AppSpacing
import com.miori.shared.resources.Res
import com.miori.shared.resources.detail_add_to_library
import com.miori.shared.resources.detail_back
import com.miori.shared.resources.detail_exit_multiselect
import com.miori.shared.resources.detail_more
import com.miori.shared.resources.detail_multiselect_chapters
import com.miori.shared.resources.detail_refresh
import com.miori.shared.resources.detail_remove_from_library
import com.miori.shared.resources.detail_select_all
import com.miori.shared.resources.detail_selected_chapters
import com.miori.shared.resources.detail_syncing_metadata
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun DetailHeroTopBar(
    title: String,
    collapseFraction: Float,
    isMultiSelectActive: Boolean,
    selectedCount: Int,
    isRemote: Boolean,
    inLibrary: Boolean,
    hasChapters: Boolean,
    backdrop: LayerBackdrop?,
    blurStyle: TopBarBlurStyle,
    onBack: () -> Unit,
    onAction: (ComicDetailAction) -> Unit,
) {
    var showMoreMenu by remember { mutableStateOf(false) }
    val barAlpha = if (isMultiSelectActive) 1f else collapseFraction.coerceIn(0f, 1f)
    val iconBackdropAlpha = ((1f - barAlpha) * 0.42f).coerceIn(0f, 0.42f)

    Box(modifier = Modifier.fillMaxWidth()) {
        if (barAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .alpha(barAlpha),
            ) {
                BlurredBar(backdrop = backdrop, style = blurStyle) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .height(DetailHeroTopBarHeight),
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(DetailHeroTopBarHeight)
                .padding(horizontal = AppSpacing.compact),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MiuixTheme.colorScheme.surface.copy(alpha = iconBackdropAlpha)),
            ) {
                IconButton(
                    onClick = {
                        if (isMultiSelectActive) {
                            onAction(ComicDetailAction.ClearChapterSelection)
                        } else {
                            onBack()
                        }
                    },
                ) {
                    Icon(
                        imageVector = if (isMultiSelectActive) AppIcons.Close else AppIcons.Back,
                        contentDescription = if (isMultiSelectActive) stringResource(Res.string.detail_exit_multiselect) else stringResource(Res.string.detail_back),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = AppSpacing.s),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isMultiSelectActive) stringResource(Res.string.detail_selected_chapters, selectedCount) else title,
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.alpha(if (isMultiSelectActive) 1f else barAlpha),
                )
            }

            if (isMultiSelectActive) {
                TextButton(
                    text = stringResource(Res.string.detail_select_all),
                    onClick = { onAction(ComicDetailAction.SelectAllVisibleChapters) },
                )
            } else {
                Box {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MiuixTheme.colorScheme.surface.copy(alpha = iconBackdropAlpha)),
                    ) {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(
                                imageVector = AppIcons.More,
                                contentDescription = stringResource(Res.string.detail_more),
                            )
                        }
                    }
                    OverlayListPopup(
                        show = showMoreMenu,
                        alignment = PopupPositionProvider.Align.TopEnd,
                        onDismissRequest = { showMoreMenu = false },
                    ) {
                        val menuOptions = buildList {
                            if (isRemote) {
                                add(stringResource(Res.string.detail_refresh) to ComicDetailAction.RefreshRemoteDetail)
                            }
                            if (hasChapters) {
                                add(stringResource(Res.string.detail_multiselect_chapters) to ComicDetailAction.StartChapterSelection)
                            }
                            add(
                                (if (inLibrary) stringResource(Res.string.detail_remove_from_library) else stringResource(Res.string.detail_add_to_library)) to ComicDetailAction.ToggleInLibrary,
                            )
                        }
                        ListPopupColumn {
                            menuOptions.forEachIndexed { index, (label, action) ->
                                DropdownImpl(
                                    text = label,
                                    optionSize = menuOptions.size,
                                    isSelected = false,
                                    index = index,
                                    onSelectedIndexChange = {
                                        showMoreMenu = false
                                        onAction(action)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DetailToastCard(message: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = message,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = AppSpacing.inset, vertical = AppSpacing.tight),
        )
    }
}

@Composable
internal fun SyncingMetadataCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(AppSpacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.tight),
        ) {
            InfiniteProgressIndicator()
            Text(text = stringResource(Res.string.detail_syncing_metadata), style = MiuixTheme.textStyles.footnote1)
        }
    }
}
