package com.miori.shared.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.miori.core.database.repository.BottomNavLabelMode
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.effect.BlurredFloatingNavigationBar
import com.miori.core.ui.effect.ContinuousGlassBottomBar
import com.miori.core.ui.theme.AppTheme
import top.yukonga.miuix.kmp.basic.FloatingNavigationBarItem
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarDisplayMode
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailState
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.material.EdgeStrokes
import top.yukonga.miuix.kmp.material.edgeStroke
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val FloatingVerticalRailWidth = 64.dp
internal val FloatingVerticalRailInset = 76.dp
private val VerticalFloatingRailBlurRadius = 25.dp

/**
 * Full-height expandable/collapsible Miuix [NavigationRail] whose container surface and divider
 * extend continuously behind the top status bar while keeping rail items inside safe top insets.
 */
@Composable
internal fun StableStatusBarNavigationRail(
    state: NavigationRailState,
    modifier: Modifier = Modifier,
    color: Color = MiuixTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    val statusBarTop = WindowInsets.statusBars.only(WindowInsetsSides.Top)
    Row(
        modifier = modifier
            .fillMaxHeight()
            .background(color),
    ) {
        NavigationRail(
            state = state,
            modifier = Modifier
                .testTag("docked-navigation-rail")
                .windowInsetsPadding(statusBarTop)
                .consumeWindowInsets(statusBarTop),
            color = Color.Transparent,
            showDivider = false,
            expandContentDescription = "展开导航栏",
            collapseContentDescription = "收起导航栏",
            scrollState = rememberScrollState(),
            content = content,
        )
        VerticalDivider()
    }
}

/**
 * MeloX-style vertical floating capsule navigation rail used on wide screens when the user
 * selects the floating Miuix navigation style.
 */
@Composable
internal fun FloatingVerticalNavigationRail(
    destinations: List<AppDestination>,
    selectedIndex: Int,
    onSelectDestination: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    backdrop: LayerBackdrop?,
    modifier: Modifier = Modifier,
) {
    val capsuleShape = RoundedCornerShape(32.dp)
    val containerColor = MiuixTheme.colorScheme.surfaceContainer
    val isDark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    val blurActive = backdrop != null

    val railSurfaceModifier = if (blurActive) {
        Modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { capsuleShape },
                effects = {
                    val r = VerticalFloatingRailBlurRadius.toPx()
                    blur(r, r)
                },
                onDrawSurface = { drawRect(containerColor.copy(alpha = 0.72f)) },
            )
            .edgeStroke(
                shape = capsuleShape,
                stroke = { if (isDark) EdgeStrokes.MiddleDark else EdgeStrokes.MiddleLight },
            )
    } else {
        Modifier
            .clip(capsuleShape)
            .background(containerColor)
            .border(1.dp, AppTheme.semantic.dividerSubtle, capsuleShape)
    }

    Column(
        modifier = modifier
            .width(FloatingVerticalRailWidth)
            .then(railSurfaceModifier)
            .selectableGroup()
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        destinations.forEachIndexed { index, dest ->
            val selected = selectedIndex == index
            FloatingVerticalRailButton(
                icon = dest.icon(selected = selected),
                contentDescription = dest.title,
                selected = selected,
                onClick = { onSelectDestination(index) },
            )
        }
        HorizontalDivider(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 2.dp),
            color = AppTheme.semantic.dividerSubtle,
        )
        FloatingVerticalRailButton(
            icon = AppIcons.Settings,
            contentDescription = "应用设置",
            selected = false,
            onClick = onOpenSettings,
        )
    }
}

