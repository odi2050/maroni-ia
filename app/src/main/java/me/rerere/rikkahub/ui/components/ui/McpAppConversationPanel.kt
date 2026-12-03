package me.rerere.rikkahub.ui.components.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.rerere.rikkahub.BuildConfig
import me.rerere.rikkahub.R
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
    val server = manager.getAllAvailableTools(assistant)
        .firstOrNull { it.first == owner.serverId && it.third.name == owner.toolName && it.third.appVisible }
    val result = manager.getAppResult(token, owner)
    if (server == null || result == null) {
        Text(stringResource(R.string.maroni_mcp_unavailable), modifier = modifier)
        return
    }

    var attempt by remember(owner, token) { mutableIntStateOf(0) }
    var loading by remember(owner, token, attempt) { mutableStateOf(true) }
    val resource by produceState<McpAppResource?>(null, manager, owner, token, attempt) {
        value = try {
            manager.readAppResource(token, owner)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        loading = false
    }
    val current = resource
    if (current == null) {
        Column(modifier.padding(vertical = 8.dp)) {
            Text(stringResource(if (loading) R.string.maroni_mcp_loading else R.string.maroni_mcp_load_error))
            if (!loading) {
                TextButton(onClick = { attempt++ }) { Text(stringResource(R.string.maroni_mcp_retry)) }
            }
        }
        return
    }
    val appTools = manager.getAllAvailableTools(assistant)
        .filter { it.first == owner.serverId && it.third.appVisible }
        .map { it.third.name }.toSet()
    val policy = remember(owner, current.uri, appTools) {
        McpAppPolicy(owner.serverId, current.uri, appTools)
    }
    val locale = LocalConfiguration.current.locales[0].toLanguageTag()
    val initialization = remember(locale) {
        buildJsonObject {
            put("protocolVersion", "2026-01-26")
            putJsonObject("hostInfo") {
                put("name", "Maroni IA")
                put("version", BuildConfig.VERSION_NAME)
            }
            putJsonObject("hostCapabilities") {
                putJsonObject("serverTools") {}
                putJsonObject("serverResources") {}
                putJsonObject("openLinks") {}
            }
            putJsonObject("hostContext") {
                put("displayMode", "inline")
                put("locale", locale)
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
