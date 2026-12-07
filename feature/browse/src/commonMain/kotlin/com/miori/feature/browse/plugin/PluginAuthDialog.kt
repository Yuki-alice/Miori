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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.miori.core.model.PluginException
import com.miori.core.model.toSourceFailure
import com.miori.core.ui.components.message
import com.miori.core.model.AuthScheme
import com.miori.core.model.AuthState
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.webview.WebViewBroker
import com.miori.core.webview.WebViewTaskRequest
import com.miori.plugin.engine.PluginManager
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun PluginAuthDialog(
    pluginId: String,
    pluginName: String,
    pluginManager: PluginManager,
    networkClient: ManagedNetworkClient,
    webViewBroker: WebViewBroker,
    onAuthChanged: (AuthState?) -> Unit = {},
    onDismiss: () -> Unit,
    onSignedIn: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    var schemes by remember { mutableStateOf<List<AuthScheme>>(emptyList()) }
    var authState by remember { mutableStateOf<AuthState?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isSubmitting by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val cookieFields = remember { mutableStateMapOf<String, String>() }

    LaunchedEffect(pluginId) {
        isLoading = true
        runCatching {
            val session = pluginManager.getSession(pluginId)
            val s = session.getAuthSchemes()
            val st = session.getAuthState()
            s to st
        }.onSuccess { (s, st) ->
            schemes = s
            authState = st
            onAuthChanged(st)
            isLoading = false
        }.onFailure { err ->
            statusMessage = (err as? PluginException)?.toSourceFailure()?.message() ?: "读取账号配置失败"
            isLoading = false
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
                    .heightIn(max = 640.dp)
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
                    Text(text = "$pluginName · 账号认证", style = MiuixTheme.textStyles.title4)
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
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val current = authState
                        if (current != null && current.loggedIn) {
                            Surface(
                                color = MiuixTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(
                                            text = "已登录：${current.displayName ?: "当前账号"}",
                                            style = MiuixTheme.textStyles.body1,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        current.expiresAt?.let {
                                            Text(
                                                text = "凭证有效期时间戳：$it",
                                                style = MiuixTheme.textStyles.footnote2,
                                            )
                                        }
                                    }
                                    TextButton(
                                        text = "退出登录",
                                        enabled = !isSubmitting,
                                        onClick = {
                                            scope.launch {
                                                isSubmitting = true
                                                runCatching {
                                                    val session = pluginManager.getSession(pluginId)
                                                    session.logout()
                                                    session.getAuthState() ?: AuthState(loggedIn = false)
                                                }.onSuccess { updated ->
                                                    authState = updated
                                                    onAuthChanged(updated)
                                                    statusMessage = "已退出登录"
                                                }.onFailure { err ->
                                                    statusMessage = (err as? PluginException)?.toSourceFailure()?.message() ?: "退出失败"
                                                }
                                                isSubmitting = false
                                            }
                                        },
                                    )
                                }
                            }
                        }

                        if (schemes.isEmpty()) {
                            Text(
                                text = "该图源未声明账号登录方式。",
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }

                        schemes.forEach { scheme ->
                            when (scheme) {
                                is AuthScheme.Credentials -> {
                                    Text(text = "账号密码登录", style = MiuixTheme.textStyles.title4)
                                    TextField(
                                        value = username,
                                        onValueChange = { username = it },
                                        label = scheme.usernameLabel ?: "用户名",
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    TextField(
                                        value = password,
                                        onValueChange = { password = it },
                                        label = scheme.passwordLabel ?: "密码",
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    TextButton(
                                        text = if (isSubmitting) "登录中..." else "提交登录",
                                        enabled = !isSubmitting && username.isNotBlank(),
                                        colors = ButtonDefaults.textButtonColorsPrimary(),
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            scope.launch {
                                                isSubmitting = true
                                                runCatching {
                                                    val session = pluginManager.getSession(pluginId)
                                                    session.login(
                                                        mapOf(
                                                            "username" to username.trim(),
                                                            "password" to password,
                                                        ),
                                                    )
                                                }.onSuccess { updated ->
                                                    authState = updated
                                                    onAuthChanged(updated)
                                                    if (updated.loggedIn) onSignedIn()
                                                    statusMessage = if (updated.loggedIn) {
                                                        "登录成功：${updated.displayName ?: username}"
                                                    } else {
                                                        "未能完成登录，请检查凭据"
                                                    }
                                                }.onFailure { err ->
                                                    statusMessage = (err as? PluginException)?.toSourceFailure()?.message() ?: "登录失败"
                                                }
                                                isSubmitting = false
                                            }
                                        },
                                    )
                                }

                                is AuthScheme.CookieInput -> {
                                    Text(text = "Cookie 导入登录", style = MiuixTheme.textStyles.title4)
                                    scheme.helpText?.let {
                                        Text(
                                            text = it,
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                    scheme.fields.forEach { field ->
                                        TextField(
                                            value = cookieFields[field.key].orEmpty(),
                                            onValueChange = { cookieFields[field.key] = it },
                                            label = if (field.required) "${field.label} *" else field.label,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    TextButton(
                                        text = if (isSubmitting) "提交中..." else "保存凭据并登录",
                                        enabled = !isSubmitting && scheme.fields.all {
                                            !it.required || !cookieFields[it.key].isNullOrBlank()
                                        },
                                        colors = ButtonDefaults.textButtonColorsPrimary(),
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            scope.launch {
                                                isSubmitting = true
                                                runCatching {
                                                    val payload = scheme.fields.associate {
                                                        it.key to cookieFields[it.key].orEmpty().trim()
                                                    }
                                                    pluginManager.getSession(pluginId).login(payload)
                                                }.onSuccess { updated ->
                                                    authState = updated
                                                    onAuthChanged(updated)
                                                    if (updated.loggedIn) onSignedIn()
                                                    statusMessage = "凭据已保存"
                                                }.onFailure { err ->
                                                    statusMessage = (err as? PluginException)?.toSourceFailure()?.message() ?: "保存失败"
                                                }
                                                isSubmitting = false
                                            }
                                        },
                                    )
                                }

                                is AuthScheme.WebViewCookie -> {
                                    Text(text = "独立 WebView 登录", style = MiuixTheme.textStyles.title4)
                                    Text(
                                        text = "将打开独立浏览器窗口前往 ${scheme.loginUrl}，完成后自动采集目标域 Cookie。",
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                    TextButton(
                                        text = "打开 WebView 登录",
                                        enabled = !isSubmitting,
                                        colors = ButtonDefaults.textButtonColorsPrimary(),
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            scope.launch {
                                                isSubmitting = true
                                                runCatching {
                                                    val res = webViewBroker.execute(
                                                        WebViewTaskRequest.LoginCookies(
                                                            url = scheme.loginUrl,
                                                            targetDomain = scheme.targetDomain,
                                                            requiredCookies = scheme.requiredCookies,
                                                        ),
                                                    )
                                                    if (res.cancelled) error("用户取消了 WebView 登录")
                                                    networkClient.cookieStore.importFromWebView(scheme.loginUrl, res.cookies)
                                                    val session = pluginManager.getSession(pluginId)
                                                    session.getAuthState() ?: AuthState(loggedIn = res.cookies.isNotEmpty())
                                                }.onSuccess { updated ->
                                                    authState = updated
                                                    onAuthChanged(updated)
                                                    if (updated.loggedIn) onSignedIn()
                                                    statusMessage = "已同步 WebView Cookie"
                                                }.onFailure { err ->
                                                    statusMessage = (err as? PluginException)?.toSourceFailure()?.message() ?: "WebView 登录失败"
                                                }
                                                isSubmitting = false
                                            }
                                        },
                                    )
                                }

                                is AuthScheme.OAuth2Pkce -> {
                                    Text(text = "OAuth2 PKCE 安全登录", style = MiuixTheme.textStyles.title4)
                                    Text(
                                        text = "通过独立 WebView 拦截回调前缀 (${scheme.callbackUrlPrefix}) 完成授权码交换。",
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                    TextButton(
                                        text = "启动 OAuth2 授权",
                                        enabled = !isSubmitting,
                                        colors = ButtonDefaults.textButtonColorsPrimary(),
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            scope.launch {
                                                isSubmitting = true
                                                runCatching {
                                                    val session = pluginManager.getSession(pluginId)
                                                    val authUrl = session.buildOAuthUrl()
                                                    val res = webViewBroker.execute(
                                                        WebViewTaskRequest.OAuth2Pkce(
                                                            url = authUrl,
                                                            callbackUrlPrefix = scheme.callbackUrlPrefix,
                                                        ),
                                                    )
                                                    if (res.cancelled || res.callbackUrl.isNullOrBlank()) {
                                                        error("OAuth2 授权未完成")
                                                    }
                                                    session.login(mapOf("callbackUrl" to res.callbackUrl!!))
                                                }.onSuccess { updated ->
                                                    authState = updated
                                                    onAuthChanged(updated)
                                                    if (updated.loggedIn) onSignedIn()
                                                    statusMessage = "OAuth2 授权成功"
                                                }.onFailure { err ->
                                                    statusMessage = (err as? PluginException)?.toSourceFailure()?.message() ?: "OAuth2 登录失败"
                                                }
                                                isSubmitting = false
                                            }
                                        },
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
