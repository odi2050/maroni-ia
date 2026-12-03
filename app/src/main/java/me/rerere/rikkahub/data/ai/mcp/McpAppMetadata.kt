package me.rerere.rikkahub.data.ai.mcp

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.contentOrNull

/** Parse only declared UI resources, never arbitrary URLs from model text. */
internal data class McpAppMetadata(
    val resourceUri: String,
    val modelVisible: Boolean,
    val appVisible: Boolean,
) {
    companion object {
        const val MIME_TYPE = "text/html;profile=mcp-app"
        const val EXTENSION = "io.modelcontextprotocol/ui"

        private const val LEGACY_RESOURCE_URI = "ui/resourceUri"

        fun parseVisibility(meta: JsonObject?): Set<String>? {
            if (meta?.containsKey("ui") != true) {
                return if (meta?.containsKey(LEGACY_RESOURCE_URI) == true) setOf("model", "app") else setOf("model")
            }
            val ui = meta["ui"] as? JsonObject ?: return null
            val rawVisibility = ui["visibility"]
            val visibility = if (rawVisibility == null) setOf("model", "app") else {
                val values = rawVisibility as? JsonArray ?: return null
                values.map {
                    (it as? JsonPrimitive)?.takeIf { value -> value.isString }
                        ?.contentOrNull ?: return null
                }.toSet()
            }
            if (visibility.isEmpty() || visibility.any { it != "model" && it != "app" }) return null
            return visibility
        }

        fun parse(meta: JsonObject?): McpAppMetadata? {
            val ui = meta?.get("ui") as? JsonObject
            val declaredUri = ui?.get("resourceUri") ?: meta?.get(LEGACY_RESOURCE_URI)
            val uri = (declaredUri as? JsonPrimitive)
                ?.takeIf { it.isString }?.contentOrNull ?: return null
            if (!uri.startsWith("ui://") || uri.length > 2048 ||
                uri.length <= 5 || uri.any { it.isWhitespace() || it.isISOControl() }) return null
            val visibility = parseVisibility(meta) ?: return null
            return McpAppMetadata(uri, "model" in visibility, "app" in visibility)
        }
    }
}
