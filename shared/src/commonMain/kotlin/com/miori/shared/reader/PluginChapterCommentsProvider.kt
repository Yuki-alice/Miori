package com.miori.shared.reader

import com.miori.core.model.ChapterCommentsProvider
import com.miori.core.model.MediaType
import com.miori.core.model.PageRequest
import com.miori.plugin.engine.ExecutePluginWithRecoveryUseCase
import com.miori.plugin.engine.PluginManager

internal class PluginChapterCommentsProvider(
    private val pluginManager: PluginManager,
    private val recovery: ExecutePluginWithRecoveryUseCase,
) : ChapterCommentsProvider {
    override suspend fun loadChapterComments(
        sourceId: String,
        externalMediaId: String,
        externalChapterId: String,
        mediaType: MediaType,
        page: Int,
    ) = recovery {
        val session = pluginManager.getSession(sourceId)
        val request = PageRequest(page = page)
        if (session.hasMethod("getChapterComments")) {
            session.getChapterComments(externalMediaId, externalChapterId, request).items
        } else {
            session.getComments(externalMediaId, mediaType, request).items
        }
    }
}
