package com.miori.shared.di

import com.miori.core.database.AppDatabase
import com.miori.core.database.DatabaseDriverFactory
import com.miori.core.database.PlatformDatabaseContext
import com.miori.core.database.createAppDatabase
import com.miori.core.database.repository.LibraryRepository
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.network.PersistentCookieStore
import com.miori.core.network.PlatformNetworkContext
import com.miori.core.network.createCookiePersistence
import com.miori.core.webview.PlatformWebViewContext
import com.miori.core.webview.WebViewBroker
import com.miori.core.webview.createPlatformWebViewBroker
import com.miori.feature.comic.local.LocalFileAccessor
import com.miori.feature.comic.local.PlatformFileContext
import com.miori.feature.comic.local.ScanLocalLibraryUseCase
import com.miori.feature.comic.reader.ComicReaderViewModel
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.shared.detail.ComicDetailViewModel
import com.miori.shared.library.LibraryViewModel
import com.miori.shared.shell.AppShellViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

data class PlatformDescriptor(val name: String)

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

    single { createCookiePersistence(get()) }
    single { PersistentCookieStore(get()) }
    single { ManagedNetworkClient(cookieStore = get()) }
    single<WebViewBroker> { createPlatformWebViewBroker(get()) }
    single { ExecutePluginWithRecoveryUseCase(get(), get()) }

    single { LocalFileAccessor(get()) }
    single { ScanLocalLibraryUseCase(get(), get()) }

    viewModelOf(::AppShellViewModel)
    viewModelOf(::LibraryViewModel)
    viewModel { (mediaId: String) -> ComicDetailViewModel(mediaId, get()) }
    viewModel { (mediaId: String, chapterId: String) ->
        ComicReaderViewModel(mediaId, chapterId, get(), get())
    }
}
