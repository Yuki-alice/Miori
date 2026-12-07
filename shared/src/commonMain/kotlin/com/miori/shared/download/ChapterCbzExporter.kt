package com.miori.shared.download

import com.miori.core.storage.PlatformFileContext
import okio.Path

expect class ChapterCbzExporter(context: PlatformFileContext) {
    /**
     * Packages image files in [chapterDir] into a `.cbz` archive named [suggestedFileName]
     * inside the platform's public downloads folder and returns the output path.
     */
    suspend fun exportChapterDirToCbz(
        chapterDir: Path,
        suggestedFileName: String,
    ): String
}
