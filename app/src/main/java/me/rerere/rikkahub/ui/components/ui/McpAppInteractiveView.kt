package me.rerere.rikkahub.ui.components.ui

import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.delay
import me.rerere.rikkahub.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import me.rerere.rikkahub.data.ai.mcp.McpAppDispatcher
import me.rerere.rikkahub.data.ai.mcp.McpAppResource
import java.io.ByteArrayInputStream

@Composable
internal fun McpAppInteractiveView(
    resource: McpAppResource,
    dispatcher: McpAppDispatcher,
    modifier: Modifier = Modifier,
    input: kotlinx.serialization.json.JsonObject,
    result: kotlinx.serialization.json.JsonObject,
) {
    key(resource, dispatcher) {
        val scope = androidx.compose.runtime.remember {
            CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        }
        androidx.compose.runtime.DisposableEffect(scope) {
            onDispose { scope.cancel() }
        }
        val ready = remember { mutableStateOf(false) }
        val showError = remember { mutableStateOf(false) }
        val supported = remember {
            androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.WEB_MESSAGE_LISTENER)
        }
        if (!supported) {
            Text(stringResource(R.string.maroni_mcp_webview_unavailable))
            return@key
        }
        LaunchedEffect(Unit) {
            delay(10_000)
            showError.value = !ready.value
        }
        Column(modifier) {
            if (showError.value && !ready.value) {
                Text(stringResource(R.string.maroni_mcp_view_timeout))
            }
            AndroidView(
                modifier = Modifier.fillMaxWidth().weight(1f),
                factory = { context ->
                    WebView(context).apply {
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.domStorageEnabled = false
                        settings.blockNetworkLoads = true
                        settings.setSupportMultipleWindows(false)
                        settings.javaScriptCanOpenWindowsAutomatically = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView, request: WebResourceRequest
                            ): Boolean = true

                            override fun shouldInterceptRequest(
                                view: WebView, request: WebResourceRequest
                            ): WebResourceResponse = WebResourceResponse(
                                "text/plain", "UTF-8", ByteArrayInputStream(byteArrayOf())
                            )
                        }
                        if (McpAppBridge.install(this, scope, dispatcher, input, result) { ready.value = true }) {
                            settings.javaScriptEnabled = true
                            loadDataWithBaseURL(
                                McpAppBridge.ORIGIN + "/", McpAppWrapper.html(resource.html),
                                "text/html", "UTF-8", null
                            )
                        }
                    }
                },
                onRelease = { view ->
                    scope.cancel()
                    McpAppBridge.remove(view)
                    view.stopLoading()
                    view.destroy()
                },
            )
        }
    }
}
