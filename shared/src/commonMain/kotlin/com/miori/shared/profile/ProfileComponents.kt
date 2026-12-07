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
import com.miori.shared.updates.formatBytes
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
            .padding(horizontal = 8.dp, vertical = 8.dp),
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
                modifier = Modifier.size(36.dp),
                tint = if (incognitoMode) {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.onSurfaceContainerVariant
                },
            )
        }
        Spacer(modifier = Modifier.width(18.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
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
                text = if (incognitoMode) "无痕阅读模式" else "本地优先 · 多源阅读",
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$platformName · 已启用 $enabledPluginsCount/$pluginsCount 个图源",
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
        "${overview.totalReadChapters}/${overview.totalChapters} 话"
    } else {
        "0 话"
    }
    val cacheProgress = if (cacheSummary.completedChapters > 0L) {
        (cacheSummary.completedChapters.toFloat() / maxOf(overview.totalChapters, cacheSummary.completedChapters, 1L).toFloat())
            .coerceIn(0f, 1f)
    } else {
        0f
    }
    val cacheProgressText = if (cacheSummary.completedChapters > 0L) {
        "${cacheSummary.completedChapters} 话 · ${formatBytes(cacheSummary.totalSizeBytes)}"
    } else {
        "0 话"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onClick,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ProfileStatColumn(
                    label = "今日阅读",
                    value = formatReadingDuration(todaySeconds),
                    modifier = Modifier.weight(1f),
                )
                ProfileStatColumn(
                    label = "累计阅读",
                    value = formatReadingDuration(overview.totalReadingSecondsAllTime),
                    modifier = Modifier.weight(1f),
                )
                ProfileStatColumn(
                    label = "书架藏书",
                    value = "${overview.totalLibraryMedia}",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
            ProfileProgressRow(
                title = "阅读总进度",
                valueText = readProgressText,
                progress = readProgress,
            )
            Spacer(modifier = Modifier.height(18.dp))
            ProfileProgressRow(
                title = "离线缓存",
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
        verticalArrangement = Arrangement.spacedBy(4.dp),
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
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
    historyCount: Int,
    cacheSummary: DownloadCacheSummary,
    onOpenReadingStats: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    Column {
        SmallTitle(text = "内容")
        Card(modifier = Modifier.fillMaxWidth()) {
            ArrowPreference(
                title = "阅读数据统计",
                startAction = { ProfileMenuIcon(AppIcons.ReadingRecord) },
                onClick = onOpenReadingStats,
            )
            ArrowPreference(
                title = "追更动态",
                startAction = { ProfileMenuIcon(AppIcons.Update) },
                onClick = onOpenUpdates,
            )
            ArrowPreference(
                title = "离线下载",
                summary = if (cacheSummary.completedChapters > 0) {
                    "${cacheSummary.completedChapters} 话已缓存 · ${formatBytes(cacheSummary.totalSizeBytes)}"
                } else {
                    null
                },
                startAction = { ProfileMenuIcon(AppIcons.Download) },
                onClick = onOpenDownloads,
            )
            ArrowPreference(
                title = "观看历史",
                summary = if (historyCount > 0) "$historyCount 条最近记录" else null,
                startAction = { ProfileMenuIcon(AppIcons.Recent) },
                onClick = onOpenHistory,
            )
        }
    }
}

@Composable
internal fun ProfileManagementGroup(
    categoriesCount: Int,
    pluginsCount: Int,
    enabledPluginsCount: Int,
    rootsCount: Int,
    cacheSummary: DownloadCacheSummary,
    onOpenCategories: () -> Unit,
    onOpenPlugins: () -> Unit,
    onOpenStorage: () -> Unit,
) {
    Column {
        SmallTitle(text = "扩展与管理")
        Card(modifier = Modifier.fillMaxWidth()) {
            ArrowPreference(
                title = "分类管理",
                summary = if (categoriesCount > 0) "$categoriesCount 个自定义分类" else null,
                startAction = { ProfileMenuIcon(AppIcons.Tags) },
                onClick = onOpenCategories,
            )
            ArrowPreference(
                title = "插件管理",
                summary = if (pluginsCount > 0) {
                    "已安装 $pluginsCount 个图源（$enabledPluginsCount 个启用）"
                } else {
                    null
                },
                startAction = { ProfileMenuIcon(AppIcons.Plugin) },
                onClick = onOpenPlugins,
            )
            ArrowPreference(
                title = "存储管理",
                summary = "$rootsCount 个本地目录 · ${formatBytes(cacheSummary.totalSizeBytes)} 离线缓存",
                startAction = { ProfileMenuIcon(AppIcons.Storage) },
                onClick = onOpenStorage,
            )
        }
    }
}

@Composable
internal fun ProfileOtherGroup(
    incognitoMode: Boolean,
    appearanceSummary: String,
    onToggleIncognito: ((Boolean) -> Unit)?,
    onOpenSettings: () -> Unit,
) {
    Column {
        SmallTitle(text = "其他")
        Card(modifier = Modifier.fillMaxWidth()) {
            if (onToggleIncognito != null) {
                SwitchPreference(
                    checked = incognitoMode,
                    onCheckedChange = onToggleIncognito,
                    title = "无痕阅读",
                    summary = if (incognitoMode) {
                        "已开启：暂停记录历史、进度与时长"
                    } else {
                        "正常记录本地阅读历史与统计"
                    },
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
                title = "应用设置",
                summary = appearanceSummary,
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
            .padding(end = 10.dp)
            .size(26.dp),
    )
}

fun formatReadingDuration(seconds: Long): String {
    if (seconds <= 0L) return "0m"
    val mins = seconds / 60L
    if (mins < 60L) return "${maxOf(1L, mins)}m"
    val hours = mins / 60L
    val remMins = mins % 60L
    return if (remMins == 0L) "${hours}h" else "${hours}h ${remMins}m"
}