@Composable
private fun FloatingVerticalRailButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val pillShape = RoundedCornerShape(22.dp)
    val bgColor = if (selected) {
        MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)
    } else {
        Color.Transparent
    }
    val tint = if (selected) {
        MiuixTheme.colorScheme.primary
    } else {
        MiuixTheme.colorScheme.onSurfaceSecondary
    }
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(pillShape)
            .background(bgColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * Compact bottom navigation bar supporting docked frosted bar, floating Miuix bar, and
 * liquid-glass bar with MeloX-aligned bottom/cutout clearance.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CompactBottomNavigationBar(
    destinations: List<AppDestination>,
    selectedIndex: Int,
    style: BottomNavStyle,
    labelMode: BottomNavLabelMode,
    blurStyle: TopBarBlurStyle,
    backdrop: LayerBackdrop?,
    onSelect: (Int) -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        when (style) {
            BottomNavStyle.DOCKED -> {
                val displayMode = when (labelMode) {
                    BottomNavLabelMode.ICON_AND_TEXT -> NavigationBarDisplayMode.IconAndText
                    BottomNavLabelMode.SELECTED_ONLY -> NavigationBarDisplayMode.IconWithSelectedLabel
                    BottomNavLabelMode.ICON_ONLY -> NavigationBarDisplayMode.IconOnly
                }
                ContinuousGlassBottomBar(
                    backdrop = backdrop,
                    style = blurStyle,
                ) {
                    Column {
                        if (blurStyle != TopBarBlurStyle.OFF) {
                            HorizontalDivider(color = AppTheme.semantic.dividerSubtle)
                        }
                        NavigationBar(
                            color = Color.Transparent,
                            showDivider = blurStyle == TopBarBlurStyle.OFF,
                            mode = displayMode,
                        ) {
                            destinations.forEachIndexed { index, dest ->
                                val isSelected = selectedIndex == index
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { onSelect(index) },
                                    icon = dest.icon(selected = isSelected),
                                    label = dest.title,
                                )
                            }
                        }
                    }
                }
            }

            BottomNavStyle.FLOATING_MIUIX -> {
                BlurredFloatingNavigationBar(backdrop = backdrop) {
                    destinations.forEachIndexed { index, dest ->
                        val isSelected = selectedIndex == index
                        FloatingNavigationBarItem(
                            selected = isSelected,
                            onClick = { onSelect(index) },
                            icon = dest.icon(selected = isSelected),
                            label = dest.title,
                        )
                    }
                }
            }

            BottomNavStyle.FLOATING_LIQUID_GLASS -> {
                val navItems = remember(labelMode, selectedIndex, destinations) {
                    destinations.mapIndexed { index, dest ->
                        val isSelected = selectedIndex == index
                        val label = when (labelMode) {
                            BottomNavLabelMode.ICON_AND_TEXT -> dest.title
                            BottomNavLabelMode.SELECTED_ONLY -> if (isSelected) dest.title else null
                            BottomNavLabelMode.ICON_ONLY -> null
                        }
                        GlassNavigationItem(
                            icon = dest.icon(selected = isSelected),
                            label = label,
                            contentDescription = dest.title,
                        )
                    }
                }
                val bottomInsets = WindowInsets.navigationBars
                    .union(WindowInsets.captionBar)
                    .union(WindowInsets.displayCutout)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.displayCutout
                                .union(WindowInsets.navigationBars)
                                .only(WindowInsetsSides.Horizontal),
                        )
                        .padding(horizontal = 16.dp)
                        .layout { measurable, constraints ->
                            val bottom = maxOf(24.dp.roundToPx(), bottomInsets.getBottom(this) + 8.dp.roundToPx())
                                .coerceAtMost(constraints.maxHeight)
                            val placeable = measurable.measure(constraints.offset(vertical = -bottom))
                            layout(placeable.width, placeable.height + bottom) {
                                placeable.placeRelative(0, 0)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    GlassNavigationBar(
                        items = navItems,
                        selectedIndex = selectedIndex,
                        onSelect = onSelect,
                        backdrop = if (blurStyle != TopBarBlurStyle.OFF) backdrop else null,
                        defaultWindowInsetsPadding = false,
                        modifier = Modifier.widthIn(max = 264.dp),
                    )
                }
            }
        }
    }
}

internal fun AppDestination.icon(selected: Boolean): ImageVector = when (this) {
    AppDestination.LIBRARY -> if (selected) AppIcons.BookSelected else AppIcons.Book
    AppDestination.EXPLORE -> if (selected) AppIcons.CompassSelected else AppIcons.Compass
    AppDestination.PROFILE -> if (selected) AppIcons.ProfileSelected else AppIcons.Profile
}
