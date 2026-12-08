package com.miori.feature.browse.source

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.InstalledPluginRecord
import com.miori.core.ui.components.AppBottomSheet
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.SourceBadgeInfo
import com.miori.core.ui.components.SourceIconBadge
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.feature.browse.resources.Res
import com.miori.feature.browse.resources.browse_source_current
import com.miori.feature.browse.resources.browse_source_language_version
import com.miori.feature.browse.resources.browse_source_switch_title
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun SourceSwitcherSheet(
    show: Boolean,
    sources: List<InstalledPluginRecord>,
    currentSourceId: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AppBottomSheet(
        show = show,
        title = stringResource(Res.string.browse_source_switch_title),
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
        ) {
            sources.forEach { plugin ->
                val m = plugin.manifest
                val selected = m.id == currentSourceId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(AppRadius.action))
                        .background(
                            if (selected) {
                                MiuixTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MiuixTheme.colorScheme.surfaceContainer
                            },
                        )
                        .clickable { onSelect(m.id) }
                        .padding(horizontal = AppSpacing.m, vertical = AppSpacing.tight),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.tight),
                ) {
                    SourceIconBadge(
                        info = SourceBadgeInfo(m.id, m.name, m.iconUrl, m.baseUrls),
                        size = AppSize.toolbarIcon,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = m.name,
                            style = MiuixTheme.textStyles.body1,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        )
                        Text(
                            text = stringResource(Res.string.browse_source_language_version, m.lang, m.version),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = AppIcons.Ok,
                            contentDescription = stringResource(Res.string.browse_source_current),
                            tint = MiuixTheme.colorScheme.primary,
                            modifier = Modifier.size(AppSize.smallIcon),
                        )
                    }
                }
            }
        }
    }
}
