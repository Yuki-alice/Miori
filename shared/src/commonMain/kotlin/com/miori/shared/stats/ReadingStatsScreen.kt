package com.miori.shared.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miori.core.database.repository.MediaReadingStat
import com.miori.core.model.ImageRequest
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.MediaCoverImage
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.effect.tabrow.AdaptiveTabRow
import com.miori.feature.comic.local.LocalComicPageSource
import com.miori.shared.profile.formatReadingDuration
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Recent
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
fun ReadingStatsScreen(
    state: ReadingStatsUiState,
    contentPadding: PaddingValues,
    onAction: (ReadingStatsAction) -> Unit,
    onOpenDetail: (mediaId: String) -> Unit,
) {
    val maxBookSeconds = remember(state.periodStats.mediaBreakdown) {
        state.periodStats.mediaBreakdown.maxOfOrNull { it.durationSeconds }?.coerceAtLeast(1L) ?: 1L
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val listColumns = if (maxWidth >= 820.dp) 2 else 1

        LazyVerticalGrid(
            columns = GridCells.Fixed(listColumns),
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxSize()
                .appVerticalScroll(),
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
            item(span = { GridItemSpan(maxLineSpan) }, key = "period-tabs") {
                val periods = StatsPeriod.entries
                AdaptiveTabRow(
                    tabs = periods.map { it.label },
                    selectedTabIndex = periods.indexOf(state.selectedPeriod).coerceAtLeast(0),
                    onTabSelected = { idx -> onAction(ReadingStatsAction.SelectPeriod(periods[idx])) },
                    contentPadding = 0.dp,
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }, key = "period-summary") {
                Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "${state.selectedPeriod.label}阅读概览",
                            style = MiuixTheme.textStyles.headline2,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            StatsKpiItem(
                                label = "${state.selectedPeriod.label}时长",
                                value = formatReadingDuration(state.periodStats.totalSeconds),
                                modifier = Modifier.weight(1f),
                            )
                            StatsKpiItem(
                                label = "活跃天数",
                                value = "${state.periodStats.activeDays} 天",
                                modifier = Modifier.weight(1f),
                            )
                            StatsKpiItem(
                                label = "累计总时长",
                                value = formatReadingDuration(state.overview.totalReadingSecondsAllTime),
                                modifier = Modifier.weight(1f),
                            )
                            StatsKpiItem(
                                label = "已读章节",
                                value = "${state.overview.totalReadChapters}/${state.overview.totalChapters}",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            if (state.selectedPeriod != StatsPeriod.DAY && state.chartBars.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "daily-chart") {
                    DailyReadingChartCard(bars = state.chartBars)
                }
            }

            if (state.overview.topTags.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "top-tags") {
                    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "藏书题材偏好",
                                style = MiuixTheme.textStyles.headline2,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val maxTagCount = state.overview.topTags.maxOf { it.second }.coerceAtLeast(1)
                            state.overview.topTags.forEach { (tag, count) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = tag,
                                        style = MiuixTheme.textStyles.body2,
                                        modifier = Modifier.width(84.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MiuixTheme.colorScheme.surfaceVariant),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth((count.toFloat() / maxTagCount.toFloat()).coerceIn(0.06f, 1f))
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(MiuixTheme.colorScheme.primary),
                                        )
                                    }
                                    Text(
                                        text = "$count 部",
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }, key = "breakdown-title") {
                SmallTitle(
                    text = "${state.selectedPeriod.label}阅读书目明细 (${state.periodStats.mediaBreakdown.size})",
                )
            }

            if (state.periodStats.mediaBreakdown.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "empty-breakdown") {
                    AppEmptyState(
                        title = "${state.selectedPeriod.label}暂无阅读记录",
                        description = "在漫画或小说阅读器内停留并翻页后，将自动统计每日与单本阅读时长。",
                        icon = MiuixIcons.Recent,
                    )
                }
            } else {
                items(
                    items = state.periodStats.mediaBreakdown,
                    key = { it.mediaId },
                ) { stat ->
                    MediaBreakdownCard(
                        stat = stat,
                        maxDurationSeconds = maxBookSeconds,
                        onClick = { onOpenDetail(stat.mediaId) },
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsKpiItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier.height(26.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = value,
                style = MiuixTheme.textStyles.headline2,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
        )
    }
}

@Composable
private fun DailyReadingChartCard(bars: List<DailyChartBar>) {
    val hasAnyData = remember(bars) { bars.any { it.durationSeconds > 0L } }
    val maxSeconds = remember(bars) { bars.maxOfOrNull { it.durationSeconds }?.coerceAtLeast(60L) ?: 60L }
    val showEveryNth = if (bars.size > 10) 5 else 1

    Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "每日阅读分布",
                    style = MiuixTheme.textStyles.headline2,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "峰值 ${formatReadingDuration(bars.maxOfOrNull { it.durationSeconds } ?: 0L)}",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(if (bars.size > 14) 3.dp else 8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    bars.forEach { bar ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            val barModifier = if (bar.durationSeconds > 0L) {
                                val fraction = (bar.durationSeconds.toFloat() / maxSeconds.toFloat()).coerceIn(0.08f, 1f)
                                Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(fraction)
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                            }
                            Box(
                                modifier = barModifier
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                    .background(
                                        if (bar.durationSeconds > 0L) {
                                            MiuixTheme.colorScheme.primary
                                        } else {
                                            MiuixTheme.colorScheme.outline.copy(alpha = 0.25f)
                                        },
                                    ),
                            )
                        }
                    }
                }
                if (!hasAnyData) {
                    Text(
                        text = "该周期暂无阅读时长",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                bars.forEachIndexed { idx, bar ->
                    val label = if (idx == 0 || idx == bars.lastIndex || idx % showEveryNth == 0) {
                        bar.shortLabel
                    } else {
                        ""
                    }
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaBreakdownCard(
    stat: MediaReadingStat,
    maxDurationSeconds: Long,
    onClick: () -> Unit,
) {
    val coverModel: Any? = remember(stat.mediaId, stat.coverUri, stat.coverRequest, stat.sourceId) {
        when {
            stat.coverRequest != null -> stat.coverRequest
            stat.sourceId == "local" && !stat.coverUri.isNullOrBlank() -> LocalComicPageSource.FilePage(stat.coverUri!!)
            !stat.coverUri.isNullOrBlank() -> ImageRequest(url = stat.coverUri!!)
            else -> null
        }
    }
    val progress = (stat.durationSeconds.toFloat() / maxDurationSeconds.toFloat()).coerceIn(0.04f, 1f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(12.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MediaCoverImage(
                coverModel = coverModel,
                contentDescription = stat.title,
                modifier = Modifier.width(48.dp),
                cornerRadius = 8.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stat.title,
                        style = MiuixTheme.textStyles.body1,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatReadingDuration(stat.durationSeconds),
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.primary,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MiuixTheme.colorScheme.surfaceVariant),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MiuixTheme.colorScheme.primary),
                    )
                }
            }
        }
    }
}
