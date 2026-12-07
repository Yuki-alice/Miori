package com.miori.core.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.miori.core.ui.theme.MiuixSpacing
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults

/**
 * Standard compact tag/chip pill adhering to Miuix guidelines (`10.dp` H / `6.dp` V padding,
 * optional `16.dp` leading icon, `4.dp` gap, and press feedback only when interactive).
 */
@Composable
fun AppTagPill(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val bgColor = if (highlighted) {
        MiuixTheme.colorScheme.primaryContainer
    } else {
        MiuixTheme.colorScheme.surfaceContainerHigh
    }
    val fgColor = if (highlighted) {
        MiuixTheme.colorScheme.onPrimaryContainer
    } else {
        MiuixTheme.colorScheme.onSurface
    }
    val shape = RoundedCornerShape(8.dp)

    if (onClick != null) {
        Card(
            modifier = modifier,
            cornerRadius = 8.dp,
            insideMargin = PaddingValues(
                horizontal = MiuixSpacing.TagHorizontalPadding,
                vertical = MiuixSpacing.TagVerticalPadding,
            ),
            colors = CardDefaults.defaultColors(color = bgColor, contentColor = fgColor),
            pressFeedbackType = PressFeedbackType.Sink,
            showIndication = true,
            onClick = onClick,
        ) {
            TagPillContent(label = label, icon = icon, fgColor = fgColor)
        }
    } else {
        Box(
            modifier = modifier
                .clip(shape)
                .background(bgColor)
                .padding(
                    horizontal = MiuixSpacing.TagHorizontalPadding,
                    vertical = MiuixSpacing.TagVerticalPadding,
                ),
            contentAlignment = Alignment.Center,
        ) {
            TagPillContent(label = label, icon = icon, fgColor = fgColor)
        }
    }
}

@Composable
private fun TagPillContent(
    label: String,
    icon: ImageVector?,
    fgColor: androidx.compose.ui.graphics.Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MiuixSpacing.TagIconGap),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(MiuixSpacing.TagIconSize),
            )
        }
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.Medium,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Subtle pulsing placeholder surface for media covers and shelf loading states.
 */
@Composable
fun ShimmerPlaceholder(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = MediaCoverCornerRadius,
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val fraction by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shimmerFraction",
    )
    val base = MiuixTheme.colorScheme.surfaceContainerHigh
    val peak = MiuixTheme.colorScheme.surfaceVariant
    val color = lerp(base, peak, fraction)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(color),
    )
}

@Composable
fun CoverCardSkeleton(
    cardWidth: Dp = 116.dp,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.width(cardWidth)) {
        ShimmerPlaceholder(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f),
            cornerRadius = MediaCoverCornerRadius,
        )
        Spacer(Modifier.height(6.dp))
        ShimmerPlaceholder(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .height(14.dp),
            cornerRadius = 4.dp,
        )
        Spacer(Modifier.height(4.dp))
        ShimmerPlaceholder(
            modifier = Modifier
                .fillMaxWidth(0.56f)
                .height(12.dp),
            cornerRadius = 4.dp,
        )
    }
}

@Composable
fun ExploreShelfSkeleton(
    cardWidth: Dp = 116.dp,
    itemCount: Int = 5,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ShimmerPlaceholder(modifier = Modifier.size(22.dp), cornerRadius = 6.dp)
            ShimmerPlaceholder(modifier = Modifier.width(120.dp).height(16.dp), cornerRadius = 4.dp)
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            userScrollEnabled = false,
        ) {
            items(itemCount) {
                CoverCardSkeleton(cardWidth = cardWidth)
            }
        }
    }
}

/**
 * Standard Miuix dialog two-button action row: Cancel then Confirm (`20.dp` gap, equal weights).
 */
@Composable
fun AppDialogActionRow(
    cancelText: String,
    confirmText: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MiuixSpacing.DialogActionGap),
    ) {
        TextButton(
            text = cancelText,
            onClick = onCancel,
            colors = ButtonDefaults.textButtonColors(),
            modifier = Modifier.weight(1f),
        )
        TextButton(
            text = confirmText,
            onClick = onConfirm,
            enabled = confirmEnabled,
            colors = ButtonDefaults.textButtonColorsPrimary(),
            modifier = Modifier.weight(1f),
        )
    }
}
