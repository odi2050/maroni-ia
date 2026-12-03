package me.rerere.rikkahub.data.ai.mcp

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.util.Base64

/** Validated resource bound to the server-declared URI. Does not execute HTML. */
internal data class McpAppResource(val uri: String, val html: String) {
    companion object {
        private const val MAX_HTML_BYTES = 2 * 1024 * 1024

        fun parse(expectedUri: String, response: JsonObject): McpAppResource? {
            val contents = response["contents"] as? JsonArray ?: return null
            val resource = contents.filterIsInstance<JsonObject>()
                .singleOrNull { it["uri"] == JsonPrimitive(expectedUri) } ?: return null
            fun field(name: String): String? =
                (resource[name] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull
            val mime = field("mimeType")?.split(';')?.map { it.trim() } ?: return null
            if (!mime.first().equals("text/html", ignoreCase = true) ||
                mime.drop(1).none { it.replace(" ", "").equals("profile=mcp-app", ignoreCase = true) ||
                    it.replace(" ", "").equals("profile=\"mcp-app\"", ignoreCase = true) }) return null
            val html = field("text") ?: field("blob")?.let { blob ->
                if (blob.length > (MAX_HTML_BYTES + 2) / 3 * 4) return null
                try {
                    Base64.getDecoder().decode(blob).decodeToString(throwOnInvalidSequence = true)
                } catch (_: IllegalArgumentException) {
                    return null
                } catch (_: java.nio.charset.CharacterCodingException) {
                    return null
                }
            } ?: return null
            if (html.isBlank() || html.length > MAX_HTML_BYTES ||
                html.toByteArray(Charsets.UTF_8).size > MAX_HTML_BYTES) return null
            return McpAppResource(expectedUri, html)
        }
    }
}
