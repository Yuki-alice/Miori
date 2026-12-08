package com.miori.shared.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.CategoryRecord
import com.miori.core.database.repository.LibraryMediaRecord
import com.miori.core.model.MediaType
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSpacing
import com.miori.shared.profile.formatReadingDuration
import com.miori.shared.resources.Res
import com.miori.shared.resources.detail_add_category
import com.miori.shared.resources.detail_assign_category_title
import com.miori.shared.resources.detail_close
import com.miori.shared.resources.detail_comic_chapter_unit
import com.miori.shared.resources.detail_create_and_assign_category
import com.miori.shared.resources.detail_current_page
import com.miori.shared.resources.detail_done
import com.miori.shared.resources.detail_last_chapter
import com.miori.shared.resources.detail_last_read_time
import com.miori.shared.resources.detail_no_categories
import com.miori.shared.resources.detail_no_reading_record
import com.miori.shared.resources.detail_novel_chapter_unit
import com.miori.shared.resources.detail_page_number
import com.miori.shared.resources.detail_read_progress
import com.miori.shared.resources.detail_read_progress_count
import com.miori.shared.resources.detail_reading_days
import com.miori.shared.resources.detail_reading_days_count
import com.miori.shared.resources.detail_reading_record
import com.miori.shared.resources.detail_total_reading_time
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.time.Instant

@Composable
internal fun AssignCategoryDialog(
    show: Boolean,
    categories: List<CategoryRecord>,
    assignedIds: Set<String>,
    onToggleCategory: (String) -> Unit,
    onCreateAndAssign: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var quickName by remember { mutableStateOf("") }
    OverlayDialog(
        show = show,
        title = stringResource(Res.string.detail_assign_category_title),
        onDismissRequest = onDismiss,
        onDismissFinished = { quickName = "" },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.m)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    value = quickName,
                    onValueChange = { quickName = it },
                    label = stringResource(Res.string.detail_create_and_assign_category),
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = stringResource(Res.string.detail_add_category),
                    enabled = quickName.isNotBlank(),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    onClick = {
                        onCreateAndAssign(quickName)
                        quickName = ""
                    },
                )
            }

            if (categories.isEmpty()) {
                Text(
                    text = stringResource(Res.string.detail_no_categories),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                ) {
                    items(categories, key = { it.id }) { cat ->
                        val checked = cat.id in assignedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(AppRadius.chip))
                                .clickable { onToggleCategory(cat.id) }
                                .padding(horizontal = AppSpacing.compact, vertical = AppSpacing.s),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.tight),
                        ) {
                            Checkbox(
                                state = if (checked) ToggleableState.On else ToggleableState.Off,
                                onClick = { onToggleCategory(cat.id) },
                            )
                            Text(text = cat.name, style = MiuixTheme.textStyles.body1)
                        }
                    }
                }
            }

            TextButton(
                text = stringResource(Res.string.detail_done),
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.fillMaxWidth(),
                onClick = onDismiss,
            )
        }
    }
}

@Composable
internal fun ReadingRecordDialog(
    show: Boolean,
    media: LibraryMediaRecord,
    state: ComicDetailUiState,
    onDismiss: () -> Unit,
) {
    val isNovel = media.mediaType == MediaType.NOVEL
    val unit = if (isNovel) stringResource(Res.string.detail_novel_chapter_unit) else stringResource(Res.string.detail_comic_chapter_unit)
    val readCount = (media.totalChapters - media.unreadChapters).coerceAtLeast(0L)
    val lastReadMs = maxOf(state.readingRecord.lastSessionAt ?: 0L, media.lastReadAt ?: 0L).takeIf { it > 0L }
    val lastChapter = state.resumeChapter

    OverlayDialog(
        show = show,
        title = stringResource(Res.string.detail_reading_record),
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.tight)) {
            ReadingRecordRow(
                label = stringResource(Res.string.detail_total_reading_time),
                value = formatReadingDuration(state.readingRecord.totalSeconds),
            )
            ReadingRecordRow(
                label = stringResource(Res.string.detail_reading_days),
                value = stringResource(Res.string.detail_reading_days_count, state.readingRecord.activeDays),
            )
            ReadingRecordRow(
                label = stringResource(Res.string.detail_read_progress),
                value = stringResource(Res.string.detail_read_progress_count, readCount, media.totalChapters, unit),
            )
            if (lastChapter != null && media.lastReadAt != null) {
                ReadingRecordRow(
                    label = stringResource(Res.string.detail_last_chapter),
                    value = lastChapter.title,
                )
                if (!isNovel && lastChapter.lastPageRead > 0 && !lastChapter.isRead) {
                    ReadingRecordRow(
                        label = stringResource(Res.string.detail_current_page),
                        value = stringResource(Res.string.detail_page_number, lastChapter.lastPageRead + 1),
                    )
                }
            }
            ReadingRecordRow(
                label = stringResource(Res.string.detail_last_read_time),
                value = lastReadMs?.let(::formatTimestampCompact) ?: stringResource(Res.string.detail_no_reading_record),
            )
            Spacer(modifier = Modifier.height(AppSpacing.xs))
            TextButton(
                text = stringResource(Res.string.detail_close),
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.fillMaxWidth(),
                onClick = onDismiss,
            )
        }
    }
}

@Composable
private fun ReadingRecordRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.s)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(modifier = Modifier.width(AppSpacing.m))
            Text(
                text = value,
                style = MiuixTheme.textStyles.body2,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        HorizontalDivider()
    }
}

private fun formatTimestampCompact(epochMs: Long): String {
    val dt = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(TimeZone.currentSystemDefault())
    val hh = dt.hour.toString().padStart(2, '0')
    val mm = dt.minute.toString().padStart(2, '0')
    return "${dt.date} $hh:$mm"
}
