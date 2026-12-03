package me.rerere.rikkahub.data.ai.mcp

import kotlinx.serialization.json.*

/** Only callbacks supplied by the owning conversation can execute host actions. */
internal fun mcpAppHostHandlers(
    resource: McpAppResource,
    initializationResult: JsonObject,
    callTool: suspend (String, JsonObject) -> JsonElement,
    onSize: (Int) -> Unit,
    onDisplayMode: (String) -> String,
    openLink: (String) -> Unit = {},
): Map<String, suspend (JsonObject) -> JsonElement> = mapOf(
    "ui/initialize" to { _ -> initializationResult },
    "ui/notifications/initialized" to { _ -> JsonObject(emptyMap()) },
    "ui/notifications/size-changed" to { params ->
        val height = (params["height"] as? JsonPrimitive)?.intOrNull
        if (height != null) onSize(height.coerceIn(80, 1600))
        JsonObject(emptyMap())
    },
    "ui/request-display-mode" to { params ->
        val mode = (params["mode"] as? JsonPrimitive)?.contentOrNull
        require(mode == "inline" || mode == "fullscreen")
        buildJsonObject { put("mode", onDisplayMode(mode)) }
    },
    "ui/open-link" to { params ->
        openLink(requireNotNull(McpAppRpc.externalLink(params)))
        JsonObject(emptyMap())
    },
    "tools/call" to { params ->
        val name = (params["name"] as? JsonPrimitive)?.contentOrNull
            ?: error("Missing tool name")
        callTool(name, params["arguments"] as? JsonObject ?: JsonObject(emptyMap()))
    },
    "resources/read" to { params ->
        require((params["uri"] as? JsonPrimitive)?.contentOrNull == resource.uri)
        buildJsonObject {
            putJsonArray("contents") {
                add(buildJsonObject {
                    put("uri", resource.uri)
                    put("mimeType", McpAppMetadata.MIME_TYPE)
                    put("text", resource.html)
                })
            }
        }
    },
)
