package com.miori.shared.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.LibraryOverviewStats
import com.miori.core.database.repository.MediaReadingStat
import com.miori.core.database.repository.ReadingPeriodStats
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.model.MediaType
import com.miori.core.ui.theme.AppRootTheme
import com.miori.shared.FullScreenSubPage
import com.miori.shared.stats.DailyChartBar
import com.miori.shared.stats.ReadingStatsScreen
import com.miori.shared.stats.ReadingStatsUiState
import com.miori.shared.stats.StatsPeriod
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Preview(name = "阅读统计 · 窄屏", widthDp = 360, heightDp = 800)
@Composable
private fun ReadingStatsNarrowPreview() {
    ReadingStatsPreview(useCompactBar = false)
}

@Preview(name = "阅读统计 · 宽屏", widthDp = 1120, heightDp = 800)
@Composable
private fun ReadingStatsWidePreview() {
    ReadingStatsPreview(useCompactBar = true)
}

@Preview(name = "阅读统计 · 近 30 天无记录", widthDp = 360, heightDp = 800)
@Composable
private fun EmptyReadingStatsPreview() {
    ReadingStatsPreview(
        useCompactBar = false,
        state = ReadingStatsUiState(
            selectedPeriod = StatsPeriod.MONTH,
            chartBars = List(30) { index ->
                val date = "11-" + (index + 1).toString().padStart(2, '0')
                DailyChartBar(dateKey = "2026-$date", shortLabel = date, durationSeconds = 0L)
            },
        ),
    )
}

@Composable
private fun ReadingStatsPreview(useCompactBar: Boolean, state: ReadingStatsUiState = previewReadingStats) {
    AppRootTheme(themeMode = AppThemeMode.LIGHT) {
        FullScreenSubPage(
            title = "阅读统计",
            useCompactBar = useCompactBar,
            blurStyle = TopBarBlurStyle.GAUSSIAN,
            onBack = {},
        ) { pagePadding, backdrop ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                    .background(MiuixTheme.colorScheme.surface),
            ) {
                ReadingStatsScreen(
                    state = state,
                    contentPadding = pagePadding,
                    onAction = {},
                    onOpenDetail = {},
                )
            }
        }
    }
}

private val previewDailyBars = listOf(0L, 1740L, 660L, 3720L, 0L, 960L, 840L).mapIndexed { index, seconds ->
    val date = "12-0${index + 1}"
    DailyChartBar(dateKey = "2026-$date", shortLabel = date, durationSeconds = seconds)
}

private val previewReadingStats = ReadingStatsUiState(
    overview = LibraryOverviewStats(
        totalReadChapters = 326L,
        totalChapters = 1280L,
        totalReadingSecondsAllTime = 521880L,
        topTags = listOf("科幻" to 14, "冒险" to 10, "悬疑" to 6),
    ),
    periodStats = ReadingPeriodStats(
        totalSeconds = previewDailyBars.sumOf { it.durationSeconds },
        activeDays = previewDailyBars.count { it.durationSeconds > 0L },
        mediaBreakdown = listOf(
            previewBook("starlight", "星海漫游记", MediaType.COMIC, 3720L),
            previewBook("moon", "月面邮局的最后一封来信", MediaType.NOVEL, 1980L),
            previewBook("route", "长夜航线", MediaType.COMIC, 1260L),
            previewBook("museum", "雨后博物馆", MediaType.NOVEL, 960L),
        ),
    ),
    chartBars = previewDailyBars,
)

private fun previewBook(id: String, title: String, type: MediaType, seconds: Long) = MediaReadingStat(
    mediaId = id,
    title = title,
    coverUri = null,
    coverRequest = null,
    mediaType = type,
    sourceId = "local",
    durationSeconds = seconds,
    lastReadAt = 1L,
)
