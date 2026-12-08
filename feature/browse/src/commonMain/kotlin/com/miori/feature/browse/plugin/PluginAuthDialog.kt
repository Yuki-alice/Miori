package com.miori.feature.browse.plugin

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.miori.core.model.AuthScheme
import com.miori.core.model.AuthState
import com.miori.core.model.PluginException
import com.miori.core.model.toSourceFailure
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.ui.components.resolveMessage
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.webview.WebViewBroker
import com.miori.core.webview.WebViewTaskRequest
import com.miori.feature.browse.resources.Res
import com.miori.feature.browse.resources.browse_auth_cookie_save_failed
import com.miori.feature.browse.resources.browse_auth_cookie_saved
import com.miori.feature.browse.resources.browse_auth_cookie_title
import com.miori.feature.browse.resources.browse_auth_credential_expiry
import com.miori.feature.browse.resources.browse_auth_current_account
import com.miori.feature.browse.resources.browse_auth_dialog_title
import com.miori.feature.browse.resources.browse_auth_log_out
import com.miori.feature.browse.resources.browse_auth_logged_in
import com.miori.feature.browse.resources.browse_auth_logged_out
import com.miori.feature.browse.resources.browse_auth_logging_in
import com.miori.feature.browse.resources.browse_auth_login_failed
import com.miori.feature.browse.resources.browse_auth_login_incomplete
import com.miori.feature.browse.resources.browse_auth_login_success
import com.miori.feature.browse.resources.browse_auth_logout_failed
import com.miori.feature.browse.resources.browse_auth_no_login_method
import com.miori.feature.browse.resources.browse_auth_oauth_failed
import com.miori.feature.browse.resources.browse_auth_oauth_success
import com.miori.feature.browse.resources.browse_auth_oauth_summary
import com.miori.feature.browse.resources.browse_auth_oauth_title
import com.miori.feature.browse.resources.browse_auth_open_oauth
import com.miori.feature.browse.resources.browse_auth_open_webview
import com.miori.feature.browse.resources.browse_auth_password
import com.miori.feature.browse.resources.browse_auth_password_title
import com.miori.feature.browse.resources.browse_auth_read_failed
import com.miori.feature.browse.resources.browse_auth_required_cookie_field
import com.miori.feature.browse.resources.browse_auth_submit_cookie
import com.miori.feature.browse.resources.browse_auth_submit_login
import com.miori.feature.browse.resources.browse_auth_username
import com.miori.feature.browse.resources.browse_auth_webview_failed
import com.miori.feature.browse.resources.browse_auth_webview_summary
import com.miori.feature.browse.resources.browse_auth_webview_synced
import com.miori.feature.browse.resources.browse_auth_webview_title
import com.miori.feature.browse.resources.browse_close
import com.miori.feature.browse.resources.browse_submitting
import com.miori.plugin.engine.PluginManager
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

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
            statusMessage = (err as? PluginException)?.toSourceFailure()?.resolveMessage() ?: getString(Res.string.browse_auth_read_failed)
            isLoading = false
        }
    }

    WindowDialog(
        show = true,
        title = stringResource(Res.string.browse_auth_dialog_title, pluginName),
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
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.m),
                ) {
                        val current = authState
                        if (current != null && current.loggedIn) {
                            Surface(
                                color = MiuixTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(AppRadius.action),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(AppSpacing.inset),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(
                                            text = stringResource(
                                                Res.string.browse_auth_logged_in,
                                                current.displayName ?: stringResource(Res.string.browse_auth_current_account),
                                            ),
                                            style = MiuixTheme.textStyles.body1,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        current.expiresAt?.let {
                                            Text(
                                                text = stringResource(Res.string.browse_auth_credential_expiry, it),
                                                style = MiuixTheme.textStyles.footnote2,
                                            )
                                        }
                                    }
                                    TextButton(
                                        text = stringResource(Res.string.browse_auth_log_out),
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
                                                    statusMessage = getString(Res.string.browse_auth_logged_out)
                                                }.onFailure { err ->
                                                    statusMessage = (err as? PluginException)?.toSourceFailure()?.resolveMessage() ?: getString(Res.string.browse_auth_logout_failed)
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
                                text = stringResource(Res.string.browse_auth_no_login_method),
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }

                        schemes.forEach { scheme ->
                            when (scheme) {
                                is AuthScheme.Credentials -> {
                                    Text(text = stringResource(Res.string.browse_auth_password_title), style = MiuixTheme.textStyles.title4)
                                    TextField(
                                        value = username,
                                        onValueChange = { username = it },
                                        label = scheme.usernameLabel ?: stringResource(Res.string.browse_auth_username),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    TextField(
                                        value = password,
                                        onValueChange = { password = it },
                                        label = scheme.passwordLabel ?: stringResource(Res.string.browse_auth_password),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    TextButton(
                                        text = if (isSubmitting) stringResource(Res.string.browse_auth_logging_in) else stringResource(Res.string.browse_auth_submit_login),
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
                                                        getString(Res.string.browse_auth_login_success, updated.displayName ?: username)
                                                    } else {
                                                        getString(Res.string.browse_auth_login_incomplete)
                                                    }
                                                }.onFailure { err ->
                                                    statusMessage = (err as? PluginException)?.toSourceFailure()?.resolveMessage() ?: getString(Res.string.browse_auth_login_failed)
                                                }
                                                isSubmitting = false
                                            }
                                        },
                                    )
                                }

                                is AuthScheme.CookieInput -> {
                                    Text(text = stringResource(Res.string.browse_auth_cookie_title), style = MiuixTheme.textStyles.title4)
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
                                            label = if (field.required) {
                                                stringResource(Res.string.browse_auth_required_cookie_field, field.label)
                                            } else {
                                                field.label
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    TextButton(
                                        text = if (isSubmitting) stringResource(Res.string.browse_submitting) else stringResource(Res.string.browse_auth_submit_cookie),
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
                                                    statusMessage = getString(Res.string.browse_auth_cookie_saved)
                                                }.onFailure { err ->
                                                    statusMessage = (err as? PluginException)?.toSourceFailure()?.resolveMessage() ?: getString(Res.string.browse_auth_cookie_save_failed)
                                                }
                                                isSubmitting = false
                                            }
                                        },
                                    )
                                }

                                is AuthScheme.WebViewCookie -> {
                                    Text(text = stringResource(Res.string.browse_auth_webview_title), style = MiuixTheme.textStyles.title4)
                                    Text(
                                        text = stringResource(Res.string.browse_auth_webview_summary, scheme.loginUrl),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                    TextButton(
                                        text = stringResource(Res.string.browse_auth_open_webview),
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
                                                    statusMessage = getString(Res.string.browse_auth_webview_synced)
                                                }.onFailure { err ->
                                                    statusMessage = (err as? PluginException)?.toSourceFailure()?.resolveMessage() ?: getString(Res.string.browse_auth_webview_failed)
                                                }
                                                isSubmitting = false
                                            }
                                        },
                                    )
                                }

                                is AuthScheme.OAuth2Pkce -> {
                                    Text(text = stringResource(Res.string.browse_auth_oauth_title), style = MiuixTheme.textStyles.title4)
                                    Text(
                                        text = stringResource(Res.string.browse_auth_oauth_summary, scheme.callbackUrlPrefix),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                    TextButton(
                                        text = stringResource(Res.string.browse_auth_open_oauth),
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
                                                    statusMessage = getString(Res.string.browse_auth_oauth_success)
                                                }.onFailure { err ->
                                                    statusMessage = (err as? PluginException)?.toSourceFailure()?.resolveMessage() ?: getString(Res.string.browse_auth_oauth_failed)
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

            TextButton(
                text = stringResource(Res.string.browse_close),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
