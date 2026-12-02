package me.rerere.rikkahub.data.ai.mcp

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import kotlin.uuid.Uuid
import org.junit.Assert.*
import org.junit.Test

class McpAppDispatcherTest {
    @Test fun deniesUnconfirmedCalls() = runBlocking {
        var calls = 0
        val dispatcher = McpAppDispatcher(
            McpAppPolicy(Uuid.random(), "ui://test/main", setOf("refresh")),
            confirm = { false },
            handlers = mapOf(
                "ui/initialize" to { JsonObject(emptyMap()) },
                "ui/notifications/initialized" to { JsonObject(emptyMap()) },
                "tools/call" to { calls++; JsonObject(emptyMap()) },
            ),
        )
        val call = """{"jsonrpc":"2.0","id":2,"method":"tools/call","params":{"name":"refresh"}}"""
        assertNotNull(dispatcher.dispatch(call)?.get("error"))
        assertNotNull(dispatcher.dispatch("""{"jsonrpc":"2.0","id":1,"method":"ui/initialize"}""")?.get("result"))
        dispatcher.dispatch("""{"jsonrpc":"2.0","method":"ui/notifications/initialized"}""")
        assertNotNull(dispatcher.dispatch(call)?.get("error"))
        assertEquals(0, calls)
    }
}
