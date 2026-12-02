package me.rerere.rikkahub.ui.components.ui

import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import me.rerere.rikkahub.data.ai.mcp.McpAppDispatcher

/** Install before loading the trusted wrapper. Never expose a JavascriptInterface. */
internal object McpAppBridge {
    const val ORIGIN = "https://maroni-app.invalid"
    const val NAME = "maroniHost"

    fun install(view: WebView, scope: CoroutineScope, dispatcher: McpAppDispatcher, input: JsonObject, result: JsonObject): Boolean {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return false
        WebViewCompat.addWebMessageListener(view, NAME, setOf(ORIGIN)) {
            _, message, sourceOrigin, isMainFrame, reply ->
            if (isMainFrame && sourceOrigin.toString().trimEnd('/') == ORIGIN) {
                val raw = message.data
                if (raw != null && raw.length <= 256 * 1024) {
                    scope.launch {
                        dispatcher.dispatch(raw)?.let { reply.postMessage(it.toString()) }
                        dispatcher.initialNotifications(input, result).forEach { reply.postMessage(it.toString()) }
                    }
                }
            }
        }
        return true
    }

    fun remove(view: WebView) {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            WebViewCompat.removeWebMessageListener(view, NAME)
        }
    }
}
