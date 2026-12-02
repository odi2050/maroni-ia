package me.rerere.rikkahub.ui.components.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
    val dispatcher = remember(resource, policy, initializationResult) {
        McpAppDispatcher(
            policy,
            confirm = { request ->
                val answer = CompletableDeferred<Boolean>()
                pending = request to answer
                try { answer.await() } finally { pending = null }
            },
            handlers = mcpAppHostHandlers(
                resource, initializationResult,
                callTool = { name, args -> currentCall(name, args) },
                onSize = { height = it },
                onDisplayMode = { mode ->
                    // Keep the existing transport alive; host-controlled expansion only.
                    "inline"
                },
            ),
        )
    }
    DisposableEffect(dispatcher) {
        onDispose { pending?.second?.complete(false) }
    }
    Column(modifier) {
        McpAppInteractiveView(resource, dispatcher, Modifier.fillMaxWidth().height(height.dp), input, result)
    }
    pending?.let { (request, answer) ->
        McpAppConfirmation(serverName, request) { allowed -> answer.complete(allowed) }
    }
}
