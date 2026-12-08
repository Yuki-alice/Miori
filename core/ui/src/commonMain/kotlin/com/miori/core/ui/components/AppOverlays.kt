package com.miori.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.miori.core.ui.resources.Res
import com.miori.core.ui.resources.ui_close
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.ui.theme.AppStroke
import com.miori.core.ui.theme.AppTheme
import com.miori.core.ui.theme.MiuixSpacing
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/**
 * Shared bottom sheet built on Miuix [OverlayBottomSheet].
 * Must remain composed inside an ancestor Miuix `Scaffold` (toggle via [show]).
 */
@Composable
fun AppBottomSheet(
    show: Boolean,
    title: String,
    onDismissRequest: () -> Unit,
    onDismissFinished: (() -> Unit)? = null,
    endAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    OverlayBottomSheet(
        show = show,
        title = title,
        endAction = endAction ?: {
            IconButton(onClick = onDismissRequest) {
                Icon(imageVector = AppIcons.Close, contentDescription = stringResource(Res.string.ui_close))
            }
        },
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = AppSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(MiuixSpacing.SectionGap),
        ) {
            content()
        }
    }
}

/**
 * Shared modal dialog built on Miuix [OverlayDialog].
 * Must remain composed inside an ancestor Miuix `Scaffold` (toggle via [show]).
 */
@Composable
fun AppModalDialog(
    show: Boolean,
    title: String,
    summary: String? = null,
    onDismissRequest: () -> Unit,
    onDismissFinished: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    OverlayDialog(
        show = show,
        title = title,
        summary = summary,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
    ) {
        content()
    }
}

/**
 * Unified selectable pill chip replacing per-screen duplicated filter/setting chips.
 */
@Composable
fun AppFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (selected) {
        MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)
    } else {
        MiuixTheme.colorScheme.surfaceContainerHigh
    }
    val fgColor = if (selected) {
        MiuixTheme.colorScheme.primary
    } else {
        MiuixTheme.colorScheme.onSurface
    }
    val shape = RoundedCornerShape(AppRadius.chip)

    Card(
        modifier = modifier
            .heightIn(min = AppSize.smallControl)
            .then(
                if (selected) {
                    Modifier.border(AppStroke.standard, MiuixTheme.colorScheme.primary.copy(alpha = 0.45f), shape)
                } else {
                    Modifier
                },
            ),
        cornerRadius = AppRadius.chip,
        insideMargin = PaddingValues(horizontal = AppSpacing.m, vertical = AppSpacing.narrow),
        colors = CardDefaults.defaultColors(color = bgColor, contentColor = fgColor),
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        onClick = onClick,
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Unified compact toggle row for filter and configuration sheets.
 */
@Composable
fun AppToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppRadius.compactRow))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = AppSpacing.xs, vertical = AppSpacing.s),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = AppSpacing.m),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/**
 * Unified inline banner card for feedback messages and recoverable errors.
 */
@Composable
fun AppStatusBanner(
    message: String,
    isError: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (isError) {
        AppTheme.semantic.danger.copy(alpha = 0.08f)
    } else {
        MiuixTheme.colorScheme.surfaceContainer
    }
    val textColor = if (isError) {
        AppTheme.semantic.danger
    } else {
        MiuixTheme.colorScheme.primary
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppRadius.compactRow))
            .background(bgColor)
            .padding(horizontal = AppSpacing.inset, vertical = AppSpacing.tight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.m),
    ) {
        Text(
            text = message,
            style = MiuixTheme.textStyles.body2,
            color = textColor,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onAction != null) {
            TextButton(
                text = actionLabel,
                colors = ButtonDefaults.textButtonColorsPrimary(),
                onClick = onAction,
            )
        }
    }
}
