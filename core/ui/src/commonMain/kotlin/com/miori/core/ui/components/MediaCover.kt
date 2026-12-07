package com.miori.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.theme.MiuixTheme

val MediaCoverCornerRadius = 9.dp
val MediaCoverShape = RoundedCornerShape(MediaCoverCornerRadius)

/**
 * Standard rounded-corner book/comic cover surface with subtle placeholder state on missing or
 * failed image loads.
 */
@Composable
fun MediaCoverImage(
    coverModel: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    aspectRatio: Float = 0.72f,
    cornerRadius: Dp = MediaCoverCornerRadius,
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    var imageFailed by remember(coverModel) { mutableStateOf(coverModel == null) }
    var imageLoaded by remember(coverModel) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .aspectRatio(aspectRatio)
            .clip(shape)
            .background(MiuixTheme.colorScheme.surfaceVariant)
            .border(0.5.dp, MiuixTheme.colorScheme.outline.copy(alpha = 0.24f), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (!imageLoaded || imageFailed) {
            Icon(
                imageVector = AppIcons.Image,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.55f),
                modifier = Modifier.size(28.dp),
            )
        }
        if (coverModel != null && !imageFailed) {
            AsyncImage(
                model = coverModel,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onSuccess = { imageLoaded = true },
                onError = {
                    imageLoaded = false
                    imageFailed = true
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
