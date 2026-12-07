package com.miori.shared.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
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
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.components.AdaptiveTopAppBar
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.appVerticalScroll
import com.miori.shared.stats.ReadingMetrics
import com.miori.shared.updates.formatBytes
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun ProfileScreen(
    platformName: String,
    incognitoMode: Boolean,
    overview: LibraryOverviewStats,
    todayReadingSeconds: Long,
    historyCount: Int,
    categoriesCount: Int,
    pluginsCount: Int,
    rootsCount: Int,
    cacheSummary: DownloadCacheSummary,
    contentPadding: PaddingValues,
    useCompactBar: Boolean = false,
    backdrop: LayerBackdrop? = null,
    blurStyle: TopBarBlurStyle = TopBarBlurStyle.GAUSSIAN,
    onOpenReadingStats: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenPlugins: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = MiuixScrollBehavior(topBarState)

    Scaffold(
        topBar = {
            AdaptiveTopAppBar(
                title = "我的",
                useCompactBar = useCompactBar,
                backdrop = backdrop,
                blurStyle = blurStyle,
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = AppIcons.Settings,
                            contentDescription = "应用设置",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        val combinedTop = innerPadding.calculateTopPadding()
        val combinedBottom = maxOf(
            innerPadding.calculateBottomPadding(),
            contentPadding.calculateBottomPadding(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                .background(MiuixTheme.colorScheme.surface),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .appVerticalScroll(scrollBehavior),
                overscrollEffect = null,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = combinedTop + 10.dp,
                    bottom = combinedBottom + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "brand-header") {
                    ProfileBrandHeader(
                        platformName = platformName,
                        incognitoMode = incognitoMode,
                    )
                }

                item(key = "reading-stats-card") {
                    ReadingOverviewCard(
                        todaySeconds = todayReadingSeconds,
                        overview = overview,
                        onClick = onOpenReadingStats,
                    )
                }

                item(key = "activity-group") {
                    Column {
                        SmallTitle(text = "阅读与下载")
                        Card(modifier = Modifier.fillMaxWidth()) {
                            ArrowPreference(
                                title = "阅读历史",
                                summary = if (historyCount > 0) "$historyCount 条最近记录" else "暂无记录",
                                startAction = { ProfileMenuIcon(AppIcons.Recent) },
                                onClick = onOpenHistory,
                            )
                            ArrowPreference(
                                title = "追更动态",
                                summary = "查看收藏作品的最新章节",
                                startAction = { ProfileMenuIcon(AppIcons.Update) },
                                onClick = onOpenUpdates,
                            )
                            ArrowPreference(
                                title = "离线下载",
                                summary = if (cacheSummary.completedChapters > 0) {
                                    "${cacheSummary.completedChapters} 话已缓存 · ${formatBytes(cacheSummary.totalSizeBytes)}"
                                } else {
                                    "查看下载队列与已缓存章节"
                                },
                                startAction = { ProfileMenuIcon(AppIcons.Download) },
                                onClick = onOpenDownloads,
                            )
                        }
                    }
                }

                item(key = "library-source-group") {
                    Column {
                        SmallTitle(text = "书架与扩展")
                        Card(modifier = Modifier.fillMaxWidth()) {
                            ArrowPreference(
                                title = "分类管理",
                                summary = if (categoriesCount > 0) "$categoriesCount 个自定义分类" else "新建与管理书架分组",
                                startAction = { ProfileMenuIcon(AppIcons.Tags) },
                                onClick = onOpenCategories,
                            )
                            ArrowPreference(
                                title = "插件管理",
                                summary = if (pluginsCount > 0) "$pluginsCount 个已安装图源" else "安装、启用与登录图源插件",
                                startAction = { ProfileMenuIcon(AppIcons.Plugin) },
                                onClick = onOpenPlugins,
                            )
                        }
                    }
                }

                item(key = "system-group") {
                    Column {
                        SmallTitle(text = "应用")
                        Card(modifier = Modifier.fillMaxWidth()) {
                            ArrowPreference(
                                title = "存储管理",
                                summary = "$rootsCount 个本地目录 · ${formatBytes(cacheSummary.totalSizeBytes)} 缓存",
                                startAction = { ProfileMenuIcon(AppIcons.Storage) },
                                onClick = onOpenStorage,
                            )
                            ArrowPreference(
                                title = "应用设置",
                                summary = "主题、导航栏、阅读器与隐私",
                                startAction = { ProfileMenuIcon(AppIcons.Settings) },
                                onClick = onOpenSettings,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileBrandHeader(
    platformName: String,
    incognitoMode: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Miori",
                style = MiuixTheme.textStyles.title2,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSurface,
            )
            if (incognitoMode) {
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

@Composable
private fun ReadingOverviewCard(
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
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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

            ReadingMetrics(
                metrics = listOf(
                    "今日阅读" to formatReadingDuration(todaySeconds),
                    "累计阅读" to formatReadingDuration(overview.totalReadingSecondsAllTime),
                    "书架藏书" to "${overview.totalLibraryMedia} 部",
                    "已读章节" to "${overview.totalReadChapters} 话",
                ),
            )
        }
    }
}

@Composable
private fun ProfileMenuIcon(icon: ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MiuixTheme.colorScheme.onSurfaceSecondary,
        modifier = Modifier
            .padding(end = 14.dp)
            .size(22.dp),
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
