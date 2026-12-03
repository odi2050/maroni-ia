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

    @Test fun readsOnlyMatchingHtmlResourceFromMixedResponse() {
        val html = "<html>Dashboard</html>"
        val blob = java.util.Base64.getEncoder().encodeToString(html.toByteArray())
        val response = Json.parseToJsonElement(
            """{"contents":[
                {"uri":"ui://dashboard/other","mimeType":"text/html;profile=mcp-app","text":"Other"},
                {"uri":"${expected.resourceUri}","mimeType":"text/html; charset=UTF-8; profile=\"mcp-app\"","blob":"$blob"}
            ]}"""
        ) as JsonObject
        assertEquals(html, McpAppResource.parse(expected.resourceUri, response)?.html)
    }
}
