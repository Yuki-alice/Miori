package com.miori.shared.stats

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miori.core.database.repository.LibraryOverviewStats
import com.miori.core.database.repository.ReadingPeriodStats
import com.miori.core.database.repository.ReadingStatsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

enum class StatsPeriod(val label: String, val spanDays: Int) {
    DAY("今日", 1),
    WEEK("近 7 天", 7),
    MONTH("近 30 天", 30),
}

@Immutable
data class DailyChartBar(
    val dateKey: String,
    val shortLabel: String,
    val durationSeconds: Long,
)

@Immutable
data class ReadingStatsUiState(
    val selectedPeriod: StatsPeriod = StatsPeriod.WEEK,
    val overview: LibraryOverviewStats = LibraryOverviewStats(),
    val periodStats: ReadingPeriodStats = ReadingPeriodStats(),
    val chartBars: List<DailyChartBar> = emptyList(),
)

sealed interface ReadingStatsAction {
    data class SelectPeriod(val period: StatsPeriod) : ReadingStatsAction
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReadingStatsViewModel(
    private val readingStatsRepository: ReadingStatsRepository,
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(StatsPeriod.WEEK)

    private val periodDataFlow = selectedPeriod.flatMapLatest { period ->
        val tz = TimeZone.currentSystemDefault()
        val endDate = Clock.System.now().toLocalDateTime(tz).date
        val startDate = endDate.minus(period.spanDays - 1, DateTimeUnit.DAY)
        readingStatsRepository.observePeriodStats(
            startDateKey = startDate.toString(),
            endDateKey = endDate.toString(),
        ).combine(selectedPeriod) { stats, p ->
            val totalsByDate = stats.dailyTotals.associateBy { it.dateKey }
            val bars = buildList {
                var cursor = startDate
                while (cursor <= endDate) {
                    val key = cursor.toString()
                    add(
                        DailyChartBar(
                            dateKey = key,
                            shortLabel = key.substring(5),
                            durationSeconds = totalsByDate[key]?.durationSeconds ?: 0L,
                        ),
                    )
                    cursor = cursor.plus(1, DateTimeUnit.DAY)
                }
            }
            Triple(p, stats, bars)
        }
    }

    val state: StateFlow<ReadingStatsUiState> = combine(
        readingStatsRepository.observeOverviewStats(),
        periodDataFlow,
    ) { overview, (period, periodStats, bars) ->
        ReadingStatsUiState(
            selectedPeriod = period,
            overview = overview,
            periodStats = periodStats,
            chartBars = bars,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReadingStatsUiState(),
    )

    fun onAction(action: ReadingStatsAction) {
        when (action) {
            is ReadingStatsAction.SelectPeriod -> {
                selectedPeriod.update { action.period }
            }
        }
    }
}
