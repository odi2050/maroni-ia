package me.rerere.rikkahub.ui.components.ui

import android.annotation.SuppressLint
import android.util.Base64
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import me.rerere.rikkahub.data.ai.mcp.McpAppResource
import java.io.ByteArrayInputStream

/**
 * Restricted preview only. No scripts, native bridge or remote subresources.
 * Interactive MCP Apps require a separately reviewed message bridge.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun McpAppPreview(resource: McpAppResource, modifier: Modifier = Modifier) {
    key(resource) {
        AndroidView(
            modifier = modifier,
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = false
                    settings.domStorageEnabled = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.blockNetworkLoads = true
                    settings.setSupportMultipleWindows(false)
                    settings.javaScriptCanOpenWindowsAutomatically = false
                    settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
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
                    val encoded = Base64.encodeToString(
                        resource.html.toByteArray(Charsets.UTF_8), Base64.NO_WRAP
                    )
                    val wrapper = """<!doctype html><html><head>
                        <meta name="viewport" content="width=device-width, initial-scale=1">
                        <meta http-equiv="Content-Security-Policy" content="default-src 'none'; frame-src data:; style-src 'unsafe-inline'">
                        </head><body style="margin:0"><iframe sandbox=""
                        style="border:0;width:100%;height:100vh"
                        src="data:text/html;base64,$encoded"></iframe></body></html>"""
                    loadDataWithBaseURL(null, wrapper, "text/html", "UTF-8", null)
                }
            },
            onRelease = { view ->
                view.stopLoading()
                view.destroy()
            },
        )
    }
}
