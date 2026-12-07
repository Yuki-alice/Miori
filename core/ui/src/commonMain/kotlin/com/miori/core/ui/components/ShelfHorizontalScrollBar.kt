package com.miori.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Interactive horizontal scrollbar tailored for Desktop & Tablet horizontal shelves.
 * Automatically hides when the list fits cleanly within the current viewport.
 */
@Composable
fun ShelfHorizontalScrollBar(
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val metrics by remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            val totalItems = info.totalItemsCount
            val visibleItems = info.visibleItemsInfo
            if (totalItems <= 0 || visibleItems.isEmpty()) {
                return@derivedStateOf null
            }
            val viewportSpan = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
            val averageItemSpan = visibleItems.sumOf { it.size }.toFloat() / visibleItems.size.coerceAtLeast(1)
            val estimatedTotalSpan = max(viewportSpan.toFloat(), averageItemSpan * totalItems + info.mainAxisItemSpacing * (totalItems - 1))
            val visibleFraction = (viewportSpan.toFloat() / estimatedTotalSpan).coerceIn(0f, 1f)
            if (visibleFraction >= 0.985f) {
                return@derivedStateOf null
            }
            val firstVisible = visibleItems.first()
            val estimatedScrolledPx = (firstVisible.index * (averageItemSpan + info.mainAxisItemSpacing)) - firstVisible.offset
            val maxScrollPx = (estimatedTotalSpan - viewportSpan).coerceAtLeast(1f)
            val progress = (estimatedScrolledPx / maxScrollPx).coerceIn(0f, 1f)
            ShelfScrollMetrics(
                visibleFraction = visibleFraction,
                progress = progress,
                maxScrollPx = maxScrollPx,
            )
        }
    }

    val currentMetrics = metrics ?: return
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    var isDragging by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        val trackWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val minThumbPx = with(density) { 28.dp.toPx() }.coerceAtMost(trackWidthPx)
        val thumbWidthPx = (trackWidthPx * currentMetrics.visibleFraction).coerceIn(minThumbPx, trackWidthPx)
        val scrollableTrackPx = (trackWidthPx - thumbWidthPx).coerceAtLeast(1f)
        val thumbOffsetPx = scrollableTrackPx * currentMetrics.progress

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(listState, thumbWidthPx, scrollableTrackPx) {
                    detectTapGestures { offset ->
                        val position = metrics ?: return@detectTapGestures
                        val targetProgress = ((offset.x - thumbWidthPx / 2f) / scrollableTrackPx).coerceIn(0f, 1f)
                        val deltaPx = (targetProgress - position.progress) * position.maxScrollPx
                        coroutineScope.launch {
                            listState.scrollBy(deltaPx)
                        }
                    }
                }
                .pointerInput(listState, scrollableTrackPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { isDragging = true },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            metrics?.let { position ->
                                val deltaScroll = (dragAmount / scrollableTrackPx) * position.maxScrollPx
                                coroutineScope.launch {
                                    listState.scrollBy(deltaScroll)
                                }
                            }
                        },
                    )
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
            ) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(thumbOffsetPx.roundToInt(), 0) }
                        .width(with(density) { thumbWidthPx.toDp() })
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(
                            MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(
                                alpha = if (isDragging) 0.72f else 0.36f,
                            ),
                        ),
                )
            }
        }
    }
}

private data class ShelfScrollMetrics(
    val visibleFraction: Float,
    val progress: Float,
    val maxScrollPx: Float,
)
