package me.rerere.rikkahub.data.ai.mcp

import kotlin.uuid.Uuid
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.*
import org.junit.Test

class McpAppResultCacheTest {
    private val owner = McpAppResultOwner(
        Uuid.random(), Uuid.random(), Uuid.random(), "call1", Uuid.random(), "tool", "ui://dashboard/main",
    )
    private val connection = Any()
    private val result = buildJsonObject { put("private", "test") }

    @Test fun handlesRequireTheOriginalOwnerAndConnection() {
        val cache = McpAppResultCache { 0L }
        val token = requireNotNull(cache.put(owner, connection, result))
        assertEquals(result, cache.get(token, owner, connection))
        assertNull(cache.get(token, owner.copy(conversationId = Uuid.random()), connection))
        assertNull(cache.get(token, owner.copy(assistantId = Uuid.random()), connection))
        assertNull(cache.get(token, owner.copy(messageId = Uuid.random()), connection))
        assertNull(cache.get(token, owner.copy(invocationId = "call2"), connection))
        assertNull(cache.get(token, owner.copy(serverId = Uuid.random()), connection))
        assertNull(cache.get(token, owner.copy(toolName = "other"), connection))
        assertNull(cache.get(token, owner.copy(resourceUri = "ui://dashboard/other"), connection))
        assertNull(cache.get(token, owner, Any()))
        assertNotEquals(token, cache.put(owner, connection, result))
    }

    @Test fun expiresAndEvictsOldResults() {
        var now = 0L
        val cache = McpAppResultCache { now }
        val first = requireNotNull(cache.put(owner.copy(invocationId = "first"), connection, result))
        repeat(16) { cache.put(owner.copy(invocationId = "call$it"), connection, result) }
        assertNull(cache.get(first, owner.copy(invocationId = "first"), connection))
        val last = requireNotNull(cache.put(owner.copy(invocationId = "last"), connection, result))
        now = 16 * 60 * 1000L
        assertNull(cache.get(last, owner.copy(invocationId = "last"), connection))
    }

    @Test fun rejectsOversizedResultsAndBlankInvocation() {
        val cache = McpAppResultCache { 0L }
        assertNull(cache.put(owner.copy(invocationId = ""), connection, result))
        val large = buildJsonObject { put("data", "x".repeat(2 * 1024 * 1024)) }
        assertNull(cache.put(owner.copy(invocationId = "call"), connection, large))
    }
}
