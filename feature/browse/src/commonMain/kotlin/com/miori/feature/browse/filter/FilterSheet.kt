package com.miori.feature.browse.filter

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.miori.core.model.FilterDef
import com.miori.core.ui.components.AppBottomSheet
import com.miori.core.ui.components.AppDialogActionRow
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSpacing
import com.miori.feature.browse.resources.Res
import com.miori.feature.browse.resources.browse_filter_apply
import com.miori.feature.browse.resources.browse_filter_collapse
import com.miori.feature.browse.resources.browse_filter_count
import com.miori.feature.browse.resources.browse_filter_exclude
import com.miori.feature.browse.resources.browse_filter_expand
import com.miori.feature.browse.resources.browse_filter_ignore
import com.miori.feature.browse.resources.browse_filter_include
import com.miori.feature.browse.resources.browse_filter_none
import com.miori.feature.browse.resources.browse_filter_reset
import kotlinx.serialization.json.JsonElement
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Mihon-grade declarative filter sheet supporting all [FilterDef] types:
 * Header, Separator, Text, CheckBox, TriState (ignore/include/exclude),
 * Select, MultiSelect, Sort (asc/desc), and collapsible Group.
 */
@Composable
fun FilterSheetOverlay(
    defs: List<FilterDef>,
    draftValues: Map<String, JsonElement>,
    onUpdateValues: (Map<String, JsonElement>) -> Unit,
    onReset: () -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
    show: Boolean = true,
) {
    val expandedGroups = remember(defs) { mutableStateMapOf<String, Boolean>() }

    AppBottomSheet(
        show = show,
        title = stringResource(Res.string.browse_filter_count, FilterStateReducer.activeFilterCount(defs, draftValues)),
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.m),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.tight),
            ) {
                if (defs.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.browse_filter_none),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                } else {
                    FilterDefList(
                        defs = defs,
                        values = draftValues,
                        expandedGroups = expandedGroups,
                        onUpdateValues = onUpdateValues,
                    )
                }
            }

            HorizontalDivider()

            AppDialogActionRow(
                cancelText = stringResource(Res.string.browse_filter_reset),
                confirmText = stringResource(Res.string.browse_filter_apply),
                onCancel = onReset,
                onConfirm = onApply,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterDefList(
    defs: List<FilterDef>,
    values: Map<String, JsonElement>,
    expandedGroups: MutableMap<String, Boolean>,
    onUpdateValues: (Map<String, JsonElement>) -> Unit,
) {
    defs.forEach { def ->
        when (def) {
            is FilterDef.Header -> {
                SmallTitle(text = def.label)
            }
            is FilterDef.Separator -> {
                HorizontalDivider(modifier = Modifier.padding(vertical = AppSpacing.xs))
            }
            is FilterDef.Text -> {
                val text = FilterStateReducer.readText(values, def)
                TextField(
                    value = text,
                    onValueChange = { onUpdateValues(FilterStateReducer.updateText(values, def.id, it)) },
                    label = def.placeholder ?: def.label,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            is FilterDef.CheckBox -> {
                val checked = FilterStateReducer.readCheckBox(values, def)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(AppRadius.chip))
                        .clickable { onUpdateValues(FilterStateReducer.updateCheckBox(values, def.id, !checked)) }
                        .padding(vertical = AppSpacing.compact),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.tight),
                ) {
                    Checkbox(
                        state = if (checked) ToggleableState.On else ToggleableState.Off,
                        onClick = { onUpdateValues(FilterStateReducer.updateCheckBox(values, def.id, !checked)) },
                    )
                    Text(text = def.label, style = MiuixTheme.textStyles.body2)
                }
            }
            is FilterDef.TriState -> {
                val tri = FilterStateReducer.readTriState(values, def)
                val toggleable = when (tri) {
                    1 -> ToggleableState.On
                    2 -> ToggleableState.Indeterminate
                    else -> ToggleableState.Off
                }
                val suffix = when (tri) {
                    1 -> stringResource(Res.string.browse_filter_include)
                    2 -> stringResource(Res.string.browse_filter_exclude)
                    else -> stringResource(Res.string.browse_filter_ignore)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(AppRadius.chip))
                        .clickable { onUpdateValues(FilterStateReducer.cycleTriState(values, def.id)) }
                        .padding(vertical = AppSpacing.compact),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.tight),
                    ) {
                        Checkbox(
                            state = toggleable,
                            onClick = { onUpdateValues(FilterStateReducer.cycleTriState(values, def.id)) },
                        )
                        Text(text = def.label, style = MiuixTheme.textStyles.body2)
                    }
                    Text(
                        text = suffix,
                        style = MiuixTheme.textStyles.footnote2,
                        color = when (tri) {
                            1 -> MiuixTheme.colorScheme.primary
                            2 -> Color(0xFFD94A4A)
                            else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                        },
                    )
                }
            }
            is FilterDef.Select -> {
                val selected = FilterStateReducer.readSelect(values, def)
                Text(
                    text = def.label,
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.Medium,
                )
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                    def.options.forEach { opt ->
                        val isSelected = selected == opt.value
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(AppRadius.chip))
                                .clickable { onUpdateValues(FilterStateReducer.updateSelect(values, def.id, opt.value)) }
                                .padding(horizontal = AppSpacing.compact, vertical = AppSpacing.compact),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.tight),
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onUpdateValues(FilterStateReducer.updateSelect(values, def.id, opt.value)) },
                            )
                            Text(text = opt.label, style = MiuixTheme.textStyles.body2)
                        }
                    }
                }
            }
            is FilterDef.MultiSelect -> {
                val chosen = FilterStateReducer.readMultiSelect(values, def)
                Text(
                    text = def.label,
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.Medium,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
                ) {
                    def.options.forEach { opt ->
                        val active = opt.value in chosen
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(AppRadius.chip))
                                .background(
                                    if (active) MiuixTheme.colorScheme.primary
                                    else MiuixTheme.colorScheme.surfaceVariant,
                                )
                                .clickable {
                                    onUpdateValues(FilterStateReducer.toggleMultiSelect(values, def.id, opt.value))
                                }
                                .padding(horizontal = AppSpacing.m, vertical = AppSpacing.compact),
                        ) {
                            Text(
                                text = opt.label,
                                style = MiuixTheme.textStyles.footnote1,
                                color = if (active) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
            is FilterDef.Sort -> {
                val sort = FilterStateReducer.readSort(values, def)
                Text(
                    text = def.label,
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.Medium,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
                ) {
                    def.options.forEach { opt ->
                        val active = sort?.value == opt.value
                        val arrow = if (active) (if (sort.ascending) " ↑" else " ↓") else ""
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(AppRadius.chip))
                                .background(
                                    if (active) MiuixTheme.colorScheme.primary
                                    else MiuixTheme.colorScheme.surfaceVariant,
                                )
                                .clickable {
                                    onUpdateValues(FilterStateReducer.updateSort(values, def.id, opt.value))
                                }
                                .padding(horizontal = AppSpacing.m, vertical = AppSpacing.compact),
                        ) {
                            Text(
                                text = opt.label + arrow,
                                style = MiuixTheme.textStyles.footnote1,
                                color = if (active) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
            is FilterDef.Group -> {
                val expanded = expandedGroups.getOrPut(def.id) { !def.collapsed }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(AppRadius.action))
                        .background(MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(AppSpacing.tight),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedGroups[def.id] = !expanded }
                            .padding(vertical = AppSpacing.xxs),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = def.label,
                            style = MiuixTheme.textStyles.body2,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = if (expanded) stringResource(Res.string.browse_filter_collapse) else stringResource(Res.string.browse_filter_expand),
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    if (expanded) {
                        Spacer(modifier = Modifier.height(AppSpacing.xxs))
                        FilterDefList(
                            defs = def.children,
                            values = values,
                            expandedGroups = expandedGroups,
                            onUpdateValues = onUpdateValues,
                        )
                    }
                }
            }
        }
    }
}
