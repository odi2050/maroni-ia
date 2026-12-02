package me.rerere.rikkahub.data.ai.mcp

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.*
import org.junit.Test

class McpAppResourceTest {
    private val expected = McpAppMetadata("ui://dashboard/main", true, true)
    private fun parse(uri: String, mime: String, html: String = "<html>Dashboard</html>") =
        McpAppResource.parse(expected.resourceUri, Json.parseToJsonElement(
            """{"contents":[{"uri":"$uri","mimeType":"$mime","text":"$html"}]}"""
        ) as JsonObject)

    @Test fun validatesResource() {
        assertNotNull(parse(expected.resourceUri, McpAppMetadata.MIME_TYPE))
        assertNull(parse("ui://other/main", McpAppMetadata.MIME_TYPE))
        assertNull(parse(expected.resourceUri, "text/html"))
        assertNull(parse(expected.resourceUri, McpAppMetadata.MIME_TYPE, ""))
    }
}
