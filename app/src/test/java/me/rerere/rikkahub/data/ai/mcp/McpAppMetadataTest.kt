package me.rerere.rikkahub.data.ai.mcp

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.*
import org.junit.Test

class McpAppMetadataTest {
    private fun parse(json: String) = McpAppMetadata.parse(Json.parseToJsonElement(json) as JsonObject)

    @Test fun declaredResource() {
        val app = parse("""{"ui":{"resourceUri":"ui://dashboard/main.html"}}""")!!
        assertTrue(app.modelVisible)
        assertTrue(app.appVisible)
    }

    @Test fun appOnly() {
        val app = parse("""{"ui":{"resourceUri":"ui://dashboard/main.html","visibility":["app"]}}""")!!
        assertFalse(app.modelVisible)
        assertTrue(app.appVisible)
    }

    @Test fun rejectsExternalAndMalformedResources() {
        assertNull(parse("""{"ui":{"resourceUri":"https://example.com"}}"""))
        assertNull(parse("""{"ui":{"resourceUri":"ui://"}}"""))
        assertNull(parse("""{"ui":{"resourceUri":"ui://dashboard","visibility":"app"}}"""))
        assertNull(parse("""{"ui":{"resourceUri":"ui://dashboard","visibility":["unknown"]}}"""))
    }
}
