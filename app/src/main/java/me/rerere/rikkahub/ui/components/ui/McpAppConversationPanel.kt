package me.rerere.rikkahub.ui.components.ui

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.*
import me.rerere.rikkahub.data.ai.mcp.*
import me.rerere.rikkahub.data.model.Assistant

/** Mount only for an actual tool invocation recorded by the conversation host. */
@Composable
internal fun McpAppConversationPanel(
    manager: McpManager,
    assistant: Assistant,
    owner: McpAppResultOwner,
    token: String,
    modifier: Modifier = Modifier,
    input: JsonObject,
) {
    val resource by produceState<McpAppResource?>(null, manager, assistant, owner, token) {
        value = null
        if (manager.getAllAvailableTools(assistant).any { it.first == owner.serverId && it.third.name == owner.toolName && it.third.appVisible }) {
            value = try {
                manager.readAppResource(token, owner)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
    }
    val current = resource ?: return
    val result = manager.getAppResult(token, owner) ?: return
    val server = manager.getAllAvailableTools(assistant)
        .firstOrNull { it.first == owner.serverId && it.third.name == owner.toolName && it.third.appVisible } ?: return
    val appTools = manager.getAllAvailableTools(assistant)
        .filter { it.first == owner.serverId && it.third.appVisible }
        .map { it.third.name }.toSet()
    val policy = remember(owner, current.uri, appTools) {
        McpAppPolicy(owner.serverId, current.uri, appTools)
    }
    val initialization = remember {
        buildJsonObject {
            put("protocolVersion", "2026-01-26")
            putJsonObject("hostInfo") {
                put("name", "Maroni IA")
                put("version", "0.1.0-alpha.1")
            }
            putJsonObject("hostCapabilities") {
                putJsonObject("serverTools") {}
                putJsonObject("serverResources") {}
            }
            putJsonObject("hostContext") {
                put("displayMode", "inline")
                putJsonArray("availableDisplayModes") { add(JsonPrimitive("inline")) }
            }
        }
    }
    McpAppPanel(
        resource = current,
        policy = policy,
        serverName = server.second,
        initializationResult = initialization,
        callTool = { name, args ->
            manager.callAppTool(token, owner, assistant, name, args)
        },
        modifier = modifier,
        input = input,
        result = result,
    )
}
