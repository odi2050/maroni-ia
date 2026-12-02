package me.rerere.rikkahub.data.ai.mcp

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** Validated resource bound to the server-declared URI. Does not execute HTML. */
internal data class McpAppResource(val uri: String, val html: String) {
    companion object {
        private const val MAX_HTML_BYTES = 2 * 1024 * 1024

        fun parse(expected: McpAppMetadata, response: JsonObject): McpAppResource? {
            val contents = response["contents"] as? JsonArray ?: return null
            val resource = contents.singleOrNull() as? JsonObject ?: return null
            fun field(name: String): String? =
                (resource[name] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull
            if (field("uri") != expected.resourceUri) return null
            if (field("mimeType") != McpAppMetadata.MIME_TYPE) return null
            val html = field("text") ?: return null
            if (html.isBlank() || html.length > MAX_HTML_BYTES ||
                html.toByteArray(Charsets.UTF_8).size > MAX_HTML_BYTES) return null
            return McpAppResource(expected.resourceUri, html)
        }
    }
}
