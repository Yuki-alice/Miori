package com.miori.core.model

interface ChapterCommentsProvider {
    suspend fun loadChapterComments(
        sourceId: String,
        externalMediaId: String,
        externalChapterId: String,
        mediaType: MediaType,
        page: Int = 1,
    ): List<Comment>
}
