package me.rerere.rikkahub.ui.components.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.net.toUri
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import me.rerere.rikkahub.R
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CompletableDeferred
import kotlinx.serialization.json.*
import me.rerere.rikkahub.data.ai.mcp.*

@Composable
internal fun McpAppPanel(
    resource: McpAppResource,
    policy: McpAppPolicy,
    serverName: String,
    initializationResult: JsonObject,
    callTool: suspend (String, JsonObject) -> JsonElement,
    modifier: Modifier = Modifier,
    input: JsonObject,
    result: JsonObject,
) {
    var pending by remember(resource, policy) {
        mutableStateOf<Pair<McpAppRpc.Request, CompletableDeferred<Boolean>>?>(null)
    }
    var height by remember(resource) { mutableIntStateOf(320) }
    var fullscreen by remember(resource) { mutableStateOf(false) }
    val currentCall by rememberUpdatedState(callTool)
    val context = LocalContext.current
    val modeInitialization = remember(initializationResult, fullscreen) {
        JsonObject(initializationResult + ("hostContext" to buildJsonObject {
            (initializationResult["hostContext"] as? JsonObject)?.forEach { (key, value) -> put(key, value) }
            put("displayMode", if (fullscreen) "fullscreen" else "inline")
            putJsonArray("availableDisplayModes") { add(JsonPrimitive("inline")); add(JsonPrimitive("fullscreen")) }
        }))
    }
    val dispatcher = remember(resource, policy, modeInitialization) {
        McpAppDispatcher(
            policy,
            confirm = { request ->
                val answer = CompletableDeferred<Boolean>()
                pending = request to answer
                try { answer.await() } finally { pending = null }
            },
            handlers = mcpAppHostHandlers(
                resource, modeInitialization,
                callTool = { name, args -> currentCall(name, args) },
                onSize = { height = it },
                openLink = { url -> CustomTabsIntent.Builder().build().launchUrl(context, url.toUri()) },
                onDisplayMode = { mode ->
                    // Display changes are controlled by the native user interface.
                    if (fullscreen) "fullscreen" else "inline"
                },
            ),
        )
    }
    DisposableEffect(dispatcher) {
        onDispose { pending?.second?.complete(false) }
    }
    Column(modifier) {
        if (!fullscreen) {
            TextButton(onClick = { fullscreen = true }) { Text(stringResource(R.string.maroni_mcp_expand)) }
            McpAppInteractiveView(resource, dispatcher, Modifier.fillMaxWidth().height(height.dp), input, result)
        }
    }
    if (fullscreen) {
        Dialog(onDismissRequest = { fullscreen = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize()) {
                Column {
                    TextButton(onClick = { fullscreen = false }) { Text(stringResource(R.string.maroni_mcp_collapse)) }
                    McpAppInteractiveView(resource, dispatcher, Modifier.fillMaxWidth().weight(1f), input, result)
                }
            }
        }
    }
    pending?.let { (request, answer) ->
        McpAppConfirmation(serverName, request) { allowed -> answer.complete(allowed) }
    }
}
