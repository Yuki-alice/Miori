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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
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
import kotlinx.serialization.json.JsonElement
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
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
) {
    val expandedGroups = remember(defs) { mutableStateMapOf<String, Boolean>() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Surface(
            color = MiuixTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(min = 300.dp, max = 420.dp)
                .fillMaxWidth(0.9f)
                .statusBarsPadding()
                .navigationBarsPadding()
                .clickable(enabled = false) {},
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "筛选条件 (${FilterStateReducer.activeFilterCount(defs, draftValues)})",
                        style = MiuixTheme.textStyles.title4,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = MiuixIcons.Close, contentDescription = "关闭筛选")
                    }
                }

                HorizontalDivider()

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (defs.isEmpty()) {
                        Text(
                            text = "该图源暂未声明筛选器。",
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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextButton(
                        text = "重置",
                        onClick = onReset,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = "应用筛选",
                        onClick = onApply,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.weight(1.4f),
                    )
                }
            }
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
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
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
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onUpdateValues(FilterStateReducer.updateCheckBox(values, def.id, !checked)) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                    1 -> "包含"
                    2 -> "排除"
                    else -> "忽略"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onUpdateValues(FilterStateReducer.cycleTriState(values, def.id)) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    def.options.forEach { opt ->
                        val isSelected = selected == opt.value
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onUpdateValues(FilterStateReducer.updateSelect(values, def.id, opt.value)) }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    def.options.forEach { opt ->
                        val active = opt.value in chosen
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) MiuixTheme.colorScheme.primary
                                    else MiuixTheme.colorScheme.surfaceVariant,
                                )
                                .clickable {
                                    onUpdateValues(FilterStateReducer.toggleMultiSelect(values, def.id, opt.value))
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    def.options.forEach { opt ->
                        val active = sort?.value == opt.value
                        val arrow = if (active) (if (sort.ascending) " ↑" else " ↓") else ""
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) MiuixTheme.colorScheme.primary
                                    else MiuixTheme.colorScheme.surfaceVariant,
                                )
                                .clickable {
                                    onUpdateValues(FilterStateReducer.updateSort(values, def.id, opt.value))
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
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
                        .clip(RoundedCornerShape(12.dp))
                        .background(MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedGroups[def.id] = !expanded }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = def.label,
                            style = MiuixTheme.textStyles.body2,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = if (expanded) "收起 ▲" else "展开 ▼",
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    if (expanded) {
                        Spacer(modifier = Modifier.height(2.dp))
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
