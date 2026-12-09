package com.miori.shared.shell

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.miori.core.database.repository.BottomNavLabelMode
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.effect.BlurredFloatingNavigationBar
import com.miori.core.ui.effect.ContinuousGlassBottomBar
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.ui.theme.AppStroke
import com.miori.core.ui.theme.AppTheme
import com.miori.core.ui.theme.MotionTokens
import com.miori.shared.resources.Res
import com.miori.shared.resources.library_title
import com.miori.shared.resources.profile_title
import com.miori.shared.resources.shell_collapse_navigation
import com.miori.shared.resources.shell_expand_navigation
import com.miori.shared.resources.shell_explore_title
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.FloatingNavigationBarItem
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarDisplayMode
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailDefaults
import top.yukonga.miuix.kmp.basic.NavigationRailState
import top.yukonga.miuix.kmp.basic.TooltipAnchorPosition
import top.yukonga.miuix.kmp.basic.TooltipBox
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
    footer: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val verticalSafeInsets = WindowInsets.statusBars.only(WindowInsetsSides.Top)
        .union(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
    Row(modifier.fillMaxHeight().background(color)) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxHeight().windowInsetsPadding(verticalSafeInsets),
        ) {
            // The pinned NavigationRail puts its native toggle before its scrollable content.
            // Give our content at least the remaining viewport so the footer can use real layout
            // space, while still allowing the whole group to scroll in a short window.
            val nativeToggleHeight = NavigationRailDefaults.IconSize +
                NavigationRailDefaults.ExpandedItemContentVerticalPadding * 2
            val railChromeHeight = nativeToggleHeight + NavigationRailDefaults.HeaderSpacing +
                NavigationRailDefaults.VerticalPadding * 2
            val minContentHeight = (maxHeight - railChromeHeight).coerceAtLeast(AppSpacing.none)
            NavigationRail(
                state = state,
                modifier = Modifier.testTag("docked-navigation-rail"),
                color = Color.Transparent,
                showDivider = false,
                expandContentDescription = stringResource(Res.string.shell_expand_navigation),
                collapseContentDescription = stringResource(Res.string.shell_collapse_navigation),
                scrollState = rememberScrollState(),
            ) {
                Column(Modifier.fillMaxWidth().heightIn(min = minContentHeight)) {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs), content = content)
                    Spacer(Modifier.weight(1f))
                    footer()
                }
            }
        }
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
    shortcuts: List<ShellShortcut>,
    onShortcut: (AppShellAction) -> Unit,
    backdrop: LayerBackdrop?,
    modifier: Modifier = Modifier,
) {
    val capsuleShape = RoundedCornerShape(AppRadius.navigationCapsule)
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
            .border(AppStroke.standard, AppTheme.semantic.dividerSubtle, capsuleShape)
    }

    Column(
        modifier = modifier
            .width(FloatingVerticalRailWidth)
            .then(railSurfaceModifier)
            .selectableGroup()
            .verticalScroll(rememberScrollState())
            .padding(vertical = AppSpacing.tight),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.compact),
    ) {
        destinations.forEachIndexed { index, dest ->
            val selected = selectedIndex == index
            FloatingVerticalRailButton(
                icon = dest.icon(selected = selected),
                contentDescription = dest.localizedTitle,
                selected = selected,
                onClick = { onSelectDestination(index) },
            )
        }
        HorizontalDivider(
            modifier = Modifier
                .padding(horizontal = AppSpacing.l, vertical = AppSpacing.xxs),
            color = AppTheme.semantic.dividerSubtle,
        )
        shortcuts.forEach { shortcut ->
            TooltipBox(text = shortcut.label, positioning = TooltipAnchorPosition.End) {
                FloatingVerticalRailButton(
                    icon = shortcut.icon,
                    contentDescription = shortcut.label,
                    selected = false,
                    onClick = { onShortcut(shortcut.action) },
                )
            }
        }
    }
}

@Composable
private fun FloatingVerticalRailButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val pillShape = RoundedCornerShape(AppRadius.navigationPill)
    val selection by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = MotionTokens.tween(),
        label = "RailSelection",
    )
    val primary = MiuixTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .size(AppSize.touchTarget)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(AppSpacing.hairline)
            .clip(pillShape)
            .background(primary.copy(alpha = 0.14f * selection)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = lerp(MiuixTheme.colorScheme.onSurfaceSecondary, primary, selection),
            modifier = Modifier.size(AppSize.railIcon),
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
                                    label = dest.localizedTitle,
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
                            label = dest.localizedTitle,
                        )
                    }
                }
            }

            BottomNavStyle.FLOATING_LIQUID_GLASS -> {
                val titles = destinations.map { it.localizedTitle }
                val navItems = remember(labelMode, selectedIndex, destinations, titles) {
                    destinations.mapIndexed { index, dest ->
                        val isSelected = selectedIndex == index
                        val label = when (labelMode) {
                            BottomNavLabelMode.ICON_AND_TEXT -> titles[index]
                            BottomNavLabelMode.SELECTED_ONLY -> if (isSelected) titles[index] else null
                            BottomNavLabelMode.ICON_ONLY -> null
                        }
                        GlassNavigationItem(
                            icon = dest.icon(selected = isSelected),
                            label = label,
                            contentDescription = titles[index],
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
                        .padding(horizontal = AppSpacing.l)
                        .layout { measurable, constraints ->
                            val bottom = maxOf(AppSpacing.xxl.roundToPx(), bottomInsets.getBottom(this) + AppSpacing.s.roundToPx())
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
                        modifier = Modifier.widthIn(max = AppContentWidth.compactNavigation),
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

internal val AppDestination.localizedTitle: String
    @Composable get() = stringResource(
        when (this) {
            AppDestination.LIBRARY -> Res.string.library_title
            AppDestination.EXPLORE -> Res.string.shell_explore_title
            AppDestination.PROFILE -> Res.string.profile_title
        },
    )
