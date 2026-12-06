package com.miori.shared.di

import com.miori.core.database.AppDatabase
import com.miori.core.database.DatabaseDriverFactory
import com.miori.core.database.PlatformDatabaseContext
import com.miori.core.database.createAppDatabase
import com.miori.core.database.repository.AppSettingsRepository
import com.miori.core.database.repository.DownloadRepository
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.database.repository.PluginRepository
import com.miori.core.database.repository.ReadingStatsRepository
import com.miori.core.model.MediaType
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.network.PersistentCookieStore
import com.miori.core.network.PlatformNetworkContext
import com.miori.core.network.createCookiePersistence
import com.miori.core.webview.PlatformWebViewContext
import com.miori.core.webview.WebViewBroker
import com.miori.core.webview.createPlatformWebViewBroker
import com.miori.feature.browse.explore.ExploreViewModel
import com.miori.feature.browse.hub.BrowseHubViewModel
import com.miori.feature.browse.source.SourceBrowseViewModel
import com.miori.feature.comic.local.LocalFileAccessor
import com.miori.feature.comic.local.PageBytesResolver
import com.miori.feature.comic.local.PageImageExporter
import com.miori.feature.comic.local.PlatformFileContext
import com.miori.feature.comic.local.ScanLocalLibraryUseCase
import com.miori.feature.comic.local.platformDownloadCacheDir
import com.miori.feature.comic.reader.ChapterCommentsProvider
import com.miori.feature.comic.reader.ChapterPageLoader
import com.miori.feature.comic.reader.ComicReaderViewModel
import com.miori.feature.comic.reader.LocalChapterPageLoader
import com.miori.feature.novel.parser.ScanLocalNovelsUseCase
import com.miori.feature.novel.reader.NovelChapterLoader
import com.miori.feature.novel.reader.NovelReaderViewModel
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.HostAppInfo
import com.miori.plugin.engine.PluginManager
import com.miori.shared.detail.ComicDetailViewModel
import com.miori.shared.download.ChapterCbzExporter
import com.miori.shared.download.ChapterDownloadManager
import com.miori.shared.download.NetworkConnectivityChecker
import com.miori.shared.library.LibraryViewModel
import com.miori.shared.reader.CompositeChapterPageLoader
import com.miori.shared.reader.PluginChapterPageLoader
import com.miori.shared.shell.AppShellViewModel
import com.miori.shared.stats.ReadingStatsViewModel
import com.miori.shared.updates.CheckLibraryUpdatesUseCase
import com.miori.shared.updates.UpdatesViewModel
import kotlinx.serialization.json.JsonElement
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

data class PlatformDescriptor(val name: String)

data class SourceBrowseRouteParams(
    val sourceId: String,
    val initialQuery: String? = null,
    val initialFilters: Map<String, JsonElement>? = null,
    val initialChannelKey: String? = null,
)

data class ComicDetailRouteParams(
    val mediaId: String? = null,
    val sourceId: String? = null,
    val externalId: String? = null,
    val mediaType: MediaType = MediaType.COMIC,
)

