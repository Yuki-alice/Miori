// Derived from compose-miuix-ui TabRow (Apache-2.0) with continuous progress tracking.

package com.miori.core.ui.effect.tabrow

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Indication
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.ui.theme.AppStroke
import com.miori.core.ui.theme.MotionTokens
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.SinkFeedback
import kotlin.math.abs
import androidx.compose.ui.graphics.lerp as lerpColor

/**
 * Variable-width scrollable squircle TabRow with layout-phase continuous indicator tracking
 * and zero-recomposition sliding when paired with a Pager's [selectionProgress].
 */
@Composable
fun AdaptiveTabRow(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    colors: AdaptiveTabRowColors = AdaptiveTabRowDefaults.tabRowColors(),
    height: Dp = AdaptiveTabRowDefaults.TabHeight,
    cornerRadius: Dp = AdaptiveTabRowDefaults.CornerRadius,
    itemSpacing: Dp = AdaptiveTabRowDefaults.ItemSpacing,
    contentPadding: Dp = AdaptiveTabRowDefaults.ContentPadding,
    minItemWidth: Dp = AdaptiveTabRowDefaults.MinItemWidth,
    badgedTabs: Set<Int> = emptySet(),
    selectionProgress: (() -> Float)? = null,
    scrollState: ScrollState = rememberScrollState(),
    interactionSource: MutableInteractionSource? = null,
    indication: Indication? = AdaptiveTabRowDefaults.Indication,
    flingBehavior: FlingBehavior? = null,
) {
    if (tabs.isEmpty()) return
    val currentOnTabSelected by rememberUpdatedState(onTabSelected)
    val density = LocalDensity.current
    val spacingPx = with(density) { itemSpacing.toPx() }
    val contentPaddingPx = with(density) { contentPadding.toPx() }
    val selected = selectedTabIndex.coerceIn(tabs.indices)
    val lastIndex = tabs.lastIndex

    val itemWidths = remember(tabs) { mutableStateListOf<Int>().apply { repeat(tabs.size) { add(0) } } }
    val itemOffsets by remember(tabs, spacingPx) {
        derivedStateOf {
            var accumulated = 0f
            List(itemWidths.size) { index ->
                val offset = accumulated
                accumulated += itemWidths[index] + spacingPx
                offset
            }
        }
    }
    val measured = (itemWidths.getOrNull(selected) ?: 0) > 0

    val fallbackProgress by animateFloatAsState(
        targetValue = selected.toFloat(),
        animationSpec = MotionTokens.tween(),
        label = "AdaptiveTabRowEmphasis",
    )
    val emphasisProgress by remember(selectionProgress, selected) {
        derivedStateOf {
            val raw = selectionProgress?.invoke() ?: fallbackProgress
            (raw * EMPHASIS_STEPS).fastRoundToInt() / EMPHASIS_STEPS.toFloat()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .then(modifier)
            .height(height),
    ) {
        val viewportWidthPx = with(density) { this@BoxWithConstraints.maxWidth.toPx() }
        val indicatorOffset = remember { Animatable(0f) }
        val indicatorWidth = remember { Animatable(0f) }
        var lastSettledSelectedTabIndex by remember(tabs) { mutableIntStateOf(-1) }

        if (selectionProgress == null) {
            LaunchedEffect(selected, measured, itemOffsets) {
                if (!measured) return@LaunchedEffect
                val targetOffset = itemOffsets.getOrElse(selected) { 0f }
                val targetWidth = itemWidths[selected].toFloat()
                if (lastSettledSelectedTabIndex < 0) {
                    indicatorOffset.snapTo(targetOffset)
                    indicatorWidth.snapTo(targetWidth)
                } else {
                    coroutineScope {
                        launch { indicatorOffset.animateTo(targetOffset, MotionTokens.tween()) }
                        launch { indicatorWidth.animateTo(targetWidth, MotionTokens.tween()) }
                    }
                }
            }
        }

        if (selectionProgress != null) {
            LaunchedEffect(measured, viewportWidthPx, contentPaddingPx, lastIndex) {
                if (!measured) return@LaunchedEffect
                snapshotFlow {
                    val raw = selectionProgress().coerceIn(0f, lastIndex.toFloat())
                    val low = raw.toInt().coerceIn(0, lastIndex)
                    val high = (low + 1).coerceAtMost(lastIndex)
                    val itemCenter = lerp(
                        itemOffsets[low] + itemWidths[low] / 2f,
                        itemOffsets[high] + itemWidths[high] / 2f,
                        raw - low,
                    ) + contentPaddingPx
                    (itemCenter - viewportWidthPx / 2f).fastRoundToInt().coerceIn(0, scrollState.maxValue)
                }
                    .distinctUntilChanged()
                    .collect { target -> scrollState.scrollTo(target) }
            }
        } else {
            LaunchedEffect(selected, measured, viewportWidthPx) {
                if (!measured) return@LaunchedEffect
                val itemCenter = itemOffsets.getOrElse(selected) { 0f } + itemWidths[selected] / 2f + contentPaddingPx
                val target = (itemCenter - viewportWidthPx / 2f)
                    .fastRoundToInt()
                    .coerceIn(0, scrollState.maxValue)
                if (lastSettledSelectedTabIndex < 0) {
                    scrollState.scrollTo(target)
                } else {
                    scrollState.animateScrollTo(target, animationSpec = MotionTokens.tween())
                }
                lastSettledSelectedTabIndex = selected
            }
        }

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .horizontalScroll(scrollState, flingBehavior = flingBehavior)
                .padding(horizontal = contentPadding),
        ) {
            if (measured) {
                Box(
                    modifier = Modifier
                        .layout { measurable, constraints ->
                            val offsetPx: Float
                            val widthPx: Float
                            if (selectionProgress != null) {
                                val raw = selectionProgress().coerceIn(0f, lastIndex.toFloat())
                                val low = raw.toInt().coerceIn(0, lastIndex)
                                val high = (low + 1).coerceAtMost(lastIndex)
                                val lowWidth = itemWidths[low].toFloat()
                                val highWidth = itemWidths[high].toFloat().takeIf { it > 0f } ?: lowWidth
                                offsetPx = lerp(itemOffsets[low], itemOffsets[high], raw - low)
                                widthPx = lerp(lowWidth, highWidth, raw - low)
                            } else {
                                offsetPx = indicatorOffset.value
                                widthPx = indicatorWidth.value
                            }
                            val width = widthPx.fastRoundToInt().coerceAtLeast(0)
                            val placeable = measurable.measure(
                                constraints.copy(minWidth = width, maxWidth = width),
                            )
                            layout(placeable.width, placeable.height) {
                                placeable.place(offsetPx.fastRoundToInt(), 0)
                            }
                        }
                        .fillMaxHeight()
                        .squircleBackground(
                            color = colors.indicatorColor(),
                            cornerRadius = cornerRadius,
                        ),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .semantics { collectionInfo = CollectionInfo(rowCount = 1, columnCount = tabs.size) },
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { index, tabText ->
                    val emphasis = (1f - abs(emphasisProgress - index)).coerceIn(0f, 1f)
                    AdaptiveTabItem(
                        text = tabText,
                        index = index,
                        isSelected = index == selected,
                        onClick = { currentOnTabSelected(index) },
                        cornerRadius = cornerRadius,
                        minWidth = minItemWidth,
                        containerColor = colors.containerColor(emphasis),
                        outlineColor = colors.outlineColor(emphasis),
                        color = colors.contentColor(emphasis),
                        hasBadge = index in badgedTabs,
                        interactionSource = interactionSource,
                        indication = indication,
                        onWidthMeasured = { width ->
                            if (index < itemWidths.size && itemWidths[index] != width) itemWidths[index] = width
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AdaptiveTabItem(
    text: String,
    index: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    cornerRadius: Dp,
    minWidth: Dp,
    containerColor: Color,
    outlineColor: Color,
    color: Color,
    hasBadge: Boolean,
    interactionSource: MutableInteractionSource?,
    indication: Indication?,
    onWidthMeasured: (Int) -> Unit,
) {
    val badgeColor = MiuixTheme.colorScheme.error
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .widthIn(min = minWidth)
            .onSizeChanged { onWidthMeasured(it.width) }
            .then(
                if (hasBadge) {
                    Modifier.drawWithContent {
                        drawContent()
                        val radius = TAB_BADGE_RADIUS.toPx()
                        drawCircle(
                            color = badgeColor,
                            radius = radius,
                            center = Offset(
                                x = size.width - radius - TAB_BADGE_INSET.toPx(),
                                y = radius + TAB_BADGE_INSET.toPx(),
                            ),
                        )
                    }
                } else {
                    Modifier
                },
            )
            .squircleBackground(color = containerColor, cornerRadius = cornerRadius)
            .squircleBorder(
                width = { AppStroke.standard },
                color = { outlineColor },
                cornerRadius = cornerRadius,
            )
            .selectable(
                selected = isSelected,
                onClick = onClick,
                role = Role.Tab,
                interactionSource = interactionSource,
                indication = indication,
            )
            .semantics {
                collectionItemInfo = CollectionItemInfo(
                    rowIndex = 0,
                    rowSpan = 1,
                    columnIndex = index,
                    columnSpan = 1,
                )
            }
            .padding(horizontal = AdaptiveTabRowDefaults.ItemHorizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = color,
            fontWeight = AdaptiveTabRowDefaults.LabelWeight,
            fontSize = MiuixTheme.textStyles.body1.fontSize,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

object AdaptiveTabRowDefaults {
    val TabHeight = AppSize.compactControl
    val CornerRadius = AppSpacing.m
    val ItemSpacing = AppSpacing.interItem
    val ContentPadding = AppSpacing.m
    val MinItemWidth = 64.dp
    val ItemHorizontalPadding = AppSpacing.m
    val LabelWeight = FontWeight.Medium
    val Indication: Indication = SinkFeedback(sinkAmount = 0.92f)

    @Composable
    fun tabRowColors(
        containerColor: Color = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
        contentColor: Color = MiuixTheme.colorScheme.onSurfaceSecondary,
        selectedContentColor: Color = MiuixTheme.colorScheme.onPrimary,
        indicatorColor: Color = MiuixTheme.colorScheme.primary,
        outlineColor: Color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.24f),
    ): AdaptiveTabRowColors = remember(
        containerColor,
        contentColor,
        selectedContentColor,
        indicatorColor,
        outlineColor,
    ) {
        AdaptiveTabRowColors(
            containerColor = containerColor,
            contentColor = contentColor,
            selectedContentColor = selectedContentColor,
            indicatorColor = indicatorColor,
            outlineColor = outlineColor,
        )
    }
}

@Immutable
data class AdaptiveTabRowColors(
    private val containerColor: Color,
    private val contentColor: Color,
    private val selectedContentColor: Color,
    private val indicatorColor: Color,
    private val outlineColor: Color,
) {
    @Stable
    internal fun contentColor(emphasis: Float): Color = when {
        emphasis <= 0f -> contentColor
        emphasis >= 1f -> selectedContentColor
        else -> lerpColor(contentColor, selectedContentColor, emphasis)
    }

    @Stable
    internal fun indicatorColor(): Color = indicatorColor

    @Stable
    internal fun containerColor(emphasis: Float): Color = when {
        emphasis <= 0f -> containerColor
        emphasis >= 1f -> Color.Transparent
        else -> containerColor.copy(alpha = containerColor.alpha * (1f - emphasis))
    }

    @Stable
    internal fun outlineColor(emphasis: Float): Color = when {
        emphasis <= 0f -> outlineColor
        emphasis >= 1f -> Color.Transparent
        else -> outlineColor.copy(alpha = outlineColor.alpha * (1f - emphasis))
    }
}

private const val EMPHASIS_STEPS = 8
private val TAB_BADGE_RADIUS = AppRadius.progress
private val TAB_BADGE_INSET = AppSpacing.compact
