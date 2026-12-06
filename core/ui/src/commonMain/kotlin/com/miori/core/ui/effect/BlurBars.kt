package com.miori.core.ui.effect

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.TopBarBlurStyle
import top.yukonga.miuix.kmp.basic.FloatingNavigationBar
import top.yukonga.miuix.kmp.basic.FloatingToolbarDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.blur.progressiveBlur
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Creates a page-level shared [LayerBackdrop] pre-filled with opaque surface color so blurred
 * bars never bleed transparent gaps from underlying layers. Returns `null` when blur is disabled
 * or the platform lacks RuntimeShader support.
 */
@Composable
fun rememberBarBackdrop(enabled: Boolean = true): LayerBackdrop? {
    if (!enabled || !isRuntimeShaderSupported()) return null
    val surfaceColor = MiuixTheme.colorScheme.surface
    return rememberLayerBackdrop {
        drawRect(surfaceColor)
        drawContent()
    }
}

/**
 * Top bar container supporting Gaussian, Progressive (with contrast scrim), and Off modes.
 */
@Composable
fun BlurredBar(
    backdrop: LayerBackdrop?,
    style: TopBarBlurStyle,
    modifier: Modifier = Modifier,
    surfaceColor: Color = MiuixTheme.colorScheme.surface,
    content: @Composable () -> Unit,
) {
    val blurActive = backdrop != null && style != TopBarBlurStyle.OFF
    val progressiveBrush = if (blurActive && style == TopBarBlurStyle.PROGRESSIVE) {
        progressiveTopScrimBrush(surfaceColor)
    } else {
        null
    }
    Box(
        modifier = when {
            !blurActive -> Modifier
            style == TopBarBlurStyle.GAUSSIAN -> Modifier.drawBackdrop(
                backdrop = backdrop,
                shape = { RectangleShape },
                effects = { blur(20.dp.toPx(), 20.dp.toPx()) },
                onDrawSurface = { drawRect(surfaceColor.copy(alpha = 0.84f)) },
            )
            else -> Modifier.drawBackdrop(
                backdrop = backdrop,
                shape = { RectangleShape },
                effects = {
                    progressiveBlur(
                        radiusX = 20.dp.toPx(),
                        radiusY = 20.dp.toPx(),
                        gradient = ProgressiveBlur.Top.copy(curve = 2.2f),
                    )
                },
                onDrawSurface = {
                    if (progressiveBrush != null) {
                        drawRect(progressiveBrush)
                    } else {
                        drawRect(surfaceColor.copy(alpha = 0.72f))
                    }
                },
            )
        }.then(modifier),
    ) {
        content()
    }
}

/**
 * Full-width continuous frosted-glass bottom container used by docked NavigationBar and
 * continuous Reader bottom HUD.
 */
@Composable
fun ContinuousGlassBottomBar(
    backdrop: LayerBackdrop?,
    style: TopBarBlurStyle = TopBarBlurStyle.GAUSSIAN,
    surfaceColor: Color = MiuixTheme.colorScheme.surface,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val blurActive = backdrop != null && style != TopBarBlurStyle.OFF
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (blurActive) {
                    Modifier.drawBackdrop(
                        backdrop = backdrop,
                        shape = { RectangleShape },
                        effects = { blur(20.dp.toPx(), 20.dp.toPx()) },
                        onDrawSurface = { drawRect(surfaceColor.copy(alpha = 0.86f)) },
                    )
                } else {
                    Modifier.background(surfaceColor.copy(alpha = 0.96f))
                },
            ),
    ) {
        content()
    }
}

/**
 * Miuix official [FloatingNavigationBar] with optional frosted backdrop blur.
 */
@Composable
fun BlurredFloatingNavigationBar(
    backdrop: LayerBackdrop?,
    content: @Composable () -> Unit,
) {
    val blurActive = backdrop != null
    val floatingShape = RoundedCornerShape(FloatingToolbarDefaults.CornerRadius)
    val containerColor = MiuixTheme.colorScheme.surfaceContainer
    FloatingNavigationBar(
        modifier = if (blurActive) {
            Modifier.drawBackdrop(
                backdrop = backdrop,
                shape = { floatingShape },
                effects = { blur(20.dp.toPx(), 20.dp.toPx()) },
                onDrawSurface = { drawRect(containerColor.copy(alpha = 0.82f)) },
            )
        } else {
            Modifier
        },
        color = if (blurActive) Color.Transparent else containerColor,
        content = content,
    )
}

private fun progressiveTopScrimBrush(surface: Color): Brush = Brush.verticalGradient(
    0.0f to surface.copy(alpha = 0.84f),
    0.62f to surface.copy(alpha = 0.68f),
    0.92f to surface.copy(alpha = 0.34f),
    1.0f to Color.Transparent,
)
