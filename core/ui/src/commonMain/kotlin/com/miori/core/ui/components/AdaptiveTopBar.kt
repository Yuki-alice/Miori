package com.miori.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Dp
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.effect.BlurredBar
import com.miori.core.ui.navigation.LocalLandscapeNavigationChrome
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/**
 * Adaptive Miuix top bar that renders a compact [SmallTopAppBar] on wide/tablet/desktop viewports
 * and an expandable collapsing large-title [TopAppBar] on portrait phone/compact viewports,
 * backed by the selected [TopBarBlurStyle].
 */
@Composable
fun AdaptiveTopAppBar(
    title: String,
    useCompactBar: Boolean,
    backdrop: LayerBackdrop? = null,
    blurStyle: TopBarBlurStyle = TopBarBlurStyle.GAUSSIAN,
    subtitle: String = "",
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: ScrollBehavior? = null,
    bottomContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val barColor = if (backdrop != null && blurStyle != TopBarBlurStyle.OFF) {
        Color.Transparent
    } else {
        MiuixTheme.colorScheme.surface
    }
    val landscapeChrome = LocalLandscapeNavigationChrome.current
    val obstructionStart = landscapeChrome?.centerObstructionStart?.invoke() ?: Dp.Unspecified
    val landscapeTitleAlpha = landscapeChrome?.titleAlpha
    BlurredBar(
        backdrop = backdrop,
        style = blurStyle,
        modifier = modifier,
    ) {
        Column {
            if (useCompactBar) {
                // Follow the official glass rail's title/progress coupling without replacing
                // the compact app bar or changing the placement of its action buttons.
                val titleAlpha = landscapeTitleAlpha?.invoke()?.coerceIn(0f, 1f) ?: 1f
                val titleColor = MiuixTheme.colorScheme.onSurface
                val subtitleColor = MiuixTheme.colorScheme.onSurfaceVariantSummary
                SmallTopAppBar(
                    title = title,
                    color = barColor,
                    titleColor = titleColor.copy(alpha = titleColor.alpha * titleAlpha),
                    subtitle = subtitle,
                    subtitleColor = subtitleColor.copy(alpha = subtitleColor.alpha * titleAlpha),
                    navigationIcon = navigationIcon,
                    actions = actions,
                    scrollBehavior = scrollBehavior,
                    centerObstructionStart = obstructionStart,
                )
            } else {
                TopAppBar(
                    title = title,
                    color = barColor,
                    largeTitle = title,
                    subtitle = subtitle,
                    navigationIcon = navigationIcon,
                    actions = actions,
                    scrollBehavior = scrollBehavior,
                    centerObstructionStart = obstructionStart,
                )
            }
            bottomContent?.invoke()
        }
    }
}

/**
 * Standard Miuix vertical scroll modifier chain pairing spring over-scroll, end haptic, and
 * collapsible top bar connection, bridging damped overscroll pixels back into [scrollBehavior]
 * so large titles stretch elastically on pull-down.
 */
fun Modifier.appVerticalScroll(scrollBehavior: ScrollBehavior? = null): Modifier = this
    .scrollEndHaptic()
    .overScrollVertical(
        onOffsetChanged = scrollBehavior?.let { behavior ->
            { offset -> behavior.state.overscrollOffset = offset }
        },
    )
    .then(
        if (scrollBehavior != null) {
            Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
        } else {
            Modifier
        },
    )
