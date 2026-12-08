package com.miori.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import com.miori.core.ui.layout.CoverGridDefaults
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.ui.theme.AppStroke
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs

val MediaCoverCornerRadius = AppRadius.cover
val MediaCoverShape = RoundedCornerShape(MediaCoverCornerRadius)

private data class CoverPlaceholderPalette(
    val topColor: Color,
    val bottomColor: Color,
    val spineColor: Color,
    val titleColor: Color,
)

private val LightCoverPalettes = listOf(
    CoverPlaceholderPalette(Color(0xFFE7EEF6), Color(0xFFD6E2F0), Color(0xFF90AED2), Color(0xFF283A52)),
    CoverPlaceholderPalette(Color(0xFFECEAE6), Color(0xFFDDD8D0), Color(0xFFA89F91), Color(0xFF3E3830)),
    CoverPlaceholderPalette(Color(0xFFE6EFEA), Color(0xFFD2E4DA), Color(0xFF83B198), Color(0xFF244133)),
    CoverPlaceholderPalette(Color(0xFFF3ECE8), Color(0xFFE7DBD4), Color(0xFFC29C89), Color(0xFF4B3228)),
    CoverPlaceholderPalette(Color(0xFFECEBF5), Color(0xFFDBD9EC), Color(0xFF9C96C6), Color(0xFF312D4E)),
    CoverPlaceholderPalette(Color(0xFFF2EEE3), Color(0xFFE5DEC9), Color(0xFFB8A679), Color(0xFF453D28)),
)

private val DarkCoverPalettes = listOf(
    CoverPlaceholderPalette(Color(0xFF202A37), Color(0xFF171F29), Color(0xFF476385), Color(0xFFD9E4F2)),
    CoverPlaceholderPalette(Color(0xFF2B2825), Color(0xFF1F1D1A), Color(0xFF6B6257), Color(0xFFE5DFD5)),
    CoverPlaceholderPalette(Color(0xFF1E2B25), Color(0xFF16201B), Color(0xFF466F5B), Color(0xFFD5E8DD)),
    CoverPlaceholderPalette(Color(0xFF302420), Color(0xFF221A17), Color(0xFF7B5446), Color(0xFFEBD9D1)),
    CoverPlaceholderPalette(Color(0xFF252333), Color(0xFF1B1926), Color(0xFF5D5787), Color(0xFFDFDDF0)),
    CoverPlaceholderPalette(Color(0xFF2E2A20), Color(0xFF221F17), Color(0xFF756743), Color(0xFFE9E2CF)),
)

/**
 * Standard rounded-corner book/comic cover surface with a muted typographic spine placeholder on
 * missing or failed image loads and a crisp hairline border.
 */
@Composable
fun MediaCoverImage(
    coverModel: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    aspectRatio: Float = CoverGridDefaults.standardAspectRatio,
    cornerRadius: Dp = MediaCoverCornerRadius,
    placeholderTitle: String? = contentDescription,
    placeholderSeed: String? = null,
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    var imageFailed by remember(coverModel) { mutableStateOf(coverModel == null) }
    var imageLoaded by remember(coverModel) { mutableStateOf(false) }
    val isDark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    val displayTitle = placeholderTitle?.trim().orEmpty()
    val seedKey = (placeholderSeed ?: displayTitle).ifEmpty { "default" }
    val palette = remember(seedKey, isDark) {
        val list = if (isDark) DarkCoverPalettes else LightCoverPalettes
        list[abs(seedKey.hashCode()) % list.size]
    }

    Box(
        modifier = modifier
            .aspectRatio(aspectRatio)
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(palette.topColor, palette.bottomColor)),
            )
            .border(AppStroke.subtle, MiuixTheme.colorScheme.outline.copy(alpha = 0.24f), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (!imageLoaded || imageFailed) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(AppSpacing.xs)
                    .background(palette.spineColor.copy(alpha = 0.65f)),
            )
            if (displayTitle.isNotEmpty()) {
                Text(
                    text = displayTitle,
                    style = MiuixTheme.textStyles.footnote1,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.titleColor,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = AppSpacing.m, end = AppSpacing.tight, top = AppSpacing.m, bottom = AppSpacing.m),
                )
            } else {
                Icon(
                    imageVector = AppIcons.Book,
                    contentDescription = null,
                    tint = palette.titleColor.copy(alpha = 0.55f),
                    modifier = Modifier.size(AppSize.largeToolbarIcon),
                )
            }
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
