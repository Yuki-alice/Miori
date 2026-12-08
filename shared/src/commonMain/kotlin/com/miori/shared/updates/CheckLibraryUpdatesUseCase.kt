package com.miori.shared.updates

import androidx.compose.runtime.Immutable
import com.miori.core.database.repository.AppSettingsRepository
import com.miori.core.database.repository.LibraryRepository
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.PluginManager
import com.miori.shared.download.ChapterDownloadManager
import com.miori.shared.download.NetworkConnectivityChecker
import com.miori.shared.resources.Res
import com.miori.shared.resources.updates_check_failed
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import org.jetbrains.compose.resources.getString

@Immutable
data class LibraryUpdateProgress(
    val total: Int = 0,
    val completed: Int = 0,
    val currentTitle: String? = null,
    val newChaptersCount: Int = 0,
    val failures: List<Pair<String, String>> = emptyList(),
    val isRunning: Boolean = false,
)

data class LibraryUpdateSummary(
    val checkedCount: Int,
    val newChaptersCount: Int,
    val failures: List<Pair<String, String>>,
    val autoQueuedCount: Int = 0,
)

/**
 * Checks remote in-library media against installed plugins using bounded concurrency,
 * records newly discovered chapters with preserved `discovered_at` timestamps, and
 * optionally enqueues new chapters for offline download according to app settings.
 */
class CheckLibraryUpdatesUseCase(
    private val libraryRepository: LibraryRepository,
    private val pluginManager: PluginManager,
    private val recoveryUseCase: ExecutePluginWithRecoveryUseCase,
    private val appSettingsRepository: AppSettingsRepository? = null,
    private val downloadManager: ChapterDownloadManager? = null,
    private val connectivityChecker: NetworkConnectivityChecker? = null,
) {
    suspend fun execute(
        categoryId: String? = null,
        maxConcurrency: Int = 3,
        onProgress: (LibraryUpdateProgress) -> Unit = {},
    ): LibraryUpdateSummary = coroutineScope {
        val targets = libraryRepository.getRemoteLibraryMedia(categoryId)
        if (targets.isEmpty()) {
            val done = LibraryUpdateProgress(total = 0, completed = 0, isRunning = false)
            onProgress(done)
            return@coroutineScope LibraryUpdateSummary(0, 0, emptyList())
        }

        val settings = appSettingsRepository?.getSettings()
        val shouldAutoDownload = settings?.autoDownloadOnUpdate == true &&
            downloadManager != null &&
            (!settings.autoDownloadWifiOnly || connectivityChecker?.isUnmeteredOrWifi() != false)

        val semaphore = Semaphore(maxConcurrency.coerceAtLeast(1))
        val mutex = Mutex()
        var completed = 0
        var newChapters = 0
        var autoQueued = 0
        val failures = mutableListOf<Pair<String, String>>()

        onProgress(
            LibraryUpdateProgress(
                total = targets.size,
                completed = 0,
                currentTitle = targets.first().title,
                isRunning = true,
            ),
        )

        targets.map { media ->
            async {
                semaphore.withPermit {
                    val result = runCatching {
                        val detail = recoveryUseCase {
                            pluginManager.getSession(media.sourceId)
                                .getDetail(media.externalId, media.mediaType)
                        }
                        val synced = libraryRepository.syncRemoteMediaDetail(media.sourceId, detail)
                        if (shouldAutoDownload && synced.newChapters.isNotEmpty()) {
                            downloadManager?.enqueueChapters(
                                mediaId = media.id,
                                chapterIds = synced.newChapters.map { it.id },
                            )
                        }
                        synced
                    }
                    mutex.withLock {
                        completed++
                        result.onSuccess { synced ->
                            newChapters += synced.newChapters.size
                            if (shouldAutoDownload) {
                                autoQueued += synced.newChapters.size
                            }
                        }.onFailure { err ->
                            failures += media.title to (err.message ?: getString(Res.string.updates_check_failed))
                        }
                        onProgress(
                            LibraryUpdateProgress(
                                total = targets.size,
                                completed = completed,
                                currentTitle = media.title,
                                newChaptersCount = newChapters,
                                failures = failures.toList(),
                                isRunning = completed < targets.size,
                            ),
                        )
                    }
                }
            }
        }.awaitAll()

        LibraryUpdateSummary(
            checkedCount = targets.size,
            newChaptersCount = newChapters,
            failures = failures.toList(),
            autoQueuedCount = autoQueued,
        )
    }
}
