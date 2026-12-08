package com.miori.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.miori.core.ui.resources.Res
import com.miori.core.ui.resources.source_icon_local
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import kotlin.math.abs

@Immutable
data class SourceBadgeInfo(
    val sourceId: String,
    val displayName: String,
    val iconUrl: String? = null,
    val baseUrls: List<String> = emptyList(),
)

/**
 * Resolves the source icon URL according to priority:
 * 1) `"local"` -> `null` (rendered as local folder icon)
 * 2) Explicit `iconUrl` declared in the plugin manifest
 * 3) First valid `http(s)://<host>/favicon.ico` derived from `baseUrls`
 */
fun resolveSourceIconUrl(info: SourceBadgeInfo): String? {
    if (info.sourceId == "local") return null
    val explicit = info.iconUrl?.trim()?.takeIf { it.isNotEmpty() }
    if (explicit != null) return explicit

    for (rawUrl in info.baseUrls) {
        val candidate = extractFaviconUrl(rawUrl)
        if (candidate != null) return candidate
    }
    return null
}

private fun extractFaviconUrl(rawUrl: String): String? {
    val trimmed = rawUrl.trim()
    val scheme = when {
        trimmed.startsWith("https://", ignoreCase = true) -> "https"
        trimmed.startsWith("http://", ignoreCase = true) -> "http"
        else -> return null
    }
    val afterScheme = trimmed.substring(scheme.length + 3)
    val authorityEnd = afterScheme.indexOfAny(charArrayOf('/', '?', '#'))
    val authority = (if (authorityEnd >= 0) afterScheme.substring(0, authorityEnd) else afterScheme).trim()
    if (authority.isEmpty()) return null
    return "$scheme://$authority/favicon.ico"
}

private val FallbackBadgeColors = listOf(
    Color(0xFF3B82F6),
    Color(0xFF0D9488),
    Color(0xFF7C3AED),
    Color(0xFFD97706),
    Color(0xFFE11D48),
    Color(0xFF2563EB),
    Color(0xFF059669),
)

private fun fallbackBadgeColor(sourceId: String): Color {
    val index = abs(sourceId.hashCode()) % FallbackBadgeColors.size
    return FallbackBadgeColors[index]
}

private fun fallbackInitial(info: SourceBadgeInfo): String {
    val raw = info.displayName.ifBlank { info.sourceId }.trim()
    val first = raw.firstOrNull { !it.isWhitespace() } ?: 'S'
    return first.uppercase()
}

/**
 * Compact source emblem rendered on bookshelf covers or source rows.
 * Renders a folder emblem for `"local"`, explicit/favicon icon via Coil when available,
 * and a deterministic colored initial monogram when loading or unavailable.
 */
@Composable
fun SourceIconBadge(
    info: SourceBadgeInfo,
    modifier: Modifier = Modifier,
    size: Dp = AppSize.actionIcon,
) {
    val shape = RoundedCornerShape(AppRadius.badge)
    if (info.sourceId == "local") {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(AppTheme.semantic.badgeMutedBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.Folder,
                contentDescription = info.displayName.ifBlank { stringResource(Res.string.source_icon_local) },
                tint = AppTheme.semantic.badgeMutedFg,
                modifier = Modifier.size(size * 0.65f),
            )
        }
        return
    }

    val iconUrl = remember(info) { resolveSourceIconUrl(info) }
    var imageLoaded by remember(iconUrl) { mutableStateOf(false) }
    var imageFailed by remember(iconUrl) { mutableStateOf(iconUrl == null) }
    val monogramColor = remember(info.sourceId) { fallbackBadgeColor(info.sourceId) }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                if (imageLoaded) AppTheme.semantic.badgeMutedBg else monogramColor.copy(alpha = 0.90f),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (!imageLoaded || imageFailed) {
            Text(
                text = fallbackInitial(info),
                color = Color.White,
                fontSize = (size.value * 0.54f).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
        if (iconUrl != null && !imageFailed) {
            AsyncImage(
                model = iconUrl,
                contentDescription = info.displayName,
                contentScale = ContentScale.Crop,
                onSuccess = { imageLoaded = true },
                onError = {
                    imageLoaded = false
                    imageFailed = true
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(1.5.dp)
                    .clip(RoundedCornerShape(AppRadius.sourceGlyph)),
            )
        }
    }
}
