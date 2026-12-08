package com.miori.shared.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.DownloadCacheSummary
import com.miori.core.database.repository.LibraryOverviewStats
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.shared.resources.Res
import com.miori.shared.resources.profile_cache
import com.miori.shared.resources.profile_cache_progress
import com.miori.shared.resources.profile_categories
import com.miori.shared.resources.profile_content_group
import com.miori.shared.resources.profile_downloads
import com.miori.shared.resources.profile_history
import com.miori.shared.resources.profile_incognito
import com.miori.shared.resources.profile_incognito_mode
import com.miori.shared.resources.profile_library_count
import com.miori.shared.resources.profile_local_reader
import com.miori.shared.resources.profile_management_group
import com.miori.shared.resources.profile_other_group
import com.miori.shared.resources.profile_plugins
import com.miori.shared.resources.profile_read_chapter_progress
import com.miori.shared.resources.profile_read_progress
import com.miori.shared.resources.profile_read_today
import com.miori.shared.resources.profile_read_total
import com.miori.shared.resources.profile_reading_stats
import com.miori.shared.resources.profile_settings
import com.miori.shared.resources.profile_source_summary
import com.miori.shared.resources.profile_storage
import com.miori.shared.resources.profile_updates
import com.miori.shared.resources.profile_zero_chapters
import com.miori.shared.resources.reading_duration_hours
import com.miori.shared.resources.reading_duration_hours_minutes
import com.miori.shared.resources.reading_duration_minutes
import com.miori.shared.updates.formatBytes
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
internal fun ProfileAccountHeader(
    platformName: String,
    incognitoMode: Boolean,
    pluginsCount: Int,
    enabledPluginsCount: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.s, vertical = AppSpacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(82.dp)
                .clip(CircleShape)
                .background(MiuixTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (incognitoMode) AppIcons.Hide else AppIcons.BookSelected,
                contentDescription = null,
                modifier = Modifier.size(AppSize.smallControl),
                tint = if (incognitoMode) {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.onSurfaceContainerVariant
                },
            )
        }
        Spacer(modifier = Modifier.width(AppSpacing.roomy))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.close),
        ) {
            Text(
                text = "Miori",
                style = MiuixTheme.textStyles.title2,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (incognitoMode) stringResource(Res.string.profile_incognito_mode) else stringResource(Res.string.profile_local_reader),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(Res.string.profile_source_summary, platformName, enabledPluginsCount, pluginsCount),
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun ProfileOverviewCard(
    todaySeconds: Long,
    overview: LibraryOverviewStats,
    cacheSummary: DownloadCacheSummary,
    onClick: () -> Unit,
) {
    val readProgress = if (overview.totalChapters > 0L) {
        (overview.totalReadChapters.toFloat() / overview.totalChapters.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val readProgressText = if (overview.totalChapters > 0L) {
        stringResource(Res.string.profile_read_chapter_progress, overview.totalReadChapters, overview.totalChapters)
    } else {
        stringResource(Res.string.profile_zero_chapters)
    }
    val cacheProgress = if (cacheSummary.completedChapters > 0L) {
        (cacheSummary.completedChapters.toFloat() / maxOf(overview.totalChapters, cacheSummary.completedChapters, 1L).toFloat())
            .coerceIn(0f, 1f)
    } else {
        0f
    }
    val cacheProgressText = if (cacheSummary.completedChapters > 0L) {
        stringResource(Res.string.profile_cache_progress, cacheSummary.completedChapters, formatBytes(cacheSummary.totalSizeBytes))
    } else {
        stringResource(Res.string.profile_zero_chapters)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(AppSpacing.roomy),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onClick,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ProfileStatColumn(
                    label = stringResource(Res.string.profile_read_today),
                    value = formatReadingDuration(todaySeconds),
                    modifier = Modifier.weight(1f),
                )
                ProfileStatColumn(
                    label = stringResource(Res.string.profile_read_total),
                    value = formatReadingDuration(overview.totalReadingSecondsAllTime),
                    modifier = Modifier.weight(1f),
                )
                ProfileStatColumn(
                    label = stringResource(Res.string.profile_library_count),
                    value = "${overview.totalLibraryMedia}",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
            ProfileProgressRow(
                title = stringResource(Res.string.profile_read_progress),
                valueText = readProgressText,
                progress = readProgress,
            )
            Spacer(modifier = Modifier.height(AppSpacing.roomy))
            ProfileProgressRow(
                title = stringResource(Res.string.profile_cache),
                valueText = cacheProgressText,
                progress = cacheProgress,
            )
        }
    }
}

@Composable
private fun ProfileStatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
    ) {
        Text(
            text = value,
            style = MiuixTheme.textStyles.title3,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
        )
    }
}

@Composable
private fun ProfileProgressRow(
    title: String,
    valueText: String,
    progress: Float,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.tight)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = valueText,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        LinearProgressIndicator(
            progress = progress.coerceIn(0f, 1f),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun ProfileContentGroup(
    onOpenReadingStats: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    Column {
        SmallTitle(text = stringResource(Res.string.profile_content_group))
        Card(modifier = Modifier.fillMaxWidth()) {
            ArrowPreference(
                title = stringResource(Res.string.profile_reading_stats),
                startAction = { ProfileMenuIcon(AppIcons.ReadingRecord) },
                onClick = onOpenReadingStats,
            )
            ArrowPreference(
                title = stringResource(Res.string.profile_updates),
                startAction = { ProfileMenuIcon(AppIcons.Update) },
                onClick = onOpenUpdates,
            )
            ArrowPreference(
                title = stringResource(Res.string.profile_downloads),
                startAction = { ProfileMenuIcon(AppIcons.Download) },
                onClick = onOpenDownloads,
            )
            ArrowPreference(
                title = stringResource(Res.string.profile_history),
                startAction = { ProfileMenuIcon(AppIcons.Recent) },
                onClick = onOpenHistory,
            )
        }
    }
}

@Composable
internal fun ProfileManagementGroup(
    onOpenCategories: () -> Unit,
    onOpenPlugins: () -> Unit,
    onOpenStorage: () -> Unit,
) {
    Column {
        SmallTitle(text = stringResource(Res.string.profile_management_group))
        Card(modifier = Modifier.fillMaxWidth()) {
            ArrowPreference(
                title = stringResource(Res.string.profile_categories),
                startAction = { ProfileMenuIcon(AppIcons.Tags) },
                onClick = onOpenCategories,
            )
            ArrowPreference(
                title = stringResource(Res.string.profile_plugins),
                startAction = { ProfileMenuIcon(AppIcons.Plugin) },
                onClick = onOpenPlugins,
            )
            ArrowPreference(
                title = stringResource(Res.string.profile_storage),
                startAction = { ProfileMenuIcon(AppIcons.Storage) },
                onClick = onOpenStorage,
            )
        }
    }
}

@Composable
internal fun ProfileOtherGroup(
    incognitoMode: Boolean,
    onToggleIncognito: ((Boolean) -> Unit)?,
    onOpenSettings: () -> Unit,
) {
    Column {
        SmallTitle(text = stringResource(Res.string.profile_other_group))
        Card(modifier = Modifier.fillMaxWidth()) {
            if (onToggleIncognito != null) {
                SwitchPreference(
                    checked = incognitoMode,
                    onCheckedChange = onToggleIncognito,
                    title = stringResource(Res.string.profile_incognito),
                    startAction = {
                        ProfileMenuIcon(
                            icon = AppIcons.Hide,
                            tint = if (incognitoMode) {
                                MiuixTheme.colorScheme.primary
                            } else {
                                MiuixTheme.colorScheme.onSurface
                            },
                        )
                    },
                )
            }
            ArrowPreference(
                title = stringResource(Res.string.profile_settings),
                startAction = { ProfileMenuIcon(AppIcons.Settings) },
                onClick = onOpenSettings,
            )
        }
    }
}

@Composable
internal fun ProfileMenuIcon(
    icon: ImageVector,
    tint: Color = MiuixTheme.colorScheme.onSurface,
) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier
            .padding(end = AppSpacing.tight)
            .size(AppSize.emblem),
    )
}

@Composable
fun formatReadingDuration(seconds: Long): String {
    if (seconds <= 0L) return stringResource(Res.string.reading_duration_minutes, 0)
    val mins = seconds / 60L
    if (mins < 60L) return stringResource(Res.string.reading_duration_minutes, maxOf(1L, mins))
    val hours = mins / 60L
    val remMins = mins % 60L
    return if (remMins == 0L) {
        stringResource(Res.string.reading_duration_hours, hours)
    } else {
        stringResource(Res.string.reading_duration_hours_minutes, hours, remMins)
    }
}
