package com.miori.shared.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.vector.ImageVector
import com.miori.core.ui.components.AppIcons
import com.miori.shared.resources.Res
import com.miori.shared.resources.shell_navigation_settings
import org.jetbrains.compose.resources.stringResource

internal data class ShellShortcut(
    val label: String,
    val icon: ImageVector,
    val action: AppShellAction.Navigation,
)

@Composable
internal fun rememberSettingsRailShortcuts(): List<ShellShortcut> {
    val label = stringResource(Res.string.shell_navigation_settings)
    return remember(label) {
        listOf(ShellShortcut(label, AppIcons.Settings, AppShellAction.OpenSettings))
    }
}
