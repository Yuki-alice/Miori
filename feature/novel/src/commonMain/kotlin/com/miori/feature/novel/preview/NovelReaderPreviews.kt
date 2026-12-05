package com.miori.feature.novel.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.ChapterStorageType
import com.miori.core.database.repository.NovelPreferences
import com.miori.core.database.repository.NovelReadingMode
import com.miori.core.database.repository.NovelTheme
import com.miori.core.model.NovelBlock
import com.miori.feature.novel.reader.NovelReaderScreen
import com.miori.feature.novel.reader.NovelReaderState
import kotlinx.coroutines.flow.emptyFlow
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

private fun sampleNovelState(
    theme: NovelTheme,
    mode: NovelReadingMode,
    showSettings: Boolean = false,
): NovelReaderState = NovelReaderState(
    mediaId = "preview-novel-1",
    mediaTitle = "星海编年史 · Chronicle of Stars",
    isRemoteMedia = true,
    chapters = listOf(
        ChapterRecord(
            id = "n-ch-1",
            mediaId = "preview-novel-1",
            externalId = "nov-1",
            title = "第一章 静默信标",
            groupName = "第一卷",
            chapterNumber = 1.0,
            publishedAt = null,
            scanlator = null,
            pageCount = 1,
            sortIndex = 0,
            lastPageRead = 0,
            isRead = false,
            readAt = null,
            localPath = null,
            storageType = ChapterStorageType.REMOTE,
        ),
    ),
    currentChapterIndex = 0,
    blocks = listOf(
        NovelBlock.Heading(1, "第一章 静默信标"),
        NovelBlock.Paragraph(
            "深空港的弧形舷窗外，无数微小冰晶正顺着引力梯度缓慢漂流。观测台上的蓝光投影每十二秒刷新一次星图坐标。",
        ),
        NovelBlock.Divider,
        NovelBlock.Paragraph(
            "林澈合上航海日志，指尖在金属桌沿轻轻敲了两下。控制台左下角的离线缓存灯已经转绿，所有测绘资料全部校验完成。",
        ),
    ),
    notes = "护眼主题与翻页样式预览",
    totalChars = 120,
    currentCharOffset = 30,
    isLoading = false,
    preferences = NovelPreferences(
        readingMode = mode,
        theme = theme,
        fontSizeSp = 18,
    ),
    showHud = showSettings,
    showSettingsSheet = showSettings,
)

@Preview
@Composable
private fun NovelReaderSepiaScrollPreview() {
    MiuixTheme(controller = ThemeController(ColorSchemeMode.Light)) {
        NovelReaderScreen(
            state = sampleNovelState(NovelTheme.SEPIA, NovelReadingMode.SCROLL, showSettings = false),
            effects = emptyFlow(),
            onAction = {},
            onBack = {},
        )
    }
}

@Preview
@Composable
private fun NovelReaderAmoledSettingsPreview() {
    MiuixTheme(controller = ThemeController(ColorSchemeMode.Dark)) {
        NovelReaderScreen(
            state = sampleNovelState(NovelTheme.AMOLED, NovelReadingMode.PAGED, showSettings = true),
            effects = emptyFlow(),
            onAction = {},
            onBack = {},
        )
    }
}
