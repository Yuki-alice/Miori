package com.miori.shared.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import com.miori.core.ui.components.AppIcons
import com.miori.shared.resources.Res
import com.miori.shared.resources.shell_downloads
import com.miori.shared.resources.shell_history
import com.miori.shared.resources.shell_plugins
import com.miori.shared.resources.shell_settings
import com.miori.shared.resources.shell_shortcuts
import com.miori.shared.resources.shell_updates
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.overlay.OverlayListPopup

internal data class ShellShortcut(
    val label: String,
    val icon: ImageVector,
    val action: AppShellAction.Navigation,
)

@Composable
internal fun rememberShellShortcuts(): List<ShellShortcut> {
    val history = stringResource(Res.string.shell_history)
    val updates = stringResource(Res.string.shell_updates)
    val downloads = stringResource(Res.string.shell_downloads)
    val plugins = stringResource(Res.string.shell_plugins)
    val settings = stringResource(Res.string.shell_settings)
    return remember(history, updates, downloads, plugins, settings) {
        listOf(
            ShellShortcut(history, AppIcons.Recent, AppShellAction.OpenHistory),
            ShellShortcut(updates, AppIcons.Update, AppShellAction.OpenUpdates),
            ShellShortcut(downloads, AppIcons.Download, AppShellAction.OpenDownloads),
            ShellShortcut(plugins, AppIcons.Plugin, AppShellAction.OpenPluginRepos),
            ShellShortcut(settings, AppIcons.Settings, AppShellAction.OpenSettings),
        )
    }
}

@Composable
internal fun ShellShortcutsMenu(
    shortcuts: List<ShellShortcut>,
    onShortcut: (AppShellAction) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { isOpen = true }) {
            Icon(imageVector = AppIcons.More, contentDescription = stringResource(Res.string.shell_shortcuts))
        }
        OverlayListPopup(
            show = isOpen,
            popupModifier = Modifier.testTag("shell-shortcuts-menu"),
            alignment = PopupPositionProvider.Align.TopEnd,
            onDismissRequest = { isOpen = false },
        ) {
            ListPopupColumn {
                shortcuts.forEachIndexed { index, shortcut ->
                    DropdownImpl(
                        text = shortcut.label,
                        optionSize = shortcuts.size,
                        isSelected = false,
                        index = index,
                        onSelectedIndexChange = {
                            isOpen = false
                            onShortcut(shortcut.action)
                        },
                    )
                }
            }
        }
    }
}
