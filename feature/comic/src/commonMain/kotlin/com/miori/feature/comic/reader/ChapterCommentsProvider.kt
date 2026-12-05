package com.miori.feature.comic.reader

import com.miori.core.model.Comment
import com.miori.core.model.PageRequest

interface ChapterCommentsProvider {
    suspend fun loadChapterComments(
        sourceId: String,
        externalMediaId: String,
        externalChapterId: String,
        page: Int = 1,
    ): List<Comment>
}
