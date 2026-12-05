package com.miori.feature.browse.plugin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.SettingDef
import com.miori.plugin.engine.PluginManager
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonPrimitive
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.theme.MiuixTheme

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
            statusMessage = err.message ?: "读取插件设置失败"
            isLoading = false
        }
    }

    fun persist(nextMap: Map<String, JsonElement>) {
        scope.launch {
            runCatching { pluginManager.updatePluginSettings(pluginId, nextMap) }
                .onFailure { statusMessage = it.message }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                color = MiuixTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .padding(24.dp)
                    .widthIn(max = 500.dp)
                    .heightIn(max = 620.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {},
            ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = "$pluginName · 设置", style = MiuixTheme.textStyles.title4)
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = MiuixIcons.Close, contentDescription = "关闭")
                    }
                }

                statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.primary,
                    )
                }

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        InfiniteProgressIndicator()
                    }
                } else if (defs.isEmpty()) {
                    Text(
                        text = "该图源没有可配置选项。",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        values[def.key] = JsonPrimitive(opt.value)
                                                        persist(values.toMap())
                                                    }
                                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                                text = "格式不符合规则：${def.regex}",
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
                                                        statusMessage = msg ?: "操作已执行"
                                                    }.onFailure { err ->
                                                        statusMessage = err.message ?: "执行失败"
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
            }
        }
        }
    }
}
