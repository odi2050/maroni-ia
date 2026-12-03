package me.rerere.rikkahub.data.ai.mcp

import org.junit.Assert.*
import org.junit.Test
import kotlin.uuid.Uuid

class McpAppPolicyTest {
    private val policy = McpAppPolicy(Uuid.random(), "ui://dashboard/main", setOf("refresh"))
    private fun evaluate(method: String, params: String) = policy.evaluate(
        requireNotNull(McpAppRpc.parse("""{"jsonrpc":"2.0","id":1,"method":"$method","params":$params}"""))
    )
    @Test fun toolPermissions() {
        assertEquals(McpAppPolicy.Decision.REQUIRE_CONFIRMATION, evaluate("tools/call", """{"name":"refresh"}"""))
        assertEquals(McpAppPolicy.Decision.DENY, evaluate("tools/call", """{"name":"delete"}"""))
    }
    @Test fun resourceIsolation() {
        assertEquals(McpAppPolicy.Decision.ALLOW, evaluate("resources/read", """{"uri":"ui://dashboard/main"}"""))
        assertEquals(McpAppPolicy.Decision.DENY, evaluate("resources/read", """{"uri":"file:///secret"}"""))
    }

    @Test fun onlyWebLinksCanBeConfirmed() {
        assertEquals(McpAppPolicy.Decision.REQUIRE_CONFIRMATION, evaluate("ui/open-link", """{"url":"https://example.com/report"}"""))
        assertEquals(McpAppPolicy.Decision.DENY, evaluate("ui/open-link", """{"url":"file:///secret"}"""))
        assertEquals(McpAppPolicy.Decision.DENY, evaluate("ui/open-link", """{"url":"https://user@example.com/report"}"""))
    }
}
