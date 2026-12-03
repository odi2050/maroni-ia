package me.rerere.rikkahub.data.ai.mcp

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.uuid.Uuid

/** One view is bound to one server and an explicit set of app-visible tools. */
internal class McpAppPolicy(
    val serverId: Uuid,
    private val resourceUri: String,
    appVisibleTools: Set<String>,
) {
    private val allowedTools = appVisibleTools.toSet()

    enum class Decision { ALLOW, REQUIRE_CONFIRMATION, DENY }

    fun evaluate(request: McpAppRpc.Request): Decision = when (request.method) {
        "ui/initialize", "ui/notifications/initialized",
        "ui/notifications/size-changed", "ui/request-display-mode" -> Decision.ALLOW
        "tools/call" -> {
            val name = request.params.string("name")
            val args = request.params["arguments"]
            if (name in allowedTools && (args == null || args is JsonObject))
                Decision.REQUIRE_CONFIRMATION else Decision.DENY
        }
        "resources/read" -> if (request.params.string("uri") == resourceUri)
            Decision.ALLOW else Decision.DENY
        "ui/open-link" -> if (McpAppRpc.externalLink(request.params) != null)
            Decision.REQUIRE_CONFIRMATION else Decision.DENY
        else -> Decision.DENY
    }

    private fun JsonObject.string(key: String): String? =
        (get(key) as? JsonPrimitive)?.takeIf { it.isString }?.content
}
