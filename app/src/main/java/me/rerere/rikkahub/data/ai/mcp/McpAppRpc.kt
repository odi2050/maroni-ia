package me.rerere.rikkahub.data.ai.mcp

import kotlinx.serialization.json.*

/** Pure protocol boundary; transport must independently authenticate the frame. */
internal object McpAppRpc {
    private const val MAX_MESSAGE_CHARS = 256 * 1024
    private val allowedMethods = setOf(
        "ui/initialize", "ui/notifications/initialized",
        "ui/notifications/size-changed", "tools/call",
        "resources/read", "ui/message", "ui/open-link",
        "ui/request-display-mode"
    )

    data class Request(val id: JsonPrimitive?, val method: String, val params: JsonObject)

    fun parse(raw: String): Request? {
        if (raw.length > MAX_MESSAGE_CHARS) return null
        val obj = try { Json.parseToJsonElement(raw) as? JsonObject }
            catch (_: IllegalArgumentException) { null } ?: return null
        if (obj["jsonrpc"] != JsonPrimitive("2.0")) return null
        val method = (obj["method"] as? JsonPrimitive)
            ?.takeIf { it.isString }?.content ?: return null
        if (method !in allowedMethods) return null
        val id = obj["id"]?.let {
            val value = it as? JsonPrimitive ?: return null
            if (value is JsonNull || (!value.isString && value.longOrNull == null)) return null
            value
        }
        if (method.startsWith("ui/notifications/") != (id == null)) return null
        val params = obj["params"]?.let { it as? JsonObject ?: return null } ?: JsonObject(emptyMap())
        return Request(id, method, params)
    }

    fun externalLink(params: JsonObject): String? {
        val url = (params["url"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return null
        if (url.length > 4096) return null
        val uri = runCatching { java.net.URI(url) }.getOrNull() ?: return null
        return url.takeIf {
            (uri.scheme.equals("https", ignoreCase = true) || uri.scheme.equals("http", ignoreCase = true)) &&
                !uri.host.isNullOrBlank() && uri.userInfo == null
        }
    }

    fun error(id: JsonPrimitive, code: Int, message: String): JsonObject = buildJsonObject {
        put("jsonrpc", "2.0")
        put("id", id)
        putJsonObject("error") {
            put("code", code)
            put("message", message)
        }
    }
}
