package com.miori.core.database.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import com.miori.core.database.AppDatabase
import com.miori.core.model.ContractJson
import com.miori.core.model.ImageRequest
import com.miori.core.model.MediaType
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

data class DailyReadingStat(
    val dateKey: String,
    val durationSeconds: Long,
)

data class MediaReadingStat(
    val mediaId: String,
    val title: String,
    val coverUri: String?,
    val coverRequest: ImageRequest?,
    val mediaType: MediaType,
    val sourceId: String,
    val durationSeconds: Long,
    val lastReadAt: Long,
)

data class MediaReadingRecordSummary(
    val totalSeconds: Long = 0L,
    val activeDays: Int = 0,
    val lastSessionAt: Long? = null,
)

data class ReadingPeriodStats(
    val totalSeconds: Long = 0L,
    val activeDays: Int = 0,
    val dailyTotals: List<DailyReadingStat> = emptyList(),
    val mediaBreakdown: List<MediaReadingStat> = emptyList(),
)

data class LibraryOverviewStats(
    val totalLibraryMedia: Int = 0,
    val comicCount: Int = 0,
    val novelCount: Int = 0,
    val completedMediaCount: Int = 0,
    val totalReadChapters: Long = 0L,
    val totalChapters: Long = 0L,
    val totalReadingSecondsAllTime: Long = 0L,
    val topTags: List<Pair<String, Int>> = emptyList(),
)

class ReadingStatsRepository(
    private val database: AppDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val queries get() = database.appDatabaseQueries

    suspend fun recordDuration(
        mediaId: String,
        deltaSeconds: Long,
        nowMs: Long = Clock.System.now().toEpochMilliseconds(),
        dateKey: String = localDateKey(nowMs),
    ) {
        if (deltaSeconds <= 0L) return
        withContext(ioDispatcher) {
            queries.recordReadingSession(
                media_id = mediaId,
                date_key = dateKey,
                updated_at = nowMs,
                delta_seconds = deltaSeconds,
            )
        }
    }

    fun observeMediaReadingRecord(mediaId: String): Flow<MediaReadingRecordSummary> =
        queries.selectReadingRecordForMedia(mediaId)
            .asFlow()
            .mapToOne(ioDispatcher)
            .map { row ->
                MediaReadingRecordSummary(
                    totalSeconds = row.total_seconds ?: 0L,
                    activeDays = row.active_days.toInt(),
                    lastSessionAt = row.last_session_at,
                )
            }

    fun observePeriodStats(startDateKey: String, endDateKey: String): Flow<ReadingPeriodStats> = combine(
        queries.selectDailyTotalsBetween(startDateKey, endDateKey)
            .asFlow()
            .mapToList(ioDispatcher),
        queries.selectMediaReadingStatsBetween(startDateKey, endDateKey)
            .asFlow()
            .mapToList(ioDispatcher),
    ) { dailyRows, mediaRows ->
        val dailyTotals = dailyRows.map {
            DailyReadingStat(dateKey = it.date_key, durationSeconds = it.total_seconds)
        }
        val mediaBreakdown = mediaRows.map { row ->
            MediaReadingStat(
                mediaId = row.media_id,
                title = row.title,
                coverUri = row.cover_uri,
                coverRequest = row.cover_request_json?.let { raw ->
                    runCatching { ContractJson.decodeFromString<ImageRequest>(raw) }.getOrNull()
                },
                mediaType = runCatching { MediaType.valueOf(row.media_type) }.getOrDefault(MediaType.COMIC),
                sourceId = row.source_id,
                durationSeconds = row.total_seconds,
                lastReadAt = row.last_read_at,
            )
        }
        ReadingPeriodStats(
            totalSeconds = dailyTotals.sumOf { it.durationSeconds },
            activeDays = dailyTotals.count { it.durationSeconds > 0L },
            dailyTotals = dailyTotals,
            mediaBreakdown = mediaBreakdown,
        )
    }

    fun observeOverviewStats(): Flow<LibraryOverviewStats> = combine(
        queries.selectLibraryOverviewRows()
            .asFlow()
            .mapToList(ioDispatcher),
        queries.selectTotalReadingSecondsAllTime()
            .asFlow()
            .mapToOne(ioDispatcher),
    ) { rows, totalSecondsAllTime ->
        var comicCount = 0
        var novelCount = 0
        var completedMediaCount = 0
        var totalReadChapters = 0L
        var totalChapters = 0L
        val tagCounts = linkedMapOf<String, Int>()

        for (row in rows) {
            val type = runCatching { MediaType.valueOf(row.media_type) }.getOrDefault(MediaType.COMIC)
            if (type == MediaType.NOVEL) novelCount++ else comicCount++
            totalChapters += row.total_chapters
            totalReadChapters += row.read_chapters
            if (row.total_chapters > 0L && row.read_chapters >= row.total_chapters) {
                completedMediaCount++
            }
            val tags = runCatching { ContractJson.decodeFromString<List<String>>(row.tags_json) }.getOrDefault(emptyList())
            for (tag in tags) {
                val trimmed = tag.trim()
                if (trimmed.isNotEmpty()) {
                    tagCounts[trimmed] = (tagCounts[trimmed] ?: 0) + 1
                }
            }
        }

        val topTags = tagCounts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(5)
            .map { it.key to it.value }

        LibraryOverviewStats(
            totalLibraryMedia = rows.size,
            comicCount = comicCount,
            novelCount = novelCount,
            completedMediaCount = completedMediaCount,
            totalReadChapters = totalReadChapters,
            totalChapters = totalChapters,
            totalReadingSecondsAllTime = totalSecondsAllTime,
            topTags = topTags,
        )
    }

    companion object {
        fun localDateKey(epochMillis: Long = Clock.System.now().toEpochMilliseconds()): String =
            Instant.fromEpochMilliseconds(epochMillis)
                .toLocalDateTime(TimeZone.currentSystemDefault())
                .date
                .toString()
    }
}
