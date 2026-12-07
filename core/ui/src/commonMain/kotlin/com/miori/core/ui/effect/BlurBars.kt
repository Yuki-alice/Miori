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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.TopBarBlurStyle
import top.yukonga.miuix.kmp.basic.FloatingNavigationBar
import top.yukonga.miuix.kmp.basic.FloatingToolbarDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.progressiveBlur
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.EdgeStrokes
import top.yukonga.miuix.kmp.material.edgeStroke
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val StandardBarBlurRadius = 25.dp

/**
 * Creates a page-level shared [LayerBackdrop] pre-filled with opaque surface color so blurred
 * bars never bleed transparent gaps from underlying layers. Returns `null` when blur is disabled
 * or the platform lacks RuntimeShader support.
 */
@Composable
fun rememberBarBackdrop(enabled: Boolean = true): LayerBackdrop? {
    if (!enabled || !isRuntimeShaderSupported()) return null
    val surfaceColor = MiuixTheme.colorScheme.surface
    return rememberLayerBackdrop(backgroundColor = surfaceColor)
}

/**
 * Top bar container rendering its blurred or solid backdrop in a dedicated sibling layer behind
 * [content] so foreground titles and action icons always stay crisp.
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

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    when {
                        !blurActive -> Modifier.background(surfaceColor)
                        style == TopBarBlurStyle.GAUSSIAN -> Modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { RectangleShape },
                            effects = {
                                val r = StandardBarBlurRadius.toPx()
                                blur(r, r)
                            },
                            onDrawSurface = { drawRect(surfaceColor.copy(alpha = 0.80f)) },
                        )
                        else -> Modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { RectangleShape },
                            effects = {
                                val r = StandardBarBlurRadius.toPx()
                                progressiveBlur(
                                    radiusX = r,
                                    radiusY = r,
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
                    },
                ),
        )
        content()
    }
}

/**
 * Full-width continuous frosted-glass bottom container used by docked NavigationBar and
 * continuous Reader bottom HUD, keeping the blur sampling layer strictly behind [content].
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
    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (blurActive) {
                        Modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { RectangleShape },
                            effects = {
                                val r = StandardBarBlurRadius.toPx()
                                blur(r, r)
                            },
                            onDrawSurface = { drawRect(surfaceColor.copy(alpha = 0.82f)) },
                        )
                    } else {
                        Modifier.background(surfaceColor.copy(alpha = 0.96f))
                    },
                ),
        )
        content()
    }
}

/**
 * Miuix official [FloatingNavigationBar] with optional frosted backdrop blur and subtle theme-aware
 * bloom edge stroke.
 */
@Composable
fun BlurredFloatingNavigationBar(
    backdrop: LayerBackdrop?,
    content: @Composable () -> Unit,
) {
    val blurActive = backdrop != null
    val floatingShape = RoundedCornerShape(FloatingToolbarDefaults.CornerRadius)
    val containerColor = MiuixTheme.colorScheme.surfaceContainer
    val isDark = MiuixTheme.colorScheme.surface.luminance() < 0.5f

    FloatingNavigationBar(
        modifier = if (blurActive) {
            Modifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { floatingShape },
                    effects = {
                        val r = StandardBarBlurRadius.toPx()
                        blur(r, r)
                    },
                    onDrawSurface = { drawRect(containerColor.copy(alpha = 0.68f)) },
                )
                .edgeStroke(
                    shape = floatingShape,
                    stroke = { if (isDark) EdgeStrokes.MiddleDark else EdgeStrokes.MiddleLight },
                )
        } else {
            Modifier
        },
        color = if (blurActive) Color.Transparent else containerColor,
        content = content,
    )
}

private fun progressiveTopScrimBrush(surface: Color): Brush = Brush.verticalGradient(
    0.0f to surface.copy(alpha = 0.82f),
    0.62f to surface.copy(alpha = 0.64f),
    0.92f to surface.copy(alpha = 0.30f),
    1.0f to Color.Transparent,
)
