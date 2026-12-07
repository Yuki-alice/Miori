package com.miori.shared.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.miori.core.ui.theme.AppTheme
import com.miori.shared.stats.ReadingMetrics
import com.miori.shared.updates.formatBytes
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
internal fun ProfileHeroCard(
    platformName: String,
    incognitoMode: Boolean,
    onToggleIncognito: ((Boolean) -> Unit)? = null,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.BookSelected,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Miori",
                            style = MiuixTheme.textStyles.title3,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = platformName,
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        if (incognitoMode && onToggleIncognito == null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.14f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = "无痕中",
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = MiuixTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                    Text(
                        text = "离线与多源阅读",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (onToggleIncognito != null) {
                HorizontalDivider(color = AppTheme.semantic.dividerSubtle)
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
                                MiuixTheme.colorScheme.onSurfaceSecondary
                            },
                        )
                    },
                )
            }
        }
    }
}

@Composable
internal fun ProfileReadingOverviewCard(
    todaySeconds: Long,
    overview: LibraryOverviewStats,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onClick,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "阅读数据统计",
                    style = MiuixTheme.textStyles.headline2,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "详细统计",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.primary,
                    )
                    Icon(
                        imageVector = AppIcons.ChevronForward,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.08f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "今日阅读时长",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Text(
                        text = formatReadingDuration(todaySeconds),
                        style = MiuixTheme.textStyles.title2,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.primary,
                    )
                }
                if (overview.totalChapters > 0L) {
                    Text(
                        text = "总进度 ${overview.totalReadChapters}/${overview.totalChapters} 话",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }

            ReadingMetrics(
                metrics = listOf(
                    "累计阅读" to formatReadingDuration(overview.totalReadingSecondsAllTime),
                    "书架藏书" to "${overview.totalLibraryMedia} 部",
                    "已读章节" to "${overview.totalReadChapters} 话",
                ),
            )
        }
    }
}

@Composable
internal fun ProfileActivityGroup(
    historyCount: Int,
    cacheSummary: DownloadCacheSummary,
    onOpenHistory: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenDownloads: () -> Unit,
) {
    Column {
        SmallTitle(text = "阅读与下载")
        Card(modifier = Modifier.fillMaxWidth()) {
            ArrowPreference(
                title = "阅读历史",
                summary = if (historyCount > 0) "$historyCount 条最近记录" else "暂无阅读历史",
                startAction = { ProfileMenuIcon(AppIcons.Recent) },
                onClick = onOpenHistory,
            )
            ArrowPreference(
                title = "追更动态",
                summary = "检查与查看收藏作品的新章节",
                startAction = { ProfileMenuIcon(AppIcons.Update) },
                onClick = onOpenUpdates,
            )
            ArrowPreference(
                title = "离线下载",
                summary = if (cacheSummary.completedChapters > 0) {
                    "${cacheSummary.completedChapters} 话已缓存 · ${formatBytes(cacheSummary.totalSizeBytes)}"
                } else {
                    "管理下载队列与已缓存章节"
                },
                startAction = { ProfileMenuIcon(AppIcons.Download) },
                onClick = onOpenDownloads,
            )
        }
    }
}

@Composable
internal fun ProfileExtensionGroup(
    categoriesCount: Int,
    pluginsCount: Int,
    enabledPluginsCount: Int,
    onOpenCategories: () -> Unit,
    onOpenPlugins: () -> Unit,
) {
    Column {
        SmallTitle(text = "书架与扩展")
        Card(modifier = Modifier.fillMaxWidth()) {
            ArrowPreference(
                title = "分类管理",
                summary = if (categoriesCount > 0) "$categoriesCount 个自定义书架分类" else "新建、重命名与排序书架分组",
                startAction = { ProfileMenuIcon(AppIcons.Tags) },
                onClick = onOpenCategories,
            )
            ArrowPreference(
                title = "插件管理",
                summary = if (pluginsCount > 0) {
                    "已安装 $pluginsCount 个图源（$enabledPluginsCount 个启用）"
                } else {
                    "安装、启用与登录图源插件"
                },
                startAction = { ProfileMenuIcon(AppIcons.Plugin) },
                onClick = onOpenPlugins,
            )
        }
    }
}

@Composable
internal fun ProfileSystemGroup(
    rootsCount: Int,
    cacheSummary: DownloadCacheSummary,
    appearanceSummary: String,
    onOpenStorage: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column {
        SmallTitle(text = "存储与偏好")
        Card(modifier = Modifier.fillMaxWidth()) {
            ArrowPreference(
                title = "存储管理",
                summary = "$rootsCount 个本地目录 · ${formatBytes(cacheSummary.totalSizeBytes)} 离线缓存",
                startAction = { ProfileMenuIcon(AppIcons.Storage) },
                onClick = onOpenStorage,
            )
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
    tint: Color = MiuixTheme.colorScheme.primary,
) {
    Box(
        modifier = Modifier
            .padding(end = 12.dp)
            .size(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(tint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
    }
}

fun formatReadingDuration(seconds: Long): String {
    if (seconds <= 0L) return "0m"
    val mins = seconds / 60L
    if (mins < 60L) return "${maxOf(1L, mins)}m"
    val hours = mins / 60L
    val remMins = mins % 60L
    return if (remMins == 0L) "${hours}h" else "${hours}h ${remMins}m"
}