fun sharedAppModule(
    platformName: String,
    databaseContext: PlatformDatabaseContext,
    fileContext: PlatformFileContext,
    networkContext: PlatformNetworkContext,
    webViewContext: PlatformWebViewContext,
): Module = module {
    single { PlatformDescriptor(platformName) }
    single { databaseContext }
    single { fileContext }
    single { networkContext }
    single { webViewContext }

    single { DatabaseDriverFactory(get()) }
    single<AppDatabase> { createAppDatabase(get()) }
    single { LibraryRepository(get()) }
    single { PluginRepository(get()) }
    single { DownloadRepository(get()) }
    single { AppSettingsRepository(get()) }
    single { ReadingStatsRepository(get()) }

    single { createCookiePersistence(get()) }
    single { PersistentCookieStore(get()) }
    single { ManagedNetworkClient(cookieStore = get()) }
    single<WebViewBroker> { createPlatformWebViewBroker(get()) }
    single { ExecutePluginWithRecoveryUseCase(get(), get()) }
    single { PluginManager(get(), get(), HostAppInfo(platform = platformName)) }

    single { LocalFileAccessor(get()) }
    single { PageBytesResolver(get(), get()) }
    single { PageImageExporter(get()) }
    single { ChapterCbzExporter(get()) }
    single { NetworkConnectivityChecker(get()) }
    single { ScanLocalLibraryUseCase(get(), get()) }
    single { ScanLocalNovelsUseCase(get(), get()) }
    single { com.miori.shared.library.LocalNovelImporter { uri, name -> get<ScanLocalNovelsUseCase>().importFile(uri, name) } }
    single { NovelChapterLoader(get(), get(), get(), get()) }
    single {
        ChapterDownloadManager(
            libraryRepository = get(),
            downloadRepository = get(),
            pluginManager = get(),
            recoveryUseCase = get(),
            networkClient = get(),
            downloadRoot = platformDownloadCacheDir(get()),
        )
    }
    single { CheckLibraryUpdatesUseCase(get(), get(), get(), get(), get(), get()) }
    single { LocalChapterPageLoader(get()) }
    single { PluginChapterPageLoader(get(), get()) }
    single<ChapterPageLoader> { CompositeChapterPageLoader(get(), get(), get()) }
    single<ChapterCommentsProvider> {
        val pluginManager: PluginManager = get()
        val recoveryUseCase: ExecutePluginWithRecoveryUseCase = get()
        object : ChapterCommentsProvider {
            override suspend fun loadChapterComments(
                sourceId: String,
                externalMediaId: String,
                externalChapterId: String,
                page: Int,
            ) = recoveryUseCase {
                val session = pluginManager.getSession(sourceId)
                if (session.hasMethod("getChapterComments")) {
                    session.getChapterComments(
                        mediaId = externalMediaId,
                        chapterId = externalChapterId,
                        req = com.miori.core.model.PageRequest(page = page),
                    ).items
                } else {
                    session.getComments(
                        mediaId = externalMediaId,
                        mediaType = MediaType.COMIC,
                        req = com.miori.core.model.PageRequest(page = page),
                    ).items
                }
            }
        }
    }

    viewModelOf(::AppShellViewModel)
    viewModelOf(::ReadingStatsViewModel)
    viewModel {
        LibraryViewModel(
            libraryRepository = get(),
            scanLocalLibraryUseCase = get(),
            appSettingsRepository = get(),
            downloadRepository = get(),
            localNovelImporter = getOrNull(),
            pluginRepository = getOrNull(),
        )
    }
    viewModelOf(::UpdatesViewModel)
    viewModel {
        ExploreViewModel(
            pluginRepository = get(),
            pluginManager = get(),
            recoveryUseCase = get(),
            appSettingsRepository = get(),
        )
    }
    viewModel {
        BrowseHubViewModel(
            pluginRepository = get(),
            pluginManager = get(),
            recoveryUseCase = get(),
            appSettingsRepository = get(),
        )
    }
    viewModel { (params: SourceBrowseRouteParams) ->
        SourceBrowseViewModel(
            sourceId = params.sourceId,
            initialQuery = params.initialQuery,
            initialFilters = params.initialFilters,
            pluginManager = get(),
            recoveryUseCase = get(),
            initialChannelKey = params.initialChannelKey,
        )
    }
    viewModel { (params: ComicDetailRouteParams) ->
        ComicDetailViewModel(
            initialMediaId = params.mediaId,
            initialSourceId = params.sourceId,
            initialExternalId = params.externalId,
            initialMediaType = params.mediaType,
            libraryRepository = get(),
            downloadRepository = get(),
            downloadManager = get(),
            pluginManager = get(),
            recoveryUseCase = get(),
            cbzExporter = get(),
        )
    }
    viewModel { (mediaId: String, chapterId: String) ->
        val dm: ChapterDownloadManager = get()
        ComicReaderViewModel(
            mediaId = mediaId,
            initialChapterId = chapterId,
            libraryRepository = get(),
            pageLoader = get(),
            appSettingsRepository = get(),
            chapterCommentsProvider = get(),
            pageBytesResolver = get(),
            pageImageExporter = get(),
            onChapterReadAutoCleanup = { completedChapterId ->
                dm.deleteDownloadedChapter(completedChapterId)
            },
            readingStatsRepository = get(),
        )
    }
    viewModel { (mediaId: String, chapterId: String) ->
        NovelReaderViewModel(
            mediaId = mediaId,
            initialChapterId = chapterId,
            libraryRepository = get(),
            chapterLoader = get(),
            appSettingsRepository = get(),
            chapterCommentsProvider = get(),
            readingStatsRepository = get(),
        )
    }
}
