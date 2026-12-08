package com.miori.feature.browse.plugin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.SettingDef
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSpacing
import com.miori.feature.browse.resources.Res
import com.miori.feature.browse.resources.browse_close
import com.miori.feature.browse.resources.browse_settings_executed
import com.miori.feature.browse.resources.browse_settings_execution_failed
import com.miori.feature.browse.resources.browse_settings_format_error
import com.miori.feature.browse.resources.browse_settings_no_options
import com.miori.feature.browse.resources.browse_settings_read_failed
import com.miori.feature.browse.resources.browse_settings_title
import com.miori.plugin.engine.PluginManager
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
fun PluginSettingsDialog(
    pluginId: String,
    pluginName: String,
    pluginManager: PluginManager,
    pluginRepository: PluginRepository,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var defs by remember { mutableStateOf<List<SettingDef>>(emptyList()) }
    val values = remember { mutableStateMapOf<String, JsonElement>() }
    var isLoading by remember { mutableStateOf(true) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pluginId) {
        isLoading = true
        runCatching {
            val record = pluginRepository.getPlugin(pluginId)
            val session = pluginManager.getSession(pluginId)
            val declared = session.getSettings()
            val merged = mutableMapOf<String, JsonElement>()
            declared.forEach { def ->
                when (def) {
                    is SettingDef.Select -> merged[def.key] = record?.settingsJson?.get(def.key) ?: JsonPrimitive(def.default)
                    is SettingDef.Switch -> merged[def.key] = record?.settingsJson?.get(def.key) ?: JsonPrimitive(def.default)
                    is SettingDef.Input -> merged[def.key] = record?.settingsJson?.get(def.key) ?: JsonPrimitive(def.default)
                    is SettingDef.Action -> Unit
                }
            }
            declared to merged
        }.onSuccess { (declared, merged) ->
            defs = declared
            values.clear()
            values.putAll(merged)
            isLoading = false
        }.onFailure { err ->
            statusMessage = err.message ?: getString(Res.string.browse_settings_read_failed)
            isLoading = false
        }
    }

    fun persist(nextMap: Map<String, JsonElement>) {
        scope.launch {
            runCatching { pluginManager.updatePluginSettings(pluginId, nextMap) }
                .onFailure { statusMessage = it.message }
        }
    }

    WindowDialog(
        show = true,
        title = stringResource(Res.string.browse_settings_title, pluginName),
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.m),
        ) {
            statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.primary,
                )
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth().padding(AppSpacing.xxl), contentAlignment = Alignment.Center) {
                    InfiniteProgressIndicator()
                }
            } else if (defs.isEmpty()) {
                Text(
                    text = stringResource(Res.string.browse_settings_no_options),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.m),
                ) {
                        defs.forEach { def ->
                            when (def) {
                                is SettingDef.Switch -> {
                                    val checked = values[def.key]?.jsonPrimitive?.booleanOrNull ?: def.default
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(text = def.title, style = MiuixTheme.textStyles.body1)
                                            def.summary?.let {
                                                Text(
                                                    text = it,
                                                    style = MiuixTheme.textStyles.footnote1,
                                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = checked,
                                            onCheckedChange = { next ->
                                                values[def.key] = JsonPrimitive(next)
                                                persist(values.toMap())
                                            },
                                        )
                                    }
                                }
                                is SettingDef.Select -> {
                                    val selected = values[def.key]?.jsonPrimitive?.content ?: def.default
                                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                                        Text(
                                            text = def.title,
                                            style = MiuixTheme.textStyles.body1,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        def.summary?.let {
                                            Text(
                                                text = it,
                                                style = MiuixTheme.textStyles.footnote1,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            )
                                        }
                                        def.options.forEach { opt ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(AppRadius.thumbnail))
                                                    .clickable {
                                                        values[def.key] = JsonPrimitive(opt.value)
                                                        persist(values.toMap())
                                                    }
                                                    .padding(vertical = AppSpacing.compact, horizontal = AppSpacing.xs),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.s),
                                            ) {
                                                RadioButton(
                                                    selected = selected == opt.value,
                                                    onClick = {
                                                        values[def.key] = JsonPrimitive(opt.value)
                                                        persist(values.toMap())
                                                    },
                                                )
                                                Text(text = opt.label, style = MiuixTheme.textStyles.body2)
                                            }
                                        }
                                    }
                                }
                                is SettingDef.Input -> {
                                    var draft by remember(def.key) {
                                        mutableStateOf(values[def.key]?.jsonPrimitive?.content ?: def.default)
                                    }
                                    val regex = remember(def.regex) { def.regex?.let { runCatching { Regex(it) }.getOrNull() } }
                                    val valid = regex == null || regex.matches(draft)
                                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.compact)) {
                                        Text(text = def.title, style = MiuixTheme.textStyles.body1)
                                        TextField(
                                            value = draft,
                                            onValueChange = {
                                                draft = it
                                                if (regex == null || regex.matches(it)) {
                                                    values[def.key] = JsonPrimitive(it)
                                                    persist(values.toMap())
                                                }
                                            },
                                            label = def.summary ?: def.title,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        if (!valid) {
                                            Text(
                                                text = stringResource(Res.string.browse_settings_format_error, def.regex.toString()),
                                                style = MiuixTheme.textStyles.footnote2,
                                                color = Color(0xFFD94A4A),
                                            )
                                        }
                                    }
                                }
                                is SettingDef.Action -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(text = def.title, style = MiuixTheme.textStyles.body1)
                                            def.summary?.let {
                                                Text(
                                                    text = it,
                                                    style = MiuixTheme.textStyles.footnote1,
                                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                )
                                            }
                                        }
                                        TextButton(
                                            text = def.buttonText,
                                            onClick = {
                                                scope.launch {
                                                    runCatching {
                                                        pluginManager.getSession(pluginId).onSettingAction(def.key)
                                                    }.onSuccess { msg ->
                                                        statusMessage = msg ?: getString(Res.string.browse_settings_executed)
                                                    }.onFailure { err ->
                                                        statusMessage = err.message ?: getString(Res.string.browse_settings_execution_failed)
                                                    }
                                                }
                                            },
                                            colors = ButtonDefaults.textButtonColorsPrimary(),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

            TextButton(
                text = stringResource(Res.string.browse_close),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
