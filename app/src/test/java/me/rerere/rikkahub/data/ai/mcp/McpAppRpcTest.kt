package me.rerere.rikkahub.data.ai.mcp

import org.junit.Assert.*
import org.junit.Test

class McpAppRpcTest {
    @Test fun acceptsKnownRequest() {
        assertEquals("tools/call", McpAppRpc.parse("""{"jsonrpc":"2.0","id":1,"method":"tools/call","params":{}}""")?.method)
    }
    @Test fun rejectsUnknownAndMalformedRequests() {
        assertNull(McpAppRpc.parse("""{"jsonrpc":"2.0","id":1,"method":"android/readFiles"}"""))
        assertNull(McpAppRpc.parse("""{"jsonrpc":"2.0","method":"tools/call"}"""))
        assertNull(McpAppRpc.parse("""{"jsonrpc":"2.0","id":true,"method":"tools/call"}"""))
        assertNull(McpAppRpc.parse("not json"))
        assertNull(McpAppRpc.parse(" ".repeat(300000)))
    }
    @Test fun acceptsNotificationWithoutId() {
        assertNotNull(McpAppRpc.parse("""{"jsonrpc":"2.0","method":"ui/notifications/initialized"}"""))
    }
}
