package me.rerere.rikkahub.data.ai.mcp

import kotlin.uuid.Uuid
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.*
import org.junit.Test

class McpAppResultCacheTest {
    private val server = Uuid.random()
    private val result = buildJsonObject { put("private", "test") }

    @Test fun handlesAreBoundToInvocationAndServer() {
        val cache = McpAppResultCache { 0L }
        val token = requireNotNull(cache.put(server, "tool", "call1", result))
        assertEquals(result, cache.get(token, server, "tool", "call1"))
        assertNull(cache.get(token, Uuid.random(), "tool", "call1"))
        assertNull(cache.get(token, server, "other", "call1"))
        assertNull(cache.get(token, server, "tool", "call2"))
        assertNotEquals(token, cache.put(server, "tool", "call1", result))
    }

    @Test fun sameToolCallInDifferentMessagesCannotReusePrivateResult() {
        val cache = McpAppResultCache { 0L }
        val token = requireNotNull(cache.put(server, "tool", "message1:call1", result))
        assertEquals(result, cache.get(token, server, "tool", "message1:call1"))
        assertNull(cache.get(token, server, "tool", "message2:call1"))
        assertNull(cache.get(token, server, "tool", "call1"))
    }

    @Test fun expiresAndEvictsOldResults() {
        var now = 0L
        val cache = McpAppResultCache { now }
        val first = requireNotNull(cache.put(server, "tool", "first", result))
        repeat(16) { cache.put(server, "tool", "call$it", result) }
        assertNull(cache.get(first, server, "tool", "first"))
        val last = requireNotNull(cache.put(server, "tool", "last", result))
        now = 16 * 60 * 1000L
        assertNull(cache.get(last, server, "tool", "last"))
    }

    @Test fun rejectsOversizedResultsAndBlankInvocation() {
        val cache = McpAppResultCache { 0L }
        assertNull(cache.put(server, "tool", "", result))
        val large = buildJsonObject { put("data", "x".repeat(2 * 1024 * 1024)) }
        assertNull(cache.put(server, "tool", "call", large))
    }
}
